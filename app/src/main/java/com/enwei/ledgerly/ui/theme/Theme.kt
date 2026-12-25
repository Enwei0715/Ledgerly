package com.enwei.ledgerly.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class PaletteTokens(
    val heroBg: Color,
    val accent: Color,
    val sage: Color,
    val subtle: Color,
    val track: Color,
    val chartTrack: Color,
    val chartSecondary: Color,
    val chartLight: Color,
)

@Immutable
data class LedgerlyExtendedColors(
    val isDark: Boolean,
    val brandForest: Color,
    val brandLime: Color,
    val brandSage: Color,
    val destructive: Color,
    val success: Color,
    val warning: Color,
    val heroCardBg: Color,
    val heroCardOnBg: Color,
    val heroCardSubtle: Color,
    val heroTrackBg: Color,
    val stockGain: Color,
    val stockLoss: Color,
    val candleUp: Color,
    val candleDown: Color,
    val chartTrack: Color,
    val chartEmerald: Color,
    val chartLeaf: Color,
)

private val LightExtendedColors = LedgerlyExtendedColors(
    isDark = false,
    brandForest = BrandForest,
    brandLime = BrandLime,
    brandSage = BrandSage,
    destructive = BrandDestructive,
    success = LightSuccess,
    warning = LightWarning,
    heroCardBg = BrandForest,
    heroCardOnBg = LightOnPrimary,
    heroCardSubtle = LightOnPrimaryContainer,
    heroTrackBg = LightPrimaryContainer,
    // Taiwan stock market convention: gain = red, loss = green
    stockGain = Color(0xFFDC2626),
    stockLoss = LightSuccess,
    candleUp = Color(0xFFEF4444),
    candleDown = LightSuccess,
    chartTrack = ChartTrackGreen,
    chartEmerald = ChartEmeraldAccent,
    chartLeaf = ChartLeafGreen,
)

private val DarkExtendedColors = LedgerlyExtendedColors(
    isDark = true,
    brandForest = BrandForest,
    brandLime = BrandLime,
    brandSage = BrandSage,
    destructive = BrandDestructive,
    success = DarkSuccess,
    warning = DarkWarning,
    heroCardBg = BrandForest,
    heroCardOnBg = LightOnPrimary,
    heroCardSubtle = DarkOnPrimaryContainer,
    heroTrackBg = DarkPrimaryContainer,
    stockGain = Color(0xFFFF6B6B),
    stockLoss = BrandLime,
    candleUp = Color(0xFFEF4444),
    candleDown = BrandLime,
    chartTrack = ChartTrackGreen,
    chartEmerald = ChartEmeraldAccent,
    chartLeaf = ChartLeafGreen,
)

val LocalLedgerlyColors = staticCompositionLocalOf { DarkExtendedColors }

val LedgerlyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

object LedgerlyTheme {
    val colors: LedgerlyExtendedColors
        @Composable get() = LocalLedgerlyColors.current
}

