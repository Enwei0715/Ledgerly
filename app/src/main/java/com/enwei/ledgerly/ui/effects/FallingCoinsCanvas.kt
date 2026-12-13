package com.enwei.ledgerly.ui.effects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class FallingCoin(
    var xRatio: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    var spin: Float,
    val spinSpeed: Float,
    var tilt: Float,
    val tiltSpeed: Float,
    val swayPhase: Float,
    val swayAmp: Float,
    val depth: Float,
    val isAccentTint: Boolean,
    val isBurst: Boolean = false,
    var alpha: Float = 1f,
    var bounced: Boolean = false,
)

/**
 * Physics-driven 3D spinning falling-coin canvas.
 * Renders warm metallic gold coins + subtle active theme-accent coins with 3D rim thickness,
 * specular sheen, soft bottom bounce, and interactive tap-to-drop coin bursts.
 */
@Composable
fun FallingCoinsCanvas(
    modifier: Modifier = Modifier,
    coinCount: Int = 18,
    interactive: Boolean = true,
    onCoinDropped: () -> Unit = {},
) {
    val ext = LedgerlyTheme.colors
    val accentCoinColor = ext.brandLime
    val isDark = ext.isDark
    val haptics = LocalLedgerlyHaptics.current

    val coins = remember(coinCount) {
        mutableStateListOf<FallingCoin>().apply {
            val rng = Random(20260415)
            repeat(coinCount) { i ->
                val depth = 0.48f + rng.nextFloat() * 0.52f
                add(
                    FallingCoin(
                        xRatio = 0.06f + rng.nextFloat() * 0.88f,
                        y = -1f - (i.toFloat() / coinCount) * 1.15f,
                        vx = (rng.nextFloat() - 0.5f) * 18f,
                        vy = (95f + rng.nextFloat() * 115f) * depth,
                        radius = (18f + rng.nextFloat() * 18f) * depth,
                        spin = rng.nextFloat() * (2f * PI).toFloat(),
                        spinSpeed = (2.1f + rng.nextFloat() * 2.6f) * if (rng.nextBoolean()) 1f else -1f,
                        tilt = (rng.nextFloat() - 0.5f) * 28f,
                        tiltSpeed = (rng.nextFloat() - 0.5f) * 22f,
                        swayPhase = rng.nextFloat() * (2f * PI).toFloat(),
                        swayAmp = 14f + rng.nextFloat() * 24f,
                        depth = depth,
                        isAccentTint = i % 5 == 0,
                    ),
                )
            }
        }
    }

    var canvasWidth by remember { mutableLongStateOf(0L) }
    var canvasHeight by remember { mutableLongStateOf(0L) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        var lastNanos = withFrameNanos { it }
        var elapsedSec = 0f
        val rng = Random(System.nanoTime())
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNanos = now
            elapsedSec += dt

            val w = canvasWidth.toFloat()
            val h = canvasHeight.toFloat()
            if (w > 0f && h > 0f) {
                val iter = coins.listIterator()
                while (iter.hasNext()) {
                    val c = iter.next()
                    if (c.y < -0.5f && !c.isBurst && c.y > -3f) {
                        c.y = (c.y + 1f) * h
                    }
                    val gravity = if (c.isBurst) 760f else 110f * c.depth
                    c.vy = (c.vy + gravity * dt).coerceAtMost(if (c.isBurst) 920f else 310f * c.depth)
                    val swayVx = if (c.isBurst) 0f else cos(elapsedSec * 1.4f + c.swayPhase) * c.swayAmp
                    c.xRatio += ((c.vx + swayVx) * dt) / w
                    c.y += c.vy * dt
                    c.spin += c.spinSpeed * dt
                    c.tilt += c.tiltSpeed * dt

                    if (c.isBurst) {
                        if (c.y > h - c.radius * 1.4f && !c.bounced) {
                            c.y = h - c.radius * 1.4f
                            c.vy = -c.vy * 0.42f
                            c.vx *= 0.72f
                            c.bounced = true
                        }
                        if (c.bounced) {
                            c.alpha = (c.alpha - dt * 0.9f).coerceAtLeast(0f)
                        }
                        if (c.alpha <= 0.01f || c.y > h + 90f) {
                            iter.remove()
                        }
                    } else {
                        if (c.xRatio < -0.08f) c.xRatio = 1.06f
                        if (c.xRatio > 1.08f) c.xRatio = -0.06f
                        if (c.y > h + c.radius * 2.5f) {
                            c.y = -c.radius * (2f + rng.nextFloat() * 4f)
                            c.xRatio = 0.06f + rng.nextFloat() * 0.88f
                            c.vy = (95f + rng.nextFloat() * 115f) * c.depth
                            c.vx = (rng.nextFloat() - 0.5f) * 18f
                        }
                    }
                }
                frameTick = now
            }
        }
    }

    val tapModifier = if (interactive) {
        Modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                val w = size.width.toFloat().coerceAtLeast(1f)
                val rng = Random(System.nanoTime())
                if (coins.size < coinCount + 24) {
                    repeat(4) { idx ->
                        coins.add(
                            FallingCoin(
                                xRatio = (offset.x / w).coerceIn(0.05f, 0.95f),
                                y = offset.y,
                                vx = (rng.nextFloat() - 0.5f) * 260f,
                                vy = -220f - rng.nextFloat() * 180f,
                                radius = 20f + rng.nextFloat() * 14f,
                                spin = rng.nextFloat() * (2f * PI).toFloat(),
                                spinSpeed = (5.2f + rng.nextFloat() * 4f) * if (idx % 2 == 0) 1f else -1f,
                                tilt = (rng.nextFloat() - 0.5f) * 35f,
                                tiltSpeed = (rng.nextFloat() - 0.5f) * 90f,
                                swayPhase = 0f,
                                swayAmp = 0f,
                                depth = 1f,
                                isAccentTint = idx == 0,
                                isBurst = true,
                                alpha = 1f,
                            ),
                        )
                    }
                }
                haptics.keyTick()
                onCoinDropped()
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(tapModifier)) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        if (canvasWidth != size.width.toLong() || canvasHeight != size.height.toLong()) {
            canvasWidth = size.width.toLong()
            canvasHeight = size.height.toLong()
        }

        val baseAlphaScale = if (isDark) 0.85f else 0.78f

        coins.forEach { coin ->
            val cx = coin.xRatio * size.width
            val cy = coin.y
            if (cy < -coin.radius * 3f || cy > size.height + coin.radius * 3f) return@forEach

            val cosSpin = cos(coin.spin)
            val faceScaleX = abs(cosSpin).coerceAtLeast(0.08f)
            val rimThickness = (1f - faceScaleX) * coin.radius * 0.26f + coin.radius * 0.08f
            val alpha = (coin.depth * coin.alpha * baseAlphaScale).coerceIn(0.08f, 0.96f)

            val rimDark = if (coin.isAccentTint) {
                accentCoinColor.copy(alpha = alpha * 0.65f)
            } else {
                Color(0xFFA66B0F).copy(alpha = alpha)
            }
            val faceHighlight = if (coin.isAccentTint) {
                Color(0xFFF6FFE0).copy(alpha = alpha)
            } else {
                Color(0xFFFFF0A8).copy(alpha = alpha)
            }
            val faceMid = if (coin.isAccentTint) {
                accentCoinColor.copy(alpha = alpha)
            } else {
                Color(0xFFF4BD38).copy(alpha = alpha)
            }
            val faceShadow = if (coin.isAccentTint) {
                Color(0xFF4D6B1C).copy(alpha = alpha)
            } else {
                Color(0xFFC58214).copy(alpha = alpha)
            }

            withTransform({
                translate(left = cx, top = cy)
                rotate(degrees = coin.tilt, pivot = Offset.Zero)
            }) {
                val rx = coin.radius * faceScaleX
                val ry = coin.radius
                val rimShift = if (cosSpin >= 0f) -rimThickness else rimThickness

                drawOval(
                    color = rimDark,
                    topLeft = Offset(-rx + rimShift, -ry),
                    size = Size(rx * 2f, ry * 2f),
                )

                val sheenBias = sin(coin.spin) * 0.35f
                drawOval(
                    brush = Brush.linearGradient(
                        colors = listOf(faceHighlight, faceMid, faceShadow),
                        start = Offset(-rx + rx * sheenBias, -ry),
                        end = Offset(rx, ry),
                    ),
                    topLeft = Offset(-rx, -ry),
                    size = Size(rx * 2f, ry * 2f),
                )

                if (faceScaleX > 0.22f) {
                    val innerRx = rx * 0.74f
                    val innerRy = ry * 0.74f
                    drawOval(
                        color = faceHighlight.copy(alpha = alpha * 0.65f),
                        topLeft = Offset(-innerRx, -innerRy),
                        size = Size(innerRx * 2f, innerRy * 2f),
                        style = Stroke(width = (coin.radius * 0.08f).coerceAtLeast(1.2f)),
                    )

                    val emblemH = innerRy * 0.65f
                    drawLine(
                        color = faceShadow.copy(alpha = alpha * 0.85f),
                        start = Offset(0f, -emblemH * 0.55f),
                        end = Offset(0f, emblemH * 0.55f),
                        strokeWidth = (coin.radius * 0.11f * faceScaleX).coerceAtLeast(1.2f),
                    )
                    if (faceScaleX > 0.42f) {
                        val barW = innerRx * 0.42f
                        drawLine(
                            color = faceHighlight.copy(alpha = alpha * 0.9f),
                            start = Offset(-barW, -emblemH * 0.14f),
                            end = Offset(barW, -emblemH * 0.14f),
                            strokeWidth = (coin.radius * 0.08f).coerceAtLeast(1f),
                        )
                        drawLine(
                            color = faceHighlight.copy(alpha = alpha * 0.9f),
                            start = Offset(-barW, emblemH * 0.18f),
                            end = Offset(barW, emblemH * 0.18f),
                            strokeWidth = (coin.radius * 0.08f).coerceAtLeast(1f),
                        )
                    }
                }
            }
        }
    }
}
