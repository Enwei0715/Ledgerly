package com.enwei.ledgerly.net

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.notify.AppNotices
import com.enwei.ledgerly.notify.NoticeKind
import com.enwei.ledgerly.ui.tr
import io.github.muntashirakon.adb.AbsAdbConnectionManager
import io.github.muntashirakon.adb.android.AdbMdns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.Certificate
import java.util.Date

/**
 * 解除通知隱藏（Android 15 起）：用手機自己的「無線偵錯」配對，執行一次 appops 指令，
 * 讓帳理讀得到被系統隱藏內容的付款通知。不需要電腦或其他 App；授權在關閉無線偵錯、重新開機後仍有效。
 */
object AdbUnlock {
    enum class UnlockState { DEV_OFF, WIFI_OFF, ADB_WIFI_OFF, READY_TO_PAIR, PAIRED, DONE }

    private const val OP = "android:receive_sensitive_notifications"
    private const val OP_NAME = "RECEIVE_SENSITIVE_NOTIFICATIONS"

    /** 套件與 UID 兩層都設為允許（部分廠商的 UID 層預設會蓋過套件層），最後讀回結果供除錯 */
    internal fun command(pkg: String) =
        "appops set $pkg $OP_NAME allow; appops set --uid $pkg $OP_NAME allow; appops get $pkg $OP_NAME"
    private const val ACTION_CODE = "com.enwei.ledgerly.ADB_PAIR_CODE"
    private const val KEY_CODE = "code"
    private const val NOTIF_ID = 9_440
    private const val KEY_FILE = "adb.p12"

