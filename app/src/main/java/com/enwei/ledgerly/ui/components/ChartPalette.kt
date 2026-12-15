package com.enwei.ledgerly.ui.components

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.toArgb

/**
 * 圓餅圖配色：8 種色相分得開、在深淺背景上都看得清楚的顏色。
 * 主題色只有在「有顏色」（不是白、灰、黑）時才放第一個，避免純淨透明主題下前兩塊都是白灰、和背景混在一起。
 */
private val CHART_BASE = listOf(
    Color(0xFF5B9BE6), // 藍
    Color(0xFFE8A13A), // 琥珀
    Color(0xFFE0675E), // 珊瑚
    Color(0xFF4FB89A), // 青綠
    Color(0xFF9C7CE0), // 紫
    Color(0xFFE57FB0), // 粉
    Color(0xFF8FB84A), // 橄欖
    Color(0xFF6CC4D9), // 水藍
)

fun ledgerlyChartPalette(accent: Color): List<Color> {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(accent.toArgb(), hsl)
    val chromatic = hsl[1] > 0.35f && hsl[2] in 0.25f..0.80f
    if (!chromatic) return CHART_BASE
    // 主題色放第一，並拿掉色相最接近它的那一個，避免兩塊看起來一樣
    val closest = CHART_BASE.minBy { c ->
        val h = FloatArray(3); ColorUtils.colorToHSL(c.toArgb(), h)
        val d = kotlin.math.abs(h[0] - hsl[0]); minOf(d, 360f - d)
    }
    return listOf(accent) + (CHART_BASE - closest)
}
