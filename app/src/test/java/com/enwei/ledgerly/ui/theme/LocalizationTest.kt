package com.enwei.ledgerly.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalizationTest {

    @Test
    fun languageCodesSelectExpectedLocalesAndSymbols() {
        val zh = stringsForLanguageCode(1)
        assertEquals(AppLocale.ZH_TW_TWD, zh.locale)
        assertEquals("NT$", zh.currencySymbol)

        val en = stringsForLanguageCode(2)
        assertEquals(AppLocale.EN_TWD, en.locale)
        assertEquals("NT$", en.currencySymbol)

        val ja = stringsForLanguageCode(3)
        assertEquals(AppLocale.JA_JPY, ja.locale)
        assertEquals("¥", ja.currencySymbol)
    }

    @Test
    fun moneyAndCompactFormatRespectMaskAndSign() {
        val zh = stringsForLanguageCode(1)
        assertEquals("NT$ ••••••", zh.money(12500.0, masked = true))
        assertEquals("+NT$ 12,500", zh.money(12500.0, signed = true))
        assertEquals("-$3,200", zh.compact(-3200.0))
        assertEquals("NT$ ••••••", zh.compact(3200.0, masked = true))
    }
}