    /** 帳理已能讀取被隱藏的通知（Android 14 以下沒有隱藏，一律視為已完成） */
    fun granted(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 35) return true
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        return runCatching { ops.unsafeCheckOpNoThrow(OP, Process.myUid(), ctx.packageName) == AppOpsManager.MODE_ALLOWED }
            .getOrDefault(false)
    }

    fun state(ctx: Context): UnlockState {
        val cr = ctx.contentResolver
        return when {
            granted(ctx) -> UnlockState.DONE
            Settings.Global.getInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 0 -> UnlockState.DEV_OFF
            !onWifi(ctx) -> UnlockState.WIFI_OFF
            Settings.Global.getInt(cr, "adb_wifi_enabled", 0) == 0 -> UnlockState.ADB_WIFI_OFF
            File(ctx.noBackupFilesDir, KEY_FILE).exists() && paired -> UnlockState.PAIRED
            else -> UnlockState.READY_TO_PAIR
        }
    }

    /** 這次執行中已配對成功（配對紀錄在系統端；App 重開後重新配對也沒關係） */
    @Volatile private var paired = false

    private fun onWifi(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        return cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    private fun adbKeyPassword(ctx: Context): CharArray {
        val prefs = ctx.getSharedPreferences("adb_key_meta", Context.MODE_PRIVATE)
        val existingEnc = prefs.getString("p12_pw", null).orEmpty()
        if (existingEnc.isNotBlank()) {
            val dec = com.enwei.ledgerly.security.VaultCrypto.decrypt(existingEnc)
            if (dec.isNotBlank()) return dec.toCharArray()
        }
        val rnd = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
        val fresh = android.util.Base64.encodeToString(rnd, android.util.Base64.NO_WRAP)
        val enc = com.enwei.ledgerly.security.VaultCrypto.encrypt(fresh)
        if (enc.isNotBlank()) {
            prefs.edit().putString("p12_pw", enc).apply()
            return fresh.toCharArray()
        }
        return ctx.packageName.toCharArray()
    }

    private class Manager(ctx: Context) : AbsAdbConnectionManager() {
        private val key: PrivateKey
        private val cert: Certificate

        init {
            api = Build.VERSION.SDK_INT
            // 配對金鑰放在 noBackupFilesDir：不會被系統備份或雲端備份帶走
            val file = File(ctx.noBackupFilesDir, KEY_FILE)
            val pw = adbKeyPassword(ctx)
            val ks = KeyStore.getInstance("PKCS12")
            // 讀不出來的金鑰檔（損毀或格式不符）：刪掉重新產生，之後重新配對即可
            val loaded = file.exists() && runCatching {
                file.inputStream().use { ks.load(it, pw) }
                ks.getKey("adb", pw) is PrivateKey && ks.getCertificate("adb") != null
            }.getOrDefault(false)
            if (loaded) {
                key = ks.getKey("adb", pw) as PrivateKey
                cert = ks.getCertificate("adb")
            } else {
                file.delete()
                val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
                val name = X500Name("CN=Ledgerly")
                val now = System.currentTimeMillis()
                val holder = JcaX509v3CertificateBuilder(name, BigInteger.valueOf(now), Date(now - 86_400_000L),
                    Date(now + 3650L * 86_400_000L), name, kp.public)
                    .build(JcaContentSignerBuilder("SHA256withRSA").build(kp.private))
                key = kp.private
                cert = JcaX509CertificateConverter().getCertificate(holder)
                ks.load(null, pw)
                ks.setKeyEntry("adb", key, pw, arrayOf(cert))
                file.outputStream().use { ks.store(it, pw) }
            }
        }

        override fun getPrivateKey() = key
        override fun getCertificate() = cert
        override fun getDeviceName() = "Ledgerly"
    }

    /** 找出「使用配對碼配對裝置」視窗開著時系統公告的配對連接埠 */
    private suspend fun pairingPort(ctx: Context): Int? = withTimeoutOrNull(8_000) {
        suspendCancellableCoroutine { c ->
            var mdns: AdbMdns? = null
            mdns = AdbMdns(ctx, AdbMdns.SERVICE_TYPE_TLS_PAIRING) { _, port ->
                if (port > 0 && c.isActive) { mdns?.stop(); c.resumeWith(Result.success(port)) }
            }
            mdns.start()
            c.invokeOnCancellation { mdns.stop() }
        }
    }

    /** 用配對碼配對；成功回傳 null，失敗回傳原因 */
    suspend fun pair(ctx: Context, code: String): String? = withContext(Dispatchers.IO) {
        val digits = code.filter { it.isDigit() }
        if (digits.length != 6) return@withContext "配對碼是 6 位數字"
        val port = pairingPort(ctx) ?: return@withContext "找不到配對視窗：請在無線偵錯點「使用配對碼配對裝置」，視窗開著時輸入"
        runCatching { Manager(ctx).use { it.pair("127.0.0.1", port, digits) } }.fold(
            { ok -> if (ok) { paired = true; null } else "配對失敗：請確認配對碼" },
            { "配對失敗：" + (it.message ?: it.javaClass.simpleName) },
        )
    }

    /** 連上無線偵錯、執行授權指令並確認結果；成功回傳 null，失敗回傳原因 */
    suspend fun grant(ctx: Context): String? = withContext(Dispatchers.IO) {
        var output = ""
        runCatching {
            Manager(ctx).use { m ->
                if (!m.connectTls(ctx, 10_000)) return@withContext "無法連上無線偵錯：請確認無線偵錯仍開著"
                m.openStream("shell:" + command(ctx.packageName)).use { s ->
                    // 指令執行完連線就會關閉，讀到結尾或連線關閉都算結束
                    val buf = java.io.ByteArrayOutputStream()
                    runCatching { s.openInputStream().copyTo(buf) }
                    output = buf.toString(Charsets.UTF_8.name())
                }
            }
        }.exceptionOrNull()?.let { return@withContext "授權失敗：" + (it.message ?: it.javaClass.simpleName) }
        // 系統更新權限狀態可能稍有延遲：最多等 3 秒
        repeat(6) { if (granted(ctx)) return@withContext null; kotlinx.coroutines.delay(500) }
        android.util.Log.w("AdbUnlock", "grant not effective: $output")
        // 部分手機（如 Xiaomi、OPPO、realme、OnePlus）預設不允許無線偵錯變更權限（SecurityException: uid 2000）
        if (output.contains("SecurityException") || output.contains("uid 2000") || output.contains("MANAGE_APP_OPS_MODES"))
            return@withContext tr("手機拒絕授權：請到「開發人員選項」開啟「停用權限監控」（小米為「USB 偵錯（安全性設定）」），重新開機後再試一次")
        tr("授權沒有生效：") + output.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("／").take(80).ifEmpty { "系統沒有回應" }
    }

    /** 發出可直接輸入配對碼的通知（使用者不必離開系統設定的配對視窗） */
    fun askCode(ctx: Context, message: String? = null) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val pi = PendingIntent.getBroadcast(ctx, NOTIF_ID, Intent(ctx, CodeReceiver::class.java).setAction(ACTION_CODE),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val b = AppNotices.builder(ctx, NoticeKind.SETUP, NOTIF_ID, tr("解除通知隱藏"),
            message ?: tr("輸入 6 位數配對碼"), "unhide")
            .setOnlyAlertOnce(message != null)
            .addAction(NotificationCompat.Action.Builder(0, tr("輸入配對碼"), pi)
                .addRemoteInput(RemoteInput.Builder(KEY_CODE).setLabel(tr("輸入 6 位數配對碼")).build()).build())
        nm.notify(NOTIF_ID, b.build())
    }

    private fun done(ctx: Context, message: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, AppNotices.builder(ctx, NoticeKind.SETUP, NOTIF_ID, tr("解除通知隱藏"), message, "unhide").build())
    }

    class CodeReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_CODE)?.toString().orEmpty()
            val app = context.applicationContext
            val pending = goAsync()
            LedgerlyApp.instance.appScope.launch {
                try {
                    askCode(app, tr("配對中…"))
                    val err = pair(app, code) ?: grant(app)
                    if (err != null) askCode(app, tr(err)) else done(app, tr("已完成，可關閉無線偵錯與開發人員選項"))
                } finally { pending.finish() }
            }
        }
    }
}
