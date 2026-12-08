package com.enwei.moneymanager.net

import com.enwei.moneymanager.BuildConfig
import com.enwei.moneymanager.core.AskPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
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
}
