package com.enwei.moneymanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.data.Friends
import com.enwei.moneymanager.net.Cloud
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.components.AppCard
import com.enwei.moneymanager.ui.components.BackTopBar
import com.enwei.moneymanager.ui.components.Text
import kotlinx.coroutines.launch

/**
 * App 的帳號（Google 登入）：整個 App 共用一個登入；登入後可用的雲端功能列在下方（目前是好友與共用帳）。
 * 記帳資料仍只存在手機，不登入也能使用全部本機功能。
 */
@Composable
fun AccountScreen(nav: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val user by Cloud.user.collectAsStateWithLifecycle()
    val inbox by Friends.inbox.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var confirmOut by remember { mutableStateOf(false) }
    fun act(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch { runCatching { block() }.onFailure { snack.showSnackbar(it.message ?: "發生錯誤") }; busy = false }
    }
    com.enwei.moneymanager.ui.components.PageTour("account", listOf(
        com.enwei.moneymanager.ui.components.Coach.Step(null, "帳號", "以 Google 帳號登入，作為好友、共用帳與雲端備份的共同帳號。好友只看得到彼此共用的帳；備份存在你自己的 Google 雲端硬碟。"),
    ))
    Scaffold(topBar = { BackTopBar("帳號", { nav.popBackStack() }) }, snackbarHost = { SnackbarHost(snack) }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                !Cloud.configured -> Text("此版本尚未設定雲端服務", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                user == null -> AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("登入帳號", fontSize = AppText.section, fontWeight = FontWeight.SemiBold)
                        Text("登入後可使用好友與共用帳等雲端功能。記帳資料仍保存在手機，不登入也能使用所有本機功能。",
                            fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { act { Cloud.signIn(ctx); Friends.sync() } }, enabled = Cloud.canSignIn, modifier = Modifier.fillMaxWidth()) {
                            Text("使用 Google 登入")
                        }
                        // 建置時的 Firebase 設定沒有 Google 登入用的 Web client：按鈕無法使用，直接說明原因
                        if (!Cloud.canSignIn) Text("此版本的 Google 登入設定不完整，暫時無法登入；請更新至下一版。",
                            fontSize = AppText.label, color = MaterialTheme.colorScheme.error)
                    }
                }
                else -> AppCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                            Text(user!!.name.take(1).ifBlank { "?" }, fontSize = AppText.title, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(user!!.name, fontSize = AppText.body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user!!.email, fontSize = AppText.label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { renaming = true }) { Text("改名稱") }
                    }
                }
            }
            // 使用帳號的功能（之後的雲端功能加在這裡）
            if (Cloud.configured) AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { nav.navigate("friends") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("好友與共用帳", fontSize = AppText.body)
                        Text(if (inbox.isNotEmpty()) "${inbox.size} 筆待確認" else "和好友同步分帳、還款", fontSize = AppText.label,
                            color = if (inbox.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (Cloud.configured) {
                val drive by com.enwei.moneymanager.net.DriveBackup.state.collectAsStateWithLifecycle()
                AppCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().clickable { nav.navigate("backup") }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Google 雲端備份", fontSize = AppText.body)
                            Text(
                                when {
                                    !drive.enabled -> "未開啟"
                                    drive.needsAuth || drive.error.isNotBlank() -> "備份失敗，請查看"
                                    drive.last > 0 -> "每日自動備份・上次 " + java.text.SimpleDateFormat("M/d HH:mm", java.util.Locale.getDefault()).format(java.util.Date(drive.last))
                                    else -> "每日自動備份"
                                },
                                fontSize = AppText.label, maxLines = 1,
                                color = if (drive.enabled && (drive.needsAuth || drive.error.isNotBlank())) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (user != null) TextButton(onClick = { confirmOut = true }) { Text("登出", color = MaterialTheme.colorScheme.error) }
        }
    }
    if (renaming) {
        var v by remember { mutableStateOf(user?.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("顯示名稱") },
            text = { OutlinedTextField(v, { v = it.take(20) }, singleLine = true) },
            confirmButton = { TextButton(onClick = { renaming = false; act { Friends.rename(v) } }) { Text("儲存") } },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("取消") } },
        )
    }
    if (confirmOut) AlertDialog(
        onDismissRequest = { confirmOut = false },
        title = { Text("登出帳號") },
        text = { Text("登出後不再同步共用帳，Google 雲端備份也會暫停；手機上的記帳資料不受影響。") },
        confirmButton = { TextButton(onClick = { confirmOut = false; Cloud.signOut(); act { Friends.refresh() } }) { Text("登出") } },
        dismissButton = { TextButton(onClick = { confirmOut = false }) { Text("取消") } },
    )
}

/** 設定首頁最上方的帳號列：已登入顯示名稱與 Email，未登入顯示「登入帳號」 */
@Composable
fun AccountEntry(nav: NavController) {
    if (!Cloud.configured) return
    val user by Cloud.user.collectAsStateWithLifecycle()
    AppCard(Modifier.fillMaxWidth().clickable { nav.navigate("account") }) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
                Text(user?.name?.take(1)?.ifBlank { null } ?: "＋", fontSize = AppText.body, color = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(user?.name ?: "登入帳號", fontSize = AppText.body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(user?.email ?: "使用 Google 帳號，啟用好友與共用帳", fontSize = AppText.label, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
