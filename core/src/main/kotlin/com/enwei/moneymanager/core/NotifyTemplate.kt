package com.enwei.moneymanager.core

/**
 * 通知格式回報用的去識別化：金額 → {amount}，數字 → {digits}，商家、人名與標籤後的文字 → {text}。
 * 送出前會完整顯示給使用者看；伺服器也會再檢查一次。
 */
object NotifyTemplate {
    private val amount = Regex("""(?:NT\$|NTD|TWD|新[臺台]幣|\$)\s*[0-9][0-9,]*(?:\.[0-9]+)?\s*元?|[0-9][0-9,]*(?:\.[0-9]+)?\s*元""", RegexOption.IGNORE_CASE)
    private val labeled = Regex("""(商店|特店|店家|商家|收款人|付款人|戶名|對象|轉帳給|轉給|給)(\s*[:：]?\s*)(?!\{)([A-Za-z][A-Za-z .'\-]{0,40}[A-Za-z]|[^\s，,。；;:：]{1,20})""")
    private val nameBeforeTransfer = Regex("""(^|\s)[一-鿿]{2,4}(?=\s*(?:向[你您]\s*)?(轉帳|匯款))""")
    private val fromName = Regex("""(來自)\s*[^\s，,。；;的]{1,20}(?=的)""")
    private val masked = Regex("""[一-鿿](?:[*○●〇]+[一-鿿]{0,2}|O[一-鿿])""")
    private val email = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+""")
    private val digits = Regex("[0-9]+")

    /** 全形英數與 ＄＠＊ 轉成半形，其餘（如全形標點）保留原樣。 */
    private fun halfWidth(s: String): String = buildString(s.length) {
        for (c in s) append(if (c in '！'..'～' && (c.isLetterOrDigit() || c in "＄＠＊.．")) (c - 0xFEE0) else c)
    }

    fun redact(title: String?, text: String?, merchant: String?): Pair<String, String> = one(title, merchant) to one(text, merchant)

    private fun one(s: String?, merchant: String?): String {
        var r = halfWidth(s?.trim().orEmpty())
        r = email.replace(r, "{text}")
        r = amount.replace(r, "{amount}")
        merchant?.trim()?.takeIf { it.length >= 2 }?.let { r = r.replace(it, "{text}") }
        r = labeled.replace(r) { m -> m.groupValues[1] + m.groupValues[2] + "{text}" }
        r = nameBeforeTransfer.replace(r) { m -> m.groupValues[1] + "{text}" }
        r = fromName.replace(r) { m -> m.groupValues[1] + "{text}" }
        r = masked.replace(r, "{text}")
        r = digits.replace(r, "{digits}")
        return r
    }
}
