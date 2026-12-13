package com.enwei.ledgerly.ui.effects

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object LedgerlyMotion {
    val SmoothOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val CrispOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    fun <T> pressSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> drawerTween(durationMs: Int = 250) = tween<T>(
        durationMillis = durationMs,
        easing = SmoothOut,
    )
}

enum class HapticStyle {
    NONE,
    TAP,
    LIGHT_IMPACT,
    SOFT_IMPACT,
    RIGID_IMPACT,
    KEY_TICK,
    TOGGLE,
    CONFIRM,
    WARNING,
}

fun Modifier.pressableScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    shape: Shape? = null,
    haptic: HapticStyle = HapticStyle.NONE,
    role: Role = Role.Button,
    boundedRipple: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val haptics = LocalLedgerlyHaptics.current
    val currentOnClick by rememberUpdatedState(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = LedgerlyMotion.pressSpring(),
        label = "pressto_scale",
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (shape != null) Modifier.clip(shape) else Modifier)
        .clickable(
            interactionSource = interactionSource,
            indication = if (boundedRipple) ripple(bounded = true) else null,
            enabled = enabled,
            role = role,
            onClick = {
                when (haptic) {
                    HapticStyle.NONE -> Unit
                    HapticStyle.TAP -> haptics.tap()
                    HapticStyle.LIGHT_IMPACT -> haptics.lightImpact()
                    HapticStyle.SOFT_IMPACT -> haptics.softImpact()
                    HapticStyle.RIGID_IMPACT -> haptics.rigidImpact()
                    HapticStyle.KEY_TICK -> haptics.keyTick()
                    HapticStyle.TOGGLE -> haptics.toggle()
                    HapticStyle.CONFIRM -> haptics.confirm()
                    HapticStyle.WARNING -> haptics.warning()
                }
                currentOnClick()
            },
        )
}

@Composable
fun PressableCard(
    onClick: () -> Unit,
    shape: Shape,
    color: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    pressedScale: Float = 0.97f,
    haptic: HapticStyle = HapticStyle.TAP,
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = LocalLedgerlyHaptics.current
    val currentOnClick by rememberUpdatedState(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = LedgerlyMotion.pressSpring(),
        label = "pressable_card_scale",
    )

    Surface(
        onClick = {
            when (haptic) {
                HapticStyle.NONE -> Unit
                HapticStyle.TAP -> haptics.tap()
                HapticStyle.LIGHT_IMPACT -> haptics.lightImpact()
                HapticStyle.SOFT_IMPACT -> haptics.softImpact()
                HapticStyle.RIGID_IMPACT -> haptics.rigidImpact()
                HapticStyle.KEY_TICK -> haptics.keyTick()
                HapticStyle.TOGGLE -> haptics.toggle()
                HapticStyle.CONFIRM -> haptics.confirm()
                HapticStyle.WARNING -> haptics.warning()
            }
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = color,
        border = border,
        shadowElevation = shadowElevation,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
    ) {
        Box(contentAlignment = contentAlignment, content = content)
    }
}
