package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultTest {
    @Test fun valuesMatchSpec() {
        assertEquals(0xFF0E0F11, Vault.dark.background)
        assertEquals(0xFF1A1B1F, Vault.dark.surface)
        assertEquals(0xFF26272C, Vault.dark.surfaceVariant)
        assertEquals(0xFFE8B23A, Vault.dark.primary)
        assertEquals(0xFF9A6B00, Vault.light.primary)
    }
    @Test fun contrastOfBlackOnWhiteIs21() { assertEquals(21.0, Vault.contrast(0xFF000000, 0xFFFFFFFF), 0.01) }
    @Test fun bodyTextMeets45() {
        for (p in listOf(Vault.dark, Vault.light)) for (bg in listOf(p.background, p.surface)) {
            assertTrue("onSurface", Vault.contrast(p.onSurface, bg) >= 4.5)
            assertTrue("onSurfaceVariant ${p.onSurfaceVariant.toString(16)} on ${bg.toString(16)}", Vault.contrast(p.onSurfaceVariant, bg) >= 4.5)
        }
    }
    @Test fun goldOnBackgroundMeets3ForLargeText() {
        for (p in listOf(Vault.dark, Vault.light)) assertTrue(Vault.contrast(p.primary, p.background) >= 3.0)
    }
    @Test fun onPrimaryReadableOnGold() {
        for (p in listOf(Vault.dark, Vault.light)) assertTrue("onPrimary", Vault.contrast(p.onPrimary, p.primary) >= 4.5)
    }
    @Test fun amountColorsVaultMode() {
        assertEquals(0xFFE8B23A to 0xFFF2F2F2, Vault.amountColors(0, dark = true))
        assertEquals(0xFF9A6B00 to 0xFF1A1A1C, Vault.amountColors(0, dark = false))
    }
    @Test fun amountColorsClassic() {
        assertEquals(0xFF3C82E6 to 0xFFF0605A, Vault.amountColors(1, dark = true))
        assertEquals(0xFFF0605A to 0xFF3C82E6, Vault.amountColors(2, dark = false))
    }
    @Test fun colorModeMigration() {
        assertEquals(1, Vault.colorModeFrom(1, legacySetB = true))
        assertEquals(2, Vault.colorModeFrom(null, legacySetB = true))
        assertEquals(0, Vault.colorModeFrom(null, legacySetB = false))
    }
}
