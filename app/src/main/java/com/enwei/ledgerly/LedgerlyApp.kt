package com.enwei.ledgerly

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.enwei.ledgerly.data.AppDatabase
import com.enwei.ledgerly.data.Repository
import com.enwei.ledgerly.data.SettingsStore
import com.enwei.ledgerly.data.clearDebtMerchants
import com.enwei.ledgerly.data.dropZeroAdvanceExpenses
import com.enwei.ledgerly.data.keyLegacyAdvances
import com.enwei.ledgerly.data.retryOfflineNotifications
import com.enwei.ledgerly.data.revertPayerExpense
import com.enwei.ledgerly.data.runFeeRebates
import com.enwei.ledgerly.data.runRecurring
import com.enwei.ledgerly.work.SyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.FlowPreview::class)
class LedgerlyApp : Application() {
    lateinit var repo: Repository
        private set
    private var changeBackupJob: kotlinx.coroutines.Job? = null
    /** 投資助理的新聞資料集 */
    lateinit var news: com.enwei.ledgerly.data.NewsDataset
        private set
    /**
     * App 層級的背景工作。任何一個工作出錯只記錄下來，不讓整個 App 閃退
     * （沒有這個處理器時，背景 coroutine 的例外會直接讓 App 結束）。
     */
    val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default +
            kotlinx.coroutines.CoroutineExceptionHandler { _, e -> android.util.Log.e("LedgerlyApp", "Background task failed", e) },
    )

    override fun onCreate() {
        super.onCreate()
        instance = this
        // 閃退時把原因存起來，下次開 App 顯示（可以複製給開發者），再交給系統原本的處理
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                val trace = com.enwei.ledgerly.security.VaultCrypto.redactSecrets(
                    android.util.Log.getStackTraceString(e).take(6000),
                )
                java.io.File(filesDir, CRASH_FILE).writeText(
                    "版本 ${packageManager.getPackageInfo(packageName, 0).versionName} · Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT}) · " +
                        java.text.SimpleDateFormat("yyyy/M/d HH:mm:ss", java.util.Locale.TAIWAN).format(java.util.Date()) +
                        " · 執行緒 ${t.name}\n\n" + trace,
                )
            }
            previous?.uncaughtException(t, e)
        }
        repo = Repository(AppDatabase.build(this), SettingsStore(this))
        // 桌面小工具、背景工作在沒開 App 時也用正確的基準幣別決定小數位
        com.enwei.ledgerly.core.Money.displayBase = repo.settings.value.baseCurrency
        news = com.enwei.ledgerly.data.NewsDataset(this)
        com.enwei.ledgerly.ui.I18n.init(this, repo.settings.value.language)
        com.enwei.ledgerly.core.TaiwanHolidays.update(com.enwei.ledgerly.data.HolidayCache.decode(repo.settings.value.holidayCache))
        com.enwei.ledgerly.core.TaiwanHolidays.setExtra(com.enwei.ledgerly.data.TyphoonDays.decode(repo.settings.value.typhoonDays))
        com.enwei.ledgerly.ui.applyAppLocale(this, repo.settings.value.language)
        // 通知分成記帳、投資、系統三大類，七種各自一個頻道
        com.enwei.ledgerly.notify.AppNotices.createChannels(this)
        appScope.launch {
            repo.ensureSeedData()
            // 先載入手機裡存的台股清單，股票頁一打開就有中文名稱與上市／上櫃標示
            if (repo.settings.value.featureStocks) launch { runCatching { com.enwei.ledgerly.net.TwData.stockList(this@LedgerlyApp) } }
            repo.runRecurring()
            repo.runFeeRebates()
            runCatching { repo.moveAutoDividendsToBroker() }
            runCatching { repo.keyLegacyAdvances() }
            runCatching { repo.revertPayerExpense() }
            runCatching { repo.dropZeroAdvanceExpenses() }
            // 新工具「巨集」：放進工具頁一次（使用者之後移除就不再加回）
            if (!repo.settings.value.macroToolAdded) repo.settings.update { s ->
                s.copy(macroToolAdded = true, toolOrder = if ("macros" in s.toolOrder) s.toolOrder else
                    s.toolOrder.indexOf("recurring").let { i -> if (i >= 0) s.toolOrder.take(i + 1) + "macros" + s.toolOrder.drop(i + 1) else s.toolOrder + "macros" })
            }
        }
        SyncWorker.schedule(this)
        SyncWorker.scheduleTyphoon(this)
        // 打開 App 時也檢查一次颱風停班公告
        appScope.launch { runCatching { SyncWorker.refreshTyphoon(repo) } }
        com.enwei.ledgerly.work.NewsWorker.schedule(this)
        // 通知格式庫與商家字典：先讀快取，排定期下載，開 App 時也更新一次
        com.enwei.ledgerly.data.ServerRules.load(this)
        com.enwei.ledgerly.work.RulesWorker.schedule(this)
        // 商店地圖：每週在 Wi-Fi 下檢查；查詢時才讀進記憶體
        com.enwei.ledgerly.net.StoreMapClient.init(this)
        com.enwei.ledgerly.net.EdgeNotifClient.init(this)
        com.enwei.ledgerly.work.PlacesWorker.schedule(this)
        appScope.launch {
            repo.settings.flow.map { it.featureNotif }.distinctUntilChanged().collect { enabled ->
                if (enabled && !com.enwei.ledgerly.net.EdgeNotifClient.downloaded(this@LedgerlyApp)) {
                    com.enwei.ledgerly.work.PlacesWorker.scheduleEdgeModel(this@LedgerlyApp)
                }
            }
        }
        appScope.launch { runCatching { com.enwei.ledgerly.net.FeedClient.syncRules(this@LedgerlyApp, repo.settings.value.aiWifiOnly) } }
        // 每日報告與推薦檢討：依使用者設定的時間排程，設定一改就重排
        appScope.launch {
            repo.settings.flow.map { s ->
                listOf(s.featureStocks, s.advisorDaily, s.aiEnabled, s.reportTimeMin, s.reportDays, s.reportSkipHolidays, s.pickAutoReview, s.pickReviewTimeMin)
            }.distinctUntilChanged().collect { com.enwei.ledgerly.work.ReportSchedule.schedule(this@LedgerlyApp) }
        }
        // 開 App 時發現錯過了今天的報告時間（背景排程被系統延後）：補產生
        appScope.launch {
            kotlinx.coroutines.delay(5_000)
            val s = repo.settings.value
            if (s.featureStocks && com.enwei.ledgerly.net.GroqAi.enabled &&
                com.enwei.ledgerly.work.ReportSchedule.overdue(s, news.load().report?.createdAt ?: 0L)) {
                com.enwei.ledgerly.work.ReportJob.start(this@LedgerlyApp, refreshOnly = false, userInitiated = false)
            }
        }
        // 恢復網路時：重新判讀沒網路時收到、規則看不懂的通知
        runCatching {
            getSystemService(android.net.ConnectivityManager::class.java).registerDefaultNetworkCallback(object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    appScope.launch {
                        kotlinx.coroutines.delay(3000)
                        repo.retryOfflineNotifications()
                        if (com.enwei.ledgerly.net.Cloud.configured && com.enwei.ledgerly.net.Cloud.user.value != null) {
                            runCatching { com.enwei.ledgerly.data.Friends.sync() }
                        }
                    }
                }
            })
        }
        // 背景排程延後 1.2s，不阻擋冷啟動首幀；同時在首幀完成後預熱 MapLibre 與商店地圖，消除首次開啟記一筆／地圖時的卡頓
        // 下次開 App 時資料庫能更快打開（只在第一次或檔案換過時才會真的執行）
        appScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(8_000L)
            com.enwei.ledgerly.security.DatabaseVault.prepareFastKey(this@LedgerlyApp)
        }
        appScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(1_200L)
            com.enwei.ledgerly.work.StockAlertWorker.schedule(this@LedgerlyApp)
            com.enwei.ledgerly.work.BackupWorker.schedule(this@LedgerlyApp)
            if (com.enwei.ledgerly.net.Cloud.configured) {
                com.enwei.ledgerly.work.FriendWorker.schedule(this@LedgerlyApp)
            }
        }
        appScope.launch(Dispatchers.Main) {
            kotlinx.coroutines.delay(2_000L)
            runCatching { org.maplibre.android.MapLibre.getInstance(applicationContext) }
        }
        appScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(2_600L)
            runCatching { com.enwei.ledgerly.net.StoreMapClient.map }
        }
        // 交易、帳戶、分類、週期、股票一有變動：前景 10 秒防抖立即上傳 Google 雲端，並排程 25 秒背景保底
        repo.db.invalidationTracker.addObserver(object : androidx.room.InvalidationTracker.Observer(
            arrayOf("transactions", "accounts", "categories", "recurring", "stock_trades"),
        ) {
            override fun onInvalidated(tables: Set<String>) {
                com.enwei.ledgerly.work.BackupWorker.runAfterChange(this@LedgerlyApp)
                changeBackupJob?.cancel()
                changeBackupJob = appScope.launch {
                    kotlinx.coroutines.delay(10_000L)
                    val st = com.enwei.ledgerly.net.DriveBackup.state.value
                    if (st.enabled && com.enwei.ledgerly.net.Cloud.user.value != null && !st.needsAuth) {
                        val r = com.enwei.ledgerly.net.DriveBackup.backupAfterChange(this@LedgerlyApp)
                        if (r.isSuccess) {
                            com.enwei.ledgerly.work.BackupWorker.cancelPendingChange(this@LedgerlyApp)
                        }
                    }
                }
            }
        })
        // 一次性：舊版寫在商家欄的往來說法清掉（改為依方向自動顯示）
        getSharedPreferences("migrations", MODE_PRIVATE).let { m ->
            if (!m.getBoolean("debt_merchant", false)) appScope.launch {
                runCatching { repo.clearDebtMerchants() }.onSuccess { m.edit().putBoolean("debt_merchant", true).apply() }
            }
        }
        // 好友與共用帳：讀回登入狀態，背景定時檢查好友傳來的帳
        com.enwei.ledgerly.net.Cloud.load()
        if (com.enwei.ledgerly.net.Cloud.configured) {
            appScope.launch { com.enwei.ledgerly.data.Friends.sync() }
        }
        // 資料有變動就更新桌面小工具
        appScope.launch {
            repo.transactions.debounce(1500).collect { com.enwei.ledgerly.widget.Widgets.refreshAll(this@LedgerlyApp) }
        }
    }

    companion object {
        const val CRASH_FILE = "last_crash.txt"
        const val CHANNEL_RECORDS = "records"
        const val CHANNEL_ALERTS = "reports"
        const val CHANNEL_PROGRESS = "progress"
        const val CHANNEL_UPDATES = "updates"
        lateinit var instance: LedgerlyApp
            private set
        val repo get() = instance.repo
        val news get() = instance.news
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) com.enwei.ledgerly.net.StoreMapClient.release()
    }
}
