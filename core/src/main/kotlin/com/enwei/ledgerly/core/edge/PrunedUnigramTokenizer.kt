package com.enwei.ledgerly.core.edge

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.Normalizer

/**
 * Pure-Kotlin 1:1 port of the Python SentencePiece Unigram Viterbi tokenizer
 * used during training (`ml/edge-notif/_build_notebook.py`).
 */
class PrunedUnigramTokenizer(
    pieces: List<Pair<String, Double>>,
    val bosId: Int = 0,
    val padId: Int = 1,
    val eosId: Int = 2,
    val unkId: Int = 3,
) {
    class TokenizedInput(
        val ids: LongArray,
        val attentionMask: LongArray,
        val startOffsets: IntArray,
        val endOffsets: IntArray,
    )

    private class TrieNode {
        val children = HashMap<Char, TrieNode>(4)
        var tokenId: Int = -1
        var score: Double = 0.0
    }

    private val root = TrieNode()
    private val unkScore: Double
    val vocabSize: Int = pieces.size

    init {
        val minScore = pieces.asSequence().map { it.second }.filter { it < 0.0 }.minOrNull() ?: -10.0
        unkScore = minScore - 10.0
        for (idx in pieces.indices) {
            val (piece, rawScore) = pieces[idx]
            if (idx == bosId || idx == padId || idx == eosId || idx == unkId) continue
            if (piece.startsWith("<") && piece.endsWith(">")) continue
            val safeScore = if (rawScore < 0.0) rawScore else (minScore - 1.0)
            var node = root
            for (ch in piece) {
                node = node.children.getOrPut(ch) { TrieNode() }
            }
            node.tokenId = idx
            node.score = safeScore
        }
    }

    internal data class Normalized(
        val text: String,
        val startMap: IntArray,
        val endMap: IntArray,
    )

    internal fun normalizeWithMap(text: String): Normalized {
        val out = StringBuilder(text.length + 8)
        val starts = ArrayList<Int>(text.length + 8)
        val ends = ArrayList<Int>(text.length + 8)
        out.append(SPIECE)
        starts.add(0)
        ends.add(0)

        val n = text.length
        var i = 0
        while (i < n) {
            val cp = text.codePointAt(i)
            val charLen = Character.charCount(cp)
            if (Character.isWhitespace(cp)) {
                var j = i + charLen
                while (j < n) {
                    val nextCp = text.codePointAt(j)
                    if (!Character.isWhitespace(nextCp)) break
                    j += Character.charCount(nextCp)
                }
                if (out.isNotEmpty() && out[out.length - 1] != SPIECE) {
                    out.append(SPIECE)
                    starts.add(i)
                    ends.add(j)
                }
                i = j
            } else {
                val rawChunk = text.substring(i, i + charLen)
                val nf = Normalizer.normalize(rawChunk, Normalizer.Form.NFKC)
                if (nf.isEmpty()) {
                    i += charLen
                    continue
                }
                var k = 0
                while (k < nf.length) {
                    val ncp = nf.codePointAt(k)
                    val nLen = Character.charCount(ncp)
                    if (Character.isWhitespace(ncp)) {
                        if (out.isNotEmpty() && out[out.length - 1] != SPIECE) {
                            out.append(SPIECE)
                            starts.add(i)
                            ends.add(i + charLen)
                        }
                    } else {
                        for (cIdx in k until k + nLen) {
                            out.append(nf[cIdx])
                            starts.add(i)
                            ends.add(i + charLen)
                        }
                    }
                    k += nLen
                }
                i += charLen
            }
        }
        return Normalized(out.toString(), starts.toIntArray(), ends.toIntArray())
    }

    fun tokenizeWithOffsets(text: String, maxLen: Int = 128): TokenizedInput {
        val norm = normalizeWithMap(text)
        val s = norm.text
        val m = s.length
        val negInf = -1e18
        val dp = DoubleArray(m + 1) { negInf }
        val prevPos = IntArray(m + 1)
        val prevTid = IntArray(m + 1) { unkId }
        dp[0] = 0.0

        for (i in 0 until m) {
            if (dp[i] <= negInf / 2.0) continue
            var node: TrieNode? = root
            var j = i
            var matchedLen1 = false
            while (j < m) {
                val next = node?.children?.get(s[j]) ?: break
                node = next
                j++
                if (next.tokenId >= 0) {
                    val cand = dp[i] + next.score
                    if (cand > dp[j]) {
                        dp[j] = cand
                        prevPos[j] = i
                        prevTid[j] = next.tokenId
                    }
                    if (j - i == 1) matchedLen1 = true
                }
            }
            if (!matchedLen1) {
                val cand = dp[i] + unkScore
                if (cand > dp[i + 1]) {
                    dp[i + 1] = cand
                    prevPos[i + 1] = i
                    prevTid[i + 1] = unkId
                }
            }
        }

        // Backtrack
        val revIds = ArrayList<Int>(m)
        val revStarts = ArrayList<Int>(m)
        val revEnds = ArrayList<Int>(m)
        var pos = m
        while (pos > 0) {
            val pStart = prevPos[pos]
            val tid = prevTid[pos]
            var rawS = -1
            var rawE = -1
            for (k in pStart until pos) {
                val cs = norm.startMap[k]
                val ce = norm.endMap[k]
                if (ce > cs && s[k] != SPIECE) {
                    if (rawS < 0) rawS = cs
                    rawE = ce
                }
            }
            if (rawS < 0) {
                rawS = 0
                rawE = 0
            }
            revIds.add(tid)
            revStarts.add(rawS)
            revEnds.add(rawE)
            pos = pStart
        }

        val maxBody = (maxLen - 2).coerceAtLeast(0)
        val bodyCount = minOf(revIds.size, maxBody)
        val totalLen = bodyCount + 2
        val ids = LongArray(totalLen)
        val mask = LongArray(totalLen) { 1L }
        val startOffsets = IntArray(totalLen)
        val endOffsets = IntArray(totalLen)

        ids[0] = bosId.toLong()
        startOffsets[0] = 0
        endOffsets[0] = 0
        for (idx in 0 until bodyCount) {
            val revIdx = revIds.size - 1 - idx
            ids[idx + 1] = revIds[revIdx].toLong()
            startOffsets[idx + 1] = revStarts[revIdx]
            endOffsets[idx + 1] = revEnds[revIdx]
        }
        ids[totalLen - 1] = eosId.toLong()
        startOffsets[totalLen - 1] = 0
        endOffsets[totalLen - 1] = 0

        return TokenizedInput(ids, mask, startOffsets, endOffsets)
    }

    companion object {
        const val SPIECE = '\u2581' // '▁'

        fun fromJson(jsonText: String): PrunedUnigramTokenizer {
            val obj = Json.parseToJsonElement(jsonText).jsonObject
            val bosId = obj["bos_id"]?.jsonPrimitive?.int ?: 0
            val padId = obj["pad_id"]?.jsonPrimitive?.int ?: 1
            val eosId = obj["eos_id"]?.jsonPrimitive?.int ?: 2
            val unkId = obj["unk_id"]?.jsonPrimitive?.int ?: 3
            val arr = obj["pieces"]?.jsonArray ?: error("vocab.json missing 'pieces'")
            val pieces = ArrayList<Pair<String, Double>>(arr.size)
            for (el in arr) {
                val pair = el.jsonArray
                pieces.add(pair[0].jsonPrimitive.content to pair[1].jsonPrimitive.double)
            }
            return PrunedUnigramTokenizer(pieces, bosId = bosId, padId = padId, eosId = eosId, unkId = unkId)
        }
    }
}
