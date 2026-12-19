package com.enwei.ledgerly.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.data.groupOrder
import com.enwei.ledgerly.ui.AddAccountRequest
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.roundToInt

private fun localizedManagerGroupTitle(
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

/**
 * Shared Accounts Management Frosted Sheet used by both Settings and QuickAdd ("全部 -> 管理").
 * Displays a single badge ONLY on the current default account (eliminating per-row "設預設" clutter)
 * and provides smooth ≡ drag-to-reorder plus full AccountEditorModal create/edit/delete support.
 */
@Composable
fun AccountsManagerModal(
    state: LedgerlyUiState,
    onDismiss: () -> Unit,
    onAddAccountFull: (AddAccountRequest) -> Unit,
    onUpdateAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onReorderAccounts: (List<AccountEntity>) -> Unit,
    onSetDefaultAccount: (Long?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val density = LocalDensity.current

    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    var editingAccount by remember { mutableStateOf<UiAccount?>(null) }
    var showCreateAccount by remember { mutableStateOf(false) }

    // Drag-to-reorder state (keeps Compose keys stable while rows glide visually via translationY)
    val rowHeightPx = with(density) { 60.dp.toPx() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOriginIdx by remember { mutableStateOf(-1) }
    var dragTargetIdx by remember { mutableStateOf(-1) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    val activeAccounts = state.accounts.filter { !it.raw.archived }
    val groupedAccounts = remember(activeAccounts, state.settings.accountGroupOrder) {
        state.settings.groupOrder().mapNotNull { type ->
            val items = activeAccounts.filter { it.raw.type == type }
            if (items.isNotEmpty()) type to items else null
        }
    }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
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
                    text = strings.tr("帳戶管理", "Manage Accounts", "口座の管理"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = colors.onSurface,
                )
                Surface(
                    shape = CircleShape,
                    color = accentPrimary,
                    modifier = Modifier.pressableScale(
                        pressedScale = 0.94f,
                        shape = CircleShape,
                        haptic = HapticStyle.NONE,
                        onClick = { showCreateAccount = true },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = accentOnPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = strings.addAccount,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentOnPrimary,
                        )
                    }
                }
            }

            val listScrollState = rememberScrollState()
            val swipeThresholdPx = with(density) { 48.dp.toPx() }
            val maxSwipePx = with(density) { 88.dp.toPx() }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalEdgeFeather(
                        topFade = 10.dp,
                        bottomFade = 38.dp,
                        fadeTop = listScrollState.canScrollBackward,
                        fadeBottom = listScrollState.canScrollForward,
                    )
                    .verticalScroll(listScrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                groupedAccounts.forEach { (accountType, groupItems) ->
                    val groupTitle = localizedManagerGroupTitle(accountType, state.settings, strings)
                    val groupSum = groupItems.sumOf { it.balance }
                    val isDebtGroup = accountType == AccountType.CREDIT_CARD || groupSum < 0.0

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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = groupTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = "${groupItems.size}",
                                    style = MaterialTheme.typography.labelSmall.tabular,
                                    color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                )
                            }
                            SpoilerMoneyText(
                                amount = groupSum,
                                masked = state.settings.privacyMask,
                                style = MaterialTheme.typography.labelMedium.tabular,
                                color = if (isDebtGroup) colors.error else colors.onSurfaceVariant,
                            )
                        }

                        FrostedGlassCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                groupItems.forEachIndexed { idx, acc ->
                                    key(acc.id) {
                                        val isDefault = acc.id == state.settings.defaultAccountId || acc.name == state.defaultAccountName
                                        val isDragging = draggingId == acc.id
                                        val latestIndex by rememberUpdatedState(idx)
                                        val latestList by rememberUpdatedState(groupItems)
                                        val latestIsDefault by rememberUpdatedState(isDefault)
                                        var swipeRightPx by remember { mutableFloatStateOf(0f) }
                                        val animatedSwipePx by animateFloatAsState(
                                            targetValue = swipeRightPx,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "accSwipeX",
                                        )

                                        val siblingShiftPx by animateFloatAsState(
                                            targetValue = when {
                                                draggingId == null || isDragging -> 0f
                                                draggingId !in groupItems.map { it.id } -> 0f
                                                dragOriginIdx in 0 until dragTargetIdx && idx in (dragOriginIdx + 1)..dragTargetIdx -> -rowHeightPx
                                                dragOriginIdx > dragTargetIdx && dragTargetIdx >= 0 && idx in dragTargetIdx until dragOriginIdx -> rowHeightPx
                                                else -> 0f
                                            },
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            label = "accDragShift",
                                        )

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isDragging) 20f else 0f),
                                        ) {
                                            if (animatedSwipePx > 4f) {
                                                Box(
                                                    modifier = Modifier
                                                        .matchParentSize()
                                                        .background(accentPrimary.copy(alpha = if (swipeRightPx >= swipeThresholdPx) 0.24f else 0.12f))
                                                        .padding(horizontal = 16.dp),
                                                    contentAlignment = Alignment.CenterStart,
                                                ) {
                                                    Text(
                                                        text = if (latestIsDefault) (strings.tr("已為預設", "Default", "既定"))
                                                        else strings.tr("設為預設", "Set Default", "既定にする"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentPrimary,
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .graphicsLayer {
                                                        translationX = animatedSwipePx
                                                        translationY = if (isDragging) dragOffsetPx else siblingShiftPx
                                                        scaleX = if (isDragging) 1.02f else 1f
                                                        scaleY = if (isDragging) 1.02f else 1f
                                                    }
                                                    .background(
                                                        if (isDragging) colors.surfaceContainerHigh.copy(alpha = 0.94f) else Color.Transparent,
                                                    )
                                                    .pointerInput(acc.id) {
                                                        detectHorizontalDragGestures(
                                                            onHorizontalDrag = { change, dragAmount ->
                                                                if (draggingId == null) {
                                                                    val next = (swipeRightPx + dragAmount).coerceIn(0f, maxSwipePx)
                                                                    if (next > 2f || swipeRightPx > 0f) {
                                                                        change.consume()
                                                                        swipeRightPx = next
                                                                    }
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                if (swipeRightPx >= swipeThresholdPx && !latestIsDefault) {
                                                                    onSetDefaultAccount(acc.id)
                                                                    haptics.confirm()
                                                                }
                                                                swipeRightPx = 0f
                                                            },
                                                            onDragCancel = { swipeRightPx = 0f },
                                                        )
                                                    }
                                                    .pointerInput(acc.id, accountType) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = {
                                                                haptics.selection()
                                                                draggingId = acc.id
                                                                dragOriginIdx = latestIndex
                                                                dragTargetIdx = latestIndex
                                                                dragOffsetPx = 0f
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                val maxIdx = latestList.lastIndex
                                                                if (maxIdx > 0) {
                                                                    val minOff = -dragOriginIdx * rowHeightPx
                                                                    val maxOff = (maxIdx - dragOriginIdx) * rowHeightPx
                                                                    dragOffsetPx = (dragOffsetPx + dragAmount.y).coerceIn(minOff, maxOff)
                                                                    val deltaSlots = (dragOffsetPx / rowHeightPx).roundToInt()
                                                                    val nextTarget = (dragOriginIdx + deltaSlots).coerceIn(0, maxIdx)
                                                                    if (nextTarget != dragTargetIdx) {
                                                                        dragTargetIdx = nextTarget
                                                                        haptics.selection()
                                                                    }
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                val from = dragOriginIdx
                                                                val to = dragTargetIdx
                                                                val snapshot = latestList
                                                                draggingId = null
                                                                dragOriginIdx = -1
                                                                dragTargetIdx = -1
                                                                dragOffsetPx = 0f
                                                                if (from in snapshot.indices && to in snapshot.indices && from != to) {
                                                                    val mutable = snapshot.toMutableList()
                                                                    val moved = mutable.removeAt(from)
                                                                    mutable.add(to, moved)
                                                                    val merged = groupedAccounts.flatMap { (t, items) ->
                                                                        if (t == accountType) mutable else items
                                                                    }
                                                                    onReorderAccounts(merged.mapIndexed { idxPos, a -> a.raw.copy(sortOrder = idxPos) })
                                                                    haptics.confirm()
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                draggingId = null
                                                                dragOriginIdx = -1
                                                                dragTargetIdx = -1
                                                                dragOffsetPx = 0f
                                                            },
                                                        )
                                                    }
                                                    .clickable { editingAccount = acc }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                                        tint = accentPrimary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        FitText(
                                                            text = acc.name,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.onSurface,
                                                            modifier = Modifier.weight(1f, fill = false),
                                                        )
                                                        if (isDefault) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = accentPrimary.copy(alpha = 0.16f),
                                                            ) {
                                                                Text(
                                                                    text = strings.tr("預設", "Default", "既定"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = accentPrimary,
                                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    SpoilerMoneyText(
                                                        amount = acc.balance,
                                                        masked = state.settings.privacyMask,
                                                        style = MaterialTheme.typography.bodySmall.tabular,
                                                        color = if (acc.balance < 0.0 || accountType == AccountType.CREDIT_CARD) {
                                                            colors.error
                                                        } else {
                                                            colors.onSurfaceVariant
                                                        },
                                                    )
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                if (!isDefault) {
                                                                    onSetDefaultAccount(acc.id)
                                                                    haptics.confirm()
                                                                }
                                                            },
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                            contentDescription = strings.tr("設為預設帳戶", "Set as default account", "既定口座に設定"),
                                                            tint = if (isDefault) accentPrimary else colors.onSurfaceVariant.copy(alpha = 0.50f),
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Rounded.DragHandle,
                                                        contentDescription = null,
                                                        tint = if (isDragging) accentPrimary else colors.onSurfaceVariant.copy(alpha = 0.55f),
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (idx < groupItems.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 42.dp, end = 14.dp),
                                                thickness = 0.5.dp,
                                                color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.48f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showCreateAccount || editingAccount != null) {
        AccountEditorModal(
            state = state,
            initialAccount = editingAccount,
            onDismiss = {
                showCreateAccount = false
                editingAccount = null
            },
            onAddAccount = onAddAccountFull,
            onUpdateAccount = { updatedEntity, setDefault ->
                onUpdateAccount(updatedEntity)
                if (setDefault) {
                    onSetDefaultAccount(updatedEntity.id)
                } else if (state.settings.defaultAccountId == updatedEntity.id) {
                    onSetDefaultAccount(null)
                }
            },
            onDeleteAccount = onDeleteAccount,
        )
    }
}
