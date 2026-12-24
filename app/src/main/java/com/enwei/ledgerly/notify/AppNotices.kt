package com.enwei.ledgerly.notify

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.R
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.ui.MainActivity
import com.enwei.ledgerly.ui.tr

/**
 * App 自己發出的所有通知：分成三大類（記帳、投資、系統）共七種，
 * 每種有自己的系統通知頻道（可在系統設定個別調整聲音、震動），也可以在 App 的「設定 → 通知」個別關閉。
 * 上層功能關閉（例如股票、AI、通知自動記帳）時，底下的通知一律不發。
 */
enum class NoticeKind(
    val channel: String, val label: String, val desc: String, val group: String,
    val importance: Int, val category: String,
) {
    RECORDED("records", "自動記帳", "從通知記下的交易，可直接改分類", GROUP_LEDGER,
        NotificationManager.IMPORTANCE_LOW, NotificationCompat.CATEGORY_STATUS),
    BUDGET("budget", "預算提醒", "支出到預算 80%、100% 時各提醒一次", GROUP_LEDGER,
        NotificationManager.IMPORTANCE_DEFAULT, NotificationCompat.CATEGORY_REMINDER),
    SHARED("shared", "好友分帳", "好友傳來的分帳、還款與邀請", GROUP_LEDGER,
        NotificationManager.IMPORTANCE_DEFAULT, NotificationCompat.CATEGORY_SOCIAL),
    BILLS("bills", "卡費與借貸", "卡費繳款、扣款餘額不足、借貸到期", GROUP_LEDGER,
        NotificationManager.IMPORTANCE_DEFAULT, NotificationCompat.CATEGORY_REMINDER),
    STOCK("stock_alerts", "股價提醒", "停利、停損、目標價與除權息", GROUP_INVEST,
        NotificationManager.IMPORTANCE_HIGH, NotificationCompat.CATEGORY_ALARM),
    REPORT("reports", "投資報告", "報告完成或失敗、AI 助理回覆", GROUP_INVEST,
        NotificationManager.IMPORTANCE_DEFAULT, NotificationCompat.CATEGORY_MESSAGE),
    BACKUP("backup", "備份", "自動備份失敗時", GROUP_SYSTEM,
        NotificationManager.IMPORTANCE_DEFAULT, NotificationCompat.CATEGORY_ERROR),
    UPDATE("updates", "App 更新", "有新版本時", GROUP_SYSTEM,
        NotificationManager.IMPORTANCE_DEFAULT, NotificationCompat.CATEGORY_RECOMMENDATION),
    // GitHub 版設定步驟用：要在系統設定畫面上方跳出
    SETUP("setup_steps", "設定步驟", "設定過程中的步驟提示", GROUP_SYSTEM,
        NotificationManager.IMPORTANCE_HIGH, NotificationCompat.CATEGORY_STATUS);

    /** 上層功能有沒有開（關閉時這種通知不發、設定頁也不顯示） */
    fun available(s: AppSettings): Boolean = when (this) {
        RECORDED -> com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT && s.featureNotif
        STOCK -> s.featureStocks
        REPORT -> s.featureStocks && s.aiEnabled
        SHARED -> s.featureSplit
        BUDGET, BILLS, BACKUP -> true
        UPDATE -> com.enwei.ledgerly.BuildConfig.SELF_UPDATE
        // 只在使用者自己開始設定時發出，不列在通知設定裡
        SETUP -> false
    }

    /** App 內的開關（股價提醒沿用原本的「股價提醒」開關，關掉時連檢查都不做） */
    fun enabled(s: AppSettings): Boolean = available(s) && name !in s.noticeOff && (this != STOCK || s.stockAlertsOn)
}

const val GROUP_LEDGER = "g_ledger"
const val GROUP_INVEST = "g_invest"
const val GROUP_SYSTEM = "g_system"

object AppNotices {
    val groups = listOf(GROUP_LEDGER to "記帳", GROUP_INVEST to "投資", GROUP_SYSTEM to "系統")

