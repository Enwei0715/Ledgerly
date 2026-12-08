package com.enwei.moneymanager.core.feed

import kotlinx.serialization.json.Json

/** 伺服器檔案的同步規則：認得的格式版本、哪些檔案要下載、怎麼合併。 */
object FeedSync {
    /** App 認得的公開檔案格式版本；不認得時沿用快取。 */
    const val SCHEMA = 1

    val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; explicitNulls = false }

    fun accepts(schema: Int): Boolean = schema == SCHEMA

    /** remote 中 sha256 和本機不同、或本機沒有的檔案。 */
    fun changed(local: FeedManifest?, remote: FeedManifest): List<FeedFile> {
        val have = local?.files.orEmpty().associate { it.path to it.sha256 }
        return remote.files.filter { have[it.path] != it.sha256 }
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
