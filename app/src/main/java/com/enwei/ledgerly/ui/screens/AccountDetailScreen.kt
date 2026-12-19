package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.FitText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.TransactionRow
import com.enwei.ledgerly.ui.components.iconForKey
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

@Composable
fun AccountDetailScreen(
    state: LedgerlyUiState,
    initialAccountId: Long?,
    onTransferFromAccount: (String) -> Unit,
    onClose: () -> Unit,
    onUpdateAccount: (com.enwei.ledgerly.data.AccountEntity) -> Unit = {},
    onDeleteAccount: (Long) -> Unit = {},
    onSetDefaultAccount: (Long?) -> Unit = {},
    onAdjustBalance: (Long, Double) -> Unit = { _, _ -> },
    onEditTransaction: (com.enwei.ledgerly.ui.UiTransaction) -> Unit = {},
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
    var filterKind by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf(false) }

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    val selectedAcc = remember(selectedAccId, state.accounts) {
        state.accounts.firstOrNull { it.id == selectedAccId } ?: state.accounts.firstOrNull()
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (switcherOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "account_picker_chevron",
    )

    SheetScaffold(
        title = selectedAcc?.name ?: strings.navAssets,
        backdropTitle = strings.netWorth,
        backdropMetricLabel = strings.cash,
        backdropMetricValue = strings.money(state.totalCashAssets, masked = masked),
        backdropBadge = strings.navAssets,
        backLabel = strings.backToAssets,
        isLeftHandMode = state.settings.leftHanded,
        onClose = onClose,
        overlayActive = switcherOpen,
        showBackButton = true,
        isPushScreen = true,
        onTitleClick = if (state.accounts.isNotEmpty() && selectedAcc != null) {
            { switcherOpen = !switcherOpen }
        } else null,
        titleExpanded = switcherOpen,
        headerExtra = {
            if (selectedAcc != null) {
                androidx.compose.material3.Surface(
                    onClick = { haptics.tap(); editing = true },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = glassPillTint,
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(androidx.compose.material.icons.Icons.Rounded.Edit, null, tint = colors.onSurface, modifier = Modifier.size(15.dp))
                        Text(strings.tr("編輯", "Edit", "編集"), style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                    }
                }
            }
        },
        overlayContent = {
            val drawerEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            if (switcherOpen) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { switcherOpen = false },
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
                    tint = colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.90f else 0.94f),
                    blurRadius = 20.dp,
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
            val accTxns = remember(state.transactions, selectedAcc, filterKind) {
                state.transactions.filter { tx ->
                    val belongs = tx.accountId == selectedAcc.id ||
                        tx.accountName == selectedAcc.name ||
                        tx.toAccountOrContact == selectedAcc.name
                    val matchKind = filterKind == "ALL" || tx.kind == filterKind
                    belongs && matchKind
                }
            }

            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollbar(listState)
                    .verticalEdgeFeather(
                        topFade = if (listState.canScrollBackward) 16.dp else 0.dp,
                        bottomFade = 0.dp,
                        fadeTop = listState.canScrollBackward,
                        fadeBottom = false,
                    ),
                contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero Card with 6-Month Trend Bars + Transfer CTA (Translucent Liquid Glass, Home proportions)
                item {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        tint = glassCardTint,
                        blurRadius = 22.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            var showAdjust by remember { mutableStateOf(false) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isZh) selectedAcc.raw.type.label else selectedAcc.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                    )
                                // 兩個小膠囊放在類型那一行的右邊，餘額獨佔一整行不會被擠
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        // 和主頁的預算膠囊同一個樣式、同一個大小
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
                                    }
                                    SpoilerMoneyText(
                                        amount = selectedAcc.balance,
                                        masked = masked,
                                        style = MaterialTheme.typography.displaySmall.tabular.copy(
                                            fontSize = androidx.compose.ui.unit.TextUnit(25f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            lineHeight = androidx.compose.ui.unit.TextUnit(28f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = colors.onSurface,
                                    )
                                }

                                if (showAdjust) {
                                    var actual by remember { mutableStateOf("") }
                                    com.enwei.ledgerly.ui.components.GlassAlertDialog(
                                        onDismissRequest = { showAdjust = false },
                                        title = { Text(strings.tr("調整餘額", "Adjust balance", "残高を調整")) },
                                        text = {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    strings.tr("輸入銀行或錢包目前顯示的實際餘額，帳面會直接對上，不會產生收支紀錄。", "Enter the real balance; no income/expense entry is created.", "実際の残高を入力してください。収支記録は作成されません。"),
                                                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                                                )
                                                com.enwei.ledgerly.ui.components.AccountFormField(
                                                    label = strings.tr("實際餘額", "Actual balance", "実際の残高"),
                                                    value = actual,
                                                    onValueChange = { v -> actual = v.filter { it.isDigit() || it == '.' || it == '-' } },
                                                    placeholder = "%.0f".format(selectedAcc.balance),
                                                    isDark = ext.isDark,
                                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                                )
                                                actual.toDoubleOrNull()?.let { target ->
                                                    val diff = target - selectedAcc.balance
                                                    Text(
                                                        text = strings.tr(
                                                            "與帳面相差 ${strings.money(diff, signed = true)}",
                                                            "Diff vs book ${strings.money(diff, signed = true)}",
                                                            "帳簿との差 ${strings.money(diff, signed = true)}",
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall.tabular,
                                                        fontWeight = FontWeight.Medium,
                                                        color = if (diff >= 0) accentPrimary else colors.error,
                                                    )
                                                }
                                            }
                                        },
                                        confirmButton = {
                                            androidx.compose.material3.TextButton(
                                                enabled = actual.toDoubleOrNull() != null,
                                                onClick = { actual.toDoubleOrNull()?.let { onAdjustBalance(selectedAcc.id, it) }; showAdjust = false },
                                            ) { Text(strings.tr("調整", "Adjust", "調整")) }
                                        },
                                        dismissButton = { androidx.compose.material3.TextButton(onClick = { showAdjust = false }) { Text(strings.tr("取消", "Cancel", "キャンセル")) } },
                                    )
                                }
                            }

                            // 信用卡：顯示用了多少額度、還能刷多少
                            val limitMinor = selectedAcc.raw.creditLimit
                            if (selectedAcc.raw.type == com.enwei.ledgerly.data.AccountType.CREDIT_CARD && limitMinor > 0) {
                                val limit = com.enwei.ledgerly.core.Money.fromMinor(limitMinor).toDouble()
                                val used = kotlin.math.abs(minOf(selectedAcc.balance, 0.0))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                strings.tr("可用額度", "Available", "利用可能"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurface,
                                            )
                                            SpoilerMoneyText(
                                                amount = limit - used,
                                                masked = masked,
                                                style = MaterialTheme.typography.labelMedium.tabular,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                strings.tr("額度", "Limit", "限度額"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurfaceVariant,
                                            )
                                            SpoilerMoneyText(
                                                amount = limit,
                                                masked = masked,
                                                compact = true,
                                                style = MaterialTheme.typography.labelMedium.tabular,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    androidx.compose.material3.LinearProgressIndicator(
                                        progress = { (used / limit).toFloat().coerceIn(0f, 1f) },
                                        color = accentPrimary,
                                        trackColor = colors.onSurface.copy(alpha = 0.10f),
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                    )
                                }
                            }

                            // 收入 / 支出：和資產、帳本卡片一致的小玻璃格
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple(strings.income, selectedAcc.inflow, accentPrimary),
                                    Triple(strings.expense, -selectedAcc.outflow, colors.error),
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
                                        SpoilerMoneyText(amount = amt, signed = amt > 0, masked = masked,
                                            style = MaterialTheme.typography.titleSmall.tabular, color = colors.onSurface)
                                    }
                                }
                            }

                            if (selectedAcc.sixMonthTrend.isNotEmpty()) {
                                val bars = selectedAcc.sixMonthTrend
                                val maxBar = bars.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                                val curYm = java.time.YearMonth.of(state.selectedYear, state.selectedMonth)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = strings.tr("近 6 個月收支活動", "6-Month Activity", "直近6か月の収支"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        bars.forEachIndexed { idx, value ->
                                            val frac = (value / maxBar).coerceIn(0.16f, 1f)
                                            val monthNum = curYm.minusMonths((bars.lastIndex - idx).toLong()).monthValue
                                            val isLatest = idx == bars.lastIndex
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp),
                                                    contentAlignment = Alignment.BottomCenter,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height((42 * frac).dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(
                                                                when {
                                                                    isLatest -> accentPrimary
                                                                    value <= 0f -> ext.heroCardOnBg.copy(alpha = if (ext.isDark) 0.06f else 0.07f) // 沒有資料：淡淡的軌道
                                                                    else -> colors.onSurface.copy(alpha = 0.28f)
                                                                },
                                                            ),
                                                    )
                                                }
                                                Text(
                                                    text = strings.tr("${monthNum}月", "M$monthNum", "${monthNum}月"),
                                                    style = MaterialTheme.typography.labelSmall.tabular.copy(
                                                        fontSize = androidx.compose.ui.unit.TextUnit(10.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                                                    ),
                                                    fontWeight = if (isLatest) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isLatest) colors.onSurface else colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter Chips
                item {
                    val filterKinds = listOf(
                        "ALL" to strings.allLabel,
                        "EXPENSE" to strings.expense,
                        "INCOME" to strings.income,
                        "TRANSFER" to strings.transfer,
                    )
                    com.enwei.ledgerly.ui.components.ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterKinds, key = { it.first }) { (key, label) ->
                            GlassFilterPill(
                                label = label,
                                selected = filterKind == key,
                                onClick = { filterKind = key },
                            )
                        }
                    }
                }

                if (accTxns.isEmpty()) {
                    item {
                        LedgerlyEmptyState(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            title = strings.noEntriesInPeriod,
                            description = strings.tr("此帳戶目前尚無符合篩選條件的交易紀錄", "No matching records in this account yet", "条件に合う記録はまだありません"),
                            shimmerHint = strings.emptyHomeShimmer,
                        )
                    }
                } else {
                    val groupedAccTxns = accTxns.groupBy { it.dateIso }.entries.sortedByDescending { it.key }
                    itemsIndexed(groupedAccTxns, key = { _, e -> "acc_day_${e.key}" }) { _, (dateIso, dayTxs) ->
                        val dayNet = dayTxs.sumOf { tx ->
                            when {
                                tx.kind == "INCOME" -> tx.amount
                                tx.kind == "TRANSFER" && tx.toAccountOrContact == selectedAcc.name -> tx.amount
                                tx.kind == "TRANSFER" && tx.accountName == selectedAcc.name -> -tx.amount
                                tx.kind == "IOU" && tx.iouAssetIncreases -> tx.amount
                                else -> -tx.amount
                            }
                        }
                        val prettyDate = if (dateIso.length >= 10) {
                            strings.tr(
                                "${dateIso.substring(5, 7).toIntOrNull() ?: dateIso.substring(5, 7)}月${dateIso.substring(8, 10).toIntOrNull() ?: dateIso.substring(8, 10)}日",
                                dateIso,
                                "${dateIso.substring(5, 7).toIntOrNull() ?: dateIso.substring(5, 7)}月${dateIso.substring(8, 10).toIntOrNull() ?: dateIso.substring(8, 10)}日",
                            )
                        } else dateIso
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
                                    dayTxs.forEachIndexed { dIdx, tx ->
                                        TransactionRow(
                                            tx = tx,
                                            masked = masked,
                                            showDateInSubtitle = false,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            onClick = { onEditTransaction(tx) },
                                        )
                                        if (dIdx < dayTxs.lastIndex) {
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

    if (editing && selectedAcc != null) {
        com.enwei.ledgerly.ui.components.AccountEditorModal(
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
