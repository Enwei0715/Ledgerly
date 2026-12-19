package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonOutline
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.enwei.ledgerly.data.Friends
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

private fun singleAvatarChar(name: String): String =
    name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

/**
 * Shared Frosted Split / Friend Manager Modal (used across Settings, Split Ledger, and QuickAdd).
 * Clearly separates auto-synced Cloud App Friends (direct use/rename or link) from local offline contacts.
 */
@Composable
fun SplitManagerModal(
    friends: List<UiFriendSummary>,
    onAddFriend: (String) -> Unit,
    onRenameFriend: (accountId: Long, newName: String) -> Unit,
    onDeleteFriend: (accountId: Long) -> Unit,
    onOpenCloudFriends: (() -> Unit)? = null,
    cloudFriends: List<Friends.Friend> = emptyList(),
    onUseCloudFriend: (Friends.Friend, String) -> Unit = { _, _ -> },
    onLinkCloudFriend: (Friends.Friend, Long) -> Unit = { _, _ -> },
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
    var linkTick by remember { mutableIntStateOf(0) }
    var usingCloudFriend by remember { mutableStateOf<Friends.Friend?>(null) }
    var cloudDirectNameDraft by remember { mutableStateOf("") }
    var linkingCloudFriend by remember { mutableStateOf<Friends.Friend?>(null) }

    val acceptedCloud = remember(cloudFriends) { cloudFriends.filter { it.accepted } }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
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
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = accentPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    FitText(
                        text = if (isZh) "分帳對象管理" else "Split Friends",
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
                                text = if (isZh) "QR / 代碼" else "QR / Code",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }

            if (acceptedCloud.isNotEmpty()) {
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
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = null,
                            tint = accentPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isZh) "App 好友" else "App Friends",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                        )
                    }
                    Text(
                        text = if (isZh) "自動同步" else "Auto Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 172.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(acceptedCloud, key = { _, cf -> "cf_${cf.uid}_$linkTick" }) { idx, cf ->
                            val linkedId = remember(cf.uid, linkTick) { Friends.personOf(cf.uid) }
                            val linkedAcc = remember(friends, linkedId) {
                                friends.firstOrNull { it.accountId == linkedId }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = singleAvatarChar(cf.name),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentPrimary,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cf.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (linkedAcc != null) {
                                                if (isZh) "同步：${linkedAcc.name}" else "Synced: ${linkedAcc.name}"
                                            } else {
                                                if (isZh) "未綁定" else "Unlinked"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (linkedAcc != null) accentPrimary else colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (linkedAcc == null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = accentPrimary,
                                            modifier = Modifier.pressableScale(
                                                pressedScale = 0.94f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.LIGHT_IMPACT,
                                                onClick = {
                                                    cloudDirectNameDraft = cf.name
                                                    usingCloudFriend = cf
                                                },
                                            ),
                                        ) {
                                            Text(
                                                text = if (isZh) "直接使用" else "Use",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentOnPrimary,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    if (friends.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = glassPillTint,
                                            border = BorderStroke(0.7.dp, Color.White.copy(alpha = glassBorderAlpha)),
                                            modifier = Modifier.pressableScale(
                                                pressedScale = 0.94f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.LIGHT_IMPACT,
                                                onClick = { linkingCloudFriend = cf },
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Link,
                                                    contentDescription = null,
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = if (linkedAcc == null) (if (isZh) "連結" else "Link") else (if (isZh) "變更" else "Change"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < acceptedCloud.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    thickness = 0.5.dp,
                                    color = colors.outlineVariant.copy(alpha = 0.30f),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = if (isZh) "本地對象" else "Local Contacts",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                )
            }

            // Inline Add Local Friend / Contact row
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
                        .height(42.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (newNameInput.isEmpty()) {
                            Text(
                                text = if (isZh) "新增對象名稱" else "New contact name",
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
                        .height(42.dp)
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = if (isZh) "尚無本地對象" else "No Local Contacts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = if (isZh) "輸入名稱即可新增" else "Enter a name above to add",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            } else {
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (acceptedCloud.isNotEmpty()) 220.dp else 330.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(friends, key = { _, f -> "split_mgr_${f.accountId}_$linkTick" }) { idx, f ->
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
                            val isCloudLinked = remember(f.accountId, linkTick) { Friends.uidOf(f.accountId) != null }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                            text = singleAvatarChar(f.name),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = accentPrimary,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                text = f.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (isCloudLinked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Cloud,
                                                    contentDescription = null,
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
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
            Spacer(Modifier.height(4.dp))
        }

        usingCloudFriend?.let { cf ->
            GlassAlertDialog(
                onDismissRequest = { usingCloudFriend = null },
                title = { Text(if (isZh) "設為分帳好友" else "Use as Split Friend") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isZh) {
                                "建立「${cf.name}」的同步分帳帳戶："
                            } else {
                                "Create a synced split contact for ${cf.name}:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = cloudDirectNameDraft,
                            onValueChange = { cloudDirectNameDraft = it },
                            label = { Text(if (isZh) "顯示名稱" else "Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { usingCloudFriend = null }) {
                        Text(if (isZh) "取消" else "Cancel")
                    }
                },
                confirmButton = {
                    Button(
                        enabled = cloudDirectNameDraft.trim().isNotEmpty(),
                        onClick = {
                            onUseCloudFriend(cf, cloudDirectNameDraft.trim())
                            linkTick++
                            haptics.confirm()
                            usingCloudFriend = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = accentOnPrimary,
                        ),
                    ) {
                        Text(if (isZh) "建立並同步" else "Create & Sync")
                    }
                },
            )
        }

        linkingCloudFriend?.let { cf ->
            GlassAlertDialog(
                onDismissRequest = { linkingCloudFriend = null },
                title = { Text(if (isZh) "連結既有對象" else "Link to Existing Contact") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isZh) {
                                "選擇要綁定至「${cf.name}」的對象："
                            } else {
                                "Link to a local contact for ${cf.name}:"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        friends.forEach { acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onLinkCloudFriend(cf, acc.accountId)
                                        linkTick++
                                        haptics.confirm()
                                        linkingCloudFriend = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(accentPrimary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = singleAvatarChar(acc.name),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentPrimary,
                                    )
                                }
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { linkingCloudFriend = null }) {
                        Text(if (isZh) "取消" else "Cancel")
                    }
                },
                confirmButton = {},
            )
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
                            "刪除「${target.name}」後，歷史交易明細仍會保留。"
                        } else {
                            "Remove \"${target.name}\"? Historical transactions will remain."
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
