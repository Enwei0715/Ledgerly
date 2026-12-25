package com.enwei.ledgerly

import com.enwei.ledgerly.ui.components.PullToClose
import com.enwei.ledgerly.ui.screens.presetAlertPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PullAndPresetTest {
    @Test fun `整頁要拉 170dp，矮介面縮短但至少 100dp`() {
        assertEquals(340f, PullToClose.thresholdPx(4000f, 2f), 0.1f)
        assertEquals(252f, PullToClose.thresholdPx(600f, 2f), 0.1f)
        assertEquals(200f, PullToClose.thresholdPx(100f, 2f), 0.1f)
    }

    @Test fun `輕甩不會關閉，過門檻放開才關閉，往上甩回去不關`() {
        assertFalse(PullToClose.shouldClose(100f, 340f, 5000f))
        assertTrue(PullToClose.shouldClose(350f, 340f, 0f))
        assertFalse(PullToClose.shouldClose(350f, 340f, -900f))
    }

    @Test fun `快速警示價取好讀的位數`() {
        assertEquals(2226.0, presetAlertPrice(2120.0, 5), 0.0)
        assertEquals(49.6, presetAlertPrice(52.2, -5), 0.0)
        assertEquals(1.05, presetAlertPrice(1.0, 5), 0.0)
    }

    @Test fun `當日損益由市值反推`() {
        assertEquals(2000.0, com.enwei.ledgerly.ui.screens.dayChangeOf(102_000.0, 2.0), 1e-6)
        assertEquals(-5_000.0, com.enwei.ledgerly.ui.screens.dayChangeOf(95_000.0, -5.0), 1e-6)
        assertEquals(0.0, com.enwei.ledgerly.ui.screens.dayChangeOf(0.0, 3.0), 0.0)
    }

    @Test fun `同一件事的重點只留一句`() {
        val pts = listOf(
            "台股受美晶片管制法案與輝達遭降評衝擊，盤中崩跌逾千點失守38000點",
            "受美晶片管制法案與輝達信評調降影響，台股重挫千點失守38000點關卡。",
            "美國11月PCE通膨數據高於預期，強化聯準會鷹派立場並加劇升息壓力。",
        )
        assertEquals(listOf(pts[0], pts[2]), com.enwei.ledgerly.ui.components.distinctPoints(pts))
    }
}
