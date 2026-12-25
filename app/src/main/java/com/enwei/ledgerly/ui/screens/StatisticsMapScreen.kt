package com.enwei.ledgerly.ui.screens

import androidx.compose.foundation.layout.asPaddingValues

import androidx.compose.foundation.layout.navigationBarsPadding

import androidx.compose.foundation.layout.statusBars

import androidx.compose.foundation.gestures.detectHorizontalDragGestures

import androidx.compose.ui.layout.boundsInWindow

import androidx.compose.ui.layout.onGloballyPositioned

import com.enwei.ledgerly.ui.components.FitText
import com.enwei.ledgerly.ui.components.displayTitle
import android.annotation.SuppressLint
import android.location.LocationManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import com.enwei.ledgerly.data.PlaceHints
import com.enwei.ledgerly.net.StoreMapClient
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.components.CustomPeriodRangeRow
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.GlassSegmentedControl
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.LedgerlyTileMap
import com.enwei.ledgerly.ui.components.MapPin
import com.enwei.ledgerly.ui.components.PeriodPickerDrawer
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.ThemedDatePickerDialog
import com.enwei.ledgerly.ui.components.TransactionRow
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.gestureFocusBlur
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.BrandForest
import com.enwei.ledgerly.ui.theme.BrandLime
import com.enwei.ledgerly.ui.theme.ChartEmeraldAccent
import com.enwei.ledgerly.ui.theme.ChartLeafGreen
import com.enwei.ledgerly.ui.theme.ChartTrackGreen
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.min

private data class CategorySlice(
    val name: String,
    val total: Double,
    val pct: Float,
    val count: Int,
    val color: Color,
    /** 顯示用的整數百分比；全部加起來剛好 100 */
    val pctNum: Int,
)

