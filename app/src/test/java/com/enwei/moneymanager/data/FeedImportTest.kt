package com.enwei.moneymanager.data

import com.enwei.moneymanager.core.feed.FeedDigest
import com.enwei.moneymanager.core.feed.FeedItem
import com.enwei.moneymanager.core.feed.FeedPoint
import com.enwei.moneymanager.core.feed.FeedReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedImportTest {
    private val now = 1_796_600_000L // 2026-12-07 台北
    private fun local(id: String, sec: Long = now) = NewsItem(id = id, title = "持股新聞$id", epochSec = sec, tagged = true, theme = "半導體")
    private fun server(id: String, sec: Long = now, theme: String = "半導體") =
        FeedItem(id = id, title = "伺服器$id", epochSec = sec, tagged = true, theme = theme, dims = listOf("科技"), tier = 2, official = true)

    @Test fun serverItemsAreTaggedAndMarked() {
        val n = FeedImport.toNewsItem(server("a"))
        assertTrue(n.tagged); assertEquals("server", n.origin); assertEquals(listOf("科技"), n.dims); assertTrue(n.official)
    }

    @Test fun oldDataDefaultsToLocalOrigin() {
        assertEquals("local", NewsItem(id = "x", title = "t").origin)
    }

    @Test fun mergeKeepsEveryItemWithinKeepDays() {
        // 伺服器每次只發布前 400 則：沒列出的不代表撤下，手機保留到保留天數
        val oldServer = FeedImport.toNewsItem(server("old", now - 3 * 86400))
        val notListed = FeedImport.toNewsItem(server("gone", now - 3600))
        val out = FeedImport.mergeItems(listOf(local("h"), oldServer, notListed), listOf(FeedImport.toNewsItem(server("a"))), nowSec = now)
        assertEquals(setOf("a", "h", "old", "gone"), out.map { it.id }.toSet())
    }

    @Test fun untaggedServerItemStaysUntagged() {
        assertFalse(FeedImport.toNewsItem(server("u").copy(tagged = false)).tagged)
    }

    @Test fun dailyCapCountsOnlyPhoneCollectedItems() {
        val serverDay = (1..300).map { FeedImport.toNewsItem(server("s$it", now - it)) }
        val mine = (1..5).map { local("m$it", now - it).copy(tagged = false) }
        assertTrue(NewsDataset.overDailyCap(serverDay + mine).isEmpty())
        val tooMany = (1..(NewsDataset.DAILY_CAP + 10)).map { local("x$it", now - it).copy(tagged = false) }
        assertEquals(10, NewsDataset.overDailyCap(serverDay + tooMany).size)
    }

    @Test fun mergeDropsItemsOlderThanKeepDays() {
        val out = FeedImport.mergeItems(listOf(local("ancient", now - 20 * 86400)), emptyList(), nowSec = now)
        assertTrue(out.isEmpty())
    }

    @Test fun serverDigestCoversEveryItemInItsBlock() {
        val a = FeedImport.toNewsItem(server("a")); val h = local("h")
        val day = a.day()
        val d = FeedDigest(key = "$day|半導體", day = day, theme = "半導體", count = 3, updatedAt = 5,
            points = listOf(FeedPoint("重點", sourceIds = listOf("a", "missing-on-phone"))))
        val m = FeedImport.mergeDigests(emptyMap(), listOf(d), listOf(a, h))
        val td = m.getValue("$day|半導體")
        assertEquals(2, td.v)
        assertEquals(setOf("a", "h"), td.points.flatMap { it.sourceIds }.toSet())
        assertEquals(2, td.count)
        assertFalse(NewsDataset.needsDigest(td, listOf(a, h)))
    }

    @Test fun reportBecomesOverviewLines() {
        val r = FeedReport(day = "2026-12-07", summary = "大局", overview = listOf("一", ""), createdAt = 9)
        assertEquals(listOf("大局", "一"), FeedImport.overviewOf(r))
    }

    private fun result(error: String?) = com.enwei.moneymanager.net.FeedClient.SyncResult(
        com.enwei.moneymanager.core.feed.FeedNews(1, "t", listOf(server("a"))), emptyList(), null, error)

    @Test fun cachedResultDoesNotCountAsFreshCollect() {
        val st = NewsStore(lastCollect = 5)
        assertEquals(5L, FeedImport.applyTo(st, result("目前不是 Wi-Fi，沿用上次下載的新聞"), now, 99).lastCollect)
        assertEquals(99L, FeedImport.applyTo(st, result(null), now, 99).lastCollect)
    }

    @Test fun phoneMergeKeepsServerFields() {
        val server = FeedImport.toNewsItem(server("a"))
        val merged = server.copy(content = "較長的內容", origin = "local", tier = 2, official = false, dims = emptyList())
        val kept = FeedImport.keepServerFields(server, merged)
        assertEquals("server", kept.origin); assertTrue(kept.official); assertEquals(listOf("科技"), kept.dims)
        assertEquals("較長的內容", kept.content)
    }

    @Test fun feedUrlCarriesVersionToBypassStaleCache() {
        assertTrue(com.enwei.moneymanager.net.FeedClient.urlOf("news/latest.json", "abc").endsWith("news/latest.json?v=abc"))
    }
}
