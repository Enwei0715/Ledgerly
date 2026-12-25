package com.enwei.ledgerly.ui.screens

import androidx.compose.ui.graphics.graphicsLayer
import com.enwei.ledgerly.ui.components.hideBehindPinned
import com.enwei.ledgerly.ui.components.FitText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.components.AppIconFlowLoader
import com.enwei.ledgerly.ui.components.FrostedFlowLoadingCard
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.ShimmerText
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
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
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStockReportScreen(
    state: LedgerlyUiState,
    onSyncNews: () -> Unit,
    onOpenStockDetail: (String) -> Unit,
    onAskStockAi: (String) -> Unit = {},
    onRequestLogin: () -> Unit = {},
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    var pendingAskAfterLogin by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.cloudUser) {
        val q = pendingAskAfterLogin
        if (state.cloudUser != null && !q.isNullOrBlank()) {
            pendingAskAfterLogin = null
            onAskStockAi(q)
        }
    }

    val report = state.newsData.report
    val themes = remember(state.newsData.items) {
        state.newsData.items.map { it.theme }.filter { it.isNotBlank() }.distinct()
    }
    var selectedTheme by remember { mutableStateOf("") }
    var askInput by remember { mutableStateOf("") }
    var inspectedNews by remember { mutableStateOf<com.enwei.ledgerly.data.NewsItem?>(null) }

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest

    val visibleNews = remember(state.newsData.items, selectedTheme) {
        if (selectedTheme.isBlank()) state.newsData.items
        else state.newsData.items.filter { it.theme == selectedTheme }
    }

    SheetScaffold(
        title = strings.aiReportTitle,
        backdropTitle = strings.portfolioValue,
        backdropMetricLabel = strings.tabHoldings,
        backdropMetricValue = strings.money(state.portfolioMarketValue, masked = masked),
        backdropBadge = strings.aiCheck,
        backLabel = strings.backToStocks,
        isLeftHandMode = state.settings.leftHanded,
        onClose = onClose,
        showBackButton = true,
        isPushScreen = true,
        headerExtra = {
            HeaderGlassPill(
                onClick = onSyncNews,
                tint = glassPillTint,
                borderHighlightAlpha = glassBorderAlpha,
            ) {
                if (state.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = accentPrimary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = strings.tr("同步", "Sync", "同期"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }
        },
    ) {
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        val chipDensity = androidx.compose.ui.platform.LocalDensity.current
        // 新聞很長：主題篩選滑到頂端後固定在上面，隨時可以換主題
        val chipsPinned by remember(listState) {
            androidx.compose.runtime.derivedStateOf {
                val info = listState.layoutInfo
                val row = info.visibleItemsInfo.firstOrNull { it.key == ThemeRowKey }
                if (row != null) row.offset + row.size - ThemeChipsHeight.value * chipDensity.density <= info.viewportStartOffset
                else info.visibleItemsInfo.isNotEmpty() && info.visibleItemsInfo.last().index == info.totalItemsCount - 1 && listState.firstVisibleItemIndex > 0
            }
        }
        val themeChips: @Composable () -> Unit = {
            com.enwei.ledgerly.ui.components.ScrollHintRow(
                modifier = Modifier
                    .fillMaxWidth(),
                contentPadding = PaddingValues(end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    GlassFilterPill(
                        label = strings.allLabel,
                        selected = selectedTheme.isBlank(),
                        onClick = { selectedTheme = "" },
                    )
                }
                items(themes) { theme ->
                    GlassFilterPill(
                        label = com.enwei.ledgerly.ui.tr(theme),
                        selected = selectedTheme == theme,
                        onClick = { selectedTheme = if (selectedTheme == theme) "" else theme },
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScrollbar(listState)
                .verticalEdgeFeather(
                    topFade = if (listState.canScrollBackward) 14.dp else 0.dp,
                    bottomFade = 24.dp,
                    fadeTop = listState.canScrollBackward,
                    fadeBottom = listState.canScrollForward,
                )
                .hideBehindPinned { if (chipsPinned) (ThemeChipsHeight + 4.dp).toPx() else 0f },
            contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Executive Summary Hero (Translucent Liquid Glass, chunked points — no dense 4-line wall)
            item {
                if (report == null) {
                    LedgerlyEmptyState(
                        icon = Icons.Rounded.AutoAwesome,
                        title = strings.emptyReportTitle,
                        description = strings.emptyReportDesc,
                        shimmerHint = strings.emptyReportShimmer,
                        actionLabel = strings.syncServerNow,
                        onAction = onSyncNews,
                    )
                } else {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        tint = glassCardTint,
                        blurRadius = 22.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = 0.dp,
                        showGlossyHighlight = false,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = strings.marketPosture,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                    )
                                    if (report.day > 0L) {
                                        Text(
                                            text = runCatching { LocalDate.ofEpochDay(report.day).toString() }.getOrDefault(""),
                                            style = MaterialTheme.typography.labelSmall.tabular,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (report.outlook.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.14f),
                                    ) {
                                        Text(
                                            text = com.enwei.ledgerly.ui.tr(report.outlook),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accentPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            val rawText = report.summary.ifBlank { report.trend }
                            val bullets = remember(rawText, report.checklist, state.newsData.overview) {
                                val summaryPts = rawText.split('。', '\n')
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .take(4)
                                val extraPts = (report.checklist.ifEmpty { state.newsData.overview })
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() && !rawText.contains(it) }
                                    .take(4)
                                com.enwei.ledgerly.ui.components.distinctPoints(summaryPts + extraPts).take(6)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                bullets.forEach { sentence ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("•", style = MaterialTheme.typography.bodyMedium, color = accentPrimary)
                                        Text(sentence, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                    }
                                }
                            }

                            if (report.themes.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    com.enwei.ledgerly.ui.components.ScrollHintRow(
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        contentPadding = PaddingValues(end = 18.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(report.themes) { tag ->
                                            Surface(
                                                shape = CircleShape,
                                                color = if (ext.isDark) glassPillTint else colors.surfaceContainerLow.copy(alpha = 0.92f),
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    if (ext.isDark) Color.White.copy(alpha = 0.22f) else colors.outline.copy(alpha = 0.24f),
                                                ),
                                                modifier = Modifier.pressableScale(
                                                    pressedScale = 0.95f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.TOGGLE,
                                                    onClick = { selectedTheme = if (selectedTheme == tag) "" else tag },
                                                ),
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accentPrimary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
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

            // Market Snapshot (flattened cleanly without heavy box-in-box nesting)
            if (state.stocks.isNotEmpty()) {
                item {
                    FrostedGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        tint = glassCardTint,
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
                                Text(
                                    text = strings.marketSnapshot,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface,
                                )
                            }
                            com.enwei.ledgerly.ui.components.ScrollHintRow(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(end = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(state.stocks.take(8), key = { "snap_${it.ticker}" }) { s ->
                                    val c = if (s.changePct >= 0.0) ext.stockGain else ext.stockLoss
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (ext.isDark) glassPillTint else colors.surfaceContainerLow.copy(alpha = 0.92f),
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (ext.isDark) Color.White.copy(alpha = 0.22f) else colors.outline.copy(alpha = 0.24f),
                                        ),
                                        modifier = Modifier.pressableScale(
                                            pressedScale = 0.94f,
                                            shape = RoundedCornerShape(14.dp),
                                            haptic = HapticStyle.LIGHT_IMPACT,
                                            onClick = { onOpenStockDetail(s.ticker) },
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = s.ticker,
                                                style = MaterialTheme.typography.labelLarge.tabular,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = String.format("%+.2f%%", s.changePct),
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                color = c,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Server Stock AI Q&A card with frosted glass pill input
            item {
                FrostedGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tint = glassCardTint,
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
                            Text(
                                text = strings.tr("AI 投資問答", "Ask Stock AI", "株式 AI に質問"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (state.cloudUser != null) accentPrimary.copy(alpha = 0.16f) else glassPillTint,
                                border = if (state.cloudUser == null) {
                                    BorderStroke(
                                        0.75.dp,
                                        if (ext.isDark) Color.White.copy(alpha = 0.24f) else colors.outline.copy(alpha = 0.26f),
                                    )
                                } else null,
                                modifier = if (state.cloudUser == null) {
                                    Modifier.pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = onRequestLogin,
                                    )
                                } else Modifier,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (state.cloudUser == null) {
                                        Icon(
                                            imageVector = Icons.Rounded.Login,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                    Text(
                                        text = state.cloudUser?.name?.takeIf { it.isNotBlank() }
                                            ?: strings.tr("登入帳號", "Sign in", "ログイン"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (state.cloudUser == null) FontWeight.SemiBold else FontWeight.Medium,
                                        color = accentPrimary,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(glassPillTint)
                                    .border(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.65f), CircleShape)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (askInput.isEmpty()) {
                                    FitText(
                                        text = if (state.cloudUser == null) {
                                            strings.tr("登入後即可提問", "Sign in to ask", "ログインして質問")
                                        } else {
                                            strings.tr("問個股或新聞，如 2330", "Ask a ticker, e.g. 2330", "銘柄を質問 例：2330")
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                        color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                BasicTextField(
                                    value = askInput,
                                    onValueChange = { askInput = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                                    cursorBrush = SolidColor(accentPrimary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (askInput.isNotBlank()) accentPrimary else glassPillTint,
                                modifier = Modifier
                                    .size(40.dp)
                                    .pressableScale(
                                        pressedScale = 0.90f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = {
                                            if (askInput.isNotBlank() && !state.aiChat.isLoading) {
                                                if (state.cloudUser == null) {
                                                    // 未登入：先登入，登入完成後自動送出這個問題
                                                    pendingAskAfterLogin = askInput
                                                    onRequestLogin()
                                                } else {
                                                    onAskStockAi(askInput)
                                                }
                                            }
                                        },
                                    ),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("發問", "Ask", "質問"),
                                        tint = if (askInput.isNotBlank()) (if (ext.isDark) ext.brandForest else Color.White) else colors.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }

                        if (state.aiChat.isLoading) {
                            AppIconFlowLoader(
                                caption = strings.tr("分析中", "Analyzing", "分析中"),
                                compact = true,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            )
                        }

                        state.aiChat.error?.let { err ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.error,
                                    modifier = Modifier.weight(1f),
                                )
                                val lastQ = state.aiChat.question
                                if (lastQ.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            if (state.cloudUser == null) {
                                                pendingAskAfterLogin = lastQ
                                                onRequestLogin()
                                            } else {
                                                onAskStockAi(lastQ)
                                            }
                                        },
                                        shape = CircleShape,
                                        color = glassPillTint,
                                        border = BorderStroke(0.6.dp, accentPrimary.copy(alpha = 0.55f)),
                                    ) {
                                        Text(
                                            text = if (state.cloudUser == null) {
                                                strings.tr("登入", "Sign in", "ログイン")
                                            } else {
                                                strings.tr("重試", "Retry", "再試行")
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accentPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }

                        state.aiChat.answer?.let { ans ->
                            FrostedGlassCard(
                                shape = RoundedCornerShape(16.dp),
                                tint = colors.surfaceContainerLowest.copy(alpha = if (ext.isDark) 0.72f else 0.88f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = ans.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurface,
                                    )
                                    ans.points.forEach { pt ->
                                        Text(
                                            text = "・$pt",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    if (ans.newsIds.isNotEmpty() && Cloud.configured) {
                                        Text(
                                            text = strings.tr("引用 ${ans.newsIds.size} 則精選新聞", "${ans.newsIds.size} cited articles", "ニュース ${ans.newsIds.size} 件を引用"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.secondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Theme Radar Header & Pills
            item(key = ThemeRowKey) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.newsThemeRadar,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                    )
                    if (themes.isNotEmpty()) {
                        Box(
                            Modifier.graphicsLayer { alpha = if (chipsPinned) 0f else 1f },
                        ) { themeChips() }
                    }
                }
            }

            if (!state.isLoaded || (state.isSyncing && visibleNews.isEmpty())) {
                item {
                    FrostedFlowLoadingCard(
                        caption = strings.tr("同步即時市場報告與新聞中…", "Syncing market report & news…", "市場レポートとニュースを同期中…"),
                    )
                }
            } else if (visibleNews.isEmpty()) {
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
                val cappedNews = visibleNews.take(30)
                item {
                    FrostedGlassCard(
                        shape = RoundedCornerShape(22.dp),
                        tint = glassCardTint,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            cappedNews.forEachIndexed { idx, item ->
                                val preview = item.note.ifBlank { item.content }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.tap()
                                            inspectedNews = item
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        com.enwei.ledgerly.ui.components.NewsSourceLine(item.source, item.epochSec, colors.secondary)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (item.theme.isNotBlank()) {
                                                Text(
                                                    text = com.enwei.ledgerly.ui.tr(item.theme),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    if (preview.isNotBlank()) {
                                        Text(
                                            text = preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (item.symbols.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item.symbols.take(5).forEach { sym ->
                                                Surface(
                                                    shape = CircleShape,
                                                    color = colors.secondaryContainer,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            haptics.tap()
                                                            onOpenStockDetail(sym)
                                                        },
                                                ) {
                                                    Text(
                                                        text = sym,
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        color = colors.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (idx < cappedNews.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        thickness = 0.75.dp,
                                        color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.48f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
            if (chipsPinned) themeChips()
        }
    }

    inspectedNews?.let { article ->
        com.enwei.ledgerly.ui.components.NewsArticleModalSheet(
            article = article,
            onDismiss = { inspectedNews = null },
            onOpenStockDetail = onOpenStockDetail,
        )
    }
}

private const val ThemeRowKey = "news_theme_row"
private val ThemeChipsHeight = 32.dp
