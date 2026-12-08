package com.enwei.moneymanager.ui.components

import com.enwei.moneymanager.ui.AppText

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 新聞更新的階段（狀態列與新聞頁共用）：下載伺服器新聞 → 在手機上整理持股新聞 →（每日報告）產生報告。
 */
object NewsStages {
    val short = listOf("下載", "持股", "報告")
    val full = listOf("下載新聞", "整理持股新聞", "產生報告")

    fun of(step: String): Int = when {
        // 報告的選股引擎步驟（①～⑥）與讀取資料
        step.firstOrNull()?.let { it in "①②③④⑤⑥" } == true -> 2
        step.contains("分析資料集") || step.contains("營收") || step.contains("大盤") || step.contains("報告") -> 2
        step.contains("持股") || step.contains("手機整理") -> 1
        else -> 0
    }
}

/** 分段進度條：每個階段一格（完成、進行中、未開始），下方一行階段名稱，不會被截斷。 */
@Composable
fun StageBar(step: String, withReport: Boolean, modifier: Modifier = Modifier) {
    val n = if (withReport) 3 else 2
    val cur = NewsStages.of(step).coerceAtMost(n - 1)
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(n) { i ->
                Box(Modifier.weight(1f).height(4.dp).background(
                    when { i < cur -> on; i == cur -> on.copy(alpha = 0.55f); else -> off }, RoundedCornerShape(2.dp)))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(n) { i ->
                Text(NewsStages.short[i], fontSize = AppText.label, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                    fontWeight = if (i == cur) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (i <= cur) on else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
