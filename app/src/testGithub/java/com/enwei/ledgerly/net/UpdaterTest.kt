package com.enwei.ledgerly.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdaterTest {

    private val sampleHash = "a1b2c3d4e5f60718293a4b5c6d7e8f90123456789abcdef0123456789abcdef0"

    @Test
    fun extractExpectedSha256ParsesChecksumLine() {
        val notes = """
            v2.3.1 更新說明
            $sampleHash  Ledgerly-v2.3.1.apk
        """.trimIndent()
        assertEquals(sampleHash, Updater.extractExpectedSha256(notes, "Ledgerly-v2.3.1.apk"))
    }

    @Test
    fun extractExpectedSha256ParsesLabeledDigest() {
        val notes = "SHA-256: $sampleHash"
        assertEquals(sampleHash, Updater.extractExpectedSha256(notes, "Ledgerly-v2.3.1.apk"))
    }

    @Test
    fun extractExpectedSha256ReturnsNullWhenAbsent() {
        assertNull(Updater.extractExpectedSha256("僅一般文字說明", "Ledgerly-v2.3.1.apk"))
    }
}
