package com.enwei.ledgerly.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeNumberTest {
    /** 同一個成交量，不同語言的縮寫要代表同樣的數字 */
    @Test fun sameAmountInEveryLanguage() {
        assertEquals("1.4萬", volumeNumber(14_000f, 1))
        assertEquals("14.0K", volumeNumber(14_000f, 2))
        assertEquals("1.2億", volumeNumber(120_000_000f, 1))
        assertEquals("120.0M", volumeNumber(120_000_000f, 2))
        assertEquals("9,500", volumeNumber(9_500f, 2))
    }
}
