package com.enwei.ledgerly.core.edge

import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.ParsedKind
import com.enwei.ledgerly.core.ParsedTransaction
import com.enwei.ledgerly.core.ParsedType
import kotlin.math.exp

/**
 * Post-processor for the joint Intent + BIO Slot Tagging ONNX model.
 * Phase A safety invariants:
 * - Temperature scaling is floored at (intent >= 1.35f, slot >= 1.20f) to counter synthetic overconfidence.
 * - All Parsed decisions always return `confident = false` so hits land in Pending Review.
 */
object EdgeNotifDecoder {
    const val MIN_TEMP_INTENT = 1.35f
    const val MIN_TEMP_SLOT = 1.20f

    private val amountRegex = Regex("[0-9][0-9,]*(?:\\.[0-9]+)?")
    private val card4Regex = Regex("\\d{4}")

    sealed interface EdgeDecision {
        data class Parsed(
            val transaction: ParsedTransaction,
            val intent: String,
            val confidence: Float,
        ) : EdgeDecision

        data class Ignored(val confidence: Float) : EdgeDecision
        data class Abstain(val intent: String, val confidence: Float) : EdgeDecision
    }

    fun formatInput(pkg: String, title: String?, text: String?): String {
        val cleanTitle = (title ?: "").replace('\n', ' ').trim()
        val cleanText = (text ?: "").replace('\n', ' ').trim()
        return "${pkg.trim()} | $cleanTitle | $cleanText"
    }

    internal fun softmax(logits: FloatArray, temperature: Float): FloatArray {
        if (logits.isEmpty()) return FloatArray(0)
        val t = temperature.coerceAtLeast(1e-3f)
        var maxV = Float.NEGATIVE_INFINITY
        for (v in logits) {
            val scaled = v / t
            if (scaled > maxV) maxV = scaled
        }
        val out = FloatArray(logits.size)
        var sum = 0.0
        for (i in logits.indices) {
            val e = exp(((logits[i] / t) - maxV).toDouble())
            out[i] = e.toFloat()
            sum += e
        }
        if (sum > 0.0) {
            for (i in out.indices) {
                out[i] = (out[i] / sum).toFloat()
            }
        }
        return out
    }

    private fun argmax(probs: FloatArray): Int {
        var bestIdx = 0
        var bestVal = Float.NEGATIVE_INFINITY
        for (i in probs.indices) {
            if (probs[i] > bestVal) {
                bestVal = probs[i]
                bestIdx = i
            }
        }
        return bestIdx
    }

    fun normalizeCurrency(raw: String?, fallbackText: String, defaultCurrency: String): String {
        fun match(s: String): String? {
            val t = s.trim()
            if (t.isEmpty()) return null
            val u = t.uppercase()
            return when {
                u.contains("NT$") || t.contains("新台幣") || t.contains("新臺幣") || t.contains("台幣") || u.contains("TWD") -> "TWD"
                u.contains("US$") || u.contains("USD") -> "USD"
                u.contains("HK$") || u.contains("HKD") -> "HKD"
                u.contains("CNY") || u.contains("RMB") || u.contains("CN¥") || t.contains("人民幣") -> "CNY"
                u.contains("SGD") || u.contains("S$") -> "SGD"
                u.contains("AUD") || u.contains("A$") -> "AUD"
                u.contains("CAD") || u.contains("C$") -> "CAD"
                t.contains("£") || u.contains("GBP") -> "GBP"
                t.contains("€") || u.contains("EUR") -> "EUR"
                t.contains("₩") || t.contains("원") || u.contains("KRW") -> "KRW"
                t.contains("฿") || u.contains("THB") -> "THB"
                t.contains("円") || t.contains("¥") || t.contains("￥") || u.contains("JPY") -> "JPY"
                t == "元" -> "TWD"
                else -> null
            }
        }
        raw?.let { match(it) }?.let { return it }
        match(fallbackText)?.let { return it }
        return defaultCurrency
    }

