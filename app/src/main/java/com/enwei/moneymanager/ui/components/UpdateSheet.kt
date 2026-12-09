package com.enwei.moneymanager.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enwei.moneymanager.ui.AppText

/**
 * 更新畫面的共用版面：「有新版本」（更新前）與「更新內容」（更新後）長得一樣，
 * 上方標題與版本、右上角略過、中間一張張卡片、下方主要按鈕。
 */
@Composable
fun UpdateSheet(
    title: String, subtitle: String, onClose: () -> Unit, closeLabel: String = "略過",
    cards: @Composable ColumnScope.() -> Unit, bottom: @Composable ColumnScope.() -> Unit,
) {
    androidx.activity.compose.BackHandler { onClose() }
    Surface(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f).padding(top = 12.dp)) {
                    Text(title, fontSize = AppText.display, fontWeight = FontWeight.SemiBold)
                    Text(subtitle, fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = onClose) { Text(closeLabel) }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), content = cards)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), content = bottom)
        }
    }
}

/** 同一時間只出現一個全畫面提示（新手導覽、聚光燈、更新內容、有新版本），其餘等前一個關掉再出現。 */
object Popups {
    /** 「有新版本」畫面正在顯示 */
    var update by androidx.compose.runtime.mutableStateOf(false)
    fun quiet(): Boolean = !Onboarding.show.value && Coach.step < 0 && WhatsNew.open.value == null && !update
}
