package com.enwei.ledgerly.ui

import com.enwei.ledgerly.data.saveRecurring

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.AskPayload
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.StockCalc
import com.enwei.ledgerly.core.StockSide
import com.enwei.ledgerly.core.marketOf
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.data.CategoryEntity
import com.enwei.ledgerly.data.DailyReport
import com.enwei.ledgerly.data.FeedImport
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.data.FullBackup
import com.enwei.ledgerly.data.FullBackupIO
import com.enwei.ledgerly.net.DriveBackup
import com.enwei.ledgerly.data.KeyNews
import com.enwei.ledgerly.data.NewsItem
import com.enwei.ledgerly.data.PlaceHints
import com.enwei.ledgerly.data.StockTradeEntity
import com.enwei.ledgerly.data.ThemeDigest
import com.enwei.ledgerly.data.TxnEntity
import com.enwei.ledgerly.data.TxnSource
import com.enwei.ledgerly.data.TxnStatus
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.data.DebtKind
import com.enwei.ledgerly.data.TxnLabels
import com.enwei.ledgerly.data.advGroupPrefix
import com.enwei.ledgerly.data.debtPerson
import com.enwei.ledgerly.data.deleteSplitRows
import com.enwei.ledgerly.data.SplitMeta
import com.enwei.ledgerly.data.clearSplitRows
import com.enwei.ledgerly.data.saveDebtMove
import com.enwei.ledgerly.data.refreshNews
import com.enwei.ledgerly.data.saveWithSplits
import com.enwei.ledgerly.data.splitGroupOf
import com.enwei.ledgerly.data.splitParent
import com.enwei.ledgerly.data.splitsOf
import com.enwei.ledgerly.data.toLocalDate
import com.enwei.ledgerly.data.toMillis
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.net.FeedClient
import com.enwei.ledgerly.net.InvestData
import com.enwei.ledgerly.net.LedgerlyApi
import com.enwei.ledgerly.net.ReleaseInfo
import com.enwei.ledgerly.net.StoreMapClient
import com.enwei.ledgerly.net.TwData
import com.enwei.ledgerly.net.Updater
import com.enwei.ledgerly.work.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

data class UiTransaction(
    val id: Long,
    val raw: TxnEntity,
    val title: String,
    val amount: Double,
    val kind: String, // EXPENSE, INCOME, TRANSFER, IOU
    val isOwedToYou: Boolean,
    val iouAssetIncreases: Boolean = false,
    val categoryMain: String,
    val categorySub: String,
    val accountId: Long?,
    val accountName: String,
    val toAccountOrContact: String,
    val note: String,
    val merchantLocation: String,
    val district: String,
    val dateIso: String,
    val timeText: String,
    val iconKey: String,
    val splitGroupCount: Int = 1,
    val splitGroupKey: String = "",
    val splitTagKind: String = "", // "", "FRIEND_PAID", "ADVANCE", "COLLECT_SPLIT", "SPLIT"
    val splitTagActor: String = "",
    /** 標題是 App 依往來種類產生的：畫面依語言重組；空字串表示標題是使用者填的 */
    val debtTitleKind: String = "",
    val debtTagKind: String = "",
    val debtWho: String = "",
)

/** 新增股票交易表單的內容（買進或賣出）。fee / tax 為 null 時依手續費設定自動計算。 */
data class TradeDraft(
    val ticker: String,
    val side: StockSide,
    val shares: Double,
    val price: Double,
    val date: LocalDate,
    val brokerAccountId: Long?,
    val cashAccountId: Long?,
    val fee: Double?,
    val tax: Double?,
    val note: String?,
)

data class UiAccount(
    val id: Long,
    val raw: AccountEntity,
    val name: String,
    val shortName: String,
    val category: String, // Cash, Bank, E-Pay, Transit, Card, Brokerage
    val subtitle: String,
    val balance: Double,
    val inflow: Double,
    val outflow: Double,
    val creditLimitPercent: Int,
    val iconKey: String,
    val sixMonthTrend: List<Float>,
    /** 帳戶原本幣別的餘額；[balance] 等其他金額已換算成基準幣別 */
    val nativeBalance: Double = balance,
    /** 帳戶幣別和基準幣別不同 */
    val isForeign: Boolean = false,
)

data class UiPendingLog(
    val id: Long,
    val raw: TxnEntity,
    val merchant: String,
    val amount: Double,
    val categoryMain: String,
    val categorySub: String,
    val accountName: String,
    val source: String, // card, epay, other
    val timeAgo: String,
    val needsReview: Boolean,
    val iconKey: String,
)

data class UiStock(
    val ticker: String,
    val name: String,
    val market: Market,
    val sector: String,
    val exchange: String,
    val price: Double,
    val previousClose: Double,
    val changePct: Double,
    val shares: Double,
    val avgCost: Double,
    val marketValue: Double,
    val costBasis: Double,
    val unrealized: Double,
    val unrealizedPct: Double,
    val dividends: Double,
    val isWatchlist: Boolean,
    val alertEnabled: Boolean,
    val alertAbove: Double,
    val alertBelow: Double,
    val sparkline: List<Float>,
    val news: List<NewsItem>,
    /** 報價幣別 → 基準幣別的匯率；價格與均價是原幣，市值、成本、損益是基準幣 */
    val toBase: Double = 1.0,
)

data class UiFriendSummary(
    val accountId: Long,
    val name: String,
    val initials: String,
    val netSigned: Double, // + owed to you, - you owe
)

data class UiFriendSplit(
    val id: Long,
    val friendId: Long,
    val friendName: String,
    /** 使用者填的店名或項目；沒填（或是系統自動產生的說法）時是空字串，由畫面依 [kind] 組出說明 */
    val title: String,
    /** DebtKind 的名稱，或 FRIEND_PAID、OTHER */
    val kind: String,
    val note: String,
    val amountSigned: Double,
    val dateShort: String,
    val dateIso: String = "",
    val iconKey: String,
    val isSettled: Boolean,
)

data class UiNewsData(
    val items: List<NewsItem> = emptyList(),
    val report: DailyReport? = null,
    val overview: List<String> = emptyList(),
    val digests: List<ThemeDigest> = emptyList(),
    val lastSyncMs: Long = 0L,
)

