package com.enwei.ledgerly.data

import androidx.room.withTransaction
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.CardCycle
import com.enwei.ledgerly.core.DupRule
import com.enwei.ledgerly.core.CategoryGuesser
import com.enwei.ledgerly.core.CategorySuggester
import com.enwei.ledgerly.core.BankDirectory
import com.enwei.ledgerly.core.FxConverter
import com.enwei.ledgerly.core.ParsedKind
import com.enwei.ledgerly.core.ScreenRecord
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.NotificationParser
import com.enwei.ledgerly.core.ParsedType
import com.enwei.ledgerly.core.Recurrence
import com.enwei.ledgerly.core.StockCalc
import com.enwei.ledgerly.core.StockSide
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.TradeRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

fun LocalDate.toMillis(time: LocalTime = LocalTime.NOON): Long =
    atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

data class AccountBalance(val account: AccountEntity, val balance: Long)

data class HoldingView(
    val market: Market,
    val symbol: String,
    val name: String?,
    val currency: String,
    val shares: Double,
    val avgCost: Double,
    val cost: Double,
    val price: Double?,
    val previousClose: Double?,
    /** 已實現損益（先進先出；已出清部分的股利也算在內） */
    val realizedPnl: Double,
    /** 目前庫存已領的現金股利（除息），從成本扣除 */
    val dividends: Double,
    /** 現在全部賣出的預估手續費＋交易稅（逐批計算，同券商） */
    val estSellCost: Double = 0.0,
    /** 每一批買進的庫存（券商「台股庫存明細」） */
    val lots: List<com.enwei.ledgerly.core.Lot> = emptyList(),
    /** 每一批的預估損益（key 為買進交易 id） */
    val lotPnl: Map<Long, Double> = emptyMap(),
) {
    val marketValue: Double get() = shares * (price ?: avgCost)
    private val open get() = shares > 0.0001
    val openDividends: Double get() = if (open) dividends else 0.0
    /** 券商「原幣成本」合計：價金＋手續費－已領股利 */
    val netCost: Double get() = cost - openDividends
    /** 預估損益＝各批（市值－賣出手續費與交易稅－原幣成本）加總 */
    val unrealized: Double get() = if (price == null || !open) 0.0 else lotPnl.values.sum()
    val realizedTotal: Double get() = realizedPnl
    val unrealizedPct: Double get() = if (netCost > 0) unrealized / netCost * 100 else 0.0
    val dayChange: Double get() = if (price != null && previousClose != null) (price - previousClose) * shares else 0.0
}

@Serializable
data class Backup(
    val version: Int = 1,
    val exportedAt: Long,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TxnEntity>,
    val recurring: List<RecurringEntity>,
    val trades: List<StockTradeEntity>,
    val rules: List<MerchantRuleEntity>,
    val bookmarks: List<Bookmark> = emptyList(),
    val memos: List<Memo> = emptyList(),
    val budgets: Map<Long, Long> = emptyMap(),
    val notifPackages: Set<String> = emptySet(),
    val notifAccountMap: Map<String, Long> = emptyMap(),
    val brokerRebates: Map<Long, RebateRule> = emptyMap(),
    val learnedSources: List<LearnedSource> = emptyList(),
    val cashCounts: Map<Long, Map<Int, Int>> = emptyMap(),
    val cardShift: Map<Long, String> = emptyMap(),
    val cardBank: Map<Long, String> = emptyMap(),
    val cardDueOffset: Map<Long, Int> = emptyMap(),
)

data class CardStatus(val payable: Long, val outstanding: Long, val dueDate: LocalDate?, val autopayDate: LocalDate? = null)

internal const val TRANSFER_TAG = "#轉帳"
internal const val GMAIL_PACKAGE = "com.google.android.gm"
internal const val AI_TAG = "#AI"

data class IngestResult(val kind: String, val txnId: Long? = null, val message: String, val pending: Boolean = false)

/** 往來的種類 */
enum class DebtKind(val label: String) { LEND("借出"), ADVANCE("代墊"), COLLECT("收回"), BORROW("借入"), REPAY("還款") }

/** 一筆往來：[personId] 是往來對象，[otherId] 是另一邊的帳戶 */
data class DebtMove(val kind: DebtKind, val personId: Long, val otherId: Long?) {
    /** 給人看的一句話，簡潔直覺例如「幫 黃子懷 代墊」「黃子懷 還款」 */
    fun sentence(who: String): String = when (kind) {
        DebtKind.LEND -> "借給 $who"
        DebtKind.ADVANCE -> "幫 $who 代墊"
        DebtKind.COLLECT -> "$who 還款"
        DebtKind.BORROW -> "向 $who 借款"
        DebtKind.REPAY -> "還給 $who"
    }
    /** 錢從哪裡來／到哪裡去 */
    fun where(account: String): String = if (kind == DebtKind.COLLECT || kind == DebtKind.BORROW) "存入 $account" else "從 $account 付"
    /** 這筆之後對方欠你更多（借出、代墊）或你欠對方更多（借入）；收回與還款是在結清 */
    val settles: Boolean get() = kind == DebtKind.COLLECT || kind == DebtKind.REPAY
}

class Repository(internal val db: AppDatabase, val settings: SettingsStore) {
    val accounts = db.accounts().observeAll()
    val categories = db.categories().observeAll()
    val transactions = db.txns().observeAll()
    val pending = db.txns().observePending()
    val recurring = db.recurring().observeAll()
    val trades = db.stocks().observeTrades()
    val quotes = db.stocks().observeQuotes()
    val fxRates = db.fx().observeAll()
    val rules = db.rules().observeAll()
    val notificationLog = db.notificationLog().observeRecent()

    /**
     * 餘額、持股這類要整張表重算的資料：在背景執行緒算一次，所有畫面共用同一份結果
     * （原本每個畫面各自訂閱、各自在主執行緒重算）。沒有畫面在看 5 秒後停止計算。
     */
    private val shareScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    private fun <T> Flow<T>.shared(): Flow<T> = flowOn(kotlinx.coroutines.Dispatchers.Default)
        .shareIn(shareScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    // 只在主要幣別或手續費設定改變時重算（其他設定變動不影響）
    private val baseCurrency = settings.flow.map { it.baseCurrency }.distinctUntilChanged()
    private val feeSettingsFlow = settings.flow.map { it.feeSettings }.distinctUntilChanged()

    /**
     * 往來對象（借貸帳戶）的每一筆轉帳是哪一種往來：依當時的欠款方向判斷，不靠使用者選。
     * 錢付給對方：原本你欠他 → 還款；否則記成借出（店名以「代墊」開頭的是代墊）。
     * 對方付給你：原本他欠你 → 收回；否則是你向他借入。
     */
    val debtMoves: Flow<Map<Long, DebtMove>> = combine(transactions, accounts) { txns, accs ->
        val loans = accs.filter { it.type == AccountType.LOAN }.map { it.id }.toSet()
        if (loans.isEmpty()) return@combine emptyMap()
        val bal = HashMap<Long, Long>()
        accs.filter { it.id in loans }.forEach { bal[it.id] = it.initialBalance }
        val out = HashMap<Long, DebtMove>()
        // 欠款餘額要算進所有影響對象帳戶的紀錄：對方幫你付的支出（帳戶是對方）、記在對方的收入也算，
        // 不然「你欠他」的部分看不到，還他錢會被當成借給他。
        // 同一天內先算支出、代墊，再算雙方之間的給錢，記帳順序不同也能正確判斷是還款還是借出
        fun settleLike(t: TxnEntity) = t.type == TxnType.TRANSFER && !(t.merchant?.startsWith("代墊") == true || t.merchant?.startsWith("代收") == true || t.externalKey?.startsWith("SPLIT:") == true)
        txns.filter { it.status == TxnStatus.CONFIRMED && ((it.toAccountId in loans) xor (it.accountId in loans)) }
            .sortedWith(compareBy({ java.time.Instant.ofEpochMilli(it.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }, { if (settleLike(it)) 1 else 0 }, { it.date }, { it.id }))
            .forEach { t ->
                when (t.type) {
                    TxnType.EXPENSE -> t.accountId?.let { p -> bal[p] = (bal[p] ?: 0L) - t.amount }
                    TxnType.INCOME -> t.accountId?.let { p -> bal[p] = (bal[p] ?: 0L) + t.amount }
                    TxnType.TRANSFER -> if (t.toAccountId in loans) {
                        val p = t.toAccountId!!
                        val before = bal[p] ?: 0L
                        val kind = when {
                            t.merchant?.startsWith("代墊") == true || t.externalKey?.startsWith("SPLIT:") == true -> DebtKind.ADVANCE
                            before < 0 -> DebtKind.REPAY
                            else -> DebtKind.LEND
                        }
                        out[t.id] = DebtMove(kind, p, t.accountId)
                        bal[p] = before + (t.toAmount ?: t.amount)
                    } else {
                        val p = t.accountId!!
                        val before = bal[p] ?: 0L
                        out[t.id] = DebtMove(if (before > 0) DebtKind.COLLECT else DebtKind.BORROW, p, t.toAccountId)
                        bal[p] = before - t.amount
                    }
                }
            }
        out
    }.shared()

    val fx: Flow<FxConverter> = combine(fxRates, baseCurrency) { rates, base ->
        FxConverter(base, rates.associate { it.currency to it.rate })
    }.shared()

    fun transactionsInRange(from: Long, to: Long) = db.txns().observeRange(from, to)
    fun confirmedInRange(from: Long, to: Long) = db.txns().observeConfirmedRange(from, to).shared()
    fun recentConfirmed(limit: Int) = db.txns().observeRecentConfirmed(limit).shared()
    val pendingTransactions: Flow<List<TxnEntity>> = db.txns().observePending().shared()
    suspend fun searchConfirmed(query: String, limit: Int = 200): List<TxnEntity> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return db.txns().searchConfirmed("%$q%", limit)
    }

    // ---------- 餘額與淨資產 ----------

    val balances: Flow<List<AccountBalance>> = combine(accounts, transactions, trades, fx) { accs, txns, trades, fx ->
        computeBalances(accs, txns, trades, fx)
    }.shared()

    internal fun computeBalances(
        accs: List<AccountEntity>, txns: List<TxnEntity>, trades: List<StockTradeEntity>, fx: FxConverter,
    ): List<AccountBalance> {
        val currencyOf = accs.associate { it.id to it.currency }
        val delta = HashMap<Long, Long>()
        // 交易幣別與帳戶幣別不同（例如台幣信用卡刷美金）時，依匯率換算成帳戶幣別
        fun inAcc(amount: Long, cur: String, acc: Long) = fx.convert(amount, cur, currencyOf[acc] ?: cur)
        txns.filter { it.status == TxnStatus.CONFIRMED }.forEach { t ->
            when (t.type) {
                TxnType.EXPENSE -> t.accountId?.let { delta.merge(it, -inAcc(t.amount, t.currency, it), ::sumLong) }
                TxnType.INCOME -> t.accountId?.let { delta.merge(it, inAcc(t.amount, t.currency, it), ::sumLong) }
                TxnType.TRANSFER -> {
                    t.accountId?.let { delta.merge(it, -inAcc(t.amount, t.currency, it), ::sumLong) }
                    t.toAccountId?.let { delta.merge(it, t.toAmount ?: inAcc(t.amount, t.currency, it), ::sumLong) }
                }
            }
        }
        trades.forEach { tr ->
            val acc = tr.cashAccountId ?: return@forEach
            // 美股交割到台幣帳戶等跨幣別情況：依匯率換算成交割帳戶幣別
            val flow = Money.toMinor(StockCalc.cashFlow(tr.toRecord()))
            delta.merge(acc, fx.convert(flow, tr.tradeCurrency, currencyOf[acc] ?: tr.tradeCurrency), ::sumLong)
        }
        return accs.map { AccountBalance(it, it.initialBalance + (delta[it.id] ?: 0)) }
    }

    // 手續費設定變更時也要重算（預估賣出費用）
    val holdings: Flow<List<HoldingView>> = combine(trades, quotes, accounts, feeSettingsFlow) { trades, quotes, accs, fees ->
        buildHoldings(trades, quotes, accs, fees)
    }.shared()

    /** 各證券帳戶的持股（key 為證券帳戶 id，null 表示未指定）。 */
    val holdingsByBroker: Flow<Map<Long?, List<HoldingView>>> = combine(trades, quotes, accounts, feeSettingsFlow) { trades, quotes, accs, fees ->
        // 指定給某一批的股利跟著那一批的證券帳戶
        val brokerOf = trades.associate { it.id to it.brokerAccountId }
        trades.groupBy { t -> t.lotTradeId?.let { brokerOf[it] } ?: t.brokerAccountId }
            .mapValues { (_, list) -> buildHoldings(list, quotes, accs, fees) }
    }.shared()

    private fun buildHoldings(
        trades: List<StockTradeEntity>, quotes: List<QuoteEntity>, accounts: List<AccountEntity>, fees: com.enwei.ledgerly.core.FeeSettings,
    ): List<HoldingView> {
        val quoteMap = quotes.associateBy { it.key }
        val accMap = accounts.associateBy { it.id }
        return trades.groupBy { it.market to it.symbol.uppercase() }.mapNotNull { (key, list) ->
            val book = com.enwei.ledgerly.core.LotCalc.build(list.map { it.toRecord().copy(symbol = key.second) })
            if (list.none { it.side == StockSide.BUY || it.side == StockSide.STOCK_DIVIDEND }) return@mapNotNull null
            val q = quoteMap[quoteKey(key.first, key.second)]
            val broker = list.lastOrNull { it.brokerAccountId != null }?.brokerAccountId?.let { accMap[it] }
            val fs = broker?.feeDiscount?.let { fees.copy(discount = it) } ?: fees
            val price = q?.price
            HoldingView(
                market = key.first,
                symbol = key.second,
                // 台股名稱一律用中文（股票清單 → 紀錄或報價裡的中文名稱），沒有中文才用英文
                name = (if (key.first == Market.TW) com.enwei.ledgerly.net.TwData.nameOf(key.second)
                    ?: (list.map { it.name } + q?.name).firstOrNull { n -> n?.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN } == true }
                    else null) ?: list.firstNotNullOfOrNull { it.name } ?: q?.name,
                currency = list.first().tradeCurrency,
                shares = book.shares,
                avgCost = if (book.shares > 0) book.cost / book.shares else 0.0,
                cost = book.cost,
                price = price,
                previousClose = q?.previousClose,
                realizedPnl = book.realizedPnl,
                dividends = book.dividends,
                estSellCost = price?.let { p -> book.lots.sumOf { it.sellCost(key.first, key.second, p, fs) } } ?: 0.0,
                lots = book.lots,
                lotPnl = price?.let { p -> book.lots.associate { it.tradeId to it.pnl(key.first, key.second, p, fs) } }.orEmpty(),
            )
        }.sortedByDescending { it.marketValue }
    }

