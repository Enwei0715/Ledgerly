package com.enwei.moneymanager.core

import com.enwei.moneymanager.core.DupRule.Incoming
import com.enwei.moneymanager.core.DupRule.Seen
import com.enwei.moneymanager.core.DupRule.Verdict
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DupRuleTest {
    private val d = LocalDate.of(2026, 12, 8)
    private fun t(h: Int, m: Int) = LocalDateTime.of(d, java.time.LocalTime.of(h, m))
    private fun seen(id: Long, src: Set<String>, at: LocalDateTime?, last4: String? = null,
                     income: Boolean = false, day: LocalDate = d) =
        Seen(id, src, income, 15000, day, at, last4)
    private fun inc(src: String, at: LocalDateTime?, last4: String? = null,
                    income: Boolean = false, day: LocalDate = d) =
        Incoming(src, income, 15000, day, at, last4)

    @Test fun bankThenWalletIsSame() {
        assertEquals(Verdict.Same(1),
            DupRule.match(inc("com.linepay", t(12, 30)), listOf(seen(1, setOf("com.bank"), t(12, 30), "1234"))))
    }

    @Test fun timesWithinTwoMinutesPair() {
        val ex = listOf(seen(1, setOf("com.bank"), t(12, 30)))
        assertEquals(Verdict.Same(1), DupRule.match(inc("com.linepay", t(12, 31)), ex))
        assertEquals(Verdict.New, DupRule.match(inc("com.linepay", t(12, 35)), ex))
    }

    @Test fun sameSourceTwiceIsTwoPurchases() {
        assertEquals(Verdict.New,
            DupRule.match(inc("com.bank", t(12, 30)), listOf(seen(1, setOf("com.bank"), t(12, 30)))))
    }

    @Test fun lastFourMustAgree() {
        assertEquals(Verdict.New,
            DupRule.match(inc("com.linepay", null, "5678"), listOf(seen(1, setOf("com.bank"), null, "1234"))))
    }

    @Test fun countEqualsLargestSource() {
        val a1 = seen(1, setOf("com.bank"), t(12, 0))
        val a2 = seen(2, setOf("com.bank"), t(15, 0))
        assertEquals(Verdict.Same(1), DupRule.match(inc("com.linepay", t(12, 0)), listOf(a1, a2)))
        val a1b = a1.copy(sources = setOf("com.bank", "com.linepay"))
        assertEquals(Verdict.Same(2), DupRule.match(inc("com.linepay", t(15, 0)), listOf(a1b, a2)))
        val a2b = a2.copy(sources = setOf("com.bank", "com.linepay"))
        assertEquals(Verdict.New, DupRule.match(inc("com.linepay", t(18, 0)), listOf(a1b, a2b)))
    }

    @Test fun screenPairsByDayOnly() {
        assertEquals(Verdict.Same(1),
            DupRule.match(inc(DupRule.SCREEN, null), listOf(seen(1, setOf("com.bank"), t(12, 30)))))
    }

    @Test fun manualIsOnlyPossible() {
        assertEquals(Verdict.Possible(1),
            DupRule.match(inc("com.bank", t(12, 30)), listOf(seen(1, setOf(DupRule.MANUAL), null))))
    }

    @Test fun dayUsesTransactionTime() {
        val late = LocalDateTime.of(d, java.time.LocalTime.of(23, 59))
        assertEquals(Verdict.Same(1),
            DupRule.match(inc("com.linepay", late, day = d), listOf(seen(1, setOf("com.bank"), late))))
    }

    @Test fun refundNeverPairs() {
        assertEquals(Verdict.New,
            DupRule.match(inc("com.linepay", t(12, 30), income = true), listOf(seen(1, setOf("com.bank"), t(12, 30)))))
    }

    @Test fun excludeIsRespected() {
        assertEquals(Verdict.New,
            DupRule.match(inc("com.linepay", t(12, 30)), listOf(seen(1, setOf("com.bank"), t(12, 30))), setOf(1L)))
    }

    @Test fun candidatesListsManualAndUnmergedAuto() {
        // group 1: manual + bank ; group 2 (other amount): bank + wallet ; group 3: bank + bank
        val s = listOf(
            Seen(1, setOf(DupRule.MANUAL), false, 100, d, null, null),
            Seen(2, setOf("com.bank"), false, 100, d, t(10, 0), null),
            Seen(3, setOf("com.bank"), false, 200, d, t(10, 0), null),
            Seen(4, setOf("com.linepay"), false, 200, d, t(10, 1), null),
            Seen(5, setOf("com.bank"), false, 300, d, t(10, 0), null),
            Seen(6, setOf("com.bank"), false, 300, d, t(10, 1), null),
        )
        assertEquals(listOf(1L to 2L, 3L to 4L), DupRule.candidates(s, emptySet()))
    }

    @Test fun dismissedPairsStayHidden() {
        val s = listOf(
            Seen(1, setOf(DupRule.MANUAL), false, 100, d, null, null),
            Seen(2, setOf("com.bank"), false, 100, d, t(10, 0), null),
        )
        assertEquals(emptyList<Pair<Long, Long>>(), DupRule.candidates(s, setOf("1-2")))
    }

    @Test fun dayOfPrefersNotificationTime() {
        val received = LocalDateTime.of(2026, 12, 9, 0, 1)
        assertEquals(d, DupRule.dayOf(t(23, 59), received))
        assertEquals(LocalDate.of(2026, 12, 9), DupRule.dayOf(null, received))
    }

    @Test fun screenSourceHasNoTime() {
        val local = t(12, 30)
        assertEquals(null, DupRule.seenAt(setOf(DupRule.SCREEN), local))
        assertEquals(null, DupRule.seenAt(setOf("com.bank", DupRule.SCREEN), local))
        assertEquals(local, DupRule.seenAt(setOf("com.bank"), local))
        // a timed screen txn pairs with a notice three minutes later
        val ex = listOf(seen(1, setOf(DupRule.SCREEN), DupRule.seenAt(setOf(DupRule.SCREEN), t(12, 30))))
        assertEquals(Verdict.Same(1), DupRule.match(inc("com.bank", t(12, 33)), ex))
    }

    @Test fun midnightBothDirections() {
        val next = d.plusDays(1)
        val prev = d.minusDays(1)
        val late = LocalDateTime.of(d, java.time.LocalTime.of(23, 59))
        val early = LocalDateTime.of(next, java.time.LocalTime.of(0, 1))
        val seenNext = seen(2, setOf("com.bank"), early, day = next)
        val seenPrev = seen(3, setOf("com.bank"), late, day = d)
        // incoming 23:59 on d sees next day's 00:01 entry
        assertEquals(listOf(seenNext.copy(day = d)), DupRule.adjacentDayCandidates(d, late, emptyList(), listOf(seenNext)))
        // incoming 00:01 on next sees d's 23:59 entry
        assertEquals(listOf(seenPrev.copy(day = next)), DupRule.adjacentDayCandidates(next, early, listOf(seenPrev), emptyList()))
        // mid-day: nothing; far in time: nothing
        assertEquals(emptyList<Seen>(), DupRule.adjacentDayCandidates(d, t(12, 0), listOf(seenPrev), listOf(seenNext)))
        assertEquals(emptyList<Seen>(), DupRule.adjacentDayCandidates(next, LocalDateTime.of(next, java.time.LocalTime.of(0, 1)),
            listOf(seen(4, setOf("x"), LocalDateTime.of(d, java.time.LocalTime.of(23, 50)))), emptyList()))
    }

    @Test fun twoManualEntriesNeverPair() {
        val seen = listOf(seen(1, setOf(DupRule.MANUAL), t(8, 0)), seen(2, setOf(DupRule.MANUAL), t(18, 0)))
        assertEquals(emptyList<Pair<Long, Long>>(), DupRule.candidates(seen, emptySet()))
    }

    @Test fun receivedTimeIsNotNotificationTime() {
        // wallet notice without a time in its text, recorded at 12:03; bank notice says 12:00
        val walletAt = DupRule.seenAt(setOf("com.wallet"), t(12, 3), hasNotificationTime = false)
        assertEquals(null, walletAt)
        assertEquals(t(12, 0), DupRule.seenAt(setOf("com.bank"), t(12, 0), hasNotificationTime = true))
        val ex = listOf(seen(1, setOf("com.wallet"), walletAt))
        assertEquals(Verdict.Same(1), DupRule.match(inc("com.bank", t(12, 0)), ex))
    }

    // Same bank twice = two purchases; only the very same notice shown again is skipped.
    @Test fun sameNoticeReprocessedIsSkipped() {
        assertEquals(DupRule.Repeat.SKIP, DupRule.repeatNotice(sameKey = true, identicalText = true, sinceIdenticalMs = 0))
    }

    @Test fun roundTripTicketsSameMinuteAreTwoPurchases() {
        // identical text, second notice 20 s after the first: a second ticket
        assertEquals(DupRule.Repeat.SECOND_PURCHASE, DupRule.repeatNotice(sameKey = true, identicalText = true, sinceIdenticalMs = 20_000))
        // same key but different text (e.g. a new balance): certainly another purchase
        assertEquals(DupRule.Repeat.SECOND_PURCHASE, DupRule.repeatNotice(sameKey = true, identicalText = false, sinceIdenticalMs = null))
    }

    @Test fun identicalNoticeShownAgainLaterIsSkipped() {
        assertEquals(DupRule.Repeat.SKIP, DupRule.repeatNotice(sameKey = true, identicalText = true, sinceIdenticalMs = 3 * 3600_000L))
        assertEquals(DupRule.Repeat.SKIP, DupRule.repeatNotice(sameKey = false, identicalText = true, sinceIdenticalMs = 3 * 3600_000L))
    }

    @Test fun nothingRepeatedIsNone() {
        assertEquals(DupRule.Repeat.NONE, DupRule.repeatNotice(sameKey = false, identicalText = false, sinceIdenticalMs = null))
    }

    @Test fun secondPurchaseGetsItsOwnKey() {
        val taken = setOf("N:-15000:2026-12-09T12:05:1234", "N:-15000:2026-12-09T12:05:1234#2")
        assertEquals("N:-15000:2026-12-09T12:05:1234#3", DupRule.freeKey("N:-15000:2026-12-09T12:05:1234") { it in taken })
    }

    // Bank 12:05 and an email stating 12:15: not merged automatically, but listed for the user to confirm
    @Test fun crossSourceBeyondTwoMinutesIsListed() {
        val seen = listOf(seen(1, setOf("com.bank"), t(12, 5)), seen(2, setOf("mail"), t(12, 15)))
        assertEquals(Verdict.New, DupRule.match(inc("mail", t(12, 15)), listOf(seen[0])))
        assertEquals(listOf(1L to 2L), DupRule.candidates(seen, emptySet()))
    }

    @Test fun sameSourceTwiceIsNeverListed() {
        val seen = listOf(seen(1, setOf("com.bank"), t(12, 5)), seen(2, setOf("com.bank"), t(12, 5)))
        assertEquals(emptyList<Pair<Long, Long>>(), DupRule.candidates(seen, emptySet()))
    }

    @Test fun differentStoresOnDifferentAccountsAreNotListed() {
        val a = seen(1, setOf("com.cathay"), t(12, 0)).copy(merchant = "7-ELEVEN 台科一門市", accountId = 1)
        val b = seen(2, setOf("com.sinopac"), t(19, 38)).copy(merchant = "萊爾富便利商店 永和福和花園店", accountId = 2)
        assertEquals(emptyList<Pair<Long, Long>>(), DupRule.candidates(listOf(a, b), emptySet()))
        // same store named by both, or one side without a store name: still listed
        assertEquals(listOf(1L to 2L), DupRule.candidates(listOf(a, b.copy(merchant = "7-ELEVEN")), emptySet()))
        assertEquals(listOf(1L to 2L), DupRule.candidates(listOf(a, b.copy(merchant = null)), emptySet()))
        // same account (e.g. the bank and its e-mail): still listed
        assertEquals(listOf(1L to 2L), DupRule.candidates(listOf(a, b.copy(accountId = 1)), emptySet()))
    }

    @Test fun paymentAppNameIsNotAStore() {
        val bank = seen(1, setOf("com.cathay"), t(18, 21)).copy(merchant = "連加網路商業", accountId = 1)
        val pay = seen(2, setOf("jp.naver.line"), t(18, 40)).copy(merchant = "全家", accountId = 2)
        assertEquals(listOf(1L to 2L), DupRule.candidates(listOf(bank, pay), emptySet()))
        assertEquals(listOf(1L to 2L), DupRule.candidates(listOf(bank.copy(merchant = "Pi 拍錢包"), pay), emptySet()))
    }

    @Test fun noticeWithoutTimeMergesOnlyNearArrival() {
        val bank = seen(1, setOf("com.bank"), null).copy(arrived = t(12, 5))
        assertEquals(Verdict.Same(1), DupRule.match(inc("mail", null).copy(arrived = t(12, 12)), listOf(bank)))
        assertEquals(Verdict.New, DupRule.match(inc("mail", null).copy(arrived = t(15, 0)), listOf(bank)))
        // one side states a time, the other only arrived: compared the same way
        assertEquals(Verdict.Same(1), DupRule.match(inc("mail", t(12, 8)), listOf(bank)))
        assertEquals(Verdict.New, DupRule.match(inc("mail", t(18, 0)), listOf(bank)))
        // wallet screens carry no time at all: still paired by day
        assertEquals(Verdict.Same(1), DupRule.match(inc(DupRule.SCREEN, null), listOf(bank)))
    }
}
