package com.enwei.ledgerly.ui.effects

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer

/**
 * Silky GPU snapshot crossfade controller for dark/light mode & theme palette switches.
 * 1) Records the outgoing frame into a GraphicsLayer while keeping alpha at 1f.
 * 2) Commits the state change OUTSIDE the draw phase inside LaunchedEffect.
 * 3) Waits 1 full frame for the new theme to compose and render underneath the opaque snapshot.
 * 4) Smoothly fades out the snapshot overlay at 60fps with zero flash or tree double-recomposition.
 */
class ThemeTransitionController {
    internal var pendingCapture by mutableStateOf(false)
    internal var snapshotReady by mutableStateOf(false)
    internal var showOverlay by mutableStateOf(false)
    internal var transitionId by mutableIntStateOf(0)
    internal val overlayAlpha = Animatable(1f)
    internal var pendingAction: (() -> Unit)? = null

    fun runCrossfade(action: () -> Unit) {
        if (pendingCapture) {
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

    LaunchedEffect(controller.transitionId) {
        if (!controller.snapshotReady) return@LaunchedEffect
        controller.overlayAlpha.snapTo(1f)
        val act = controller.pendingAction
        controller.pendingAction = null
        act?.invoke()
        // Wait for the new theme/palette frame to lay out & draw underneath the opaque snapshot.
        withFrameNanos { }
        controller.overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        )
        controller.showOverlay = false
        controller.snapshotReady = false
        controller.overlayAlpha.snapTo(1f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    if (controller.pendingCapture) {
                        snapshotLayer.alpha = 1f
                        snapshotLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(snapshotLayer)
                        controller.pendingCapture = false
                        controller.snapshotReady = true
                        controller.showOverlay = true
                        controller.transitionId++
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
