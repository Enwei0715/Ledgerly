package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MerchantNamingTest {
    @Test fun rawAliasWins() {
        assertEquals(MerchantNaming.Choice("A店", true), MerchantNaming.choose("RAW", mapOf("RAW" to "A店", "全家" to "B店"), "全家"))
    }
    @Test fun dictNameAliasWinsOverDictName() {
        assertEquals(MerchantNaming.Choice("我的全家", true), MerchantNaming.choose("FAMILYMART 001", mapOf("全家" to "我的全家"), "全家"))
    }
    @Test fun dictNameUsedWithoutAlias() {
        assertEquals(MerchantNaming.Choice("全家", true), MerchantNaming.choose("FAMILYMART 001", emptyMap(), "全家"))
    }
    @Test fun noDictKeepsRaw() {
        assertEquals(MerchantNaming.Choice("RAW", false), MerchantNaming.choose("RAW", emptyMap(), null))
        assertEquals(MerchantNaming.Choice(null, false), MerchantNaming.choose(null, emptyMap(), null))
    }
}
