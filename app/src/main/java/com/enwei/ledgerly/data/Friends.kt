package com.enwei.ledgerly.data

import android.content.Context
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.net.Cloud
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * 好友與共用帳。
 *
 * 雲端（Firestore）只有三種資料：
 * - users/{uid}、codes/{好友碼}：名稱與好友碼（加好友用）
 * - friendships/{a_b}：兩人的好友關係（pending → accepted）
 * - shares/{id}：一筆共用帳（分帳 SPLIT 或還款 SETTLE）：誰付、總額、每人的部分、版本；每人確認到哪一版（ack）
 *
 * 原則：記帳的人建立共用帳，其他人「確認」後在自己的帳裡產生對應的一筆（同一份共用帳只對應一筆，不會重複）。
 * 本機只記「往來對象 ↔ 好友」與「共用帳 ↔ 本機交易」的對應（不進備份，換手機重新綁定即可）。
 */
object Friends {
    data class Friend(val docId: String, val uid: String, val name: String, val accepted: Boolean, val incoming: Boolean)

    data class Share(
        val id: String, val kind: String, val createdBy: String, val members: List<String>, val names: Map<String, String>,
        val payer: String, val from: String, val to: String, val total: Long, val currency: String, val date: Long,
        val title: String, val category: String, val parts: Map<String, Long>, val version: Long, val deleted: Boolean,
        val ack: Map<String, Long>,
        val note: String = "",
    ) {
        fun nameOf(uid: String) = names[uid].orEmpty().ifBlank { "好友" }
    }

    private val _friends = MutableStateFlow<List<Friend>>(emptyList())
    val friends: StateFlow<List<Friend>> = _friends
    private val _inbox = MutableStateFlow<List<Share>>(emptyList())
    /** 別人建立、我還沒確認（或有新版本）的共用帳 */
    val inbox: StateFlow<List<Share>> = _inbox
    private val _code = MutableStateFlow<String?>(null)
    val code: StateFlow<String?> = _code

    private fun prefs() = LedgerlyApp.instance.getSharedPreferences("friends", Context.MODE_PRIVATE)
    private val repo get() = LedgerlyApp.repo
    private fun me() = Cloud.user.value

    // ---- 本機對應 ----

    /** 往來對象（借貸帳戶）綁定的好友 uid */
    fun uidOf(personId: Long?): String? = personId?.let { prefs().getString("person:$it", null) }
    fun personOf(uid: String): Long? = prefs().all.entries.firstOrNull { it.key.startsWith("person:") && it.value == uid }?.key?.removePrefix("person:")?.toLongOrNull()
    fun link(personId: Long, uid: String) {
        val e = prefs().edit()
        prefs().all.filter { it.key.startsWith("person:") && it.value == uid }.keys.forEach { e.remove(it) }
        e.putString("person:$personId", uid).apply()
        saveStateLater()
    }
    fun unlink(personId: Long) { prefs().edit().remove("person:$personId").apply(); saveStateLater() }

    /** 好友對應的往來對象：已綁定就用它，沒有就用同名的（沒有則新建）並綁定 */
    suspend fun personFor(uid: String, name: String): Long {
        personOf(uid)?.let { id -> if (repo.db.accounts().all().any { it.id == id && !it.archived }) return id }
        val id = repo.debtPerson(name.ifBlank { "好友" })
        link(id, uid)
        return id
    }

    private fun localOf(shareId: String) = prefs().getLong("share:$shareId", 0L).takeIf { it > 0 }
    private fun shareOf(txnId: Long) = prefs().getString("txn:$txnId", null)
    private fun isMine(shareId: String) = prefs().getBoolean("mine:$shareId", false)
    private fun bind(shareId: String, txnId: Long, mine: Boolean, version: Long) {
        prefs().edit().putLong("share:$shareId", txnId).putString("txn:$txnId", shareId)
            .putBoolean("mine:$shareId", mine).putLong("ver:$shareId", version).apply()
        saveStateLater()
    }
    private fun unbind(shareId: String) {
        val t = localOf(shareId)
        prefs().edit().remove("share:$shareId").remove("mine:$shareId").remove("ver:$shareId").apply { t?.let { remove("txn:$it") } }.apply()
        saveStateLater()
    }

