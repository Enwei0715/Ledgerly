package com.enwei.moneymanager.data

import com.enwei.moneymanager.core.feed.FeedDigest
import com.enwei.moneymanager.core.feed.FeedItem
import com.enwei.moneymanager.core.feed.FeedReport
import com.enwei.moneymanager.core.feed.FeedSync

/** 共用伺服器的新聞資料 → 手機資料集（純轉換，不讀寫檔案）。 */
object FeedImport {
    fun toNewsItem(f: FeedItem): NewsItem = NewsItem(
        id = f.id, title = f.title, content = f.content, contentLevel = f.contentLevel, source = f.source, epochSec = f.epochSec,
        tagged = f.tagged, local = f.local, symbols = f.symbols, theme = NewsFilter.themeName(f.theme), sentiment = f.sentiment,
        importance = f.importance, note = f.note, url = f.url, duplicateCount = f.duplicateCount.coerceAtLeast(1),
        dims = f.dims, tier = f.tier, official = f.official, singleSource = f.singleSource, origin = "server",
    )

    /**
     * 伺服器項目依 id 覆蓋手機上的；其他都保留（伺服器每次只列前 400 則，沒列出不代表撤下），
     * 超過保留天數的刪掉。
     */
    fun mergeItems(local: List<NewsItem>, incoming: List<NewsItem>, nowSec: Long): List<NewsItem> {
        val keepSince = nowSec - NewsDataset.KEEP_DAYS * 86_400L
        return FeedSync.mergeById(local, incoming, { it.id }, { true })
            .filter { it.epochSec >= keepSince }.sortedByDescending { it.epochSec }
    }

    /** 重點對應到這個區塊在手機上的每一則新聞：不在手機上的來源拿掉，沒被涵蓋的新聞自成一點。 */
    fun coverDigest(day: String, theme: String, points: List<DigestPoint>, updatedAt: Long, items: List<NewsItem>): ThemeDigest {
        val ids = items.map { it.id }.toSet()
        val seen = HashSet<String>()
        val kept = points.mapNotNull { p ->
            val src = p.sourceIds.filter { it in ids && seen.add(it) }
            if (src.isEmpty()) null else p.copy(sourceIds = src, count = src.size)
        }
        val missing = items.filter { it.id !in seen }.sortedByDescending { it.importance }
            .map { DigestPoint(it.note.ifBlank { it.title.substringBeforeLast(" - ") }.take(80), it.symbols, it.sentiment, it.duplicateCount, listOf(it.id)) }
        return ThemeDigest(day, theme, items.size, kept + missing, updatedAt, newsGroupHash(items), v = 2)
    }

    /** 伺服器的題材重點寫入對應的「日期|題材」區塊（同一個統一寫法的題材合併）。 */
    fun mergeDigests(existing: Map<String, ThemeDigest>, server: List<FeedDigest>, items: List<NewsItem>): Map<String, ThemeDigest> {
        val blocks = items.filter { it.tagged }.groupBy { "${it.day()}|${it.theme}" }
        val out = existing.toMutableMap()
        server.groupBy { "${it.day}|${NewsFilter.themeName(it.theme)}" }.forEach { (key, ds) ->
            val list = blocks[key].orEmpty()
            if (list.isEmpty()) return@forEach
            val points = ds.flatMap { d -> d.points.map { DigestPoint(it.text, it.symbols, it.sentiment, it.count, it.sourceIds) } }
            out[key] = coverDigest(key.substringBefore('|'), key.substringAfter('|'), points, ds.maxOf { it.updatedAt }, list)
        }
        return out
    }

    /**
     * 伺服器資料寫入資料集：新聞依 id 合併、題材重點對應到手機上的新聞、市場報告寫入大局。
     * 讀的是快取（[com.enwei.moneymanager.net.FeedClient.SyncResult.error] 不是 null）時不更新蒐集時間，
     * 每日報告才會知道資料不是最新的。
     */
    fun applyTo(st: NewsStore, r: com.enwei.moneymanager.net.FeedClient.SyncResult, nowSec: Long, nowMs: Long): NewsStore {
        val news = r.news ?: return st
        val items = mergeItems(st.items, news.items.map(::toNewsItem), nowSec)
        val keep = java.time.Instant.ofEpochSecond(nowSec).atZone(java.time.ZoneId.of("Asia/Taipei")).toLocalDate()
            .minusDays(NewsDataset.KEEP_DAYS.toLong()).toString()
        val digests = mergeDigests(st.digests, r.digests.flatMap { it.digests }, items).filterValues { it.day > keep }
        val report = r.report?.report
        return st.copy(
            items = items, digests = digests, lastCollect = if (r.error == null) nowMs else st.lastCollect,
            overview = report?.let(::overviewOf)?.takeIf { it.isNotEmpty() } ?: st.overview,
            overviewAt = if (report != null) report.createdAt else st.overviewAt,
        )
    }

    /** 手機蒐集到同一則新聞時：內容可更新，伺服器的來源與標記保留。 */
    fun keepServerFields(current: NewsItem, merged: NewsItem): NewsItem =
        if (current.origin != "server") merged
        else merged.copy(origin = current.origin, tier = current.tier, official = current.official, singleSource = current.singleSource, dims = current.dims)

    /** 公共市場報告 → 市場大局條列（摘要在第一行）。 */
    fun overviewOf(r: FeedReport): List<String> = (listOf(r.summary) + r.overview).map(String::trim).filter(String::isNotEmpty)
}
