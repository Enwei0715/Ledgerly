package com.enwei.moneymanager.core

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Duplicate rule: each source counts a purchase once; manual entries are only ever "possible" duplicates. */
object DupRule {
    const val SCREEN = "SCREEN"
    const val MANUAL = "MANUAL"
    private const val AT_TOLERANCE_SECONDS = 120L

    /** A recorded transaction and every source that has reported it. */
    data class Seen(val txnId: Long, val sources: Set<String>, val income: Boolean, val amountMinor: Long,
                    val day: LocalDate, val at: LocalDateTime?, val last4: String?,
                    val merchant: String? = null, val accountId: Long? = null,
                    /** When the notice reached the phone (used only when no time is written in it); null for wallet screens. */
                    val arrived: LocalDateTime? = null)

    /** A new report from one source. */
    data class Incoming(val source: String, val income: Boolean, val amountMinor: Long,
                        val day: LocalDate, val at: LocalDateTime?, val last4: String?,
                        val arrived: LocalDateTime? = null)

    sealed interface Verdict {
        data class Same(val txnId: Long) : Verdict
        data class Possible(val txnId: Long) : Verdict
        data object New : Verdict
    }

    /** The day an incoming report belongs to: the in-notification time's date if present, else when it was received. */
    fun dayOf(occurredAt: LocalDateTime?, receivedAt: LocalDateTime): LocalDate = (occurredAt ?: receivedAt).toLocalDate()

    /** A wallet-screen read pairs by day only: any transaction the screen has counted carries no time. */
    /** A recorded txn's time counts only when it came from the notification text; wallet screens pair by day. */
    fun seenAt(sources: Set<String>, local: LocalDateTime, hasNotificationTime: Boolean = true): LocalDateTime? =
        if (SCREEN in sources || !hasNotificationTime) null else local

    /** What to do with a notice that repeats an earlier one from the same app (same key or identical text). */
    enum class Repeat { NONE, SKIP, SECOND_PURCHASE }

    /** An identical notice arriving this much later is the same notice shown again, not a new purchase. */
    const val REPOST_AFTER_MS = 10 * 60_000L

    /**
     * Same bank twice = two purchases. Only the very same notice is skipped: processed again (0 ms apart)
     * or shown again later ([REPOST_AFTER_MS]). [sinceIdenticalMs] = time since the last identical notice, null if none.
     */
    fun repeatNotice(sameKey: Boolean, identicalText: Boolean, sinceIdenticalMs: Long?): Repeat = when {
        identicalText && sinceIdenticalMs != null && (sinceIdenticalMs <= 0 || sinceIdenticalMs > REPOST_AFTER_MS) -> Repeat.SKIP
        identicalText || sameKey -> Repeat.SECOND_PURCHASE
        else -> Repeat.NONE
    }

    /** [key], or [key]#2, #3… — the first one not [taken]. */
    fun freeKey(key: String, taken: (String) -> Boolean): String =
        if (!taken(key)) key else generateSequence(2) { it + 1 }.map { "$key#$it" }.first { !taken(it) }

    private const val EDGE_MINUTES = 2L

    /**
     * Neighbouring-day transactions that are really the same moment: near midnight (first or last 2 minutes of the
     * day) the matching purchase may be filed on the previous or next day. Returns those whose time is within the
     * tolerance of [clock], re-dated to [day] so [match] can compare them.
     */
    fun adjacentDayCandidates(day: LocalDate, clock: LocalDateTime, previousDay: List<Seen>, nextDay: List<Seen>): List<Seen> {
        val t = clock.toLocalTime()
        val out = ArrayList<Seen>()
        fun near(sn: Seen) = sn.at != null && Math.abs(Duration.between(sn.at, clock).seconds) <= AT_TOLERANCE_SECONDS
        if (t < java.time.LocalTime.of(0, EDGE_MINUTES.toInt())) previousDay.filter(::near).forEach { out += it.copy(day = day) }
        if (t >= java.time.LocalTime.of(23, 60 - EDGE_MINUTES.toInt())) nextDay.filter(::near).forEach { out += it.copy(day = day) }
        return out
    }

    private fun last4Agree(a: String?, b: String?) = a == null || b == null || a == b

    /** Payment apps and their company names, as banks write them (spaces removed). */
    private val channels = listOf("連加", "LINEPay", "街口", "JKO", "全支付", "悠遊付", "ApplePay", "GooglePay", "台灣Pay",
        "SamsungPay", "拍錢包", "iPASS", "一卡通", "歐付寶", "橘子支付", "全盈", "PayPal")

