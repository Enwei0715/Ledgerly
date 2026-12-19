package com.enwei.ledgerly.ui.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class MorphPair(
    val src: List<Offset>,
    val dst: List<Offset>,
)

/**
 * Renders crisp [Text] at rest and, whenever [text] changes (such as switching languages),
 * rasterizes both the outgoing and incoming glyph strokes into real letterform particles
 * that dissolve outward along curved arcs and reassemble directly into the new words.
 */
@Composable
fun ParticleMorphText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    autoFit: Boolean = true,
    minFontSize: TextUnit = 10.sp,
) {
    val density = LocalDensity.current
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var settledText by remember { mutableStateOf(text) }
    var outgoingText by remember { mutableStateOf(text) }
    var fittedStyle by remember(settledText, style) { mutableStateOf(style) }
    val progress = remember { Animatable(1f) }

    val baseTypeface = remember(style.fontWeight) {
        val weight = style.fontWeight?.weight ?: FontWeight.Normal.weight
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, weight, false)
        } else {
            Typeface.SANS_SERIF
        }
    }

    var morphPair by remember { mutableStateOf<MorphPair?>(null) }

    LaunchedEffect(text) {
        if (text != settledText) {
            val prev = settledText
            outgoingText = prev
            settledText = text
            val w = boxSize.width.coerceIn(120, 900)
            val h = boxSize.height.coerceIn(32, 220)
            val textSizePx = with(density) { style.fontSize.toPx() }.coerceIn(18f, 110f)
            morphPair = withContext(Dispatchers.Default) {
                sampleTextMorphParticles(
                    fromText = prev,
                    toText = text,
                    widthPx = w,
                    heightPx = h,
                    textSizePx = textSizePx,
                    typeface = baseTypeface,
                )
            }
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 660, easing = FastOutSlowInEasing),
            )
            morphPair = null
        }
    }

    val p = progress.value
    val isMorphing = morphPair != null && p < 0.995f
    val outAlpha = if (isMorphing) (1f - (p / 0.22f)).coerceIn(0f, 1f) else 0f
    val inAlpha = if (isMorphing) ((p - 0.72f) / 0.28f).coerceIn(0f, 1f) else 1f

    Box(
        modifier = modifier.onSizeChanged { boxSize = it },
    ) {
        if (isMorphing && outAlpha > 0.005f) {
            Text(
                text = outgoingText,
                style = fittedStyle,
                color = color,
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = overflow,
                modifier = Modifier.graphicsLayer { alpha = outAlpha },
            )
        }
        Text(
            text = settledText,
            style = fittedStyle,
            color = color,
            maxLines = maxLines,
            softWrap = maxLines > 1,
            overflow = overflow,
            onTextLayout = { result ->
                if (autoFit && maxLines == 1 && result.didOverflowWidth) {
                    val sz = fittedStyle.fontSize
                    if (sz.isSpecified && sz.value > minFontSize.value + 0.1f) {
                        fittedStyle = fittedStyle.copy(
                            fontSize = (sz.value * 0.92f).coerceAtLeast(minFontSize.value).sp,
                        )
                    }
                }
            },
            modifier = Modifier.graphicsLayer { alpha = inAlpha },
        )

        val pair = morphPair
        if (isMorphing && pair != null) {
            val maxW = maxOf(boxSize.width.toFloat(), 120f)
            Canvas(modifier = Modifier.matchParentSize()) {
                val n = minOf(pair.src.size, pair.dst.size)
                val sx = if (boxSize.width > 0) size.width / boxSize.width.toFloat() else 1f
                val sy = if (boxSize.height > 0) size.height / boxSize.height.toFloat() else 1f
                for (i in 0 until n) {
                    val s = pair.src[i]
                    val d = pair.dst[i]
                    val delay = ((s.x / maxW) * 0.22f).coerceIn(0f, 0.22f)
                    val localT = ((p - delay) / (1f - 0.22f)).coerceIn(0f, 1f)
                    if (localT <= 0.001f || localT >= 0.999f) continue
                    val smoothT = localT * localT * (3f - 2f * localT)
                    val scatter = sin(localT * PI.toFloat()).coerceIn(0f, 1f)
                    val localAlpha = when {
                        localT < 0.18f -> localT / 0.18f
                        localT > 0.82f -> ((1f - localT) / 0.18f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val arcAngle = ((i * 137.5f) % 360f) * (PI / 180.0).toFloat()
                    val swirl = scatter * (7f + (i % 5) * 2.2f)
                    val cx = (s.x + (d.x - s.x) * smoothT) * sx + cos(arcAngle) * swirl
                    val cy = (s.y + (d.y - s.y) * smoothT) * sy + sin(arcAngle) * swirl
                    val coreR = (1.25f + (i % 3) * 0.45f) * (1f + 0.18f * scatter)
                    drawCircle(
                        color = color.copy(alpha = (0.22f * localAlpha).coerceIn(0f, 1f)),
                        radius = coreR * 2.1f,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = color.copy(alpha = (0.72f * localAlpha).coerceIn(0f, 1f)),
                        radius = coreR,
                        center = Offset(cx, cy),
                    )
                }
            }
        }
    }
}

private fun sampleTextMorphParticles(
    fromText: String,
    toText: String,
    widthPx: Int,
    heightPx: Int,
    textSizePx: Float,
    typeface: Typeface,
    count: Int = 160,
): MorphPair {
    fun extractPoints(str: String): List<Offset> {
        val scale = 0.5f
        val bw = (widthPx * scale).roundToInt().coerceIn(48, 420)
        val bh = (heightPx * scale).roundToInt().coerceIn(20, 120)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bmp)
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = android.graphics.Color.WHITE
                this.textSize = textSizePx * scale
                this.typeface = typeface
            }
            val fm = paint.fontMetrics
            val baseline = (bh - fm.bottom - fm.top) * 0.5f
            canvas.drawText(str, 0f, baseline, paint)

            val pixels = IntArray(bw * bh)
            bmp.getPixels(pixels, 0, bw, 0, 0, bw, bh)
            val hits = ArrayList<Offset>(256)
            val step = 2
            for (y in 0 until bh step step) {
                val rowOff = y * bw
                for (x in 0 until bw step step) {
                    val alpha = (pixels[rowOff + x] ushr 24) and 0xFF
                    if (alpha > 85) {
                        hits.add(Offset(x / scale, y / scale))
                    }
                }
            }
            if (hits.isEmpty()) {
                List(count) { i ->
                    Offset(widthPx * ((i % 20) / 20f), heightPx * 0.5f)
                }
            } else {
                List(count) { i ->
                    hits[(i * hits.size) / count]
                }
            }
        } finally {
            bmp.recycle()
        }
    }

    val src = extractPoints(fromText)
    val dst = extractPoints(toText)
    return MorphPair(src, dst)
}
