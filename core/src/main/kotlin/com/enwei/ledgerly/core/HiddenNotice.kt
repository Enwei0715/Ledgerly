package com.enwei.ledgerly.core

import java.math.BigDecimal

/** Android 15 起被系統隱藏內容的付款通知：補記用的去重鍵與金額解析。 */
object HiddenNotice {
    /** 補記項目的說明文字（也用來辨認哪些待確認是被隱藏的通知） */
    const val NOTE = "通知內容被系統隱藏"

    /**
     * 內容被隱藏時只剩標題可看。只有標題本身像一筆交易（消費、扣款、入帳…）才建立待補金額的項目；
     * 行銷推播或看不出來的一律不記，避免一堆 0 元「消費」。
     */
    private val txnTitle = Regex("消費|刷卡|交易|扣款|扣繳|付款|支付|入帳|轉帳|轉入|轉出|匯款|匯入|提款|授權|儲值|退款|收款|payment|purchase|transaction|charged|received", RegexOption.IGNORE_CASE)
    fun worthRecording(title: String?): Boolean {
        val t = NotificationParser.clean(title.orEmpty())
        if (t.isBlank()) return false
        if (NotificationParser.isPromo(t) || NotificationParser.shouldIgnore(t)) return false
        return txnTitle.containsMatchIn(t)
    }

    /** 金額還是 0、說明是 [NOTE]：等使用者補上金額的項目 */
    fun isHidden(amountMinor: Long, note: String?): Boolean = amountMinor == 0L && note == NOTE

    /** 待確認的交易要有金額與帳戶才能確認（「全部確認」也一樣） */
    fun canConfirm(amountMinor: Long, hasAccount: Boolean): Boolean = amountMinor > 0 && hasAccount

    /** 同一則通知（同 App、同發出時間）只記一次 */
    fun key(pkg: String, postedAt: Long): String = "hidden:$pkg:$postedAt"

    /** 使用者在通知上輸入的金額：接受「1,250」「NT$99」「99 元」「12.5」；0、空白或無法解析時回傳 null */
    fun parseAmount(input: String, @Suppress("UNUSED_PARAMETER") currency: String = "TWD"): Long? {
        val digits = input.filter { it.isDigit() || it == '.' }
        if (digits.isEmpty() || digits.count { it == '.' } > 1 || digits == ".") return null
        val v = digits.toBigDecimalOrNull() ?: return null
        if (v.signum() <= 0) return null
        return Money.toMinorOrNull(v)
    }
}
