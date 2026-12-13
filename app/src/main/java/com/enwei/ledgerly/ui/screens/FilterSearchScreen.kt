package com.enwei.ledgerly.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.TransactionRow
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun FilterSearchScreen(
    state: LedgerlyUiState,
    initialCategory: String? = null,
    onSearchHistory: suspend (String) -> List<UiTransaction> = { emptyList() },
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask
    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val isZh = strings.locale == com.enwei.ledgerly.ui.theme.AppLocale.ZH_TW_TWD

    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("ALL") }
    var selectedTimeRange by remember { mutableStateOf("ALL") }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory ?: "") }
    var selectedAccount by remember { mutableStateOf("") }
    var drawerOpen by remember { mutableStateOf(!initialCategory.isNullOrBlank()) }
    var deepMatches by remember { mutableStateOf<List<UiTransaction>>(emptyList()) }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
    }

    val chartEntrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        chartEntrance.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(query) {
        val q = query.trim()
        deepMatches = if (q.length >= 2) onSearchHistory(q) else emptyList()
    }

    val mergedSource = remember(state.transactions, deepMatches) {
        if (deepMatches.isEmpty()) state.transactions
        else (state.transactions + deepMatches).distinctBy { it.id }
    }

    val availableCategories = remember(mergedSource) {
        mergedSource.map { it.categoryMain }.distinct().filter { it.isNotBlank() }
    }
    val availableAccounts = remember(state.accounts) {
        state.accounts.map { it.name }.distinct()
    }

    val selectedYmPrefix = remember(state.selectedYear, state.selectedMonth) {
        "%04d-%02d".format(state.selectedYear, state.selectedMonth)
    }
    val threeMonthCutoff = remember { LocalDate.now().minusMonths(3).toString() }
    val yearPrefix = remember { "${LocalDate.now().year}-" }

    val filtered = remember(mergedSource, query, selectedType, selectedTimeRange, selectedCategory, selectedAccount, selectedYmPrefix) {
        val q = query.trim()
        mergedSource.filter { tx ->
            val matchQ = q.isBlank() ||
                tx.title.contains(q, ignoreCase = true) ||
                tx.categoryMain.contains(q, ignoreCase = true) ||
                tx.categorySub.contains(q, ignoreCase = true) ||
                tx.note.contains(q, ignoreCase = true)
            val matchType = selectedType == "ALL" || tx.kind == selectedType
            val matchTime = when (selectedTimeRange) {
                "MONTH" -> tx.dateIso.startsWith(selectedYmPrefix)
                "3M" -> tx.dateIso >= threeMonthCutoff
                "YEAR" -> tx.dateIso.startsWith(yearPrefix)
                else -> true
            }
            val matchCat = selectedCategory.isBlank() || tx.categoryMain == selectedCategory
            val matchAcc = selectedAccount.isBlank() || tx.accountName == selectedAccount
            matchQ && matchType && matchTime && matchCat && matchAcc
        }
    }

    val sumIn = remember(filtered) { filtered.filter { it.kind == "INCOME" }.sumOf { it.amount } }
    val sumOut = remember(filtered) { filtered.filter { it.kind == "EXPENSE" }.sumOf { it.amount } }

    SheetScaffold(
        title = strings.filterTitle,
        backdropTitle = state.selectedPeriodLabel,
        backdropMetricLabel = strings.monthlyBalance,
        backdropMetricValue = strings.money(state.monthlyBalance, masked = masked),
        backdropBadge = strings.filterTitle,
        backLabel = strings.backToLedger,
        isLeftHandMode = state.settings.leftHanded,
        isPushScreen = true,
        showBackButton = true,
        onClose = onClose,
        headerExtra = {
            val activeFilterCount = (if (selectedType != "ALL") 1 else 0) +
                (if (selectedCategory.isNotBlank()) 1 else 0) +
                (if (selectedAccount.isNotBlank()) 1 else 0) +
                (if (selectedTimeRange != "ALL") 1 else 0)
            SlimActionPill(
                onClick = { drawerOpen = !drawerOpen },
                containerColor = if (drawerOpen || activeFilterCount > 0) accentPrimary else colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.72f else 0.86f),
                border = if (drawerOpen || activeFilterCount > 0) null else BorderStroke(0.6.dp, Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.55f)),
            ) {
                val activeFg = if (ext.isDark) ext.brandForest else Color.White
                Icon(
                    imageVector = Icons.Rounded.FilterList,
                    contentDescription = null,
                    tint = if (drawerOpen || activeFilterCount > 0) activeFg else colors.onSurface,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (activeFilterCount > 0) "${strings.filtersBtn} ($activeFilterCount)" else strings.filtersBtn,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (drawerOpen || activeFilterCount > 0) activeFg else colors.onSurface,
                )
            }
        },
        overlayActive = drawerOpen,
        overlayContent = {
            if (drawerOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { drawerOpen = false },
                        ),
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = drawerOpen,
                enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(130)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tint = if (ext.isDark) Color(0xFF0E1611).copy(alpha = 0.54f) else Color(0xFFF3F6F3).copy(alpha = 0.68f),
                    blurRadius = 26.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 12.dp,
                    showGlossyHighlight = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isZh) "符合條件：${filtered.size} 筆" else "${filtered.size} matching",
                                style = MaterialTheme.typography.labelMedium.tabular,
                                fontWeight = FontWeight.SemiBold,
                                color = accentPrimary,
                            )
                            if (selectedType != "ALL" || selectedCategory.isNotBlank() || selectedAccount.isNotBlank() || selectedTimeRange != "ALL") {
                                Text(
                                    text = strings.resetAll,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            selectedType = "ALL"
                                            selectedTimeRange = "ALL"
                                            selectedCategory = ""
                                            selectedAccount = ""
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        // Type Filter Pills: full 5-item proportional single row without clipping
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isZh) "交易類型" else "Type",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val types = listOf(
                                    "ALL" to strings.allLabel,
                                    "EXPENSE" to strings.expense,
                                    "INCOME" to strings.income,
                                    "TRANSFER" to strings.transfer,
                                    "IOU" to strings.iou,
                                )
                                types.forEach { (typeKey, label) ->
                                    val cnt = if (typeKey == "ALL") mergedSource.size else mergedSource.count { it.kind == typeKey }
                                    GlassFilterPill(
                                        label = "$label $cnt",
                                        selected = selectedType == typeKey,
                                        onClick = { selectedType = typeKey },
                                        horizontalPadding = 4.dp,
                                        centerText = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        // Time Range Pills: balanced 4-item proportional single row
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isZh) "時段篩選" else "Time Period",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val timeRanges = listOf(
                                    "ALL" to (if (isZh) "全部" else "All"),
                                    "MONTH" to (if (isZh) "本月" else "Month"),
                                    "3M" to (if (isZh) "近3月" else "3M"),
                                    "YEAR" to (if (isZh) "今年" else "Year"),
                                )
                                timeRanges.forEach { (key, lbl) ->
                                    val cnt = when (key) {
                                        "MONTH" -> mergedSource.count { it.dateIso.startsWith(selectedYmPrefix) }
                                        "3M" -> mergedSource.count { it.dateIso >= threeMonthCutoff }
                                        "YEAR" -> mergedSource.count { it.dateIso.startsWith(yearPrefix) }
                                        else -> mergedSource.size
                                    }
                                    GlassFilterPill(
                                        label = "$lbl $cnt",
                                        selected = selectedTimeRange == key,
                                        onClick = { selectedTimeRange = key },
                                        horizontalPadding = 4.dp,
                                        centerText = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        if (availableCategories.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.tabCategories,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                )
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalEdgeFeather(rightFade = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(availableCategories) { cat ->
                                        val cnt = mergedSource.count { it.categoryMain == cat }
                                        GlassFilterPill(
                                            label = "$cat $cnt",
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = if (selectedCategory == cat) "" else cat },
                                            horizontalPadding = 11.dp,
                                        )
                                    }
                                }
                            }
                        }

                        if (availableAccounts.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.navAssets,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                )
                                LazyRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalEdgeFeather(rightFade = 18.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(availableAccounts) { acc ->
                                        val cnt = mergedSource.count { it.accountName == acc }
                                        GlassFilterPill(
                                            label = "$acc $cnt",
                                            selected = selectedAccount == acc,
                                            onClick = { selectedAccount = if (selectedAccount == acc) "" else acc },
                                            horizontalPadding = 11.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            // Compact pinned top Search Bar (tight to title header — no blank gap above or below)
            LiquidGlassSurface(
                shape = CircleShape,
                tint = glassCardTint,
                blurRadius = 16.dp,
                borderHighlightAlpha = glassBorderAlpha,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .height(42.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = strings.searchMerchantHint.trimEnd('.', '…'),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                color = colors.onSurface,
                            ),
                            cursorBrush = SolidColor(accentPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                    ) {
                        Text(
                            text = if (isZh) "${filtered.size} 筆" else "${filtered.size}",
                            style = MaterialTheme.typography.labelSmall.tabular,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (query.isNotBlank()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScrollbar(listState)
                    .verticalEdgeFeather(
                        topFade = if (listState.canScrollBackward) 14.dp else 0.dp,
                        bottomFade = 0.dp,
                        fadeTop = listState.canScrollBackward,
                        fadeBottom = false,
                    ),
                contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
            // Fixed Summary Hero Donut (never disappears or bounces list when filter opens)
            item {
                val total = (sumIn + sumOut).coerceAtLeast(1.0)
                val outFraction = (sumOut / total).toFloat().coerceIn(0f, 1f)
                val donutBaseColor = accentPrimary
                val donutOutColor = colors.secondary
                val donutProgress = chartEntrance.value
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tint = glassCardTint,
                    blurRadius = 22.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isZh) "${filtered.size} 筆符合條件" else "${filtered.size} matches",
                                style = MaterialTheme.typography.labelMedium.tabular,
                                color = colors.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${strings.expense}:",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurfaceVariant,
                                )
                                SpoilerMoneyText(
                                    amount = sumOut,
                                    masked = masked,
                                    style = MaterialTheme.typography.titleMedium.tabular,
                                    color = colors.onSurface,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${strings.income}:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurfaceVariant,
                                )
                                SpoilerMoneyText(
                                    amount = sumIn,
                                    masked = masked,
                                    style = MaterialTheme.typography.labelLarge.tabular,
                                    color = accentPrimary,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    val s = 0.84f + 0.16f * donutProgress
                                    scaleX = s
                                    scaleY = s
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 8.dp.toPx()
                                val d = size.minDimension - sw
                                val tl = Offset(sw / 2f, sw / 2f)
                                val hasGap = outFraction in 0.02f..0.98f
                                val gap = if (hasGap) 3.5f else 0f
                                val expSweep = (outFraction * 360f * donutProgress - gap).coerceAtLeast(0f)
                                val remStart = -90f + outFraction * 360f * donutProgress + gap / 2f
                                val remSweep = ((1f - outFraction) * 360f * donutProgress - gap).coerceAtLeast(0f)
                                if (remSweep > 0.5f) {
                                    drawArc(
                                        color = donutBaseColor,
                                        startAngle = remStart,
                                        sweepAngle = remSweep,
                                        useCenter = false,
                                        topLeft = tl,
                                        size = Size(d, d),
                                        style = Stroke(width = sw, cap = StrokeCap.Butt),
                                    )
                                }
                                if (expSweep > 0.5f) {
                                    drawArc(
                                        color = donutOutColor,
                                        startAngle = -90f + gap / 2f,
                                        sweepAngle = expSweep,
                                        useCenter = false,
                                        topLeft = tl,
                                        size = Size(d, d),
                                        style = Stroke(width = sw, cap = StrokeCap.Butt),
                                    )
                                }
                            }
                            Text(
                                text = "${(outFraction * 100 * donutProgress).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.tabular,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    LedgerlyEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = strings.noEntriesInPeriod,
                        description = strings.searchMerchantHint,
                        shimmerHint = strings.emptyHomeShimmer,
                        actionLabel = strings.resetAll,
                        onAction = {
                            query = ""
                            selectedType = "ALL"
                            selectedTimeRange = "ALL"
                            selectedCategory = ""
                            selectedAccount = ""
                        },
                    )
                }
            } else {
                item {
                    val visibleRows = remember(filtered) { filtered.take(120) }
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tint = glassCardTint,
                        blurRadius = 18.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = if (ext.isDark) 2.dp else 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            visibleRows.forEachIndexed { idx, tx ->
                                TransactionRow(
                                    tx = tx,
                                    masked = masked,
                                    showDateInSubtitle = true,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                                if (idx < visibleRows.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 64.dp, end = 14.dp),
                                        thickness = 0.5.dp,
                                        color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.25f else 0.35f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            } // end LazyColumn
        }
    }
}
