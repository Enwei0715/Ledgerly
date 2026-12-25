package com.enwei.ledgerly.ui.screens

import androidx.compose.ui.layout.layout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.components.FrostedFlowLoadingCard
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.SpoilerText
import com.enwei.ledgerly.ui.components.TransactionRow
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HeroGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    state: LedgerlyUiState,
    onSelectPeriod: (year: Int, month: Int) -> Unit,
    onEditTransaction: (UiTransaction) -> Unit = {},
    onOpenRecurring: () -> Unit = {},
    onQuickAddForDate: (String) -> Unit = {},
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    val ym = remember(state.selectedYear, state.selectedMonth) {
        YearMonth.of(state.selectedYear, state.selectedMonth)
    }
    var selectedDay by remember(state.selectedYear, state.selectedMonth) {
        val today = LocalDate.now()
        mutableIntStateOf(
            if (today.year == state.selectedYear && today.monthValue == state.selectedMonth) today.dayOfMonth else 1,
        )
    }
    var netMode by remember { mutableStateOf(false) }

    val dailyIncome = remember(state.monthTransactions) {
        state.monthTransactions.filter { it.kind == "INCOME" }
            .groupBy { it.dateIso.takeLast(2).toIntOrNull() ?: 0 }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }
    val dailyExpense = remember(state.monthTransactions) {
        state.monthTransactions.filter { it.kind == "EXPENSE" }
            .groupBy { it.dateIso.takeLast(2).toIntOrNull() ?: 0 }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    val selectedIso = remember(state.selectedYear, state.selectedMonth, selectedDay) {
        "%04d-%02d-%02d".format(state.selectedYear, state.selectedMonth, selectedDay)
    }
    val selectedDayTx = remember(state.monthTransactions, selectedIso) {
        state.monthTransactions.filter { it.dateIso == selectedIso }
    }
    val orderedDayTx = remember(selectedDayTx) {
        com.enwei.ledgerly.ui.components.orderAdjacentSplitGroups(selectedDayTx)
    }
    val selectedDayNet = remember(selectedDayTx) {
        selectedDayTx.sumOf {
            when (it.kind) {
                "INCOME" -> it.amount
                "EXPENSE" -> -it.amount
                else -> 0.0
            }
        }
    }
    val today = remember { LocalDate.now() }
    val isSelectedToday = state.selectedYear == today.year &&
        state.selectedMonth == today.monthValue &&
        selectedDay == today.dayOfMonth
    val selectedDayHeading = com.enwei.ledgerly.ui.components.shortDate(selectedIso, strings).let { if (isSelectedToday) "${strings.todayLabel} $it" else it }

    val leadingOffset = ym.atDay(1).dayOfWeek.value % 7 // Sunday = 0
    val daysInMonth = ym.lengthOfMonth()
    val totalCells = ((leadingOffset + daysInMonth + 6) / 7) * 7
    val weekCount = (totalCells / 7).coerceAtLeast(4)

    // Continuous slow paper-shrink scroll-collapse: 0f = full month paper, 1f = compact date card
    val collapseRangePx = with(density) { 260.dp.toPx() }
    var collapseRaw by remember { mutableFloatStateOf(0f) }
    var isCollapseDragging by remember { mutableStateOf(false) }
    var blockPullCloseUntilRelease by remember { mutableStateOf(false) }
    LaunchedEffect(collapseRaw) {
        if (collapseRaw > 0.01f) blockPullCloseUntilRelease = true
    }
    val listState = rememberLazyListState()

    fun settleCalendar(velocityY: Float = 0f) {
        isCollapseDragging = false
        val target = when {
            velocityY < -650f -> 1f
            velocityY > 650f -> 0f
            collapseRaw >= 0.45f -> 1f
            else -> 0f
        }
        if (kotlin.math.abs(collapseRaw - target) > 0.08f) {
            haptics.softImpact()
        }
        collapseRaw = target
    }

    LaunchedEffect(Unit) {
        snapshotFlow { Triple(collapseRaw, isCollapseDragging, listState.isScrollInProgress) }
            .collectLatest { (raw, dragging, scrolling) ->
                if (dragging || scrolling || raw <= 0f || raw >= 1f) return@collectLatest
                kotlinx.coroutines.delay(200)
                collapseRaw = if (raw >= 0.45f) 1f else 0f
            }
    }

    // Allow collapsing smoothly whenever the selected day has transactions (no viewport feedback loop).
    val latestHasTx by rememberUpdatedState(selectedDayTx.isNotEmpty())
    LaunchedEffect(selectedDayTx.isEmpty()) {
        if (selectedDayTx.isEmpty() && collapseRaw > 0.01f) {
            isCollapseDragging = false
            collapseRaw = 0f
        }
    }

    val calendarNestedConnection = remember(collapseRangePx, listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val p = collapseRaw
                if (latestHasTx && available.y < 0f && p < 1f && (p > 0.01f || listState.canScrollForward)) {
                    isCollapseDragging = true
                    val neededPx = (1f - p) * collapseRangePx
                    val consumePx = (-available.y).coerceAtMost(neededPx)
                    collapseRaw = (p + consumePx / collapseRangePx).coerceIn(0f, 1f)
                    return Offset(0f, -consumePx)
                }
                val listAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (available.y > 0f && listAtTop && p > 0f) {
                    isCollapseDragging = true
                    val neededPx = p * collapseRangePx
                    val consumePx = available.y.coerceAtMost(neededPx)
                    collapseRaw = (p - consumePx / collapseRangePx).coerceIn(0f, 1f)
                    return Offset(0f, consumePx)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val p = collapseRaw
                if (available.y > 0f && p > 0f) {
                    isCollapseDragging = true
                    val neededPx = p * collapseRangePx
                    val consumePx = available.y.coerceAtMost(neededPx)
                    collapseRaw = (p - consumePx / collapseRangePx).coerceIn(0f, 1f)
                    return Offset(0f, consumePx)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (collapseRaw in 0.01f..0.99f) {
                    settleCalendar(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (collapseRaw in 0.01f..0.99f) {
                    settleCalendar(available.y)
                }
                return Velocity.Zero
            }
        }
    }

    val collapseProgress by animateFloatAsState(
        targetValue = collapseRaw,
        animationSpec = if (isCollapseDragging) {
            snap()
        } else {
            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "calendar_collapse",
    )
    var periodPickerOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = periodPickerOpen) {
        periodPickerOpen = false
    }

    SheetScaffold(
        title = strings.calendarTitle,
        backdropTitle = state.selectedPeriodLabel,
        backdropMetricLabel = strings.monthlyBalance,
        backdropMetricValue = strings.money(state.monthlyBalance, masked = masked),
        backdropBadge = strings.calendarTitle,
        backLabel = strings.backToLedger,
        isLeftHandMode = state.settings.leftHanded,
        isPushScreen = true,
        showBackButton = true,
        pullToCloseEnabled = collapseRaw <= 0.01f && !blockPullCloseUntilRelease,
        overlayActive = periodPickerOpen,
        onOverlayDismiss = { periodPickerOpen = false },
        onClose = onClose,
        headerExtra = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val periodChevronRot by animateFloatAsState(
                    targetValue = if (periodPickerOpen) 180f else 0f,
                    animationSpec = tween(durationMillis = 220),
                    label = "calendar_period_chevron",
                )
                com.enwei.ledgerly.ui.components.HeaderGlassPill(
                    onClick = { periodPickerOpen = !periodPickerOpen },
                    tint = glassPillTint,
                    borderHighlightAlpha = if (ext.isDark) 0.16f else 0.70f,
                ) {
                    Text(
                        text = state.selectedPeriodLabel,
                        style = MaterialTheme.typography.labelMedium.tabular,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("選擇月份", "Select Month", "月を選択"),
                        tint = accentPrimary,
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer { rotationZ = periodChevronRot },
                    )
                }
                com.enwei.ledgerly.ui.components.HeaderGlassPill(
                    onClick = {
                        haptics.tap()
                        onOpenRecurring()
                    },
                    tint = glassPillTint,
                    borderHighlightAlpha = if (ext.isDark) 0.16f else 0.70f,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = strings.tr("固定收支", "Fixed", "定期"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        },
        overlayContent = {
            com.enwei.ledgerly.ui.components.PeriodPickerDrawer(
                visible = periodPickerOpen,
                year = state.selectedYear,
                selectedMonth = state.selectedMonth,
                onYearChange = { newYear -> onSelectPeriod(newYear, state.selectedMonth) },
                onSelectMonth = { newMonth ->
                    onSelectPeriod(state.selectedYear, newMonth)
                    periodPickerOpen = false
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Final)
                            if (ev.changes.none { it.pressed }) {
                                if (isCollapseDragging && !listState.isScrollInProgress) {
                                    isCollapseDragging = false
                                }
                                if (collapseRaw <= 0.01f) {
                                    blockPullCloseUntilRelease = false
                                }
                            }
                        }
                    }
                }
                .nestedScroll(calendarNestedConnection)
                .pointerInput(collapseRangePx, listState) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tracker = VelocityTracker()
                        tracker.addPointerInputChange(down)
                        var handlingExpand = false
                        val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            if (!change.isConsumed && overSlop > 0f && collapseRaw > 0.01f) {
                                val listAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                                if (listAtTop) {
                                    handlingExpand = true
                                    isCollapseDragging = true
                                    blockPullCloseUntilRelease = true
                                    change.consume()
                                    tracker.addPointerInputChange(change)
                                    collapseRaw = (collapseRaw - overSlop / collapseRangePx).coerceIn(0f, 1f)
                                }
                            }
                        }
                        if (dragStart != null && handlingExpand) {
                            verticalDrag(dragStart.id) { change ->
                                tracker.addPointerInputChange(change)
                                val dy = change.positionChange().y
                                change.consume()
                                collapseRaw = (collapseRaw - dy / collapseRangePx).coerceIn(0f, 1f)
                            }
                            settleCalendar(tracker.calculateVelocity().y)
                        }
                    }
                },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Paper-Shrink Morph: tight, readable calendar cells with clear grid separators
                val fullCalendarHeightDp = (82 + weekCount * 54).dp
                val compactCardHeightDp = 50.dp
                val containerHeight = lerp(fullCalendarHeightDp, compactCardHeightDp, collapseProgress)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(containerHeight)
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { dy ->
                                val p = collapseRaw
                                if (dy < 0f && latestHasTx && p < 1f && (p > 0.01f || listState.canScrollForward)) {
                                    isCollapseDragging = true
                                    collapseRaw = (p - dy / collapseRangePx).coerceIn(0f, 1f)
                                } else if (dy > 0f && p > 0f) {
                                    isCollapseDragging = true
                                    blockPullCloseUntilRelease = true
                                    collapseRaw = (p - dy / collapseRangePx).coerceIn(0f, 1f)
                                }
                            },
                            onDragStopped = { vy ->
                                if (collapseRaw in 0.01f..0.99f) settleCalendar(vy)
                                else isCollapseDragging = false
                            },
                        ),
                ) {
                    if (collapseProgress < 0.72f) {
                        val paperFade = (1f - collapseProgress / 0.42f).coerceIn(0f, 1f)
                        val paperScaleX = 1f - collapseProgress * 0.10f
                        val paperScaleY = 1f - collapseProgress * 0.28f

                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tint = glassCardTint,
                            blurRadius = 20.dp,
                            borderHighlightAlpha = if (ext.isDark) 0.16f else 0.70f,
                            shadowElevation = 0.dp,
                            showGlossyHighlight = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = paperFade
                                    scaleX = paperScaleX
                                    scaleY = paperScaleY
                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 6.dp, end = 2.dp, top = 1.dp, bottom = 1.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // 這個月的合計，跟著右邊的「收支／淨額」切換
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val totals = if (netMode) {
                                            listOf(Triple(strings.tr("本月結餘", "Net", "月の収支"), state.monthlyBalance, colors.onSurface))
                                        } else {
                                            listOf(
                                                Triple(strings.expense, state.monthlyExpense, colors.error),
                                                Triple(strings.income, state.monthlyIncome, ext.success),
                                            )
                                        }
                                        totals.forEach { (label, amount, tint) ->
                                            Column {
                                                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp), color = colors.onSurfaceVariant, maxLines = 1)
                                                SpoilerMoneyText(amount = amount, masked = masked, compact = true, style = MaterialTheme.typography.labelLarge.tabular, color = if (amount == 0.0) colors.onSurfaceVariant else tint)
                                            }
                                        }
                                    }
                                    run {
                                        val modeIdx = if (netMode) 1 else 0
                                        val calBubbleIdx by animateFloatAsState(
                                            targetValue = modeIdx.toFloat(),
                                            animationSpec = spring(
                                                dampingRatio = 0.54f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                            label = "cal_mode_bubble",
                                        )
                                        val calWobble = (kotlin.math.abs(calBubbleIdx - kotlin.math.round(calBubbleIdx)) * 2f).coerceIn(0f, 1f)
                                        val accentPill = if (ext.isDark) ext.brandLime else ext.brandForest
                                        val slotW = 54.dp
                                        val slotH = 26.dp
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(colors.surfaceContainerHighest.copy(alpha = 0.65f))
                                                .border(
                                                    0.5.dp,
                                                    Color.White.copy(alpha = if (ext.isDark) 0.12f else 0.55f),
                                                    CircleShape,
                                                )
                                                .padding(3.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        translationX = (slotW * calBubbleIdx).toPx()
                                                        scaleX = 1f + calWobble * 0.18f
                                                        scaleY = 1f - calWobble * 0.12f
                                                    }
                                                    .size(width = slotW, height = slotH)
                                                    .clip(CircleShape)
                                                    .background(accentPill),
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                listOf(false to strings.inOutMode, true to strings.netLabel).forEach { (mode, label) ->
                                                    val active = netMode == mode
                                                    Box(
                                                        modifier = Modifier
                                                            .size(width = slotW, height = slotH)
                                                            .pressableScale(
                                                                pressedScale = 0.94f,
                                                                shape = CircleShape,
                                                                haptic = HapticStyle.TOGGLE,
                                                                onClick = { netMode = mode },
                                                            ),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = if (active) {
                                                                if (ext.isDark) ext.brandForest else ext.heroCardOnBg
                                                            } else {
                                                                colors.onSurfaceVariant
                                                            },
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Weekday headers (Sun = error red, Sat = secondary teal, matching Stitch)
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    strings.weekdays.forEachIndexed { idx, w ->
                                        val wColor = when (idx) {
                                            0 -> colors.error
                                            6 -> colors.secondary
                                            else -> colors.onSurfaceVariant
                                        }
                                        Text(
                                            text = w,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = wColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }

                                val gridLineColor = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.52f else 0.64f)
                                for (rowStart in 0 until totalCells step 7) {
                                    if (rowStart > 0) {
                                        HorizontalDivider(
                                            color = gridLineColor,
                                            thickness = 0.85.dp,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                                    ) {
                                        for (col in 0..6) {
                                            if (col > 0) {
                                                VerticalDivider(
                                                    modifier = Modifier.fillMaxHeight(),
                                                    thickness = 0.75.dp,
                                                    color = gridLineColor.copy(alpha = (gridLineColor.alpha * 0.86f).coerceAtMost(1f)),
                                                )
                                            }
                                            val dayNum = rowStart + col - leadingOffset + 1
                                            if (dayNum in 1..daysInMonth) {
                                                val selected = dayNum == selectedDay
                                                val inc = dailyIncome[dayNum] ?: 0.0
                                                val exp = dailyExpense[dayNum] ?: 0.0
                                                val net = inc - exp
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(52.dp)
                                                        .pressableScale(
                                                            pressedScale = 0.92f,
                                                            shape = RoundedCornerShape(10.dp),
                                                            haptic = HapticStyle.NONE,
                                                            onClick = { selectedDay = dayNum },
                                                        )
                                                        .background(
                                                            if (selected) accentPrimary.copy(alpha = if (ext.isDark) 0.24f else 0.90f) else Color.Transparent,
                                                        )
                                                        .then(
                                                            if (selected) Modifier.border(0.85.dp, accentPrimary.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                                            else Modifier,
                                                        )
                                                        .padding(top = 3.dp, bottom = 2.dp, start = 1.dp, end = 1.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.Top),
                                                ) {
                                                    val selectedDayFg = if (ext.isDark) colors.onSurface else accentOnPrimary
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.titleSmall.tabular.copy(fontSize = 14.sp, lineHeight = 16.sp),
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = if (selected) selectedDayFg else colors.onSurface,
                                                    )
                                                    if (netMode) {
                                                        if (inc > 0.0 || exp > 0.0) {
                                                            val netColor = if (selected) selectedDayFg else if (net >= 0) ext.success else colors.error
                                                            SpoilerText(
                                                                text = strings.plain(net, signed = true),
                                                                masked = masked,
                                                                style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 9.sp, lineHeight = 10.sp),
                                                                color = netColor,
                                                                minFontSize = 7.sp,
                                                                contentAlignment = Alignment.Center,
                                                                moteColor = netColor.copy(alpha = 0.88f),
                                                            )
                                                        }
                                                    } else {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            if (exp > 0.0) {
                                                                val expColor = if (selected) (if (ext.isDark) Color(0xFFFFB4AB) else Color(0xFFFFD6D1)) else colors.error
                                                                SpoilerText(
                                                                    text = "-${"%,d".format(exp.toInt())}",
                                                                    masked = masked,
                                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
                                                                    color = expColor,
                                                                    minFontSize = 7.sp,
                                                                    contentAlignment = Alignment.Center,
                                                                    moteColor = expColor.copy(alpha = 0.88f),
                                                                )
                                                            }
                                                            if (inc > 0.0) {
                                                                val incColor = if (selected) (if (ext.isDark) ext.brandLime else Color(0xFFD9FFCA)) else ext.success
                                                                SpoilerText(
                                                                    text = "+${inc.toInt()}",
                                                                    masked = masked,
                                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
                                                                    color = incColor,
                                                                    minFontSize = 7.sp,
                                                                    contentAlignment = Alignment.Center,
                                                                    moteColor = incColor.copy(alpha = 0.88f),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            } else {
                                                Box(modifier = Modifier.weight(1f).height(52.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (collapseProgress > 0.42f) {
                        val cardFade = ((collapseProgress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        val cardScale = 0.90f + 0.10f * cardFade

                        FrostedGlassCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .graphicsLayer {
                                    alpha = cardFade
                                    scaleX = cardScale
                                    scaleY = cardScale
                                }
                                .pressableScale(
                                    pressedScale = 0.98f,
                                    shape = RoundedCornerShape(18.dp),
                                    haptic = HapticStyle.TOGGLE,
                                    onClick = { collapseRaw = 0f },
                                ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = if (ext.isDark) ext.brandLime else ext.brandForest,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = selectedDayHeading,
                                        style = MaterialTheme.typography.titleSmall.tabular,
                                        color = colors.onSurface,
                                    )
                                }
                                if (selectedDayTx.isNotEmpty()) {
                                    SpoilerMoneyText(
                                        amount = selectedDayNet,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.labelLarge.tabular,
                                        color = if (selectedDayNet >= 0) ext.success else colors.error,
                                    )
                                } else {
                                    Text(
                                        text = strings.tr("${selectedDayTx.size} 筆", "${selectedDayTx.size} items", "${selectedDayTx.size} 件"),
                                        style = MaterialTheme.typography.labelLarge.tabular,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Ledger (Balanced compact empty card matching side margins, or Scrollbar Transaction List)
            if (!state.isLoaded) {
                FrostedFlowLoadingCard(
                    caption = strings.tr("載入日曆明細中…", "Loading calendar entries…", "カレンダー明細を読み込み中…"),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            } else if (selectedDayTx.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = selectedDayHeading,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.LIGHT_IMPACT,
                                onClick = { onQuickAddForDate(selectedIso) },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.tr("記這天", "Add", "記録"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                )
                            }
                        }
                    }
                    LedgerlyEmptyState(
                        icon = Icons.Rounded.CalendarToday,
                        title = strings.tr("當日尚無紀錄", "No entries on this day", "この日の記録はありません"),
                        description = strings.tr("想補記的話，可以用上方的「記這天」；有金額的日期都能點開看明細。", "Use Add above to fill in this day, or pick a day with an amount.", "上の「記録」から追加できます。金額のある日付を選ぶと明細が見られます。"),
                        shimmerHint = strings.tr("點選其他高亮日期可切換檢視", "Select any marked date above", "印のある日付を選択"),
                        fillHeight = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScrollbar(listState)
                        .verticalEdgeFeather(
                            topFade = 14.dp,
                            bottomFade = 24.dp,
                            fadeTop = listState.canScrollBackward,
                            fadeBottom = listState.canScrollForward,
                        ),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    item {
                        // 月曆收成日期列後，這一行說的是同樣的事，跟著收掉
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .layout { m, cs ->
                                    val pl = m.measure(cs)
                                    val k = 1f - collapseProgress.coerceIn(0f, 1f)
                                    layout(pl.width, (pl.height * k).toInt()) { pl.placeWithLayer(0, 0) { alpha = (k * 2f - 1f).coerceIn(0f, 1f) } }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = selectedDayHeading,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SpoilerMoneyText(
                                    amount = selectedDayNet,
                                    signed = true,
                                    masked = masked,
                                    style = MaterialTheme.typography.bodyMedium.tabular,
                                    color = if (selectedDayNet >= 0) ext.success else colors.error,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                    modifier = Modifier.pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = { onQuickAddForDate(selectedIso) },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = strings.tr("記這天", "Add", "記録"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item(key = "day_card") {
                        com.enwei.ledgerly.ui.effects.FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            tint = glassCardTint,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                                orderedDayTx.forEachIndexed { idx, tx ->
                                    TransactionRow(
                                        tx = tx,
                                        masked = masked,
                                        linkPrev = tx.splitGroupKey.isNotBlank() && idx > 0 && orderedDayTx[idx - 1].splitGroupKey == tx.splitGroupKey,
                                        linkNext = tx.splitGroupKey.isNotBlank() && idx < orderedDayTx.lastIndex && orderedDayTx[idx + 1].splitGroupKey == tx.splitGroupKey,
                                        onClick = { onEditTransaction(tx) },
                                    )
                                    if (idx < orderedDayTx.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 52.dp),
                                            thickness = 0.5.dp,
                                            color = colors.outlineVariant.copy(alpha = 0.42f),
                                        )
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

@Composable
private fun CalTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val tileContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isHighlighted) ext.brandLime else colors.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.tabular,
                color = valueColor,
                maxLines = 1,
            )
        }
    }

    if (isHighlighted) {
        HeroGlassCard(
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 4.dp,
            modifier = modifier,
        ) {
            tileContent()
        }
    } else {
        FrostedGlassCard(
            shape = RoundedCornerShape(16.dp),
            modifier = modifier,
        ) {
            tileContent()
        }
    }
}
