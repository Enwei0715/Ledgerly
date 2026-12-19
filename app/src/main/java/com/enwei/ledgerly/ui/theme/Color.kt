package com.enwei.ledgerly.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Brand Core Tokens (from Stitch projects/9664469842367591177)
val BrandForest = Color(0xFF112217)
val BrandLime = Color(0xFFD9F36E)
val BrandSage = Color(0xFFE5F1E5)
val BrandDestructive = Color(0xFFDC2626)

// Light Palette
val LightSuccess = Color(0xFF15803D)
val LightWarning = Color(0xFFB45309)
val LightPrimary = Color(0xFF2D6A4F)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF2E6A4E)
val LightOnPrimaryContainer = Color(0xFFD3E8D6)
val LightSecondary = Color(0xFF2C694E)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFAEEECB)
val LightOnSecondaryContainer = Color(0xFF0E5138)
val LightTertiary = Color(0xFF496800)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFD9F36E)
val LightOnTertiaryContainer = Color(0xFF131F00)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFEEF2EC)
val LightOnBackground = Color(0xFF1A241D)
val LightSurface = Color(0xFFEEF2EC)
val LightSurfaceDim = Color(0xFFD1DDD2)
val LightSurfaceBright = Color(0xFFF9FAF7)
val LightSurfaceContainerLowest = Color(0xFFF8F9F6)
val LightSurfaceContainerLow = Color(0xFFE7EFE4)
val LightSurfaceContainer = Color(0xFFE0E9DD)
val LightSurfaceContainerHigh = Color(0xFFD7E2D4)
val LightSurfaceContainerHighest = Color(0xFFCEDAD0)
val LightOnSurface = Color(0xFF1A241D)
val LightSurfaceVariant = Color(0xFFDFE4DD)
val LightOnSurfaceVariant = Color(0xFF474E48)
val LightOutline = Color(0xFF737873)
val LightOutlineVariant = Color(0xFFC3C8C1)
val LightInverseSurface = Color(0xFF233428)
val LightInverseOnSurface = Color(0xFFE8F4E8)
val LightInversePrimary = Color(0xFFB7CCBB)

// Dark Palette
val DarkSuccess = Color(0xFF5FD08A) // 提亮：原本 #2F8F53 在深色卡片上對比不到 3:1，綠字幾乎融進背景
val DarkWarning = Color(0xFFBD6725)
val DarkPrimary = Color(0xFFB7CCBB)
val DarkOnPrimary = Color(0xFF112217)
val DarkPrimaryContainer = Color(0xFF233428)
val DarkOnPrimaryContainer = Color(0xFFD3E8D6)
val DarkSecondary = Color(0xFF95D4B3)
val DarkOnSecondary = Color(0xFF003824)
val DarkSecondaryContainer = Color(0xFF12533A)
val DarkOnSecondaryContainer = Color(0xFFBEFFDC)
val DarkTertiary = Color(0xFFADD461)
val DarkOnTertiary = Color(0xFF243600)
val DarkTertiaryContainer = Color(0xFFD9F36E)
val DarkOnTertiaryContainer = Color(0xFF131F00)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF0C160F)
val DarkOnBackground = Color(0xFFDAE6DA)
val DarkSurface = Color(0xFF0C160F)
val DarkSurfaceDim = Color(0xFF0C160F)
val DarkSurfaceBright = Color(0xFF313C34)
val DarkSurfaceContainerLowest = Color(0xFF07100A)
val DarkSurfaceContainerLow = Color(0xFF141E17)
val DarkSurfaceContainer = Color(0xFF18221B)
val DarkSurfaceContainerHigh = Color(0xFF222C25)
val DarkSurfaceContainerHighest = Color(0xFF2D372F)
val DarkOnSurface = Color(0xFFDAE6DA)
val DarkSurfaceVariant = Color(0xFF434843)
val DarkOnSurfaceVariant = Color(0xFFC3C8C1)
val DarkOutline = Color(0xFF8D928C)
val DarkOutlineVariant = Color(0xFF434843)
val DarkInverseSurface = Color(0xFFDAE6DA)
val DarkInverseOnSurface = Color(0xFF141E17)
val DarkInversePrimary = Color(0xFF506355)

