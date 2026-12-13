package com.enwei.ledgerly.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class GestureGuideKind {
    NONE,
    SWIPE_UP,
    LONG_PRESS_RADIAL,
    TWO_FINGER_AND_PULL_DOWN,
    TAP_RING,
}

data class WalkthroughStepSpec(
    val anchorKey: String,
    val title: String,
    val description: String,
    val cornerRadiusDp: Float = 24f,
    val anchorLookupKey: String = anchorKey,
    val showSwipeUpGuide: Boolean = false,
    val gestureGuide: GestureGuideKind = GestureGuideKind.NONE,
    val allowInteractiveTouch: Boolean = true,
)

/**
 * Interactive spotlight walkthrough overlay shown after onboarding (and replayable from Settings).
 * Glides a glowing frosted spotlight hole across live UI anchors and keeps the cutout pass-through
 * so users can actually test gestures and buttons live inside the highlighted zone.
 */
@Composable
fun SpotlightWalkthroughOverlay(
    anchors: Map<String, Rect>,
    showStocksTab: Boolean,
    onStepTargetTab: (String) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    heroCollapsedSignal: Int = 0,
    quickAddOpenedSignal: Int = 0,
    quickAddClosedSignal: Int = 0,
    popupOpenedSignal: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    BackHandler { onFinish() }

    val steps = remember(isZh, showStocksTab) {
        buildList {
            add(
                WalkthroughStepSpec(
                    anchorKey = "hero",
                    title = if (isZh) "結餘、預算與滑動收摺" else "Balance, Budget & Fold",
                    description = if (isZh) {
                        "點眼睛遮蔽金額、點預算調上限；向上滑動明細即可收起卡片。"
                    } else {
                        "Tap the eye to mask, tap Budget to edit cap, and swipe up to fold."
                    },
                    cornerRadiusDp = 24f,
                    showSwipeUpGuide = true,
                    gestureGuide = GestureGuideKind.SWIPE_UP,
                ),
            )
            add(
                WalkthroughStepSpec(
                    anchorKey = "dock_quickadd",
                    title = if (isZh) "短按記帳 ・ 長按快選模式" else "Tap to Log • Hold for Radial",
                    description = if (isZh) {
                        "短按 + 立即記帳；長按不放並滑向展開的四個圓鈕，可直達支出、收入、轉帳與借貸。"
                    } else {
                        "Tap + to add, or press-and-hold + and slide to any of the 4 radial bubbles."
                    },
                    cornerRadiusDp = 28f,
                    gestureGuide = GestureGuideKind.LONG_PRESS_RADIAL,
                ),
            )
            add(
                WalkthroughStepSpec(
                    anchorKey = "quickadd_map",
                    title = if (isZh) "雙指移圖 ・ 下滑收起" else "Two-Finger Map • Pull Down",
                    description = if (isZh) {
                        "地圖以雙指拖曳或縮放；從畫面向下滑動即可收起返回。"
                    } else {
                        "Use two fingers to pan or zoom the map, and pull down to dismiss."
                    },
                    cornerRadiusDp = 24f,
                    gestureGuide = GestureGuideKind.TWO_FINGER_AND_PULL_DOWN,
                ),
            )
            add(
                WalkthroughStepSpec(
                    anchorKey = "home_split",
                    title = if (isZh) "好友分帳與 QR 同步" else "Friend Splits & QR Sync",
                    description = if (isZh) {
                        "點這裡管理好友往來欠款與均分帳款，也能透過 QR Code 或連結即時同步共用帳。"
                    } else {
                        "Track friend balances and shared splits, or add friends via QR code and invite links."
                    },
                    cornerRadiusDp = 22f,
                    gestureGuide = GestureGuideKind.TAP_RING,
                ),
            )
            add(
                WalkthroughStepSpec(
                    anchorKey = "assets_add_account",
                    title = if (isZh) "新增帳戶與總資產" else "Add Accounts & Assets",
                    description = if (isZh) {
                        "在「資產」頁點這裡新增銀行、現金、電子支付與信用卡，一次掌握淨資產與額度。"
                    } else {
                        "Tap here in Assets to add bank, cash, e-pay, and credit card accounts."
                    },
                    cornerRadiusDp = 22f,
                    gestureGuide = GestureGuideKind.TAP_RING,
                ),
            )
            if (showStocksTab) {
                add(
                    WalkthroughStepSpec(
                        anchorKey = "dock_stocks",
                        title = if (isZh) "全球股市與 K 線手勢" else "Global Stocks & K-Line",
                        description = if (isZh) {
                            "支援台美日韓股市與 AI 日報；K 線可雙指縮放、長按測區間價差。"
                        } else {
                            "Follow TW/US/JP/KR stocks & AI briefs; pinch K-Line to zoom or hold for diff."
                        },
                        cornerRadiusDp = 24f,
                        gestureGuide = GestureGuideKind.TAP_RING,
                    ),
                )
            }
            add(
                WalkthroughStepSpec(
                    anchorKey = "dock_settings",
                    title = if (isZh) "主題、左右手與備份" else "Themes, Handedness & Backup",
                    description = if (isZh) {
                        "點齒輪切換純淨透明主題、左右手模式、介面縮放與雲端備份。"
                    } else {
                        "Tap the gear for Pure Glass, handedness, UI scale, and cloud backup."
                    },
                    cornerRadiusDp = 24f,
                    gestureGuide = GestureGuideKind.TAP_RING,
                ),
            )
        }
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var stepProgress by remember { mutableFloatStateOf(0f) }

    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    var swipeDemoDone by remember(stepIndex) { mutableStateOf(false) }
    val stepEnterCollapseSignal = remember(stepIndex) { heroCollapsedSignal }
    val stepEnterQuickAddOpenSignal = remember(stepIndex) { quickAddOpenedSignal }
    val stepEnterQuickAddCloseSignal = remember(stepIndex) { quickAddClosedSignal }
    val stepEnterPopupOpenSignal = remember(stepIndex) { popupOpenedSignal }

    LaunchedEffect(stepIndex) {
        onStepTargetTab(currentStep.anchorKey)
        stepProgress = 0f
    }

    LaunchedEffect(stepIndex, heroCollapsedSignal, quickAddOpenedSignal, quickAddClosedSignal, popupOpenedSignal) {
        val completedLive = when (currentStep.anchorKey) {
            "hero" -> heroCollapsedSignal > stepEnterCollapseSignal
            "dock_quickadd" -> quickAddOpenedSignal > stepEnterQuickAddOpenSignal
            "quickadd_map" -> quickAddClosedSignal > stepEnterQuickAddCloseSignal
            "home_split", "assets_add_account", "dock_settings" -> popupOpenedSignal > stepEnterPopupOpenSignal
            else -> false
        }
        if (completedLive && !swipeDemoDone) {
            swipeDemoDone = true
            isPlaying = false
            stepProgress = 1f
            haptics.confirm()
            delay(850)
            if (stepIndex < steps.lastIndex) {
                stepIndex += 1
                isPlaying = true
            } else {
                onFinish()
            }
        }
    }

    // Reel-style auto-advance timer (can be paused/resumed anytime)
    LaunchedEffect(stepIndex, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        val totalMs = if (currentStep.allowInteractiveTouch) 14000L else 8500L
        val tickMs = 50L
        val ticks = (totalMs / tickMs).toInt()
        for (i in 1..ticks) {
            if (!isPlaying) break
            delay(tickMs)
            stepProgress = i / ticks.toFloat()
        }
        if (isPlaying && !swipeDemoDone) {
            if (stepIndex < steps.lastIndex) {
                stepIndex += 1
            } else {
                haptics.confirm()
                onFinish()
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "spotlight_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spotlight_ring_progress",
    )
    val gesturePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "spotlight_gesture_demo",
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val density = LocalDensity.current
        val rootW = with(density) { maxWidth.toPx() }
        val rootH = with(density) { maxHeight.toPx() }
        val padPx = with(density) { 8.dp.toPx() }

        val lookupKey = currentStep.anchorLookupKey
        val fallbackTarget = remember(lookupKey, rootW, rootH) {
            when (lookupKey) {
                "hero" -> Rect(rootW * 0.05f, rootH * 0.12f, rootW * 0.95f, rootH * 0.34f)
                "dock_quickadd" -> Rect(rootW * 0.78f, rootH * 0.87f, rootW * 0.95f, rootH * 0.95f)
                "quickadd_map" -> Rect(rootW * 0.03f, rootH * 0.045f, rootW * 0.97f, rootH * 0.445f)
                "home_split" -> Rect(rootW * 0.62f, rootH * 0.34f, rootW * 0.74f, rootH * 0.40f)
                "assets_add_account" -> Rect(rootW * 0.56f, rootH * 0.055f, rootW * 0.82f, rootH * 0.115f)
                "dock_ledger" -> Rect(rootW * 0.06f, rootH * 0.87f, rootW * 0.24f, rootH * 0.95f)
                "dock_assets" -> Rect(rootW * 0.24f, rootH * 0.87f, rootW * 0.42f, rootH * 0.95f)
                "dock_stocks" -> Rect(rootW * 0.42f, rootH * 0.87f, rootW * 0.60f, rootH * 0.95f)
                "dock_settings" -> Rect(rootW * 0.84f, rootH * 0.055f, rootW * 0.96f, rootH * 0.115f)
                else -> Rect(rootW * 0.84f, rootH * 0.055f, rootW * 0.96f, rootH * 0.115f)
            }
        }
        val rawRect = anchors[lookupKey] ?: fallbackTarget
        val interactiveExtraBottom = if (currentStep.anchorKey == "hero") {
            maxOf(rawRect.bottom, rootH * 0.56f)
        } else {
            rawRect.bottom
        }
        val interactiveExtraTop = if (currentStep.anchorKey == "dock_quickadd") {
            (rawRect.top - with(density) { 112.dp.toPx() }).coerceAtLeast(4f)
        } else {
            rawRect.top
        }
        val interactiveExtraLeft = if (currentStep.anchorKey == "dock_quickadd") {
            (rawRect.left - with(density) { 112.dp.toPx() }).coerceAtLeast(4f)
        } else {
            rawRect.left
        }
        val interactiveExtraRight = if (currentStep.anchorKey == "dock_quickadd") {
            (rawRect.right + with(density) { 112.dp.toPx() }).coerceAtMost(rootW - 4f)
        } else {
            rawRect.right
        }
        val paddedTarget = Rect(
            left = (rawRect.left - padPx).coerceAtLeast(4f),
            top = (rawRect.top - padPx).coerceAtLeast(4f),
            right = (rawRect.right + padPx).coerceAtMost(rootW - 4f),
            bottom = (interactiveExtraBottom + padPx).coerceAtMost(rootH - 4f),
        )
        val touchHole = Rect(
            left = (interactiveExtraLeft - padPx).coerceAtLeast(0f),
            top = (interactiveExtraTop - padPx).coerceAtLeast(0f),
            right = (interactiveExtraRight + padPx).coerceAtMost(rootW),
            bottom = (interactiveExtraBottom + padPx).coerceAtMost(rootH),
        )

        val animRect by animateRectAsState(
            targetValue = paddedTarget,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
            label = "spotlight_rect_glide",
        )
        val cornerPx = with(density) { currentStep.cornerRadiusDp.dp.toPx() }

        // 4 perimeter blockers keep all dimmed areas guarded while leaving touchHole 100% live & operable!
        val blockerMod = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = { isPlaying = false },
        )
        if (touchHole.top > 0f) {
            Box(
                modifier = blockerMod
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(with(density) { touchHole.top.toDp() }),
            )
        }
        if (touchHole.bottom < rootH) {
            Box(
                modifier = blockerMod
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(with(density) { (rootH - touchHole.bottom).coerceAtLeast(0f).toDp() }),
            )
        }
        if (touchHole.left > 0f && touchHole.bottom > touchHole.top) {
            Box(
                modifier = blockerMod
                    .align(Alignment.TopStart)
                    .offset { IntOffset(0, touchHole.top.roundToInt()) }
                    .size(
                        width = with(density) { touchHole.left.toDp() },
                        height = with(density) { (touchHole.bottom - touchHole.top).toDp() },
                    ),
            )
        }
        if (touchHole.right < rootW && touchHole.bottom > touchHole.top) {
            Box(
                modifier = blockerMod
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, touchHole.top.roundToInt()) }
                    .size(
                        width = with(density) { (rootW - touchHole.right).coerceAtLeast(0f).toDp() },
                        height = with(density) { (touchHole.bottom - touchHole.top).toDp() },
                    ),
            )
        }

        // Dimmed backdrop with glowing Clear spotlight hole
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.68f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(animRect.left, animRect.top),
                size = Size(animRect.width, animRect.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                blendMode = BlendMode.Clear,
            )
            // Crisp glowing border around target
            drawRoundRect(
                color = accentPrimary.copy(alpha = 0.88f),
                topLeft = Offset(animRect.left, animRect.top),
                size = Size(animRect.width, animRect.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 2.dp.toPx()),
            )
            // Expanding video-reel sonar pulse ring
            val expand = pulseScale * 14.dp.toPx()
            drawRoundRect(
                color = accentPrimary.copy(alpha = (1f - pulseScale) * 0.55f),
                topLeft = Offset(animRect.left - expand, animRect.top - expand),
                size = Size(animRect.width + expand * 2f, animRect.height + expand * 2f),
                cornerRadius = CornerRadius(cornerPx + expand, cornerPx + expand),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Live animated gesture demonstration over the spotlighted target
            val fingerR = 11.dp.toPx()
            when (currentStep.gestureGuide) {
                GestureGuideKind.SWIPE_UP -> {
                    val t = ((gesturePhase - 0.1f) / 0.75f).coerceIn(0f, 1f)
                    val ease = 1f - (1f - t) * (1f - t)
                    val startY = (animRect.bottom + 56.dp.toPx()).coerceAtMost(size.height - 80.dp.toPx())
                    val endY = (animRect.center.y - 12.dp.toPx()).coerceAtLeast(animRect.top + 12.dp.toPx())
                    val curY = startY + (endY - startY) * ease
                    val cx = animRect.center.x
                    val a = if (gesturePhase < 0.1f) gesturePhase / 0.1f else if (gesturePhase > 0.85f) (1f - gesturePhase) / 0.15f else 1f
                    drawLine(
                        color = accentPrimary.copy(alpha = 0.45f * a),
                        start = Offset(cx, startY),
                        end = Offset(cx, curY),
                        strokeWidth = 3.dp.toPx(),
                    )
                    drawCircle(color = Color.White.copy(alpha = 0.92f * a), radius = fingerR, center = Offset(cx, curY))
                    drawCircle(color = accentPrimary.copy(alpha = 0.7f * a), radius = fingerR * 1.45f, center = Offset(cx, curY), style = Stroke(2.dp.toPx()))
                }
                GestureGuideKind.LONG_PRESS_RADIAL -> {
                    val cx = animRect.center.x
                    val cy = animRect.center.y
                    val demoR = 96.dp.toPx()
                    val isLeft = cx < size.width * 0.5f
                    val ghostAngles = if (isLeft) listOf(0.0, 31.0, 62.0, 93.0) else listOf(180.0, 149.0, 118.0, 87.0)
                    val appear = ((gesturePhase - 0.18f) / 0.18f).coerceIn(0f, 1f)
                    val fadeEnd = if (gesturePhase > 0.86f) (1f - gesturePhase) / 0.14f else 1f
                    val vis = appear * fadeEnd
                    ghostAngles.forEachIndexed { idx, deg ->
                        val rad = Math.toRadians(deg)
                        val gx = cx + (cos(rad) * demoR * appear).toFloat()
                        val gy = cy + (-sin(rad) * demoR * appear).toFloat()
                        val isTarget = idx == 2
                        drawCircle(
                            color = (if (isTarget) accentPrimary else Color.White).copy(alpha = (if (isTarget) 0.42f else 0.22f) * vis),
                            radius = (if (isTarget) 18.dp.toPx() else 14.dp.toPx()),
                            center = Offset(gx, gy),
                        )
                        drawCircle(
                            color = (if (isTarget) accentPrimary else Color.White).copy(alpha = 0.72f * vis),
                            radius = (if (isTarget) 18.dp.toPx() else 14.dp.toPx()),
                            center = Offset(gx, gy),
                            style = Stroke(1.5.dp.toPx()),
                        )
                    }
                    val targetRad = Math.toRadians(ghostAngles[2])
                    val slideT = ((gesturePhase - 0.35f) / 0.45f).coerceIn(0f, 1f)
                    val ease = 1f - (1f - slideT) * (1f - slideT)
                    val fx = cx + (cos(targetRad) * demoR * ease).toFloat()
                    val fy = cy + (-sin(targetRad) * demoR * ease).toFloat()
                    if (slideT > 0.02f) {
                        drawLine(
                            color = accentPrimary.copy(alpha = 0.55f * fadeEnd),
                            start = Offset(cx, cy),
                            end = Offset(fx, fy),
                            strokeWidth = 3.dp.toPx(),
                        )
                    }
                    drawCircle(color = Color.White.copy(alpha = 0.94f * fadeEnd), radius = fingerR, center = Offset(fx, fy))
                    drawCircle(color = accentPrimary.copy(alpha = 0.8f * fadeEnd), radius = fingerR * 1.45f, center = Offset(fx, fy), style = Stroke(2.dp.toPx()))
                }
                GestureGuideKind.TWO_FINGER_AND_PULL_DOWN -> {
                    val cx = animRect.center.x
                    val cy = animRect.center.y
                    if (gesturePhase < 0.52f) {
                        val t = (gesturePhase / 0.52f).coerceIn(0f, 1f)
                        val spread = (18.dp.toPx() + 34.dp.toPx() * t)
                        val a = if (t < 0.15f) t / 0.15f else if (t > 0.82f) (1f - t) / 0.18f else 1f
                        val p1 = Offset(cx - spread, cy + spread * 0.32f)
                        val p2 = Offset(cx + spread, cy - spread * 0.32f)
                        drawCircle(color = Color.White.copy(alpha = 0.90f * a), radius = fingerR * 0.9f, center = p1)
                        drawCircle(color = accentPrimary.copy(alpha = 0.7f * a), radius = fingerR * 1.35f, center = p1, style = Stroke(1.8.dp.toPx()))
                        drawCircle(color = Color.White.copy(alpha = 0.90f * a), radius = fingerR * 0.9f, center = p2)
                        drawCircle(color = accentPrimary.copy(alpha = 0.7f * a), radius = fingerR * 1.35f, center = p2, style = Stroke(1.8.dp.toPx()))
                    } else {
                        val t = ((gesturePhase - 0.52f) / 0.48f).coerceIn(0f, 1f)
                        val ease = 1f - (1f - t) * (1f - t)
                        val a = if (t < 0.15f) t / 0.15f else if (t > 0.82f) (1f - t) / 0.18f else 1f
                        val startY = animRect.top + 36.dp.toPx()
                        val endY = animRect.bottom - 20.dp.toPx()
                        val curY = startY + (endY - startY) * ease
                        drawLine(
                            color = accentPrimary.copy(alpha = 0.50f * a),
                            start = Offset(cx, startY),
                            end = Offset(cx, curY),
                            strokeWidth = 3.dp.toPx(),
                        )
                        drawCircle(color = Color.White.copy(alpha = 0.92f * a), radius = fingerR, center = Offset(cx, curY))
                        drawCircle(color = accentPrimary.copy(alpha = 0.75f * a), radius = fingerR * 1.4f, center = Offset(cx, curY), style = Stroke(2.dp.toPx()))
                    }
                }
                GestureGuideKind.TAP_RING -> {
                    val t = pulseScale
                    val cx = animRect.center.x
                    val cy = animRect.center.y
                    drawCircle(
                        color = accentPrimary.copy(alpha = (1f - t) * 0.65f),
                        radius = fingerR * (0.9f + t * 1.3f),
                        center = Offset(cx, cy),
                        style = Stroke(2.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f * (1f - t * 0.4f)),
                        radius = fingerR * 0.55f,
                        center = Offset(cx, cy),
                    )
                }
                GestureGuideKind.NONE -> Unit
            }
        }

        // Position tooltip cleanly below spotlight when spotlight is in top half, else cleanly above it
        val isSpotlightUpper = animRect.center.y < rootH * 0.50f
        val tooltipAlignment = if (isSpotlightUpper) Alignment.TopCenter else Alignment.BottomCenter
        val tooltipTopOffsetPx = if (isSpotlightUpper) (animRect.bottom + with(density) { 18.dp.toPx() }).roundToInt() else 0
        val tooltipBottomOffsetPx = if (!isSpotlightUpper) ((rootH - animRect.top) + with(density) { 18.dp.toPx() }).roundToInt() else 0

        Box(
            modifier = Modifier
                .align(tooltipAlignment)
                .then(
                    if (isSpotlightUpper) {
                        Modifier
                            .statusBarsPadding()
                            .offset { IntOffset(0, tooltipTopOffsetPx.coerceAtMost((rootH * 0.65f).toInt())) }
                    } else {
                        Modifier
                            .navigationBarsPadding()
                            .offset { IntOffset(0, -tooltipBottomOffsetPx.coerceAtLeast(with(density) { 96.dp.roundToPx() })) }
                    },
                )
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                blurRadius = 26.dp,
                tint = if (ext.isDark) Color(0xFF0E1611).copy(alpha = 0.56f) else Color(0xFFF3F6F3).copy(alpha = 0.68f),
                borderOverride = BorderStroke(
                    0.75.dp,
                    Color.White.copy(alpha = if (ext.isDark) 0.18f else 0.76f),
                ),
                shadowElevation = 12.dp,
                showGlossyHighlight = false,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Reel-style segmented progress bar across top of tooltip card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        steps.forEachIndexed { idx, _ ->
                            val frac = when {
                                idx < stepIndex -> 1f
                                idx == stepIndex -> stepProgress.coerceIn(0.05f, 1f)
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(colors.onSurface.copy(alpha = 0.14f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(accentPrimary),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isZh) "功能導覽  ${stepIndex + 1}/${steps.size}" else "Guide  ${stepIndex + 1}/${steps.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accentPrimary,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.onSurface.copy(alpha = 0.08f),
                                modifier = Modifier.pressableScale(
                                    pressedScale = 0.90f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.NONE,
                                    onClick = { isPlaying = !isPlaying },
                                ),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(15.dp),
                                )
                            }
                            Text(
                                text = if (isZh) "跳過" else "Skip",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onFinish() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        },
                        label = "walkthrough_copy",
                    ) { spec ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = spec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            if (spec.showSwipeUpGuide) {
                                val swipePhase by pulseTransition.animateFloat(
                                    initialValue = 1f,
                                    targetValue = 0f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1200, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Restart,
                                    ),
                                    label = "swipe_up_demo",
                                )
                                Row(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .clip(CircleShape)
                                        .background(accentPrimary.copy(alpha = if (swipeDemoDone) 0.24f else 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (swipeDemoDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.size(width = 18.dp, height = 22.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                                contentDescription = null,
                                                tint = accentPrimary.copy(alpha = 0.45f),
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .offset(y = (-4).dp),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .offset(y = ((swipePhase - 0.5f) * 14f).dp)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(accentPrimary),
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (swipeDemoDone) {
                                            if (isZh) "已體驗收摺 ✓" else "Collapsed ✓"
                                        } else {
                                            if (isZh) "在下方清單向上滑動  收摺卡片" else "Swipe list upward to fold hero"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        val isLast = stepIndex >= steps.lastIndex
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary,
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = if (isLast) HapticStyle.CONFIRM else HapticStyle.NONE,
                                onClick = {
                                    isPlaying = false
                                    if (isLast) {
                                        onFinish()
                                    } else {
                                        stepIndex += 1
                                    }
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isLast) {
                                        if (isZh) "開始記帳" else "Get Started"
                                    } else {
                                        if (isZh) "下一步" else "Next"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentOnPrimary,
                                )
                                Icon(
                                    imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = accentOnPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
