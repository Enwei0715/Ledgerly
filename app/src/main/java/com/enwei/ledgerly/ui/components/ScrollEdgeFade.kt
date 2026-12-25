package com.enwei.ledgerly.ui.components

import androidx.compose.ui.text.drawText
import androidx.compose.foundation.verticalScroll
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

/**
 * 「往下還有更多」提示：清單還能往下時，底部浮出小標籤（和分類選單的提示同款），剛打開會輕輕點兩下；滑到底就消失。
 * 要接在 verticalEdgeFeather 前面，標籤才不會跟著淡出。
 */
fun Modifier.moreBelowCue(canScrollForward: () -> Boolean): Modifier = composed {
    val ext = LedgerlyTheme.colors
    val colors = MaterialTheme.colorScheme
    val strings = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
    val show = canScrollForward()
    val alpha by animateFloatAsState(if (show) 1f else 0f, tween(200), label = "more_below_alpha")
    val bob = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        kotlinx.coroutines.delay(350)
        repeat(2) {
            bob.animateTo(1f, tween(260))
            bob.animateTo(0f, tween(320))
        }
    }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.copy(color = colors.onSurface)
    val label = strings.tr("往下還有更多", "More below", "下にまだあります")
    val text = remember(label, style) { measurer.measure(label, style, maxLines = 1) }
    val chip = if (ext.isDark) colors.surfaceContainerHighest else colors.surfaceContainerLowest
    val line = colors.onSurface
    drawWithContent {
        drawContent()
        if (alpha <= 0.01f) return@drawWithContent
        val padX = 11.dp.toPx()
        val arrow = 8.dp.toPx()
        val gap = 6.dp.toPx()
        val h = text.size.height + 9.dp.toPx()
        val w = padX * 2 + arrow + gap + text.size.width
        val x = (size.width - w) / 2f
        val y = size.height - h - 3.dp.toPx() + bob.value * 3.dp.toPx()
        val round = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(chip.copy(alpha = 0.97f * alpha), Offset(x, y), Size(w, h), round)
        drawRoundRect(line.copy(alpha = 0.20f * alpha), Offset(x, y), Size(w, h), round, style = androidx.compose.ui.graphics.drawscope.Stroke(0.8.dp.toPx()))
        val ax = x + padX + arrow / 2f
        val ay = y + h / 2f
        val dy = 2.dp.toPx()
        val stroke = 1.6.dp.toPx()
        val cap = androidx.compose.ui.graphics.StrokeCap.Round
        drawLine(line.copy(alpha = alpha), Offset(ax - arrow / 2f, ay - dy), Offset(ax, ay + dy), stroke, cap)
        drawLine(line.copy(alpha = alpha), Offset(ax, ay + dy), Offset(ax + arrow / 2f, ay - dy), stroke, cap)
        drawText(text, topLeft = Offset(x + padX + arrow + gap, y + (h - text.size.height) / 2f), alpha = alpha)
    }
}

/** 彈出畫面裡的長清單：捲動、右側捲軸、邊緣淡出與「下面還有」提示一次給齊 */
fun Modifier.sheetScroll(state: ScrollState? = null, enabled: Boolean = true): Modifier = composed {
    val s = state ?: androidx.compose.foundation.rememberScrollState()
    this
        .verticalScrollbar(s, outset = LocalSheetEdgeInset.current.takeIf { it > 0.dp } ?: 12.dp)
        .moreBelowCue { s.canScrollForward }
        .verticalEdgeFeather(topFade = 10.dp, bottomFade = 34.dp, fadeTop = s.canScrollBackward, fadeBottom = s.canScrollForward)
        .verticalScroll(s, enabled)
}

/** 彈出清單的最高高度：依螢幕高度決定，放得下就整個攤開，不用固定數字硬截 */
@Composable
fun sheetListMaxHeight(fraction: Float = 0.64f): Dp =
    (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * fraction).dp