// Chart & Map Accent Tokens
val ChartTrackGreen = Color(0xFF1B4332)
val ChartEmeraldAccent = Color(0xFF5FA882)
val ChartLeafGreen = Color(0xFFA3D977)
val CandleRed = Color(0xFFEF4444)

val LedgerlyLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary,
)

val LedgerlyDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
)

enum class LedgerlyThemePalette(
    val key: String,
    val previewPrimary: Color,
    val previewAccent: Color,
    val previewSecondary: Color,
) {
    PURE_GLASS("pure_glass", Color(0xFF141618), Color(0xFFE8ECEF), Color(0xFF9AA3AB)),
    FOREST_LIME("forest_lime", Color(0xFF112217), Color(0xFFD9F36E), Color(0xFF5FA882)),
    OCEAN_CYAN("ocean_cyan", Color(0xFF0B1F2E), Color(0xFF5CE1E6), Color(0xFF38B2AC)),
    ROYAL_INDIGO("royal_indigo", Color(0xFF151836), Color(0xFFA5B4FC), Color(0xFF818CF8)),
    SUNSET_CORAL("sunset_coral", Color(0xFF261412), Color(0xFFFF8B6A), Color(0xFFE87A5D)),
    AMBER_GOLD("amber_gold", Color(0xFF211B0F), Color(0xFFF5C451), Color(0xFFD6A546));

    companion object {
        fun fromKey(key: String?): LedgerlyThemePalette =
            entries.firstOrNull { it.key == key } ?: FOREST_LIME
    }
}

