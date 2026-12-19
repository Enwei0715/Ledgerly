package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets

import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import androidx.compose.ui.graphics.SolidColor
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassContext
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.ParticleMorphText
import com.enwei.ledgerly.ui.effects.LocalLiquidGlassContext
import com.enwei.ledgerly.ui.effects.LocalModalBlurCoordinator
import com.enwei.ledgerly.ui.effects.ambientGlassCanvas
import com.enwei.ledgerly.ui.effects.gestureFocusBlur
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Adaptive horizontal padding supporting compact (<360dp), standard (360-429dp),
 * and large 1.5K phones such as 452dp OPPO Find X9 Pro (>=430dp).
 */
fun adaptiveHorizontalPadding(availableWidth: Dp): Dp = when {
    availableWidth < 360.dp -> 10.dp
    availableWidth < 430.dp -> 12.dp
    else -> 14.dp
}

const val UNIFIED_SHEET_HEIGHT_FRACTION: Float = 0.90f
val DOCK_CLEARANCE_DP: Dp = 104.dp

@Composable
fun topSafeBarPadding(): Dp {
    val top = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()
    return top.coerceAtLeast(12.dp)
}

@Composable
fun bottomDockClearance(): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return DOCK_CLEARANCE_DP + navBottom
}

@Composable
fun PrimaryScreenHeader(
    title: String,
    horizontalPadding: Dp,
    isCompactWidth: Boolean = false,
    titleBadge: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 6.dp)
            .height(52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FitText(
                text = title,
                style = if (isCompactWidth) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f, fill = false),
            )
            titleBadge?.invoke()
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Composable
fun HeaderTagPill(
    text: String,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
    dotColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        alpha = if (LedgerlyTheme.colors.isDark) 0.68f else 0.84f,
    ),
    contentColor: Color? = null,
    borderColor: Color = Color.White.copy(
        alpha = if (LedgerlyTheme.colors.isDark) 0.14f else 0.55f,
    ),
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val resolvedFg = contentColor ?: if (ext.isDark) ext.brandLime else colors.secondary
    val resolvedDot = dotColor ?: resolvedFg

    Surface(
        modifier = modifier.height(28.dp),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(0.6.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(resolvedDot),
                )
            }
            FitText(
                text = text,
                style = MaterialTheme.typography.labelMedium.tabular,
                fontWeight = FontWeight.SemiBold,
                color = resolvedFg,
            )
        }
    }
}

@Composable
fun HeaderInteractiveTagPill(
    text: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = text,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "header_tag_chevron",
    )
    val fg = if (ext.isDark) ext.brandLime else colors.secondary

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressableScale(
                pressedScale = 0.94f,
                shape = CircleShape,
                haptic = HapticStyle.TOGGLE,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.height(28.dp),
            shape = CircleShape,
            color = (if (expanded) colors.surfaceContainerHigh else colors.surfaceContainerLow).copy(
                alpha = if (ext.isDark) 0.72f else 0.86f,
            ),
            border = BorderStroke(
                0.6.dp,
                if (expanded) fg.copy(alpha = 0.50f) else Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.55f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium.tabular,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = contentDescription,
                    tint = fg,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = chevronRotation },
                )
            }
        }
    }
}

@Composable
fun SlimActionPill(
    onClick: () -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    horizontalPadding: Dp = 11.dp,
    verticalPadding: Dp = 6.dp,
    haptic: HapticStyle = HapticStyle.LIGHT_IMPACT,
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressableScale(
                pressedScale = 0.94f,
                shape = CircleShape,
                haptic = haptic,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.heightIn(min = 34.dp),
            shape = CircleShape,
            color = containerColor,
            border = border,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                content = content,
            )
        }
    }
}

