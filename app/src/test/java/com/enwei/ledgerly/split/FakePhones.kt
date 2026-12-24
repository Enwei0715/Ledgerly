package com.enwei.ledgerly.split

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.AppDatabase
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.data.NewsDataset
import com.enwei.ledgerly.data.Repository
import com.enwei.ledgerly.data.SettingsStore
import com.enwei.ledgerly.data.TxnEntity
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.ui.LedgerlyViewModel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException

/** 記憶體裡的 Firestore：只實作 App 用到的 REST（建立、部分更新、讀取、陣列查詢），並檢查共用帳的寫入權限 */
class FakeFirestore : Interceptor {
    val docs = LinkedHashMap<String, JsonObject>()
    @Volatile var offline = false
    @Volatile var writes = 0

    private val f = "fields"
    private fun reply(c: Interceptor.Chain, code: Int, body: String) = Response.Builder().request(c.request()).protocol(Protocol.HTTP_1_1)
        .code(code).message("x").body(body.toResponseBody("application/json".toMediaType())).build()
    private fun doc(path: String) = JsonObject(mapOf("name" to JsonPrimitive("projects/p/databases/(default)/documents/$path"), f to docs.getValue(path)))
    private fun str(o: JsonObject?, k: String) = o?.get(k)?.jsonObject?.get("stringValue")?.jsonPrimitive?.content
    private fun has(o: JsonObject, field: String, v: String) =
        o[field]?.jsonObject?.get("arrayValue")?.jsonObject?.get("values")?.jsonArray.orEmpty().any { it.jsonObject["stringValue"]?.jsonPrimitive?.content == v }

    private fun split(k: String): List<String> = Regex("`[^`]+`|[^.]+").findAll(k).map { it.value.trim('`') }.toList()
    private fun sub(o: JsonElement?): JsonObject = o?.jsonObject?.get("mapValue")?.jsonObject?.get(f)?.jsonObject ?: JsonObject(emptyMap())
    private fun merge(old: JsonObject, new: JsonObject, path: List<String>): JsonObject {
        val k = path.first()
        return if (path.size == 1) JsonObject(new[k]?.let { old + (k to it) } ?: (old - k))
        else JsonObject(old + (k to JsonObject(mapOf("mapValue" to JsonObject(mapOf(f to merge(sub(old[k]), sub(new[k]), path.drop(1))))))))
    }

    @Synchronized override fun intercept(chain: Interceptor.Chain): Response {
        if (offline) throw IOException("offline")
        val r = chain.request()
        val me = r.header("Authorization").orEmpty().removePrefix("Bearer ")
        val path = r.url.encodedPath.substringAfter("/documents", "").trimStart('/')
        val body = r.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }.orEmpty()
        val json = body.takeIf { it.isNotBlank() }?.let { Json.parseToJsonElement(it).jsonObject }
        if (r.url.encodedPath.endsWith(":runQuery")) {
            val q = json!!["structuredQuery"]!!.jsonObject
            val col = q["from"]!!.jsonArray[0].jsonObject["collectionId"]!!.jsonPrimitive.content
            val v = q["where"]!!.jsonObject["fieldFilter"]!!.jsonObject["value"]!!.jsonObject["stringValue"]!!.jsonPrimitive.content
            return reply(chain, 200, JsonArray(docs.keys.filter { it.startsWith("$col/") && has(docs.getValue(it), "members", v) }
                .map { JsonObject(mapOf("document" to doc(it))) }).toString())
        }
        val fields = json?.get(f)?.jsonObject ?: JsonObject(emptyMap())
        return when (r.method) {
            "GET" -> if (path in docs) reply(chain, 200, doc(path).toString()) else reply(chain, 404, "{}")
            "POST" -> {
                val p = path + "/" + r.url.queryParameter("documentId")
                if (p in docs) return reply(chain, 409, "{}")
                writes++; docs[p] = fields; reply(chain, 200, doc(p).toString())
            }
            "PATCH" -> {
                val mask = r.url.queryParameterValues("updateMask.fieldPaths").filterNotNull()
                val old = docs[path]
                // 規則：不是建立者只能改自己的 ack
                if (path.startsWith("shares/") && old != null && str(old, "createdBy") != me && mask.any { !it.startsWith("ack.") }) return reply(chain, 403, "{}")
                writes++
                docs[path] = mask.fold(old ?: JsonObject(emptyMap())) { acc, m -> merge(acc, fields, split(m)) }
                reply(chain, 200, doc(path).toString())
            }
            "DELETE" -> { docs.remove(path); reply(chain, 200, "{}") }
            else -> reply(chain, 400, "{}")
        }
    }
}