fun lightSchemeForPalette(palette: LedgerlyThemePalette): ColorScheme = when (palette) {
    LedgerlyThemePalette.FOREST_LIME -> LedgerlyLightColorScheme
    LedgerlyThemePalette.OCEAN_CYAN -> LedgerlyLightColorScheme.copy(
        primary = Color(0xFF1A6E7D),
        primaryContainer = Color(0xFF1E5668),
        onPrimaryContainer = Color(0xFFCDEBF5),
        secondary = Color(0xFF0F6B78),
        secondaryContainer = Color(0xFFB7F0F5),
        onSecondaryContainer = Color(0xFF06444D),
        tertiary = Color(0xFF00677D),
        tertiaryContainer = Color(0xFF5CE1E6),
        onTertiaryContainer = Color(0xFF042026),
        background = Color(0xFFEDF2F6),
        onBackground = Color(0xFF142129),
        surface = Color(0xFFEDF2F6),
        onSurface = Color(0xFF142129),
        surfaceVariant = Color(0xFFD8E4EA),
        onSurfaceVariant = Color(0xFF42525C),
        surfaceContainerLowest = Color(0xFFF7FAFC),
        surfaceContainerLow = Color(0xFFE4EEF3),
        surfaceContainer = Color(0xFFDCE8F0),
        surfaceContainerHigh = Color(0xFFD2E0EA),
        surfaceContainerHighest = Color(0xFFC8D8E4),
        outline = Color(0xFF6E7E88),
        outlineVariant = Color(0xFFBCCBD3),
        inverseSurface = Color(0xFF1B3A4B),
        inversePrimary = Color(0xFFA9D6E5),
    )
    LedgerlyThemePalette.ROYAL_INDIGO -> LedgerlyLightColorScheme.copy(
        primary = Color(0xFF4F57B8),
        primaryContainer = Color(0xFF39408A),
        onPrimaryContainer = Color(0xFFDBE0FF),
        secondary = Color(0xFF4750A8),
        secondaryContainer = Color(0xFFDCE1FF),
        onSecondaryContainer = Color(0xFF1E2569),
        tertiary = Color(0xFF5A4FCF),
        tertiaryContainer = Color(0xFFA5B4FC),
        onTertiaryContainer = Color(0xFF141638),
        background = Color(0xFFEFEEF6),
        onBackground = Color(0xFF191B30),
        surface = Color(0xFFEFEEF6),
        onSurface = Color(0xFF191B30),
        surfaceVariant = Color(0xFFDDDFED),
        onSurfaceVariant = Color(0xFF474A60),
        surfaceContainerLowest = Color(0xFFF8F8FC),
        surfaceContainerLow = Color(0xFFE7E9F5),
        surfaceContainer = Color(0xFFDFE2F2),
        surfaceContainerHigh = Color(0xFFD6DAEC),
        surfaceContainerHighest = Color(0xFFCCD1E7),
        outline = Color(0xFF72768E),
        outlineVariant = Color(0xFFC2C6DB),
        inverseSurface = Color(0xFF282E5E),
        inversePrimary = Color(0xFFC1C9F7),
    )
    LedgerlyThemePalette.SUNSET_CORAL -> LedgerlyLightColorScheme.copy(
        primary = Color(0xFFC45B41),
        primaryContainer = Color(0xFF91402D),
        onPrimaryContainer = Color(0xFFFADAD2),
        secondary = Color(0xFFB54B34),
        secondaryContainer = Color(0xFFFFDBD2),
        onSecondaryContainer = Color(0xFF5E1E11),
        tertiary = Color(0xFFC44D2B),
        tertiaryContainer = Color(0xFFFF8B6A),
        onTertiaryContainer = Color(0xFF2B0E07),
        background = Color(0xFFF5EEEB),
        onBackground = Color(0xFF2B1C19),
        surface = Color(0xFFF5EEEB),
        onSurface = Color(0xFF2B1C19),
        surfaceVariant = Color(0xFFE9DCD7),
        onSurfaceVariant = Color(0xFF5D4B46),
        surfaceContainerLowest = Color(0xFFFAF6F4),
        surfaceContainerLow = Color(0xFFF1E7E3),
        surfaceContainer = Color(0xFFEADED9),
        surfaceContainerHigh = Color(0xFFE2D3CD),
        surfaceContainerHighest = Color(0xFFD9C9C2),
        outline = Color(0xFF8B7670),
        outlineVariant = Color(0xFFD1C2BC),
        inverseSurface = Color(0xFF5C2B22),
        inversePrimary = Color(0xFFF2C2B6),
    )
    LedgerlyThemePalette.AMBER_GOLD -> LedgerlyLightColorScheme.copy(
        primary = Color(0xFF9C721D),
        primaryContainer = Color(0xFF6B4F14),
        onPrimaryContainer = Color(0xFFF5E6C4),
        secondary = Color(0xFF8C6715),
        secondaryContainer = Color(0xFFFBE7B0),
        onSecondaryContainer = Color(0xFF4A3405),
        tertiary = Color(0xFF946B00),
        tertiaryContainer = Color(0xFFF5C451),
        onTertiaryContainer = Color(0xFF261B02),
        background = Color(0xFFF4F1EA),
        onBackground = Color(0xFF262116),
        surface = Color(0xFFF4F1EA),
        onSurface = Color(0xFF262116),
        surfaceVariant = Color(0xFFE7E0D1),
        onSurfaceVariant = Color(0xFF574F3E),
        surfaceContainerLowest = Color(0xFFFAF8F4),
        surfaceContainerLow = Color(0xFFEEE9DE),
        surfaceContainer = Color(0xFFE6E0D3),
        surfaceContainerHigh = Color(0xFFDFD7C7),
        surfaceContainerHighest = Color(0xFFD7CEBB),
        outline = Color(0xFF857B66),
        outlineVariant = Color(0xFFCCC5B5),
        inverseSurface = Color(0xFF4A3D21),
        inversePrimary = Color(0xFFE6D2A3),
    )
    LedgerlyThemePalette.PURE_GLASS -> LedgerlyLightColorScheme.copy(
        primary = Color(0xFF1C1F22),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDDE2E8),
        onPrimaryContainer = Color(0xFF141618),
        secondary = Color(0xFF474E56),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE2E6EC),
        onSecondaryContainer = Color(0xFF1C1F22),
        tertiary = Color(0xFF2E3338),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE4E8EE),
        onTertiaryContainer = Color(0xFF141618),
        background = Color(0xFFE6EBF1),
        onBackground = Color(0xFF15181C),
        surface = Color(0xFFE6EBF1),
        onSurface = Color(0xFF15181C),
        surfaceVariant = Color(0xFFDFE5EC),
        onSurfaceVariant = Color(0xFF555D66),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F7FA),
        surfaceContainer = Color(0xFFE7ECF2),
        surfaceContainerHigh = Color(0xFFDCE2E9),
        surfaceContainerHighest = Color(0xFFD0D7DF),
        outline = Color(0xFF8A939E),
        outlineVariant = Color(0xFFC8D0D9),
        inverseSurface = Color(0xFF1C1F22),
        inverseOnSurface = Color(0xFFF3F5F7),
    )
}

