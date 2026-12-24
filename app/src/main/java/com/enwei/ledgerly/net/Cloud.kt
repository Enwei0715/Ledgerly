package com.enwei.ledgerly.net

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.LedgerlyApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder

/**
 * 好友與共用帳的雲端（Firebase）：不用 Firebase SDK，直接呼叫 REST。
 * - 登入：Google（Credential Manager）取得 ID token → Firebase Auth（signInWithIdp）換成 Firebase 的 ID token 與 refresh token。
 * - 資料：Firestore REST；文件欄位在這裡轉成一般的 Map（字串、Long、Double、Boolean、List、Map）。
 * 登入資訊只存在這支手機（不進備份）；伺服器上只有共用的帳，不放帳戶、餘額或其他交易。
 */
object Cloud {
    /** 只給單元測試用：換成不連網的假雲端 */
    @androidx.annotation.VisibleForTesting internal var testClient: okhttp3.OkHttpClient? = null

    /** 建置時有沒有 Firebase 設定（google-services.json） */
    val configured get() = testClient != null || BuildConfig.FB_API_KEY.isNotBlank() && BuildConfig.FB_PROJECT.isNotBlank()
    /** 設定檔裡有沒有 Google 登入用的 Web client */
    val canSignIn get() = configured && BuildConfig.FB_WEB_CLIENT.isNotBlank()

    data class User(val uid: String, val name: String, val email: String, val photo: String = "")

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user

    private fun prefs() = LedgerlyApp.instance.getSharedPreferences("cloud_auth", Context.MODE_PRIVATE)
    private val lock = Mutex()
    @Volatile private var idToken: String? = null
    @Volatile private var expiresAt = 0L

    /** 開 App 時讀回上次登入的人（不連網） */
    fun load() {
        val p = prefs()
        val uid = p.getString("uid", null) ?: return
        val rawRefresh = p.getString("refresh", null).orEmpty()
        val refresh = com.enwei.ledgerly.security.VaultCrypto.decrypt(rawRefresh)
        if (refresh.isBlank()) return
        if (rawRefresh.isNotBlank() && !com.enwei.ledgerly.security.VaultCrypto.isEncrypted(rawRefresh)) {
            p.edit().putString("refresh", com.enwei.ledgerly.security.VaultCrypto.encrypt(refresh)).apply()
        }
        _user.value = User(uid, p.getString("name", "").orEmpty(), p.getString("email", "").orEmpty(), p.getString("photo", "").orEmpty())
    }