@Composable
fun SlimIconCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow.copy(
        alpha = if (LedgerlyTheme.colors.isDark) 0.72f else 0.88f,
    ),
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = BorderStroke(
        0.6.dp,
        Color.White.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.14f else 0.58f),
    ),
    haptic: HapticStyle = HapticStyle.LIGHT_IMPACT,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .pressableScale(
                pressedScale = 0.92f,
                shape = CircleShape,
                haptic = haptic,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(visualSize),
            shape = CircleShape,
            color = containerColor,
            border = border,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/**
 * Handle-free tactile popup sheet container:
 * - No wasted top drag handle bar and no mandatory X close clutter on overlays.
 * - Dragging downward from the header OR pulling down once inner scrollables reach top
 *   smoothly detaches, shrinks, rounds corners, and fades back into the underlying screen.
 * - Optional subtle back button for deep detail screens (`showBackButton = true`).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SheetScaffold(
    title: String,
    backdropTitle: String = "",
    backdropMetricLabel: String = "",
    backdropMetricValue: String = "",
    backdropBadge: String = "",
    backLabel: String,
    isLeftHandMode: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    heightFraction: Float = UNIFIED_SHEET_HEIGHT_FRACTION,
    wrapContentHeight: Boolean = false,
    overlayActive: Boolean = false,
    onOverlayDismiss: (() -> Unit)? = null,
    showBackButton: Boolean = false,
    isPushScreen: Boolean = false,
    pullToCloseEnabled: Boolean = true,
    onTitleClick: (() -> Unit)? = null,
    titleExpanded: Boolean = false,
    headerExtra: @Composable RowScope.() -> Unit = {},
    overlayContent: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptics = LocalLedgerlyHaptics.current
    val strings = LedgerlyStringsCurrent
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 76.dp.toPx() }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var crossedThreshold by remember { mutableStateOf(false) }

    val latestOnClose by rememberUpdatedState(onClose)

    fun dismissNow(fromDrag: Boolean = false) {
        latestOnClose()
    }

    BackHandler(onBack = { dismissNow() })

    LaunchedEffect(dragOffsetY, isDragging) {
        if (isDragging) {
            val over = dragOffsetY > dismissThresholdPx
            if (over && !crossedThreshold) {
                crossedThreshold = true
                haptics.threshold()
            } else if (!over && crossedThreshold) {
                crossedThreshold = false
            }
        } else {
            crossedThreshold = false
        }
    }

    val allowPullClose = pullToCloseEnabled && !overlayActive
    val latestAllowPullClose by rememberUpdatedState(allowPullClose)
    LaunchedEffect(allowPullClose) {
        if (!allowPullClose && (dragOffsetY > 0f || isDragging)) {
            isDragging = false
            dragOffsetY = 0f
        }
    }
    val deadzonePx = with(density) { 6.dp.toPx() }
    val pullDismissNestedConnection = remember(dismissThresholdPx, deadzonePx) {
        var pendingPullPx = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) pendingPullPx = 0f
                if (latestAllowPullClose && source == NestedScrollSource.UserInput && dragOffsetY > 0f) {
                    if (available.y < 0f) {
                        isDragging = true
                        val prev = dragOffsetY
                        dragOffsetY = (dragOffsetY + available.y).coerceAtLeast(0f)
                        return Offset(0f, dragOffsetY - prev)
                    } else if (available.y > 0f) {
                        isDragging = true
                        dragOffsetY = (dragOffsetY + available.y * 1.15f).coerceAtLeast(0f)
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!latestAllowPullClose) {
                    pendingPullPx = 0f
                    return Offset.Zero
                }
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    if (!isDragging && dragOffsetY <= 0f) {
                        pendingPullPx += available.y
                        if (pendingPullPx < deadzonePx) {
                            return Offset(0f, available.y * 0.15f)
                        }
                        isDragging = true
                        dragOffsetY = (dragOffsetY + (pendingPullPx - deadzonePx) * 1.15f).coerceAtLeast(0f)
                        return Offset(0f, available.y)
                    }
                    isDragging = true
                    dragOffsetY = (dragOffsetY + available.y * 1.15f).coerceAtLeast(0f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pendingPullPx = 0f
                if (latestAllowPullClose && (dragOffsetY > dismissThresholdPx || (dragOffsetY > 36f && available.y > 600f))) {
                    isDragging = false
                    dismissNow(fromDrag = true)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                pendingPullPx = 0f
                if (latestAllowPullClose && (dragOffsetY > dismissThresholdPx || (dragOffsetY > 36f && available.y > 600f))) {
                    isDragging = false
                    dismissNow(fromDrag = true)
                } else {
                    isDragging = false
                    dragOffsetY = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val overlayBlurFraction by animateFloatAsState(
        targetValue = if (overlayActive) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "sheet_overlay_blur",
    )
    val topSafe = topSafeBarPadding()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val hPad = adaptiveHorizontalPadding(maxWidth)
        val isCompact = maxWidth < 360.dp
        val fullHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val animatedOffsetY by animateFloatAsState(
            targetValue = dragOffsetY,
            animationSpec = if (isDragging) {
                snap()
            } else {
                spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
            },
            label = "sheet_popup_offset",
        )

        val collapseProgress = (animatedOffsetY / (fullHeightPx * 0.42f)).coerceIn(0f, 1f)
        val sheetScale = 1f - (collapseProgress * 0.085f)
        val baseCorner = if (isPushScreen) 0f else 28f
        val sheetCornerDp = (baseCorner + collapseProgress * 14f).dp
        val resolvedHeightFraction = if (isPushScreen) 1f else heightFraction

        // Tap above modal sheet (scrim handled cleanly by MainActivity backdrop) dismisses
        if (!isPushScreen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { dismissNow() },
                    ),
            )
        }

        // Live gesture feedback pill only while pulling down
        AnimatedVisibility(
            visible = isDragging && dragOffsetY > 24f,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.9f, animationSpec = tween(120)),
            exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f, animationSpec = tween(110)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
                .zIndex(30f),
        ) {
            Surface(
                shape = CircleShape,
                color = if (crossedThreshold) ext.heroCardBg.copy(alpha = 0.95f) else colors.surfaceContainerHigh.copy(alpha = 0.92f),
                border = BorderStroke(
                    0.65.dp,
                    Brush.verticalGradient(
                        colors = listOf(
                            if (crossedThreshold) ext.brandLime.copy(alpha = 0.75f) else Color.White.copy(alpha = if (ext.isDark) 0.18f else 0.65f),
                            Color.Transparent,
                        ),
                    ),
                ),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (crossedThreshold) ext.brandLime else colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (crossedThreshold) strings.releaseToClose else strings.pullToClose,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (crossedThreshold) ext.brandLime else colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        val useWrapHeight = wrapContentHeight && !isPushScreen
        val sizeModifier = if (useWrapHeight) {
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .wrapContentHeight()
                .heightIn(max = maxHeight * resolvedHeightFraction)
        } else {
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight(resolvedHeightFraction)
        }

        val sheetContainerModifier = sizeModifier
            .offset { IntOffset(0, (animatedOffsetY * 0.58f).roundToInt()) }
            .graphicsLayer {
                scaleX = sheetScale
                scaleY = sheetScale
            }
            .nestedScroll(pullDismissNestedConnection)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
            .pointerInput(dismissThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                        if (latestAllowPullClose && !change.isConsumed && overSlop.y > 0f && overSlop.y > abs(overSlop.x) * 1.5f) {
                            change.consume()
                            isDragging = true
                            dragOffsetY = (dragOffsetY + overSlop.y * 1.25f).coerceAtLeast(0f)
                        }
                    }
                    if (dragStart != null && isDragging) {
                        verticalDrag(dragStart.id) { change ->
                            if (!change.isConsumed) {
                                val dy = change.positionChange().y
                                change.consume()
                                dragOffsetY = (dragOffsetY + dy * 1.25f).coerceAtLeast(0f)
                            }
                        }
                        isDragging = false
                        if (dragOffsetY > dismissThresholdPx) {
                            dismissNow(fromDrag = true)
                        } else {
                            dragOffsetY = 0f
                        }
                    }
                }
            }
        val sheetShape = RoundedCornerShape(topStart = sheetCornerDp, topEnd = sheetCornerDp)
        val sheetBorder = if (isPushScreen) {
            null
        } else {
            BorderStroke(
                0.75.dp,
                if (crossedThreshold) ext.brandLime.copy(alpha = 0.68f)
                else Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.76f),
            )
        }

        val sheetInner: @Composable () -> Unit = {
            val outerGlassCtx = LocalLiquidGlassContext.current
            Box(
                modifier = if (useWrapHeight) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.fillMaxSize(),
            ) {
                LiquidGlassBackdrop(
                    active = overlayActive || overlayBlurFraction > 0.01f,
                    modifier = if (useWrapHeight) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.fillMaxSize(),
                ) { overlayBackdropMod ->
                    // Full-bleed blurred background + body layer (starts at y = 0 behind Header so
                    // RenderEffect TileMode.CLAMP never paints a white edge band under the Header Row).
                    // Preserve outerGlassCtx inside body so child glass cards never create a self-referential RenderNode cycle!
                    Box(
                        modifier = (if (useWrapHeight) {
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                        } else {
                            Modifier.fillMaxSize()
                        })
                            .then(overlayBackdropMod)
                            .gestureFocusBlur(
                                blurFraction = overlayBlurFraction * 0.78f,
                                maxBlur = 14.dp,
                                minScale = 1f,
                            ),
                    ) {
                        Column(
                            modifier = (if (useWrapHeight) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.fillMaxSize())
                                .then(if (isPushScreen) Modifier.padding(top = topSafe) else Modifier.padding(top = 12.dp))
                                .padding(top = 48.dp + 6.dp)
                                .padding(horizontal = hPad)
                                .navigationBarsPadding()
                                .padding(bottom = if (isPushScreen) 0.dp else 14.dp),
                        ) {
                            CompositionLocalProvider(
                                LocalSheetEdgeInset provides hPad,
                                LocalLiquidGlassContext provides outerGlassCtx,
                                androidx.compose.foundation.LocalOverscrollConfiguration provides null,
                            ) {
                                content()
                            }
                        }
                    }

                    // Full-bleed uniform dim scrim covering BOTH header & body (zero horizontal brightness seam!)
                    if (overlayBlurFraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = (if (ext.isDark) 0.36f else 0.16f) * overlayBlurFraction))
                                .then(
                                    if (overlayActive && onOverlayDismiss != null) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onOverlayDismiss,
                                        )
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }

                    // Foreground Header Row + Floating Overlay Content
                    Column(
                        modifier = (if (useWrapHeight) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.fillMaxSize())
                            .then(if (isPushScreen) Modifier.padding(top = topSafe) else Modifier.padding(top = 12.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad)
                                .height(48.dp)
                                .pointerInput(dismissThresholdPx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                                            if (latestAllowPullClose && !change.isConsumed && overSlop.y > 0f && overSlop.y > abs(overSlop.x) * 1.5f) {
                                                change.consume()
                                                isDragging = true
                                                dragOffsetY = (dragOffsetY + overSlop.y * 1.25f).coerceAtLeast(0f)
                                            }
                                        }
                                        if (dragStart != null && isDragging) {
                                            verticalDrag(dragStart.id) { change ->
                                                if (!change.isConsumed) {
                                                    val dy = change.positionChange().y
                                                    change.consume()
                                                    dragOffsetY = (dragOffsetY + dy * 1.25f).coerceAtLeast(0f)
                                                }
                                            }
                                            isDragging = false
                                            if (dragOffsetY > dismissThresholdPx) {
                                                dismissNow(fromDrag = true)
                                            } else {
                                                dragOffsetY = 0f
                                            }
                                        }
                                    }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showBackButton && !isLeftHandMode) {
                                SlimIconCircle(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = backLabel,
                                    onClick = { dismissNow() },
                                    visualSize = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = colors.surfaceContainerHigh,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .testTag("sheet_back_button"),
                                )
                            }

                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (isLeftHandMode) Arrangement.End else Arrangement.Start,
                            ) {
                                if (onTitleClick != null) {
                                    val titleChevronRotation by animateFloatAsState(
                                        targetValue = if (titleExpanded) 180f else 0f,
                                        animationSpec = tween(durationMillis = 220),
                                        label = "sheet_title_chevron",
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .pressableScale(
                                                pressedScale = 0.96f,
                                                shape = RoundedCornerShape(14.dp),
                                                haptic = HapticStyle.NONE,
                                                onClick = onTitleClick,
                                            )
                                            .padding(vertical = 4.dp),
                                    ) {
                                        ParticleMorphText(
                                            text = title,
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontSize = 24.sp,
                                                lineHeight = 30.sp,
                                            ),
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .graphicsLayer { rotationZ = titleChevronRotation },
                                        )
                                    }
                                } else {
                                    ParticleMorphText(
                                        text = title,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontSize = 24.sp,
                                            lineHeight = 30.sp,
                                        ),
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                headerExtra()
                            }

                            if (showBackButton && isLeftHandMode) {
                                SlimIconCircle(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = backLabel,
                                    onClick = { dismissNow() },
                                    visualSize = 36.dp,
                                    iconSize = 18.dp,
                                    containerColor = colors.surfaceContainerHigh,
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .testTag("sheet_back_button"),
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Box(
                            modifier = (if (useWrapHeight) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.fillMaxSize())
                                .navigationBarsPadding()
                                .padding(horizontal = hPad)
                                .padding(top = 4.dp, bottom = if (isPushScreen) 0.dp else 14.dp),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            overlayContent()
                        }
                    }
                }
            }
        }

        if (isPushScreen) {
            Box(
                modifier = sheetContainerModifier
                    .clip(sheetShape)
                    .background(colors.background),
            ) {
                LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) { backdropMod ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(backdropMod)
                            .ambientGlassCanvas(ext.isDark),
                    )
                    sheetInner()
                }
            }
        } else {
            LiquidGlassSurface(
                modifier = sheetContainerModifier,
                shape = sheetShape,
                tint = com.enwei.ledgerly.ui.components.themedPanel(0.48f, 0.58f),
                blurRadius = 26.dp,
                borderOverride = BorderStroke(
                    0.75.dp,
                    Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.74f),
                ),
                shadowElevation = if (ext.isDark) 8.dp else 12.dp,
                showGlossyHighlight = false,
            ) {
                sheetInner()
            }
        }
    }
}

/**
 * Handle-free iOS-inspired frosted glass ModalBottomSheet with a subtle horizontal
 * top specular catchlight and clean rounded corners matching [SheetScaffold].
 */
sealed interface GlassPortalKind {
    data class BottomSheet(
        val dragToClose: Boolean,
        val containerColor: Color?,
        val contentColor: Color?,
        val scrimColor: Color?,
        val content: @Composable ColumnScope.() -> Unit,
    ) : GlassPortalKind

    data class AlertDialog(
        val title: (@Composable () -> Unit)?,
        val text: (@Composable () -> Unit)?,
        val confirmButton: @Composable () -> Unit,
        val dismissButton: (@Composable () -> Unit)?,
    ) : GlassPortalKind
}

class GlassPortalEntry(
    val id: Int,
    onDismissRequest: () -> Unit,
    kind: GlassPortalKind,
) {
    var onDismissRequest by mutableStateOf(onDismissRequest)
    var kind by mutableStateOf(kind)
}

class GlassModalHost {
    private var nextId = 1
    val entries = mutableStateListOf<GlassPortalEntry>()
    fun allocId(): Int = nextId++
}

val LocalGlassModalHost = staticCompositionLocalOf<GlassModalHost?> { null }

/**
 * In-window frosted modal portal host rendered inside MainActivity's top-level
 * [LiquidGlassBackdrop] so [GlassModalSheet] and [GlassAlertDialog] refract the
 * EXACT same live blurred backdrop as PendingReviewScreen and PeriodPickerDrawer.
 */
@Composable
fun GlassModalHostOverlay(
    host: GlassModalHost,
    modifier: Modifier = Modifier,
) {
    if (host.entries.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalLedgerlyHaptics.current
    val strings = LedgerlyStringsCurrent

    BackHandler(enabled = host.entries.isNotEmpty()) {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        host.entries.lastOrNull()?.onDismissRequest?.invoke()
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val archRimBrush = remember(ext.isDark) {
        Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = if (ext.isDark) 0.22f else 0.80f),
            0.22f to Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.44f),
            0.75f to Color.White.copy(alpha = if (ext.isDark) 0.03f else 0.12f),
            1.00f to Color.Transparent,
        )
    }
    val dialogRimBrush = remember(ext.isDark, colors.outline) {
        Brush.linearGradient(
            colors = if (ext.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.12f),
                    Color.White.copy(alpha = 0.05f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color.White.copy(alpha = 0.52f),
                    colors.outline.copy(alpha = 0.24f),
                )
            },
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fitHeight = (maxHeight - statusTop - 12.dp).coerceAtLeast(160.dp)
        val slideEnterPx = with(density) { 48.dp.toPx() }
        val dismissThresholdPx = with(density) { 76.dp.toPx() }
        val deadzonePx = with(density) { 6.dp.toPx() }

        host.entries.forEachIndexed { index, entry ->
            key(entry.id) {
                val isTop = index == host.entries.lastIndex
                val enterAnim = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    enterAnim.animateTo(1f, tween(210, easing = FastOutSlowInEasing))
                }
                val coverBlur by animateFloatAsState(
                    targetValue = if (!isTop) 1f else 0f,
                    animationSpec = tween(200),
                    label = "portal_cover_blur_${entry.id}",
                )

                val scrimColor = when (val k = entry.kind) {
                    is GlassPortalKind.BottomSheet -> k.scrimColor ?: Color.Black.copy(alpha = if (ext.isDark) 0.34f else 0.16f)
                    is GlassPortalKind.AlertDialog -> Color.Black.copy(alpha = if (ext.isDark) 0.36f else 0.18f)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .gestureFocusBlur(blurFraction = coverBlur, maxBlur = 10.dp, minScale = 1f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scrimColor.copy(alpha = scrimColor.alpha * enterAnim.value))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboard?.hide()
                                    entry.onDismissRequest()
                                },
                            ),
                    )

                    when (val kind = entry.kind) {
                        is GlassPortalKind.BottomSheet -> {
                            var dragOffsetY by remember { mutableFloatStateOf(0f) }
                            var isDragging by remember { mutableStateOf(false) }
                            var crossedThreshold by remember { mutableStateOf(false) }
                            val latestDismiss by rememberUpdatedState(entry.onDismissRequest)
                            val latestDragToClose by rememberUpdatedState(kind.dragToClose)

                            LaunchedEffect(dragOffsetY, isDragging) {
                                if (isDragging) {
                                    val over = dragOffsetY > dismissThresholdPx
                                    if (over && !crossedThreshold) {
                                        crossedThreshold = true
                                        haptics.threshold()
                                    } else if (!over && crossedThreshold) {
                                        crossedThreshold = false
                                    }
                                } else {
                                    crossedThreshold = false
                                }
                            }

                            val animatedDragY by animateFloatAsState(
                                targetValue = dragOffsetY,
                                animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                                label = "portal_sheet_drag_${entry.id}",
                            )

                            val pullNestedConn = remember(dismissThresholdPx, deadzonePx) {
                                var pendingPullPx = 0f
                                object : NestedScrollConnection {
                                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                        if (available.y < 0f) pendingPullPx = 0f
                                        if (latestDragToClose && source == NestedScrollSource.UserInput && dragOffsetY > 0f) {
                                            if (available.y < 0f) {
                                                isDragging = true
                                                val prev = dragOffsetY
                                                dragOffsetY = (dragOffsetY + available.y).coerceAtLeast(0f)
                                                return Offset(0f, dragOffsetY - prev)
                                            } else if (available.y > 0f) {
                                                isDragging = true
                                                dragOffsetY = (dragOffsetY + available.y * 1.15f).coerceAtLeast(0f)
                                                return Offset(0f, available.y)
                                            }
                                        }
                                        return Offset.Zero
                                    }

                                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                                        if (!latestDragToClose) {
                                            pendingPullPx = 0f
                                            return Offset.Zero
                                        }
                                        if (source == NestedScrollSource.UserInput && available.y > 0f) {
                                            if (!isDragging && dragOffsetY <= 0f) {
                                                pendingPullPx += available.y
                                                if (pendingPullPx < deadzonePx) {
                                                    return Offset(0f, available.y * 0.15f)
                                                }
                                                isDragging = true
                                                dragOffsetY = (dragOffsetY + (pendingPullPx - deadzonePx) * 1.15f).coerceAtLeast(0f)
                                                return Offset(0f, available.y)
                                            }
                                            isDragging = true
                                            dragOffsetY = (dragOffsetY + available.y * 1.15f).coerceAtLeast(0f)
                                            return Offset(0f, available.y)
                                        }
                                        return Offset.Zero
                                    }

                                    override suspend fun onPreFling(available: Velocity): Velocity {
                                        pendingPullPx = 0f
                                        if (latestDragToClose && (dragOffsetY > dismissThresholdPx || (dragOffsetY > 36f && available.y > 600f))) {
                                            isDragging = false
                                            focusManager.clearFocus(force = true)
                                            keyboard?.hide()
                                            latestDismiss()
                                            return available
                                        }
                                        return Velocity.Zero
                                    }

                                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                        pendingPullPx = 0f
                                        if (latestDragToClose && (dragOffsetY > dismissThresholdPx || (dragOffsetY > 36f && available.y > 600f))) {
                                            isDragging = false
                                            focusManager.clearFocus(force = true)
                                            keyboard?.hide()
                                            latestDismiss()
                                        } else {
                                            isDragging = false
                                            dragOffsetY = 0f
                                        }
                                        return Velocity.Zero
                                    }
                                }
                            }

                            val dragModifier = Modifier.pointerInput(dismissThresholdPx) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                                        if (!change.isConsumed && overSlop.y > 0f && overSlop.y > abs(overSlop.x) * 1.5f) {
                                            change.consume()
                                            isDragging = true
                                            dragOffsetY = (dragOffsetY + overSlop.y * 1.25f).coerceAtLeast(0f)
                                        }
                                    }
                                    if (dragStart != null && isDragging) {
                                        verticalDrag(dragStart.id) { change ->
                                            if (!change.isConsumed) {
                                                val dy = change.positionChange().y
                                                change.consume()
                                                dragOffsetY = (dragOffsetY + dy * 1.25f).coerceAtLeast(0f)
                                            }
                                        }
                                        isDragging = false
                                        if (dragOffsetY > dismissThresholdPx) {
                                            focusManager.clearFocus(force = true)
                                            keyboard?.hide()
                                            latestDismiss()
                                        } else {
                                            dragOffsetY = 0f
                                        }
                                    }
                                }
                            }

                            // Floating pull-to-close hint matching SheetScaffold / 待審核
                            AnimatedVisibility(
                                visible = kind.dragToClose && isDragging && dragOffsetY > 24f,
                                enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.9f, animationSpec = tween(120)),
                                exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f, animationSpec = tween(110)),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(top = 14.dp)
                                    .zIndex(30f),
                            ) {
                                val accent = if (ext.isDark) ext.brandLime else ext.brandForest
                                val onAccent = if (ext.isDark) ext.brandForest else Color.White
                                Surface(
                                    shape = CircleShape,
                                    color = if (crossedThreshold) accent else (if (ext.isDark) colors.surfaceContainerHigh.copy(alpha = 0.96f) else colors.background.copy(alpha = 0.97f)),
                                    border = BorderStroke(0.65.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (ext.isDark) 0.20f else 0.72f), Color.Transparent))),
                                    shadowElevation = 8.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = if (crossedThreshold) onAccent else colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (crossedThreshold) strings.releaseToClose else strings.pullToClose,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (crossedThreshold) onAccent else colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                            val imeBottomPx = WindowInsets.ime.getBottom(density)
                            val bottomPad = if (imeBottomPx > 0) 8.dp else (navBottom + 6.dp)
                            LiquidGlassSurface(
                                shape = sheetShape,
                                tint = kind.containerColor ?: themedPanel(0.48f, 0.58f),
                                blurRadius = 26.dp,
                                borderOverride = BorderStroke(0.75.dp, archRimBrush),
                                shadowElevation = if (ext.isDark) 8.dp else 12.dp,
                                showGlossyHighlight = false,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                                    .imePadding()
                                    .heightIn(max = fitHeight)
                                    .offset { IntOffset(0, (animatedDragY * 0.65f + (1f - enterAnim.value) * slideEnterPx).roundToInt()) }
                                    .graphicsLayer { alpha = enterAnim.value }
                                    .then(if (kind.dragToClose) Modifier.nestedScroll(pullNestedConn) else Modifier)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    )
                                    .then(if (kind.dragToClose) dragModifier else Modifier),
                            ) {
                                CompositionLocalProvider(
                                    LocalContentColor provides (kind.contentColor ?: colors.onSurface),
                                    LocalLiquidGlassContext provides LiquidGlassContext(null),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 14.dp, bottom = bottomPad)
                                            .consumeWindowInsets(WindowInsets.navigationBars)
                                            .consumeWindowInsets(WindowInsets.ime),
                                    ) {
                                        kind.content(this)
                                    }
                                }
                            }
                        }

                        is GlassPortalKind.AlertDialog -> {
                            val dialogScale = 0.94f + 0.06f * enterAnim.value
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(26.dp),
                                tint = themedPanel(0.54f, 0.66f),
                                blurRadius = 26.dp,
                                borderOverride = BorderStroke(0.9.dp, dialogRimBrush),
                                shadowElevation = if (ext.isDark) 10.dp else 14.dp,
                                showGlossyHighlight = false,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .imePadding()
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .widthIn(max = 420.dp)
                                    .graphicsLayer {
                                        alpha = enterAnim.value
                                        scaleX = dialogScale
                                        scaleY = dialogScale
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {},
                                    ),
                            ) {
                                CompositionLocalProvider(
                                    LocalContentColor provides colors.onSurface,
                                    LocalLiquidGlassContext provides LiquidGlassContext(null),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 22.dp, vertical = 20.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (kind.title != null) {
                                            androidx.compose.material3.ProvideTextStyle(
                                                MaterialTheme.typography.headlineSmall.copy(
                                                    color = colors.onSurface,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                            ) {
                                                kind.title.invoke()
                                            }
                                        }
                                        if (kind.text != null) {
                                            androidx.compose.material3.ProvideTextStyle(
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    color = colors.onSurfaceVariant,
                                                ),
                                            ) {
                                                kind.text.invoke()
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            kind.dismissButton?.invoke()
                                            kind.confirmButton()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun applyWindowBlur(
    win: android.view.Window,
    radiusPx: Int,
    dimAmount: Float? = null,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val lp = WindowManager.LayoutParams().apply {
        copyFrom(win.attributes)
        format = android.graphics.PixelFormat.TRANSLUCENT
        blurBehindRadius = radiusPx.coerceAtLeast(0)
        if (dimAmount != null) this.dimAmount = dimAmount
    }
    if (radiusPx > 0) {
        win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    } else {
        win.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
    }
    win.attributes = lp
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    scrimColor: Color? = null,
    /** 表單類（例如帳戶編輯）設 false：只能按返回或點外面關閉，填寫時滑動不會誤關 */
    dragToClose: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalGlassModalHost.current
    if (host != null) {
        val kind = GlassPortalKind.BottomSheet(
            dragToClose = dragToClose,
            containerColor = containerColor,
            contentColor = contentColor,
            scrimColor = scrimColor,
            content = content,
        )
        val entry = remember(host) {
            GlassPortalEntry(host.allocId(), onDismissRequest, kind)
        }
        SideEffect {
            entry.onDismissRequest = onDismissRequest
            entry.kind = kind
        }
        DisposableEffect(host, entry) {
            host.entries.add(entry)
            onDispose { host.entries.remove(entry) }
        }
        return
    }
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    // 表單類：手指放在卡片上（或剛放開）時不准變成收起；點外面、按返回照常關閉
    val touchState = remember { LongArray(2) } // [0] 按著的手指數，[1] 最後放開的時間
    // 和待審核一樣：手指拉過門檻再放開才關閉，沒過門檻就彈回去（不看甩動速度）
    val pastCloseRef = remember { BooleanArray(1) }
    // 手指還按在介面上：拉過一半時不要提早當成「正在關閉」（模糊與提示會突然消失）
    var fingerOnSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            val byFinger = touchState[0] > 0L || android.os.SystemClock.uptimeMillis() - touchState[1] < 400
            target != SheetValue.Hidden || !byFinger || (dragToClose && pastCloseRef[0])
        },
    )
    val parentDensity = LocalDensity.current
    val parentCtx = androidx.compose.ui.platform.LocalContext.current
    val physScreenHdp = with(parentDensity) { parentCtx.resources.displayMetrics.heightPixels.toDp() }
    val maxSheetHeight = physScreenHdp * 0.86f
    val blurRadiusPx = with(parentDensity) { 26.dp.roundToPx() }.coerceIn(56, 120)
    // 和待審核一樣：主題色調的半透明玻璃，背後模糊透出來
    val resolvedPanelColor = containerColor ?: themedPanel(0.56f, 0.68f)
    val resolvedContent = contentColor ?: colors.onSurface
    val isPureGlass = ext.brandLime == Color(0xFFE8ECEF)
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    var hasOpened by remember { mutableStateOf(false) }
    if (sheetState.targetValue != SheetValue.Hidden || sheetState.currentValue != SheetValue.Hidden) {
        hasOpened = true
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        dragHandle = null,
        shape = sheetShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        contentColor = resolvedContent,
        scrimColor = scrimColor ?: Color.Black.copy(alpha = if (ext.isDark) 0.28f else 0.14f),
        // 底部留白自己算：三鍵導覽列較高、手勢導覽只有一條細線，各留剛好的空間（不重複疊加）
        // 不在裡面加狀態列的空白（會在視窗頂端多出一段和一條框線），改成限制高度不碰到狀態列
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
    ) {
        CompositionLocalProvider(LocalDensity provides parentDensity) {
        val modalView = LocalView.current
        val isDismissing = hasOpened && sheetState.targetValue == SheetValue.Hidden && !fingerOnSheet
        val modalCoordinator = LocalModalBlurCoordinator.current
        val acquireBlur = modalCoordinator != null && !isDismissing
        // 這張是第幾層（0 = 最底下那張）；上面又開了一張時，用來把自己也模糊
        var myLevel by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
        DisposableEffect(modalCoordinator, acquireBlur) {
            if (acquireBlur && modalCoordinator != null) {
                myLevel = modalCoordinator.activeCount
                modalCoordinator.acquire()
                onDispose { modalCoordinator.release() }
            } else {
                onDispose { }
            }
        }
        SideEffect {
            if (!isDismissing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val win = (modalView.parent as? DialogWindowProvider)?.window
                if (win != null && win.attributes.blurBehindRadius != blurRadiusPx) {
                    applyWindowBlur(win, blurRadiusPx)
                }
            }
        }
        LaunchedEffect(modalView, isDismissing, blurRadiusPx) {
            val win = (modalView.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
            applyWindowBlur(win, if (isDismissing) 0 else blurRadiusPx)
        }
        DisposableEffect(modalView) {
            onDispose {
                val win = (modalView.parent as? DialogWindowProvider)?.window
                if (win != null) {
                    applyWindowBlur(win, 0)
                }
            }
        }
        val statusTop = androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val imeBottom = androidx.compose.foundation.layout.WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val screenH = physScreenHdp
        val fitHeight = minOf(maxSheetHeight, (screenH - statusTop - imeBottom - 12.dp).coerceAtLeast(160.dp))
        // 手機不支援跨視窗模糊（例如部分 Galaxy、省電模式）時，系統不會模糊下面那張介面：
        // 上面又開了一張（例如帳戶管理裡開編輯帳戶），就由這張自己模糊，和主頁的做法一樣
        val sheetCtx = androidx.compose.ui.platform.LocalContext.current
        val systemBlurs = remember(sheetCtx) {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (sheetCtx.getSystemService(android.content.Context.WINDOW_SERVICE) as WindowManager).isCrossWindowBlurEnabled
        }
        val coveredByAnother = modalCoordinator != null && myLevel >= 0 && modalCoordinator.activeCount > myLevel + 1
        val coverBlur by androidx.compose.animation.core.animateFloatAsState(
            if (coveredByAnother && !systemBlurs) 1f else 0f,
            androidx.compose.animation.core.tween(220),
            label = "sheet_cover_blur",
        )
        val topPrimaryGlow = (if (isPureGlass) Color.White else ext.brandLime).copy(
            alpha = if (ext.isDark) (if (isPureGlass) 0.05f else 0.085f) else (if (isPureGlass) 0.12f else 0.055f),
        )
        val bottomSecondaryGlow = (if (isPureGlass) Color(0xFFD8DEE6) else colors.secondary).copy(
            alpha = if (ext.isDark) (if (isPureGlass) 0.035f else 0.055f) else (if (isPureGlass) 0.08f else 0.04f),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = fitHeight)
                .gestureFocusBlur(blurFraction = coverBlur, maxBlur = 14.dp, minScale = 1f)
                .clip(sheetShape)
                .background(resolvedPanelColor)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    if (w > 0f && h > 0f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(topPrimaryGlow, Color.Transparent),
                                center = Offset(w * 0.85f, h * 0.12f),
                                radius = w * 0.78f,
                            ),
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(bottomSecondaryGlow, Color.Transparent),
                                center = Offset(w * 0.15f, h * 0.90f),
                                radius = w * 0.70f,
                            ),
                        )
                    }
                }
                .background(Color.White.copy(alpha = if (ext.isDark) 0.032f else 0.14f))
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.20f),
                        0.24f to Color.Transparent,
                    ),
                )
                .border(0.75.dp, Color.White.copy(alpha = if (ext.isDark) 0.18f else 0.76f), sheetShape)
                // 表單類：整張卡片吃掉上下拖曳，不會被拉下來關掉
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val down = ev.changes.count { it.pressed }.toLong()
                            if (touchState[0] > 0 && down == 0L) touchState[1] = android.os.SystemClock.uptimeMillis()
                            touchState[0] = down
                            fingerOnSheet = down > 0L
                        }
                    }
                }
                .then(
                    if (!dragToClose) Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures { change, _ -> change.consume() }
                    } else Modifier,
                ),
        ) {
            val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars
                .asPaddingValues().calculateBottomPadding()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = navBottom + 4.dp)
                    // 已經在這裡留過導覽列的空間：裡面各頁再寫 navigationBarsPadding() 不會再加一次
                    // 內容已經在最頂部時再往下滑：交給介面本身，整個往下收起（和其他彈出畫面一樣）
                    .consumeWindowInsets(androidx.compose.foundation.layout.WindowInsets.navigationBars),
            ) {
                // 和待審核一樣：平常不顯示字，往下拉的時候才浮出「向下滑動關閉／放開即可關閉」
                val density = LocalDensity.current
                var restOffset by remember { mutableFloatStateOf(Float.MAX_VALUE) }
                val curOffset = runCatching { sheetState.requireOffset() }.getOrNull()
                if (curOffset != null && curOffset < restOffset) restOffset = curOffset
                // 沒有手指在拉、介面也停好時：以目前位置當基準（新增內容、鍵盤開關會改變介面高度，不能算成往下拉）
                if (curOffset != null && !fingerOnSheet && sheetState.currentValue == SheetValue.Expanded && sheetState.targetValue == SheetValue.Expanded) restOffset = curOffset
                val pulled = if (curOffset != null && restOffset != Float.MAX_VALUE) curOffset - restOffset else 0f
                val showPull = dragToClose && fingerOnSheet && pulled > with(density) { 24.dp.toPx() } && !isDismissing
                val pastClose = dragToClose && pulled > with(density) { 124.dp.toPx() }
                // 放開的瞬間還要用到「有沒有拉過門檻」，所以只在手指按著時更新
                SideEffect { if (fingerOnSheet) pastCloseRef[0] = pastClose }
                val sheetHaptics = com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics.current
                LaunchedEffect(pastClose) { if (pastClose) sheetHaptics.threshold() }
                // 和待審核一樣：提示顯示在整個畫面的最上方（狀態列下面），不在介面裡、也不佔介面高度
                Spacer(Modifier.fillMaxWidth().height(6.dp))
                val hintTopPx = with(density) { (statusTop + 6.dp).roundToPx() }
                androidx.compose.ui.window.Popup(
                    popupPositionProvider = remember(hintTopPx) {
                        object : androidx.compose.ui.window.PopupPositionProvider {
                            override fun calculatePosition(
                                anchorBounds: androidx.compose.ui.unit.IntRect,
                                windowSize: androidx.compose.ui.unit.IntSize,
                                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                                popupContentSize: androidx.compose.ui.unit.IntSize,
                            ) = androidx.compose.ui.unit.IntOffset((windowSize.width - popupContentSize.width) / 2, hintTopPx)
                        }
                    },
                    properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false),
                ) {
                    CompositionLocalProvider(LocalDensity provides parentDensity) {
                    // 固定大小、只改透明度與縮放：彈出視窗的大小不會變成 0 而看不到
                    val hintAlpha by androidx.compose.animation.core.animateFloatAsState(if (showPull) 1f else 0f, tween(110), label = "pull_hint_a")
                    Box(Modifier.graphicsLayer { alpha = hintAlpha; val sc = 0.9f + 0.1f * hintAlpha; scaleX = sc; scaleY = sc }) {
                        val accent = if (ext.isDark) ext.brandLime else ext.brandForest
                        val onAccent = if (ext.isDark) ext.brandForest else Color.White
                        Surface(
                            shape = CircleShape,
                            color = if (pastClose) accent else (if (ext.isDark) colors.surfaceContainerHigh.copy(alpha = 0.96f) else colors.background.copy(alpha = 0.97f)),
                            border = BorderStroke(0.65.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (ext.isDark) 0.20f else 0.72f), Color.Transparent))),
                            shadowElevation = 8.dp,
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = if (pastClose) onAccent else colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                Text(
                                    if (pastClose) LedgerlyStringsCurrent.releaseToClose else LedgerlyStringsCurrent.pullToClose,
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                                    color = if (pastClose) onAccent else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    }
                }
                CompositionLocalProvider(LocalLiquidGlassContext provides LiquidGlassContext(null)) {
                    content()
                }
            }
        }
        }
    }
}

