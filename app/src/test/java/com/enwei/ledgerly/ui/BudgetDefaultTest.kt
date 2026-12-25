package com.enwei.ledgerly.ui

import com.enwei.ledgerly.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetDefaultTest {
    @Test fun unsetBudgetIsZeroNotAMadeUpNumber() {
        val s = LedgerlyUiState()
        assertEquals(0, s.monthlyBudgetCap)
        assertEquals(30_000L, s.budgetPickerStart)
    }

    @Test fun savedBudgetIsUsedEverywhere() {
        val s = LedgerlyUiState(settings = AppSettings(budgets = mapOf(0L to 12_000_00L)))
        assertEquals(12_000, s.monthlyBudgetCap)
        assertEquals(12_000L, s.budgetPickerStart)
    }
}
