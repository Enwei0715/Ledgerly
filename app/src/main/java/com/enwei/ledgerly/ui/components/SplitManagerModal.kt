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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonAdd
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.ui.UiFriendSummary
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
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
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        text = strings.tr("分帳對象管理", "Split Friends", "割り勘フレンド"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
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
                                text = strings.tr("QR / 代碼", "QR / Code", "QR / コード"),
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
                            text = strings.tr("App 好友", "App Friends", "Appフレンド"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                        )
                    }
                    Text(
                        text = strings.tr("自動同步", "Auto Sync", "自動同期"),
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
                                                "${strings.tr("同步", "Synced", "同期")}: ${linkedAcc.name}"
                                            } else {
                                                strings.tr("未綁定", "Unlinked", "未連携")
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
                                                text = strings.tr("直接使用", "Use", "使う"),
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
                                                    text = if (linkedAcc == null) strings.tr("連結", "Link", "連携") else strings.tr("變更", "Change", "変更"),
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
                    text = strings.tr("本地對象", "Local Contacts", "ローカル相手"),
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
                                text = strings.tr("新增對象名稱", "New contact name", "相手名を入力"),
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
                            text = strings.tr("新增", "Add", "追加"),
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
                            text = strings.tr("尚無本地對象", "No Local Contacts", "ローカル相手なし"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = strings.tr("輸入名稱即可新增", "Enter a name above to add", "名前を入力して追加"),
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
                                settled -> strings.tr("已結清", "Settled", "精算済み")
                                bal > 0 -> "${strings.tr("欠你", "Owes you", "受取")} ${strings.money(bal, signed = false)}"
                                else -> "${strings.tr("你欠", "You owe", "支払")} ${strings.money(abs(bal), signed = false)}"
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
                                            contentDescription = strings.tr("重新命名", "Rename", "名前変更"),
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
                                            contentDescription = strings.tr("刪除", "Delete", "削除"),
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
                border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text(strings.tr("完成", "Done", "完了"), color = colors.onSurface)
            }
        }

        usingCloudFriend?.let { cf ->
            GlassModalSheet(onDismissRequest = { usingCloudFriend = null }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.tr("設為分帳好友", "Use as Split Friend", "割り勘フレンドに追加"),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                            color = colors.onSurface,
                        )
                    }
                    Text(
                        text = "${strings.tr("建立同步分帳帳戶", "Create a synced split contact", "同期フレンドを作成")}: ${cf.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = cloudDirectNameDraft,
                        onValueChange = { cloudDirectNameDraft = it },
                        label = { Text(strings.tr("顯示名稱", "Display Name", "表示名")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = splitManagerTextFieldColors(accentPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { usingCloudFriend = null },
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface)
                        }
                        Button(
                            enabled = cloudDirectNameDraft.trim().isNotEmpty(),
                            onClick = {
                                onUseCloudFriend(cf, cloudDirectNameDraft.trim())
                                linkTick++
                                haptics.confirm()
                                usingCloudFriend = null
                            },
                            shape = CircleShape,
                            colors = splitManagerPrimaryButtonColors(accentPrimary, accentOnPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text(strings.tr("建立並同步", "Create & Sync", "作成して同期"), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        linkingCloudFriend?.let { cf ->
            val currentLinkedId = remember(cf.uid, linkTick) { Friends.personOf(cf.uid) }
            GlassModalSheet(onDismissRequest = { linkingCloudFriend = null }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SheetTitle(
                        title = strings.tr("變更同步對象", "Change Sync Contact", "同期先を変更"),
                        subtitle = strings.tr(
                            "選擇要與雲端好友「${cf.name}」同步的本地對象",
                            "Choose which local contact syncs with ${cf.name}",
                            "${cf.name} と同期する相手を選択",
                        ),
                    )
                    FrostedGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(friends, key = { _, acc -> "link_opt_${cf.uid}_${acc.accountId}" }) { idx, acc ->
                                val isCurrent = acc.accountId == currentLinkedId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onLinkCloudFriend(cf, acc.accountId)
                                            linkTick++
                                            haptics.confirm()
                                            linkingCloudFriend = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(accentPrimary.copy(alpha = if (isCurrent) 0.24f else 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = singleAvatarChar(acc.name),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accentPrimary,
                                        )
                                    }
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        color = colors.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (idx < friends.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        thickness = 0.5.dp,
                                        color = colors.outlineVariant.copy(alpha = 0.30f),
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { linkingCloudFriend = null },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                    ) {
                        Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface)
                    }
                }
            }
        }

        renamingFriend?.let { target ->
            GlassModalSheet(onDismissRequest = { renamingFriend = null }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.tr("修改對象名稱", "Rename Contact", "名前を変更"),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                            color = colors.onSurface,
                        )
                    }
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        label = { Text(strings.tr("對象名稱", "Contact Name", "相手名")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = splitManagerTextFieldColors(accentPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { renamingFriend = null },
                            shape = CircleShape,
                            border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface)
                        }
                        Button(
                            enabled = renameDraft.trim().isNotEmpty(),
                            onClick = {
                                onRenameFriend(target.accountId, renameDraft.trim())
                                haptics.confirm()
                                renamingFriend = null
                            },
                            shape = CircleShape,
                            colors = splitManagerPrimaryButtonColors(accentPrimary, accentOnPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        deletingFriend?.let { target ->
            ConfirmDeleteDialog(
                title = strings.tr("確認刪除對象？", "Delete Split Contact?", "相手を削除しますか？"),
                message = "${target.name} — ${strings.tr("刪除後歷史明細仍會保留。", "Historical transactions will remain.", "履歴は残ります。")}",
                confirmLabel = strings.tr("確認刪除", "Delete", "削除"),
                onConfirm = {
                    haptics.warning()
                    onDeleteFriend(target.accountId)
                },
                onDismiss = { deletingFriend = null },
            )
        }
    }
}

@Composable
private fun splitManagerTextFieldColors(accentPrimary: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accentPrimary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
    focusedLabelColor = accentPrimary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = accentPrimary,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedContainerColor = Color.White.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.06f else 0.56f),
    unfocusedContainerColor = Color.White.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.04f else 0.42f),
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error,
    errorCursorColor = MaterialTheme.colorScheme.error,
)

@Composable
private fun splitManagerPrimaryButtonColors(
    accentPrimary: Color,
    accentOnPrimary: Color,
) = ButtonDefaults.buttonColors(
    containerColor = accentPrimary,
    contentColor = accentOnPrimary,
    disabledContainerColor = accentPrimary.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.24f else 0.28f),
    disabledContentColor = accentOnPrimary.copy(alpha = 0.55f),
)
