package com.enwei.moneymanager.core

/**
 * 沒有自備金鑰時「問 AI」送到帳理伺服器的內容：問題，加上問題裡提到的股票代號；
 * 問到「我的持股」時才附上持股代號（不含數量與成本）。
 */
data class AskPayload(val question: String, val symbols: List<String>, val holdings: List<String>) {
    companion object {
        private const val MAX_SYMBOLS = 10
        /** 與伺服器相同的代號格式；不符的持股代號不送，免得整個問題被拒。 */
        private val serverCode = Regex("^(?:[0-9]{4,6}[A-Z]?|[A-Z][A-Z.]{0,9})$")
        private val code = Regex("(?<![0-9A-Za-z])[0-9]{4,6}[A-Z]?(?![0-9])")
        private val holdWords = listOf("持股", "怎麼處理", "要不要賣", "該賣", "停損", "停利", "加碼", "續抱", "減碼", "出場", "還能抱", "怎麼辦", "紀律")

        fun aboutMyHoldings(question: String): Boolean =
            holdWords.any { question.contains(it) } || (question.contains("我的") && question.contains("股"))

        /** [stocks]：代號 → 名稱（問題裡出現名稱也算提到） */
        fun build(question: String, stocks: List<Pair<String, String>>, holdingCodes: List<String>): AskPayload {
            val q = question.trim()
            val symbols = (code.findAll(q).map { it.value } + stocks.filter { it.second.length >= 2 && q.contains(it.second) }.map { it.first })
                .distinct().take(MAX_SYMBOLS).toList()
            val holdings = if (aboutMyHoldings(q)) holdingCodes.map { it.trim().uppercase() }.filter { serverCode.matches(it) }.distinct().take(30) else emptyList()
            return AskPayload(q, symbols, holdings)
        }
    }
}
