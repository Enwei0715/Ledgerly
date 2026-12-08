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

    fun nearest(lat: Double, lon: Double, radiusM: Int, limit: Int = 10, exclude: Set<String> = emptySet()): List<Store> =
        within(lat, lon, radiusM).filter { kind[it.first] !in exclude }.sortedBy { it.second }.let(::once).take(limit).map { (i, m) -> store(i, m) }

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
        }.sortedBy { it.second }.let(::once).take(limit).map { (i, m) -> store(i, m) }
    }

    /** The same shop mapped twice (a point and a building outline) within [SAME_SPOT_M]: keep the nearer one. */
    private fun once(hits: List<Pair<Int, Float>>): List<Pair<Int, Float>> {
        val kept = ArrayList<Pair<Int, Float>>()
        for (h in hits) {
            val i = h.first
            if (kept.none { (j, _) -> name[j] == name[i] && branch[j] == branch[i] &&
                    meters(lat[i] / 1e6, lon[i] / 1e6, lat[j] / 1e6, lon[j] / 1e6) < SAME_SPOT_M }) kept += h
        }
        return kept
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
        private const val SAME_SPOT_M = 50f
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
            // primitive arrays grown by doubling and indexOf instead of split: low peak memory for ~300k stores
            var lat = IntArray(1 shl 12); var lon = IntArray(1 shl 12); var n = 0
            val kind = ArrayList<String>(); val name = ArrayList<String>(); val branch = ArrayList<String?>()
            val kinds = HashMap<String, String>()   // share repeated kind strings
            for (l in lines) {
                val t1 = l.indexOf('\t'); if (t1 < 0) continue
                val t2 = l.indexOf('\t', t1 + 1); if (t2 < 0) continue
                val t3 = l.indexOf('\t', t2 + 1); if (t3 < 0) continue
                val t4 = l.indexOf('\t', t3 + 1)
                val la = l.substring(0, t1).trim().toIntOrNull() ?: continue
                val lo = l.substring(t1 + 1, t2).trim().toIntOrNull() ?: continue
                val nm = (if (t4 < 0) l.substring(t3 + 1) else l.substring(t3 + 1, t4)).trim()
                if (nm.isEmpty()) continue
                if (n == lat.size) { lat = lat.copyOf(n * 2); lon = lon.copyOf(n * 2) }
                lat[n] = la; lon[n] = lo; n++
                name += nm
                val k = l.substring(t2 + 1, t3).trim()
                kind += kinds.getOrPut(k) { k }
                branch += if (t4 < 0) null else l.substring(t4 + 1).substringBefore('\t').trim().ifEmpty { null }
            }
            val keys = LongArray(n) { key(cell(lat[it] / 1e6), cell(lon[it] / 1e6)) }
            val counts = HashMap<Long, Int>()
            for (k in keys) counts[k] = (counts[k] ?: 0) + 1
            val grid = HashMap<Long, IntArray>(counts.size * 2)
            val fill = HashMap<Long, Int>(counts.size * 2)
            for (i in 0 until n) {
                val k = keys[i]
                val arr = grid.getOrPut(k) { IntArray(counts.getValue(k)) }
                val at = fill[k] ?: 0
                arr[at] = i; fill[k] = at + 1
            }
            return StoreMap(lat.copyOf(n), lon.copyOf(n), kind.toTypedArray(), name.toTypedArray(), branch.toTypedArray(), grid)
        }
    }
}
