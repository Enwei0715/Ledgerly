package com.enwei.ledgerly.ui.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

/**
 * Zero-jank GPU snapshot crossfade controller for full-screen theme/palette/UI-scale changes.
 * Captures exactly one GPU frame of the outgoing UI, commits the new state in a single
 * recomposition underneath, and fades out the captured GraphicsLayer at 60fps without
 * re-recomposing the widget tree.
 */
class ThemeTransitionController {
    internal var pendingCapture by mutableStateOf(false)
    internal var showOverlay by mutableStateOf(false)
    internal val overlayAlpha = Animatable(0f)
    internal var pendingAction: (() -> Unit)? = null

    fun runCrossfade(action: () -> Unit) {
        if (pendingCapture || showOverlay) {
            action()
            return
        }
        pendingAction = action
        pendingCapture = true
    }
}

val LocalThemeTransition = staticCompositionLocalOf<ThemeTransitionController?> { null }

@Composable
fun ThemeTransitionHost(
    controller: ThemeTransitionController,
    content: @Composable () -> Unit,
) {
    val snapshotLayer = rememberGraphicsLayer()

    if (controller.showOverlay) {
        LaunchedEffect(Unit) {
            controller.overlayAlpha.snapTo(1f)
            controller.overlayAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            )
            controller.showOverlay = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (controller.pendingCapture) {
                        snapshotLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(snapshotLayer)
                        controller.pendingCapture = false
                        controller.showOverlay = true
                        val act = controller.pendingAction
                        controller.pendingAction = null
                        act?.invoke()
                    } else {
                        drawContent()
                    }
                },
        ) {
            content()
        }

        // Non-blocking GPU fade overlay (does not intercept touches)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (controller.showOverlay) {
                        val a = controller.overlayAlpha.value
                        if (a > 0.004f) {
                            snapshotLayer.alpha = a
                            drawLayer(snapshotLayer)
                        }
                    }
                },
        )
    }
}
