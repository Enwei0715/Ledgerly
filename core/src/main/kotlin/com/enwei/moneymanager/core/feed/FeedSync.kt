package com.enwei.moneymanager.core.feed

import kotlinx.serialization.json.Json

/** 伺服器檔案的同步規則：認得的格式版本、哪些檔案要下載、怎麼合併。 */
object FeedSync {
    /** App 認得的公開檔案格式版本；不認得時沿用快取。 */
    const val SCHEMA = 1

    val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

    const val NOTIFY_PATH = "rules/notify.json"
    const val MERCHANTS_PATH = "dict/merchants.json"

    fun isRulesPath(path: String): Boolean = path == NOTIFY_PATH || path == MERCHANTS_PATH

    /**
     * 只下載部分檔案時要存的 manifest：想要且已下載的檔案用遠端項目，
     * 其餘沿用本機項目（本機沒有就不存），以免誤判沒下載的檔案已是最新。
     * schema／updatedAt 只有在所有想要的遠端檔案都下載完才採用遠端值。
     */
    fun nextManifest(local: FeedManifest?, remote: FeedManifest, wanted: (String) -> Boolean, fetched: Set<String>): FeedManifest {
        val localBy = local?.files.orEmpty().associateBy { it.path }
        val remoteBy = remote.files.associateBy { it.path }
        val paths = remote.files.map { it.path } + local?.files.orEmpty().map { it.path }.filter { it !in remoteBy }
        val files = paths.distinct().mapNotNull { p ->
            if (wanted(p) && p in fetched) remoteBy[p] else localBy[p]
        }
        val complete = remote.files.all { !wanted(it.path) || it.path in fetched }
        return if (complete || local == null) remote.copy(files = files)
        else local.copy(files = files)
    }

    fun accepts(schema: Int): Boolean = schema == SCHEMA

    /** remote 中 sha256 和本機不同、或本機沒有的檔案。 */
    fun changed(local: FeedManifest?, remote: FeedManifest): List<FeedFile> {
        val have = local?.files.orEmpty().associate { it.path to it.sha256 }
        return remote.files.filter { have[it.path] != it.sha256 }
    }

    /** [changed] 再加上：需要（[wanted]）、清單有、但快取檔不存在（[exists] 為 false）的檔案，例如舊版只存了清單、沒有檔案。 */
    fun changedOrMissing(local: FeedManifest?, remote: FeedManifest, wanted: (String) -> Boolean, exists: (String) -> Boolean): List<FeedFile> {
        val ch = changed(local, remote)
        val paths = ch.mapTo(HashSet()) { it.path }
        return ch + remote.files.filter { it.path !in paths && wanted(it.path) && !exists(it.path) }
    }

    /**
     * 伺服器項目依 id 覆蓋本機；本機自己整理的（[keepLocal]）且伺服器沒有的保留；
     * 其他本機項目丟棄（伺服器已不再發布＝過期）。
     */
    fun <T> mergeById(local: List<T>, incoming: List<T>, id: (T) -> String, keepLocal: (T) -> Boolean): List<T> {
        val serverIds = incoming.mapTo(HashSet(), id)
        return incoming + local.filter { keepLocal(it) && id(it) !in serverIds }
    }
}
