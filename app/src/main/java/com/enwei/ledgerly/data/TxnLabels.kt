package com.enwei.ledgerly.data

/**
 * 轉帳與往來的標題：依兩邊帳戶判斷（繳卡費、提款、儲值、借還款），不寫進「商家」欄。
 * 舊版（與通知記帳）曾把這類說法寫進商家欄；[isSystem] 認得這些字樣，畫面上不把它們當成商家顯示或編輯。
 */
object TxnLabels {
    /** 沒有商家的轉帳收入、支出；畫面依語言翻譯 */
    const val MOVED_IN = "收到轉帳"
    const val MOVED_OUT = "轉帳支出"
    private val SYSTEM = listOf(
        Regex("^轉帳$"), Regex("^提款$"), Regex("^(電支)?儲值$"), Regex("^信用卡卡費$"), Regex("^.+ 卡費$"), Regex("^.+ 自動扣繳$"),
        // 往來（含舊版口語說法）
        Regex("^借出予 .+"), Regex("^借給 .+"), Regex("^代墊予 .+"), Regex("^幫 .+ 代墊$"),
        Regex("^收回 .+ 欠款$"), Regex("^償還 .+ 欠款$"), Regex("^向 .+ (借入|借款)$"),
        Regex("^.+ (還款|借出|還你|還給他)$"), Regex("^(還給|幫) .+"),
    )

    /** 系統自動產生的說法（不是使用者輸入的商家） */
    fun isSystem(m: String?): Boolean = m?.trim()?.let { s -> s.isNotEmpty() && SYSTEM.any { it.matches(s) } } ?: false

    /** 真正的商家或收入來源；「轉入」「跨行轉帳」這類說法不算，回傳 null */
    fun merchantOf(t: TxnEntity): String? = t.merchant?.trim()
        ?.takeIf { it.isNotEmpty() && !(t.type != TxnType.TRANSFER && com.enwei.ledgerly.core.MovementWords.isMovement(it)) }

    /** 由轉帳通知記下、沒有商家的收入或支出：是「收到轉帳」還是「轉帳支出」；不是這種就回傳 null */
    fun movementTitle(t: TxnEntity): String? {
        if (t.type == TxnType.TRANSFER || merchantOf(t) != null) return null
        val moved = com.enwei.ledgerly.core.MovementWords.isMovement(t.merchant) || t.rawText?.startsWith(TRANSFER_TAG) == true
        return when {
            !moved -> null
            t.type == TxnType.INCOME -> MOVED_IN
            else -> MOVED_OUT
        }
    }

    /** 往來的說法（遷移舊資料用：這些不保留在商家欄） */
    fun isDebtPhrase(m: String?): Boolean = m?.trim()?.let { s ->
        listOf(
            Regex("^借出予 .+"), Regex("^幫 .+ 代墊$"), Regex("^收回 .+ 欠款$"),
            Regex("^償還 .+ 欠款$"), Regex("^向 .+ (借入|借款)$"),
            Regex("^.+ (還款|借出|還你|還給他)$"), Regex("^(借給|還給) .+"),
        ).any { it.matches(s) }
    } ?: false

    /** 轉帳（非往來）的標題；一般帳戶之間的轉帳回傳 null（只顯示「A → B」） */
    fun transferTitle(from: AccountEntity?, to: AccountEntity?): String? = when {
        // 往來對象（好友帳單、代墊、還款）：沒對應到往來紀錄時也要寫出是誰，不只顯示「轉帳」
        to?.type == AccountType.LOAN -> "往來：${to.name}"
        from?.type == AccountType.LOAN -> "往來：${from.name}"
        to?.type == AccountType.CREDIT_CARD -> "繳 ${to.name} 卡費"
        to?.type == AccountType.CASH && from?.type == AccountType.BANK -> "提款"
        to?.type == AccountType.EWALLET || to?.type == AccountType.TRANSIT_CARD -> "儲值 ${to.name}"
        else -> null
    }

    /** 清單上的標題：使用者填的商家優先；系統字樣改用依帳戶判斷的標題 */
    fun title(t: TxnEntity, from: AccountEntity?, to: AccountEntity?): String? {
        val m = t.merchant?.trim()?.takeIf { it.isNotEmpty() }
        if (t.type != TxnType.TRANSFER) return m
        return m?.takeIf { !isSystem(it) } ?: transferTitle(from, to)
    }
}
