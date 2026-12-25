package com.enwei.ledgerly.ui.components

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.enwei.ledgerly.ui.theme.LedgerlyTheme

/** 全 App 共用的開關：開啟時用主題重點色，和設定頁一致。 */
@Composable
fun LedgerSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ext = LedgerlyTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = if (ext.isDark) ext.brandForest else Color.White,
            checkedTrackColor = if (ext.isDark) ext.brandLime else ext.brandForest,
        ),
    )
}
