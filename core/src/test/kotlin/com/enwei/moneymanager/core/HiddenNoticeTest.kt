package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HiddenNoticeTest {
    @Test fun keyIsStable() { assertEquals("hidden:com.bank:1700", HiddenNotice.key("com.bank", 1700)) }
    @Test fun plainNumber() { assertEquals(Money.toMinor(120.0), HiddenNotice.parseAmount("120")) }
    @Test fun thousandsAndCurrencySigns() {
        assertEquals(Money.toMinor(1250.0), HiddenNotice.parseAmount("1,250"))
        assertEquals(Money.toMinor(99.0), HiddenNotice.parseAmount("NT$99"))
        assertEquals(Money.toMinor(99.0), HiddenNotice.parseAmount(" 99 元 "))
    }
    @Test fun decimals() { assertEquals(Money.toMinor(12.5), HiddenNotice.parseAmount("12.5")) }
    @Test fun rejectsZeroAndText() {
        assertNull(HiddenNotice.parseAmount("0")); assertNull(HiddenNotice.parseAmount("abc")); assertNull(HiddenNotice.parseAmount(""))
        assertNull(HiddenNotice.parseAmount("1.2.3"))
    }
}
