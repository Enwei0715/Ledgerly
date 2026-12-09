package com.enwei.moneymanager.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enwei.moneymanager.BuildConfig
import com.enwei.moneymanager.MoneyApp
import com.enwei.moneymanager.data.AppSettings
import com.enwei.moneymanager.net.Cloud
import com.enwei.moneymanager.ui.AppText

/**
 * 更新內容：已在使用的人更新後第一次開啟 App 時，列出還沒看過的新功能（可直接前往該頁，或略過）。
 * 新功能上線時在 [items] 最前面加一項（id 不可重複、不可改）；剛安裝的人走新手導覽，所有項目直接標為看過。
 * 日後可於「設定 → 關於 → 更新內容」重新查看。
 */
object WhatsNew {
    /** [need]：功能沒開（或此版本不能用）時不介紹；[route] 前往的頁面，null＝沒有專屬頁面 */
    data class Item(val id: String, val title: String, val body: String, val route: String? = null, val action: String = "前往", val need: (AppSettings) -> Boolean = { true })

    /** 新的在前 */
    val items = listOf(
        Item("theme4", "主題與設定", "恢復主題色、字體與圓角設定，並新增「黑金」主題；恢復原本的分頁、工具格與資產版面，設定合併為七大類。",
            route = "appearance"),
        Item("stockai1", "股票助理", "底部「投資」分頁即股票助理；個股頁也能直接問 AI 這檔股票。", "assistant", "前往股票助理", need = { it.featureStocks }),
        Item("shares1", "共用帳待確認", "好友傳來的共用帳改在帳本右上角「待確認」處理。", route = "pending"),
        Item("coin1", "記帳完成音效", "儲存一筆時，記帳畫面縮成一枚金幣並輕震，伴隨柔和提示音落入＋按鈕；可在「設定 › 功能與自動記帳」關閉。",
            route = "config"),
        Item("widgets3", "小工具設定", "在「設定 › 桌面小工具」可隱藏金額、調整背景透明度、支出期間、點擊動作與記一筆預設類型。",
            route = "config"),
        Item("widgets2", "桌面小工具改版", "小工具改用與 App 相同的深色金色配色；可在「設定 › 桌面小工具」直接加到桌面。",
            route = "config"),
        Item("friends2", "好友直接連到往來對象", "成為好友後自動對應往來對象，分帳與收付款會同步給對方；好友頁顯示應收、應付，點一下查看往來明細。",
            route = "friends", need = { it.featureSplit }),
        Item("vault3", "記一筆與設定改版", "記一筆改用固定圓角鍵盤，可直接按＋、−；設定整合為一頁，開關直接切換，不需填寫任何金鑰。",
            route = "config"),
        Item("vault2", "更大的字與新的收支顏色", "字體放大；收入金色、支出紅色、轉帳灰藍色，可於「明暗與大小」改回藍紅。「設定」移到「更多」最上方。",
            "appearance", "前往明暗與大小"),
        Item("vault1", "全新外觀", "深色金色外觀；四個分頁，中央金色按鈕隨時記一筆；工具整理為「更多」中的分組清單。",
            "txns", "開始使用"),
        Item("unhide1", "解除通知隱藏", "Android 15 起部分付款通知內容被系統隱藏：在帳理內一次設定即可恢復自動記帳，無須電腦或其他 App。",
            "unhide", "前往設定", need = { it.featureNotif && android.os.Build.VERSION.SDK_INT >= 35 }),
        Item("hidden-notice-1", "被隱藏的通知", "Android 15 起部分付款通知內容會被系統隱藏：帳理會放入待確認，可直接在通知上輸入金額。",
            "pending", "前往待確認", need = { it.featureNotif }),
        Item("ask-server-1", "問 AI", "沒有金鑰也能問 AI：送出前確認內容，只送出股票代號與問題。",
            "advisor:1", "前往問 AI", need = { it.featureStocks }),
        Item("format-report-1", "回報通知格式", "教會通知後，可選擇回報去識別化的格式，協助改善辨識。",
            "notif", "前往通知", need = { it.featureNotif }),
        Item("store-map-1", "商店地圖", "不用金鑰也能依位置推測店家：內建商店地圖（OpenStreetMap）。地圖於 Wi-Fi 下自動下載，在手機上查詢，位置不會上傳。",
            "merchants", "前往店家位置"),
        Item("local-sort-1", "整理不明花費", "不用 AI 也能整理不明花費：依商家規則、過去紀錄與商家字典推測分類，確認後才套用。",
            "pending", "前往待確認"),
        Item("dup-rule-1", "重複記帳判斷", "重複記帳改依「每個來源各數一次」判斷，不再使用 AI。同一筆消費由多個 App 通知時只記一筆；與手動記帳同日同額時列入待確認。",
            "pending", "前往待確認", need = { it.featureNotif }),
        Item("notify-rules-1", "通知辨識與商家分類", "通知辨識與商家分類由帳理伺服器定期更新，無須設定 AI 金鑰。",
            "notif", "前往通知", need = { it.featureNotif }),
        Item("api-limits-1", "查詢上限", "Google 與 Mapbox 查詢設每日、每月上限，不超過免費額度。超過上限時改用 OpenStreetMap，用量可在店家位置查看。",
            "merchants", "前往店家位置", need = { com.enwei.moneymanager.net.GooglePlaces.enabled || com.enwei.moneymanager.net.Mapbox.enabled }),
        Item("news-server-1", "新聞伺服器", "新聞改由帳理伺服器統一整理，無須設定 AI 金鑰。新聞標示官方公告、官方證實與單一來源，並新增國際財經新聞。",
            "advisor:2", "前往新聞", need = { it.featureStocks }),
        Item("avatar", "帳號頭像", "帳號入口移至「工具」頁右上角，登入後顯示 Google 頭像。加好友的結果直接顯示在輸入框下方。",
            "account", "前往帳號", need = { com.enwei.moneymanager.net.Cloud.configured }),
        Item("reportSchedule", "每日報告時間", "選股與持股動作的報告改在設定的時間產生（預設週一至週五 8:30，台股休市日略過），其他時間只整理新聞。每天收盤後自動檢討推薦的股票，結論套用至下一次報告。",
            "config?g=stocks", "設定時間", need = { it.featureStocks && it.aiEnabled }),
        Item("loanTab", "借貸", "新增交易上方新增「借貸」，可直接記錄借出、借入、收回欠款與償還欠款，不必先進入往來對象頁。借貸不計入支出或收入。",
            "txn/0?type=LOAN", "前往借貸", need = { it.featureSplit }),
        Item("drive", "Google 雲端備份", "登入帳號後開啟「每日自動備份」，資料會備份至你 Google 雲端硬碟中帳理專屬的空間；換手機時登入同一帳號即可還原。",
            "backup", "前往備份", need = { Cloud.configured }),
        Item("account", "App 帳號", "「工具」頁右上角的頭像為「帳號」，以 Google 帳號登入，作為好友、共用帳等雲端功能的共同帳號。記帳資料仍保存在手機。",
            "account", "前往帳號", need = { Cloud.configured }),
        Item("friends", "好友與共用帳", "以好友碼加入好友，並將往來對象綁定好友。分帳由其中一方記錄後，對方確認即自動入帳，雙方不必重複記帳。",
            "friends", "前往好友", need = { Cloud.configured && it.featureSplit }),
        Item("split2", "分帳與往來", "新增支出時，於「往來」選擇對象，再選付款人與分法（平均、份數、指定金額），最下方顯示誰應付誰多少。收款、付款與對帳單統一在往來對象頁操作。",
            "debts", "前往往來", need = { it.featureSplit }),
        Item("company", "公司概況", "股票頁的「公司概況」依主要業務、產品服務、主要市場與近況整理，並核對公司名稱，避免誤植為其他公司。",
            need = { it.featureStocks && it.aiEnabled }),
        Item("merchant", "店家建議", "輸入店家名稱時，曾記錄過的店家優先列出，並標示記錄次數與距離。", need = { it.locationHints }),
    )

