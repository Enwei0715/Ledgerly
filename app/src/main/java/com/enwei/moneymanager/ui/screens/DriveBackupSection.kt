package com.enwei.moneymanager.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.net.Cloud
import com.enwei.moneymanager.net.DriveBackup
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.friendlyError
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 備份頁最上方：Google 雲端備份（登入 App 帳號後使用）。
 * 開啟時若雲端已有其他裝置的備份，先問要還原還是以目前資料覆蓋，避免新手機用空資料蓋掉舊備份。
 * 還原：下載後交給備份頁原本的還原流程（確認、備份密碼、還原前自動保存）。
 */
@Composable
fun DriveBackupSection(nav: NavController, onRestore: (android.net.Uri) -> Unit) {
    if (!Cloud.configured) return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st by DriveBackup.state.collectAsStateWithLifecycle()
    val user by Cloud.user.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<(suspend (String) -> Unit)?>(null) }
    // 開啟時雲端已有備份：問要怎麼處理
    var conflict by remember { mutableStateOf<Pair<DriveBackup.Remote, String>?>(null) }
    val fmt = remember { SimpleDateFormat("yyyy/M/d HH:mm", Locale.getDefault()) }
    fun describe(r: DriveBackup.Remote) = listOf(r.device, fmt.format(Date(r.modified))).filter { it.isNotBlank() }.joinToString("・")

    fun runWith(token: String, block: suspend (String) -> Unit) {
        busy = true
        scope.launch {
            runCatching { block(token) }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; msg = friendlyError(it) }
            busy = false
        }
    }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        val p = pending
        pending = null
        if (res.resultCode != android.app.Activity.RESULT_OK || p == null) { msg = "未授權 Google 雲端硬碟"; return@rememberLauncherForActivityResult }
        runCatching { DriveBackup.tokenFromIntent(ctx, res.data) }.onSuccess { runWith(it, p) }.onFailure { msg = friendlyError(it) }
    }
    /** 取得授權後執行 [block]；第一次會跳出 Google 的同意畫面 */
    fun withToken(block: suspend (String) -> Unit) {
        busy = true
        msg = null
        scope.launch {
            try {
                block(DriveBackup.token(ctx))
            } catch (e: DriveBackup.NeedsConsent) {
                val pi = e.result.pendingIntent
                if (pi == null) msg = friendlyError(e)
                else { pending = block; consent.launch(IntentSenderRequest.Builder(pi.intentSender).build()) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                msg = friendlyError(e)
            }
            busy = false
        }
    }
    suspend fun restoreFrom(r: DriveBackup.Remote, token: String) {
        val f = DriveBackup.download(ctx, token, r.id)
        msg = "雲端備份：" + describe(r)
        onRestore(android.net.Uri.fromFile(f))
    }

    Text("Google 雲端備份", style = MaterialTheme.typography.titleMedium)
    if (user == null) {
        Text("登入帳號後，自動備份至你的 Google 雲端硬碟，換手機登入即可還原。", fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = { nav.navigate("account") }) { Text("前往帳號") }
        return
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("每日自動備份")
            Text(
                when {
                    st.needsAuth -> "需要重新授權 Google 雲端硬碟"
                    st.error.isNotBlank() && st.enabled -> "上次失敗：${st.error}"
                    st.last > 0 -> "${user!!.email}・上次備份 ${fmt.format(Date(st.last))}"
                    else -> user!!.email
                },
                fontSize = AppText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (st.enabled && (st.needsAuth || st.error.isNotBlank())) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(st.enabled, { on ->
            if (!on) { DriveBackup.setEnabled(false); return@Switch }
            withToken { t ->
                val other = DriveBackup.list(t).firstOrNull()
                if (other != null && other.device != android.os.Build.MODEL) conflict = other to t
                else { DriveBackup.setEnabled(true); DriveBackup.backupNow(ctx, t).onFailure { msg = friendlyError(it) } }
            }
        }, enabled = !busy)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (st.enabled) OutlinedButton(enabled = !busy, onClick = {
            withToken { t -> DriveBackup.backupNow(ctx, t).onSuccess { msg = "已備份至 Google 雲端硬碟" }.onFailure { msg = friendlyError(it) } }
        }) { Text(if (st.needsAuth) "重新授權並備份" else "立即備份") }
        OutlinedButton(enabled = !busy, onClick = {
            withToken { t ->
                val r = DriveBackup.list(t).firstOrNull()
                if (r == null) msg = "雲端尚無備份" else restoreFrom(r, t)
            }
        }) { Text("從雲端還原") }
    }
    msg?.let { Text(it, fontSize = AppText.caption, color = MaterialTheme.colorScheme.primary) }

    conflict?.let { (r, t) ->
        AlertDialog(
            onDismissRequest = { conflict = null },
            title = { Text("雲端已有備份") },
            text = { Text("${describe(r)} 的備份。開啟後會以這支手機的資料覆蓋；若要使用雲端資料，請先還原。") },
            confirmButton = {
                TextButton(onClick = {
                    conflict = null
                    DriveBackup.setEnabled(true)
                    runWith(t) { restoreFrom(r, it) }
                }) { Text("還原雲端備份") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { conflict = null }) { Text("取消") }
                    TextButton(onClick = {
                        conflict = null
                        DriveBackup.setEnabled(true)
                        runWith(t) { DriveBackup.backupNow(ctx, it).onFailure { e -> msg = friendlyError(e) } }
                    }) { Text("覆蓋") }
                }
            },
        )
    }
}
