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

            if (isPureGlass) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (isDark) 0.13f else 0.72f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.82f, h * 0.12f),
                        radius = w * 1.15f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = if (isDark) 0.10f else 0.42f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.14f, h * 0.56f),
                        radius = w * 1.05f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (isDark) 0.08f else 0.50f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.78f, h * 0.88f),
                        radius = w * 0.95f,
                    ),
                )
            } else {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (isDark) 0.055f else 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.85f, h * 0.14f),
                        radius = w * 1.45f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondaryGlow.copy(alpha = if (isDark) 0.045f else 0.085f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.16f, h * 0.72f),
                        radius = w * 1.40f,
                    ),
                )
            }
        }
}
