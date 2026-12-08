package com.enwei.moneymanager.core

import com.enwei.moneymanager.core.feed.FeedFile
import com.enwei.moneymanager.core.feed.FeedManifest
import com.enwei.moneymanager.core.feed.FeedNews
import com.enwei.moneymanager.core.feed.FeedDigestFile
import com.enwei.moneymanager.core.feed.FeedReportFile
import com.enwei.moneymanager.core.feed.FeedSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedTest {
    @Test fun unknownSchemaRejected() {
        assertFalse(FeedSync.accepts(2))
        assertFalse(FeedSync.accepts(0))
        assertTrue(FeedSync.accepts(1))
    }

    @Test fun changedListsOnlyDifferentFiles() {
        val a = FeedManifest(1, "t", listOf(FeedFile("news/latest.json", "t", "x"), FeedFile("m", "t", "y")))
        val b = a.copy(files = listOf(FeedFile("news/latest.json", "t2", "x2"), FeedFile("m", "t", "y")))
        assertEquals(listOf("news/latest.json"), FeedSync.changed(a, b).map { it.path })
        assertEquals(2, FeedSync.changed(null, b).size)
    }

    @Test fun mergeOverridesByIdAndKeepsLocalOnly() {
        data class N(val id: String, val v: Int, val local: Boolean)
        val out = FeedSync.mergeById(
            listOf(N("a", 1, false), N("h", 1, true), N("old", 1, false)),
            listOf(N("a", 2, false)), { it.id }, { it.local },
        )
        assertEquals(listOf(N("a", 2, false), N("h", 1, true)), out.sortedBy { it.id })
    }

    @Test fun localItemWithSameIdAsServerIsReplaced() {
        data class N(val id: String, val v: Int, val local: Boolean)
        val out = FeedSync.mergeById(listOf(N("a", 1, true)), listOf(N("a", 2, false)), { it.id }, { it.local })
        assertEquals(listOf(N("a", 2, false)), out)
    }

    @Test fun parsesServerNewsIgnoringUnknownFields() {
        val s = """{"schema":1,"updatedAt":"t","items":[{"id":"a","title":"T","contentLevel":"摘要","tier":1,"dims":["總體經濟"],
            |"official":true,"singleSource":false,"symbols":["2330"],"importance":4,"extra":1}]}""".trimMargin()
        val f = FeedSync.json.decodeFromString(FeedNews.serializer(), s)
        val i = f.items[0]
        assertEquals(listOf("總體經濟"), i.dims); assertTrue(i.official); assertEquals(1, i.tier)
        assertEquals(listOf("2330"), i.symbols); assertEquals(4, i.importance); assertEquals("", i.note)
    }

    @Test fun parsesDigestAndReportFiles() {
        val d = FeedSync.json.decodeFromString(FeedDigestFile.serializer(), """{"schema":1,"updatedAt":"t","day":"2026-12-07",
            |"digests":[{"key":"2026-12-07|半導體","day":"2026-12-07","theme":"半導體","count":2,"contentHash":"h","updatedAt":5,
            |"points":[{"text":"重點","symbols":["2330"],"sentiment":1,"count":2,"sourceIds":["a","b"]}]}]}""".trimMargin())
        assertEquals(listOf("a", "b"), d.digests[0].points[0].sourceIds)
        val r = FeedSync.json.decodeFromString(FeedReportFile.serializer(), """{"schema":1,"updatedAt":"t","report":{"day":"2026-12-07",
            |"summary":"s","outlook":"盤整","themes":["半導體"],"keyNews":[{"id":"a","why":"w"}],"overview":["一"],"createdAt":5}}""".trimMargin())
        assertEquals("盤整", r.report.outlook); assertEquals("a", r.report.keyNews[0].id)
    }
}
