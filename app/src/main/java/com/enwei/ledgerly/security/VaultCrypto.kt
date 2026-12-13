package com.enwei.ledgerly.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed AES-256-GCM encryption via Android Keystore for sensitive local credentials
 * (API keys, GitHub tokens, backup passwords) plus crash-log secret scrubbing.
 */
object VaultCrypto {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "ledgerly_vault_aes256_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "enc:v1:"
    private const val IV_LEN = 12
    private const val TAG_BITS = 128

    private val secretPatterns = listOf(
        Regex("AIza[0-9A-Za-z_\\-]{20,}"),
        Regex("gsk_[0-9A-Za-z]{20,}"),
        Regex("gh[pou]_[0-9A-Za-z]{20,}"),
        Regex("github_pat_[0-9A-Za-z_]{20,}"),
        Regex("Bearer\\s+\\S+", RegexOption.IGNORE_CASE),
    )

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    fun encrypt(plain: String): String {
        if (plain.isBlank()) return ""
        if (plain.startsWith(PREFIX)) return plain
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteBuffer.allocate(iv.size + cipherBytes.size)
                .put(iv)
                .put(cipherBytes)
                .array()
            PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: GeneralSecurityException) {
            ""
        } catch (_: Exception) {
            ""
        }
    }

    fun decrypt(stored: String): String {
        if (stored.isBlank()) return ""
        // Transparent backward compatibility with legacy plaintext entries
        if (!stored.startsWith(PREFIX)) return stored
        return try {
            val payload = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
            if (payload.size <= IV_LEN) return ""
            val iv = payload.copyOfRange(0, IV_LEN)
            val cipherBytes = payload.copyOfRange(IV_LEN, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: GeneralSecurityException) {
            ""
        } catch (_: Exception) {
            ""
        }
    }

    fun redactSecrets(text: String): String {
        var out = text
        for (pattern in secretPatterns) {
            out = pattern.replace(out, "[REDACTED]")
        }
        return out
    }
}
