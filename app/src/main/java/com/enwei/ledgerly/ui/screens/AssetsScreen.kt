package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.FitText
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.data.groupOrder
import com.enwei.ledgerly.ui.AddAccountRequest
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.components.AccountEditorModal
import com.enwei.ledgerly.ui.components.AnimatedMoneyText
import com.enwei.ledgerly.ui.components.BottomEdgeFadeScrim
import com.enwei.ledgerly.ui.components.FrostedFlowLoadingCard
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.SpoilerText
import com.enwei.ledgerly.ui.components.adaptiveHorizontalPadding
import com.enwei.ledgerly.ui.components.bottomDockClearance
import com.enwei.ledgerly.ui.components.iconForKey
import com.enwei.ledgerly.ui.components.topSafeBarPadding
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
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
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsScreen(
    state: LedgerlyUiState,
    onTogglePrivacyMask: () -> Unit,
    onAddAccount: (name: String, category: String, balance: Double, subtitle: String) -> Unit,
    onOpenAccountDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
    onAddAccountAnchorBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    /** 新增帳戶視窗開關（導覽用：開著時導覽讓開，關掉才繼續） */
    isPageActive: Boolean = true,
    onAddSheetVisible: (Boolean) -> Unit = {},
    addSheetHint: Pair<String, String>? = null,
    onAddAccountFull: (AddAccountRequest) -> Unit = { req ->
        val catKey = when (req.accountType) {
            AccountType.CASH -> "Cash"
            AccountType.CREDIT_CARD -> "Card"
            AccountType.EWALLET -> "E-Pay"
            AccountType.TRANSIT_CARD -> "Transit"
            AccountType.BROKERAGE -> "Brokerage"
            AccountType.LOAN -> "Loan"
            AccountType.OTHER -> "Other"
            AccountType.BANK -> "Bank"
        }
        onAddAccount(req.name, catKey, req.balanceTwd, req.description)
    },
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val haptics = LocalLedgerlyHaptics.current
    val masked = state.settings.privacyMask
    var showAddSheet by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(isPageActive) {
        if (!isPageActive) showAddSheet = false
    }
    androidx.compose.runtime.LaunchedEffect(showAddSheet) { onAddSheetVisible(showAddSheet) }

    val cashPositive = state.totalCashAssets.coerceAtLeast(0.0)
    val debtAbs = abs(state.totalCardDebt)
    val hasAnyBalance = cashPositive > 0.0 || state.portfolioMarketValue > 0.0 || debtAbs > 0.0
    val grossTotal = (cashPositive + state.portfolioMarketValue + debtAbs).coerceAtLeast(1.0)
    val cashPct = if (hasAnyBalance) ((cashPositive / grossTotal) * 100.0).roundToInt().coerceIn(0, 100) else 0
    val stocksPct = if (hasAnyBalance) ((state.portfolioMarketValue / grossTotal) * 100.0).roundToInt().coerceIn(0, 100) else 0
    val debtPct = if (hasAnyBalance) (100 - cashPct - stocksPct).coerceAtLeast(0) else 0

    val animCashW by animateFloatAsState(if (cashPct > 0) cashPct.toFloat().coerceAtLeast(18f) else 0f, tween(420), label = "cash_w")
    val animStocksW by animateFloatAsState(if (stocksPct > 0) stocksPct.toFloat().coerceAtLeast(22f) else 0f, tween(420), label = "stocks_w")
    val animDebtW by animateFloatAsState(if (debtPct > 0) debtPct.toFloat().coerceAtLeast(22f) else 0f, tween(420), label = "debt_w")

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest

    val topSafe = topSafeBarPadding()
    val bottomClearance = bottomDockClearance()
    val density = LocalDensity.current

    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) { backdropMod ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropMod)
                    .ambientGlassCanvas(ext.isDark),
            )

            val boxWidth = maxWidth
            val hPad = adaptiveHorizontalPadding(boxWidth)
            val listState = rememberLazyListState()
            val maxCollapsePx = with(density) { 164.dp.toPx() }
            var heroCollapseRaw by remember { mutableFloatStateOf(0f) }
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

            LaunchedEffect(listState.isScrollInProgress, isNestedDragging) {
                if (!listState.isScrollInProgress && !isNestedDragging && heroCollapseRaw in 0.03f..0.97f) {
                    heroCollapseRaw = if (heroCollapseRaw >= 0.42f) 1f else 0f
                }
            }

            val heroNestedScroll = remember(listState, maxCollapsePx) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        val dy = available.y
                        if (dy < 0f && heroCollapseRaw < 1f && (listState.canScrollForward || heroCollapseRaw > 0.01f)) {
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
                label = "assets_hero_suction_collapse",
            )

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
                        text = strings.navAssets,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                        color = colors.onSurface,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderGlassPill(
                            onClick = { showAddSheet = true },
                            tint = glassPillTint,
                            borderHighlightAlpha = glassBorderAlpha,
                            modifier = Modifier
                                .onGloballyPositioned { onAddAccountAnchorBounds(it.boundsInRoot()) }
                                .testTag("add_account_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.addAccount,
                                tint = accentPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.addAccount,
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

                // Content Stage: Suction-Collapse Net Worth Hero + 18dp Top Feather List
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(heroNestedScroll),
                ) {
                    val expandedHeightDp = if (expandedHeroHeightPx > 0) {
                        with(density) { expandedHeroHeightPx.toDp() }
                    } else {
                        164.dp
                    }
                    val currentHeroHeight = lerp(expandedHeightDp, 48.dp, collapseProgress.coerceIn(0f, 1f))
                    val heroOutT = (collapseProgress / 0.45f).coerceIn(0f, 1f)
                    val miniInT = ((collapseProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)
                    val isCollapsing = collapseProgress > 0.005f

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
                                    .testTag("net_worth_card"),
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    blurRadius = 24.dp,
                                    borderHighlightAlpha = glassBorderAlpha,
                                    shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = strings.netWorth,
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
                                                            .padding(4.dp)
                                                            .testTag("privacy_mask_toggle"),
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
                                                    amount = state.netWorth,
                                                    masked = masked,
                                                    style = MaterialTheme.typography.displaySmall.tabular.copy(
                                                        fontSize = 26.sp,
                                                        lineHeight = 30.sp,
                                                    ),
                                                    color = colors.onSurface,
                                                )
                                                if (kotlin.math.abs(state.friendsNet) >= 0.01) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = strings.tr("含好友往來", "Incl. friends", "友達との貸し借り込み"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurfaceVariant,
                                                        )
                                                        SpoilerMoneyText(
                                                            amount = state.friendsNet,
                                                            signed = true,
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular,
                                                            color = colors.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }

                                            Surface(
                                                shape = CircleShape,
                                                color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.10f),
                                            ) {
                                                Text(
                                                    text = strings.tr("${state.accounts.size} 帳戶", "${state.accounts.size} accounts", "${state.accounts.size} 口座"),
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        // Equal-width centered subtle inner glass tiles (clean symmetry + zero edge drift)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AssetBreakdownCol(
                                                dotColor = accentPrimary,
                                                label = strings.cash,
                                                amount = state.totalCashAssets,
                                                masked = masked,
                                                valueColor = colors.onSurface,
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.weight(1f),
                                            )
                                            AssetBreakdownCol(
                                                dotColor = com.enwei.ledgerly.ui.theme.secondSegmentColors().first,
                                                label = strings.stocks,
                                                amount = state.portfolioMarketValue,
                                                masked = masked,
                                                valueColor = accentPrimary,
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.weight(1f),
                                            )
                                            AssetBreakdownCol(
                                                dotColor = colors.error,
                                                label = strings.cards,
                                                amount = state.totalCardDebt,
                                                masked = masked,
                                                valueColor = colors.error,
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }

                                        // Inline-text Cash / Stocks / Debt segmented bar (masked hides ratios & % cleanly)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (!hasAnyBalance) {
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
                                            } else {
                                                val barTextFg = if (ext.isDark) ext.brandForest else Color.White
                                                if (cashPct > 0) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(animCashW.coerceAtLeast(1f))
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(accentPrimary),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        SpoilerText(
                                                            text = barLabel(strings.cash, cashPct),
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                            color = barTextFg,
                                                            contentAlignment = Alignment.Center,
                                                            minFontSize = 9.5.sp,
                                                            moteColor = barTextFg.copy(alpha = 0.88f),
                                                            modifier = Modifier.padding(horizontal = 8.dp),
                                                        )
                                                    }
                                                }
                                                if (stocksPct > 0) {
                                                    val (stocksBg, stocksFg) = com.enwei.ledgerly.ui.theme.secondSegmentColors()
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(animStocksW.coerceAtLeast(1f))
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(stocksBg),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        SpoilerText(
                                                            text = barLabel(strings.stocks, stocksPct),
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                                                            color = stocksFg,
                                                            contentAlignment = Alignment.Center,
                                                            minFontSize = 9.5.sp,
                                                            moteColor = stocksFg.copy(alpha = 0.88f),
                                                            modifier = Modifier.padding(horizontal = 8.dp),
                                                        )
                                                    }
                                                }
                                                if (debtPct > 0) {
                                                    val debtFg = if (ext.isDark) colors.onError else Color.White
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(animDebtW.coerceAtLeast(1f))
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(colors.error),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        SpoilerText(
                                                            text = barLabel(strings.debt, debtPct),
                                                            masked = masked,
                                                            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                                                            color = debtFg,
                                                            contentAlignment = Alignment.Center,
                                                            minFontSize = 9.5.sp,
                                                            moteColor = debtFg.copy(alpha = 0.88f),
                                                            modifier = Modifier.padding(horizontal = 8.dp),
                                                        )
                                                    }
                                                }
                                            }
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
                                    .testTag("net_worth_mini_pill"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f, fill = false),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = strings.netWorth,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                        )
                                        AnimatedMoneyText(
                                            amount = state.netWorth,
                                            masked = masked,
                                            style = MaterialTheme.typography.titleMedium.tabular,
                                            color = colors.onSurface,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("展開", "Expand", "展開"),
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 18dp Top & 76dp Bottom Feather List Stage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScrollbar(listState)
                            .verticalEdgeFeather(
                                topFade = if (listState.canScrollBackward) 14.dp else 0.dp,
                                bottomFade = 72.dp,
                                fadeTop = listState.canScrollBackward,
                                fadeBottom = listState.canScrollForward,
                            ),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = hPad, end = hPad, top = 8.dp, bottom = bottomClearance),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (!state.isLoaded) {
                                item {
                                    FrostedFlowLoadingCard(
                                        caption = strings.tr("載入帳戶與資產中…", "Loading accounts & balances…", "口座と残高を読み込み中…"),
                                    )
                                }
                            } else if (state.accounts.isEmpty()) {
                                item {
                                    LedgerlyEmptyState(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        title = strings.emptyAssetsTitle,
                                        description = strings.emptyAssetsDesc,
                                        shimmerHint = strings.emptyAssetsShimmer,
                                        actionLabel = strings.addAccount,
                                        onAction = { showAddSheet = true },
                                    )
                                }
                            } else {
                                val activeAccounts = state.accounts.filter { !it.raw.archived }
                                state.settings.groupOrder().forEach { accountType ->
                                    val groupAccounts = activeAccounts.filter { it.raw.type == accountType }
                                    if (groupAccounts.isNotEmpty()) {
                                        val groupTitle = localizedAccountGroupTitle(accountType, state.settings, strings)
                                        val groupSum = groupAccounts.sumOf { it.balance }
                                        val isDebtGroup = accountType == AccountType.CREDIT_CARD || groupSum < 0.0

                                        item(key = "acc_hdr_${accountType.name}") {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 8.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    FitText(
                                                        text = groupTitle,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onSurface,
                                                    )
                                                    Text(
                                                        text = "${groupAccounts.size}",
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                                    )
                                                }
                                                SpoilerMoneyText(
                                                    amount = groupSum,
                                                    masked = masked,
                                                    style = MaterialTheme.typography.labelMedium.tabular,
                                                    color = if (isDebtGroup) colors.error else colors.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        item(key = "acc_grp_${accountType.name}") {
                                            LiquidGlassSurface(
                                                shape = RoundedCornerShape(22.dp),
                                                tint = glassCardTint,
                                                blurRadius = 18.dp,
                                                borderHighlightAlpha = glassBorderAlpha,
                                                shadowElevation = 3.dp,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                                ) {
                                                    groupAccounts.forEachIndexed { idx, acc ->
                                                        if (accountType == AccountType.CREDIT_CARD) {
                                                            CreditCardRow(
                                                                account = acc,
                                                                masked = masked,
                                                                isFirst = idx == 0,
                                                                glassIconTint = glassPillTint,
                                                                onClick = { onOpenAccountDetail(acc.name) },
                                                            )
                                                        } else {
                                                            AccountRow(
                                                                account = acc,
                                                                masked = masked,
                                                                glassIconTint = glassPillTint,
                                                                onClick = { onOpenAccountDetail(acc.name) },
                                                            )
                                                        }
                                                        if (idx < groupAccounts.lastIndex) {
                                                            HorizontalDivider(
                                                                modifier = Modifier.padding(start = 48.dp),
                                                                thickness = 0.65.dp,
                                                                color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.42f else 0.54f),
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

            BottomEdgeFadeScrim(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f),
            )
        }
    }

    if (showAddSheet) {
        AccountEditorModal(
            state = state,
            initialAccount = null,
            onDismiss = { showAddSheet = false },
            topHint = addSheetHint?.let { h -> { com.enwei.ledgerly.ui.components.WalkthroughPageHint(h.first, h.second) } },
            onAddAccount = onAddAccountFull,
            onUpdateAccount = { _, _ -> },
            onDeleteAccount = {},
        )
    }
}

@Composable
private fun AssetBreakdownCol(
    dotColor: Color,
    label: String,
    amount: Double,
    masked: Boolean,
    valueColor: Color,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = if (ext.isDark) 0.055f else 0.48f),
        border = BorderStroke(0.55.dp, if (ext.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = horizontalAlignment,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            SpoilerMoneyText(
                amount = amount,
                masked = masked,
                compact = true,
                style = MaterialTheme.typography.bodyMedium.tabular,
                color = valueColor,
            )
        }
    }
}

private fun localizedAccountGroupTitle(
    type: AccountType,
    settings: AppSettings,
    strings: com.enwei.ledgerly.ui.theme.LedgerlyStrings,
): String {
    settings.accountGroupNames[type.name]?.takeIf { it.isNotBlank() }?.let { return it }
    return when (type) {
        AccountType.CASH -> strings.tr("現金", "Cash", "現金")
        AccountType.BANK -> strings.tr("銀行帳戶", "Bank Accounts", "銀行口座")
        AccountType.CREDIT_CARD -> strings.tr("信用卡", "Credit Cards", "クレジットカード")
        AccountType.EWALLET -> strings.tr("電子支付", "E-Wallets", "電子マネー")
        AccountType.TRANSIT_CARD -> strings.tr("電子票證", "Transit Cards", "交通系IC")
        AccountType.BROKERAGE -> strings.tr("證券交割", "Brokerage", "証券口座")
        AccountType.LOAN -> strings.tr("借貸往來", "Loans & IOUs", "貸借")
        AccountType.OTHER -> strings.tr("其他帳戶", "Other Accounts", "その他")
    }
}

@Composable
private fun AccountRow(
    account: UiAccount,
    masked: Boolean,
    glassIconTint: Color,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val sub = account.subtitle.trim()
    val metaText = sub.takeIf {
        it.isNotEmpty() &&
            it != account.raw.type.label &&
            it != account.category.trim() &&
            it != account.name.trim()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(14.dp),
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = onClick,
            )
            .padding(vertical = 7.dp)
            .testTag("account_row_${account.name}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(10.dp),
                color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerLow.copy(alpha = 0.86f),
                border = BorderStroke(
                    0.5.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.72f),
                            Color.Transparent,
                        ),
                    ),
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForKey(account.iconKey),
                        contentDescription = account.name,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                FitText(
                    text = account.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                )
                if (metaText != null) {
                    FitText(
                        text = metaText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            SpoilerMoneyText(
                amount = account.balance,
                masked = masked,
                style = MaterialTheme.typography.titleSmall.tabular,
                color = if (account.balance < 0.0) colors.error else colors.onSurface,
            )
            NativeBalanceText(account, masked)
        }
    }
}

/** 外幣帳戶：換算後的金額下面附上原幣餘額 */
@Composable
internal fun NativeBalanceText(account: UiAccount, masked: Boolean) {
    if (!account.isForeign) return
    SpoilerText(
        text = com.enwei.ledgerly.core.Money.withSymbol(com.enwei.ledgerly.core.Money.toMinor(account.nativeBalance), account.raw.currency),
        masked = masked,
        style = MaterialTheme.typography.labelSmall.tabular,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CreditCardRow(
    account: UiAccount,
    masked: Boolean,
    isFirst: Boolean,
    glassIconTint: Color,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val pct = account.creditLimitPercent.coerceIn(2, 100)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(14.dp),
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = onClick,
            )
            .padding(vertical = 8.dp)
            .testTag("credit_card_row_${account.name}"),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerLow.copy(alpha = 0.86f),
                    border = BorderStroke(
                        0.5.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.72f),
                                Color.Transparent,
                            ),
                        ),
                    ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconForKey(account.iconKey),
                            contentDescription = account.name,
                            tint = colors.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    FitText(
                        text = account.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                    val dueCountdown = remember(account.raw.dueDay) {
                        val dd = account.raw.dueDay ?: return@remember null
                        if (dd !in 1..31) return@remember null
                        val today = java.time.LocalDate.now()
                        val thisMonthDue = today.withDayOfMonth(dd.coerceAtMost(today.lengthOfMonth()))
                        val nextDue = if (thisMonthDue.isBefore(today)) {
                            val nm = today.plusMonths(1)
                            nm.withDayOfMonth(dd.coerceAtMost(nm.lengthOfMonth()))
                        } else thisMonthDue
                        java.time.temporal.ChronoUnit.DAYS.between(today, nextDue).toInt().takeIf { it in 0..7 }
                    }
                    if (account.subtitle.isNotBlank() || dueCountdown != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (account.subtitle.isNotBlank()) {
                                FitText(
                                    text = account.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                            if (dueCountdown != null) {
                                val strings = LedgerlyStringsCurrent
                                Surface(
                                    shape = CircleShape,
                                    color = ext.warning.copy(alpha = if (ext.isDark) 0.18f else 0.14f),
                                ) {
                                    Text(
                                        text = if (dueCountdown == 0) {
                                            strings.tr("今日繳款", "Due today", "本日支払")
                                        } else {
                                            strings.tr("${dueCountdown} 天後繳款", "Due in ${dueCountdown}d", "${dueCountdown}日後支払")
                                        },
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = ext.warning,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                SpoilerMoneyText(
                    amount = account.balance,
                    masked = masked,
                    style = MaterialTheme.typography.titleSmall.tabular,
                    color = colors.error,
                )
                NativeBalanceText(account, masked)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(if (isFirst) (if (ext.isDark) ext.brandLime else ext.brandForest.copy(alpha = 0.80f)) else com.enwei.ledgerly.ui.theme.secondSegmentColors().first),
            )
        }
    }
}

/** 占比條的文字：色段太短放不下名稱時只寫百分比（上方的圓點已標明顏色） */
private fun barLabel(name: String, pct: Int): String = if (pct < 20) "$pct%" else "$name $pct%"
