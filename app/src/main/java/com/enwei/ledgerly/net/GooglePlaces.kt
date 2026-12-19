package com.enwei.ledgerly.net

import android.content.Context
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.places.PaidApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Google Places API（New）：用使用者自己的金鑰搜尋店家（台灣小店資料最完整）。
 * 金鑰只存在這支手機（獨立的設定檔，不進備份）。只要名稱、地址、座標三個欄位，查過的結果記 30 分鐘，避免多餘的呼叫。
 */
object GooglePlaces {
    private val prefs by lazy { LedgerlyApp.instance.getSharedPreferences("gplaces", Context.MODE_PRIVATE) }

    var key: String
        get() = com.enwei.ledgerly.security.VaultCrypto.decrypt(prefs.getString("key", "").orEmpty())
        set(v) {
            val trimmed = v.trim()
            val stored = if (trimmed.isEmpty()) "" else com.enwei.ledgerly.security.VaultCrypto.encrypt(trimmed)
            prefs.edit().putString("key", stored).apply()
        }

    val enabled: Boolean get() = key.startsWith("AIza")

    /** App 內建的金鑰（CI 由 Secrets 帶入，限本 App 簽章使用）：使用者沒有金鑰、商店地圖也找不到時才用，每天、每月有上限 */
    private val builtInKey: String get() = com.enwei.ledgerly.BuildConfig.PLACES_KEY
    private val budget by lazy { LedgerlyApp.instance.getSharedPreferences("api_budget", Context.MODE_PRIVATE) }
    val builtInReady: Boolean get() = builtInKey.startsWith("AIza") &&
        !com.enwei.ledgerly.core.places.ApiBudget.blocked(budget.getLong("builtin_blocked_until", 0L), System.currentTimeMillis())

