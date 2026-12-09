package com.enwei.moneymanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.moneymanager.ui.AppText

/** 一頁的主數字：小標籤、大數字、下方一行次要數字（以「·」分隔）。各分頁頂端共用。 */
data class HeroPart(val label: String, val value: String, val color: Color? = null)

@Composable
fun HeroFigure(label: String, value: String, parts: List<HeroPart> = emptyList(), modifier: Modifier = Modifier, valueColor: Color? = null,
    /** 右側的小圖（例如本月每日支出），填滿主數字旁的空間 */
    trailing: (@Composable () -> Unit)? = null) {
    val gray = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.Bottom) {
    Column(Modifier.weight(1f)) {
        Text(label, fontSize = AppText.caption, color = gray)
        FitText(value, color = valueColor ?: MaterialTheme.colorScheme.onSurface, fontSize = AppText.hero,
            fontWeight = FontWeight.Medium)
        if (parts.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                parts.forEachIndexed { i, p ->
                    if (i > 0) Text("  ·  ", fontSize = AppText.secondary, color = gray)
                    Text(p.label + " ", fontSize = AppText.secondary, color = gray, maxLines = 1)
                    Text(p.value, fontSize = AppText.secondary, color = p.color ?: MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
    if (trailing != null) Box(Modifier.weight(0.9f).padding(start = 12.dp)) { trailing() }
    }
}

/** 每日長條：本期每天一根，今天用金色，其他用次要色；高度依當期最大值。 */
@Composable
fun DailyBars(values: List<Long>, today: Int?, modifier: Modifier = Modifier) {
    val gold = MaterialTheme.colorScheme.primary
    val dim = MaterialTheme.colorScheme.outlineVariant
    val max = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(72.dp)) {
        if (values.isEmpty()) return@Canvas
        val w = size.width / values.size
        val bw = (w * 0.6f).coerceAtLeast(2f)
        values.forEachIndexed { i, v ->
            val h = if (v <= 0) 2f else (v.toFloat() / max * size.height).coerceAtLeast(3f)
            drawRoundRect(if (i == today) gold else dim,
                topLeft = androidx.compose.ui.geometry.Offset(i * w + (w - bw) / 2, size.height - h),
                size = androidx.compose.ui.geometry.Size(bw, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(bw / 2, bw / 2))
        }
    }
}
