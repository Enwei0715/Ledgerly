package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.data.previewNotification
import com.enwei.ledgerly.net.AdbUnlock
import com.enwei.ledgerly.net.EdgeNotifClient
import com.enwei.ledgerly.notify.TxnNotificationListener
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ManagedAppItem(
    val pkg: String,
    val label: String,
)

private data class RecentNoticeItem(
    val key: String,
    val pkg: String,
    val appLabel: String,
    val title: String?,
    val text: String?,
    val postedAt: Long,
)

/**
 * Pending Review auto-log management modal:
 * 1) Permission & Android 15 unhide & Local Edge AI status (on-demand download)
 * 2) Monitored apps (`notifPackages`) + default account mapping (`notifAccountMap`)
 * 3) Recent real notification parse preview (Rules / Local Edge AI / Groq AI)
 */
@Composable
fun NotifManageSheet(
    state: LedgerlyUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val strings = LedgerlyStringsCurrent
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val haptics = LocalLedgerlyHaptics.current
    val scope = rememberCoroutineScope()
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White

    var showUnhide by remember { mutableStateOf(false) }
    if (showUnhide) UnhideNotificationsSheet(onDismiss = { showUnhide = false })

    val notifGranted = remember(ctx, showUnhide) {
        NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    }
    val unhidden = remember(ctx, showUnhide) {
        needsUnhide && AdbUnlock.granted(ctx)
    }
    var edgeReady by remember { mutableStateOf(EdgeNotifClient.downloaded(ctx)) }
    var edgeBusy by remember { mutableStateOf(false) }
    var edgeStatusMsg by remember { mutableStateOf<String?>(null) }

    var apps by remember { mutableStateOf<List<ManagedAppItem>>(emptyList()) }
    var recentNotices by remember { mutableStateOf<List<RecentNoticeItem>>(emptyList()) }
    var expandedPkg by remember { mutableStateOf<String?>(null) }
    val previewResults = remember { mutableStateMapOf<String, Pair<Boolean, String>>() }
    var previewingKey by remember { mutableStateOf<String?>(null) }

    val activeAccounts = remember(state.accounts) {
        state.accounts.filter { !it.raw.archived }
    }

    LaunchedEffect(state.settings.notifPackages) {
        withContext(Dispatchers.IO) {
            val pm = ctx.packageManager
            fun appLabel(pkg: String): String = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg.substringAfterLast('.'))

            val logs = runCatching { LedgerlyApp.repo.db.notificationLog().all() }.getOrDefault(emptyList())
                .sortedByDescending { it.postedAt }
                .take(200)
            val live = TxnNotificationListener.activeNotes().orEmpty()

            val pkgSet = LinkedHashSet<String>()
            pkgSet.addAll(state.settings.notifPackages)
            live.forEach { pkgSet.add(it.pkg) }
            logs.forEach { pkgSet.add(it.packageName) }
            pkgSet.remove(ctx.packageName)

            val sortedApps = pkgSet
                .map { ManagedAppItem(pkg = it, label = appLabel(it)) }
                .sortedWith(compareByDescending<ManagedAppItem> { it.pkg in state.settings.notifPackages }.thenBy { it.label.lowercase() })

            val recent = if (live.isNotEmpty()) {
                live.take(8).mapIndexed { idx, n ->
                    RecentNoticeItem(
                        key = "live_${n.pkg}_${n.postedAt}_$idx",
                        pkg = n.pkg,
                        appLabel = appLabel(n.pkg),
                        title = n.title,
                        text = n.text,
                        postedAt = n.postedAt,
                    )
                }
            } else {
                logs.take(8).map { n ->
                    RecentNoticeItem(
                        key = "log_${n.id}",
                        pkg = n.packageName,
                        appLabel = appLabel(n.packageName),
                        title = n.title,
                        text = n.text,
                        postedAt = n.postedAt,
                    )
                }
            }
            apps = sortedApps
            recentNotices = recent
        }
    }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTitle(
                title = strings.tr("自動記帳管理", "Auto-Log Manager", "自動記録の管理"),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Section 1: Permissions & Local Edge AI
                item(key = "sec_system") {
                    FrostedGlassCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Notification Listener Permission
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.tap()
                                        TxnNotificationListener.openSettings(ctx)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Text(
                                        strings.tr("系統通知存取權", "Notification Access", "通知アクセス権"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurface,
                                    )
                                }
                                StatusChip(
                                    text = if (notifGranted) strings.tr("已授權", "Enabled", "許可済み") else strings.tr("去開啟", "Enable", "許可する"),
                                    positive = notifGranted,
                                    accent = accent,
                                    onAccent = onAccent,
                                )
                            }

                            // Android 15+ Unhide Notifications
                            if (needsUnhide) {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.30f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics.tap()
                                            showUnhide = true
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Text(
                                            strings.tr("解除通知隱藏", "Unhide Notices", "非表示を解除"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                        )
                                    }
                                    StatusChip(
                                        text = if (unhidden) strings.tr("已設定", "Ready", "設定済み") else strings.tr("設定", "Set up", "設定"),
                                        positive = unhidden,
                                        accent = accent,
                                        onAccent = onAccent,
                                    )
                                }
                            }

                            // Local Edge AI Model Status
                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.30f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !edgeBusy) {
                                        haptics.tap()
                                        edgeBusy = true
                                        edgeStatusMsg = null
                                        scope.launch {
                                            val err = EdgeNotifClient.sync(ctx, allowMetered = true)
                                            edgeReady = EdgeNotifClient.downloaded(ctx)
                                            edgeStatusMsg = err ?: strings.tr("已同步最新模型", "Model ready", "モデル更新完了")
                                            edgeBusy = false
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            strings.tr("本地 Edge AI 辨識模型", "Local Edge AI Model", "ローカル Edge AI"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                        )
                                        edgeStatusMsg?.let { msg ->
                                            Text(
                                                msg,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (edgeBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = accent,
                                    )
                                } else {
                                    StatusChip(
                                        text = if (edgeReady) strings.tr("已就緒", "Ready", "準備完了") else strings.tr("下載", "Download", "取得"),
                                        positive = edgeReady,
                                        accent = accent,
                                        onAccent = onAccent,
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Monitored Apps & Default Account Mapping
                item(key = "sec_apps_hdr") {
                    Text(
                        strings.tr("監聽 App 與預設帳戶", "Monitored Apps & Accounts", "監視アプリと口座"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )
                }

                item(key = "sec_apps_card") {
                    if (apps.isEmpty()) {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                strings.tr("尚未收到銀行或支付通知紀錄", "No app notifications detected yet", "まだ通知履歴がありません"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            )
                        }
                    } else {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                apps.forEachIndexed { idx, app ->
                                    if (idx > 0) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.28f))
                                    val enabled = app.pkg in state.settings.notifPackages
                                    val mappedId = state.settings.notifAccountMap[app.pkg]
                                    val mappedName = activeAccounts.firstOrNull { it.id == mappedId }?.name
                                        ?: strings.tr("自動判斷", "Auto", "自動")
                                    val isExpanded = expandedPkg == app.pkg

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        haptics.selection()
                                                        onUpdateSettings { s ->
                                                            s.copy(
                                                                notifPackages = if (enabled) s.notifPackages - app.pkg else s.notifPackages + app.pkg,
                                                            )
                                                        }
                                                    }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (enabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    tint = if (enabled) accent else colors.onSurfaceVariant.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }

                                            Surface(
                                                shape = CircleShape,
                                                color = if (mappedId != null) {
                                                    accent.copy(alpha = if (ext.isDark) 0.16f else 0.12f)
                                                } else {
                                                    if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                                },
                                                border = BorderStroke(
                                                    0.6.dp,
                                                    if (mappedId != null) accent.copy(alpha = 0.35f) else colors.outlineVariant.copy(alpha = 0.35f),
                                                ),
                                                modifier = Modifier.pressableScale(
                                                    pressedScale = 0.95f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.TOGGLE,
                                                    onClick = { expandedPkg = if (isExpanded) null else app.pkg },
                                                ),
                                            ) {
                                                Text(
                                                    text = "$mappedName ▾",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (mappedId != null) accent else colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = isExpanded && activeAccounts.isNotEmpty(),
                                            enter = fadeIn() + expandVertically(),
                                            exit = fadeOut() + shrinkVertically(),
                                        ) {
                                            ScrollHintRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                                contentPadding = PaddingValues(end = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                item(key = "acc_auto_${app.pkg}") {
                                                    GlassFilterPill(
                                                        label = strings.tr("自動判斷", "Auto", "自動"),
                                                        selected = mappedId == null,
                                                        onClick = {
                                                            haptics.selection()
                                                            onUpdateSettings { s -> s.copy(notifAccountMap = s.notifAccountMap - app.pkg) }
                                                            expandedPkg = null
                                                        },
                                                    )
                                                }
                                                items(activeAccounts, key = { "acc_${app.pkg}_${it.id}" }) { acc ->
                                                    GlassFilterPill(
                                                        label = acc.name,
                                                        selected = mappedId == acc.id,
                                                        onClick = {
                                                            haptics.selection()
                                                            onUpdateSettings { s -> s.copy(notifAccountMap = s.notifAccountMap + (app.pkg to acc.id)) }
                                                            expandedPkg = null
                                                        },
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

                // Section 3: Recent Notification Parse Tester
                item(key = "sec_test_hdr") {
                    Text(
                        strings.tr("最近通知辨識測試", "Test Recent Notices", "最近の通知でテスト"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                    )
                }

                if (recentNotices.isEmpty()) {
                    item(key = "sec_test_empty") {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                strings.tr("目前沒有可測試的通知", "No recent notifications to test", "テスト可能な通知はありません"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            )
                        }
                    }
                } else {
                    items(recentNotices, key = { it.key }) { note ->
                        val preview = previewResults[note.key]
                        val testing = previewingKey == note.key
                        FrostedGlassCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = !testing) {
                                    haptics.tap()
                                    previewingKey = note.key
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching {
                                                LedgerlyApp.repo.previewNotification(note.pkg, note.title, note.text, note.postedAt)
                                            }.getOrElse { false to (it.message ?: "Error") }
                                        }
                                        previewResults[note.key] = res
                                        previewingKey = null
                                    }
                                },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${note.appLabel}${note.title?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    )
                                    if (testing) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.8.dp, color = accent)
                                    }
                                }
                                note.text?.takeIf { it.isNotBlank() }?.let { body ->
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                preview?.let { (ok, detail) ->
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.labelSmall.tabular.copy(lineHeight = 16.sp),
                                        color = if (ok) accent else colors.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (ext.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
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

@Composable
private fun StatusChip(
    text: String,
    positive: Boolean,
    accent: Color,
    onAccent: Color,
) {
    val ext = LedgerlyTheme.colors
    Surface(
        shape = CircleShape,
        color = if (positive) accent.copy(alpha = if (ext.isDark) 0.16f else 0.12f) else accent,
        border = if (positive) BorderStroke(0.6.dp, accent.copy(alpha = 0.36f)) else null,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (positive) accent else onAccent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
