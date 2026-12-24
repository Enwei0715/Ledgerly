package com.enwei.ledgerly.net

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.core.VersionUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import okhttp3.Request
import java.io.File
import java.io.IOException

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

/**
 * 從 GitHub Releases 檢查並下載新版 APK。
 * 私人儲存庫需要在設定中填入具 Contents 讀取權限的 GitHub Token。
 */
object Updater {
    private fun authHeaders(token: String) = buildMap {
        put("Accept", "application/vnd.github+json")
        if (token.isNotBlank()) put("Authorization", "Bearer ${token.trim()}")
    }

    /**
     * 最新版。帶 Token 失敗（Token 過期、被撤銷時 GitHub 會回 401，連公開儲存庫也查不到）就改成不帶 Token 再查一次。
     */
    suspend fun latest(token: String): ReleaseInfo? = runCatching {
        if (token.isBlank()) latestWith("") else runCatching { latestWith(token) }.getOrElse { latestWith("") }
    }.getOrElse { e -> fromReleasePage() ?: throw e }

    /** API 被限流（未登入每小時 60 次，行動網路常共用 IP）時，改看發布頁的轉址取得最新版本。 */
    private suspend fun fromReleasePage(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val repo = BuildConfig.UPDATE_REPO
        val req = Request.Builder().url("https://github.com/$repo/releases/latest").header("User-Agent", Http.USER_AGENT).build()
        val finalUrl = runCatching { Http.client.newCall(req).execute().use { if (it.isSuccessful) it.request.url.toString() else null } }.getOrNull()
        val p = finalUrl?.let { com.enwei.ledgerly.core.UpdateCheck.fromReleasePage(it, repo) } ?: return@withContext null
        ReleaseInfo(tag = p.tag, versionCode = VersionUtil.codeFromTag(p.tag) ?: 0, notes = "", assetApiUrl = "", assetBrowserUrl = p.apkUrl, sizeBytes = 0)
    }

    private suspend fun latestWith(token: String): ReleaseInfo? {
        val root = Http.getJson("https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest", authHeaders(token))
        val tag = root.str("tag_name") ?: return null
        val asset = (root.obj("assets") as? JsonArray)?.firstOrNull { it.str("name")?.endsWith(".apk") == true } ?: return null
        return ReleaseInfo(
            tag = tag,
            versionCode = VersionUtil.codeFromTag(tag) ?: 0,
            // 拿掉 commit 訊息裡給開發用的標記行
            notes = root.str("body").orEmpty().lines().filterNot { it.startsWith("Co-Authored-By:") || it.startsWith("Claude-Session:") }.joinToString("\n").trim(),
            assetApiUrl = asset.str("url").orEmpty(),
            assetBrowserUrl = asset.str("browser_download_url").orEmpty(),
            sizeBytes = asset.num("size")?.toLong() ?: 0,
        )
    }

    fun isNewer(r: ReleaseInfo) = r.versionCode > BuildConfig.VERSION_CODE

    /** 下載新版；帶 Token 下載失敗時改用公開下載網址。 */
    /** 下載新版：GitHub 偶爾回 5xx（例如 504）或連線中斷，自動等一下再試，最多 3 次 */
    suspend fun download(context: Context, r: ReleaseInfo, token: String, onProgress: (Float) -> Unit): File {
        var last: Throwable? = null
        repeat(3) { attempt ->
            val res = runCatching {
                if (token.isBlank()) downloadWith(context, r, "", onProgress)
                else runCatching { downloadWith(context, r, token, onProgress) }.getOrElse { downloadWith(context, r, "", onProgress) }
            }
            res.getOrNull()?.let { return it }
            last = res.exceptionOrNull()
            val msg = last?.message.orEmpty()
            val retryable = Regex("HTTP 5\\d\\d").containsMatchIn(msg) || last is IOException
            if (!retryable) throw last!!
            if (attempt < 2) kotlinx.coroutines.delay(2000L * (attempt + 1))
        }
        throw last ?: IOException("下載失敗")
    }