/**
 * iOS-inspired glass filter capsule replacing Material FilterChip with smooth spring compression,
 * specular border rim, and Taptic toggle feedback.
 */
@Composable
fun GlassFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 13.dp,
    centerText: Boolean = false,
    count: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val fg = if (selected) {
        if (ext.isDark) ext.brandLime else Color.White
    } else {
        colors.onSurfaceVariant
    }
    val badgeBg = if (selected) {
        if (ext.isDark) ext.brandLime.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.22f)
    } else {
        if (ext.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)
    }
    Surface(
        shape = CircleShape,
        color = if (selected) {
            ext.brandForest.copy(alpha = if (ext.isDark) 0.92f else 0.90f)
        } else {
            colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.72f else 0.88f)
        },
        border = if (selected) {
            BorderStroke(0.75.dp, if (ext.isDark) ext.brandLime.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.55f))
        } else {
            BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark))
        },
        modifier = modifier.pressableScale(
            pressedScale = 0.94f,
            shape = CircleShape,
            haptic = HapticStyle.TOGGLE,
            onClick = onClick,
        ),
    ) {
        if (count != null) {
            Row(
                modifier = (if (centerText) Modifier.fillMaxWidth() else Modifier)
                    .padding(horizontal = horizontalPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp, if (centerText) Alignment.CenterHorizontally else Alignment.Start),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                )
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                textAlign = if (centerText) TextAlign.Center else TextAlign.Unspecified,
                maxLines = 1,
                softWrap = false,
                modifier = (if (centerText) Modifier.fillMaxWidth() else Modifier)
                    .padding(horizontal = horizontalPadding, vertical = 7.dp),
            )
        }
    }
}

