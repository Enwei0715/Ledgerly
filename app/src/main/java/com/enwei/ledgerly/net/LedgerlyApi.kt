package com.enwei.ledgerly.net

import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.core.AskPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 帳理伺服器（api.enwei.org）：沒有自備金鑰時的「問 AI」與通知格式回報。
 * 需要 Google 登入；只送出畫面上確認過的內容，不含帳務資料。
 */
object LedgerlyApi {
    data class ServerAnswer(val text: String, val points: List<String>, val newsIds: List<String>)

    private const val OFFLINE = "無法連線至帳理伺服器"

    private suspend fun post(path: String, body: JsonObject): Result<JsonObject> = withContext(Dispatchers.IO) {
        val token = Cloud.idTokenOrNull() ?: return@withContext Result.failure(IllegalStateException("需要登入 Google 帳號"))
        runCatching {
            val req = Request.Builder().url(BuildConfig.API_BASE + path)
                .header("Authorization", "Bearer $token")
                .post(body.toString().toRequestBody("application/json".toMediaType())).build()
            Http.client.newCall(req).execute().use { r ->
                val text = r.body?.string().orEmpty()
                val o = runCatching { Http.json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: JsonObject(emptyMap())
                if (!r.isSuccessful) error((o["error"] as? JsonPrimitive)?.content ?: "帳理伺服器錯誤（${r.code}）")
                o
            }
        }.recoverCatching { e -> if (e is java.io.IOException) throw IllegalStateException(OFFLINE) else throw e }
    }

    /** 去識別化的通知格式（使用者已看過全文並同意送出） */
    suspend fun report(pkg: String, title: String, text: String, direction: String): Result<Unit> = post("v1/report", buildJsonObject {
        put("pkg", pkg); put("title", title); put("text", text); put("direction", direction)
    }).map { }

    suspend fun chat(p: AskPayload): Result<ServerAnswer> = post("v1/chat", buildJsonObject {
        put("question", p.question)
        putJsonArray("symbols") { p.symbols.forEach { add(JsonPrimitive(it)) } }
        if (p.holdings.isNotEmpty()) putJsonArray("holdings") { p.holdings.forEach { add(JsonPrimitive(it)) } }
    }).map { o ->
        fun list(k: String) = (o[k] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }.orEmpty()
        ServerAnswer((o["text"] as? JsonPrimitive)?.content.orEmpty(), list("points"), list("newsIds"))
    }

    data class PlacesLookup(val places: List<Mapbox.Place>, val cached: Boolean)

    /** 透過 Cloudflare 伺服器（需登入 Google，每日／全站嚴格控管用量）查詢 Google 地點，含快取命中狀態 */
    suspend fun searchPlacesWithMeta(
        query: String,
        near: Pair<Double, Double>?,
        limit: Int = 6,
    ): Result<PlacesLookup> = post("v1/places", buildJsonObject {
        put("mode", "search")
        put("query", query.trim())
        put("limit", limit.coerceIn(1, 8))
        if (near != null) {
            put("lat", near.first)
            put("lon", near.second)
        }
    }).map { o ->
        val cached = (o["cached"] as? JsonPrimitive)?.booleanOrNull == true
        val arr = o["places"] as? JsonArray ?: return@map PlacesLookup(emptyList(), cached)
        val list = arr.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val name = (obj["name"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val addr = (obj["address"] as? JsonPrimitive)?.content.orEmpty()
            val lat = (obj["lat"] as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val lon = (obj["lon"] as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val meters = near?.let { (bLat, bLon) ->
                FloatArray(1).also { android.location.Location.distanceBetween(bLat, bLon, lat, lon, it) }[0]
            }
            Mapbox.Place(name, addr, lat, lon, meters)
        }.sortedBy { it.meters ?: 0f }
        PlacesLookup(list, cached)
    }

    /** 透過 Cloudflare 伺服器（需登入 Google，每日／全站嚴格控管用量）查詢 Google 地點 */
    suspend fun searchPlaces(
        query: String,
        near: Pair<Double, Double>?,
        limit: Int = 6,
    ): Result<List<Mapbox.Place>> = searchPlacesWithMeta(query, near, limit).map { it.places }
}