    // ---------- 交易 ----------

    suspend fun getTxn(id: Long) = db.txns().get(id)
    suspend fun allTxns() = db.txns().all()

    suspend fun saveTxn(t: TxnEntity): Long {
        val before = if (t.id != 0L) db.txns().get(t.id) else null
        val r = db.txns().upsert(t)
        // 準確度統計（只在本機）：通知記的交易被改了哪一欄
        if (before != null) AutoAccuracy.onEdit(before, t)
        // 交易已經存好了：之後的學習步驟出錯不能讓呼叫端以為沒存成功（否則會重存一筆）
        // 改成代墊（轉給往來對象、名稱「代墊：…」）不是在改店名或分類：不學（否則會把這家店學成「代墊：店名」）
        val toAdvance = t.type == TxnType.TRANSFER && t.merchant?.startsWith("代墊") == true
        if (t.status == TxnStatus.CONFIRMED && !toAdvance) runCatching { learnMerchant(t) }
        if (before?.status == TxnStatus.PENDING && t.status == TxnStatus.CONFIRMED) runCatching { learnFromConfirmed(t) }
        // 通知記的交易被改到別的帳戶：記住通知裡的卡號末四碼屬於這個帳戶，下次同一張卡直接記對
        if (before != null && t.source == TxnSource.NOTIFICATION && t.accountId != null && before.accountId != t.accountId) runCatching { learnCardLast4(t) }
        // 通知記的店名被改掉：記住「通知店名 → 改成的店名」，之後同一家店的通知直接用改過的名字，舊交易一併統一
        if (before != null && t.source == TxnSource.NOTIFICATION && !toAdvance) runCatching { learnMerchantAlias(before.merchant, t.merchant) }
        // 預算跨過 80%／100% 時提醒
        if (before == null || before.status != TxnStatus.CONFIRMED || before.amount != t.amount || before.categoryId != t.categoryId)
            runCatching { checkBudgetAlert(t) }
        return if (t.id == 0L) r else t.id
    }

    /**
     * 只在舊店名本身就指出某一家分店時才學（例如「統康生活超市台北師大店」）：
     * 「全家便利商店」「LINE Pay」這類連鎖總名或支付工具名稱可能是任何一家店，不能一律換成同一個名字。
     */
    private val sharedVenueWords = listOf("百貨", "三越", "微風", "遠百", "SOGO", "sogo", "誠品", "商場", "購物中心", "outlet", "Outlet",
        "車站", "轉運站", "機場", "美食街", "美食廣場", "夜市", "市場", "大樓", "廣場", "園區", "大學", "醫院")

    /** 移除一筆店名對照（設定頁管理用） */
    fun removeMerchantAlias(from: String) = settings.update { it.copy(merchantAlias = it.merchantAlias - from) }

    private suspend fun learnMerchantAlias(old: String?, new: String?) {
        // 舊版解析少了收尾括號的店名（「包子商行(台科大第一餐廳」）先補齊，之後新通知解析出的名稱才對得上
        val from = old?.trim().orEmpty().let { com.enwei.ledgerly.core.NotificationParser.balanceBrackets(it) }; val to = new?.trim().orEmpty()
        if (from.isEmpty() || to.isEmpty() || from == to || weakMerchant(from)) return
        // 「店名(所在地點)」：括號前就是那一家（例如「包子商行(台科大第一餐廳)」），地點即使是餐廳或商場也可以學
        val shopInBrackets = Regex("^([^()（）]{2,})[(（].{2,}[)）]$").find(from)?.groupValues?.get(1)?.trim()
        if (shopInBrackets == null) {
            if (!Regex(".{3,}[^商書飯藥酒]店$|.{3,}分公司$").containsMatchIn(from)) return
            // 百貨、商場、車站、美食街的刷卡名稱是很多專櫃共用的，改其中一筆不代表整個商場都是那家店
            if (sharedVenueWords.any { from.contains(it) }) return
        } else if (sharedVenueWords.any { shopInBrackets.contains(it) } || weakMerchant(shopInBrackets)) return
        settings.update { it.copy(merchantAlias = it.merchantAlias + (from to to)) }
        // 只統一通知記下的同名交易；手動記的交易不動
        db.txns().renameNotificationMerchant(from, to)
    }

    private val last4InText = Regex("(?:末四碼|末4碼|尾號|末碼|後四碼|卡號末四碼|末五碼|末5碼)\\s*[:：]?\\s*\\*{0,4}(\\d{4,5})")

    /**
     * 從使用者的修正學習「卡號末四碼 → 帳戶」：通知原文只出現一組末四碼、還沒有帳戶登記這組號碼、
     * 而且改到的帳戶（銀行或信用卡）還沒有末四碼時，才把它記到該帳戶。不同的人、不同的卡都適用，不用事先設定。
     */
    private suspend fun learnCardLast4(t: TxnEntity) {
        val l4 = last4InText.findAll(t.rawText.orEmpty()).map { it.groupValues[1].takeLast(4) }.distinct().toList().singleOrNull() ?: return
        val accounts = db.accounts().all()
        if (accounts.any { it.cardLast4 == l4 }) return
        val acc = accounts.firstOrNull { it.id == t.accountId } ?: return
        if (!acc.cardLast4.isNullOrBlank() || acc.type !in setOf(AccountType.BANK, AccountType.CREDIT_CARD)) return
        db.accounts().upsert(acc.copy(cardLast4 = l4))
    }