/** 彈出介面的標題列，和待審核一樣：大標題靠左，右邊可放膠囊或按鈕，下方可加一行說明 */
@Composable
fun SheetTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(bottom = 0.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            trailing()
        }
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

/** 彈出介面裡的一組內容：上面一個小標，下面一張和待審核一樣的玻璃卡片，內距寬鬆 */
@Composable
fun SheetSection(
    label: String? = null,
    modifier: Modifier = Modifier,
    spacing: androidx.compose.ui.unit.Dp = 14.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!label.isNullOrBlank()) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        com.enwei.ledgerly.ui.effects.FrostedGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(spacing),
                content = content,
            )
        }
    }
}

/** 彈出介面的內文：左右 20dp、區塊間 16dp、內容太長可以捲動 */
@Composable
fun ColumnScope.SheetBody(
    modifier: Modifier = Modifier,
    scroll: androidx.compose.foundation.ScrollState = androidx.compose.foundation.rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

/** 刪除前的確認：標題寫要刪的東西，說明寫刪掉後的影響 */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = com.enwei.ledgerly.ui.tr("刪除"),
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    // 和其他介面一樣從下方彈出：提高遮罩與面板不透明度，避免後方選取列或文字透出取消鍵背後
    GlassModalSheet(
        onDismissRequest = onDismiss,
        containerColor = themedPanel(0.86f, 0.92f),
        scrimColor = Color.Black.copy(alpha = if (ext.isDark) 0.56f else 0.32f),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SheetTitle(title = title, subtitle = message)
            if (secondaryLabel != null && onSecondary != null) {
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.Button(
                        onClick = { onConfirm(); onDismiss() },
                        shape = CircleShape,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            text = confirmLabel,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Text(
                                text = com.enwei.ledgerly.ui.tr("取消"),
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        androidx.compose.material3.Button(
                            onClick = { onSecondary(); onDismiss() },
                            shape = CircleShape,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = colors.surfaceContainerHigh,
                                contentColor = colors.onSurface,
                            ),
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Text(
                                text = secondaryLabel,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(
                            text = com.enwei.ledgerly.ui.tr("取消"),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    androidx.compose.material3.Button(
                        onClick = { onConfirm(); onDismiss() },
                        shape = CircleShape,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(
                            text = confirmLabel,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** 彈出視窗、面板的底色：跟著目前主題色調（深色用主題的 surfaceContainer，淺色用 surfaceContainerLow） */
@Composable
fun themedPanel(darkAlpha: Float, lightAlpha: Float): Color {
    val c = MaterialTheme.colorScheme
    return if (LedgerlyTheme.colors.isDark) c.surfaceContainer.copy(alpha = darkAlpha) else c.surfaceContainerLow.copy(alpha = lightAlpha)
}

/**
 * iOS-inspired frosted Liquid Glass AlertDialog with specular rim, background blur, and soft theme alignment.
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val host = LocalGlassModalHost.current
    if (host != null) {
        val kind = GlassPortalKind.AlertDialog(
            title = title,
            text = text,
            confirmButton = confirmButton,
            dismissButton = dismissButton,
        )
        val entry = remember(host) {
            GlassPortalEntry(host.allocId(), onDismissRequest, kind)
        }
        SideEffect {
            entry.onDismissRequest = onDismissRequest
            entry.kind = kind
        }
        DisposableEffect(host, entry) {
            host.entries.add(entry)
            onDispose { host.entries.remove(entry) }
        }
        return
    }
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val rimBrush = remember(ext.isDark, colors.outline) {
        Brush.linearGradient(
            colors = if (ext.isDark) {
                listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.06f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.56f),
                    colors.outline.copy(alpha = 0.28f),
                )
            },
            start = Offset.Zero,
            end = Offset.Infinite,
        )
    }

    val parentDensity = LocalDensity.current
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(LocalDensity provides parentDensity) {
        val dialogView = LocalView.current
        val modalCoordinator = LocalModalBlurCoordinator.current
        DisposableEffect(modalCoordinator) {
            modalCoordinator?.acquire()
            onDispose { modalCoordinator?.release() }
        }
        val dialogBlurPx = with(parentDensity) { 24.dp.roundToPx() }.coerceIn(48, 110)
        val dialogDim = if (ext.isDark) 0.44f else 0.26f
        SideEffect {
            val win = (dialogView.parent as? DialogWindowProvider)?.window
            if (win != null && (win.attributes.blurBehindRadius != dialogBlurPx || win.attributes.dimAmount != dialogDim)) {
                applyWindowBlur(win, dialogBlurPx, dimAmount = dialogDim)
            }
        }
        DisposableEffect(dialogView) {
            onDispose {
                val win = (dialogView.parent as? DialogWindowProvider)?.window
                if (win != null) {
                    applyWindowBlur(win, 0)
                }
            }
        }
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp),
            shape = shape,
            color = themedPanel(0.76f, 0.86f),
            contentColor = colors.onSurface,
            border = BorderStroke(
                0.95.dp,
                rimBrush,
            ),
            shadowElevation = if (ext.isDark) 10.dp else 14.dp,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (title != null) {
                    androidx.compose.material3.ProvideTextStyle(
                        MaterialTheme.typography.headlineSmall.copy(
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    ) {
                        title()
                    }
                }
                if (text != null) {
                    androidx.compose.material3.ProvideTextStyle(
                        MaterialTheme.typography.bodyMedium.copy(
                            color = colors.onSurfaceVariant,
                        ),
                    ) {
                        text()
                    }
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
            }
        }
        }
    }
}

/**
 * Spring-animated frosted segmented control with a sliding glass indicator pill that stretches slightly while gliding.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else colors.surfaceContainerHigh.copy(alpha = 0.78f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f

    val clampedIdx = selectedIndex.coerceIn(0, options.lastIndex)
    val animatedIdx by animateFloatAsState(
        targetValue = clampedIdx.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.56f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "segmented_slide",
    )
    val travelFrac = abs(animatedIdx - animatedIdx.roundToInt()).coerceIn(0f, 0.5f) * 2f

    com.enwei.ledgerly.ui.effects.LiquidGlassSurface(
        shape = CircleShape,
        tint = glassPillTint,
        blurRadius = 14.dp,
        borderHighlightAlpha = glassBorderAlpha,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
        ) {
            val slotWidth = (maxWidth / options.size.coerceAtLeast(1)).coerceAtLeast(24.dp)
            val offsetDp = slotWidth * animatedIdx

            Box(
                modifier = Modifier
                    .offset(x = offsetDp)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + travelFrac * 0.14f
                        scaleY = 1f - travelFrac * 0.09f
                    }
                    .clip(CircleShape)
                    .background(if (ext.isDark) colors.surfaceContainerHigh else Color.White)
                    .border(
                        width = 0.6.dp,
                        brush = glassEdgeBrush(ext.isDark),
                        shape = CircleShape,
                    ),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { idx, label ->
                    val active = idx == clampedIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pressableScale(
                                pressedScale = 0.96f,
                                shape = CircleShape,
                                haptic = HapticStyle.TOGGLE,
                                onClick = { onSelect(idx) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ParticleMorphText(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (active) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
