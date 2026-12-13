package com.enwei.ledgerly.core

import com.enwei.ledgerly.core.places.TileFailureGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileFailureGuardTest {
    @Test fun failingKeyIsSkippedOthersNot() {
        val g = TileFailureGuard()
        g.fail("a"); assertFalse(g.allowed("a")); assertTrue(g.allowed("b"))
    }
    @Test fun fiveConsecutiveFailuresSkipAll() {
        val g = TileFailureGuard()
        for (i in 1..4) g.fail("k$i")
        assertTrue(g.allowed("new"))
        g.fail("k5"); assertFalse(g.allowed("new"))
    }
    @Test fun successResetsCounter() {
        val g = TileFailureGuard()
        for (i in 1..4) g.fail("k$i")
        g.ok()
        g.fail("x"); assertTrue(g.allowed("new"))
    }
}
