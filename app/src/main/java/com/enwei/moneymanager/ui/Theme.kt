package com.enwei.moneymanager.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp


/** 收支顏色設定（設定 A：收入藍支出紅；設定 B 相反），改變時所有畫面自動重繪。 */
object ColorPrefs {
    /** 0＝Vault（收入金色、支出一般文字），1＝收入藍支出紅，2＝收入紅支出藍 */
    var mode by mutableStateOf(0)
    /** 目前是否深色（MoneyTheme 設定），Vault 模式的顏色依此決定 */
    var dark by mutableStateOf(true)
}

val IncomeColor: Color get() = Color(com.enwei.moneymanager.core.Vault.amountColors(ColorPrefs.mode, ColorPrefs.dark).first)
val ExpenseColor: Color get() = Color(com.enwei.moneymanager.core.Vault.amountColors(ColorPrefs.mode, ColorPrefs.dark).second)
val BarBackground = Color(0xFFF5F5F7)
val TransferColor = Color(0xFF8C8C8C)
val SaturdayColor = Color(0xFF3C82E6)
val SundayColor = Color(0xFFF0605A)

// 台股慣例：漲紅、跌綠
val StockUp = Color(0xFFE53935)
val StockDown = Color(0xFF2E9E57)

private fun c(v: Long) = Color(v.toInt())

/** Vault 深色（預設）：炭黑底、單一金色。色值見 core Vault。 */
private val Dark = com.enwei.moneymanager.core.Vault.dark.let { p ->
    darkColorScheme(
        primary = c(p.primary), onPrimary = c(p.onPrimary),
        primaryContainer = Color(0xFF3A2F17), onPrimaryContainer = Color(0xFFF5D28A),
        secondary = c(p.primary), onSecondary = c(p.onPrimary),
        secondaryContainer = c(p.surfaceVariant), onSecondaryContainer = c(p.onSurface),
        tertiary = c(p.onSurfaceVariant), tertiaryContainer = Color(0xFF4A3B1A),
        background = c(p.background), onBackground = c(p.onSurface),
        surface = c(p.surface), onSurface = c(p.onSurface),
        surfaceVariant = c(p.surfaceVariant), onSurfaceVariant = c(p.onSurfaceVariant),
        surfaceContainerLowest = c(p.background), surfaceContainerLow = c(p.surface), surfaceContainer = c(p.surface),
        surfaceContainerHigh = Color(0xFF232327), surfaceContainerHighest = c(p.surfaceVariant),
        outline = c(p.onSurfaceVariant), outlineVariant = c(p.surfaceVariant),
        error = c(p.error),
    )
}

/** Vault 淺色：暖米白底、深金色。 */
private val Light = com.enwei.moneymanager.core.Vault.light.let { p ->
    lightColorScheme(
        primary = c(p.primary), onPrimary = c(p.onPrimary),
        primaryContainer = Color(0xFFF3E6C8), onPrimaryContainer = Color(0xFF3A2800),
        secondary = c(p.primary), onSecondary = c(p.onPrimary),
        secondaryContainer = c(p.surfaceVariant), onSecondaryContainer = c(p.onSurface),
        tertiary = c(p.onSurfaceVariant), tertiaryContainer = Color(0xFFFFF2D6),
        background = c(p.background), onBackground = c(p.onSurface),
        surface = c(p.surface), onSurface = c(p.onSurface),
        surfaceVariant = c(p.surfaceVariant), onSurfaceVariant = c(p.onSurfaceVariant),
        surfaceContainerLowest = c(p.surface), surfaceContainerLow = c(p.surface), surfaceContainer = c(p.surface),
        surfaceContainerHigh = Color(0xFFEFECE5), surfaceContainerHighest = c(p.surface),
        outline = c(p.onSurfaceVariant), outlineVariant = c(p.surfaceVariant),
        error = c(p.error),
    )
}

/** 目前的外觀設定（給少數自己畫形狀的元件讀，例如圓角）。 */
object AppearancePrefs {
    var corner by mutableStateOf(0)
    /** 區塊樣式：false 線條（預設，像股票頁）、true 卡片 */
    var cards by mutableStateOf(false)
    /** 列表圖示：交易列、帳戶列左邊的圓形圖示（外觀 → 圖示） */
    var icons by mutableStateOf(true)
    /** 卡片圓角（依圓角設定） */
    val cardRadius get() = when (corner) { 1 -> 6.dp; 2 -> 0.dp; else -> 16.dp }
}

/** themeMode：0 跟隨系統、1 淺色、2 深色 */
@Composable
fun isDarkTheme(themeMode: Int): Boolean = when (themeMode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

/** 「標準（100%）」實際的縮放：系統大小的 93%；其他選項以此為基準 */
const val BASE_UI_SCALE = 0.93f

/**
 * [uiScale] 等比例縮放整個介面（dp 與 sp 一起縮放），讓所有畫面的大小一致調整，
 * 不必逐一修改各元件的字級與間距。
 */
@Composable
fun MoneyTheme(
    dark: Boolean = isSystemInDarkTheme(), uiScale: Float = 1f,
    /** 字體大小（和介面大小分開，只放大文字） */
    textScale: Float = 1f,
    /** 列表圖示 */
    icons: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (ColorPrefs.dark != dark) ColorPrefs.dark = dark
    AppearancePrefs.cards = false
    AppearancePrefs.icons = icons
    AppearancePrefs.corner = 0
    AppTypeface.current = null
    val base = LocalDensity.current
    // 系統字級照實套用（最大 200%），高度固定的工具列另用 [ChromeScale] 限制
    CompositionLocalProvider(LocalDensity provides Density(base.density * uiScale * BASE_UI_SCALE, base.fontScale.coerceIn(0.85f, 2f) * textScale)) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = VaultTypography, shapes = VaultShapes) {
            // 全 App 不使用點擊波紋（使用者偏好簡潔、不要點擊特效）
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            CompositionLocalProvider(androidx.compose.material3.LocalRippleConfiguration provides null, content = content)
        }
    }
}

