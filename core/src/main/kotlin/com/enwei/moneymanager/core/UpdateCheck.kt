package com.enwei.moneymanager.core

/** 檢查更新的純邏輯：GitHub API 受限時改看發布頁的轉址，錯誤訊息不外露網址。 */
object UpdateCheck {
    /** 更新只說明一次：在更新視窗按「立即更新」時已看過這版（[notesSeen]＝那版的 versionCode）說明，更新後就不再顯示「更新內容」。 */
    fun showWhatsNew(current: Int, notesSeen: Int): Boolean = notesSeen != current

    data class PageRelease(val tag: String, val apkUrl: String)

    /** `https://github.com/{repo}/releases/latest` 轉址後的網址 → 版本標籤與 APK 下載網址（CI 產生的檔名是 Ledgerly-主.次.修.apk）。 */
    fun fromReleasePage(finalUrl: String, repo: String): PageRelease? {
        val tag = Regex("/releases/tag/([^/?#]+)$").find(finalUrl.trim())?.groupValues?.get(1) ?: return null
        val version = tag.removePrefix("v").substringBefore("-")
        return PageRelease(tag, "https://github.com/$repo/releases/download/$tag/Ledgerly-$version.apk")
    }

    /** 給使用者看的檢查失敗原因。 */
    fun errorText(message: String?, tokenBlank: Boolean): String {
        val m = message.orEmpty()
        return when {
            !tokenBlank && "401" in m -> "Token 無效或已過期，請重新建立"
            "403" in m || "429" in m -> "檢查次數暫時達到上限，稍後會自動再試"
            "resolve host" in m || "timeout" in m.lowercase() || "failed to connect" in m.lowercase() -> "無法連線，請確認網路後再試"
            else -> "暫時無法檢查更新，稍後會自動再試"
        }
    }
}
