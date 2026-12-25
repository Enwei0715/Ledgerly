package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.moreBelowCue
import com.enwei.ledgerly.ui.components.sheetListMaxHeight
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.components.AccountEditorModal
import com.enwei.ledgerly.ui.components.AccountFormField
import com.enwei.ledgerly.ui.components.CustomPeriodRangeRow
import com.enwei.ledgerly.ui.components.FitText
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.PeriodPickerDrawer
import com.enwei.ledgerly.ui.components.ScrollHintRow
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.ThemedDatePickerDialog
import com.enwei.ledgerly.ui.components.TransactionRow
import com.enwei.ledgerly.ui.components.iconForKey
import com.enwei.ledgerly.ui.components.orderAdjacentSplitGroups
import com.enwei.ledgerly.ui.components.themedPanel
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun AccountDetailScreen(
    state: LedgerlyUiState,
    initialAccountId: Long?,
    onTransferFromAccount: (String) -> Unit,
    onClose: () -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit = {},
    onDeleteAccount: (Long) -> Unit = {},
    onSetDefaultAccount: (Long?) -> Unit = {},
    onAdjustBalance: (Long, Double) -> Unit = { _, _ -> },
    onEditTransaction: (UiTransaction) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    var selectedAccId by remember(initialAccountId, state.accounts) {
        mutableStateOf(initialAccountId ?: state.accounts.firstOrNull()?.id)
    }
    var switcherOpen by remember { mutableStateOf(false) }
    var periodPickerOpen by remember { mutableStateOf(false) }
    var accRange by remember { mutableStateOf("ALL") } // MONTH, 3M, YEAR, ALL, CUSTOM
    var accYear by remember { mutableIntStateOf(state.selectedYear) }
    var accMonth by remember { mutableIntStateOf(state.selectedMonth) }
    var customStartDate by remember { mutableStateOf(LocalDate.now().minusMonths(1)) }
    var customEndDate by remember { mutableStateOf(LocalDate.now()) }
    var pickingDateTarget by remember { mutableIntStateOf(0) } // 1 = start, 2 = end
    var selectedBarYm by remember(selectedAccId, accRange) { mutableStateOf<YearMonth?>(null) }
    var filterKind by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf(false) }
    var showAdjust by remember { mutableStateOf(false) }

    var heroCollapseRaw by remember(selectedAccId) { mutableFloatStateOf(0f) }
    var blockPullCloseUntilRelease by remember { mutableStateOf(false) }
    LaunchedEffect(heroCollapseRaw) {
        if (heroCollapseRaw > 0.01f) blockPullCloseUntilRelease = true
    }

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest

    val selectedAcc = remember(selectedAccId, state.accounts) {
        state.accounts.firstOrNull { it.id == selectedAccId } ?: state.accounts.firstOrNull()
    }

    val periodBadgeLabel = remember(accRange, accYear, accMonth, strings.languageCode, customStartDate, customEndDate) {
        when (accRange) {
            "MONTH" -> strings.tr("${accYear}年${accMonth}月", "$accYear/$accMonth", "${accYear}年${accMonth}月")
            "3M" -> strings.tr("近3月", "3M", "3か月")
            "YEAR" -> strings.tr("今年", "Year", "今年")
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate)
                val hi = maxOf(customStartDate, customEndDate)
                "${lo.monthValue}/${lo.dayOfMonth}–${hi.monthValue}/${hi.dayOfMonth}"
            }
            else -> strings.tr("全部", "All", "すべて")
        }
    }

    val threeMonthCutoff = remember { YearMonth.now().minusMonths(2).atDay(1).toString() }
    val yearPrefix = remember { "${LocalDate.now().year}-" }
    val monthPrefix = remember(accYear, accMonth) { "%04d-%02d".format(accYear, accMonth) }

    val allAccountTxns = remember(state.transactions, selectedAcc) {
        if (selectedAcc == null) emptyList()
        else state.transactions.filter { tx ->
            tx.accountId == selectedAcc.id ||
                tx.accountName == selectedAcc.name ||
                tx.toAccountOrContact == selectedAcc.name
        }
    }

    val periodAccountTxns = remember(allAccountTxns, accRange, monthPrefix, threeMonthCutoff, yearPrefix, customStartDate, customEndDate) {
        when (accRange) {
            "MONTH" -> allAccountTxns.filter { it.dateIso.startsWith(monthPrefix) }
            "3M" -> allAccountTxns.filter { it.dateIso >= threeMonthCutoff }
            "YEAR" -> allAccountTxns.filter { it.dateIso.startsWith(yearPrefix) }
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate).toString()
                val hi = maxOf(customStartDate, customEndDate).toString()
                allAccountTxns.filter { it.dateIso in lo..hi }
            }
            else -> allAccountTxns
        }
    }

    val (periodInflow, periodOutflow) = remember(periodAccountTxns, selectedAcc) {
        if (selectedAcc == null) 0.0 to 0.0
        else {
            var inflow = 0.0
            var outflow = 0.0
            periodAccountTxns.forEach { tx ->
                when {
                    tx.kind == "INCOME" -> inflow += tx.amount
                    tx.kind == "TRANSFER" && tx.toAccountOrContact == selectedAcc.name -> inflow += tx.amount
                    tx.kind == "TRANSFER" && tx.accountName == selectedAcc.name -> outflow += tx.amount
                    tx.kind == "IOU" && tx.iouAssetIncreases -> inflow += tx.amount
                    else -> outflow += tx.amount
                }
            }
            inflow to outflow
        }
    }

    // 這裡算的是這個帳戶進出的錢，包含轉帳和往來，和首頁的「收入／支出」不是同一件事
    val flowInLabel = strings.tr("流入", "Money in", "入金")
    val flowOutLabel = strings.tr("流出", "Money out", "出金")

    val visibleAccTxns = remember(periodAccountTxns, allAccountTxns, selectedBarYm, filterKind) {
        val base = if (selectedBarYm != null) {
            val ymPrefix = selectedBarYm.toString()
            allAccountTxns.filter { it.dateIso.startsWith(ymPrefix) }
        } else {
            periodAccountTxns
        }
        if (filterKind == "ALL") base else base.filter { it.kind == filterKind }
    }

    val monthBars = remember(allAccountTxns, selectedAcc, accRange, accYear, accMonth, customStartDate, customEndDate) {
        if (selectedAcc == null) emptyList()
        else {
            val nowYm = YearMonth.now()
            val months: List<YearMonth> = when (accRange) {
                "YEAR" -> (1..12).map { YearMonth.of(LocalDate.now().year, it) }
                "3M" -> (2 downTo 0).map { nowYm.minusMonths(it.toLong()) }
                "CUSTOM" -> {
                    val loYm = YearMonth.from(minOf(customStartDate, customEndDate))
                    val hiYm = YearMonth.from(maxOf(customStartDate, customEndDate))
                    val all = ArrayList<YearMonth>()
                    var m = loYm
                    while (!m.isAfter(hiYm)) {
                        all.add(m)
                        m = m.plusMonths(1)
                    }
                    if (all.size > 12) all.takeLast(12) else all
                }
                "MONTH" -> {
                    val endYm = YearMonth.of(accYear, accMonth)
                    (5 downTo 0).map { endYm.minusMonths(it.toLong()) }
                }
                else -> (5 downTo 0).map { nowYm.minusMonths(it.toLong()) }
            }
            val inMap = HashMap<YearMonth, Double>()
            val outMap = HashMap<YearMonth, Double>()
            allAccountTxns.forEach { tx ->
                val ym = runCatching { YearMonth.parse(tx.dateIso.take(7)) }.getOrNull() ?: return@forEach
                when {
                    tx.kind == "INCOME" -> inMap[ym] = (inMap[ym] ?: 0.0) + tx.amount
                    tx.kind == "TRANSFER" && tx.toAccountOrContact == selectedAcc.name -> inMap[ym] = (inMap[ym] ?: 0.0) + tx.amount
                    tx.kind == "TRANSFER" && tx.accountName == selectedAcc.name -> outMap[ym] = (outMap[ym] ?: 0.0) + tx.amount
                    tx.kind == "IOU" && tx.iouAssetIncreases -> inMap[ym] = (inMap[ym] ?: 0.0) + tx.amount
                    else -> outMap[ym] = (outMap[ym] ?: 0.0) + tx.amount
                }
            }
            months.map { m -> Triple(m, inMap[m] ?: 0.0, outMap[m] ?: 0.0) }
        }
    }

    SheetScaffold(
        title = selectedAcc?.name ?: strings.navAssets,
        backdropTitle = strings.netWorth,
        backdropMetricLabel = strings.cash,
        backdropMetricValue = strings.money(state.totalCashAssets, masked = masked),
        backdropBadge = strings.navAssets,
        backLabel = strings.backToAssets,
        isLeftHandMode = state.settings.leftHanded,
        onClose = onClose,
        overlayActive = switcherOpen || periodPickerOpen,
        onOverlayDismiss = {
            switcherOpen = false
            periodPickerOpen = false
        },
        showBackButton = true,
        isPushScreen = true,
        pullToCloseEnabled = heroCollapseRaw <= 0.01f && !blockPullCloseUntilRelease && !switcherOpen && !periodPickerOpen,
        onTitleClick = if (state.accounts.isNotEmpty() && selectedAcc != null) {
            {
                periodPickerOpen = false
                switcherOpen = !switcherOpen
            }
        } else null,
        titleExpanded = switcherOpen,
        headerExtra = {
            if (selectedAcc != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val chevronRot by animateFloatAsState(
                        targetValue = if (periodPickerOpen) 180f else 0f,
                        animationSpec = tween(durationMillis = 220),
                        label = "acc_period_chevron",
                    )
                    HeaderGlassPill(
                        onClick = {
                            switcherOpen = false
                            periodPickerOpen = !periodPickerOpen
                        },
                        tint = glassPillTint,
                        borderHighlightAlpha = glassBorderAlpha,
                        horizontalPadding = 10.dp,
                        verticalPadding = 5.dp,
                    ) {
                        Text(
                            text = periodBadgeLabel,
                            style = MaterialTheme.typography.labelMedium.tabular,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = accentPrimary,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { rotationZ = chevronRot },
                        )
                    }
                    Surface(
                        onClick = { haptics.tap(); editing = true },
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Edit, null, tint = colors.onSurface, modifier = Modifier.size(14.dp))
                            Text(
                                strings.tr("編輯", "Edit", "編集"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        },
        overlayContent = {
            val drawerEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            if (switcherOpen || periodPickerOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                switcherOpen = false
                                periodPickerOpen = false
                            },
                        ),
                )
            }
            AnimatedVisibility(
                visible = switcherOpen && state.accounts.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 280, easing = drawerEasing),
                    expandFrom = Alignment.Top,
                ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 240, easing = drawerEasing),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(animationSpec = tween(durationMillis = 180)),
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tint = themedPanel(0.54f, 0.68f),
                    blurRadius = 26.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    val pickerList = androidx.compose.foundation.lazy.rememberLazyListState()
                    LazyColumn(
                        state = pickerList,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = sheetListMaxHeight(0.5f))
                            .moreBelowCue { pickerList.canScrollForward }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.accounts, key = { "switcher_${it.id}" }) { acc ->
                            val active = acc.id == selectedAcc?.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) {
                                    ext.brandForest.copy(alpha = if (ext.isDark) 0.92f else 0.90f)
                                } else {
                                    colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.65f else 0.84f)
                                },
                                border = BorderStroke(
                                    0.6.dp,
                                    if (active) {
                                        if (ext.isDark) ext.brandLime.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.55f)
                                    } else {
                                        Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.50f)
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressableScale(
                                        pressedScale = 0.97f,
                                        shape = RoundedCornerShape(14.dp),
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = {
                                            selectedAccId = acc.id
                                            switcherOpen = false
                                        },
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = iconForKey(acc.iconKey),
                                            contentDescription = null,
                                            tint = if (active) {
                                                if (ext.isDark) ext.brandLime else Color.White
                                            } else {
                                                accentPrimary
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column {
                                            FitText(
                                                text = acc.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (active && !ext.isDark) Color.White else colors.onSurface,
                                            )
                                            Text(
                                                text = if (isZh) acc.raw.type.label else acc.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active && !ext.isDark) Color.White.copy(alpha = 0.82f) else colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SpoilerMoneyText(
                                            amount = acc.balance,
                                            masked = masked,
                                            style = MaterialTheme.typography.labelLarge.tabular,
                                            color = if (active) {
                                                if (ext.isDark) ext.brandLime else Color.White
                                            } else {
                                                colors.onSurface
                                            },
                                        )
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = if (ext.isDark) ext.brandLime else Color.White,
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
                        tint = themedPanel(0.50f, 0.64f),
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
                                    "MONTH" to strings.tr("單月", "Month", "月"),
                                    "3M" to strings.tr("近3月", "3M", "3か月"),
                                    "YEAR" to strings.tr("今年", "Year", "今年"),
                                    "ALL" to strings.tr("全部", "All", "すべて"),
                                    "CUSTOM" to strings.tr("自訂", "Custom", "カスタム"),
                                )
                                opts.forEach { (key, lbl) ->
                                    GlassFilterPill(
                                        label = lbl,
                                        selected = accRange == key,
                                        onClick = {
                                            accRange = key
                                            if (key != "MONTH" && key != "CUSTOM") periodPickerOpen = false
                                        },
                                        horizontalPadding = 4.dp,
                                        centerText = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (accRange == "CUSTOM") {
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
                    visible = periodPickerOpen && accRange == "MONTH",
                    year = accYear,
                    selectedMonth = accMonth,
                    onYearChange = { accYear = it },
                    onSelectMonth = { m ->
                        accMonth = m
                        periodPickerOpen = false
                    },
                )
            }
        },
    ) {
        if (selectedAcc == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                LedgerlyEmptyState(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = strings.emptyAssetsTitle,
                    description = strings.emptyAssetsDesc,
                    shimmerHint = strings.emptyAssetsShimmer,
                )
            }
        } else {
            val density = LocalDensity.current
            val listState = rememberLazyListState()
            val maxCollapsePx = with(density) { 148.dp.toPx() }
            var isNestedDragging by remember { mutableStateOf(false) }
            var expandedHeroHeightPx by remember(
                selectedAcc.id,
                selectedAcc.raw.type,
                monthBars.size,
                state.settings.fontStyle,
                state.settings.uiScale,
                density.fontScale,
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

            LaunchedEffect(Unit) {
                snapshotFlow { Triple(heroCollapseRaw, isNestedDragging, listState.isScrollInProgress) }
                    .collectLatest { (raw, dragging, scrolling) ->
                        if (dragging || scrolling || raw <= 0f || raw >= 1f) return@collectLatest
                        delay(200)
                        heroCollapseRaw = if (raw >= 0.42f) 1f else 0f
                    }
            }

            val heroNestedScroll = remember(listState, maxCollapsePx) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        val dy = available.y
                        if (dy < 0f && heroCollapseRaw < 1f) {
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
                label = "account_hero_collapse",
            )
            val expandedHeightDp = if (expandedHeroHeightPx > 0) {
                with(density) { expandedHeroHeightPx.toDp() }
            } else {
                236.dp
            }
            val currentHeroHeight = lerp(expandedHeightDp, 44.dp, collapseProgress.coerceIn(0f, 1f))
            val heroOutT = (collapseProgress / 0.45f).coerceIn(0f, 1f)
            val miniInT = ((collapseProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)
            val isCollapsing = collapseProgress > 0.005f

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Final)
                                if (ev.changes.none { it.pressed }) {
                                    if (isNestedDragging && !listState.isScrollInProgress) {
                                        isNestedDragging = false
                                    }
                                    if (heroCollapseRaw <= 0.01f) {
                                        blockPullCloseUntilRelease = false
                                    }
                                }
                            }
                        }
                    }
                    .pointerInput(maxCollapsePx, listState) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tracker = VelocityTracker()
                            tracker.addPointerInputChange(down)
                            var handlingExpand = false
                            val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                                if (!change.isConsumed && overSlop > 0f && heroCollapseRaw > 0.01f) {
                                    val listAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                                    if (listAtTop) {
                                        handlingExpand = true
                                        isNestedDragging = true
                                        blockPullCloseUntilRelease = true
                                        change.consume()
                                        tracker.addPointerInputChange(change)
                                        heroCollapseRaw = (heroCollapseRaw - overSlop / maxCollapsePx).coerceIn(0f, 1f)
                                    }
                                }
                            }
                            if (dragStart != null && handlingExpand) {
                                verticalDrag(dragStart.id) { change ->
                                    tracker.addPointerInputChange(change)
                                    val dy = change.positionChange().y
                                    change.consume()
                                    heroCollapseRaw = (heroCollapseRaw - dy / maxCollapsePx).coerceIn(0f, 1f)
                                }
                                snapHeroState(tracker.calculateVelocity().y)
                            }
                        }
                    }
                    .nestedScroll(heroNestedScroll),
            ) {
                // Collapsible Hero Stage (Balance + Period In/Out + Dual Income/Expense Monthly Bars)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp)
                        .then(
                            if (isCollapsing && expandedHeroHeightPx > 0) {
                                Modifier
                                    .height(currentHeroHeight)
                                    .clipToBounds()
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
                    if (heroOutT < 0.99f) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            tint = glassCardTint,
                            blurRadius = 22.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = 0.dp,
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
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (isZh) selectedAcc.raw.type.label else selectedAcc.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.60f)),
                                            modifier = Modifier.pressableScale(
                                                pressedScale = 0.96f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.LIGHT_IMPACT,
                                                onClick = { showAdjust = true },
                                            ),
                                        ) {
                                            Text(
                                                strings.tr("調整餘額", "Adjust", "残高調整"),
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                    SpoilerMoneyText(
                                        amount = selectedAcc.balance,
                                        masked = masked,
                                        style = MaterialTheme.typography.displaySmall.tabular.copy(
                                            fontSize = 25.sp,
                                            lineHeight = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = colors.onSurface,
                                    )
                                    NativeBalanceText(selectedAcc, masked)
                                }

                                // Credit card limit progress
                                val limitMinor = selectedAcc.raw.creditLimit
                                if (selectedAcc.raw.type == AccountType.CREDIT_CARD && limitMinor > 0) {
                                    // 額度是帳戶幣別，換成和上方餘額相同的幣別再比較
                                    val toBase = if (selectedAcc.isForeign && abs(selectedAcc.nativeBalance) > 0.0) selectedAcc.balance / selectedAcc.nativeBalance else 1.0
                                    val limit = Money.fromMinor(limitMinor).toDouble() * toBase
                                    val used = abs(minOf(selectedAcc.balance, 0.0))
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(strings.tr("可用額度", "Available", "利用可能"), style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                                SpoilerMoneyText(amount = limit - used, masked = masked, style = MaterialTheme.typography.labelMedium.tabular, color = colors.onSurface)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(strings.tr("額度", "Limit", "限度額"), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                                SpoilerMoneyText(amount = limit, masked = masked, compact = true, style = MaterialTheme.typography.labelMedium.tabular, color = colors.onSurfaceVariant)
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { (used / limit).toFloat().coerceIn(0f, 1f) },
                                            color = accentPrimary,
                                            trackColor = colors.onSurface.copy(alpha = 0.10f),
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                        )
                                    }
                                }

                                // Income / Expense summary tiles (reflect selected period)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        Triple(flowInLabel, periodInflow, accentPrimary),
                                        Triple(flowOutLabel, -periodOutflow, colors.error),
                                    ).forEach { (label, amt, dot) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.05f else 0.06f))
                                                .border(0.6.dp, glassEdgeBrush(ext.isDark), RoundedCornerShape(16.dp))
                                                .padding(vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
                                                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                            }
                                            SpoilerMoneyText(
                                                amount = amt,
                                                signed = amt > 0,
                                                masked = masked,
                                                style = MaterialTheme.typography.titleSmall.tabular,
                                                color = colors.onSurface,
                                            )
                                        }
                                    }
                                }

                                // Interactive Dual Monthly Bar Chart (Income UP from midline, Expense DOWN from midline)
                                if (monthBars.isNotEmpty()) {
                                    val maxAbs = monthBars.maxOf { maxOf(it.second, it.third) }.coerceAtLeast(1.0)
                                    val selectedTriple = selectedBarYm?.let { ym -> monthBars.firstOrNull { it.first == ym } }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (selectedTriple != null) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable { selectedBarYm = null }
                                                        .padding(end = 4.dp),
                                                ) {
                                                    Text(
                                                        text = strings.tr("${selectedTriple.first.monthValue}月", strings.monthAbbr[selectedTriple.first.monthValue - 1], "${selectedTriple.first.monthValue}月"),
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onSurface,
                                                    )
                                                    SpoilerMoneyText(
                                                        amount = selectedTriple.second,
                                                        signed = true,
                                                        compact = true,
                                                        masked = masked,
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        color = accentPrimary,
                                                    )
                                                    SpoilerMoneyText(
                                                        amount = -selectedTriple.third,
                                                        signed = true,
                                                        compact = true,
                                                        masked = masked,
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        color = colors.error,
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = when (accRange) {
                                                        "YEAR" -> strings.tr("年度每月收支", "Monthly Flow", "月別収支")
                                                        "3M" -> strings.tr("近 3 個月收支", "3-Month Flow", "直近3か月の収支")
                                                        else -> strings.tr("每月收支活動", "Monthly Activity", "月別収支")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(accentPrimary))
                                                    Text(flowInLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.onSurfaceVariant)
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(Modifier.size(6.dp).clip(CircleShape).background(colors.error))
                                                    Text(flowOutLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = colors.onSurfaceVariant)
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            // Subtle horizontal midline at vertical center of the 64.dp bar area
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 32.dp)
                                                    .height(0.7.dp)
                                                    .background(colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.55f)),
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(if (monthBars.size > 6) 3.dp else 6.dp),
                                            ) {
                                                val barMaxHalfDp = 28f
                                                val hasSelection = selectedBarYm != null
                                                monthBars.forEach { (ym, inc, exp) ->
                                                    val isSelected = selectedBarYm == ym
                                                    val incFrac = if (inc > 0.0) (inc / maxAbs).toFloat().coerceIn(0.10f, 1f) else 0f
                                                    val expFrac = if (exp > 0.0) (exp / maxAbs).toFloat().coerceIn(0.10f, 1f) else 0f
                                                    val incAlpha = when {
                                                        isSelected -> 1f
                                                        hasSelection -> 0.34f
                                                        else -> 0.88f
                                                    }
                                                    val expAlpha = when {
                                                        isSelected -> 1f
                                                        hasSelection -> 0.34f
                                                        else -> 0.88f
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                if (isSelected) accentPrimary.copy(alpha = if (ext.isDark) 0.14f else 0.10f)
                                                                else Color.Transparent,
                                                            )
                                                            .clickable {
                                                                haptics.selection()
                                                                selectedBarYm = if (selectedBarYm == ym) null else ym
                                                            }
                                                            .padding(vertical = 2.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(60.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                        ) {
                                                            // Income half (grows UP from center midline)
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .weight(1f),
                                                                contentAlignment = Alignment.BottomCenter,
                                                            ) {
                                                                if (incFrac > 0f) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth(if (monthBars.size > 6) 0.72f else 0.56f)
                                                                            .height((barMaxHalfDp * incFrac).dp)
                                                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 1.dp, bottomEnd = 1.dp))
                                                                            .background(accentPrimary.copy(alpha = incAlpha)),
                                                                    )
                                                                }
                                                            }
                                                            // Expense half (grows DOWN from center midline)
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .weight(1f),
                                                                contentAlignment = Alignment.TopCenter,
                                                            ) {
                                                                if (expFrac > 0f) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .fillMaxWidth(if (monthBars.size > 6) 0.72f else 0.56f)
                                                                            .height((barMaxHalfDp * expFrac).dp)
                                                                            .clip(RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                                                            .background(colors.error.copy(alpha = expAlpha)),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Text(
                                                            text = if (monthBars.size > 6) "${ym.monthValue}" else strings.tr("${ym.monthValue}月", strings.monthAbbr[ym.monthValue - 1], "${ym.monthValue}月"),
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) accentPrimary else colors.onSurfaceVariant,
                                                            maxLines = 1,
                                                            softWrap = false,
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

                    // Collapsed 44.dp frosted summary pill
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = if (isZh) selectedAcc.raw.type.label else selectedAcc.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    SpoilerMoneyText(
                                        amount = selectedAcc.balance,
                                        masked = masked,
                                        compact = abs(selectedAcc.balance) >= 100_000.0,
                                        style = MaterialTheme.typography.titleMedium.tabular,
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f, fill = false),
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

                // Filter Chips + removable selected bar month pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val filterKinds = listOf(
                        "ALL" to strings.allLabel,
                        "EXPENSE" to strings.expense,
                        "INCOME" to strings.income,
                        "TRANSFER" to strings.transfer,
                        "IOU" to strings.iou,
                    ).filter { (kind, _) -> kind != "IOU" || filterKind == "IOU" || periodAccountTxns.any { it.kind == "IOU" } }
                    ScrollHintRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (selectedBarYm != null) {
                            item(key = "selected_bar_month_chip") {
                                val ym = selectedBarYm!!
                                Surface(
                                    shape = CircleShape,
                                    color = accentPrimary.copy(alpha = if (ext.isDark) 0.20f else 0.14f),
                                    border = BorderStroke(0.75.dp, accentPrimary.copy(alpha = 0.45f)),
                                    modifier = Modifier.pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.TOGGLE,
                                        onClick = { selectedBarYm = null },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = strings.tr("${ym.year}/${ym.monthValue}", "${ym.year}/${ym.monthValue}", "${ym.year}/${ym.monthValue}"),
                                            style = MaterialTheme.typography.labelSmall.tabular,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                        items(filterKinds, key = { it.first }) { (key, label) ->
                            GlassFilterPill(
                                label = label,
                                selected = filterKind == key,
                                onClick = { filterKind = key },
                            )
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScrollbar(listState)
                        .verticalEdgeFeather(
                            topFade = if (collapseProgress > 0.05f || listState.canScrollBackward) 16.dp else 0.dp,
                            bottomFade = 24.dp,
                            fadeTop = collapseProgress > 0.05f || listState.canScrollBackward,
                            fadeBottom = listState.canScrollForward,
                        ),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (visibleAccTxns.isEmpty()) {
                        item {
                            LedgerlyEmptyState(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = strings.noEntriesInPeriod,
                                description = strings.tr("此帳戶目前尚無符合篩選條件的交易紀錄", "No matching records in this account yet", "条件に合う記録はまだありません"),
                                shimmerHint = strings.emptyHomeShimmer,
                            )
                        }
                    } else {
                        val groupedAccTxns = visibleAccTxns.groupBy { it.dateIso }.entries.sortedByDescending { it.key }
                        itemsIndexed(groupedAccTxns, key = { _, e -> "acc_day_${e.key}" }) { _, (dateIso, dayTxs) ->
                            val orderedDayTxs = remember(dayTxs) { orderAdjacentSplitGroups(dayTxs) }
                            val dayNet = orderedDayTxs.sumOf { tx ->
                                when {
                                    tx.kind == "INCOME" -> tx.amount
                                    tx.kind == "TRANSFER" && tx.toAccountOrContact == selectedAcc.name -> tx.amount
                                    tx.kind == "TRANSFER" && tx.accountName == selectedAcc.name -> -tx.amount
                                    tx.kind == "IOU" && tx.iouAssetIncreases -> tx.amount
                                    else -> -tx.amount
                                }
                            }
                            val prettyDate = com.enwei.ledgerly.ui.components.shortDate(dateIso, strings)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = prettyDate,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    SpoilerMoneyText(
                                        amount = dayNet,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.bodySmall.tabular,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                    ) {
                                        orderedDayTxs.forEachIndexed { dIdx, tx ->
                                            val linkPrev = tx.splitGroupKey.isNotBlank() &&
                                                dIdx > 0 && orderedDayTxs[dIdx - 1].splitGroupKey == tx.splitGroupKey
                                            val linkNext = tx.splitGroupKey.isNotBlank() &&
                                                dIdx < orderedDayTxs.lastIndex && orderedDayTxs[dIdx + 1].splitGroupKey == tx.splitGroupKey
                                            TransactionRow(
                                                tx = tx,
                                                masked = masked,
                                                showDateInSubtitle = false,
                                                linkPrev = linkPrev,
                                                linkNext = linkNext,
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                onClick = { onEditTransaction(tx) },
                                            )
                                            if (dIdx < orderedDayTxs.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(start = 60.dp, end = 14.dp),
                                                    thickness = 0.6.dp,
                                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.34f else 0.48f),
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

    if (showAdjust && selectedAcc != null) {
        var actual by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { showAdjust = false },
            title = { Text(strings.tr("調整餘額", "Adjust balance", "残高を調整")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        strings.tr("輸入銀行或錢包目前顯示的實際餘額，帳面會直接對上，不會產生收支紀錄。", "Enter the real balance; no income/expense entry is created.", "実際の残高を入力してください。収支記録は作成されません。"),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    AccountFormField(
                        label = strings.tr("實際餘額", "Actual balance", "実際の残高"),
                        value = actual,
                        onValueChange = { v -> actual = v.filter { it.isDigit() || it == '.' || it == '-' } },
                        placeholder = java.math.BigDecimal.valueOf(Money.toMinor(selectedAcc.nativeBalance), 2).stripTrailingZeros().toPlainString(),
                        isDark = ext.isDark,
                        keyboardType = KeyboardType.Number,
                    )
                    actual.toDoubleOrNull()?.let { target ->
                        val diff = target - selectedAcc.nativeBalance
                        val diffText = (if (diff > 0) "+" else "") + if (selectedAcc.isForeign) {
                            Money.withSymbol(Money.toMinor(diff), selectedAcc.raw.currency)
                        } else {
                            strings.money(diff)
                        }
                        Text(
                            text = strings.tr(
                                "與帳面相差 $diffText",
                                "Diff vs book $diffText",
                                "帳簿との差 $diffText",
                            ),
                            style = MaterialTheme.typography.labelSmall.tabular,
                            fontWeight = FontWeight.Medium,
                            color = if (diff >= 0) accentPrimary else colors.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = actual.toDoubleOrNull() != null,
                    onClick = {
                        actual.toDoubleOrNull()?.let { onAdjustBalance(selectedAcc.id, it) }
                        showAdjust = false
                    },
                ) { Text(strings.tr("調整", "Adjust", "調整")) }
            },
            dismissButton = {
                TextButton(onClick = { showAdjust = false }) {
                    Text(strings.tr("取消", "Cancel", "キャンセル"))
                }
            },
        )
    }

    if (pickingDateTarget != 0) {
        ThemedDatePickerDialog(
            initialDate = if (pickingDateTarget == 1) customStartDate else customEndDate,
            title = if (pickingDateTarget == 1) strings.tr("選擇開始日期", "Start Date", "開始日") else strings.tr("選擇結束日期", "End Date", "終了日"),
            isZh = isZh,
            onDismiss = { pickingDateTarget = 0 },
            onConfirm = { picked ->
                if (pickingDateTarget == 1) customStartDate = picked else customEndDate = picked
                pickingDateTarget = 0
            },
        )
    }

    if (editing && selectedAcc != null) {
        AccountEditorModal(
            state = state,
            initialAccount = selectedAcc,
            onDismiss = { editing = false },
            onAddAccount = {},
            onUpdateAccount = { entity, setDefault ->
                onUpdateAccount(entity)
                if (setDefault) onSetDefaultAccount(entity.id)
                else if (state.settings.defaultAccountId == entity.id) onSetDefaultAccount(null)
            },
            onDeleteAccount = { id -> onDeleteAccount(id); editing = false; onClose() },
        )
    }
}
