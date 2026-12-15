package com.enwei.ledgerly.core

import org.junit.Assert.assertEquals
import org.junit.Test

class SplitCalcTest {
    @Test fun equalSplitSumsToTotal() {
        val r = SplitCalc.allocate(1000L, SplitMode.EQUAL, listOf(0.0, 0.0, 0.0))
        assertEquals(1000L, r.sum())
        assertEquals(listOf(334L, 333L, 333L), r)
    }

    @Test fun equalSplitTwoPeople() {
        assertEquals(listOf(500L, 500L), SplitCalc.allocate(1000L, SplitMode.EQUAL, listOf(0.0, 0.0)))
    }

    @Test fun amountModeKeepsInputsAndReportsRemaining() {
        val r = SplitCalc.allocate(1000L, SplitMode.AMOUNT, listOf(300.0, 500.0))
        assertEquals(listOf(300L, 500L), r)
        assertEquals(200L, SplitCalc.remaining(1000L, r))
        assertEquals(-100L, SplitCalc.remaining(1000L, listOf(600L, 500L)))
    }

    @Test fun percentFullHundredSumsExactly() {
        val r = SplitCalc.allocate(1001L, SplitMode.PERCENT, listOf(50.0, 30.0, 20.0))
        assertEquals(1001L, r.sum())
        assertEquals(listOf(501L, 300L, 200L), r)
    }

    @Test fun percentNotFullLeavesRemaining() {
        val r = SplitCalc.allocate(1000L, SplitMode.PERCENT, listOf(50.0, 20.0))
        assertEquals(listOf(500L, 200L), r)
        assertEquals(300L, SplitCalc.remaining(1000L, r))
    }

    @Test fun sharesWeighted() {
        val r = SplitCalc.allocate(900L, SplitMode.SHARES, listOf(2.0, 1.0))
        assertEquals(listOf(600L, 300L), r)
    }

    @Test fun zeroWeightGetsNothing() {
        val r = SplitCalc.allocate(100L, SplitMode.SHARES, listOf(1.0, 0.0, 1.0))
        assertEquals(listOf(50L, 0L, 50L), r)
    }

    @Test fun emptyOrZeroTotal() {
        assertEquals(emptyList<Long>(), SplitCalc.allocate(100L, SplitMode.EQUAL, emptyList()))
        assertEquals(listOf(0L, 0L), SplitCalc.allocate(0L, SplitMode.EQUAL, listOf(0.0, 0.0)))
    }

    @Test
    fun payerCoversRemainder() {
        // 700 元 3 人：好友各 233，我 234
        assertEquals(23300L to 23400L, SplitCalc.equalPayerCovers(70000L, 2))
        // 整除時大家一樣
        assertEquals(30000L to 30000L, SplitCalc.equalPayerCovers(90000L, 2))
        // 100 元 4 人：好友各 25，我 25
        assertEquals(2500L to 2500L, SplitCalc.equalPayerCovers(10000L, 3))
        // 10 元 3 人：好友各 3，我 4
        assertEquals(300L to 400L, SplitCalc.equalPayerCovers(1000L, 2))
        // 總和一定等於總額
        val (each, mine) = SplitCalc.equalPayerCovers(123456L, 4)
        assertEquals(123456L, each * 4 + mine)
        assertEquals(0L to 0L, SplitCalc.equalPayerCovers(0L, 2))
    }
}
