package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskPayloadTest {
    private val stocks = listOf("2330" to "台積電", "2317" to "鴻海", "2454" to "聯發科")

    @Test fun onlyMentionedSymbolsAreSent() {
        val p = AskPayload.build("台積電和 2317 還能買嗎", stocks, listOf("2454"))
        assertEquals(setOf("2330", "2317"), p.symbols.toSet())
        assertEquals(emptyList<String>(), p.holdings)
        assertEquals("台積電和 2317 還能買嗎", p.question)
    }

    @Test fun holdingsOnlyWhenAskedAboutMine() {
        assertEquals(listOf("2454"), AskPayload.build("我的持股要不要賣", stocks, listOf("2454")).holdings)
        assertTrue(AskPayload.aboutMyHoldings("停損該設多少"))
        assertFalse(AskPayload.aboutMyHoldings("大盤明天會漲嗎"))
    }

    @Test fun oddHoldingCodesAreDropped() {
        // the server accepts only 4-6 digits (+ letter) or A-Z and dots; anything else would make it reject the whole question
        val p = AskPayload.build("我的持股怎麼樣", emptyList(), listOf("2330", "aapl", "BRK-B", "00878", "brk.b", "TOOLONGCODE1"))
        assertEquals(listOf("2330", "AAPL", "00878", "BRK.B"), p.holdings)
    }

    @Test fun symbolsCappedAt10() {
        val q = (1101..1115).joinToString(" ")
        assertEquals(10, AskPayload.build(q, emptyList(), emptyList()).symbols.size)
    }
}