    /** A notice with no time written in it is compared by when it arrived, within this window. */
    private const val ARRIVAL_TOLERANCE_SECONDS = 600L

    private fun timesAgree(s: Seen, inc: Incoming): Boolean {
        if (s.at != null && inc.at != null) return atAgree(s.at, inc.at)
        val x = s.at ?: s.arrived
        val y = inc.at ?: inc.arrived
        // wallet screens carry no time: paired by day
        return x == null || y == null || Math.abs(Duration.between(x, y).seconds) <= ARRIVAL_TOLERANCE_SECONDS
    }

    private fun atAgree(a: LocalDateTime?, b: LocalDateTime?) =
        a == null || b == null || Math.abs(Duration.between(a, b).seconds) <= AT_TOLERANCE_SECONDS

    /** Earliest `at` first, null last, ties by lower id. */
    private val timeOrder = compareBy<Seen, LocalDateTime?>(nullsLast()) { it.at }.thenBy { it.txnId }

    fun match(incoming: Incoming, existing: List<Seen>, exclude: Set<Long> = emptySet()): Verdict {
        val same = existing.filter {
            it.txnId !in exclude && it.income == incoming.income &&
                it.amountMinor == incoming.amountMinor && it.day == incoming.day
        }.sortedWith(timeOrder)
        same.firstOrNull {
            MANUAL !in it.sources && incoming.source !in it.sources &&
                last4Agree(it.last4, incoming.last4) && timesAgree(it, incoming)
        }?.let { return Verdict.Same(it.txnId) }
        val possible = if (incoming.source == MANUAL) same.firstOrNull()
        else same.firstOrNull { MANUAL in it.sources }
        return possible?.let { Verdict.Possible(it.txnId) } ?: Verdict.New
    }

    private fun qualifies(a: Seen, b: Seen): Boolean {
        // manual vs an automatic record: listed for the user; two manual entries are two purchases
        val aManual = MANUAL in a.sources; val bManual = MANUAL in b.sources
        if (aManual || bManual) return (aManual && b.sources.any { it != MANUAL }) || (bManual && a.sources.any { it != MANUAL })
        // different sources, same day and amount: listed even when the stated times are more than 2 minutes apart
        // (only auto-merged within 2 minutes) — the user confirms, nothing is double-booked silently
        return a.sources.none { it in b.sources } && last4Agree(a.last4, b.last4) && !differentPlace(a, b)
    }

    /** Both name a store, the names do not overlap, and they were booked to different accounts: two purchases. */
    private fun differentPlace(a: Seen, b: Seen): Boolean {
        if (a.accountId == null || b.accountId == null || a.accountId == b.accountId) return false
        // a payment app's name (LINE Pay、連加、街口…) says nothing about where the purchase was made
        if (listOf(a.merchant, b.merchant).any { m -> m != null && channels.any { m.replace(" ", "").contains(it, ignoreCase = true) } }) return false
        fun key(m: String?) = m?.takeIf { !CategoryGuesser.isGenericMerchant(it) }?.let(CategorySuggester::canonical)?.takeIf { it.isNotEmpty() }
        val x = key(a.merchant) ?: return false
        val y = key(b.merchant) ?: return false
        return !x.contains(y) && !y.contains(x)
    }

    /** Possible-duplicate pairs (lower id first) in history, excluding dismissed keys "a-b". */
    fun candidates(seen: List<Seen>, dismissed: Set<String>): List<Pair<Long, Long>> {
        val out = ArrayList<Pair<Long, Long>>()
        seen.groupBy { Triple(it.income, it.amountMinor, it.day) }.values.forEach { group ->
            val sorted = group.sortedWith(timeOrder)
            val used = HashSet<Long>()
            for (i in sorted.indices) {
                val a = sorted[i]
                if (a.txnId in used) continue
                for (j in i + 1 until sorted.size) {
                    val b = sorted[j]
                    if (b.txnId in used || !qualifies(a, b)) continue
                    used += a.txnId; used += b.txnId
                    val lo = minOf(a.txnId, b.txnId); val hi = maxOf(a.txnId, b.txnId)
                    if ("$lo-$hi" !in dismissed) out += lo to hi
                    break
                }
            }
        }
        return out.sortedWith(compareBy({ it.first }, { it.second }))
    }
}
