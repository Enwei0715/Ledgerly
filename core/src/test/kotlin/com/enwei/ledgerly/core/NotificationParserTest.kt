package com.enwei.ledgerly.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationParserTest {
    @Test fun conditionalPromosAreNotSpend() {
        val promos = listOf(
            "即日起至12/31，刷卡消費滿NT$3,000送NT$300，名額有限",
            "雙12限定！12/10～12/12 單筆滿 1,000 元贈送 100 元折價券，點此了解更多",
            "輸入優惠碼 LEDGER100 現折 100 元，活動期間 12/1-12/31",
        )
        promos.forEach { assertEquals(it, true, NotificationParser.isPromo(it)); assertNull(it, NotificationParser.parse("銀行", it)) }
    }

    @Test fun realSpendWithRebateNoteStillRecorded() {
        val t = "您的卡片末四碼1234於12/14 19:02刷卡消費NT$500，本次消費可享回饋，詳情請見APP"
        assertEquals(false, NotificationParser.isPromo(t))
        assertEquals(50_000L, NotificationParser.parse("國泰世華", t)?.amountMinor)
    }

    @Test fun hiddenNoticeOnlyKeptWhenTitleLooksLikeTxn() {
        assertEquals(true, HiddenNotice.worthRecording("刷卡消費通知"))
        assertEquals(true, HiddenNotice.worthRecording("LINE Pay 付款完成"))
        assertEquals(false, HiddenNotice.worthRecording("🎁 限時優惠，最高享 10% 回饋"))
        assertEquals(false, HiddenNotice.worthRecording("國泰世華"))
        assertEquals(false, HiddenNotice.worthRecording(null))
    }

    @Test fun promotionIsNotATransaction() {
        val t = "【金門23%回饋，最後一個月】11月最後機會！在金門使用悠遊付不限金額消費，筆筆最高享23%回饋(最高可賺1,000元)最後一波，記得打開悠遊付，把回饋拿好拿滿→"
        assertEquals(true, NotificationParser.isPromo(t))
        assertNull(NotificationParser.parse("悠遊付", t))
    }

    @Test fun realSpendIsNotPromo() {
        assertEquals(false, NotificationParser.isPromo("您於 2026/11/02 10:04 在全家便利商店 消費 NT$120，交易成功"))
        assertEquals(false, NotificationParser.isPromo("國泰世華刷卡通知：卡號末四碼1234 於 11/02 刷卡消費 NT$1,000，本次消費享 1% 回饋"))
    }

    @Test fun statementIsNotSpend() {
        assertEquals(null, NotificationParser.parse("國泰世華", "您的信用卡本期帳單已產生，本期應繳總金額NT$12,438，最低應繳金額NT$1,244，繳款截止日12/18"))
        assertEquals(null, NotificationParser.parse("國泰世華", "提醒您本期應繳金額NT$12,438，繳款期限12/18，請於期限內繳款"))
        assertEquals(true, NotificationParser.isStatement("電子帳單通知：11月份帳單應繳金額 12,438 元"))
        // 自動扣繳卡費成功、一般刷卡仍照記
        assertEquals(false, NotificationParser.isStatement("您的信用卡本期應繳金額NT$12,438已扣繳成功"))
        assertEquals(false, NotificationParser.isStatement("本期應繳金額12,438元，已自動扣款"))
        assertEquals(false, NotificationParser.isStatement("永豐信用卡末四碼1234刷卡通知金額台幣40元，實際商店名稱請以信用卡帳單列示為準"))
    }

    @Test fun creditCardSpend() {
        val r = NotificationParser.parse("國泰世華信用卡", "您的信用卡末四碼1234於10/28 12:30在全聯福利中心消費NT$1,280，提醒您")!!
        assertEquals(ParsedType.EXPENSE, r.type)
        assertEquals(128000L, r.amountMinor)
        assertEquals("TWD", r.currency)
        assertEquals("1234", r.cardLast4)
        assertEquals("全聯福利中心", r.merchant)
    }

    @Test fun amountInYuan() {
        val r = NotificationParser.parse("刷卡消費通知", "您以卡號末四碼 5678 消費 新臺幣 350 元")!!
        assertEquals(35000L, r.amountMinor)
        assertEquals("5678", r.cardLast4)
    }

    @Test fun linePay() {
        val r = NotificationParser.parse("LINE Pay", "您已於 7-ELEVEN 付款 NT$85")!!
        assertEquals(8500L, r.amountMinor)
        assertEquals("7-ELEVEN", r.merchant)
    }

    @Test fun foreignCurrency() {
        val r = NotificationParser.parse("消費通知", "末四碼9999於NETFLIX.COM消費USD 15.49")!!
        assertEquals("USD", r.currency)
        assertEquals(1549L, r.amountMinor)
        assertEquals("NETFLIX.COM", r.merchant)
    }

    @Test fun incomeTransfer() {
        val r = NotificationParser.parse("入帳通知", "您的帳戶已轉入 NT$30,000，帳戶餘額 NT$85,000")!!
        assertEquals(ParsedType.INCOME, r.type)
        assertEquals(3000000L, r.amountMinor)
    }

    @Test fun skipsBalanceAmount() {
        val r = NotificationParser.parse("扣款通知", "可用餘額 NT$5,000，本次扣款 NT$499")!!
        assertEquals(49900L, r.amountMinor)
    }

    @Test fun refundIsIncome() {
        val r = NotificationParser.parse("退款通知", "您於蝦皮購物的消費已退款 NT$299")!!
        assertEquals(ParsedType.INCOME, r.type)
    }

    @Test fun ignoresOtp() {
        assertNull(NotificationParser.parse("簡訊", "您的交易驗證碼為 123456，消費金額 NT$1,000"))
    }

    @Test fun ignoresNonTransactions() {
        assertNull(NotificationParser.parse("天氣", "今日氣溫 25 度"))
    }

    @Test fun stockFillBuy() {
        val r = NotificationParser.parseStockFill("成交回報", "買進 2330 台積電 2張 成交價 1,050")!!
        assertEquals(StockSide.BUY, r.side)
        assertEquals("2330", r.symbol)
        assertEquals("台積電", r.name)
        assertEquals(2000.0, r.shares, 0.0)
        assertEquals(1050.0, r.price, 0.0)
    }

    @Test fun stockFillSellOddLot() {
        val r = NotificationParser.parseStockFill("委託成交", "【成交】現股賣出 0050 元大台灣50 150股 @185.5")!!
        assertEquals(StockSide.SELL, r.side)
        assertEquals("0050", r.symbol)
        assertEquals(150.0, r.shares, 0.0)
        assertEquals(185.5, r.price, 0.0)
    }

    @Test fun stockNotFilled() {
        assertNull(NotificationParser.parseStockFill("委託回報", "買進 2330 1張 未成交"))
    }
}
