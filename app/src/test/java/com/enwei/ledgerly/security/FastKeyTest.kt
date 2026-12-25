package com.enwei.ledgerly.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FastKeyTest {
    @Test fun `原始金鑰格式是 64 位金鑰加 32 位 salt`() {
        val salt = "00112233445566778899aabbccddeeff"
        val k = DatabaseVault.rawKeyLiteral("passphrase", salt, iterations = 2)
        assertEquals(99, k.length)
        assertTrue(k.startsWith("x'") && k.endsWith("$salt'"))
    }

    @Test fun `PBKDF2-HMAC-SHA512 已知答案`() {
        // 和 Python hashlib.pbkdf2_hmac('sha512', b'password', b'saltsaltsaltsalt', 1000, 32) 的結果比對
        val salt = "73616c7473616c7473616c7473616c74"
        assertEquals("x'ef5e6ba88af97573953e9061aaab2e825d37ef34f96d6253598999b4870af210$salt'", DatabaseVault.rawKeyLiteral("password", salt, iterations = 1000))
    }
}
