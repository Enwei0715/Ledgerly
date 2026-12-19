package com.enwei.ledgerly.ui.components

import androidx.compose.material.icons.rounded.Check

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.border

import androidx.compose.foundation.background

import androidx.compose.ui.draw.clip

import androidx.compose.foundation.combinedClickable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.ui.UiTransaction
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular

/** 交易列的預設點擊：開啟編輯。由 MainActivity 提供 */
val LocalEditTxn = androidx.compose.runtime.staticCompositionLocalOf<((UiTransaction) -> Unit)?> { null }

@Composable
fun TransactionRow(
    tx: UiTransaction,
    masked: Boolean = false,
    showDateInSubtitle: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** 長按進入多選；[selected] 不是 null 時代表正在多選，左邊圖示換成勾選圈 */
    onLongClick: (() -> Unit)? = null,
    selected: Boolean? = null,
) {
    val editTxn = LocalEditTxn.current
    @Suppress("NAME_SHADOWING")
    val onClick = onClick ?: editTxn?.let { f -> { f(tx) } }
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent

    val isIncome = tx.kind == "INCOME"
    val isTransfer = tx.kind == "TRANSFER"
    val isIou = tx.kind == "IOU"

    val iconTint = colors.secondary
    val amtColor = when {
        isIncome -> ext.success
        isTransfer -> colors.onSurfaceVariant
        isIou && tx.iouAssetIncreases -> if (ext.isDark) ext.brandLime else ext.success
        else -> colors.error
    }
    val signedAmt = when {
        isIncome -> tx.amount
        isTransfer -> tx.amount
        isIou && tx.iouAssetIncreases -> tx.amount
        else -> -tx.amount
    }
    val showSigned = isIncome || (isIou && tx.iouAssetIncreases)
    val pillBg = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerHigh.copy(alpha = 0.80f)
    val pillFg = colors.onSurfaceVariant

    val rightSub = when {
        (isTransfer || isIou) && tx.toAccountOrContact.isNotBlank() ->
            "${tx.accountName.substringBefore(" ")} → ${tx.toAccountOrContact.substringBefore(" ")}"
        else -> tx.accountName
    }

    val rowMod = if (onClick != null && onLongClick != null) {
        @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 6.dp, horizontal = 2.dp)
    } else if (onClick != null) {
        modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(14.dp),
                haptic = HapticStyle.NONE,
                onClick = onClick,
            )
            .padding(vertical = 6.dp, horizontal = 2.dp)
    } else {
        modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    }

    Row(
        modifier = rowMod,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected != null) {
                val accent = if (ext.isDark) ext.brandLime else ext.brandForest
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (selected) accent else Color.Transparent)
                        .border(1.5.dp, if (selected) accent else colors.outline.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (ext.isDark) ext.brandForest else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else Surface(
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
                        imageVector = iconForKey(tx.iconKey),
                        contentDescription = tx.categorySub,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FitText(
                    text = tx.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                val splitBadgeText = when (tx.splitTagKind) {
                    "FRIEND_PAID" -> if (tx.splitTagActor.isNotBlank()) {
                        strings.tr("${tx.splitTagActor}先付", "${tx.splitTagActor} paid", "${tx.splitTagActor}立替")
                    } else {
                        strings.tr("對方先付", "Friend paid", "相手立替")
                    }
                    "ADVANCE" -> strings.tr("代墊", "Advanced", "立替")
                    "COLLECT_SPLIT" -> strings.tr("代收", "Collected", "立替回収")
                    "SPLIT" -> strings.tr("分帳", "Split", "割り勘")
                    else -> ""
                }
                val showCatPill = tx.categorySub.isNotBlank() && tx.categorySub.trim() != tx.title.trim()
                val showSplitBadge = splitBadgeText.isNotBlank() && splitBadgeText != tx.categorySub.trim()
                val hasMetaLine = showCatPill || showSplitBadge || showDateInSubtitle || tx.note.isNotBlank()
                if (hasMetaLine) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showCatPill) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = pillBg,
                            ) {
                                Text(
                                    text = tx.categorySub,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = pillFg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        if (showSplitBadge) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.primary.copy(alpha = if (ext.isDark) 0.16f else 0.11f),
                            ) {
                                Text(
                                    text = splitBadgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = colors.primary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                        if (showDateInSubtitle) {
                            Text(
                                text = tx.dateIso.substring(5).replace("-", "/"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp).tabular,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else if (tx.note.isNotBlank()) {
                            FitText(
                                text = tx.note,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SpoilerMoneyText(
                amount = signedAmt,
                signed = showSigned,
                masked = masked,
                style = MaterialTheme.typography.bodyMedium.tabular.copy(fontSize = 14.5.sp),
                color = amtColor,
            )
            Text(
                text = rightSub,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
