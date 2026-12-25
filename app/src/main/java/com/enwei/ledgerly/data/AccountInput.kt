package com.enwei.ledgerly.data

import com.enwei.ledgerly.core.Money

/** 帳戶表單上的金額：可以有千分位、小數與負號；沒填或看不懂時回傳 null */
fun parseAmountInput(text: String): Double? = text.replace(",", "").replace("，", "").trim().toDoubleOrNull()

/** 最小單位 → 輸入框文字：保留小數與正負號（12345 → 123.45） */
fun amountInputText(minor: Long): String =
    java.math.BigDecimal.valueOf(minor, 2).stripTrailingZeros().toPlainString().let { if (minor == 0L) "0" else it }

/** 期初金額 → 輸入框文字。信用卡顯示「欠款」（存的是負數）；借貸的方向另外選，只顯示大小 */
fun initialBalanceText(type: AccountType, minor: Long): String = amountInputText(
    when (type) {
        AccountType.CREDIT_CARD -> -minor
        AccountType.LOAN -> kotlin.math.abs(minor)
        else -> minor
    },
)

/** 輸入框 → 要存的期初金額，和 [initialBalanceText] 互為反向：沒改就按儲存，數字不會變 */
fun initialBalanceMinor(type: AccountType, input: Double, loanOwedToYou: Boolean): Long {
    val minor = Money.toMinor(input)
    return when (type) {
        AccountType.CREDIT_CARD -> -minor
        AccountType.LOAN -> if (loanOwedToYou) kotlin.math.abs(minor) else -kotlin.math.abs(minor)
        else -> minor
    }
}
