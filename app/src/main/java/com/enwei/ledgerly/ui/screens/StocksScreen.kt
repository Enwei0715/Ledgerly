package com.enwei.ledgerly.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onAddHolding: (tickerOrName: String, shares: Int, avgPrice: Double) -> Unit,
    onToggleWatchlist: (ticker: String) -> Unit,
    onSyncNews: () -> Unit,
    onAutoRefreshQuotes: () -> Unit = onSyncNews,
    onSaveFeeSettings: (feeDiscount: Double, minFee: Double, oddLotMinFee: Double) -> Unit = { _, _, _ -> },
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val ctx = LocalContext.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    LaunchedEffect(Unit) {
        val stale = System.currentTimeMillis() - state.newsData.lastSyncMs > 60_000L
        if (stale && !state.isSyncing) {
            onAutoRefreshQuotes()
        }
        while (true) {
            delay(60_000L)
            if (!state.isSyncing) {
                onAutoRefreshQuotes()
            }
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddSheet by remember { mutableStateOf(false) }
    var showFeeSheet by remember { mutableStateOf(false) }
    var newsFilter by remember { mutableIntStateOf(0) }
    var inspectedNews by remember { mutableStateOf<NewsItem?>(null) }
    var remoteSearchResults by remember { mutableStateOf<List<com.enwei.ledgerly.net.TwData.StockInfo>>(emptyList()) }
    var isSearchingRemote by remember { mutableStateOf(false) }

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
                    .background(colors.background)
                    .then(backdropMod)
                    .ambientGlassCanvas(ext.isDark),
            )

            val hPad = adaptiveHorizontalPadding(maxWidth)
            val density = LocalDensity.current
            val haptics = LocalLedgerlyHaptics.current
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            var heroCollapseRaw by remember { mutableFloatStateOf(0f) }
            var isNestedDragging by remember { mutableStateOf(false) }
            var expandedHeroHeightPx by remember { mutableIntStateOf(0) }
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
                // Screen 1 Proportion Header (exact match with Home header height & pill rhythm)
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
                val gain = state.portfolioGain
                val gainColor = if (gain >= 0.0) ext.stockGain else ext.stockLoss
                val pctStr = String.format("%+.2f%%", state.portfolioGainPct)
                val gainStr = strings.money(gain, signed = true, masked = masked)
                val fallbackHeroPx = with(density) { 184.dp.toPx() }
                val effectiveHeroPx = if (expandedHeroHeightPx > 0) expandedHeroHeightPx.toFloat() else fallbackHeroPx
                val collapsedPillPx = with(density) { 46.dp.toPx() }
                val containerHeightDp = with(density) {
                    (effectiveHeroPx + (collapsedPillPx - effectiveHeroPx) * collapseProgress)
                        .coerceAtLeast(collapsedPillPx)
                        .toDp()
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad)
                        .padding(top = 2.dp)
                        .height(containerHeightDp)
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
                                .wrapContentHeight(unbounded = true, align = Alignment.Top)
                                .onSizeChanged { sz ->
                                    if (collapseProgress < 0.04f && sz.height > 0) {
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
                        // Top Row: Portfolio Value label + eye icon | Sync + AI Check pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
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
                                            contentDescription = "Sync",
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
                        }

                        // Full-width Hero Value (supports 8-digit 10M+ values cleanly) + % return badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimatedMoneyText(
                                amount = state.portfolioMarketValue,
                                masked = masked,
                                style = MaterialTheme.typography.displaySmall.tabular.copy(
                                    fontSize = 26.sp,
                                    lineHeight = 30.sp,
                                ),
                                color = colors.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = gainColor.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                                border = BorderStroke(0.65.dp, gainColor.copy(alpha = if (ext.isDark) 0.36f else 0.30f)),
                            ) {
                                Text(
                                    text = pctStr,
                                    style = MaterialTheme.typography.labelSmall.tabular,
                                    fontWeight = FontWeight.SemiBold,
                                    color = gainColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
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
                                border = BorderStroke(0.55.dp, Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.62f)),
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
                                border = BorderStroke(0.55.dp, Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.62f)),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = if (isZh) "未實現損益" else "Unrealized",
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
                            val otherPct = ((otherVal / totalHoldVal) * 100.0).roundToInt().coerceAtLeast(0)
                            val pillPalette = listOf(
                                accentPrimary to (if (ext.isDark) ext.brandForest else Color.White),
                                colors.secondary to (if (ext.isDark) colors.onSecondary else Color.White),
                                colors.surfaceContainerHigh to colors.onSurface,
                            )
                            val segments = buildList {
                                primaryStocks.forEachIndexed { idx, stock ->
                                    val pct = ((stock.marketValue.coerceAtLeast(0.0) / totalHoldVal) * 100.0).roundToInt()
                                    if (pct > 0) {
                                        val pair = pillPalette[idx]
                                        add(Triple("${stock.ticker} $pct%", pct.toFloat().coerceAtLeast(26f), pair))
                                    }
                                }
                                if (state.holdings.size > 2 && otherPct > 0) {
                                    val label = if (isZh) "其他 $otherPct%" else "Other $otherPct%"
                                    add(Triple(label, otherPct.toFloat().coerceAtLeast(32f), pillPalette[2]))
                                }
                            }
                            if (segments.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    segments.forEach { (label, weightVal, colorPair) ->
                                        val (bg, fg) = colorPair
                                        val parts = label.split(" ", limit = 2)
                                        val segName = parts.getOrElse(0) { label }
                                        val segPct = parts.getOrNull(1).orEmpty()
                                        Box(
                                            modifier = Modifier
                                                .weight(weightVal.coerceAtLeast(32f))
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(bg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = segName,
                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = fg,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                                if (segPct.isNotEmpty()) {
                                                    Text(
                                                        text = segPct,
                                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 9.5.sp),
                                                        fontWeight = FontWeight.Medium,
                                                        color = fg.copy(alpha = 0.80f),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                    )
                                                }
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
                                        .border(
                                            width = 1.dp,
                                            color = ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.24f else 0.30f),
                                            shape = CircleShape,
                                        ),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.dp,
                                        color = ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.24f else 0.30f),
                                        shape = CircleShape,
                                    ),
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
                                    Text(
                                        text = pctStr,
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = gainColor,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Compact 42dp Frosted Search Bar
                LiquidGlassSurface(
                    shape = CircleShape,
                    tint = glassCardTint,
                    blurRadius = 16.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad)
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
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = if (isZh) "搜尋台美日韓股代號" else "Search TW/US/JP/KR stocks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                cursorBrush = SolidColor(accentPrimary),
                                modifier = Modifier.fillMaxWidth(),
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
                                    contentDescription = "Clear",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                if (searchQuery.isNotBlank() && selectedTab != 2 && (mergedSearchResults.isNotEmpty() || isSearchingRemote)) {
                    Spacer(Modifier.height(8.dp))
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tint = if (ext.isDark) Color(0xFF0E1611).copy(alpha = 0.56f) else Color(0xFFF3F6F3).copy(alpha = 0.68f),
                        blurRadius = 26.dp,
                        borderOverride = BorderStroke(
                            0.75.dp,
                            Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.74f),
                        ),
                        shadowElevation = 6.dp,
                        showGlossyHighlight = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad),
                    ) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(6.dp),
                        ) {
                            if (isSearchingRemote && mergedSearchResults.isEmpty()) {
                                AppIconFlowLoader(
                                    caption = if (isZh) "搜尋台 / 美 / 日 / 韓股市場中…" else "Searching TW / US / JP / KR…",
                                    compact = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                            mergedSearchResults.forEach { (meta, existing) ->
                                val (code, name, mkt) = meta
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptics.tap()
                                            searchQuery = ""
                                            onOpenStockDetail(code)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                        Text(
                                            text = "$code $name",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (existing != null && existing.price > 0.0) {
                                            Text(
                                                text = strings.price(existing.price),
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
                                                contentDescription = "Watchlist",
                                                tint = if (existing?.isWatchlist == true) accentPrimary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Sliding Spring Capsule Tabs (持股 / 自選 / 新聞)
                val tabs = remember(state.holdings.size, state.watchlistStocks.size, state.newsData.items.size, strings.tabHoldings, strings.tabWatchlist, strings.tabNews) {
                    listOf(
                        strings.tabHoldings to state.holdings.size,
                        strings.tabWatchlist to state.watchlistStocks.size,
                        strings.tabNews to state.newsData.items.size,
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
                                            onClick = { selectedTab = index },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Feather List Stage below Tabs
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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
                        contentPadding = PaddingValues(start = hPad, end = hPad, top = 10.dp, bottom = bottomClearance),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (selectedTab) {
                            0 -> {
                                if (!state.isLoaded || (state.isSyncing && state.holdings.isEmpty())) {
                                    item {
                                        FrostedFlowLoadingCard(
                                            caption = if (isZh) "同步持股報價與走勢中…" else "Syncing holdings & market prices…",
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
                                                    Text(
                                                        text = strings.money(totalDiv, masked = masked),
                                                        style = MaterialTheme.typography.titleLarge.tabular,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.onSurface,
                                                    )
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                ) {
                                                    Text(
                                                        text = if (isZh) "持續累計股利" else "Dividend Stream",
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
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                state.newsData.report?.let { report ->
                                    item {
                                        LiquidGlassSurface(
                                            shape = RoundedCornerShape(22.dp),
                                            tint = glassCardTint,
                                            blurRadius = 18.dp,
                                            borderHighlightAlpha = glassBorderAlpha,
                                            shadowElevation = 4.dp,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = accentPrimary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(
                                                            text = if (isZh) "每日 AI 盤後焦點" else "Daily AI Market Focus",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.onSurface,
                                                        )
                                                    }
                                                    if (report.outlook.isNotBlank()) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                        ) {
                                                            Text(
                                                                text = report.outlook,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = accentPrimary,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                                if (report.summary.isNotBlank()) {
                                                    Text(
                                                        text = report.summary,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                SlimActionPill(
                                                    onClick = onOpenAiReport,
                                                    containerColor = accentPrimary,
                                                    horizontalPadding = 12.dp,
                                                    verticalPadding = 6.dp,
                                                ) {
                                                    Text(
                                                        text = if (isZh) "開啟完整 AI 報告與問答" else "Open Full AI Report & Q&A",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentOnPrimary,
                                                    )
                                                }
                                            }
                                        }
                                    }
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
                                        else -> true
                                    }
                                }
                                item {
                                    val filterLabels = if (isZh) {
                                        listOf("全部", "持股相關", "自選相關", "台股", "美股", "日韓")
                                    } else {
                                        listOf("All", "Holdings", "Watchlist", "TW", "US", "JP/KR")
                                    }
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalEdgeFeather(rightFade = 20.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        items(filterLabels.size) { idx ->
                                            val cnt = if (idx == 0) state.newsData.items.size else state.newsData.items.count { matchPredicate(it, idx) }
                                            GlassFilterPill(
                                                label = "${filterLabels[idx]} ($cnt)",
                                                selected = newsFilter == idx,
                                                onClick = { newsFilter = idx },
                                            )
                                        }
                                    }
                                }

                                val newsQ = searchQuery.trim()
                                val filteredNews = state.newsData.items.filter { item ->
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
                                            caption = if (isZh) "彙整台／美／日／韓市場新聞中…" else "Syncing market & holding news…",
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
                                    items(filteredNews.take(40), key = { it.id }) { item ->
                                        val publishedStr = remember(item.epochSec) {
                                            if (item.epochSec > 0L) {
                                                java.time.Instant.ofEpochSecond(item.epochSec)
                                                    .atZone(java.time.ZoneId.systemDefault())
                                                    .toLocalDate()
                                                    .toString()
                                            } else ""
                                        }
                                        val bodyPreview = item.note.ifBlank { item.content }
                                        val srcLabel = item.source.ifBlank { if (item.local) "TW" else "Global" }
                                        val metaLine = buildString {
                                            append(srcLabel)
                                            if (item.theme.isNotBlank()) append("  ${item.theme}")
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
                                                Text(
                                                    text = metaLine,
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    color = accentPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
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

    inspectedNews?.let { article ->
        GlassModalSheet(
            onDismissRequest = { inspectedNews = null },
        ) {
            val publishedDate = remember(article.epochSec) {
                if (article.epochSec > 0L) {
                    java.time.Instant.ofEpochSecond(article.epochSec)
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDate()
                        .toString()
                } else ""
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondaryContainer,
                        ) {
                            Text(
                                text = article.source.ifBlank { if (article.local) "TW" else "Global" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (article.theme.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = article.theme,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    if (publishedDate.isNotBlank()) {
                        Text(
                            text = publishedDate,
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )

                if (article.note.isNotBlank()) {
                    FrostedGlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (isZh) "AI 重點摘要" else "AI Takeaway",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (ext.isDark) ext.brandLime else colors.secondary,
                            )
                            Text(
                                text = article.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                            )
                        }
                    }
                }

                val fullBody = article.content.ifBlank { article.note }
                if (fullBody.isNotBlank()) {
                    Text(
                        text = fullBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }

                if (article.symbols.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        article.symbols.take(5).forEach { ticker ->
                            GlassFilterPill(
                                label = ticker,
                                selected = false,
                                onClick = {
                                    inspectedNews = null
                                    onOpenStockDetail(ticker)
                                },
                            )
                        }
                    }
                }

                if (article.url.isNotBlank()) {
                    Button(
                        onClick = {
                            haptics.confirm()
                            runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(article.url)))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (ext.isDark) ext.brandLime else ext.brandForest,
                            contentColor = if (ext.isDark) ext.brandForest else Color.White,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (isZh) "開啟原文報導" else "Open Full Article")
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showAddSheet) {
        var tickerInput by remember { mutableStateOf("") }
        var sharesInput by remember { mutableStateOf("1000") }
        var costInput by remember { mutableStateOf("") }

        GlassModalSheet(
            onDismissRequest = { showAddSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isZh) "新增持股紀錄" else "Add Holding",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                OutlinedTextField(
                    value = tickerInput,
                    onValueChange = { tickerInput = it },
                    label = { Text(if (isZh) "股票代號或名稱 (如 2330 / AAPL)" else "Ticker or Name (e.g. 2330 / AAPL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sharesInput,
                        onValueChange = { sharesInput = it },
                        label = { Text(if (isZh) "股數" else "Shares") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = costInput,
                        onValueChange = { costInput = it },
                        label = { Text(if (isZh) "均價 (留空用現價)" else "Avg Price (blank = quote)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                }
                Button(
                    onClick = {
                        val ticker = tickerInput.trim()
                        val shares = sharesInput.toIntOrNull() ?: 0
                        val avg = costInput.toDoubleOrNull() ?: 0.0
                        if (ticker.isNotBlank() && shares > 0) {
                            haptics.confirm()
                            onAddHolding(ticker, shares, avg)
                            showAddSheet = false
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ext.isDark) ext.brandLime else ext.brandForest,
                        contentColor = if (ext.isDark) ext.brandForest else ext.heroCardOnBg,
                    ),
                ) {
                    Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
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
            if (isZh) "原價" else "100%"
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
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (isZh) "券商手續費設定" else "Broker Fee Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            text = if (isZh) "自動套用至持股成本與預估賣出試算" else "Applied to portfolio cost basis & estimates",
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
                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isZh) "手續費折數 (基準 0.1425%)" else "Commission Discount",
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
                                        .size(28.dp)
                                        .pressableScale(
                                            pressedScale = 0.90f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.KEY_TICK,
                                            onClick = { discountRatio = (discountRatio - 0.05f).coerceIn(0.10f, 1.0f) },
                                        ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("－", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillTint,
                                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.7f)),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .pressableScale(
                                            pressedScale = 0.90f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.KEY_TICK,
                                            onClick = { discountRatio = (discountRatio + 0.05f).coerceIn(0.10f, 1.0f) },
                                        ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("＋", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                0.28f to (if (isZh) "2.8折" else "28%"),
                                0.30f to (if (isZh) "3折" else "30%"),
                                0.60f to (if (isZh) "6折" else "60%"),
                                1.00f to (if (isZh) "原價" else "100%"),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                Triple(if (isZh) "整股低消" else "Lot Min", minFeeInt, { next: Int -> minFeeInt = next.coerceIn(1, 50) }),
                                Triple(if (isZh) "零股低消" else "Odd Min", oddMinFeeInt, { next: Int -> oddMinFeeInt = next.coerceIn(1, 20) }),
                            ).forEach { (title, curVal, onUpdateVal) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f),
                                    border = BorderStroke(0.55.dp, Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.62f)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                    .size(24.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.90f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.KEY_TICK,
                                                    ) {
                                                        onUpdateVal(curVal - if (curVal > 5) 5 else 1)
                                                    },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("−", style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = glassPillTint,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.90f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.KEY_TICK,
                                                    ) {
                                                        onUpdateVal(curVal + if (curVal >= 5) 5 else 1)
                                                    },
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("+", style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tax mode toggle + Breakeven Summary
                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassFilterPill(
                                label = if (isZh) "一般個股 0.3%" else "Stock 0.3%",
                                selected = !isEtf,
                                onClick = { isEtf = false },
                            )
                            GlassFilterPill(
                                label = "ETF 0.1%",
                                selected = isEtf,
                                onClick = { isEtf = true },
                            )
                        }
                        FeeRow(if (isZh) "單邊實質費率" else "Effective Rate", String.format("%.4f%%", effectiveFeePct))
                        FeeRow(if (isZh) "賣出證交稅率" else "Sell Tax Rate", String.format("%.1f%%", taxPct))
                        HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                        FeeRow(
                            label = if (isZh) "損益兩平漲幅" else "Breakeven Move",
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
                    Text(if (isZh) "套用券商設定" else "Apply Broker Fees", fontWeight = FontWeight.SemiBold)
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
    val pctChangeColor = if (stock.changePct >= 0.0) ext.stockGain else ext.stockLoss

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
                            text = if (stock.market == Market.TW) "TWSE" else "US",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stock.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .padding(horizontal = 6.dp),
                ) {
                    MiniSparkline(
                        points = stock.sparkline,
                        lineColor = pctChangeColor,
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
                    Text(
                        text = String.format("%+.1f%%", stock.unrealizedPct),
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = gainColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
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
                    Text(
                        text = "${stock.shares.toInt()} ${if (isZh) "股" else "sh"}",
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = colors.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isZh) "均價" else "Avg",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                        )
                        Text(
                            text = strings.money(stock.avgCost),
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurface,
                            maxLines = 1,
                        )
                    }
                }
                SpoilerMoneyText(
                    amount = stock.unrealized,
                    signed = true,
                    masked = masked,
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = gainColor,
                )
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stock.ticker}  ${stock.name}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${stock.exchange}  ${stock.sector}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }

            MiniSparkline(
                points = stock.sparkline,
                lineColor = pctColor,
                modifier = Modifier
                    .width(52.dp)
                    .height(26.dp)
                    .padding(horizontal = 6.dp),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (stock.price > 0.0) strings.price(stock.price) else "—",
                        style = MaterialTheme.typography.titleSmall.tabular,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = String.format("%+.2f%%", stock.changePct),
                        style = MaterialTheme.typography.labelSmall.tabular,
                        color = pctColor,
                    )
                }
                SlimIconCircle(
                    icon = if (stock.isWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Watchlist",
                    onClick = onToggleWatch,
                    visualSize = 34.dp,
                    iconSize = 17.dp,
                )
            }
        }
    }
}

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
