package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.moreBelowCue
import com.enwei.ledgerly.ui.components.sheetListMaxHeight
import androidx.compose.foundation.combinedClickable

import com.enwei.ledgerly.ui.components.FitText
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.R
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiPendingLog
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular

@Composable
fun PendingReviewScreen(
    state: LedgerlyUiState,
    onConfirmItem: (UiPendingLog) -> Unit,
    onDismissItem: (UiPendingLog) -> Unit,
    onMarkPromo: (UiPendingLog) -> Unit = {},
    onConfirmAll: () -> Unit,
    onConfirmIds: (List<Long>) -> Unit = {},
    onDismissIds: (List<Long>) -> Unit = {},
    onEditItem: (UiPendingLog) -> Unit,
    onAssignAccount: (txnId: Long, accountId: Long) -> Unit = { _, _ -> },
    onUpdateSettings: ((com.enwei.ledgerly.data.AppSettings) -> com.enwei.ledgerly.data.AppSettings) -> Unit = {},
    onApplyFriendShare: (Friends.Share, Long?, Long?) -> Unit = { _, _, _ -> },
    onSkipFriendShare: (Friends.Share) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val haptics = LocalLedgerlyHaptics.current
    var sourceFilter by remember { mutableStateOf("all") }
    // 多選：長按一張卡片進入，之後點卡片切換選取，下方換成「略過所選／確認所選」
    val picked = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    val picking = picked.isNotEmpty()
    if (picking) androidx.activity.compose.BackHandler { picked.clear() }
    val selectedShareAccountIds = remember { androidx.compose.runtime.mutableStateMapOf<String, Long>() }
    val shareMerge = remember { androidx.compose.runtime.mutableStateMapOf<String, Long>() }
    var expandedAccTxnId by remember { mutableStateOf<Long?>(null) }
    var showNotifManager by remember { mutableStateOf(false) }
    val activeAccounts = remember(state.accounts) { state.accounts.filter { !it.raw.archived } }
    if (com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT && showNotifManager) {
        com.enwei.ledgerly.ui.components.NotifManageSheet(
            state = state,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showNotifManager = false },
        )
    }
    val notifListenerGranted = remember(context, showNotifManager) {
        com.enwei.ledgerly.notify.TxnNotificationListener.isEnabled(context)
    }

    val filtered = remember(state.pendingLogs, sourceFilter) {
        when (sourceFilter) {
            "card" -> state.pendingLogs.filter { it.source == "card" }
            "epay" -> state.pendingLogs.filter { it.source == "epay" }
            "splits" -> emptyList()
            else -> state.pendingLogs
        }
    }
    val visibleShares = remember(state.friendInbox, sourceFilter) {
        when (sourceFilter) {
            "all", "splits" -> state.friendInbox
            else -> emptyList()
        }
    }
    val hasAnyQueueItem = filtered.isNotEmpty() || visibleShares.isNotEmpty()

    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.62f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    SheetScaffold(
        title = strings.reviewTitle,
        backdropTitle = stringResource(R.string.app_name),
        backdropMetricLabel = strings.monthlyBalance,
        backdropMetricValue = strings.money(state.monthlyBalance, signed = true, masked = state.settings.privacyMask),
        backdropBadge = state.selectedPeriodLabel,
        backLabel = strings.backToLedger,
        isLeftHandMode = state.settings.leftHanded,
        onClose = onClose,
        heightFraction = 0.86f,
        wrapContentHeight = true,
        headerExtra = {
            Surface(
                shape = CircleShape,
                color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
            ) {
                Text(
                    text = "${state.pendingUnconfirmedCount} ${strings.pendingUnit}",
                    style = MaterialTheme.typography.labelMedium.tabular,
                    fontWeight = FontWeight.SemiBold,
                    color = accentPrimary,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                )
            }
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Compact status pill when permission active (preserves screen real estate); full card only when permission needed
            if (notifListenerGranted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(glassCardTint)
                        .border(0.6.dp, Color.White.copy(alpha = glassBorderAlpha), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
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
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = accentPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        // 本月真的由通知／錢包畫面自動記下的筆數
                        val autoCount = state.monthTransactions.count { it.raw.source == com.enwei.ledgerly.data.TxnSource.NOTIFICATION || it.raw.source == com.enwei.ledgerly.data.TxnSource.SCREEN }
                        FitText(
                            text = strings.tr("自動記帳  本月記了 $autoCount 筆", "Auto-Log  $autoCount this month", "自動記録  今月 $autoCount 件"),
                            style = MaterialTheme.typography.labelMedium.tabular,
                            color = colors.onSurface,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        border = BorderStroke(0.6.dp, accentPrimary.copy(alpha = 0.36f)),
                        modifier = Modifier.pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = HapticStyle.TOGGLE,
                            onClick = { showNotifManager = true },
                        ),
                    ) {
                        Text(
                            text = strings.tr("管理 ▸", "Manage ▸", "管理 ▸"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            } else if (com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT && hasAnyQueueItem) {
                // 清單是空的時候，下面的空白畫面已經有同一顆按鈕
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tint = glassCardTint,
                    blurRadius = 18.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.tr("通知自動記帳尚未開啟", "Auto-Log Disabled", "通知の自動記録はオフです"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = strings.tr("開啟權限以自動辨識消費", "Enable to auto-detect alerts", "許可すると自動で認識します"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary,
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = {
                                    com.enwei.ledgerly.notify.TxnNotificationListener.openSettings(context)
                                },
                            ),
                        ) {
                            Text(
                                text = strings.tr("開啟權限", "Grant", "許可する"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ext.isDark) ext.brandForest else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Sliding Glass Segmented Source Tabs
            val epayLabel = strings.tr("電子支付", "E-Pay", "電子マネー")
            val sharedBase = strings.tr("共用帳", "Shared", "共有")
            val sharedTabLabel = if (state.friendInbox.isNotEmpty()) "$sharedBase (${state.friendInbox.size})" else sharedBase
            val filterTabs = remember(state.pendingUnconfirmedCount, state.friendInbox.size, strings.allLabel, strings.cards, epayLabel, sharedTabLabel) {
                listOf(
                    "all" to if (state.pendingUnconfirmedCount > 0) "${strings.allLabel} (${state.pendingUnconfirmedCount})" else strings.allLabel,
                    "card" to strings.cards,
                    "epay" to epayLabel,
                    "splits" to sharedTabLabel,
                ).filter { com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT || (it.first != "card" && it.first != "epay") } // 刷卡、支付來自通知
            }
            val selectedTabIndex = filterTabs.indexOfFirst { it.first == sourceFilter }.coerceAtLeast(0)
            LiquidGlassSurface(
                shape = CircleShape,
                tint = glassPillTint,
                blurRadius = 14.dp,
                borderHighlightAlpha = glassBorderAlpha,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp),
                ) {
                    val slotWidth = maxWidth / filterTabs.size
                    val indicatorOffset by animateDpAsState(
                        targetValue = slotWidth * selectedTabIndex,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
                        label = "review_tab_slide",
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (ext.isDark) colors.surfaceContainerHigh else Color.White),
                    )
                    val reviewFocus = androidx.compose.ui.platform.LocalFocusManager.current
                    val reviewKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
                    Row(modifier = Modifier.fillMaxSize()) {
                        filterTabs.forEach { (key, label) ->
                            val selected = sourceFilter == key
                            val fg by animateColorAsState(
                                targetValue = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                label = "review_tab_fg_$key",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pressableScale(
                                        pressedScale = 0.96f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.NONE,
                                        onClick = {
                                            reviewFocus.clearFocus(force = true)
                                            reviewKeyboard?.hide()
                                            sourceFilter = key
                                        },
                                    )
                                    .testTag("review_filter_$key"),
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

            // Scrollable Queue (only apply top feather gradient mask when scrollable cards exist, never darken empty card border)
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .then(
                        if (hasAnyQueueItem) {
                            Modifier
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    val featherPx = 14.dp.toPx()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            1f to Color.Black,
                                            startY = 0f,
                                            endY = featherPx,
                                        ),
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, featherPx),
                                        blendMode = BlendMode.DstIn,
                                    )
                                }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val reviewListState = rememberLazyListState()
                LazyColumn(
                    state = reviewListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = sheetListMaxHeight())
                        .verticalScrollbar(reviewListState)
                        .moreBelowCue { reviewListState.canScrollForward },
                    contentPadding = PaddingValues(top = if (!hasAnyQueueItem) 0.dp else 6.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!hasAnyQueueItem) {
                        item {
                            LedgerlyEmptyState(
                                icon = Icons.Rounded.NotificationsActive,
                                title = if (notifListenerGranted) {
                                    strings.tr("自動記帳待命中", "Auto-Log Standing By", "自動記録 待機中")
                                } else if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) {
                                    strings.tr("目前沒有待確認的項目", "Nothing waiting for review", "確認待ちの項目はありません")
                                } else {
                                    strings.emptyReviewTitle
                                },
                                description = if (notifListenerGranted) {
                                    strings.tr("銀行與支付通知會自動辨識並顯示於此", "Bank & e-pay alerts appear here automatically.", "銀行や電子決済の通知が自動で表示されます。")
                                } else if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) {
                                    strings.tr("好友傳來的分帳與還款會顯示於此", "Splits and repayments from friends appear here.", "友達からの割り勘や返済がここに表示されます。")
                                } else {
                                    strings.emptyReviewDesc
                                },
                                shimmerHint = if (notifListenerGranted) {
                                    strings.tr("等待新交易通知…", "Waiting for new alerts…", "新しい通知を待機中…")
                                } else if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) {
                                    strings.tr("全部處理完了", "All caught up", "すべて完了")
                                } else {
                                    strings.emptyReviewShimmer
                                },
                                actionLabel = if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT || notifListenerGranted) null else strings.openNotifAccess,
                                onAction = if (!com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT || notifListenerGranted) null else {
                                    {
                                        com.enwei.ledgerly.notify.TxnNotificationListener.openSettings(context)
                                    }
                                },
                            )
                        }
                    } else {
                        items(visibleShares, key = { "share_${it.id}" }) { share ->
                            val myUid = Cloud.user.value?.uid.orEmpty()
                            val needsAcc = remember(share) { Friends.needsAccount(share) }
                            val chosenAccId = selectedShareAccountIds[share.id]
                                ?: state.settings.defaultAccountId
                                ?: state.cashAndBankAccounts.firstOrNull()?.id
                            val shareAmount = when {
                                share.kind == "SETTLE" -> Money.toDouble(share.total)
                                share.payer == myUid -> Money.toDouble(share.total)
                                else -> Money.toDouble(share.parts[myUid] ?: share.total)
                            }
                            val isCredit = share.kind == "SETTLE" && share.to == myUid
                            // 自己可能已經先記過同一筆：列出來讓使用者決定要不要併入，不自動改掉原本的紀錄
                            val sameTxns by androidx.compose.runtime.produceState(emptyList<com.enwei.ledgerly.data.TxnEntity>(), share) {
                                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { Friends.candidates(share) }.getOrDefault(emptyList()) }
                            }
                            val mergeId = shareMerge[share.id]?.takeIf { it > 0 }
                                ?: if (share.id in shareMerge) null else sameTxns.firstOrNull { Friends.looksSame(share, it) }?.id

                            LiquidGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .testTag("pending_share_${share.id}"),
                                shape = RoundedCornerShape(20.dp),
                                tint = glassCardTint,
                                blurRadius = 16.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = 3.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        FitText(
                                            text = share.title.ifBlank { strings.tr("共用帳", "Shared Split", "共有の割り勘") },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                        )
                                        SpoilerMoneyText(
                                            amount = if (isCredit) shareAmount else -shareAmount,
                                            signed = isCredit,
                                            masked = state.settings.privacyMask,
                                            style = MaterialTheme.typography.titleMedium.tabular.copy(fontSize = 17.sp),
                                            color = if (isCredit) ext.success else colors.error,
                                        )
                                    }

                                    val shareSub = if (share.note.isNotBlank() && share.note != share.title) {
                                        "${Friends.describe(share)}\n${share.note}"
                                    } else {
                                        Friends.describe(share)
                                    }
                                    Text(
                                        text = shareSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )

                                    if (sameTxns.isNotEmpty()) {
                                        com.enwei.ledgerly.ui.components.ScrollHintRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(end = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            item(key = "share_new_${share.id}") {
                                                GlassFilterPill(
                                                    label = strings.tr("另外記一筆", "Add as new", "新しく追加"),
                                                    selected = mergeId == null,
                                                    onClick = {
                                                        haptics.selection()
                                                        shareMerge[share.id] = 0L
                                                    },
                                                )
                                            }
                                            items(sameTxns, key = { "share_merge_${share.id}_${it.id}" }) { t ->
                                                val label = com.enwei.ledgerly.data.TxnLabels.merchantOf(t) ?: strings.tr("已記的一筆", "Existing entry", "記録済み")
                                                GlassFilterPill(
                                                    label = strings.tr("併入「$label」", "Merge into “$label”", "「$label」にまとめる"),
                                                    selected = mergeId == t.id,
                                                    onClick = {
                                                        haptics.selection()
                                                        shareMerge[share.id] = t.id
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    if (needsAcc && mergeId == null && state.cashAndBankAccounts.isNotEmpty()) {
                                        com.enwei.ledgerly.ui.components.ScrollHintRow(
                                            modifier = Modifier
                                                .fillMaxWidth(),
                                            contentPadding = PaddingValues(end = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            items(state.cashAndBankAccounts, key = { "share_acc_${share.id}_${it.id}" }) { acc ->
                                                GlassFilterPill(
                                                    label = acc.name,
                                                    selected = chosenAccId == acc.id,
                                                    onClick = {
                                                        haptics.selection()
                                                        selectedShareAccountIds[share.id] = acc.id
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f, fill = false),
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                            ) {
                                                Text(
                                                    text = strings.tr("共用帳", "Shared", "共有"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = accentPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                            FitText(
                                                text = share.nameOf(share.createdBy),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            SlimActionPill(
                                                onClick = {
                                                    haptics.selection()
                                                    onSkipFriendShare(share)
                                                },
                                                containerColor = glassPillTint,
                                                horizontalPadding = 12.dp,
                                                verticalPadding = 7.dp,
                                            ) {
                                                Text(
                                                    text = strings.tr("略過", "Skip", "スキップ"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            SlimActionPill(
                                                onClick = {
                                                    haptics.confirm()
                                                    onApplyFriendShare(share, chosenAccId, mergeId)
                                                },
                                                containerColor = accentPrimary,
                                                horizontalPadding = 14.dp,
                                                verticalPadding = 7.dp,
                                            ) {
                                                Text(
                                                    text = if (share.goneFor(myUid)) (strings.tr("同步刪除", "Sync Delete", "同期して削除")) else if (Friends.linkedTxn(share) != null) (strings.tr("更新帳本", "Update", "更新する")) else (strings.tr("加入帳本", "Confirm", "家計簿に追加")),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accentOnPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(filtered, key = { it.id }) { item ->
                            val isPicked = item.id in picked
                            @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .clip(RoundedCornerShape(20.dp))
                                    .combinedClickable(
                                        onClick = { if (picking) { haptics.selection(); if (isPicked) picked.remove(item.id) else picked.add(item.id) } },
                                        onLongClick = { haptics.confirm(); if (!isPicked) picked.add(item.id) },
                                    )
                                    .testTag("pending_card_${item.id}"),
                                shape = RoundedCornerShape(20.dp),
                                tint = if (isPicked) accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f) else glassCardTint,
                                borderOverride = if (isPicked) androidx.compose.foundation.BorderStroke(1.5.dp, accentPrimary) else null,
                                blurRadius = 16.dp,
                                borderHighlightAlpha = glassBorderAlpha,
                                shadowElevation = 3.dp,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            FitText(
                                                text = com.enwei.ledgerly.ui.components.movementText(item.merchant, strings),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSurface,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "${item.categorySub}  ${item.timeAgo}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                                if (item.needsReview) {
                                                    Text(
                                                        text = strings.tr("待確認", "Review", "確認待ち"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ext.warning,
                                                    )
                                                }
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            SpoilerMoneyText(
                                                amount = -item.amount,
                                                masked = state.settings.privacyMask,
                                                style = MaterialTheme.typography.titleMedium.tabular.copy(fontSize = 17.sp),
                                                color = colors.error,
                                            )
                                            val missingAcc = item.raw.accountId == null
                                            val accPillText = if (missingAcc) {
                                                strings.tr("選帳戶", "Account", "口座選択")
                                            } else {
                                                item.accountName
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = if (missingAcc) {
                                                    ext.warning.copy(alpha = if (ext.isDark) 0.18f else 0.14f)
                                                } else {
                                                    glassPillTint
                                                },
                                                border = BorderStroke(
                                                    0.6.dp,
                                                    if (missingAcc) ext.warning.copy(alpha = 0.45f) else colors.outlineVariant.copy(alpha = 0.35f),
                                                ),
                                                modifier = Modifier.pressableScale(
                                                    pressedScale = 0.94f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.TOGGLE,
                                                    onClick = {
                                                        expandedAccTxnId = if (expandedAccTxnId == item.id) null else item.id
                                                    },
                                                ),
                                            ) {
                                                Text(
                                                    text = "$accPillText ▾",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (missingAcc) ext.warning else colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (expandedAccTxnId == item.id && activeAccounts.isNotEmpty()) {
                                        com.enwei.ledgerly.ui.components.ScrollHintRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(end = 24.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            items(activeAccounts, key = { "pending_acc_${item.id}_${it.id}" }) { acc ->
                                                GlassFilterPill(
                                                    label = acc.name,
                                                    selected = item.raw.accountId == acc.id,
                                                    onClick = {
                                                        haptics.selection()
                                                        onAssignAccount(item.id, acc.id)
                                                        expandedAccTxnId = null
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (state.settings.leftHanded) Arrangement.Start else Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        // 通知來的才有原文可學：記住這個 App 的廣告關鍵詞，之後同類推播不再記帳
                                        if (item.raw.source == com.enwei.ledgerly.data.TxnSource.NOTIFICATION) {
                                            SlimActionPill(
                                                onClick = { haptics.tap(); onMarkPromo(item) },
                                                containerColor = glassPillTint,
                                                horizontalPadding = 12.dp,
                                                verticalPadding = 7.dp,
                                            ) {
                                                Text(
                                                    text = strings.tr("是廣告", "Ad", "広告"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        SlimActionPill(
                                            onClick = { onDismissItem(item) },
                                            containerColor = glassPillTint,
                                            horizontalPadding = 12.dp,
                                            verticalPadding = 7.dp,
                                        ) {
                                            Text(
                                                text = strings.dismiss,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        SlimActionPill(
                                            onClick = { onEditItem(item) },
                                            containerColor = glassPillTint,
                                            border = BorderStroke(0.6.dp, colors.outlineVariant.copy(alpha = 0.45f)),
                                            horizontalPadding = 14.dp,
                                            verticalPadding = 7.dp,
                                            modifier = Modifier.testTag("pending_edit_${item.id}"),
                                        ) {
                                            Text(
                                                text = strings.edit,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurface,
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        SlimActionPill(
                                            onClick = {
                                                haptics.confirm()
                                                onConfirmItem(item)
                                            },
                                            containerColor = accentPrimary,
                                            horizontalPadding = 16.dp,
                                            verticalPadding = 7.dp,
                                            modifier = Modifier.testTag("pending_confirm_${item.id}"),
                                        ) {
                                            Text(
                                                text = strings.confirm,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentOnPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (picking) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { haptics.tap(); onDismissIds(picked.toList()); picked.clear() },
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text(strings.tr("略過所選", "Skip selected", "選択をスキップ"), color = colors.onSurface) }
                    androidx.compose.material3.Button(
                        onClick = { haptics.confirm(); onConfirmIds(picked.toList()); picked.clear() },
                        shape = CircleShape,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = accentPrimary),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("${strings.tr("確認所選", "Confirm", "確認")} (${picked.size})", fontWeight = FontWeight.SemiBold) }
                }
            } else if (filtered.isNotEmpty()) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    tint = glassCardTint,
                    blurRadius = 16.dp,
                    borderHighlightAlpha = glassBorderAlpha,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .height(48.dp)
                        .pressableScale(
                            pressedScale = 0.96f,
                            shape = CircleShape,
                            haptic = HapticStyle.CONFIRM,
                            onClick = onConfirmAll,
                        )
                        .testTag("confirm_all_pending_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = strings.confirmAll,
                            tint = accentPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.confirmAll} (${state.pendingUnconfirmedCount})",
                            style = MaterialTheme.typography.labelLarge.tabular,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}