    private val prefs by lazy { MoneyApp.instance.getSharedPreferences("whats_new", android.content.Context.MODE_PRIVATE) }
    /** 目前顯示中的項目；null＝不顯示 */
    val open = mutableStateOf<List<Item>?>(null)

    private fun unseen(s: AppSettings) = items.filter { !prefs.getBoolean(it.id, false) && it.need(s) }
    private fun mark(list: List<Item>) = prefs.edit().apply { list.forEach { putBoolean(it.id, true) } }.apply()
    /** 新安裝：新手導覽已介紹全部功能，更新內容不必再出現 */
    fun markAll() = mark(items)
    /** 「設定 → 關於 → 更新內容」：列出目前可用的全部項目 */
    fun showAll() { open.value = items.filter { it.need(MoneyApp.repo.settings.value) } }

    /** 在「有新版本」畫面按了立即更新：記下那版，更新後不再重複說明 */
    fun notesSeen(versionCode: Int) = prefs.edit().putInt("notesSeen", versionCode).apply()

    @Composable
    fun Host(onOpen: (String) -> Unit) {
        val settings by MoneyApp.repo.settings.flow.collectAsStateWithLifecycle()
        LaunchedEffect(settings.onboarded) {
            kotlinx.coroutines.delay(800)
            if (!settings.onboarded || !Popups.quiet()) return@LaunchedEffect
            val list = unseen(settings).takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
            // 更新前已在「有新版本」看過這版說明：不再出現第二個畫面（仍可在 設定 → 關於 → 更新內容 查看）
            if (!com.enwei.moneymanager.core.UpdateCheck.showWhatsNew(BuildConfig.VERSION_CODE, prefs.getInt("notesSeen", 0))) { mark(list); return@LaunchedEffect }
            open.value = list
        }
        val list = open.value ?: return
        fun close() { mark(list); open.value = null }
        UpdateSheet("更新內容", "帳理 ${BuildConfig.VERSION_NAME}", ::close, cards = {
            list.forEach { item ->
                AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.title, fontSize = AppText.section, fontWeight = FontWeight.SemiBold)
                        Text(item.body, fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        item.route?.let { r -> CardMore(item.action) { close(); onOpen(r) } }
                    }
                }
            }
        }) { Button(onClick = { close() }, modifier = Modifier.fillMaxWidth()) { Text("知道了") } }
    }
}
