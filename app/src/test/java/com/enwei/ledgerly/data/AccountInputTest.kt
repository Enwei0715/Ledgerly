package com.enwei.ledgerly.data

import com.enwei.ledgerly.ui.splitTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountInputTest {
    /** 打開編輯、什麼都沒改就儲存，金額必須原封不動（含小數、透支、溢繳） */
    @Test fun savingWithoutChangesKeepsTheAmount() {
        for (type in AccountType.entries) for (minor in listOf(0L, 100L, 98755L, -98755L, -5L, 123456789L)) {
            val back = initialBalanceMinor(type, parseAmountInput(initialBalanceText(type, minor))!!, loanOwedToYou = minor >= 0)
            assertEquals("$type $minor", minor, back)
        }
    }

    @Test fun cardDebtIsTypedAsPositive() {
        assertEquals("1868", initialBalanceText(AccountType.CREDIT_CARD, -186800))
        assertEquals(-186800L, initialBalanceMinor(AccountType.CREDIT_CARD, 1868.0, true))
    }

    @Test fun acceptsThousandsSeparators() {
        assertEquals(1234.5, parseAmountInput("1,234.5")!!, 0.0)
        assertNull(parseAmountInput(""))
    }

    @Test fun splitTitleDropsSystemWording() {
        assertEquals("", splitTitle("代墊"))
        assertEquals("", splitTitle("收回 Aliya Tang 欠款"))
        assertEquals("房租", splitTitle("代墊：房租"))
        assertEquals("麗陽商場", splitTitle("麗陽商場"))
        assertEquals("", splitTitle(null))
    }
}
