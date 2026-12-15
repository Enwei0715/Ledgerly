package com.enwei.ledgerly.core

import java.time.LocalDate

/**
 * 券商對帳單／成交明細 CSV 解析。各家欄位名稱不同，這裡用常見別名自動對應，
 * 只需要有「日期、代號、買賣、股數、價格」五欄，手續費和交易稅有就帶入。
 */
object BrokerCsv {
    data class Row(
        val date: LocalDate, val symbol: String, val name: String?, val side: StockSide,
        val shares: Double, val price: Double, val fee: Double, val tax: Double, val market: Market,
    )
    data class Result(val rows: List<Row>, val skipped: Int, val missing: List<String>)

    private val aliases = mapOf(
        "date" to listOf("成交日期", "交易日期", "成交日", "日期", "trade date", "date"),
        "symbol" to listOf("股票代號", "證券代號", "商品代號", "股票代碼", "代號", "代碼", "symbol", "ticker"),
        "name" to listOf("股票名稱", "證券名稱", "商品名稱", "名稱", "name", "description"),
        "side" to listOf("買賣別", "交易類別", "交易別", "買賣", "種類", "類別", "side", "action", "type"),
        "shares" to listOf("成交股數", "股數", "成交數量", "數量", "quantity", "shares", "qty"),
        "price" to listOf("成交價格", "成交價", "成交單價", "單價", "價格", "price"),
        "fee" to listOf("手續費", "commission", "fee"),
        "tax" to listOf("證交稅", "交易稅", "交易税", "tax"),
    )
    private val labels = mapOf("date" to "日期", "symbol" to "代號", "side" to "買賣", "shares" to "股數", "price" to "價格")

    fun splitLine(line: String): List<String> {
        val out = ArrayList<String>(); val sb = StringBuilder(); var q = false; var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                q && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> q = !q
                !q && (c == ',' || c == '\t') -> { out += sb.toString().trim(); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out += sb.toString().trim()
        return out
    }

    fun parseDate(raw: String): LocalDate? {
        val s = raw.trim().replace('.', '/').replace('-', '/')
        Regex("^(\\d{8})$").find(s)?.let { return runCatching { LocalDate.of(s.take(4).toInt(), s.substring(4, 6).toInt(), s.takeLast(2).toInt()) }.getOrNull() }
        val p = s.split('/').mapNotNull { it.trim().takeWhile(Char::isDigit).toIntOrNull() }
        if (p.size < 3) return null
        return runCatching {
            when {
                p[0] > 1000 -> LocalDate.of(p[0], p[1], p[2])
                p[2] > 1000 -> LocalDate.of(p[2], p[0], p[1]) // 美式 MM/dd/yyyy
                p[0] in 80..200 -> LocalDate.of(p[0] + 1911, p[1], p[2]) // 民國年
                else -> null
            }
        }.getOrNull()
    }

    private fun num(s: String?): Double? = s?.replace(",", "")?.replace("$", "")?.replace("NT", "")?.trim()?.toDoubleOrNull()

    fun parse(text: String): Result {
        val lines = text.removePrefix("\uFEFF").lines().filter { it.isNotBlank() }
        // 有些券商前面幾行是帳號、期間說明：找第一個對得到日期+代號的那行當表頭
        var headerIdx = -1; var cols = emptyMap<String, Int>()
        for ((i, l) in lines.withIndex().take(15)) {
            val h = splitLine(l).map { it.lowercase().replace(" ", "") }
            val m = HashMap<String, Int>()
            aliases.forEach { (k, names) ->
                val idx = names.firstNotNullOfOrNull { n -> h.indexOfFirst { it == n.replace(" ", "") }.takeIf { it >= 0 } }
                    ?: names.firstNotNullOfOrNull { n -> h.indexOfFirst { it.contains(n.replace(" ", "")) }.takeIf { it >= 0 } }
                if (idx != null && idx !in m.values) m[k] = idx
            }
            if ("date" in m && "symbol" in m) { headerIdx = i; cols = m; break }
        }
        val missing = labels.filterKeys { it !in cols }.values.toList()
        if (headerIdx < 0 || missing.isNotEmpty()) return Result(emptyList(), lines.size, if (headerIdx < 0) labels.values.toList() else missing)
        var skipped = 0
        val rows = lines.drop(headerIdx + 1).mapNotNull { l ->
            val c = splitLine(l)
            fun get(k: String) = cols[k]?.let { c.getOrNull(it) }
            val sideRaw = get("side").orEmpty().lowercase()
            val side = when {
                "買" in sideRaw || "buy" in sideRaw || sideRaw == "b" -> StockSide.BUY
                "賣" in sideRaw || "sell" in sideRaw || sideRaw == "s" -> StockSide.SELL
                else -> null
            }
            val date = get("date")?.let(::parseDate)
            val sym = get("symbol")?.trim()?.uppercase()?.removeSuffix(".TW")
            val shares = num(get("shares"))?.let { kotlin.math.abs(it) }
            val price = num(get("price"))
            if (side == null || date == null || sym.isNullOrBlank() || shares == null || shares <= 0 || price == null || price <= 0) {
                skipped++; return@mapNotNull null
            }
            Row(
                date, sym, get("name")?.takeIf { it.isNotBlank() }, side, shares, price,
                kotlin.math.abs(num(get("fee")) ?: 0.0), kotlin.math.abs(num(get("tax")) ?: 0.0),
                if (sym.first().isDigit()) Market.TW else Market.US,
            )
        }
        return Result(rows, skipped, emptyList())
    }

    /** 同一筆成交重複匯入時用來去重 */
    fun key(r: Row) = "CSV:${r.market}:${r.symbol}:${r.date}:${r.side}:${r.shares}:${r.price}"
}
