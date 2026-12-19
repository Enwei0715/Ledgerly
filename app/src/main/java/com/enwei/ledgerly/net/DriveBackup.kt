package com.enwei.ledgerly.net

import android.content.Context
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.data.FullBackupIO
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Google 雲端備份：完整備份（.lgbak）存在使用者自己 Google 雲端硬碟裡帳理專屬的隱藏空間（appDataFolder）。
 * 只要求 drive.appdata 權限：只能存取帳理自己放的檔案，看不到雲端硬碟裡其他檔案。
 * 開關與狀態存在本機（不進備份）；備份內容與手動匯出相同（不含金鑰，設定備份密碼時會加密）。
 */
object DriveBackup {
    private const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
    private const val NAME = "ledgerly.lgbak"

    data class State(val enabled: Boolean = false, val last: Long = 0, val error: String = "", val needsAuth: Boolean = false)
    data class Remote(val id: String, val modified: Long, val size: Long, val device: String)

    private fun prefs() = LedgerlyApp.instance.getSharedPreferences("drive_backup", Context.MODE_PRIVATE)
    private val uploadLock = Mutex()
    private val _state = MutableStateFlow(read())
    val state: StateFlow<State> = _state

    private fun read() = prefs().let { State(it.getBoolean("on", false), it.getLong("last", 0), it.getString("err", "").orEmpty(), it.getBoolean("auth", false)) }
    private fun save(s: State) {
        prefs().edit().putBoolean("on", s.enabled).putLong("last", s.last).putString("err", s.error).putBoolean("auth", s.needsAuth).apply()
        _state.value = s
    }
    fun setEnabled(on: Boolean) = save(_state.value.copy(enabled = on, error = if (on) _state.value.error else "", needsAuth = false))

    /** 還原成功後標記本機已和雲端同步，讓後續新增／修改交易都能立刻觸發自動備份 */
    fun markRestored(modifiedMs: Long) = save(
        State(enabled = true, last = modifiedMs.coerceAtLeast(1L), error = "", needsAuth = false),
    )

    /** 登出時重設狀態，避免切換 Google 帳號後沿用舊帳號的備份時間 */
    fun resetOnSignOut() = save(State(enabled = false, last = 0L, error = "", needsAuth = false))

    /** 需要使用者在畫面上同意授權 */
    class NeedsConsent(val result: AuthorizationResult) : IOException("需要授權 Google 雲端硬碟")

