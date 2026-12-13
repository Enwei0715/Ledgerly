package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.ui.effects.LedgerlyMotion
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PrimaryTab(val route: String) {
    LEDGER("ledger"),
    ASSETS("assets"),
    STOCKS("stocks"),
}

private data class DockTabSpec(
    val tab: PrimaryTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
fun FloatingNavDock(
    currentTab: PrimaryTab,
    isLeftHandMode: Boolean,
    onSelectTab: (PrimaryTab) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier,
    showStocksTab: Boolean = true,
    pagerPosition: Float? = null,
    onAnchorBounds: (String, Rect) -> Unit = { _, _ -> },
    onQuickAddMode: (String) -> Unit = { onQuickAdd() },
    onRadialStateChange: (active: Boolean, hoveredIndex: Int) -> Unit = { _, _ -> },
    radialActive: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val ext = LedgerlyTheme.colors

    val tabs = remember(showStocksTab, strings) {
        buildList {
            add(DockTabSpec(PrimaryTab.LEDGER, strings.navLedger, Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong))
            add(DockTabSpec(PrimaryTab.ASSETS, strings.navAssets, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet))
            if (showStocksTab) {
                add(DockTabSpec(PrimaryTab.STOCKS, strings.navStocks, Icons.AutoMirrored.Rounded.ShowChart, Icons.AutoMirrored.Outlined.ShowChart))
            }
        }
    }

    val currentIdx = tabs.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)
    var lastHapticTabIdx by remember { mutableIntStateOf(currentIdx) }
    LaunchedEffect(pagerPosition) {
        val settledIdx = pagerPosition?.roundToInt()
        if (settledIdx != null && settledIdx != lastHapticTabIdx) {
            lastHapticTabIdx = settledIdx
            haptics.glide()
        }
    }
    // Spring-backed bubble index when not actively dragging, or live-coupled to pagerPosition when swiping
    val animatedIndex by animateFloatAsState(
        targetValue = (pagerPosition ?: currentIdx.toFloat()).coerceIn(0f, (tabs.size - 1).coerceAtLeast(0).toFloat()),
        animationSpec = if (pagerPosition != null && abs(pagerPosition - pagerPosition.roundToInt()) > 0.005f) {
            spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "dock_bubble_position",
    )

    // Wobble deformation: peaks mid-flight between integer slots and softly wobbles as spring settles
    val travelFrac = abs(animatedIndex - animatedIndex.roundToInt())
    val targetDelta = abs(animatedIndex - currentIdx.toFloat()).coerceIn(0f, 1.5f)
    val wobbleEnergy = (sin((travelFrac * 2f).coerceIn(0f, 1f) * PI).toFloat() * 0.75f + targetDelta * 0.35f).coerceIn(0f, 1f)
    val bubbleScaleX = 1f + wobbleEnergy * 0.22f
    val bubbleScaleY = 1f - wobbleEnergy * 0.14f

    val navHideProgress by animateFloatAsState(
        targetValue = if (radialActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "nav_pill_radial_hide",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        val hPad = adaptiveHorizontalPadding(maxWidth)
        val compact = maxWidth < 360.dp
        val density = LocalDensity.current

        Row(
            modifier = Modifier
                .widthIn(max = if (tabs.size <= 2) 340.dp else 440.dp)
                .fillMaxWidth()
                .padding(horizontal = hPad + 8.dp, vertical = if (compact) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isPureGlass = ext.brandLime == Color(0xFFE8ECEF)
            val dockGlassTint = if (isPureGlass) {
                Color.White.copy(alpha = if (ext.isDark) 0.11f else 0.58f)
            } else if (ext.isDark) {
                Color(0xFF1F2421).copy(alpha = 0.44f)
            } else {
                Color(0xFFF6F8F6).copy(alpha = 0.56f)
            }
            val dockRimBrush = remember(ext.isDark, isPureGlass) {
                if (ext.isDark) {
                    Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = if (isPureGlass) 0.14f else 0.12f),
                        0.18f to Color.White.copy(alpha = 0.04f),
                        0.82f to Color.White.copy(alpha = 0.04f),
                        1.00f to Color.White.copy(alpha = if (isPureGlass) 0.22f else 0.19f),
                    )
                } else {
                    Brush.verticalGradient(
                        0.00f to Color.White.copy(alpha = 0.48f),
                        0.18f to Color.White.copy(alpha = 0.18f),
                        0.82f to Color.White.copy(alpha = 0.18f),
                        1.00f to Color.White.copy(alpha = 0.68f),
                    )
                }
            }
            val innerTopSheen = remember(ext.isDark) {
                Brush.verticalGradient(
                    0.00f to Color.White.copy(alpha = if (ext.isDark) 0.025f else 0.10f),
                    0.07f to Color.Transparent,
                    0.86f to Color.Transparent,
                    1.00f to Color.White.copy(alpha = if (ext.isDark) 0.08f else 0.24f),
                )
            }

            if (isLeftHandMode) {
                QuickAddSquircleFab(
                    dockGlassTint = dockGlassTint,
                    dockRimBrush = dockRimBrush,
                    innerTopSheen = innerTopSheen,
                    isLeftHandMode = true,
                    onClick = onQuickAdd,
                    onModeSelect = onQuickAddMode,
                    onRadialStateChange = onRadialStateChange,
                    modifier = Modifier.onGloballyPositioned { onAnchorBounds("dock_quickadd", it.boundsInRoot()) },
                )
            }

            LiquidGlassSurface(
                shape = CircleShape,
                tint = dockGlassTint,
                blurRadius = 26.dp,
                borderOverride = BorderStroke(0.8.dp, dockRimBrush),
                shadowElevation = 10.dp,
                showGlossyHighlight = false,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        val h = navHideProgress.coerceIn(0f, 1f)
                        alpha = (1f - h).coerceIn(0f, 1f)
                        val s = 1f - 0.05f * h
                        scaleX = s
                        scaleY = s
                        translationY = 12.dp.toPx() * h
                    }
                    .testTag("floating_nav_bar"),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(innerTopSheen),
                    )
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                    ) {
                        val slotSpacing = 4.dp
                        val totalSpacing = slotSpacing * (tabs.size - 1).coerceAtLeast(0)
                        val slotWidth = ((maxWidth - totalSpacing) / tabs.size.coerceAtLeast(1)).coerceAtLeast(32.dp)
                        val stepPx = with(density) { (slotWidth + slotSpacing).toPx() }
                        val offsetPx = (animatedIndex * stepPx).roundToInt()

                        // Luminous sliding wobbling pill harmonized with ColorOS glass dock
                        val activePillBg = if (ext.isDark) ext.brandLime else ext.brandForest
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(offsetPx, 0) }
                                .width(slotWidth)
                                .height(44.dp)
                                .graphicsLayer {
                                    scaleX = bubbleScaleX
                                    scaleY = bubbleScaleY
                                }
                                .clip(CircleShape)
                                .background(activePillBg)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.White.copy(alpha = if (ext.isDark) 0.22f else 0.18f),
                                        0.6f to Color.Transparent,
                                    ),
                                )
                                .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(slotSpacing),
                        ) {
                            tabs.forEach { spec ->
                                val selected = currentTab == spec.tab
                                val anchorId = when (spec.tab) {
                                    PrimaryTab.LEDGER -> "dock_ledger"
                                    PrimaryTab.ASSETS -> "dock_assets"
                                    PrimaryTab.STOCKS -> "dock_stocks"
                                }
                                DockNavItem(
                                    tab = spec.tab,
                                    label = spec.label,
                                    selectedIcon = spec.selectedIcon,
                                    unselectedIcon = spec.unselectedIcon,
                                    selected = selected,
                                    onClick = {
                                        if (!selected) haptics.toggle()
                                        onSelectTab(spec.tab)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .onGloballyPositioned { onAnchorBounds(anchorId, it.boundsInRoot()) },
                                )
                            }
                        }
                    }
                }
            }

            if (!isLeftHandMode) {
                QuickAddSquircleFab(
                    dockGlassTint = dockGlassTint,
                    dockRimBrush = dockRimBrush,
                    innerTopSheen = innerTopSheen,
                    isLeftHandMode = false,
                    onClick = onQuickAdd,
                    onModeSelect = onQuickAddMode,
                    onRadialStateChange = onRadialStateChange,
                    modifier = Modifier.onGloballyPositioned { onAnchorBounds("dock_quickadd", it.boundsInRoot()) },
                )
            }
        }
    }
}

