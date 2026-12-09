package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Test

class RoutesTest {
    private fun r(route: String, stocks: Boolean = true) = Routes.resolve(route, stocks)

    @Test fun tabsOpenThemselves() { for (t in Routes.TABS) assertEquals(RouteTarget(t), r(t)) }
    @Test fun reviewAndReportOpenAnalysis() {
        assertEquals(RouteTarget("stats", section = 1), r("review"))
        assertEquals(RouteTarget("stats", section = 1), r("report"))
    }
    @Test fun investOpensAssetsInvesting() { assertEquals(RouteTarget("accounts", section = 1), r("invest")) }
    @Test fun assistantPushesOverInvesting() {
        assertEquals(RouteTarget("accounts", section = 1, push = "assistant"), r("assistant"))
        assertEquals(RouteTarget("accounts", section = 1, push = "assistant"), r("advisor"))
        assertEquals(RouteTarget("accounts", section = 1, push = "assistant", advisorSub = 2), r("advisor:2"))
    }
    @Test fun stockSearchPushesOverInvesting() { assertEquals(RouteTarget("accounts", section = 1, push = "stocksearch"), r("stocksearch")) }
    @Test fun stocksOffFallsBackToAssets() {
        for (x in listOf("invest", "advisor:2", "stocksearch", "assistant")) assertEquals(x, RouteTarget("accounts"), r(x, stocks = false))
    }
    @Test fun accountScreensOpenAccountSettings() {
        assertEquals(RouteTarget("accounts", push = "accountsettings"), r("accountorder"))
        assertEquals(RouteTarget("accounts", push = "accountsettings"), r("accountgroups"))
    }
    @Test fun merchantsUnderStats() { assertEquals(RouteTarget("stats", section = 2, push = "merchants"), r("merchants")) }
    @Test fun spendmapOpensStatsPlaces() { assertEquals(RouteTarget("stats", section = 2), r("spendmap")) }
    @Test fun toolsUnderMore() {
        for (x in listOf("settings", "backup", "pending", "notif", "budget", "recurring", "macros", "ai", "ai-hub", "unhide", "fx"))
            assertEquals(x, RouteTarget("more", push = x), r(x))
        assertEquals(RouteTarget("more", push = "notif?x=1"), r("notif?x=1"))
    }
    @Test fun unknownRoutesPushAsIs() { assertEquals(RouteTarget(null, push = "txn/12"), r("txn/12")) }
}
