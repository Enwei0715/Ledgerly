package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.enwei.ledgerly.ui.UiFriendSummary
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.abs

/**
 * Shared Frosted Split / Friend Manager Modal (used across Settings, Split Ledger, and QuickAdd IOU).
 */
@Composable
fun SplitManagerModal(
    friends: List<UiFriendSummary>,
    onAddFriend: (String) -> Unit,
    onRenameFriend: (accountId: Long, newName: String) -> Unit,
    onDeleteFriend: (accountId: Long) -> Unit,
    onOpenCloudFriends: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f

    var newNameInput by remember { mutableStateOf("") }
    var renamingFriend by remember { mutableStateOf<UiFriendSummary?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deletingFriend by remember { mutableStateOf<UiFriendSummary?>(null) }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isZh) "分帳對象管理" else "Split Friends Manager",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface,
                    )
                }
                if (onOpenCloudFriends != null) {
                    Surface(
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = glassBorderAlpha)),
                        modifier = Modifier.pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = HapticStyle.LIGHT_IMPACT,
                            onClick = onOpenCloudFriends,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (isZh) "雲端 / QR" else "Cloud / QR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }

            // Inline Add Friend / Contact row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = glassPillTint,
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = glassBorderAlpha)),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (newNameInput.isEmpty()) {
                            Text(
                                text = if (isZh) "輸入新增好友／往來對象名稱…" else "New friend or contact name…",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = newNameInput,
                            onValueChange = { newNameInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(accentPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                val canAdd = newNameInput.trim().isNotEmpty()
                Surface(
                    shape = CircleShape,
                    color = if (canAdd) accentPrimary else glassPillTint,
                    border = if (canAdd) null else BorderStroke(0.75.dp, Color.White.copy(alpha = glassBorderAlpha)),
                    modifier = Modifier
                        .height(44.dp)
                        .pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = if (canAdd) HapticStyle.CONFIRM else HapticStyle.NONE,
                            onClick = {
                                val clean = newNameInput.trim()
                                if (clean.isNotEmpty()) {
                                    onAddFriend(clean)
                                    newNameInput = ""
                                }
                            },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (canAdd) accentOnPrimary else colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isZh) "新增" else "Add",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canAdd) accentOnPrimary else colors.onSurfaceVariant,
                        )
                    }
                }
            }

            if (friends.isEmpty()) {
                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isZh) {
                            "目前還沒有分帳或往來對象。可在上方輸入名稱新增，或透過雲端好友代碼配對。"
                        } else {
                            "No split friends yet. Add one above or connect via Cloud Friend Code."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(friends, key = { _, f -> "split_mgr_${f.accountId}" }) { idx, f ->
                            val bal = f.netSigned
                            val settled = abs(bal) < 1.0
                            val statusText = when {
                                settled -> if (isZh) "已結清" else "Settled"
                                bal > 0 -> "${if (isZh) "應收" else "Owed"} ${strings.money(bal, signed = false)}"
                                else -> "${if (isZh) "應付" else "Owe"} ${strings.money(abs(bal), signed = false)}"
                            }
                            val statusColor = when {
                                settled -> colors.onSurfaceVariant
                                bal > 0 -> ext.success
                                else -> colors.error
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = f.initials,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentPrimary,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        Text(
                                            text = f.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall.tabular,
                                            color = statusColor,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            renameDraft = f.name
                                            renamingFriend = f
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (isZh) "重新命名" else "Rename",
                                            tint = colors.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            deletingFriend = f
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = if (isZh) "刪除" else "Delete",
                                            tint = colors.error,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                            }
                            if (idx < friends.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    thickness = 0.6.dp,
                                    color = colors.outlineVariant.copy(alpha = 0.35f),
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isZh) "完成" else "Done", color = colors.onSurface)
            }
            Spacer(Modifier.height(6.dp))
        }

        renamingFriend?.let { target ->
            GlassAlertDialog(
                onDismissRequest = { renamingFriend = null },
                title = { Text(if (isZh) "修改對象名稱" else "Rename Contact") },
                text = {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        label = { Text(if (isZh) "對象名稱" else "Contact Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                dismissButton = {
                    TextButton(onClick = { renamingFriend = null }) {
                        Text(if (isZh) "取消" else "Cancel")
                    }
                },
                confirmButton = {
                    Button(
                        enabled = renameDraft.trim().isNotEmpty(),
                        onClick = {
                            onRenameFriend(target.accountId, renameDraft.trim())
                            haptics.confirm()
                            renamingFriend = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = accentOnPrimary,
                        ),
                    ) {
                        Text(strings.saveLabel)
                    }
                },
            )
        }

        deletingFriend?.let { target ->
            GlassAlertDialog(
                onDismissRequest = { deletingFriend = null },
                title = { Text(if (isZh) "確認刪除對象？" else "Delete Split Contact?") },
                text = {
                    Text(
                        text = if (isZh) {
                            "確定要刪除「${target.name}」嗎？歷史交易明細仍會保留，並解除對象連結。"
                        } else {
                            "Remove \"${target.name}\"? Historical transactions will be kept unlinked."
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                },
                dismissButton = {
                    TextButton(onClick = { deletingFriend = null }) {
                        Text(if (isZh) "取消" else "Cancel")
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptics.warning()
                            onDeleteFriend(target.accountId)
                            deletingFriend = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.error,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(if (isZh) "確認刪除" else "Delete", fontWeight = FontWeight.SemiBold)
                    }
                },
            )
        }
    }
}