    // ---- 對應存到雲端（只有自己讀得到）：換手機、還原備份後登入，自動綁回好友與共用帳 ----

    private var saveJob: kotlinx.coroutines.Job? = null
    private fun saveStateLater() {
        if (me() == null) return
        saveJob?.cancel()
        saveJob = LedgerlyApp.instance.appScope.launch {
            kotlinx.coroutines.delay(3000)
            runCatching { saveState() }
        }
    }

    private suspend fun saveState() {
        val u = me() ?: return
        val all = prefs().all
        val names = repo.db.accounts().all().associate { it.id to it.name }
        val people = all.filter { it.key.startsWith("person:") }.mapNotNull { (k, v) ->
            names[k.removePrefix("person:").toLongOrNull()]?.let { n -> v.toString() to n }
        }.toMap()
        val shares = all.filter { it.key.startsWith("share:") }.map { (k, v) ->
            val id = k.removePrefix("share:")
            id to "$v,${if (isMine(id)) 1 else 0},${prefs().getLong("ver:$id", 1L)}"
        }.toMap()
        Cloud.patch("users/${u.uid}/private/state", mapOf("people" to people, "shares" to shares, "updatedAt" to System.currentTimeMillis()),
            mask = listOf("people", "shares", "updatedAt"))
    }

    /** 本機還沒有的對應才補上（往來對象依名稱找回，交易依 id；找不到的略過） */
    private suspend fun restoreState() {
        val u = me() ?: return
        if (prefs().getBoolean("restored:${u.uid}", false)) return
        val d = Cloud.get("users/${u.uid}/private/state")
        if (d != null) {
            val accounts = repo.db.accounts().all().filter { it.type == AccountType.LOAN && !it.archived }
            @Suppress("UNCHECKED_CAST")
            (d.f["people"] as? Map<String, Any?>).orEmpty().forEach { (fuid, name) ->
                if (personOf(fuid) == null) accounts.firstOrNull { it.name == name?.toString() }?.let { prefs().edit().putString("person:${it.id}", fuid).apply() }
            }
            @Suppress("UNCHECKED_CAST")
            (d.f["shares"] as? Map<String, Any?>).orEmpty().forEach { (sid, v) ->
                if (localOf(sid) != null) return@forEach
                val p = v.toString().split(",")
                val txn = p.getOrNull(0)?.toLongOrNull() ?: return@forEach
                if (repo.getTxn(txn) == null) return@forEach
                prefs().edit().putLong("share:$sid", txn).putString("txn:$txn", sid)
                    .putBoolean("mine:$sid", p.getOrNull(1) == "1").putLong("ver:$sid", p.getOrNull(2)?.toLongOrNull() ?: 1L).apply()
            }
        }
        prefs().edit().putBoolean("restored:${u.uid}", true).apply()
    }

    // ---- 好友 ----

    /** 確保有個人資料與好友碼（第一次登入時建立） */
    suspend fun ensureProfile(): String {
        val u = me() ?: error("尚未登入")
        prefs().getString("code:${u.uid}", null)?.let { _code.value = it; return it }
        Cloud.get("users/${u.uid}")?.f?.get("code")?.toString()?.takeIf { it.isNotBlank() }?.let {
            prefs().edit().putString("code:${u.uid}", it).apply(); _code.value = it; return it
        }
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(8) {
            val c = (1..6).map { chars.random() }.joinToString("")
            try {
                Cloud.create("codes", c, mapOf("uid" to u.uid, "name" to u.name))
                Cloud.patch("users/${u.uid}", mapOf("name" to u.name, "code" to c))
                prefs().edit().putString("code:${u.uid}", c).apply(); _code.value = c
                return c
            } catch (_: Cloud.Conflict) { }
        }
        error("無法產生好友碼，請稍後再試")
    }

