package com.enwei.moneymanager.core

import com.enwei.moneymanager.core.places.ApiBudget
import com.enwei.moneymanager.core.places.PaidApi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiBudgetTest {
    @Test fun dailyLimit() {
        for (a in PaidApi.values()) {
            assertTrue(a.name, ApiBudget.allow(a, a.daily - 1, 0))
            assertFalse(a.name, ApiBudget.allow(a, a.daily, 0))
        }
    }

    @Test fun monthlyLimit() {
        for (a in PaidApi.values()) {
            assertTrue(a.name, ApiBudget.allow(a, 0, a.monthly - 1))
            assertFalse(a.name, ApiBudget.allow(a, 0, a.monthly))
        }
    }

    @Test fun monthlyStaysUnderFreeTier() {
        assertTrue(PaidApi.GOOGLE_TEXT.monthly <= 5_000)
        assertTrue(PaidApi.GOOGLE_NEARBY.monthly <= 5_000)
        assertTrue(PaidApi.MAPBOX_SEARCH.monthly <= 500)
        assertTrue(PaidApi.MAPBOX_TILES.monthly <= 200_000)
        assertTrue(PaidApi.GOOGLE_TEXT.daily * 31 <= 5_000)
        assertTrue(PaidApi.GOOGLE_NEARBY.daily * 31 <= 5_000)
    }

    @Test fun builtInCapStopsCalls() {
        assertTrue(ApiBudget.allow(PaidApi.GOOGLE_BUILTIN, 19, 0))
        assertFalse(ApiBudget.allow(PaidApi.GOOGLE_BUILTIN, 20, 0))
        assertFalse(ApiBudget.allow(PaidApi.GOOGLE_BUILTIN, 0, 300))
        val now = 1_000_000L
        assertTrue(ApiBudget.blocked(now + 1, now))
        assertFalse(ApiBudget.blocked(now - 1, now))
    }
}