    /** 這支 App 的簽章 SHA-1（大寫十六進位、無冒號）：內建金鑰限定本 App 使用時 Google 會檢查 */
    private val certSha1: String by lazy {
        runCatching {
            val ctx = LedgerlyApp.instance
            val pm = ctx.packageManager
            val sigs = if (android.os.Build.VERSION.SDK_INT >= 28)
                pm.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners
            else @Suppress("DEPRECATION") pm.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_SIGNATURES).signatures
            java.security.MessageDigest.getInstance("SHA-1").digest(sigs!!.first().toByteArray()).joinToString("") { "%02X".format(it) }
        }.getOrDefault("")
    }

    /** 內建金鑰被拒（403）或超過額度（429）：今天剩下的時間不再用 */
    private fun blockBuiltInUntilMidnight() {
        val midnight = java.time.LocalDate.now().plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        budget.edit().putLong("builtin_blocked_until", midnight).apply()
    }

    @Volatile var lastError: String = ""
    @Volatile var lastOk: Boolean = false

    private const val FIELDS = "places.displayName,places.formattedAddress,places.location"
    private val cache = object : android.util.LruCache<String, Pair<Long, List<Mapbox.Place>>>(200) {}
    private fun cached(k: String) = cache.get(k)?.takeIf { System.currentTimeMillis() - it.first < 30 * 60_000L }?.second

    private fun dist(aLat: Double, aLon: Double, bLat: Double, bLon: Double): Float =
        FloatArray(1).also { android.location.Location.distanceBetween(aLat, aLon, bLat, bLon, it) }[0]

    /** 用量：本月與今天打了幾次（兩種搜尋合計）；上限由 [ApiMeter] 在送出前把關 */
    val usedThisMonth: Int get() = ApiMeter.usedThisMonth(PaidApi.GOOGLE_TEXT) + ApiMeter.usedThisMonth(PaidApi.GOOGLE_NEARBY)
    val usedToday: Int get() = ApiMeter.usedToday(PaidApi.GOOGLE_TEXT) + ApiMeter.usedToday(PaidApi.GOOGLE_NEARBY)

    private suspend fun post(path: String, body: JsonObject, near: Pair<Double, Double>?, builtIn: Boolean = false): List<Mapbox.Place>? = withContext(Dispatchers.IO) {
        val api = if (path == "places:searchNearby") PaidApi.GOOGLE_NEARBY else PaidApi.GOOGLE_TEXT
        if (builtIn && (!builtInReady || !ApiMeter.tryUse(PaidApi.GOOGLE_BUILTIN))) return@withContext null
        if (!ApiMeter.tryUse(api)) { lastError = ApiMeter.refusal(api); lastOk = false; return@withContext null }
        runCatching {
            val b = okhttp3.Request.Builder().url("https://places.googleapis.com/v1/$path")
                .header("X-Goog-Api-Key", if (builtIn) builtInKey else key).header("X-Goog-FieldMask", FIELDS)
            if (builtIn) b.header("X-Android-Package", LedgerlyApp.instance.packageName).header("X-Android-Cert", certSha1)
            val req = b.post(body.toString().toRequestBody("application/json".toMediaType())).build()
            Http.fast.newBuilder().callTimeout(10, java.util.concurrent.TimeUnit.SECONDS).build().newCall(req).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (builtIn && (r.code == 403 || r.code == 429)) blockBuiltInUntilMidnight()
                if (!r.isSuccessful) {
                    val msg = runCatching {
                        ((Http.json.parseToJsonElement(text) as JsonObject)["error"] as JsonObject)["message"].let { (it as JsonPrimitive).content }
                    }.getOrNull()
                    error("HTTP ${r.code}" + (msg?.let { "：$it" } ?: ""))
                }
                val places = (Http.json.parseToJsonElement(text) as? JsonObject)?.get("places") as? JsonArray ?: return@use emptyList()
                places.mapNotNull { e ->
                    val o = e as? JsonObject ?: return@mapNotNull null
                    val name = ((o["displayName"] as? JsonObject)?.get("text") as? JsonPrimitive)?.content ?: return@mapNotNull null
                    val loc = o["location"] as? JsonObject ?: return@mapNotNull null
                    val lat = (loc["latitude"] as? JsonPrimitive)?.content?.toDoubleOrNull() ?: return@mapNotNull null
                    val lon = (loc["longitude"] as? JsonPrimitive)?.content?.toDoubleOrNull() ?: return@mapNotNull null
                    val addr = (o["formattedAddress"] as? JsonPrimitive)?.content.orEmpty().replace(Regex("^\\d{3,6}"), "").removePrefix("台灣")
                    Mapbox.Place(name, addr, lat, lon, near?.let { dist(it.first, it.second, lat, lon) })
                }
            }
        }.onSuccess { lastOk = true; lastError = "" }
            .onFailure { lastOk = false; lastError = it.message ?: it.javaClass.simpleName }
            .getOrNull()
    }

    /** 用名稱找店（偏向 [near] 附近 5 公里），由近到遠 */
    suspend fun search(q: String, near: Pair<Double, Double>?, limit: Int = 8, builtIn: Boolean = false): List<Mapbox.Place> {
        if (!(if (builtIn) builtInReady else enabled) || q.isBlank()) return emptyList()
        val k = "s|${q.trim().lowercase()}|${near?.let { "%.3f,%.3f".format(it.first, it.second) }}|$limit"
        cached(k)?.let { return it }
        val body = buildJsonObject {
            put("textQuery", q.trim()); put("languageCode", "zh-TW"); put("regionCode", "TW"); put("pageSize", limit)
            if (near != null) putJsonObject("locationBias") {
                putJsonObject("circle") {
                    putJsonObject("center") { put("latitude", near.first); put("longitude", near.second) }
                    put("radius", 5000.0)
                }
            }
        }
        val r = post("places:searchText", body, near, builtIn) ?: return emptyList()
        return r.sortedBy { it.meters ?: 0f }.also { cache.put(k, System.currentTimeMillis() to it) }
    }

    /** 這個位置附近（[radius] 公尺內）的店，由近到遠 */
    suspend fun nearby(lat: Double, lon: Double, radius: Double = 120.0, limit: Int = 10, builtIn: Boolean = false): List<Mapbox.Place> {
        if (!(if (builtIn) builtInReady else enabled)) return emptyList()
        val k = "n|%.4f,%.4f|$limit".format(lat, lon)
        cached(k)?.let { return it }
        val body = buildJsonObject {
            put("languageCode", "zh-TW"); put("regionCode", "TW"); put("maxResultCount", limit); put("rankPreference", "DISTANCE")
            putJsonObject("locationRestriction") {
                putJsonObject("circle") {
                    putJsonObject("center") { put("latitude", lat); put("longitude", lon) }
                    put("radius", radius)
                }
            }
        }
        val r = post("places:searchNearby", body, lat to lon, builtIn) ?: return emptyList()
        return r.sortedBy { it.meters ?: 0f }.also { cache.put(k, System.currentTimeMillis() to it) }
    }

    /** 透過 Cloudflare Worker（需登入 Google，嚴格限額）查詢 Google 地點 */
    suspend fun searchViaServer(q: String, near: Pair<Double, Double>?, limit: Int = 6): Result<List<Mapbox.Place>> {
        val clean = q.trim()
        if (clean.length < 2) return Result.success(emptyList())
        if (Cloud.user.value == null) return Result.failure(IllegalStateException("需要登入 Google 帳號"))
        val k = "srv|${clean.lowercase()}|${near?.let { "%.3f,%.3f".format(it.first, it.second) }}|$limit"
        cached(k)?.let { return Result.success(it) }
        if (!ApiMeter.tryUse(PaidApi.GOOGLE_SERVER_PROXY)) {
            val msg = ApiMeter.refusal(PaidApi.GOOGLE_SERVER_PROXY)
            lastOk = false
            lastError = msg
            return Result.failure(IllegalStateException(msg))
        }
        return LedgerlyApi.searchPlacesWithMeta(clean, near, limit)
            .map { lookup ->
                if (lookup.cached) {
                    ApiMeter.refund(PaidApi.GOOGLE_SERVER_PROXY)
                }
                lookup.places
            }
            .onSuccess { list ->
                lastOk = true
                lastError = ""
                cache.put(k, System.currentTimeMillis() to list)
            }
            .onFailure { e ->
                val msg = e.message ?: "查詢失敗"
                if (!msg.contains("額度") && !msg.contains("上限")) {
                    ApiMeter.refund(PaidApi.GOOGLE_SERVER_PROXY)
                }
                lastOk = false
                lastError = msg
            }
    }

    /** 測試金鑰：成功回傳 null，失敗回傳原因 */
    suspend fun test(): String? {
        if (!enabled) return "金鑰應該是 AIza 開頭"
        cache.evictAll()
        search("台北車站", 25.0478 to 121.5170, 1)
        return if (lastOk) null else lastError.ifBlank { "連不上 Google" }
    }
}

