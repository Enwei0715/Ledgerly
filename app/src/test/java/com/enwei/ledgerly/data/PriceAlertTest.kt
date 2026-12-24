package com.enwei.ledgerly.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 只依使用者填的價格提醒，沒填的那一邊保持空白 */
class PriceAlertTest {
    @Test fun blankSideStaysBlank() {
        assertEquals(PriceAlert(target = 2200.0, stop = null), priceAlertOf(2200.0, 0.0))
        assertEquals(PriceAlert(target = null, stop = 1900.0), priceAlertOf(0.0, 1900.0))
    }

    @Test fun bothBlankMeansNoAlert() = assertNull(priceAlertOf(0.0, 0.0))
}
