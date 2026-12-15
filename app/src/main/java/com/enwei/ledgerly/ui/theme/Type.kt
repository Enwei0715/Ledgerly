package com.enwei.ledgerly.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.R

val DisplayFontFamily = FontFamily.SansSerif

val BodyFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

// 字體選項要真的不一樣：中文字型從 Google Fonts 下載（第一次切換時下載，之前先用系統字體顯示）
private val gfProvider = androidx.compose.ui.text.googlefonts.GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)
private fun googleFamily(name: String): FontFamily {
    val f = androidx.compose.ui.text.googlefonts.GoogleFont(name)
    return FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map {
            androidx.compose.ui.text.googlefonts.Font(googleFont = f, fontProvider = gfProvider, weight = it)
        },
    )
}

val NotoSansTCFontFamily = googleFamily("Noto Sans TC")
val NotoSerifTCFontFamily = googleFamily("Noto Serif TC")
val WenKaiFontFamily = googleFamily("LXGW WenKai TC")

val NotoSansJPFontFamily = FontFamily.SansSerif

val MonoFontFamily = FontFamily.Monospace

private val CleanPlatformStyle = PlatformTextStyle(includeFontPadding = false)
private val CleanLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")

fun ledgerlyTypography(locale: AppLocale, fontStyle: String = "system"): Typography {
    val isCjk = locale != AppLocale.EN_TWD
    val resolvedFamily = when (fontStyle) {
        "noto_sans_tc" -> NotoSansTCFontFamily
        "wenkai" -> WenKaiFontFamily
        "inter", "clean", "mono" -> FontFamily.SansSerif
        "serif" -> NotoSerifTCFontFamily
        else -> FontFamily.SansSerif
    }
    val extraTrackingDelta = if (fontStyle == "clean") (-0.15f).sp else 0.sp
    val displayFamily = resolvedFamily
    val bodyFamily = resolvedFamily
    return LedgerlyTypography.copy(
        displayLarge = LedgerlyTypography.displayLarge.copy(fontFamily = displayFamily, lineHeight = if (isCjk) 44.sp else 42.sp),
        displayMedium = LedgerlyTypography.displayMedium.copy(
            fontFamily = displayFamily,
            fontSize = if (isCjk) 28.sp else 30.sp,
            lineHeight = if (isCjk) 35.sp else 36.sp,
        ),
        displaySmall = LedgerlyTypography.displaySmall.copy(fontFamily = displayFamily, lineHeight = if (isCjk) 32.sp else 30.sp),
        headlineLarge = LedgerlyTypography.headlineLarge.copy(fontFamily = displayFamily, lineHeight = if (isCjk) 36.sp else 34.sp),
        headlineMedium = LedgerlyTypography.headlineMedium.copy(
            fontFamily = displayFamily,
            fontSize = if (isCjk) 21.sp else 22.sp,
            lineHeight = if (isCjk) 27.sp else 28.sp,
        ),
        headlineSmall = LedgerlyTypography.headlineSmall.copy(fontFamily = displayFamily, lineHeight = if (isCjk) 26.sp else 24.sp),
        titleLarge = LedgerlyTypography.titleLarge.copy(fontFamily = displayFamily, lineHeight = if (isCjk) 26.sp else 24.sp),
        titleMedium = LedgerlyTypography.titleMedium.copy(fontFamily = displayFamily, lineHeight = if (isCjk) 24.sp else 22.sp),
        titleSmall = LedgerlyTypography.titleSmall.copy(fontFamily = bodyFamily),
        bodyLarge = LedgerlyTypography.bodyLarge.copy(fontFamily = bodyFamily, letterSpacing = extraTrackingDelta),
        bodyMedium = LedgerlyTypography.bodyMedium.copy(fontFamily = bodyFamily, letterSpacing = extraTrackingDelta),
        bodySmall = LedgerlyTypography.bodySmall.copy(fontFamily = bodyFamily),
        labelLarge = LedgerlyTypography.labelLarge.copy(fontFamily = bodyFamily),
        labelMedium = LedgerlyTypography.labelMedium.copy(fontFamily = bodyFamily),
        labelSmall = LedgerlyTypography.labelSmall.copy(fontFamily = bodyFamily),
    )
}

val LedgerlyTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.72).sp,
        fontFeatureSettings = "tnum",
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum",
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.42).sp,
        fontFeatureSettings = "tnum",
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.22).sp,
        fontFeatureSettings = "tnum",
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = "tnum",
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.05).sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.35.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        platformStyle = CleanPlatformStyle,
        lineHeightStyle = CleanLineHeightStyle,
    ),
)

val MonoLargeStyle = TextStyle(
    fontFamily = MonoFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 20.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.2).sp,
    fontFeatureSettings = "tnum",
    platformStyle = CleanPlatformStyle,
    lineHeightStyle = CleanLineHeightStyle,
)

val MonoMediumStyle = TextStyle(
    fontFamily = MonoFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
    platformStyle = CleanPlatformStyle,
    lineHeightStyle = CleanLineHeightStyle,
)
