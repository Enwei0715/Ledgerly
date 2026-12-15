package com.enwei.ledgerly.core.places

import kotlinx.serialization.Serializable
import java.security.MessageDigest

/** `places/index.json` (Taiwan, read by older apps) or `places/<cc>.json` on the public data server. */
@Serializable
data class StoreMapIndex(
    val schema: Int = 0,
    val updatedAt: String = "",
    val sha256: String = "",
    val bytes: Long = 0,
    val count: Int = 0,
    val cc: String = "tw",
    /** [minLat, minLon, maxLat, maxLon] in degrees; empty in files built before multi-country maps. */
    val bbox: List<Double> = emptyList(),
)

/** `places/countries.json`: every country whose store map can be downloaded. */
@Serializable
data class StoreMapCatalog(val schema: Int = 0, val updatedAt: String = "", val countries: List<StoreMapIndex> = emptyList())

object StoreMapFile {
    const val SCHEMA = 1

    /** A downloaded store map is used only when it is complete: known schema and matching SHA-256. */
    fun accept(index: StoreMapIndex, bytes: ByteArray): Boolean {
        if (index.schema != SCHEMA || index.sha256.isBlank()) return false
        val hex = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        return hex.equals(index.sha256, ignoreCase = true)
    }

    /** The country whose map covers ([lat], [lon]); the smallest box wins where boxes overlap (a box is a rough outline). */
    fun countryAt(countries: List<StoreMapIndex>, lat: Double, lon: Double): StoreMapIndex? =
        countries.filter { c ->
            val b = c.bbox
            b.size == 4 && lat in b[0]..b[2] && lon in b[1]..b[3]
        }.minByOrNull { (it.bbox[2] - it.bbox[0]) * (it.bbox[3] - it.bbox[1]) }

    /** Safe file name part for a country code. */
    fun validCc(cc: String): Boolean = Regex("^[a-z-]{2,12}$").matches(cc)
}
