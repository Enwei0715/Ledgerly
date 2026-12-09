package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CoinSimTest {
    private fun run(sim: CoinSim, maxSeconds: Double = 12.0): Double {
        var t = 0.0
        while (!sim.atRest && t < maxSeconds) { sim.advance(1.0 / 60); t += 1.0 / 60 }
        return t
    }

    @Test fun comesToRestLyingFlat() {
        val sim = CoinSim()
        val t = run(sim)
        assertTrue("rests within 8 s, took $t", sim.atRest && t < 8.0)
        assertTrue("lies flat, |axis.y|=${abs(sim.axisY())}", abs(sim.axisY()) > 0.99)
        assertEquals(CoinSim.THICKNESS / 2, sim.y, 0.03)
    }

    @Test fun firstImpactMatchesFreeFallSpeed() {
        val sim = CoinSim()
        run(sim)
        val first = sim.impacts.first()
        // v = √(2gh) for the centre, h = distance fallen when the rim first touches
        val expected = kotlin.math.sqrt(2 * sim.gravity * (sim.dropHeight - first.centerY))
        assertEquals(expected, first.centerSpeed, expected * 0.02)
    }

    @Test fun bigImpactsGetWeaker() {
        val sim = CoinSim()
        run(sim)
        val big = sim.impacts.filter { it.big }.map { it.speed }
        assertTrue("at least two bounces, got $big", big.size >= 2)
        big.zipWithNext().forEach { (a, b) -> assertTrue("bounce $b should be weaker than $a", b < a) }
    }

    @Test fun energyNeverGrowsAfterFirstImpact() {
        val sim = CoinSim()
        while (sim.impacts.isEmpty()) sim.advance(1.0 / 60)
        var last = sim.energy()
        repeat(600) {
            sim.advance(1.0 / 60)
            val e = sim.energy()
            // contact push-out may add a hair of height; allow 0.01 % of the drop energy
            assertTrue("energy rose from $last to $e", e <= last + 0.01)
            last = e
        }
    }

    @Test fun sameStartSameResult() {
        val a = CoinSim(); val b = CoinSim()
        run(a); run(b)
        assertEquals(a.x, b.x, 1e-9); assertEquals(a.z, b.z, 1e-9)
    }

    @Test fun staysNearTheMiddle() {
        val sim = CoinSim()
        run(sim)
        assertTrue("drifted to (${sim.x}, ${sim.z})", abs(sim.x) < 2.5 && abs(sim.z) < 2.5)
    }
}
