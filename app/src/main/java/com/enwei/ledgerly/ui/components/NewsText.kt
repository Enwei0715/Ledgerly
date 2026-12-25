package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.theme.LedgerlyStrings
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import java.time.Instant
import java.time.ZoneId

/** 新聞多久以前發布：一天內用「3 小時前」，更早的用日期 */
fun newsTimeText(epochSec: Long, strings: LedgerlyStrings, nowSec: Long = System.currentTimeMillis() / 1000): String {
    if (epochSec <= 0L) return ""
    val min = ((nowSec - epochSec) / 60).coerceAtLeast(0)
    return when {
        min < 60 -> { val m = min.coerceAtLeast(1); strings.tr("$m 分鐘前", "${m}m ago", "$m 分前") }
        min < 24 * 60 -> { val h = min / 60; strings.tr("$h 小時前", "${h}h ago", "$h 時間前") }
        else -> shortDate(Instant.ofEpochSecond(epochSec).atZone(ZoneId.systemDefault()).toLocalDate().toString(), strings)
    }
}

/** 來源＋發布時間 */
@Composable
fun NewsSourceLine(source: String, epochSec: Long, sourceColor: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(source, style = MaterialTheme.typography.labelSmall, color = sourceColor, maxLines = 1)
        val time = newsTimeText(epochSec, LedgerlyStringsCurrent)
        if (time.isNotEmpty()) Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** 報告重點常有兩句在講同一件事：內容重疊超過一半的只留第一句 */
fun distinctPoints(points: List<String>): List<String> {
    fun grams(s: String): Set<String> = s.filter { it.isLetterOrDigit() }.lowercase().windowed(2).toSet()
    val kept = ArrayList<Pair<String, Set<String>>>()
    points.forEach { p ->
        val g = grams(p)
        if (g.isEmpty()) return@forEach
        val repeated = kept.any { (_, k) -> g.intersect(k).size >= minOf(g.size, k.size) * 0.5 }
        if (!repeated) kept += p to g
    }
    return kept.map { it.first }
}
