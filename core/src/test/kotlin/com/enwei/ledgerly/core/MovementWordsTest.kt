package com.enwei.ledgerly.core

import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

class MovementWordsTest {
    @Test fun `轉帳說法不是商家`() {
        listOf("轉入", "轉出", "跨行轉入", "網銀轉帳", "ATM轉帳", "入帳", "帳戶入帳".drop(2), "行動轉帳", "匯款", "轉帳成功", "約定轉帳", " 轉入 ", "轉入款項")
            .forEach { assertTrue(it, MovementWords.isMovement(it)) }
    }

    @Test fun `真正的店名與收入來源要保留`() {
        listOf("全聯福利中心", "薪資", "家人", "台灣大車隊", "行動郵局", "支付寶", "轉角咖啡", "王小明", "LINE Pay", "ATM 小吃", "", null)
            .forEach { assertFalse("$it", MovementWords.isMovement(it)) }
    }

    @Test fun `通知裡的轉帳說法不會被抓成商家`() {
        assertNull(NotificationParser.findMerchant("您於 2026/12/25 於跨行轉帳交易 NT\$12,000"))
    }
}
