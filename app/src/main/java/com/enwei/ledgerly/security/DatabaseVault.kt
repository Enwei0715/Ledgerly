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
        fastKeyOrNull(context, dbName)?.let { return SupportOpenHelperFactory(it.toByteArray(Charsets.US_ASCII)) }
        val pass = getOrCreatePassphraseHex(context) ?: return null
        if (!migratePlaintextIfNeeded(context, dbName, pass)) return null
        return SupportOpenHelperFactory(pass.toByteArray(Charsets.UTF_8))
    }

    // ── 啟動加速 ──────────────────────────────────────────────
    // SQLCipher 每開一條連線都要用密碼重算一次金鑰（25.6 萬次雜湊），Room 會開好幾條，開 App 就要多等。
    // 算好的結果和這個資料庫檔的 salt 綁在一起，用 Keystore 加密後存起來，下次直接使用。
    // 不改動資料庫檔案；檔案換過（salt 不同）或還沒準備好時，照原本的方式用密碼開啟。

    private const val KEY_FAST = "db_fast_key"
    private const val KEY_FAST_SALT = "db_fast_salt"
    private const val KDF_ITERATIONS = 256_000

    private fun saltHexOf(file: File): String? {
        if (!file.exists() || file.length() < 4096) return null
        return runCatching {
            val head = ByteArray(16)
            val n = file.inputStream().use { it.read(head) }
            if (n != 16 || hasPlaintextSqliteHeader(head)) null else hex(head)
        }.getOrNull()
    }

    private fun hex(b: ByteArray): String = b.joinToString("") { "%02x".format(it) }

    /** SQLCipher 4 的預設：PBKDF2-HMAC-SHA512、25.6 萬次、32 位元組；回傳 SQLCipher 認得的原始金鑰寫法 */
    internal fun rawKeyLiteral(passphrase: String, saltHex: String, iterations: Int = KDF_ITERATIONS): String {
        val salt = ByteArray(16) { saltHex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        val spec = javax.crypto.spec.PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        val key = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512").generateSecret(spec).encoded
        return "x'${hex(key)}$saltHex'"
    }

    private fun fastKeyOrNull(context: Context, dbName: String): String? {
        val salt = saltHexOf(context.getDatabasePath(dbName)) ?: return null
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_FAST_SALT, null) != salt) return null
        val key = runCatching { VaultCrypto.decrypt(prefs.getString(KEY_FAST, null).orEmpty()) }.getOrNull() ?: return null
        return key.takeIf { it.length == 99 && it.startsWith("x'") && it.endsWith("$salt'") }
    }

    /** 在背景執行：替下一次開啟準備好金鑰。先拿一份複本實際試開，確認正確才存。 */
    fun prepareFastKey(context: Context, dbName: String = "money.db") {
        if (!sqlcipherLoaded || fastKeyOrNull(context, dbName) != null) return
        val dbFile = context.getDatabasePath(dbName)
        val salt = saltHexOf(dbFile) ?: return
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val pass = VaultCrypto.decrypt(prefs.getString(KEY_DB_SECRET, null).orEmpty())
        if (pass.length < 32) return
        val probe = File(context.cacheDir, "vault_probe.db")
        runCatching {
            val literal = rawKeyLiteral(pass, salt)
            dbFile.copyTo(probe, overwrite = true)
            val ok = SQLiteDatabase.openDatabase(
                probe.absolutePath, literal.toByteArray(Charsets.US_ASCII), null, SQLiteDatabase.OPEN_READWRITE, { _, _ -> }, null,
            ).use { db -> db.rawQuery("SELECT count(*) FROM sqlite_master", null).use { it.moveToFirst() && it.getInt(0) > 0 } }
            val enc = VaultCrypto.encrypt(literal)
            if (ok && VaultCrypto.isEncrypted(enc)) prefs.edit().putString(KEY_FAST, enc).putString(KEY_FAST_SALT, salt).apply()
        }.onFailure { Log.w(TAG, "fast key not prepared: ${it.javaClass.simpleName}") }
        listOf("", "-wal", "-shm", "-journal").forEach { File(context.cacheDir, "vault_probe.db$it").delete() }
    }
}