    /**
     * 這筆交易另記的手續費：新記的用 externalKey「FEE:主交易 id」連起來；
     * 舊資料沒有標記，找同一時間、同帳戶、名稱是手續費的支出。
     */
    suspend fun feeOf(t: TxnEntity): TxnEntity? {
        if (t.id == 0L || (t.type != TxnType.EXPENSE && t.type != TxnType.TRANSFER)) return null
        // 代墊（轉給往來對象）本身沒有手續費：不能用時間比對把主支出的手續費認成它的（刪代墊時會連手續費一起刪）
        if (t.externalKey?.startsWith("SPLIT:") == true || t.externalKey?.startsWith("ADV:") == true) return null
        db.txns().byExternalKey("FEE:${t.id}")?.let { return it }
        return db.txns().between(t.date, t.date).firstOrNull {
            it.id != t.id && it.type == TxnType.EXPENSE && it.accountId == t.accountId && it.date == t.date &&
                (it.merchant == "轉帳手續費" || it.merchant?.endsWith("手續費") == true)
        }
    }

    /**
     * 存主交易的手續費：有填就新增或更新（同一筆主交易只會有一筆手續費，不會重複），
     * 清空就刪掉原本那筆。
     */
    suspend fun saveFeeFor(main: TxnEntity, mainId: Long, fee: Long?, categoryId: Long?) {
        val existing = feeOf(main.copy(id = mainId))
        if (fee == null || fee <= 0) { existing?.let { db.txns().delete(it.id) }; return }
        saveTxn(TxnEntity(
            id = existing?.id ?: 0L, type = TxnType.EXPENSE, amount = fee, currency = main.currency, accountId = main.accountId,
            categoryId = existing?.categoryId ?: categoryId,
            merchant = if (main.type == TxnType.TRANSFER) "轉帳手續費" else listOfNotNull(main.merchant?.takeIf { it.isNotBlank() }, "手續費").joinToString(" "),
            date = main.date, source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED, externalKey = "FEE:$mainId",
        ))
    }

    /** 刪主交易時一起刪掉的手續費（復原時一起還原） */
    private val cascadedFees = java.util.concurrent.ConcurrentHashMap<Long, TxnEntity>()
    private val cascadedSplits = java.util.concurrent.ConcurrentHashMap<Long, List<TxnEntity>>()

    suspend fun deleteTxn(id: Long) {
        val t = db.txns().get(id)
        val sibling = t?.takeIf { it.externalKey?.startsWith("ADV:") == true }?.let { s -> splitGroupOf(s).firstOrNull { it.id != id } }
        val parentId = t?.let { splitParent(it) }?.id
        // 只刪掉分帳裡的一筆代墊（他不欠你了）：那份錢還是你付的，加回主支出，帳戶餘額才不會少算
        t?.let { s -> splitParent(s) }?.let { parent -> db.txns().upsert(parent.copy(amount = parent.amount + t.amount)) }
        // 主交易刪掉，另記的手續費也一起刪（不留下孤兒）
        t?.let { main -> feeOf(main)?.let { fee -> db.txns().delete(fee.id); cascadedFees[id] = fee } }
        // 代墊的部分也一起刪（復原時一起還原）
        t?.let { main -> splitsOf(main).takeIf { it.isNotEmpty() }?.let { l -> l.forEach { db.txns().delete(it.id) }; cascadedSplits[id] = l } }
        db.txns().delete(id)
        // 刪完再告訴好友：整筆刪掉就撤回，只刪其中一位就更新剩下的
        when {
            parentId != null -> Friends.afterSave(parentId)
            sibling != null -> { Friends.moveBinding(id, sibling.id); Friends.afterSave(sibling.id) }
            else -> Friends.afterDelete(listOf(id))
        }
        if (t != null && t.source == TxnSource.NOTIFICATION) {
            AutoAccuracy.onDelete(t)
            // 通知紀錄保留這則通知，標成「已刪除」，之後還看得到、可以重新記帳
            runCatching { db.notificationLog().setResultForTxn(id, if (t.status == TxnStatus.PENDING) "DISMISSED" else "DELETED") }
        }
    }

    /** 復原剛刪除的交易（保留原本的 id，通知紀錄等關聯不會斷） */
    suspend fun restoreTxn(t: TxnEntity) {
        // 復原單獨刪掉的代墊：從主支出扣回那份
        splitParent(t)?.let { parent -> db.txns().upsert(parent.copy(amount = (parent.amount - t.amount).coerceAtLeast(0))) }
        db.txns().upsert(t)
        cascadedFees.remove(t.id)?.let { db.txns().upsert(it) }
        cascadedSplits.remove(t.id)?.forEach { db.txns().upsert(it) }
        Friends.afterRestore(splitGroupOf(t).map { it.id })
        if (t.source == TxnSource.NOTIFICATION) {
            AutoAccuracy.onRestore(t)
            runCatching { db.notificationLog().setResultForTxn(t.id, "RECORDED") }
        }
    }

    /** 刪除整組分帳（包含主支出/收入與全部關聯代墊/代收），回傳刪除的整組清單供復原。 */
    suspend fun deleteSplitGroup(id: Long): List<TxnEntity> {
        val t = db.txns().get(id) ?: return emptyList()
        val group = splitGroupOf(t)
        if (group.size <= 1) {
            deleteTxn(id)
            return listOf(t)
        }
        db.withTransaction {
            group.forEach { row ->
                feeOf(row)?.let { fee -> db.txns().delete(fee.id); cascadedFees[row.id] = fee }
                db.txns().delete(row.id)
                if (row.source == TxnSource.NOTIFICATION) {
                    AutoAccuracy.onDelete(row)
                    runCatching { db.notificationLog().setResultForTxn(row.id, if (row.status == TxnStatus.PENDING) "DISMISSED" else "DELETED") }
                }
            }
        }
        Friends.afterDelete(group.map { it.id })
        return group
    }

    /** 復原整組刪除（分帳或批次刪除）：直接還原每筆原本的金額與關聯，不扣減主支出。 */
    suspend fun restoreGroup(list: List<TxnEntity>) {
        if (list.isEmpty()) return
        db.withTransaction {
            list.forEach { row ->
                db.txns().upsert(row)
                cascadedFees.remove(row.id)?.let { db.txns().upsert(it) }
                cascadedSplits.remove(row.id)?.forEach { db.txns().upsert(it) }
                if (row.source == TxnSource.NOTIFICATION) {
                    AutoAccuracy.onRestore(row)
                    runCatching { db.notificationLog().setResultForTxn(row.id, "RECORDED") }
                }
            }
        }
        Friends.afterRestore(list.map { it.id })
    }

    /** 最近 90 天最常用的分類（通知上的一鍵分類按鈕用）。 */
    suspend fun frequentCategories(type: TxnType, limit: Int, exclude: Long?): List<CategoryEntity> {
        val since = System.currentTimeMillis() - 90L * 24 * 3600 * 1000
        val cats = db.categories().all().filter { it.kind == type && !it.archived }.associateBy { it.id }
        val counted = db.txns().all().filter { it.type == type && it.date >= since && it.categoryId != null }
            .groupingBy { it.categoryId!! }.eachCount()
        return counted.entries.sortedByDescending { it.value }.mapNotNull { cats[it.key] }
            .filter { it.id != exclude }.let { list -> (list + cats.values.filter { it.parentId == null && it.id != exclude }).distinctBy { it.id } }
            .take(limit)
    }

    /** 從通知上改分類／加說明：更新交易並記住商家分類。 */
    suspend fun quickUpdateTxn(id: Long, categoryId: Long? = null, note: String? = null) {
        val t = db.txns().get(id) ?: return
        val u = t.copy(
            categoryId = categoryId ?: t.categoryId,
            note = note?.trim()?.takeIf { it.isNotEmpty() }?.let { n -> listOfNotNull(t.note?.takeIf { it.isNotBlank() }, n).joinToString("　") } ?: t.note,
            // 沒有帳戶的交易不能直接確認（和待確認畫面的規則一致），只補上分類
            status = if (categoryId != null && (t.accountId != null || t.type == TxnType.TRANSFER && t.toAccountId != null)) TxnStatus.CONFIRMED else t.status,
        )
        // 走 saveTxn：學習商家分類與通知格式、檢查預算，和在記帳畫面儲存一樣
        saveTxn(u)
    }

    /** 被隱藏的通知補上金額：有帳戶就直接確認，沒有帳戶則留在待確認等使用者選帳戶 */
    suspend fun confirmHidden(txnId: Long, amountMinor: Long) {
        val t = getTxn(txnId) ?: return
        if (amountMinor <= 0) return
        saveTxn(t.copy(amount = amountMinor, note = null,
            status = if (com.enwei.ledgerly.core.HiddenNotice.canConfirm(amountMinor, t.accountId != null)) TxnStatus.CONFIRMED else TxnStatus.PENDING))
    }

    suspend fun confirmAllPending() {
        db.withTransaction {
            // 金額還是 0 的（被隱藏的通知，等使用者補金額）不一起確認
            db.txns().all().filter { it.status == TxnStatus.PENDING && it.amount > 0 }.forEach {
                db.txns().upsert(it.copy(status = TxnStatus.CONFIRMED))
                learnMerchant(it)
                if (it.type == TxnType.EXPENSE) runCatching { checkBudgetAlert(it.copy(status = TxnStatus.CONFIRMED)) }
            }
        }
        db.txns().all().filter { it.source == TxnSource.NOTIFICATION && it.rawText?.contains(AI_TAG) == true && it.status == TxnStatus.CONFIRMED }
            .forEach { learnFromConfirmed(it) }
    }

    private suspend fun learnMerchant(t: TxnEntity) {
        val merchant = t.merchant?.trim()?.takeIf { it.length >= 2 && !CategoryGuesser.isGenericMerchant(it) } ?: return
        val cat = t.categoryId ?: return
        if (t.type == TxnType.TRANSFER) return
        db.rules().upsert(MerchantRuleEntity(merchant, cat))
    }

    suspend fun deleteRule(keyword: String) = db.rules().delete(keyword)

    /** 把某個店名的所有交易改成正確的店名（店家搜尋選了正確的店時用），學過的分類規則一起搬過去 */
    suspend fun renameMerchant(from: String, to: String): Int {
        val f = from.trim(); val t = to.trim()
        if (f.isEmpty() || t.isEmpty() || f == t) return 0
        val n = db.txns().renameMerchant(f, t)
        db.rules().all().firstOrNull { it.keyword == f }?.let { r -> db.rules().delete(f); db.rules().upsert(r.copy(keyword = t)) }
        return n
    }

    /** 只改這幾筆交易的店名（同一個連鎖店名的交易可能在不同分店） */
    suspend fun setMerchant(ids: List<Long>, to: String): Int =
        if (ids.isEmpty() || to.isBlank()) 0 else db.txns().setMerchant(ids, to.trim())

