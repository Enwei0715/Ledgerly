package com.enwei.moneymanager.data

import com.enwei.moneymanager.MoneyApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 推薦股票的檢討：用目前股價算出每檔推薦後的漲跌，交給 AI 寫出「之後選股要照做的規則」，
 * 存成 [PickLesson]；每日報告產生時會套用（見 Advisor）。畫面上的「重新檢討」與每天收盤後的自動檢討都走這裡。
 */
object PickReview {
    /** 推薦追蹤的一檔：這段期間第一次推薦的日期與價格、被推薦幾次、到現在的漲跌（%） */
    data class Track(val day: Long, val pick: StockPick, val times: Int, val ret: Double?)

    /** 近 [days] 天推薦過的股票（同一天同一檔只算一次，取第一次的價格） */
    fun rows(store: NewsStore, days: Int, today: Long = java.time.LocalDate.now().toEpochDay()): List<Pair<Long, StockPick>> {
        val seen = HashSet<String>()
        return (listOfNotNull(store.report) + store.history).filter { it.day >= today - days }.sortedBy { it.createdAt }
            .flatMap { rep -> rep.picks.filter { it.price != null && it.price > 0 && seen.add("${rep.day}|${it.symbol}") }.map { rep.day to it } }
    }

    /** 目前股價：App 已存的報價＋即時報價（最多等 15 秒），查不到的用證交所／櫃買中心收盤價 */
    suspend fun prices(symbols: List<String>): Map<String, Double> = withContext(Dispatchers.IO) {
        val saved = runCatching { MoneyApp.repo.quotes.first() }.getOrDefault(emptyList())
            .filter { it.key.startsWith("TW:") }.associate { it.key.removePrefix("TW:") to it.price }
        if (symbols.isEmpty()) return@withContext saved
        val live = withTimeoutOrNull(15_000) {
            runCatching { com.enwei.moneymanager.net.QuoteService.fetch(symbols.map { com.enwei.moneymanager.core.Market.TW to it }) }.getOrNull()
        }.orEmpty().associate { it.key.substringAfter(':') to it.price }
        val missing = symbols.filter { it !in live }
        val board = if (missing.isEmpty()) emptyMap() else runCatching { com.enwei.moneymanager.net.MarketScan.board() }.getOrDefault(emptyList())
            .filter { it.code in missing }.associate { it.code to it.close }
        saved + board + live
    }

    fun tracks(rows: List<Pair<Long, StockPick>>, prices: Map<String, Double>): List<Track> =
        rows.groupBy { it.second.symbol }.map { (_, l) ->
            val f = l.minBy { it.first }
            Track(f.first, f.second, l.size, prices[f.second.symbol]?.takeIf { it > 0 }?.let { (it / f.second.price!! - 1) * 100 })
        }.sortedByDescending { it.ret ?: -999.0 }

    /**
     * 檢討並存下新的選股規則。成功回傳新的規則；沒有推薦紀錄、查不到股價或 AI 無法完成時回傳失敗（含原因）。
     */
    suspend fun run(days: Int = 30): Result<PickLesson> = runCatching {
        val store = MoneyApp.news.load()
        val rows = rows(store, days)
        require(rows.isNotEmpty()) { "近 $days 天沒有推薦紀錄" }
        val withRet = tracks(rows, prices(rows.map { it.second.symbol }.distinct())).filter { it.ret != null }
        require(withRet.isNotEmpty()) { "無法取得目前股價" }
        val lesson = store.pickLesson
        val avg = withRet.map { it.ret!! }.average()
        val upN = withRet.count { it.ret!! > 0 }
        val groups = withRet.groupBy { it.pick.style.ifBlank { "其他" } }.entries.joinToString("；") { (st, l) ->
            "$st ${l.size} 檔平均 ${"%+.1f".format(l.map { it.ret!! }.average())}%、上漲 ${l.count { it.ret!! > 0 }}/${l.size}"
        }
        val lines = withRet.take(40).joinToString("\n") { s ->
            "${java.time.LocalDate.ofEpochDay(s.day)} ${s.pick.symbol} ${s.pick.name}（${s.pick.style}，推薦 ${s.times} 次）理由：${s.pick.reason.take(40)}；推薦價 ${s.pick.price} → ${"%+.1f".format(s.ret)}%"
        }
        val stats = "平均 ${"%+.1f".format(avg)}%，上漲 $upN/${withRet.size} 檔"
        val data = "近 $days 天推薦表現：$stats。分組：$groups" +
            (lesson?.stats?.takeIf { it.isNotBlank() }?.let { "\n上一次檢討時的成績：$it" } ?: "") + "\n$lines"
        val r = com.enwei.moneymanager.net.GroqAi.reviewPicks(data, lesson?.rules.orEmpty())
            ?: throw IllegalStateException("AI 暫時無法完成檢討：${com.enwei.moneymanager.net.GroqAi.lastError ?: "沒有回應"}")
        PickLesson(System.currentTimeMillis(), days, r.first, r.second, stats).also { l -> MoneyApp.news.update { it.copy(pickLesson = l) } }
    }
}
