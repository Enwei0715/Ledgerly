package com.enwei.moneymanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckTest {
    @Test fun releasePageGivesTagAndApk() {
        val r = UpdateCheck.fromReleasePage("https://github.com/Enwei0715/Ledgerly/releases/tag/v2.3.17-544", "Enwei0715/Ledgerly")!!
        assertEquals("v2.3.17-544", r.tag)
        assertEquals("https://github.com/Enwei0715/Ledgerly/releases/download/v2.3.17-544/Ledgerly-2.3.17.apk", r.apkUrl)
    }

    @Test fun notAReleasePage() {
        assertNull(UpdateCheck.fromReleasePage("https://github.com/Enwei0715/Ledgerly/releases", "Enwei0715/Ledgerly"))
    }

    @Test fun rateLimitIsNotCalledPrivateRepo() {
        val t = UpdateCheck.errorText("HTTP 403: https://api.github.com/repos/Enwei0715/Ledgerly/releases/latest", tokenBlank = true)
        assertFalse(t, "Token" in t || "私人" in t || "http" in t)
        assertEquals("檢查次數暫時達到上限，稍後會自動再試", t)
    }

    @Test fun errorsNeverShowAddresses() {
        for (m in listOf("HTTP 500: https://api.github.com/x", "timeout", null)) {
            val t = UpdateCheck.errorText(m, tokenBlank = true)
            assertFalse(t, "http" in t.lowercase())
        }
        assertEquals("無法連線，請確認網路後再試", UpdateCheck.errorText("Unable to resolve host \"api.github.com\"", tokenBlank = true))
    }

    @Test fun badTokenStillExplained() {
        assertTrue(UpdateCheck.errorText("HTTP 401: x", tokenBlank = false).startsWith("Token 無效"))
    }
    // 更新只說明一次：在更新視窗看過這版說明的人，更新後不再出現「更新內容」
    @Test fun whatsNewSkippedWhenNotesSeenForThisVersion() { org.junit.Assert.assertFalse(UpdateCheck.showWhatsNew(current = 560, notesSeen = 560)) }
    @Test fun whatsNewShownAfterOtherUpdatePaths() {
        org.junit.Assert.assertTrue(UpdateCheck.showWhatsNew(current = 560, notesSeen = 0))
        org.junit.Assert.assertTrue(UpdateCheck.showWhatsNew(current = 560, notesSeen = 540))
    }
}
