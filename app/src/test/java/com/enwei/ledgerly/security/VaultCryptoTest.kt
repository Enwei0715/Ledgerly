package com.enwei.ledgerly.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultCryptoTest {

    @Test
    fun isEncryptedDetectsEncV1Prefix() {
        assertTrue(VaultCrypto.isEncrypted("enc:v1:abc123=="))
        assertFalse(VaultCrypto.isEncrypted("plain_value"))
        assertFalse(VaultCrypto.isEncrypted(""))
    }

    @Test
    fun decryptPreservesBlankAndLegacyPlaintext() {
        assertEquals("", VaultCrypto.decrypt(""))
        assertEquals("", VaultCrypto.decrypt("   "))
        assertEquals("legacy_key", VaultCrypto.decrypt("legacy_key"))
    }

    @Test
    fun redactSecretsScrubsTokensWithoutCorruptingStacktrace() {
        val sample = """
            IllegalStateException at FeedClient.kt:42
            gemini=AIzaSyDummyKey1234567890ABCDEFG
            groq=gsk_DummyGroqToken1234567890abcd
            github=ghp_DummyGitHubToken1234567890ab
            pat=github_pat_11ABC_DummyFineGrainedToken999
            Authorization: Bearer super_secret_token_value
        """.trimIndent()

        val scrubbed = VaultCrypto.redactSecrets(sample)

        assertFalse(scrubbed.contains("AIzaSyDummyKey"))
        assertFalse(scrubbed.contains("gsk_DummyGroqToken"))
        assertFalse(scrubbed.contains("ghp_DummyGitHubToken"))
        assertFalse(scrubbed.contains("github_pat_11ABC"))
        assertFalse(scrubbed.contains("super_secret_token_value"))
        assertTrue(scrubbed.contains("IllegalStateException at FeedClient.kt:42"))
        assertTrue(scrubbed.contains("[REDACTED]"))
    }
}