    private suspend fun downloadWith(context: Context, r: ReleaseInfo, token: String, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "Ledgerly-${r.tag}.apk")

        // 私人庫：先以 API 取得簽名下載網址（302），再不帶 Token 下載，避免 S3 拒絕
        val url = if (token.isNotBlank() && r.assetApiUrl.isNotBlank()) {
            val noRedirect = Http.client.newBuilder().followRedirects(false).followSslRedirects(false).build()
            val req = Request.Builder().url(r.assetApiUrl)
                .header("Authorization", "Bearer ${token.trim()}")
                .header("Accept", "application/octet-stream")
                .header("User-Agent", Http.USER_AGENT)
                .build()
            noRedirect.newCall(req).execute().use { resp ->
                when {
                    resp.isRedirect -> resp.header("Location") ?: throw IOException("缺少下載位置")
                    resp.isSuccessful -> {
                        writeBody(resp.body!!, target, r.sizeBytes, onProgress)
                        return@withContext target
                    }
                    else -> throw IOException("下載失敗 HTTP ${resp.code}")
                }
            }
        } else r.assetBrowserUrl

        Http.client.newCall(Request.Builder().url(url).header("User-Agent", Http.USER_AGENT).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("下載失敗 HTTP ${resp.code}")
            writeBody(resp.body!!, target, r.sizeBytes, onProgress)
        }
        verifyApkDigestIfPresent(target, r.notes)
        verifyApkSignature(context, target)
        target
    }

    internal fun sha256Hex(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    internal fun extractExpectedSha256(notes: String, fileName: String): String? {
        val escaped = Regex.escape(fileName)
        val lineMatch = Regex("([a-fA-F0-9]{64})\\s+\\*?.*$escaped").find(notes)
            ?: Regex("(?:SHA-?256|sha256)[:\\s]+([a-fA-F0-9]{64})").find(notes)
        return lineMatch?.groupValues?.getOrNull(1)?.lowercase()
    }

    private fun verifyApkDigestIfPresent(apk: File, notes: String) {
        val expected = extractExpectedSha256(notes, apk.name) ?: return
        val actual = sha256Hex(apk)
        if (!actual.equals(expected, ignoreCase = true)) {
            apk.delete()
            throw SecurityException("安裝檔雜湊驗證失敗，已刪除檔案")
        }
    }

    @Suppress("DEPRECATION")
    private fun signingCertDigests(pkgInfo: android.content.pm.PackageInfo?): Set<String> {
        if (pkgInfo == null) return emptySet()
        val sigs: Array<android.content.pm.Signature>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.let { info ->
                if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
            }
        } else {
            pkgInfo.signatures
        }
        if (sigs.isNullOrEmpty()) return emptySet()
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return sigs.map { sig ->
            md.reset()
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    internal fun verifyApkSignature(context: Context, apk: File) {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            android.content.pm.PackageManager.GET_SIGNATURES
        }
        val installedInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, flags)
            }
        }.getOrNull()
        val installedDigests = signingCertDigests(installedInfo)

        val archiveInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apk.absolutePath, android.content.pm.PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apk.absolutePath, flags)
            }
        }.getOrNull()
        val archiveDigests = signingCertDigests(archiveInfo)

        if (installedDigests.isEmpty() || archiveDigests.isEmpty() || installedDigests.intersect(archiveDigests).isEmpty()) {
            apk.delete()
            throw SecurityException("安裝檔簽章與目前應用程式不符，已基於安全考量中止安裝")
        }
    }

    private fun writeBody(body: okhttp3.ResponseBody, target: File, expected: Long, onProgress: (Float) -> Unit) {
        val total = body.contentLength().takeIf { it > 0 } ?: expected
        body.byteStream().use { input ->
            target.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                var read = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    read += n
                    if (total > 0) onProgress(read.toFloat() / total)
                }
            }
        }
    }

    fun canInstall(context: Context) =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun install(context: Context, apk: File) {
        verifyApkSignature(context, apk)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
