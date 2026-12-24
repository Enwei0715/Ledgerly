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

    @Test fun fractionalSharesAreShown() {
        assertEquals("0.5", shareText(0.5))
        assertEquals("1000", shareText(1000.0))
        assertEquals("1.2346", shareText(1.23456))
    }
}
