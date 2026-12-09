package com.enwei.moneymanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.enwei.moneymanager.MoneyApp
import com.enwei.moneymanager.ui.AppText
import kotlinx.coroutines.launch

/** 新手導覽：第一次開啟 App 時顯示，之後可從「設定 → 關於 → 新手導覽」再看一次。 */
object Onboarding {
    /** 要不要顯示導覽（設定頁可以手動打開） */
    val show = mutableStateOf(false)

    /**
     * 新安裝第一次開啟：歡迎畫面 → 新手設定（最多三步）→ 首頁與聚光燈導覽。
     * 從設定重看導覽（[show]）時略過歡迎畫面。整頁蓋在 App 上。
     */
    @Composable
    fun Host(onOpen: (String) -> Unit) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val settings by MoneyApp.repo.settings.flow.collectAsStateWithLifecycle()
        // 尚未完成導覽時第一個畫面就蓋上（不等 LaunchedEffect，避免先閃過首頁）
        if (!show.value && settings.onboarded) return
        val newInstall = !settings.onboarded
        var welcomed by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(!newInstall) }
        fun finish(picked: Set<String>?) {
            show.value = false
            MoneyApp.repo.settings.update { it.copy(onboarded = true) }
            // 新手導覽已介紹全部功能：更新內容不再另外跳出
            WhatsNew.markAll()
            // 歡迎畫面選的語言：導覽結束才套用到系統（桌面 App 名稱跟著切換）。
            // 選「從備份還原」時不套用：套用會重建畫面而失去前往備份頁；下次開啟 App 時會自動套用。
            if (picked != null) {
                com.enwei.moneymanager.ui.applyAppLocale(ctx, MoneyApp.repo.settings.value.language)
                Coach.start(MoneyApp.repo.settings.value, picked, short = true)
            }
        }
        Box(Modifier.fillMaxSize().clickable(interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { }) {
            if (!welcomed) WelcomeCoin.Screen(onStart = { welcomed = true }, onRestore = { finish(null); onOpen("backup") })
            else BeginnerSetup.Screen(newInstall) { picked -> finish(picked) }
        }
    }

}
