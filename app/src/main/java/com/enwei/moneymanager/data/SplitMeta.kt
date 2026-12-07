package com.enwei.moneymanager.data

import android.content.Context
import com.enwei.moneymanager.MoneyApp

/**
 * 別人付款的分帳：本機帳裡只記「你的部分」（從付款人的往來帳戶付），
 * 這裡另外記下當時的總額、分攤的人與分法，編輯時才能還原成原本的樣子。
 */
object SplitMeta {
    data class Meta(val total: Long, val rows: String, val mode: Int, val myW: Int)

    private fun prefs() = MoneyApp.instance.getSharedPreferences("split_meta", Context.MODE_PRIVATE)

    fun put(txnId: Long, total: Long, rows: String, mode: Int, myW: Int) {
        prefs().edit().putString(txnId.toString(), listOf(total, mode, myW).joinToString(",") + "\u0001" + rows).apply()
    }

    fun get(txnId: Long): Meta? {
        val v = prefs().getString(txnId.toString(), null) ?: return null
        val head = v.substringBefore('\u0001').split(",")
        return Meta(head.getOrNull(0)?.toLongOrNull() ?: return null, v.substringAfter('\u0001', ""),
            head.getOrNull(1)?.toIntOrNull() ?: 2, head.getOrNull(2)?.toIntOrNull() ?: 1)
    }
}
