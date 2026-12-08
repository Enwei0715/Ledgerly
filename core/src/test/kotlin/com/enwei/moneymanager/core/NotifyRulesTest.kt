package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

/** 以合成通知測試樣板規則解析。 */
class NotifyRulesTest {
    private val now = LocalDateTime.of(2026, 1, 28, 14, 30)
    private val pkg = "com.cathaybk.mymobibank.android"
    private val cathayText = "金額NT\$229元 卡號末四碼1234於 2026/01/26 16:22 在合成商店 刷卡。立即以點數即時折抵，最高可折抵消費金額30%，點擊查看消費明細"
    private val goodRule = NotifyRule(
        id = "cathay-spend",
        pkgs = listOf(pkg),
        pattern = "金額NT\\$(?<amount>[\\d,]+)元 卡號末四碼(?<last4>\\d{4})於 .*? 在(?<merchant>.+?) 刷卡",
        type = "EXPENSE",
    )

    @Test fun matchesTemplateAndExtractsGroups() {
        val r = NotifyRules.parse(listOf(goodRule), pkg, "刷卡通知", cathayText, now)!!
        assertEquals(ParsedType.EXPENSE, r.type)
        assertEquals(22900L, r.amountMinor)
        assertEquals("TWD", r.currency)
        assertEquals("1234", r.cardLast4)
        assertEquals("合成商店", r.merchant)
        assertEquals(LocalDateTime.of(2026, 1, 26, 16, 22), r.occurredAt)
        assertEquals(ParsedKind.NORMAL, r.kind)
    }

    @Test fun otherPackageIsIgnored() {
        assertNull(NotifyRules.parse(listOf(goodRule), "com.other", "刷卡通知", cathayText, now))
    }

    @Test fun badRegexIsSkipped() {
        val bad = NotifyRule(id = "bad", pattern = "(?<amount", type = "EXPENSE")
        val r = NotifyRules.parse(listOf(bad, goodRule), pkg, "刷卡通知", cathayText, now)!!
        assertEquals(22900L, r.amountMinor)
    }

    @Test fun invalidTypeIsSkipped() {
        val bad = goodRule.copy(id = "badtype", type = "NOPE")
        val r = NotifyRules.parse(listOf(bad, goodRule), pkg, "刷卡通知", cathayText, now)!!
        assertEquals(22900L, r.amountMinor)
    }

    @Test fun otpAndPromoAreIgnored() {
        val any = NotifyRule(id = "any", pattern = "(?<amount>\\d+)", type = "EXPENSE")
        assertNull(NotifyRules.parse(listOf(any), pkg, null, "驗證碼 123456 NT\$100", now))
        val promo = "最後機會 最高享 23% 回饋 立即領取 記得打開 NT\$100"
        assertEquals(true, NotificationParser.isPromo(promo))
        assertNull(NotifyRules.parse(listOf(any), pkg, null, promo, now))
    }

    @Test fun amountFormats() {
        val nt = NotifyRule(id = "nt", pattern = "NT\\$(?<amount>[\\d,.]+)", type = "EXPENSE")
        val a = NotifyRules.parse(listOf(nt), pkg, null, "消費 NT\$1,234.50", now)!!
        assertEquals(123450L, a.amountMinor)
        assertEquals("TWD", a.currency)
        val usd = NotifyRule(id = "usd", pattern = "(?<currency>USD) (?<amount>[\\d.]+)", type = "EXPENSE")
        val b = NotifyRules.parse(listOf(usd), pkg, null, "消費 USD 12.30", now)!!
        assertEquals(1230L, b.amountMinor)
        assertEquals("USD", b.currency)
    }

    @Test fun onlyFirst600CharsAreSearched() {
        val rule = NotifyRule(id = "amt", pattern = "NT\\$(?<amount>\\d+)", type = "EXPENSE")
        val text = "消" + "費".repeat(NotifyRules.MAX_CHARS) + " NT\$100"
        assertNull(NotifyRules.parse(listOf(rule), pkg, null, text, now))
        assertEquals(10000L, NotifyRules.parse(listOf(rule), pkg, null, "消費 NT\$100", now)!!.amountMinor)
    }
}
