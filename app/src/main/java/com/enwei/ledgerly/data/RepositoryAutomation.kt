package com.enwei.ledgerly.data

import androidx.room.withTransaction
import com.enwei.ledgerly.core.FxConverter
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.NotificationParser
import com.enwei.ledgerly.core.Recurrence
import com.enwei.ledgerly.core.StockCalc
import com.enwei.ledgerly.core.StockSide
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs

/**
 * 週期交易、信用卡自動扣繳與證券手續費月退（從 Repository 拆出的自動化擴充檔）。
 */

suspend fun Repository.saveRecurring(r: RecurringEntity): Long {
    val res = db.recurring().upsert(r)
    return if (r.id == 0L) res else r.id
}

suspend fun Repository.getRecurring(id: Long) = db.recurring().get(id)
suspend fun Repository.deleteRecurring(id: Long) = db.recurring().delete(id)

fun Repository.nextOccurrence(r: RecurringEntity, today: LocalDate = LocalDate.now()): LocalDate {
    val anchor = LocalDate.ofEpochDay(r.anchorDate)
    val after = maxOf(r.lastRunDate?.let(LocalDate::ofEpochDay) ?: anchor.minusDays(1), today.minusDays(1))
    return Recurrence.next(r.frequency, r.interval, anchor, after, r.dayOfMonth)
}

private fun rebateOf(list: List<StockTradeEntity>, rule: RebateRule, s: AppSettings) = list.sumOf { t ->
    val min = if (StockCalc.isOddLot(t.shares)) s.oddLotMinFee else s.minFee
    StockCalc.rebate(t.fee, t.shares * t.price, rule.discount, min)
}

suspend fun Repository.rebateMonths(brokerId: Long): List<Repository.RebateMonth> =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { rebateMonthsImpl(brokerId) }

private suspend fun Repository.rebateMonthsImpl(brokerId: Long): List<Repository.RebateMonth> {
    val s = settings.value
    val rule = s.brokerRebates[brokerId] ?: return emptyList()
    val since = YearMonth.from(LocalDate.ofEpochDay(rule.sinceEpochDay))
    val txns = db.txns().all()
    return db.stocks().allTrades()
        .filter { it.brokerAccountId == brokerId && it.market == Market.TW && (it.side == StockSide.BUY || it.side == StockSide.SELL) }
        .groupBy { YearMonth.from(LocalDate.ofEpochDay(it.date)) }
        .filterKeys { it >= since }
        .map { (ym, list) ->
            Repository.RebateMonth(
                ym, list.size, list.sumOf { it.fee }, rebateOf(list, rule, s), ym.plusMonths(1).atDay(rule.payDay.coerceIn(1, 28)),
                txns.firstOrNull { it.externalKey == "REBATE:$brokerId:$ym" },
            )
        }.sortedByDescending { it.month }
}

suspend fun Repository.setBrokerFees(brokerId: Long, atTrade: Double?, rebate: RebateRule?) {
    db.accounts().get(brokerId)?.let { db.accounts().upsert(it.copy(feeDiscount = if (rebate != null) null else atTrade)) }
    settings.update { st -> st.copy(brokerRebates = if (rebate == null) st.brokerRebates - brokerId else st.brokerRebates + (brokerId to rebate)) }
    runFeeRebates()
}

