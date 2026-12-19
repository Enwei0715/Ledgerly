package com.enwei.ledgerly.net

import android.content.Context
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.places.ApiBudget
import com.enwei.ledgerly.core.places.PaidApi
import java.time.LocalDate
import java.time.YearMonth

/**
 * 計費地圖請求的計數器：送出前先計數，超過每日或每月上限就拒絕。
 * 存在獨立的設定檔 api_budget（不進任何備份，還原備份不會重設次數）。
 */
object ApiMeter {
    private val prefs by lazy {
        LedgerlyApp.instance.getSharedPreferences("api_budget", Context.MODE_PRIVATE).also { migrateGooglePlaces(it) }
    }

    /** 舊版 GooglePlaces 自己在 gplaces 記次數（d:日期、m:年月）；第一次使用時併入 GOOGLE_TEXT 的計數，之後清掉並做記號。 */
    private fun migrateGooglePlaces(p: android.content.SharedPreferences) {
        if (p.getBoolean("migrated_gplaces", false)) return
        val old = LedgerlyApp.instance.getSharedPreferences("gplaces", Context.MODE_PRIVATE)
        val od = old.getInt("d:${LocalDate.now()}", 0); val om = old.getInt("m:${YearMonth.now()}", 0)
        val dk = dayKey(PaidApi.GOOGLE_TEXT); val mk = monthKey(PaidApi.GOOGLE_TEXT)
        val e = p.edit().putBoolean("migrated_gplaces", true)
        if (od > 0) e.putInt(dk, p.getInt(dk, 0) + od)
        if (om > 0) e.putInt(mk, p.getInt(mk, 0) + om)
        if (e.commit()) {
            val r = old.edit()
            for (k in old.all.keys) if (k.startsWith("d:") || k.startsWith("m:")) r.remove(k)
            r.commit()
        }
    }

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

    /** 伺服器命中快取或暫時性錯誤時退還一次本機計數（最低為 0） */
    @Synchronized
    fun refund(api: PaidApi) {
        val dk = dayKey(api); val mk = monthKey(api)
        val d = prefs.getInt(dk, 0); val m = prefs.getInt(mk, 0)
        prefs.edit().putInt(dk, (d - 1).coerceAtLeast(0)).putInt(mk, (m - 1).coerceAtLeast(0)).commit()
    }

    @Synchronized fun usedToday(api: PaidApi): Int = prefs.getInt(dayKey(api), 0)
    @Synchronized fun usedThisMonth(api: PaidApi): Int = prefs.getInt(monthKey(api), 0)

    /** 拒絕時顯示的原因（說明是今天還是本月） */
    fun refusal(api: PaidApi): String =
        if (usedToday(api) >= api.daily) "已達今日查詢上限（${api.label}）" else "已達本月查詢上限（${api.label}）"
}
