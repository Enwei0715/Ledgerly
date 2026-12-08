package com.enwei.moneymanager.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class NewsStagesTest {
    @Test fun refreshStepsMapToDownloadThenHoldings() {
        assertEquals(listOf("下載新聞", "整理持股新聞", "產生報告"), NewsStages.full)
        assertEquals(0, NewsStages.of("下載新聞…"))
        assertEquals(1, NewsStages.of("整理持股新聞…"))
        assertEquals(1, NewsStages.of("無法連線至新聞伺服器，已改用手機整理"))
        assertEquals(2, NewsStages.of("③ 計算候選股…"))
        assertEquals(2, NewsStages.of("讀取大盤與持股走勢…"))
    }
}
