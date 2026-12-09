package com.enwei.moneymanager.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.net.AdbUnlock
import com.enwei.moneymanager.net.AdbUnlock.UnlockState
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.components.BackTopBar
import com.enwei.moneymanager.ui.components.Text

/** 解除通知隱藏：四個步驟，每一步自動偵測完成與否（從系統設定回來時重新檢查）。 */
@Composable
fun UnhideScreen(nav: NavController) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val tick = rememberResumeTick()
    var refresh by remember { mutableStateOf(0) }
    val state = remember(tick, refresh) { AdbUnlock.state(ctx) }
    var more by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    fun open(action: String) = runCatching { ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    // 步驟順序：開發人員選項 → 無線偵錯（需要 Wi-Fi）→ 配對 → 完成
    val step = when (state) {
        UnlockState.DEV_OFF -> 0
        UnlockState.WIFI_OFF, UnlockState.ADB_WIFI_OFF -> 1
        UnlockState.READY_TO_PAIR, UnlockState.PAIRED -> 2
        UnlockState.DONE -> 4
    }
    Scaffold(topBar = { BackTopBar("解除通知隱藏", { nav.popBackStack() }) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Android 15 起，部分付款通知的內容會被系統隱藏。完成以下設定一次，帳理即可讀取並自動記帳。",
                fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Step(1, "開發人員選項", step > 0, step == 0) {
                Text("在「關於手機」連點「版本號碼」7 次", fontSize = AppText.secondary)
                Button(onClick = { open(Settings.ACTION_DEVICE_INFO_SETTINGS) }) { Text("開啟關於手機") }
            }
            Step(2, "無線偵錯", step > 1, step == 1) {
                if (state == UnlockState.WIFI_OFF) Text("請先連上 Wi-Fi", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.error)
                Text("在「開發人員選項」開啟「無線偵錯」", fontSize = AppText.secondary)
                Button(onClick = { open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) }) { Text("開啟開發人員選項") }
            }
            Step(3, "配對", step > 2, step == 2) {
                Text("點「使用配對碼配對裝置」，在帳理的通知輸入配對碼", fontSize = AppText.secondary)
                Button(onClick = {
                    AdbUnlock.askCode(ctx)
                    open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                }) { Text("開始配對") }
            }
            Step(4, "完成", step > 3, false) {}
            if (state == UnlockState.DONE) {
                Text("已完成，可關閉無線偵錯與開發人員選項", fontSize = AppText.body, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
            }
            msg?.let { Text(it, fontSize = AppText.secondary) }
            if (state != UnlockState.DONE) {
                Text(if (more) "其他方式 ▴" else "其他方式 ▾", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { more = !more }.padding(vertical = 4.dp))
                if (more) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { nav.navigate("setup") }) { Text("使用 Shizuku") }
                    Text("或在電腦執行：", fontSize = AppText.secondary)
                    androidx.compose.foundation.text.selection.SelectionContainer {
                        Text(repo.SENSITIVE_ADB, fontFamily = FontFamily.Monospace, fontSize = AppText.caption)
                    }
                    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
                    TextButton(onClick = {
                        clip.setText(androidx.compose.ui.text.AnnotatedString(repo.SENSITIVE_ADB)); msg = "已複製指令"
                    }) { Text("複製指令") }
                    TextButton(onClick = { refresh++ }) { Text("重新檢查") }
                }
            }
        }
    }
}

@Composable
private fun Step(n: Int, title: String, done: Boolean, current: Boolean, body: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle, null, Modifier.size(22.dp),
                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            Text("$n. " + com.enwei.moneymanager.ui.tr(title), modifier = Modifier.padding(start = 8.dp), fontSize = AppText.section,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                color = if (done || current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (current) Column(Modifier.fillMaxWidth().padding(start = 30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { body() }
    }
}

/** 交易頁：收到過被隱藏的通知、還沒解除時提示一行；✕ 隱藏 30 天 */
@Composable
fun UnhideBanner(nav: NavController) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val s by repo.settings.flow.collectAsStateWithLifecycle()
    val anyHidden by repo.db.notificationLog().observeAnyHidden().collectAsStateWithLifecycle(false)
    val tick = rememberResumeTick()
    val done = remember(tick) { AdbUnlock.granted(ctx) }
    if (!anyHidden || done || System.currentTimeMillis() < s.unhideBannerHiddenUntil) return
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer).clickable { nav.navigate("unhide") }
        .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("部分付款通知被 Android 隱藏", fontSize = AppText.secondary, maxLines = 1, modifier = Modifier.weight(1f))
        TextButton(onClick = { nav.navigate("unhide") }) { Text("設定") }
        Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable {
            repo.settings.update { it.copy(unhideBannerHiddenUntil = System.currentTimeMillis() + 30L * 86_400_000L) }
        }.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}
