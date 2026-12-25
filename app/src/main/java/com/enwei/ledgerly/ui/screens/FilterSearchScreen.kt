package com.enwei.ledgerly.ui.screens

import androidx.compose.material.icons.rounded.ExpandMore
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.enwei.ledgerly.ui.components.FitText
import com.enwei.ledgerly.ui.components.displayTitle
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
import androidx.compose.foundation.lazy.itemsIndexed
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
    onEditTransaction: (UiTransaction) -> Unit = {},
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
    var debouncedQuery by remember { mutableStateOf("") }
    var selectedTypes by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedTimeRange by remember { mutableStateOf("ALL") }
    var selectedCategories by remember(initialCategory) {
        mutableStateOf(if (initialCategory.isNullOrBlank()) emptySet() else setOf(initialCategory))
    }
    var selectedSubs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedAccounts by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var drawerOpen by remember { mutableStateOf(!initialCategory.isNullOrBlank()) }
    var deepMatches by remember { mutableStateOf<List<UiTransaction>>(emptyList()) }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
    }

    val chartEntrance = remember { Animatable(0f) }
    LaunchedEffect(selectedTypes, selectedTimeRange, selectedCategories, selectedSubs, selectedAccounts) {
        chartEntrance.snapTo(0f)
        chartEntrance.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            debouncedQuery = ""
        } else {
            kotlinx.coroutines.delay(140)
            debouncedQuery = query
        }
    }

    LaunchedEffect(debouncedQuery) {
        val q = debouncedQuery.trim()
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
    val availableTags = remember(mergedSource) {
        val re = Regex("#([^\\s#]+)")
        mergedSource.flatMap { tx -> re.findAll(tx.note).map { it.groupValues[1] } }
            .distinct()
            .filter { it.isNotBlank() }
    }

    val selectedYmPrefix = remember(state.selectedYear, state.selectedMonth) {
        "%04d-%02d".format(state.selectedYear, state.selectedMonth)
    }
    val threeMonthCutoff = remember { LocalDate.now().minusMonths(3).toString() }
    val yearPrefix = remember { "${LocalDate.now().year}-" }

    val filtered = remember(mergedSource, debouncedQuery, selectedTypes, selectedTimeRange, selectedCategories, selectedSubs, selectedAccounts, selectedTags, selectedYmPrefix) {
        val q = debouncedQuery.trim()
        // 金額搜尋：「500」「500-1000」「500~1000」「>500」「<300」
        val amountRule: ((Double) -> Boolean)? = run {
            val t = q.replace(",", "").replace("，", "").replace(" ", "").replace("－", "-").replace("〜", "~")
            Regex("^(\\d+(?:\\.\\d+)?)[-~](\\d+(?:\\.\\d+)?)$").find(t)?.let { m ->
                val a = m.groupValues[1].toDouble(); val b = m.groupValues[2].toDouble()
                val lo = minOf(a, b); val hi = maxOf(a, b); { v: Double -> v in lo..hi }
            } ?: Regex("^([<>])=?(\\d+(?:\\.\\d+)?)$").find(t)?.let { m ->
                val n = m.groupValues[2].toDouble()
                if (m.groupValues[1] == ">") { v: Double -> v >= n } else { v: Double -> v <= n }
            } ?: t.toDoubleOrNull()?.let { n -> { v: Double -> kotlin.math.abs(v - n) < 0.005 } }
        }
        mergedSource.filter { tx ->
            val matchQ = q.isBlank() || amountRule?.invoke(tx.amount) == true ||
                tx.title.contains(q, ignoreCase = true) ||
                tx.displayTitle(strings).contains(q, ignoreCase = true) ||
                tx.categoryMain.contains(q, ignoreCase = true) ||
                tx.categorySub.contains(q, ignoreCase = true) ||
                tx.note.contains(q, ignoreCase = true)
            val matchType = selectedTypes.isEmpty() || tx.kind in selectedTypes
            val matchTime = when (selectedTimeRange) {
                "MONTH" -> tx.dateIso.startsWith(selectedYmPrefix)
                "3M" -> tx.dateIso >= threeMonthCutoff
                "YEAR" -> tx.dateIso.startsWith(yearPrefix)
                else -> true
            }
            val matchCat = (selectedCategories.isEmpty() || tx.categoryMain in selectedCategories) &&
                (selectedSubs.isEmpty() || tx.categorySub in selectedSubs)
            val matchAcc = selectedAccounts.isEmpty() || tx.accountName in selectedAccounts
            val matchTag = selectedTags.isEmpty() || selectedTags.any { tag -> tx.note.contains("#$tag", ignoreCase = true) }
            matchQ && matchType && matchTime && matchCat && matchAcc && matchTag
        }
    }

    val sumIn = remember(filtered) { filtered.filter { it.kind == "INCOME" }.sumOf { it.amount } }
    val sumOut = remember(filtered) { filtered.filter { it.kind == "EXPENSE" }.sumOf { it.amount } }

    val filterFocus = androidx.compose.ui.platform.LocalFocusManager.current
    val filterKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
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
            val activeFilterCount = selectedTypes.size +
                selectedCategories.size +
                selectedSubs.size +
                selectedAccounts.size +
                selectedTags.size +
                (if (selectedTimeRange != "ALL") 1 else 0)
            SlimActionPill(
                onClick = {
                    filterFocus.clearFocus(force = true)
                    filterKeyboard?.hide()
                    drawerOpen = !drawerOpen
                },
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
                    tint = com.enwei.ledgerly.ui.components.themedPanel(0.54f, 0.68f),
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
                                text = strings.tr("符合條件：${filtered.size} 筆", "${filtered.size} matching", "該当 ${filtered.size} 件"),
                                style = MaterialTheme.typography.labelMedium.tabular,
                                fontWeight = FontWeight.SemiBold,
                                color = accentPrimary,
                            )
                            if (selectedTypes.isNotEmpty() || selectedCategories.isNotEmpty() || selectedSubs.isNotEmpty() || selectedAccounts.isNotEmpty() || selectedTags.isNotEmpty() || selectedTimeRange != "ALL") {
                                Text(
                                    text = strings.resetAll,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            filterFocus.clearFocus(force = true)
                                            filterKeyboard?.hide()
                                            selectedTypes = emptySet()
                                            selectedTimeRange = "ALL"
                                            selectedCategories = emptySet()
                                            selectedSubs = emptySet()
                                            selectedAccounts = emptySet()
                                            selectedTags = emptySet()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        // Type Filter Pills: full 5-item proportional single row without clipping
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.tr("交易類型", "Type", "種類"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            // 數字較長時寬度自動延伸、可左右滑（不再擠壓到超出膠囊邊框）
                            com.enwei.ledgerly.ui.components.ScrollHintRow {
                                val types = listOf(
                                    "ALL" to strings.allLabel,
                                    "EXPENSE" to strings.expense,
                                    "INCOME" to strings.income,
                                    "TRANSFER" to strings.transfer,
                                    "IOU" to strings.iou,
                                )
                                items(types) { (typeKey, label) ->
                                    val cnt = if (typeKey == "ALL") mergedSource.size else mergedSource.count { it.kind == typeKey }
                                    GlassFilterPill(
                                        label = label,
                                        count = cnt,
                                        selected = if (typeKey == "ALL") selectedTypes.isEmpty() else typeKey in selectedTypes,
                                        onClick = {
                                            selectedTypes = when {
                                                typeKey == "ALL" -> emptySet()
                                                typeKey in selectedTypes -> selectedTypes - typeKey
                                                else -> selectedTypes + typeKey
                                            }
                                        },
                                        horizontalPadding = 11.dp,
                                    )
                                }
                            }
                        }

                        // Time Range Pills: balanced 4-item proportional single row
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.tr("時段篩選", "Time Period", "期間"),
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
                                    "ALL" to (strings.tr("全部", "All", "すべて")),
                                    "MONTH" to (strings.tr("本月", "Month", "今月")),
                                    "3M" to (strings.tr("近3月", "3M", "3か月")),
                                    "YEAR" to (strings.tr("今年", "Year", "今年")),
                                )
                                timeRanges.forEach { (key, lbl) ->
                                    val cnt = when (key) {
                                        "MONTH" -> mergedSource.count { it.dateIso.startsWith(selectedYmPrefix) }
                                        "3M" -> mergedSource.count { it.dateIso >= threeMonthCutoff }
                                        "YEAR" -> mergedSource.count { it.dateIso.startsWith(yearPrefix) }
                                        else -> mergedSource.size
                                    }
                                    GlassFilterPill(
                                        label = lbl,
                                        count = cnt,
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
                                com.enwei.ledgerly.ui.components.ScrollHintRow {
                                    items(availableCategories) { cat ->
                                        val cnt = mergedSource.count { it.categoryMain == cat }
                                        GlassFilterPill(
                                            label = cat,
                                            count = cnt,
                                            selected = cat in selectedCategories,
                                            onClick = {
                                                val nextCats = if (cat in selectedCategories) selectedCategories - cat else selectedCategories + cat
                                                selectedCategories = nextCats
                                                if (nextCats.isEmpty()) {
                                                    selectedSubs = emptySet()
                                                } else {
                                                    val validSubs = mergedSource.asSequence()
                                                        .filter { it.categoryMain in nextCats }
                                                        .map { it.categorySub }
                                                        .toSet()
                                                    selectedSubs = selectedSubs.intersect(validSubs)
                                                }
                                            },
                                            horizontalPadding = 11.dp,
                                        )
                                    }
                                }
                                // 選了主分類：再列出它們的子分類，可複選篩到細項
                                val subs = remember(mergedSource, selectedCategories) {
                                    if (selectedCategories.isEmpty()) emptyList()
                                    else mergedSource.filter { it.categoryMain in selectedCategories && it.categorySub.isNotBlank() && it.categorySub != it.categoryMain }
                                        .groupingBy { it.categorySub }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.value }
                                }
                                if (subs.isNotEmpty()) {
                                    com.enwei.ledgerly.ui.components.ScrollHintRow {
                                        items(subs) { (sub, cnt) ->
                                            GlassFilterPill(
                                                label = "└ $sub",
                                                count = cnt,
                                                selected = sub in selectedSubs,
                                                onClick = { selectedSubs = if (sub in selectedSubs) selectedSubs - sub else selectedSubs + sub },
                                                horizontalPadding = 11.dp,
                                            )
                                        }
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
                                com.enwei.ledgerly.ui.components.ScrollHintRow {
                                    items(availableAccounts) { acc ->
                                        val cnt = mergedSource.count { it.accountName == acc }
                                        GlassFilterPill(
                                            label = acc,
                                            count = cnt,
                                            selected = acc in selectedAccounts,
                                            onClick = { selectedAccounts = if (acc in selectedAccounts) selectedAccounts - acc else selectedAccounts + acc },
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
                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("搜尋", "Search", "検索"),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            FitText(
                                text = strings.searchMerchantHint.trimEnd('.', '…'),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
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
                            text = strings.tr("${filtered.size} 筆", "${filtered.size}", "${filtered.size} 件"),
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
                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("清除", "Clear", "消去"),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

            if (availableTags.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(availableTags.size, key = { availableTags[it] }) { ti ->
                        val tag = availableTags[ti]
                        val cnt = mergedSource.count { it.note.contains("#$tag", ignoreCase = true) }
                        GlassFilterPill(
                            label = "#$tag",
                            count = cnt,
                            selected = tag in selectedTags,
                            onClick = {
                                selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag
                            },
                            horizontalPadding = 11.dp,
                        )
                    }
                }
            }

            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            val summaryState = com.enwei.ledgerly.ui.components.rememberCollapsingCardState(listState)
            val summaryScope = androidx.compose.runtime.rememberCoroutineScope()
            // 摘要卡片：往下看明細時縮成一條，只留筆數和收支總額
            val palette = remember(accentPrimary) { com.enwei.ledgerly.ui.components.ledgerlyChartPalette(accentPrimary) }
            val outSlices = remember(filtered) {
                filtered.filter { it.kind == "EXPENSE" }
                    .groupBy { it.categoryMain.ifBlank { strings.tr("未分類", "Other", "未分類") } }
                    .map { (k, l) -> k to l.sumOf { it.amount } }.sortedByDescending { it.second }
            }
            val inSlices = remember(filtered) {
                filtered.filter { it.kind == "INCOME" }
                    .groupBy { it.categoryMain.ifBlank { strings.tr("未分類", "Other", "未分類") } }
                    .map { (k, l) -> k to l.sumOf { it.amount } }.sortedByDescending { it.second }
            }
            com.enwei.ledgerly.ui.components.CollapsingCard(
                state = summaryState,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                mini = {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        tint = glassCardTint,
                        blurRadius = 18.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .pressableScale(
                                pressedScale = 0.98f,
                                shape = CircleShape,
                                haptic = HapticStyle.TOGGLE,
                                onClick = { summaryScope.launch { summaryState.expand() } },
                            ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (sumOut > 0.0 || sumIn <= 0.0) {
                                Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                SpoilerMoneyText(amount = sumOut, masked = masked, compact = true, style = MaterialTheme.typography.labelLarge.tabular, color = colors.onSurface)
                            }
                            if (sumIn > 0.0) {
                                Text(strings.income, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                SpoilerMoneyText(amount = sumIn, masked = masked, compact = true, style = MaterialTheme.typography.labelLarge.tabular, color = colors.onSurface)
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Rounded.ExpandMore, strings.tr("展開圖表", "Show chart", "グラフを表示"), tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                },
            ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tint = glassCardTint,
                blurRadius = 22.dp,
                borderHighlightAlpha = glassBorderAlpha,
                shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = strings.tr("${filtered.size} 筆符合條件", "${filtered.size} matches", "${filtered.size} 件が該当"),
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = colors.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilterCategoryDonut(strings.expense, outSlices, sumOut, palette, chartEntrance.value, masked, Modifier.weight(1f))
                        FilterCategoryDonut(strings.income, inSlices, sumIn, palette, chartEntrance.value, masked, Modifier.weight(1f))
                    }
                }
            }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(summaryState)
                    .verticalScrollbar(listState)
                    .verticalEdgeFeather(
                        topFade = if (listState.canScrollBackward) 14.dp else 0.dp,
                        bottomFade = if (listState.canScrollForward) 24.dp else 0.dp,
                        fadeTop = listState.canScrollBackward,
                        fadeBottom = listState.canScrollForward,
                    ),
                contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {

            if (filtered.isEmpty()) {
                item(key = "filter_empty") {
                    LedgerlyEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = strings.noEntriesInPeriod,
                        description = strings.searchMerchantHint,
                        shimmerHint = strings.emptyHomeShimmer,
                        actionLabel = strings.resetAll,
                        onAction = {
                            query = ""
                            debouncedQuery = ""
                            selectedTypes = emptySet()
                            selectedTimeRange = "ALL"
                            selectedCategories = emptySet()
                            selectedSubs = emptySet()
                            selectedAccounts = emptySet()
                            selectedTags = emptySet()
                        },
                    )
                }
            } else {
                val groupedFiltered = filtered.groupBy { it.dateIso }.entries.sortedByDescending { it.key }
                itemsIndexed(groupedFiltered, key = { _, e -> "filter_day_${e.key}" }) { _, (dateIso, dayTxs) ->
                    val dayNet = dayTxs.sumOf { tx ->
                        when {
                            tx.kind == "INCOME" -> tx.amount
                            tx.kind == "EXPENSE" -> -tx.amount
                            // 往來不算收支，和首頁、月曆的單日合計一致
                            else -> 0.0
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
                                val orderedDayTxs = remember(dayTxs) { com.enwei.ledgerly.ui.components.orderAdjacentSplitGroups(dayTxs) }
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
                                        onClick = {
                                            filterFocus.clearFocus(force = true)
                                            filterKeyboard?.hide()
                                            onEditTransaction(tx)
                                        },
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
            } // end LazyColumn
        }
    }
}


/** 篩選頁的分類圓餅圖：環形依比例畫出，中間是總額，下方列出前三大分類 */
@Composable
private fun FilterCategoryDonut(
    title: String,
    slices: List<Pair<String, Double>>,
    total: Double,
    palette: List<Color>,
    progress: Float,
    masked: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sw = 12.dp.toPx()
                val d = size.minDimension - sw
                val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                drawArc(colors.onSurface.copy(alpha = 0.07f), 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
                if (total > 0) {
                    val gap = if (slices.size > 1) 2.5f else 0f
                    var start = -90f
                    val end = -90f + 360f * progress
                    slices.forEachIndexed { i, (_, v) ->
                        val sweep = (v / total * 360f).toFloat()
                        val visible = (minOf(start + sweep, end) - start - gap).coerceAtLeast(0f)
                        if (visible > 0.3f) drawArc(palette[i % palette.size], start + gap / 2f, visible, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Butt))
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                SpoilerMoneyText(amount = total, masked = masked, compact = total >= 100_000.0, style = MaterialTheme.typography.labelMedium.tabular, color = colors.onSurface)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
            if (slices.isEmpty()) {
                Text("—", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            val percents = remember(slices) { com.enwei.ledgerly.core.wholePercents(slices.map { it.second }) }
            slices.take(3).forEachIndexed { i, (name, v) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(7.dp).background(palette[i % palette.size], CircleShape))
                    Text(name, style = MaterialTheme.typography.labelSmall, color = colors.onSurface, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(if (total > 0) percents[i].let { if (it == 0 && v > 0) "<1%" else "$it%" } else "", style = MaterialTheme.typography.labelSmall.tabular, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}
