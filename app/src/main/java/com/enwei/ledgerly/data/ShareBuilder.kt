package com.enwei.ledgerly.data

/**
 * 一筆（或一組）本機交易要傳給好友的內容。只看資料、不碰資料庫與網路，方便測試。
 */
internal sealed interface ShareContent {
    /** 這筆和好友無關（一般收支、代收、待審核）：傳過的要撤回 */
    data object None : ShareContent
    /** 有往來對象，但沒有連結 App 好友：不傳，傳過的也保持原樣 */
    data object Unlinked : ShareContent
    data class Split(val payer: String, val total: Long, val parts: Map<String, Long>) : ShareContent
    data class Settle(val from: String, val to: String, val total: Long) : ShareContent
}

internal object ShareBuilder {
    /**
     * @param t 主交易（分帳的主支出、代墊的其中一筆，或單筆收付款）
     * @param group 同一組分帳的所有交易（含 [t]）
     * @param meta 好友先付時另外記下的總額與其他人的部分
     */
    fun build(
        t: TxnEntity, group: List<TxnEntity>, meta: SplitMeta.Meta?, me: String,
        isPerson: (Long?) -> Boolean, uidOf: (Long?) -> String?,
    ): ShareContent {
        if (t.status != TxnStatus.CONFIRMED) return ShareContent.None
        return when (t.type) {
            TxnType.INCOME -> ShareContent.None
            TxnType.EXPENSE -> if (isPerson(t.accountId)) friendPaid(t, meta, me, uidOf)
                else iPaid(me, t.amount, group.filter { it.id != t.id && isPerson(it.toAccountId) }, uidOf)
            TxnType.TRANSFER -> {
                val out = isPerson(t.toAccountId); val inn = isPerson(t.accountId)
                val split = t.externalKey?.let { it.startsWith("ADV:") || it.startsWith("SPLIT:") } == true || t.merchant?.startsWith("代墊") == true
                when {
                    out == inn -> ShareContent.None
                    split && out -> iPaid(me, 0L, group.filter { isPerson(it.toAccountId) }, uidOf)
                    split -> ShareContent.None
                    out -> uidOf(t.toAccountId)?.let { ShareContent.Settle(me, it, t.amount) } ?: ShareContent.Unlinked
                    else -> uidOf(t.accountId)?.let { ShareContent.Settle(it, me, t.toAmount ?: t.amount) } ?: ShareContent.Unlinked
                }
            }
        }
    }

    private fun iPaid(me: String, own: Long, rows: List<TxnEntity>, uidOf: (Long?) -> String?): ShareContent {
        if (rows.isEmpty()) return ShareContent.None
        val parts = linkedMapOf(me to own)
        rows.forEach { r -> uidOf(r.toAccountId)?.let { parts[it] = (parts[it] ?: 0L) + r.amount } }
        if (parts.size == 1) return ShareContent.Unlinked
        return ShareContent.Split(me, own + rows.sumOf { it.amount }, parts)
    }

    private fun friendPaid(t: TxnEntity, meta: SplitMeta.Meta?, me: String, uidOf: (Long?) -> String?): ShareContent {
        val payer = uidOf(t.accountId) ?: return ShareContent.Unlinked
        val others = meta?.others().orEmpty().filter { it.first != t.accountId && it.second > 0 }
        val taken = t.amount + others.sumOf { it.second }
        // 記下的總額比各人的部分加起來還小：資料對不上，只用我的部分
        if (meta == null || meta.total < taken) return ShareContent.Split(payer, t.amount, mapOf(me to t.amount, payer to 0L))
        val parts = linkedMapOf(me to t.amount, payer to meta.total - taken)
        others.forEach { (pid, v) -> uidOf(pid)?.let { parts[it] = (parts[it] ?: 0L) + v } }
        return ShareContent.Split(payer, meta.total, parts)
    }

    /** 名稱看起來是同一筆（例如「午餐」與「公館午餐」）：確認好友的共用帳時預設合併，其餘由使用者決定 */
    fun sameTitle(a: String?, b: String?): Boolean {
        fun norm(s: String?) = s.orEmpty().removePrefix("代墊：").filter { it.isLetterOrDigit() }.lowercase()
        val x = norm(a); val y = norm(b)
        return x.length >= 2 && y.length >= 2 && (x.contains(y) || y.contains(x))
    }
}