    /** 建立頻道與分組；舊版的「提醒」頻道拆成預算、卡費、股價、報告四個後移除。 */
    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannelGroups(groups.map { (id, l) -> NotificationChannelGroup(id, tr(l)) })
        nm.createNotificationChannels(NoticeKind.entries.filter { com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT || (it != NoticeKind.RECORDED && it != NoticeKind.SETUP) }.map { k ->
            NotificationChannel(k.channel, tr(k.label), k.importance).apply { description = tr(k.desc); group = k.group }
        })
        runCatching { nm.deleteNotificationChannel("alerts") }
        // 已移除的通知：背景進度（新聞更新、報告產生中）只是過程，在 App 裡就看得到，不再推播
        runCatching { nm.deleteNotificationChannel("progress") }
    }

    /** 這種通知現在能不能發：App 內開關、系統總開關、系統頻道都要開著。 */
    fun allowed(context: Context, kind: NoticeKind): Boolean {
        if (!kind.enabled(LedgerlyApp.repo.settings.value)) return false
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return false
        return nm.getNotificationChannel(kind.channel)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** 點通知要打開的畫面：同一個 App 視窗切過去（不另開一份），每則通知各自的 requestCode 才不會互相覆蓋。 */
    fun openIntent(context: Context, route: String, requestCode: Int): PendingIntent = PendingIntent.getActivity(
        context, requestCode,
        Intent(context, MainActivity::class.java)
            .setAction("open:$route")
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(MainActivity.EXTRA_ROUTE, route),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * 統一版型（各品牌都看得清楚）：
     * - 標題要短：OPPO / vivo / 小米把時間放在標題同一行，標題大約 10 個字就被截斷，所以重點（金額、事件）放最前面。
     * - 摘要一行：三星、Pixel 收合時只顯示一行，OPPO 顯示兩行；第二重要的資訊放這裡。
     * - 展開後才列細節，不重複標題與摘要。
     * - 不用 subText、不自己分組：部分品牌（ColorOS、MIUI）會把小標擠成很長的一串，
     *   或在沒有群組摘要時把通知藏起來；交給系統自動分組最穩。
     * - 小圖示是單色剪影（各品牌都會自己上色），顏色只當重點色。
     * [route] 是點通知要打開的畫面。回傳 builder 給呼叫端加按鈕；用 [show] 發出。
     */
    fun builder(
        context: Context, kind: NoticeKind, id: Int, title: String, text: String, route: String,
        lines: List<String> = emptyList(), whenMs: Long? = null,
    ): NotificationCompat.Builder {
        val body = lines.filter { it.isNotBlank() }
        return NotificationCompat.Builder(context, kind.channel)
            .setSmallIcon(R.drawable.ic_stat_ledger)
            .setColor(0xFFF08A68.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(if (body.isEmpty()) text else (listOf(text) + body.filter { it != text }).joinToString("\n")),
            )
            .setCategory(kind.category)
            .setShowWhen(true)
            .setContentIntent(openIntent(context, route, id))
            .setAutoCancel(true)
            .addExtras(android.os.Bundle().apply { putString(EXTRA_ROUTE_KEY, route) })
            .apply { if (whenMs != null) setWhen(whenMs).setShowWhen(true) }
    }

    fun show(context: Context, kind: NoticeKind, id: Int, b: NotificationCompat.Builder) {
        if (!allowed(context, kind)) return
        context.getSystemService(NotificationManager::class.java).notify(id, b.build())
    }

    fun post(
        context: Context, kind: NoticeKind, id: Int, title: String, text: String, route: String,
        lines: List<String> = emptyList(), whenMs: Long? = null,
    ) = show(context, kind, id, builder(context, kind, id, title, text, route, lines, whenMs))

    /** 打開某個畫面時，收起相關、已經看到的通知。 */
    fun clearFor(context: Context, route: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        runCatching {
            nm.activeNotifications.filter { it.notification.contentIntent != null && it.tag == null }
                .filter { n -> n.notification.extras?.getString(EXTRA_ROUTE_KEY) == route }
                .forEach { nm.cancel(it.id) }
        }
    }

    const val EXTRA_ROUTE_KEY = "ledgerly.route"
}
