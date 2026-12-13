package com.enwei.ledgerly.ui.effects

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Gesture-coupled depth focus: scales background down smoothly toward [minScale] and applies
 * quantized GPU RenderEffect blur (API 31+) inside a single stable graphicsLayer without modifier-tree churn.
 */
fun Modifier.gestureFocusBlur(
    blurFraction: Float,
    maxBlur: Dp = 16.dp,
    minScale: Float = 0.968f,
): Modifier {
    val f = blurFraction.coerceIn(0f, 1f)
    val scale = 1f - (1f - minScale) * f
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        alpha = 1f - 0.16f * f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val rawPx = maxBlur.toPx() * f
            val quantizedPx = (rawPx / 4f).roundToInt() * 4f
            renderEffect = if (quantizedPx >= 2f) {
                RenderEffect.createBlurEffect(
                    quantizedPx,
                    quantizedPx,
                    Shader.TileMode.CLAMP,
                ).asComposeRenderEffect()
            } else {
                null
            }
        }
    }
}