    /** 已學習的商家規則只留目前交易裡還有的店名（改名、刪掉的舊店名一併清掉）。回傳清掉幾個。 */
    suspend fun pruneRules(): Int {
        val names = db.txns().all().mapNotNull { it.merchant?.trim()?.lowercase()?.takeIf { m -> m.isNotEmpty() } }.toSet()
        val stale = db.rules().all().filter { it.keyword.trim().lowercase() !in names }
        stale.forEach { db.rules().delete(it.keyword) }
        return stale.size
    }

    /** 解析通知：使用者教過的格式 → 伺服器格式庫 → 內建規則（沒有快取時等同只用內建規則）。 */
    internal fun parseNotice(learned: LearnedSource?, pkg: String, title: String?, text: String?): com.enwei.ledgerly.core.ParsedTransaction? =
        learned?.parse(title, text)
            ?: com.enwei.ledgerly.core.NotifyRules.parse(ServerRules.rules, pkg, title, text)
            ?: NotificationParser.parse(title, text)

    /** 自動分類（含子分類）：商家規則 → 過去紀錄 → 內建關鍵字 → 同金額固定支出，詳見 [CategorySuggester]。 */
    suspend fun suggestCategory(merchant: String?, type: TxnType, at: Long, amountMinor: Long = 0, accountId: Long? = null): CategorySuggester.Suggestion? {
        if (type == TxnType.TRANSFER) return null
        val cats = db.categories().all().filter { it.kind == type && !it.archived }
            .map { CategorySuggester.Cat(it.id, it.name, it.parentId) }
        if (cats.isEmpty()) return null
        val rules = db.rules().all().associate { it.keyword to it.categoryId }
        // 只看近兩年的紀錄（分類習慣會變，也不必每筆通知都讀整張交易表）
        val history = db.txns().between(at - 730L * 86_400_000, at + 86_400_000)
            .filter { it.type == type && it.categoryId != null && it.status == TxnStatus.CONFIRMED }
            .map { CategorySuggester.Past(it.merchant ?: it.note, it.categoryId!!, it.date.toLocalDateTime(), it.amount, it.accountId) }
        return CategorySuggester.suggest(merchant, at.toLocalDateTime(), cats, rules, history, amountMinor, accountId, dict = ServerRules.merchants)
    }

    // ---------- 整理「不明」 ----------

    /** 沒有分類或分類為「不明」的已確認收支。 */
    private fun isUnknown(t: TxnEntity, cats: Map<Long, CategoryEntity>): Boolean =
        t.type != TxnType.TRANSFER && t.status == TxnStatus.CONFIRMED && (t.categoryId == null || cats[t.categoryId]?.name == "不明")

    /** 還沒請 AI 看過的「不明」交易數。 */
    /** 計算量大的查詢都在背景執行緒做，畫面不會卡。 */
    suspend fun unknownCount(): Int = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { unknownCountImpl() }

    private suspend fun unknownCountImpl(): Int {
        val cats = db.categories().all().associateBy { it.id }
        val aiOn = com.enwei.ledgerly.net.GroqAi.enabled
        val asked = settings.value.aiSuggestions.filter { com.enwei.ledgerly.core.LocalSort.countsAsAsked(it.reason, aiOn) }.map { it.txnId }.toSet()
        return db.txns().all().count { isUnknown(it, cats) && it.id !in asked }
    }

