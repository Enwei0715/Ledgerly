package com.enwei.ledgerly

import com.enwei.ledgerly.data.TxnEntity
import com.enwei.ledgerly.data.TxnLabels
import com.enwei.ledgerly.data.TxnType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MovementTitleTest {
    private fun txn(type: TxnType, merchant: String?, raw: String? = null) =
        TxnEntity(type = type, amount = 1_200_000, date = 0L, merchant = merchant, rawText = raw)

    @Test fun `舊資料的轉入不當成商家`() {
        val t = txn(TxnType.INCOME, "轉入")
        assertNull(TxnLabels.merchantOf(t))
        assertEquals("收到轉帳", TxnLabels.movementTitle(t))
        assertEquals("轉帳支出", TxnLabels.movementTitle(txn(TxnType.EXPENSE, "轉出")))
    }

    @Test fun `新通知沒有商家時仍看得出是轉帳`() {
        assertEquals("收到轉帳", TxnLabels.movementTitle(txn(TxnType.INCOME, null, "#轉帳\n帳戶入帳通知")))
        assertNull(TxnLabels.movementTitle(txn(TxnType.INCOME, null, "薪資入帳")))
    }

    @Test fun `真正的來源照原樣`() {
        val t = txn(TxnType.INCOME, "王小明", "#轉帳\n")
        assertEquals("王小明", TxnLabels.merchantOf(t))
        assertNull(TxnLabels.movementTitle(t))
    }
}
