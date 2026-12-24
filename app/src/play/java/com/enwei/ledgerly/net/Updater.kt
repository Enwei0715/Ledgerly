package com.enwei.ledgerly.net

import android.content.Context
import java.io.File

data class ReleaseInfo(
    val tag: String,
    val versionCode: Int,
    val notes: String,
    val assetApiUrl: String,
    val assetBrowserUrl: String,
    val sizeBytes: Long,
) {
    /** 給使用者看的版本號：「v2.2.3-402」→「2.2.3」（舊格式「v2.1.399」照原樣） */
    val display: String get() = tag.removePrefix("v").substringBefore("-")
}

/** Google Play 版的更新一律交給 Play：不查詢、不下載、不安裝（Play 政策禁止自行更新）。 */
@Suppress("UNUSED_PARAMETER")
object Updater {
    suspend fun latest(token: String): ReleaseInfo? = null
    fun isNewer(r: ReleaseInfo): Boolean = false
    suspend fun download(context: Context, r: ReleaseInfo, token: String, onProgress: (Float) -> Unit): File =
        throw UnsupportedOperationException()
    fun canInstall(context: Context): Boolean = false
    fun openInstallPermission(context: Context) = Unit
    fun install(context: Context, apk: File) = Unit
}