@Composable
private fun DockNavItem(
    tab: PrimaryTab,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else if (selected) 1.05f else 1f,
        animationSpec = if (selected) LedgerlyMotion.bouncySpring() else LedgerlyMotion.pressSpring(),
        label = "nav_item_scale",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            if (ext.isDark) ext.brandForest else Color.White
        } else {
            colors.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "nav_tab_fg",
    )

    Column(
        modifier = modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag("nav_tab_${tab.route}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class RadialQuickMode(
    val key: String,
    val labelZh: String,
    val labelEn: String,
    val icon: ImageVector,
)

private val radialQuickModes = listOf(
    RadialQuickMode("Expense", "支出", "Expense", Icons.Rounded.ArrowUpward),
    RadialQuickMode("Income", "收入", "Income", Icons.Rounded.ArrowDownward),
    RadialQuickMode("Transfer", "轉帳", "Transfer", Icons.Rounded.SwapHoriz),
    RadialQuickMode("IOU", "借貸", "IOU", Icons.Rounded.Group),
)

private fun radialArcOffsetsPx(radiusPx: Float, isLeftHandMode: Boolean): List<Offset> {
    val anglesDeg = if (isLeftHandMode) {
        listOf(0.0, 31.0, 62.0, 93.0)
    } else {
        listOf(180.0, 149.0, 118.0, 87.0)
    }
    return anglesDeg.map { deg ->
        val rad = Math.toRadians(deg)
        Offset(
            x = (cos(rad) * radiusPx).toFloat(),
            y = (-sin(rad) * radiusPx).toFloat(),
        )
    }
}

@Composable
private fun QuickAddSquircleFab(
    dockGlassTint: Color,
    dockRimBrush: Brush,
    innerTopSheen: Brush,
    isLeftHandMode: Boolean,
    onClick: () -> Unit,
    onModeSelect: (String) -> Unit,
    onRadialStateChange: (active: Boolean, hoveredIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val density = LocalDensity.current
    var isPressed by remember { mutableIntStateOf(0) }
    var radialTriggered by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (radialTriggered > 0) 0.94f else if (isPressed > 0) 0.90f else 1f,
        animationSpec = LedgerlyMotion.bouncySpring(),
        label = "fab_scale",
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (radialTriggered > 0 || isPressed > 0) 45f else 0f,
        animationSpec = LedgerlyMotion.bouncySpring(),
        label = "fab_plus_rotation",
    )

    val radiusPx = with(density) { 132.dp.toPx() }
    val snapDistPx = with(density) { 46.dp.toPx() }
    val hitBubbleMaxDistPx = with(density) { 68.dp.toPx() }
    val arcOffsets = remember(radiusPx, isLeftHandMode) { radialArcOffsetsPx(radiusPx, isLeftHandMode) }

    LiquidGlassSurface(
        shape = CircleShape,
        tint = dockGlassTint,
        blurRadius = 26.dp,
        shadowElevation = 10.dp,
        borderOverride = BorderStroke(1.dp, dockRimBrush),
        showGlossyHighlight = false,
        modifier = modifier
            .size(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .pointerInput(isLeftHandMode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = 1
                    radialTriggered = 0
                    val fabCenter = Offset(size.width / 2f, size.height / 2f)

                    val quickUp = withTimeoutOrNull(240L) {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Main)
                            val pt = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                            if (pt == null || !pt.pressed) {
                                return@withTimeoutOrNull true
                            }
                            if (hypot((pt.position.x - down.position.x).toDouble(), (pt.position.y - down.position.y).toDouble()) > viewConfiguration.touchSlop * 1.5f) {
                                return@withTimeoutOrNull false
                            }
                        }
                        @Suppress("UNREACHABLE_CODE")
                        false
                    }

                    if (quickUp == true) {
                        isPressed = 0
                        haptics.softImpact()
                        onClick()
                        return@awaitEachGesture
                    }

                    radialTriggered = 1
                    haptics.confirm()
                    var hovered = -1
                    onRadialStateChange(true, -1)

                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Main)
                        val pt = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                        if (pt == null || !pt.pressed) {
                            break
                        }
                        pt.consume()
                        val delta = pt.position - fabCenter
                        val distFromFab = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                        val nextHover = if (distFromFab >= snapDistPx) {
                            var bestIdx = -1
                            var bestD = Float.MAX_VALUE
                            arcOffsets.forEachIndexed { idx, target ->
                                val d = hypot((delta.x - target.x).toDouble(), (delta.y - target.y).toDouble()).toFloat()
                                if (d < bestD) {
                                    bestD = d
                                    bestIdx = idx
                                }
                            }
                            if (bestD <= hitBubbleMaxDistPx) bestIdx else -1
                        } else {
                            -1
                        }
                        if (nextHover != hovered) {
                            hovered = nextHover
                            if (hovered >= 0) haptics.selection()
                            onRadialStateChange(true, hovered)
                        }
                    }

                    isPressed = 0
                    radialTriggered = 0
                    onRadialStateChange(false, -1)
                    if (hovered in radialQuickModes.indices) {
                        haptics.confirm()
                        onModeSelect(radialQuickModes[hovered].key)
                    }
                }
            }
            .testTag("quick_add_fab"),
    ) {
        Box(
            modifier = Modifier.size(52.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle matte frosted veil to match the refined squircle glass feel
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.White.copy(alpha = if (ext.isDark) 0.045f else 0.14f)),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(innerTopSheen),
            )
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = strings.quickAdd,
                tint = if (ext.isDark) ext.brandLime else colors.primary,
                modifier = Modifier
                    .size(23.dp)
                    .graphicsLayer { rotationZ = iconRotation },
            )
        }
    }
}

