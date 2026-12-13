package com.enwei.ledgerly.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.core.feed.FeedDigestFile
import com.enwei.ledgerly.core.feed.FeedManifest
import com.enwei.ledgerly.core.feed.FeedMerchantsFile
import com.enwei.ledgerly.core.feed.FeedNotifyFile
import com.enwei.ledgerly.data.ServerRules
import com.enwei.ledgerly.core.feed.FeedNews
import com.enwei.ledgerly.core.feed.FeedReportFile
import com.enwei.ledgerly.core.feed.FeedSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException

/**
 * 下載帳理共用伺服器的公開新聞資料（只下載，不上傳任何資料）。
 * 快取在 filesDir/feed/：只下載 manifest 中有變動的檔案；連不上或格式版本不認得時讀快取。
 */
object FeedClient {
    data class SyncResult(
        val news: FeedNews?,
        val digests: List<FeedDigestFile>,
        val report: FeedReportFile?,
        /** 這次沒能從伺服器更新的原因（讀快取時也會有） */
        val error: String?,
    )

    private fun dir(ctx: Context) = File(ctx.filesDir, "feed")
    fun cacheFile(ctx: Context, path: String) = File(dir(ctx), path.replace('/', File.separatorChar))

    /** 曾經同步成功過（有快取）。 */
    fun hasCache(ctx: Context): Boolean = File(dir(ctx), "manifest.json").exists()

    /** 新聞同步與規則同步共用：同一時間只有一個在下載並寫 manifest。 */
    private val lock = Mutex()

    private class Downloaded(val fetched: Set<String>, val failed: Boolean)

    suspend fun sync(ctx: Context, wifiOnly: Boolean): SyncResult = withContext(Dispatchers.IO) {
        val error = when {
            wifiOnly && !unmetered(ctx) -> "目前不是 Wi-Fi，沿用上次下載的新聞"
            else -> runSync(ctx, { true }, "新聞", "無法連線至新聞伺服器")
        }
        result(ctx, error)
    }

    /** 下載通知格式庫與商家字典；回傳錯誤說明，成功為 null。 */
    suspend fun syncRules(ctx: Context, wifiOnly: Boolean): String? = withContext(Dispatchers.IO) {
        if (wifiOnly && !unmetered(ctx)) "目前不是 Wi-Fi，沿用上次下載的格式庫"
        else runSync(ctx, FeedSync::isRulesPath, "格式庫", "無法連線至伺服器")
    }

    /** 讀取目前快取中的伺服器新聞與報告（不發起網路下載）。 */
    fun cached(ctx: Context): SyncResult = result(ctx, null)

    private suspend fun runSync(ctx: Context, wanted: (String) -> Boolean, what: String, offline: String): String? {
        var fetched: Set<String> = emptySet()
        val error = lock.withLock {
            val local = readCache(ctx, "manifest.json", FeedManifest.serializer())
            runCatching { download(ctx, local, wanted).also { fetched = it.fetched; if (it.failed) throw IOException("部分${what}檔案下載失敗") } }
                .exceptionOrNull()?.let { e ->
                    if (e is IOException && e !is SchemaException) offline else e.message ?: offline
                }
        }
        // 任何一次同步只要寫入了規則檔，就更新記憶體中的規則
        if (fetched.any(FeedSync::isRulesPath)) ServerRules.load(ctx)
        return error
    }

    private class SchemaException : IOException("伺服器的資料格式較新，請更新 App")

    private val newsPath = Regex("""news/(latest|digest/\d{4}-\d{2}-\d{2}|report/\d{4}-\d{2}-\d{2})\.json""")

    /** 下載後檢查內容：規則檔必須能解析且格式版本認得，否則不算下載成功。 */
    private fun verify(path: String, text: String) {
        when (path) {
            FeedSync.NOTIFY_PATH -> check(FeedSync.accepts(FeedSync.json.decodeFromString(FeedNotifyFile.serializer(), text).schema))
            FeedSync.MERCHANTS_PATH -> check(FeedSync.accepts(FeedSync.json.decodeFromString(FeedMerchantsFile.serializer(), text).schema))
        }
    }