    /**
     * 整理「不明」交易：有開 AI 且有金鑰時請 AI 判斷；否則在手機上依商家規則、過去紀錄與商家字典推測。
     * 結果都放進待確認的建議分類（不會直接修改交易）；推測不出來的記為略過，下次不再重複看。
     */
    suspend fun sortUnknown(onProgress: suspend (done: Int, total: Int) -> Unit = { _, _ -> }): Int {
        val s = settings.value
        if (com.enwei.ledgerly.core.LocalSort.useAi(s.aiEnabled, s.hasAiKey)) return aiSortUnknown(onProgress)
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val cats = db.categories().all().associateBy { it.id }
            val asked = settings.value.aiSuggestions.map { it.txnId }.toSet()
            val targets = db.txns().all().filter { isUnknown(it, cats) && it.id !in asked }
            onProgress(0, targets.size)
            val add = ArrayList<AiSuggestion>()
            val skipped = ArrayList<AiSuggestion>()
            targets.forEachIndexed { i, t ->
                val sg = suggestCategory(t.merchant ?: t.note, t.type, t.date, t.amount, t.accountId)
                    ?.takeIf { it.categoryId != t.categoryId && cats[it.categoryId]?.name != "不明" }
                if (sg != null) add += AiSuggestion(t.id, sg.categoryId, sg.reason)
                else skipped += AiSuggestion(t.id, -1, com.enwei.ledgerly.core.LocalSort.SKIP, rejected = true)
                if ((i + 1) % 20 == 0) onProgress(i + 1, targets.size)
            }
            settings.update { st -> st.copy(aiSuggestions = st.aiSuggestions + add + skipped) }
            onProgress(targets.size, targets.size)
            add.size
        }
    }

    /**
     * 請 AI 幫「不明」交易挑分類，結果放進待確認的「AI 建議分類」（不會直接修改交易）。
     * 每次送約 8 筆，附上這個人在類似情境（同帳戶、金額相近、時段相近）過去常用的分類當參考。
     */
    suspend fun aiSortUnknown(onProgress: suspend (done: Int, total: Int) -> Unit = { _, _ -> }): Int {
        if (!com.enwei.ledgerly.net.GroqAi.enabled) return 0
        val catsAll = db.categories().all()
        val cats = catsAll.associateBy { it.id }
        fun path(id: Long) = cats[id]?.let { c -> c.parentId?.let { cats[it]?.name + " / " } .orEmpty() + c.name } ?: "?"
        val accounts = db.accounts().all().associateBy { it.id }
        val all = db.txns().all()
        // 手機上推測不出來的，開了 AI 之後仍交給 AI 看
        val asked = settings.value.aiSuggestions.filter { com.enwei.ledgerly.core.LocalSort.countsAsAsked(it.reason, aiOn = true) }.map { it.txnId }.toSet()
        val targets = all.filter { isUnknown(it, cats) && it.id !in asked }
        val known = all.filter { it.status == TxnStatus.CONFIRMED && it.type != TxnType.TRANSFER && it.categoryId != null && !isUnknown(it, cats) }
        val zone = ZoneId.systemDefault()
        fun at(t: TxnEntity) = java.time.Instant.ofEpochMilli(t.date).atZone(zone).toLocalDateTime()
        var created = 0
        var done = 0
        onProgress(0, targets.size)
        for (type in listOf(TxnType.EXPENSE, TxnType.INCOME)) {
            val choices = catsAll.filter { it.kind == type && !it.archived && it.name != "不明" && it.name != "對帳調整" && catsAll.none { c -> c.parentId == it.id } }
                .map { it.id to path(it.id) }
            if (choices.isEmpty()) continue
            val big = com.enwei.ledgerly.net.GroqAi.bigContext(com.enwei.ledgerly.net.GroqAi.AiTask.UNKNOWN)
            for (chunk in targets.filter { it.type == type }.chunked(if (big) 60 else 8)) {
                val items = chunk.map { t ->
                    val time = at(t)
                    val similar = known.filter { k ->
                        k.type == type && k.accountId == t.accountId && k.amount in (t.amount * 7 / 10)..(t.amount * 13 / 10)
                    }
                    val near = similar.filter { kotlin.math.abs(at(it).hour - time.hour) <= 2 }.ifEmpty { similar }
                    val hints = near.groupingBy { path(it.categoryId!!) }.eachCount().entries.sortedByDescending { it.value }.take(3)
                        .joinToString("、") { "${it.key}×${it.value}" }
                    val desc = "${time.toLocalDate()} 週${Recurrence.weekdayName(time.dayOfWeek)} ${"%02d:%02d".format(time.hour, time.minute)}｜" +
                        "${type.label} ${Money.format(t.amount, t.currency)}｜帳戶：${accounts[t.accountId]?.name ?: "未指定"}" +
                        listOfNotNull(t.merchant?.takeIf { it.isNotBlank() }, t.note?.takeIf { it.isNotBlank() }).joinToString("，").let { if (it.isEmpty()) "" else "｜說明：$it" }
                    com.enwei.ledgerly.net.GroqAi.Unsorted(t.id, desc, hints)
                }
                val res = com.enwei.ledgerly.net.GroqAi.suggestCategories(items, choices)
                val add = res.map { (id, v) -> AiSuggestion(id, v.first, v.second) }
                // 判斷不出來的也記下（標為略過），避免下次重複詢問
                val skipped = chunk.filter { it.id !in res }.map { AiSuggestion(it.id, -1, "AI 判斷不出來", rejected = true) }
                if (res.isNotEmpty() || com.enwei.ledgerly.net.GroqAi.lastError == null) {
                    // 手機上推測不出來的舊紀錄由 AI 的結果取代，同一筆不會出現兩次
                    val ids = chunk.map { it.id }.toSet()
                    settings.update { st -> st.copy(aiSuggestions = st.aiSuggestions.filterNot { it.txnId in ids && it.reason == com.enwei.ledgerly.core.LocalSort.SKIP } + add + skipped) }
                }
                created += add.size
                done += chunk.size
                onProgress(done, targets.size)
                // 免費方案每分鐘有請求次數上限
                kotlinx.coroutines.delay(if (big) 6000 else 2500)
            }
        }
        return created
    }

    // ---------- 可能重複的交易 ----------

    /** 一組可能重複的交易：[keep] 為合併時保留的那筆（帳戶以通知為準）。 */
    data class DupPair(val keep: TxnEntity, val drop: TxnEntity) {
        val key: String get() = "${minOf(keep.id, drop.id)}-${maxOf(keep.id, drop.id)}"
    }

    /**
     * 找出近 [days] 天可能重複記的交易：依 [DupRule]（每個來源各數一次）判斷，不使用 AI。
     * 標記過「不是重複」的不再列出；保留的一筆為通知 > 手動 > 錢包畫面。
     */
    suspend fun findDuplicates(days: Long = 90): List<DupPair> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { findDuplicatesImpl(days) }

    private suspend fun findDuplicatesImpl(days: Long): List<DupPair> {
        val since = System.currentTimeMillis() - days * 86_400_000
        val seen = seenBetween(since, Long.MAX_VALUE)
        val byId = db.txns().between(since, Long.MAX_VALUE).associateBy { it.id }
        fun rank(t: TxnEntity) = when (t.source) { TxnSource.NOTIFICATION -> 0; TxnSource.MANUAL -> 1; TxnSource.SCREEN -> 2; else -> 3 }
        return DupRule.candidates(seen, settings.value.dupDismissed).mapNotNull { (x, y) ->
            val a = byId[x] ?: return@mapNotNull null
            val b = byId[y] ?: return@mapNotNull null
            if (rank(a) <= rank(b)) DupPair(a, b) else DupPair(b, a)
        }.sortedByDescending { it.keep.date }
    }

    /** 合併：保留一筆，套用較好的名稱與分類，刪掉另一筆。 */
    suspend fun mergeDuplicate(p: DupPair, name: String? = null, categoryId: Long? = null) {
        val keep = db.txns().get(p.keep.id) ?: return
        val drop = db.txns().get(p.drop.id)
        val merchant = name ?: if (weakMerchant(keep.merchant) && drop != null && !weakMerchant(drop.merchant)) drop.merchant else keep.merchant
        db.txns().upsert(
            keep.copy(
                merchant = merchant, categoryId = categoryId ?: keep.categoryId ?: drop?.categoryId,
                note = keep.note ?: drop?.note,
                rawText = listOfNotNull(keep.rawText, drop?.rawText).joinToString("\n—\n").ifEmpty { null },
            ),
        )
        if (drop != null) db.txns().delete(drop.id)
    }

    fun dismissDuplicate(p: DupPair) = settings.update { it.copy(dupDismissed = it.dupDismissed + p.key) }

    /**
     * 確認一筆 AI 判讀的通知交易後，自動學會這種通知的格式（同「教它辨識」），之後由規則直接辨識、不再呼叫 AI。
     * 只在規則讀得出同樣的金額時才學，確保學到的格式真的能用。
     */
    private suspend fun learnFromConfirmed(t: TxnEntity) {
        val s = settings.value
        if (!s.aiAutoTidy || t.source != TxnSource.NOTIFICATION || t.rawText?.contains(AI_TAG) != true) return
        val entry = db.notificationLog().all().lastOrNull { it.txnId == t.id && it.packageName != SCREEN_LOG_PKG } ?: return
        val raw = listOfNotNull(entry.title, entry.text).joinToString(" ")
        if (NotificationParser.findAmount(NotificationParser.clean(raw))?.first != t.amount) return
        val key = learnKey(entry.title, entry.text)
        if (key.isBlank()) return
        if (s.learnedSources.any { it.pkg == entry.packageName && it.title == key }) return
        val src = sourceBank(entry.packageName, entry.title)
        val learned = when (t.type) {
            TxnType.EXPENSE -> LearnedSource(entry.packageName, key, income = false, accountId = t.accountId)
            TxnType.INCOME -> LearnedSource(entry.packageName, key, income = true, accountId = t.accountId)
            TxnType.TRANSFER -> {
                // 通知來自轉入端的銀行時是「轉入」，否則當成「轉出」
                val inbound = src != null && t.toAccountId?.let { id -> db.accounts().get(id)?.let { BankDirectory.matches(src, it.name) } } == true
                if (inbound) LearnedSource(entry.packageName, key, income = true, accountId = t.toAccountId, kind = "TRANSFER_IN", toAccountId = t.accountId)
                else LearnedSource(entry.packageName, key, income = false, accountId = t.accountId, kind = "TRANSFER_OUT", toAccountId = t.toAccountId)
            }
        }
        val msg = "已保存本機通知辨識偏好（${learned.label}）"
        settings.update { it.copy(learnedSources = it.learnedSources + learned, aiTidyLog = (listOf(msg) + it.aiTidyLog).take(30)) }
        // 學會之後把 AI 標記拿掉，這筆就和規則辨識的一樣
        db.txns().get(t.id)?.let { cur -> db.txns().upsert(cur.copy(rawText = cur.rawText?.replace("\n$AI_TAG", "")?.replace(AI_TAG, ""))) }
    }

    /** 接受 AI 建議：套用分類。 */
    suspend fun acceptAiSuggestion(sg: AiSuggestion) {
        db.txns().get(sg.txnId)?.let { t -> if (db.categories().all().any { it.id == sg.categoryId }) saveTxn(t.copy(categoryId = sg.categoryId)) }
        settings.update { st -> st.copy(aiSuggestions = st.aiSuggestions.map { if (it.txnId == sg.txnId) it.copy(rejected = true, reason = "已套用") else it }) }
    }

    /** 略過 AI 建議：維持原分類，不再詢問。 */
    fun rejectAiSuggestion(sg: AiSuggestion) {
        settings.update { st -> st.copy(aiSuggestions = st.aiSuggestions.map { if (it.txnId == sg.txnId) it.copy(rejected = true) else it }) }
    }

    /** 分類的完整名稱（大分類 / 子分類）。 */
    suspend fun categoryPath(id: Long): String? {
        val all = db.categories().all()
        val c = all.find { it.id == id } ?: return null
        return c.parentId?.let { pid -> all.find { it.id == pid }?.let { "${it.name} / ${c.name}" } } ?: c.name
    }

    internal fun Long.toLocalDateTime(): java.time.LocalDateTime =
        java.time.Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

    // ---------- 帳戶 / 分類 ----------

    suspend fun saveAccount(a: AccountEntity): Long {
        val r = db.accounts().upsert(a)
        return if (a.id == 0L) r else a.id
    }

    suspend fun reorderAccounts(list: List<AccountEntity>) = db.withTransaction {
        list.forEachIndexed { i, a -> if (a.sortOrder != i) db.accounts().upsert(a.copy(sortOrder = i)) }
    }

    /**
     * 執行巨集：依序記下每一步（支出有往來對象時一起記代墊）。[base] 是通知記帳時已判讀出的交易，
     * 套用在金額相同的那一步（用通知的日期、帳戶與原文）；其他步驟用同一個時間。回傳記下的主交易 id（復原用）。
     */
    suspend fun runMacro(m: TxnMacro, base: TxnEntity? = null): List<Long> {
        val now = base?.date ?: System.currentTimeMillis()
        // 通知命中的那一步：金額相同、收支方向也要相同（支出通知不會套到收入步驟）
        val hit = base?.let { b -> m.allSteps().indexOfFirst { it.amount == b.amount && (it.type == "INCOME") == (b.type == TxnType.INCOME) } } ?: -1
        return m.allSteps().mapIndexed { i, st ->
            val type = runCatching { TxnType.valueOf(st.type) }.getOrDefault(TxnType.EXPENSE)
            val t0 = if (i == hit && base != null) base else TxnEntity(
                type = type, amount = st.amount, currency = st.currency.ifBlank { settings.value.baseCurrency }, accountId = st.accountId,
                date = now, source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED,
            )
            val t = t0.copy(
                type = type, amount = st.amount,
                accountId = (if (i == hit) base?.accountId else null) ?: st.accountId,
                toAccountId = if (type == TxnType.TRANSFER) st.toAccountId else null,
                categoryId = if (type == TxnType.TRANSFER) null else st.categoryId,
                merchant = st.merchant.ifBlank { m.name },
                status = TxnStatus.CONFIRMED,
            )
            if (type == TxnType.EXPENSE && st.shares.isNotEmpty()) saveWithSplits(t, st.shares.map { it.personId to it.amount }) else saveTxn(t)
        }
    }

    /** 往來對象的摘要：對方欠我、我欠對方的合計（基準幣別）。 */
    data class DebtSummary(val owedToMe: Long, val iOwe: Long, val people: Int)

    suspend fun deleteAccount(a: AccountEntity) {
        db.withTransaction {
            db.txns().detachAccount(a.id)
            db.txns().detachToAccount(a.id)
            db.stocks().detachCash(a.id)
            db.stocks().detachBroker(a.id)
            db.accounts().detachAutopay(a.id)
            db.accounts().detachLinked(a.id)
            db.recurring().detachAccount(a.id)
            db.accounts().delete(a)
        }
        settings.value.loans[a.id]?.recurringId?.let { db.recurring().delete(it) }
        settings.update { s ->
            s.copy(
                defaultAccountId = s.defaultAccountId.takeIf { it != a.id },
                notifAccountMap = s.notifAccountMap.filterValues { it != a.id },
                cashCounts = s.cashCounts - a.id,
                cardShift = s.cardShift - a.id,
                cardBank = s.cardBank - a.id,
                cardDueOffset = s.cardDueOffset - a.id,
                brokerRebates = s.brokerRebates - a.id,
                loans = s.loans - a.id,
                learnedSources = s.learnedSources.map { if (it.accountId == a.id) it.copy(accountId = null) else it },
            )
        }
    }

    suspend fun saveCategory(c: CategoryEntity) = db.categories().upsert(c)

    /** 依序寫回排序。 */
    suspend fun reorderCategories(list: List<CategoryEntity>) = db.withTransaction {
        list.forEachIndexed { i, c -> if (c.sortOrder != i) db.categories().upsert(c.copy(sortOrder = i)) }
    }

    /**
     * 刪除分類：子分類的交易併入所屬大分類；大分類連同子分類刪除，交易變成未分類。
     */
    suspend fun deleteCategory(c: CategoryEntity) {
        val ids = listOf(c.id) + db.categories().all().filter { it.parentId == c.id }.map { it.id }
        val target = c.parentId
        db.withTransaction {
            ids.forEach { id ->
                db.categories().reassignTxns(id, target)
                db.categories().reassignRecurring(id, target)
                db.categories().deleteRules(id)
                db.categories().delete(id)
            }
        }
        settings.update { s ->
            s.copy(
                budgets = s.budgets - ids.toSet(),
                bookmarks = s.bookmarks.map { if (it.categoryId in ids) it.copy(categoryId = target) else it },
            )
        }
    }

    suspend fun ensureSeedData() {
        if (db.categories().count() > 0) {
            addDefaultSubsToFlatSeed()
            return
        }
        // 基礎分類（主分類＋子分類），依手機語言建立；詳見 DefaultCategories
        db.withTransaction {
            // App 和背景工作可能同時第一次啟動：進到交易裡再確認一次，才不會建出兩份
            if (db.categories().count() > 0) return@withTransaction
            for ((kind, mains) in listOf(TxnType.EXPENSE to DefaultCategories.expense(), TxnType.INCOME to DefaultCategories.income())) {
                mains.forEachIndexed { i, m ->
                    val pid = db.categories().upsert(CategoryEntity(name = m.name, kind = kind, icon = "", sortOrder = i))
                    m.subs.forEachIndexed { j, sub ->
                        db.categories().upsert(CategoryEntity(name = sub, kind = kind, icon = "", sortOrder = j, parentId = pid))
                    }
                }
            }
        }
        // 不再自動建立預設帳戶（避免重新安裝後匯入資料時多出「現金」「銀行帳戶」）
        if (!settings.value.seedCleaned) {
            removeUnusedSeedAccounts()
            settings.update { it.copy(seedCleaned = true) }
        }
    }

    /**
     * 舊版第一次安裝只建了一排主分類、沒有子分類。若整個帳本還沒有任何子分類，
     * 就把預設子分類補到同名的主分類底下（只做一次；使用者自己建過子分類的不動）。
     */
    private suspend fun addDefaultSubsToFlatSeed() {
        if (settings.value.defaultSubsSeeded) return
        val all = db.categories().all()
        if (all.none { it.parentId != null }) {
            db.withTransaction {
                for ((kind, mains) in listOf(TxnType.EXPENSE to DefaultCategories.expense(), TxnType.INCOME to DefaultCategories.income())) {
                    mains.forEach { m ->
                        val parent = all.firstOrNull { it.parentId == null && it.kind == kind && it.name == m.name } ?: return@forEach
                        m.subs.forEachIndexed { j, sub ->
                            db.categories().upsert(CategoryEntity(name = sub, kind = kind, icon = "", sortOrder = j, parentId = parent.id))
                        }
                    }
                }
            }
        }
        settings.update { it.copy(defaultSubsSeeded = true) }
    }

    /**
     * 清掉舊版自動建立、從未使用的「現金」「銀行帳戶」：餘額 0、沒有任何交易、股票、週期或連結，
     * 而且還有其他帳戶時才刪除。
     */
    private suspend fun removeUnusedSeedAccounts() {
        val accounts = db.accounts().all()
        val txns = db.txns().all()
        val trades = db.stocks().allTrades()
        val recurring = db.recurring().all()
        val candidates = accounts.filter { a ->
            (a.name == "現金" && a.type == AccountType.CASH || a.name == "銀行帳戶" && a.type == AccountType.BANK) &&
                a.initialBalance == 0L &&
                txns.none { it.accountId == a.id || it.toAccountId == a.id } &&
                trades.none { it.cashAccountId == a.id || it.brokerAccountId == a.id } &&
                recurring.none { it.accountId == a.id || it.toAccountId == a.id } &&
                accounts.none { it.autopayFromId == a.id || it.linkedAccountId == a.id }
        }
        if (candidates.isEmpty() || accounts.size - candidates.size < 1) return
        candidates.forEach { deleteAccount(it) }
        // 預設帳戶被刪掉時改用第一個現金帳戶
        if (settings.value.defaultAccountId == null) {
            db.accounts().all().firstOrNull { it.type == AccountType.CASH && !it.archived }?.let { c ->
                settings.update { it.copy(defaultAccountId = c.id) }
            }
        }
    }

    // ---------- 通知自動記帳 ----------

    fun isRedacted(text: String?): Boolean = text != null &&
        (text.contains("notification content hidden", ignoreCase = true) || (text.contains("敏感") && text.contains("隱藏")))

    /** 一則通知在測試頁的試算結果。 */
    data class NotePreview(val pkg: String, val title: String?, val text: String?, val postedAt: Long)
    data class NotificationInput(val pkg: String, val title: String?, val text: String?, val postedAt: Long)

    internal val ingestLock = kotlinx.coroutines.sync.Mutex()
    @Volatile internal var lastLogPrune = 0L

    internal val knownCurrencies = setOf("TWD", "USD", "JPY", "EUR", "HKD", "CNY", "KRW", "GBP", "SGD", "AUD", "CAD", "THB", "MYR")
    /** 錢包畫面讀取結果（測試模式時 created 為「會新增」的筆數）。 */
    data class ScreenIngestResult(
        val wallet: String?, val total: Int, val tooOld: Int, val existing: Int, val created: Int, val since: LocalDate,
        /** 和已記的交易（通知、手動）合併、補上商家名稱的筆數 */
        val merged: Int = 0,
        /** 每一筆的處理結果（測試頁顯示） */
        val details: List<String> = emptyList(),
    )

    /** 對帳：輸入帳戶實際餘額，差額記成一筆調整交易（適用於沒有通知的電子錢包）。 */
    suspend fun reconcile(account: AccountEntity, currentBalance: Long, actual: Long, categoryId: Long?): Long? {
        val diff = actual - currentBalance
        if (diff == 0L) return null
        return db.txns().insert(
            TxnEntity(
                type = if (diff < 0) TxnType.EXPENSE else TxnType.INCOME, amount = kotlin.math.abs(diff), currency = account.currency,
                accountId = account.id, categoryId = categoryId, merchant = "餘額調整（對帳）",
                note = "對帳：記錄餘額 ${Money.format(currentBalance)} → 實際 ${Money.format(actual)}",
                date = System.currentTimeMillis(), source = TxnSource.MANUAL,
            ),
        )
    }

    /** 一個月的月退：交易筆數、實收手續費、估算退佣、退款日，以及已入帳的那筆（若有）。 */
    data class RebateMonth(
        val month: java.time.YearMonth, val trades: Int, val paidFee: Double, val rebate: Double, val payDate: LocalDate, val booked: TxnEntity?,
    )


    internal val rebateWords = listOf("退佣", "手續費退", "退手續費", "手續費折讓", "折讓")

    /** 扣款帳戶餘額不足：[needed] 是這個帳戶接下來要自動扣繳的卡費合計。 */
    data class FundingWarning(
        val from: AccountEntity, val balance: Long, val needed: Long, val date: LocalDate, val cards: List<Pair<AccountEntity, Long>>,
    ) { val shortBy: Long get() = needed - balance }

    /**
     * 檢查 [days] 天內的信用卡自動扣繳：同一個扣款帳戶的應繳金額加總後，若大於帳戶目前餘額就警告。
     * 只看有設定自動扣繳的卡（手動繳費的卡不知道會從哪個帳戶付）。
     */
    /**
     * 手動標記或取消颱風假（臺北市停止上班，銀行也不營業）。會影響信用卡結帳日、繳款截止日與自動扣繳的順延。
     */
    fun setTyphoonDay(day: LocalDate, on: Boolean) {
        settings.update { st ->
            val map = TyphoonDays.decode(st.typhoonDays).toMutableMap()
            if (on) map[day] = "颱風假"
            else map.remove(day)
            com.enwei.ledgerly.core.TaiwanHolidays.setExtra(map)
            st.copy(typhoonDays = TyphoonDays.encode(map))
        }
    }

    // ---------- 借貸 ----------

    /** 一筆借貸的現況：[outstanding] 為尚未還清的金額，[repaid] 為已還（以本金計）。 */
    data class LoanStatus(val account: AccountEntity, val info: LoanInfo, val balance: Long, val today: LocalDate = LocalDate.now()) {
        val outstanding: Long get() = kotlin.math.abs(balance)
        val repaid: Long get() = (info.principal - outstanding).coerceAtLeast(0)
        val progress: Float get() = if (info.principal > 0) (repaid.toFloat() / info.principal).coerceIn(0f, 1f) else 0f
        val dueDate: LocalDate? get() = info.dueDay?.let(LocalDate::ofEpochDay)
        val overdue: Boolean get() = outstanding > 0 && dueDate?.isBefore(today) == true
        /** 下一次每月還款日 */
        val nextPay: LocalDate? get() = info.payDay?.takeIf { outstanding > 0 }?.let { d ->
            val m = java.time.YearMonth.from(today)
            val thisMonth = m.atDay(minOf(d, m.lengthOfMonth()))
            if (!thisMonth.isBefore(today)) thisMonth else m.plusMonths(1).let { n -> n.atDay(minOf(d, n.lengthOfMonth())) }
        }
        /** 依年利率估算的每月利息 */
        val monthlyInterest: Long get() = Math.round(outstanding * info.annualRate / 100.0 / 12.0)
        /** 照每月還款金額，還要幾期還清 */
        val periodsLeft: Int? get() = info.installment?.takeIf { it > 0 }?.let { ((outstanding + it - 1) / it).toInt() }
    }

    suspend fun loanStatuses(today: LocalDate = LocalDate.now()): List<LoanStatus> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { loanStatusesImpl(today) }

    private suspend fun loanStatusesImpl(today: LocalDate): List<LoanStatus> {
        val loans = settings.value.loans
        if (loans.isEmpty()) return emptyList()
        return balances.first().filter { it.account.type == AccountType.LOAN && !it.account.archived }
            .mapNotNull { b -> loans[b.account.id]?.let { LoanStatus(b.account, it, b.balance, today) } }
    }

    /** 儲存借貸細節；設定每月還款時建立（或更新）週期轉帳，到期先放「待確認」。 */
    suspend fun saveLoan(accountId: Long, info: LoanInfo) {
        val acc = db.accounts().get(accountId) ?: return
        var rid = info.recurringId
        val inst = info.installment?.takeIf { it > 0 }
        if (inst != null && info.payDay != null && info.payAccountId != null) {
            val old = rid?.let { db.recurring().get(it) }
            val r = RecurringEntity(
                id = old?.id ?: 0, name = "${info.counterparty.ifBlank { acc.name }} 每月${if (info.lent) "收款" else "還款"}",
                type = TxnType.TRANSFER, amount = inst, currency = acc.currency,
                // 借出：從借貸帳戶轉回收款帳戶；借入：從還款帳戶轉到借貸帳戶
                accountId = if (info.lent) accountId else info.payAccountId,
                toAccountId = if (info.lent) info.payAccountId else accountId,
                frequency = com.enwei.ledgerly.core.Frequency.MONTHLY, dayOfMonth = info.payDay,
                anchorDate = old?.anchorDate ?: LocalDate.now().toEpochDay(), lastRunDate = old?.lastRunDate,
                endDate = info.dueDay, autoConfirm = false,
            )
            rid = saveRecurring(r)
        } else if (rid != null) {
            db.recurring().delete(rid)
            rid = null
        }
        settings.update { it.copy(loans = it.loans + (accountId to info.copy(recurringId = rid))) }
    }

    suspend fun removeLoan(accountId: Long) {
        settings.value.loans[accountId]?.recurringId?.let { db.recurring().delete(it) }
        settings.update { it.copy(loans = it.loans - accountId) }
    }

    /** 借貸提醒：[days] 天內的每月還款、14 天內到期與已逾期。 */
    suspend fun loanReminders(today: LocalDate = LocalDate.now(), days: Long = 3): List<String> = loanStatuses(today).flatMap { l ->
        val who = l.info.counterparty.ifBlank { l.account.name }
        val verb = if (l.info.lent) "收款" else "還款"
        listOfNotNull(
            l.nextPay?.takeIf { l.info.installment != null && !it.isAfter(today.plusDays(days)) }?.let {
                "${it.monthValue}/${it.dayOfMonth} 每月$verb：$who ${Money.withSymbol(minOf(l.info.installment ?: 0, l.outstanding), l.account.currency)}"
            },
            if (l.overdue) "$who 已逾期（到期 ${l.dueDate}），尚欠 ${Money.withSymbol(l.outstanding, l.account.currency)}"
            else l.dueDate?.takeIf { l.outstanding > 0 && !it.isAfter(today.plusDays(14)) }?.let {
                "$who ${it.monthValue}/${it.dayOfMonth} 到期，尚欠 ${Money.withSymbol(l.outstanding, l.account.currency)}"
            },
        )
    }

    suspend fun fundingWarnings(today: LocalDate = LocalDate.now(), days: Long = 45): List<FundingWarning> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { fundingWarningsImpl(today, days) }

    private suspend fun fundingWarningsImpl(today: LocalDate, days: Long): List<FundingWarning> {
        val status = cardStatus(today)
        val accounts = db.accounts().all().filter { !it.archived }
        val bal = balances.first().associate { it.account.id to it.balance }
        return accounts.filter { it.type == AccountType.CREDIT_CARD && it.autopayFromId != null }
            .mapNotNull { card ->
                val st = status[card.id] ?: return@mapNotNull null
                val d = st.autopayDate ?: return@mapNotNull null
                if (st.payable <= 0 || d.isBefore(today) || d.isAfter(today.plusDays(days))) null else Triple(card, st.payable, d)
            }
            .groupBy { it.first.autopayFromId!! }
            .mapNotNull { (fromId, list) ->
                val from = accounts.firstOrNull { it.id == fromId } ?: return@mapNotNull null
                val needed = list.sumOf { it.second }
                val b = bal[fromId] ?: 0L
                if (b >= needed) null else FundingWarning(from, b, needed, list.minOf { it.third }, list.map { it.first to it.second })
            }
            .sortedBy { it.date }
    }

    /** 首頁「即將到來」：信用卡繳款日與預估金額。 */
    suspend fun upcomingCardBills(today: LocalDate = LocalDate.now()): List<Triple<AccountEntity, LocalDate, Long>> {
        val fx = currentFx()
        val txns = db.txns().all().filter { it.status == TxnStatus.CONFIRMED }
        return db.accounts().all().filter { it.type == AccountType.CREDIT_CARD && !it.archived }
            .mapNotNull { card ->
                val cycle = settings.value.cycleFor(card) ?: return@mapNotNull null
                val due = cycle.nextDueDate(today.minusDays(1))
                val statement = cycle.statementDateFor(due)
                val cutoff = if (statement.isAfter(today)) Long.MAX_VALUE else statement.plusDays(1).toMillis(LocalTime.MIDNIGHT)
                val owed = -balanceAsOf(card, txns, cutoff, fx)
                Triple(card, due, maxOf(0, owed))
            }.sortedBy { it.second }
    }

    // ---------- 股票 ----------

    suspend fun saveTrade(t: StockTradeEntity): Long {
        val old = if (t.id == 0L) null else db.stocks().getTrade(t.id)
        val r = db.stocks().upsertTrade(t)
        // 名稱改了：同一檔的其他紀錄（含自動股利）一起更新
        if (!t.name.isNullOrBlank()) db.stocks().allTrades()
            .filter { it.id != t.id && it.market == t.market && it.symbol.equals(t.symbol, true) && it.name != t.name }
            .forEach { db.stocks().upsertTrade(it.copy(name = t.name)) }
        // 買進的日期、股數或代號變了：立即用已下載的除權息資料重算這檔（與原本那檔）的自動股利
        pruneAutoDividends()
        listOfNotNull(t.market to t.symbol.uppercase(), old?.let { it.market to it.symbol.uppercase() }).distinct().forEach { (m, sym) ->
            dividendCache[m to sym]?.let { applyDividends(m, sym, it) }
        }
        return if (t.id == 0L) r else t.id
    }

    /** 最近下載的除權息資料（代號 → 事件），儲存交易時可離線立即重算。 */
    val dividendCache = java.util.concurrent.ConcurrentHashMap<Pair<Market, String>, List<com.enwei.ledgerly.core.DividendEvent>>()

    /** 移除已不成立的自動股利：對應的買進被刪除、改了代號，或買進日改到除權息日當天或之後。 */
    /**
     * 現金股利記在哪個帳戶：買進時選的證券帳戶；舊資料沒有證券帳戶時，找連結到該交割銀行的證券帳戶（唯一一個才算），
     * 都找不到才記在交割帳戶。
     */
    private fun dividendAccount(lot: StockTradeEntity, brokers: List<AccountEntity>): Long? =
        lot.brokerAccountId
            ?: brokers.filter { it.linkedAccountId != null && it.linkedAccountId == lot.cashAccountId }.singleOrNull()?.id
            ?: lot.cashAccountId

    /** 開 App 時（不需網路）把記在交割銀行帳戶的自動現金股利移到證券帳戶。 */
    suspend fun moveAutoDividendsToBroker(): Int {
        val all = db.stocks().allTrades()
        val byId = all.associateBy { it.id }
        val brokers = db.accounts().all().filter { it.type == AccountType.BROKERAGE && !it.archived }
        var n = 0
        all.filter { it.side == StockSide.CASH_DIVIDEND && it.externalKey?.startsWith("DIV:") == true }.forEach { d ->
            val lot = d.lotTradeId?.let { byId[it] } ?: return@forEach
            val target = dividendAccount(lot, brokers) ?: return@forEach
            if (d.cashAccountId != target) {
                db.stocks().upsertTrade(d.copy(cashAccountId = target, brokerAccountId = d.brokerAccountId ?: lot.brokerAccountId ?: target))
                n++
            }
        }
        return n
    }

    suspend fun pruneAutoDividends(): Int {
        var n = 0
        // 配股本身也是一批持股，刪掉後依附它的股利也要跟著刪，所以重複到沒有變動為止
        while (true) {
            val all = db.stocks().allTrades()
            val byId = all.associateBy { it.id }
            val stale = all.filter { d ->
                d.externalKey?.let { k -> k.startsWith("DIV:") || k.startsWith("SDIV:") } == true && run {
                    val lot = d.lotTradeId?.let { byId[it] }
                    lot == null || lot.market != d.market || !lot.symbol.equals(d.symbol, true) || lot.date >= d.date
                }
            }
            if (stale.isEmpty()) return n
            stale.forEach { db.stocks().deleteTrade(it.id) }
            n += stale.size
        }
    }

    suspend fun getTrade(id: Long) = db.stocks().getTrade(id)
    suspend fun deleteTrade(id: Long) {
        val t = db.stocks().getTrade(id)
        // 刪除自動除息：記住，之後不再自動建立
        t?.externalKey?.let { k ->
            val mark = when {
                k.startsWith("DIV:") -> k.removePrefix("DIV:")
                k.startsWith("SDIV:") -> k
                else -> null
            }
            if (mark != null) settings.update { it.copy(dismissedDividends = it.dismissedDividends + mark) }
        }
        db.stocks().deleteTrade(id)
        // 刪掉買進／賣出會改變之後的持股：移除失效的自動股利並重算這檔
        if (t != null && t.source != TxnSource.DIVIDEND) {
            pruneAutoDividends()
            dividendCache[t.market to t.symbol.uppercase()]?.let { applyDividends(t.market, t.symbol.uppercase(), it) }
        }
    }

    /**
     * 自動除息：依除息資料與當時持有的各批庫存，建立／更新「自動除息」股利紀錄（不需使用者輸入）。
     * - 紀錄以 externalKey「DIV:代號:除息日:批次」去重；使用者手動改過的會變成「DIVM:」並不再覆蓋。
     * - 同一次除息若使用者已手動輸入股利（沒有 externalKey），就不自動建立。
     * - 庫存變動（新增、刪除、修改買賣）後重新計算，金額跟著更新，不再持有的批次會移除。
     */
    suspend fun applyDividends(market: Market, symbol: String, events: List<com.enwei.ledgerly.core.DividendEvent>, today: LocalDate = LocalDate.now()): Int {
        val sym = symbol.uppercase()
        val all = db.stocks().allTrades().filter { it.market == market && it.symbol.uppercase() == sym }
        val buys = all.filter { it.side == StockSide.BUY }
        if (buys.isEmpty()) return 0
        val firstDay = buys.minOf { it.date }
        val byId = all.associateBy { it.id }
        val records = all.map { it.toRecord() }
        var changed = 0
        val brokers = db.accounts().all().filter { it.type == AccountType.BROKERAGE && !it.archived }
        db.withTransaction {
            events.filter { it.exEpochDay > firstDay && it.exEpochDay <= today.toEpochDay() }.forEach { ev ->
                val manual = all.any { it.side == StockSide.CASH_DIVIDEND && it.externalKey == null && kotlin.math.abs(it.date - ev.exEpochDay) <= 20 }
                // 除權息超過 60 天（股利早已入帳）：已記的不再因資料來源事後修改而變動，只補記新買進批次漏算的
                val frozen = ev.exEpochDay < today.toEpochDay() - 60
                val prefix = "$sym:${LocalDate.ofEpochDay(ev.exEpochDay)}:"
                val autoExisting = all.filter { k -> k.externalKey?.let { it.startsWith("DIV:$prefix") || it.startsWith("SDIV:$prefix") } == true }
                if (manual) {
                    if (frozen) return@forEach
                    autoExisting.forEach { db.stocks().deleteTrade(it.id); changed++ }
                    return@forEach
                }
                val keep = HashSet<String>()
                // 現金股利（除息）與配股（除權）各自依公式分配到各批
                listOf(
                    Triple("DIV", StockSide.CASH_DIVIDEND, com.enwei.ledgerly.core.DividendCalc.allocate(records, ev)),
                    Triple("SDIV", StockSide.STOCK_DIVIDEND, com.enwei.ledgerly.core.DividendCalc.allocateStock(records, ev)),
                ).forEach { (kind, side, alloc) ->
                    alloc.forEach { (lotId, amt) ->
                        val suffix = "$prefix$lotId"
                        val key = "$kind:$suffix"
                        keep += key
                        if (all.any { it.externalKey == "${kind}M:$suffix" } || "$kind:$suffix" in settings.value.dismissedDividends ||
                            (kind == "DIV" && suffix in settings.value.dismissedDividends)
                        ) return@forEach
                        val lot = byId[lotId] ?: return@forEach
                        val old = autoExisting.find { it.externalKey == key }
                        val note = if (side == StockSide.CASH_DIVIDEND)
                            "自動除息：每股 ${"%.4f".format(ev.perShare).trimEnd('0').trimEnd('.')} 元 × ${lot.shares.toLong()} 股"
                        else "自動除權：每股配 ${"%.4f".format(ev.stockPerShare).trimEnd('0').trimEnd('.')} 股 × ${lot.shares.toLong()} 股"
                        val cashAmt = if (side == StockSide.CASH_DIVIDEND) amt else 0.0
                        // 股利記在證券帳戶（股票的價值裡），不記進交割用的銀行帳戶：除息日錢還沒真的入帳，
                        // 銀行帳戶的餘額要等實際入帳時才增加。沒有設定證券帳戶的舊資料才記在交割帳戶
                        val divAcc = if (side == StockSide.CASH_DIVIDEND) dividendAccount(lot, brokers) else lot.cashAccountId
                        val shares = if (side == StockSide.STOCK_DIVIDEND) amt else 0.0
                        if (old == null) {
                            db.stocks().upsertTrade(
                                StockTradeEntity(
                                    market = market, symbol = sym, name = lot.name, side = side, shares = shares, price = 0.0,
                                    cashAmount = cashAmt, currency = lot.currency, date = ev.exEpochDay,
                                    cashAccountId = divAcc, brokerAccountId = lot.brokerAccountId,
                                    note = note, source = TxnSource.DIVIDEND, externalKey = key, lotTradeId = lotId,
                                ),
                            )
                            changed++
                        } else if ((!frozen && (old.cashAmount != cashAmt || old.shares != shares || old.cashAccountId != divAcc ||
                            old.brokerAccountId != lot.brokerAccountId || old.note != note || old.name != lot.name)) ||
                            // 之前記在交割帳戶的自動股利：一律改到證券帳戶（不論多久以前）
                            (frozen && old.cashAccountId != divAcc)
                        ) {
                            db.stocks().upsertTrade(if (frozen) old.copy(cashAccountId = divAcc) else
                                old.copy(cashAmount = cashAmt, shares = shares, cashAccountId = divAcc, brokerAccountId = lot.brokerAccountId, note = note, name = lot.name))
                            changed++
                        }
                    }
                }
                if (!frozen) autoExisting.filter { it.externalKey !in keep }.forEach { db.stocks().deleteTrade(it.id); changed++ }
            }
        }
        return changed
    }

    /** 刪除整檔持股（這個代號的所有買賣與股利紀錄）；交割帳戶餘額會自動回復。 */
    suspend fun deleteHolding(market: Market, symbol: String) = db.stocks().deleteSymbol(market, symbol.uppercase())
    /**
     * 存報價：同一檔已有較新的報價（資料時間較晚、30 分鐘內）時不覆蓋。
     * 證交所即時價與延遲的 Yahoo 價交替寫入時，觀察清單與持股的數字才不會跳來跳去。
     */
    suspend fun saveQuotes(list: List<QuoteEntity>) {
        if (list.isEmpty()) return
        val old = db.stocks().allQuotes().associateBy { it.key }
        fun cjk(n: String?) = n?.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN } == true
        val keep = list.filter { q -> old[q.key]?.let { o -> !(q.updatedAt < o.updatedAt && o.updatedAt - q.updatedAt < 30 * 60_000L) } ?: true }
            // 台股名稱：股票清單還沒載入時 Yahoo 給的是英文，已有中文名稱就沿用，不會忽然變成英文
            .map { q -> val o = old[q.key]; if (q.key.startsWith("TW:") && !cjk(q.name) && cjk(o?.name)) q.copy(name = o?.name) else q }
        if (keep.isNotEmpty()) db.stocks().upsertQuotes(keep)
    }

    /**
     * 使用者說這筆是促銷、不該記帳：刪除交易，並記住「來源 App＋幾個關鍵詞」（AI 擷取，沒有 AI 時用規則），
     * 不保存通知原文。回傳記住的關鍵詞。
     */
    suspend fun learnPromo(txn: TxnEntity): List<String> {
        val raw = txn.rawText.orEmpty()
        val pkg = db.notificationLog().byTxn(txn.id)?.packageName.orEmpty()
        val ai = runCatching { com.enwei.ledgerly.net.GroqAi.promoPhrases(raw) }.getOrNull()
        val phrases = (ai?.takeIf { it.size >= 2 } ?: NotificationParser.promoPhrases(raw)).take(5)
        if (phrases.size >= 2) settings.update { st ->
            st.copy(promoSigs = (st.promoSigs.filterNot { it.pkg == pkg && it.phrases.toSet() == phrases.toSet() } + PromoSig(pkg, phrases, System.currentTimeMillis())).takeLast(60))
        }
        db.notificationLog().setResultForTxn(txn.id, "PROMO")
        deleteTxn(txn.id)
        return phrases
    }
    suspend fun allTrades() = db.stocks().allTrades()
    suspend fun saveFx(list: List<FxRateEntity>) = db.fx().upsertAll(list)

    suspend fun usedCurrencies(): Set<String> =
        (db.accounts().all().map { it.currency } + db.stocks().allTrades().map { it.tradeCurrency }).toSet()

    // ---------- 備份 ----------

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false; encodeDefaults = true }

    suspend fun exportJson(): String = json.encodeToString(
        Backup(
            exportedAt = System.currentTimeMillis(),
            accounts = db.accounts().all(),
            categories = db.categories().all(),
            transactions = db.txns().all(),
            recurring = db.recurring().all(),
            trades = db.stocks().allTrades(),
            rules = db.rules().all(),
            bookmarks = settings.value.bookmarks,
            memos = settings.value.memos,
            budgets = settings.value.budgets,
            notifPackages = settings.value.notifPackages,
            notifAccountMap = settings.value.notifAccountMap,
            brokerRebates = settings.value.brokerRebates,
            learnedSources = settings.value.learnedSources,
            cashCounts = settings.value.cashCounts,
            cardShift = settings.value.cardShift,
            cardBank = settings.value.cardBank,
            cardDueOffset = settings.value.cardDueOffset,
        ),
    )

    suspend fun importJson(text: String): Backup {
        val b = json.decodeFromString<Backup>(text)
        db.withTransaction {
            db.txns().clear(); db.accounts().clear(); db.categories().clear()
            db.recurring().clear(); db.stocks().clearTrades(); db.rules().clear()
            db.accounts().insertAll(b.accounts)
            db.categories().insertAll(b.categories)
            db.txns().insertAll(b.transactions)
            db.recurring().insertAll(b.recurring)
            db.stocks().insertTrades(b.trades)
            db.rules().insertAll(b.rules)
        }
        settings.update {
            it.copy(
                bookmarks = b.bookmarks, memos = b.memos, budgets = b.budgets,
                notifPackages = it.notifPackages + b.notifPackages, notifAccountMap = it.notifAccountMap + b.notifAccountMap,
                brokerRebates = b.brokerRebates, learnedSources = it.learnedSources + b.learnedSources, cashCounts = b.cashCounts,
                cardShift = b.cardShift, cardBank = b.cardBank, cardDueOffset = b.cardDueOffset,
            )
        }
        return b
    }

    fun monthTotals(txns: List<TxnEntity>, fx: FxConverter): Pair<Long, Long> {
        var income = 0L
        var expense = 0L
        txns.filter { it.status == TxnStatus.CONFIRMED }.forEach {
            when (it.type) {
                TxnType.INCOME -> income += fx.convert(it.amount, it.currency)
                TxnType.EXPENSE -> expense += fx.convert(it.amount, it.currency)
                TxnType.TRANSFER -> Unit
            }
        }
        return income to expense
    }
}

