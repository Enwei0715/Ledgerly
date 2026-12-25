package com.enwei.ledgerly.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.pressableScale

/**
 * Feathers top and/or bottom scroll boundaries into transparency via DstIn compositing
 * so cards dissolve cleanly beneath headers and above the floating dock without color seams.
 */
fun Modifier.verticalEdgeFeather(
    topFade: Dp = 18.dp,
    bottomFade: Dp = 64.dp,
    fadeTop: Boolean = true,
    fadeBottom: Boolean = true,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (fadeTop && topFade > 0.dp) {
            val h = topFade.toPx().coerceAtMost(size.height * 0.25f)
            if (h > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                        startY = 0f,
                        endY = h,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, h),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
        if (fadeBottom && bottomFade > 0.dp) {
            val h = bottomFade.toPx().coerceAtMost(size.height * 0.30f)
            if (h > 0f) {
                val startY = (size.height - h).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startY = startY,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, startY),
                    size = Size(size.width, h),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }

/**
 * Feathers left and/or right horizontal scroll boundaries into transparency via DstIn compositing
 * so horizontal rows (cards, pills) fade gracefully instead of hard-clipping at the viewport edge.
 */
fun Modifier.horizontalEdgeFeather(
    leftFade: Dp = 0.dp,
    rightFade: Dp = 22.dp,
): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (leftFade > 0.dp) {
            val w = leftFade.toPx().coerceAtMost(size.width * 0.20f)
            if (w > 0f) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black,
                        startX = 0f,
                        endX = w,
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
        if (rightFade > 0.dp) {
            val w = rightFade.toPx().coerceAtMost(size.width * 0.22f)
            if (w > 0f) {
                val startX = (size.width - w).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        0f to Color.Black,
                        1f to Color.Transparent,
                        startX = startX,
                        endX = size.width,
                    ),
                    topLeft = Offset(startX, 0f),
                    size = Size(w, size.height),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
    }

/**
 * Soft non-intercepting top boundary scrim so scrolling content dissolves gently
 * beneath sticky headers and hero cards.
 */
@Composable
fun TopEdgeFadeScrim(
    modifier: Modifier = Modifier,
    height: Dp = 20.dp,
    edgeColor: Color = MaterialTheme.colorScheme.background,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0.0f to edgeColor.copy(alpha = 0.92f),
                    0.45f to edgeColor.copy(alpha = 0.42f),
                    1.0f to Color.Transparent,
                ),
            ),
    )
}

/**
 * Soft non-intercepting bottom boundary scrim so scrolling cards and lists
 * fade cleanly into the lower screen edge / floating dock.
 */
@Composable
fun BottomEdgeFadeScrim(
    modifier: Modifier = Modifier,
    height: Dp = 84.dp,
    edgeColor: Color = MaterialTheme.colorScheme.background,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.48f to edgeColor.copy(alpha = 0.56f),
                    0.82f to edgeColor.copy(alpha = 0.88f),
                    1.0f to edgeColor.copy(alpha = 0.96f),
                ),
            ),
    )
}

/**
 * Shared compact top-bar Liquid Glass pill matching Home's Stats pill (~77px total height,
 * bypassing Material3's 48dp touch-target inflation) so every tab header stays pixel-aligned.
 */
@Composable
fun HeaderGlassPill(
    onClick: () -> Unit,
    tint: Color,
    borderHighlightAlpha: Float,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 11.dp,
    verticalPadding: Dp = 5.dp,
    haptic: HapticStyle = HapticStyle.NONE,
    content: @Composable RowScope.() -> Unit,
) {
    LiquidGlassSurface(
        shape = CircleShape,
        tint = tint,
        blurRadius = 14.dp,
        borderHighlightAlpha = borderHighlightAlpha,
        shadowElevation = 2.dp,
        modifier = modifier.pressableScale(
            pressedScale = 0.94f,
            shape = CircleShape,
            haptic = haptic,
            onClick = onClick,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
            content = content,
        )
    }
}

val LocalSheetEdgeInset = compositionLocalOf { 0.dp }

/**
 * Slim iOS-inspired right-edge scrollbar thumb for LazyColumn / LazyListState.
 * Hugs the physical right screen edge using [LocalSheetEdgeInset] so it never overlaps cards.
 */
fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    endInset: Dp = 1.5.dp,
    verticalInset: Dp = 10.dp,
    outset: Dp? = null,
): Modifier = composed {
    val ext = LedgerlyTheme.colors
    val colors = MaterialTheme.colorScheme
    val sheetOutset = outset ?: LocalSheetEdgeInset.current
    val canScroll = state.canScrollForward || state.canScrollBackward
    val alpha by animateFloatAsState(
        targetValue = when {
            !canScroll -> 0f
            state.isScrollInProgress -> if (ext.isDark) 0.64f else 0.52f
            else -> if (ext.isDark) 0.28f else 0.22f
        },
        animationSpec = tween(durationMillis = if (state.isScrollInProgress) 120 else 420),
        label = "lazy_scrollbar_alpha",
    )
    val thumbColor = colors.onSurfaceVariant
    val sizes = remember(state) { HashMap<Int, Int>() }
    val stableCount = remember(state) { IntArray(1) }

    drawWithContent {
        drawContent()
        if (alpha <= 0.01f) return@drawWithContent
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (totalItems <= 0 || visibleItems.isEmpty()) return@drawWithContent

        // 記住每一列量過的高度：已量過的用實際高度，沒看過的用已知平均估計。
        // 捲過的列越多估計越準，總高度幾乎不變，捲軸長度就不會忽大忽小
        if (totalItems != stableCount[0]) { sizes.clear(); stableCount[0] = totalItems }
        visibleItems.forEach { sizes[it.index] = it.size }
        val gap = layoutInfo.mainAxisItemSpacing
        val knownSum = sizes.values.sum().toFloat()
        val avgItem = (knownSum / sizes.size).coerceAtLeast(1f)
        val total = knownSum + (totalItems - sizes.size) * avgItem + gap * (totalItems - 1).coerceAtLeast(0)
        val viewportPx = (layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset).toFloat().coerceAtLeast(1f)
        val firstIndex = state.firstVisibleItemIndex
        var before = 0f
        for (i in 0 until firstIndex) before += (sizes[i]?.toFloat() ?: avgItem) + gap
        val scrolledPx = before + state.firstVisibleItemScrollOffset
        val viewportH = (size.height - verticalInset.toPx() * 2f).coerceAtLeast(1f)
        val thumbH = ((viewportPx / total.coerceAtLeast(viewportPx + 1f)).coerceIn(0.10f, 0.72f) * viewportH)
            .coerceAtLeast(28.dp.toPx())
        val scrollFraction = when {
            !state.canScrollBackward -> 0f
            !state.canScrollForward -> 1f
            else -> (scrolledPx / (total - viewportPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
        val thumbY = verticalInset.toPx() + scrollFraction * (viewportH - thumbH)
        val wPx = width.toPx()
        val x = size.width + sheetOutset.toPx() - wPx - endInset.toPx()

        drawRoundRect(
            color = thumbColor.copy(alpha = alpha),
            topLeft = Offset(x, thumbY),
            size = Size(wPx, thumbH),
            cornerRadius = CornerRadius(wPx / 2f, wPx / 2f),
        )
    }
}

/**
 * Slim iOS-inspired right-edge scrollbar thumb for ScrollState containers.
 */
fun Modifier.verticalScrollbar(
    state: ScrollState,
    width: Dp = 4.dp,
    endInset: Dp = 1.5.dp,
    verticalInset: Dp = 10.dp,
    outset: Dp? = null,
): Modifier = composed {
    val ext = LedgerlyTheme.colors
    val colors = MaterialTheme.colorScheme
    val sheetOutset = outset ?: LocalSheetEdgeInset.current
    val canScroll = state.maxValue > 0 && state.maxValue < Int.MAX_VALUE
    val alpha by animateFloatAsState(
        targetValue = when {
            !canScroll -> 0f
            state.isScrollInProgress -> if (ext.isDark) 0.64f else 0.52f
            else -> if (ext.isDark) 0.28f else 0.22f
        },
        animationSpec = tween(durationMillis = if (state.isScrollInProgress) 120 else 420),
        label = "scroll_scrollbar_alpha",
    )
    val thumbColor = colors.onSurfaceVariant

    drawWithContent {
        drawContent()
        if (alpha <= 0.01f || !canScroll) return@drawWithContent
        val viewportH = (size.height - verticalInset.toPx() * 2f).coerceAtLeast(1f)
        val totalContentH = viewportH + state.maxValue.toFloat()
        val thumbH = ((viewportH / totalContentH).coerceIn(0.10f, 0.72f) * viewportH)
            .coerceAtLeast(28.dp.toPx())
        val scrollFraction = (state.value.toFloat() / state.maxValue.toFloat()).coerceIn(0f, 1f)
        val thumbY = verticalInset.toPx() + scrollFraction * (viewportH - thumbH)
        val wPx = width.toPx()
        val x = size.width + sheetOutset.toPx() - wPx - endInset.toPx()

        drawRoundRect(
            color = thumbColor.copy(alpha = alpha),
            topLeft = Offset(x, thumbY),
            size = Size(wPx, thumbH),
            cornerRadius = CornerRadius(wPx / 2f, wPx / 2f),
        )
    }
}

/** 固定列後面不顯示滑過去的內容：頂端 [cutPx] 範圍內完全看不到，邊緣淡出。需要接在 verticalEdgeFeather 後面使用 */
fun Modifier.hideBehindPinned(cutPx: androidx.compose.ui.unit.Density.() -> Float): Modifier = drawWithContent {
    drawContent()
    val cut = cutPx()
    if (cut > 0f) {
        val end = cut + 14.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(0f to Color.Transparent, (cut / end) to Color.Transparent, 1f to Color.Black, startY = 0f, endY = end),
            size = Size(size.width, end),
            blendMode = BlendMode.DstIn,
        )
    }
}