    /** 更改顯示名稱（好友看到的名字） */
    suspend fun rename(name: String) {
        val u = me() ?: return
        val n = name.trim().take(20).ifBlank { return }
        Cloud.rename(n)
        Cloud.patch("users/${u.uid}", mapOf("name" to n))
        _code.value?.let { Cloud.patch("codes/$it", mapOf("name" to n)) }
        _friends.value.forEach { f -> runCatching { Cloud.patch("friendships/${f.docId}", mapOf("names.${Cloud.key(u.uid)}" to n)) } }
    }

    /** 用好友碼送出邀請；對方已經邀請你時直接成為好友。回傳要顯示的訊息 */
    suspend fun addByCode(code0: String): String {
        val u = me() ?: return "尚未登入"
        val code = code0.trim().uppercase()
        val c = Cloud.get("codes/$code") ?: return "找不到這個好友碼"
        val other = c.f["uid"]?.toString() ?: return "找不到這個好友碼"
        if (other == u.uid) return "這是你自己的好友碼"
        val id = listOf(u.uid, other).sorted().joinToString("_")
        // 先直接建立邀請；已存在（409）才讀回狀態。不存在的文件，部分規則版本不允許讀取，會誤報沒有權限
        val created = try {
            Cloud.create("friendships", id, mapOf(
                "members" to listOf(u.uid, other), "requester" to u.uid, "status" to "pending",
                "names" to mapOf(u.uid to u.name, other to c.f["name"]?.toString().orEmpty()),
            )); true
        } catch (e: Cloud.Conflict) { false }
        if (created) { runCatching { refresh() }; return "已送出邀請，等待對方接受" }
        val old = Cloud.get("friendships/$id")
        if (old != null) {
            val accepted = old.f["status"] == "accepted"
            if (!accepted && old.f["requester"] != u.uid) {
                Cloud.patch("friendships/$id", mapOf("status" to "accepted", "names.${Cloud.key(u.uid)}" to u.name))
                refresh(); return "已成為好友"
            }
            return if (accepted) "已經是好友" else "已送出邀請，等待對方接受"
        }
        return "已送出邀請，等待對方接受"
    }

    suspend fun accept(f: Friend) {
        val u = me() ?: return
        Cloud.patch("friendships/${f.docId}", mapOf("status" to "accepted", "names.${Cloud.key(u.uid)}" to u.name))
        refresh()
    }

    suspend fun remove(f: Friend) {
        Cloud.delete("friendships/${f.docId}")
        personOf(f.uid)?.let { unlink(it) }
        refresh()
    }

    // ---- 同步 ----

