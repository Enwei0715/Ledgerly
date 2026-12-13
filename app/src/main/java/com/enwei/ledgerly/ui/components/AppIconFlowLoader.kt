package com.enwei.ledgerly.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.R
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val FluidTrackEasing = CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f)

/**
 * Fluid Ledgerly app-icon loading indicator:
 * The app's coin-ledger icon glides smoothly from one end of a glowing liquid rail to the other
 * with velocity-coupled tilt, subtle breathing scale, a luminous wake trail, and soft endpoint ripples.
 */
@Composable
fun AppIconFlowLoader(
    modifier: Modifier = Modifier,
    caption: String? = null,
    compact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest

    val transition = rememberInfiniteTransition(label = "app_icon_flow_loader")
    // 0 -> 1 forward, 1 -> 2 backward (linear progression mapped smoothly via cosine/fluid curve)
    val rawCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "app_icon_cycle",
    )
    val breath by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FluidTrackEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "app_icon_breath",
    )

    val forward = rawCycle < 1f
    val localT = if (forward) rawCycle else (2f - rawCycle)
    // Apply smooth S-curve easing analytically for consistent velocity curve & tilt
    val posFraction = (0.5f - 0.5f * kotlin.math.cos(localT * PI).toFloat()).coerceIn(0f, 1f)
    val speed = sin(localT * PI).toFloat().coerceIn(0f, 1f)
    val dirSign = if (forward) 1f else -1f

    val iconSize = if (compact) 24.dp else 34.dp
    val trackHeight = if (compact) 32.dp else 44.dp
    val density = LocalDensity.current

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight),
            contentAlignment = Alignment.CenterStart,
        ) {
            val totalW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val iconPx = with(density) { iconSize.toPx() }
            val padPx = iconPx * 0.5f
            val travelSpan = (totalW - iconPx).coerceAtLeast(1f)
            val iconCenterX = padPx + posFraction * travelSpan

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height * 0.5f
                val railH = if (compact) 2.5.dp.toPx() else 3.2.dp.toPx()
                val railStart = padPx
                val railEnd = totalW - padPx
                val railW = (railEnd - railStart).coerceAtLeast(1f)

                // Frosted base rail
                drawRoundRect(
                    color = colors.onSurfaceVariant.copy(alpha = if (ext.isDark) 0.22f else 0.16f),
                    topLeft = Offset(railStart, cy - railH / 2f),
                    size = Size(railW, railH),
                    cornerRadius = CornerRadius(railH / 2f, railH / 2f),
                )

                // Soft glowing endpoint nodes + subtle splash ripple on rebound
                val leftBounce = (1f - (posFraction / 0.14f)).coerceIn(0f, 1f)
                val rightBounce = (1f - ((1f - posFraction) / 0.14f)).coerceIn(0f, 1f)
                val dotR = if (compact) 2.2.dp.toPx() else 2.8.dp.toPx()

                drawCircle(
                    color = accent.copy(alpha = 0.28f + 0.55f * leftBounce),
                    radius = dotR,
                    center = Offset(railStart, cy),
                )
                if (leftBounce > 0.02f) {
                    drawCircle(
                        color = accent.copy(alpha = leftBounce * 0.32f),
                        radius = dotR + (1f - leftBounce) * 9.dp.toPx(),
                        center = Offset(railStart, cy),
                    )
                }
                drawCircle(
                    color = accent.copy(alpha = 0.28f + 0.55f * rightBounce),
                    radius = dotR,
                    center = Offset(railEnd, cy),
                )
                if (rightBounce > 0.02f) {
                    drawCircle(
                        color = accent.copy(alpha = rightBounce * 0.32f),
                        radius = dotR + (1f - rightBounce) * 9.dp.toPx(),
                        center = Offset(railEnd, cy),
                    )
                }

                // Luminous liquid comet trail flowing behind the moving icon
                val wakeLen = (railW * (0.28f + 0.22f * speed)).coerceAtLeast(18.dp.toPx())
                val wakeStart = (iconCenterX - dirSign * wakeLen).coerceIn(railStart, railEnd)
                val segLeft = minOf(wakeStart, iconCenterX)
                val segRight = maxOf(wakeStart, iconCenterX)
                if (segRight - segLeft > 2f) {
                    val tailAlpha = 0.10f + 0.38f * speed
                    val brushColors = if (forward) {
                        listOf(Color.Transparent, accent.copy(alpha = tailAlpha), accent.copy(alpha = 0.88f))
                    } else {
                        listOf(accent.copy(alpha = 0.88f), accent.copy(alpha = tailAlpha), Color.Transparent)
                    }
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = brushColors,
                            startX = segLeft,
                            endX = segRight,
                        ),
                        start = Offset(segLeft, cy),
                        end = Offset(segRight, cy),
                        strokeWidth = railH * 1.45f,
                        cap = StrokeCap.Round,
                    )
                }

                // Soft aura halo right underneath the gliding icon
                drawCircle(
                    color = accent.copy(alpha = (0.14f + 0.14f * speed)),
                    radius = iconPx * 0.68f,
                    center = Offset(iconCenterX, cy),
                )
            }

            // App icon gliding smoothly with fluid tilt + wave hover
            val floatY = sin(localT * PI * 2.0).toFloat() * (if (compact) 1.5f else 2.2f)
            val iconScaleX = breath * (1f + speed * 0.06f)
            val iconScaleY = breath * (1f - speed * 0.04f)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (iconCenterX - iconPx / 2f).roundToInt(),
                            y = with(density) { floatY.dp.toPx().roundToInt() },
                        )
                    }
                    .size(iconSize)
                    .graphicsLayer {
                        rotationZ = dirSign * speed * 11f
                        scaleX = iconScaleX
                        scaleY = iconScaleY
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (ext.isDark) ext.brandForest else Color.White,
                                if (ext.isDark) Color(0xFF0E1A13) else ext.brandForest.copy(alpha = 0.10f),
                            ),
                        ),
                    )
                    .border(
                        width = 0.9.dp,
                        color = accent.copy(alpha = 0.58f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_logo_fg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.38f
                            scaleY = 1.38f
                        },
                )
            }
        }

        if (!caption.isNullOrBlank()) {
            ShimmerText(
                text = caption,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/**
 * ColorOS frosted glass shell card rendered while screen data is still loading into cards.
 */
@Composable
fun FrostedFlowLoadingCard(
    caption: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    FrostedGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = if (compact) 16.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppIconFlowLoader(
                caption = caption,
                compact = compact,
                modifier = Modifier.fillMaxWidth(0.86f),
            )
            // Soft translucent shimmer skeleton rows hinting incoming card structure
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.onSurfaceVariant.copy(alpha = if (ext.isDark) 0.12f else 0.10f)),
            ) {}
        }
    }
}
