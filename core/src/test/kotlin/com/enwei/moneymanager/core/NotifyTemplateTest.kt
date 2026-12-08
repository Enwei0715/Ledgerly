package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NotifyTemplateTest {
    @Test fun templateKeepsNoPersonalText() {
        val (t, x) = NotifyTemplate.redact("國泰世華", "國泰世華信用卡末四碼1234於12/09 12:05消費新臺幣750元，商店：台灣高鐵", "台灣高鐵")
        assertEquals("國泰世華", t)
        assertEquals("國泰世華信用卡末四碼{digits}於{digits}/{digits} {digits}:{digits}消費{amount}，商店：{text}", x)

        val (_, y) = NotifyTemplate.redact("轉帳通知", "王小明 轉帳 NT$1,000 給 陳大文", null)
        assertFalse(y, y.contains("王小明") || y.contains("陳大文"))
        assertFalse(y, Regex("[0-9]{2,}").containsMatchIn(y))

        val (_, z) = NotifyTemplate.redact(null, "收款人：林美玲 帳號 0123456789 入帳 5,000 元", null)
        assertFalse(z, z.contains("林美玲") || Regex("[0-9]{2,}").containsMatchIn(z))
    }

    @Test fun harderPersonalTextIsRemoved() {
        val samples = mapOf(
            "末四碼１２３４消費ＮＴ＄７５０" to listOf("1234", "１２３４", "750", "７５０"),
            "收款人：John Smith 已入帳" to listOf("John", "Smith"),
            "陳大文 向你轉帳 500 元" to listOf("陳大文"),
            "來自王小明的轉帳" to listOf("王小明"),
            "王*明 已付款給您" to listOf("王*明"),
            "收據已寄至 amy.lin@example.com" to listOf("amy.lin", "example.com", "@"),
        )
        for ((text, banned) in samples) {
            val (_, r) = NotifyTemplate.redact(null, text, null)
            for (b in banned) assertFalse("$text -> $r", r.contains(b))
            assertFalse("$text -> $r", Regex("[0-9０-９]{2,}").containsMatchIn(r))
        }
    }
}