private fun set(target: Any, name: String, v: Any?) {
    target.javaClass.getDeclaredField(name).apply { isAccessible = true }.set(target, v)
}

/** 一支手機：自己的資料庫、偏好設定、登入身分；[use] 切換成「現在操作的是這支」 */
class Phone(base: Application, val uid: String, val name: String) {
    private val ctx = object : ContextWrapper(base) {
        override fun getSharedPreferences(n: String, mode: Int) = super.getSharedPreferences("$uid-$n", mode)
        override fun getApplicationContext(): Context = this
    }
    val app = LedgerlyApp()
    val db: AppDatabase
    val repo: Repository
    val cash: Long
    val card: Long
    private var vm0: LedgerlyViewModel? = null
    val vm get() = vm0!!

    init {
        ContextWrapper::class.java.getDeclaredMethod("attachBaseContext", Context::class.java).apply { isAccessible = true }.invoke(app, ctx)
        db = Room.inMemoryDatabaseBuilder(base, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = Repository(db, SettingsStore(ctx))
        set(app, "repo", repo)
        set(app, "news", NewsDataset(ctx))
        use()
        runBlocking { repo.ensureSeedData() }
        cash = runBlocking { repo.saveAccount(AccountEntity(name = "測試現金", type = AccountType.CASH, currency = "TWD")) }
        card = runBlocking { repo.saveAccount(AccountEntity(name = "測試銀行", type = AccountType.BANK, currency = "TWD")) }
        // 先登出再建立：ViewModel 一開始的背景同步會跨到另一支手機的身分
        user.value = null
        vm0 = LedgerlyViewModel(app)
        use()
    }

    @Suppress("UNCHECKED_CAST")
    private val user get() = Cloud.javaClass.getDeclaredField("_user").apply { isAccessible = true }.get(Cloud) as MutableStateFlow<Cloud.User?>

    fun use() {
        LedgerlyApp.Companion.let { set(app, "instance", app) }
        user.value = Cloud.User(uid, name, "")
        set(Cloud, "idToken", uid); set(Cloud, "expiresAt", Long.MAX_VALUE)
    }

    /** 執行一個畫面操作並等它做完 */
    fun act(block: LedgerlyViewModel.() -> Unit) = runBlocking {
        val scope = vm.viewModelScope.coroutineContext.job
        val before = scope.children.toSet()
        vm.block()
        var left = scope.children.filter { it !in before }.toList()
        while (left.isNotEmpty()) { left.joinAll(); left = scope.children.filter { it !in before }.toList() }
    }

    /** 等背景傳送結束並同步一次 */
    fun sync() = runBlocking { Friends.sync(); app.appScope.coroutineContext.job.cancelChildren() }

    fun status() = LedgerlyViewModel::class.java.getDeclaredField("statusMsg").apply { isAccessible = true }.get(vm).let { (it as MutableStateFlow<*>).value }
    fun txns(): List<TxnEntity> = runBlocking { repo.allTxns() }
    fun person(n: String): Long = runBlocking { db.accounts().all().first { it.name == n && it.type == AccountType.LOAN }.id }
    fun balance(id: Long): Long = runBlocking {
        // 不用共用的 balances flow：它會先給一次舊值
        repo.computeBalances(db.accounts().all(), repo.allTxns(), emptyList(), com.enwei.ledgerly.core.FxConverter("TWD", emptyMap())).first { it.account.id == id }.balance
    }
    fun owes(n: String) = balance(person(n)) / 100
}