data class UiAiChatState(
    val question: String = "",
    val answer: LedgerlyApi.ServerAnswer? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

data class AddAccountRequest(
    val name: String,
    val accountType: AccountType,
    val balanceTwd: Double = 0.0,
    val currency: String = "TWD",
    val description: String = "",
    val bankNameOrCode: String = "",
    val cardLast4: String = "",
    val creditLimitTwd: Double = 0.0,
    val statementDay: Int? = null,
    val dueDay: Int? = null,
    val autopayEnabled: Boolean = false,
    val autopayFromId: Long? = null,
    val linkedAccountId: Long? = null,
    val feeDiscount: Double? = null,
    val loanOwedToYou: Boolean = true,
)

data class LedgerlyUiState(
    val isLoaded: Boolean = false,
    val selectedYear: Int = LocalDate.now().year,
    val selectedMonth: Int = LocalDate.now().monthValue,
    val transactions: List<UiTransaction> = emptyList(),
    val accounts: List<UiAccount> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val pendingLogs: List<UiPendingLog> = emptyList(),
    val stocks: List<UiStock> = emptyList(),
    val friends: List<UiFriendSummary> = emptyList(),
    val splits: List<UiFriendSplit> = emptyList(),
    val myFriendCode: String = "",
    val cloudFriends: List<Friends.Friend> = emptyList(),
    val friendInbox: List<Friends.Share> = emptyList(),
    val friendSyncBusy: Boolean = false,
    val newsData: UiNewsData = UiNewsData(),
    val settings: AppSettings = AppSettings(),
    val totalNotifCount: Int = 0,
    val autoAccuracyPct: Int = 96,
    val fxRates: Map<String, Double> = emptyMap(),
    val cloudUser: Cloud.User? = null,
    val aiChat: UiAiChatState = UiAiChatState(),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
) {
    val selectedPeriodPrefix: String
        get() = "%04d-%02d".format(selectedYear, selectedMonth)

    val selectedPeriodLabel: String
        get() = "%04d/%02d".format(selectedYear, selectedMonth)

    val monthTransactions: List<UiTransaction>
        get() = transactions.filter { it.dateIso.startsWith(selectedPeriodPrefix) }

    val monthlyIncome: Double
        get() = monthTransactions.filter { it.kind == "INCOME" && it.accountId?.toString() !in settings.statsExcluded }.sumOf { it.amount }

    val monthlyExpense: Double
        get() = monthTransactions.filter { it.kind == "EXPENSE" && it.accountId?.toString() !in settings.statsExcluded }.sumOf { it.amount }

    val monthlyBalance: Double
        get() = monthlyIncome - monthlyExpense

    val pendingUnconfirmedCount: Int
        get() = pendingLogs.size + friendInbox.size

    val cashAndBankAccounts: List<UiAccount>
        get() = accounts.filter { it.raw.type != AccountType.CREDIT_CARD && it.raw.type != AccountType.LOAN && !it.raw.archived }

    val creditCardAccounts: List<UiAccount>
        get() = accounts.filter { it.raw.type == AccountType.CREDIT_CARD && !it.raw.archived }

    val totalCashAssets: Double
        get() = cashAndBankAccounts.sumOf { it.balance }

    val totalCardDebt: Double
        get() = creditCardAccounts.sumOf { it.balance } // negative if owed

    val holdings: List<UiStock>
        get() = stocks.filter { it.shares > 0.0001 }.sortedByDescending { it.marketValue }

    val watchlistStocks: List<UiStock>
        get() = stocks.filter { it.isWatchlist }

    val portfolioMarketValue: Double
        get() = holdings.sumOf { it.marketValue }

    val portfolioCostBasis: Double
        get() = holdings.sumOf { it.costBasis }

    val portfolioGain: Double
        get() = holdings.sumOf { it.unrealized }

    val portfolioGainPct: Double
        get() = if (portfolioCostBasis > 0) (portfolioGain / portfolioCostBasis) * 100.0 else 0.0

    /** 好友往來淨額：別人欠我為正、我欠別人為負 */
    val friendsNet: Double
        get() = friends.sumOf { it.netSigned }

    /** 借出去的錢還是自己的、借來的錢要還，所以好友往來也算在內 */
    val netWorth: Double
        get() = totalCashAssets + portfolioMarketValue + totalCardDebt + friendsNet

    /** 每月總預算；沒設定時是 0，畫面顯示「設定預算」，不拿預設數字當成使用者的預算 */
    val monthlyBudgetCap: Int
        get() = ((settings.budgets[0L] ?: 0L) / 100L).toInt().coerceAtLeast(0)

    /** 開啟預算轉輪時的起始金額：已設定的預算，沒設定就從 30,000 開始挑 */
    val budgetPickerStart: Long
        get() = monthlyBudgetCap.toLong().takeIf { it > 0 } ?: 30_000L

    val defaultAccountName: String
        get() = accounts.firstOrNull { it.id == settings.defaultAccountId }?.name
            ?: cashAndBankAccounts.firstOrNull()?.name
            ?: "現金"
}

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerlyViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = LedgerlyApp.repo
    private val newsDataset = LedgerlyApp.news

    private val selectedPeriod = MutableStateFlow(LocalDate.now().year to LocalDate.now().monthValue)
    private val newsState = MutableStateFlow(UiNewsData())
    private val aiChatState = MutableStateFlow(UiAiChatState())
    private val sparkCacheState = MutableStateFlow<Map<String, List<Float>>>(emptyMap())
    private val syncingState = MutableStateFlow(false)
    private val friendSyncBusyState = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<String?>(null)
    val driveState: StateFlow<DriveBackup.State> = DriveBackup.state
    val driveBusy = MutableStateFlow(false)
    val pendingDriveConsent = MutableStateFlow<Pair<com.google.android.gms.auth.api.identity.AuthorizationResult, PendingDriveOp>?>(null)
    val pendingDriveRestorePrompt = MutableStateFlow<DriveRestorePrompt?>(null)

    enum class PendingDriveOp { AUTO_CHECK_RESTORE, BACKUP_NOW, RESTORE_NOW }

    sealed class DriveRestorePrompt {
        data class ConfirmOverwrite(
            val fileId: String,
            val modifiedTime: Long,
            val txCount: Int,
            val accountCount: Int,
            val tempFile: java.io.File,
            val backup: FullBackup,
        ) : DriveRestorePrompt()

        data class NeedsPassword(
            val fileId: String,
            val modifiedTime: Long,
            val tempFile: java.io.File,
            val wrongPassword: Boolean = false,
            val forcePromptAfterUnlock: Boolean = false,
        ) : DriveRestorePrompt()
    }

    private val zone = ZoneId.systemDefault()
    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    init {
        viewModelScope.launch {
            val loaded = loadNewsData()
            newsState.value = loaded
            val staleMs = System.currentTimeMillis() - loaded.lastSyncMs
            if (loaded.lastSyncMs == 0L || staleMs > 30 * 60_000L) {
                refreshMarketAndNews(silent = true)
            } else {
                refreshStockSparklines()
            }
        }
        viewModelScope.launch {
            if (Cloud.user.value != null && Cloud.configured) {
                withContext(Dispatchers.IO) { runCatching { Friends.sync() } }
            }
        }
    }

    private fun mergeNewerServerReport(cur: DailyReport?, serverRep: DailyReport?): DailyReport? {
        if (serverRep == null) return cur
        if (cur == null) return serverRep
        return when {
            serverRep.day > cur.day -> serverRep
            serverRep.day == cur.day && serverRep.createdAt > cur.createdAt && cur.picks.isEmpty() -> serverRep
            else -> cur
        }
    }

    private fun cachedServerReport(appCtx: Context, itemCount: Int): DailyReport? {
        return FeedClient.cached(appCtx).report?.report?.let { r ->
            DailyReport(
                createdAt = r.createdAt,
                day = runCatching { LocalDate.parse(r.day).toEpochDay() }.getOrDefault(LocalDate.now().toEpochDay()),
                newsCount = itemCount,
                trend = r.outlook,
                summary = r.summary,
                themes = r.themes,
                keyNews = r.keyNews.map { KeyNews(it.id, it.why) },
                checklist = r.overview,
                outlook = r.outlook,
            )
        }
    }

    private suspend fun loadNewsData(): UiNewsData {
        val store = newsDataset.load()
        val serverRep = withContext(Dispatchers.IO) { cachedServerReport(getApplication(), store.items.size) }
        return UiNewsData(
            items = store.items,
            report = mergeNewerServerReport(store.report, serverRep),
            overview = store.overview,
            digests = store.digests.values.toList().sortedByDescending { it.day },
            lastSyncMs = store.lastCollect,
        )
    }

    private val hotConfirmedFlow = selectedPeriod.flatMapLatest { (y, m) ->
        val ym = YearMonth.of(y, m)
        val from = ym.minusMonths(5).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        combine(repo.confirmedInRange(from, to), repo.recentConfirmed(300)) { win, rec ->
            if (rec.isEmpty()) win
            else (win + rec).distinctBy { it.id }.sortedWith(compareByDescending<TxnEntity> { it.date }.thenByDescending { it.id })
        }
    }

    private val txnSliceFlow = combine(
        hotConfirmedFlow,
        repo.pendingTransactions,
    ) { confirmed, pending ->
        confirmed to pending
    }

    private val baseDataFlow = combine(
        txnSliceFlow,
        repo.accounts,
        repo.categories,
        repo.balances,
        repo.debtMoves,
    ) { (confirmed, pending), accs, cats, balances, debtMoves ->
        DataBundle(confirmed, pending, accs, cats, balances, debtMoves)
    }

    private val friendsMetaFlow = combine(
        Friends.code,
        Friends.friends,
        Friends.inbox,
        friendSyncBusyState,
    ) { code, cloudFs, inbox, busy ->
        FriendsMetaBundle(code.orEmpty(), cloudFs, inbox, busy)
    }

    private val extraMetaFlow = combine(
        selectedPeriod,
        newsState,
        syncingState,
        statusMsg,
        combine(Cloud.user, aiChatState, sparkCacheState, friendsMetaFlow) { u, chat, sparks, fm ->
            QuadBundle(u, chat, sparks, fm)
        },
    ) { period, news, syncing, msg, (cloudUser, chat, sparks, fm) ->
        ExtraMetaBundle(period, news, syncing, msg, cloudUser, chat, sparks, fm)
    }

    private val marketFlow = combine(
        repo.holdings,
        repo.quotes,
        repo.fxRates,
        repo.notificationLog,
        repo.settings.flow,
    ) { holdings, quotes, fxRates, notifLogs, settings ->
        MarketBundle(holdings, quotes, fxRates, notifLogs, settings)
    }

    private fun isLegacyAutoPayerNote(rawNote: String?): Boolean {
        val trimmed = rawNote?.trim().orEmpty()
        return trimmed.isNotEmpty() && Regex("^[^，,\\n]{1,24}\\s?先付(?:（總額[^）]*）)?$").matches(trimmed)
    }

    private fun mapUiTransactions(
        txns: List<TxnEntity>,
        accMap: Map<Long, AccountEntity>,
        catMap: Map<Long, CategoryEntity>,
        loanIds: Set<Long>,
        debtMoves: Map<Long, com.enwei.ledgerly.data.DebtMove>,
        fx: com.enwei.ledgerly.core.FxConverter,
    ): List<UiTransaction> {
        val idSet = txns.mapTo(HashSet()) { it.id }
        val splitKidsCount = HashMap<Long, Int>()
        val advGroupCounts = HashMap<String, Int>()
        txns.forEach { t ->
            val ek = t.externalKey
            if (ek?.startsWith("SPLIT:") == true) {
                val pid = ek.removePrefix("SPLIT:").substringBefore(':').toLongOrNull()
                if (pid != null) splitKidsCount[pid] = (splitKidsCount[pid] ?: 0) + 1
            } else {
                advGroupPrefix(ek)?.let { grp ->
                    advGroupCounts[grp] = (advGroupCounts[grp] ?: 0) + 1
                }
            }
        }
        return txns.map { t ->
        val ldt = Instant.ofEpochMilli(t.date).atZone(zone)
        val dateIso = ldt.toLocalDate().format(dateFmt)
        val timeStr = ldt.toLocalTime().format(timeFmt)
        val cat = t.categoryId?.let { catMap[it] }
        val parentCat = cat?.parentId?.let { catMap[it] }
        val catMain = parentCat?.name ?: cat?.name ?: when (t.type) {
            TxnType.INCOME -> "收入"
            TxnType.TRANSFER -> "轉帳"
            TxnType.EXPENSE -> "一般"
        }
        val catSub = cat?.name ?: when (t.type) {
            TxnType.INCOME -> "收入"
            TxnType.TRANSFER -> "轉帳"
            TxnType.EXPENSE -> "未分類"
        }

        val debtMove = debtMoves[t.id]
        val isIou = debtMove != null || (t.type == TxnType.TRANSFER && (t.accountId in loanIds || t.toAccountId in loanIds))
        val kindStr = when {
            isIou -> "IOU"
            t.type == TxnType.INCOME -> "INCOME"
            t.type == TxnType.TRANSFER -> "TRANSFER"
            else -> "EXPENSE"
        }
        val srcAcc = t.accountId?.let { accMap[it] }
        val dstAcc = t.toAccountId?.let { accMap[it] }
        val isIncomingSplit = isIou && t.merchant?.startsWith("代收") == true
        val whoName = if (debtMove != null) accMap[debtMove.personId]?.name.orEmpty() else ""
        val cleanMerch = t.merchant
            ?.removePrefix("代墊：")
            ?.removePrefix("代收：")
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !TxnLabels.isSystem(it) && it != whoName }

        val isFriendPaidExpense = t.type == TxnType.EXPENSE && t.accountId in loanIds
        val isSplitOwnerParent = t.type == TxnType.EXPENSE && (splitKidsCount[t.id] ?: 0) > 0
        val splitTagKind = when {
            isFriendPaidExpense -> "FRIEND_PAID"
            isIncomingSplit -> "COLLECT_SPLIT"
            debtMove?.kind == DebtKind.ADVANCE -> "ADVANCE"
            isSplitOwnerParent -> "SPLIT"
            else -> ""
        }
        val splitTagActor = when (splitTagKind) {
            "FRIEND_PAID" -> srcAcc?.name.orEmpty()
            "COLLECT_SPLIT", "ADVANCE" -> whoName
            else -> ""
        }
        val cleanNote = t.note.orEmpty().let { n ->
            if (isFriendPaidExpense && isLegacyAutoPayerNote(n)) "" else n
        }

        val title = when {
            debtMove != null -> {
                if ((debtMove.kind == DebtKind.ADVANCE || isIncomingSplit) && cleanMerch != null) {
                    cleanMerch
                } else {
                    debtMove.sentence(whoName)
                }
            }
            TxnLabels.merchantOf(t) != null -> TxnLabels.merchantOf(t)!!
            t.type == TxnType.TRANSFER -> "${srcAcc?.name ?: ""} → ${dstAcc?.name ?: ""}".trim(' ', '→')
            cleanNote.isNotBlank() -> cleanNote.trim()
            else -> TxnLabels.movementTitle(t) ?: catSub
        }

        val isOwed = debtMove?.let { !it.settles && it.kind != DebtKind.BORROW }
            ?: (t.toAccountId in loanIds)
        val assetIncreases = debtMove?.let {
            it.kind == DebtKind.COLLECT || it.kind == DebtKind.BORROW
        } ?: (isIou && t.accountId in loanIds && t.toAccountId !in loanIds)

        val splitCount = when {
            t.externalKey?.startsWith("SPLIT:") == true -> {
                val pid = t.externalKey.removePrefix("SPLIT:").substringBefore(':').toLongOrNull()
                val kids = pid?.let { splitKidsCount[it] } ?: 0
                if (pid != null && pid in idSet) kids + 1 else kids.coerceAtLeast(1)
            }
            (splitKidsCount[t.id] ?: 0) > 0 -> (splitKidsCount[t.id] ?: 0) + 1
            else -> advGroupPrefix(t.externalKey)?.let { advGroupCounts[it] } ?: 1
        }
        val splitGrpKey = when {
            t.externalKey?.startsWith("SPLIT:") == true ->
                "SPLIT:${t.externalKey.removePrefix("SPLIT:").substringBefore(':')}"
            (splitKidsCount[t.id] ?: 0) > 0 -> "SPLIT:${t.id}"
            else -> advGroupPrefix(t.externalKey).orEmpty()
        }

        UiTransaction(
            id = t.id,
            raw = t,
            title = title.ifBlank { catSub },
            amount = Money.toDouble(fx.convert(t.amount, t.currency)),
            kind = kindStr,
            isOwedToYou = isOwed,
            iouAssetIncreases = assetIncreases,
            categoryMain = catMain,
            categorySub = when {
                isIou && cat != null -> cat.name
                isIou -> if (isIncomingSplit) "代收" else debtMove?.kind?.label ?: "往來"
                else -> catSub
            },
            accountId = t.accountId,
            accountName = srcAcc?.name ?: "未指定帳戶",
            toAccountOrContact = dstAcc?.name.orEmpty(),
            note = cleanNote,
            merchantLocation = cleanMerch ?: TxnLabels.merchantOf(t).orEmpty(),
            district = "",
            dateIso = dateIso,
            timeText = timeStr,
            iconKey = iconKeyForCategory(catSub, kindStr),
            splitGroupCount = splitCount,
            splitGroupKey = splitGrpKey,
            splitTagKind = splitTagKind,
            splitTagActor = splitTagActor,
            debtTitleKind = if (debtMove != null && !((debtMove.kind == DebtKind.ADVANCE || isIncomingSplit) && cleanMerch != null)) debtMove.kind.name else "",
            debtTagKind = when {
                !isIou || cat != null -> ""
                isIncomingSplit -> "COLLECT_SPLIT"
                else -> debtMove?.kind?.name ?: "OTHER"
            },
            debtWho = whoName,
        )
    }
    }

    private val computedStateFlow: kotlinx.coroutines.flow.Flow<LedgerlyUiState> = combine(
        baseDataFlow,
        marketFlow,
        extraMetaFlow,
    ) { data, mkt, meta ->
        val period = meta.period
        val news = meta.news
        val syncing = meta.syncing
        val msg = meta.statusMsg

        val accMap = data.accounts.associateBy { it.id }
        val catMap = data.categories.associateBy { it.id }
        val loanIds = data.accounts.filter { it.type == AccountType.LOAN }.map { it.id }.toSet()
        val nowMs = System.currentTimeMillis()
        val currentMonthPrefix = "%04d-%02d".format(period.first, period.second)

        val confirmedTxns = data.confirmedTxns
        // 畫面上的金額一律先換算成基準幣別，不同幣別才能相加
        val fx = displayFx(mkt.settings.baseCurrency, mkt.fxRates.associate { it.currency to it.rate })
        fun inBase(minor: Long, currency: String) = Money.toDouble(fx.convert(minor, currency))
        val uiTxns = mapUiTransactions(confirmedTxns, accMap, catMap, loanIds, data.debtMoves, fx)
        val ymByTxnId = uiTxns.associate { it.id to it.dateIso.take(7) }
        val ym = YearMonth.of(period.first, period.second)
        val sixMonthPrefixes = (5 downTo 0).map { offset ->
            val targetYm = ym.minusMonths(offset.toLong())
            "%04d-%02d".format(targetYm.year, targetYm.monthValue)
        }

        // Build UiAccounts with real monthly flow & 6-month trend using pre-computed year-month strings
        val uiAccounts = data.balances.filter { !it.account.archived && it.account.type != AccountType.LOAN }.map { ab ->
            val acc = ab.account
            val accTxs = confirmedTxns.filter { it.accountId == acc.id || it.toAccountId == acc.id }
            var inflow = 0.0
            var outflow = 0.0
            val sumsByPrefix = HashMap<String, Double>(6)
            accTxs.forEach { t ->
                val prefix = ymByTxnId[t.id] ?: return@forEach
                sumsByPrefix[prefix] = (sumsByPrefix[prefix] ?: 0.0) + inBase(t.amount, t.currency)
                if (prefix == currentMonthPrefix) {
                    when (t.type) {
                        TxnType.INCOME -> if (t.accountId == acc.id) inflow += inBase(t.amount, t.currency)
                        TxnType.EXPENSE -> if (t.accountId == acc.id) outflow += inBase(t.amount, t.currency)
                        TxnType.TRANSFER -> {
                            if (t.toAccountId == acc.id) inflow += t.toAmount?.let { inBase(it, acc.currency) } ?: inBase(t.amount, t.currency)
                            if (t.accountId == acc.id) outflow += inBase(t.amount, t.currency)
                        }
                    }
                }
            }
            val balDouble = inBase(ab.balance, acc.currency)
            val limitPct = if (acc.type == AccountType.CREDIT_CARD && acc.creditLimit > 0) {
                ((abs(ab.balance).toDouble() / acc.creditLimit.toDouble()) * 100.0).toInt().coerceIn(2, 100)
            } else 0

            val sixMonthTotals = sixMonthPrefixes.map { sumsByPrefix[it] ?: 0.0 }
            val maxM = sixMonthTotals.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
            val trend = sixMonthTotals.map { (it / maxM).toFloat().coerceIn(0.18f, 1f) }

            val catLabel = when (acc.type) {
                AccountType.CASH -> "Cash"
                AccountType.BANK -> "Bank"
                AccountType.EWALLET -> "E-Pay"
                AccountType.TRANSIT_CARD -> "Transit"
                AccountType.CREDIT_CARD -> "Card"
                AccountType.BROKERAGE -> "Brokerage"
                else -> "Other"
            }
            val iconKey = when (acc.type) {
                AccountType.CASH -> "atm"
                AccountType.BANK -> "account_balance"
                AccountType.EWALLET -> "wallet"
                AccountType.TRANSIT_CARD -> "directions_subway"
                AccountType.CREDIT_CARD -> "credit_card"
                AccountType.BROKERAGE -> "brokerage"
                else -> "wallet"
            }
            val subText = acc.description?.takeIf { it.isNotBlank() }
                ?: acc.cardLast4?.let { "•••• $it" }
                ?: acc.type.label

            UiAccount(
                id = acc.id,
                raw = acc,
                name = acc.name,
                shortName = acc.name,
                category = catLabel,
                subtitle = subText,
                balance = balDouble,
                inflow = inflow,
                outflow = outflow,
                creditLimitPercent = limitPct,
                iconKey = iconKey,
                sixMonthTrend = trend,
                nativeBalance = Money.toDouble(ab.balance),
                isForeign = !acc.currency.equals(mkt.settings.baseCurrency, ignoreCase = true),
            )
        }.sortedWith(
            compareBy<UiAccount> { if (it.id == mkt.settings.defaultAccountId) 0 else 1 }
                .thenBy { it.raw.sortOrder }
                .thenBy { it.id },
        )

        // Pending Notification Review items (from bounded pending Flow)
        val pendingUi = data.pendingTxns.map { t ->
            val cat = t.categoryId?.let { catMap[it] }
            val parentCat = cat?.parentId?.let { catMap[it] }
            val acc = t.accountId?.let { accMap[it] }
            val src = when (acc?.type) {
                AccountType.CREDIT_CARD -> "card"
                AccountType.EWALLET, AccountType.TRANSIT_CARD -> "epay"
                else -> "other"
            }
            UiPendingLog(
                id = t.id,
                raw = t,
                merchant = TxnLabels.merchantOf(t) ?: TxnLabels.movementTitle(t) ?: cat?.name ?: "通知記帳項目",
                amount = inBase(t.amount, t.currency),
                categoryMain = parentCat?.name ?: cat?.name ?: "一般",
                categorySub = cat?.name ?: "待分類",
                accountName = acc?.name ?: "未指定帳戶",
                source = src,
                timeAgo = formatTimeAgo(nowMs - t.date),
                needsReview = t.categoryId == null || t.accountId == null,
                iconKey = iconKeyForCategory(cat?.name ?: "", "EXPENSE"),
            )
        }

        // Build Stocks (holdings + watchlist)
        val quoteMap = mkt.quotes.associateBy { it.key }
        val holdingMap = mkt.holdings.associateBy { it.market to it.symbol.uppercase() }
        val allSymbols = (mkt.holdings.map { it.market to it.symbol.uppercase() } +
            mkt.settings.watchlist.map { marketOf(it) to it.uppercase() }).distinct()

        val uiStocks = allSymbols.map { (market, sym) ->
            val h = holdingMap[market to sym]
            val q = quoteMap["${market.name}:$sym"]
            val price = q?.price ?: h?.price ?: h?.avgCost ?: 0.0
            val prev = q?.previousClose ?: h?.previousClose ?: price
            val chgPct = if (prev > 0 && price > 0) ((price - prev) / prev) * 100.0 else 0.0
            val alert = mkt.settings.priceAlerts[sym]
            val name = h?.name ?: q?.name ?: TwData.nameOf(sym) ?: sym
            val relatedNews = news.items.filter { n -> sym in n.symbols }.take(4)

            val fetchedSpark = meta.sparklines[sym]
            // 沒有抓到歷史價就留白，不畫推估的假走勢
            val sparkBase = fetchedSpark.orEmpty()
            // 換算後照基準幣別取整（台幣不出現小數零頭）
            fun held(v: Double?) = if (h == null || v == null) 0.0 else if (h.currency.equals(mkt.settings.baseCurrency, true)) v else inBase(Money.toMinor(v), h.currency)
            val toBase = h?.currency?.let { cur -> fx.convert(1_000_000_00L, cur) / 1_000_000_00.0 } ?: 1.0
            UiStock(
                ticker = sym,
                name = name,
                market = market,
                sector = if (market == Market.TW) (if (sym.startsWith("00")) "ETF" else TwData.boardOf(sym)) else stockVenue(sym),
                exchange = if (market == Market.TW) TwData.boardOf(sym) else stockVenue(sym),
                price = price,
                previousClose = prev,
                changePct = chgPct,
                shares = h?.shares ?: 0.0,
                avgCost = h?.avgCost ?: 0.0,
                marketValue = held(h?.marketValue),
                costBasis = held(h?.netCost),
                unrealized = held(h?.unrealized),
                unrealizedPct = h?.unrealizedPct ?: 0.0,
                dividends = held(h?.openDividends),
                isWatchlist = sym in mkt.settings.watchlist,
                alertEnabled = alert != null && (alert.target != null || alert.stop != null),
                alertAbove = alert?.target ?: 0.0,
                alertBelow = alert?.stop ?: 0.0,
                sparkline = sparkBase,
                news = relatedNews,
                toBase = toBase,
            )
        }

        // Build Friends & Splits from LOAN accounts + debtMoves
        val loanBalances = data.balances.filter { it.account.type == AccountType.LOAN && !it.account.archived }
        val friends = loanBalances.map { ab ->
            val name = mkt.settings.loans[ab.account.id]?.counterparty?.takeIf { it.isNotBlank() } ?: ab.account.name
            val initials = name.trim().take(2).uppercase()
            UiFriendSummary(
                accountId = ab.account.id,
                name = name,
                initials = initials,
                netSigned = inBase(ab.balance, ab.account.currency),
            )
        }
        val splits = confirmedTxns.filter { it.accountId in loanIds || it.toAccountId in loanIds }
            .mapNotNull { t ->
                val dm = data.debtMoves[t.id]
                val pid = dm?.personId ?: (if (t.toAccountId in loanIds) t.toAccountId else t.accountId) ?: return@mapNotNull null
                val fName = friends.firstOrNull { it.accountId == pid }?.name ?: accMap[pid]?.name ?: return@mapNotNull null
                val ldt = Instant.ofEpochMilli(t.date).atZone(zone).toLocalDate()
                val amt = inBase(t.amount, t.currency)
                val signed = if (dm != null) {
                    if (dm.kind == com.enwei.ledgerly.data.DebtKind.LEND || dm.kind == com.enwei.ledgerly.data.DebtKind.ADVANCE) {
                        amt
                    } else {
                        -amt
                    }
                } else {
                    if (t.toAccountId == pid) amt else -amt
                }
                UiFriendSplit(
                    id = t.id,
                    friendId = pid,
                    friendName = fName,
                    title = splitTitle(t.merchant),
                    kind = dm?.kind?.name ?: if (t.type == TxnType.EXPENSE) "FRIEND_PAID" else "OTHER",
                    note = t.note.orEmpty(),
                    amountSigned = signed,
                    dateShort = "${ldt.monthValue}/${ldt.dayOfMonth}",
                    dateIso = ldt.format(dateFmt),
                    iconKey = "group",
                    isSettled = dm?.settles == true,
                )
            }

        val fxMap = mkt.fxRates.associate { it.currency to it.rate }

        LedgerlyUiState(
            isLoaded = true,
            selectedYear = period.first,
            selectedMonth = period.second,
            transactions = uiTxns,
            accounts = uiAccounts,
            categories = data.categories.filter { !it.archived },
            pendingLogs = pendingUi,
            stocks = uiStocks,
            friends = friends,
            splits = splits,
            myFriendCode = meta.friendsMeta.code,
            cloudFriends = meta.friendsMeta.cloudFriends,
            friendInbox = meta.friendsMeta.inbox,
            friendSyncBusy = meta.friendsMeta.busy,
            newsData = news,
            settings = mkt.settings,
            totalNotifCount = mkt.notifLogs.size,
            autoAccuracyPct = 96,
            fxRates = fxMap,
            cloudUser = meta.cloudUser,
            aiChat = meta.aiChat,
            isSyncing = syncing,
            statusMessage = msg,
        )
    }

    private val privacyMaskFlow = MutableStateFlow(repo.settings.value.privacyMask)

    val uiState: StateFlow<LedgerlyUiState> = combine(
        computedStateFlow,
        privacyMaskFlow,
    ) { state, mask ->
        if (state.settings.privacyMask == mask) state
        else state.copy(settings = state.settings.copy(privacyMask = mask))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LedgerlyUiState(settings = repo.settings.value),
    )

    fun togglePrivacyMask() {
        val next = !privacyMaskFlow.value
        privacyMaskFlow.value = next
        viewModelScope.launch(Dispatchers.IO) {
            repo.settings.update { it.copy(privacyMask = next) }
        }
    }

    fun clearStatusMessage() {
        statusMsg.value = null
    }

    fun postStatusMessage(message: String) {
        statusMsg.value = message
    }

    fun setPeriod(year: Int, month: Int) {
        selectedPeriod.value = year to month
    }

    fun saveQuickTransaction(
        kind: String, // EXPENSE, INCOME, TRANSFER, IOU
        amountTwd: Double,
        merchant: String,
        catMain: String,
        catSub: String,
        accountName: String,
        toAccountName: String,
        iouLent: Boolean,
        iouContact: String,
        dateIso: String,
        timeText: String,
        note: String,
        manualLat: Double? = null,
        manualLon: Double? = null,
    ) {
        viewModelScope.launch {
            val minor = Money.toMinor(amountTwd.coerceAtLeast(0.01))
            val date = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now())
            val time = runCatching { LocalTime.parse(timeText) }.getOrDefault(LocalTime.now())
            val millis = date.toMillis(time)

            val allAccs = repo.db.accounts().all().filter { !it.archived }
            val srcAcc = allAccs.firstOrNull { it.name == accountName }
                ?: allAccs.firstOrNull { it.type != AccountType.LOAN }

            if (kind == "SPLIT" || kind == "SPLIT_IN") {
                // 好友先付的分帳：建立我應負擔的支出，扣在該好友往來帳戶下（代表我欠對方這筆分攤金額）
                if (kind == "SPLIT" && iouContact.startsWith(PAYER_PREFIX)) {
                    val txnId = saveFriendPaid(
                        TxnEntity(
                            type = TxnType.EXPENSE,
                            amount = 0L,
                            currency = repo.settings.value.baseCurrency,
                            categoryId = resolveOrCreateCategory(TxnType.EXPENSE, catMain, catSub),
                            merchant = merchant.takeIf { it.isNotBlank() && it != "No Store" },
                            note = note.trim().takeIf { it.isNotEmpty() },
                            date = millis,
                            source = TxnSource.MANUAL,
                            status = TxnStatus.CONFIRMED,
                        ),
                        minor, iouContact,
                    )
                    if (txnId != null) recordManualPlace(txnId, manualLat, manualLon)
                    return@launch
                }
                // 分帳：支出時我先付全額，好友那幾份記成他們欠我；收入（代收）時錢先進我帳戶，好友那幾份記成我欠他們。
                // 每人金額由畫面算好（預設平分、零頭由我負擔，也可自訂）；舊格式只有名字時改用平分。
                val income = kind == "SPLIT_IN"
                val entries = iouContact.split('\u001F').map { it.trim() }.filter { it.isNotBlank() }
                val named = entries.map { e ->
                    val parts = e.split('\u001E')
                    parts[0].trim() to parts.getOrNull(1)?.toLongOrNull()
                }.filter { it.first.isNotBlank() }.distinctBy { it.first }
                if (named.isNotEmpty()) {
                    val equalEach = com.enwei.ledgerly.core.SplitCalc.equalPayerCovers(minor, named.size).first
                    // 換算外幣時每人四捨五入，加總可能比總額多幾塊：依序夾回總額內，不要因此整筆變成沒分帳
                    var room = minor
                    val wanted = named.map { (n, m) -> val v = (m ?: equalEach).coerceIn(0L, room); room -= v; n to v }
                    if (wanted.any { it.second > 0 }) {
                        val shares = wanted.map { (n, m) -> repo.debtPerson(n) to m }
                        val type = if (income) TxnType.INCOME else TxnType.EXPENSE
                        val catId = resolveOrCreateCategory(type, catMain, catSub)
                        val accId = srcAcc?.id ?: repo.saveAccount(
                            AccountEntity(name = accountName.ifBlank { "現金" }, type = AccountType.CASH, currency = repo.settings.value.baseCurrency),
                        )
                        val txnId = repo.saveWithSplits(
                            TxnEntity(
                                type = type,
                                amount = minor,
                                currency = repo.settings.value.baseCurrency,
                                accountId = accId,
                                categoryId = catId,
                                merchant = merchant.takeIf { it.isNotBlank() && it != "No Store" },
                                note = note.takeIf { it.isNotBlank() },
                                date = millis,
                                source = TxnSource.MANUAL,
                                status = TxnStatus.CONFIRMED,
                            ),
                            shares = shares,
                        )
                        // 好友同步目前只支援「我先付」的分帳；代收先只記在自己的帳上
                        Friends.afterSave(txnId)
                        recordManualPlace(txnId, manualLat, manualLon)
                        return@launch
                    }
                }
            }

            if (kind == "IOU") {
                val contactName = iouContact.trim().ifBlank { "好友" }
                val loanId = repo.debtPerson(contactName)
                val otherId = srcAcc?.id ?: repo.saveAccount(
                    AccountEntity(name = "現金", type = AccountType.CASH, currency = repo.settings.value.baseCurrency),
                )
                val txnId = repo.saveDebtMove(
                    TxnEntity(
                        type = TxnType.TRANSFER, amount = minor, currency = repo.settings.value.baseCurrency,
                        note = note.trim().takeIf { it.isNotEmpty() }, date = millis,
                        source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED,
                    ),
                    personId = loanId, ownId = otherId, lent = iouLent,
                )
                Friends.afterSave(txnId)
                return@launch
            }

            val txnType = when (kind) {
                "INCOME" -> TxnType.INCOME
                "TRANSFER" -> TxnType.TRANSFER
                else -> TxnType.EXPENSE
            }
            val dstAcc = if (txnType == TxnType.TRANSFER) allAccs.firstOrNull { it.name == toAccountName } else null

            val catId = if (txnType != TxnType.TRANSFER) {
                resolveOrCreateCategory(txnType, catMain, catSub)
            } else null

            val accId = srcAcc?.id ?: repo.saveAccount(
                AccountEntity(name = accountName.ifBlank { "現金" }, type = AccountType.CASH, currency = repo.settings.value.baseCurrency),
            )

            val txnId = repo.saveTxn(
                TxnEntity(
                    type = txnType,
                    amount = minor,
                    currency = repo.settings.value.baseCurrency,
                    accountId = accId,
                    toAccountId = dstAcc?.id,
                    categoryId = catId,
                    merchant = merchant.takeIf { it.isNotBlank() && it != "No Store" },
                    note = note.takeIf { it.isNotBlank() },
                    date = millis,
                    source = TxnSource.MANUAL,
                    status = TxnStatus.CONFIRMED,
                ),
            )
            Friends.afterSave(txnId)
            val appCtx = getApplication<Application>()
            if (manualLat != null && manualLon != null) {
                PlaceHints.record(
                    appCtx,
                    txnId,
                    android.location.Location("manual").apply {
                        latitude = manualLat
                        longitude = manualLon
                    },
                )
            } else if (repo.settings.value.mapModule && PlaceHints.hasPermission(appCtx)) {
                viewModelScope.launch(Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(4_000) { PlaceHints.current(appCtx) }?.let { loc ->
                        PlaceHints.record(appCtx, txnId, loc)
                    }
                }
            }
        }
    }

    private suspend fun recordManualPlace(txnId: Long, lat: Double?, lon: Double?) {
        if (lat == null || lon == null) return
        PlaceHints.record(
            getApplication<Application>(),
            txnId,
            android.location.Location("manual").apply {
                latitude = lat
                longitude = lon
            },
        )
    }

    /**
     * 好友先付：本機只記我的部分（從付款人的往來帳戶付，代表我欠他），總額與其他人的部分另外記下，編輯與同步時才完整。
     * [contacts] 為「付款人＋我的金額，之後每位好友的金額」；沒有我的部分就不用記，回傳 null。
     */
    private suspend fun saveFriendPaid(base: TxnEntity, totalMinor: Long, contacts: String): Long? {
        val rows = contacts.removePrefix(PAYER_PREFIX).split('\u001F').map { it.substringBefore('\u001E').trim() to (it.substringAfter('\u001E', "").toLongOrNull() ?: 0L) }
        val (payer, mine) = rows.firstOrNull() ?: return null
        if (payer.isBlank() || mine <= 0L) {
            statusMsg.value = bi("這筆沒有需要你分攤的金額，所以沒有記帳", "Your share is zero, so nothing was recorded")
            return null
        }
        val payerId = repo.debtPerson(payer)
        val others = rows.drop(1).filter { it.first.isNotBlank() && it.first != payer && it.second > 0L }.distinctBy { it.first }
            .map { (n, v) -> repo.debtPerson(n) to v }
        repo.clearSplitRows(base)
        val id = repo.saveTxn(
            base.copy(
                type = TxnType.EXPENSE, amount = mine, currency = repo.settings.value.baseCurrency, accountId = payerId, toAccountId = null, toAmount = null,
                externalKey = base.externalKey?.takeUnless { it.startsWith("ADV:") || it.startsWith("SPLIT:") },
            ),
        )
        SplitMeta.put(id, maxOf(totalMinor, mine + others.sumOf { it.second }), others)
        Friends.afterSave(id)
        return id
    }

    private suspend fun resolveOrCreateCategory(type: TxnType, main: String, sub: String): Long? {
        val cats = repo.db.categories().all().filter { it.kind == type && !it.archived }
        cats.firstOrNull { it.name == sub }?.let { return it.id }
        cats.firstOrNull { it.name == main }?.let { return it.id }
        if (sub.isBlank()) return cats.firstOrNull()?.id
        val parentId = cats.firstOrNull { it.name == main && it.parentId == null }?.id
        return repo.saveCategory(CategoryEntity(name = sub, kind = type, icon = "", parentId = parentId))
    }

    fun addCustomCategory(isIncome: Boolean, mainName: String, subName: String) {
        val cleanSub = subName.trim()
        val cleanMain = mainName.trim()
        if (cleanSub.isEmpty()) return
        viewModelScope.launch {
            val type = if (isIncome) TxnType.INCOME else TxnType.EXPENSE
            val existing = repo.db.categories().all().filter { it.kind == type && !it.archived }
            val isAddingMain = cleanMain.isEmpty() || cleanMain == cleanSub
            val parentId = if (!isAddingMain) {
                existing.firstOrNull { it.name == cleanMain && it.parentId == null }?.id
                    ?: repo.saveCategory(
                        CategoryEntity(
                            name = cleanMain,
                            kind = type,
                            icon = "",
                            parentId = null,
                            sortOrder = existing.count { it.parentId == null },
                        ),
                    )
            } else {
                null
            }
            if (existing.any { it.name == cleanSub && it.parentId == parentId }) return@launch
            val peerCount = existing.count { it.parentId == parentId }
            repo.saveCategory(
                CategoryEntity(
                    name = cleanSub,
                    kind = type,
                    icon = "",
                    parentId = parentId,
                    sortOrder = peerCount,
                ),
            )
        }
    }

    fun reorderCategories(ordered: List<CategoryEntity>) {
        if (ordered.isEmpty()) return
        viewModelScope.launch {
            repo.reorderCategories(ordered)
        }
    }

    fun deleteCategoriesByIds(ids: Set<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val all = repo.db.categories().all()
            ids.forEach { targetId ->
                all.firstOrNull { it.id == targetId }?.let { repo.deleteCategory(it) }
            }
        }
    }

    fun deleteCustomCategory(isIncome: Boolean, subName: String) {
        val cleanSub = subName.trim()
        if (cleanSub.isEmpty()) return
        viewModelScope.launch {
            val type = if (isIncome) TxnType.INCOME else TxnType.EXPENSE
            val target = repo.db.categories().all().firstOrNull {
                it.kind == type && !it.archived && it.name == cleanSub
            } ?: return@launch
            repo.deleteCategory(target)
        }
    }

    /**
     * 編輯既有的一筆並按「更新」：所有欄位都要存到。
     * 支出／收入：原地更新（同一個 id），類型、主／子分類、帳戶、金額、日期時間、備註一起更新。
     * 轉帳、借貸（往來）或在這幾種之間切換：對象、方向、轉入帳戶牽涉其他紀錄，改成刪掉舊的再照新內容建一筆。
     */
    fun updateTransactionFull(
        id: Long,
        kind: String,
        amountTwd: Double,
        merchant: String,
        catMain: String,
        catSub: String,
        accountName: String,
        toAccountName: String,
        iouLent: Boolean,
        iouContact: String,
        dateIso: String,
        timeText: String,
        note: String,
        manualLat: Double? = null,
        manualLon: Double? = null,
        keepAmount: Boolean = false,
    ) {
        viewModelScope.launch {
            val existing = repo.getTxn(id) ?: return@launch
            val minor = Money.toMinor(amountTwd.coerceAtLeast(0.01))
            val date = runCatching { LocalDate.parse(dateIso) }.getOrNull()
            val time = runCatching { LocalTime.parse(timeText) }.getOrNull()
            val accs = repo.db.accounts().all().filter { !it.archived }
            val loanIds = accs.filter { it.type == AccountType.LOAN }.mapTo(hashSetOf()) { it.id }
            // 原本由好友付、或從往來改成一般收支：畫面沒有對應的帳戶時改用預設帳戶，不能繼續記在好友名下
            val ownId = accs.firstOrNull { it.name == accountName && it.id !in loanIds }?.id
                ?: existing.accountId?.takeIf { it !in loanIds }
                ?: existing.toAccountId?.takeIf { it !in loanIds }
                ?: repo.settings.value.defaultAccountId
                ?: accs.firstOrNull { it.id !in loanIds }?.id
            // 改成不分帳：原本附屬的代墊一起移除
            repo.clearSplitRows(existing)
            SplitMeta.remove(existing.id)
            val base = existing.copy(
                status = TxnStatus.CONFIRMED,
                amount = if (keepAmount) existing.amount else minor,
                currency = if (keepAmount) existing.currency else repo.settings.value.baseCurrency,
                note = note.trim().takeIf { it.isNotEmpty() },
                date = if (date != null) date.toMillis(time ?: LocalTime.NOON) else existing.date,
                externalKey = existing.externalKey?.takeUnless { it.startsWith("ADV:") || it.startsWith("SPLIT:") },
            )
            // 一律更新同一筆（同一個 id）：對方那邊會是「更新」，不會變成刪掉又多一筆
            val savedId = when (kind) {
                "IOU" -> {
                    val own = ownId ?: return@launch
                    repo.saveDebtMove(base, personId = repo.debtPerson(iouContact.trim().ifBlank { "好友" }), ownId = own, lent = iouLent)
                }
                "TRANSFER" -> repo.saveTxn(
                    base.copy(
                        type = TxnType.TRANSFER, accountId = ownId,
                        toAccountId = accs.firstOrNull { it.name == toAccountName }?.id ?: existing.toAccountId,
                        toAmount = existing.toAmount.takeIf { existing.type == TxnType.TRANSFER && (keepAmount || existing.amount == minor) },
                        categoryId = null, merchant = merchant.trim().takeIf { it.isNotEmpty() && it != "No Store" },
                    ),
                )
                else -> {
                    val type = if (kind == "INCOME") TxnType.INCOME else TxnType.EXPENSE
                    val catId = if (catSub.isNotBlank() || catMain.isNotBlank()) {
                        resolveOrCreateCategory(type, catMain.ifBlank { catSub }, catSub.ifBlank { catMain }) ?: existing.categoryId
                    } else existing.categoryId
                    repo.saveTxn(
                        base.copy(
                            type = type, accountId = ownId, toAccountId = null, toAmount = null, categoryId = catId,
                            merchant = merchant.trim().takeIf { it.isNotEmpty() && it != "No Store" },
                        ),
                    )
                }
            }
            recordManualPlace(savedId, manualLat, manualLon)
            Friends.afterSave(savedId)
            noteLocalOnly(savedId)
        }
    }

    /** 改的是好友建立的共用帳：說明只會改到自己的帳本，不讓使用者以為對方也會看到 */
    private fun noteLocalOnly(txnId: Long) {
        if (Friends.isFromFriend(txnId)) statusMsg.value = bi("已更新。這筆是好友建立的，修改只會存在你的帳本", "Updated. A friend created this entry, so your changes stay in your own ledger")
    }

    /**
     * 編輯既有的一筆並改成分帳：保留原本那筆（同一個 id），金額、帳戶、分類、日期一起更新，
     * 再依好友名單建立或更新代墊／代收。原本編輯只更新名稱、金額、分類與備註，分帳和日期都沒存到。
     */
    fun updateTransactionAsSplit(
        id: Long,
        kind: String,
        amountTwd: Double,
        merchant: String,
        catMain: String,
        catSub: String,
        accountName: String,
        contacts: String,
        dateIso: String,
        timeText: String,
        note: String,
        manualLat: Double? = null,
        manualLon: Double? = null,
    ) {
        viewModelScope.launch {
            val existing = repo.getTxn(id) ?: return@launch
            val minor = Money.toMinor(amountTwd.coerceAtLeast(0.01))
            val date = runCatching { LocalDate.parse(dateIso) }.getOrDefault(LocalDate.now())
            val time = runCatching { LocalTime.parse(timeText) }.getOrDefault(LocalTime.now())
            if (kind == "SPLIT" && contacts.startsWith(PAYER_PREFIX)) {
                val savedId = saveFriendPaid(
                    existing.copy(
                        categoryId = resolveOrCreateCategory(TxnType.EXPENSE, catMain, catSub) ?: existing.categoryId,
                        merchant = merchant.trim().takeIf { it.isNotEmpty() && it != "No Store" },
                        note = note.trim().takeIf { it.isNotEmpty() },
                        date = date.toMillis(time),
                        status = TxnStatus.CONFIRMED,
                    ),
                    minor, contacts,
                ) ?: return@launch
                recordManualPlace(savedId, manualLat, manualLon)
                noteLocalOnly(savedId)
                return@launch
            }
            val named = contacts.split('\u001F').map { it.trim() }.filter { it.isNotBlank() }.map { e ->
                val parts = e.split('\u001E')
                parts[0].trim() to parts.getOrNull(1)?.toLongOrNull()
            }.filter { it.first.isNotBlank() }.distinctBy { it.first }
            if (named.isEmpty()) return@launch
            val equalEach = com.enwei.ledgerly.core.SplitCalc.equalPayerCovers(minor, named.size).first
            var room = minor
            val wanted = named.map { (n, m) -> val v = (m ?: equalEach).coerceIn(0L, room); room -= v; n to v }
            val shares = wanted.map { (n, m) -> repo.debtPerson(n) to m }
            val type = if (kind == "SPLIT_IN") TxnType.INCOME else TxnType.EXPENSE
            val allAccs = repo.db.accounts().all().filter { !it.archived }
            val loans = allAccs.filter { it.type == AccountType.LOAN }.mapTo(hashSetOf()) { it.id }
            val accId = allAccs.firstOrNull { it.name == accountName && it.id !in loans }?.id
                ?: existing.accountId?.takeIf { it !in loans }
                ?: repo.settings.value.defaultAccountId
                ?: allAccs.firstOrNull { it.id !in loans }?.id
            val catId = resolveOrCreateCategory(type, catMain, catSub) ?: existing.categoryId
            val txnId = repo.saveWithSplits(
                existing.copy(
                    type = type,
                    amount = minor,
                    currency = repo.settings.value.baseCurrency,
                    accountId = accId,
                    categoryId = catId,
                    merchant = merchant.trim().takeIf { it.isNotEmpty() && it != "No Store" },
                    note = note.trim().takeIf { it.isNotEmpty() },
                    date = date.toMillis(time),
                    status = TxnStatus.CONFIRMED,
                ),
                shares = shares,
            )
            recordManualPlace(txnId, manualLat, manualLon)
            Friends.afterSave(txnId)
            noteLocalOnly(txnId)
        }
    }

    fun deleteTransaction(id: Long, onDeleted: (TxnEntity) -> Unit = {}) {
        viewModelScope.launch {
            val t = repo.getTxn(id) ?: return@launch
            repo.deleteTxn(id)
            onDeleted(t)
        }
    }

    /** 刪除整組分帳，並回傳已刪除的群組清單給「復原」用。 */
    fun deleteSplitGroup(id: Long, onDeleted: (List<TxnEntity>) -> Unit = {}) {
        viewModelScope.launch {
            val gone = repo.deleteSplitGroup(id)
            if (gone.isNotEmpty()) onDeleted(gone)
        }
    }

    /** 批次刪除：預設連同關聯分帳一起刪除（[includeSplitGroups] 為 false 時僅刪所選）。 */
    fun deleteTransactions(
        ids: Collection<Long>,
        includeSplitGroups: Boolean = true,
        onDeleted: (List<TxnEntity>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val targets = if (includeSplitGroups) {
                val all = LinkedHashMap<Long, TxnEntity>()
                ids.mapNotNull { repo.getTxn(it) }.forEach { root ->
                    repo.splitGroupOf(root).forEach { m -> all[m.id] = m }
                }
                all.values.toList()
            } else {
                ids.mapNotNull { repo.getTxn(it) }
            }
            if (targets.isEmpty()) return@launch
            if (includeSplitGroups) {
                val done = HashSet<Long>()
                ids.forEach { id ->
                    if (id !in done) {
                        repo.deleteSplitGroup(id).forEach { done += it.id }
                    }
                }
            } else {
                targets.forEach { repo.deleteTxn(it.id) }
            }
            onDeleted(targets)
        }
    }

    fun restoreTransactions(list: List<TxnEntity>) {
        viewModelScope.launch { repo.restoreGroup(list) }
    }

    fun restoreTransactionGroup(list: List<TxnEntity>) {
        viewModelScope.launch { repo.restoreGroup(list) }
    }

    /** 批次改分類（轉帳不改）／改帳戶 */
    fun setCategoryFor(ids: Collection<Long>, categoryId: Long) {
        viewModelScope.launch {
            ids.mapNotNull { repo.getTxn(it) }.filter { it.type != TxnType.TRANSFER }
                .forEach { repo.saveTxn(it.copy(categoryId = categoryId)); Friends.afterSave(it.id) }
        }
    }

    fun setAccountFor(ids: Collection<Long>, accountId: Long) {
        viewModelScope.launch {
            val loans = repo.db.accounts().all().filter { it.type == AccountType.LOAN }.mapTo(hashSetOf()) { it.id }
            // 往來對象那一側不能換掉：借還款只換自己的帳戶；好友付的支出不從自己的帳戶扣，略過
            fun moved(t: TxnEntity): TxnEntity? = when {
                t.accountId !in loans -> t.copy(accountId = accountId)
                t.type == TxnType.TRANSFER -> t.copy(toAccountId = accountId)
                else -> null
            }
            ids.mapNotNull { repo.getTxn(it) }.forEach { t ->
                // 分帳要整組一起換，代墊的錢才會從同一個帳戶出
                repo.splitGroupOf(t).forEach { row -> moved(row)?.let { repo.saveTxn(it) } }
            }
        }
    }

    /** 待審核批次：確認或略過選取的項目 */
    fun confirmPendingIds(ids: Collection<Long>) {
        viewModelScope.launch {
            ids.mapNotNull { repo.getTxn(it) }.forEach { repo.saveTxn(it.copy(status = TxnStatus.CONFIRMED)) }
        }
    }

    fun dismissPendingIds(ids: Collection<Long>) {
        viewModelScope.launch { ids.forEach { repo.deleteTxn(it) } }
    }

    /** 從一筆交易建立每月固定：下個月同一天開始，不會重複記這個月。回傳下次日期。 */
    fun makeRecurringFrom(id: Long, onDone: (java.time.LocalDate) -> Unit = {}) {
        viewModelScope.launch {
            val t = repo.getTxn(id) ?: return@launch
            val d = java.time.Instant.ofEpochMilli(t.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val next = com.enwei.ledgerly.core.Recurrence.dayInMonth(java.time.YearMonth.from(d).plusMonths(1), d.dayOfMonth)
            val cats = repo.db.categories().all().associateBy { it.id }
            val name = t.merchant?.takeIf { it.isNotBlank() } ?: t.categoryId?.let { cats[it]?.name } ?: "固定支出"
            repo.saveRecurring(com.enwei.ledgerly.data.RecurringEntity(
                name = name, type = t.type, amount = t.amount, currency = t.currency, accountId = t.accountId,
                categoryId = t.categoryId, note = t.note, dayOfMonth = d.dayOfMonth, anchorDate = next.toEpochDay(),
            ))
            onDone(next)
        }
    }

    /** 調整餘額：輸入實際餘額，改期初餘額讓帳面對上，不產生收支紀錄 */
    fun adjustBalance(accountId: Long, actual: Double) {
        viewModelScope.launch {
            val acc = repo.db.accounts().all().firstOrNull { it.id == accountId } ?: return@launch
            val current = uiState.value.accounts.firstOrNull { it.id == accountId }?.nativeBalance ?: return@launch
            val diff = Money.toMinor(actual) - Money.toMinor(current)
            if (diff != 0L) repo.saveAccount(acc.copy(initialBalance = acc.initialBalance + diff))
        }
    }

    fun restoreTransaction(t: TxnEntity) {
        viewModelScope.launch {
            repo.restoreTxn(t)
        }
    }

    data class QuickAddSeed(
        val mode: String,
        val merchant: String,
        val amount: String,
        val catMain: String,
        val catSub: String,
        val editTxId: Long?,
        val accountName: String,
        val dateIso: String,
        val timeText: String,
        val note: String,
        val contact: String = "",
        val lent: Boolean = true,
        val toAccountName: String = "",
        /** 不是主要幣別時才有值 */
        val currency: String = "",
        val splitOn: Boolean = false,
        val splitFriends: List<String> = emptyList(),
        val splitPayer: String? = null,
        val splitCustom: Map<String, String> = emptyMap(),
    )

    suspend fun loadTxnForQuickAdd(txnId: Long): QuickAddSeed? = withContext(Dispatchers.IO) {
        val raw = repo.getTxn(txnId) ?: return@withContext null
        val t = if (raw.externalKey?.startsWith("SPLIT:") == true) {
            repo.splitParent(raw) ?: raw
        } else raw
        val accs = repo.db.accounts().all()
        val accMap = accs.associateBy { it.id }
        val loanIds = accs.filter { it.type == AccountType.LOAN }.mapTo(hashSetOf()) { it.id }
        val cats = repo.db.categories().all().associateBy { it.id }
        val cat = t.categoryId?.let { cats[it] }
        val parentCat = cat?.parentId?.let { cats[it] }

        fun fmtAmount(minor: Long): String {
            val amountDouble = Money.toDouble(minor)
            return if (amountDouble <= 0.0) {
                "0"
            } else if (amountDouble % 1.0 == 0.0) {
                amountDouble.toLong().toString()
            } else {
                "%.2f".format(amountDouble).trimEnd('0').trimEnd('.')
            }
        }

        val dt = Instant.ofEpochMilli(t.date).atZone(ZoneId.systemDefault())
        val dateIso = dt.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val timeText = dt.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
        val defaultCat = if (t.type == TxnType.INCOME) "薪資" else "餐飲"
        val catMainStr = parentCat?.name ?: cat?.name ?: defaultCat
        val catSubStr = cat?.name ?: parentCat?.name ?: defaultCat

        val splitRows = repo.splitsOf(t)
        if (splitRows.isNotEmpty() && (t.type == TxnType.EXPENSE || t.type == TxnType.INCOME)) {
            val incoming = t.type == TxnType.INCOME
            val totalMinor = t.amount + splitRows.sumOf { it.amount }
            val friendShares = splitRows.mapNotNull { row ->
                val pid = if (incoming) row.accountId else row.toAccountId
                accMap[pid]?.name?.let { it to row.amount }
            }
            // 編輯既有分帳時一律保留原本存下來的每人金額（含我自己的部分），避免重開編輯就被重新平分
            val customMap = buildMap<String, String> {
                put("\u0000me", fmtAmount(t.amount))
                friendShares.forEach { (n, m) -> put(n, fmtAmount(m)) }
            }
            return@withContext QuickAddSeed(
                mode = if (incoming) "Income" else "Expense",
                merchant = TxnLabels.merchantOf(t).orEmpty(),
                amount = fmtAmount(totalMinor),
                catMain = catMainStr,
                catSub = catSubStr,
                editTxId = t.id,
                accountName = accMap[t.accountId]?.name.orEmpty(),
                dateIso = dateIso,
                timeText = timeText,
                note = t.note.orEmpty(),
                currency = t.currency.takeIf { !it.equals(repo.settings.value.baseCurrency, ignoreCase = true) }.orEmpty(),
                splitOn = friendShares.isNotEmpty(),
                splitFriends = friendShares.map { it.first }.distinct(),
                splitPayer = null,
                splitCustom = customMap,
            )
        }

        if ((t.type == TxnType.EXPENSE || t.type == TxnType.INCOME) && t.accountId in loanIds) {
            val payerName = accMap[t.accountId]?.name.orEmpty()
            val split = payerName.isNotBlank() && t.type == TxnType.EXPENSE
            // 好友先付時本機只存我的部分：總額與其他人的金額從另外記下的資料還原
            val meta = if (split) SplitMeta.get(t.id) else null
            val others = meta?.others().orEmpty().filter { it.first != t.accountId }.mapNotNull { (id, v) -> accMap[id]?.name?.let { it to v } }
            val total = maxOf(meta?.total ?: 0L, t.amount + others.sumOf { it.second })
            return@withContext QuickAddSeed(
                mode = if (t.type == TxnType.INCOME) "Income" else "Expense",
                merchant = TxnLabels.merchantOf(t).orEmpty(),
                amount = fmtAmount(total),
                catMain = catMainStr,
                catSub = catSubStr,
                editTxId = t.id,
                accountName = "",
                dateIso = dateIso,
                timeText = timeText,
                note = t.note.orEmpty(),
                currency = t.currency.takeIf { !it.equals(repo.settings.value.baseCurrency, ignoreCase = true) }.orEmpty(),
                splitOn = split,
                splitFriends = if (split) listOf(payerName) + others.map { it.first } else emptyList(),
                splitPayer = payerName.takeIf { split },
                splitCustom = if (split) {
                    mapOf("\u0000me" to fmtAmount(t.amount), payerName to fmtAmount(total - t.amount - others.sumOf { it.second })) +
                        others.associate { (n, v) -> n to fmtAmount(v) }
                } else emptyMap(),
            )
        }

        if (t.type == TxnType.TRANSFER && t.externalKey?.startsWith("ADV:") == true) {
            val group = repo.splitGroupOf(t).sortedBy { it.id }
            val lead = group.firstOrNull() ?: t
            val isExpAdv = lead.toAccountId in loanIds
            val totalMinor = group.sumOf { it.amount }
            val friendShares = group.mapNotNull { row ->
                val fid = if (isExpAdv) row.toAccountId else row.accountId
                accMap[fid]?.name?.let { it to row.amount }
            }
            val assetId = if (isExpAdv) lead.accountId else lead.toAccountId
            val customMap = buildMap<String, String> {
                if (friendShares.isNotEmpty()) {
                    put("\u0000me", "0")
                    friendShares.forEach { (n, m) -> put(n, fmtAmount(m)) }
                }
            }
            return@withContext QuickAddSeed(
                mode = if (isExpAdv) "Expense" else "Income",
                merchant = lead.merchant?.removePrefix("代墊：")?.removePrefix("代收：").orEmpty(),
                amount = fmtAmount(totalMinor),
                catMain = catMainStr,
                catSub = catSubStr,
                editTxId = lead.id,
                accountName = assetId?.let { accMap[it]?.name }.orEmpty(),
                dateIso = dateIso,
                timeText = timeText,
                note = lead.note.orEmpty(),
                currency = t.currency.takeIf { !it.equals(repo.settings.value.baseCurrency, ignoreCase = true) }.orEmpty(),
                splitOn = friendShares.isNotEmpty(),
                splitFriends = friendShares.map { it.first }.distinct(),
                splitPayer = null,
                splitCustom = customMap,
            )
        }

        val isIou = t.type == TxnType.TRANSFER && (t.accountId in loanIds || t.toAccountId in loanIds)
        val mode = when {
            isIou -> "IOU"
            t.type == TxnType.INCOME -> "Income"
            t.type == TxnType.TRANSFER -> "Transfer"
            else -> "Expense"
        }
        val assetIncreases = isIou && t.toAccountId != null && t.toAccountId !in loanIds && t.accountId in loanIds
        val displayAccId = if (assetIncreases) t.toAccountId else t.accountId
        val contactId = if (isIou) (if (assetIncreases) t.accountId else t.toAccountId) else null
        QuickAddSeed(
            mode = mode,
            merchant = TxnLabels.merchantOf(t).orEmpty(),
            amount = fmtAmount(t.amount),
            catMain = catMainStr,
            catSub = catSubStr,
            editTxId = t.id,
            accountName = accMap[displayAccId]?.name.orEmpty(),
            dateIso = dateIso,
            timeText = timeText,
            note = t.note.orEmpty(),
            currency = t.currency.takeIf { !it.equals(repo.settings.value.baseCurrency, ignoreCase = true) }.orEmpty(),
            contact = accMap[contactId]?.name.orEmpty(),
            lent = !assetIncreases,
            toAccountName = if (mode == "Transfer") accMap[t.toAccountId]?.name.orEmpty() else "",
        )
    }

    fun confirmPendingItem(item: UiPendingLog) {
        viewModelScope.launch {
            repo.saveTxn(item.raw.copy(status = TxnStatus.CONFIRMED))
        }
    }

    fun assignPendingAccount(txnId: Long, accountId: Long) {
        viewModelScope.launch {
            val cur = repo.getTxn(txnId) ?: return@launch
            repo.saveTxn(cur.copy(accountId = accountId))
        }
    }

    fun dismissPendingItem(item: UiPendingLog) {
        viewModelScope.launch {
            repo.deleteTxn(item.id)
        }
    }

    /** 使用者標記「是廣告」：刪掉這筆並記住關鍵詞，之後同 App 的同類推播自動略過 */
    fun markPendingAsPromo(item: UiPendingLog, onDone: (List<String>) -> Unit = {}) {
        viewModelScope.launch {
            val words = runCatching { repo.learnPromo(item.raw) }.getOrDefault(emptyList())
            repo.deleteTxn(item.id)
            onDone(words)
        }
    }

    fun confirmAllPending() {
        viewModelScope.launch {
            repo.confirmAllPending()
        }
    }

    fun addAccount(req: AddAccountRequest) {
        viewModelScope.launch {
            val finalInit = com.enwei.ledgerly.data.initialBalanceMinor(req.accountType, req.balanceTwd, req.loanOwedToYou)
            val descText = buildString {
                if (req.bankNameOrCode.isNotBlank()) append(req.bankNameOrCode.trim())
                if (req.description.isNotBlank()) {
                    if (isNotEmpty()) append("　")
                    append(req.description.trim())
                }
            }.ifBlank { null }

            repo.saveAccount(
                AccountEntity(
                    name = req.name.trim(),
                    type = req.accountType,
                    currency = req.currency.ifBlank { repo.settings.value.baseCurrency },
                    initialBalance = finalInit,
                    creditLimit = Money.toMinor(req.creditLimitTwd.coerceAtLeast(0.0)),
                    cardLast4 = req.cardLast4.filter { it.isDigit() }.take(4).ifBlank { null },
                    statementDay = req.statementDay?.takeIf { it in 1..31 },
                    dueDay = req.dueDay?.takeIf { it in 1..31 },
                    autopayFromId = if (req.autopayEnabled) req.autopayFromId else null,
                    autopayDay = if (req.autopayEnabled) req.dueDay?.takeIf { it in 1..31 } else null,
                    linkedAccountId = req.linkedAccountId,
                    feeDiscount = req.feeDiscount?.takeIf { it > 0.0 },
                    description = descText,
                ),
            )
        }
    }

    fun addAccount(name: String, category: String, balanceTwd: Double, subtitle: String) {
        val type = when (category) {
            "Cash" -> AccountType.CASH
            "Transit" -> AccountType.TRANSIT_CARD
            "Card" -> AccountType.CREDIT_CARD
            "E-Pay" -> AccountType.EWALLET
            "Brokerage" -> AccountType.BROKERAGE
            "Loan" -> AccountType.LOAN
            "Other" -> AccountType.OTHER
            else -> AccountType.BANK
        }
        addAccount(
            AddAccountRequest(
                name = name,
                accountType = type,
                balanceTwd = balanceTwd,
                description = subtitle,
            ),
        )
    }

    fun updateAccount(entity: AccountEntity) {
        viewModelScope.launch {
            repo.saveAccount(entity)
        }
    }

    fun reorderAccounts(ordered: List<AccountEntity>) {
        if (ordered.isEmpty()) return
        viewModelScope.launch {
            repo.reorderAccounts(ordered)
        }
    }

    fun deleteAccount(accountId: Long) {
        viewModelScope.launch {
            val target = repo.db.accounts().all().firstOrNull { it.id == accountId } ?: return@launch
            repo.deleteAccount(target)
        }
    }

    private fun refreshStockSparklines() {
        viewModelScope.launch {
            val held = runCatching { repo.holdings.first() }.getOrDefault(emptyList())
            val symbols = (held.map { it.market to it.symbol.uppercase() } +
                repo.settings.value.watchlist.map { marketOf(it) to it.uppercase() }).distinct().take(16)
            if (symbols.isEmpty()) return@launch
            val fetched = withContext(Dispatchers.IO) {
                coroutineScope {
                    symbols.map { (mkt, sym) ->
                        async {
                            val bars = runCatching {
                                InvestData.bars(sym, range = "1mo", tw = (mkt == Market.TW), interval = "1d")
                            }.getOrNull()
                            val closes = bars?.close?.takeLast(18)?.map { it.toFloat() }
                            if (closes != null && closes.size >= 2) sym to closes else null
                        }
                    }.awaitAll().filterNotNull().toMap()
                }
            }
            if (fetched.isNotEmpty()) {
                sparkCacheState.value = sparkCacheState.value + fetched
            }
        }
    }

    /** 匯入券商成交明細 CSV；同一筆重複匯入會略過。回傳訊息給畫面顯示 */
    fun importBrokerCsv(uri: android.net.Uri, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val msg = runCatching {
                val bytes = getApplication<android.app.Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error(bi("讀不到檔案", "the file can't be read"))
                // 台灣券商常用 Big5，先試 UTF-8，出現亂碼再改用 Big5
                val utf = bytes.toString(Charsets.UTF_8)
                val text = if ('\uFFFD' in utf) runCatching { String(bytes, charset("Big5")) }.getOrDefault(utf) else utf
                val res = com.enwei.ledgerly.core.BrokerCsv.parse(text)
                if (res.missing.isNotEmpty()) return@runCatching bi("找不到這些欄位：${res.missing.joinToString("、")}。可以先用 Excel 把表頭改成「日期、代號、買賣、股數、價格」再匯入。", "These columns are missing: ${res.missing.joinToString(", ")}. Renaming the headers to 日期, 代號, 買賣, 股數, 價格 in Excel will let it import.")
                val broker = repo.db.accounts().all().firstOrNull { it.type == AccountType.BROKERAGE && !it.archived }?.id
                val existing = repo.db.stocks().allTrades().mapNotNull { it.externalKey }.toSet()
                var added = 0
                res.rows.forEach { r ->
                    val key = com.enwei.ledgerly.core.BrokerCsv.key(r)
                    if (key in existing) return@forEach
                    val id = repo.db.stocks().insertTrade(StockTradeEntity(
                        market = r.market, symbol = r.symbol, name = r.name, side = r.side, shares = r.shares, price = r.price,
                        fee = r.fee, tax = r.tax, currency = com.enwei.ledgerly.core.stockCurrency(r.market, r.symbol),
                        date = r.date.toEpochDay(), brokerAccountId = broker, source = TxnSource.IMPORT, externalKey = key,
                    ))
                    if (id > 0) added++
                }
                buildString {
                    append(bi("已匯入 $added 筆", "Imported $added"))
                    val dup = res.rows.size - added
                    if (dup > 0) append(bi("，$dup 筆之前已匯入過", ", $dup already imported"))
                    if (res.skipped > 0) append(bi("，${res.skipped} 行不是成交紀錄已略過", ", ${res.skipped} non-trade rows skipped"))
                }
            }.getOrElse { bi("匯入失敗：${it.message ?: "檔案格式看不懂"}", "Import failed: ${it.message ?: "unrecognized file format"}") }
            onDone(msg)
        }
    }

    fun addTrade(d: TradeDraft) {
        viewModelScope.launch {
            val q = d.ticker.trim().uppercase()
            val symbol = if (q.all { it.isDigit() || it.isLetter() || it == '-' || it == '.' }) q else {
                TwData.search(getApplication(), q, 1).firstOrNull()?.code ?: q
            }
            val market = marketOf(symbol)
            val name = TwData.nameOf(symbol) ?: stocksName(symbol) ?: symbol
            val broker = d.brokerAccountId?.let { id -> repo.db.accounts().all().firstOrNull { it.id == id } }
            val base = repo.settings.value.feeSettings
            val fees = broker?.feeDiscount?.let { base.copy(discount = it) } ?: base
            val (autoFee, autoTax) = StockCalc.estimate(market, symbol, d.side, d.shares, d.price, fees)
            repo.saveTrade(
                StockTradeEntity(
                    market = market,
                    symbol = symbol,
                    name = name,
                    side = d.side,
                    shares = d.shares,
                    price = d.price,
                    fee = d.fee ?: autoFee,
                    tax = d.tax ?: autoTax,
                    currency = com.enwei.ledgerly.core.stockCurrency(market, symbol),
                    date = d.date.toEpochDay(),
                    brokerAccountId = d.brokerAccountId
                        ?: repo.db.accounts().all().firstOrNull { it.type == AccountType.BROKERAGE && !it.archived }?.id,
                    cashAccountId = d.cashAccountId,
                    note = d.note?.takeIf { it.isNotBlank() },
                    source = TxnSource.MANUAL,
                ),
            )
            if (d.side == StockSide.BUY && symbol !in repo.settings.value.watchlist) {
                repo.settings.update { it.copy(watchlist = it.watchlist + symbol) }
            }
            runCatching { SyncWorker.refreshQuotes(repo) }
        }
    }

    private fun stocksName(symbol: String): String? =
        uiState.value.stocks.firstOrNull { it.ticker.equals(symbol, ignoreCase = true) }?.name?.takeIf { it.isNotBlank() }

    fun addHolding(tickerOrName: String, shares: Int, avgPrice: Double) {
        viewModelScope.launch {
            val q = tickerOrName.trim().uppercase()
            val symbol = if (q.all { it.isDigit() || it.isLetter() || it == '-' }) q else {
                TwData.search(getApplication(), q, 1).firstOrNull()?.code ?: q
            }
            val market = marketOf(symbol)
            val name = TwData.nameOf(symbol) ?: symbol
            val fees = repo.settings.value.feeSettings
            val (fee, _) = StockCalc.estimate(market, symbol, StockSide.BUY, shares.toDouble(), avgPrice, fees)
            val brokerId = repo.db.accounts().all().firstOrNull { it.type == AccountType.BROKERAGE && !it.archived }?.id
            repo.saveTrade(
                StockTradeEntity(
                    market = market,
                    symbol = symbol,
                    name = name,
                    side = StockSide.BUY,
                    shares = shares.toDouble(),
                    price = avgPrice,
                    fee = fee,
                    currency = com.enwei.ledgerly.core.stockCurrency(market, symbol),
                    date = LocalDate.now().toEpochDay(),
                    brokerAccountId = brokerId,
                    source = TxnSource.MANUAL,
                ),
            )
            if (symbol !in repo.settings.value.watchlist) {
                repo.settings.update { it.copy(watchlist = it.watchlist + symbol) }
            }
            runCatching { SyncWorker.refreshQuotes(repo) }
        }
    }

    fun toggleWatchlist(ticker: String) {
        val sym = ticker.trim().uppercase()
        repo.settings.update { st ->
            val next = if (sym in st.watchlist) st.watchlist - sym else st.watchlist + sym
            st.copy(watchlist = next)
        }
        // 剛加入自選：立刻抓一次報價與走勢，不必等使用者手動重新整理
        if (sym in repo.settings.value.watchlist) viewModelScope.launch {
            runCatching { com.enwei.ledgerly.work.SyncWorker.refreshQuotes(repo) }
            refreshStockSparklines()
        }
    }

    fun savePriceAlert(ticker: String, above: Double, below: Double, enabled: Boolean) {
        val sym = ticker.trim().uppercase()
        repo.settings.update { st ->
            val alert = if (enabled) com.enwei.ledgerly.data.priceAlertOf(above, below) else null
            val nextAlerts = if (alert != null) st.priceAlerts + (sym to alert) else st.priceAlerts - sym
            st.copy(priceAlerts = nextAlerts)
        }
    }

    fun addSplitFriend(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repo.debtPerson(clean)
        }
    }

    fun renameSplitFriend(accountId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val acc = repo.db.accounts().get(accountId) ?: return@launch
            repo.saveAccount(acc.copy(name = clean))
            val prevInfo = repo.settings.value.loans[accountId]
            if (prevInfo != null) {
                repo.settings.update { s ->
                    s.copy(loans = s.loans + (accountId to prevInfo.copy(counterparty = clean)))
                }
            }
        }
    }

    fun deleteSplitFriend(accountId: Long) {
        deleteAccount(accountId)
    }

    /**
     * 多人分帳：支援「我先付」與「好友先付」；
     * 我先付時由 Repository.saveWithSplits 拆成支出與代墊；好友先付時以 myShareMinor 記成我方支出並由該好友帳戶承擔（計入我欠對方）。
     */
    fun addSplit(
        title: String,
        totalMinor: Long,
        friendShares: List<Pair<String, Long>>,
        paidByFriendName: String? = null,
        myShareMinor: Long = 0L,
        accountName: String = "",
    ) {
        if (!paidByFriendName.isNullOrBlank()) {
            if (totalMinor <= 0L || myShareMinor <= 0L || myShareMinor > totalMinor) return
            viewModelScope.launch {
                val payer = paidByFriendName.trim()
                val payload = PAYER_PREFIX + (listOf(payer to myShareMinor) + friendShares).joinToString("\u001F") { (n, v) -> n + "\u001E" + v }
                saveFriendPaid(
                    TxnEntity(
                        type = TxnType.EXPENSE,
                        amount = 0L,
                        currency = repo.settings.value.baseCurrency,
                        merchant = title.trim().ifBlank { "好友分帳" },
                        date = System.currentTimeMillis(),
                        source = TxnSource.MANUAL,
                        status = TxnStatus.CONFIRMED,
                    ),
                    totalMinor, payload,
                )
            }
            return
        }
        val parts = friendShares.filter { it.first.isNotBlank() && it.second > 0L }
        if (totalMinor <= 0L || parts.isEmpty() || parts.sumOf { it.second } > totalMinor) return
        viewModelScope.launch {
            val shares = parts.map { (name, minor) -> repo.debtPerson(name.trim()) to minor }
            val allAccs = repo.db.accounts().all().filter { !it.archived && it.type != AccountType.LOAN }
            val payAccId = allAccs.firstOrNull { it.name == accountName.trim() }?.id
                ?: repo.settings.value.defaultAccountId
                ?: allAccs.firstOrNull()?.id
            val txnId = repo.saveWithSplits(
                TxnEntity(
                    type = TxnType.EXPENSE,
                    amount = totalMinor,
                    currency = repo.settings.value.baseCurrency,
                    accountId = payAccId,
                    merchant = title.trim().ifBlank { "好友分帳" },
                    date = System.currentTimeMillis(),
                    source = TxnSource.MANUAL,
                    status = TxnStatus.CONFIRMED,
                ),
                shares = shares,
            )
            Friends.afterSave(txnId)
        }
    }

    /** App 開著時定時檢查好友的共用帳（不顯示訊息）：對方記的分帳幾秒內就會出現 */
    suspend fun pollFriendsQuietly() {
        if (Cloud.user.value == null || !Cloud.configured || friendSyncBusyState.value) return
        withContext(Dispatchers.IO) { runCatching { Friends.sync() } }
    }

    fun refreshFriends() {
        if (friendSyncBusyState.value) return
        viewModelScope.launch {
            friendSyncBusyState.value = true
            try {
                if (Cloud.user.value == null || !Cloud.configured) {
                    statusMsg.value = if (!Cloud.configured) bi("雲端好友服務尚未設定", "Cloud friends is not set up yet") else bi("請先登入 Google 雲端帳號", "Please sign in with Google first")
                    return@launch
                }
                val ok = withContext(Dispatchers.IO) { runCatching { Friends.sync() }.getOrDefault(false) }
                statusMsg.value = if (ok) bi("好友與共用帳已同步", "Friends and shared entries are up to date") else bi("好友同步失敗，請稍後再試", "Couldn't sync friends. Please try again later")
            } finally {
                friendSyncBusyState.value = false
            }
        }
    }

    fun addFriendByCode(rawCode: String) {
        val cleaned = normalizeFriendCode(rawCode)
        if (cleaned.length < 4) {
            statusMsg.value = bi("請輸入正確的 6 碼好友代碼", "Please check the 6-character friend code")
            return
        }
        viewModelScope.launch {
            friendSyncBusyState.value = true
            try {
                val msg = withContext(Dispatchers.IO) {
                    runCatching { Friends.addByCode(cleaned) }.getOrElse { friendlyError(it) }
                }
                statusMsg.value = msg
            } finally {
                friendSyncBusyState.value = false
            }
        }
    }

    fun acceptFriendRequest(friend: Friends.Friend) {
        viewModelScope.launch {
            friendSyncBusyState.value = true
            try {
                val res = withContext(Dispatchers.IO) { runCatching { Friends.accept(friend) } }
                statusMsg.value = res.fold(
                    onSuccess = { bi("已接受 ${friend.name} 的好友邀請", "${friend.name} is now your friend") },
                    onFailure = { friendlyError(it) },
                )
            } finally {
                friendSyncBusyState.value = false
            }
        }
    }

    fun removeFriendRequest(friend: Friends.Friend) {
        viewModelScope.launch {
            friendSyncBusyState.value = true
            try {
                val res = withContext(Dispatchers.IO) { runCatching { Friends.remove(friend) } }
                statusMsg.value = res.fold(
                    onSuccess = { bi("已移除 ${friend.name}", "${friend.name} was removed") },
                    onFailure = { friendlyError(it) },
                )
            } finally {
                friendSyncBusyState.value = false
            }
        }
    }

    /** 將已互連的 App 好友直接建立成（或取用）本地分帳好友並自動綁定同步，支援自訂顯示名稱 */
    fun useCloudFriendDirectly(friend: Friends.Friend, customName: String = friend.name) {
        val clean = customName.trim().ifBlank { friend.name.trim() }.ifBlank { "好友" }
        viewModelScope.launch {
            val accId = repo.debtPerson(clean)
            Friends.link(accId, friend.uid)
            statusMsg.value = bi("已將 $clean 設為分帳好友並啟用雲端同步", "$clean is now a split friend with cloud sync")
        }
    }

    /** 將已互連的 App 好友連結至既有的本地分帳／往來帳戶 */
    fun linkCloudFriendToExisting(friend: Friends.Friend, accountId: Long) {
        viewModelScope.launch {
            Friends.link(accountId, friend.uid)
            val targetName = repo.db.accounts().get(accountId)?.name ?: friend.name
            statusMsg.value = bi("已將雲端好友 ${friend.name} 連結至 $targetName", "${friend.name} is now linked to $targetName")
        }
    }

    /** [mergeInto]：使用者選擇併入的那筆（自己先記過的同一筆），null 代表另外新增 */
    fun applyFriendShare(share: Friends.Share, accountId: Long? = null, mergeInto: Long? = null) {
        viewModelScope.launch {
            friendSyncBusyState.value = true
            try {
                val chosenAcc = accountId ?: uiState.value.settings.defaultAccountId
                    ?: uiState.value.cashAndBankAccounts.firstOrNull()?.id
                val known = Friends.linkedTxn(share) != null
                val gone = share.goneFor(Cloud.user.value?.uid.orEmpty())
                val res = withContext(Dispatchers.IO) { runCatching { Friends.apply(share, accountId = chosenAcc, mergeInto = mergeInto) } }
                statusMsg.value = res.fold(
                    onSuccess = {
                        when {
                            gone -> bi("已同步移除：${share.title}", "Removed: ${share.title}")
                            known -> bi("已更新共用帳：${share.title}", "Shared entry updated: ${share.title}")
                            else -> bi("已加入共用帳：${share.title}", "Shared entry added: ${share.title}")
                        }
                    },
                    onFailure = { friendlyError(it) },
                )
            } finally {
                friendSyncBusyState.value = false
            }
        }
    }

    fun skipFriendShare(share: Friends.Share) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { Friends.skip(share) } }
            statusMsg.value = res.fold(onSuccess = { bi("已略過共用帳：${share.title}", "Shared entry skipped: ${share.title}") }, onFailure = { friendlyError(it) })
        }
    }

    private fun normalizeFriendCode(raw: String): String {
        val trimmed = raw.trim()
        val uriMatch = Regex("""friend/([A-Za-z0-9]{4,12})""", RegexOption.IGNORE_CASE).find(trimmed)
        if (uriMatch != null) return uriMatch.groupValues[1].uppercase()
        return trimmed.uppercase().filter { it.isLetterOrDigit() }
    }

    private var fullRefreshJob: kotlinx.coroutines.Job? = null
    private var quoteRefreshJob: kotlinx.coroutines.Job? = null

    /** 使用者主動按了重新整理：背景更新進行中時，改成顯示進度並在完成後回報 */
    private var refreshAnnounced = false

    /**
     * 停在股票頁時的自動更新：只抓報價，不顯示轉圈。
     * 第一次進來一定更新一次；之後只在持股所在的市場開盤時才更新。新聞隔 30 分鐘才跟著更新。
     */
    fun autoRefreshQuotes(first: Boolean) {
        if (fullRefreshJob?.isActive == true || quoteRefreshJob?.isActive == true) return
        if (System.currentTimeMillis() - newsState.value.lastSyncMs > 30 * 60_000L) {
            refreshMarketAndNews(silent = true)
            return
        }
        quoteRefreshJob = viewModelScope.launch {
            runCatching {
                val now = java.time.Instant.now()
                val symbols = withContext(Dispatchers.IO) { repo.allTrades().map { it.symbol.uppercase() } } + repo.settings.value.watchlist
                if (!first && symbols.none { com.enwei.ledgerly.core.MarketHours.isOpen(it, now) }) return@launch
                SyncWorker.refreshQuotes(repo)
                if (first) {
                    SyncWorker.refreshFx(repo)
                    refreshStockSparklines()
                }
            }
        }
    }

    fun refreshMarketAndNews(silent: Boolean = false) {
        if (!silent) {
            refreshAnnounced = true
            syncingState.value = true
        }
        if (fullRefreshJob?.isActive == true) return
        fullRefreshJob = viewModelScope.launch {
            // 還沒有任何新聞時才需要讓畫面顯示載入中
            if (newsState.value.items.isEmpty()) syncingState.value = true
            try {
                val appCtx = getApplication<Application>()
                val quotesOk = runCatching { SyncWorker.refreshQuotes(repo) }.isSuccess
                val fxOk = runCatching { SyncWorker.refreshFx(repo) }.isSuccess
                refreshStockSparklines()
                withContext(Dispatchers.IO) {
                    runCatching { StoreMapClient.sync(appCtx) }
                    if (Cloud.user.value != null) {
                        runCatching { Friends.sync() }
                    }
                }
                var lastStep: String? = null
                val newsRes = withContext(Dispatchers.IO) {
                    runCatching {
                        repo.refreshNews(newsDataset, onStep = { step -> lastStep = step })
                    }
                }
                // 同步伺服器最新公共每日報告（若比本地報告新就覆蓋，避免永遠卡在舊報告日期）
                val curStore = newsDataset.load()
                val rep = withContext(Dispatchers.IO) { cachedServerReport(appCtx, curStore.items.size) }
                if (rep != null && mergeNewerServerReport(curStore.report, rep) != curStore.report) {
                    newsDataset.update { cur ->
                        val next = mergeNewerServerReport(cur.report, rep)
                        if (next != cur.report) cur.copy(report = next) else cur
                    }
                }
                newsState.value = loadNewsData()
                if (refreshAnnounced) {
                    val err = newsRes.exceptionOrNull()
                    statusMsg.value = when {
                        err != null -> friendlyError(err)
                        lastStep?.contains("無法") == true || lastStep?.contains("失敗") == true -> lastStep
                        quotesOk || fxOk || newsRes.isSuccess -> bi("已同步市場與持股新聞", "Prices and news are up to date")
                        else -> lastStep ?: bi("已同步伺服器資料", "Up to date")
                    }
                }
            } finally {
                refreshAnnounced = false
                syncingState.value = false
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        repo.settings.update { old ->
            val new = transform(old)
            if (new.baseCurrency.equals(old.baseCurrency, ignoreCase = true)) return@update new
            // 換基準幣別：預算與月收入是以舊幣別填的，一起換算
            val fx = displayFx(new.baseCurrency, uiState.value.fxRates)
            new.copy(
                budgets = new.budgets.mapValues { (_, v) -> fx.convert(v, old.baseCurrency) },
                monthlyIncome = fx.convert(new.monthlyIncome, old.baseCurrency),
            )
        }
        privacyMaskFlow.value = repo.settings.value.privacyMask
    }

    fun exportEncryptedBackupToUri(context: Context, uri: Uri, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        FullBackupIO.export(repo, BuildConfig.VERSION_NAME, out)
                    } ?: error("無法寫入備份檔案")
                    repo.settings.update { it.copy(lastAutoBackup = System.currentTimeMillis(), lastAutoBackupError = "") }
                }
            }
            onDone(result)
        }
    }

    fun importEncryptedBackupFromUri(
        context: Context,
        uri: Uri,
        password: String?,
        onDone: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val backup = context.contentResolver.openInputStream(uri)?.use { input ->
                        FullBackupIO.read(input, password?.takeIf { it.isNotEmpty() }?.toCharArray())
                    } ?: error("無法讀取備份檔案")
                    FullBackupIO.restore(repo, backup)
                }
            }
            if (result.isSuccess) statusMsg.value = bi("已成功還原備份資料", "Backup restored")
            onDone(result)
        }
    }

    suspend fun searchHistory(query: String): List<UiTransaction> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val accs = repo.db.accounts().all().associateBy { it.id }
        val cats = repo.db.categories().all().associateBy { it.id }
        val loanIds = accs.values.filter { it.type == AccountType.LOAN }.map { it.id }.toSet()
        val fx = displayFx(repo.settings.value.baseCurrency, repo.db.fx().all().associate { it.currency to it.rate })
        // 帶入往來類型，較早的代墊、還款在搜尋結果裡才會和首頁顯示一樣
        mapUiTransactions(repo.searchConfirmed(q), accs, cats, loanIds, repo.debtMoves.first(), fx)
    }

    fun checkAppUpdate(onResult: (Result<ReleaseInfo?>) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val info = Updater.latest(repo.settings.value.githubToken)
                    if (info != null && Updater.isNewer(info)) info else null
                }
            }
            onResult(res)
        }
    }

    fun downloadAndInstallUpdate(
        context: Context,
        info: ReleaseInfo,
        onProgress: (Float) -> Unit,
        onDone: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val apk = Updater.download(context, info, repo.settings.value.githubToken, onProgress)
                Updater.install(context, apk)
            }
            onDone(res)
        }
    }

    fun signInCloud(context: Context) {
        viewModelScope.launch {
            val res = runCatching {
                val user = Cloud.signIn(context)
                Friends.sync()
                DriveBackup.setEnabled(true)
                user
            }
            res.fold(
                onSuccess = { u ->
                    statusMsg.value = bi("已登入雲端帳號：${u.name.ifBlank { u.email }}", "Signed in as ${u.name.ifBlank { u.email }}")
                    checkOrRestoreDriveBackup(context, userInitiated = false)
                },
                onFailure = { e ->
                    statusMsg.value = friendlyError(e)
                },
            )
        }
    }

    fun signOutCloud() {
        Cloud.signOut()
        DriveBackup.resetOnSignOut()
        statusMsg.value = bi("已登出 Google 雲端帳號", "Signed out of Google")
    }

    fun checkOrRestoreDriveBackup(context: Context, userInitiated: Boolean = true) {
        if (driveBusy.value) return
        viewModelScope.launch {
            if (Cloud.user.value == null) {
                val signRes = runCatching {
                    val user = Cloud.signIn(context)
                    Friends.sync()
                    DriveBackup.setEnabled(true)
                    user
                }
                if (signRes.isFailure) {
                    statusMsg.value = friendlyError(signRes.exceptionOrNull()!!)
                    return@launch
                }
            }
            driveBusy.value = true
            try {
                val token = try {
                    withContext(Dispatchers.IO) { DriveBackup.token(context) }
                } catch (c: DriveBackup.NeedsConsent) {
                    pendingDriveConsent.value = c.result to (if (userInitiated) PendingDriveOp.RESTORE_NOW else PendingDriveOp.AUTO_CHECK_RESTORE)
                    return@launch
                } catch (e: Exception) {
                    if (userInitiated) statusMsg.value = friendlyError(e)
                    return@launch
                }
                performDriveRestoreWithToken(context, token, userInitiated = userInitiated)
            } finally {
                driveBusy.value = false
            }
        }
    }

    fun backupToDriveNow(context: Context) {
        if (driveBusy.value) return
        viewModelScope.launch {
            if (Cloud.user.value == null) {
                val signRes = runCatching {
                    val user = Cloud.signIn(context)
                    Friends.sync()
                    DriveBackup.setEnabled(true)
                    user
                }
                if (signRes.isFailure) {
                    statusMsg.value = friendlyError(signRes.exceptionOrNull()!!)
                    return@launch
                }
            }
            DriveBackup.setEnabled(true)
            driveBusy.value = true
            try {
                val token = try {
                    withContext(Dispatchers.IO) { DriveBackup.token(context) }
                } catch (c: DriveBackup.NeedsConsent) {
                    pendingDriveConsent.value = c.result to PendingDriveOp.BACKUP_NOW
                    return@launch
                } catch (e: Exception) {
                    statusMsg.value = friendlyError(e)
                    return@launch
                }
                val r = DriveBackup.backupNow(context, token)
                statusMsg.value = r.fold(
                    onSuccess = { bi("已完整備份至 Google 雲端硬碟", "Backed up to Google Drive") },
                    onFailure = { friendlyError(it) },
                )
            } finally {
                driveBusy.value = false
            }
        }
    }

    fun completeDriveConsent(context: Context, op: PendingDriveOp, resultData: android.content.Intent?) {
        pendingDriveConsent.value = null
        if (resultData == null) {
            if (op != PendingDriveOp.AUTO_CHECK_RESTORE) {
                statusMsg.value = bi("未授權 Google 雲端硬碟存取", "Google Drive access was not granted")
            }
            return
        }
        viewModelScope.launch {
            driveBusy.value = true
            try {
                val token = runCatching { withContext(Dispatchers.IO) { DriveBackup.tokenFromIntent(context, resultData) } }
                    .getOrElse { e ->
                        statusMsg.value = friendlyError(e)
                        return@launch
                    }
                if (op == PendingDriveOp.BACKUP_NOW) {
                    DriveBackup.setEnabled(true)
                    val r = DriveBackup.backupNow(context, token)
                    statusMsg.value = r.fold(
                        onSuccess = { bi("已完整備份至 Google 雲端硬碟", "Backed up to Google Drive") },
                        onFailure = { friendlyError(it) },
                    )
                } else {
                    performDriveRestoreWithToken(context, token, userInitiated = op == PendingDriveOp.RESTORE_NOW)
                }
            } finally {
                driveBusy.value = false
            }
        }
    }

    private suspend fun performDriveRestoreWithToken(context: Context, token: String, userInitiated: Boolean) {
        val remotes = runCatching { withContext(Dispatchers.IO) { DriveBackup.list(token) } }
            .getOrElse { e ->
                if (userInitiated) statusMsg.value = friendlyError(e)
                return
            }
        val latest = remotes.firstOrNull()
        if (latest == null) {
            if (userInitiated) {
                statusMsg.value = bi("Google 雲端硬碟尚無歷史備份檔案", "No backup in Google Drive yet")
            } else {
                val hasLocal = withContext(Dispatchers.IO) { repo.db.txns().all().isNotEmpty() }
                if (hasLocal) {
                    val r = DriveBackup.backupNow(context, token)
                    if (r.isSuccess) statusMsg.value = bi("已為此帳號建立第一份 Google 雲端備份", "First Google Drive backup created")
                }
            }
            return
        }
        val tmp = runCatching { withContext(Dispatchers.IO) { DriveBackup.download(context, token, latest.id) } }
            .getOrElse { e ->
                statusMsg.value = friendlyError(e)
                return
            }
        try {
            val backup = withContext(Dispatchers.IO) {
                tmp.inputStream().use { FullBackupIO.read(it, null) }
            }
            val hasLocalTxns = withContext(Dispatchers.IO) { repo.db.txns().all().isNotEmpty() }
            if (!userInitiated && !hasLocalTxns) {
                withContext(Dispatchers.IO) { FullBackupIO.restore(repo, backup, snapshot = false) }
                DriveBackup.markRestored(latest.modified)
                tmp.delete()
                statusMsg.value = bi("已自動從 Google 雲端硬碟匯入歷史備份（${backup.transactions.size} 筆交易）", "Restored from Google Drive (${backup.transactions.size} entries)")
            } else {
                pendingDriveRestorePrompt.value = DriveRestorePrompt.ConfirmOverwrite(
                    fileId = latest.id,
                    modifiedTime = latest.modified,
                    txCount = backup.transactions.size,
                    accountCount = backup.accounts.size,
                    tempFile = tmp,
                    backup = backup,
                )
            }
        } catch (_: FullBackupIO.PasswordNeeded) {
            pendingDriveRestorePrompt.value = DriveRestorePrompt.NeedsPassword(
                fileId = latest.id,
                modifiedTime = latest.modified,
                tempFile = tmp,
                wrongPassword = false,
                forcePromptAfterUnlock = userInitiated,
            )
        } catch (e: Exception) {
            tmp.delete()
            statusMsg.value = friendlyError(e)
        }
    }

    fun submitDriveRestorePassword(password: String) {
        val cur = pendingDriveRestorePrompt.value as? DriveRestorePrompt.NeedsPassword ?: return
        viewModelScope.launch {
            driveBusy.value = true
            try {
                val backup = try {
                    withContext(Dispatchers.IO) {
                        cur.tempFile.inputStream().use { FullBackupIO.read(it, password.toCharArray()) }
                    }
                } catch (_: FullBackupIO.PasswordNeeded) {
                    pendingDriveRestorePrompt.value = cur.copy(wrongPassword = true)
                    return@launch
                } catch (e: Exception) {
                    cur.tempFile.delete()
                    pendingDriveRestorePrompt.value = null
                    statusMsg.value = friendlyError(e)
                    return@launch
                }
                val hasLocalTxns = withContext(Dispatchers.IO) { repo.db.txns().all().isNotEmpty() }
                if (!cur.forcePromptAfterUnlock && !hasLocalTxns) {
                    withContext(Dispatchers.IO) { FullBackupIO.restore(repo, backup, snapshot = false) }
                    DriveBackup.markRestored(cur.modifiedTime)
                    cur.tempFile.delete()
                    pendingDriveRestorePrompt.value = null
                    statusMsg.value = bi("已自動從 Google 雲端硬碟匯入歷史備份（${backup.transactions.size} 筆交易）", "Restored from Google Drive (${backup.transactions.size} entries)")
                } else {
                    pendingDriveRestorePrompt.value = DriveRestorePrompt.ConfirmOverwrite(
                        fileId = cur.fileId,
                        modifiedTime = cur.modifiedTime,
                        txCount = backup.transactions.size,
                        accountCount = backup.accounts.size,
                        tempFile = cur.tempFile,
                        backup = backup,
                    )
                }
            } finally {
                driveBusy.value = false
            }
        }
    }

    fun confirmDriveOverwriteRestore() {
        val cur = pendingDriveRestorePrompt.value as? DriveRestorePrompt.ConfirmOverwrite ?: return
        viewModelScope.launch {
            driveBusy.value = true
            try {
                withContext(Dispatchers.IO) {
                    FullBackupIO.restore(repo, cur.backup, snapshot = true)
                }
                DriveBackup.markRestored(cur.modifiedTime)
                cur.tempFile.delete()
                pendingDriveRestorePrompt.value = null
                statusMsg.value = bi("已從 Google 雲端硬碟還原備份（${cur.txCount} 筆交易）", "Restored from Google Drive (${cur.txCount} entries)")
            } catch (e: Exception) {
                cur.tempFile.delete()
                pendingDriveRestorePrompt.value = null
                statusMsg.value = friendlyError(e)
            } finally {
                driveBusy.value = false
            }
        }
    }

    fun dismissDriveRestorePrompt() {
        when (val p = pendingDriveRestorePrompt.value) {
            is DriveRestorePrompt.ConfirmOverwrite -> p.tempFile.delete()
            is DriveRestorePrompt.NeedsPassword -> p.tempFile.delete()
            null -> Unit
        }
        pendingDriveRestorePrompt.value = null
    }

    fun askServerStockAi(question: String) {
        val q = question.trim()
        if (q.isBlank() || aiChatState.value.isLoading) return
        viewModelScope.launch {
            aiChatState.value = UiAiChatState(question = q, isLoading = true)
            val state = uiState.value
            val holdings = state.holdings.map { it.ticker }
            val candidates = state.stocks.map { it.ticker to it.name }
            val payload = AskPayload.build(q, candidates, holdings)
            val res = LedgerlyApi.chat(payload)
            res.fold(
                onSuccess = { ans ->
                    aiChatState.value = UiAiChatState(question = q, answer = ans, isLoading = false)
                },
                onFailure = { err ->
                    aiChatState.value = UiAiChatState(question = q, isLoading = false, error = friendlyError(err))
                },
            )
        }
    }

    fun recentMerchantPresets(): List<String> {
        // 只取真正的店家：轉帳、借貸的「代墊／代收／還款」等標記不算商家
        val bookkeepingTags = listOf("代墊", "代收", "還款", "轉帳", "收款", "分帳", "共用帳")
        val fromTx = uiState.value.transactions
            .filter { it.kind == "EXPENSE" || it.kind == "INCOME" }
            .map { it.merchantLocation.trim() }
            .filter { m -> m.isNotBlank() && bookkeepingTags.none { m.startsWith(it) } }
            .distinct().take(4)
        return if (fromTx.isNotEmpty()) fromTx else listOf("7-ELEVEN", "全聯福利中心", "星巴克", "台北捷運")
    }

    private fun iconKeyForCategory(sub: String, kind: String): String = categoryIconKey(sub, kind)

    private fun formatTimeAgo(diffMs: Long): String {
        val mins = (diffMs / 60_000L).coerceAtLeast(1L)
        return when {
            mins < 60L -> "${mins}m"
            mins < 1440L -> "${mins / 60L}h"
            else -> "${mins / 1440L}d"
        }
    }

    private data class DataBundle(
        val confirmedTxns: List<TxnEntity>,
        val pendingTxns: List<TxnEntity>,
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val balances: List<com.enwei.ledgerly.data.AccountBalance>,
        val debtMoves: Map<Long, com.enwei.ledgerly.data.DebtMove>,
    )

    private data class FriendsMetaBundle(
        val code: String = "",
        val cloudFriends: List<Friends.Friend> = emptyList(),
        val inbox: List<Friends.Share> = emptyList(),
        val busy: Boolean = false,
    )

    private data class QuadBundle(
        val cloudUser: Cloud.User?,
        val aiChat: UiAiChatState,
        val sparklines: Map<String, List<Float>>,
        val friendsMeta: FriendsMetaBundle,
    )

    private data class ExtraMetaBundle(
        val period: Pair<Int, Int>,
        val news: UiNewsData,
        val syncing: Boolean,
        val statusMsg: String?,
        val cloudUser: Cloud.User?,
        val aiChat: UiAiChatState,
        val sparklines: Map<String, List<Float>> = emptyMap(),
        val friendsMeta: FriendsMetaBundle = FriendsMetaBundle(),
    )

    private data class MarketBundle(
        val holdings: List<com.enwei.ledgerly.data.HoldingView>,
        val quotes: List<com.enwei.ledgerly.data.QuoteEntity>,
        val fxRates: List<com.enwei.ledgerly.data.FxRateEntity>,
        val notifLogs: List<com.enwei.ledgerly.data.NotificationLogEntity>,
        val settings: AppSettings,
    )
}

class LedgerlyViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LedgerlyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LedgerlyViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

/** 交易所簡稱：依代號後綴（.T 東證、.KS／.KQ 韓國），其餘英文代號為美股 */
internal fun stockVenue(sym: String): String {
    val u = sym.uppercase()
    return when {
        u.endsWith(".T") -> "TSE"
        u.endsWith(".KS") -> "KOSPI"
        u.endsWith(".KQ") -> "KOSDAQ"
        u.endsWith(".HK") -> "HKEX"
        else -> "US"
    }
}

/** 換算用的匯率：以抓到的匯率為主，還沒抓到的幣別用內建的概略值，不會直接當成 1:1 相加 */
internal fun displayFx(base: String, rates: Map<String, Double>): com.enwei.ledgerly.core.FxConverter {
    val perTwd = rates["TWD"]?.takeIf { it > 0.0 } ?: if (rates.isEmpty() || base.equals("TWD", ignoreCase = true)) 1.0
        else 1.0 / (com.enwei.ledgerly.ui.theme.SupportedCurrencies.firstOrNull { it.code.equals(base, ignoreCase = true) }?.defaultRateFromTwd ?: 1.0)
    val defaults = com.enwei.ledgerly.ui.theme.SupportedCurrencies.associate { it.code to it.defaultRateFromTwd * perTwd }
    return com.enwei.ledgerly.core.FxConverter(base, defaults + rates.filterValues { it > 0.0 })
}