suspend fun Repository.runFeeRebates(today: LocalDate = LocalDate.now()): Int {
    val s = settings.value
    if (s.brokerRebates.isEmpty()) return 0
    val accounts = db.accounts().all().associateBy { it.id }
    val trades = db.stocks().allTrades()
    var created = 0
    s.brokerRebates.forEach { (brokerId, rule) ->
        val broker = accounts[brokerId] ?: return@forEach
        val since = YearMonth.from(LocalDate.ofEpochDay(rule.sinceEpochDay))
        trades.filter { it.brokerAccountId == brokerId && it.market == Market.TW && (it.side == StockSide.BUY || it.side == StockSide.SELL) }
            .groupBy { YearMonth.from(LocalDate.ofEpochDay(it.date)) }
            .forEach { (ym, list) ->
                if (ym < since) return@forEach
                val payDate = ym.plusMonths(1).atDay(rule.payDay.coerceIn(1, 28))
                if (today.isBefore(payDate)) return@forEach
                val key = "REBATE:$brokerId:$ym"
                if (db.txns().byExternalKey(key) != null) return@forEach
                val cash = broker.linkedAccountId ?: broker.id
                val payMs = payDate.toMillis(LocalTime.NOON)
                if (db.txns().all().any { t ->
                        t.type == TxnType.INCOME && t.accountId == cash && abs(t.date - payMs) <= 12L * 86_400_000 &&
                            t.externalKey?.startsWith("REBATE:") != true &&
                            rebateWords.any { w -> t.merchant?.contains(w) == true || t.rawText?.contains(w) == true }
                    }
                ) return@forEach
                val amount = rebateOf(list, rule, s)
                if (amount <= 0) return@forEach
                db.txns().upsert(
                    TxnEntity(
                        type = TxnType.INCOME, amount = Money.toMinor(amount), currency = broker.currency,
                        accountId = broker.linkedAccountId ?: broker.id,
                        categoryId = db.categories().all().firstOrNull { it.kind == TxnType.INCOME && it.name.contains("退") }?.id,
                        merchant = "${broker.name} 手續費退佣 ${ym.year}/${ym.monthValue}",
                        note = "月退估算：${list.size} 筆交易，實收手續費 ${list.sumOf { it.fee }.toLong()} 元，依 ${rule.discount} 折計算",
                        date = payDate.toMillis(LocalTime.NOON), source = TxnSource.RECURRING, externalKey = key,
                    ),
                )
                created++
            }
    }
    return created
}

suspend fun Repository.runRecurring(today: LocalDate = LocalDate.now()): Int {
    var created = 0
    db.recurring().enabled().forEach { r ->
        val anchor = LocalDate.ofEpochDay(r.anchorDate)
        val from = r.lastRunDate?.let(LocalDate::ofEpochDay) ?: anchor.minusDays(1)
        val end = r.endDate?.let(LocalDate::ofEpochDay)?.let { minOf(it, today) } ?: today
        if (end.isBefore(from)) return@forEach
        val dates = Recurrence.occurrences(r.frequency, r.interval, anchor, from, end, r.dayOfMonth)
        db.withTransaction {
            dates.forEach { d ->
                val id = db.txns().insert(
                    TxnEntity(
                        type = r.type, amount = r.amount, currency = r.currency, accountId = r.accountId,
                        toAccountId = r.toAccountId, categoryId = r.categoryId, merchant = r.name, note = r.note,
                        date = d.toMillis(LocalTime.of(9, 0)), source = TxnSource.RECURRING,
                        status = if (r.autoConfirm) TxnStatus.CONFIRMED else TxnStatus.PENDING,
                        externalKey = "R:${r.id}:${d.toEpochDay()}", recurringId = r.id,
                    ),
                )
                if (id > 0) created++
            }
            db.recurring().upsert(r.copy(lastRunDate = end.toEpochDay()))
        }
    }
    return created + runCardAutopay(today)
}

