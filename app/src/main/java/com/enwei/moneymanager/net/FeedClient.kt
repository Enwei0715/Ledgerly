package com.enwei.moneymanager.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.enwei.moneymanager.BuildConfig
import com.enwei.moneymanager.core.feed.FeedDigestFile
import com.enwei.moneymanager.core.feed.FeedManifest
import com.enwei.moneymanager.core.feed.FeedNews
import com.enwei.moneymanager.core.feed.FeedReportFile
import com.enwei.moneymanager.core.feed.FeedSync
import kotlinx.coroutines.Dispatchers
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
    private fun cacheFile(ctx: Context, path: String) = File(dir(ctx), path.replace('/', File.separatorChar))

    /** 曾經同步成功過（有快取）。 */
    fun hasCache(ctx: Context): Boolean = File(dir(ctx), "manifest.json").exists()

    suspend fun sync(ctx: Context, wifiOnly: Boolean): SyncResult = withContext(Dispatchers.IO) {
        val local = readCache(ctx, "manifest.json", FeedManifest.serializer())
        val error = when {
            wifiOnly && !unmetered(ctx) -> "目前不是 Wi-Fi，沿用上次下載的新聞"
            else -> runCatching { download(ctx, local) }.exceptionOrNull()?.let { e ->
                if (e is IOException && e !is SchemaException) "無法連線至新聞伺服器" else e.message ?: "無法連線至新聞伺服器"
            }
        }
        result(ctx, error)
    }

    private class SchemaException : IOException("新聞伺服器的資料格式較新，請更新 App")

    private fun download(ctx: Context, local: FeedManifest?) {
        val remoteText = get("manifest.json")
        val remote = FeedSync.json.decodeFromString(FeedManifest.serializer(), remoteText)
        if (!FeedSync.accepts(remote.schema)) throw SchemaException()
        val failed = HashSet<String>()
        for (f in FeedSync.changed(local, remote)) {
            // 只接受預期的路徑，避免寫到快取資料夾以外
            if (!Regex("""news/(latest|digest/\d{4}-\d{2}-\d{2}|report/\d{4}-\d{2}-\d{2})\.json""").matches(f.path)) continue
            runCatching { writeAtomic(cacheFile(ctx, f.path), get(f.path, f.sha256)) }.onFailure { failed += f.path }
        }
        // 下載失敗的檔案沿用舊的 manifest 項目，下次再重試
        val old = local?.files.orEmpty().associateBy { it.path }
        val saved = remote.copy(files = remote.files.mapNotNull { if (it.path in failed) old[it.path] else it })
        // 伺服器不再列出的檔案刪掉
        val keep = saved.files.map { it.path }.toSet()
        dir(ctx).walkBottomUp().filter { it.isFile && it.name != "manifest.json" }.forEach { file ->
            val rel = file.relativeTo(dir(ctx)).invariantSeparatorsPath
            if (rel !in keep) file.delete()
        }
        writeAtomic(File(dir(ctx), "manifest.json"), FeedSync.json.encodeToString(FeedManifest.serializer(), saved))
        if (failed.isNotEmpty()) throw IOException("部分新聞檔案下載失敗")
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

    private fun unmetered(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}
