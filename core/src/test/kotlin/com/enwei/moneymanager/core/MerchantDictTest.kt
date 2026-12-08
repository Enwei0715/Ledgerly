package com.enwei.moneymanager.core

import java.time.LocalDateTime
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class MerchantDictTest {
    private val cats = listOf(
        CategorySuggester.Cat(1, "餐飲", null),
        CategorySuggester.Cat(2, "午餐", 1),
        CategorySuggester.Cat(3, "超市", null),
        CategorySuggester.Cat(4, "電信", null),
        CategorySuggester.Cat(5, "訂閱", null),
        CategorySuggester.Cat(6, "日用品", null),
    )
    private val noon = LocalDateTime.of(2026, 12, 8, 12, 30)
    private val dict = listOf(MerchantEntry(listOf("全聯"), "全聯福利中心", "drugstore"))

    private fun id(merchant: String, dict: List<MerchantEntry> = emptyList(), history: List<CategorySuggester.Past> = emptyList()) =
        CategorySuggester.suggest(merchant, noon, cats, history = history, dict = dict)

    @Test fun builtInSuggestionsUnchanged() {
        assertEquals(2L, id("麥當勞")?.categoryId)
        assertEquals(3L, id("全聯")?.categoryId)
        assertEquals(4L, id("中華電信")?.categoryId)
        assertEquals(5L, id("Netflix")?.categoryId)
    }

    @Test fun dictionaryBeatsBuiltIn() {
        val s = id("全聯", dict)!!
        assertEquals(6L, s.categoryId)
        assertEquals("依商家字典", s.reason)
    }

    @Test fun historyBeatsDictionary() {
        val past = listOf(CategorySuggester.Past("全聯", 3, noon.minusDays(3), 100, null))
        assertEquals(3L, id("全聯", dict, past)?.categoryId)
    }

    @Test fun lookupLongestKeyAndName() {
        val entries = listOf(
            MerchantEntry(listOf("星巴克"), "星巴克", "drink"),
            MerchantEntry(listOf("星巴克 信義"), "星巴克信義店", "drink"),
        )
        assertEquals("星巴克信義店", MerchantDict.lookup(entries, "星巴克 信義A11")?.name)
        assertNull(MerchantDict.lookup(entries, "不相干"))
        assertNull(MerchantDict.lookup(entries, "  "))
    }

    @Test fun unknownTypeIsIgnored() {
        val bad = listOf(MerchantEntry(listOf("全聯"), null, "nope"))
        assertEquals(3L, id("全聯", bad)?.categoryId)
    }

    private fun seedDict() = com.enwei.moneymanager.core.feed.FeedSync.json
        .decodeFromString<com.enwei.moneymanager.core.feed.FeedMerchantsFile>(java.io.File("../server/data/merchants.json").readText()).merchants

    @Test fun elevenNamedOnlyForRealSevenEleven() {
        val d = seedDict()
        assertEquals("7-ELEVEN", MerchantDict.lookup(d, "7-ELEVEN 信義門市")?.name)
        assertEquals("7-ELEVEN", MerchantDict.lookup(d, "統一超商")?.name)
        assertEquals("7-ELEVEN", MerchantDict.lookup(d, "統一超商 信義門市")?.name)
        val k = MerchantDict.lookup(d, "家樂福 0711店")
        assertEquals(null, k?.name)
        assertEquals("grocery", k?.type)
    }

    @Test fun digitOnlyKeyDoesNotRename() {
        val entries = listOf(MerchantEntry(listOf("711"), "7-ELEVEN", "convenience"))
        val e = MerchantDict.lookup(entries, "某店0711")
        assertEquals(null, e?.name)
        assertEquals("convenience", e?.type)
    }

    @org.junit.Test fun spacedNameBeatsShorterKey() {
        // card notices write "UBER EATS"; the food-delivery entry must win over plain "uber" (taxi)
        val d = listOf(MerchantEntry(listOf("ubereats"), "Uber Eats", "meal"), MerchantEntry(listOf("uber"), null, "taxi"))
        org.junit.Assert.assertEquals("meal", MerchantDict.lookup(d, "UBER EATS")?.type)
        org.junit.Assert.assertEquals("taxi", MerchantDict.lookup(d, "UBER TRIP")?.type)
    }
}