suspend fun Repository.runCardAutopay(today: LocalDate = LocalDate.now()): Int {
    var created = 0
    val fx = currentFx()
    val accounts = db.accounts().all()
    accounts.filter {
        it.type == AccountType.CREDIT_CARD && it.autopayFromId != null && !it.archived
    }.forEach { card ->
        val cycle = settings.value.cycleFor(card) ?: return@forEach
        val lastRun = card.autopayLastRun?.let(LocalDate::ofEpochDay) ?: today.minusDays(1)
        var cursor = lastRun.minusDays(40)
        while (true) {
            val due = cycle.nextDueDate(cursor)
            val deduct = cycle.autopayDateFor(due, card.autopayDay)
            if (deduct.isAfter(today)) break
            if (deduct.isBefore(lastRun)) { cursor = due; continue }
            val statement = cycle.statementDateFor(due)
            val txns = db.txns().all().filter { it.status == TxnStatus.CONFIRMED }
            val owed = -balanceAsOf(card, txns, statement.plusDays(1).toMillis(LocalTime.MIDNIGHT), fx)
            val paidSince = txns.filter {
                it.type == TxnType.TRANSFER && it.toAccountId == card.id &&
                    it.date >= statement.plusDays(1).toMillis(LocalTime.MIDNIGHT) &&
                    it.date < deduct.plusDays(1).toMillis(LocalTime.MIDNIGHT) && it.source != TxnSource.AUTOPAY
            }.sumOf { it.toAmount ?: it.amount }
            val pay = owed - paidSince
            if (pay > 0) {
                val id = db.txns().insert(
                    TxnEntity(
                        type = TxnType.TRANSFER, amount = pay, currency = card.currency, accountId = card.autopayFromId,
                        toAccountId = card.id, merchant = "${card.name} 自動扣繳", note = "結帳日 $statement · 繳款日 $due",
                        date = deduct.toMillis(LocalTime.of(8, 0)), source = TxnSource.AUTOPAY,
                        externalKey = "AP:${card.id}:${due.toEpochDay()}",
                    ),
                )
                if (id > 0) created++
            }
            cursor = due
        }
        db.accounts().upsert(card.copy(autopayLastRun = today.toEpochDay()))
    }
    runCatching { reconcileAutopay() }
    settings.update { st ->
        val keep = st.pendingTrades.filter { NotificationParser.parseStockFillPartial(it.raw, null) != null }
        if (keep.size == st.pendingTrades.size) st else st.copy(pendingTrades = keep)
    }
    return created
}

suspend fun Repository.absorbIntoAutopay(t: TxnEntity, all: List<TxnEntity>? = null): TxnEntity? {
    if (t.type != TxnType.EXPENSE || t.source == TxnSource.AUTOPAY || t.source == TxnSource.MANUAL || t.source == TxnSource.RECURRING) return null
    val window = 6L * 86_400_000
    val text = listOfNotNull(t.merchant, t.note, t.rawText).joinToString(" ")
    val cards = db.accounts().all().filter { it.type == AccountType.CREDIT_CARD }.associateBy { it.id }
    val ap = (all ?: db.txns().all()).filter {
        it.source == TxnSource.AUTOPAY && it.id != t.id && it.note?.contains("實際扣款") != true &&
            t.accountId != null && it.accountId == t.accountId && abs(it.date - t.date) <= window && it.currency == t.currency
    }.filter { a ->
        val card = a.toAccountId?.let { cards[it] }
        val hint = listOf("卡費", "卡款", "信用卡帳款", "信用卡款", "自動扣繳").any { text.contains(it) } ||
            (card != null && (text.contains(card.name.trim()) || (!card.cardLast4.isNullOrBlank() && text.contains(card.cardLast4!!))))
        hint && (a.amount == t.amount || abs(a.amount - t.amount) <= a.amount * 0.05)
    }.minByOrNull { abs(it.amount - t.amount) * 10 + abs(it.date - t.date) / 86_400_000 } ?: return null
    val actual = Instant.ofEpochMilli(t.date).atZone(ZoneId.systemDefault()).toLocalDate()
    val updated = ap.copy(
        amount = t.amount, date = t.date, accountId = t.accountId ?: ap.accountId,
        note = listOfNotNull(ap.note, "實際扣款 $actual").joinToString(" · "),
        rawText = listOfNotNull(ap.rawText, t.rawText).joinToString("\n—\n").ifBlank { null },
    )
    db.txns().upsert(updated)
    db.txns().delete(t.id)
    return updated
}

suspend fun Repository.reconcileAutopay(): Int {
    val since = System.currentTimeMillis() - 60L * 86_400_000
    var all = db.txns().all()
    var n = 0
    all.filter { it.type == TxnType.EXPENSE && it.date >= since && it.source != TxnSource.AUTOPAY }.forEach { t ->
        if (absorbIntoAutopay(t, all) != null) { n++; all = db.txns().all() }
    }
    return n
}

internal suspend fun Repository.currentFx(): FxConverter =
    FxConverter(settings.value.baseCurrency, db.fx().all().associate { it.currency to it.rate })

