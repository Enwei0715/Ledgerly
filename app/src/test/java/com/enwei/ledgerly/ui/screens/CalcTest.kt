package com.enwei.ledgerly.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcTest {
    @Test fun plainNumber() = assertEquals(120.0, evalAmount("120"), 0.0)
    @Test fun precedence() = assertEquals(190.0, evalAmount("120+35×2"), 0.0)
    @Test fun minusAndDivide() = assertEquals(75.0, evalAmount("100−50÷2"), 0.0)
    @Test fun trailingOperatorIgnored() = assertEquals(120.0, evalAmount("120+"), 0.0)
    @Test fun divideByZeroIsZero() = assertEquals(0.0, evalAmount("5÷0"), 0.0)
    @Test fun roundsToCents() = assertEquals(3.33, evalAmount("10÷3"), 0.0)
    @Test fun exprDetect() { assertTrue(isCalcExpr("1+2")); assertFalse(isCalcExpr("12.5")) }
    @Test fun format() { assertEquals("190", formatCalc(190.0)); assertEquals("3.33", formatCalc(3.33)) }
}
