package com.enwei.moneymanager.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enwei.moneymanager.MoneyApp
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.components.LineDivider

/**
 * 每日報告與推薦檢討的時間表：報告時間、星期、休市日；收盤後自動檢討推薦與檢討時間。
 * 設定一改，背景排程依新的時間重排（MoneyApp 監看設定）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScheduleDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val s by MoneyApp.repo.settings.flow.collectAsStateWithLifecycle()
    fun hm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    fun pickTime(cur: Int, set: (Int) -> Unit) {
        android.app.TimePickerDialog(ctx, { _, h, mi -> set(h * 60 + mi) }, cur / 60, cur % 60, true).show()
    }
    @Composable fun line(label: String, value: String, onClick: () -> Unit) =
        Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = AppText.body, modifier = Modifier.weight(1f))
            Text(value, fontSize = AppText.body, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
        }
    @Composable fun toggle(label: String, on: Boolean, set: (Boolean) -> Unit) =
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = AppText.body, modifier = Modifier.weight(1f))
            Switch(on, set)
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("每日報告") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                line("產生時間", hm(s.reportTimeMin)) { pickTime(s.reportTimeMin) { v -> MoneyApp.repo.settings.update { it.copy(reportTimeMin = v) } } }
                Text("星期", fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEachIndexed { i, n ->
                        val on = s.reportDays and (1 shl i) != 0
                        FilterChip(on, { MoneyApp.repo.settings.update { it.copy(reportDays = it.reportDays xor (1 shl i)) } }, label = { Text(n, fontSize = AppText.caption) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { MoneyApp.repo.settings.update { it.copy(reportDays = 0b0011111) } }) { Text("週一至週五", fontSize = AppText.caption) }
                    TextButton(onClick = { MoneyApp.repo.settings.update { it.copy(reportDays = 0b1111111) } }) { Text("每天", fontSize = AppText.caption) }
                }
                toggle("台股休市日不產生", s.reportSkipHolidays) { v -> MoneyApp.repo.settings.update { it.copy(reportSkipHolidays = v) } }
                LineDivider()
                toggle("每日自動檢討推薦", s.pickAutoReview) { v -> MoneyApp.repo.settings.update { it.copy(pickAutoReview = v) } }
                if (s.pickAutoReview) line("檢討時間", hm(s.pickReviewTimeMin)) {
                    pickTime(s.pickReviewTimeMin) { v -> MoneyApp.repo.settings.update { it.copy(pickReviewTimeMin = v) } }
                }
                Text(
                    "報告前 30 分鐘先整理新聞，其他時間只整理新聞。" + (if (s.pickAutoReview) "檢討結果套用至下一次報告的選股。" else ""),
                    fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
    )
}
