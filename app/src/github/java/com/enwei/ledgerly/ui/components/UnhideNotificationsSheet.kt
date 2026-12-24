package com.enwei.ledgerly.ui.components

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.net.AdbUnlock
import com.enwei.ledgerly.net.AdbUnlock.UnlockState
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import kotlinx.coroutines.delay

/** Android 15 起，系統會把含驗證碼等「敏感」內容的通知對其他 App 隱藏；只有這些手機需要這個設定。 */
val needsUnhide: Boolean get() = Build.VERSION.SDK_INT >= 35

/**
 * 解除通知隱藏：用手機自己的「無線偵錯」配對，在本機執行一次授權指令。
 * 不需要電腦、不需要其他 App；全程在手機內進行，不連網、不上傳。
 */
@Composable
fun UnhideNotificationsSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val strings = LedgerlyStringsCurrent
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    var tick by remember { mutableIntStateOf(0) }
    // 使用者會在系統設定和這裡之間切換：每秒重讀一次狀態，回來時步驟自動打勾
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val state = remember(tick) { AdbUnlock.state(ctx) }
    val step = when (state) {
        UnlockState.DEV_OFF -> 0
        UnlockState.WIFI_OFF, UnlockState.ADB_WIFI_OFF -> 1
        UnlockState.READY_TO_PAIR, UnlockState.PAIRED -> 2
        UnlockState.DONE -> 3
    }
    // 打開系統設定時把要按的那一項標亮，使用者不用自己找
    fun open(action: String, key: String? = null) = runCatching {
        val i = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(if (key != null) com.enwei.ledgerly.notify.TxnNotificationListener.highlight(i, key) else i)
    }
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else Color.White

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                strings.tr("讓帳理讀得到被隱藏的付款通知", "Let Ledgerly read hidden payment notifications", "非表示の支払い通知を読めるようにする"),
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp), color = colors.onSurface,
            )
            Text(
                strings.tr(
                    "Android 15 起，系統會把部分銀行通知的內容藏起來，帳理只會看到「內容已隱藏」，就沒辦法自動記帳。完成下面幾步就能恢復，只需要做一次。",
                    "Since Android 15 the system hides some bank notification text, so Ledgerly can't log them. A one-time setup below fixes this.",
                    "Android 15 以降、一部の銀行通知の内容が隠されるため自動記帳できません。下記の設定を一度行えば解決します。",
                ),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )

            UnhideStep(1, strings.tr("開啟「開發人員選項」", "Turn on Developer options", "開発者向けオプションをオン"), step > 0, step == 0, accent,
                strings.tr("到「關於手機」連點「版本號碼」7 次。", "In About phone, tap Build number 7 times.", "端末情報でビルド番号を7回タップ。")) {
                OutlinedButton(
                    onClick = { open(Settings.ACTION_DEVICE_INFO_SETTINGS, "build_number") },
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                ) { Text(strings.tr("開啟關於手機", "Open About phone", "端末情報を開く"), color = colors.onSurface) }
            }
            UnhideStep(2, strings.tr("連上 Wi-Fi，開啟「無線偵錯」", "Connect Wi-Fi and turn on Wireless debugging", "Wi-Fi に接続しワイヤレスデバッグをオン"), step > 1, step == 1, accent,
                if (state == UnlockState.WIFI_OFF) strings.tr("目前沒有連上 Wi-Fi。", "Not on Wi-Fi yet.", "Wi-Fi 未接続です。")
                else strings.tr("在開發人員選項裡找到「無線偵錯」並打開。", "Find Wireless debugging in Developer options and turn it on.", "開発者向けオプションでワイヤレスデバッグをオン。")) {
                OutlinedButton(
                    onClick = { open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "toggle_adb_wireless") },
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                ) { Text(strings.tr("開啟開發人員選項", "Open Developer options", "開発者向けオプションを開く"), color = colors.onSurface) }
            }
            UnhideStep(3, strings.tr("用配對碼配對", "Pair with a code", "ペアリングコードでペア設定"), step > 2, step == 2, accent,
                strings.tr(
                    "按下面的按鈕，再點「無線偵錯 › 使用配對碼配對裝置」。畫面上的 6 位數配對碼，直接輸入在帳理跳出的通知裡就好，不用切回來。",
                    "Tap below, then Wireless debugging › Pair device with pairing code. Type the 6-digit code into Ledgerly's notification.",
                    "下のボタンを押し「ワイヤレスデバッグ › ペア設定コードでデバイスをペア設定」。6桁のコードを帳理の通知に入力します。",
                )) {
                Button(
                    onClick = {
                        AdbUnlock.askCode(ctx)
                        open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "toggle_adb_wireless")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                ) { Text(strings.tr("開始配對", "Start pairing", "ペア設定を開始")) }
            }

            if (step == 3) {
                Text(
                    strings.tr("已完成！現在可以關閉「無線偵錯」和「開發人員選項」，設定會一直有效。",
                        "Done! You can turn off Wireless debugging and Developer options now; this stays in effect.",
                        "完了！ワイヤレスデバッグと開発者向けオプションはオフにして構いません。"),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = accent,
                )
            }

            // 讓使用者看得到實際做了什麼：只執行這一行，全程在手機裡
            Column(
                modifier = Modifier.fillMaxWidth().background(colors.onSurface.copy(alpha = 0.05f), RoundedCornerShape(14.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Lock, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(strings.tr("安全說明", "What this does", "安全について"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                }
                Text(
                    strings.tr(
                        "帳理只會在你的手機上執行下面這一行指令，允許帳理讀取被隱藏的通知內容。全程不連網、不上傳任何資料，也不會改其他設定。",
                        "Ledgerly runs only this one command on your phone to allow reading hidden notification text. Nothing is sent anywhere.",
                        "帳理はこの1行だけを端末内で実行します。通信もデータ送信もしません。",
                    ),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                )
                Text(
                    "appops set ${ctx.packageName} RECEIVE_SENSITIVE_NOTIFICATIONS allow",
                    style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun UnhideStep(
    n: Int, title: String, done: Boolean, current: Boolean, accent: androidx.compose.ui.graphics.Color, body: String,
    action: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(26.dp).background(
                if (done) accent else if (current) accent.copy(alpha = 0.22f) else colors.onSurface.copy(alpha = 0.08f), CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Icon(Icons.Rounded.Check, null, tint = colors.surface, modifier = Modifier.size(16.dp))
            else Text("$n", style = MaterialTheme.typography.labelMedium, color = if (current) colors.onSurface else colors.onSurfaceVariant)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                color = if (done || current) colors.onSurface else colors.onSurfaceVariant)
            if (current) {
                Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                action()
            }
        }
    }
}
