package com.enwei.moneymanager.core

import com.enwei.moneymanager.core.feed.FeedMerchantsFile
import com.enwei.moneymanager.core.feed.FeedNotifyFile
import com.enwei.moneymanager.core.feed.FeedSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 伺服器發布的種子資料：每個樣本都要在 Java 正規表示式引擎（手機上實際執行的）解析出預期值。 */
class ServerRulesDataTest {
    private fun read(name: String) = File("../server/data/$name").readText()

    @Test fun everySampleParsesToExpectedValues() {
        val rules = FeedSync.json.decodeFromString<FeedNotifyFile>(read("notify.json")).rules
        assertTrue(rules.isNotEmpty())
        for (rule in rules) {
            assertTrue("${rule.id} needs samples", rule.samples.isNotEmpty())
            for (s in rule.samples) {
                val r = NotifyRules.parse(listOf(rule), rule.pkgs.firstOrNull() ?: "", s.title, s.text)
                assertTrue("${rule.id}: no match for ${s.text}", r != null)
                assertEquals(rule.id, s.amountMinor, r!!.amountMinor)
                assertEquals(rule.id, s.currency, r.currency)
                assertEquals(rule.id, s.merchant, r.merchant)
                assertEquals(rule.id, s.last4, r.cardLast4)
                assertEquals(rule.id, rule.kind, r.kind.name)
                assertEquals(rule.id, rule.type, r.type.name)
            }
        }
    }

    @Test fun noRuleMatchesAnotherRulesSamples() {
        val rules = FeedSync.json.decodeFromString<FeedNotifyFile>(read("notify.json")).rules
        for (rule in rules) for (s in rule.samples) for (other in rules) {
            if (other.id == rule.id) continue
            val pkg = rule.pkgs.first()
            if (pkg !in other.pkgs) continue
            assertTrue("${other.id} also matches sample of ${rule.id}", NotifyRules.parse(listOf(other), pkg, s.title, s.text) == null)
        }
    }

    @Test fun merchantTypesExistInKotlinCodeList() {
        val list = FeedSync.json.decodeFromString<FeedMerchantsFile>(read("merchants.json")).merchants
        assertTrue(list.isNotEmpty())
        for (e in list) assertTrue("unknown type ${e.type}", e.type in CategoryTypes.targets.keys)
    }
}
