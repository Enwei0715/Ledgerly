package com.enwei.ledgerly.ui.components

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.compose.ui.graphics.toArgb

/**
 * 圓餅圖配色：16 種色相彼此拉開、在深淺背景上都看得清楚的顏色。
 * 主題色只有在「有顏色」（不是白、灰、黑）時才放第一個，避免純淨透明主題下前兩塊都是白灰、和背景混在一起。
 * 超過 16 個分類時以黃金角色相遞增產生不重複顏色。
 */
private val CHART_BASE = listOf(
    Color(0xFF5B9BE6), // 藍
    Color(0xFFE8A13A), // 琥珀
    Color(0xFFE0675E), // 珊瑚
    Color(0xFF4FB89A), // 青綠
    Color(0xFF9C7CE0), // 紫
    Color(0xFFE57FB0), // 玫瑰粉
    Color(0xFF8FB84A), // 橄欖綠
    Color(0xFF4FC3D9), // 天青
    Color(0xFF7B8AE6), // 靛藍
    Color(0xFFE07D4F), // 陶土橘
    Color(0xFF4BB879), // 翡翠綠
    Color(0xFFC46EDB), // 紫羅蘭
    Color(0xFFD6B94A), // 赭黃
    Color(0xFF6B99B8), // 鋼藍
    Color(0xFFCF5F88), // 莓紅
    Color(0xFF64AD7C), // 苔綠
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

/** 依索引取得不重複的分類色；超過基礎色盤後以黃金角（137.508°）擴展色相並微調明度。 */
fun ledgerlyChartColorAt(palette: List<Color>, index: Int): Color {
    if (palette.isEmpty()) return CHART_BASE[index % CHART_BASE.size]
    if (index < palette.size) return palette[index]
    val seedHsl = FloatArray(3)
    ColorUtils.colorToHSL(palette[0].toArgb(), seedHsl)
    val hue = (seedHsl[0] + index * 137.508f) % 360f
    val sat = if (index % 2 == 0) 0.58f else 0.46f
    val light = when (index % 3) {
        0 -> 0.56f
        1 -> 0.66f
        else -> 0.48f
    }
    return Color(ColorUtils.HSLToColor(floatArrayOf(hue, sat, light)))
}
