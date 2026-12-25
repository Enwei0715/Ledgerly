package com.enwei.ledgerly.ui.components

import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.theme.LedgerlyStrings
import java.time.LocalDate

/** 畫面上的日期：今年只寫月日，其他年份才加上年份 */
fun shortDate(dateIso: String, strings: LedgerlyStrings, today: LocalDate = LocalDate.now()): String {
    val d = runCatching { LocalDate.parse(dateIso.take(10)) }.getOrNull() ?: return dateIso
    val sameYear = d.year == today.year
    return when (strings.languageCode) {
        1, 3, 4 -> (if (sameYear) "" else "${d.year}年") + "${d.monthValue}月${d.dayOfMonth}日"
        else -> "${strings.monthAbbr.getOrElse(d.monthValue - 1) { "" }} ${d.dayOfMonth}" + if (sameYear) "" else ", ${d.year}"
    }
}

/** 往來的一句話說明，例如「幫 小明 代墊」；[kind] 是 DebtKind 的名稱或 FRIEND_PAID */
fun debtPhrase(kind: String, who: String, strings: LedgerlyStrings): String = when (kind) {
    "LEND" -> strings.tr("借給 $who", "Lent to $who", "$who に貸した")
    "ADVANCE" -> strings.tr("幫 $who 代墊", "Paid for $who", "$who の分を立替")
    "COLLECT" -> strings.tr("$who 還款", "$who paid you back", "$who から返済")
    "BORROW" -> strings.tr("向 $who 借款", "Borrowed from $who", "$who から借りた")
    "REPAY" -> strings.tr("還給 $who", "Paid back $who", "$who に返済")
    "FRIEND_PAID" -> strings.tr("$who 先付", "$who paid for you", "$who が立替")
    else -> strings.tr("與 $who 往來", "With $who", "$who との貸し借り")
}

/** 往來種類的短標籤 */
fun debtLabel(kind: String, strings: LedgerlyStrings): String = when (kind) {
    "LEND" -> strings.tr("借出", "Lent", "貸し")
    "ADVANCE" -> strings.tr("代墊", "Advanced", "立替")
    "COLLECT" -> strings.tr("收回", "Received", "回収")
    "BORROW" -> strings.tr("借入", "Borrowed", "借り")
    "REPAY" -> strings.tr("還款", "Repaid", "返済")
    "FRIEND_PAID" -> strings.tr("對方先付", "Friend paid", "相手立替")
    "COLLECT_SPLIT" -> strings.tr("代收", "Collected", "立替回収")
    else -> strings.tr("往來", "IOU", "貸し借り")
}

/** 交易標題：使用者自己填的原樣顯示；App 自動產生的往來說明才跟著介面語言 */
fun UiTransaction.displayTitle(strings: LedgerlyStrings): String =
    if (debtTitleKind.isNotEmpty()) debtPhrase(debtTitleKind, debtWho, strings) else movementText(title, strings)

/** 「收到轉帳」「轉帳支出」是 App 寫的標題，跟著介面語言；其他文字原樣顯示 */
fun movementText(title: String, strings: LedgerlyStrings): String = when (title) {
    com.enwei.ledgerly.data.TxnLabels.MOVED_IN -> strings.tr("收到轉帳", "Transfer received", "振込の受取")
    com.enwei.ledgerly.data.TxnLabels.MOVED_OUT -> strings.tr("轉帳支出", "Transfer sent", "振込の支払い")
    else -> title
}

/** 分類標籤：同上，自動產生的才翻譯 */
fun UiTransaction.displayTag(strings: LedgerlyStrings): String = when {
    debtTagKind.isNotEmpty() -> debtLabel(debtTagKind, strings)
    raw.categoryId != null -> categorySub
    else -> when (categorySub) {
        "收入" -> strings.tr("收入", "Income", "収入")
        "轉帳" -> strings.tr("轉帳", "Transfer", "振替")
        "未分類" -> strings.tr("未分類", "Uncategorized", "未分類")
        else -> categorySub
    }
}
