package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import kotlinx.coroutines.launch

// 分類膠囊（主分類一列、子分類三欄格）：選分類與編輯共用；記一筆和設定的類別管理都用這個

/** 清單下面還有內容時，浮在底部的小提示（不佔版面，捲到底自動消失） */
@Composable
internal fun MoreBelowHint(visible: Boolean, text: String, modifier: Modifier = Modifier) {
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(180), label = "more_below")
    if (a <= 0.01f) return
    val ext = com.enwei.ledgerly.ui.theme.LocalLedgerlyColors.current
    Surface(
        shape = CircleShape,
        color = (if (ext.isDark) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLowest).copy(alpha = 0.97f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        shadowElevation = 2.dp,
        modifier = modifier.padding(bottom = 2.dp).graphicsLayer { alpha = a },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}


/** 分類編輯用的一顆膠囊：key 唯一；id 為 null 表示不是真的分類（例如「全部」），不能選取或拖曳 */
internal data class EditChip(val key: String, val id: Long?, val label: String)

/**
 * 像手機桌面那樣編輯分類：長按進入編輯並選取，按住不放直接拖曳換位置，編輯中點一下可加選／取消。
 * grid = false 為一列可左右滑的主分類；grid = true 為三欄子分類格（超過 [maxGridRows] 排可上下滑，底部提示還有幾個）。
 * 版面和平常選分類時一樣，編輯時只是多了勾選圈與輕微晃動。
 */
@Composable
internal fun ReorderableChips(
    items: List<EditChip>,
    editMode: Boolean,
    selected: Set<Long>,
    grid: Boolean,
    activeKey: String?,
    accent: Color,
    onAccent: Color,
    fg: Color,
    pillTint: Color,
    rim: androidx.compose.ui.graphics.Brush,
    moreText: (Int) -> String,
    onTap: (EditChip) -> Unit,
    onLongPress: (EditChip) -> Unit,
    onReorder: (List<EditChip>) -> Unit,
    onDropNoMove: (EditChip) -> Unit,
    onMoved: (EditChip) -> Unit,
    modifier: Modifier = Modifier,
    maxGridRows: Int = 3,
) {
    val haptics = LocalLedgerlyHaptics.current
    val errorColor = MaterialTheme.colorScheme.error
    // 以內容（key＋名稱）判斷要不要重設順序：上層每次重畫都會產生新的 List，
    // 若用 List 本身當 key，拖曳中的換位會立刻被重設回去，造成一直換、一直震動
    // 同一個 State 物件一直沿用（手勢裡抓的是它），內容變了才把新順序寫進去；
    // 若每次換新的 State，第一次拖完後手勢還在改舊的那份，之後怎麼拖都沒反應
    val itemsSig = items.map { it.key to it.label }
    var order by remember { mutableStateOf(items) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(itemsSig) { if (dragKey == null) order = items }
    val rects = remember { androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var startOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    val rowScroll = rememberScrollState()
    val gridScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // 可見範圍：拖曳中的那顆不會被拖出去而被截掉；碰到邊緣時清單自己捲動
    var container by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val latestTap by rememberUpdatedState(onTap)
    val latestLong by rememberUpdatedState(onLongPress)
    val latestReorder by rememberUpdatedState(onReorder)
    val latestNoMove by rememberUpdatedState(onDropNoMove)
    val latestMoved by rememberUpdatedState(onMoved)
    val wobble by rememberInfiniteTransition(label = "cat_wobble").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(140, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Reverse),
        label = "cat_wobble_v",
    )

    @Composable
    fun Chip(c: EditChip, idx: Int, chipModifier: Modifier) {
        val isDrag = dragKey == c.key
        val sel = c.id != null && c.id in selected
        val active = c.key == activeKey
        val lift by animateFloatAsState(if (isDrag) 1.05f else 1f, spring(dampingRatio = 0.7f), label = "chip_lift")
        // 外層 Box 只負責「格位」：量位置、收手勢，不做任何位移縮放，量到的永遠是沒拖動時的位置
        Box(
            modifier = chipModifier
                .zIndex(if (isDrag) 1f else 0f)
                .onGloballyPositioned { lc ->
                    val r = lc.boundsInRoot()
                    val old = rects[c.key]
                    rects[c.key] = r
                    // 被拖的那顆換到新格位：把位移扣回來，畫面上仍停在手指下
                    if (c.key == dragKey && old != null && old.topLeft != r.topLeft) {
                        dragOffset -= (r.topLeft - old.topLeft)
                    }
                }
                .pointerInput(c.key) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        // 0 = 點一下；1 = 滑動（交給外層捲動）；null = 長按
                        val result = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            var r = 1
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id }
                                if (ch == null) { r = 1; break }
                                if (!ch.pressed) { r = if (ch.isConsumed) 1 else 0; if (r == 0) ch.consume(); break }
                                if (ch.isConsumed || (ch.position - down.position).getDistance() > slop) { r = 1; break }
                            }
                            r
                        }
                        when (result) {
                            0 -> latestTap(c)
                            1 -> Unit
                            else -> {
                                if (c.id == null) return@awaitEachGesture
                                haptics.selection()
                                latestLong(c)
                                dragKey = c.key
                                dragOffset = Offset.Zero
                                startOrder = order.map { it.key }
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    val d = ch.positionChange()
                                    ch.consume()
                                    if (d == Offset.Zero) continue
                                    val r = rects[c.key] ?: continue
                                    val want = dragOffset + Offset(d.x, if (grid) d.y else 0f)
                                    if (container != androidx.compose.ui.geometry.Rect.Zero) {
                                        val minX = container.left - r.left
                                        val maxX = container.right - r.right
                                        val minY = if (grid) container.top - r.top else 0f
                                        val maxY = if (grid) container.bottom - r.bottom else 0f
                                        dragOffset = Offset(want.x.coerceIn(minOf(minX, maxX), maxOf(minX, maxX)), want.y.coerceIn(minOf(minY, maxY), maxOf(minY, maxY)))
                                        // 拖到邊緣：把清單往那邊捲（換位時位移會自動補回，手指下的那顆不跳）
                                        val sc = if (grid) gridScroll else rowScroll
                                        val push = if (grid) {
                                            when { want.y > maxY && d.y > 0 -> 14f; want.y < minY && d.y < 0 -> -14f; else -> 0f }
                                        } else {
                                            when { want.x >= maxX - 1f && d.x > 0 -> 16f; want.x <= minX + 1f && d.x < 0 -> -16f; else -> 0f }
                                        }
                                        if (push != 0f) scope.launch { sc.scrollTo((sc.value + push.toInt()).coerceIn(0, sc.maxValue)) }
                                    } else {
                                        dragOffset = want
                                    }
                                    val center = r.center + dragOffset
                                    // 只有手指離目標的中心比離自己現在的位置更近時才換位：
                                    // 寬窄不同的兩顆（例如「便利商店」和「交通」）不會來回一直換、一直震動
                                    val ownDist = (center - r.center).getDistance()
                                    val target = order.firstOrNull { o ->
                                        val tr = rects[o.key]
                                        o.key != c.key && o.id != null && tr != null && tr.contains(center) &&
                                            (center - tr.center).getDistance() < ownDist
                                    }
                                    if (target != null) {
                                        val from = order.indexOfFirst { it.key == c.key }
                                        val to = order.indexOf(target)
                                        if (from >= 0 && to >= 0) {
                                            order = order.toMutableList().apply { add(to, removeAt(from)) }
                                            haptics.selection()
                                        }
                                    }
                                }
                                val moved = order.map { it.key } != startOrder
                                dragKey = null
                                dragOffset = Offset.Zero
                                if (moved) {
                                    latestReorder(order)
                                    latestMoved(c)
                                } else {
                                    latestNoMove(c)
                                }
                            }
                        }
                    }
                },
        ) {
        Surface(
            shape = if (grid) RoundedCornerShape(14.dp) else CircleShape,
            color = when {
                sel -> errorColor.copy(alpha = 0.16f)
                active && !editMode -> accent
                else -> pillTint
            },
            border = when {
                sel -> BorderStroke(1.dp, errorColor.copy(alpha = 0.65f))
                active && !editMode -> null
                active -> BorderStroke(1.dp, accent.copy(alpha = 0.75f))
                else -> BorderStroke(0.6.dp, rim)
            },
            shadowElevation = if (isDrag) 8.dp else 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isDrag) {
                        translationX = dragOffset.x
                        translationY = dragOffset.y
                    }
                    scaleX = lift
                    scaleY = lift
                    rotationZ = if (editMode && !isDrag && c.id != null) wobble * (if (idx % 2 == 0) 1.1f else -1.1f) else 0f
                },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (grid) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                // 選取只用顏色表示（紅色底與框），不加圖示：長按進入編輯時膠囊寬度不變，手指下的那顆不會跑掉
                val labelColor = if (active && !editMode) onAccent else fg
                if (grid) {
                    FitText(
                        text = c.label + if (active && !editMode) " ✓" else "",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                    )
                } else {
                    Text(
                        text = c.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                    )
                }
            }
        }
        }
    }

    if (!grid) {
        // 和原本一樣：左右邊緣淡出，還能滑的那一側有箭頭（點了也會往那邊捲）
        Box(modifier.fillMaxWidth().onGloballyPositioned { container = it.boundsInRoot() }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalEdgeFeather(
                        leftFade = if (rowScroll.canScrollBackward) 22.dp else 0.dp,
                        rightFade = if (rowScroll.canScrollForward) 34.dp else 0.dp,
                    )
                    .horizontalScroll(rowScroll, enabled = dragKey == null)
                    // 左右留空間讓拖起來的膠囊不被截到；上下只留一點（放大 1.05 倍只多約 1dp），不撐開和上下的間距
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                order.forEachIndexed { i, c -> key(c.key) { Chip(c, i, Modifier.height(38.dp)) } }
            }
            val arrowTint = fg.copy(alpha = 0.75f)
            androidx.compose.animation.AnimatedVisibility(rowScroll.canScrollForward, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.CenterEnd)) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = arrowTint,
                    modifier = Modifier.size(22.dp).clip(CircleShape).background(fg.copy(alpha = 0.10f))
                        .clickable { scope.launch { rowScroll.animateScrollTo(rowScroll.value + (rowScroll.viewportSize * 0.6f).toInt()) } },
                )
            }
            androidx.compose.animation.AnimatedVisibility(rowScroll.canScrollBackward, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = arrowTint,
                    modifier = Modifier.size(22.dp).clip(CircleShape).background(fg.copy(alpha = 0.10f))
                        .clickable { scope.launch { rowScroll.animateScrollTo(rowScroll.value - (rowScroll.viewportSize * 0.6f).toInt()) } },
                )
            }
        }
        return
    }

    val gap = 8.dp
    val cellH = 46.dp
    val density = LocalDensity.current
    val rowPx = with(density) { (cellH + gap).toPx() }
    val rows = ((order.size + 2) / 3).coerceAtLeast(1)
    val maxH = cellH * maxGridRows + gap * (maxGridRows - 1)
    val hidden by remember(order) {
        androidx.compose.runtime.derivedStateOf {
            if (!gridScroll.canScrollForward) 0
            else {
                val shownRows = ((gridScroll.value + gridScroll.viewportSize + with(density) { gap.toPx() }) / rowPx).toInt()
                (order.size - shownRows * 3).coerceAtLeast(0)
            }
        }
    }
    Box(modifier.fillMaxWidth().onGloballyPositioned { container = it.boundsInRoot() }) {
        androidx.compose.ui.layout.Layout(
            content = { order.forEachIndexed { i, c -> key(c.key) { Chip(c, i, Modifier) } } },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxH)
                .verticalEdgeFeather(
                    topFade = 10.dp,
                    bottomFade = 26.dp,
                    fadeTop = gridScroll.canScrollBackward,
                    fadeBottom = gridScroll.canScrollForward,
                )
                .verticalScroll(gridScroll, enabled = dragKey == null)
                .padding(4.dp),
        ) { measurables, constraints ->
            val gapPx = gap.roundToPx()
            val cellW = ((constraints.maxWidth - gapPx * 2) / 3).coerceAtLeast(0)
            val cellHPx = cellH.roundToPx()
            val placeables = measurables.map { it.measure(androidx.compose.ui.unit.Constraints.fixed(cellW, cellHPx)) }
            val totalH = rows * cellHPx + (rows - 1) * gapPx + if (rows > maxGridRows) gapPx * 3 else 0
            layout(constraints.maxWidth, totalH) {
                placeables.forEachIndexed { i, p ->
                    p.place((i % 3) * (cellW + gapPx), (i / 3) * (cellHPx + gapPx))
                }
            }
        }
        MoreBelowHint(
            visible = gridScroll.canScrollForward,
            text = moreText(hidden),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
