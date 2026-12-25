package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.sheetScroll
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.heightIn

import androidx.compose.material.icons.rounded.Close
import com.enwei.ledgerly.ui.components.iconForKey
import com.enwei.ledgerly.ui.components.themedPanel
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category

import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton

import androidx.compose.foundation.layout.statusBarsPadding

import com.enwei.ledgerly.ui.components.FitText
import com.enwei.ledgerly.ui.components.displayTitle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.components.AnimatedMoneyText
import com.enwei.ledgerly.ui.components.BottomEdgeFadeScrim
import com.enwei.ledgerly.ui.components.FrostedFlowLoadingCard
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.PeriodPickerDrawer
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.SpoilerText
import com.enwei.ledgerly.ui.components.TransactionRow
import com.enwei.ledgerly.ui.components.adaptiveHorizontalPadding
import com.enwei.ledgerly.ui.components.bottomDockClearance
import com.enwei.ledgerly.ui.components.topSafeBarPadding
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.LocalLiquidGlassContext
import com.enwei.ledgerly.ui.effects.ambientGlassCanvas
import com.enwei.ledgerly.ui.effects.gestureFocusBlur
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStrings
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerHomeScreen(
    state: LedgerlyUiState,
    /** 帳本是目前看到的頁面、上面沒有開其他畫面 */
    isForeground: Boolean = true,
    /** 帳本是目前那一頁（不管上面有沒有開其他畫面） */
    isPageActive: Boolean = true,
    onSelectPeriod: (Int, Int) -> Unit,
    onTogglePrivacyMask: () -> Unit,
    onQuickAdd: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSplit: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenFilter: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onSaveMonthlyBudget: (Long) -> Unit = {},
    onDeleteTransaction: (UiTransaction) -> Unit,
    onDeleteSplitGroup: (UiTransaction) -> Unit = onDeleteTransaction,
    onEditTransaction: (UiTransaction) -> Unit = {},
    onDeleteMany: (List<UiTransaction>, Boolean) -> Unit = { _, _ -> },
    onMakeRecurring: (UiTransaction) -> Unit = {},
    onSetCategoryMany: (List<Long>, Long) -> Unit = { _, _ -> },
    onSetAccountMany: (List<Long>, Long) -> Unit = { _, _ -> },
    onHeroAnchorBounds: (Rect) -> Unit = {},
    onSettingsAnchorBounds: (Rect) -> Unit = {},
    onSplitAnchorBounds: (Rect) -> Unit = {},
    onReviewAnchorBounds: (Rect) -> Unit = {},
    onHeroCollapsed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask

    var periodDrawerOpen by remember { mutableStateOf(false) }
    var pickerYear by remember(state.selectedYear) { mutableIntStateOf(state.selectedYear) }
    var inspectedTx by remember { mutableStateOf<UiTransaction?>(null) }
    // 多選：長按一筆進入，之後點選切換；上方出現操作列
    val selectedIds = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    val selecting = selectedIds.isNotEmpty()
    // 換頁或打開其他畫面時結束選取，選取列不會蓋在別的畫面上
    LaunchedEffect(isForeground) { if (!isForeground) selectedIds.clear() }
    var batchPick by remember { mutableStateOf(0) } // 1 選分類、2 選帳戶、3 確認刪除
    var pendingSplitDeleteTx by remember { mutableStateOf<UiTransaction?>(null) }
    var showBudgetSheet by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (periodDrawerOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "home_period_chevron",
    )
    val drawerBlurFraction by animateFloatAsState(
        targetValue = if (periodDrawerOpen) 0.72f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "home_drawer_blur",
    )

    val groupedByDate = remember(state.monthTransactions) {
        state.monthTransactions
            .groupBy { it.dateIso }
            .entries
            .sortedByDescending { it.key }
    }

    val income = state.monthlyIncome
    val expense = state.monthlyExpense
    val balance = state.monthlyBalance
    val hasFlowData = income > 0.0 || expense > 0.0
    // 支出佔收入的比例；沒有收入時改和預算比。兩者都沒有就沒有比較的對象，改顯示日均支出
    val spentBase = if (income > 0.0) income else state.monthlyBudgetCap.toDouble()
    val hasSpentBase = spentBase > 0.0
    val spentRealPct = if (hasSpentBase) ((expense / spentBase) * 100.0).roundToInt() else 0
    val spentPct = spentRealPct.coerceIn(0, 100)
    val savedPct = if (hasFlowData && hasSpentBase) 100 - spentPct else 0
    val dailyAvgText = remember(expense, state.selectedYear, state.selectedMonth, strings) {
        val now = java.time.LocalDate.now()
        val days = if (state.selectedYear == now.year && state.selectedMonth == now.monthValue) now.dayOfMonth
        else java.time.YearMonth.of(state.selectedYear, state.selectedMonth.coerceIn(1, 12)).lengthOfMonth()
        val avg = strings.compact((expense / days).roundToInt().toDouble(), false)
        strings.tr("日均 $avg", "Avg $avg / day", "1日平均 $avg")
    }

    // 兩段長度加起來固定 100：其中一段很小時至少給 30，文字才放得下、左右有空間
    val barSpentShare = when {
        spentPct in 1..29 && savedPct > 0 -> 30
        savedPct in 1..29 && spentPct > 0 -> 70
        else -> spentPct.coerceAtLeast(1)
    }
    val animatedSpentWeight by animateFloatAsState(
        targetValue = barSpentShare.toFloat(),
        animationSpec = tween(durationMillis = 420),
        label = "spent_bar_weight",
    )
    val animatedSavedWeight by animateFloatAsState(
        targetValue = (100 - barSpentShare).toFloat().coerceAtLeast(1f),
        animationSpec = tween(durationMillis = 420),
        label = "saved_bar_weight",
    )

    val topSafe = topSafeBarPadding()
    val bottomClearance = bottomDockClearance()
    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f)
    val glassBorderAlpha = if (ext.isDark) 0.14f else 0.56f
    val accentPrimary = if (ext.isDark) ext.brandLime else colors.primary

    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) { backdropMod ->
        Box(
            modifier = backdropMod
                .fillMaxSize()
                .ambientGlassCanvas(ext.isDark),
        )
        val homeAmbientGlassCtx = LocalLiquidGlassContext.current
        LiquidGlassBackdrop(
            modifier = Modifier.fillMaxSize(),
            active = periodDrawerOpen || drawerBlurFraction > 0.01f,
        ) { drawerBackdropMod ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(drawerBackdropMod)
                    .gestureFocusBlur(blurFraction = drawerBlurFraction, maxBlur = 12.dp, minScale = 1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                val boxWidth = maxWidth
                CompositionLocalProvider(LocalLiquidGlassContext provides homeAmbientGlassCtx) {
                val hPad = adaptiveHorizontalPadding(boxWidth)
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .padding(top = topSafe + 56.dp),
                ) {
                    val density = LocalDensity.current
                    val listState = rememberLazyListState()
                    val maxCollapsePx = with(density) { 164.dp.toPx() }
                    var heroCollapseRaw by remember { mutableFloatStateOf(0f) }
                    var freshTxIds by remember { mutableStateOf(emptySet<Long>()) }
                    var isNestedDragging by remember { mutableStateOf(false) }
                    var expandedHeroHeightPx by remember(
                        state.settings.fontStyle,
                        state.settings.uiScale,
                        density.fontScale,
                        boxWidth,
                    ) { mutableIntStateOf(0) }

                    val snapHeroState: (Float) -> Unit = remember {
                        { vy ->
                            isNestedDragging = false
                            if (vy > 850f &&
                                heroCollapseRaw > 0f &&
                                listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset == 0
                            ) {
                                haptics.selection()
                                heroCollapseRaw = 0f
                            } else if (heroCollapseRaw in 0.04f..0.96f) {
                                val next = when {
                                    vy > 420f -> 0f
                                    vy < -420f -> 1f
                                    heroCollapseRaw >= 0.42f -> 1f
                                    else -> 0f
                                }
                                if ((next >= 0.5f) != (heroCollapseRaw >= 0.5f)) {
                                    haptics.selection()
                                }
                                heroCollapseRaw = next
                            }
                        }
                    }

                    // 從資產、股市切回帳本：卡片完全展開、回到最上面，並關閉原本開啟的彈窗與選取狀態
                    LaunchedEffect(isPageActive) {
                        isNestedDragging = false
                        heroCollapseRaw = 0f
                        if (isPageActive) {
                            listState.scrollToItem(0)
                        } else {
                            periodDrawerOpen = false
                            selectedIds.clear()
                            batchPick = 0
                            showBudgetSheet = false
                            inspectedTx = null
                        }
                    }
                    // 新增一筆後：捲到那一天，讓新的那筆出現在畫面上，並短暫亮一下
                    // 只在「剛從記一筆回來」的幾秒內才這樣做：切換月份、背景自動記帳進來時不會把清單拉走
                    val newestId = remember(state.monthTransactions) { state.monthTransactions.maxOfOrNull { it.id } }
                    var lastNewest by remember(state.selectedPeriodLabel) { mutableStateOf<Long?>(null) }
                    var backFromPopupAt by remember { mutableStateOf(0L) }
                    LaunchedEffect(isForeground) { if (isForeground) backFromPopupAt = android.os.SystemClock.uptimeMillis() }
                    LaunchedEffect(newestId, state.selectedPeriodLabel) {
                        val prev = lastNewest
                        lastNewest = newestId
                        val justAdded = !isForeground || android.os.SystemClock.uptimeMillis() - backFromPopupAt < 4000
                        if (justAdded && prev != null && newestId != null && newestId > prev) {
                            val tx = state.monthTransactions.firstOrNull { it.id == newestId } ?: return@LaunchedEffect
                            val g = groupedByDate.indexOfFirst { it.key == tx.dateIso }
                            if (g >= 0) {
                                if (g == 0) heroCollapseRaw = 0f
                                kotlinx.coroutines.delay(250)
                                listState.animateScrollToItem(2 * g)
                            }
                            // 分帳一次會記好幾筆（主支出＋每位好友的代墊）：這次新增的全部一起亮
                            freshTxIds = state.monthTransactions.filter { it.id > prev }.map { it.id }.toSet()
                            kotlinx.coroutines.delay(1800)
                            freshTxIds = emptySet()
                        }
                    }

                    // 卡片只能停在「全開」或「全收」：不管是什麼原因停在中間（例如切頁、程式捲動），
                    // 手指放開、清單也沒在捲動 200ms 後就彈到最近的一端。原本只在「捲動／拖曳」狀態改變時檢查，
                    // 從其他途徑停在中間（例如 0.1）就不會彈回，卡片外框變矮，「最近紀錄」那列蓋住卡片底部
                    LaunchedEffect(Unit) {
                        snapshotFlow { Triple(heroCollapseRaw, isNestedDragging, listState.isScrollInProgress) }
                            .collectLatest { (raw, dragging, scrolling) ->
                                if (dragging || scrolling || raw <= 0f || raw >= 1f) return@collectLatest
                                kotlinx.coroutines.delay(200)
                                heroCollapseRaw = if (raw >= 0.42f) 1f else 0f
                            }
                    }

                    val heroNestedScroll = remember(listState, maxCollapsePx) {
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                val dy = available.y
                                if (dy < 0f && heroCollapseRaw < 1f) {  // 明細少、清單無法捲動時也要能收起卡片（導覽第 1 步）
                                    isNestedDragging = true
                                    val prev = heroCollapseRaw
                                    heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                                    val consumedDelta = (heroCollapseRaw - prev) * maxCollapsePx
                                    return Offset(0f, -consumedDelta)
                                }
                                if (dy > 0f && heroCollapseRaw > 0f &&
                                    listState.firstVisibleItemIndex == 0 &&
                                    listState.firstVisibleItemScrollOffset == 0
                                ) {
                                    isNestedDragging = true
                                    val prev = heroCollapseRaw
                                    heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                                    val consumedDelta = (prev - heroCollapseRaw) * maxCollapsePx
                                    return Offset(0f, consumedDelta)
                                }
                                return Offset.Zero
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                val dy = available.y
                                if (dy > 0f && heroCollapseRaw > 0f) {
                                    isNestedDragging = true
                                    val prev = heroCollapseRaw
                                    heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                                    val consumedDelta = (prev - heroCollapseRaw) * maxCollapsePx
                                    return Offset(0f, consumedDelta)
                                }
                                return Offset.Zero
                            }

                            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                snapHeroState(available.y)
                                return Velocity.Zero
                            }
                        }
                    }

                    val collapseProgress by animateFloatAsState(
                        targetValue = heroCollapseRaw,
                        animationSpec = if (isNestedDragging) {
                            snap()
                        } else {
                            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                        },
                        label = "hero_suction_collapse",
                    )
                    LaunchedEffect(collapseProgress) {
                        if (collapseProgress >= 0.72f) {
                            onHeroCollapsed()
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            // 手指全部放開：一定結束「拖曳中」。沒有甩動（例如明細少、清單捲不動）時不會收到 onPostFling，
                            // 卡片會停在收一半，「最近紀錄」那列就蓋在卡片上
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                                        if (ev.changes.none { it.pressed } && isNestedDragging && !listState.isScrollInProgress) {
                                            isNestedDragging = false
                                        }
                                    }
                                }
                            }
                            .nestedScroll(heroNestedScroll),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                    val expandedHeightDp = if (expandedHeroHeightPx > 0) {
                        with(density) { expandedHeroHeightPx.toDp() }
                    } else {
                        158.dp
                    }
                    val currentHeroHeight = lerp(expandedHeightDp, 48.dp, collapseProgress.coerceIn(0f, 1f))
                    val heroOutT = (collapseProgress / 0.45f).coerceIn(0f, 1f)
                    val miniInT = ((collapseProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)
                    val isCollapsing = collapseProgress > 0.005f

                    // Collapsible Hero Stage (sucks smoothly upward into a 1-line frosted summary pill)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad)
                            .padding(top = 2.dp, bottom = 6.dp)
                            .then(
                                if (isCollapsing && expandedHeroHeightPx > 0) {
                                    Modifier.height(currentHeroHeight).clipToBounds()
                                } else {
                                    Modifier.wrapContentHeight()
                                },
                            )
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { dy ->
                                    isNestedDragging = true
                                    heroCollapseRaw = (heroCollapseRaw - dy / maxCollapsePx).coerceIn(0f, 1f)
                                },
                                onDragStopped = { vy -> snapHeroState(vy) },
                            ),
                    ) {
                        // Full Hero Card (sucks upward & shrinks away cleanly)
                        if (heroOutT < 0.99f) {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isCollapsing) {
                                            Modifier.wrapContentHeight(unbounded = true, align = Alignment.Top)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .onSizeChanged { sz ->
                                        if (collapseProgress <= 0.005f && sz.height > 0) {
                                            expandedHeroHeightPx = sz.height
                                        }
                                    }
                                    .graphicsLayer {
                                        scaleY = 1f - heroOutT * 0.24f
                                        scaleX = 1f - heroOutT * 0.06f
                                        translationY = -heroOutT * with(density) { 12.dp.toPx() }
                                        alpha = (1f - heroOutT * 1.15f).coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(0.5f, 0f)
                                    }
                                    .onGloballyPositioned { coords ->
                                        if (collapseProgress < 0.10f) {
                                            onHeroAnchorBounds(coords.boundsInRoot())
                                        }
                                    }
                                    .testTag("monthly_cashflow_card"),
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    blurRadius = 24.dp,
                                    borderHighlightAlpha = glassBorderAlpha,
                                    shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        // Top row: Balance focal label (left) + Sleek Frosted Budget Capsule (right)
                                        val isHomeZh = strings.locale == AppLocale.ZH_TW_TWD
                                        val budgetCap = state.monthlyBudgetCap.toDouble()
                                        val budgetUsedRatio = if (budgetCap > 0.0) (expense / budgetCap).toFloat() else 0f
                                        val budgetUsedPct = if (budgetCap > 0.0) (budgetUsedRatio * 100.0).roundToInt() else 0
                                        val budgetRemaining = budgetCap - expense
                                        val budgetBarColor = when {
                                            budgetCap <= 0.0 -> accentPrimary
                                            budgetUsedRatio > 1.0f -> colors.error
                                            budgetUsedPct >= state.settings.budgetAlertPct -> ext.warning
                                            else -> accentPrimary
                                        }
                                        val secondaryAmountStyle = MaterialTheme.typography.bodyMedium.tabular.copy(
                                            fontSize = 14.5.sp,
                                            lineHeight = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Text(
                                                    text = strings.monthlyBalance,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentPrimary,
                                                )
                                                // 斷網時提醒一下：記帳照常，新聞、股價、同步等連線後再更新
                                                val online by com.enwei.ledgerly.ui.components.rememberIsOnline()
                                                if (!online) {
                                                    Text(
                                                        strings.tr("目前離線", "Offline", "オフライン"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = ext.warning,
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(ext.warning.copy(alpha = 0.14f))
                                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .requiredSize(26.dp)
                                                        .clip(CircleShape)
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null,
                                                        ) {
                                                            haptics.toggle()
                                                            onTogglePrivacyMask()
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    AnimatedContent(
                                                        targetState = masked,
                                                        transitionSpec = {
                                                            (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.76f)) togetherWith
                                                                (fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.76f))
                                                        },
                                                        label = "home_privacy_eye_morph",
                                                    ) { isMaskedNow ->
                                                        Icon(
                                                            imageVector = if (isMaskedNow) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                            contentDescription = if (isMaskedNow) strings.show else strings.hide,
                                                            tint = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                    }
                                                }
                                            }

                                            Surface(
                                                shape = CircleShape,
                                                color = glassPillTint,
                                                border = BorderStroke(
                                                    0.6.dp,
                                                    Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.60f),
                                                ),
                                                modifier = Modifier
                                                    .pressableScale(
                                                        pressedScale = 0.96f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.LIGHT_IMPACT,
                                                        onClick = { showBudgetSheet = true },
                                                    )
                                                    .testTag("monthly_budget_card"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(budgetBarColor),
                                                    )
                                                    val budgetLabel = when {
                                                        budgetCap <= 0.0 -> strings.tr("設定預算", "Set Budget", "予算を設定")
                                                        budgetRemaining >= 0.0 -> if (isHomeZh) {
                                                            "預算 $budgetUsedPct%　餘 ${strings.compact(budgetRemaining, false)}"
                                                        } else {
                                                            "Budget left ${strings.compact(budgetRemaining, false)}"
                                                        }
                                                        else -> if (isHomeZh) {
                                                            "預算 $budgetUsedPct%　超 ${strings.compact(-budgetRemaining, false)}"
                                                        } else {
                                                            "Over budget ${strings.compact(-budgetRemaining, false)}"
                                                        }
                                                    }
                                                    val budgetFg = if (budgetCap > 0.0 && budgetRemaining < 0.0) {
                                                        colors.error
                                                    } else {
                                                        colors.onSurface
                                                    }
                                                    if (budgetCap <= 0.0) {
                                                        FitText(
                                                            text = budgetLabel,
                                                            style = MaterialTheme.typography.labelSmall.tabular,
                                                            fontWeight = FontWeight.Medium,
                                                            color = budgetFg,
                                                        )
                                                    } else {
                                                        SpoilerText(
                                                            text = budgetLabel,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontWeight = FontWeight.Medium),
                                                            color = budgetFg,
                                                            contentAlignment = Alignment.Center,
                                                            moteColor = budgetFg.copy(alpha = 0.80f),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Balance (left) + Daily safe spend hint (right, same row to avoid wasted whitespace)
                                        val today = java.time.LocalDate.now()
                                        val showDailyBudget = budgetCap > 0.0 && budgetRemaining > 0.0 && state.selectedYear == today.year && state.selectedMonth == today.monthValue
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Bottom,
                                        ) {
                                            AnimatedMoneyText(
                                                wholeNumbers = true,
                                                amount = balance,
                                                masked = masked,
                                                style = MaterialTheme.typography.displaySmall.tabular.copy(
                                                    fontSize = 25.sp,
                                                    lineHeight = 28.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = colors.onSurface,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (showDailyBudget) {
                                                val daysLeft = today.lengthOfMonth() - today.dayOfMonth + 1
                                                // 每天可花只顯示整數（無條件捨去，不會多算）
                                                val perDay = kotlin.math.floor(budgetRemaining / daysLeft)
                                                val dailyText = strings.tr(
                                                    "每天約可花 ${strings.compact(perDay, false)}",
                                                    "~${strings.compact(perDay, false)} / day",
                                                    "1日約 ${strings.compact(perDay, false)}",
                                                )
                                                SpoilerText(
                                                    text = dailyText,
                                                    masked = masked,
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    color = colors.onSurfaceVariant,
                                                    moteColor = colors.onSurfaceVariant.copy(alpha = 0.82f),
                                                    modifier = Modifier.padding(start = 10.dp, bottom = 3.dp),
                                                )
                                            }
                                        }

                                        // 支出 / 收入：和資產、股市卡片一樣的小玻璃格
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf(
                                                Triple(strings.expense, expense, colors.error),
                                                Triple(strings.income, income, accentPrimary),
                                            ).forEach { (label, amt, dot) ->
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.05f else 0.06f))
                                                        .border(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark), RoundedCornerShape(16.dp))
                                                        .padding(vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                        Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                                                        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                                    }
                                                    SpoilerMoneyText(amount = amt, masked = masked, style = secondaryAmountStyle, color = colors.onSurface)
                                                }
                                            }
                                        }

                                        // Inline-text Spend vs Remaining segmented pill bar directly below Expense / Income
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (!hasFlowData) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                        // 沒有資料：淡淡的軌道底色，而不是一圈空框
                                                        .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.06f else 0.07f))
                                                        // 空的軌道也有一圈細框，淺色背景上才看得出來
                                                        .border(0.75.dp, if (ext.isDark) ext.heroCardOnBg.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f), CircleShape),
                                                )
                                            } else if (masked) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                        .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.08f else 0.09f))
                                                        .border(0.75.dp, if (ext.isDark) ext.heroCardOnBg.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f), CircleShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    SpoilerText(
                                                        text = "████████████████████████",
                                                        masked = true,
                                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp),
                                                        color = colors.onSurface,
                                                        contentAlignment = Alignment.Center,
                                                        moteColor = colors.onSurface.copy(alpha = 0.72f),
                                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                                                    )
                                                }
                                            } else if (!hasSpentBase) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                        .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.08f else 0.09f))
                                                        .border(0.75.dp, if (ext.isDark) ext.heroCardOnBg.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f), CircleShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = dailyAvgText,
                                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp),
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            } else {
                                                if (spentPct > 0) {
                                                    val spentFg = if (ext.isDark) colors.onError else Color.White
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(animatedSpentWeight)
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(colors.error),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        SpoilerText(
                                                            text = "${strings.spentLabel} $spentRealPct%",
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                            color = spentFg,
                                                            contentAlignment = Alignment.Center,
                                                            minFontSize = 9.5.sp,
                                                            moteColor = spentFg.copy(alpha = 0.88f),
                                                            modifier = Modifier.padding(horizontal = 8.dp),
                                                        )
                                                    }
                                                }
                                                if (savedPct > 0) {
                                                    val remLabel = strings.tr("剩餘 $savedPct%", "Left $savedPct%", "残り $savedPct%")
                                                    val remFg = if (ext.isDark) ext.brandForest else Color.White
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(animatedSavedWeight)
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(accentPrimary),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        SpoilerText(
                                                            text = remLabel,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                            color = remFg,
                                                            contentAlignment = Alignment.Center,
                                                            minFontSize = 9.5.sp,
                                                            moteColor = remFg.copy(alpha = 0.88f),
                                                            modifier = Modifier.padding(horizontal = 8.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                        // Compact Mini Frosted Pill (fades in cleanly once Hero has sucked up)
                        if (miniInT > 0.01f) {
                            LiquidGlassSurface(
                                shape = CircleShape,
                                tint = glassCardTint,
                                blurRadius = 18.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = if (ext.isDark) 3.dp else 6.dp,
                                showGlossyHighlight = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .align(Alignment.Center)
                                    .graphicsLayer {
                                        alpha = miniInT
                                        val s = 0.94f + 0.06f * miniInT
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .pressableScale(
                                        pressedScale = 0.98f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.TOGGLE,
                                        onClick = { heroCollapseRaw = 0f },
                                    )
                                    .testTag("monthly_cashflow_mini_pill"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = strings.tr("結餘", "Balance", "残高"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                        AnimatedMoneyText(
                                            wholeNumbers = true,
                                            amount = balance,
                                            masked = masked,
                                            compact = kotlin.math.abs(balance) >= 100_000.0,
                                            style = MaterialTheme.typography.titleMedium.tabular,
                                            color = colors.onSurface,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .requiredSize(28.dp)
                                                .clip(CircleShape)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                ) {
                                                    haptics.toggle()
                                                    onTogglePrivacyMask()
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (masked) strings.show else strings.hide,
                                                tint = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f),
                                            border = BorderStroke(
                                                0.6.dp,
                                                Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.60f),
                                            ),
                                        ) {
                                            val miniBudgetCap = state.monthlyBudgetCap.toDouble()
                                            val miniBadgeText = if (miniBudgetCap > 0.0) {
                                                // 收合時顯示預算用了幾 %
                                                val p = (expense / miniBudgetCap * 100.0).roundToInt()
                                                strings.tr("預算 $p%", "Budget $p%", "予算 $p%")
                                            } else if (savedPct > 0) {
                                                strings.tr("餘 $savedPct%", "Left $savedPct%", "残 $savedPct%")
                                            } else if (!hasSpentBase) {
                                                if (masked) strings.tr("已隱藏", "Hidden", "非表示") else dailyAvgText
                                            } else {
                                                strings.tr("已支 $spentRealPct%", "Spent $spentRealPct%", "支 $spentRealPct%")
                                            }
                                            Text(
                                                text = miniBadgeText,
                                                style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp),
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pinned Recent + Frosted Action Cluster (stays visible when Hero collapses)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad)
                            .padding(top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.recent,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiquidGlassSurface(
                                shape = CircleShape,
                                tint = glassPillTint,
                                blurRadius = 14.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .height(36.dp)
                                    .pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.NONE,
                                        onClick = onOpenReview,
                                    )
                                    .onGloballyPositioned { onReviewAnchorBounds(it.boundsInRoot()) }
                                    .testTag("review_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (state.pendingUnconfirmedCount > 0) colors.error else ext.success),
                                    )
                                    Text(
                                        text = "${strings.review} ${state.pendingUnconfirmedCount}",
                                        style = MaterialTheme.typography.labelMedium.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                }
                            }

                            if (state.settings.featureSplit) {
                                HomeActionCircleButton(
                                    icon = Icons.Rounded.Group,
                                    contentDescription = strings.splitTitle,
                                    tint = glassPillTint,
                                    borderAlpha = glassBorderAlpha,
                                    onClick = onOpenSplit,
                                    modifier = Modifier
                                        .onGloballyPositioned { onSplitAnchorBounds(it.boundsInRoot()) }
                                        .testTag("split_button"),
                                )
                            }
                            HomeActionCircleButton(
                                icon = Icons.Rounded.CalendarMonth,
                                contentDescription = strings.calendarTitle,
                                tint = glassPillTint,
                                borderAlpha = glassBorderAlpha,
                                onClick = onOpenCalendar,
                                modifier = Modifier.testTag("calendar_button"),
                            )
                            HomeActionCircleButton(
                                icon = Icons.Rounded.Search,
                                contentDescription = strings.filterTitle,
                                tint = glassPillTint,
                                borderAlpha = glassBorderAlpha,
                                onClick = onOpenFilter,
                                modifier = Modifier.testTag("filter_button"),
                            )
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScrollbar(listState)
                            .verticalEdgeFeather(
                                topFade = 24.dp,
                                bottomFade = 72.dp,
                                fadeTop = collapseProgress > 0.05f ||
                                    listState.firstVisibleItemIndex > 0 ||
                                    listState.firstVisibleItemScrollOffset > 0,
                                fadeBottom = listState.canScrollForward,
                            ),
                        contentPadding = PaddingValues(start = hPad, end = hPad, top = 4.dp, bottom = bottomClearance),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {

                    if (!state.isLoaded) {
                        item {
                            FrostedFlowLoadingCard(
                                caption = strings.tr("正在載入帳本與卡片資料…", "Loading ledger cards…", "家計簿を読み込み中…"),
                            )
                        }
                    } else if (groupedByDate.isEmpty()) {
                        item {
                            LedgerlyEmptyState(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = "${strings.noEntriesInPeriod} ${state.selectedPeriodLabel}",
                                description = strings.tapPlusHint,
                                shimmerHint = strings.emptyHomeShimmer,
                                actionLabel = strings.emptyHomeCta,
                                onAction = onQuickAdd,
                            )
                        }
                    } else {
                        groupedByDate.forEach { (dateIso, dayTxs) ->
                            val dayNet = dayTxs.sumOf {
                                when (it.kind) {
                                    "INCOME" -> it.amount
                                    "EXPENSE" -> -it.amount
                                    else -> 0.0
                                }
                            }
                            item(key = "hdr_$dateIso") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 2.dp, end = 12.dp, top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    Text(
                                        text = formatDayHeading(dateIso, strings),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    SpoilerMoneyText(
                                        amount = dayNet,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.bodyMedium.tabular,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                            item(key = "card_$dateIso") {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    blurRadius = 18.dp,
                                    borderHighlightAlpha = glassBorderAlpha,
                                    shadowElevation = if (ext.isDark) 2.dp else 6.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                    ) {
                                        val orderedDayTxs = remember(dayTxs) { com.enwei.ledgerly.ui.components.orderAdjacentSplitGroups(dayTxs) }
                                        orderedDayTxs.forEachIndexed { idx, tx ->
                                            val linkPrev = tx.splitGroupKey.isNotBlank() &&
                                                idx > 0 && orderedDayTxs[idx - 1].splitGroupKey == tx.splitGroupKey
                                            val linkNext = tx.splitGroupKey.isNotBlank() &&
                                                idx < orderedDayTxs.lastIndex && orderedDayTxs[idx + 1].splitGroupKey == tx.splitGroupKey
                                            // 剛新增的那筆：由小放大淡入，底色亮一下再退掉
                                            val isFresh = tx.id in freshTxIds
                                            val appear = remember(tx.id) { androidx.compose.animation.core.Animatable(if (isFresh) 0f else 1f) }
                                            LaunchedEffect(isFresh) {
                                                if (isFresh) { appear.snapTo(0f); appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow)) }
                                            }
                                            val glow by animateFloatAsState(if (isFresh) 1f else 0f, tween(if (isFresh) 200 else 900), label = "fresh_glow")
                                            Box(
                                                Modifier
                                                    .graphicsLayer {
                                                        val v = appear.value
                                                        alpha = v.coerceIn(0f, 1f)
                                                        scaleX = 0.92f + 0.08f * v
                                                        scaleY = 0.92f + 0.08f * v
                                                    }
                                                    .padding(horizontal = 6.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(accentPrimary.copy(alpha = 0.16f * glow)),
                                            ) {
                                            TransactionRow(
                                                tx = tx,
                                                masked = masked,
                                                linkPrev = linkPrev,
                                                linkNext = linkNext,
                                                onClick = {
                                                    if (selecting) {
                                                        haptics.selection()
                                                        if (tx.id in selectedIds) selectedIds.remove(tx.id) else selectedIds.add(tx.id)
                                                    } else onEditTransaction(tx)
                                                },
                                                onLongClick = {
                                                    haptics.confirm()
                                                    if (tx.id !in selectedIds) selectedIds.add(tx.id)
                                                },
                                                selected = if (selecting) tx.id in selectedIds else null,
                                                modifier = Modifier.padding(horizontal = 6.dp),
                                            )
                                            }
                                            if (idx < orderedDayTxs.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(start = 64.dp, end = 14.dp),
                                                    thickness = 0.75.dp,
                                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.38f else 0.54f),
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

                        BottomEdgeFadeScrim(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .zIndex(2f),
                        )
                    }
                }
                }
            }

            // Full-bleed Scrim when Period Picker is open (zero horizontal seam under Header Row!)
            if (drawerBlurFraction > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = (if (ext.isDark) 0.34f else 0.14f) * drawerBlurFraction))
                        .then(
                            if (periodDrawerOpen) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { periodDrawerOpen = false }
                            } else {
                                Modifier
                            },
                        )
                        .zIndex(3f),
                )
            }

            // Foreground Header Row + Floating Period Picker Overlay inside full-screen BoxWithConstraints
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(5f),
                contentAlignment = Alignment.TopCenter,
            ) {
                val fgHPad = adaptiveHorizontalPadding(maxWidth)
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize()
                        .padding(top = topSafe),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = fgHPad, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.navLedger,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                                color = colors.onSurface,
                            )
                            LiquidGlassSurface(
                                shape = CircleShape,
                                tint = glassPillTint,
                                blurRadius = 14.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.NONE,
                                        onClick = { periodDrawerOpen = !periodDrawerOpen },
                                    )
                                    .testTag("month_picker_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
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
                                            .graphicsLayer { rotationZ = chevronRotation },
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiquidGlassSurface(
                                shape = CircleShape,
                                tint = glassPillTint,
                                blurRadius = 14.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.NONE,
                                        onClick = onOpenStats,
                                    )
                                    .testTag("stats_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = strings.stats,
                                        tint = accentPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = strings.stats,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                }
                            }

                            LiquidGlassSurface(
                                shape = CircleShape,
                                tint = glassPillTint,
                                blurRadius = 14.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(32.dp)
                                    .onGloballyPositioned { coords ->
                                        onSettingsAnchorBounds(coords.boundsInRoot())
                                    }
                                    .pressableScale(
                                        pressedScale = 0.92f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.NONE,
                                        onClick = onOpenSettings,
                                    )
                                    .testTag("settings_button"),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = strings.navSettings,
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    PeriodPickerDrawer(
                        visible = periodDrawerOpen,
                        year = pickerYear,
                        selectedMonth = state.selectedMonth,
                        onYearChange = { pickerYear = it },
                        onSelectMonth = { m ->
                            onSelectPeriod(pickerYear, m)
                            periodDrawerOpen = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = fgHPad, vertical = 2.dp),
                    )
                }
            }
        }
    }

    if (selecting) {
        androidx.activity.compose.BackHandler { selectedIds.clear() }
        val picked = state.monthTransactions.filter { it.id in selectedIds }
        // 選取列放在底部（蓋住導覽列的位置），只在尚未打開子彈窗時顯示，避免確認刪除等彈窗後面看到「已選 1 筆」
        if (batchPick == 0) {
            val popupDensity = LocalDensity.current
            androidx.compose.ui.window.Popup(alignment = Alignment.BottomCenter) {
            CompositionLocalProvider(LocalDensity provides popupDensity) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = themedPanel(1f, 1f).compositeOver(colors.background),
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.50f)),
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            onClick = { selectedIds.clear() },
                            shape = CircleShape,
                            color = colors.onSurface.copy(alpha = if (ext.isDark) 0.10f else 0.06f),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.tr("取消選取", "Cancel", "キャンセル"),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.tr("已選 ${selectedIds.size} 筆", "${selectedIds.size} selected", "${selectedIds.size} 件選択"),
                            style = MaterialTheme.typography.titleSmall.tabular,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                            maxLines = 1,
                        )
                        FitText(
                            text = strings.tr("可再點選其他筆", "Tap to select more", "続けて選択できます"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            Triple(strings.tr("分類", "Category", "分類"), Icons.Rounded.Category, 1),
                            Triple(strings.tr("帳戶", "Account", "口座"), Icons.Rounded.AccountBalanceWallet, 2),
                            Triple(strings.tr("刪除", "Delete", "削除"), Icons.Rounded.DeleteOutline, 3),
                        ).forEach { (label, icon, k) ->
                            val isDelete = k == 3
                            val tint = if (isDelete) colors.error else accentPrimary
                            val pillBg = if (isDelete) {
                                colors.error.copy(alpha = if (ext.isDark) 0.18f else 0.12f)
                            } else {
                                accentPrimary.copy(alpha = if (ext.isDark) 0.15f else 0.10f)
                            }
                            Surface(
                                onClick = { haptics.tap(); batchPick = k },
                                shape = CircleShape,
                                color = pillBg,
                                border = BorderStroke(0.6.dp, tint.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                                    FitText(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tint,
                                        minFontSize = 10.sp,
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
        when (batchPick) {
            1 -> GlassModalSheet(onDismissRequest = { batchPick = 0 }) {
                // 和記一筆一樣的選分類介面
                val kind = picked.map { it.raw.type }.distinct().singleOrNull() ?: com.enwei.ledgerly.data.TxnType.EXPENSE
                com.enwei.ledgerly.ui.components.CategoryPickerContent(
                    title = strings.tr("改成哪個分類？", "Move to which category?", "どの分類に変更しますか？"),
                    subtitle = strings.tr("會套用到已選的 ${selectedIds.size} 筆", "Applies to ${selectedIds.size} selected", "選択した ${selectedIds.size} 件に適用"),
                    categories = state.categories,
                    kind = kind,
                    onPick = { id ->
                        haptics.tap()
                        onSetCategoryMany(selectedIds.toList(), id)
                        batchPick = 0
                        selectedIds.clear()
                    },
                )
            }
            2 -> {
                // 和待審核一樣的彈出卡片：標題、說明、兩欄可點的選項
                data class Opt(val id: Long, val name: String, val parent: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
                val options: List<Opt> = if (batchPick == 1) {
                    val kinds = picked.map { it.raw.type }.toSet()
                    state.categories.filter { !it.archived && it.kind in kinds }.map { c ->
                        Opt(
                            c.id,
                            com.enwei.ledgerly.ui.tr(c.name),
                            c.parentId?.let { p -> state.categories.firstOrNull { it.id == p }?.name?.let { com.enwei.ledgerly.ui.tr(it) } } ?: "",
                            iconForKey(com.enwei.ledgerly.ui.categoryIconKey(c.name, if (c.kind == com.enwei.ledgerly.data.TxnType.INCOME) "INCOME" else "EXPENSE")),
                        )
                    }
                } else state.accounts.filter { !it.raw.archived }.map { Opt(it.id, it.name, "", Icons.Rounded.AccountBalanceWallet) }
                GlassModalSheet(onDismissRequest = { batchPick = 0 }) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Text(
                            if (batchPick == 1) strings.tr("改成哪個分類？", "Move to which category?", "どの分類に変更しますか？")
                            else strings.tr("改成哪個帳戶？", "Move to which account?", "どの口座に変更しますか？"),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp), color = colors.onSurface,
                        )
                        Text(
                            strings.tr("會套用到已選的 ${selectedIds.size} 筆", "Applies to ${selectedIds.size} selected", "選択した ${selectedIds.size} 件に適用"),
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                        )
                        Column(
                            Modifier.weight(1f, fill = false).sheetScroll(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            options.chunked(2).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { o ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(colors.onSurface.copy(alpha = if (ext.isDark) 0.06f else 0.05f))
                                                .border(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark), RoundedCornerShape(16.dp))
                                                .clickable {
                                                    haptics.tap()
                                                    val ids = selectedIds.toList()
                                                    if (batchPick == 1) onSetCategoryMany(ids, o.id) else onSetAccountMany(ids, o.id)
                                                    batchPick = 0
                                                    selectedIds.clear()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                        ) {
                                            Box(
                                                Modifier.size(32.dp).clip(CircleShape).background(accentPrimary.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center,
                                            ) { Icon(o.icon, null, tint = accentPrimary, modifier = Modifier.size(18.dp)) }
                                            Column(Modifier.weight(1f)) {
                                                Text(o.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colors.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                                if (o.parent.isNotBlank()) Text(o.parent, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
                                            }
                                        }
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            3 -> {
                val hasGroupedSplit = picked.any { it.splitGroupCount > 1 }
                com.enwei.ledgerly.ui.components.ConfirmDeleteDialog(
                    title = strings.tr("刪除這 ${selectedIds.size} 筆？", "Delete ${selectedIds.size} entries?", "${selectedIds.size} 件を削除しますか？"),
                    message = if (hasGroupedSplit) {
                        strings.tr("所選項目包含分帳群組，預設將連同關聯分帳一起刪除。", "Selection includes split entries. Linked split cards will be deleted together by default.", "選択項目に割り勘グループが含まれます。関連する割り勘も一緒に削除されます。")
                    } else {
                        strings.tr("刪除後可按「復原」恢復。", "You can undo right after.", "直後なら元に戻せます。")
                    },
                    confirmLabel = if (hasGroupedSplit) strings.tr("刪除含關聯分帳", "Delete with Split Group", "グループごと削除")
                    else strings.tr("確認刪除", "Delete", "削除"),
                    onConfirm = {
                        haptics.warning()
                        onDeleteMany(picked, true)
                        selectedIds.clear()
                    },
                    secondaryLabel = if (hasGroupedSplit) strings.tr("僅刪除所選", "Selected Only", "選択のみ削除") else null,
                    onSecondary = if (hasGroupedSplit) {
                        {
                            haptics.warning()
                            onDeleteMany(picked, false)
                            selectedIds.clear()
                        }
                    } else null,
                    onDismiss = { batchPick = 0 },
                )
            }
        }
    }

    inspectedTx?.let { tx ->
        val isEn = strings.locale == AppLocale.EN_TWD

        GlassModalSheet(
            onDismissRequest = { inspectedTx = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sheetScroll()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tx.displayTitle(strings), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp), color = colors.onSurface)
                        // 日期一行、分類與帳戶一行：金額很長時也不會把「現金」拆成兩行
                        Text(
                            text = "${tx.dateIso} ${tx.timeText}",
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = listOf(tx.categorySub, tx.accountName).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                    val inspectedIsPos = tx.kind == "INCOME" || (tx.kind == "IOU" && tx.iouAssetIncreases)
                    val inspectedIsNeg = tx.kind == "EXPENSE" || (tx.kind == "IOU" && !tx.iouAssetIncreases)
                    SpoilerMoneyText(
                        amount = if (inspectedIsNeg) -tx.amount else tx.amount,
                        signed = inspectedIsPos,
                        masked = masked,
                        style = MaterialTheme.typography.headlineSmall.tabular,
                        color = when {
                            inspectedIsPos -> if (tx.kind == "IOU" && ext.isDark) ext.brandLime else ext.success
                            inspectedIsNeg -> colors.error
                            else -> colors.onSurface
                        },
                    )
                }
                if (tx.note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceContainerHigh,
                    ) {
                        Text(
                            text = tx.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val target = tx
                            inspectedTx = null
                            onEditTransaction(target)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ext.isDark) ext.brandLime else ext.brandForest,
                            contentColor = if (ext.isDark) ext.brandForest else Color.White,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tx_sheet_edit_btn"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEn) "Edit" else "編輯", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            haptics.warning()
                            if (tx.splitGroupCount > 1) {
                                pendingSplitDeleteTx = tx
                                inspectedTx = null
                            } else {
                                onDeleteTransaction(tx)
                                inspectedTx = null
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.errorContainer,
                            contentColor = colors.onErrorContainer,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tx_sheet_delete_btn"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isEn) "Delete" else "刪除", fontWeight = FontWeight.SemiBold)
                    }
                }
                // 房租、訂閱這類：一鍵設成每月固定，之後到日子自動記
                if (tx.kind == "EXPENSE" || tx.kind == "INCOME") {
                    TextButton(
                        onClick = { val target = tx; inspectedTx = null; onMakeRecurring(target) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (isEn) "Repeat monthly on day ${tx.raw.date.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).dayOfMonth }}"
                            else "設為每月固定（每月 ${java.time.Instant.ofEpochMilli(tx.raw.date).atZone(java.time.ZoneId.systemDefault()).dayOfMonth} 號自動記）",
                            color = colors.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    pendingSplitDeleteTx?.let { target ->
        com.enwei.ledgerly.ui.components.ConfirmDeleteDialog(
            title = strings.tr("刪除整組分帳？（共 ${target.splitGroupCount} 筆）", "Delete Split Group (${target.splitGroupCount} entries)?", "割り勘グループを削除（全 ${target.splitGroupCount} 件）？"),
            message = strings.tr("這筆屬於同一筆分帳的關聯紀錄，預設將整組一起刪除，也可以只刪這一筆。", "This card is part of a split group. You can delete the entire group together or only this card.", "この項目は同じ割り勘に紐づいています。グループ全体またはこの項目のみ削除できます。"),
            confirmLabel = strings.tr("刪除整組（${target.splitGroupCount} 筆）", "Delete Group (${target.splitGroupCount})", "グループ全体を削除"),
            onConfirm = {
                haptics.warning()
                onDeleteSplitGroup(target)
            },
            secondaryLabel = strings.tr("僅刪除此筆", "This Entry Only", "この項目のみ"),
            onSecondary = {
                haptics.warning()
                onDeleteTransaction(target)
            },
            onDismiss = { pendingSplitDeleteTx = null },
        )
    }

    if (showBudgetSheet) {
        val isBudgetZh = strings.locale == AppLocale.ZH_TW_TWD
        var budgetValue by remember(state.monthlyBudgetCap) {
            mutableStateOf(state.budgetPickerStart)
        }
        val activeBtnBg = if (ext.isDark) ext.brandLime else ext.brandForest
        val activeBtnFg = if (ext.isDark) ext.brandForest else Color.White
        GlassModalSheet(
            onDismissRequest = { showBudgetSheet = false },
            dragToClose = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "${strings.tr("編輯本月預算", "Edit Monthly Budget", "月間予算を編集")} (${state.settings.baseCurrency})",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                BudgetWheelPicker(
                    currentBudget = budgetValue,
                    isDark = ext.isDark,
                    isZh = isBudgetZh,
                    activeBg = activeBtnBg,
                    activeFg = activeBtnFg,
                    onSelectBudget = { budgetValue = it },
                )
                Button(
                    onClick = {
                        haptics.confirm()
                        onSaveMonthlyBudget(budgetValue.coerceIn(1L, 999_999_999L))
                        showBudgetSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeBtnBg,
                        contentColor = activeBtnFg,
                    ),
                ) {
                    Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun HomeActionCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    borderAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassSurface(
        shape = CircleShape,
        tint = tint,
        blurRadius = 14.dp,
        borderHighlightAlpha = borderAlpha,
        shadowElevation = 2.dp,
        modifier = modifier
            .size(36.dp)
            .pressableScale(
                pressedScale = 0.90f,
                shape = CircleShape,
                haptic = HapticStyle.NONE,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun formatDayHeading(dateIso: String, strings: LedgerlyStrings): String {
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
    val yestIso = yesterday.format(DateTimeFormatter.ISO_LOCAL_DATE)
    val mdLabel = com.enwei.ledgerly.ui.components.shortDate(dateIso, strings, today)
    return when (dateIso) {
        todayIso -> "${strings.todayLabel} $mdLabel"
        yestIso -> "${strings.yesterdayLabel} $mdLabel"
        else -> mdLabel
    }
}
