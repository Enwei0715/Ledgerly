package com.enwei.ledgerly.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 預算提醒依使用者選的門檻發出，不是固定 80% */
class BudgetLineTest {
    @Test fun usesTheChosenThreshold() {
        assertEquals(75, crossedBudgetLine(1000, 700, 760, 75))
        assertNull(crossedBudgetLine(1000, 700, 760, 80))
        assertNull(crossedBudgetLine(1000, 790, 850, 90))
        assertEquals(90, crossedBudgetLine(1000, 850, 900, 90))
    }

    @Test fun overBudgetWinsAndEachLineCountsOnce() {
        assertEquals(100, crossedBudgetLine(1000, 500, 1200, 80))
        assertNull(crossedBudgetLine(1000, 810, 900, 80))
        assertNull(crossedBudgetLine(1000, 1000, 1500, 80))
    }
}
