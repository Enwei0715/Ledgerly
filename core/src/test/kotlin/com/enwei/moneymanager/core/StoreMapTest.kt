package com.enwei.moneymanager.core

import com.enwei.moneymanager.core.places.StoreMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StoreMapTest {
    private val lat0 = 25.033
    private val lon0 = 121.5654
    private val degPerM = 1.0 / 111_320.0

    /** A TSV line for a store [northM] metres north of the query point. */
    private fun line(northM: Double, kind: String, name: String, branch: String = "", lat: Double = lat0, lon: Double = lon0) =
        "${((lat + northM * degPerM) * 1e6).toLong()}\t${(lon * 1e6).toLong()}\t$kind\t$name\t$branch"

    @Test fun parsesAndSkipsBadLines() {
        val map = StoreMap.parse(sequenceOf(
            line(10.0, "convenience", "全家"),
            line(20.0, "restaurant", "麥當勞"),
            line(30.0, "fuel", "台塑石油"),
            "25033000\t121565400\tconvenience",
            "abc\t121565400\tconvenience\t7-ELEVEN\t",
        ))
        assertEquals(3, map.size)
    }

    @Test fun nearestSortsByDistance() {
        val map = StoreMap.parse(sequenceOf(
            line(30.0, "cafe", "三十"), line(10.0, "cafe", "十"), line(200.0, "cafe", "兩百"),
        ))
        assertEquals(listOf("十", "三十"), map.nearest(lat0, lon0, radiusM = 100).map { it.name })
    }

    @Test fun typedPrefersBrandThenDistance() {
        val map = StoreMap.parse(sequenceOf(
            line(50.0, "supermarket", "頂好"), line(120.0, "supermarket", "全聯", "信義店"), line(5.0, "cafe", "咖啡"),
        ))
        assertEquals("全聯", map.typed(lat0, lon0, 150, setOf("supermarket"), listOf("全聯"))?.name)
        assertEquals("頂好", map.typed(lat0, lon0, 150, setOf("supermarket"), emptyList())?.name)
        assertNull(map.typed(lat0, lon0, 150, setOf("fuel"), emptyList()))
    }

    @Test fun searchNormalizesNames() {
        val map = StoreMap.parse(sequenceOf(
            line(40.0, "convenience", "全家便利商店", "信義店"), line(60.0, "convenience", "FamilyMart"),
            line(70.0, "restaurant", "鼎泰豐"),
        ))
        assertEquals(listOf("全家便利商店"), map.search("全家", lat0, lon0, 500).map { it.name })
        assertEquals(listOf("FamilyMart"), map.search("ＦａｍｉｌｙＭａｒｔ", lat0, lon0, 500).map { it.name })
        assertEquals(listOf("全家便利商店"), map.search("全家便利商店 信義店", lat0, lon0, 500).map { it.name })
    }

    @Test fun nearestSkipsExcludedKinds() {
        val map = StoreMap.parse(sequenceOf(line(5.0, "parking", "停車場"), line(30.0, "cafe", "咖啡")))
        assertEquals(listOf("咖啡"), map.nearest(lat0, lon0, radiusM = 100, exclude = setOf("parking")).map { it.name })
    }

    @Test fun duplicateStoresAreListedOnce() {
        // OpenStreetMap often has the same shop as a point and as a building outline at the same spot
        val map = StoreMap.parse(sequenceOf(
            line(40.0, "fast_food", "麥當勞", "台北台大門市"), line(40.0, "fast_food", "麥當勞", "台北台大門市"),
            line(41.0, "fast_food", "麥當勞", "台北台大門市"), line(300.0, "fast_food", "麥當勞", "公館店"),
        ))
        assertEquals(listOf("台北台大門市", "公館店"), map.search("麥當勞", lat0, lon0, 500).map { it.branch })
        assertEquals(listOf("台北台大門市"), map.nearest(lat0, lon0, radiusM = 100).map { it.branch })
    }

    @Test fun gridEdgeIsCovered() {
        // query point just below a 0.01° cell edge, store 40 m north in the next cell
        val qLat = 25.04 - 10 * degPerM
        val map = StoreMap.parse(sequenceOf(line(40.0, "cafe", "隔壁格", lat = qLat)))
        assertEquals(listOf("隔壁格"), map.nearest(qLat, lon0, radiusM = 60).map { it.name })
    }
}

class StoreMapFileTest {
    private fun sha(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    @org.junit.Test fun partialDownloadKeepsOldMap() {
        val bytes = "25033000\t121565400\tconvenience\t全家\t\n".toByteArray()
        val index = com.enwei.moneymanager.core.places.StoreMapIndex(schema = 1, sha256 = sha(bytes), bytes = bytes.size.toLong(), count = 1)
        org.junit.Assert.assertTrue(com.enwei.moneymanager.core.places.StoreMapFile.accept(index, bytes))
        org.junit.Assert.assertFalse(com.enwei.moneymanager.core.places.StoreMapFile.accept(index, bytes.copyOf(bytes.size - 3)))
        org.junit.Assert.assertFalse(com.enwei.moneymanager.core.places.StoreMapFile.accept(index.copy(sha256 = sha("x".toByteArray())), bytes))
        org.junit.Assert.assertFalse(com.enwei.moneymanager.core.places.StoreMapFile.accept(index.copy(schema = 2), bytes))
    }
}