/** 股價、均價、警示價：一律用該市場的原幣顯示 */
internal fun nativePriceText(market: Market, ticker: String, value: Double): String =
    (if (market == Market.TW) "NT$" else stockCurrencySymbol(ticker)) + " " + when {
        value >= 1000 && value % 1.0 == 0.0 -> String.format(Locale.US, "%,.0f", value)
        market == Market.TW -> String.format(Locale.US, "%,.2f", value).trimEnd('0').trimEnd('.')
        else -> String.format(Locale.US, "%,.2f", value)
    }

/** 報價的原幣符號：非台股的報價是當地貨幣，不能套台幣格式 */
internal fun stockCurrencySymbol(sym: String): String {
    val u = sym.uppercase()
    return when {
        u.endsWith(".T") -> "¥"
        u.endsWith(".KS") || u.endsWith(".KQ") -> "₩"
        u.endsWith(".HK") -> "HK$"
        else -> "US$"
    }
}

/** 分類名稱對應的圖示（交易列和選分類用同一套） */
fun categoryIconKey(sub: String, kind: String): String {
    val s = sub.lowercase(Locale.ROOT)
    return when {
        kind == "TRANSFER" -> "swap_horiz"
        kind == "IOU" -> "group"
        kind == "INCOME" -> "payments"
        // 中、日、英的預設分類名稱都對得到圖示
        "咖啡" in s || "coffee" in s || "飲" in s || "カフェ" in s -> "local_cafe"
        "旅" in s || "travel" in s || "機票" in s || "flight" in s || "住宿" in s || "lodging" in s || "宿泊" in s -> "flight"
        "加油" in s || "停車" in s || "過路" in s || "保養" in s || "fuel" in s || "parking" in s || "toll" in s || "ガソリン" in s || "駐車" in s -> "car"
        "交通" in s || "捷運" in s || "commute" in s || "公車" in s || "運輸" in s || "transit" in s || "transport" in s || "taxi" in s || "計程車" in s || "タクシー" in s -> "directions_subway"
        "寵物" in s || "pet" in s || "ペット" in s || "飼料" in s || "vet" == s -> "pets"
        "醫" in s || "藥" in s || "牙" in s || "健康" in s || "門診" in s || "health" in s || "medic" in s || "doctor" in s || "dental" in s || "医" in s || "薬" in s || "歯" in s -> "medical"
        "保險" in s || "insurance" in s || "保険" in s -> "insurance"
        "教育" in s || "學" in s || "課程" in s || "考試" in s || "education" in s || "tuition" in s || "course" in s || "exam" in s || "学" in s || "講座" in s -> "school"
        "人情" in s || "禮" in s || "紅白" in s || "請客" in s || "捐" in s || "gift" in s || "donation" in s || "交際" in s || "プレゼント" in s || "寄付" in s -> "gift"
        "稅" in s || "費用" in s || "手續費" in s || "罰" in s || "tax" in s || "fee" in s || "fine" in s || "税" in s || "手数料" in s -> "receipt"
        "日用" in s || "購物" in s || "grocer" in s || "便利" in s || "超市" in s || "household" in s || "shopping" in s || "買い物" in s || "スーパー" in s -> "shopping_bag"
        "餐" in s || "食" in s || "午" in s || "晚" in s || "早" in s || "宵夜" in s || "外送" in s || "food" in s || "dining" in s || "lunch" in s || "dinner" in s || "breakfast" in s || "delivery" in s -> "restaurant"
        "娛" in s || "電影" in s || "遊戲" in s || "訂閱" in s || "leisure" in s || "entertain" in s || "movie" in s || "game" in s || "subscri" in s || "娯楽" in s || "サブスク" in s -> "movie"
        "居" in s || "房租" in s || "水電" in s || "電信" in s || "管理費" in s || "家具" in s || "修繕" in s || "housing" in s || "rent" in s || "utilit" in s || "住まい" in s || "家賃" in s -> "home"
        "其他" in s || s == "other" || "その他" in s -> "category"
        else -> "payments"
    }
}

/** 分帳內容開頭：好友先付 */
private const val PAYER_PREFIX = "\u001DPAYER:"

/** 股數：整股不帶小數，美股零碎股最多到小數 4 位（不會把 0.5 股顯示成 0） */
fun shareText(shares: Double): String =
    java.math.BigDecimal(shares).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** 往來清單的標題：去掉「代墊：」前綴；「代墊」「收回 某某 欠款」這類系統字樣不算標題（名字可能已經改過） */
internal fun splitTitle(merchant: String?): String {
    val m = merchant.orEmpty().trim()
    val clean = listOf("代墊", "代收").firstOrNull { m.startsWith(it) }?.let { m.removePrefix(it).trimStart('：', ':', ' ') } ?: m
    return if (com.enwei.ledgerly.data.TxnLabels.isSystem(clean)) "" else clean
}
