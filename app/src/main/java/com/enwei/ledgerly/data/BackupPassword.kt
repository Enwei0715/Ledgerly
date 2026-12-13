package com.enwei.ledgerly.data

import android.content.Context
import com.enwei.ledgerly.security.VaultCrypto

/**
 * 備份密碼：設定後匯出與自動備份的 .lgbak 都會加密。
 * 使用硬體 Keystore AES-256-GCM 加密儲存（不進 App 備份與系統雲端備份），換手機還原時要自己輸入。
 */
object BackupPassword {
    private fun prefs() = com.enwei.ledgerly.LedgerlyApp.instance.getSharedPreferences("backup_key", Context.MODE_PRIVATE)

    fun get(): CharArray? {
        val raw = prefs().getString("pw", null)?.takeIf { it.isNotEmpty() } ?: return null
        return VaultCrypto.decrypt(raw).takeIf { it.isNotEmpty() }?.toCharArray()
    }

    fun isSet(): Boolean = get() != null

    fun set(pw: String?) {
        prefs().edit().apply {
            if (pw.isNullOrEmpty()) remove("pw")
            else putString("pw", VaultCrypto.encrypt(pw))
        }.apply()
    }
}