/** 舊紀錄把日股、韓股、港股都存成美元，一律以代號判斷 */
val StockTradeEntity.tradeCurrency: String get() = com.enwei.ledgerly.core.stockCurrency(market, symbol)

fun StockTradeEntity.toRecord() = TradeRecord(symbol.uppercase(), side, shares, price, fee, tax, date, cashAmount, id, lotTradeId)

/** 淨資產（基準幣）= 帳戶餘額換算 + 持股市值換算。 */
fun netWorth(balances: List<AccountBalance>, holdings: List<HoldingView>, fx: FxConverter): Long =
    balances.filter { it.account.includeInNetWorth && !it.account.archived }.sumOf { fx.convert(it.balance, it.account.currency) } +
        holdings.sumOf { fx.convert(Money.toMinor(it.marketValue), it.currency) }

private fun sumLong(a: Long, b: Long): Long = a + b

const val LINE_PACKAGE = "jp.naver.line.android"
/** 支付 App：通知只寫付款成功，不寫實際由哪張卡、哪個帳戶扣款 */
val WALLET_PACKAGES = setOf(LINE_PACKAGE, "com.jkos.app", "com.easycard.wallet")

/** LINE 的錢包付款通知（標題「LINE錢包」或內文以 LINE Pay 開頭），排除一般聊天訊息。 */
fun isLineWallet(title: String?, text: String?): Boolean {
    val t = title.orEmpty()
    val body = text.orEmpty().trimStart()
    return listOf("LINE錢包", "LINE Wallet", "LINE Pay", "LINE Bank", "LINE BANK").any { t.contains(it, ignoreCase = true) } ||
        body.startsWith("LINE Pay", ignoreCase = true)
}


/** 舊版把代墊或「XXX 先付」寫在說明裡：顯示、編輯與雲端同步時拿掉，說明欄只留使用者自己寫的 */
fun stripSplitNote(note: String?): String? =
    note?.replace(Regex("\\s*(·\\s*)?共 [^，,]+[，,]\\s*代墊 .*$"), "")
        ?.replace(Regex("^[^，,\\n]{1,24}\\s?先付(?:（總額[^）]*）)?$"), "")
        ?.trim()
        ?.ifBlank { null }
