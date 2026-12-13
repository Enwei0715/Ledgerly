package com.enwei.ledgerly.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseVaultTest {

    @Test
    fun hasPlaintextSqliteHeaderDetectsSqliteMagicBytes() {
        val magic = "SQLite format 3\u0000more-header-bytes".toByteArray(Charsets.US_ASCII)
        assertTrue(DatabaseVault.hasPlaintextSqliteHeader(magic))
    }

    @Test
    fun hasPlaintextSqliteHeaderRejectsCiphertextAndShortArrays() {
        val randomCipher = ByteArray(32) { (it * 17 + 5).toByte() }
        assertFalse(DatabaseVault.hasPlaintextSqliteHeader(randomCipher))
        assertFalse(DatabaseVault.hasPlaintextSqliteHeader("SQLite format".toByteArray()))
        assertFalse(DatabaseVault.hasPlaintextSqliteHeader(ByteArray(0)))
    }
}
