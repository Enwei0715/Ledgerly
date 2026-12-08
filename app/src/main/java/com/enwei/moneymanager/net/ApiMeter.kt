package com.enwei.moneymanager.net

import android.content.Context
import com.enwei.moneymanager.MoneyApp
import com.enwei.moneymanager.core.places.ApiBudget
import com.enwei.moneymanager.core.places.PaidApi
import java.time.LocalDate
import java.time.YearMonth

/**
 * 計費地圖請求的計數器：送出前先計數，超過每日或每月上限就拒絕。
 * 存在獨立的設定檔 api_budget（不進任何備份，還原備份不會重設次數）。
 */
object ApiMeter {
    private val prefs by lazy { MoneyApp.instance.getSharedPreferences("api_budget", Context.MODE_PRIVATE) }

    private fun dayKey(api: PaidApi) = "${api.name}|d:${LocalDate.now()}"
    private fun monthKey(api: PaidApi) = "${api.name}|m:${YearMonth.now()}"

    /** 還在額度內就計一次（今天與本月各加一）並回傳 true；否則回傳 false，不計數 */
    @Synchronized
    fun tryUse(api: PaidApi): Boolean {
        val dk = dayKey(api); val mk = monthKey(api)
        val d = prefs.getInt(dk, 0); val m = prefs.getInt(mk, 0)
        if (!ApiBudget.allow(api, d, m)) return false
        val e = prefs.edit().putInt(dk, d + 1).putInt(mk, m + 1)
        // 清掉舊的日計數（只留今天），月計數很少不必清
        val today = "|d:${LocalDate.now()}"
        for (k in prefs.all.keys) if (k.contains("|d:") && !k.endsWith(today)) e.remove(k)
        e.commit()
        return true
    }

    @Synchronized fun usedToday(api: PaidApi): Int = prefs.getInt(dayKey(api), 0)
    @Synchronized fun usedThisMonth(api: PaidApi): Int = prefs.getInt(monthKey(api), 0)

    /** 拒絕時顯示的原因（說明是今天還是本月） */
    fun refusal(api: PaidApi): String =
        if (usedToday(api) >= api.daily) "已達今日查詢上限（${api.label} ${api.daily} 次）" else "已達本月查詢上限（${api.label} ${api.monthly} 次）"
}