/** Vault 圓角：卡片 16、大面板 28。 */
private val VaultShapes = androidx.compose.material3.Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp), small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp), large = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
)

/** 套上字體與等寬數字後的字級表。 */
private val VaultTypography by lazy { typographyOf() }

/** Vault 字體：標題與大數字用明體（Noto Serif TC，從 Google Fonts 下載，下載前暫用系統字體），其餘用無襯線。 */
object VaultFonts {
    private val provider by lazy {
        androidx.compose.ui.text.googlefonts.GoogleFont.Provider(
            providerAuthority = "com.google.android.gms.fonts",
            providerPackage = "com.google.android.gms",
            certificates = com.enwei.moneymanager.R.array.com_google_android_gms_fonts_certs,
        )
    }
    val serif: androidx.compose.ui.text.font.FontFamily by lazy {
        val g = androidx.compose.ui.text.googlefonts.GoogleFont("Noto Serif TC")
        androidx.compose.ui.text.font.FontFamily(listOf(
            androidx.compose.ui.text.font.FontWeight.Normal, androidx.compose.ui.text.font.FontWeight.Medium, androidx.compose.ui.text.font.FontWeight.SemiBold,
        ).map { w -> androidx.compose.ui.text.googlefonts.Font(googleFont = g, fontProvider = provider, weight = w) })
    }
    val sans = androidx.compose.ui.text.font.FontFamily.SansSerif
}

private fun typographyOf(): androidx.compose.material3.Typography {
    fun androidx.compose.ui.text.TextStyle.serif() = copy(fontFamily = VaultFonts.serif, fontFeatureSettings = "tnum")
    fun androidx.compose.ui.text.TextStyle.sans() = copy(fontFamily = VaultFonts.sans, fontFeatureSettings = "tnum")
    val t = AppTypography
    return t.copy(
        displayLarge = t.displayLarge.serif(), displayMedium = t.displayMedium.serif(), displaySmall = t.displaySmall.serif(),
        headlineLarge = t.headlineLarge.serif(), headlineMedium = t.headlineMedium.serif(), headlineSmall = t.headlineSmall.serif(),
        titleLarge = t.titleLarge.serif(), titleMedium = t.titleMedium.serif(), titleSmall = t.titleSmall.sans(),
        bodyLarge = t.bodyLarge.sans(), bodyMedium = t.bodyMedium.sans(), bodySmall = t.bodySmall.sans(),
        labelLarge = t.labelLarge.sans(), labelMedium = t.labelMedium.sans(), labelSmall = t.labelSmall.sans(),
    )
}

/**
 * 全 App 統一的字級：沒有指定大小的文字（預設 bodyLarge 16sp、標題 22sp）也和其他畫面一致。
 * 層級：大標 18、標題 15、內文 14、次要 13、說明 12、標籤 11。
 */
private val AppTypography = androidx.compose.material3.Typography().let { t ->
    fun androidx.compose.ui.text.TextStyle.sized(size: Int, line: Int) =
        copy(fontSize = androidx.compose.ui.unit.TextUnit(size.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp),
            lineHeight = androidx.compose.ui.unit.TextUnit(line.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp))
    t.copy(
        displaySmall = t.displaySmall.sized(34, 40),
        headlineSmall = t.headlineSmall.sized(22, 28),
        titleLarge = t.titleLarge.sized(20, 26),
        titleMedium = t.titleMedium.sized(16, 22),
        titleSmall = t.titleSmall.sized(15, 21),
        bodyLarge = t.bodyLarge.sized(15, 21),
        bodyMedium = t.bodyMedium.sized(13, 18),
        bodySmall = t.bodySmall.sized(12, 16),
        labelLarge = t.labelLarge.sized(14, 20),
        labelMedium = t.labelMedium.sized(12, 16),
        labelSmall = t.labelSmall.sized(11, 14),
    )
}


/**
 * 全 App 的字級（文字大小一律從這裡取，不再各頁自訂）：
 * 主數字 34／大標 20／區塊標題 16（粗）／內文 15／次要 13／說明 12／標籤 12／徽章 11。
 */
object AppText {
    val hero = androidx.compose.ui.unit.TextUnit(34f, androidx.compose.ui.unit.TextUnitType.Sp)
    /** 舊名，等同 [hero] */
    val display = hero
    val title = androidx.compose.ui.unit.TextUnit(20f, androidx.compose.ui.unit.TextUnitType.Sp)
    val section = androidx.compose.ui.unit.TextUnit(16f, androidx.compose.ui.unit.TextUnitType.Sp)
    val body = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp)
    val secondary = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp)
    val caption = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
    val label = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
    val badge = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp)
}


/**
 * 工具列（標題列、分頁列、底部分頁、狀態列）的文字不跟系統字級放大：高度固定的列不會被撐變形；
 * 仍會跟 App 的「介面大小」一起等比例縮放。
 */
@Composable
fun ChromeScale(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.15f)), content = content)
}

/** 目前設定字型的 Android Typeface（null＝系統字型）；畫布上的文字（K 線、紀律圖、趨勢推估）用它 */
object AppTypeface {
    var current by androidx.compose.runtime.mutableStateOf<android.graphics.Typeface?>(null)
}
