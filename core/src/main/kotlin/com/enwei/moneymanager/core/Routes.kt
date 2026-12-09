package com.enwei.moneymanager.core

/** 打開一個路由要做的事：切到哪個分頁、分頁內哪一區、再疊開哪個畫面。 */
data class RouteTarget(val tab: String?, val section: Int? = null, val push: String? = null, val advisorSub: Int? = null)

/** 舊版通知、小工具、What's New 用的路由，對應到四分頁後的新位置。 */
object Routes {
    val TABS = listOf("txns", "stats", "accounts", "more")

    private val MORE = setOf("settings", "backup", "pending", "notif", "budget", "recurring", "macros", "ai", "ai-hub", "unhide", "fx", "config", "notices")
    private val STOCK = setOf("invest", "assistant", "advisor", "stocksearch")

    fun resolve(route: String, stocksOn: Boolean): RouteTarget {
        val base = route.substringBefore('?').substringBefore('/').substringBefore(':')
        if (base in STOCK && !stocksOn) return RouteTarget("accounts")
        return when (base) {
            in TABS -> if (route == base) RouteTarget(base) else RouteTarget(base, push = route)
            "review", "report" -> RouteTarget("stats", section = 1)
            "invest" -> RouteTarget("accounts", section = 1)
            "assistant", "advisor" -> RouteTarget("accounts", section = 1, push = "assistant", advisorSub = route.substringAfter(':', "").toIntOrNull())
            "stocksearch" -> RouteTarget("accounts", section = 1, push = route)
            "accountorder", "accountgroups" -> RouteTarget("accounts", push = "accountsettings")
            // 統計 › 地點（第 3 個分頁）：店家位置疊在上面；指定月份的地圖照舊開獨立頁
            "merchants" -> RouteTarget("stats", section = 2, push = route)
            "spendmap" -> if (route == base) RouteTarget("stats", section = 2) else RouteTarget("stats", section = 2, push = route)
            in MORE -> RouteTarget("more", push = route)
            else -> RouteTarget(null, push = route)
        }
    }
}