fun darkSchemeForPalette(palette: LedgerlyThemePalette): ColorScheme = when (palette) {
    LedgerlyThemePalette.FOREST_LIME -> LedgerlyDarkColorScheme
    LedgerlyThemePalette.OCEAN_CYAN -> LedgerlyDarkColorScheme.copy(
        primary = Color(0xFFA9D6E5),
        onPrimary = Color(0xFF071B26),
        primaryContainer = Color(0xFF153245),
        onPrimaryContainer = Color(0xFFCDEBF5),
        secondary = Color(0xFF7ADBE0),
        onSecondary = Color(0xFF042D33),
        secondaryContainer = Color(0xFF0F4C57),
        onSecondaryContainer = Color(0xFFB7F6FA),
        tertiary = Color(0xFF5CE1E6),
        onTertiary = Color(0xFF042126),
        tertiaryContainer = Color(0xFF5CE1E6),
        onTertiaryContainer = Color(0xFF042126),
        background = Color(0xFF08121A),
        onBackground = Color(0xFFD8E7F0),
        surface = Color(0xFF08121A),
        onSurface = Color(0xFFD8E7F0),
        surfaceVariant = Color(0xFF283A47),
        onSurfaceVariant = Color(0xFFB3C5D1),
        surfaceContainerLowest = Color(0xFF050C12),
        surfaceContainerLow = Color(0xFF0F1B24),
        surfaceContainer = Color(0xFF14222D),
        surfaceContainerHigh = Color(0xFF1D2D3A),
        surfaceContainerHighest = Color(0xFF273947),
        outline = Color(0xFF6B808E),
        outlineVariant = Color(0xFF334756),
        inverseSurface = Color(0xFFD8E7F0),
        inverseOnSurface = Color(0xFF0B1822),
        inversePrimary = Color(0xFF1A6E7D),
    )
    LedgerlyThemePalette.ROYAL_INDIGO -> LedgerlyDarkColorScheme.copy(
        primary = Color(0xFFC1C9F7),
        onPrimary = Color(0xFF11142E),
        primaryContainer = Color(0xFF252A54),
        onPrimaryContainer = Color(0xFFE0E4FF),
        secondary = Color(0xFFA5B4FC),
        onSecondary = Color(0xFF161C4D),
        secondaryContainer = Color(0xFF2E3573),
        onSecondaryContainer = Color(0xFFE3E7FF),
        tertiary = Color(0xFFA5B4FC),
        onTertiary = Color(0xFF141638),
        tertiaryContainer = Color(0xFFA5B4FC),
        onTertiaryContainer = Color(0xFF141638),
        background = Color(0xFF0C0E1E),
        onBackground = Color(0xFFDCE0F5),
        surface = Color(0xFF0C0E1E),
        onSurface = Color(0xFFDCE0F5),
        surfaceVariant = Color(0xFF2D3252),
        onSurfaceVariant = Color(0xFFB9BED9),
        surfaceContainerLowest = Color(0xFF070814),
        surfaceContainerLow = Color(0xFF13162B),
        surfaceContainer = Color(0xFF181C34),
        surfaceContainerHigh = Color(0xFF222745),
        surfaceContainerHighest = Color(0xFF2C3254),
        outline = Color(0xFF72789A),
        outlineVariant = Color(0xFF3A4063),
        inverseSurface = Color(0xFFDCE0F5),
        inverseOnSurface = Color(0xFF12152A),
        inversePrimary = Color(0xFF4F57B8),
    )
    LedgerlyThemePalette.SUNSET_CORAL -> LedgerlyDarkColorScheme.copy(
        primary = Color(0xFFF2C2B6),
        onPrimary = Color(0xFF26120F),
        primaryContainer = Color(0xFF42231E),
        onPrimaryContainer = Color(0xFFFCE0D9),
        secondary = Color(0xFFFFA58C),
        onSecondary = Color(0xFF3B130B),
        secondaryContainer = Color(0xFF5E2418),
        onSecondaryContainer = Color(0xFFFFE1D9),
        tertiary = Color(0xFFFF8B6A),
        onTertiary = Color(0xFF2B0E07),
        tertiaryContainer = Color(0xFFFF8B6A),
        onTertiaryContainer = Color(0xFF2B0E07),
        background = Color(0xFF160E0D),
        onBackground = Color(0xFFF0DFDB),
        surface = Color(0xFF160E0D),
        onSurface = Color(0xFFF0DFDB),
        surfaceVariant = Color(0xFF422E2A),
        onSurfaceVariant = Color(0xFFD4BEB8),
        surfaceContainerLowest = Color(0xFF0F0908),
        surfaceContainerLow = Color(0xFF1F1412),
        surfaceContainer = Color(0xFF261917),
        surfaceContainerHigh = Color(0xFF33221F),
        surfaceContainerHighest = Color(0xFF402C28),
        outline = Color(0xFF937872),
        outlineVariant = Color(0xFF523C38),
        inverseSurface = Color(0xFFF0DFDB),
        inverseOnSurface = Color(0xFF221513),
        inversePrimary = Color(0xFFC45B41),
    )
    LedgerlyThemePalette.AMBER_GOLD -> LedgerlyDarkColorScheme.copy(
        primary = Color(0xFFE6D2A3),
        onPrimary = Color(0xFF211A0B),
        primaryContainer = Color(0xFF3A301A),
        onPrimaryContainer = Color(0xFFF7EBD0),
        secondary = Color(0xFFF5CE6B),
        onSecondary = Color(0xFF332504),
        secondaryContainer = Color(0xFF544110),
        onSecondaryContainer = Color(0xFFFDF0C8),
        tertiary = Color(0xFFF5C451),
        onTertiary = Color(0xFF261B02),
        tertiaryContainer = Color(0xFFF5C451),
        onTertiaryContainer = Color(0xFF261B02),
        background = Color(0xFF13100A),
        onBackground = Color(0xFFEDE6D5),
        surface = Color(0xFF13100A),
        onSurface = Color(0xFFEDE6D5),
        surfaceVariant = Color(0xFF3E3624),
        onSurfaceVariant = Color(0xFFCFC4AC),
        surfaceContainerLowest = Color(0xFF0C0A06),
        surfaceContainerLow = Color(0xFF1C170F),
        surfaceContainer = Color(0xFF231E14),
        surfaceContainerHigh = Color(0xFF2F281B),
        surfaceContainerHighest = Color(0xFF3B3323),
        outline = Color(0xFF8E8268),
        outlineVariant = Color(0xFF4F4533),
        inverseSurface = Color(0xFFEDE6D5),
        inverseOnSurface = Color(0xFF1F1A10),
        inversePrimary = Color(0xFF9C721D),
    )
    LedgerlyThemePalette.PURE_GLASS -> LedgerlyDarkColorScheme.copy(
        primary = Color(0xFFE6ECF2),
        onPrimary = Color(0xFF111315),
        primaryContainer = Color(0xFF262A30),
        onPrimaryContainer = Color(0xFFF1F4F7),
        secondary = Color(0xFFB8C0C8),
        onSecondary = Color(0xFF16191D),
        secondaryContainer = Color(0xFF2D3239),
        onSecondaryContainer = Color(0xFFE9EDF2),
        tertiary = Color(0xFFDCE1E6),
        onTertiary = Color(0xFF141618),
        tertiaryContainer = Color(0xFF2A2E33),
        onTertiaryContainer = Color(0xFFEDF0F3),
        background = Color(0xFF0D0F12),
        onBackground = Color(0xFFF1F4F7),
        surface = Color(0xFF0D0F12),
        onSurface = Color(0xFFF1F4F7),
        surfaceVariant = Color(0xFF181B20),
        onSurfaceVariant = Color(0xFFA4ACB5),
        surfaceContainerLowest = Color(0xFF08090B),
        surfaceContainerLow = Color(0xFF171A1F),
        surfaceContainer = Color(0xFF20242A),
        surfaceContainerHigh = Color(0xFF282D34),
        surfaceContainerHighest = Color(0xFF323840),
        outline = Color(0xFF6B737D),
        outlineVariant = Color(0xFF31363E),
        inverseSurface = Color(0xFFF1F3F5),
        inverseOnSurface = Color(0xFF141618),
    )
}
