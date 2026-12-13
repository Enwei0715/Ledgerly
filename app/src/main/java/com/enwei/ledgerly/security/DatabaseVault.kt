package com.enwei.ledgerly.security

import android.content.Context
import android.util.Log
import androidx.sqlite.db.SupportSQLiteOpenHelper
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.security.SecureRandom

/**
 * Hardware-Keystore-backed SQLCipher key management and transparent in-place migration
 * from legacy unencrypted Room SQLite (`money.db`) to AES-256 SQLCipher storage.
 */
object DatabaseVault {
    private const val TAG = "DatabaseVault"
    private const val PREF_NAME = "db_vault"
    private const val KEY_DB_SECRET = "db_key"
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    @Volatile
    private var sqlcipherLoaded = false

    private fun ensureNativeLoaded(): Boolean {
        if (sqlcipherLoaded) return true
        return runCatching {
            System.loadLibrary("sqlcipher")
            sqlcipherLoaded = true
            true
        }.getOrElse { e ->
            Log.w(TAG, "SQLCipher native load skipped: ${e.message}")
            false
        }
    }

    internal fun hasPlaintextSqliteHeader(prefix: ByteArray): Boolean =
        prefix.size >= SQLITE_MAGIC.size && SQLITE_MAGIC.indices.all { prefix[it] == SQLITE_MAGIC[it] }

    private fun isPlaintextSqliteFile(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_MAGIC.size) return false
        return runCatching {
            val head = ByteArray(SQLITE_MAGIC.size)
            val n = file.inputStream().use { it.read(head) }
            n == SQLITE_MAGIC.size && hasPlaintextSqliteHeader(head)
        }.getOrDefault(false)
    }

    private fun getOrCreatePassphraseHex(context: Context): String? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_DB_SECRET, null).orEmpty()
        if (stored.isNotBlank()) {
            val dec = VaultCrypto.decrypt(stored)
            if (dec.length >= 32) return dec
        }
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val hex = bytes.joinToString("") { "%02x".format(it) }
        val enc = VaultCrypto.encrypt(hex)
        if (enc.isBlank() || !VaultCrypto.isEncrypted(enc)) {
            Log.w(TAG, "Hardware Keystore encryption unavailable; skipping DB encryption")
            return null
        }
        prefs.edit().putString(KEY_DB_SECRET, enc).apply()
        return hex
    }

    private fun migratePlaintextIfNeeded(context: Context, dbName: String, passphraseHex: String): Boolean {
        val dbFile = context.getDatabasePath(dbName)
        if (!isPlaintextSqliteFile(dbFile)) return true

        val backupFile = File(dbFile.parentFile, "$dbName.plain.bak")
        val tmpEncrypted = File(dbFile.parentFile, "$dbName.sqlcipher.tmp")
        return runCatching {
            dbFile.copyTo(backupFile, overwrite = true)
            tmpEncrypted.delete()

            val plainDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                ByteArray(0),
                null,
                SQLiteDatabase.OPEN_READWRITE,
                null,
                null,
            )
            val version = plainDb.use { db ->
                val v = db.rawQuery("PRAGMA user_version", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
                db.execSQL("ATTACH DATABASE '${tmpEncrypted.absolutePath}' AS encrypted KEY '$passphraseHex'")
                db.rawQuery("SELECT sqlcipher_export('encrypted')", null).use { it.moveToFirst() }
                db.execSQL("DETACH DATABASE encrypted")
                v
            }

            if (version > 0) {
                SQLiteDatabase.openDatabase(
                    tmpEncrypted.absolutePath,
                    passphraseHex.toByteArray(Charsets.UTF_8),
                    null,
                    SQLiteDatabase.OPEN_READWRITE,
                    null,
                    null,
                ).use { encDb ->
                    encDb.execSQL("PRAGMA user_version = $version")
                }
            }

            File(dbFile.parentFile, "$dbName-wal").delete()
            File(dbFile.parentFile, "$dbName-shm").delete()
            dbFile.delete()
            check(tmpEncrypted.renameTo(dbFile)) { "Failed to replace plaintext database" }
            backupFile.delete()
            true
        }.getOrElse { e ->
            Log.e(TAG, "SQLCipher migration failed, restoring backup", e)
            tmpEncrypted.delete()
            if (!dbFile.exists() && backupFile.exists()) {
                backupFile.copyTo(dbFile, overwrite = true)
            }
            false
        }
    }

    fun openHelperFactoryOrNull(context: Context, dbName: String = "money.db"): SupportSQLiteOpenHelper.Factory? {
        if (!ensureNativeLoaded()) return null
        val pass = getOrCreatePassphraseHex(context) ?: return null
        if (!migratePlaintextIfNeeded(context, dbName, pass)) return null
        return SupportOpenHelperFactory(pass.toByteArray(Charsets.UTF_8))
    }
}
