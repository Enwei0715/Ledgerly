package com.enwei.ledgerly.net

import android.content.Context
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.core.places.StoreMap
import com.enwei.ledgerly.core.places.StoreMapCatalog
import com.enwei.ledgerly.core.places.StoreMapFile
import com.enwei.ledgerly.core.places.StoreMapIndex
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
                // 台灣 + 使用者另外下載的國家，合成一份（各國座標不重疊，格子索引照常運作）
                val files = (listOf(file(ctx, MAP_FILE)) + installedAbroad(ctx).map { file(ctx, "$it.tsv.gz") }).filter { it.exists() }
                if (files.isEmpty()) return null
                val good = files.filter { f ->
                    runCatching { GZIPInputStream(f.inputStream().buffered()).use { it.read() } }.isSuccess
                }
                // 讀不出來的地圖刪掉（連同說明檔），下次同步重新下載，不會每次查詢都重讀一遍
                (files - good.toSet()).forEach { bad ->
                    bad.delete()
                    if (bad.name == MAP_FILE) file(ctx, INDEX_FILE).delete() else file(ctx, bad.name.removeSuffix(".tsv.gz") + ".json").delete()
                }
                if (good.isEmpty()) return null
                val parsed = runCatching {
                    val readers = good.map { GZIPInputStream(it.inputStream().buffered()).bufferedReader(Charsets.UTF_8) }
                    try { StoreMap.parse(readers.asSequence().flatMap { it.lineSequence() }) } finally { readers.forEach { it.close() } }
                }.getOrNull()?.takeIf { it.size > 0 }
                return parsed?.also { cached = it }
            }
        }

    /** 地圖是否已下載（不讀進記憶體）。 */
    fun downloaded(ctx: Context): Boolean = file(ctx, MAP_FILE).exists()

    // ---------- 國外商店地圖：使用者同意後才下載 ----------

    /** 已下載的國外地圖（國家代碼）。 */
    fun installedAbroad(ctx: Context): List<String> =
        File(ctx.filesDir, DIR).listFiles().orEmpty().map { it.name }
            .filter { it.endsWith(".tsv.gz") && it != MAP_FILE }.map { it.removeSuffix(".tsv.gz") }
            .filter { StoreMapFile.validCc(it) }.sorted()

    /** 某國的地圖是否在手機上（台灣看原本的檔案）。 */
    fun hasCountry(ctx: Context, cc: String): Boolean = if (cc == "tw") downloaded(ctx) else file(ctx, "$cc.tsv.gz").exists()

    /** 已下載的國家地圖佔多少空間（位元組）。 */
    fun sizeOnDisk(ctx: Context, cc: String): Long = file(ctx, if (cc == "tw") MAP_FILE else "$cc.tsv.gz").length()

    /** 可下載的國家清單；沒網路或伺服器還沒有清單時退回讀取台灣 index.json，仍失敗才回傳 null。 */
    suspend fun catalog(): StoreMapCatalog? = withContext(Dispatchers.IO) {
        val t = System.currentTimeMillis() / 3_600_000
        runCatching {
            json.decodeFromString(StoreMapCatalog.serializer(), fetch("places/countries.json?t=$t").toString(Charsets.UTF_8))
        }.getOrNull()?.takeIf { it.schema == StoreMapFile.SCHEMA && it.countries.isNotEmpty() }
            ?: runCatching {
                val tw = json.decodeFromString(StoreMapIndex.serializer(), fetch("places/$INDEX_FILE?t=$t").toString(Charsets.UTF_8))
                if (tw.schema != StoreMapFile.SCHEMA) null
                else StoreMapCatalog(
                    schema = StoreMapFile.SCHEMA,
                    updatedAt = tw.updatedAt,
                    countries = listOf(
                        tw.copy(
                            cc = tw.cc.ifBlank { "tw" },
                            bbox = tw.bbox.ifEmpty { listOf(21.8, 119.3, 25.4, 122.1) },
                        ),
                    ),
                )
            }.getOrNull()
    }

    /**
     * 下載（或更新）一國的商店地圖。使用者在畫面上同意後才呼叫；[allowMetered] 為 false 時只在 Wi-Fi 下載。
     * 回傳錯誤訊息，成功時回傳 null。
     */
    suspend fun downloadCountry(ctx: Context, cc: String, allowMetered: Boolean): String? = withContext(Dispatchers.IO) {
        if (cc == "tw") return@withContext sync(ctx)
        if (!StoreMapFile.validCc(cc)) return@withContext "找不到這個地區的地圖"
        if (!allowMetered && !FeedClient.unmetered(ctx)) return@withContext "目前不是 Wi-Fi，連上 Wi-Fi 後會再下載"
        runCatching {
            val indexText = fetch("places/$cc.json?t=${System.currentTimeMillis() / 3_600_000}").toString(Charsets.UTF_8)
            val index = json.decodeFromString(StoreMapIndex.serializer(), indexText)
            if (index.schema != StoreMapFile.SCHEMA) return@runCatching "商店地圖格式不符，請更新 App"
            val local = file(ctx, "$cc.json").takeIf { it.exists() }?.readText()
                ?.let { runCatching { json.decodeFromString(StoreMapIndex.serializer(), it) }.getOrNull() }
            if (local?.sha256 == index.sha256 && file(ctx, "$cc.tsv.gz").exists()) return@runCatching null
            val bytes = fetch("places/$cc.tsv.gz?v=${index.sha256}")
            if (!StoreMapFile.accept(index, bytes)) return@runCatching "地圖下載不完整，請稍後再試"
            replace(file(ctx, "$cc.tsv.gz")) { it.writeBytes(bytes) }
            replace(file(ctx, "$cc.json")) { it.writeText(indexText) }
            cached = null
            null
        }.getOrElse { "無法下載地圖，請稍後再試" }
    }

    /** 刪除一國的地圖（台灣的地圖由系統維護，不在這裡刪）。 */
    fun removeCountry(ctx: Context, cc: String) {
        if (cc == "tw" || !StoreMapFile.validCc(cc)) return
        file(ctx, "$cc.tsv.gz").delete(); file(ctx, "$cc.json").delete()
        cached = null
    }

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
        }.getOrElse { "無法下載商店地圖" }.also {
            // 已下載的國外地圖也一起更新（同樣只在 Wi-Fi）
            installedAbroad(ctx).forEach { cc -> downloadCountry(ctx, cc, allowMetered = false) }
        }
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
