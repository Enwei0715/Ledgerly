package com.enwei.ledgerly.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.enwei.ledgerly.ui.theme.LedgerlyTheme

/** themeMode：0 跟隨系統、1 淺色、2 深色 */
@Composable
fun isDarkTheme(themeMode: Int): Boolean = when (themeMode) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

/**
 * Compatibility wrapper for WidgetConfigActivity so widgets continue to share the new Stitch theme.
 */
@Composable
fun MoneyTheme(
    dark: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") uiScale: Float = 1f,
    @Suppress("UNUSED_PARAMETER") preset: String = "ledgerly",
    @Suppress("UNUSED_PARAMETER") font: Int = 0,
    @Suppress("UNUSED_PARAMETER") textScale: Float = 1f,
    @Suppress("UNUSED_PARAMETER") corner: Int = 0,
    @Suppress("UNUSED_PARAMETER") tabular: Boolean = true,
    @Suppress("UNUSED_PARAMETER") cards: Boolean = false,
    @Suppress("UNUSED_PARAMETER") icons: Boolean = true,
    content: @Composable () -> Unit,
) {
    LedgerlyTheme(darkTheme = dark, content = content)
}