fun extendedColorsForPalette(
    palette: LedgerlyThemePalette,
    darkTheme: Boolean,
): LedgerlyExtendedColors {
    val (heroBg, accent, sage, subtle, track, chartTrack, chartSecondary, chartLight) = when (palette) {
        LedgerlyThemePalette.FOREST_LIME -> PaletteTokens(
            heroBg = BrandForest,
            accent = BrandLime,
            sage = BrandSage,
            subtle = Color(0xFFD3E8D6),
            track = Color(0xFF233428),
            chartTrack = ChartTrackGreen,
            chartSecondary = ChartEmeraldAccent,
            chartLight = ChartLeafGreen,
        )
        LedgerlyThemePalette.OCEAN_CYAN -> PaletteTokens(
            heroBg = Color(0xFF0B1F2E),
            accent = Color(0xFF5CE1E6),
            sage = Color(0xFFE0F4F8),
            subtle = Color(0xFFCDEBF5),
            track = Color(0xFF18364A),
            chartTrack = Color(0xFF11394F),
            chartSecondary = Color(0xFF38B2AC),
            chartLight = Color(0xFF81E6D9),
        )
        LedgerlyThemePalette.ROYAL_INDIGO -> PaletteTokens(
            heroBg = Color(0xFF151836),
            accent = Color(0xFFA5B4FC),
            sage = Color(0xFFE6E9FA),
            subtle = Color(0xFFDBE0FF),
            track = Color(0xFF262B57),
            chartTrack = Color(0xFF242A66),
            chartSecondary = Color(0xFF818CF8),
            chartLight = Color(0xFFC7D2FE),
        )
        LedgerlyThemePalette.SUNSET_CORAL -> PaletteTokens(
            heroBg = Color(0xFF261412),
            accent = Color(0xFFFF8B6A),
            sage = Color(0xFFFBEAE5),
            subtle = Color(0xFFFADAD2),
            track = Color(0xFF422420),
            chartTrack = Color(0xFF4D241C),
            chartSecondary = Color(0xFFE87A5D),
            chartLight = Color(0xFFFFB49E),
        )
        LedgerlyThemePalette.AMBER_GOLD -> PaletteTokens(
            heroBg = Color(0xFF211B0F),
            accent = Color(0xFFF5C451),
            sage = Color(0xFFF7F1E1),
            subtle = Color(0xFFF5E6C4),
            track = Color(0xFF3A301B),
            chartTrack = Color(0xFF473917),
            chartSecondary = Color(0xFFD6A546),
            chartLight = Color(0xFFF9DD8B),
        )
        LedgerlyThemePalette.PURE_GLASS -> PaletteTokens(
            heroBg = Color(0xFF16181A),
            accent = Color(0xFFE8ECEF),
            sage = Color(0xFFEFF2F5),
            subtle = Color(0xFFD8DEE4),
            track = Color(0xFF25292E),
            chartTrack = Color(0xFF202428),
            chartSecondary = Color(0xFFA8B0B8),
            chartLight = Color(0xFFDCE1E6),
        )
    }

    val lightAccent = when (palette) {
        LedgerlyThemePalette.FOREST_LIME -> Color(0xFF2D6A4F)
        LedgerlyThemePalette.OCEAN_CYAN -> Color(0xFF1A6E7D)
        LedgerlyThemePalette.ROYAL_INDIGO -> Color(0xFF4F57B8)
        LedgerlyThemePalette.SUNSET_CORAL -> Color(0xFFC45B41)
        LedgerlyThemePalette.AMBER_GOLD -> Color(0xFF9C721D)
        LedgerlyThemePalette.PURE_GLASS -> Color(0xFF1C1F22)
    }

    return LedgerlyExtendedColors(
        isDark = darkTheme,
        brandForest = if (darkTheme) heroBg else lightAccent,
        brandLime = accent,
        brandSage = sage,
        destructive = BrandDestructive,
        success = if (darkTheme) DarkSuccess else LightSuccess,
        warning = if (darkTheme) DarkWarning else LightWarning,
        heroCardBg = if (darkTheme) heroBg else lightAccent,
        heroCardOnBg = LightOnPrimary,
        heroCardSubtle = subtle,
        heroTrackBg = track,
        stockGain = if (darkTheme) Color(0xFFFF6B6B) else Color(0xFFDC2626),
        stockLoss = if (darkTheme) Color(0xFF4ADE80) else LightSuccess,
        candleUp = if (darkTheme) Color(0xFFEF5350) else Color(0xFFDC2626),
        candleDown = if (darkTheme) Color(0xFF26A69A) else Color(0xFF16A34A),
        chartTrack = chartTrack,
        chartEmerald = chartSecondary,
        chartLeaf = chartLight,
    )
}

@Composable
fun LedgerlyTheme(
    darkTheme: Boolean = true,
    palette: LedgerlyThemePalette = LedgerlyThemePalette.FOREST_LIME,
    locale: AppLocale = AppLocale.ZH_TW_TWD,
    fontStyle: String = "system",
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(darkTheme, palette) {
        if (darkTheme) darkSchemeForPalette(palette) else lightSchemeForPalette(palette)
    }
    val extended = remember(darkTheme, palette) {
        extendedColorsForPalette(palette, darkTheme)
    }
    val typography = remember(locale, fontStyle) {
        ledgerlyTypography(locale, fontStyle)
    }

    CompositionLocalProvider(LocalLedgerlyColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = LedgerlyShapes,
            content = content,
        )
    }
}

/**
 * 占比條第二段的底色與文字色。淺色主題的 secondary 和主色幾乎一樣，兩段相鄰時分不出來，所以改用同色系的淺色。
 */
@Composable
fun secondSegmentColors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val ext = LocalLedgerlyColors.current
    if (!ext.isDark) return androidx.compose.ui.graphics.lerp(scheme.secondary, Color.White, 0.55f) to Color(0xFF14201A)
    // 琥珀金這類主題的 secondary 和主色是同一個色相，深色模式也要拉開明暗
    val a = scheme.secondary; val b = ext.brandLime
    val gap = kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue)
    return if (gap > 0.45f) a to scheme.onSecondary
    else androidx.compose.ui.graphics.lerp(a, scheme.surface, 0.58f) to scheme.onSurface
}
