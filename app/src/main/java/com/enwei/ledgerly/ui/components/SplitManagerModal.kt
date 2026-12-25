package com.enwei.ledgerly.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
    // 目前展開編輯的對象、正在選同步對象的雲端好友
    var editingId by remember { mutableStateOf<Long?>(null) }
    var linkTick by remember { mutableIntStateOf(0) }
    var linkingUid by remember { mutableStateOf<String?>(null) }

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

            // 整張一起捲動，清單不再縮在小框裡被切掉
            val listScroll = androidx.compose.foundation.rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalEdgeFeather(
                        topFade = 14.dp,
                        bottomFade = 28.dp,
                        fadeTop = listScroll.canScrollBackward,
                        fadeBottom = listScroll.canScrollForward,
                    )
                    .verticalScroll(listScroll),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        acceptedCloud.forEachIndexed { idx, cf -> androidx.compose.runtime.key(cf.uid) {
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
                                                    // 直接用對方的名稱建立；想改名時點下面的對象就能改
                                                    onUseCloudFriend(cf, cf.name.trim())
                                                    linkTick++
                                                    haptics.confirm()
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
                                                onClick = { linkingUid = if (linkingUid == cf.uid) null else cf.uid },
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
                            // 選擇同步對象：直接在這一列下方展開，不另開畫面
                            androidx.compose.animation.AnimatedVisibility(visible = linkingUid == cf.uid) {
                                androidx.compose.foundation.layout.FlowRow(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    friends.forEach { acc ->
                                        GlassFilterPill(
                                            label = acc.name,
                                            selected = acc.accountId == linkedId,
                                            onClick = {
                                                if (acc.accountId != linkedId) {
                                                    onLinkCloudFriend(cf, acc.accountId)
                                                    linkTick++
                                                    haptics.confirm()
                                                }
                                                linkingUid = null
                                            },
                                        )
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
                        } }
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
                // 兩欄小卡：點一下在原地展開改名與刪除
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    friends.chunked(2).forEach { pair ->
                        androidx.compose.runtime.key(pair.first().accountId) {
                            Column {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { f ->
                                        ContactTile(
                                            friend = f,
                                            cloudLinked = remember(f.accountId, linkTick) { Friends.uidOf(f.accountId) != null },
                                            selected = editingId == f.accountId,
                                            onClick = { editingId = if (editingId == f.accountId) null else f.accountId },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                                val target = pair.firstOrNull { it.accountId == editingId }
                                // 收合動畫期間仍要有內容可畫
                                var shown by remember { mutableStateOf<UiFriendSummary?>(null) }
                                androidx.compose.runtime.SideEffect { if (target != null) shown = target }
                                androidx.compose.animation.AnimatedVisibility(visible = target != null) {
                                    (target ?: shown)?.let { f ->
                                        androidx.compose.runtime.key(f.accountId) {
                                            ContactInlineEditor(
                                                friend = f,
                                                onRename = { newName ->
                                                    if (newName != f.name) onRenameFriend(f.accountId, newName)
                                                    haptics.confirm()
                                                    editingId = null
                                                },
                                                onDelete = {
                                                    haptics.warning()
                                                    editingId = null
                                                    onDeleteFriend(f.accountId)
                                                },
                                                modifier = Modifier.padding(top = 8.dp),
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

            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = glassPillTint),
                border = BorderStroke(0.8.dp, colors.outline.copy(alpha = if (ext.isDark) 0.36f else 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
            ) {
                Text(strings.tr("完成", "Done", "完了"), color = colors.onSurface)
            }
        }
    }
}

@Composable
private fun ContactTile(
    friend: UiFriendSummary,
    cloudLinked: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val shape = RoundedCornerShape(16.dp)
    val bal = friend.netSigned
    val settled = abs(bal) < 1.0
    Surface(
        shape = shape,
        color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerLow.copy(alpha = 0.84f),
        border = BorderStroke(
            if (selected) 1.dp else 0.7.dp,
            if (selected) accent else if (ext.isDark) Color.White.copy(alpha = 0.14f) else colors.outline.copy(alpha = 0.22f),
        ),
        modifier = modifier.pressableScale(pressedScale = 0.97f, shape = shape, haptic = HapticStyle.LIGHT_IMPACT, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).background(accent.copy(alpha = if (ext.isDark) 0.18f else 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(singleAvatarChar(friend.name), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = friend.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (cloudLinked) Icon(Icons.Rounded.Cloud, null, tint = accent, modifier = Modifier.size(12.dp))
                }
                FitText(
                    text = when {
                        settled -> strings.tr("已結清", "Settled", "精算済み")
                        bal > 0 -> "${strings.tr("欠你", "Owes you", "受取")} ${strings.money(bal, signed = false).replace("NT\$ ", "\$")}"
                        else -> "${strings.tr("你欠", "You owe", "支払")} ${strings.money(abs(bal), signed = false).replace("NT\$ ", "\$")}"
                    },
                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 10.5.sp),
                    minFontSize = 9.sp,
                    color = when {
                        settled -> colors.onSurfaceVariant
                        bal > 0 -> ext.success
                        else -> colors.error
                    },
                )
            }
        }
    }
}

/** 對象小卡下方展開的一列：改名、刪除；刪除會在同一列再確認一次 */
@Composable
private fun ContactInlineEditor(
    friend: UiFriendSummary,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White
    var draft by remember { mutableStateOf(friend.name) }
    var confirming by remember { mutableStateOf(false) }
    val pill: @Composable (String, Color, Color, () -> Unit) -> Unit = { label, bg, fg, onTap ->
        Surface(
            shape = CircleShape,
            color = bg,
            modifier = Modifier.pressableScale(pressedScale = 0.95f, shape = CircleShape, haptic = HapticStyle.NONE, onClick = onTap),
        ) {
            Box(Modifier.height(40.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
            }
        }
    }
    val neutral = if (ext.isDark) Color.White.copy(alpha = 0.09f) else colors.surfaceContainerHigh
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (confirming) {
            Column(Modifier.weight(1f)) {
                Text(
                    strings.tr("要刪除「${friend.name}」嗎？", "Delete ${friend.name}?", "「${friend.name}」を削除しますか？"),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    strings.tr("過去的紀錄會保留", "Past records are kept", "過去の記録は残ります"),
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1,
                )
            }
            pill(strings.tr("取消", "Cancel", "キャンセル"), neutral, colors.onSurface) { confirming = false }
            pill(strings.tr("刪除", "Delete", "削除"), colors.error, colors.onError, onDelete)
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(neutral)
                    .border(0.8.dp, accent.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            IconButton(onClick = { confirming = true }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.DeleteOutline, strings.tr("刪除", "Delete", "削除"), tint = colors.error, modifier = Modifier.size(19.dp))
            }
            val ok = draft.trim().isNotEmpty()
            pill(strings.saveLabel, if (ok) accent else neutral, if (ok) onAccent else colors.onSurfaceVariant) { if (ok) onRename(draft.trim()) }
        }
    }
}
