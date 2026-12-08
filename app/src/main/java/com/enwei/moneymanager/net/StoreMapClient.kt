package com.enwei.moneymanager.net

import android.content.Context
import com.enwei.moneymanager.BuildConfig
import com.enwei.moneymanager.core.places.StoreMap
import com.enwei.moneymanager.core.places.StoreMapFile
import com.enwei.moneymanager.core.places.StoreMapIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream

/**
 * 商店地圖（OpenStreetMap，公開資料）：在 Wi-Fi 下整份下載，之後在手機上查附近店家，位置不會送到伺服器。
 * 下載後先核對 SHA-256，完整才取代舊檔；下載失敗或中斷時沿用舊檔。沒有地圖時一切照舊。
 */
object StoreMapClient {
    private const val DIR = "places"
    private const val MAP_FILE = "tw.tsv.gz"
    private const val INDEX_FILE = "index.json"
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile private var cached: StoreMap? = null
    @Volatile private var appCtx: Context? = null

    fun init(ctx: Context) { appCtx = ctx.applicationContext }

    private fun file(ctx: Context, name: String) = File(File(ctx.filesDir, DIR), name)

    /** 已下載的商店地圖（第一次用到時才讀進記憶體）；沒有地圖或讀取失敗時為 null。 */
    val map: StoreMap?
        get() {
            cached?.let { return it }
            val ctx = appCtx ?: return null
            synchronized(this) {
                cached?.let { return it }
                val f = file(ctx, MAP_FILE)
                if (!f.exists()) return null
                val parsed = runCatching {
                    GZIPInputStream(f.inputStream().buffered()).bufferedReader(Charsets.UTF_8).useLines { StoreMap.parse(it) }
                }.getOrNull()?.takeIf { it.size > 0 }
                // 讀不出來的地圖刪掉（連同 index），下次同步重新下載，不會每次查詢都重讀一遍
                if (parsed == null) { f.delete(); file(ctx, INDEX_FILE).delete() }
                return parsed?.also { cached = it }
            }
        }

    /** 地圖是否已下載（不讀進記憶體）。 */
    fun downloaded(ctx: Context): Boolean = file(ctx, MAP_FILE).exists()

    /** 記憶體不足時釋放（下次用到再讀）。 */
    fun release() { cached = null }

    /** 檢查並下載新地圖。只在不計流量的網路（Wi-Fi）下載；回傳錯誤訊息，成功或不需更新時回傳 null。 */
    suspend fun sync(ctx: Context): String? = withContext(Dispatchers.IO) {
        if (!FeedClient.unmetered(ctx)) return@withContext "目前不是 Wi-Fi，稍後再下載商店地圖"
        runCatching {
            val indexText = fetch("places/$INDEX_FILE?t=${System.currentTimeMillis() / 3_600_000}").toString(Charsets.UTF_8)
            val index = json.decodeFromString(StoreMapIndex.serializer(), indexText)
            if (index.schema != StoreMapFile.SCHEMA) return@runCatching "商店地圖格式不符，請更新 App"
            val local = file(ctx, INDEX_FILE).takeIf { it.exists() }?.readText()
                ?.let { runCatching { json.decodeFromString(StoreMapIndex.serializer(), it) }.getOrNull() }
            if (local?.sha256 == index.sha256 && file(ctx, MAP_FILE).exists()) return@runCatching null
            val bytes = fetch("places/$MAP_FILE?v=${index.sha256}")
            if (!StoreMapFile.accept(index, bytes)) return@runCatching "商店地圖下載不完整，沿用原本的地圖"
            replace(file(ctx, MAP_FILE)) { it.writeBytes(bytes) }
            replace(file(ctx, INDEX_FILE)) { it.writeText(indexText) }
            cached = null
            null
        }.getOrElse { "無法下載商店地圖" }
    }

    private fun fetch(path: String): ByteArray {
        val req = Request.Builder().url(BuildConfig.FEED_BASE + path).header("User-Agent", "Ledgerly/" + BuildConfig.VERSION_NAME).build()
        return Http.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body!!.bytes()
        }
    }

    /** 先寫暫存檔再整個換掉：中途失敗不會留下半個檔案。 */
    private fun replace(target: File, write: (File) -> Unit) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".tmp")
        write(tmp)
        Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
