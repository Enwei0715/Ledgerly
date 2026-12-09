package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MoreMenuTest {
    private fun ids(s: MenuSection) = s.items.map { it.id }

    @Test fun allOnHasFiveSectionsInOrder() {
        val m = MoreMenu.sections(notif = true, unhideNeeded = true, ai = true)
        assertEquals(listOf("記帳", "自動化", "問 AI", "資料", "設定"), m.map { it.title })
        assertEquals(listOf("pending", "recurring", "macros", "budget"), ids(m[0]))
        assertEquals(listOf("待確認", "週期交易", "巨集", "預算"), m[0].items.map { it.label })
        assertEquals(listOf("notif", "unhide"), ids(m[1]))
        assertEquals(listOf("ai-hub"), ids(m[2]))
        assertEquals(listOf("backup", "fx"), ids(m[3]))
        assertEquals(listOf("settings"), ids(m[4]))
    }
    @Test fun notifOffDropsAutomation() {
        assertFalse(MoreMenu.sections(notif = false, unhideNeeded = true, ai = true).any { it.title == "自動化" })
    }
    @Test fun unhideOnlyWhenNeeded() {
        val auto = MoreMenu.sections(notif = true, unhideNeeded = false, ai = true).first { it.title == "自動化" }
        assertEquals(listOf("notif"), ids(auto))
    }
    @Test fun aiOffDropsAi() { assertFalse(MoreMenu.sections(notif = true, unhideNeeded = true, ai = false).any { it.title == "問 AI" }) }
    @Test fun noRouteTwice() {
        val all = MoreMenu.sections(notif = true, unhideNeeded = true, ai = true).flatMap { s -> s.items.map { it.route } }
        assertEquals(all.size, all.toSet().size)
    }
}
