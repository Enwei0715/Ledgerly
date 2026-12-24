package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.FitText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.marketOf
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiStock
import com.enwei.ledgerly.ui.components.AppIconFlowLoader
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.GlassSegmentedControl
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.SpoilerText
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockDetailScreen(
    state: LedgerlyUiState,
    initialTicker: String?,
    onToggleWatchlist: (String) -> Unit,
    onSavePriceAlert: (ticker: String, above: Double, below: Double, enabled: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    var selectedTicker by remember(initialTicker, state.stocks) {
        mutableStateOf(
            initialTicker?.takeIf { it.isNotBlank() }
                ?: state.stocks.firstOrNull()?.ticker,
        )
    }
    var pickerOpen by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var inspectedNews by remember { mutableStateOf<com.enwei.ledgerly.data.NewsItem?>(null) }
    var showAlertModal by remember { mutableStateOf(false) }
    var showIndicatorModal by remember { mutableStateOf(false) }

    var timeframeIdx by remember(selectedTicker) { mutableIntStateOf(1) } // 0:分K 1:日K 2:週K 3:月K
    var showMa1 by remember { mutableStateOf(true) }
    var showMa2 by remember { mutableStateOf(true) }
    var showMa3 by remember { mutableStateOf(false) }
    var showVolume by remember { mutableStateOf(true) }
    var showRsi by remember { mutableStateOf(true) }
    var showMacd by remember { mutableStateOf(false) }
    var activeKlineMenu by remember { mutableIntStateOf(0) } // 0:none 1:interval 2:ma 3:indicator
    var overlayTopWinY by remember { mutableFloatStateOf(0f) }
    var klineChipsBottomWinY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    BackHandler(enabled = activeKlineMenu != 0) {
        activeKlineMenu = 0
    }

    var ma1Period by remember { mutableIntStateOf(5) }
    var ma2Period by remember { mutableIntStateOf(10) }
    var ma3Period by remember { mutableIntStateOf(20) }
    var rsiPeriod by remember { mutableIntStateOf(14) }
    var macdFast by remember { mutableIntStateOf(12) }
    var macdSlow by remember { mutableIntStateOf(26) }
    var macdSignal by remember { mutableIntStateOf(9) }

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    var fetchedQuote by remember(selectedTicker) { mutableStateOf<com.enwei.ledgerly.data.QuoteEntity?>(null) }
    val matchedStock = remember(selectedTicker, state.stocks) {
        state.stocks.firstOrNull { it.ticker.equals(selectedTicker, ignoreCase = true) }
    }
    LaunchedEffect(selectedTicker) {
        val sym = selectedTicker?.trim()?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        fetchedQuote = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                com.enwei.ledgerly.net.QuoteService.fetch(listOf(marketOf(sym) to sym)).firstOrNull()
            }.getOrNull()
        }
    }

    val stock: UiStock? = remember(selectedTicker, matchedStock, fetchedQuote, state.stocks) {
        val base = matchedStock ?: selectedTicker?.takeIf { it.isNotBlank() }?.let { sym ->
            val q = fetchedQuote
            val mkt = marketOf(sym)
            val prev = q?.previousClose ?: 0.0
            val p = q?.price ?: 0.0
            val pct = if (prev > 0.0 && p > 0.0) ((p / prev - 1.0) * 100.0) else 0.0
            val symUpper = sym.uppercase()
            val exchTag = when {
                symUpper.endsWith(".T") -> "TYO"
                symUpper.endsWith(".KS") || symUpper.endsWith(".KQ") -> "KRX"
                mkt == Market.TW -> "TWSE"
                else -> "US"
            }
            UiStock(
                ticker = symUpper,
                name = q?.name?.ifBlank { symUpper } ?: symUpper,
                market = mkt,
                sector = when {
                    symUpper.endsWith(".T") -> "JP"
                    symUpper.endsWith(".KS") || symUpper.endsWith(".KQ") -> "KR"
                    mkt == Market.TW -> "TW"
                    else -> "US"
                },
                exchange = exchTag,
                price = p,
                previousClose = prev,
                changePct = pct,
                shares = 0.0,
                avgCost = 0.0,
                marketValue = 0.0,
                costBasis = 0.0,
                unrealized = 0.0,
                unrealizedPct = 0.0,
                dividends = 0.0,
                isWatchlist = false,
                alertEnabled = false,
                alertAbove = 0.0,
                alertBelow = 0.0,
                sparkline = listOfNotNull(prev.takeIf { it > 0 }?.toFloat(), p.takeIf { it > 0 }?.toFloat()),
                news = emptyList(),
            )
        } ?: state.stocks.firstOrNull()
        val liveQ = fetchedQuote
        if (base != null && liveQ != null && liveQ.price > 0.0) {
            fun whole(v: Double) = if (base.toBase != 1.0 && abs(v) >= 1000.0) Math.round(v).toDouble() else v
            val prev = liveQ.previousClose ?: base.previousClose
            val pct = if (prev > 0.0) ((liveQ.price / prev - 1.0) * 100.0) else base.changePct
            base.copy(
                price = liveQ.price,
                previousClose = prev,
                changePct = pct,
                marketValue = if (base.shares > 0.0) whole(liveQ.price * base.shares * base.toBase) else base.marketValue,
                // 沿用已扣掉預估賣出費用的損益，只補上報價的變動，和列表的數字一致
                unrealized = whole(base.unrealized + (liveQ.price - base.price) * base.shares * base.toBase),
            )
        } else base
    }

    val pickerChevronRotation by animateFloatAsState(
        targetValue = if (pickerOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "stock_picker_chevron",
    )

    SheetScaffold(
        title = stock?.let { "${it.ticker} ${it.name}" } ?: strings.navStocks,
        backdropTitle = strings.portfolioValue,
        backdropMetricLabel = strings.costBasis,
        backdropMetricValue = strings.money(state.portfolioMarketValue, masked = masked),
        backdropBadge = stock?.ticker ?: strings.navStocks,
        backLabel = strings.backToStocks,
        isLeftHandMode = state.settings.leftHanded,
        onClose = onClose,
        overlayActive = pickerOpen || activeKlineMenu != 0,
        showBackButton = true,
        isPushScreen = true,
        onTitleClick = if (stock != null && state.stocks.isNotEmpty()) {
            {
                activeKlineMenu = 0
                pickerOpen = !pickerOpen
            }
        } else null,
        titleExpanded = pickerOpen,
        overlayContent = {
            val drawerEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { overlayTopWinY = it.positionInWindow().y },
            ) {
                if (pickerOpen || activeKlineMenu != 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    pickerOpen = false
                                    activeKlineMenu = 0
                                },
                            ),
                    )
                }

                val timeframes = listOf(
                    strings.tr("分K", "15m", "15分"),
                    strings.tr("日K", "Day", "日足"),
                    strings.tr("週K", "Week", "週足"),
                    strings.tr("月K", "Month", "月足"),
                )
                val menuOffsetY = (klineChipsBottomWinY - overlayTopWinY + with(density) { 6.dp.toPx() })
                    .roundToInt()
                    .coerceAtLeast(0)
                AnimatedVisibility(
                    visible = activeKlineMenu != 0 && !pickerOpen,
                    enter = fadeIn(tween(160)) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = tween(180, easing = drawerEasing),
                        transformOrigin = TransformOrigin(1f, 0f),
                    ),
                    exit = fadeOut(tween(120)) + scaleOut(
                        targetScale = 0.96f,
                        animationSpec = tween(130),
                        transformOrigin = TransformOrigin(1f, 0f),
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                        .graphicsLayer { translationY = menuOffsetY.toFloat() },
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tint = if (ext.isDark) Color(0xFF141814).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.72f),
                        blurRadius = 26.dp,
                        borderHighlightAlpha = if (ext.isDark) 0.24f else 0.78f,
                        shadowElevation = if (ext.isDark) 8.dp else 12.dp,
                        showGlossyHighlight = false,
                        modifier = Modifier.width(196.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            when (activeKlineMenu) {
                                1 -> {
                                    timeframes.forEachIndexed { idx, label ->
                                        val selected = timeframeIdx == idx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.toggle()
                                                    timeframeIdx = idx
                                                    activeKlineMenu = 0
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (selected) accentPrimary else colors.onSurface,
                                            )
                                            if (selected) {
                                                Icon(Icons.Rounded.Check, null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                2 -> {
                                    listOf(
                                        Triple("MA$ma1Period", showMa1) { showMa1 = !showMa1 },
                                        Triple("MA$ma2Period", showMa2) { showMa2 = !showMa2 },
                                        Triple("MA$ma3Period", showMa3) { showMa3 = !showMa3 },
                                    ).forEach { (label, checked, toggle) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.toggle()
                                                    toggle()
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                            if (checked) {
                                                Icon(Icons.Rounded.Check, null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        color = colors.outlineVariant.copy(alpha = 0.35f),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.tap()
                                                activeKlineMenu = 0
                                                showIndicatorModal = true
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Tune, null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = strings.tr("自訂均線週期", "Customize MA", "移動平均の期間"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                        )
                                    }
                                }
                                3 -> {
                                    listOf(
                                        Triple(strings.tr("成交量 VOL", "Volume", "出来高 VOL"), showVolume) { showVolume = !showVolume },
                                        Triple("RSI($rsiPeriod)", showRsi) { showRsi = !showRsi },
                                        Triple("MACD($macdFast/$macdSlow/$macdSignal)", showMacd) { showMacd = !showMacd },
                                    ).forEach { (label, checked, toggle) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.toggle()
                                                    toggle()
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                            if (checked) {
                                                Icon(Icons.Rounded.Check, null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        color = colors.outlineVariant.copy(alpha = 0.35f),
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.tap()
                                                activeKlineMenu = 0
                                                showIndicatorModal = true
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Tune, null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = strings.tr("自訂指標參數", "Indicator Params", "指標の設定"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = pickerOpen && state.stocks.isNotEmpty(),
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
                    tint = if (ext.isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.78f),
                    blurRadius = 22.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.stocks.take(25), key = { "stock_pick_${it.ticker}" }) { s ->
                            val active = s.ticker.equals(stock?.ticker, ignoreCase = true)
                            val pctClr = if (s.changePct >= 0.0) ext.stockGain else ext.stockLoss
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
                                            selectedTicker = s.ticker
                                            pickerOpen = false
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        FitText(
                                            text = "${s.ticker}  ${s.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (active) {
                                                if (ext.isDark) ext.brandLime else Color.White
                                            } else {
                                                colors.onSurface
                                            },
                                        )
                                        if (s.price > 0.0) {
                                            Text(
                                                text = com.enwei.ledgerly.ui.nativePriceText(s.market, s.ticker, s.price),
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                color = if (active && !ext.isDark) Color.White.copy(alpha = 0.82f) else colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = String.format("%+.2f%%", s.changePct),
                                            style = MaterialTheme.typography.labelMedium.tabular,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active && !ext.isDark) Color.White else pctClr,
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
        }
        },
    ) {
        if (stock == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                LedgerlyEmptyState(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    title = strings.emptyStocksTitle,
                    description = strings.emptyStocksDesc,
                    shimmerHint = strings.emptyStocksShimmer,
                )
            }
        } else {
            val pctColor = if (stock.changePct >= 0.0) ext.stockGain else ext.stockLoss
            val gainColor = if (stock.unrealized >= 0.0) ext.stockGain else ext.stockLoss
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollbar(listState)
                    .verticalEdgeFeather(
                        topFade = if (listState.canScrollBackward) 14.dp else 0.dp,
                        bottomFade = 0.dp,
                        fadeTop = listState.canScrollBackward,
                        fadeBottom = false,
                    ),
                contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Quote Hero (Translucent Liquid Glass, limit-up/down solid boxes + signed price change)
                item {
                    val prevClose = if (stock.previousClose > 0.0) {
                        stock.previousClose
                    } else if (stock.price > 0.0 && (100.0 + stock.changePct) != 0.0) {
                        stock.price / (1.0 + stock.changePct / 100.0)
                    } else 0.0
                    val priceDiff = if (prevClose > 0.0 && stock.price > 0.0) stock.price - prevClose else 0.0
                    val isTwLimitUp = stock.market == Market.TW && stock.changePct >= 9.45
                    val isTwLimitDown = stock.market == Market.TW && stock.changePct <= -9.45
                    val limitUpBg = Color(0xFFD9383A)
                    val limitDownBg = Color(0xFF1E9E5A)
                    val changeBg = when {
                        isTwLimitUp -> limitUpBg
                        isTwLimitDown -> limitDownBg
                        else -> pctColor.copy(alpha = if (ext.isDark) 0.18f else 0.14f)
                    }
                    val changeFg = if (isTwLimitUp || isTwLimitDown) Color.White else pctColor
                    val diffStr = if (prevClose > 0.0) {
                        val absStr = if (abs(priceDiff) >= 100.0 || priceDiff % 1.0 == 0.0) {
                            String.format("%+,.0f", priceDiff)
                        } else {
                            String.format("%+,.2f", priceDiff)
                        }
                        "$absStr (${String.format("%+.2f%%", stock.changePct)})"
                    } else {
                        String.format("%+.2f%%", stock.changePct)
                    }

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tint = glassCardTint,
                        blurRadius = 24.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val mktLabel = when {
                                        stock.ticker.endsWith(".T", true) -> "JP"
                                        stock.ticker.endsWith(".KS", true) || stock.ticker.endsWith(".KQ", true) -> "KR"
                                        stock.market == Market.TW -> "TWSE"
                                        else -> "US"
                                    }
                                    val metaSub = if (stock.sector.isNotBlank() && !stock.sector.equals(mktLabel, ignoreCase = true)) {
                                        "$mktLabel  ${stock.sector}"
                                    } else {
                                        mktLabel
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = glassPillTint,
                                        ) {
                                            Text(
                                                text = metaSub,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = changeBg,
                                        ) {
                                            Text(
                                                text = diffStr,
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                fontWeight = FontWeight.Bold,
                                                color = changeFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (isTwLimitUp || isTwLimitDown) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isTwLimitUp) limitUpBg else limitDownBg,
                                            ) {
                                                Text(
                                                    text = if (isTwLimitUp) {
                                                        strings.tr("漲停", "Limit Up", "ストップ高")
                                                    } else {
                                                        strings.tr("跌停", "Limit Down", "ストップ安")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (stock.price > 0.0) com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.price) else "—",
                                            style = MaterialTheme.typography.displaySmall.tabular.copy(
                                                fontSize = 26.sp,
                                                lineHeight = 30.sp,
                                            ),
                                            color = if (isTwLimitUp || isTwLimitDown) changeBg else colors.onSurface,
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SlimActionPill(
                                        onClick = { showAlertModal = true },
                                        containerColor = if (stock.alertEnabled) accentPrimary else glassPillTint,
                                        horizontalPadding = 10.dp,
                                        verticalPadding = 5.dp,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (stock.alertEnabled) accentOnPrimary else colors.onSurface,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = strings.tr("警示", "Alert", "アラート"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (stock.alertEnabled) accentOnPrimary else colors.onSurface,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.toggle()
                                            onToggleWatchlist(stock.ticker)
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (stock.isWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("加入或移除自選", "Watchlist", "ウォッチリスト"),
                                            tint = if (stock.isWatchlist) accentPrimary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }

                            if (stock.shares > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    listOf(
                                        Triple(
                                            strings.tr("持股數", "Shares", "保有株数"),
                                            strings.tr("${stock.shares.toInt()} 股", "${stock.shares.toInt()}", "${stock.shares.toInt()} 株"),
                                            colors.onSurface,
                                        ),
                                        Triple(
                                            strings.tr("持有市值", "Market Value", "評価額"),
                                            strings.money(stock.marketValue, masked = false),
                                            colors.onSurface,
                                        ),
                                        Triple(
                                            strings.tr("未實現損益", "Unrealized", "含み損益"),
                                            strings.money(stock.unrealized, signed = true, masked = false),
                                            gainColor,
                                        ),
                                    ).forEach { (tileTitle, tileVal, tileColor) ->
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f),
                                            border = BorderStroke(0.55.dp, Color.White.copy(alpha = if (ext.isDark) 0.10f else 0.62f)),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 7.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = tileTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                                SpoilerText(
                                                    text = tileVal,
                                                    masked = masked,
                                                    style = MaterialTheme.typography.labelMedium.tabular.copy(fontWeight = FontWeight.SemiBold),
                                                    color = tileColor,
                                                    contentAlignment = Alignment.Center,
                                                    moteColor = tileColor.copy(alpha = 0.85f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Pro Interactive K-Line Card (Zoom, 2-Finger Long-Press Price Diff, Volume Histogram, Custom RSI & MACD)
                item {
                    val basePts = remember(stock.sparkline, stock.price, stock.previousClose) {
                        when {
                            stock.sparkline.size >= 4 -> stock.sparkline
                            stock.price > 0.0 && stock.previousClose > 0.0 -> {
                                val mid = ((stock.price + stock.previousClose) / 2.0).toFloat()
                                listOf(stock.previousClose.toFloat(), mid, stock.price.toFloat(), stock.price.toFloat())
                            }
                            else -> emptyList()
                        }
                    }

                    var scrubIndex by remember(stock.ticker, timeframeIdx) { mutableIntStateOf(-1) }
                    var measurePair by remember(stock.ticker, timeframeIdx) { mutableStateOf<Pair<Int, Int>?>(null) }

                    var fetchedBars by remember(stock.ticker, timeframeIdx) { mutableStateOf<com.enwei.ledgerly.net.DailyBars?>(null) }
                    var barsLoading by remember(stock.ticker, timeframeIdx) { mutableStateOf(true) }
                    LaunchedEffect(stock.ticker, timeframeIdx) {
                        barsLoading = true
                        fetchedBars = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val isTw = stock.market == Market.TW
                            when (timeframeIdx) {
                                0 -> runCatching { com.enwei.ledgerly.net.InvestData.bars(stock.ticker, range = "5d", tw = isTw, interval = "15m") }.getOrNull()
                                    ?: runCatching { com.enwei.ledgerly.net.InvestData.bars(stock.ticker, range = "1mo", tw = isTw, interval = "60m") }.getOrNull()
                                1 -> runCatching { com.enwei.ledgerly.net.InvestData.bars(stock.ticker, range = "6mo", tw = isTw, interval = "1d") }.getOrNull()
                                2 -> runCatching { com.enwei.ledgerly.net.InvestData.bars(stock.ticker, range = "2y", tw = isTw, interval = "1wk") }.getOrNull()
                                else -> runCatching { com.enwei.ledgerly.net.InvestData.bars(stock.ticker, range = "5y", tw = isTw, interval = "1mo") }.getOrNull()
                            }
                        }
                        barsLoading = false
                    }

                    val timeframes = listOf(
                    strings.tr("分K", "15m", "15分"),
                    strings.tr("日K", "Day", "日足"),
                    strings.tr("週K", "Week", "週足"),
                    strings.tr("月K", "Month", "月足"),
                )

                    val candles = remember(fetchedBars, basePts, timeframeIdx, stock.price, stock.ticker) {
                        val real = fetchedBars
                        if (real != null && real.close.size >= 2) {
                            val count = real.close.size
                            List(count) { i ->
                                val o = real.open.getOrElse(i) { real.close[i] }.toFloat()
                                val h = real.high.getOrElse(i) { real.close[i] }.toFloat()
                                val l = real.low.getOrElse(i) { real.close[i] }.toFloat()
                                val c = real.close[i].toFloat()
                                val v = real.volume.getOrElse(i) { 0.0 }.toFloat()
                                if (i == count - 1 && timeframeIdx == 1 && stock.price > 0.0) {
                                    val live = stock.price.toFloat()
                                    floatArrayOf(o, max(h, live), min(l, live), live, v)
                                } else {
                                    floatArrayOf(o, h, l, c, v)
                                }
                            }
                        } else if (basePts.size < 2) {
                            emptyList()
                        } else {
                            val stepMult = when (timeframeIdx) {
                                0 -> 1
                                1 -> 1
                                2 -> 2
                                else -> 3
                            }
                            val series = if (timeframeIdx == 0) {
                                buildList {
                                    for (i in 0 until basePts.lastIndex) {
                                        val a = basePts[i]
                                        val b = basePts[i + 1]
                                        add(a)
                                        add((a + b) * 0.5f + (if (i % 2 == 0) 0.004f else -0.004f) * a)
                                    }
                                    add(basePts.last())
                                }
                            } else if (stepMult == 1) {
                                basePts
                            } else {
                                basePts.chunked(stepMult).map { it.last() }.let {
                                    if (it.size >= 2) it else basePts
                                }
                            }
                            val seed = abs(stock.ticker.hashCode()) % 97 + 12
                            List(series.size - 1) { idx ->
                                val o = series[idx]
                                val c = series[idx + 1]
                                val rng = max(abs(c - o) * 0.45f, o * 0.004f)
                                val h = max(o, c) + rng
                                val l = min(o, c) - rng
                                val spreadRatio = (abs(c - o) / max(1f, o)) * 180f + 0.45f
                                val wave = ((idx * 17 + seed) % 11) * 0.14f + 0.6f
                                val vol = (1400f * spreadRatio * wave).coerceIn(350f, 38000f)
                                floatArrayOf(o, h, l, c, vol)
                            }
                        }
                    }

                    val minVisible = min(8, candles.size.coerceAtLeast(1))
                    val defaultVisible = candles.size.coerceIn(minVisible, 36)
                    var viewCount by remember(candles.size, timeframeIdx) { mutableIntStateOf(defaultVisible) }
                    var viewStart by remember(candles.size, timeframeIdx) {
                        mutableIntStateOf((candles.size - defaultVisible).coerceAtLeast(0))
                    }
                    val safeCount = viewCount.coerceIn(minVisible, candles.size.coerceAtLeast(minVisible))
                    val maxStart = (candles.size - safeCount).coerceAtLeast(0)
                    val safeStart = viewStart.coerceIn(0, maxStart)
                    val visibleEnd = (safeStart + safeCount).coerceAtMost(candles.size)
                    val visibleCandles = remember(candles, safeStart, visibleEnd) {
                        if (candles.isEmpty()) emptyList() else candles.subList(safeStart, visibleEnd)
                    }

                    val ma1Series = remember(candles, ma1Period) { computeSmaSeries(candles, ma1Period) }
                    val ma2Series = remember(candles, ma2Period) { computeSmaSeries(candles, ma2Period) }
                    val ma3Series = remember(candles, ma3Period) { computeSmaSeries(candles, ma3Period) }
                    val rsiSeries = remember(candles, rsiPeriod) { computeRsiSeries(candles, rsiPeriod) }
                    val macdData = remember(candles, macdFast, macdSlow, macdSignal) {
                        computeMacdSeries(candles, macdFast, macdSlow, macdSignal)
                    }

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tint = glassCardTint,
                        blurRadius = 20.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = 0.dp,
                        showGlossyHighlight = false,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val activeGlobalIdx = scrubIndex.takeIf { it in candles.indices } ?: candles.lastIndex
                            val activeCandle = candles.getOrNull(activeGlobalIdx)
                            // 這根 K 棒的日期（只有真實歷史資料才有）
                            val activeDate = fetchedBars?.takeIf { it.close.size == candles.size }?.days?.getOrNull(activeGlobalIdx)?.let { d ->
                                val ld = java.time.LocalDate.ofEpochDay(d)
                                if (ld.year == java.time.LocalDate.now().year) "${ld.monthValue}/${ld.dayOfMonth}" else "${ld.year}/${ld.monthValue}/${ld.dayOfMonth}"
                            }
                            // 台股成交量以「張」（1000 股）表示，其他市場用「股」
                            val isTwStock = com.enwei.ledgerly.core.marketOf(stock.ticker) == com.enwei.ledgerly.core.Market.TW
                            fun volText(v: Float): String {
                                val n = if (isTwStock) v / 1000f else v
                                val unit = if (isTwStock) strings.tr("張", "lots", "枚") else strings.tr("股", "sh", "株")
                                val num = when {
                                    n >= 100_000_000f -> String.format("%.1f%s", n / 100_000_000f, strings.tr("億", "00M", "億"))
                                    n >= 10_000f -> String.format("%.1f%s", n / 10_000f, strings.tr("萬", "0K", "万"))
                                    else -> String.format("%,.0f", n)
                                }
                                return "$num $unit"
                            }

                            // Header Row: Title + Compact Frosted Dropdown Triggers (Interval / MA / Sub-Indicator)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        klineChipsBottomWinY = coords.positionInWindow().y + coords.size.height
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = strings.tr("K線", "K-Line", "ローソク足"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                    )
                                    if (barsLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(11.dp),
                                            strokeWidth = 1.6.dp,
                                            color = accentPrimary,
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // 1) Interval Selector Trigger
                                    Surface(
                                        shape = CircleShape,
                                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f),
                                        modifier = Modifier.pressableScale(
                                            pressedScale = 0.94f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.TOGGLE,
                                            onClick = { activeKlineMenu = if (activeKlineMenu == 1) 0 else 1 },
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = timeframes[timeframeIdx],
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentPrimary,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = accentPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }

                                    // 2) MA Selector Trigger
                                    Surface(
                                        shape = CircleShape,
                                        color = glassPillTint,
                                        modifier = Modifier.pressableScale(
                                            pressedScale = 0.94f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.TOGGLE,
                                            onClick = { activeKlineMenu = if (activeKlineMenu == 2) 0 else 2 },
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = "MA",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }

                                    // 3) Indicator Selector Trigger
                                    Surface(
                                        shape = CircleShape,
                                        color = glassPillTint,
                                        modifier = Modifier.pressableScale(
                                            pressedScale = 0.94f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.TOGGLE,
                                            onClick = { activeKlineMenu = if (activeKlineMenu == 3) 0 else 3 },
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = strings.tr("指標", "Ind", "指標"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Row 2: Compact OHLC + Inline MA numbers (zero bulky borders)
                            if (measurePair != null && candles.isNotEmpty()) {
                                val i1 = min(measurePair!!.first, measurePair!!.second).coerceIn(candles.indices)
                                val i2 = max(measurePair!!.first, measurePair!!.second).coerceIn(candles.indices)
                                val p1 = candles[i1][3]
                                val p2 = candles[i2][3]
                                val diff = p2 - p1
                                val diffPct = if (p1 != 0f) (diff / p1) * 100f else 0f
                                val diffClr = if (diff >= 0f) ext.candleUp else ext.candleDown
                                Surface(
                                    shape = CircleShape,
                                    color = diffClr.copy(alpha = if (ext.isDark) 0.20f else 0.14f),
                                ) {
                                    Text(
                                        text = String.format(
                                            strings.tr("區間價差 %+.1f (%+.2f%%)  %d 根", "Range %+.1f (%+.2f%%)  %d bars", "区間差 %+.1f (%+.2f%%)  %d 本"),
                                            diff,
                                            diffPct,
                                            (i2 - i1 + 1),
                                        ),
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = diffClr,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                    )
                                }
                            } else if (activeCandle != null) {
                                FitText(
                                    text = (activeDate?.let { "$it  " } ?: "") + String.format(
                                        strings.tr("開 %.1f  高 %.1f  低 %.1f  收 %.1f", "O %.1f  H %.1f  L %.1f  C %.1f", "始 %.1f  高 %.1f  安 %.1f  終 %.1f"),
                                        activeCandle[0],
                                        activeCandle[1],
                                        activeCandle[2],
                                        activeCandle[3],
                                    ) + "  " + strings.tr("量", "Vol", "出来高") + " " + volText(activeCandle[4]),
                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp),
                                    color = colors.onSurfaceVariant,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    Triple("MA$ma1Period", Color(0xFFFFB74D), showMa1 to ma1Series.getOrNull(activeGlobalIdx)),
                                    Triple("MA$ma2Period", Color(0xFF4FC3F7), showMa2 to ma2Series.getOrNull(activeGlobalIdx)),
                                    Triple("MA$ma3Period", Color(0xFFBA68C8), showMa3 to ma3Series.getOrNull(activeGlobalIdx)),
                                ).forEach { (maLabel, maColor, infoPair) ->
                                    if (infoPair.first) {
                                        val v = infoPair.second
                                        Text(
                                            text = if (v != null) "$maLabel ${String.format("%.1f", v)}" else maLabel,
                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp),
                                            color = maColor,
                                        )
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = strings.tr("雙指縮放 / 長按測價差", "Pinch zoom / 2-finger diff", "ピンチで拡大／長押しで区間差"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            }

                            if (visibleCandles.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (barsLoading) {
                                        AppIconFlowLoader(
                                            caption = strings.tr("載入歷史 K 線走勢中…", "Loading historical K-line…", "ローソク足を読み込み中…"),
                                            compact = true,
                                            modifier = Modifier.fillMaxWidth(0.8f),
                                        )
                                    } else {
                                        Text(
                                            text = strings.tr("尚無足夠歷史價位點，請先同步市場報價", "Sync quotes for price history", "価格データが足りません。先に株価を同期してください"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            } else {
                                val upColor = ext.candleUp
                                val downColor = ext.candleDown
                                val crosshairColor = colors.onSurfaceVariant.copy(alpha = 0.65f)
                                val bandColor = accentPrimary.copy(alpha = 0.14f)

                                val lo = visibleCandles.minOf { it[2] }
                                val hi = visibleCandles.maxOf { it[1] }
                                val midP = (hi + lo) / 2f

                                val latestCandles by rememberUpdatedState(candles)
                                val latestSafeStart by rememberUpdatedState(safeStart)
                                val latestSafeCount by rememberUpdatedState(safeCount)
                                val latestVisibleCount by rememberUpdatedState(visibleCandles.size)

                                // Dedicated chart + right-side price axis layout so candles & price labels never collide
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(164.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .pointerInput(candles.size, timeframeIdx) {
                                                val longPressTimeoutMs = 340L
                                                val pinchThresholdPx = 12.dp.toPx()
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    // twoFingerMode: 0=PENDING, 1=PINCH_ZOOM, 2=MEASURE_DIFF (strictly mutually exclusive)
                                                    var twoFingerMode = 0
                                                    var twoFingerStartMs = 0L
                                                    var initialSpan = 0f
                                                    var initialMidX = down.position.x
                                                    var initialCount = latestSafeCount
                                                    var initialStart = latestSafeStart
                                                    var wasDragged = false
                                                    val downX = down.position.x

                                                    while (true) {
                                                        val event = if (twoFingerMode == 0 && twoFingerStartMs > 0L) {
                                                            val rem = (longPressTimeoutMs - (android.os.SystemClock.uptimeMillis() - twoFingerStartMs)).coerceAtLeast(1L)
                                                            withTimeoutOrNull(rem) { awaitPointerEvent() }
                                                        } else {
                                                            awaitPointerEvent()
                                                        }

                                                        if (event == null) {
                                                            // 340ms elapsed while holding two fingers steady without pinching -> lock MEASURE_DIFF
                                                            val curLast = latestCandles.lastIndex
                                                            if (twoFingerMode == 0 && twoFingerStartMs > 0L && curLast >= 0) {
                                                                twoFingerMode = 2
                                                                scrubIndex = -1
                                                                haptics.confirm()
                                                                val anchorIdx = (latestSafeStart + ((initialMidX / size.width.toFloat()) * latestVisibleCount).toInt()).coerceIn(0, curLast)
                                                                measurePair = Pair(anchorIdx, anchorIdx)
                                                            }
                                                            continue
                                                        }

                                                        val pressed = event.changes.filter { it.pressed }
                                                        if (pressed.isEmpty()) {
                                                            if (twoFingerMode == 2) {
                                                                measurePair = null
                                                            } else if (twoFingerMode == 0 && !wasDragged && latestVisibleCount > 0) {
                                                                val localIdx = ((downX / size.width.toFloat()) * latestVisibleCount)
                                                                    .toInt()
                                                                    .coerceIn(0, (latestVisibleCount - 1).coerceAtLeast(0))
                                                                val gIdx = latestSafeStart + localIdx
                                                                scrubIndex = if (scrubIndex == gIdx) -1 else gIdx
                                                                haptics.selection()
                                                            } else if (twoFingerMode == 0) {
                                                                scrubIndex = -1
                                                            }
                                                            break
                                                        }

                                                        if (pressed.size >= 2) {
                                                            val p0 = pressed[0].position
                                                            val p1 = pressed[1].position
                                                            val span = hypot(p1.x - p0.x, p1.y - p0.y).coerceAtLeast(18f)
                                                            val midX = (p0.x + p1.x) / 2f
                                                            val curTotal = latestCandles.size
                                                            val curVisCount = latestVisibleCount.coerceAtLeast(1)

                                                            if (twoFingerStartMs == 0L) {
                                                                twoFingerStartMs = android.os.SystemClock.uptimeMillis()
                                                                initialSpan = span
                                                                initialMidX = midX
                                                                initialCount = latestSafeCount
                                                                initialStart = latestSafeStart
                                                            } else if (twoFingerMode == 0) {
                                                                val spanDelta = abs(span - initialSpan)
                                                                val relDelta = abs(span / initialSpan - 1f)
                                                                val elapsed = android.os.SystemClock.uptimeMillis() - twoFingerStartMs
                                                                if (spanDelta > pinchThresholdPx || relDelta > 0.08f) {
                                                                    twoFingerMode = 1 // PINCH_ZOOM: never enter MEASURE_DIFF
                                                                    measurePair = null
                                                                    scrubIndex = -1
                                                                    haptics.lightImpact()
                                                                } else if (elapsed >= longPressTimeoutMs && curTotal > 0) {
                                                                    twoFingerMode = 2 // MEASURE_DIFF: never zoom
                                                                    scrubIndex = -1
                                                                    haptics.confirm()
                                                                }
                                                            }

                                                            if (twoFingerMode == 1 && curTotal > 0) {
                                                                // Pinch-zoom & pan ONLY — never triggers measurePair
                                                                val ratio = initialSpan / span
                                                                val nextCnt = (initialCount * ratio).roundToInt()
                                                                    .coerceIn(minVisible, curTotal.coerceAtLeast(minVisible))
                                                                val anchorFrac = (initialMidX / size.width.toFloat()).coerceIn(0f, 1f)
                                                                val anchorIdx = initialStart + anchorFrac * initialCount
                                                                val panShift = ((initialMidX - midX) / size.width.toFloat()) * nextCnt
                                                                val nextStart = (anchorIdx - anchorFrac * nextCnt + panShift).roundToInt()
                                                                    .coerceIn(0, (curTotal - nextCnt).coerceAtLeast(0))
                                                                viewCount = nextCnt
                                                                viewStart = nextStart
                                                            } else if (twoFingerMode == 2 && curTotal > 0) {
                                                                // Price-diff measure ONLY — never zooms or pans chart
                                                                val iA = (latestSafeStart + ((p0.x / size.width.toFloat()) * curVisCount).toInt())
                                                                    .coerceIn(0, curTotal - 1)
                                                                val iB = (latestSafeStart + ((p1.x / size.width.toFloat()) * curVisCount).toInt())
                                                                    .coerceIn(0, curTotal - 1)
                                                                if (measurePair != Pair(iA, iB)) {
                                                                    measurePair = Pair(iA, iB)
                                                                    haptics.chartTick()
                                                                }
                                                            }
                                                            pressed.forEach { it.consume() }
                                                        } else if (twoFingerMode == 0 && twoFingerStartMs == 0L) {
                                                            val ch = pressed.first()
                                                            val dx = ch.positionChange().x
                                                            if (abs(ch.position.x - downX) > 10f || abs(dx) > 4f) {
                                                                wasDragged = true
                                                                if (latestVisibleCount > 0) {
                                                                    val localIdx = ((ch.position.x / size.width.toFloat()) * latestVisibleCount)
                                                                        .toInt()
                                                                        .coerceIn(0, latestVisibleCount - 1)
                                                                    val gIdx = latestSafeStart + localIdx
                                                                    if (gIdx != scrubIndex) {
                                                                        scrubIndex = gIdx
                                                                        haptics.chartTick()
                                                                    }
                                                                }
                                                                ch.consume()
                                                            }
                                                        } else {
                                                            pressed.forEach { it.consume() }
                                                        }
                                                    }
                                                }
                                            },
                                    ) {
                                    val span = max(0.01f, hi - lo)
                                    val candleCount = visibleCandles.size
                                    val slotW = size.width / candleCount.coerceAtLeast(1)
                                    val maxBodyW = (slotW - 0.8.dp.toPx()).coerceAtLeast(1.dp.toPx()).coerceAtMost(16.dp.toPx())
                                    val bodyW = (slotW * 0.58f).coerceIn(1.dp.toPx(), maxBodyW)
                                    val wickW = (slotW * 0.14f).coerceIn(0.8.dp.toPx(), 1.6.dp.toPx())

                                    fun mapY(v: Float): Float =
                                        size.height - ((v - lo) / span) * size.height * 0.84f - size.height * 0.08f

                                    // Horizontal subtle price reference gridlines
                                    val gridColor = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.28f else 0.36f)
                                    listOf(hi, midP, lo).forEach { refVal ->
                                        val gy = mapY(refVal)
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(0f, gy),
                                            end = Offset(size.width, gy),
                                            strokeWidth = 0.65.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                        )
                                    }

                                    // 2-Finger range shading behind candles
                                    measurePair?.let { (ga, gb) ->
                                        val la = (ga - safeStart).coerceIn(0, candleCount - 1)
                                        val lb = (gb - safeStart).coerceIn(0, candleCount - 1)
                                        val x1 = min(la, lb) * slotW + slotW / 2f
                                        val x2 = max(la, lb) * slotW + slotW / 2f
                                        drawRect(
                                            color = bandColor,
                                            topLeft = Offset(x1, 0f),
                                            size = Size((x2 - x1).coerceAtLeast(4f), size.height),
                                        )
                                    }

                                    for (i in 0 until candleCount) {
                                        val c = visibleCandles[i]
                                        val isUp = c[3] >= c[0]
                                        val cColor = if (isUp) upColor else downColor
                                        val yOpen = mapY(c[0])
                                        val yClose = mapY(c[3])
                                        val yHigh = mapY(c[1])
                                        val yLow = mapY(c[2])
                                        val cx = i * slotW + slotW / 2f
                                        val top = min(yOpen, yClose)
                                        val h = max(2.5.dp.toPx(), abs(yClose - yOpen))

                                        drawLine(
                                            color = cColor,
                                            start = Offset(cx, yHigh),
                                            end = Offset(cx, yLow),
                                            strokeWidth = wickW,
                                        )
                                        drawRect(
                                            color = cColor,
                                            topLeft = Offset(cx - bodyW / 2f, top),
                                            size = Size(bodyW, h),
                                        )
                                    }

                                    fun drawMaLine(series: List<Float>, color: Color) {
                                        if (candleCount < 2 || series.size < visibleEnd) return
                                        val path = Path()
                                        for (i in 0 until candleCount) {
                                            val v = series[safeStart + i]
                                            val x = i * slotW + slotW / 2f
                                            val y = mapY(v)
                                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                        }
                                        drawPath(
                                            path = path,
                                            color = color,
                                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                                        )
                                    }
                                    if (showMa1) drawMaLine(ma1Series, Color(0xFFFFB74D))
                                    if (showMa2) drawMaLine(ma2Series, Color(0xFF4FC3F7))
                                    if (showMa3) drawMaLine(ma3Series, Color(0xFFBA68C8))

                                    if (measurePair != null) {
                                        listOf(measurePair!!.first, measurePair!!.second).forEach { gi ->
                                            val li = gi - safeStart
                                            if (li in 0 until candleCount) {
                                                val cx = li * slotW + slotW / 2f
                                                val cy = mapY(visibleCandles[li][3])
                                                drawLine(
                                                    color = accentPrimary.copy(alpha = 0.8f),
                                                    start = Offset(cx, 0f),
                                                    end = Offset(cx, size.height),
                                                    strokeWidth = 1.2.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)),
                                                )
                                                drawCircle(accentPrimary, 4.dp.toPx(), Offset(cx, cy))
                                            }
                                        }
                                    } else {
                                        val localScrub = scrubIndex - safeStart
                                        if (localScrub in 0 until candleCount) {
                                            val cx = localScrub * slotW + slotW / 2f
                                            val cy = mapY(visibleCandles[localScrub][3])
                                            drawLine(
                                                color = crosshairColor,
                                                start = Offset(cx, 0f),
                                                end = Offset(cx, size.height),
                                                strokeWidth = 1.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                            )
                                            drawCircle(accentPrimary, 4.dp.toPx(), Offset(cx, cy))
                                        }
                                    }
                                }

                                // Non-overlapping right price axis labels aligned to High / Mid / Low
                                Column(
                                    modifier = Modifier
                                        .width(50.dp)
                                        .fillMaxHeight()
                                        .padding(start = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text(
                                        text = String.format("%.1f", hi),
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = String.format("%.1f", midP),
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                        color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = String.format("%.1f", lo),
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }

                                // Compact Volume Histogram Strip with Clear Top-Left Label
                                if (showVolume) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .padding(top = 14.dp),
                                        ) {
                                            val maxVol = visibleCandles.maxOf { it[4] }.coerceAtLeast(1f)
                                            val candleCount = visibleCandles.size
                                            val slotW = size.width / candleCount.coerceAtLeast(1)
                                            val maxBarW = (slotW - 0.6.dp.toPx()).coerceAtLeast(1.dp.toPx()).coerceAtMost(16.dp.toPx())
                                            val barW = (slotW * 0.62f).coerceIn(1.dp.toPx(), maxBarW)
                                            for (i in 0 until candleCount) {
                                                val c = visibleCandles[i]
                                                val isUp = c[3] >= c[0]
                                                val bH = ((c[4] / maxVol) * size.height * 0.90f).coerceAtLeast(2.dp.toPx())
                                                val cx = i * slotW + slotW / 2f
                                                drawRect(
                                                    color = (if (isUp) upColor else downColor).copy(alpha = 0.78f),
                                                    topLeft = Offset(cx - barW / 2f, size.height - bH),
                                                    size = Size(barW, bH),
                                                )
                                            }
                                        }
                                        val volValStr = activeCandle?.let { volText(it[4]) }.orEmpty()
                                        Text(
                                            text = strings.tr("成交量 VOL  $volValStr", "VOL  $volValStr", "出来高 VOL  $volValStr"),
                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.TopStart),
                                        )
                                    }
                                }

                                // Compact RSI Sub-Chart with Clear Top-Left Label
                                if (showRsi && rsiSeries.size >= visibleEnd) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .padding(top = 14.dp),
                                        ) {
                                            val rsiColor = Color(0xFFFFB74D)
                                            val refColor = colors.onSurfaceVariant.copy(alpha = 0.25f)
                                            val y70 = size.height * 0.30f
                                            val y30 = size.height * 0.70f
                                            drawLine(refColor, Offset(0f, y70), Offset(size.width, y70), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
                                            drawLine(refColor, Offset(0f, y30), Offset(size.width, y30), strokeWidth = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
                                            val count = visibleCandles.size
                                            val slotW = size.width / count.coerceAtLeast(1)
                                            val path = Path()
                                            for (i in 0 until count) {
                                                val v = rsiSeries[safeStart + i].coerceIn(0f, 100f)
                                                val x = i * slotW + slotW / 2f
                                                val y = size.height - (v / 100f) * size.height * 0.88f - size.height * 0.06f
                                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                            }
                                            drawPath(path, rsiColor, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                                        }
                                        val rsiNum = rsiSeries.getOrNull(activeGlobalIdx)?.roundToInt()
                                        Text(
                                            text = if (rsiNum != null) "RSI($rsiPeriod)  $rsiNum" else "RSI($rsiPeriod)",
                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFFB74D),
                                            modifier = Modifier.align(Alignment.TopStart),
                                        )
                                    }
                                }

                                // Compact MACD Sub-Chart with Clear Top-Left Label (DIF / DEA)
                                if (showMacd && macdData.third.size >= visibleEnd) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .padding(top = 14.dp),
                                        ) {
                                            val (difSeries, deaSeries, histSeries) = macdData
                                            val count = visibleCandles.size
                                            val slotW = size.width / count.coerceAtLeast(1)
                                            val maxBarW = (slotW - 0.6.dp.toPx()).coerceAtLeast(1.dp.toPx()).coerceAtMost(12.dp.toPx())
                                            val barW = (slotW * 0.50f).coerceIn(1.dp.toPx(), maxBarW)
                                            var maxAbs = 0.01f
                                            for (i in 0 until count) {
                                                val gi = safeStart + i
                                                maxAbs = max(maxAbs, abs(difSeries[gi]))
                                                maxAbs = max(maxAbs, abs(deaSeries[gi]))
                                                maxAbs = max(maxAbs, abs(histSeries[gi]))
                                            }
                                            val midY = size.height / 2f
                                            fun mapM(v: Float): Float = midY - (v / maxAbs) * (size.height * 0.42f)

                                            drawLine(colors.onSurfaceVariant.copy(alpha = 0.25f), Offset(0f, midY), Offset(size.width, midY), 1f)
                                            for (i in 0 until count) {
                                                val hVal = histSeries[safeStart + i]
                                                val yVal = mapM(hVal)
                                                val cx = i * slotW + slotW / 2f
                                                val barColor = if (hVal >= 0f) upColor else downColor
                                                val topY = min(midY, yVal)
                                                val barH = max(1.5.dp.toPx(), abs(yVal - midY))
                                                drawRect(barColor.copy(alpha = 0.72f), Offset(cx - barW / 2f, topY), Size(barW, barH))
                                            }
                                            fun drawLineSeries(list: List<Float>, color: Color) {
                                                val p = Path()
                                                for (i in 0 until count) {
                                                    val x = i * slotW + slotW / 2f
                                                    val y = mapM(list[safeStart + i])
                                                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                                                }
                                                drawPath(p, color, style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))
                                            }
                                            drawLineSeries(difSeries, Color(0xFF4FC3F7))
                                            drawLineSeries(deaSeries, Color(0xFFFFB74D))
                                        }
                                        val difVal = macdData.first.getOrNull(activeGlobalIdx)
                                        val deaVal = macdData.second.getOrNull(activeGlobalIdx)
                                        Row(
                                            modifier = Modifier.align(Alignment.TopStart),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "MACD($macdFast,$macdSlow,$macdSignal)",
                                                style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurfaceVariant,
                                            )
                                            if (difVal != null) {
                                                Text(
                                                    text = String.format("DIF %.1f", difVal),
                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                                    color = Color(0xFF4FC3F7),
                                                )
                                            }
                                            if (deaVal != null) {
                                                Text(
                                                    text = String.format("DEA %.1f", deaVal),
                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp),
                                                    color = Color(0xFFFFB74D),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Detail Tabs (Unified Sliding Frosted Capsule)
                item {
                    val tabs = listOf(
                        strings.tr("持股概況", "Overview", "保有状況"),
                        strings.tr("目標警示", "Alerts", "目標アラート"),
                        strings.tabNews,
                    )
                    val detailFocus = androidx.compose.ui.platform.LocalFocusManager.current
                    val detailKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
                    GlassSegmentedControl(
                        options = tabs,
                        selectedIndex = selectedTab,
                        onSelect = {
                            detailFocus.clearFocus(force = true)
                            detailKeyboard?.hide()
                            activeKlineMenu = 0
                            pickerOpen = false
                            selectedTab = it
                        },
                    )
                }

                when (selectedTab) {
                    0 -> {
                        item {
                            FrostedGlassCard(
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    DetailStatRow(
                                        strings.tr("昨收價", "Previous Close", "前日終値"),
                                        if (stock.previousClose > 0.0) com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.previousClose) else "—",
                                    )
                                    DetailStatRow(
                                        strings.tr("平均成本", "Avg Cost", "平均取得単価"),
                                        if (stock.avgCost > 0.0) com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.avgCost) else "—",
                                        masked = masked && stock.avgCost > 0.0,
                                    )
                                    DetailStatRow(
                                        strings.costBasis,
                                        strings.money(stock.costBasis, masked = false),
                                        masked = masked,
                                    )
                                    DetailStatRow(
                                        strings.ytdDividends,
                                        strings.money(stock.dividends, masked = false),
                                        masked = masked,
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            FrostedGlassCard(
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = strings.tr("價格到價提醒", "Price Target Alerts", "価格アラート"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = if (stock.alertEnabled) {
                                                    strings.tr("已啟用推播提醒", "Alerts Active", "通知アラート有効")
                                                } else {
                                                    strings.tr("尚未設定到價通知", "No active price triggers", "価格アラートは未設定です")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                haptics.tap()
                                                showAlertModal = true
                                            },
                                            shape = CircleShape,
                                        ) {
                                            Text(strings.edit)
                                        }
                                    }
                                    if (stock.alertAbove > 0.0 || stock.alertBelow > 0.0) {
                                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                        DetailStatRow(
                                            strings.tr("突破目標價 (高於)", "Target Above", "目標価格（以上）"),
                                            if (stock.alertAbove > 0.0) com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.alertAbove) else "—",
                                        )
                                        DetailStatRow(
                                            strings.tr("跌破警示價 (低於)", "Stop Below", "警戒価格（以下）"),
                                            if (stock.alertBelow > 0.0) com.enwei.ledgerly.ui.nativePriceText(stock.market, stock.ticker, stock.alertBelow) else "—",
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (stock.news.isEmpty()) {
                            item {
                                LedgerlyEmptyState(
                                    icon = Icons.Rounded.Newspaper,
                                    title = strings.emptyNewsTitle,
                                    description = strings.emptyNewsDesc,
                                    shimmerHint = strings.emptyReportShimmer,
                                )
                            }
                        } else {
                            items(stock.news, key = { it.id }) { item ->
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressableScale(
                                            pressedScale = 0.985f,
                                            shape = RoundedCornerShape(22.dp),
                                            haptic = HapticStyle.LIGHT_IMPACT,
                                            onClick = { inspectedNews = item },
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = item.source,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.secondary,
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                        )
                                        val preview = item.note.ifBlank { item.content }
                                        if (preview.isNotBlank()) {
                                            Text(
                                                text = preview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            inspectedNews?.let { article ->
                com.enwei.ledgerly.ui.components.NewsArticleModalSheet(
                    article = article,
                    onDismiss = { inspectedNews = null },
                    onOpenStockDetail = { sym ->
                        inspectedNews = null
                        selectedTicker = sym
                    },
                )
            }

            if (showIndicatorModal) {
                var ma1Text by remember(ma1Period) { mutableStateOf(ma1Period.toString()) }
                var ma2Text by remember(ma2Period) { mutableStateOf(ma2Period.toString()) }
                var ma3Text by remember(ma3Period) { mutableStateOf(ma3Period.toString()) }
                var rsiText by remember(rsiPeriod) { mutableStateOf(rsiPeriod.toString()) }
                var fastText by remember(macdFast) { mutableStateOf(macdFast.toString()) }
                var slowText by remember(macdSlow) { mutableStateOf(macdSlow.toString()) }
                var sigText by remember(macdSignal) { mutableStateOf(macdSignal.toString()) }

                GlassModalSheet(onDismissRequest = { showIndicatorModal = false }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.tr("自訂技術指標參數", "Indicator Settings", "テクニカル指標の設定"),
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                            )
                            TextButton(
                                onClick = {
                                    ma1Text = "5"; ma2Text = "10"; ma3Text = "20"
                                    rsiText = "14"; fastText = "12"; slowText = "26"; sigText = "9"
                                },
                            ) {
                                Text(strings.tr("重設預設", "Reset", "既定に戻す"))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = ma1Text,
                                onValueChange = { ma1Text = it.filter { c -> c.isDigit() }.take(3) },
                                label = { Text("MA1") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = ma2Text,
                                onValueChange = { ma2Text = it.filter { c -> c.isDigit() }.take(3) },
                                label = { Text("MA2") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = ma3Text,
                                onValueChange = { ma3Text = it.filter { c -> c.isDigit() }.take(3) },
                                label = { Text("MA3") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = rsiText,
                                onValueChange = { rsiText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("RSI") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = fastText,
                                onValueChange = { fastText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text(strings.tr("MACD 快", "Fast", "MACD 短期")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = slowText,
                                onValueChange = { slowText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text(strings.tr("MACD 慢", "Slow", "MACD 長期")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = sigText,
                                onValueChange = { sigText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text(strings.tr("訊號", "Signal", "シグナル")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = {
                                haptics.confirm()
                                ma1Period = (ma1Text.toIntOrNull() ?: 5).coerceIn(2, 120)
                                ma2Period = (ma2Text.toIntOrNull() ?: 10).coerceIn(2, 120)
                                ma3Period = (ma3Text.toIntOrNull() ?: 20).coerceIn(2, 240)
                                rsiPeriod = (rsiText.toIntOrNull() ?: 14).coerceIn(2, 50)
                                val f = (fastText.toIntOrNull() ?: 12).coerceIn(2, 60)
                                val s = (slowText.toIntOrNull() ?: 26).coerceIn(f + 1, 120)
                                macdFast = f
                                macdSlow = s
                                macdSignal = (sigText.toIntOrNull() ?: 9).coerceIn(2, 40)
                                showIndicatorModal = false
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentPrimary,
                                contentColor = accentOnPrimary,
                            ),
                        ) {
                            Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            if (showAlertModal) {
                var aboveInput by remember(stock.alertAbove) {
                    mutableStateOf(if (stock.alertAbove > 0.0) stock.alertAbove.toString() else "")
                }
                var belowInput by remember(stock.alertBelow) {
                    mutableStateOf(if (stock.alertBelow > 0.0) stock.alertBelow.toString() else "")
                }
                var enabled by remember(stock.alertEnabled) { mutableStateOf(stock.alertEnabled || true) }

                GlassModalSheet(
                    onDismissRequest = { showAlertModal = false },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${stock.ticker} ${strings.tr("價格警示", "Price Alert", "価格アラート")}",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                            )
                            Switch(checked = enabled, onCheckedChange = { enabled = it })
                        }
                        OutlinedTextField(
                            value = aboveInput,
                            onValueChange = { aboveInput = it },
                            label = { Text(strings.tr("突破目標價 (NT$)", "Target Above", "目標価格 (NT$)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = belowInput,
                            onValueChange = { belowInput = it },
                            label = { Text(strings.tr("跌破停損價 (NT$)", "Stop Below", "損切り価格 (NT$)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                haptics.confirm()
                                onSavePriceAlert(
                                    stock.ticker,
                                    aboveInput.toDoubleOrNull() ?: 0.0,
                                    belowInput.toDoubleOrNull() ?: 0.0,
                                    enabled,
                                )
                                showAlertModal = false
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
        }
    }
}

@Composable
private fun DetailStatRow(label: String, value: String, masked: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        SpoilerText(
            text = value,
            masked = masked,
            style = MaterialTheme.typography.bodyMedium.tabular,
            color = colors.onSurface,
            contentAlignment = Alignment.CenterEnd,
            moteColor = colors.onSurface.copy(alpha = 0.85f),
        )
    }
}

private fun computeSmaSeries(candles: List<FloatArray>, period: Int): List<Float> {
    if (candles.isEmpty()) return emptyList()
    val safeP = period.coerceAtLeast(1)
    return candles.indices.map { i ->
        val start = (i - safeP + 1).coerceAtLeast(0)
        var sum = 0f
        for (j in start..i) sum += candles[j][3]
        sum / (i - start + 1)
    }
}

private fun computeRsiSeries(candles: List<FloatArray>, period: Int): List<Float> {
    if (candles.isEmpty()) return emptyList()
    val p = period.coerceAtLeast(2)
    val out = MutableList(candles.size) { 50f }
    var avgGain = 0f
    var avgLoss = 0f
    for (i in 1 until candles.size) {
        val delta = candles[i][3] - candles[i - 1][3]
        val gain = max(0f, delta)
        val loss = max(0f, -delta)
        if (i <= p) {
            avgGain += gain / p
            avgLoss += loss / p
        } else {
            avgGain = (avgGain * (p - 1) + gain) / p
            avgLoss = (avgLoss * (p - 1) + loss) / p
        }
        val rs = if (avgLoss <= 1e-5f) 100f else avgGain / avgLoss
        out[i] = if (avgLoss <= 1e-5f) 100f else 100f - (100f / (1f + rs))
    }
    return out
}

private fun computeMacdSeries(
    candles: List<FloatArray>,
    fastPeriod: Int,
    slowPeriod: Int,
    signalPeriod: Int,
): Triple<List<Float>, List<Float>, List<Float>> {
    if (candles.isEmpty()) return Triple(emptyList(), emptyList(), emptyList())
    val n = candles.size
    val kFast = 2f / (fastPeriod.coerceAtLeast(2) + 1)
    val kSlow = 2f / (slowPeriod.coerceAtLeast(fastPeriod + 1) + 1)
    val kSig = 2f / (signalPeriod.coerceAtLeast(2) + 1)

    val dif = MutableList(n) { 0f }
    val dea = MutableList(n) { 0f }
    val hist = MutableList(n) { 0f }

    var emaFast = candles[0][3]
    var emaSlow = candles[0][3]
    var emaSig = 0f
    for (i in 0 until n) {
        val close = candles[i][3]
        emaFast = close * kFast + emaFast * (1f - kFast)
        emaSlow = close * kSlow + emaSlow * (1f - kSlow)
        val d = emaFast - emaSlow
        emaSig = d * kSig + emaSig * (1f - kSig)
        dif[i] = d
        dea[i] = emaSig
        hist[i] = (d - emaSig) * 2f
    }
    return Triple(dif, dea, hist)
}
