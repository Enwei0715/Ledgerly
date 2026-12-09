package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MoreMenuTest {
    private fun ids(s: MenuSection) = s.items.map { it.id }

    @Test fun allOnSettingsFirstThenFourSections() {
        val m = MoreMenu.sections(notif = true, unhideNeeded = true, ai = true, stocks = true)
        // 設定放最上面，一般使用者一眼就找得到
        assertEquals(listOf("設定", "記帳", "自動化", "問 AI", "資料"), m.map { it.title })
        assertEquals(listOf("settings"), ids(m[0]))
        assertEquals(listOf("pending", "recurring", "macros", "budget"), ids(m[1]))
        assertEquals(listOf("待確認", "週期交易", "巨集", "預算"), m[1].items.map { it.label })
        assertEquals(listOf("notif", "unhide"), ids(m[2]))
        assertEquals(listOf("ai-hub"), ids(m[3]))
        assertEquals(listOf("backup", "fx"), ids(m[4]))
    }
    @Test fun notifOffDropsAutomation() {
        assertFalse(MoreMenu.sections(notif = false, unhideNeeded = true, ai = true, stocks = true).any { it.title == "自動化" })
    }
    @Test fun unhideOnlyWhenNeeded() {
        val auto = MoreMenu.sections(notif = true, unhideNeeded = false, ai = true, stocks = true).first { it.title == "自動化" }
        assertEquals(listOf("notif"), ids(auto))
    }
    @Test fun aiOffDropsAi() { assertFalse(MoreMenu.sections(notif = true, unhideNeeded = true, ai = false, stocks = true).any { it.title == "問 AI" }) }
    @Test fun noInterimSections() {
        val titles = MoreMenu.sections(notif = true, unhideNeeded = true, ai = true, stocks = true).map { it.title }
        assertFalse("分析與帳戶" in titles || "投資" in titles)
    }
    @Test fun noRouteTwice() {
        val all = MoreMenu.sections(notif = true, unhideNeeded = true, ai = true, stocks = true).flatMap { s -> s.items.map { it.route } }
        assertEquals(all.size, all.toSet().size)
    }
}