@Composable
fun StatisticsMapScreen(
    state: LedgerlyUiState,
    onSelectPeriod: (year: Int, month: Int) -> Unit,
    onOpenFilterForCategory: (String) -> Unit,
    onEditTransaction: (UiTransaction) -> Unit = {},
    onSetCategoryBudget: (categoryId: Long, budgetMinor: Long?) -> Unit = { _, _ -> },
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val ctx = LocalContext.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    var selectedTab by remember { mutableIntStateOf(0) }
    var chartMode by remember { mutableStateOf("EXPENSE") }
    var statsRange by remember { mutableStateOf("MONTH") } // MONTH, 3M, YEAR, ALL, CUSTOM
    var customStartDate by remember { mutableStateOf(LocalDate.now().minusMonths(1)) }
    var customEndDate by remember { mutableStateOf(LocalDate.now()) }
    var pickingDateTarget by remember { mutableIntStateOf(0) } // 1 = start, 2 = end
    var periodPickerOpen by remember { mutableStateOf(false) }

    val threeMonthStartYm = remember { YearMonth.now().minusMonths(2) }
    val threeMonthCutoff = remember(threeMonthStartYm) { threeMonthStartYm.atDay(1).toString() }
    val yearPrefix = remember { "${LocalDate.now().year}-" }
    // 設成「不納入收支統計」的帳戶不算進來
    val activeTransactions = remember(
        state.settings.statsExcluded,
        state.monthTransactions,
        state.transactions,
        statsRange,
        threeMonthCutoff,
        yearPrefix,
        customStartDate,
        customEndDate,
    ) {
        when (statsRange) {
            "3M" -> state.transactions.filter { it.dateIso >= threeMonthCutoff }
            "YEAR" -> state.transactions.filter { it.dateIso.startsWith(yearPrefix) }
            "ALL" -> state.transactions
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate).toString()
                val hi = maxOf(customStartDate, customEndDate).toString()
                state.transactions.filter { it.dateIso in lo..hi }
            }
            else -> state.monthTransactions
        }.filter { it.accountId?.toString() !in state.settings.statsExcluded }
    }
    val periodTitlePrefix = remember(statsRange, strings.languageCode) {
        when (statsRange) {
            "3M" -> strings.tr("近三月", "3 Months ", "直近3か月")
            "YEAR" -> strings.tr("本年度", "This Year ", "今年")
            "ALL" -> strings.tr("全部", "All Time ", "全期間")
            "CUSTOM" -> strings.tr("區間", "Period ", "期間")
            else -> strings.tr("本月", "This Month ", "今月")
        }
    }
    val rangeSpentTitle = remember(statsRange, periodTitlePrefix, strings.languageCode) {
        when (statsRange) {
            "MONTH" -> strings.totalSpent
            else -> strings.tr("${periodTitlePrefix}總支出", "${periodTitlePrefix}Spent", "${periodTitlePrefix}の支出")
        }
    }
    val rangeIncomeTitle = remember(statsRange, periodTitlePrefix, strings.languageCode) {
        when (statsRange) {
            "MONTH" -> strings.totalIncome
            else -> strings.tr("${periodTitlePrefix}總收入", "${periodTitlePrefix}Income", "${periodTitlePrefix}の収入")
        }
    }
    val rangeBalanceTitle = remember(statsRange, periodTitlePrefix, strings.languageCode) {
        when (statsRange) {
            "MONTH" -> strings.monthlyBalance
            else -> strings.tr("${periodTitlePrefix}結餘", "${periodTitlePrefix}Balance", "${periodTitlePrefix}残高")
        }
    }
    val rangePaceTitle = remember(statsRange, periodTitlePrefix, strings.languageCode) {
        when (statsRange) {
            "MONTH" -> strings.monthlyPace
            else -> strings.tr("${periodTitlePrefix}消費節奏", "${periodTitlePrefix}Pace", "${periodTitlePrefix}ペース")
        }
    }
    val periodBadgeLabel = remember(statsRange, state.selectedPeriodLabel, strings.languageCode, customStartDate, customEndDate) {
        when (statsRange) {
            "3M" -> strings.tr("近 3 個月", "3 Months", "直近 3 か月")
            "YEAR" -> strings.tr("今年", "This Year", "今年")
            "ALL" -> strings.tr("全部期間", "All Time", "全期間")
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate)
                val hi = maxOf(customStartDate, customEndDate)
                "${lo.monthValue}/${lo.dayOfMonth}–${hi.monthValue}/${hi.dayOfMonth}"
            }
            else -> state.selectedPeriodLabel
        }
    }

    val mapExpenses = remember(activeTransactions) {
        activeTransactions.filter { it.kind == "EXPENSE" }
    }
    var selectedPinId by remember { mutableStateOf<String?>(null) }
    var focusTick by remember { mutableIntStateOf(0) }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var fallbackCenter by remember { mutableStateOf(25.0330 to 121.5654) }
    var storeMapCoords by remember { mutableStateOf<Map<String, Pair<Double, Double>>>(emptyMap()) }

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest

    @SuppressLint("MissingPermission")
    LaunchedEffect(mapExpenses) {
        withContext(Dispatchers.IO) {
            val anchor = PlaceHints.anchors(ctx, 1).firstOrNull()
                ?: PlaceHints.samples(ctx).lastOrNull()?.let { it.lat to it.lon }
            if (anchor != null) fallbackCenter = anchor
            if (PlaceHints.hasPermission(ctx)) {
                val lm = ctx.getSystemService(LocationManager::class.java)
                val providers = listOf("fused", LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                val lastKnown = providers.mapNotNull { p -> runCatching { lm?.getLastKnownLocation(p) }.getOrNull() }
                    .maxByOrNull { it.time }
                    ?.let { it.latitude to it.longitude }
                    ?: anchor
                if (lastKnown != null) {
                    userLocation = lastKnown
                    fallbackCenter = lastKnown
                }
                // 另外等定位，店家的地點先標上去
                launch {
                    withTimeoutOrNull(4_000) { PlaceHints.current(ctx) }?.let { loc ->
                        val coords = loc.latitude to loc.longitude
                        userLocation = coords
                        fallbackCenter = coords
                    }
                }
            }
            val pins = PlaceHints.merchantPins()
            val geo = PlaceHints.merchantGeo()
            val samples = PlaceHints.samples(ctx).associateBy { it.txnId }
            val storeMap = StoreMapClient.map
            if (storeMap != null) {
                val resolved = HashMap<String, Pair<Double, Double>>()
                mapExpenses.map { it.merchantLocation.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .forEach { m ->
                        if (m !in pins && geo[m] == null) {
                            storeMap.search(m, fallbackCenter.first, fallbackCenter.second, 15_000, 1)
                                .firstOrNull()?.let { resolved[m] = it.lat to it.lon }
                        }
                    }
                storeMapCoords = resolved
            } else {
                // Keep unused-samples lookup clean if StoreMap isn't downloaded yet
                samples.size
            }
        }
    }

    val samples = remember(activeTransactions) {
        PlaceHints.samples(ctx).associateBy { it.txnId }
    }
    val merchantPins = remember(activeTransactions) { PlaceHints.merchantPins() }
    val merchantGeo = remember(activeTransactions) { PlaceHints.merchantGeo() }

    fun coordsFor(t: com.enwei.ledgerly.ui.UiTransaction): Pair<Double, Double>? {
        fun valid(p: Pair<Double, Double>?): Pair<Double, Double>? =
            p?.takeIf { (la, lo) ->
                la.isFinite() && lo.isFinite() &&
                    la in -90.0..90.0 && lo in -180.0..180.0 &&
                    !(abs(la) < 0.0001 && abs(lo) < 0.0001)
            }
        val m = t.merchantLocation.trim()
        if (m.isNotBlank()) {
            valid(merchantPins[m])?.let { return it }
            valid(merchantGeo[m])?.let { return it }
            valid(storeMapCoords[m])?.let { return it }
        }
        return valid(samples[t.id]?.let { it.lat to it.lon })
    }

    fun placeLabelFor(t: com.enwei.ledgerly.ui.UiTransaction, preferDistrict: Boolean = false): String {
        val m = t.merchantLocation.trim()
        val d = t.district.trim()
        val n = t.note.trim()
        return if (preferDistrict) {
            d.ifBlank { m }.ifBlank { n }
        } else {
            m.ifBlank { d }.ifBlank { n }
        }.ifBlank { strings.tr("未填寫備註", "No note", "メモなし") }
    }

    val resolvedPins = remember(mapExpenses, samples, merchantPins, merchantGeo, storeMapCoords) {
        mapExpenses.mapNotNull { t -> coordsFor(t)?.let { t to it } }
            .groupBy { (t, _) -> placeLabelFor(t, preferDistrict = false) }
            .map { (place, entries) ->
                MapPin(
                    id = place,
                    lat = entries.map { it.second.first }.average(),
                    lon = entries.map { it.second.second }.average(),
                    label = place,
                    amount = entries.sumOf { it.first.amount },
                    category = entries.first().first.categoryMain,
                    count = entries.size,
                )
            }
            .sortedByDescending { it.amount }
    }

    val geoRows = mapExpenses.filter {
        coordsFor(it) != null || it.district.isNotBlank() || it.merchantLocation.isNotBlank()
    }
    val mapGrouped = geoRows.groupBy {
        placeLabelFor(it, preferDistrict = true)
    }.entries.map { (place, list) ->
        Triple(place, list.sumOf { it.amount }, list.size)
    }.sortedByDescending { it.second }

    val drawerBlur by animateFloatAsState(
        targetValue = if (periodPickerOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "stats_drawer_blur",
    )

    val chartPalette = remember(accentPrimary) { com.enwei.ledgerly.ui.components.ledgerlyChartPalette(accentPrimary) }
    var selectedSliceName by remember(chartMode, periodBadgeLabel) { mutableStateOf<String?>(null) }
    var catBudgetEditTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val parentCatIdByName = remember(state.categories) {
        state.categories.filter { it.parentId == null && !it.archived }.associate { it.name to it.id }
    }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rootHeightPx by remember { mutableIntStateOf(0) }
    var pieBottomPx by remember { mutableIntStateOf(0) }
    var subPick by remember(selectedSliceName) { mutableStateOf<String?>(null) }

    val filteredTx = remember(activeTransactions, chartMode) {
        activeTransactions.filter { it.kind == chartMode }
    }
    val rangeExpenseTotal = remember(activeTransactions) {
        activeTransactions.filter { it.kind == "EXPENSE" }.sumOf { it.amount }
    }
    val rangeIncomeTotal = remember(activeTransactions) {
        activeTransactions.filter { it.kind == "INCOME" }.sumOf { it.amount }
    }
    val totalAmt = remember(filteredTx) { filteredTx.sumOf { it.amount } }
    val slices = remember(filteredTx, totalAmt, chartPalette) {
        filteredTx.groupBy { it.categoryMain }
            .entries
            .map { (cat, list) -> Triple(cat, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }
            .let { l -> l to com.enwei.ledgerly.core.wholePercents(l.map { it.second }) }
            .let { (l, percents) -> l.mapIndexed { idx, (cat, sum, count) ->
                CategorySlice(
                    name = cat,
                    total = sum,
                    pct = if (totalAmt > 0.0) (sum / totalAmt).toFloat() else 0f,
                    count = count,
                    color = com.enwei.ledgerly.ui.components.ledgerlyChartColorAt(chartPalette, idx),
                    pctNum = percents[idx],
                )
            } }
    }

    val tabs = listOf(
        strings.tabCategories,
        strings.tabInsights,
    ) + if (state.settings.mapModule) listOf(strings.tabMap) else emptyList()

    val statsDensity = LocalDensity.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                rootCoords = it
                rootHeightPx = it.size.height
            },
    ) {
        val statsFocus = androidx.compose.ui.platform.LocalFocusManager.current
        val statsKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        SheetScaffold(
        title = strings.stats,
        backdropTitle = periodBadgeLabel,
        backdropMetricLabel = rangeBalanceTitle,
        backdropMetricValue = strings.money(rangeIncomeTotal - rangeExpenseTotal, masked = masked),
        backdropBadge = strings.stats,
        backLabel = strings.backToLedger,
        isLeftHandMode = state.settings.leftHanded,
        isPushScreen = true,
        pullToCloseEnabled = selectedSliceName == null && !periodPickerOpen && selectedPinId == null,
        showBackButton = true,
        onClose = onClose,
        headerExtra = {
            val periodChevronRot by animateFloatAsState(
                targetValue = if (periodPickerOpen) 180f else 0f,
                animationSpec = tween(durationMillis = 220),
                label = "stats_period_chevron",
            )
            HeaderGlassPill(
                onClick = { periodPickerOpen = !periodPickerOpen },
                tint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f),
                borderHighlightAlpha = if (ext.isDark) 0.16f else 0.70f,
                horizontalPadding = 10.dp,
                verticalPadding = 5.dp,
            ) {
                Text(
                    text = periodBadgeLabel,
                    style = MaterialTheme.typography.labelMedium.tabular,
                    fontWeight = FontWeight.SemiBold,
                    color = accentPrimary,
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = periodChevronRot },
                )
            }
        },
        overlayActive = periodPickerOpen,
        onOverlayDismiss = { periodPickerOpen = false },
        overlayContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(
                    visible = periodPickerOpen,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(160)),
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tint = com.enwei.ledgerly.ui.components.themedPanel(0.50f, 0.64f),
                        blurRadius = 26.dp,
                        borderOverride = BorderStroke(
                            0.8.dp,
                            Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.72f),
                        ),
                        shadowElevation = 10.dp,
                        showGlossyHighlight = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val opts = listOf(
                                    "MONTH" to (strings.tr("單月", "Month", "月")),
                                    "3M" to (strings.tr("近3月", "3M", "3か月")),
                                    "YEAR" to (strings.tr("今年", "Year", "今年")),
                                    "ALL" to (strings.tr("全部", "All", "すべて")),
                                    "CUSTOM" to (strings.tr("自訂", "Custom", "カスタム")),
                                )
                                opts.forEach { (key, lbl) ->
                                    GlassFilterPill(
                                        label = lbl,
                                        selected = statsRange == key,
                                        onClick = {
                                            statsRange = key
                                            if (key != "MONTH" && key != "CUSTOM") periodPickerOpen = false
                                        },
                                        horizontalPadding = 4.dp,
                                        centerText = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (statsRange == "CUSTOM") {
                                CustomPeriodRangeRow(
                                    startDate = customStartDate,
                                    endDate = customEndDate,
                                    isZh = isZh,
                                    onPickStart = { pickingDateTarget = 1 },
                                    onPickEnd = { pickingDateTarget = 2 },
                                )
                            }
                        }
                    }
                }
                PeriodPickerDrawer(
                    visible = periodPickerOpen && statsRange == "MONTH",
                    year = state.selectedYear,
                    selectedMonth = state.selectedMonth,
                    onYearChange = { newYear -> onSelectPeriod(newYear, state.selectedMonth) },
                    onSelectMonth = { newMonth ->
                        onSelectPeriod(state.selectedYear, newMonth)
                        periodPickerOpen = false
                    },
                )
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Segmented Tabs (Single bar — no stacked double segmented controls)
            GlassSegmentedControl(
                options = tabs,
                selectedIndex = selectedTab,
                onSelect = {
                    statsFocus.clearFocus(force = true)
                    statsKeyboard?.hide()
                    selectedTab = it
                    selectedSliceName = null
                    subPick = null
                    selectedPinId = null
                    periodPickerOpen = false
                    pickingDateTarget = 0
                },
                modifier = Modifier.padding(vertical = 4.dp),
            )

            val density = LocalDensity.current
            val listState = rememberLazyListState()
            val maxCollapsePx = with(density) { 148.dp.toPx() }
            var heroCollapseRaw by remember(selectedTab) { mutableFloatStateOf(0f) }
            var isNestedDragging by remember { mutableStateOf(false) }
            val cfgWidthDp = LocalConfiguration.current.screenWidthDp
            var expandedHeroHeightPx by remember(
                state.settings.fontStyle,
                state.settings.uiScale,
                density.fontScale,
                cfgWidthDp,
            ) { mutableIntStateOf(0) }
            val canCollapseStatsHero = selectedTab == 0 && slices.isNotEmpty()
            val canCollapseMap = false
            val canCollapseActiveHero = canCollapseStatsHero && selectedSliceName == null

            val snapStatsHero: (Float) -> Unit = remember(listState, canCollapseMap) {
                { vy ->
                    isNestedDragging = false
                    if (canCollapseMap) {
                        // Map auto-expands smoothly back upon finger release
                        heroCollapseRaw = 0f
                    } else if (vy > 850f &&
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

            LaunchedEffect(listState.isScrollInProgress, isNestedDragging, canCollapseMap) {
                if (!listState.isScrollInProgress && !isNestedDragging) {
                    if (canCollapseMap && heroCollapseRaw > 0.01f) {
                        heroCollapseRaw = 0f
                    } else if (!canCollapseMap && heroCollapseRaw in 0.03f..0.97f) {
                        heroCollapseRaw = if (heroCollapseRaw >= 0.42f) 1f else 0f
                    }
                }
            }

            val statsNestedScroll = remember(listState, maxCollapsePx, canCollapseActiveHero) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (!canCollapseActiveHero) return Offset.Zero
                        val dy = available.y
                        if (dy < 0f && heroCollapseRaw < 1f && (listState.canScrollForward || heroCollapseRaw > 0.01f)) {
                            isNestedDragging = true
                            val prev = heroCollapseRaw
                            heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                            return Offset(0f, -((heroCollapseRaw - prev) * maxCollapsePx))
                        }
                        if (dy > 0f && heroCollapseRaw > 0f &&
                            listState.firstVisibleItemIndex == 0 &&
                            listState.firstVisibleItemScrollOffset == 0
                        ) {
                            isNestedDragging = true
                            val prev = heroCollapseRaw
                            heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                            return Offset(0f, (prev - heroCollapseRaw) * maxCollapsePx)
                        }
                        return Offset.Zero
                    }

                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (!canCollapseActiveHero) return Offset.Zero
                        val dy = available.y
                        if (dy > 0f && heroCollapseRaw > 0f) {
                            isNestedDragging = true
                            val prev = heroCollapseRaw
                            heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                            return Offset(0f, (prev - heroCollapseRaw) * maxCollapsePx)
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        if (canCollapseActiveHero) snapStatsHero(available.y)
                        return Velocity.Zero
                    }
                }
            }

            val collapseProgress by animateFloatAsState(
                targetValue = if (canCollapseActiveHero) heroCollapseRaw else 0f,
                animationSpec = if (isNestedDragging) snap() else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "stats_hero_collapse",
            )

            val donutSweepAnim = remember { Animatable(0f) }
            LaunchedEffect(selectedTab, chartMode, statsRange, state.selectedPeriodLabel) {
                if (selectedTab == 0) {
                    donutSweepAnim.snapTo(0f)
                    donutSweepAnim.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
                }
            }

            // Collapsible Centered Enlarged Donut Hero + Mini Pill on Tab 0 (always kept visible even when empty so Expense <-> Income never changes shell)
            if (selectedTab == 0) {
                val pickedSlice = slices.firstOrNull { it.name == selectedSliceName }
                val sliceSweeps = remember(slices) {
                    if (slices.isEmpty()) return@remember emptyList<Float>()
                    val minDeg = if (slices.size > 1) 14f else 360f
                    val raw = slices.map { (it.pct * 360f).toFloat() }
                    val small = raw.count { it < minDeg }
                    val bigTotal = raw.filter { it >= minDeg }.sum().coerceAtLeast(0.001f)
                    val room = (360f - small * minDeg).coerceAtLeast(0f)
                    raw.map { if (it < minDeg) minDeg else it / bigTotal * room }
                }
                val sliceAngles = remember(sliceSweeps) {
                    var cur = -90f
                    sliceSweeps.map { sw ->
                        val pair = cur to (cur + sw)
                        cur += sw
                        pair
                    }
                }
                // 選中主分類的子分類：名稱與佔比（由大到小）
                val pickedSubs = remember(filteredTx, selectedSliceName) {
                    val name = selectedSliceName ?: return@remember emptyList<Pair<String, Float>>()
                    val l = filteredTx.filter { it.categoryMain == name }
                    val tot = l.sumOf { it.amount }.coerceAtLeast(0.0001)
                    l.groupBy { it.categorySub.ifBlank { name } }
                        .map { (k, v) -> k to (v.sumOf { it.amount } / tot).toFloat() }
                        .sortedByDescending { it.second }
                        .let { if (it.size <= 1) emptyList() else it }
                }
                val heroOutT = (collapseProgress / 0.45f).coerceIn(0f, 1f)
                val miniInT = ((collapseProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)
                val fallbackHeroPx = with(density) { 238.dp.toPx() }
                val effectiveHeroPx = if (expandedHeroHeightPx > 0) expandedHeroHeightPx.toFloat() else fallbackHeroPx
                val collapsedPillPx = with(density) { 46.dp.toPx() }
                val containerHeightDp = with(density) {
                    (effectiveHeroPx + (collapsedPillPx - effectiveHeroPx) * collapseProgress)
                        .coerceAtLeast(collapsedPillPx)
                        .toDp()
                }

                val isCollapsing = collapseProgress > 0.005f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isCollapsing && expandedHeroHeightPx > 0) {
                                Modifier.height(containerHeightDp).clipToBounds()
                            } else {
                                Modifier.wrapContentHeight()
                            },
                        )
                        .padding(top = 2.dp, bottom = 2.dp)
                        .onGloballyPositioned { pieCoords ->
                            val rc = rootCoords
                            pieBottomPx = if (rc != null && rc.isAttached && pieCoords.isAttached) {
                                rc.localBoundingBoxOf(pieCoords).bottom.toInt()
                            } else {
                                pieCoords.boundsInWindow().bottom.toInt()
                            }
                        }
                        .zIndex(2f),
                ) {
                    if (heroOutT < 0.99f) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tint = glassCardTint,
                            blurRadius = 22.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = if (ext.isDark) 4.dp else 10.dp,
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
                                    translationY = -heroOutT * with(density) { 10.dp.toPx() }
                                    alpha = (1f - heroOutT * 1.15f).coerceIn(0f, 1f)
                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(chartMode) {
                                        var dragged = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = { dragged = 0f },
                                            onHorizontalDrag = { _, d -> dragged += d },
                                            onDragEnd = {
                                                if (kotlin.math.abs(dragged) > 60.dp.toPx()) {
                                                    haptics.toggle()
                                                    chartMode = if (chartMode == "EXPENSE") "INCOME" else "EXPENSE"
                                                    selectedSliceName = null
                                                    subPick = null
                                                    periodPickerOpen = false
                                                }
                                            },
                                        )
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            if (selectedSliceName != null) {
                                                haptics.toggle()
                                                selectedSliceName = null
                                                subPick = null
                                            }
                                        },
                                    )
                                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // Top bar inside Hero Card: proportional title + frosted Expense | Income pill switch
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (pickedSlice != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(pickedSlice.color),
                                            )
                                        }
                                        FitText(
                                            text = pickedSlice?.name ?: (if (chartMode == "EXPENSE") rangeSpentTitle else rangeIncomeTitle),
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = pickedSlice?.color ?: colors.onSurface,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                        border = BorderStroke(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            listOf("EXPENSE" to strings.expense, "INCOME" to strings.income).forEach { (mKey, mLbl) ->
                                                val active = chartMode == mKey
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (active) accentPrimary.copy(alpha = if (ext.isDark) 0.22f else 0.14f) else Color.Transparent,
                                                    modifier = Modifier.pressableScale(
                                                        pressedScale = 0.94f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.TOGGLE,
                                                        onClick = {
                                                            if (chartMode != mKey) {
                                                                chartMode = mKey
                                                                selectedSliceName = null
                                                                subPick = null
                                                                periodPickerOpen = false
                                                            }
                                                        },
                                                    ),
                                                ) {
                                                    Text(
                                                        text = mLbl,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = if (active) accentPrimary else colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Enlarged Centered Donut (clean ring without inner %) — tap slice to open detail popup
                                val sweepFraction = donutSweepAnim.value
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp, bottom = 6.dp)
                                        .size(204.dp)
                                        .graphicsLayer {
                                            val s = 0.86f + 0.14f * sweepFraction
                                            scaleX = s
                                            scaleY = s
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(slices, pickedSubs) {
                                                detectTapGestures { offset ->
                                                    val cx = size.width / 2f
                                                    val cy = size.height / 2f
                                                    val dist = hypot(offset.x - cx, offset.y - cy)
                                                    val rOuter = min(cx, cy)
                                                    if (dist < rOuter * 0.44f || dist > rOuter * 1.02f) {
                                                        if (selectedSliceName != null) {
                                                            haptics.toggle()
                                                            selectedSliceName = null
                                                            subPick = null
                                                        }
                                                    } else {
                                                        var deg = (atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble()) * 180.0 / PI).toFloat()
                                                        if (deg < -90f) deg += 360f
                                                        val hitIdx = sliceAngles.indexOfFirst { (s, e) -> deg >= s && deg <= e }
                                                        if (hitIdx in slices.indices) {
                                                            val hitName = slices[hitIdx].name
                                                            haptics.toggle()
                                                            if (selectedSliceName == hitName && pickedSubs.isNotEmpty()) {
                                                                // 再點選中的那一塊：依角度選子分類，點同一段取消
                                                                val (s0, e0) = sliceAngles[hitIdx]
                                                                val f = ((deg - s0) / (e0 - s0)).coerceIn(0f, 1f)
                                                                var acc = 0f
                                                                val sub = pickedSubs.firstOrNull { acc += it.second; f <= acc }?.first ?: pickedSubs.last().first
                                                                subPick = if (subPick == sub) null else sub
                                                            } else {
                                                                selectedSliceName = if (selectedSliceName == hitName) null else hitName
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                    ) {
                                        val baseStroke = 20.dp.toPx()
                                        val diameter = min(size.width, size.height) - baseStroke * 1.3f
                                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                                        drawArc(
                                            color = colors.onSurface.copy(alpha = if (ext.isDark) 0.08f else 0.08f),
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = Size(diameter, diameter),
                                            style = Stroke(width = baseStroke * 0.72f),
                                        )
                                        if (slices.isEmpty()) {
                                            drawArc(
                                                color = accentPrimary.copy(alpha = 0.28f),
                                                startAngle = 0f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = Size(diameter, diameter),
                                                style = Stroke(
                                                    width = 1.5.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                                                ),
                                            )
                                        }
                                        val gapDeg = if (slices.size > 1) 2.4f else 0f
                                        val maxSweepEnd = -90f + 360f * sweepFraction
                                        slices.forEachIndexed { idx, slice ->
                                            val isSel = pickedSlice?.name == slice.name
                                            val startAngle = sliceAngles[idx].first + gapDeg / 2f
                                            if (startAngle < maxSweepEnd) {
                                                val sw = sliceSweeps[idx]
                                                val fullSweep = (sw - gapDeg).coerceAtLeast(1.8f)
                                                val visibleSweep = fullSweep.coerceAtMost((maxSweepEnd - startAngle).coerceAtLeast(0f))
                                                val drawColor = if (pickedSlice == null || isSel) slice.color else slice.color.copy(alpha = 0.28f)
                                                if (visibleSweep > 0.4f) {
                                                    if (isSel) {
                                                        drawArc(
                                                            color = slice.color.copy(alpha = 0.22f),
                                                            startAngle = startAngle,
                                                            sweepAngle = visibleSweep,
                                                            useCenter = false,
                                                            topLeft = topLeft,
                                                            size = Size(diameter, diameter),
                                                            style = Stroke(width = baseStroke * 1.30f, cap = StrokeCap.Butt),
                                                        )
                                                    }
                                                    if (isSel && pickedSubs.isNotEmpty()) {
                                                        // 依子分類拆段：同色、越小越淡，中間留細縫；選到的子分類最亮
                                                        var a0 = startAngle
                                                        val subGap = 1.6f
                                                        pickedSubs.forEachIndexed { si, (subName, frac) ->
                                                            val sw0 = visibleSweep * frac
                                                            val shade = (1f - si * 0.22f).coerceAtLeast(0.38f)
                                                            val dim = subPick != null && subPick != subName
                                                            drawArc(
                                                                color = slice.color.copy(alpha = if (dim) 0.30f else shade),
                                                                startAngle = a0,
                                                                sweepAngle = (sw0 - subGap).coerceAtLeast(0.6f),
                                                                useCenter = false,
                                                                topLeft = topLeft,
                                                                size = Size(diameter, diameter),
                                                                style = Stroke(width = baseStroke * (if (subPick == subName) 1.30f else 1.12f), cap = StrokeCap.Butt),
                                                            )
                                                            a0 += sw0
                                                        }
                                                    } else drawArc(
                                                        color = drawColor,
                                                        startAngle = startAngle,
                                                        sweepAngle = visibleSweep,
                                                        useCenter = false,
                                                        topLeft = topLeft,
                                                        size = Size(diameter, diameter),
                                                        style = Stroke(
                                                            width = if (isSel) baseStroke * 1.12f else baseStroke,
                                                            cap = StrokeCap.Butt,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (slices.isEmpty()) {
                                            Icon(
                                                imageVector = Icons.Rounded.PieChart,
                                                contentDescription = null,
                                                tint = accentPrimary.copy(alpha = 0.72f),
                                                modifier = Modifier.size(20.dp),
                                            )
                                            SpoilerMoneyText(
                                                amount = 0.0,
                                                masked = masked,
                                                compact = false,
                                                style = MaterialTheme.typography.headlineSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.onSurfaceVariant,
                                            )
                                            Text(
                                                text = "0 ${strings.tr("筆", "items", "件")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                                            )
                                        } else {
                                            Text(
                                                text = (if (pickedSlice != null && subPick != null) "${pickedSlice.name} · $subPick" else pickedSlice?.name)
                                                    ?: (if (chartMode == "EXPENSE") strings.expense else strings.income),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurfaceVariant,
                                            )
                                            val pickedDisplayAmt = if (pickedSlice != null && subPick != null) {
                                                filteredTx.filter {
                                                    it.categoryMain == pickedSlice.name &&
                                                        it.categorySub.ifBlank { pickedSlice.name } == subPick
                                                }.sumOf { it.amount }
                                            } else {
                                                pickedSlice?.total ?: totalAmt
                                            }
                                            SpoilerMoneyText(
                                                amount = pickedDisplayAmt,
                                                masked = masked,
                                                compact = false,
                                                style = MaterialTheme.typography.headlineSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = pickedSlice?.let { "${it.pctNum}% · ${it.count} ${strings.tr("筆", "items", "件")}" }
                                                    ?: "${filteredTx.size} ${strings.tr("筆", "items", "件")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = pickedSlice?.color ?: colors.onSurfaceVariant.copy(alpha = 0.8f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (miniInT > 0.01f && slices.isNotEmpty()) {
                        val topName = pickedSlice?.name ?: slices.first().name
                        val topPct = pickedSlice?.pctNum ?: slices.first().pctNum
                        LiquidGlassSurface(
                            shape = CircleShape,
                            tint = glassCardTint,
                            blurRadius = 18.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = if (ext.isDark) 3.dp else 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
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
                                    haptic = HapticStyle.NONE,
                                    onClick = { heroCollapseRaw = 0f },
                                ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = if (chartMode == "EXPENSE") rangeSpentTitle else rangeIncomeTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                    )
                                    SpoilerMoneyText(
                                        amount = pickedSlice?.total ?: totalAmt,
                                        masked = masked,
                                        compact = true,
                                        style = MaterialTheme.typography.titleSmall.tabular,
                                        color = colors.onSurface,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.05f),
                                    ) {
                                        Text(
                                            text = "$topName $topPct%",
                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp),
                                            color = colors.onSurfaceVariant,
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
            }

            BackHandler(enabled = periodPickerOpen || selectedPinId != null || selectedSliceName != null) {
                when {
                    periodPickerOpen -> periodPickerOpen = false
                    selectedPinId != null -> selectedPinId = null
                    selectedSliceName != null -> selectedSliceName = null
                }
            }

            // Fixed Top Map Panel (Map tab stays locked cleanly at top while merchant list scrolls below)
            if (selectedTab == 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(248.dp)
                        .padding(top = 4.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(0.75.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark), RoundedCornerShape(22.dp)),
                ) {
                    LedgerlyTileMap(
                        pins = resolvedPins,
                        dark = ext.isDark,
                        selectedPinId = selectedPinId,
                        focusTick = focusTick,
                        userLocation = userLocation,
                        fallbackCenter = fallbackCenter,
                        fallbackZoom = 14.5,
                        interactive = true,
                        twoFingerTransformOnly = true,
                        showControls = true,
                        onSelectPin = { pin -> selectedPinId = pin?.id },
                        modifier = Modifier.fillMaxSize(),
                    )

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        border = BorderStroke(0.75.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isZh) {
                                    if (resolvedPins.isEmpty()) "即時地圖" else "消費足跡  ${resolvedPins.size} 個地點"
                                } else {
                                    if (resolvedPins.isEmpty()) "Live Map" else "Footprints  ${resolvedPins.size} spots"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(statsNestedScroll)
                    .verticalScrollbar(listState)
                    .verticalEdgeFeather(
                        topFade = if (collapseProgress > 0.05f || listState.canScrollBackward) 14.dp else 0.dp,
                        bottomFade = 24.dp,
                        fadeTop = collapseProgress > 0.05f || listState.canScrollBackward,
                        fadeBottom = listState.canScrollForward,
                    ),
                // 圓餅圖卡片和下方分類卡之間留出和卡片間距一致的空間
                contentPadding = PaddingValues(top = if (selectedTab == 0) 12.dp else 6.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        if (slices.isEmpty()) {
                            item {
                                LedgerlyEmptyState(
                                    icon = Icons.Rounded.PieChart,
                                    title = strings.noEntriesInPeriod,
                                    description = strings.tapPlusHint,
                                    shimmerHint = strings.emptyHomeShimmer,
                                    fillHeight = false,
                                )
                            }
                        } else {
                            // Dense 2-column category cards (eliminated hollow middle cavern; tap to open GlassModalSheet popup)
                            item {
                                val pairedSlices = slices.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pairedSlices.forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            pair.forEach { slice ->
                                                val isSel = selectedSliceName == slice.name
                                                val pctNum = slice.pctNum
                                                val pctStr = if (slice.pct > 0f && pctNum == 0) "<1%" else "$pctNum%"
                                                val catBudgetMinor = if (chartMode == "EXPENSE") {
                                                    parentCatIdByName[slice.name]?.let { state.settings.budgets[it] } ?: 0L
                                                } else 0L
                                                val catBudgetRatio = if (catBudgetMinor > 0L) {
                                                    (slice.total / com.enwei.ledgerly.core.Money.toDouble(catBudgetMinor)).toFloat()
                                                } else 0f
                                                FrostedGlassCard(
                                                    shape = RoundedCornerShape(18.dp),
                                                    tint = if (isSel) {
                                                        slice.color.copy(alpha = if (ext.isDark) 0.22f else 0.14f)
                                                    } else {
                                                        glassCardTint
                                                    },
                                                    borderOverride = BorderStroke(
                                                        width = if (isSel) 1.dp else 0.65.dp,
                                                        color = if (isSel) slice.color else Color.White.copy(alpha = glassBorderAlpha),
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .pressableScale(
                                                            pressedScale = 0.96f,
                                                            shape = RoundedCornerShape(18.dp),
                                                            haptic = HapticStyle.TOGGLE,
                                                            onClick = {
                                                                selectedSliceName = if (isSel) null else slice.name
                                                            },
                                                        ),
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 11.dp, vertical = 9.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.weight(1f),
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(8.dp)
                                                                        .clip(CircleShape)
                                                                        .background(slice.color),
                                                                )
                                                                FitText(
                                                                    text = slice.name,
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    color = colors.onSurface,
                                                                )
                                                            }
                                                            Text(
                                                                text = pctStr,
                                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = if (isSel) slice.color else colors.secondary,
                                                            )
                                                        }
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            SpoilerMoneyText(
                                                                amount = slice.total,
                                                                masked = masked,
                                                                compact = true,
                                                                style = MaterialTheme.typography.labelLarge.tabular,
                                                                color = colors.onSurface,
                                                            )
                                                            Text(
                                                                text = strings.tr("${slice.count} 筆", "${slice.count}", "${slice.count} 件"),
                                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                                color = colors.onSurfaceVariant,
                                                            )
                                                        }
                                                        if (catBudgetMinor > 0L) {
                                                            val overWarn = catBudgetRatio * 100f >= state.settings.budgetAlertPct
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(top = 2.dp)
                                                                    .height(3.dp)
                                                                    .clip(CircleShape)
                                                                    .background(colors.onSurface.copy(alpha = if (ext.isDark) 0.12f else 0.08f)),
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth(catBudgetRatio.coerceIn(0f, 1f))
                                                                        .height(3.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (overWarn) colors.error else slice.color),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                            // 還沒選分類時，下方先列出金額最大的幾筆；點了分類就換成那個分類的明細
                            val biggest = filteredTx.sortedByDescending { it.amount }.take(5)
                            if (biggest.size > 1) item(key = "biggest") {
                                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (chartMode == "EXPENSE") strings.tr("花費最多的 ${biggest.size} 筆", "Top ${biggest.size} expenses", "支出の多い ${biggest.size} 件")
                                        else strings.tr("金額最高的 ${biggest.size} 筆收入", "Top ${biggest.size} income", "収入の多い ${biggest.size} 件"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                    FrostedGlassCard(shape = RoundedCornerShape(22.dp), tint = glassCardTint, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                                            biggest.forEachIndexed { idx, tx ->
                                                TransactionRow(tx = tx, masked = masked, showDateInSubtitle = true, onClick = { onEditTransaction(tx) })
                                                if (idx < biggest.lastIndex) HorizontalDivider(
                                                    modifier = Modifier.padding(start = 52.dp, end = 8.dp),
                                                    thickness = 0.6.dp,
                                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.30f else 0.40f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val expenses = activeTransactions.filter { it.kind == "EXPENSE" }
                        val peakTx = expenses.maxByOrNull { it.amount }
                        val peakSum = peakTx?.amount ?: 0.0
                        val topCatEntry = expenses.groupBy { it.categoryMain.ifBlank { "未分類" } }
                            .maxByOrNull { (_, rows) -> rows.sumOf { it.amount } }
                        val topCatName = topCatEntry?.key ?: "—"
                        val topCatSum = topCatEntry?.value?.sumOf { it.amount } ?: 0.0
                        val topMerchantEntry = expenses
                            .filter { it.merchantLocation.isNotBlank() || it.note.isNotBlank() }
                            .groupBy { it.merchantLocation.trim().ifBlank { it.note.trim() } }
                            .maxByOrNull { (_, rows) -> rows.size.toDouble() * 1_000_000.0 + rows.sumOf { it.amount } }
                        val topMerchantName = topMerchantEntry?.key ?: "—"
                        val topMerchantCount = topMerchantEntry?.value?.size ?: 0
                        val cap = state.monthlyBudgetCap.toDouble()
                        val pacePct = if (cap > 0.0) ((rangeExpenseTotal / cap) * 100.0).toFloat() else 0f
                        val savingsRate = if (rangeIncomeTotal > 0.0) {
                            ((rangeIncomeTotal - rangeExpenseTotal) / rangeIncomeTotal * 100.0).coerceIn(-99.0, 100.0)
                        } else {
                            0.0
                        }
                        // 日均除以經過的天數；長區間從第一筆紀錄算起，還沒開始記帳的日子不算
                        val today = LocalDate.now()
                        val firstRecord = state.transactions.minOfOrNull { it.dateIso }
                            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
                        val (avgFrom, avgTo) = when (statsRange) {
                            "3M" -> maxOf(threeMonthStartYm.atDay(1), firstRecord) to today
                            "YEAR" -> maxOf(LocalDate.of(today.year, 1, 1), firstRecord) to today
                            "ALL" -> firstRecord to today
                            "CUSTOM" -> minOf(customStartDate, customEndDate) to maxOf(customStartDate, customEndDate)
                            else -> YearMonth.of(state.selectedYear, state.selectedMonth).let { it.atDay(1) to it.atEndOfMonth() }
                        }
                        val avgDays = averageDays(avgFrom, avgTo, today)
                        val dailyAvg = Math.round(rangeExpenseTotal / avgDays.total.coerceAtLeast(1)).toDouble()
                        val weekendDays = expenses.filter {
                            val dow = runCatching { LocalDate.parse(it.dateIso).dayOfWeek.value }.getOrDefault(1)
                            dow >= 6
                        }
                        val weekdayDays = expenses.filter {
                            val dow = runCatching { LocalDate.parse(it.dateIso).dayOfWeek.value }.getOrDefault(1)
                            dow < 6
                        }
                        val weekendAvg = if (weekendDays.isEmpty()) 0.0 else weekendDays.sumOf { it.amount } / avgDays.weekends.coerceAtLeast(1)
                        val weekdayAvg = if (weekdayDays.isEmpty()) 0.0 else weekdayDays.sumOf { it.amount } / avgDays.weekdays.coerceAtLeast(1)

                        if (cap > 0.0) item {
                            FrostedGlassCard(
                                shape = RoundedCornerShape(22.dp),
                                tint = glassCardTint,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = rangePaceTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.onSurface,
                                            )
                                            if (statsRange == "MONTH") {
                                                val prevYm = YearMonth.of(state.selectedYear, state.selectedMonth).minusMonths(1).toString()
                                                val prevExpense = state.transactions
                                                    .filter {
                                                        it.kind == "EXPENSE" &&
                                                            it.dateIso.startsWith(prevYm) &&
                                                            it.accountId?.toString() !in state.settings.statsExcluded
                                                    }
                                                    .sumOf { it.amount }
                                                if (prevExpense > 0.0) {
                                                    val momPct = (((rangeExpenseTotal - prevExpense) / prevExpense) * 100.0).roundToInt()
                                                    val up = momPct > 0
                                                    val momColor = when {
                                                        momPct > 0 -> colors.error
                                                        momPct < 0 -> ext.success
                                                        else -> colors.onSurfaceVariant
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = momColor.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                                                    ) {
                                                        Text(
                                                            text = when {
                                                                up -> strings.tr("↑$momPct% 較上月", "↑$momPct% MoM", "↑$momPct% 前月比")
                                                                momPct < 0 -> strings.tr("↓${abs(momPct)}% 較上月", "↓${abs(momPct)}% MoM", "↓${abs(momPct)}% 前月比")
                                                                else -> strings.tr("持平", "Flat", "横ばい")
                                                            },
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                                                            color = momColor,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = if (pacePct >= state.settings.budgetAlertPct) {
                                                colors.error.copy(alpha = if (ext.isDark) 0.22f else 0.14f)
                                            } else {
                                                accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.12f)
                                            },
                                        ) {
                                            com.enwei.ledgerly.ui.components.SpoilerText(
                                                text = "${Math.round(pacePct)}%",
                                                masked = masked,
                                                style = MaterialTheme.typography.labelMedium.tabular.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (pacePct >= state.settings.budgetAlertPct) {
                                                    colors.error
                                                } else {
                                                    accentPrimary
                                                },
                                                contentAlignment = Alignment.Center,
                                                moteColor = (if (pacePct >= state.settings.budgetAlertPct) colors.error else accentPrimary).copy(alpha = 0.88f),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { (pacePct / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape),
                                        color = if (pacePct >= state.settings.budgetAlertPct) colors.error else accentPrimary,
                                        trackColor = colors.surfaceContainerHigh,
                                        gapSize = 0.dp,
                                        drawStopIndicator = {},
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = strings.spentLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            SpoilerMoneyText(
                                                amount = rangeExpenseTotal,
                                                masked = masked,
                                                style = MaterialTheme.typography.labelMedium.tabular,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = strings.tr("預算上限", "Budget", "予算上限"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            SpoilerMoneyText(
                                                amount = cap,
                                                masked = masked,
                                                style = MaterialTheme.typography.labelMedium.tabular,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Balanced 2×2 KPI Glass Grid (matches Home/Assets/Stocks card density & proportion)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    InsightKpiTile(
                                        dotColor = accentPrimary,
                                        label = strings.savingsRate,
                                        value = if (rangeIncomeTotal > 0.0) String.format("%.1f%%", savingsRate) else "—",
                                        detail = strings.tr("日均 ${strings.compact(dailyAvg, masked = false)}", "Daily ${strings.compact(dailyAvg, masked = false)}", "日平均 ${strings.compact(dailyAvg, masked = false)}"),
                                        masked = masked,
                                        maskValue = true,
                                        maskDetail = true,
                                        glassCardTint = glassCardTint,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                    InsightKpiTile(
                                        dotColor = colors.secondary,
                                        label = strings.topCategory,
                                        value = topCatName,
                                        detail = if (topCatSum > 0.0) strings.money(topCatSum, masked = false) else "—",
                                        masked = masked,
                                        maskValue = false,
                                        maskDetail = topCatSum > 0.0,
                                        glassCardTint = glassCardTint,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    InsightKpiTile(
                                        dotColor = colors.tertiary,
                                        label = strings.topMerchant,
                                        value = topMerchantName,
                                        detail = if (topMerchantCount > 0) strings.tr("$topMerchantCount 筆", "$topMerchantCount visits", "$topMerchantCount 回") else "—",
                                        masked = masked,
                                        maskValue = false,
                                        maskDetail = false,
                                        glassCardTint = glassCardTint,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                    InsightKpiTile(
                                        dotColor = colors.error,
                                        label = strings.peakExpense,
                                        value = if (peakSum > 0.0) strings.money(peakSum, masked = false) else "—",
                                        detail = peakTx?.let { "${it.dateIso.takeLast(5).replace('-', '/')} ${it.displayTitle(strings)}" } ?: "—",
                                        masked = masked,
                                        maskValue = peakSum > 0.0,
                                        maskDetail = false,
                                        glassCardTint = glassCardTint,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                            }
                        }

                        // Weekday vs Weekend Visual Comparison Card (unified 24dp segmented pill bar)
                        item {
                            val wkTotal = weekdayAvg + weekendAvg
                            val hasWkData = wkTotal > 0.0
                            val wkdayPct = if (hasWkData) ((weekdayAvg / wkTotal) * 100.0).roundToInt().coerceIn(0, 100) else 0
                            val wkendPct = if (hasWkData) (100 - wkdayPct).coerceIn(0, 100) else 0
                            val wkdayW = when {
                                wkdayPct in 1..29 && wkendPct > 0 -> 30f
                                wkendPct in 1..29 && wkdayPct > 0 -> 70f
                                else -> wkdayPct.toFloat().coerceAtLeast(1f)
                            }
                            val wkendW = (100f - wkdayW).coerceAtLeast(1f)
                            FrostedGlassCard(
                                shape = RoundedCornerShape(22.dp),
                                tint = glassCardTint,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = strings.tr("平日與週末日均", "Weekday vs Weekend", "平日と週末の日平均"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(24.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (!hasWkData) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(CircleShape)
                                                    .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.06f else 0.07f))
                                                    .border(0.75.dp, if (ext.isDark) ext.heroCardOnBg.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f), CircleShape),
                                            )
                                        } else {
                                            if (wkdayPct > 0) {
                                                val fg = if (ext.isDark) ext.brandForest else Color.White
                                                Box(
                                                    modifier = Modifier
                                                        .weight(wkdayW)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(accentPrimary),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    com.enwei.ledgerly.ui.components.SpoilerText(
                                                        text = strings.tr("平日 $wkdayPct%", "Wkday $wkdayPct%", "平日 $wkdayPct%"),
                                                        masked = masked,
                                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                        color = fg,
                                                        contentAlignment = Alignment.Center,
                                                        minFontSize = 9.5.sp,
                                                        moteColor = fg.copy(alpha = 0.88f),
                                                        modifier = Modifier.padding(horizontal = 8.dp),
                                                    )
                                                }
                                            }
                                            if (wkendPct > 0) {
                                                val fg = if (ext.isDark) colors.onSecondary else Color.White
                                                Box(
                                                    modifier = Modifier
                                                        .weight(wkendW)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(com.enwei.ledgerly.ui.theme.secondSegmentColors().first),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    com.enwei.ledgerly.ui.components.SpoilerText(
                                                        text = strings.tr("週末 $wkendPct%", "Wkend $wkendPct%", "週末 $wkendPct%"),
                                                        masked = masked,
                                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                        color = com.enwei.ledgerly.ui.theme.secondSegmentColors().second,
                                                        contentAlignment = Alignment.Center,
                                                        minFontSize = 9.5.sp,
                                                        moteColor = fg.copy(alpha = 0.88f),
                                                        modifier = Modifier.padding(horizontal = 8.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(
                                            Triple(strings.tr("平日日均", "Weekday avg", "平日平均"), weekdayAvg, accentPrimary),
                                            Triple(strings.tr("週末日均", "Weekend avg", "週末平均"), weekendAvg, com.enwei.ledgerly.ui.theme.secondSegmentColors().first),
                                        ).forEach { (lbl, amt, dot) ->
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f))
                                                    .border(0.55.dp, if (ext.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
                                                    Text(lbl, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                                }
                                                SpoilerMoneyText(
                                                    amount = Math.round(amt).toDouble(),
                                                    masked = masked,
                                                    style = MaterialTheme.typography.bodyMedium.tabular.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Spending Trend Bar Card (exact continuous timeline matching selected range, interactive tap/scrub)
                        val byDay = expenses.groupBy { it.dateIso }
                            .mapValues { (_, rows) -> rows.sumOf { it.amount } }
                        fun buildDaily(start: LocalDate, end: LocalDate): List<Pair<String, Double>> {
                            val out = ArrayList<Pair<String, Double>>()
                            var d = start
                            while (!d.isAfter(end)) {
                                val iso = d.toString()
                                out.add(iso to (byDay[iso] ?: 0.0))
                                d = d.plusDays(1)
                            }
                            return out
                        }
                        fun buildMonthly(startYm: YearMonth, endYm: YearMonth): List<Pair<String, Double>> {
                            val ymMap = java.util.TreeMap<String, Double>()
                            var m = startYm
                            while (!m.isAfter(endYm)) {
                                ymMap[m.toString()] = 0.0
                                m = m.plusMonths(1)
                            }
                            byDay.forEach { (iso, amt) ->
                                val key = iso.take(7)
                                if (key in ymMap) {
                                    ymMap[key] = (ymMap[key] ?: 0.0) + amt
                                }
                            }
                            return ymMap.entries.map { it.key to it.value }
                        }
                        fun buildWeekly(start: LocalDate, end: LocalDate): List<Pair<String, Double>> {
                            val wkMap = java.util.TreeMap<String, Double>()
                            var d = start
                            while (!d.isAfter(end)) {
                                val wkStart = d.minusDays((d.dayOfWeek.value - 1).toLong())
                                val key = (if (wkStart.isBefore(start)) start else wkStart).toString()
                                wkMap[key] = (wkMap[key] ?: 0.0) + (byDay[d.toString()] ?: 0.0)
                                d = d.plusDays(1)
                            }
                            return wkMap.entries.map { it.key to it.value }
                        }
                        val (trendGranularity, dailyTotals) = when (statsRange) {
                            "MONTH" -> {
                                val ym = YearMonth.of(state.selectedYear, state.selectedMonth)
                                "DAILY" to buildDaily(ym.atDay(1), ym.atEndOfMonth())
                            }
                            "3M" -> {
                                val endYm = YearMonth.now()
                                "MONTHLY" to buildMonthly(endYm.minusMonths(2), endYm)
                            }
                            "YEAR" -> {
                                val yr = LocalDate.now().year
                                "MONTHLY" to buildMonthly(YearMonth.of(yr, 1), YearMonth.of(yr, 12))
                            }
                            "CUSTOM" -> {
                                val lo = minOf(customStartDate, customEndDate)
                                val hi = maxOf(customStartDate, customEndDate)
                                val spanDays = ChronoUnit.DAYS.between(lo, hi)
                                when {
                                    spanDays <= 35L -> "DAILY" to buildDaily(lo, hi)
                                    spanDays <= 120L -> "WEEKLY" to buildWeekly(lo, hi)
                                    else -> "MONTHLY" to buildMonthly(YearMonth.from(lo), YearMonth.from(hi))
                                }
                            }
                            else -> {
                                val dates = byDay.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sorted()
                                if (dates.isEmpty()) "MONTHLY" to emptyList()
                                else {
                                    val spanDays = ChronoUnit.DAYS.between(dates.first(), dates.last())
                                    if (spanDays <= 31L) "DAILY" to buildDaily(dates.first(), dates.last())
                                    else "MONTHLY" to buildMonthly(YearMonth.from(dates.first()), YearMonth.from(dates.last()))
                                }
                            }
                        }
                        if (dailyTotals.isNotEmpty()) {
                            item(key = "insights_trend_card") {
                                val maxDayAmt = dailyTotals.maxOf { it.second }.coerceAtLeast(1.0)
                                // 虛線和上方日均同一個算法：沒花錢的日子也算，還沒到的不算
                                val elapsedBuckets = if (trendGranularity == "DAILY") avgDays.total else dailyTotals.count { (key, _) ->
                                    key >= avgFrom.toString().take(key.length) && key <= today.toString().take(key.length)
                                }
                                val bucketAvg = dailyTotals.sumOf { it.second } / elapsedBuckets.coerceAtLeast(1)
                                var selectedTrendIdx by remember(
                                    statsRange,
                                    state.selectedYear,
                                    state.selectedMonth,
                                    customStartDate,
                                    customEndDate,
                                    dailyTotals.size,
                                ) { mutableStateOf<Int?>(null) }

                                fun fmtAxisLabel(k: String): String =
                                    if (k.length == 7) k.replace("-", "/") else k.takeLast(5).replace("-", "/")

                                val trendTitle = when (statsRange) {
                                    "MONTH" -> strings.tr("本月每日消費趨勢", "This Month Daily Trend", "今月の日別支出推移")
                                    "3M" -> strings.tr("近三月消費趨勢", "3-Month Spending Trend", "直近3か月の支出推移")
                                    "YEAR" -> strings.tr("本年度每月消費趨勢", "This Year Monthly Trend", "今年の月別支出推移")
                                    "ALL" -> strings.tr("全部消費趨勢", "All-Time Spending Trend", "全期間の支出推移")
                                    else -> strings.tr("區間消費趨勢", "Period Spending Trend", "期間の支出推移")
                                }
                                val avgHintLabel = when (trendGranularity) {
                                    "MONTHLY" -> strings.tr("虛線為月均", "Dashed avg/mo", "点線は月平均")
                                    "WEEKLY" -> strings.tr("虛線為週均", "Dashed avg/wk", "点線は週平均")
                                    else -> strings.tr("虛線為日均", "Dashed avg/day", "点線は日平均")
                                }
                                val activeEntry = selectedTrendIdx?.let { dailyTotals.getOrNull(it) }

                                FrostedGlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = trendTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                modifier = Modifier.clickable(
                                                    enabled = activeEntry != null,
                                                    onClick = { selectedTrendIdx = null },
                                                ),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (activeEntry != null) {
                                                        Text(
                                                            text = fmtAxisLabel(activeEntry.first),
                                                            style = MaterialTheme.typography.labelSmall.tabular,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = accentPrimary,
                                                        )
                                                        SpoilerMoneyText(
                                                            amount = activeEntry.second,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular,
                                                            color = accentPrimary,
                                                        )
                                                    } else {
                                                        Text(
                                                            text = strings.tr("最高", "Peak", "最高"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = accentPrimary,
                                                        )
                                                        SpoilerMoneyText(
                                                            amount = maxDayAmt,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular,
                                                            color = accentPrimary,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(82.dp)
                                                .pointerInput(dailyTotals) {
                                                    detectTapGestures { pos ->
                                                        val n = dailyTotals.size
                                                        if (n <= 0 || size.width <= 0) return@detectTapGestures
                                                        val slotW = size.width.toFloat() / n
                                                        val idx = (pos.x / slotW).toInt().coerceIn(0, n - 1)
                                                        haptics.selection()
                                                        selectedTrendIdx = if (selectedTrendIdx == idx) null else idx
                                                    }
                                                }
                                                .pointerInput(dailyTotals) {
                                                    var lastIdx = -1
                                                    detectHorizontalDragGestures(
                                                        onDragStart = { pos ->
                                                            val n = dailyTotals.size
                                                            if (n <= 0 || size.width <= 0) return@detectHorizontalDragGestures
                                                            val idx = (pos.x / (size.width.toFloat() / n)).toInt().coerceIn(0, n - 1)
                                                            lastIdx = idx
                                                            selectedTrendIdx = idx
                                                            haptics.selection()
                                                        },
                                                        onHorizontalDrag = { change, _ ->
                                                            val n = dailyTotals.size
                                                            if (n <= 0 || size.width <= 0) return@detectHorizontalDragGestures
                                                            change.consume()
                                                            val idx = (change.position.x / (size.width.toFloat() / n)).toInt().coerceIn(0, n - 1)
                                                            if (idx != lastIdx) {
                                                                lastIdx = idx
                                                                selectedTrendIdx = idx
                                                                haptics.selection()
                                                            }
                                                        },
                                                    )
                                                },
                                        ) {
                                            val count = dailyTotals.size
                                            val slotW = size.width / count.coerceAtLeast(1)
                                            val barW = (slotW * 0.60f).coerceIn(3.dp.toPx(), 20.dp.toPx())
                                            val avgY = (size.height * (1f - (bucketAvg / maxDayAmt).toFloat().coerceIn(0f, 1f)))
                                            drawLine(
                                                color = colors.outline.copy(alpha = 0.45f),
                                                start = Offset(0f, avgY),
                                                end = Offset(size.width, avgY),
                                                strokeWidth = 1.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                            )
                                            selectedTrendIdx?.let { sIdx ->
                                                val sx = sIdx * slotW + slotW / 2f
                                                drawLine(
                                                    color = accentPrimary.copy(alpha = 0.28f),
                                                    start = Offset(sx, 0f),
                                                    end = Offset(sx, size.height),
                                                    strokeWidth = 1.dp.toPx(),
                                                )
                                            }
                                            val hasSel = selectedTrendIdx != null
                                            dailyTotals.forEachIndexed { idx, (_, amt) ->
                                                val bx = idx * slotW + (slotW - barW) / 2f
                                                val isSel = selectedTrendIdx == idx
                                                if (amt <= 0.0) {
                                                    val tickH = 2.dp.toPx()
                                                    drawRoundRect(
                                                        color = if (isSel) accentPrimary else colors.onSurface.copy(alpha = if (hasSel) 0.10f else 0.16f),
                                                        topLeft = Offset(bx, size.height - tickH),
                                                        size = Size(barW, tickH),
                                                        cornerRadius = CornerRadius(tickH / 2f, tickH / 2f),
                                                    )
                                                } else {
                                                    val hFrac = (amt / maxDayAmt).toFloat().coerceIn(0.06f, 1f)
                                                    val bh = size.height * hFrac
                                                    val by = size.height - bh
                                                    val isPeak = amt >= maxDayAmt * 0.999
                                                    val barColor = when {
                                                        isSel -> accentPrimary
                                                        hasSel -> accentPrimary.copy(alpha = if (ext.isDark) 0.24f else 0.20f)
                                                        isPeak -> accentPrimary
                                                        else -> accentPrimary.copy(alpha = if (ext.isDark) 0.46f else 0.38f)
                                                    }
                                                    drawRoundRect(
                                                        color = barColor,
                                                        topLeft = Offset(bx, by),
                                                        size = Size(barW, bh),
                                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                                    )
                                                    if (isSel) {
                                                        drawCircle(
                                                            color = accentPrimary,
                                                            radius = 3.dp.toPx(),
                                                            center = Offset(bx + barW / 2f, (by - 5.dp.toPx()).coerceAtLeast(3.dp.toPx())),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = fmtAxisLabel(dailyTotals.first().first),
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                color = colors.onSurfaceVariant,
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Text(
                                                    text = avgHintLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                                SpoilerMoneyText(
                                                    amount = Math.round(bucketAvg).toDouble(),
                                                    masked = masked,
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = fmtAxisLabel(dailyTotals.last().first),
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Top Payment Accounts Breakdown Card
                        val accountSpendRows = expenses
                            .groupBy { it.accountName.ifBlank { strings.tr("預設帳戶", "Default", "既定の口座") } }
                            .entries
                            .map { (acct, rows) -> acct to rows.sumOf { it.amount } }
                            .sortedByDescending { it.second }
                            .take(4)
                        if (accountSpendRows.isNotEmpty() && rangeExpenseTotal > 0.0) {
                            item {
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = strings.tr("帳戶支出分布", "Spending by Account", "口座別の支出"),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                        )
                                        accountSpendRows.forEach { (acct, amt) ->
                                            val share = (amt / rangeExpenseTotal).toFloat().coerceIn(0f, 1f)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    FitText(
                                                        text = acct,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.onSurface,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        SpoilerMoneyText(
                                                            amount = amt,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelMedium.tabular,
                                                            color = colors.onSurface,
                                                        )
                                                        Text(
                                                            text = "${(share * 100f).roundToInt()}%",
                                                            style = MaterialTheme.typography.labelSmall.tabular,
                                                            color = accentPrimary,
                                                        )
                                                    }
                                                }
                                                LinearProgressIndicator(
                                                    progress = { share },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(6.dp)
                                                        .clip(CircleShape),
                                                    color = accentPrimary,
                                                    trackColor = colors.surfaceContainerHigh,
                                                    gapSize = 0.dp,
                                                    drawStopIndicator = {},
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (mapGrouped.isEmpty()) {
                            item {
                                LedgerlyEmptyState(
                                    icon = Icons.Rounded.Map,
                                    title = strings.tr("此期間尚無消費地點足跡", "No Location Footprints Yet", "この期間の支出場所はまだありません"),
                                    description = strings.tr(
                                        "在記帳時加入店家名稱，並開啟定位或同步商店地圖後，消費點位會自動標註在上方地圖。",
                                        "Add merchant names with location hints to plot spending clusters on the live map.",
                                        "店名と位置情報を追加すると地図に表示されます。",
                                    ),
                                    shimmerHint = strings.emptyHomeShimmer,
                                )
                            }
                        } else {
                            item {
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    AnimatedContent(
                                        targetState = selectedPinId,
                                        transitionSpec = {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                        },
                                        label = "map_merchant_inline_switch",
                                    ) { activePlace ->
                                        if (activePlace == null) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                            ) {
                                                mapGrouped.forEachIndexed { idx, (place, amt, count) ->
                                                    val hasPin = resolvedPins.any { it.id == place }
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .pressableScale(
                                                                pressedScale = 0.985f,
                                                                shape = RoundedCornerShape(14.dp),
                                                                haptic = HapticStyle.TOGGLE,
                                                                onClick = {
                                                                    selectedPinId = place
                                                                    if (hasPin) focusTick++
                                                                },
                                                            )
                                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .padding(end = 12.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.LocationOn,
                                                                contentDescription = null,
                                                                tint = colors.secondary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                FitText(
                                                                    text = place,
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    color = colors.onSurface,
                                                                )
                                                                FitText(
                                                                    text = strings.tr("$count 筆消費", "$count visits", "$count 回"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = colors.onSurfaceVariant,
                                                                )
                                                            }
                                                        }
                                                        SpoilerMoneyText(
                                                            amount = amt,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.titleSmall.tabular,
                                                            color = colors.onSurface,
                                                        )
                                                    }
                                                    if (idx < mapGrouped.lastIndex) {
                                                        HorizontalDivider(
                                                            modifier = Modifier.padding(start = 44.dp, end = 16.dp),
                                                            thickness = 0.75.dp,
                                                            color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.42f else 0.48f),
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            val entries = mapExpenses.filter { t ->
                                                placeLabelFor(t, preferDistrict = false) == activePlace ||
                                                    placeLabelFor(t, preferDistrict = true) == activePlace
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 5.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .pressableScale(
                                                            pressedScale = 0.98f,
                                                            shape = RoundedCornerShape(14.dp),
                                                            haptic = HapticStyle.TOGGLE,
                                                            onClick = { selectedPinId = null },
                                                        )
                                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                            contentDescription = strings.tr("返回", "Back", "戻る"),
                                                            tint = accentPrimary,
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        FitText(
                                                            text = activePlace,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.onSurface,
                                                        )
                                                    }
                                                    Text(
                                                        text = strings.tr("${entries.size} 筆", "${entries.size} visits", "${entries.size} 回"),
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        color = accentPrimary,
                                                    )
                                                }
                                                HorizontalDivider(
                                                    thickness = 0.75.dp,
                                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.48f),
                                                )
                                                entries.forEachIndexed { eIdx, entry ->
                                                    TransactionRow(
                                                        tx = entry,
                                                        masked = masked,
                                                        showDateInSubtitle = true,
                                                        modifier = Modifier.padding(horizontal = 8.dp),
                                                        onClick = { onEditTransaction(entry) },
                                                    )
                                                    if (eIdx < entries.lastIndex) {
                                                        HorizontalDivider(
                                                            modifier = Modifier.padding(start = 56.dp, end = 12.dp),
                                                            thickness = 0.75.dp,
                                                            color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.34f else 0.44f),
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
        }
    }
    }

    val openSliceName = selectedSliceName
    AnimatedVisibility(
        visible = openSliceName != null,
        enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(140)),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .zIndex(20f),
    ) {
        openSliceName?.let { activeCatName ->
            val allCatEntries = filteredTx.filter { it.categoryMain == activeCatName }
            // 子分類細項：同一個主分類底下再依子分類拆開，點一下只看那個子分類
            val subTotals = remember(allCatEntries) {
                allCatEntries.groupBy { it.categorySub.ifBlank { activeCatName } }
                    .map { (k, l) -> Triple(k, l.sumOf { it.amount }, l.size) }
                    .sortedByDescending { it.second }
            }
            val subPercents = remember(subTotals) { com.enwei.ledgerly.core.wholePercents(subTotals.map { it.second }) }
            val catEntries = if (subPick == null) allCatEntries else allCatEntries.filter { it.categorySub.ifBlank { activeCatName } == subPick }
            val activeSlice = slices.firstOrNull { it.name == activeCatName }
            val availPx = (rootHeightPx - pieBottomPx - with(statsDensity) { 8.dp.roundToPx() })
                .coerceAtLeast(with(statsDensity) { 120.dp.roundToPx() })
            val panelMaxH = with(statsDensity) { availPx.toDp() }
            SliceBelowPanel(
                maxHeight = panelMaxH,
                onDismiss = {
                    selectedSliceName = null
                    subPick = null
                },
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (activeSlice != null) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(activeSlice.color),
                            )
                        }
                        Text(
                            text = activeCatName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = strings.tr("${catEntries.size} 筆", "${catEntries.size}", "${catEntries.size} 件"),
                            style = MaterialTheme.typography.labelMedium.tabular,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    if (activeSlice != null) {
                        val catId = if (chartMode == "EXPENSE") parentCatIdByName[activeCatName] else null
                        val existingBudget = catId?.let { state.settings.budgets[it] } ?: 0L
                        val displayAmt = if (subPick == null) activeSlice.total else catEntries.sumOf { it.amount }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (catId != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                    border = BorderStroke(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                                    modifier = Modifier.pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.TOGGLE,
                                        onClick = { catBudgetEditTarget = catId to activeCatName },
                                    ),
                                ) {
                                    Text(
                                        text = if (existingBudget > 0L) {
                                            strings.tr(
                                                "預算 ${com.enwei.ledgerly.core.Money.withSymbol(existingBudget, state.settings.baseCurrency)}",
                                                "Cap ${com.enwei.ledgerly.core.Money.withSymbol(existingBudget, state.settings.baseCurrency)}",
                                                "予算 ${com.enwei.ledgerly.core.Money.withSymbol(existingBudget, state.settings.baseCurrency)}",
                                            )
                                        } else {
                                            strings.tr("設預算", "Budget", "予算設定")
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            SpoilerMoneyText(
                                amount = displayAmt,
                                masked = masked,
                                style = MaterialTheme.typography.titleMedium.tabular,
                                color = activeSlice.color,
                            )
                        }
                    }
                }
                if (subTotals.size > 1 && activeSlice != null) {
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item(key = "__all__") {
                            val selectedAll = subPick == null
                            Surface(
                                shape = CircleShape,
                                color = if (selectedAll) activeSlice.color.copy(alpha = if (ext.isDark) 0.24f else 0.16f)
                                else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                                border = BorderStroke(
                                    width = if (selectedAll) 0.9.dp else 0.6.dp,
                                    color = if (selectedAll) activeSlice.color else Color.White.copy(alpha = glassBorderAlpha),
                                ),
                                modifier = Modifier.pressableScale(
                                    pressedScale = 0.94f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.TOGGLE,
                                    onClick = { subPick = null },
                                ),
                            ) {
                                Text(
                                    text = strings.tr("全部", "All", "すべて"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selectedAll) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selectedAll) activeSlice.color else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        items(subTotals.size, key = { subTotals[it].first }) { si ->
                            val (subName, subAmt, _) = subTotals[si]
                            val isSubSel = subPick == subName
                            val subPctNum = subPercents[si]
                            val subPctStr = if (subAmt > 0.0 && subPctNum == 0) "<1%" else "$subPctNum%"
                            Surface(
                                shape = CircleShape,
                                color = if (isSubSel) activeSlice.color.copy(alpha = if (ext.isDark) 0.24f else 0.16f)
                                else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                                border = BorderStroke(
                                    width = if (isSubSel) 0.9.dp else 0.6.dp,
                                    color = if (isSubSel) activeSlice.color else Color.White.copy(alpha = glassBorderAlpha),
                                ),
                                modifier = Modifier.pressableScale(
                                    pressedScale = 0.94f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.TOGGLE,
                                    onClick = { subPick = if (isSubSel) null else subName },
                                ),
                            ) {
                                Text(
                                    text = "$subName $subPctStr",
                                    style = MaterialTheme.typography.labelSmall.tabular,
                                    fontWeight = if (isSubSel) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSubSel) activeSlice.color else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.48f),
                )
                val catListState = rememberLazyListState()
                // 「往下滑還有幾筆」浮在清單底部、不佔版面：捲動時清單高度不變，不會抖、捲軸也不會跳
                Box(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                LazyColumn(
                    state = catListState,
                    contentPadding = PaddingValues(bottom = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScrollbar(catListState, outset = 18.dp, endInset = 2.dp)
                        .verticalEdgeFeather(
                            topFade = if (catListState.canScrollBackward) 10.dp else 0.dp,
                            bottomFade = 24.dp,
                            fadeTop = catListState.canScrollBackward,
                            fadeBottom = catListState.canScrollForward,
                        ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(catEntries.size) { idx ->
                        val entry = catEntries[idx]
                        TransactionRow(
                            tx = entry,
                            masked = masked,
                            showDateInSubtitle = true,
                            onClick = {
                                selectedSliceName = null
                                onEditTransaction(entry)
                            },
                        )
                        if (idx < catEntries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 52.dp, end = 8.dp),
                                thickness = 0.6.dp,
                                color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.30f else 0.40f),
                            )
                        }
                    }
                }
                }
            }
        }
        }
    }

    if (pickingDateTarget != 0) {
        val isStart = pickingDateTarget == 1
        ThemedDatePickerDialog(
            initialDate = if (isStart) customStartDate else customEndDate,
            title = if (isStart) (strings.tr("選擇開始日期", "Start Date", "開始日を選択")) else (strings.tr("選擇結束日期", "End Date", "終了日を選択")),
            isZh = isZh,
            onDismiss = { pickingDateTarget = 0 },
            onConfirm = { picked ->
                if (isStart) customStartDate = picked else customEndDate = picked
                pickingDateTarget = 0
            },
        )
    }

    catBudgetEditTarget?.let { (catId, catName) ->
        val existingMinor = state.settings.budgets[catId] ?: 0L
        val existingWhole = if (existingMinor > 0L) com.enwei.ledgerly.core.Money.toDouble(existingMinor).toLong().coerceAtLeast(1L) else 5000L
        var budgetValue by remember(catId, existingMinor) { mutableStateOf(existingWhole) }
        val activeBtnBg = if (ext.isDark) ext.brandLime else ext.brandForest
        val activeBtnFg = if (ext.isDark) ext.brandForest else Color.White
        GlassModalSheet(
            onDismissRequest = { catBudgetEditTarget = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.tr("「$catName」每月預算", "$catName Monthly Budget", "$catName の月間予算"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                com.enwei.ledgerly.ui.screens.BudgetWheelPicker(
                    currentBudget = budgetValue,
                    isDark = ext.isDark,
                    isZh = isZh,
                    activeBg = activeBtnBg,
                    activeFg = activeBtnFg,
                    onSelectBudget = { budgetValue = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (existingMinor > 0L) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                haptics.tap()
                                onSetCategoryBudget(catId, null)
                                catBudgetEditTarget = null
                            },
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, colors.error.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.tr("清除預算", "Clear", "クリア"), color = colors.error)
                        }
                    } else {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { catBudgetEditTarget = null },
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.dismiss, color = colors.onSurface)
                        }
                    }
                    androidx.compose.material3.Button(
                        onClick = {
                            haptics.confirm()
                            val minor = com.enwei.ledgerly.core.Money.toMinor(budgetValue.coerceIn(1L, 999_999_999L).toDouble())
                            onSetCategoryBudget(catId, minor)
                            catBudgetEditTarget = null
                        },
                        shape = CircleShape,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = activeBtnBg,
                            contentColor = activeBtnFg,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
    }
}

@Composable
private fun InsightKpiTile(
    dotColor: Color,
    label: String,
    value: String,
    detail: String,
    masked: Boolean,
    maskValue: Boolean,
    maskDetail: Boolean,
    glassCardTint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    FrostedGlassCard(
        shape = RoundedCornerShape(20.dp),
        tint = glassCardTint,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            // 標題貼上緣、說明貼下緣：中英文字行高不同，左右兩格仍對齊
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.heightIn(min = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                FitText(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (maskValue) {
                    com.enwei.ledgerly.ui.components.SpoilerText(
                        text = value,
                        masked = masked,
                        style = MaterialTheme.typography.titleMedium.tabular.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        moteColor = colors.onSurface.copy(alpha = 0.80f),
                    )
                } else {
                    FitText(
                        text = value,
                        style = MaterialTheme.typography.titleMedium.tabular,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        minFontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (maskDetail) {
                com.enwei.ledgerly.ui.components.SpoilerText(
                    text = detail,
                    masked = masked,
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = colors.onSurfaceVariant,
                    moteColor = colors.onSurfaceVariant.copy(alpha = 0.80f),
                )
            } else {
                FitText(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** 圓餅下方的明細面板：在同一個根容器內從底部展開，支援下滑關閉，嚴格限制高度低於圓餅底部，不蓋住圓餅、點別的扇形可直接切換 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SliceBelowPanel(
    maxHeight: androidx.compose.ui.unit.Dp,
    onDismiss: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val ext = com.enwei.ledgerly.ui.theme.LedgerlyTheme.colors
    val haptics = LocalLedgerlyHaptics.current
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { com.enwei.ledgerly.ui.components.PullToClose.thresholdPx(maxHeight.toPx(), density.density) }
    val latestOnDismiss by androidx.compose.runtime.rememberUpdatedState(onDismiss)
    var dragY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var crossedThreshold by remember { mutableStateOf(false) }

    val animatedDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "slice_panel_drag_y",
    )

    val pullToDismiss = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && dragY > 0f) {
                    if (available.y < 0f) {
                        isDragging = true
                        val prev = dragY
                        dragY = (dragY + available.y).coerceAtLeast(0f)
                        return Offset(0f, dragY - prev)
                    } else if (available.y > 0f) {
                        isDragging = true
                        dragY = (dragY + available.y).coerceAtLeast(0f)
                        val over = dragY > dismissThresholdPx
                        if (over && !crossedThreshold) {
                            crossedThreshold = true
                            haptics.threshold()
                        } else if (!over && crossedThreshold) {
                            crossedThreshold = false
                        }
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    isDragging = true
                    dragY = (dragY + available.y).coerceAtLeast(0f)
                    val over = dragY > dismissThresholdPx
                    if (over && !crossedThreshold) {
                        crossedThreshold = true
                        haptics.threshold()
                    } else if (!over && crossedThreshold) {
                        crossedThreshold = false
                    }
                    return available
                }
                return available
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (com.enwei.ledgerly.ui.components.PullToClose.shouldClose(dragY, dismissThresholdPx)) {
                    isDragging = false
                    crossedThreshold = false
                    latestOnDismiss()
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (com.enwei.ledgerly.ui.components.PullToClose.shouldClose(dragY, dismissThresholdPx)) {
                    isDragging = false
                    crossedThreshold = false
                    latestOnDismiss()
                } else {
                    isDragging = false
                    crossedThreshold = false
                    dragY = 0f
                }
                return available
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = com.enwei.ledgerly.ui.components.themedPanel(1f, 1f),
        shadowElevation = 16.dp,
        border = BorderStroke(
            0.8.dp,
            if (crossedThreshold) androidx.compose.ui.graphics.SolidColor(ext.brandLime.copy(alpha = 0.65f)) else com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .offset { IntOffset(0, animatedDragY.roundToInt()) }
            .nestedScroll(pullToDismiss)
            .pointerInput(dismissThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                        if (!change.isConsumed && overSlop.y > 0f && overSlop.y > abs(overSlop.x) * 1.4f) {
                            change.consume()
                            isDragging = true
                            dragY = (dragY + overSlop.y).coerceAtLeast(0f)
                        }
                    }
                    if (dragStart != null && isDragging) {
                        verticalDrag(dragStart.id) { change ->
                            if (!change.isConsumed) {
                                val dy = change.positionChange().y
                                change.consume()
                                dragY = (dragY + dy).coerceAtLeast(0f)
                                val over = dragY > dismissThresholdPx
                                if (over && !crossedThreshold) {
                                    crossedThreshold = true
                                    haptics.threshold()
                                } else if (!over && crossedThreshold) {
                                    crossedThreshold = false
                                }
                            }
                        }
                        isDragging = false
                        if (dragY > dismissThresholdPx) {
                            crossedThreshold = false
                            latestOnDismiss()
                        } else {
                            crossedThreshold = false
                            dragY = 0f
                        }
                    }
                }
            },
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.foundation.LocalOverscrollConfiguration provides null,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 4.dp),
                content = content,
            )
        }
    }
}
