package com.enwei.ledgerly.core

import com.enwei.ledgerly.core.DupRule.Incoming
import com.enwei.ledgerly.core.DupRule.Seen
import com.enwei.ledgerly.core.DupRule.Verdict
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 使用者回報的實際情境：銀行廣告推播、LINE Pay 綁國泰卡兩則通知 */
class UserReportedCasesTest {
    @Test fun bankAdsAreIgnored() {
        assertTrue(NotificationParser.isPromo("王道新戶綁悠遊付消費扣款3筆送500元 指定行動支付最高12.8%現金回饋"))
        assertTrue(NotificationParser.isPromo("可愛貼圖等你免費收藏‼8款超人氣貼圖限時下載"))
    }

    @Test fun linePayBoundToCathayCardCountsOnce() {
        val d = LocalDate.of(2026, 12, 14)
        val cathay = Seen(1, setOf("com.cathaybk.mymobibank.android"), false, 32000, d, LocalDateTime.of(d, LocalTime.of(19, 2)), "8812")
        val linePay = Incoming("jp.naver.line.android", false, 32000, d, LocalDateTime.of(d, LocalTime.of(19, 3)), null)
        assertEquals(Verdict.Same(1), DupRule.match(linePay, listOf(cathay)))
    }
}