    private fun request(): AuthorizationRequest {
        val b = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE)))
        // 指定為 App 帳號登入的那個 Google 帳號，不會備份到別的帳號
        Cloud.user.value?.email?.takeIf { it.isNotBlank() }?.let { b.setAccount(android.accounts.Account(it, "com.google")) }
        return b.build()
    }

    /** 取得存取權杖；尚未同意時丟出 [NeedsConsent]（畫面上用 result.pendingIntent 請使用者同意） */
    suspend fun token(ctx: Context): String {
        val r = suspendCancellableCoroutine<AuthorizationResult> { c ->
            Identity.getAuthorizationClient(ctx).authorize(request())
                .addOnSuccessListener { c.resume(it) }
                .addOnFailureListener { c.resumeWithException(IOException("Google 授權失敗：${it.message}", it)) }
        }
        if (r.hasResolution()) throw NeedsConsent(r)
        return r.accessToken ?: throw IOException("沒有取得 Google 授權")
    }

    /** 使用者在同意畫面按下同意後，從回傳的 Intent 取出權杖 */
    fun tokenFromIntent(ctx: Context, data: android.content.Intent?): String =
        Identity.getAuthorizationClient(ctx).getAuthorizationResultFromIntent(data).accessToken ?: throw IOException("沒有取得 Google 授權")

    // ---- Drive REST ----

    private fun auth(url: String, token: String) = Request.Builder().url(url).header("Authorization", "Bearer $token")

    private suspend fun call(b: Request.Builder): String = withContext(Dispatchers.IO) {
        Http.client.newCall(b.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching { Http.json.parseToJsonElement(text).jsonObject["error"]?.jsonObject?.get("message")?.let { (it as JsonPrimitive).content } }.getOrNull()
                throw IOException(when {
                    resp.code == 403 && msg?.contains("has not been used", true) == true -> "Google 雲端硬碟 API 尚未啟用"
                    resp.code == 401 -> "Google 授權已失效，請重新授權"
                    else -> "Google 雲端硬碟錯誤 ${resp.code}${msg?.let { "：$it" }.orEmpty()}"
                })
            }
            text
        }
    }

    /** 雲端上的備份（最新的在前） */
    suspend fun list(token: String): List<Remote> {
        val q = java.net.URLEncoder.encode("name = '$NAME' and trashed = false", "UTF-8")
        val text = call(auth("https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=$q&orderBy=modifiedTime%20desc&fields=files(id,modifiedTime,size,appProperties)", token).get())
        val files = Http.json.parseToJsonElement(text).jsonObject["files"] as? JsonArray ?: return emptyList()
        return files.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            fun s(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull
            Remote(
                id = s("id") ?: return@mapNotNull null,
                modified = runCatching { java.time.Instant.parse(s("modifiedTime")).toEpochMilli() }.getOrDefault(0L),
                size = s("size")?.toLongOrNull() ?: 0L,
                device = ((o["appProperties"] as? JsonObject)?.get("device") as? JsonPrimitive)?.contentOrNull.orEmpty(),
            )
        }
    }

    /** 上傳：先在本機匯出並讀回驗證，完整無誤才覆蓋雲端那份（只保留一份，雲端硬碟會自動保留舊版本） */
    suspend fun upload(ctx: Context, token: String) {
        // 新手機還沒還原時是空的：不可用空資料蓋掉雲端那份
        if (LedgerlyApp.repo.db.txns().all().isEmpty()) throw IOException("目前沒有交易資料，暫不備份")
        val tmp = File.createTempFile("drive-backup", ".tmp", ctx.cacheDir)
        try {
            withContext(Dispatchers.IO) {
                tmp.outputStream().use { FullBackupIO.export(LedgerlyApp.repo, BuildConfig.VERSION_NAME, it) }
                tmp.inputStream().use { FullBackupIO.read(it) }
            }
            val meta = buildJsonObject {
                put("name", NAME)
                putJsonObject("appProperties") { put("device", android.os.Build.MODEL); put("app", BuildConfig.VERSION_NAME) }
            }
            val existing = list(token).firstOrNull()
            val body = MultipartBody.Builder().setType("multipart/related".toMediaType())
                .addPart((if (existing == null) buildJsonObject { meta.forEach { (k, v) -> put(k, v) }; putJsonArray("parents") { add(JsonPrimitive("appDataFolder")) } } else meta)
                    .toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .addPart(tmp.asRequestBody("application/octet-stream".toMediaType()))
                .build()
            if (existing == null) call(auth("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart", token).post(body))
            else call(auth("https://www.googleapis.com/upload/drive/v3/files/${existing.id}?uploadType=multipart", token).patch(body))
        } finally { tmp.delete() }
    }

    /** 下載到本機暫存檔（還原用） */
    suspend fun download(ctx: Context, token: String, id: String): File = withContext(Dispatchers.IO) {
        val f = File(ctx.cacheDir, "drive-restore.lgbak")
        Http.client.newCall(auth("https://www.googleapis.com/drive/v3/files/$id?alt=media", token).get().build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("下載失敗（${resp.code}）")
            f.outputStream().use { o -> resp.body!!.byteStream().use { it.copyTo(o) } }
        }
        f
    }

    /** 立即備份（畫面上按的，或背景定期）；成功或失敗都記下狀態 */
    suspend fun backupNow(ctx: Context, token: String? = null): Result<Unit> = uploadLock.withLock {
        val r = runCatching { upload(ctx, token ?: token(ctx)) }
        r.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
        val s = _state.value
        save(if (r.isSuccess) s.copy(last = System.currentTimeMillis(), error = "", needsAuth = false)
            else s.copy(error = com.enwei.ledgerly.ui.friendlyError(r.exceptionOrNull()!!), needsAuth = r.exceptionOrNull() is NeedsConsent))
        r
    }

    /** 資料變動後的自動備份：避免覆蓋空帳本，且當本機從未備份但雲端已有舊檔時先擋下提醒使用者 */
    suspend fun backupAfterChange(ctx: Context): Result<Unit> = uploadLock.withLock {
        val cur = _state.value
        if (!cur.enabled || Cloud.user.value == null || cur.needsAuth) return@withLock Result.success(Unit)
        if (LedgerlyApp.repo.db.txns().all().isEmpty()) return@withLock Result.success(Unit)
        var blockedByRemote = false
        val r = runCatching {
            val tok = token(ctx)
            if (_state.value.last <= 0L) {
                val remotes = list(tok)
                if (remotes.isNotEmpty()) {
                    blockedByRemote = true
                    val msg = "雲端已有舊備份，請先點「雲端還原」或手動按「雲端備份」覆蓋"
                    save(_state.value.copy(error = msg, needsAuth = false))
                    throw IOException(msg)
                }
            }
            upload(ctx, tok)
        }
        r.exceptionOrNull()?.let { if (it is kotlinx.coroutines.CancellationException) throw it }
        if (!blockedByRemote) {
            val s = _state.value
            save(
                if (r.isSuccess) s.copy(last = System.currentTimeMillis(), error = "", needsAuth = false)
                else s.copy(error = com.enwei.ledgerly.ui.friendlyError(r.exceptionOrNull()!!), needsAuth = r.exceptionOrNull() is NeedsConsent),
            )
        }
        r
    }

    /** 背景：開啟且距上次成功超過約一天才備份 */
    fun due(): Boolean = _state.value.let { it.enabled && Cloud.user.value != null && System.currentTimeMillis() - it.last >= 20 * 3600_000L }
}
