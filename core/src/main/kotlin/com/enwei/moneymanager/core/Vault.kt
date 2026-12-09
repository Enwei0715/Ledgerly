package com.enwei.moneymanager.core

import kotlin.math.pow

/** Vault 外觀的色票（ARGB 0xFFrrggbb），深色為預設，淺色給選擇淺色的使用者。 */
data class Palette(
    val background: Long,
    val surface: Long,
    val surfaceVariant: Long,
    val onSurface: Long,
    val onSurfaceVariant: Long,
    val primary: Long,
    val onPrimary: Long,
    val error: Long,
)

object Vault {
    val dark = Palette(
        background = 0xFF0E0F11, surface = 0xFF1A1B1F, surfaceVariant = 0xFF26272C,
        onSurface = 0xFFF2F2F2, onSurfaceVariant = 0xFF8A8A8E,
        primary = 0xFFE8B23A, onPrimary = 0xFF0E0F11, error = 0xFFE5484D,
    )
    val light = Palette(
        background = 0xFFF6F4EF, surface = 0xFFFFFFFF, surfaceVariant = 0xFFE6E2D9,
        onSurface = 0xFF1A1A1C, onSurfaceVariant = 0xFF6E6A63,
        primary = 0xFF9A6B00, onPrimary = 0xFFFFFFFF, error = 0xFFC62A2F,
    )

    /** 收支金額顏色（收入, 支出）：0＝Vault（收入金色、支出一般文字），1＝收入藍支出紅，2＝收入紅支出藍。 */
    /** 收入、支出、轉帳的金額顏色（三者一定不同）。0＝Vault：收入金、支出珊瑚紅、轉帳冷灰藍；1／2＝藍紅互換，轉帳中性灰。 */
    fun amountColors(mode: Int, dark: Boolean): Triple<Long, Long, Long> {
        val blue = 0xFF3C82E6; val coral = 0xFFF0605A
        val p = if (dark) this.dark else light
        val gray = if (dark) 0xFF9AA0A8 else 0xFF6B7078
        return when (mode) {
            1 -> Triple(blue, coral, gray)
            2 -> Triple(coral, blue, gray)
            else -> if (dark) Triple(p.primary, 0xFFF26D6D, 0xFF8FA8C8) else Triple(p.primary, 0xFFC62A2F, 0xFF4E6A8F)
        }
    }

    /** 舊版只有「收入紅支出藍」開關：沒有新設定時，開著的人維持原樣（2），其他人改用 Vault（0）。 */
    fun colorModeFrom(stored: Int?, legacySetB: Boolean): Int = stored ?: if (legacySetB) 2 else 0

    /** WCAG 2.x 對比值（1–21）。 */
    fun contrast(fg: Long, bg: Long): Double {
        val a = luminance(fg); val b = luminance(bg)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun luminance(c: Long): Double {
        fun ch(shift: Int): Double {
            val v = ((c shr shift) and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(16) + 0.7152 * ch(8) + 0.0722 * ch(0)
    }
}
