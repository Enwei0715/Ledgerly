package com.enwei.ledgerly.work

import com.enwei.ledgerly.data.guardRule
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.MarketHours
import com.enwei.ledgerly.data.advisorSnapshot
import com.enwei.ledgerly.data.prefetchScores
import com.enwei.ledgerly.data.scoreTargets
import com.enwei.ledgerly.data.saveGuardPeaks
import com.enwei.ledgerly.data.quoteKey
import com.enwei.ledgerly.net.QuoteService
import com.enwei.ledgerly.ui.bi
import com.enwei.ledgerly.ui.tr
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 盤中股價提醒（每 15 分鐘，依各交易所自己的開盤時間）：
 * 自己設的目標價／停損價，以及依紀律算出的動態停損、移動停利、分批停利。同一件事一天只通知一次。
 */
class StockAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = LedgerlyApp.repo
        val s = repo.settings.value
        // 觀察清單與持股的評分：每個交易日收盤後算一次存起來（已是最新的略過，不會每 15 分鐘重算）
        if (s.featureStocks) runCatching { repo.prefetchScores(repo.scoreTargets()) }
        if (!s.stockAlertsOn && s.priceAlerts.isEmpty()) return Result.success()
        val now = Instant.now()
        val twOpen = MarketHours.isOpen("2330", now)
        // 台股盤中也順便補看國外的提醒：手機半夜休眠時，背景工作可能整段沒跑到
        val alerts = s.priceAlerts.keys.filter { twOpen || MarketHours.isOpen(it, now) }
        if (twOpen || alerts.isNotEmpty()) runCatching { check(applicationContext, alerts, twOpen) }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<StockAlertWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("stock-alerts", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        /** 檢查一次並發出通知。[alerts]：這次要看的到價提醒；[holdings]：是否一起檢查台股持股的紀律與除權息。 */
        private suspend fun check(context: Context, alerts: List<String>, holdings: Boolean) {
            val repo = LedgerlyApp.repo
            val s = repo.settings.value
            if (!s.featureStocks) return
            val today = LocalDate.now().toEpochDay()
            val held = if (holdings) repo.advisorSnapshot(fetch = true).holdings else emptyList()
            val symbols = (held.map { it.symbol } + alerts).distinct()
            if (symbols.isEmpty()) return
            val quotes = QuoteService.fetch(symbols.map { com.enwei.ledgerly.core.marketOf(it) to it })
            if (quotes.isNotEmpty()) repo.saveQuotes(quotes)
            val price = quotes.associate { it.key to it.price }
            val quotedAt = quotes.associate { it.key to it.updatedAt }
            val fired = s.alertsFired.toMutableMap()
            val out = ArrayList<Triple<String, String, String>>()
            fun fire(sym: String, kind: String, title: String, text: String, day: Long = today) {
                val key = "$sym:$kind"
                if (fired[key] == day) return
                fired[key] = day
                out += Triple(sym, title, text)
            }
            alerts.forEach { sym ->
                val a = s.priceAlerts[sym] ?: return@forEach
                val key = quoteKey(com.enwei.ledgerly.core.marketOf(sym), sym)
                val p = price[key] ?: return@forEach
                // 以報價當天為準：美股一個交易日跨過台灣午夜、或遇到休市，都不會重複通知
                val day = MarketHours.tradingDay(sym, Instant.ofEpochMilli(quotedAt.getValue(key))).toEpochDay()
                val now = "%.2f".format(p)
                if (a.target != null && p >= a.target) "%.2f".format(a.target).let {
                    fire(sym, "target", bi("$sym 達到目標價", "$sym reached your target"), bi("現價 $now，已達你設定的目標 $it。", "Now $now, at or above your target of $it."), day)
                }
                if (a.stop != null && p <= a.stop) "%.2f".format(a.stop).let {
                    fire(sym, "stop", bi("$sym 跌破停損價", "$sym fell to your stop price"), bi("現價 $now，已低於你設定的停損價 $it。", "Now $now, at or below your stop price of $it."), day)
                }
            }
            // 保本＋移動停利：換上即時價重算，跌破停利價／減碼價／60 分 K 均線時通知
            val peaks = HashMap<String, Double?>()
            if (s.stockAlertsOn && s.investPlan.disciplineOn && s.investPlan.guardOn) held.forEach { h ->
                val gi = h.guardInput ?: return@forEach
                val p = price[quoteKey(Market.TW, h.symbol)] ?: return@forEach
                val g = com.enwei.ledgerly.core.ProfitGuard.advise(gi.copy(price = p), s.investPlan.guardRule())
                peaks[h.symbol] = g.peak
                if (g.triggered) fire(h.symbol, "guard-${g.action.name}", "${h.symbol} ${h.name.orEmpty()}：${g.action.label}", "${g.note}，建議賣 ${g.sellShares.toLong()} 股")
            }
            if (peaks.isNotEmpty()) repo.saveGuardPeaks(peaks)
            if (s.stockAlertsOn && s.investPlan.disciplineOn && !s.investPlan.guardOn) held.forEach { h ->
                val p = price[quoteKey(Market.TW, h.symbol)] ?: h.price ?: return@forEach
                val ad = com.enwei.ledgerly.core.Discipline.advise(h.style, h.avgCost, p, maxOf(h.peak ?: p, p), s.investPlan.let {
                    com.enwei.ledgerly.core.DisciplineRule(it.shortStopPct, it.shortTrailPct, it.longTrailPct, it.takeProfitPct)
                })
                when {
                    ad.triggered -> fire(h.symbol, "rule-${ad.action}", "${h.symbol} ${h.name.orEmpty()}：${ad.action}", ad.note)
                    ad.action.contains("停利") -> fire(h.symbol, "tp", "${h.symbol} ${h.name.orEmpty()}：${ad.action}", ad.note)
                }
            }
            // 持股即將除權息（3 天內）：提醒一次
            held.forEach { h ->
                val key = Market.TW to h.symbol.uppercase()
                if (!repo.dividendCache.containsKey(key)) runCatching { QuoteService.fetchDividends(Market.TW, h.symbol) }.getOrNull()?.let { repo.dividendCache[key] = it }
                repo.dividendCache[key]?.firstOrNull { it.exEpochDay in today..(today + 3) }?.let { e ->
                    fire(h.symbol, "exdiv-${e.exEpochDay}", "${h.symbol} ${h.name.orEmpty()} 即將除權息",
                        "${LocalDate.ofEpochDay(e.exEpochDay)} 除權息" + (e.perShare.takeIf { it > 0 }?.let { "，每股現金 ${"%.2f".format(it)} 元，約可領 ${"%,.0f".format(it * h.shares)} 元" } ?: ""))
                }
            }
            // 只保留近 7 天的紀錄
            repo.settings.update { it.copy(alertsFired = fired.filterValues { d -> today - d <= 7 }) }
            if (out.isEmpty()) return
            out.forEach { (sym, title, text) ->
                com.enwei.ledgerly.notify.AppNotices.show(context, com.enwei.ledgerly.notify.NoticeKind.STOCK, 9400 + Math.floorMod(sym.hashCode(), 500),
                    com.enwei.ledgerly.notify.AppNotices.builder(context, com.enwei.ledgerly.notify.NoticeKind.STOCK, 9400 + Math.floorMod(sym.hashCode(), 500), tr(title), tr(text), "stock/$sym",
                        listOf(tr(text), tr("點選看 K 線與紀律"))).setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH))
            }
        }

        /** 背景檢查 GitHub 上是否有新版；有的話通知一次（點通知到更新頁）。 */
        suspend fun checkUpdate(context: Context) {
            val repo = LedgerlyApp.repo
            val s = repo.settings.value
            if (!s.notifyUpdates || !com.enwei.ledgerly.BuildConfig.SELF_UPDATE) return
            val r = runCatching { com.enwei.ledgerly.net.Updater.latest(s.githubToken) }.getOrNull() ?: return
            if (!com.enwei.ledgerly.net.Updater.isNewer(r) || r.versionCode <= s.updateNotified || r.versionCode == s.updateSkipped) return
            repo.settings.update { it.copy(updateNotified = r.versionCode) }
            com.enwei.ledgerly.notify.AppNotices.post(context, com.enwei.ledgerly.notify.NoticeKind.UPDATE, 9330, tr("有新版本") + " ${r.tag}", tr("點選前往更新"), "settings",
                com.enwei.ledgerly.ui.screens.parseNotes(r.notes).take(2).flatMap { (h, items) -> listOf("【$h】") + items.take(3).map { "・$it" } }
                    .ifEmpty { listOf(tr("點選前往更新")) })
        }
    }
}