    private fun Context.activity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
        return null
    }

    /** Google 登入（會跳出選帳號的視窗）；失敗時丟出含原因的例外 */
    suspend fun signIn(context: Context): User {
        check(canSignIn) { "雲端設定不完整" }
        val act = context.activity() ?: throw IllegalStateException("無法開啟登入畫面")
        val option = com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption.Builder(BuildConfig.FB_WEB_CLIENT).build()
        val req = androidx.credentials.GetCredentialRequest.Builder().addCredentialOption(option).build()
        val res = androidx.credentials.CredentialManager.create(act).getCredential(act, req)
        val cred = res.credential
        val google = if (cred is androidx.credentials.CustomCredential &&
            cred.type == com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.createFrom(cred.data) else throw IOException("沒有取得 Google 帳號")
        val body = buildJsonObject {
            put("postBody", "id_token=${google.idToken}&providerId=google.com")
            put("requestUri", "http://localhost")
            put("returnIdpCredential", true)
            put("returnSecureToken", true)
        }
        val r = post("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=${BuildConfig.FB_API_KEY}", body.toString()).jsonObject
        val uid = r.s("localId") ?: throw IOException("登入失敗")
        val name = google.displayName ?: r.s("displayName") ?: r.s("email").orEmpty().substringBefore('@')
        val email = r.s("email").orEmpty()
        val photo = google.profilePictureUri?.toString() ?: r.s("photoUrl").orEmpty()
        idToken = r.s("idToken"); expiresAt = System.currentTimeMillis() + ((r.s("expiresIn")?.toLongOrNull() ?: 3600) - 60) * 1000
        val encryptedRefresh = r.s("refreshToken")?.let { com.enwei.ledgerly.security.VaultCrypto.encrypt(it) }
        prefs().edit().putString("uid", uid).putString("name", name).putString("email", email).putString("photo", photo).putString("refresh", encryptedRefresh).apply()
        return User(uid, name, email, photo).also { _user.value = it }
    }

    /** 舊版登入時沒存頭像：向 Firebase 查一次 Google 頭像網址 */
    suspend fun fetchPhoto() {
        if (_user.value == null || prefs().contains("photo")) return
        val body = buildJsonObject { put("idToken", token()) }
        val r = post("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${BuildConfig.FB_API_KEY}", body.toString()).jsonObject
        val photo = (r["users"] as? kotlinx.serialization.json.JsonArray)?.firstOrNull()?.jsonObject?.s("photoUrl").orEmpty()
        prefs().edit().putString("photo", photo).apply()
        _user.value = _user.value?.copy(photo = photo)
    }

    fun signOut() {
        prefs().edit().clear().apply()
        idToken = null; expiresAt = 0; _user.value = null
    }

    fun rename(name: String) {
        prefs().edit().putString("name", name).apply()
        _user.value = _user.value?.copy(name = name)
    }

    /** 帳理伺服器用的登入憑證：沒登入或換不到時回 null */
    suspend fun idTokenOrNull(): String? = if (_user.value == null) null else runCatching { token() }.getOrNull()

    /** 有效的 Firebase ID token（過期就用 refresh token 換新的） */
    private suspend fun token(): String = lock.withLock {
        idToken?.takeIf { System.currentTimeMillis() < expiresAt }?.let { return it }
        val rawRefresh = prefs().getString("refresh", null).orEmpty()
        val refresh = com.enwei.ledgerly.security.VaultCrypto.decrypt(rawRefresh).takeIf { it.isNotBlank() } ?: throw IOException("尚未登入")
        val form = FormBody.Builder().add("grant_type", "refresh_token").add("refresh_token", refresh).build()
        val r = call(Request.Builder().url("https://securetoken.googleapis.com/v1/token?key=${BuildConfig.FB_API_KEY}").post(form)).jsonObject
        val t = r.s("id_token") ?: throw IOException("登入已失效，請重新登入")
        idToken = t; expiresAt = System.currentTimeMillis() + ((r.s("expires_in")?.toLongOrNull() ?: 3600) - 60) * 1000
        r.s("refresh_token")?.let { prefs().edit().putString("refresh", com.enwei.ledgerly.security.VaultCrypto.encrypt(it)).apply() }
        t
    }

    // ---- Firestore ----

    private val base get() = "https://firestore.googleapis.com/v1/projects/${BuildConfig.FB_PROJECT}/databases/(default)/documents"

    /** 一份文件：路徑最後一段是 id */
    data class Doc(val id: String, val f: Map<String, Any?>)

    class NotFound : IOException("not found")
    class Conflict : IOException("already exists")

    suspend fun get(path: String): Doc? = try {
        toDoc(call(authed("$base/$path").get()).jsonObject)
    } catch (e: NotFound) { null }

    /** 新建（id 已存在時丟 [Conflict]） */
    suspend fun create(collection: String, id: String, fields: Map<String, Any?>) {
        call(authed("$base/$collection?documentId=${urlEnc(id)}").post(fieldsBody(fields)))
    }

    /** 只改 [fields] 列出的欄位（巢狀用「a.b」；文件不存在時會建立） */
    suspend fun patch(path: String, fields: Map<String, Any?>, mask: List<String> = fields.keys.toList()) {
        val q = mask.joinToString("&") { "updateMask.fieldPaths=${urlEnc(it)}" }
        call(authed("$base/$path?$q").patch(fieldsBody(nest(fields))))
    }

    /** 刪除；本來就不存在也算成功，其他失敗要讓呼叫端知道 */
    suspend fun delete(path: String) { try { call(authed("$base/$path").delete()) } catch (_: NotFound) { } }

    /** 某集合裡 [field] 陣列含有 [value] 的文件 */
    suspend fun arrayContains(collection: String, field: String, value: String): List<Doc> {
        val q = buildJsonObject {
            put("structuredQuery", buildJsonObject {
                put("from", JsonArray(listOf(buildJsonObject { put("collectionId", collection) })))
                put("where", buildJsonObject {
                    put("fieldFilter", buildJsonObject {
                        put("field", buildJsonObject { put("fieldPath", field) })
                        put("op", "ARRAY_CONTAINS")
                        put("value", buildJsonObject { put("stringValue", value) })
                    })
                })
            })
        }
        val r = call(authed("$base:runQuery").post(q.toString().toRequestBody(JSON)))
        return (r as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.get("document")?.let { d -> toDoc(d.jsonObject) } }
    }

    /** 欄位路徑的一段（uid 可能以數字開頭，要用反引號） */
    fun key(k: String) = if (Regex("[A-Za-z_][A-Za-z_0-9]*").matches(k)) k else "`$k`"

    // ---- 內部 ----

    private val JSON = "application/json; charset=utf-8".toMediaType()
    private fun urlEnc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull

    private suspend fun authed(url: String) = Request.Builder().url(url).header("Authorization", "Bearer ${token()}")

    private suspend fun post(url: String, json: String) = call(Request.Builder().url(url).post(json.toRequestBody(JSON)))

    /** API key 若限定 Android App，要附上套件名稱與簽章（和 Firebase SDK 一樣） */
    private val certSha1: String by lazy {
        runCatching {
            val ctx = LedgerlyApp.instance
            val pm = ctx.packageManager
            @Suppress("DEPRECATION")
            val sig = if (android.os.Build.VERSION.SDK_INT >= 28)
                pm.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners?.firstOrNull()
            else pm.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_SIGNATURES).signatures?.firstOrNull()
            java.security.MessageDigest.getInstance("SHA-1").digest(sig!!.toByteArray()).joinToString("") { "%02X".format(it) }
        }.getOrDefault("")
    }

    private suspend fun call(b: Request.Builder): JsonElement = withContext(Dispatchers.IO) {
        val req = b.header("X-Android-Package", LedgerlyApp.instance.packageName).header("X-Android-Cert", certSha1).build()
        (testClient ?: Http.client).newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            when {
                resp.code == 404 -> throw NotFound()
                resp.code == 409 -> throw Conflict()
                !resp.isSuccessful -> {
                    val msg = runCatching { Http.json.parseToJsonElement(text).jsonObject["error"]?.jsonObject?.get("message")?.let { (it as JsonPrimitive).content } }.getOrNull()
                    throw IOException(if (resp.code == 403 || resp.code == 401) "沒有權限（${msg ?: resp.code}）" else "雲端錯誤 ${resp.code}${msg?.let { "：$it" }.orEmpty()}")
                }
                text.isBlank() -> JsonObject(emptyMap())
                else -> Http.json.parseToJsonElement(text)
            }
        }
    }

    /** 「a.b」攤平的欄位組回巢狀 map（PATCH 時 body 要巢狀，mask 用點分路徑） */
    private fun nest(fields: Map<String, Any?>): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        fields.forEach { (k, v) ->
            val parts = splitPath(k)
            var m: MutableMap<String, Any?> = out
            parts.dropLast(1).forEach { p ->
                @Suppress("UNCHECKED_CAST")
                m = (m.getOrPut(p) { LinkedHashMap<String, Any?>() } as MutableMap<String, Any?>)
            }
            m[parts.last()] = v
        }
        return out
    }

    private fun splitPath(k: String): List<String> {
        val out = ArrayList<String>(); val sb = StringBuilder(); var quoted = false
        k.forEach { c ->
            when {
                c == '`' -> quoted = !quoted
                c == '.' && !quoted -> { out += sb.toString(); sb.clear() }
                else -> sb.append(c)
            }
        }
        out += sb.toString()
        return out
    }

    private fun fieldsBody(fields: Map<String, Any?>) =
        JsonObject(mapOf("fields" to JsonObject(fields.mapValues { enc(it.value) }))).toString().toRequestBody(JSON)

    private fun enc(v: Any?): JsonElement = when (v) {
        null -> JsonObject(mapOf("nullValue" to JsonNull))
        is String -> JsonObject(mapOf("stringValue" to JsonPrimitive(v)))
        is Boolean -> JsonObject(mapOf("booleanValue" to JsonPrimitive(v)))
        is Int, is Long -> JsonObject(mapOf("integerValue" to JsonPrimitive(v.toString())))
        is Number -> JsonObject(mapOf("doubleValue" to JsonPrimitive(v.toDouble())))
        is List<*> -> JsonObject(mapOf("arrayValue" to JsonObject(mapOf("values" to JsonArray(v.map { enc(it) })))))
        is Map<*, *> -> JsonObject(mapOf("mapValue" to JsonObject(mapOf("fields" to JsonObject(v.entries.associate { it.key.toString() to enc(it.value) })))))
        else -> JsonObject(mapOf("stringValue" to JsonPrimitive(v.toString())))
    }

    private fun dec(e: JsonElement?): Any? {
        val o = e as? JsonObject ?: return null
        o["stringValue"]?.let { return (it as JsonPrimitive).content }
        o["integerValue"]?.let { return (it as JsonPrimitive).content.toLongOrNull() }
        o["doubleValue"]?.let { return (it as JsonPrimitive).content.toDoubleOrNull() }
        o["booleanValue"]?.let { return (it as JsonPrimitive).content == "true" }
        o["timestampValue"]?.let { return (it as JsonPrimitive).content }
        o["arrayValue"]?.let { return ((it as JsonObject)["values"] as? JsonArray).orEmpty().map { x -> dec(x) } }
        o["mapValue"]?.let { m -> return ((m as JsonObject)["fields"] as? JsonObject).orEmpty().mapValues { x -> dec(x.value) } }
        return null
    }

    private fun toDoc(o: JsonObject): Doc {
        val name = (o["name"] as JsonPrimitive).content
        return Doc(name.substringAfterLast('/'), (o["fields"] as? JsonObject).orEmpty().mapValues { dec(it.value) })
    }
}
