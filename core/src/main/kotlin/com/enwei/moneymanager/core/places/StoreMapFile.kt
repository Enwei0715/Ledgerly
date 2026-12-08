package com.enwei.moneymanager.core.places

import kotlinx.serialization.Serializable
import java.security.MessageDigest

/** `places/index.json` on the public data server. */
@Serializable
data class StoreMapIndex(val schema: Int = 0, val updatedAt: String = "", val sha256: String = "", val bytes: Long = 0, val count: Int = 0)

object StoreMapFile {
    const val SCHEMA = 1

    /** A downloaded store map is used only when it is complete: known schema and matching SHA-256. */
    fun accept(index: StoreMapIndex, bytes: ByteArray): Boolean {
        if (index.schema != SCHEMA || index.sha256.isBlank()) return false
        val hex = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        return hex.equals(index.sha256, ignoreCase = true)
    }
}
