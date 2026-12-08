package com.enwei.moneymanager.core.places

import java.text.Normalizer
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The OpenStreetMap store map, looked up on the phone (the location never leaves it).
 * Source: one line per store, `latE6 \t lonE6 \t kind \t name \t branch` (kind = OSM shop/amenity value).
 * Stores sit in parallel arrays indexed by a 0.01° grid; [Store] objects are created only for results.
 */
class StoreMap private constructor(
    private val lat: IntArray,
    private val lon: IntArray,
    private val kind: Array<String>,
    private val name: Array<String>,
    private val branch: Array<String?>,
    private val cells: Map<Long, IntArray>,
) {
    data class Store(val name: String, val branch: String?, val kind: String, val lat: Double, val lon: Double, val meters: Float)

    val size: Int get() = lat.size

    fun nearest(lat: Double, lon: Double, radiusM: Int, limit: Int = 10): List<Store> =
        within(lat, lon, radiusM).sortedBy { it.second }.take(limit).map { (i, m) -> store(i, m) }

    /** Stores of a kind in [kinds]: brand-name matches first, then the nearest. */
    fun typed(lat: Double, lon: Double, radiusM: Int, kinds: Set<String>, brands: List<String>): Store? {
        val hits = within(lat, lon, radiusM).filter { kind[it.first] in kinds }
        val branded = hits.filter { (i, _) -> brands.any { b -> name[i].contains(b, ignoreCase = true) } }
        return (branded.ifEmpty { hits }).minByOrNull { it.second }?.let { (i, m) -> store(i, m) }
    }

    /** Stores whose name matches [query] (normalised: spaces, brackets, company suffixes, full-width, case), nearest first. */
    fun search(query: String, lat: Double, lon: Double, radiusM: Int, limit: Int = 8): List<Store> {
        val q = norm(query)
        if (q.length < 2) return emptyList()
        return within(lat, lon, radiusM).filter { (i, _) ->
            val n = norm(name[i])
            n.length >= 2 && (n.contains(q) || q.contains(n) || (n + norm(branch[i].orEmpty())).contains(q))
        }.sortedBy { it.second }.take(limit).map { (i, m) -> store(i, m) }
    }

    private fun store(i: Int, m: Float) = Store(name[i], branch[i], kind[i], lat[i] / 1e6, lon[i] / 1e6, m)

    /** (index, metres) of every store within [radiusM]. */
    private fun within(qLat: Double, qLon: Double, radiusM: Int): List<Pair<Int, Float>> {
        val dLat = radiusM / M_PER_DEG
        val dLon = radiusM / (M_PER_DEG * cos(Math.toRadians(qLat)).coerceAtLeast(0.01))
        val out = ArrayList<Pair<Int, Float>>()
        for (cy in cell(qLat - dLat)..cell(qLat + dLat)) for (cx in cell(qLon - dLon)..cell(qLon + dLon)) {
            cells[key(cy, cx)]?.forEach { i ->
                val m = meters(qLat, qLon, lat[i] / 1e6, lon[i] / 1e6)
                if (m <= radiusM) out += i to m
            }
        }
        return out
    }

    companion object {
        private const val M_PER_DEG = 111_320.0
        private fun cell(deg: Double) = floor(deg * 100).toInt()
        private fun key(cy: Int, cx: Int) = (cy.toLong() shl 32) or (cx.toLong() and 0xffffffffL)

        fun meters(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Float {
            val p1 = Math.toRadians(aLat); val p2 = Math.toRadians(bLat)
            val dp = p2 - p1; val dl = Math.toRadians(bLon - aLon)
            val h = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
            return (2 * 6_371_000.0 * asin(sqrt(h))).toFloat()
        }

        private val brackets = Regex("[（(].*?[)）]")
        private val suffixes = Regex("(股份)?有限公司|企業社|商行")
        private val separators = Regex("[\\s　\\-_.·・*]")

        /** Same normalisation as the app's place-name matching, plus NFKC for full-width letters. */
        fun norm(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFKC)
            .replace(brackets, "").replace(suffixes, "").replace(separators, "").lowercase()

        /** Parse store lines; malformed lines are skipped. */
        fun parse(lines: Sequence<String>): StoreMap {
            val lat = ArrayList<Int>(); val lon = ArrayList<Int>()
            val kind = ArrayList<String>(); val name = ArrayList<String>(); val branch = ArrayList<String?>()
            val kinds = HashMap<String, String>()   // share repeated kind strings
            for (l in lines) {
                val c = l.split('\t')
                if (c.size < 4) continue
                val la = c[0].trim().toIntOrNull() ?: continue
                val lo = c[1].trim().toIntOrNull() ?: continue
                val n = c[3].trim()
                if (n.isEmpty()) continue
                lat += la; lon += lo; name += n
                kind += kinds.getOrPut(c[2].trim()) { c[2].trim() }
                branch += c.getOrNull(4)?.trim()?.ifEmpty { null }
            }
            val grid = HashMap<Long, MutableList<Int>>()
            for (i in lat.indices) grid.getOrPut(key(cell(lat[i] / 1e6), cell(lon[i] / 1e6))) { ArrayList(4) } += i
            return StoreMap(lat.toIntArray(), lon.toIntArray(), kind.toTypedArray(), name.toTypedArray(), branch.toTypedArray(),
                grid.mapValues { it.value.toIntArray() })
        }
    }
}