@Composable
fun QuickAddRadialMenuOverlay(
    fabBounds: Rect?,
    isLeftHandMode: Boolean,
    active: Boolean,
    hoveredIndex: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val isZh = strings.locale.name.startsWith("ZH")
    val density = LocalDensity.current
    val radiusPx = with(density) { 132.dp.toPx() }
    val arcOffsets = remember(radiusPx, isLeftHandMode) { radialArcOffsetsPx(radiusPx, isLeftHandMode) }

    AnimatedVisibility(
        visible = active && fabBounds != null,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(150)),
        modifier = modifier.fillMaxSize(),
    ) {
        val center = fabBounds?.center ?: Offset.Zero
        val accent = if (ext.isDark) ext.brandLime else ext.brandForest
        val onAccent = if (ext.isDark) ext.brandForest else Color.White

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
        ) {
            val bubbleSizeDp = 58.dp
            val halfBubblePx = with(density) { (bubbleSizeDp / 2).toPx() }

            radialQuickModes.forEachIndexed { idx, item ->
                val isHovered = hoveredIndex == idx
                val hasHover = hoveredIndex >= 0
                val fanProgress by animateFloatAsState(
                    targetValue = if (active) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.66f,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "radial_fan_$idx",
                )
                val itemScale by animateFloatAsState(
                    targetValue = when {
                        isHovered -> 1.26f
                        hasHover -> 0.90f
                        else -> 1.0f
                    },
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "radial_item_scale_$idx",
                )
                val targetOff = arcOffsets[idx]
                val cx = center.x + targetOff.x * fanProgress
                val cy = center.y + targetOff.y * fanProgress

                LiquidGlassSurface(
                    shape = CircleShape,
                    tint = if (isHovered) {
                        accent.copy(alpha = 0.95f)
                    } else if (ext.isDark) {
                        Color(0xFF1C2024).copy(alpha = 0.72f)
                    } else {
                        Color.White.copy(alpha = 0.80f)
                    },
                    blurRadius = 22.dp,
                    borderOverride = BorderStroke(
                        width = if (isHovered) 1.4.dp else 0.9.dp,
                        color = if (isHovered) {
                            Color.White.copy(alpha = 0.85f)
                        } else {
                            Color.White.copy(alpha = if (ext.isDark) 0.24f else 0.86f)
                        },
                    ),
                    shadowElevation = if (isHovered) 14.dp else 8.dp,
                    showGlossyHighlight = false,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (cx - halfBubblePx).roundToInt(),
                                y = (cy - halfBubblePx).roundToInt(),
                            )
                        }
                        .size(bubbleSizeDp)
                        .graphicsLayer {
                            scaleX = itemScale * fanProgress.coerceAtLeast(0.01f)
                            scaleY = itemScale * fanProgress.coerceAtLeast(0.01f)
                            alpha = fanProgress.coerceIn(0f, 1f)
                        },
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = if (isZh) item.labelZh else item.labelEn,
                            tint = if (isHovered) onAccent else accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isZh) item.labelZh else item.labelEn,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isHovered) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = if (isHovered) onAccent else colors.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
