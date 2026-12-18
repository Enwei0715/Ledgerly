package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class SplitDonutSlice(
    val key: String,
    val label: String,
    val amountMinor: Long,
    val amountText: String,
    val color: Color,
    val isCustom: Boolean = false,
)

/**
 * Interactive animated donut chart for quick-add split allocation.
 * Renders a breathing thin glowing ring when empty and interactive expandable slices once friends are chosen.
 */
@Composable
fun SplitDonutChart(
    slices: List<SplitDonutSlice>,
    selectedKey: String?,
    totalText: String,
    emptyHint: String,
    accentPrimary: Color,
    isDark: Boolean,
    textColor: Color,
    subtleColor: Color,
    onSelectSlice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalLedgerlyHaptics.current
    val inf = rememberInfiniteTransition(label = "split_donut_empty_glow")
    val glowPulse by inf.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.50f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "split_ring_pulse",
    )
    val glowRotation by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "split_ring_rot",
    )

    val ringFill by animateFloatAsState(
        targetValue = if (slices.isNotEmpty()) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "split_ring_fill",
    )

    val sumMinor = slices.sumOf { it.amountMinor.coerceAtLeast(0L) }
    val rawWeights = if (slices.isEmpty()) {
        emptyList()
    } else if (sumMinor > 0L) {
        slices.map { it.amountMinor.coerceAtLeast(0L).toFloat() / sumMinor.toFloat() }
    } else {
        List(slices.size) { 1f / slices.size.toFloat() }
    }
    val animatedWeights = rawWeights.mapIndexed { idx, w ->
        val animated by animateFloatAsState(
            targetValue = w,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium),
            label = "split_slice_w_$idx",
        )
        animated
    }
    val animatedSelection = slices.mapIndexed { idx, s ->
        val boost by animateFloatAsState(
            targetValue = if (s.key == selectedKey) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "split_slice_sel_$idx",
        )
        boost
    }

    val activeSlice = slices.firstOrNull { it.key == selectedKey } ?: slices.firstOrNull()

    Box(
        modifier = modifier
            .pointerInput(slices, sumMinor) {
                if (slices.isEmpty()) return@pointerInput
                detectTapGestures { pos ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = pos.x - cx
                    val dy = pos.y - cy
                    val dist = hypot(dx, dy)
                    val maxR = minOf(size.width, size.height) / 2f
                    if (dist < maxR * 0.24f || dist > maxR) return@detectTapGestures
                    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                    if (deg < 0f) deg += 360f
                    val wSum = rawWeights.sum().coerceAtLeast(0.0001f)
                    var acc = 0f
                    for (i in slices.indices) {
                        val span = (rawWeights[i] / wSum) * 360f
                        if (deg >= acc && deg <= acc + span + 0.5f) {
                            haptics.selection()
                            onSelectSlice(slices[i].key)
                            break
                        }
                        acc += span
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = minOf(size.width, size.height)
            val baseStroke = 13.dp.toPx()
            val selExtra = 4.dp.toPx()
            val pad = baseStroke / 2f + selExtra + 6.dp.toPx()
            val r = (minDim / 2f - pad).coerceAtLeast(16.dp.toPx())
            val center = Offset(size.width / 2f, size.height / 2f)

            if (slices.isEmpty() || ringFill < 0.04f) {
                val glowRingR = r + 1.dp.toPx()
                val ringAlpha = 1f - ringFill
                // Soft concentric outer halo + breathing thin ring glow
                drawCircle(
                    brush = Brush.radialGradient(
                        0.66f to Color.Transparent,
                        0.82f to accentPrimary.copy(alpha = glowPulse * 0.22f * ringAlpha),
                        0.92f to accentPrimary.copy(alpha = glowPulse * 0.34f * ringAlpha),
                        1.00f to Color.Transparent,
                        center = center,
                        radius = glowRingR + 12.dp.toPx(),
                    ),
                    radius = glowRingR + 12.dp.toPx(),
                    center = center,
                )
                drawCircle(
                    color = accentPrimary.copy(alpha = (if (isDark) 0.30f else 0.24f) * ringAlpha),
                    radius = glowRingR,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.18f to accentPrimary.copy(alpha = glowPulse * 0.78f * ringAlpha),
                        0.36f to Color.White.copy(alpha = (if (isDark) 0.45f else 0.68f) * ringAlpha),
                        0.52f to accentPrimary.copy(alpha = glowPulse * 0.42f * ringAlpha),
                        1.0f to Color.Transparent,
                        center = center,
                    ),
                    startAngle = glowRotation,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(center.x - glowRingR, center.y - glowRingR),
                    size = Size(glowRingR * 2f, glowRingR * 2f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                )
                return@Canvas
            }

            // Faint track behind slices
            drawCircle(
                color = textColor.copy(alpha = if (isDark) 0.08f else 0.06f),
                radius = r,
                center = center,
                style = Stroke(width = baseStroke),
            )

            val wSum = animatedWeights.sum().coerceAtLeast(0.0001f)
            val gapDeg = if (slices.size > 1) 4.2f else 0f
            var startDeg = -90f
            slices.forEachIndexed { idx, slice ->
                val rawSpan = (animatedWeights[idx] / wSum) * 360f * ringFill
                val drawSpan = (rawSpan - gapDeg).coerceAtLeast(if (rawSpan > 1f) 2f else 0f)
                val sel = animatedSelection.getOrElse(idx) { 0f }
                val midRad = Math.toRadians((startDeg + rawSpan / 2f).toDouble())
                val offsetDist = sel * 3.5.dp.toPx()
                val sliceCenter = Offset(
                    x = center.x + (cos(midRad) * offsetDist).toFloat(),
                    y = center.y + (sin(midRad) * offsetDist).toFloat(),
                )
                val strokeW = baseStroke + sel * 2.8.dp.toPx()
                if (sel > 0.05f) {
                    drawArc(
                        color = slice.color.copy(alpha = 0.24f * sel),
                        startAngle = startDeg + gapDeg / 2f,
                        sweepAngle = drawSpan,
                        useCenter = false,
                        topLeft = Offset(sliceCenter.x - r, sliceCenter.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = strokeW + 6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                drawArc(
                    color = slice.color.copy(alpha = if (selectedKey == null || slice.key == selectedKey) 0.96f else 0.72f),
                    startAngle = startDeg + gapDeg / 2f,
                    sweepAngle = drawSpan,
                    useCenter = false,
                    topLeft = Offset(sliceCenter.x - r, sliceCenter.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokeW, cap = if (slices.size > 1) StrokeCap.Round else StrokeCap.Butt),
                )
                startDeg += rawSpan
            }
        }

        // Center info readout
        AnimatedContent(
            targetState = activeSlice?.let { s ->
                val pct = if (sumMinor > 0L) {
                    ((s.amountMinor.toDouble() / sumMinor.toDouble()) * 100.0).roundToInt()
                } else {
                    (100.0 / slices.size.coerceAtLeast(1)).roundToInt()
                }
                Triple(s, pct, totalText)
            },
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "split_donut_center",
        ) { target ->
            if (target == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.titleSmall.tabular,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                    )
                    Text(
                        text = emptyHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = subtleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                val (s, pct, _) = target
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 18.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(s.color),
                        )
                        Text(
                            text = s.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = s.amountText,
                        style = MaterialTheme.typography.titleSmall.tabular,
                        fontWeight = FontWeight.Bold,
                        color = s.color,
                        maxLines = 1,
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                        color = subtleColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
