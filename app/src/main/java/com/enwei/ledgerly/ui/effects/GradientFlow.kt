package com.enwei.ledgerly.ui.effects

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calm, restrained ambient gradient flow for Hero cards: two slow-breathing soft radial
 * glows tuned to the active palette without reducing foreground text contrast.
 */
fun Modifier.heroGradientFlow(isDark: Boolean): Modifier = composed {
    val ext = LedgerlyTheme.colors
    val isPureGlass = ext.brandLime == Color(0xFFE8ECEF)
    val accentPrimary = if (isPureGlass) Color.White else ext.brandLime
    val accentSecondary = if (isPureGlass) Color(0xFFD8DEE6) else MaterialTheme.colorScheme.secondary
    val transition = rememberInfiniteTransition(label = "hero_gradient_flow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "hero_flow_phase",
    )

    drawBehind {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawBehind

        val primaryCenter = Offset(
            x = w * (0.78f + 0.14f * cos(phase)),
            y = h * (0.22f + 0.16f * sin(phase)),
        )
        val secondaryCenter = Offset(
            x = w * (0.20f + 0.12f * sin(phase * 0.7f)),
            y = h * (0.85f + 0.10f * cos(phase)),
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentPrimary.copy(alpha = if (isPureGlass) (if (isDark) 0.08f else 0.18f) else (if (isDark) 0.12f else 0.14f)),
                    Color.Transparent,
                ),
                center = primaryCenter,
                radius = w * 0.78f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentSecondary.copy(alpha = if (isPureGlass) (if (isDark) 0.06f else 0.14f) else (if (isDark) 0.14f else 0.16f)),
                    Color.Transparent,
                ),
                center = secondaryCenter,
                radius = w * 0.72f,
            ),
        )
    }
}

/**
 * Subtle ambient mesh backdrop behind primary screens so translucent Glassmorphism cards
 * and the Liquid Glass floating dock visibly refract depth over the base surface.
 */
fun Modifier.ambientGlassCanvas(isDark: Boolean): Modifier = composed {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val bgColor = colors.background
    val isPureGlass = ext.brandLime == Color(0xFFE8ECEF)
    val primaryGlow = if (isPureGlass) Color.White else ext.brandLime
    val secondaryGlow = if (isPureGlass) Color(0xFFC8CFD8) else colors.secondary
    val baseGradient = if (isPureGlass) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0B0D10),
                    Color(0xFF171B21),
                    Color(0xFF0E1115),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFF4F7FB),
                    Color(0xFFE5EBF2),
                    Color(0xFFD8E0EA),
                ),
            )
        }
    } else if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                bgColor,
                androidx.compose.ui.graphics.lerp(bgColor, colors.surfaceContainer, 0.32f),
                bgColor,
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                colors.primaryContainer.copy(alpha = 0.36f),
                bgColor,
                colors.secondaryContainer.copy(alpha = 0.28f),
            ),
        )
    }

    this
        .background(bgColor)
        .background(baseGradient)
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind
            // ColorOS 控制中心式的「桌布光暈」：幾團很淡、很大的彩色柔光，
            // 讓上面的玻璃卡片有顏色可以透，但不搶文字。
            fun glow(c: Color, a: Float, cx: Float, cy: Float, r: Float) = drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.copy(alpha = a), c.copy(alpha = a * 0.35f), Color.Transparent),
                    center = Offset(w * cx, h * cy),
                    radius = w * r,
                ),
            )
            if (isPureGlass) {
                // 純淨透明：中性玻璃，配上低飽和的藍紫／暖珊瑚／青綠，像 ColorOS 的桌布
                glow(Color(0xFF6C6CF0), if (isDark) 0.20f else 0.26f, 0.10f, 0.18f, 0.95f)
                glow(Color(0xFFF07A5A), if (isDark) 0.15f else 0.22f, 0.92f, 0.46f, 0.90f)
                glow(Color(0xFF3FBFA8), if (isDark) 0.12f else 0.18f, 0.12f, 0.82f, 0.85f)
                glow(Color(0xFF8A5CF0), if (isDark) 0.14f else 0.20f, 0.88f, 0.96f, 0.80f)
                glow(primaryGlow, if (isDark) 0.06f else 0.40f, 0.70f, 0.08f, 0.70f)
            } else {
                // 其他主題：用主題色當主角，副色與一個暖色補位
                glow(primaryGlow, if (isDark) 0.08f else 0.16f, 0.88f, 0.14f, 1.05f)
                glow(secondaryGlow, if (isDark) 0.05f else 0.12f, 0.10f, 0.52f, 0.95f)
                glow(Color(0xFFF08A5A), if (isDark) 0.08f else 0.12f, 0.90f, 0.78f, 0.85f)
                glow(primaryGlow, if (isDark) 0.04f else 0.10f, 0.20f, 0.98f, 0.85f)
            }
        }
}
