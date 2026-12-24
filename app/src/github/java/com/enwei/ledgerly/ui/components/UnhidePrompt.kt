package com.enwei.ledgerly.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.enwei.ledgerly.data.AppSettings

/** 只有 GitHub 版：詢問要不要解除通知隱藏；回傳是否需要詢問。Play 版是空的（src/play）。 */
@Composable
fun unhidePrompt(settings: AppSettings, canShow: Boolean, onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit): Boolean {
    // Android 15+：問一次要不要解除通知隱藏；選「不需要」也不再自動跳出，之後在設定裡找得到
    var showUnhideSheet by remember { mutableStateOf(false) }
    val ctxUnhide = androidx.compose.ui.platform.LocalContext.current
    val askUnhide = remember(settings.unhidePromptSeen, settings.featureNotif, settings.onboarded) {
        com.enwei.ledgerly.ui.components.needsUnhide && settings.onboarded && settings.featureNotif &&
            !settings.unhidePromptSeen && com.enwei.ledgerly.notify.TxnNotificationListener.isEnabled(ctxUnhide) &&
            !com.enwei.ledgerly.net.AdbUnlock.granted(ctxUnhide)
    }
    if (askUnhide && canShow) {
        val s = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
        GlassAlertDialog(
            onDismissRequest = { onUpdateSettings { it.copy(unhidePromptSeen = true) } },
            title = { Text(s.tr("有些付款通知可能讀不到", "Some payment notices may be hidden", "一部の支払い通知が読めない可能性")) },
            text = {
                Text(s.tr(
                    "你的手機是 Android 15 以上，系統可能會把部分銀行通知的內容藏起來，帳理就沒辦法自動記帳。要現在花一分鐘設定嗎？全程只在手機上進行，不需要電腦或其他 App。",
                    "On Android 15+, the system may hide some bank notification text, so Ledgerly can't log it. Set it up now? It takes a minute, entirely on your phone.",
                    "Android 15 以降、一部の銀行通知の内容が隠されることがあります。今設定しますか？端末だけで完了します。",
                ))
            },
            confirmButton = {
                androidx.compose.material3.Button(onClick = {
                    onUpdateSettings { it.copy(unhidePromptSeen = true) }
                    showUnhideSheet = true
                }) { Text(s.tr("現在設定", "Set up now", "今すぐ設定")) }
            },
            dismissButton = {
                androidx.compose.material3.OutlinedButton(onClick = {
                    onUpdateSettings { it.copy(unhidePromptSeen = true) }
                    android.widget.Toast.makeText(ctxUnhide, s.tr("之後可以在「設定 › 記帳與資料」找到", "You can find it later in Settings", "後から設定で変更できます"), android.widget.Toast.LENGTH_LONG).show()
                }) { Text(s.tr("不需要", "Not now", "不要")) }
            },
        )
    }
    if (showUnhideSheet) com.enwei.ledgerly.ui.components.UnhideNotificationsSheet(onDismiss = { showUnhideSheet = false })
    return askUnhide
}
