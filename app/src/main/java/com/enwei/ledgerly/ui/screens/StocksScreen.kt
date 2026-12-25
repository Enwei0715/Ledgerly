package com.enwei.ledgerly.ui.screens

import androidx.lifecycle.repeatOnLifecycle
import com.enwei.ledgerly.ui.components.FitText
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.marketOf
import com.enwei.ledgerly.data.NewsItem
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiStock
import com.enwei.ledgerly.ui.components.AnimatedMoneyText
import com.enwei.ledgerly.ui.components.AppIconFlowLoader
import com.enwei.ledgerly.ui.components.BottomEdgeFadeScrim
import com.enwei.ledgerly.ui.components.FrostedFlowLoadingCard
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SlimIconCircle
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.SpoilerText
import com.enwei.ledgerly.ui.components.adaptiveHorizontalPadding
import com.enwei.ledgerly.ui.components.bottomDockClearance
import com.enwei.ledgerly.ui.components.topSafeBarPadding
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.ambientGlassCanvas
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StocksScreen(
    state: LedgerlyUiState,
    onTogglePrivacyMask: () -> Unit,
    onOpenStockDetail: (String) -> Unit,
    onOpenAiReport: () -> Unit,
    onAddHolding: (com.enwei.ledgerly.ui.TradeDraft) -> Unit,
    onToggleWatchlist: (ticker: String) -> Unit,
    onSyncNews: () -> Unit,
    onAutoRefreshQuotes: (first: Boolean) -> Unit = {},
    onSaveFeeSettings: (feeDiscount: Double, minFee: Double, oddLotMinFee: Double) -> Unit = { _, _, _ -> },
    onImportCsv: (android.net.Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onOpenSettings: () -> Unit = {},
    /** 更新「我關注的題材」：手機會另外查這些新聞 */
    isPageActive: Boolean = true,
    onSetNewsTopics: (Set<String>) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var showTopicDialog by remember { mutableStateOf(false) }
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val ctx = LocalContext.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    // 只有這一頁真的在畫面上時才自動更新；切到別的 App 就停
    val refreshOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(refreshOwner) {
        refreshOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            onAutoRefreshQuotes(true)
            while (true) {
                delay(60_000L)
                onAutoRefreshQuotes(false)
            }
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    // 點搜尋框和推薦清單以外的地方：收起游標並關掉推薦
    val searchFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchCoords = remember { arrayOfNulls<androidx.compose.ui.layout.LayoutCoordinates>(3) } // 0 根、1 搜尋框、2 推薦清單
    var searchFocused by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    val isAnySearchFocused = searchActive || searchFocused || searchQuery.isNotBlank()
    val isStockSearchMode = selectedTab != 2 && isAnySearchFocused
    val isNewsSearchMode = selectedTab == 2 && isAnySearchFocused
    val exitStockSearch: () -> Unit = {
        searchQuery = ""
        searchActive = false
        searchFocusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    BackHandler(enabled = isAnySearchFocused) {
        exitStockSearch()
    }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    var showAddSheet by remember { mutableStateOf(false) }
    var showFeeSheet by remember { mutableStateOf(false) }
    var newsFilter by remember { mutableIntStateOf(0) }
    // 新聞一次先看 20 則，按「再看」才多載入
    var newsShown by remember(newsFilter) { mutableIntStateOf(20) }
    var inspectedNews by remember { mutableStateOf<NewsItem?>(null) }
    var remoteSearchResults by remember { mutableStateOf<List<com.enwei.ledgerly.net.TwData.StockInfo>>(emptyList()) }
    var isSearchingRemote by remember { mutableStateOf(false) }
    LaunchedEffect(isPageActive) {
        if (!isPageActive) {
            exitStockSearch()
            showAddSheet = false
            showFeeSheet = false
            inspectedNews = null
            showTopicDialog = false
        }
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            remoteSearchResults = emptyList()
            isSearchingRemote = false
            return@LaunchedEffect
        }
        isSearchingRemote = true
        delay(260)
        remoteSearchResults = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.enwei.ledgerly.net.TwData.searchGlobal(ctx, q, limit = 16)
        }
        isSearchingRemote = false
    }

    val mergedSearchResults = remember(searchQuery, state.stocks, remoteSearchResults) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            emptyList()
        } else {
            val existingByCode = state.stocks.associateBy { it.ticker.uppercase() }
            val localMatches = state.stocks.filter {
                it.ticker.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true)
            }.map { s ->
                val mkt = when {
                    s.ticker.endsWith(".T", true) -> "JP"
                    s.ticker.endsWith(".KS", true) || s.ticker.endsWith(".KQ", true) -> "KR"
                    marketOf(s.ticker) == Market.TW -> "TW"
                    else -> "US"
                }
                Triple(s.ticker, s.name, mkt) to s
            }
            val seen = HashSet<String>(localMatches.map { it.first.first.uppercase() })
            val remoteMapped = remoteSearchResults.mapNotNull { info ->
                if (!seen.add(info.code.uppercase())) return@mapNotNull null
                val existing = existingByCode[info.code.uppercase()]
                Triple(info.code, info.name, info.marketCode) to existing
            }
            (localMatches + remoteMapped).take(12)
        }
    }
    val popularStocks = remember(state.stocks) {
        val existingByCode = state.stocks.associateBy { it.ticker.uppercase() }
        listOf(
            Triple("2330", "台積電", "TW"),
            Triple("0050", "元大台灣50", "TW"),
            Triple("2317", "鴻海", "TW"),
            Triple("2454", "聯發科", "TW"),
            Triple("0056", "元大高股息", "TW"),
            Triple("AAPL", "Apple", "US"),
            Triple("NVDA", "NVIDIA", "US"),
            Triple("TSLA", "Tesla", "US"),
            Triple("MSFT", "Microsoft", "US"),
            Triple("7203.T", "Toyota", "JP"),
            Triple("005930.KS", "Samsung", "KR"),
        ).map { meta -> meta to existingByCode[meta.first.uppercase()] }
    }

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    val topSafe = topSafeBarPadding()
    val bottomClearance = bottomDockClearance()

    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) { backdropMod ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { searchCoords[0] = it }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val root = searchCoords[0]
                            if (searchFocused && root != null && root.isAttached && selectedTab == 2) {
                                val insideSearch = searchCoords[1]?.let { c ->
                                    c.isAttached && root.localBoundingBoxOf(c).contains(down.position)
                                } == true
                                val insideResults = searchCoords[2]?.let { c ->
                                    c.isAttached && root.localBoundingBoxOf(c).contains(down.position)
                                } == true
                                if (!insideSearch && !insideResults) {
                                    searchActive = false
                                    searchFocusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            }
                        }
                    }
                    .background(colors.background)
                    .then(backdropMod)
                    .ambientGlassCanvas(ext.isDark),
            )

            val boxWidth = maxWidth
            val hPad = adaptiveHorizontalPadding(boxWidth)
            val density = LocalDensity.current
            val haptics = LocalLedgerlyHaptics.current
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            var heroCollapseRaw by remember { mutableFloatStateOf(0f) }
            var isNestedDragging by remember { mutableStateOf(false) }
            var expandedHeroHeightPx by remember(
                state.settings.fontStyle,
                state.settings.uiScale,
                density.fontScale,
                boxWidth,
            ) { mutableIntStateOf(0) }
            val maxCollapsePx = with(density) { 140.dp.toPx() }

            LaunchedEffect(listState.isScrollInProgress, isNestedDragging) {
                if (!listState.isScrollInProgress && !isNestedDragging && heroCollapseRaw in 0.03f..0.97f) {
                    heroCollapseRaw = if (heroCollapseRaw >= 0.42f) 1f else 0f
                }
            }
            val stocksNestedScroll = remember(listState, maxCollapsePx) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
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
                        isNestedDragging = false
                        val next = when {
                            available.y < -380f -> 1f
                            available.y > 380f -> 0f
                            heroCollapseRaw >= 0.45f -> 1f
                            else -> 0f
                        }
                        if ((next >= 0.5f) != (heroCollapseRaw >= 0.5f)) haptics.selection()
                        heroCollapseRaw = next
                        return Velocity.Zero
                    }
                }
            }
            val collapseProgress by animateFloatAsState(
                targetValue = heroCollapseRaw,
                animationSpec = if (isNestedDragging) snap() else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "stocks_hero_collapse",
            )
            val heroOutT = (collapseProgress / 0.45f).coerceIn(0f, 1f)
            val miniInT = ((collapseProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)

            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(top = topSafe),
            ) {
                // Screen 1 Proportion Header + Scroll-Collapsible Hero (hidden smoothly in focused stock search mode)
                val gain = state.portfolioGain
                val gainColor = if (gain >= 0.0) ext.stockGain else ext.stockLoss
                val pctStr = String.format("%+.2f%%", state.portfolioGainPct)
                val gainStr = strings.money(gain, signed = true, masked = masked)
                AnimatedVisibility(
                    visible = !isAnySearchFocused,
                    enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.navStocks,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                        color = colors.onSurface,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderGlassPill(
                            onClick = { showFeeSheet = true },
                            tint = glassPillTint,
                            borderHighlightAlpha = glassBorderAlpha,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = strings.fees,
                                tint = colors.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.fees,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }

                        HeaderGlassPill(
                            onClick = { showAddSheet = true },
                            tint = glassPillTint,
                            borderHighlightAlpha = glassBorderAlpha,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.add,
                                tint = accentPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.add,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }

                        LiquidGlassSurface(
                            shape = CircleShape,
                            tint = glassPillTint,
                            blurRadius = 14.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(32.dp)
                                .pressableScale(
                                    pressedScale = 0.92f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.NONE,
                                    onClick = onOpenSettings,
                                ),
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

                // Scroll-Collapsible Portfolio Summary Card (morphs smoothly into compact pill on scroll)
                val fallbackHeroPx = with(density) { 184.dp.toPx() }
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
                        .padding(horizontal = hPad)
                        .padding(top = 2.dp)
                        .then(
                            if (isCollapsing && expandedHeroHeightPx > 0) {
                                Modifier.height(containerHeightDp).clipToBounds()
                            } else {
                                Modifier.wrapContentHeight()
                            },
                        )
                        .zIndex(2f),
                ) {
                    if (heroOutT < 0.99f) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tint = glassCardTint,
                            blurRadius = 24.dp,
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
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Top Hero Value Header (exact alignment with Home & Assets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = strings.portfolioValue,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.toggle()
                                                onTogglePrivacyMask()
                                            }
                                            .padding(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (masked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (masked) strings.show else strings.hide,
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                AnimatedMoneyText(
                                    amount = state.portfolioMarketValue,
                                    masked = masked,
                                    style = MaterialTheme.typography.displaySmall.tabular.copy(
                                        fontSize = 26.sp,
                                        lineHeight = 30.sp,
                                    ),
                                    color = colors.onSurface,
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HeaderGlassPill(
                                        onClick = { onSyncNews() },
                                        tint = glassPillTint,
                                        borderHighlightAlpha = glassBorderAlpha,
                                        horizontalPadding = 7.dp,
                                        verticalPadding = 7.dp,
                                        haptic = HapticStyle.NONE,
                                    ) {
                                        if (state.isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.8.dp,
                                                color = accentPrimary,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("同步", "Sync", "同期"),
                                                tint = accentPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }

                                    HeaderGlassPill(
                                        onClick = onOpenAiReport,
                                        tint = accentPrimary,
                                        borderHighlightAlpha = glassBorderAlpha * 0.7f,
                                        horizontalPadding = 10.dp,
                                        verticalPadding = 5.dp,
                                        haptic = HapticStyle.NONE,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = strings.aiCheck,
                                            tint = accentOnPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = strings.aiCheck,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentOnPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = gainColor.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                                    border = BorderStroke(0.65.dp, gainColor.copy(alpha = if (ext.isDark) 0.36f else 0.30f)),
                                ) {
                                    SpoilerText(
                                        text = pctStr,
                                        masked = masked,
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                                        color = gainColor,
                                        contentAlignment = Alignment.Center,
                                        moteColor = gainColor.copy(alpha = 0.88f),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        // 今日損益＝市值和用昨收算的市值相差多少
                        val dayGain = remember(state.holdings) {
                            state.holdings.sumOf { dayChangeOf(it.marketValue, it.changePct) }.let { Math.round(it).toDouble() }
                        }
                        // Equal-width centered inner glass tiles matching Assets Net Worth card
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f),
                                border = BorderStroke(0.55.dp, if (ext.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = strings.costBasis,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    SpoilerMoneyText(
                                        amount = state.portfolioCostBasis,
                                        masked = masked,
                                        style = MaterialTheme.typography.bodyMedium.tabular,
                                        color = colors.onSurface,
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f),
                                border = BorderStroke(0.55.dp, if (ext.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = strings.tr("今日損益", "Today", "本日損益"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    SpoilerMoneyText(
                                        amount = dayGain,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.bodyMedium.tabular,
                                        color = if (dayGain > 0.5) ext.stockGain else if (dayGain < -0.5) ext.stockLoss else colors.onSurface,
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f),
                                border = BorderStroke(0.55.dp, if (ext.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = strings.tr("未實現損益", "Unrealized", "含み損益"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    SpoilerMoneyText(
                                        amount = gain,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.bodyMedium.tabular,
                                        color = gainColor,
                                    )
                                }
                            }
                        }

                        // Unified 24dp inline-text pill allocation bar matching Home & Assets
                        if (state.holdings.isNotEmpty()) {
                            val totalHoldVal = state.holdings.sumOf { it.marketValue.coerceAtLeast(0.0) }.coerceAtLeast(1.0)
                            val primaryStocks = state.holdings.take(2)
                            val primarySum = primaryStocks.sumOf { it.marketValue.coerceAtLeast(0.0) }
                            val otherVal = (totalHoldVal - primarySum).coerceAtLeast(0.0)
                            val percents = com.enwei.ledgerly.core.wholePercents(primaryStocks.map { it.marketValue } + otherVal)
                            val otherPct = percents.last()
                            val pillPalette = listOf(
                                accentPrimary to (if (ext.isDark) ext.brandForest else Color.White),
                                com.enwei.ledgerly.ui.theme.secondSegmentColors(),
                                colors.surfaceContainerHigh to colors.onSurface,
                            )
                            val segments = buildList {
                                primaryStocks.forEachIndexed { idx, stock ->
                                    val pct = percents[idx]
                                    if (pct > 0) {
                                        val pair = pillPalette[idx]
                                        add(Triple("${stock.ticker} $pct%", pct.toFloat().coerceAtLeast(26f), pair))
                                    }
                                }
                                if (state.holdings.size > 2 && otherPct > 0) {
                                    val label = strings.tr("其他 $otherPct%", "Other $otherPct%", "その他 $otherPct%")
                                    add(Triple(label, otherPct.toFloat().coerceAtLeast(32f), pillPalette[2]))
                                }
                            }
                            if (segments.isNotEmpty()) {
                                if (masked) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(24.dp)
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
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(24.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        segments.forEach { (label, weightVal, colorPair) ->
                                            val (bg, fg) = colorPair
                                            Box(
                                                modifier = Modifier
                                                    .weight(weightVal.coerceAtLeast(32f))
                                                    .fillMaxHeight()
                                                    .clip(CircleShape)
                                                    .background(bg),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                SpoilerText(
                                                    text = label,
                                                    masked = false,
                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                                                    color = fg,
                                                    contentAlignment = Alignment.Center,
                                                    minFontSize = 9.sp,
                                                    moteColor = fg.copy(alpha = 0.88f),
                                                    modifier = Modifier.padding(horizontal = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(CircleShape)
                                    // 沒有資料：和資產頁一樣的淡淡軌道底色，不畫空框
                                    .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.06f else 0.07f))
                                                        // 空的軌道也有一圈細框，淺色背景上才看得出來
                                                        .border(0.75.dp, if (ext.isDark) ext.heroCardOnBg.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f), CircleShape),
                            )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(CircleShape)
                                    // 沒有資料：和資產頁一樣的淡淡軌道底色，不畫空框
                                    .background(ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.06f else 0.07f))
                                    .border(0.75.dp, if (ext.isDark) ext.heroCardOnBg.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f), CircleShape),
                            )
                        }
                    }
                    }
                    }

                    if (miniInT > 0.01f) {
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
                                Text(
                                    text = strings.portfolioValue,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AnimatedMoneyText(
                                        amount = state.portfolioMarketValue,
                                        masked = masked,
                                        style = MaterialTheme.typography.titleSmall.tabular,
                                        color = colors.onSurface,
                                    )
                                    SpoilerText(
                                        text = pctStr,
                                        masked = masked,
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                                        color = gainColor,
                                        contentAlignment = Alignment.CenterEnd,
                                        moteColor = gainColor.copy(alpha = 0.88f),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                }
                } // end collapsible header + portfolio card

                // Compact 42dp Frosted Search Bar (tap enters focused top-anchored search mode above keyboard)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad)
                        .padding(top = if (isAnySearchFocused) 6.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    tint = glassCardTint,
                    blurRadius = 16.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .onGloballyPositioned { searchCoords[1] = it }
                        .weight(1f)
                        .height(44.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            searchActive = true
                            searchFocusRequester.requestFocus()
                            keyboardController?.show()
                        },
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
                            tint = if (isAnySearchFocused) accentPrimary else colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                FitText(
                                    text = if (selectedTab == 2) {
                                        strings.tr("搜尋新聞關鍵字、題材或代號", "Search news, topics, or tickers", "ニュース・テーマ・銘柄を検索")
                                    } else {
                                        strings.tr("搜尋台美日韓股代號", "Search TW/US/JP/KR stocks", "台湾／米国／日本／韓国の銘柄を検索")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(accentPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .onFocusChanged { f ->
                                        searchFocused = f.isFocused
                                        if (f.isFocused) searchActive = true
                                    },
                            )
                        }
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    searchQuery = ""
                                },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("清除", "Clear", "消去"),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = isAnySearchFocused) {
                    Text(
                        text = strings.tr("取消", "Cancel", "キャンセル"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.tap()
                                exitStockSearch()
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                    )
                }
                }

                if (isStockSearchMode) {
                    val displayResults = if (searchQuery.isBlank()) popularStocks else mergedSearchResults
                    val resultsScroll = rememberScrollState()
                    val moreResultsScope = androidx.compose.runtime.rememberCoroutineScope()
                    val imeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
                    val searchBottomPad = if (imeBottomDp > 40.dp) imeBottomDp + 10.dp else bottomClearance
                    val moreHintAlpha by animateFloatAsState(
                        if (resultsScroll.canScrollForward && resultsScroll.value < 40) 1f else 0f,
                        label = "stock_search_more_hint",
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .onGloballyPositioned { searchCoords[2] = it }
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = searchBottomPad)
                            .verticalScrollbar(resultsScroll, outset = 0.dp, endInset = 2.dp),
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tint = if (ext.isDark) Color.White.copy(alpha = 0.085f) else Color.White.copy(alpha = 0.68f),
                            blurRadius = 26.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = if (ext.isDark) 4.dp else 8.dp,
                            showGlossyHighlight = false,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = hPad),
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp, bottom = 6.dp, start = 6.dp, end = 6.dp)) {
                                if (displayResults.isNotEmpty()) {
                                    Text(
                                        text = if (searchQuery.isBlank()) {
                                            strings.tr("熱門推薦 · 共 ${displayResults.size} 檔", "Popular · ${displayResults.size}", "人気 · ${displayResults.size}件")
                                        } else {
                                            strings.tr("搜尋結果 · 共 ${displayResults.size} 筆", "Results · ${displayResults.size}", "検索結果 · ${displayResults.size}件")
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalEdgeFeather(
                                            topFade = 6.dp,
                                            bottomFade = 32.dp,
                                            fadeTop = resultsScroll.canScrollBackward,
                                            fadeBottom = resultsScroll.canScrollForward,
                                        )
                                        .verticalScroll(resultsScroll),
                                ) {
                                    if (isSearchingRemote && mergedSearchResults.isEmpty()) {
                                        AppIconFlowLoader(
                                            caption = strings.tr("搜尋台 / 美 / 日 / 韓股市場中…", "Searching TW / US / JP / KR…", "台湾／米国／日本／韓国を検索中…"),
                                            compact = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                        )
                                    }
                                    displayResults.forEach { (meta, existing) ->
                                        val (code, name, mkt) = meta
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    haptics.tap()
                                                    exitStockSearch()
                                                    onOpenStockDetail(code)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.12f),
                                                ) {
                                                    Text(
                                                        text = mkt,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentPrimary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                                FitText(
                                                    text = "$code $name",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.onSurface,
                                                )
                                            }
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (existing != null && existing.price > 0.0) {
                                                    Text(
                                                        text = stockPriceText(existing, strings),
                                                        style = MaterialTheme.typography.labelLarge.tabular,
                                                        color = colors.onSurface,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        haptics.toggle()
                                                        onToggleWatchlist(code)
                                                    },
                                                    modifier = Modifier.size(30.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = if (existing?.isWatchlist == true) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("加入或移除自選", "Watchlist", "ウォッチリスト"),
                                                        tint = if (existing?.isWatchlist == true) accentPrimary else colors.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(28.dp))
                                }
                                if (resultsScroll.maxValue > 0 && moreHintAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 8.dp)
                                            .graphicsLayer { alpha = moreHintAlpha },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = glassPillTint,
                                            border = BorderStroke(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                                            modifier = Modifier.pressableScale(
                                                pressedScale = 0.95f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.NONE,
                                                onClick = { moreResultsScope.launch { resultsScroll.animateScrollTo(resultsScroll.maxValue) } },
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = strings.tr("下方還有更多標的", "More below", "下にさらに表示"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                }
                            }
                        }
                    }
                } else {

                Spacer(Modifier.height(10.dp))

                // Sliding Spring Capsule Tabs (持股 / 自選 / 新聞)
                val tabs = remember(state.holdings.size, state.watchlistStocks.size, state.newsData.items.size, strings.tabHoldings, strings.tabWatchlist, strings.tabNews) {
                    listOf(
                        strings.tabHoldings to state.holdings.size,
                        strings.tabWatchlist to state.watchlistStocks.size,
                        // 新聞數量動輒上千，標在分頁上沒有意義
                        strings.tabNews to 0,
                    ).map { (label, count) ->
                        if (count > 0) "$label ($count)" else label
                    }
                }
                LiquidGlassSurface(
                    shape = CircleShape,
                    tint = glassPillTint,
                    blurRadius = 14.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad)
                        .height(46.dp),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                    ) {
                        val slotWidth = maxWidth / tabs.size
                        val indicatorOffset by animateDpAsState(
                            targetValue = slotWidth * selectedTab.coerceIn(0, tabs.lastIndex),
                            animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
                            label = "stocks_tab_slide",
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(slotWidth)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(if (ext.isDark) colors.surfaceContainerHigh else Color.White),
                        )
                        Row(modifier = Modifier.fillMaxSize()) {
                            tabs.forEachIndexed { index, label ->
                                val selected = selectedTab == index
                                val fg by animateColorAsState(
                                    targetValue = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                    label = "stocks_tab_fg_$index",
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .pressableScale(
                                            pressedScale = 0.96f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.TOGGLE,
                                            onClick = {
                                                searchFocusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                searchActive = false
                                                searchQuery = ""
                                                selectedTab = index
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    FitText(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = fg,
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Feather List Stage below Tabs
                val listImeBottomDp = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
                val listBottomPad = if (isNewsSearchMode && listImeBottomDp > 40.dp) listImeBottomDp + 16.dp else bottomClearance
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { if (selectedTab == 2) searchCoords[2] = it }
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .nestedScroll(stocksNestedScroll)
                        .verticalScrollbar(listState)
                        .verticalEdgeFeather(
                            topFade = if (listState.canScrollBackward) 16.dp else 0.dp,
                            bottomFade = 72.dp,
                            fadeTop = listState.canScrollBackward,
                            fadeBottom = listState.canScrollForward,
                        ),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = hPad, end = hPad, top = 4.dp, bottom = listBottomPad),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (selectedTab) {
                            0 -> {
                                if (!state.isLoaded || (state.isSyncing && state.holdings.isEmpty())) {
                                    item {
                                        FrostedFlowLoadingCard(
                                            caption = strings.tr("同步持股報價與走勢中…", "Syncing holdings & market prices…", "保有株の株価を同期中…"),
                                        )
                                    }
                                } else if (state.holdings.isEmpty()) {
                                    item {
                                        LedgerlyEmptyState(
                                            icon = Icons.AutoMirrored.Rounded.ShowChart,
                                            title = strings.emptyStocksTitle,
                                            description = strings.emptyStocksDesc,
                                            shimmerHint = strings.emptyStocksShimmer,
                                            actionLabel = strings.add,
                                            onAction = { showAddSheet = true },
                                        )
                                    }
                                } else {
                                    items(state.holdings, key = { "hold_${it.ticker}" }) { stock ->
                                        StockHoldingCard(
                                            stock = stock,
                                            masked = masked,
                                            glassCardTint = glassCardTint,
                                            glassBorderAlpha = glassBorderAlpha,
                                            onClick = { onOpenStockDetail(stock.ticker) },
                                        )
                                    }
                                    item {
                                        val totalDiv = state.holdings.sumOf { it.dividends }
                                        LiquidGlassSurface(
                                            shape = RoundedCornerShape(20.dp),
                                            tint = glassCardTint,
                                            blurRadius = 16.dp,
                                            borderHighlightAlpha = glassBorderAlpha,
                                            shadowElevation = 3.dp,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = strings.ytdDividends,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = colors.onSurfaceVariant,
                                                    )
                                                    SpoilerMoneyText(
                                                        amount = totalDiv,
                                                        masked = masked,
                                                        style = MaterialTheme.typography.titleLarge.tabular.copy(fontWeight = FontWeight.Bold),
                                                        color = colors.onSurface,
                                                    )
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                ) {
                                                    Text(
                                                        text = strings.tr("持續累計股利", "Dividend Stream", "配当の累計"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentPrimary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                if (state.watchlistStocks.isEmpty()) {
                                    item {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            LedgerlyEmptyState(
                                                icon = Icons.Rounded.BookmarkBorder,
                                                title = strings.emptyWatchlistTitle,
                                                description = strings.emptyWatchlistDesc,
                                                shimmerHint = strings.emptyStocksShimmer,
                                            )
                                            if (state.stocks.isNotEmpty()) {
                                                com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    items(state.stocks.take(8), key = { "quick_${it.ticker}" }) { stock ->
                                                        GlassFilterPill(
                                                            label = "${stock.ticker} ${stock.name}",
                                                            selected = stock.isWatchlist,
                                                            onClick = { onToggleWatchlist(stock.ticker) },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    items(state.watchlistStocks, key = { "watch_${it.ticker}" }) { stock ->
                                        StockWatchCard(
                                            stock = stock,
                                            glassCardTint = glassCardTint,
                                            glassBorderAlpha = glassBorderAlpha,
                                            onClick = { onOpenStockDetail(stock.ticker) },
                                            onToggleWatch = { onToggleWatchlist(stock.ticker) },
                                        )
                                    }
                                }
                            }

                            else -> {
                                // 只看最近 3 天（伺服器一次給上千則，全部列出只會讓人眼花）；最近沒有新聞時才退回全部
                                val recentNews = run {
                                    val cutoff = System.currentTimeMillis() / 1000 - 3 * 86_400L
                                    val sorted = state.newsData.items.sortedByDescending { it.epochSec }
                                    sorted.filter { it.epochSec == 0L || it.epochSec >= cutoff }.ifEmpty { sorted }
                                }.let { list ->
                                    // 跟持股、自選、關注題材有關的排前面，其餘照時間
                                    val mine = (state.holdings.map { it.ticker.uppercase() } + state.watchlistStocks.map { it.ticker.uppercase() }).toSet()
                                    val topics = state.settings.newsTopics
                                    val (rel, rest) = list.partition { n -> n.symbols.any { it.uppercase() in mine } || topics.any { t -> n.title.contains(t, true) } }
                                    rel + rest
                                }
                                val heldTickers = state.holdings.map { it.ticker.uppercase() }.toSet()
                                val watchTickers = state.watchlistStocks.map { it.ticker.uppercase() }.toSet()
                                val matchPredicate: (NewsItem, Int) -> Boolean = { item, fIdx ->
                                    val syms = item.symbols.map { it.uppercase() }
                                    val isTw = syms.any { s -> !s.contains('.') && marketOf(s) == Market.TW } ||
                                        "台" in item.source || "台" in item.theme || "TW" in item.source.uppercase()
                                    val isJpKr = syms.any { it.endsWith(".T") || it.endsWith(".KS") || it.endsWith(".KQ") } ||
                                        "日" in item.theme || "韓" in item.theme || "JP" in item.source.uppercase() || "KR" in item.source.uppercase()
                                    when (fIdx) {
                                        1 -> syms.any { it in heldTickers }
                                        2 -> syms.any { it in watchTickers }
                                        3 -> isTw
                                        4 -> !isTw && !isJpKr
                                        5 -> isJpKr
                                        6 -> state.settings.newsTopics.any { t -> item.title.contains(t, true) || item.content.contains(t, true) || item.theme.contains(t, true) || item.symbols.any { it.equals(t, true) } }
                                        else -> true
                                    }
                                }
                                item {
                                    val filterLabels = listOf(
                                        strings.tr("全部", "All", "すべて"),
                                        strings.tr("持股相關", "Holdings", "保有"),
                                        strings.tr("自選相關", "Watchlist", "注目"),
                                        strings.tr("台股", "TW", "台湾"),
                                        strings.tr("美股", "US", "米国"),
                                        strings.tr("日韓", "JP/KR", "日韓"),
                                        strings.tr("我的關注", "Following", "フォロー"),
                                    )
                                    com.enwei.ledgerly.ui.components.ScrollHintRow(
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        items(filterLabels.size) { idx ->
                                            if (idx == 6 && state.settings.newsTopics.isEmpty()) return@items
                                            val cnt = if (idx == 0) recentNews.size else recentNews.count { matchPredicate(it, idx) }
                                            GlassFilterPill(
                                                label = "${filterLabels[idx]} ($cnt)",
                                                selected = newsFilter == idx,
                                                onClick = { newsFilter = idx },
                                            )
                                        }
                                        item {
                                            GlassFilterPill(
                                                label = strings.tr("＋ 關注題材", "+ Follow topic", "＋ テーマ"),
                                                selected = false,
                                                onClick = { showTopicDialog = true },
                                            )
                                        }
                                    }
                                }

                                val newsQ = searchQuery.trim()
                                val filteredNews = recentNews.filter { item ->
                                    val okFilter = matchPredicate(item, newsFilter)
                                    val okQ = newsQ.isBlank() ||
                                        item.title.contains(newsQ, ignoreCase = true) ||
                                        item.content.contains(newsQ, ignoreCase = true) ||
                                        item.theme.contains(newsQ, ignoreCase = true) ||
                                        item.symbols.any { it.contains(newsQ, ignoreCase = true) }
                                    okFilter && okQ
                                }

                                if (!state.isLoaded || (state.isSyncing && state.newsData.items.isEmpty())) {
                                    item {
                                        FrostedFlowLoadingCard(
                                            caption = strings.tr("彙整台／美／日／韓市場新聞中…", "Syncing market & holding news…", "各市場のニュースを集計中…"),
                                        )
                                    }
                                } else if (filteredNews.isEmpty()) {
                                    item {
                                        LedgerlyEmptyState(
                                            icon = Icons.Rounded.Newspaper,
                                            title = strings.emptyNewsTitle,
                                            description = strings.emptyNewsDesc,
                                            shimmerHint = strings.emptyReportShimmer,
                                            actionLabel = strings.syncServerNow,
                                            onAction = onSyncNews,
                                        )
                                    }
                                } else {
                                    item {
                                        Text(
                                            text = if (newsQ.isNotBlank()) {
                                                strings.tr(
                                                    "新聞搜尋「$newsQ」· 找到 ${filteredNews.size} 則",
                                                    "News matching \"$newsQ\" · ${filteredNews.size}",
                                                    "「$newsQ」のニュース · ${filteredNews.size} 件",
                                                )
                                            } else {
                                                strings.tr("最近 3 天 · 共 ${filteredNews.size} 則，和你有關的排在前面", "Last 3 days · ${filteredNews.size}, yours first", "直近 3 日 · ${filteredNews.size} 件")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (newsQ.isNotBlank()) accentPrimary else colors.onSurfaceVariant,
                                            modifier = Modifier.padding(start = 4.dp),
                                        )
                                    }
                                    items(filteredNews.take(newsShown), key = { it.id }) { item ->
                                        val publishedStr = remember(item.epochSec) {
                                            com.enwei.ledgerly.ui.components.newsTimeText(item.epochSec, strings)
                                        }
                                        val bodyPreview = item.note.ifBlank { item.content }
                                        val srcLabel = item.source.ifBlank { if (item.local) "TW" else "Global" }
                                        val metaLine = buildString {
                                            append(srcLabel)
                                            if (item.theme.isNotBlank()) append("  ${com.enwei.ledgerly.ui.tr(item.theme)}")
                                            if (publishedStr.isNotBlank()) append("  $publishedStr")
                                        }
                                        LiquidGlassSurface(
                                            shape = RoundedCornerShape(20.dp),
                                            tint = glassCardTint,
                                            blurRadius = 16.dp,
                                            borderHighlightAlpha = glassBorderAlpha,
                                            shadowElevation = 3.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .pressableScale(
                                                    pressedScale = 0.985f,
                                                    shape = RoundedCornerShape(20.dp),
                                                    haptic = HapticStyle.LIGHT_IMPACT,
                                                    onClick = { inspectedNews = item },
                                                ),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                FitText(
                                                    text = metaLine,
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    color = accentPrimary,
                                                )
                                                Text(
                                                    text = item.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onSurface,
                                                )
                                                if (bodyPreview.isNotBlank()) {
                                                    Text(
                                                        text = bodyPreview,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (item.symbols.isNotEmpty()) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        item.symbols.take(4).forEach { ticker ->
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = glassPillTint,
                                                                modifier = Modifier
                                                                    .clip(CircleShape)
                                                                    .clickable {
                                                                        haptics.tap()
                                                                        onOpenStockDetail(ticker)
                                                                    },
                                                            ) {
                                                                Text(
                                                                    text = ticker,
                                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                                    color = colors.secondary,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (filteredNews.size > newsShown) {
                                        item(key = "news_more") {
                                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                                GlassFilterPill(
                                                    label = strings.tr("再看 ${minOf(20, filteredNews.size - newsShown)} 則（還有 ${filteredNews.size - newsShown} 則）",
                                                        "Show ${minOf(20, filteredNews.size - newsShown)} more", "さらに ${minOf(20, filteredNews.size - newsShown)} 件"),
                                                    selected = false,
                                                    onClick = { newsShown += 20 },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                } // end normal tabs + list mode
            }

            BottomEdgeFadeScrim(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f),
            )
        }
    }

    inspectedNews?.let { article ->
        com.enwei.ledgerly.ui.components.NewsArticleModalSheet(
            article = article,
            onDismiss = { inspectedNews = null },
            onOpenStockDetail = onOpenStockDetail,
        )
    }

    if (showAddSheet) {
        StockAddSheet(
            state = state,
            strings = strings,
            onDismiss = { showAddSheet = false },
            onAddHolding = { d -> haptics.confirm(); onAddHolding(d); showAddSheet = false },
            onSaveFeeSettings = onSaveFeeSettings,
            onImportCsv = onImportCsv,
        )
    }

    // 我的關注題材：加入後手機會另外查這些新聞，「我的關注」篩選只看這些
    if (showTopicDialog) {
        var topics by remember { mutableStateOf(state.settings.newsTopics) }
        var input by remember { mutableStateOf("") }
        val suggestions = listOf("半導體", "AI 伺服器", "高股息", "電動車", "美債", "匯率", "聯準會", "航運", "生技", "NVIDIA").filter { it !in topics }
        fun addInput() { input.trim().takeIf { it.length >= 2 }?.let { topics = topics + it }; input = "" }
        GlassAlertDialog(
            onDismissRequest = { showTopicDialog = false },
            title = { Text(strings.tr("關注題材", "Topics you follow", "フォロー中のテーマ")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        strings.tr("加入想追的題材或公司，手機會另外查這些新聞（只在你的手機上查，伺服器不會知道）。", "Add topics or companies; your phone looks up their news on its own.", "テーマや企業を追加すると、端末でニュースを探します。"),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = input, onValueChange = { input = it.take(20) }, singleLine = true,
                        placeholder = { Text(strings.tr("例如：電動車、台積電", "e.g. EV, TSMC", "例：EV")) },
                        trailingIcon = { TextButton(onClick = { addInput() }, enabled = input.trim().length >= 2) { Text(strings.tr("加入", "Add", "追加")) } },
                        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { addInput() }),
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                    )
                    if (topics.isNotEmpty()) com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(topics.sorted()) { t -> GlassFilterPill(label = "$t  ✕", selected = true, onClick = { topics = topics - t }) }
                    }
                    if (suggestions.isNotEmpty()) {
                        Text(strings.tr("常見題材", "Suggestions", "よくあるテーマ"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(suggestions) { t -> GlassFilterPill(label = "＋ $t", selected = false, onClick = { topics = topics + t }) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    addInput()
                    val changed = topics != state.settings.newsTopics
                    onSetNewsTopics(topics); showTopicDialog = false
                    if (changed) { if (topics.isNotEmpty()) newsFilter = 6; onSyncNews() }
                }) { Text(strings.tr("完成", "Done", "完了")) }
            },
            dismissButton = { TextButton(onClick = { showTopicDialog = false }) { Text(strings.tr("取消", "Cancel", "キャンセル")) } },
        )
    }

    if (showFeeSheet) {
        var discountRatio by remember(state.settings.feeDiscount) {
            mutableFloatStateOf(state.settings.feeDiscount.toFloat().coerceIn(0.10f, 1.0f))
        }
        var minFeeInt by remember(state.settings.minFee) {
            mutableIntStateOf(state.settings.minFee.roundToInt().coerceIn(1, 50))
        }
        var oddMinFeeInt by remember(state.settings.oddLotMinFee) {
            mutableIntStateOf(state.settings.oddLotMinFee.roundToInt().coerceIn(1, 20))
        }
        var isEtf by remember { mutableStateOf(false) }

        val effectiveFeePct = 0.1425 * discountRatio
        val taxPct = if (isEtf) 0.10 else 0.30
        val breakevenPct = effectiveFeePct * 2.0 + taxPct
        val discountLabel = if (discountRatio >= 0.995f) {
            strings.tr("原價", "100%", "割引なし")
        } else {
            val zhe = discountRatio * 10f
            if (isZh) "${String.format("%.1f", zhe).removeSuffix(".0")} 折" else "${(discountRatio * 100f).roundToInt()}%"
        }

        GlassModalSheet(
            onDismissRequest = { showFeeSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = strings.tr("券商手續費設定", "Broker Fee Settings", "証券手数料の設定"),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                            color = colors.onSurface,
                        )
                        Text(
                            text = strings.tr("自動套用至持股成本與預估賣出試算", "Applied to portfolio cost basis & estimates", "取得単価と売却試算に自動で反映"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.12f),
                    ) {
                        Text(
                            text = discountLabel,
                            style = MaterialTheme.typography.labelMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = accentPrimary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        )
                    }
                }

                // Quick Discount Preset Pills
                Column(Modifier.fillMaxWidth()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.tr("手續費折數 (基準 0.1425%)", "Commission Discount", "手数料割引率（基準 0.1425%）"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillTint,
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.7f)),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .pressableScale(
                                            pressedScale = 0.90f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.KEY_TICK,
                                            onClick = { discountRatio = (discountRatio - 0.05f).coerceIn(0.10f, 1.0f) },
                                        ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("−", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillTint,
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.7f)),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .pressableScale(
                                            pressedScale = 0.90f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.KEY_TICK,
                                            onClick = { discountRatio = (discountRatio + 0.05f).coerceIn(0.10f, 1.0f) },
                                        ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("+", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                0.28f to (strings.tr("2.8折", "28%", "72%引")),
                                0.30f to (strings.tr("3折", "30%", "70%引")),
                                0.60f to (strings.tr("6折", "60%", "40%引")),
                                1.00f to (strings.tr("原價", "100%", "割引なし")),
                            ).forEach { (ratio, lbl) ->
                                val picked = kotlin.math.abs(discountRatio - ratio) < 0.015f
                                Surface(
                                    shape = CircleShape,
                                    color = if (picked) accentPrimary else glassPillTint,
                                    border = BorderStroke(
                                        0.6.dp,
                                        if (picked) accentPrimary else Color.White.copy(alpha = glassBorderAlpha * 0.7f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressableScale(
                                            pressedScale = 0.94f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.TOGGLE,
                                            onClick = { discountRatio = ratio },
                                        ),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 7.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall.tabular,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                            color = if (picked) accentOnPrimary else colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))

                        // Min Fee Steppers (Standard Lot & Odd Lot)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            listOf(
                                Triple(strings.tr("整股低消", "Lot Min", "単元最低"), minFeeInt, { next: Int -> minFeeInt = next.coerceIn(1, 50) }),
                                Triple(strings.tr("零股低消", "Odd Min", "端株最低"), oddMinFeeInt, { next: Int -> oddMinFeeInt = next.coerceIn(1, 20) }),
                            ).forEach { (title, curVal, onUpdateVal) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.Transparent,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                            Text(
                                                "NT$$curVal",
                                                style = MaterialTheme.typography.labelMedium.tabular,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Surface(
                                                shape = CircleShape,
                                                color = glassPillTint,
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.90f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.KEY_TICK,
                                                    ) {
                                                        onUpdateVal(curVal - if (curVal > 5) 5 else 1)
                                                    },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("−", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = glassPillTint,
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.90f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.KEY_TICK,
                                                    ) {
                                                        onUpdateVal(curVal + if (curVal >= 5) 5 else 1)
                                                    },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("+", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))

                // Tax mode toggle + Breakeven Summary
                Column(Modifier.fillMaxWidth()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassFilterPill(
                                label = strings.tr("一般個股 0.3%", "Stock 0.3%", "一般株 0.3%"),
                                selected = !isEtf,
                                onClick = { isEtf = false },
                            )
                            GlassFilterPill(
                                label = "ETF 0.1%",
                                selected = isEtf,
                                onClick = { isEtf = true },
                            )
                        }
                        FeeRow(strings.tr("單邊實質費率", "Effective Rate", "片道の実質手数料率"), String.format("%.4f%%", effectiveFeePct))
                        FeeRow(strings.tr("賣出證交稅率", "Sell Tax Rate", "売却時の証券取引税率"), String.format("%.1f%%", taxPct))
                        HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                        FeeRow(
                            label = strings.tr("損益兩平漲幅", "Breakeven Move", "損益分岐の上昇率"),
                            value = String.format("+%.3f%%", breakevenPct),
                            highlight = true,
                        )
                    }
                }

                Button(
                    onClick = {
                        haptics.confirm()
                        onSaveFeeSettings(
                            discountRatio.toDouble(),
                            minFeeInt.toDouble(),
                            oddMinFeeInt.toDouble(),
                        )
                        showFeeSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentPrimary,
                        contentColor = accentOnPrimary,
                    ),
                ) {
                    Text(strings.tr("套用券商設定", "Apply Broker Fees", "手数料設定を適用"), fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun FeeRow(label: String, value: String, highlight: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (highlight) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabular,
            color = if (highlight) colors.secondary else colors.onSurface,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
private fun StockHoldingCard(
    stock: UiStock,
    masked: Boolean,
    glassCardTint: Color,
    glassBorderAlpha: Float,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val gainColor = if (stock.unrealized >= 0.0) ext.stockGain else ext.stockLoss

    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        tint = glassCardTint,
        blurRadius = 16.dp,
        borderHighlightAlpha = glassBorderAlpha,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(20.dp),
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top Tier: Identity (Left) | Smooth Sparkline (Center) | Valuation + Return % (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1.0f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stock.ticker,
                            style = MaterialTheme.typography.titleMedium.tabular,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stock.exchange,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    FitText(
                        text = stock.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .padding(horizontal = 6.dp),
                ) {
                    MiniSparkline(
                        points = stock.sparkline,
                        lineColor = sparkColor(stock.sparkline, ext.stockGain, ext.stockLoss),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1.2f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SpoilerMoneyText(
                        amount = stock.marketValue,
                        masked = masked,
                        style = MaterialTheme.typography.titleSmall.tabular,
                        color = colors.onSurface,
                    )
                    // 現價與今日漲跌：看持股時最先想知道的
                    if (stock.price > 0.0) Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.price),
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = String.format("%+.2f%%", stock.changePct),
                            style = MaterialTheme.typography.labelSmall.tabular,
                            fontWeight = FontWeight.SemiBold,
                            color = if (stock.changePct > 0.0) ext.stockGain else if (stock.changePct < 0.0) ext.stockLoss else colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.24f else 0.32f),
            )

            // Bottom Tier: Shares + labeled Avg Cost (no dots, no noisy boxes) | Unrealized P&L
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpoilerText(
                        text = "${com.enwei.ledgerly.ui.shareText(stock.shares)} ${strings.tr("股", "sh", "株")}",
                        masked = masked,
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = colors.onSurfaceVariant,
                        moteColor = colors.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.tr("均價", "Avg", "平均"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                        )
                        com.enwei.ledgerly.ui.components.SpoilerText(
                            text = com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.avgCost),
                            masked = masked,
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurface,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    SpoilerMoneyText(
                        amount = stock.unrealized,
                        signed = true,
                        masked = masked,
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = gainColor,
                    )
                    SpoilerText(
                        text = String.format("(%+.1f%%)", stock.unrealizedPct),
                        masked = masked,
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = gainColor,
                        contentAlignment = Alignment.CenterEnd,
                        moteColor = gainColor.copy(alpha = 0.88f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StockWatchCard(
    stock: UiStock,
    glassCardTint: Color,
    glassBorderAlpha: Float,
    onClick: () -> Unit,
    onToggleWatch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val pctColor = if (stock.changePct >= 0.0) ext.stockGain else ext.stockLoss

    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        tint = glassCardTint,
        blurRadius = 16.dp,
        borderHighlightAlpha = glassBorderAlpha,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(20.dp),
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = onClick,
            ),
    ) {
        // 左：代號（粗）＋交易所小字，下一行名稱（太長就省略）；中：走勢；右：價格與漲跌；最右：小書籤
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stock.ticker.substringBefore('.'),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = stock.exchange,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = stock.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }

            MiniSparkline(
                points = stock.sparkline,
                lineColor = sparkColor(stock.sparkline, ext.stockGain, ext.stockLoss),
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .width(48.dp)
                    .height(24.dp),
            )

            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 78.dp)) {
                Text(
                    text = if (stock.price > 0.0) stockPriceText(stock, strings) else "—",
                    style = MaterialTheme.typography.titleSmall.tabular,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = String.format("%+.2f%%", stock.changePct),
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = pctColor,
                )
            }
            IconButton(onClick = onToggleWatch, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (stock.isWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("加入或移除自選", "Watchlist", "ウォッチリスト"),
                    tint = if (stock.isWatchlist) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** 報價一律用該市場的原幣顯示 */
@Suppress("UNUSED_PARAMETER")
internal fun stockPriceText(stock: UiStock, strings: com.enwei.ledgerly.ui.theme.LedgerlyStrings): String =
    com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.price)

/** 走勢線的顏色跟著線本身的漲跌（近一個月），不用當天漲跌，才不會往上走卻是跌的顏色 */
/** 由現在市值和當日漲跌幅，反推當日增減的金額 */
internal fun dayChangeOf(marketValue: Double, changePct: Double): Double =
    if (changePct <= -100.0) 0.0 else marketValue - marketValue / (1.0 + changePct / 100.0)

internal fun sparkColor(points: List<Float>, gain: Color, loss: Color): Color =
    if (points.size < 2 || points.last() >= points.first()) gain else loss

@Composable
internal fun MiniSparkline(
    points: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) {
        Spacer(modifier)
        return
    }
    Canvas(modifier = modifier) {
        val lo = points.minOrNull() ?: 0f
        val hi = points.maxOrNull() ?: 1f
        val span = max(0.001f, hi - lo)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val path = Path()
        val coords = points.mapIndexed { idx, value ->
            val x = idx * stepX
            val norm = (value - lo) / span
            val y = size.height - norm * size.height * 0.78f - size.height * 0.11f
            Offset(x, y)
        }
        coords.forEachIndexed { idx, pt ->
            if (idx == 0) {
                path.moveTo(pt.x, pt.y)
            } else {
                val prev = coords[idx - 1]
                val midX = (prev.x + pt.x) / 2f
                val midY = (prev.y + pt.y) / 2f
                if (idx == 1) {
                    path.lineTo(midX, midY)
                } else {
                    path.quadraticTo(prev.x, prev.y, midX, midY)
                }
            }
        }
        val last = coords.last()
        path.lineTo(last.x, last.y)
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}


@Composable
private fun StockAddSheet(
    state: com.enwei.ledgerly.ui.LedgerlyUiState,
    strings: com.enwei.ledgerly.ui.theme.LedgerlyStrings,
    onDismiss: () -> Unit,
    onAddHolding: (com.enwei.ledgerly.ui.TradeDraft) -> Unit,
    onSaveFeeSettings: (Double, Double, Double) -> Unit,
    onImportCsv: (android.net.Uri, (String) -> Unit) -> Unit = { _, _ -> },
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val haptics = LocalLedgerlyHaptics.current
    var side by remember { mutableStateOf(com.enwei.ledgerly.core.StockSide.BUY) }
    var importMsg by remember { mutableStateOf<String?>(null) }
    var showImportHelp by remember { mutableStateOf(false) }
    val csvPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) { importMsg = strings.tr("匯入中…", "Importing…", "取り込み中…"); onImportCsv(uri) { importMsg = it } } }
    var tickerInput by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<UiStock?>(null) }
    var sharesInput by remember { mutableStateOf("1000") }
    var costInput by remember { mutableStateOf("") }
    var feeInput by remember { mutableStateOf("") }
    var taxInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var tradeDate by remember { mutableStateOf(java.time.LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val brokers = remember(state.accounts) { state.accounts.filter { it.raw.type == com.enwei.ledgerly.data.AccountType.BROKERAGE && !it.raw.archived } }
    val banks = remember(state.accounts) { state.accounts.filter { it.raw.type == com.enwei.ledgerly.data.AccountType.BANK && !it.raw.archived } }
    var brokerId by remember { mutableStateOf(brokers.firstOrNull()?.id) }
    var cashId by remember { mutableStateOf(brokers.firstOrNull()?.raw?.linkedAccountId) }
    val broker = brokers.firstOrNull { it.id == brokerId }
    var discount by remember(brokerId) { mutableStateOf(broker?.raw?.feeDiscount ?: state.settings.feeDiscount) }
    var minFee by remember { mutableStateOf(state.settings.minFee) }
    var oddMin by remember { mutableStateOf(state.settings.oddLotMinFee) }
    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.onSurface.copy(alpha = 0.14f),
        focusedContainerColor = colors.onSurface.copy(alpha = 0.04f),
        unfocusedContainerColor = colors.onSurface.copy(alpha = 0.04f),
        cursorColor = colors.primary,
        focusedLabelColor = colors.primary,
    )
    val isSell = side == com.enwei.ledgerly.core.StockSide.SELL
    val q = tickerInput.trim()
    // 賣出時只列手上的持股
    val pool = if (isSell) state.stocks.filter { s -> state.holdings.any { it.ticker.equals(s.ticker, true) } } else state.stocks
    val suggestions = remember(q, pool, picked) {
        if (picked?.ticker == q) emptyList()
        else if (q.isBlank()) (if (isSell) pool.take(6) else emptyList())
        else pool.filter { it.ticker.startsWith(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true) }.take(4)
    }
    val match = picked ?: state.stocks.firstOrNull { it.ticker.equals(q, ignoreCase = true) }
    val held = state.holdings.firstOrNull { it.ticker.equals(match?.ticker ?: q, true) }
    val shares = sharesInput.toDoubleOrNull() ?: 0.0
    val price = costInput.toDoubleOrNull() ?: match?.price?.takeIf { it > 0 } ?: 0.0
    val isTw = match?.market == Market.TW || (match == null && q.firstOrNull()?.isDigit() == true)
    val gross = shares * price
    val autoFee = if (isTw && gross > 0) maxOf(kotlin.math.floor(gross * 0.001425 * discount), if (shares < 1000) oddMin else minFee) else 0.0
    // 證交稅：ETF（00 開頭）0.1%，一般股票 0.3%，只有賣出要繳
    val autoTax = if (isTw && isSell && gross > 0) kotlin.math.floor(gross * (if (q.startsWith("00")) 0.001 else 0.003)) else 0.0
    val fee = feeInput.toDoubleOrNull() ?: autoFee
    val tax = taxInput.toDoubleOrNull() ?: autoTax
    val formScroll = rememberScrollState()

    @Composable
    fun sectionLabel(t: String) = Text(t, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.tr("新增交易", "Add trade", "取引を追加"), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp), color = colors.onSurface, modifier = Modifier.weight(1f))
                androidx.compose.material3.TextButton(onClick = { showImportHelp = true }) {
                    Text(strings.tr("匯入", "Import", "取込"), color = colors.onSurfaceVariant)
                }
                // 買進 / 賣出
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlassFilterPill(label = strings.tr("買進", "Buy", "買い"), selected = !isSell, onClick = { side = com.enwei.ledgerly.core.StockSide.BUY; taxInput = "" })
                    GlassFilterPill(label = strings.tr("賣出", "Sell", "売り"), selected = isSell, onClick = { side = com.enwei.ledgerly.core.StockSide.SELL; picked = null; tickerInput = "" })
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScrollbar(formScroll, outset = 20.dp, endInset = 2.dp)
                    .verticalScroll(formScroll),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                com.enwei.ledgerly.ui.components.AccountFormField(
                    label = if (isSell) strings.tr("要賣出的股票", "Stock to sell", "売却する銘柄") else strings.tr("股票代號或名稱", "Ticker or name", "銘柄コードまたは名前"),
                    value = tickerInput,
                    onValueChange = { tickerInput = it; picked = null },
                    placeholder = "2330 / AAPL",
                    isDark = ext.isDark,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (suggestions.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().background(colors.onSurface.copy(alpha = 0.05f), fieldShape)) {
                        Text(
                            text = strings.tr("推薦標的 · 共 ${suggestions.size} 筆", "Suggested · ${suggestions.size}", "候補 · ${suggestions.size}件"),
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 2.dp),
                        )
                        suggestions.forEach { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    haptics.tap(); picked = st; tickerInput = st.ticker
                                    // 帶入目前股價；賣出時帶入持有股數
                                    if (st.price > 0) costInput = String.format(java.util.Locale.US, "%.2f", st.price)
                                    if (isSell) state.holdings.firstOrNull { it.ticker.equals(st.ticker, true) }?.let { sharesInput = com.enwei.ledgerly.ui.shareText(it.shares) }
                                }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(st.ticker.substringBefore('.'), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                Spacer(Modifier.width(8.dp))
                                Text(st.name, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (st.price > 0) Text(stockPriceText(st, strings), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (isSell && held != null) {
                    Text(com.enwei.ledgerly.ui.shareText(held.shares).let { strings.tr("目前持有 $it 股", "You hold $it shares", "保有 $it 株") }, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                // 股數：台股常用整張與零股
                com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = buildList {
                        if (isSell && held != null) add(held.shares to strings.tr("全部賣出", "All", "全株"))
                        if (isTw || q.isBlank()) {
                            add(1000.0 to strings.tr("1 張", "1 lot", "1 単元")); add(2000.0 to strings.tr("2 張", "2 lots", "2 単元"))
                            add(5000.0 to strings.tr("5 張", "5 lots", "5 単元")); add(100.0 to strings.tr("零股 100", "100 sh", "100 株")); add(10.0 to strings.tr("零股 10", "10 sh", "10 株"))
                        } else {
                            listOf(1.0, 5.0, 10.0, 100.0).forEach { n -> com.enwei.ledgerly.ui.shareText(n).let { add(n to strings.tr("$it 股", it, "$it 株")) } }
                        }
                    }
                    items(presets.size) { i ->
                        val (n, label) = presets[i]
                        GlassFilterPill(label = label, selected = shares == n, onClick = { sharesInput = com.enwei.ledgerly.ui.shareText(n) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.enwei.ledgerly.ui.components.AccountFormField(
                        label = strings.tr("股數", "Shares", "株数"),
                        value = sharesInput,
                        // 台股以股為單位；美股可以買零碎股，允許小數
                        onValueChange = { v -> sharesInput = if (isTw) v.filter { it.isDigit() } else v.filterIndexed { i, ch -> ch.isDigit() || (ch == '.' && v.indexOf('.') == i) } },
                        placeholder = "",
                        isDark = ext.isDark,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f,
                    ),
                    )
                    com.enwei.ledgerly.ui.components.AccountFormField(
                        label = strings.tr("成交價", "Price", "約定単価"),
                        value = costInput,
                        onValueChange = { v -> costInput = v.filter { it.isDigit() || it == '.' } },
                        placeholder = match?.takeIf { it.price > 0 }?.let { String.format("%.2f", it.price) } ?: "",
                        isDark = ext.isDark,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1.2f,
                    ),
                    )
                }

                // 交易日期
                sectionLabel(strings.tr("交易日期", "Trade date", "取引日"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val today = java.time.LocalDate.now()
                    GlassFilterPill(label = strings.tr("今天", "Today", "今日"), selected = tradeDate == today, onClick = { tradeDate = today })
                    GlassFilterPill(label = strings.tr("昨天", "Yesterday", "昨日"), selected = tradeDate == today.minusDays(1), onClick = { tradeDate = today.minusDays(1) })
                    GlassFilterPill(
                        label = if (tradeDate != today && tradeDate != today.minusDays(1)) "${tradeDate.year}/${tradeDate.monthValue}/${tradeDate.dayOfMonth}" else strings.tr("選擇日期", "Pick date", "日付を選択"),
                        selected = tradeDate != today && tradeDate != today.minusDays(1),
                        onClick = { showDatePicker = true },
                    )
                }

                // 證券帳戶：選了會自動帶入該帳戶的手續費折數與交割銀行
                sectionLabel(strings.tr("證券帳戶", "Brokerage account", "証券口座"))
                if (brokers.isEmpty()) {
                    Text(strings.tr("還沒有證券帳戶，可以在「資產 › 新增帳戶」選證券交割建立，之後手續費會自動帶入。", "No brokerage account yet. You can add one in Assets.", "証券口座がありません。資産から追加できます。"),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(brokers.size) { i ->
                            val b = brokers[i]
                            GlassFilterPill(
                                label = b.name + (b.raw.feeDiscount?.let { " · ${com.enwei.ledgerly.ui.components.discountLabel(it)}" } ?: ""),
                                selected = brokerId == b.id,
                                onClick = { brokerId = b.id; b.raw.linkedAccountId?.let { cashId = it }; feeInput = "" },
                            )
                        }
                    }
                }
                if (banks.isNotEmpty()) {
                    sectionLabel(strings.tr("交割銀行（金額會反映在這個帳戶）", "Settlement account", "決済口座"))
                    com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { GlassFilterPill(label = strings.tr("不指定", "None", "指定なし"), selected = cashId == null, onClick = { cashId = null }) }
                        items(banks.size) { i ->
                            val b = banks[i]
                            GlassFilterPill(label = b.name, selected = cashId == b.id, onClick = { cashId = b.id })
                        }
                    }
                }
                if (isTw) {
                    sectionLabel(strings.tr("券商手續費折扣（參考值，可自行修改）", "Broker fee discount", "手数料割引"))
                    com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(com.enwei.ledgerly.ui.components.BROKER_PRESETS.size) { i ->
                            val b = com.enwei.ledgerly.ui.components.BROKER_PRESETS[i]
                            GlassFilterPill(
                                label = com.enwei.ledgerly.ui.components.brokerLabel(b),
                                selected = kotlin.math.abs(discount - b.discount) < 0.001 && minFee == b.minFee,
                                onClick = {
                                    discount = b.discount; minFee = b.minFee; oddMin = b.oddMinFee; feeInput = ""
                                    if (broker == null) onSaveFeeSettings(b.discount, b.minFee, b.oddMinFee)
                                },
                            )
                        }
                    }
                }
                // 手續費 / 證交稅：自動算好，可以改成對帳單上的實際數字
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.enwei.ledgerly.ui.components.AccountFormField(
                        label = strings.tr("手續費", "Fee", "手数料"),
                        value = feeInput,
                        onValueChange = { v -> feeInput = v.filter { it.isDigit() || it == '.' } },
                        placeholder = String.format("%,.0f", autoFee),
                        isDark = ext.isDark,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f,
                    ),
                    )
                    if (isSell) com.enwei.ledgerly.ui.components.AccountFormField(
                        label = strings.tr("證交稅", "Tax", "取引税"),
                        value = taxInput,
                        onValueChange = { v -> taxInput = v.filter { it.isDigit() || it == '.' } },
                        placeholder = String.format("%,.0f", autoTax),
                        isDark = ext.isDark,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f,
                    ),
                    )
                }
                com.enwei.ledgerly.ui.components.AccountFormField(
                    label = strings.tr("備註（選填）", "Note (optional)", "メモ（任意）"),
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = "",
                    isDark = ext.isDark,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (gross > 0) {
                    Column(
                        Modifier.fillMaxWidth().background(colors.onSurface.copy(alpha = 0.05f), fieldShape).padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        @Composable fun line(k: String, v: String, strong: Boolean = false) = Row(Modifier.fillMaxWidth()) {
                            Text(k, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(v, style = if (strong) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                                fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal, color = colors.onSurface)
                        }
                        line(strings.tr("成交金額", "Amount", "約定金額"), String.format("%,.0f", gross))
                        line(strings.tr("手續費", "Fee", "手数料"), String.format("%,.0f", fee))
                        if (isSell) line(strings.tr("證交稅", "Tax", "取引税"), String.format("%,.0f", tax))
                        if (isSell) line(strings.tr("實收金額", "Net proceeds", "受取額"), String.format("%,.0f", gross - fee - tax), strong = true)
                        else line(strings.tr("總成本", "Total cost", "総コスト"), String.format("%,.0f", gross + fee), strong = true)
                    }
                }
            }
            val canSave = q.isNotBlank() && shares > 0 && price > 0
            Button(
                onClick = {
                    val ticker = (picked?.ticker ?: q)
                    if (canSave) onAddHolding(
                        com.enwei.ledgerly.ui.TradeDraft(
                            ticker = ticker, side = side, shares = shares.toDouble(), price = price, date = tradeDate,
                            brokerAccountId = brokerId, cashAccountId = cashId,
                            fee = feeInput.toDoubleOrNull() ?: autoFee.takeIf { isTw },
                            tax = taxInput.toDoubleOrNull() ?: autoTax.takeIf { isTw && isSell },
                            note = noteInput,
                        ),
                    )
                },
                enabled = canSave,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            ) { Text(if (isSell) strings.tr("記錄賣出", "Save sale", "売却を記録") else strings.tr("記錄買進", "Save purchase", "購入を記録"), fontWeight = FontWeight.SemiBold) }
            // 只提醒不擋：可能是還沒補上更早的買進
            if (isSell && held != null && shares > held.shares + 0.0001) {
                Text(strings.tr("賣出股數比目前持有的多，可能還有買進尚未記錄", "More shares than you hold. An earlier purchase may be missing.", "保有数より多い売却です。未記録の買付があるかもしれません"), style = MaterialTheme.typography.labelSmall, color = colors.error, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            if (q.isNotBlank() && shares > 0 && price <= 0) {
                Text(strings.tr("請填成交價，才能算出成本", "Please enter the price", "約定単価を入力してください"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (showImportHelp || importMsg != null) {
        com.enwei.ledgerly.ui.components.GlassAlertDialog(
            onDismissRequest = { showImportHelp = false; importMsg = null },
            title = { Text(strings.tr("匯入券商成交明細", "Import broker statement", "証券会社の明細を取込")) },
            text = {
                Text(
                    importMsg ?: strings.tr(
                        "每家券商的位置不太一樣，通常在：\n• 券商 App 或網頁下單系統 →「帳務查詢」→「成交明細／對帳單」→ 匯出 CSV 或 Excel\n• Excel 檔請另存成 CSV 再匯入\n\n只要有日期、代號、買賣、股數、價格這幾欄就能讀，手續費、交易稅有的話也會一起帶入；同一筆重複匯入會自動略過。",
                        "Export trade history as CSV from your broker (account / trade history). Needs date, symbol, side, quantity and price columns.",
                        "証券会社の取引履歴を CSV で書き出してください。日付・銘柄・売買・数量・価格の列が必要です。",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                if (importMsg == null) androidx.compose.material3.TextButton(onClick = {
                    showImportHelp = false
                    csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel", "*/*"))
                }) { Text(strings.tr("選擇檔案", "Choose file", "ファイルを選択")) }
                else androidx.compose.material3.TextButton(onClick = { importMsg = null; showImportHelp = false }) { Text(strings.tr("好", "OK", "OK")) }
            },
            dismissButton = if (importMsg == null) ({ androidx.compose.material3.TextButton(onClick = { showImportHelp = false }) { Text(strings.tr("取消", "Cancel", "キャンセル")) } }) else null,
        )
    }
    if (showDatePicker) {
        com.enwei.ledgerly.ui.components.ThemedDatePickerDialog(
            initialDate = tradeDate,
            title = strings.tr("交易日期", "Trade date", "取引日"),
            isZh = !com.enwei.ledgerly.ui.I18n.isEnglish(state.settings.language),
            onDismiss = { showDatePicker = false },
            onConfirm = { tradeDate = it; showDatePicker = false },
        )
    }
}