internal fun Repository.balanceAsOf(acc: AccountEntity, txns: List<TxnEntity>, beforeMillis: Long, fx: FxConverter): Long {
    var b = acc.initialBalance
    fun conv(t: TxnEntity) = fx.convert(t.amount, t.currency, acc.currency)
    txns.filter { it.date < beforeMillis }.forEach { t ->
        when (t.type) {
            TxnType.EXPENSE -> if (t.accountId == acc.id) b -= conv(t)
            TxnType.INCOME -> if (t.accountId == acc.id) b += conv(t)
            TxnType.TRANSFER -> {
                if (t.accountId == acc.id) b -= conv(t)
                if (t.toAccountId == acc.id) b += t.toAmount ?: conv(t)
            }
        }
    }
    return b
}

internal suspend fun Repository.cardPaymentGuess(raw: String, amount: Long, occurred: Long, accounts: List<AccountEntity>): Triple<AccountEntity, String, Boolean>? {
    val cards = accounts.filter { it.type == AccountType.CREDIT_CARD && !it.archived }
    if (cards.isEmpty() || amount <= 0) return null
    val day = occurred.toLocalDate()
    val st = runCatching { cardStatus(day) }.getOrNull() ?: return null
    data class C(val card: AccountEntity, val s: CardStatus, val target: Long, val diff: Double, val nearDate: Boolean)
    val cands = cards.mapNotNull { c ->
        val s = st[c.id] ?: return@mapNotNull null
        val target = s.payable.takeIf { it > 0 } ?: return@mapNotNull null
        val diff = abs(amount - target).toDouble() / target
        val near = listOfNotNull(s.dueDate, s.autopayDate).any { abs(java.time.temporal.ChronoUnit.DAYS.between(it, day)) <= 5 }
        if (diff <= 0.15 || (near && diff <= 0.5)) C(c, s, target, diff, near) else null
    }.sortedBy { it.diff }
    if (cands.isEmpty()) return null
    val ai = runCatching {
        com.enwei.ledgerly.net.GroqAi.judgeCardPayment(raw, Money.fromMinor(amount).toDouble(), day, cands.map {
            com.enwei.ledgerly.net.GroqAi.CardHint(it.card.name, it.card.cardLast4, Money.fromMinor(it.target).toDouble(), it.s.dueDate, it.s.autopayDate)
        })
    }.getOrNull()
    val ruleHit = cands.firstOrNull { it.diff <= 0.05 && it.nearDate }
    return when {
        ai != null && ai.first < 0 -> null
        ai != null -> cands[ai.first].let { c ->
            Triple(c.card, "AI 判斷為卡費：${ai.second.ifBlank { "金額接近應繳 ${Money.format(c.target, c.card.currency)}" }}", c == ruleHit)
        }
        ruleHit != null -> Triple(ruleHit.card, "金額接近應繳 ${Money.format(ruleHit.target, ruleHit.card.currency)}、在繳款日前後", false)
        else -> null
    }
}

suspend fun Repository.cardStatus(today: LocalDate = LocalDate.now()): Map<Long, CardStatus> =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { cardStatusImpl(today) }

private suspend fun Repository.cardStatusImpl(today: LocalDate): Map<Long, CardStatus> {
    val fx = currentFx()
    val txns = db.txns().all().filter { it.status == TxnStatus.CONFIRMED }
    return db.accounts().all().filter { it.type == AccountType.CREDIT_CARD }.associate { card ->
        val owed = maxOf(0, -balanceAsOf(card, txns, Long.MAX_VALUE, fx))
        val cycle = settings.value.cycleFor(card) ?: return@associate card.id to CardStatus(owed, 0, null)
        val lastStatement = cycle.lastStatementOnOrBefore(today)
        val cutoff = lastStatement.plusDays(1).toMillis(LocalTime.MIDNIGHT)
        val billed = maxOf(0, -balanceAsOf(card, txns, cutoff, fx))
        val paid = txns.filter { it.type == TxnType.TRANSFER && it.toAccountId == card.id && it.date >= cutoff }.sumOf { it.toAmount ?: it.amount }
        val autopaid = txns.any { it.type == TxnType.TRANSFER && it.toAccountId == card.id && it.date >= cutoff && it.externalKey?.startsWith("AP:${card.id}:") == true }
        val payable = if (autopaid) 0L else maxOf(0, billed - paid)
        val due = cycle.nextDueDate(lastStatement)
        card.id to CardStatus(payable, maxOf(0, owed - payable), due, if (card.autopayFromId != null) cycle.autopayDateFor(due, card.autopayDay) else null)
    }
}