    private fun download(ctx: Context, local: FeedManifest?, wantedByCaller: (String) -> Boolean): Downloaded {
        val remoteText = get("manifest.json")
        val remote = FeedSync.json.decodeFromString(FeedManifest.serializer(), remoteText)
        if (!FeedSync.accepts(remote.schema)) throw SchemaException()
        // 只處理預期的路徑，避免寫到快取資料夾以外
        val wanted = { p: String -> wantedByCaller(p) && (newsPath.matches(p) || FeedSync.isRulesPath(p)) }
        val changed = FeedSync.changedOrMissing(local, remote, wanted) { cacheFile(ctx, it).exists() }.map { it.path }.toSet()
        // 已經是最新的檔案算「已取得」，這樣全部取得時才會採用遠端的 schema／updatedAt
        val fetched = HashSet<String>(remote.files.map { it.path }.filter { wanted(it) && it !in changed })
        var failed = false
        for (f in remote.files) {
            if (f.path !in changed || !wanted(f.path)) continue
            // 檔案寫入並驗證成功才算下載；失敗的沿用舊的 manifest 項目，下次再重試
            runCatching {
                val text = get(f.path, f.sha256)
                verify(f.path, text)
                writeAtomic(cacheFile(ctx, f.path), text)
            }.onSuccess { fetched += f.path }.onFailure { failed = true }
        }
        val listed = remote.files.map { it.path }.toSet()
        val next = FeedSync.nextManifest(local, remote, wanted, fetched)
        // 伺服器不再列出的檔案（只限這次負責的種類）從 manifest 與快取移除
        val saved = next.copy(files = next.files.filter { !wanted(it.path) || it.path in listed })
        dir(ctx).walkBottomUp().filter { it.isFile && it.name != "manifest.json" }.forEach { file ->
            val rel = file.relativeTo(dir(ctx)).invariantSeparatorsPath
            if (wanted(rel) && rel !in listed) file.delete()
        }
        writeAtomic(File(dir(ctx), "manifest.json"), FeedSync.json.encodeToString(FeedManifest.serializer(), saved))
        return Downloaded(fetched.filter { it in changed }.toSet(), failed)
    }

    private fun result(ctx: Context, error: String?): SyncResult {
        val m = readCache(ctx, "manifest.json", FeedManifest.serializer())
        val paths = m?.files.orEmpty().map { it.path }
        return SyncResult(
            news = readCache(ctx, "news/latest.json", FeedNews.serializer())?.takeIf { FeedSync.accepts(it.schema) },
            digests = paths.filter { it.startsWith("news/digest/") }.sorted()
                .mapNotNull { readCache(ctx, it, FeedDigestFile.serializer())?.takeIf { d -> FeedSync.accepts(d.schema) } },
            report = paths.filter { it.startsWith("news/report/") }.maxOrNull()
                ?.let { readCache(ctx, it, FeedReportFile.serializer()) }?.takeIf { FeedSync.accepts(it.schema) },
            error = error,
        )
    }

    private fun <T> readCache(ctx: Context, path: String, ser: kotlinx.serialization.KSerializer<T>): T? {
        val f = if (path == "manifest.json") File(dir(ctx), path) else cacheFile(ctx, path)
        return if (f.exists()) runCatching { FeedSync.json.decodeFromString(ser, f.readText()) }.getOrNull() else null
    }

    /** 檔案網址加上 sha（內容版本）：避開 CDN 還沒更新的舊檔案。 */
    fun urlOf(path: String, sha: String): String = BuildConfig.FEED_BASE + path + "?v=" + sha

    private fun get(path: String, sha: String = (System.currentTimeMillis() / 60_000).toString()): String {
        val req = Request.Builder().url(urlOf(path, sha)).header("User-Agent", "Ledgerly/" + BuildConfig.VERSION_NAME).build()
        return Http.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body!!.string()
        }
    }

    private fun writeAtomic(file: File, text: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) { file.delete(); if (!tmp.renameTo(file)) throw IOException("無法寫入新聞快取") }
    }

    internal fun unmetered(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
