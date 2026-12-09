package com.enwei.moneymanager.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.enwei.moneymanager.ui.AppText

/** Vault 設計規格：所有畫面共用同一組間距與圓角。 */
object VaultTokens {
    val page = 16.dp
    val gap = 12.dp
    val cardRadius = 18.dp
    val rowH = 56.dp
}

/** 一行摘要：多個數字並排、同樣大小（例如 收入｜支出｜結餘），用細線分隔。 */
data class Stat(val label: String, val value: String, val color: Color? = null)

@Composable
fun SummaryStrip(stats: List<Stat>, modifier: Modifier = Modifier) {
    // 三個數字共用字級：只要一個放不下，整排一起縮小，永遠一樣大
    val size = androidx.compose.runtime.remember(stats.map { it.value }) { androidx.compose.runtime.mutableStateOf(AppText.title) }
    AppCard(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            stats.forEachIndexed { i, st ->
                if (i > 0) Box(Modifier.width(1.dp).height(36.dp).background(MaterialTheme.colorScheme.outlineVariant))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(st.label, fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    FitText(st.value, fontSize = AppText.title, fontWeight = FontWeight.Medium, color = st.color ?: MaterialTheme.colorScheme.onSurface,
                        group = size, modifier = Modifier.padding(horizontal = 6.dp))
                }
            }
        }
    }
}

/** 區塊標題：卡片上方的小字（左）＋選用的右側文字或動作。 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: String? = null, onTrailing: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, fontSize = AppText.label, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, fontSize = AppText.label,
            color = if (onTrailing != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = if (onTrailing != null) Modifier.clickable(onClick = onTrailing) else Modifier)
    }
}

/** 卡片裡的一列：標題、說明、右側值或箭頭。列與列之間由 [CardRows] 畫細線。 */
@Composable
fun ListRow(
    title: String, modifier: Modifier = Modifier, sub: String? = null, value: String? = null,
    leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = VaultTokens.rowH).let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = AppText.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (value != null) Text(value, fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        trailing?.invoke()
        if (chevron) Text("›", fontSize = AppText.title, color = MaterialTheme.colorScheme.outline)
    }
}

/** 一張卡片裝多列，列間自動加細線（從文字起點開始）。 */
@Composable
fun CardRows(modifier: Modifier = Modifier, rows: List<@Composable () -> Unit>) {
    AppCard(modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            r()
        }
    }
}

/** 功能開關：開啟時在同一張卡片裡就地展開它的選項，不另開只有一個開關的頁面。 */
@Composable
fun ToggleRow(
    title: String, checked: Boolean, onChange: (Boolean) -> Unit, sub: String? = null, enabled: Boolean = true,
    options: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        ListRow(title, sub = sub, onClick = { if (enabled) onChange(!checked) },
            trailing = { Switch(checked, onChange, enabled = enabled) })
        if (options != null) AnimatedVisibility(checked) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp)) { options() }
        }
    }
}