/**
 * 店家搜尋的順序：使用者自己的 Google／Mapbox 金鑰 → 手機裡的商店地圖（OpenStreetMap，位置不離開手機）
 * → 已登入 Google 時才用 Cloudflare 限額代理或內建 Google（先用免費離線地圖以省額度）→ 還沒下載地圖時用線上 OpenStreetMap（Overpass）。
 */
object PlaceSearch {
    const val ATTRIBUTION = "© OpenStreetMap 貢獻者"
    val userKey: Boolean get() = GooglePlaces.enabled || Mapbox.enabled
    private val hasMap: Boolean get() = StoreMapClient.downloaded(com.enwei.ledgerly.LedgerlyApp.instance)

    val source: String get() = when {
        GooglePlaces.enabled -> "Google"
        Mapbox.enabled -> "Mapbox"
        hasMap -> "商店地圖（$ATTRIBUTION）"
        else -> "OpenStreetMap"
    }
    val online: Boolean get() = userKey || hasMap
    val lastError: String get() = if (GooglePlaces.enabled || Cloud.user.value != null) GooglePlaces.lastError else Mapbox.lastError

    fun place(s: com.enwei.ledgerly.core.places.StoreMap.Store) =
        Mapbox.Place(s.name + (s.branch?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""), "", s.lat, s.lon, s.meters)

    /** [allowBuiltIn]：先查免費離線商店地圖，找不到且已登入 Google 時才有限額地走雲端 Google Places */
    suspend fun search(q: String, near: Pair<Double, Double>?, limit: Int = 8, allowBuiltIn: Boolean = false): List<Mapbox.Place> =
        withContext(Dispatchers.IO) { searchImpl(q, near, limit, allowBuiltIn) }

    /** 使用者主動按下「用 Google 搜尋」時呼叫（已登入時走 Cloudflare 代理並受每日／全站上限保護） */
    suspend fun searchGoogleExplicit(q: String, near: Pair<Double, Double>?, limit: Int = 6): Result<List<Mapbox.Place>> =
        withContext(Dispatchers.IO) {
            when {
                GooglePlaces.enabled -> Result.success(GooglePlaces.search(q, near, limit))
                Cloud.user.value != null -> {
                    val srv = GooglePlaces.searchViaServer(q, near, limit)
                    if (srv.isSuccess) srv else if (GooglePlaces.builtInReady) {
                        Result.success(GooglePlaces.search(q, near, limit, builtIn = true))
                    } else srv
                }
                else -> Result.failure(IllegalStateException("需要登入 Google 帳號"))
            }
        }

    private suspend fun searchImpl(q: String, near: Pair<Double, Double>?, limit: Int, allowBuiltIn: Boolean): List<Mapbox.Place> {
        if (GooglePlaces.enabled) return GooglePlaces.search(q, near, limit)
        if (Mapbox.enabled) return Mapbox.search(q, near, limit)
        val map = StoreMapClient.map
        // 先查免費離線商店地圖，不白白消耗 Google 額度
        if (map != null && near != null) map.search(q, near.first, near.second, 5000, limit).map(::place).ifEmpty { null }?.let { return it }
        if (allowBuiltIn && q.trim().length >= 2) {
            if (Cloud.user.value != null) {
                GooglePlaces.searchViaServer(q, near, limit).getOrNull()?.ifEmpty { null }?.let { return it }
            }
            if (GooglePlaces.builtInReady) {
                GooglePlaces.search(q, near, limit, builtIn = true).ifEmpty { null }?.let { return it }
            }
        }
        // 還沒有商店地圖：用 OpenStreetMap（Overpass）在附近 3 公里內依名稱找，免費但資料較少、回應較慢
        return if (map == null && near != null && q.trim().length >= 2)
            com.enwei.ledgerly.data.PlaceHints.overpassSearch(q.trim(), near.first, near.second, 3000).take(limit) else emptyList()
    }

    suspend fun nearby(lat: Double, lon: Double, allowBuiltIn: Boolean = false): List<Mapbox.Place> = withContext(Dispatchers.IO) {
        if (GooglePlaces.enabled) return@withContext GooglePlaces.nearby(lat, lon)
        if (Mapbox.enabled) return@withContext Mapbox.nearby(lat, lon)
        StoreMapClient.map?.nearest(lat, lon, 120, 10, exclude = com.enwei.ledgerly.data.PlaceHints.notSpend)
            ?.map(::place)?.ifEmpty { null }?.let { return@withContext it }
        if (allowBuiltIn && GooglePlaces.builtInReady) GooglePlaces.nearby(lat, lon, builtIn = true) else emptyList()
    }
}
