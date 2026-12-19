package com.enwei.ledgerly.core.edge

import com.enwei.ledgerly.core.ParsedKind
import com.enwei.ledgerly.core.ParsedType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EdgeNotifCoreTest {

    private val testLabels = EdgeNotifLabels(
        intents = listOf(
            "IGNORE", "EXPENSE", "INCOME", "TRANSFER_OUT", "TRANSFER_IN",
            "WITHDRAWAL", "TOPUP_OUT", "TOPUP_IN", "CARD_PAYMENT", "STOCK_BUY", "STOCK_SELL",
        ),
        slots = listOf(
            "O",
            "B-AMOUNT", "I-AMOUNT",
            "B-CURRENCY", "I-CURRENCY",
            "B-MERCHANT", "I-MERCHANT",
            "B-CARD4", "I-CARD4",
            "B-WALLET", "I-WALLET",
            "B-STOCK_SYM", "I-STOCK_SYM",
            "B-STOCK_SHARES", "I-STOCK_SHARES",
            "B-STOCK_PRICE", "I-STOCK_PRICE",
            "B-TIME", "I-TIME",
        ),
    )

    private fun oneHotIntent(idx: Int, high: Float = 8f, low: Float = -2f): FloatArray =
        FloatArray(testLabels.intents.size) { if (it == idx) high else low }

    private fun slotRows(len: Int, marks: Map<Int, Int>): Array<FloatArray> =
        Array(len) { t ->
            val target = marks[t] ?: 0
            FloatArray(testLabels.slots.size) { s -> if (s == target) 8f else -2f }
        }

    @Test
    fun tokenizerNormalizesNfkcAndCollapsesWhitespace() {
        val tok = PrunedUnigramTokenizer(
            listOf(
                "<s>" to 0.0,
                "<pad>" to 0.0,
                "</s>" to 0.0,
                "<unk>" to 0.0,
                "▁" to -1.0,
                "," to -1.0,
                "4" to -1.0,
                "9" to -1.0,
                "▁NT$" to -0.5,
                "499" to -0.2,
                "NT$" to -1.0,
            ),
        )
        val input = "   NT$  ４９９，ok"
        val res = tok.tokenizeWithOffsets(input, maxLen = 32)
        assertEquals(0L, res.ids.first())
        assertEquals(2L, res.ids.last())
        assertEquals(res.ids.size, res.attentionMask.size)
        assertEquals(res.ids.size, res.startOffsets.size)
        assertEquals(res.ids.size, res.endOffsets.size)
        // First body token should match "▁NT$" covering "NT$"
        val ntIdx = 1
        assertEquals(8L, res.ids[ntIdx])
        assertEquals("NT$", input.substring(res.startOffsets[ntIdx], res.endOffsets[ntIdx]))
        // Full-width "４９９" NFKC-normalizes to "499" and maps back cleanly to original indices
        val amtIdx = (1 until res.ids.size - 1).first { res.ids[it] == 9L }
        assertEquals("４９９", input.substring(res.startOffsets[amtIdx], res.endOffsets[amtIdx]))
        // Full-width comma "，" NFKC-normalizes to "," (id 5)
        val commaIdx = amtIdx + 1
        assertEquals(5L, res.ids[commaIdx])
        assertEquals("，", input.substring(res.startOffsets[commaIdx], res.endOffsets[commaIdx]))
    }

    @Test
    fun tokenizerTruncatesToMaxLen() {
        val tok = PrunedUnigramTokenizer(
            listOf("<s>" to 0.0, "<pad>" to 0.0, "</s>" to 0.0, "<unk>" to 0.0, "a" to -1.0),
        )
        val res = tok.tokenizeWithOffsets("aaaaaaaaaaaa", maxLen = 6)
        assertEquals(6, res.ids.size)
        assertEquals(0L, res.ids.first())
        assertEquals(2L, res.ids.last())
    }

    @Test
    fun tokenizerLoadsRealVocabIfPresent() {
        val vocabFile = listOf(
            File("../docs/ledgerly_edge_notif_bundle/vocab.json"),
            File("docs/ledgerly_edge_notif_bundle/vocab.json"),
        ).firstOrNull { it.exists() } ?: return

        val tok = PrunedUnigramTokenizer.fromJson(vocabFile.readText(Charsets.UTF_8))
        assertEquals(20000, tok.vocabSize)

        val samples = listOf(
            EdgeNotifDecoder.formatInput("com.ctbc.homebank", "刷卡通知", "卡號末四碼1234消費NT$229星巴克"),
            EdgeNotifDecoder.formatInput("uk.co.monzo", "Monzo", "Spent £14.50 at Pret A Manger"),
            EdgeNotifDecoder.formatInput("jp.smbc", "ご利用通知", "680円 セブン-イレブン"),
        )
        for (s in samples) {
            val encoded = tok.tokenizeWithOffsets(s, maxLen = 128)
            assertTrue("Expected BOS token", encoded.ids.first() == 0L)
            assertTrue("Expected EOS token", encoded.ids.last() == 2L)
            val unkCount = encoded.ids.count { it == tok.unkId.toLong() }
            assertEquals("Unexpected UNKs for sample: $s", 0, unkCount)
        }
    }

    @Test
    fun decoderFloorsOverconfidentTemperature() {
        // With raw diff = 1.0 between top-2 intents:
        //   T=0.5  -> softmax gap = exp(2) / (exp(2)+1) ≈ 0.8808
        //   T=1.35 -> softmax gap = exp(1/1.35) / (exp(1/1.35)+1) ≈ 0.6772
        val logits = FloatArray(testLabels.intents.size) { -10f }
        logits[1] = 1.0f // EXPENSE
        logits[8] = 0.0f // CARD_PAYMENT
        val input = "com.ctbc.homebank | 扣款通知 | 扣款 NT$499"
        val amtStart = input.indexOf("499")
        val decision = EdgeNotifDecoder.decode(
            input = input,
            intentLogits = logits,
            slotLogits = slotRows(3, mapOf(1 to 1)), // B-AMOUNT
            startOffsets = intArrayOf(0, amtStart, 0),
            endOffsets = intArrayOf(0, amtStart + 3, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        )
        assertTrue(decision is EdgeNotifDecoder.EdgeDecision.Parsed)
        val parsed = decision as EdgeNotifDecoder.EdgeDecision.Parsed
        assertTrue("Expected floored temp confidence < 0.72, got ${parsed.confidence}", parsed.confidence < 0.72f)
        assertFalse("Phase A must always set confident=false", parsed.transaction.confident)
        assertEquals(49900L, parsed.transaction.amountMinor)
        assertEquals("TWD", parsed.transaction.currency)
    }

    @Test
    fun decoderIgnoreDropsSlots() {
        val input = "com.ctbc.homebank | OTP | 驗證碼 123456 消費金額 NT$1,000"
        val amtStart = input.indexOf("1,000")
        val decision = EdgeNotifDecoder.decode(
            input = input,
            intentLogits = oneHotIntent(0), // IGNORE
            slotLogits = slotRows(3, mapOf(1 to 1)),
            startOffsets = intArrayOf(0, amtStart, 0),
            endOffsets = intArrayOf(0, amtStart + 5, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        )
        assertTrue(decision is EdgeNotifDecoder.EdgeDecision.Ignored)
    }

    @Test
    fun decoderMapsIntentsAndCurrencies() {
        // Monzo GBP expense
        val gbpInput = "uk.co.monzo | Monzo | Spent £14.50 at Pret"
        val gbpAmt = gbpInput.indexOf("14.50")
        val gbpCur = gbpInput.indexOf("£")
        val gbpMer = gbpInput.indexOf("Pret")
        val gbp = EdgeNotifDecoder.decode(
            input = gbpInput,
            intentLogits = oneHotIntent(1), // EXPENSE
            slotLogits = slotRows(5, mapOf(1 to 3, 2 to 1, 3 to 5)),
            startOffsets = intArrayOf(0, gbpCur, gbpAmt, gbpMer, 0),
            endOffsets = intArrayOf(0, gbpCur + 1, gbpAmt + 5, gbpMer + 4, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        ) as EdgeNotifDecoder.EdgeDecision.Parsed
        assertEquals(ParsedType.EXPENSE, gbp.transaction.type)
        assertEquals(ParsedKind.NORMAL, gbp.transaction.kind)
        assertEquals(1450L, gbp.transaction.amountMinor)
        assertEquals("GBP", gbp.transaction.currency)
        assertEquals("Pret", gbp.transaction.merchant)
        assertFalse(gbp.transaction.confident)

        // TRANSFER_OUT
        val trInput = "com.esunbank | 轉帳 | 轉出 NT$2,500"
        val trAmt = trInput.indexOf("2,500")
        val tr = EdgeNotifDecoder.decode(
            input = trInput,
            intentLogits = oneHotIntent(3), // TRANSFER_OUT
            slotLogits = slotRows(3, mapOf(1 to 1)),
            startOffsets = intArrayOf(0, trAmt, 0),
            endOffsets = intArrayOf(0, trAmt + 5, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        ) as EdgeNotifDecoder.EdgeDecision.Parsed
        assertEquals(ParsedType.EXPENSE, tr.transaction.type)
        assertEquals(ParsedKind.TRANSFER_OUT, tr.transaction.kind)
        assertEquals(250000L, tr.transaction.amountMinor)
        assertEquals("TWD", tr.transaction.currency)

        // CARD_PAYMENT JPY
        val jpInput = "jp.smbc | 引落 | 680円"
        val jpAmt = jpInput.indexOf("680")
        val jp = EdgeNotifDecoder.decode(
            input = jpInput,
            intentLogits = oneHotIntent(8), // CARD_PAYMENT
            slotLogits = slotRows(3, mapOf(1 to 1)),
            startOffsets = intArrayOf(0, jpAmt, 0),
            endOffsets = intArrayOf(0, jpAmt + 3, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        ) as EdgeNotifDecoder.EdgeDecision.Parsed
        assertEquals(ParsedType.EXPENSE, jp.transaction.type)
        assertEquals(ParsedKind.CARD_PAYMENT, jp.transaction.kind)
        assertEquals(68000L, jp.transaction.amountMinor)
        assertEquals("JPY", jp.transaction.currency)

        // Missing amount -> Abstain
        val noAmt = EdgeNotifDecoder.decode(
            input = "com.bank | 通知 | 消費完成",
            intentLogits = oneHotIntent(1),
            slotLogits = slotRows(2, emptyMap()),
            startOffsets = intArrayOf(0, 0),
            endOffsets = intArrayOf(0, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        )
        assertTrue(noAmt is EdgeNotifDecoder.EdgeDecision.Abstain)

        // STOCK_BUY -> Abstain
        val stock = EdgeNotifDecoder.decode(
            input = "com.robinhood | Fill | Bought 1 NVDA",
            intentLogits = oneHotIntent(9), // STOCK_BUY
            slotLogits = slotRows(2, emptyMap()),
            startOffsets = intArrayOf(0, 0),
            endOffsets = intArrayOf(0, 0),
            labels = testLabels,
            tempIntent = 0.5f,
            tempSlot = 0.5f,
            pendingThreshold = 0.55f,
        )
        assertTrue(stock is EdgeNotifDecoder.EdgeDecision.Abstain)

        // US$ currency check
        assertEquals("USD", EdgeNotifDecoder.normalizeCurrency("US$", "Charge US$15.49", "TWD"))
    }
}
