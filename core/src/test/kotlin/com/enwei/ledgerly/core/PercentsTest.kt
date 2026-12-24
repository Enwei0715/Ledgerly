package com.enwei.ledgerly.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PercentsTest {
    @Test fun alwaysAddUpToOneHundred() {
        assertEquals(listOf(34, 33, 33), wholePercents(listOf(1.0, 1.0, 1.0)))
        val p = wholePercents(listOf(1835.0, 1020.0, 840.0))
        assertEquals(100, p.sum())
        assertEquals(50, p[0])
    }

    @Test fun emptyOrZeroIsSafe() {
        assertEquals(emptyList<Int>(), wholePercents(emptyList()))
        assertEquals(listOf(0, 0), wholePercents(listOf(0.0, 0.0)))
        assertEquals(listOf(100, 0), wholePercents(listOf(5.0, -3.0)))
    }
}
