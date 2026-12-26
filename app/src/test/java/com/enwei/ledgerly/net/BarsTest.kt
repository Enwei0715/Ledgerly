package com.enwei.ledgerly.net

import com.enwei.ledgerly.ui.shareText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** 收盤後 Yahoo 的最後一根日 K 常是 null：要用同一份回應的當天報價補上，不能少一天 */
class BarsTest {
    private fun json(metaTime: Long) = Json.parseToJsonElement(
        """{"meta":{"regularMarketPrice":2120.0,"regularMarketTime":$metaTime,"regularMarketDayHigh":2130.0,"regularMarketDayLow":2080.0,"regularMarketVolume":5000},
        "timestamp":[1797901200,1797987600,1798074000],
        "indicators":{"quote":[{"open":[2190.0,2125.0,null],"high":[2200.0,2135.0,null],"low":[2140.0,2060.0,null],"close":[2145.0,2065.0,null],"volume":[1,2,null]}]}}""",
    ).jsonObject

    @Test fun lastDayIsFilledFromTheQuote() {
        val b = InvestData.parseBars(json(1798090206), "1d")!!
        assertEquals(listOf(2145.0, 2065.0, 2120.0), b.close)
        assertEquals(LocalDate.of(2026, 12, 24).toEpochDay(), b.days.last())
        assertEquals(2130.0, b.high.last(), 0.0)
        assertEquals(2080.0, b.low.last(), 0.0)
        // 前一天維持自己的收盤
        assertEquals(2060.0, b.low[1], 0.0)
    }

    @Test fun quoteFromAnotherDayIsNotUsed() {
        assertEquals(2, InvestData.parseBars(json(1798003800), "1d")!!.close.size)
        assertEquals(2, InvestData.parseBars(json(1798090206), "15m")!!.close.size)
    }

    /** 月 K 最後多出來的「今天」要併進本月，開盤與成交量維持整個月的 */
    @Test fun todayIsMergedIntoItsMonthAndWeek() {
        fun at(y: Int, m: Int, day: Int, h: Int, zone: String) = java.time.ZonedDateTime.of(y, m, day, h, 0, 0, 0, java.time.ZoneId.of(zone)).toEpochSecond()
        fun bars(zone: String, t: List<Long>, interval: String) = InvestData.parseBars(Json.parseToJsonElement(
            """{"meta":{"exchangeTimezoneName":"$zone"},"timestamp":$t,"indicators":{"quote":[{"open":[3360.0,4300.0,4210.0],"high":[4085.0,4820.0,4305.0],"low":[2665.0,3745.0,3700.0],"close":[3950.0,4130.0,4125.0],"volume":[66,75,3]}]}}""",
        ).jsonObject, interval)!!
        val tw = "Asia/Taipei"; val ny = "America/New_York"
        val m = bars(tw, listOf(at(2026, 11, 1, 0, tw), at(2026, 12, 1, 0, tw), at(2026, 12, 24, 13, tw)), "1mo")
        assertEquals(listOf(3950.0, 4125.0), m.close)
        assertEquals(listOf(4300.0, 4820.0, 3700.0, 75.0), listOf(m.open.last(), m.high.last(), m.low.last(), m.volume.last()))
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), m.days.last())
        assertEquals(2, bars(tw, listOf(at(2026, 12, 14, 0, tw), at(2026, 12, 21, 0, tw), at(2026, 12, 24, 13, tw)), "1wk").close.size)
        // 美股 12/31 收盤是台灣的 1/1，仍屬於 12 月
        assertEquals(2, bars(ny, listOf(at(2026, 11, 1, 0, ny), at(2026, 12, 1, 0, ny), at(2026, 12, 31, 16, ny)), "1mo").close.size)
        // 真的是新的一月就保留
        assertEquals(3, bars(tw, listOf(at(2026, 10, 1, 0, tw), at(2026, 11, 1, 0, tw), at(2026, 12, 1, 0, tw)), "1mo").close.size)
    }

    @Test fun fractionalSharesAreShown() {
        assertEquals("0.5", shareText(0.5))
        assertEquals("1000", shareText(1000.0))
        assertEquals("1.2346", shareText(1.23456))
    }
}
