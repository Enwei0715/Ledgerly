package com.enwei.ledgerly.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyTheme

/**
 * AI-bot-style smooth diagonal shimmer sweep over text.
 */
@Composable
fun ShimmerText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    baseColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
    highlightColor: Color = if (LedgerlyTheme.colors.isDark) {
        LedgerlyTheme.colors.brandLime
    } else {
        LedgerlyTheme.colors.brandForest
    },
    textAlign: TextAlign = TextAlign.Center,
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val transition = rememberInfiniteTransition(label = "ai_shimmer_text")
    val progress by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ai_shimmer_progress",
    )

    val width = size.width.toFloat().coerceAtLeast(120f)
    val band = width * 0.42f
    val startX = progress * width - band
    val endX = startX + band * 2f

    val brush = Brush.linearGradient(
        colors = listOf(
            baseColor,
            highlightColor,
            baseColor,
        ),
        start = Offset(startX, 0f),
        end = Offset(endX, 18f),
    )

    Text(
        text = text,
        style = style.copy(brush = brush),
        textAlign = textAlign,
        modifier = modifier.onSizeChanged { size = it },
    )
}

/**
 * Clean Stitch empty-state card featuring a soft concentric icon badge, clear explanation,
 * AI shimmer guidance hint, and optional tactile CTA pill.
 */
@Composable
fun LedgerlyEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    shimmerHint: String,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val haptics = LocalLedgerlyHaptics.current

    FrostedGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (fillHeight) {
                Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            } else {
                Arrangement.spacedBy(8.dp)
            },
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (ext.isDark) ext.brandForest.copy(alpha = 0.85f) else colors.surfaceContainerHigh,
                    )
                    .border(
                        0.6.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.72f),
                                Color.Transparent,
                            ),
                        ),
                        RoundedCornerShape(18.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (ext.isDark) ext.brandLime else colors.secondary,
                    modifier = Modifier.size(26.dp),
                )
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            ShimmerText(
                text = shimmerHint,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 2.dp),
            )

            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = HapticStyle.SOFT_IMPACT,
                            onClick = onAction,
                        )
                        .background(if (ext.isDark) ext.brandLime else ext.brandForest)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (ext.isDark) 0.24f else 0.14f),
                                    Color.Transparent,
                                ),
                            ),
                        )
                        .border(
                            0.6.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.45f),
                                    Color.Transparent,
                                ),
                            ),
                            CircleShape,
                        )
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ext.isDark) ext.brandForest else ext.heroCardOnBg,
                    )
                }
            }
        }
    }
}
