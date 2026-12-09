package com.enwei.moneymanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.AppearancePrefs
import com.enwei.moneymanager.ui.ExpenseColor
import com.enwei.moneymanager.ui.IncomeColor
import com.enwei.moneymanager.ui.components.BackTopBar
import com.enwei.moneymanager.ui.components.Text

/**
 * 外觀：上方固定一塊預覽（改了立刻看到），下面分「色彩、文字、版面」三頁；
 * 每一頁的預覽只示範這一頁會改到的東西。
 */
@Composable
fun AppearanceScreen(nav: NavController) {
    val s by repo.settings.flow.collectAsStateWithLifecycle()
    Scaffold(topBar = { BackTopBar("外觀", { nav.popBackStack() }) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Group("明暗") { Segments(listOf("跟隨系統", "淺色", "深色"), s.themeMode) { v -> repo.settings.update { it.copy(themeMode = v) } } }
            Group("收支顏色") {
                Segments(listOf("金色與白色", "收入藍", "收入紅"), s.colorMode.coerceIn(0, 2)) { v -> repo.settings.update { it.copy(colorMode = v, colorSetB = v == 2) } }
            }
            Group("字體大小") {
                val opts = listOf(0.9f to "小", 1.0f to "標準", 1.1f to "大", 1.2f to "特大")
                Segments(opts.map { it.second }, opts.indexOfFirst { kotlin.math.abs(it.first - s.textScale) < 0.01f }.let { if (it < 0) 1 else it }) { i ->
                    repo.settings.update { it.copy(textScale = opts[i].first) }
                }
            }
            Group("介面大小") {
                val opts = listOf(0.85f to "較小", 0.92f to "小", 1f to "標準", 1.1f to "大")
                Segments(opts.map { it.second }, opts.indexOfFirst { kotlin.math.abs(it.first - s.uiScale) < 0.01f }.let { if (it < 0) 2 else it }) { i ->
                    repo.settings.update { it.copy(uiScale = opts[i].first) }
                }
            }
            Group("列表圖示") { Segments(listOf("顯示", "不顯示"), if (s.rowStyle == 0) 0 else 1) { v -> repo.settings.update { it.copy(rowStyle = v) } } }
            SwitchRow("顯示說明", "交易列在店名下方顯示說明", s.showDescription) { v -> repo.settings.update { it.copy(showDescription = v) } }
            com.enwei.moneymanager.ui.components.LineDivider()
            TextButton(onClick = {
                repo.settings.update { it.copy(themeMode = 0, textScale = 1f, uiScale = 1f, colorSetB = false, colorMode = 0, rowStyle = 0) }
            }) { Text("全部恢復預設") }
        }
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = AppText.body)
            Text(sub, fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(on, onChange)
    }
}

/** 一組設定：小標題＋內容。 */
@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, fontSize = AppText.caption, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp), modifier = Modifier.padding(bottom = 8.dp))
        content()
    }
}

/** 分段選擇（細線框、選中填色）。 */
@Composable
private fun Segments(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val shape = MaterialTheme.shapes.small
    Row(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)) {
        options.forEachIndexed { i, l ->
            val on = i == selected
            Box(
                Modifier.weight(1f).background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent, shape).clickable { onPick(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(l, fontSize = AppText.secondary, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, maxLines = 1) }
        }
    }
}

/** 色彩預覽：主色按鈕、標籤、收入／支出顏色、表面與底色。 */
