package com.enwei.ledgerly.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class MarketHoursTest {
    private fun taipei(s: String): Instant = LocalDateTime.parse(s).atZone(ZoneId.of("Asia/Taipei")).toInstant()

    @Test fun usStocksAreCheckedDuringTheTaiwanNight() {
        assertTrue(MarketHours.isOpen("AAPL", taipei("2026-12-22T23:00")))   // 冬令時間 22:30 開盤
        assertFalse(MarketHours.isOpen("AAPL", taipei("2026-12-22T22:00")))
        assertTrue(MarketHours.isOpen("AAPL", taipei("2026-07-07T22:00")))   // 夏令時間 21:30 開盤
        assertTrue(MarketHours.isOpen("AAPL", taipei("2026-12-19T04:00")))   // 台灣週六凌晨是美國週五
        assertFalse(MarketHours.isOpen("AAPL", taipei("2026-12-21T04:00")))  // 台灣週一凌晨是美國週日
        assertFalse(MarketHours.isOpen("AAPL", taipei("2026-12-22T10:00")))
    }

    @Test fun otherMarketsUseTheirOwnHours() {
        assertTrue(MarketHours.isOpen("2330", taipei("2026-12-22T09:00")))
        assertFalse(MarketHours.isOpen("2330", taipei("2026-12-22T14:30")))
        assertTrue(MarketHours.isOpen("7203.T", taipei("2026-12-22T14:00")))
        assertFalse(MarketHours.isOpen("7203.T", taipei("2026-12-22T15:30")))
    }

    @Test fun oneUsSessionIsOneTradingDay() {
        val before = MarketHours.tradingDay("AAPL", taipei("2026-12-22T23:30"))
        assertEquals(before, MarketHours.tradingDay("AAPL", taipei("2026-12-23T03:00")))
        assertEquals(LocalDate.of(2026, 12, 22), before)
    }
}