    /** 重新讀好友與待確認的共用帳 */
    suspend fun refresh() {
        val u = me() ?: run { _friends.value = emptyList(); _inbox.value = emptyList(); return }
        val fs = Cloud.arrayContains("friendships", "members", u.uid).map { d ->
            @Suppress("UNCHECKED_CAST")
            val members = (d.f["members"] as? List<Any?>).orEmpty().map { it.toString() }
            val other = members.firstOrNull { it != u.uid }.orEmpty()
            @Suppress("UNCHECKED_CAST")
            val names = (d.f["names"] as? Map<String, Any?>).orEmpty()
            Friend(d.id, other, names[other]?.toString().orEmpty().ifBlank { "好友" }, d.f["status"] == "accepted", d.f["requester"] != u.uid)
        }
        // 成為好友就自動對應一位往來對象（沒有就用同名的或新建），分帳與收付款才會同步，不必另外綁定
        fs.filter { it.accepted && personOf(it.uid) == null }.forEach { f -> runCatching { personFor(f.uid, f.name) } }
        _friends.value = fs
        // 好友改了名字：已綁定的往來對象名稱不動（使用者可能自己取了暱稱）
        val shares = Cloud.arrayContains("shares", "members", u.uid).map { parse(it) }
        _inbox.value = shares.filter { s -> s.createdBy != u.uid && (s.ack[u.uid] ?: 0L) < s.version && !(s.deleted && localOf(s.id) == null) }
            .sortedByDescending { it.date }
        // 已刪除、而我本來就沒加入的：直接標成已讀
        shares.filter { s -> s.createdBy != u.uid && s.deleted && localOf(s.id) == null && (s.ack[u.uid] ?: 0L) < s.version }
            .forEach { s -> runCatching { ack(s) } }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parse(d: Cloud.Doc): Share {
        fun s(k: String) = d.f[k]?.toString().orEmpty()
        fun l(k: String) = (d.f[k] as? Number)?.toLong() ?: 0L
        return Share(
            id = d.id, kind = s("kind"), createdBy = s("createdBy"),
            members = (d.f["members"] as? List<Any?>).orEmpty().map { it.toString() },
            names = (d.f["names"] as? Map<String, Any?>).orEmpty().mapValues { it.value?.toString().orEmpty() },
            payer = s("payer"), from = s("from"), to = s("to"), total = l("total"), currency = s("currency").ifBlank { "TWD" },
            date = l("date"), title = s("title"), category = s("category"),
            parts = (d.f["parts"] as? Map<String, Any?>).orEmpty().mapValues { (it.value as? Number)?.toLong() ?: 0L },
            version = l("version"), deleted = d.f["deleted"] == true,
            ack = (d.f["ack"] as? Map<String, Any?>).orEmpty().mapValues { (it.value as? Number)?.toLong() ?: 0L },
            note = s("note"),
        )
    }

    private suspend fun ack(s: Share) {
        val u = me() ?: return
        Cloud.patch("shares/${s.id}", mapOf("ack.${Cloud.key(u.uid)}" to s.version))
        _inbox.value = _inbox.value.filter { it.id != s.id }
    }

    // ---- 建立、更新共用帳（我記的帳有綁定好友時自動上傳） ----

    /** 記帳頁存檔後呼叫：[total] 是整筆總額（別人付時本機只存你的部分，要另外給） */
    fun afterSave(txnId: Long, total: Long? = null, shares: List<Pair<Long, Long>>? = null) {
        if (me() == null || !Cloud.configured) return
        LedgerlyApp.instance.appScope.launch { runCatching { publish(txnId, total, shares) } }
    }

    /** 本機刪掉我建立的共用帳：通知對方 */
    fun afterDelete(txnId: Long) {
        val sid = shareOf(txnId) ?: return
        if (me() == null) return
        LedgerlyApp.instance.appScope.launch {
            runCatching {
                if (isMine(sid)) {
                    val v = prefs().getLong("ver:$sid", 1L) + 1
                    Cloud.patch("shares/$sid", mapOf("deleted" to true, "version" to v, "updatedAt" to System.currentTimeMillis()))
                }
                unbind(sid)
            }
        }
    }

    private suspend fun publish(txnId: Long, total0: Long?, shares0: List<Pair<Long, Long>>? = null) {
        val u = me() ?: return
        val t = repo.getTxn(txnId) ?: return
        val existing = shareOf(txnId)
        if (existing != null && !isMine(existing)) return   // 別人建立、我確認過的：由對方修改
        val accounts = repo.db.accounts().all().associateBy { it.id }
        fun loanUid(id: Long?) = id?.takeIf { accounts[it]?.type == AccountType.LOAN }?.let { uidOf(it) }
        val names = HashMap<String, String>().apply { put(u.uid, u.name) }
        fun friendName(uid: String, personId: Long?) = _friends.value.firstOrNull { it.uid == uid }?.name ?: accounts[personId]?.name.orEmpty()
        val cat = t.categoryId?.let { id -> repo.db.categories().all().firstOrNull { it.id == id }?.name }.orEmpty()
        val fields: Map<String, Any?> = when {
            // 記帳頁的分帳（我付款）：直接用每個人的部分（全額幫多人代付時本機拆成多筆轉帳，也能一次同步每一位）
            shares0 != null && total0 != null -> {
                val linked = shares0.mapNotNull { (pid, v) -> loanUid(pid)?.let { f -> names[f] = friendName(f, pid); f to v } }
                if (linked.isEmpty()) return
                mapOf("kind" to "SPLIT", "payer" to u.uid, "total" to total0,
                    "parts" to (mapOf(u.uid to (total0 - shares0.sumOf { it.second }).coerceAtLeast(0)) + linked.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }))
            }
            t.type == TxnType.EXPENSE && loanUid(t.accountId) != null -> {
                val f = loanUid(t.accountId)!!
                names[f] = friendName(f, t.accountId)
                val total = maxOf(total0 ?: t.amount, t.amount)
                mapOf("kind" to "SPLIT", "payer" to f, "total" to total, "parts" to mapOf(u.uid to t.amount, f to total - t.amount))
            }
            t.type == TxnType.EXPENSE -> {
                val splits = repo.splitsOf(t)
                val linked = splits.mapNotNull { s -> loanUid(s.toAccountId)?.let { f -> names[f] = friendName(f, s.toAccountId); f to s.amount } }
                if (linked.isEmpty()) return
                mapOf("kind" to "SPLIT", "payer" to u.uid, "total" to t.amount + splits.sumOf { it.amount },
                    "parts" to (mapOf(u.uid to t.amount) + linked.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }))
            }
            t.type == TxnType.TRANSFER && loanUid(t.toAccountId) != null && loanUid(t.accountId) == null -> {
                val f = loanUid(t.toAccountId)!!
                names[f] = friendName(f, t.toAccountId)
                // 整筆幫他付（代墊）：是分帳；其他是我給他錢（借他、還他）
                if (t.externalKey?.startsWith("ADV:") == true || t.merchant?.startsWith("代墊") == true)
                    mapOf("kind" to "SPLIT", "payer" to u.uid, "total" to t.amount, "parts" to mapOf(u.uid to 0L, f to t.amount))
                else mapOf("kind" to "SETTLE", "from" to u.uid, "to" to f, "total" to t.amount, "parts" to mapOf(u.uid to t.amount, f to t.amount))
            }
            t.type == TxnType.TRANSFER && loanUid(t.accountId) != null && loanUid(t.toAccountId) == null -> {
                val f = loanUid(t.accountId)!!
                names[f] = friendName(f, t.accountId)
                mapOf("kind" to "SETTLE", "from" to f, "to" to u.uid, "total" to (t.toAmount ?: t.amount), "parts" to mapOf(u.uid to t.amount, f to t.amount))
            }
            else -> return
        }
        val members = names.keys.toList()
        val version = if (existing != null) prefs().getLong("ver:$existing", 1L) + 1 else 1L
        val cleanNote = stripSplitNote(t.note).orEmpty().trim()
        val doc = fields + mapOf(
            "createdBy" to u.uid, "members" to members, "names" to names, "currency" to t.currency, "date" to t.date,
            "title" to (t.merchant ?: stripSplitNote(t.note)).orEmpty().removePrefix("代墊：").ifBlank { "共用帳" },
            "note" to cleanNote,
            "category" to cat, "version" to version, "deleted" to false, "updatedAt" to System.currentTimeMillis(),
            "ack" to mapOf(u.uid to version),
            "payer" to (fields["payer"] ?: ""), "from" to (fields["from"] ?: ""), "to" to (fields["to"] ?: ""),
        )
        val id = existing ?: UUID.randomUUID().toString().replace("-", "")
        if (existing == null) Cloud.create("shares", id, doc)
        else Cloud.patch("shares/$id", doc, mask = doc.keys.filter { it != "ack" } + "ack.${Cloud.key(u.uid)}")
        bind(id, txnId, mine = true, version = version)
    }

    // ---- 確認別人傳來的共用帳 ----

    /** 對方記的帳在我這邊會是什麼（顯示用） */
    fun describe(s: Share): String {
        val u = me()?.uid.orEmpty()
        val m = { x: Long -> com.enwei.ledgerly.core.Money.withSymbol(x, s.currency) }
        return when {
            s.deleted -> "${s.nameOf(s.createdBy)}刪除了這筆"
            s.kind == "SETTLE" && s.to == u -> "收到 ${s.nameOf(s.from)} 款項 ${m(s.total)}"
            s.kind == "SETTLE" -> "支付 ${s.nameOf(s.to)} 款項 ${m(s.total)}"
            s.payer == u -> "你付款 ${m(s.total)}・" + s.parts.filter { it.key != u && it.value > 0 }.entries.joinToString("・") { "應收 ${s.nameOf(it.key)} ${m(it.value)}" }
            else -> "${s.nameOf(s.payer)} 付款 ${m(s.total)}・你的部分 ${m(s.parts[u] ?: 0L)}"
        }
    }

    /** 已加入過（有新版本或對方刪除）：本機對應的那一筆 */
    fun linkedTxn(s: Share) = localOf(s.id)

    /** 加入時要不要選自己的帳戶（我是付款人、或還款） */
    fun needsAccount(s: Share): Boolean {
        val u = me()?.uid ?: return false
        return localOf(s.id) == null && !s.deleted && (s.kind == "SETTLE" || s.payer == u)
    }

    /** 可能已經自己記過的同一筆（日期前後 2 天、金額相同），可以合併而不是新增 */
    suspend fun candidates(s: Share): List<TxnEntity> {
        val u = me()?.uid ?: return emptyList()
        if (localOf(s.id) != null || s.deleted || s.kind != "SPLIT") return emptyList()
        val linkedIds = prefs().all.keys.filter { it.startsWith("txn:") }.mapNotNull { it.removePrefix("txn:").toLongOrNull() }.toSet()
        val amounts = if (s.payer == u) setOf(s.total) else setOf(s.total, s.parts[u] ?: -1L)
        val day = 86_400_000L * 2
        return repo.allTxns().filter { t ->
            t.type == TxnType.EXPENSE && t.id !in linkedIds && t.amount in amounts && kotlin.math.abs(t.date - s.date) <= day && t.currency == s.currency
        }.sortedBy { kotlin.math.abs(it.date - s.date) }.take(3)
    }

    /**
     * 加入／更新／合併：在本機產生（或改成）對應的一筆。[accountId] 是我自己的帳戶（我付款、還款時要選），
     * [mergeInto] 是我自己已經記過的那筆。回傳本機交易 id。
     */
    suspend fun apply(s: Share, accountId: Long? = null, mergeInto: Long? = null): Long? {
        val u = me()?.uid ?: return null
        val linked = localOf(s.id)
        if (s.deleted) {
            linked?.let { repo.deleteTxn(it) }
            unbind(s.id); ack(s); return null
        }
        val target = (linked ?: mergeInto)?.let { repo.getTxn(it) }
        val cat = s.category.takeIf { it.isNotBlank() }?.let { n ->
            repo.db.categories().all().firstOrNull { it.name.equals(n, ignoreCase = true) && it.kind == TxnType.EXPENSE && !it.archived }?.id
                ?: repo.db.categories().all().firstOrNull { it.name.equals(n, ignoreCase = true) && !it.archived }?.id
        }
        val id = when {
            s.kind == "SETTLE" -> {
                val other = if (s.to == u) s.from else s.to
                val person = personFor(other, s.nameOf(other))
                val own = accountId ?: (if (s.to == u) target?.toAccountId else target?.accountId) ?: return null
                val t = TxnEntity(
                    id = target?.id ?: 0, type = TxnType.TRANSFER, amount = s.total, currency = s.currency,
                    accountId = if (s.to == u) person else own, toAccountId = if (s.to == u) own else person,
                    merchant = if (s.to == u) "收回 ${s.nameOf(other)} 欠款" else "償還 ${s.nameOf(other)} 欠款", date = s.date,
                    note = s.note.takeIf { it.isNotBlank() },
                )
                repo.saveTxn(t)
            }
            s.payer == u -> {
                val shares = s.parts.filter { it.key != u && it.value > 0 }.map { (k, v) -> personFor(k, s.nameOf(k)) to v }
                val syncedNote = s.note.takeIf { it.isNotBlank() } ?: target?.note
                val base = target?.copy(type = TxnType.EXPENSE, amount = s.total, date = s.date, currency = s.currency, note = syncedNote)
                    ?: TxnEntity(type = TxnType.EXPENSE, amount = s.total, currency = s.currency, accountId = accountId ?: return null,
                        categoryId = cat, merchant = s.title, note = syncedNote, date = s.date)
                repo.saveWithSplits(base, shares)
            }
            else -> {
                val person = personFor(s.payer, s.nameOf(s.payer))
                val mine = s.parts[u] ?: 0L
                if (mine <= 0) { target?.let { repo.deleteTxn(it.id) }; unbind(s.id); ack(s); return null }
                // 合併到自己記過的那筆：改成「由對方付、只記我的部分」（原本從自己帳戶扣的錢不再算）
                val syncedNote = s.note.takeIf { it.isNotBlank() } ?: target?.note
                val t = target?.copy(type = TxnType.EXPENSE, amount = mine, accountId = person, toAccountId = null, currency = s.currency,
                    merchant = target.merchant ?: s.title, categoryId = target.categoryId ?: cat, note = syncedNote)
                    ?: TxnEntity(type = TxnType.EXPENSE, amount = mine, currency = s.currency, accountId = person, categoryId = cat,
                        merchant = s.title, note = syncedNote, date = s.date)
                if (target != null) repo.deleteSplitRows(repo.splitsOf(target))
                repo.saveTxn(t)
            }
        }
        bind(s.id, id, mine = false, version = s.version)
        ack(s)
        return id
    }

    /** 略過：不加入（之後對方修改會再出現） */
    suspend fun skip(s: Share) = ack(s)

    /** 登入後、開 App、背景定時：檢查一次，有新的共用帳或好友邀請就發系統通知 */
    suspend fun sync(): Boolean = runCatching {
        if (me() == null || !Cloud.configured) return false
        ensureProfile(); runCatching { restoreState() }; refresh()
        runCatching { notifyUnseen(LedgerlyApp.instance) }
        true
    }.getOrDefault(false)

    /** 若有還沒通知過的新共用帳或好友邀請，發送系統通知並標記已通知。 */
    fun notifyUnseen(context: Context) {
        val fresh = unseen()
        if (fresh.isEmpty()) return
        val shares = _inbox.value
        val reqs = _friends.value.filter { !it.accepted && it.incoming }
        val lines = shares.take(5).map { "${it.title}：${describe(it)}" } +
            reqs.map { "${it.name} 想加你為好友" }
        val (title, body, route) = when {
            shares.size == 1 && reqs.isEmpty() -> {
                val s = shares.first()
                Triple("${s.nameOf(s.createdBy)} 新增分帳", "${s.title} · ${describe(s)}", "review")
            }
            shares.isNotEmpty() -> Triple("${shares.size} 筆共用帳待確認", lines.firstOrNull().orEmpty(), "review")
            reqs.size == 1 -> Triple("新的好友邀請", "${reqs.first().name} 想加你為好友", "friends")
            else -> Triple("${reqs.size} 個好友邀請", lines.firstOrNull().orEmpty(), "friends")
        }
        com.enwei.ledgerly.notify.AppNotices.post(
            context,
            com.enwei.ledgerly.notify.NoticeKind.SHARED,
            7301,
            title,
            body,
            route,
            lines,
        )
        markSeen()
    }

    /** 背景通知用：還沒通知過的（共用帳 id＋版本、好友邀請） */
    fun unseen(): List<String> {
        val seen = prefs().getStringSet("seen", emptySet()).orEmpty()
        val now = _inbox.value.map { "${it.id}:${it.version}" } + _friends.value.filter { !it.accepted && it.incoming }.map { "f:${it.docId}" }
        return now.filter { it !in seen }
    }
    fun markSeen() {
        val now = _inbox.value.map { "${it.id}:${it.version}" } + _friends.value.filter { !it.accepted && it.incoming }.map { "f:${it.docId}" }
        prefs().edit().putStringSet("seen", now.toSet()).apply()
    }
}
