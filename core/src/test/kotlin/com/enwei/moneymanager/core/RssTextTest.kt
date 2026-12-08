package com.enwei.moneymanager.core

import com.enwei.moneymanager.core.feed.RssText
import org.junit.Assert.assertEquals
import org.junit.Test

class RssTextTest {
    @Test fun googleDescriptionThatRepeatsTitleIsDropped() {
        // App 的 Html.fromHtml 會把 &nbsp; 轉成不換行空白
        assertEquals("", RssText.realSummary("Fed holds rates  AP News", "Fed holds rates - AP News", "Fed holds rates", "AP News"))
        assertEquals("", RssText.realSummary("台積電法說會釋利多 經濟日報", "台積電法說會釋利多 - 經濟日報", "台積電法說會釋利多", "經濟日報"))
        assertEquals("", RssText.realSummary("Fed holds rates &nbsp;&nbsp; AP News", "Fed holds rates - AP News", "Fed holds rates", "AP News"))
        assertEquals("", RssText.realSummary("Fed holds rates", "Fed holds rates - AP News", "Fed holds rates", "AP News"))
    }

    @Test fun realSummaryIsKept() {
        val s = "Fed holds rates as inflation cools, officials say more data needed"
        assertEquals(s, RssText.realSummary(s, "Fed holds rates - AP News", "Fed holds rates", "AP News"))
        assertEquals("央行宣布升息半碼", RssText.realSummary("央行宣布升息半碼", "利率決策 - 中央社", "利率決策", "中央社"))
    }
}
