package com.enwei.moneymanager.core.feed

/** RSS 文字處理（App 與伺服器 server/src/rss.ts 的 realSummary 規則相同）。 */
object RssText {
    private val leading = Regex("^(?:[\\s\\u00A0\\-–—|:：]|&nbsp;)+")

    /**
     * Google 新聞的 description 只是「標題連結＋來源名稱」，不是摘要：這種情況回空字串，
     * 避免同樣的文字存兩次，也避免 AI 以為讀到了摘要。
     * [raw] 是含「 - 來源」的原始標題，[title] 是去掉來源後的標題。
     */
    fun realSummary(summary: String, raw: String, title: String, source: String): String {
        val s = summary.replace(' ', ' ').trim()
        for (head in listOf(raw, title)) {
            val h = head.replace(' ', ' ').trim()
            if (h.isNotEmpty() && s.startsWith(h)) {
                val rest = s.substring(h.length).replace(leading, "").trim()
                if (rest.isEmpty() || rest == source || (source.isNotEmpty() && source.startsWith(rest))) return ""
            }
        }
        return summary
    }
}
