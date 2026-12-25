package com.enwei.ledgerly.core

/** 「轉入」「跨行轉帳」「入帳」只是在說錢怎麼動，不是店名，也不是付錢給你的人 */
object MovementWords {
    private const val HOW = "(?:跨行|自行|他行|本行|網銀|網路|行動|行銀|即時|約定|非約定|台幣|臺幣|新台幣|外幣|ATM|atm)*"
    private const val WHAT = "(?:轉入|轉出|轉帳|轉账|跨轉|匯入|匯出|匯款|入帳|入账|存入|存款|扣款|扣帳|出帳|收款|付款|支付|提款|提領|領現|入金|出金|儲值|加值)"
    private val whole = Regex("^$HOW$WHAT{1,2}(?:成功|完成|通知|交易|款項|結果)*$")

    fun isMovement(name: String?): Boolean =
        name != null && whole.matches(name.filter { it.isLetterOrDigit() })
}