    fun decode(
        input: String,
        intentLogits: FloatArray,
        slotLogits: Array<FloatArray>,
        startOffsets: IntArray,
        endOffsets: IntArray,
        labels: EdgeNotifLabels,
        tempIntent: Float,
        tempSlot: Float,
        pendingThreshold: Float,
        defaultCurrency: String = "TWD",
    ): EdgeDecision {
        if (intentLogits.isEmpty() || labels.intents.isEmpty()) {
            return EdgeDecision.Abstain("UNKNOWN", 0f)
        }
        // Phase A temperature floor: never trust synthetic val's 0.5 temperature on real phones.
        val effTIntent = maxOf(tempIntent, MIN_TEMP_INTENT)
        val effTSlot = maxOf(tempSlot, MIN_TEMP_SLOT)

        val intentProbs = softmax(intentLogits, effTIntent)
        val bestIntentIdx = argmax(intentProbs)
        val intent = labels.intents.getOrElse(bestIntentIdx) { "IGNORE" }
        val intentConf = intentProbs.getOrElse(bestIntentIdx) { 0f }

        if (intent == "IGNORE") {
            return EdgeDecision.Ignored(intentConf)
        }
        if (intent == "STOCK_BUY" || intent == "STOCK_SELL") {
            // Stock fills are handled strictly by deterministic parseStockFill in Phase A.
            return EdgeDecision.Abstain(intent, intentConf)
        }
        if (intentConf < pendingThreshold) {
            return EdgeDecision.Abstain(intent, intentConf)
        }

        val (parsedType, parsedKind) = when (intent) {
            "EXPENSE" -> ParsedType.EXPENSE to ParsedKind.NORMAL
            "INCOME" -> ParsedType.INCOME to ParsedKind.NORMAL
            "TRANSFER_OUT" -> ParsedType.EXPENSE to ParsedKind.TRANSFER_OUT
            "TRANSFER_IN" -> ParsedType.INCOME to ParsedKind.TRANSFER_IN
            "WITHDRAWAL" -> ParsedType.EXPENSE to ParsedKind.WITHDRAWAL
            "TOPUP_OUT" -> ParsedType.EXPENSE to ParsedKind.TOPUP_OUT
            "TOPUP_IN" -> ParsedType.INCOME to ParsedKind.TOPUP_IN
            "CARD_PAYMENT" -> ParsedType.EXPENSE to ParsedKind.CARD_PAYMENT
            else -> return EdgeDecision.Abstain(intent, intentConf)
        }

        // BIO slot decoding (identical span merging semantics to Python decode_prediction).
        val slots = HashMap<String, MutableList<String>>()
        var curLabel: String? = null
        var curS = -1
        var curE = -1

        fun flush() {
            val lbl = curLabel ?: return
            if (curS >= 0 && curE > curS && curE <= input.length) {
                val value = input.substring(curS, curE).trim()
                if (value.isNotEmpty()) {
                    slots.getOrPut(lbl) { ArrayList() }.add(value)
                }
            }
            curLabel = null
            curS = -1
            curE = -1
        }

        val tokenCount = minOf(startOffsets.size, endOffsets.size, slotLogits.size)
        for (tIdx in 0 until tokenCount) {
            val os = startOffsets[tIdx]
            val oe = endOffsets[tIdx]
            if (oe <= os || os < 0 || oe > input.length) continue
            val sp = softmax(slotLogits[tIdx], effTSlot)
            val sid = argmax(sp)
            val sName = labels.slots.getOrElse(sid) { "O" }
            when {
                sName == "O" -> flush()
                sName.startsWith("B-") -> {
                    flush()
                    curLabel = sName.substring(2)
                    curS = os
                    curE = oe
                }
                sName.startsWith("I-") -> {
                    val lbl = sName.substring(2)
                    if (curLabel == lbl) {
                        curE = maxOf(curE, oe)
                    } else {
                        flush()
                        curLabel = lbl
                        curS = os
                        curE = oe
                    }
                }
                else -> flush()
            }
        }
        flush()

        val rawAmount = slots["AMOUNT"]?.firstOrNull() ?: return EdgeDecision.Abstain(intent, intentConf)
        val numToken = amountRegex.find(rawAmount.replace("，", ","))?.value ?: return EdgeDecision.Abstain(intent, intentConf)
        val amountMinor = Money.parseMinor(numToken.trimEnd(',')) ?: return EdgeDecision.Abstain(intent, intentConf)
        if (amountMinor <= 0L) return EdgeDecision.Abstain(intent, intentConf)

        val currency = normalizeCurrency(slots["CURRENCY"]?.firstOrNull(), input, defaultCurrency)
        val card4 = slots["CARD4"]?.firstOrNull()?.let { card4Regex.find(it)?.value }
        val merchant = slots["MERCHANT"]?.firstOrNull()?.trim()?.takeIf { it.length in 1..40 }
        val walletHint = slots["WALLET"]?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

        val tx = ParsedTransaction(
            type = parsedType,
            amountMinor = amountMinor,
            currency = currency,
            merchant = merchant,
            cardLast4 = card4,
            kind = parsedKind,
            occurredAt = null,
            walletHint = walletHint,
            // Phase A safety invariant: always route to Pending Review for real-phone validation.
            confident = false,
        )
        return EdgeDecision.Parsed(tx, intent, intentConf)
    }
}
