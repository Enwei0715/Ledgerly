package com.enwei.moneymanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.enwei.moneymanager.ui.AppearancePrefs

/**
 * 全 App 唯一的區塊容器（Vault）：圓角 18dp、表面色、1dp 細框。
 * 外層留白由頁面決定；有指定特別底色（提醒用的紅、藍底）時保留。
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val bg = colors.containerColor.takeIf { it != CardDefaults.cardColors().containerColor } ?: MaterialTheme.colorScheme.surface
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(VaultTokens.cardRadius)
    Column(modifier.clip(shape).background(bg, shape).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape), content = content)
}

/** 給沒有 Composable 環境的地方用：目前是否為卡片樣式。 */
val isCardStyle: Boolean get() = true

@Suppress("unused")
private val unusedColor = Color.Unspecified
