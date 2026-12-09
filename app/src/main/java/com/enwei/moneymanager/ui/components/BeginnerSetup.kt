package com.enwei.moneymanager.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.enwei.moneymanager.MoneyApp
import com.enwei.moneymanager.core.FirstRun
import com.enwei.moneymanager.core.FirstRun.Step
import com.enwei.moneymanager.notify.TxnNotificationListener

/**
 * 新手設定（最多三步）：選擇記帳方式 →（勾了通知才有）開啟通知存取 → 回到首頁。
 * 與歡迎畫面同一套黑底金色，讓第一次開啟的體驗連貫。
 */
object BeginnerSetup {
    private val bg = Color(0xFF0B0B0C)
    private val card = Color(0xFF17171A)
    private val line = Color(0xFF2A2A2E)
    private val gold = Color(0xFFE9B020)
    private val text = Color(0xFFF2F2F2)
    private val sub = Color(0xFF9A9AA0)

    /** [newInstall]：新安裝才把往來、地圖、AI 預設關閉；從設定重看導覽時只改通知與股票。 */
    @Composable
    fun Screen(newInstall: Boolean, onDone: (picked: Set<String>) -> Unit) {
        val ctx = LocalContext.current
        val s = MoneyApp.repo.settings.value
        var notif by rememberSaveable { mutableStateOf(if (newInstall) true else s.featureNotif) }
        var stocks by rememberSaveable { mutableStateOf(if (newInstall) false else s.featureStocks) }
        var at by rememberSaveable { mutableIntStateOf(0) }
        val steps = FirstRun.steps(notif)
        val step = steps[at.coerceAtMost(steps.size - 1)]

        fun picked() = buildSet { if (notif) add("notif"); if (stocks) add("stocks") }
        fun save() = MoneyApp.repo.settings.update {
            if (newInstall) it.copy(featureNotif = notif, featureStocks = stocks, featureSplit = false, locationHints = false, aiEnabled = false)
            else it.copy(featureNotif = notif, featureStocks = stocks)
        }
        fun next() {
            if (step == Step.USES) save()
            val n = at + 1
            if (steps.getOrNull(n) == Step.HOME || n >= steps.size) onDone(picked()) else at = n
        }

        val postLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { next() }
        fun afterAccess() {
            if (Build.VERSION.SDK_INT >= 33) postLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) else next()
        }
        // 從系統設定回來：已開啟通知存取就直接往下
        var waiting by rememberSaveable { mutableStateOf(false) }
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            if (waiting && step == Step.NOTIF_ACCESS && TxnNotificationListener.isEnabled(ctx)) { waiting = false; afterAccess() }
        }
        BackHandler(enabled = at > 0) { at-- }

        Column(Modifier.fillMaxSize().background(bg).systemBarsPadding().padding(horizontal = 24.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(3.dp).background(line, RoundedCornerShape(2.dp))) {
                    Box(Modifier.fillMaxWidth((at + 1f) / (steps.size - 1).coerceAtLeast(1)).height(3.dp).background(gold, RoundedCornerShape(2.dp)))
                }
                Spacer(Modifier.width(12.dp))
                TextButton(onClick = { if (step == Step.USES) save(); onDone(picked()) }) { T("略過", 14.sp, sub) }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(20.dp))
                when (step) {
                    Step.USES -> {
                        T("你想怎麼記帳？", 26.sp, text, FontWeight.SemiBold)
                        Spacer(Modifier.height(20.dp))
                        Choice(Icons.Outlined.EditNote, "手動記帳", on = true, locked = true) {}
                        Choice(Icons.Outlined.NotificationsActive, "通知自動記帳", on = notif) { notif = !notif }
                        Choice(Icons.Outlined.ShowChart, "股票與投資", on = stocks) { stocks = !stocks }
                        Spacer(Modifier.height(8.dp))
                        T("往來分帳、支出地圖、AI 助理可稍後於設定開啟", 13.sp, sub)
                    }
                    Step.NOTIF_ACCESS -> {
                        T("開啟通知存取", 26.sp, text, FontWeight.SemiBold)
                        Spacer(Modifier.height(20.dp))
                        listOf("讀取銀行與支付 App 的付款通知", "只在手機上辨識，不會上傳", "可指定要讀取哪些 App").forEach {
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = gold)
                                Spacer(Modifier.width(12.dp))
                                T(it, 16.sp, text)
                            }
                        }
                    }
                    Step.HOME -> {}
                }
            }
            val primary = if (step == Step.NOTIF_ACCESS) "開啟通知存取" else "下一步"
            Button(
                onClick = {
                    if (step == Step.NOTIF_ACCESS) {
                        if (TxnNotificationListener.isEnabled(ctx)) afterAccess()
                        else { waiting = true; TxnNotificationListener.openSettings(ctx) }
                    } else next()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = text, contentColor = Color(0xFF111111)),
            ) { T(primary, 16.sp, Color(0xFF111111), FontWeight.SemiBold) }
            Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
                if (step == Step.NOTIF_ACCESS) TextButton(onClick = { next() }) { T("稍後", 14.sp, sub) }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    @Composable
    private fun Choice(icon: ImageVector, title: String, on: Boolean, locked: Boolean = false, toggle: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp).heightIn(min = 72.dp)
                .background(card, RoundedCornerShape(16.dp))
                .border(1.5.dp, if (on) gold else line, RoundedCornerShape(16.dp))
                .clickable(enabled = !locked, role = Role.Checkbox, onClick = toggle)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, null, Modifier.size(26.dp), tint = if (on) gold else sub)
            Box(Modifier.weight(1f)) { T(title, 17.sp, text, FontWeight.Medium) }
            Box(
                Modifier.size(24.dp).background(if (on) gold else Color.Transparent, CircleShape)
                    .border(1.5.dp, if (on) gold else sub, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = Color(0xFF111111)) }
        }
    }

    @Composable
    private fun T(s: String, size: androidx.compose.ui.unit.TextUnit, color: Color, weight: FontWeight? = null) =
        Text(s, fontSize = size, color = color, fontWeight = weight, fontFamily = FontFamily.SansSerif)
}
