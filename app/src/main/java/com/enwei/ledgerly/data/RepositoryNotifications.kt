package com.enwei.ledgerly.data

import com.enwei.ledgerly.core.BankDirectory
import com.enwei.ledgerly.core.CategoryGuesser
import com.enwei.ledgerly.core.DupRule
import com.enwei.ledgerly.core.Market
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.NotificationParser
import com.enwei.ledgerly.core.ParsedKind
import com.enwei.ledgerly.core.ParsedTransaction
import com.enwei.ledgerly.core.ParsedType
import com.enwei.ledgerly.core.ScreenRecord
import com.enwei.ledgerly.core.StockCalc
import com.enwei.ledgerly.core.StockSide
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

/**
 * 通知與錢包畫面自動記帳（從 Repository 拆出的領域擴充檔）。
 */

suspend fun Repository.previewNotification(
    pkg: String, title: String?, text: String?, postedAt: Long? = null,
    aiOverride: ParsedTransaction? = null,
    aiHandled: Boolean = false,
): Pair<Boolean, String> {
    val s = settings.value
    if (pkg == LINE_PACKAGE && !isLineWallet(title, text)) return false to "LINE 聊天訊息，不處理"
    val fillMail = pkg == GMAIL_PACKAGE && isBrokerFillMail(title, text)
    if (pkg == GMAIL_PACKAGE && !fillMail) return false to previewEmail(title, text)
    if (isRedacted(text)) return false to "內容被 Android 隱藏：Android 15 起，系統判斷含驗證碼（OTP）的通知會對第三方 App 隱藏內容，" +
        "App 收不到金額。一般的消費通知不含驗證碼，通常不會被隱藏。若一定要讀取，可在電腦用 adb 執行下方指令開放。"
    val learned = s.learnedFor(pkg, title, text)
    val bankSrc = sourceBank(pkg, title)
    val enabled = fillMail || pkg == LINE_PACKAGE || learned != null || pkg in s.notifPackages ||
        (bankSrc != null && db.accounts().all().any { !it.archived && BankDirectory.matches(bankSrc, it.name) })
    NotificationParser.parseStockFill(title, text)?.let { f ->
        val broker = fillBroker(pkg, title, text, bankSrc)
        val lines = listOfNotNull(
            "股票成交：${if (f.side == StockSide.SELL) "賣出" else "買進"} ${f.symbol} ${f.name.orEmpty()} ${f.shares.toLong()} 股 @ ${f.price}",
            f.at?.let { "成交時間：${it.toLocalDate()} ${"%02d:%02d".format(it.hour, it.minute)}" },
            "會新增到「${broker?.name ?: "（沒有證券帳戶，請先新增）"}」的持股" + (broker?.let { b -> lookupName(b.linkedAccountId).takeIf { it != "?" }?.let { "，交割帳戶：$it" } } ?: ""),
            if (enabled) null else "這個 App 尚未勾選監聽，勾選後才會自動建立",
        )
        return (enabled && broker != null) to lines.joinToString("\n")
    }
    var aiParsed = aiOverride != null
    var edgeNote: String? = null
    var p = aiOverride ?: parseNotice(learned, pkg, title, text)
    if (p == null && !aiHandled && !isRedacted(text)) {
        when (val d = com.enwei.ledgerly.net.EdgeNotifClient.classify(pkg, title, text, s.baseCurrency)) {
            is com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision.Parsed -> {
                p = d.transaction
                aiParsed = true
                edgeNote = "（本地 Edge AI 判讀：${d.intent} · ${(d.confidence * 100).toInt()}%，先放入「待確認」）"
            }
            is com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision.Ignored -> {
                if (d.confidence >= 0.85f) {
                    return false to "本地 Edge AI 判讀為非交易通知（信心 ${(d.confidence * 100).toInt()}%）"
                }
            }
            else -> Unit
        }
    }
    if (p == null && !aiHandled && enabled && com.enwei.ledgerly.net.GroqAi.enabled) {
        p = com.enwei.ledgerly.net.GroqAi.parseNotification(title, text)?.also { aiParsed = true }
    }
    if (p == null) {
        return false to "看不出是交易（找不到金額，或沒有「消費／付款／入帳」等字樣）。若這是交易通知，按「設定辨識方式」。"
    }
    val accounts = db.accounts().all().filter { !it.archived }
    val raw0 = listOfNotNull(title, text).joinToString("\n")
    val account = resolveAccount(pkg, p, raw0, learned, bankSrc, accounts)
    val what = when (p.kind) {
        ParsedKind.WITHDRAWAL -> "提款 → 記成轉帳到現金"
        ParsedKind.TOPUP_OUT -> "電支扣款 → 寫明儲值的記成轉帳到錢包，只寫「電支交易」的當成消費"
        ParsedKind.TOPUP_IN -> "錢包儲值入帳"
        ParsedKind.TRANSFER_OUT -> "轉出（有對應轉入時合併為轉帳）"
        ParsedKind.TRANSFER_IN -> "轉入（有對應轉出時合併為轉帳）"
        ParsedKind.CARD_PAYMENT -> "信用卡款扣繳"
        else -> if (p.type == ParsedType.INCOME) "收入" else "支出"
    }
    val type = if (p.type == ParsedType.INCOME) TxnType.INCOME else TxnType.EXPENSE
    val at = p.occurredAt?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli() ?: postedAt ?: System.currentTimeMillis()
    val raw1 = listOfNotNull(title, text).joinToString("\n")
    val same = if (p.kind == ParsedKind.NORMAL) db.txns().all().filter { it.type == type && it.amount == p.amountMinor }.let { c ->
        c.firstOrNull { it.rawText?.contains(raw1) == true && abs(it.date - at) <= 24L * 3600 * 1000 }?.let { "這則通知已經記過（${it.date.toLocalDate()}），不會重複記帳" }
            ?: c.firstOrNull {
                (it.source == TxnSource.SCREEN || (it.source == TxnSource.MANUAL && (it.accountId == null || it.accountId == account?.id))) &&
                    (abs(it.date - at) <= 15L * 60 * 1000 || (it.source == TxnSource.SCREEN && it.date.toLocalDate() == at.toLocalDate() &&
                        Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault()).toLocalTime() == LocalTime.MIDNIGHT))
            }?.let { "和${if (it.source == TxnSource.SCREEN) "錢包畫面讀到" else "手動記"}的「${it.merchant ?: "未命名"}」是同一筆：會合併，帳戶改成這則通知的帳戶" }
            ?: c.firstOrNull { it.source == TxnSource.NOTIFICATION && abs(it.date - at) <= 3 * 60_000 }
                ?.let { "3 分鐘內另一個 App 已通知同一筆（${it.merchant ?: "未命名"}），不會重複記帳" }
    } else null
    var cat = if (p.kind == ParsedKind.NORMAL) suggestCategory(p.merchant, type, at, p.amountMinor, account?.id)
        ?.let { sg -> categoryPath(sg.categoryId)?.let { "$it（${sg.reason}）" } } else null
    var aiName: String? = null
    val pm = p.merchant
    if (p.kind == ParsedKind.NORMAL && pm != null && (cat == null || looksRaw(pm))) {
        aiNameAndCategory(pm, type, at)?.let { (name, c) ->
            if (looksRaw(pm)) aiName = name
            if (cat == null && c != null) cat = categoryPath(c)?.let { "$it（AI 推測）" }
        }
    }
    val lines = listOfNotNull(
        "$what ${Money.format(p.amountMinor, p.currency)} ${p.currency}",
        "帳戶：${account?.name ?: "（未指定，請設定預設帳戶）"}" + (p.cardLast4?.let { "（卡號末四碼 $it）" } ?: ""),
        p.merchant?.let { "商家：$it" + (aiName?.let { n -> " → AI 命名「$n」" } ?: "") },
        edgeNote ?: if (aiParsed) "（規則看不懂，由 AI 判讀；記帳時放到「待確認」，確認後會自動學會這種格式）" else null,
        "分類：" + (cat ?: "無法判斷（沒有商家名稱或沒有相似紀錄），記帳後可在通知上一鍵選分類"),
        p.occurredAt?.let { "交易時間：${it.toLocalDate()} ${"%02d:%02d".format(it.hour, it.minute)}" },
        learned?.let { l -> "（依你教過的格式辨識：${l.label}" + (l.toAccountId?.let { id -> accounts.firstOrNull { it.id == id }?.let { a -> if (l.parsedKind == ParsedKind.TRANSFER_IN) "，從「${a.name}」" else "，到「${a.name}」" } } ?: "") + "）" },
        same?.let { "重複檢查：$it" },
        if (!enabled) "這個 App 尚未勾選監聽，勾選後才會自動記帳" else null,
    )
    return (enabled && account != null) to lines.joinToString("\n")
}

private fun Repository.resolveAccount(
    pkg: String, p: ParsedTransaction, raw: String, learned: LearnedSource?,
    bankSrc: BankDirectory.Bank?, accounts: List<AccountEntity>, fallback: Boolean = true,
): AccountEntity? {
    val s = settings.value
    return learned?.accountId?.let { id -> accounts.firstOrNull { it.id == id } }
        ?: p.cardLast4?.let { l4 -> accounts.firstOrNull { it.cardLast4 == l4 } }
        ?: s.notifAccountMap[pkg]?.let { id -> accounts.firstOrNull { it.id == id } }
        ?: (if (pkg == LINE_PACKAGE) accounts.firstOrNull { it.type != AccountType.CREDIT_CARD && it.name.contains("line", ignoreCase = true) } else null)
        ?: bankSrc?.let { bankAccount(it, wantsCard(p, raw), accounts, debit = raw.contains("金融卡")) }
        ?: (if (fallback) accounts.firstOrNull { it.id == s.defaultAccountId } else null)
}

suspend fun Repository.previewBatch(list: List<Repository.NotePreview>): List<Pair<Boolean, String>> {
    val ai = classifyNotificationBatch(list.map { Repository.NotificationInput(it.pkg, it.title, it.text, it.postedAt) })
    val base = list.mapIndexed { index, note ->
        previewNotification(note.pkg, note.title, note.text, note.postedAt, ai.parsed[index], index in ai.handled)
    }.toMutableList()
    val s = settings.value
    val accounts = db.accounts().all().filter { !it.archived }
    data class Side(val i: Int, val out: Boolean, val amount: Long, val at: Long, val account: AccountEntity?, val bank: BankDirectory.Bank?)
    val sides = list.mapIndexedNotNull { i, n ->
        if (n.pkg == GMAIL_PACKAGE || isRedacted(n.text)) return@mapIndexedNotNull null
        val learned = s.learnedFor(n.pkg, n.title, n.text)
        val p = parseNotice(learned, n.pkg, n.title, n.text) ?: return@mapIndexedNotNull null
        if (p.kind != ParsedKind.TRANSFER_OUT && p.kind != ParsedKind.TRANSFER_IN) return@mapIndexedNotNull null
        val bank = sourceBank(n.pkg, n.title)
        val at = p.occurredAt?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli() ?: n.postedAt
        Side(i, p.kind == ParsedKind.TRANSFER_OUT, p.amountMinor, at, resolveAccount(n.pkg, p, listOfNotNull(n.title, n.text).joinToString("\n"), learned, bank, accounts), bank)
    }
    val paired = HashSet<Int>()
    sides.filter { it.out }.forEach { o ->
        val inn = sides.firstOrNull {
            it.i !in paired && !it.out && it.amount == o.amount && abs(it.at - o.at) <= 10 * 60_000 &&
                it.account != null && o.account != null && it.account.id != o.account.id
        } ?: return@forEach
        paired += o.i; paired += inn.i
        val msg = "→ 會和另一則通知合併成轉帳：${o.account!!.name} → ${inn.account!!.name} ${Money.format(o.amount, "TWD")}"
        base[o.i] = true to base[o.i].second + "\n" + msg
        base[inn.i] = true to base[inn.i].second + "\n" + msg
    }
    list.forEachIndexed { i, n ->
        if (n.pkg != GMAIL_PACKAGE) return@forEachIndexed
        val src = BankDirectory.of(n.title) ?: return@forEachIndexed
        val dest = BankDirectory.transferDestination(n.text) ?: return@forEachIndexed
        val to = bankAccount(dest, false, accounts)
        val amount = NotificationParser.findAmount(listOfNotNull(n.title, n.text).joinToString("\n"))?.first
        val o = sides.filter {
            it.out && it.i !in paired && it.bank?.key == src.key && abs(it.at - n.postedAt) <= 20 * 60_000 &&
                (amount == null || it.amount == amount)
        }.minByOrNull { abs(it.at - n.postedAt) } ?: return@forEachIndexed
        if (to == null || o.account == null || to.id == o.account.id) {
            base[i] = false to base[i].second + "\n（你沒有「${dest.key}」的帳戶，無法記成轉帳）"
            return@forEachIndexed
        }
        paired += o.i
        val msg = "→ 依 Email 的轉入銀行記成轉帳：${o.account.name} → ${to.name} ${Money.format(o.amount, "TWD")}"
        base[o.i] = true to base[o.i].second + "\n" + msg
        base[i] = true to base[i].second + "\n" + msg
    }
    return base
}

internal fun sourceBank(pkg: String, title: String?): BankDirectory.Bank? {
    if (pkg == GMAIL_PACKAGE) return BankDirectory.of(title)
    return BankDirectory.of(listOfNotNull(appLabelOrNull(pkg), pkg).joinToString(" "))
}

private fun appLabelOrNull(pkg: String): String? = runCatching {
    val pm = com.enwei.ledgerly.LedgerlyApp.instance.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
}.getOrNull()

private fun wantsCard(p: ParsedTransaction, raw: String): Boolean =
    p.kind == ParsedKind.NORMAL && (p.cardLast4 != null || listOf("刷卡", "信用卡", "簽帳金融卡消費").any { raw.contains(it) } && !raw.contains("轉出"))

private fun bankAccount(bank: BankDirectory.Bank, card: Boolean, accounts: List<AccountEntity>, debit: Boolean = false): AccountEntity? {
    val list = accounts.filter { BankDirectory.matches(bank, it.name) }
    val deposit = list.filter { it.type != AccountType.CREDIT_CARD }.let { l -> l.firstOrNull { it.type == AccountType.BANK } ?: l.firstOrNull() }
    return if (card) list.firstOrNull { it.type == AccountType.CREDIT_CARD } ?: (if (debit) deposit else null) else deposit
}

private suspend fun Repository.enrichFromEmail(title: String?, text: String?, postedAt: Long): IngestResult? {
    val src = BankDirectory.of(title) ?: return null
    val dest = BankDirectory.transferDestination(text) ?: return null
    val accounts = db.accounts().all().filter { !it.archived }
    val from = bankAccount(src, false, accounts) ?: return null
    val to = bankAccount(dest, false, accounts)?.takeIf { it.id != from.id } ?: return null
    val raw = listOfNotNull(title, text).joinToString("\n")
    val amount = NotificationParser.findAmount(raw)?.first
    val window = 20 * 60_000L
    val candidates = db.txns().all().filter {
        it.source == TxnSource.NOTIFICATION && it.accountId == from.id && abs(it.date - postedAt) <= window &&
            it.type == TxnType.EXPENSE && it.rawText?.startsWith(TRANSFER_TAG) == true && (amount == null || it.amount == amount)
    }
    val t = (if (amount == null) candidates.singleOrNull() else candidates.minByOrNull { abs(it.date - postedAt) }) ?: return null
    db.txns().upsert(t.copy(type = TxnType.TRANSFER, toAccountId = to.id, categoryId = null, merchant = "轉帳", rawText = listOfNotNull(t.rawText, raw).joinToString("\n—\n")))
    db.notificationLog().insert(NotificationLogEntity(packageName = GMAIL_PACKAGE, title = title, text = text, postedAt = postedAt, result = "MERGED", txnId = t.id))
    return IngestResult("RECORDED", t.id, "轉帳 ${Money.format(t.amount, t.currency)}：${from.name} → ${to.name}（依 Email 的轉入銀行）")
}

private fun previewEmail(title: String?, text: String?): String {
    val src = BankDirectory.of(title) ?: return "Email：寄件者不是銀行，不處理"
    val dest = BankDirectory.transferDestination(text)
        ?: return "${src.key}的 Email：沒有「轉入銀行」資訊，不處理（Email 只用來補充轉帳對象，不另外記帳）"
    return "${src.key}的轉帳 Email：轉入${dest.key}。若剛剛有${src.key}的轉出紀錄，會改成轉帳到你的${dest.key}帳戶（不另外記帳）"
}

private suspend fun Repository.fillBroker(pkg: String, title: String?, text: String?, bankSrc: BankDirectory.Bank?): AccountEntity? {
    val brokers = db.accounts().all().filter { it.type == AccountType.BROKERAGE && !it.archived }
    val fillText = listOfNotNull(title, text).joinToString(" ")
    return brokers.firstOrNull { b -> b.description?.substringBefore('-')?.trim()?.takeIf { it.length >= 3 }?.let { fillText.contains(it) } == true }
        ?: settings.value.notifAccountMap[pkg]?.let { id -> brokers.firstOrNull { it.id == id } }
        ?: bankSrc?.let { b -> brokers.firstOrNull { BankDirectory.matches(b, it.name) } }
        ?: brokers.firstOrNull()
}

private fun settlementOf(title: String?, text: String?): Long? {
    val all = listOfNotNull(title, text).joinToString(" ")
    if (!Regex("交割(款|金額|扣款|淨額)|應[付收]交割|交割日").containsMatchIn(all)) return null
    if (listOf("股利", "股息", "配息", "薪資", "薪轉").any { all.contains(it) }) return null
    return Regex("([0-9][0-9,]{0,12})\\s*元").findAll(all).mapNotNull { it.groupValues[1].replace(",", "").toLongOrNull() }.firstOrNull { it > 0 }
        ?: Regex("(?:NT\\$|\\$)\\s*([0-9][0-9,]{0,12})").find(all)?.groupValues?.get(1)?.replace(",", "")?.toLongOrNull()
}

private suspend fun Repository.matchesStockSettlement(amount: Long, postedAt: Long): Boolean {
    val day = Instant.ofEpochMilli(postedAt).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    val trades = db.stocks().allTrades().filter { it.market == Market.TW && day - it.date in -1..7 }
    return trades.groupBy { it.date }.values.any { l ->
        val net = l.sumOf { t ->
            val gross = t.shares * t.price
            when (t.side) {
                StockSide.BUY -> gross + t.fee
                StockSide.SELL -> -(gross - t.fee - t.tax)
                else -> 0.0
            }
        }
        val v = abs(net)
        v > 0 && abs(v - amount) <= maxOf(5.0, amount * 0.003)
    }
}

private suspend fun Repository.isBrokerFillMail(title: String?, text: String?): Boolean {
    if (NotificationParser.parseStockFill(title, text) == null) return false
    val all = listOfNotNull(title, text).joinToString(" ")
    return db.accounts().all().any { b ->
        b.type == AccountType.BROKERAGE && !b.archived &&
            b.description?.substringBefore('-')?.trim()?.takeIf { it.length >= 3 }?.let { all.contains(it) } == true
    }
}

suspend fun Repository.retryOfflineNotifications() {
    if (!settings.value.featureNotif || !com.enwei.ledgerly.net.GroqAi.enabled) return
    if (com.enwei.ledgerly.work.AiHealth.networkProblem(background = false) != null) return
    val since = System.currentTimeMillis() - 48L * 3600 * 1000
    val queued = db.notificationLog().all().filter { it.result == "OFFLINE" && it.postedAt >= since }.sortedBy { it.postedAt }
    if (queued.isEmpty()) return
    ingestLock.withLockCompat {
        queued.forEach { e ->
            db.notificationLog().setResult(e.id, "RETRIED")
            val res = runCatching { ingestNotification(e.packageName, e.title, e.text, e.postedAt, force = true, offlineRetry = true) }
            if (res.isFailure) { db.notificationLog().setResult(e.id, "OFFLINE"); return@forEach }
            val r = res.getOrNull()
            if (r != null && r.kind == "RECORDED") {
                com.enwei.ledgerly.notify.QuickActions.notifyRecorded(com.enwei.ledgerly.LedgerlyApp.instance, r.txnId, r.message, true)
            }
        }
    }
}

private suspend inline fun <T> kotlinx.coroutines.sync.Mutex.withLockCompat(block: () -> T): T {
    lock(); try { return block() } finally { unlock() }
}

suspend fun Repository.ingestNotificationBatch(notices: List<Repository.NotificationInput>): List<IngestResult?> {
    if (notices.isEmpty()) return emptyList()
    return ingestLock.withLockCompat {
        val ai = try { classifyNotificationBatch(notices) } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { com.enwei.ledgerly.net.GroqAi.NotificationBatchResult(emptyMap(), emptySet()) }
        notices.mapIndexed { index, notice ->
            try {
                ingestNotification(notice.pkg, notice.title, notice.text, notice.postedAt, aiOverride = ai.parsed[index], aiHandled = index in ai.handled)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                android.util.Log.e("Repository", "ingest failed", e)
                runCatching {
                    db.notificationLog().insert(
                        NotificationLogEntity(packageName = notice.pkg, title = notice.title, text = notice.text, postedAt = notice.postedAt, result = "ERROR"),
                    )
                }
                null
            }
        }
    }
}

private suspend fun Repository.classifyNotificationBatch(notices: List<Repository.NotificationInput>): com.enwei.ledgerly.net.GroqAi.NotificationBatchResult {
    val s = settings.value
    val accounts = db.accounts().all().filter { !it.archived }
    val candidates = notices.mapIndexedNotNull { index, notice ->
        if (notice.pkg == GMAIL_PACKAGE || isRedacted(notice.text) || NotificationParser.parseStockFill(notice.title, notice.text) != null) {
            return@mapIndexedNotNull null
        }
        if (NotificationParser.shouldIgnore(NotificationParser.clean(listOfNotNull(notice.title, notice.text).joinToString(" ")))) return@mapIndexedNotNull null
        val learned = s.learnedFor(notice.pkg, notice.title, notice.text)
        if (s.promoSigs.any { it.matches(notice.pkg, listOfNotNull(notice.title, notice.text).joinToString("\n")) }) return@mapIndexedNotNull null
        if (parseNotice(learned, notice.pkg, notice.title, notice.text) != null) return@mapIndexedNotNull null
        val bank = sourceBank(notice.pkg, notice.title)
        val enabled = notice.pkg in s.notifPackages ||
            (notice.pkg == LINE_PACKAGE && isLineWallet(notice.title, notice.text)) ||
            (bank != null && accounts.any { BankDirectory.matches(bank, it.name) })
        if (!enabled) return@mapIndexedNotNull null
        Triple(index, notice.title, notice.text)
    }
    val edgeParsed = HashMap<Int, ParsedTransaction>()
    val edgeHandled = HashSet<Int>()
    val groqCandidates = ArrayList<Triple<Int, String?, String?>>()
    for (cand in candidates) {
        val (idx, title, text) = cand
        val pkg = notices[idx].pkg
        when (val d = com.enwei.ledgerly.net.EdgeNotifClient.classify(pkg, title, text, s.baseCurrency)) {
            is com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision.Parsed -> {
                edgeParsed[idx] = d.transaction
                edgeHandled += idx
            }
            is com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision.Ignored -> {
                if (d.confidence >= 0.85f) edgeHandled += idx else groqCandidates += cand
            }
            else -> groqCandidates += cand
        }
    }
    val groq = if (groqCandidates.isNotEmpty()) com.enwei.ledgerly.net.GroqAi.parseNotificationBatch(groqCandidates)
        else com.enwei.ledgerly.net.GroqAi.NotificationBatchResult(emptyMap(), emptySet())
    return com.enwei.ledgerly.net.GroqAi.NotificationBatchResult(
        parsed = edgeParsed + groq.parsed,
        handled = edgeHandled + groq.handled,
    )
}

private fun amountInText(text: String, minor: Long): Boolean =
    Regex("[0-9][0-9,]*(?:\\.[0-9]+)?").findAll(text.replace("，", ",")).any { m ->
        Money.parseMinor(m.value.trimEnd(','))?.let { it == minor } == true
    }

suspend fun Repository.ingestNotification(
    pkg: String, title: String?, text: String?, postedAt: Long, force: Boolean = false,
    aiOverride: ParsedTransaction? = null,
    aiHandled: Boolean = false,
    offlineRetry: Boolean = false,
    recordAnyway: Boolean = false,
): IngestResult? {
    val isLine = pkg == LINE_PACKAGE
    if (isLine && !isLineWallet(title, text)) return null
    val s = settings.value
    val log = db.notificationLog()
    if (!force && !recordAnyway && log.countSameAt(pkg, title, text, postedAt) > 0) return null
    if (System.currentTimeMillis() - lastLogPrune > 3600_000L) {
        lastLogPrune = System.currentTimeMillis()
        log.prune(System.currentTimeMillis() - 60L * 24 * 3600 * 1000)
        log.pruneUnused(System.currentTimeMillis() - 7L * 24 * 3600 * 1000)
    }
    val fillMail = pkg == GMAIL_PACKAGE && isBrokerFillMail(title, text)
    if (pkg == GMAIL_PACKAGE && !fillMail) return enrichFromEmail(title, text, postedAt)
    val learned = s.learnedFor(pkg, title, text)
    val bankSrc = sourceBank(pkg, title)
    val allAccounts = db.accounts().all().filter { !it.archived }
    val enabled = force || fillMail || isLine || learned != null || pkg in s.notifPackages ||
        (bankSrc != null && allAccounts.any { BankDirectory.matches(bankSrc, it.name) })
    fun logAs(result: String, txnId: Long? = null) =
        NotificationLogEntity(packageName = pkg, title = title, text = text, postedAt = postedAt, result = result, txnId = txnId)

    if (!force && learned == null && s.promoSigs.any { it.matches(pkg, listOfNotNull(title, text).joinToString("\n")) }) {
        if (enabled) log.insert(logAs("PROMO"))
        return null
    }
    if (!force && enabled && pkg != GMAIL_PACKAGE && isRedacted(text) && !com.enwei.ledgerly.core.HiddenNotice.worthRecording(title)) {
        // 內容被隱藏、標題也看不出是交易（多半是行銷推播）：不建立 0 元項目，只留紀錄供「解除通知隱藏」提示
        log.insert(logAs("HIDDEN_SKIP"))
        return null
    }
    if (!force && enabled && pkg != GMAIL_PACKAGE && isRedacted(text)) {
        val key = com.enwei.ledgerly.core.HiddenNotice.key(pkg, postedAt)
        if (db.txns().byExternalKey(key) != null) { log.insert(logAs("DUPLICATE")); return null }
        val label = appLabelOrNull(pkg) ?: pkg
        val acc = bankSrc?.let { b -> allAccounts.firstOrNull { BankDirectory.matches(b, it.name) } }
        val id = db.txns().insert(TxnEntity(
            type = TxnType.EXPENSE, amount = 0, accountId = acc?.id, merchant = label,
            note = com.enwei.ledgerly.core.HiddenNotice.NOTE, date = postedAt, source = TxnSource.NOTIFICATION,
            status = TxnStatus.PENDING, externalKey = key, rawText = listOfNotNull(title, text).joinToString("\n"),
        ))
        if (id <= 0) { log.insert(logAs("DUPLICATE")); return null }
        log.insert(logAs("HIDDEN", id))
        return IngestResult("RECORDED", id, "$label：通知內容被系統隱藏", pending = true)
    }
    if (!force && learned == null && aiOverride == null && NotificationParser.isStatement(NotificationParser.clean(listOfNotNull(title, text).joinToString(" ")))) {
        if (enabled) log.insert(logAs("STATEMENT"))
        return null
    }
    val stockSource = fillMail || pkg in s.stockPackages || (s.stockPackages.isEmpty() && bankSrc != null && enabled)
    val fill0 = if (s.featureStocks && (stockSource || enabled)) NotificationParser.parseStockFill(title, text) else null
    val fill = fill0?.takeIf { stockSource || s.stockPackages.isEmpty() }
    if (fill != null && !stockSource && pkg != GMAIL_PACKAGE) settings.update { it.copy(stockPackages = it.stockPackages + pkg) }
    if (fill == null && s.featureStocks && (enabled || stockSource)) settlementOf(title, text)?.let { amt ->
        val matched = matchesStockSettlement(amt, postedAt)
        log.insert(logAs(if (matched) "DUPLICATE" else "SETTLE"))
        return IngestResult(
            if (matched) "DUPLICATE" else "SETTLE", null,
            if (matched) "股票交割款 $amt 元：已由股票交易記錄，不重複記帳" else "股票交割款 $amt 元：找不到對應的股票交易，請到股票補記", pending = false,
        )
    }
    if (fill == null && s.featureStocks && stockSource) NotificationParser.parseStockFillPartial(title, text)?.let { pf ->
        val broker = fillBroker(pkg, title, text, bankSrc)
        val day = pf.at?.toLocalDate()?.takeIf { abs(it.toEpochDay() - postedAt.toLocalDate().toEpochDay()) <= 7 } ?: postedAt.toLocalDate()
        val stamp = pf.at?.toString() ?: "${postedAt / 60_000}"
        val pid = ("${pf.symbol}:${pf.side}:$stamp").hashCode().toLong() and 0x7fffffffL
        if (settings.value.pendingTrades.any { it.id == pid }) { log.insert(logAs("DUPLICATE")); return null }
        settings.update { st ->
            st.copy(pendingTrades = (st.pendingTrades + PendingTrade(
                pid, pf.symbol, pf.name, pf.side.name, pf.shares, pf.price, day.toEpochDay(),
                broker?.id, listOfNotNull(title, text).joinToString("\n").take(400),
            )).takeLast(50))
        }
        log.insert(logAs("STOCK_PENDING"))
        val missing = listOfNotNull("股數".takeIf { pf.shares == null }, "價格".takeIf { pf.price == null }, "證券帳戶".takeIf { broker == null })
        return IngestResult("PENDING", null, "${if (pf.side == StockSide.SELL) "賣出" else "買進"} ${pf.symbol} ${pf.name.orEmpty()}：缺${missing.joinToString("、")}，到待確認補上", pending = true)
    }
    var parsed = if (fill != null) null else aiOverride ?: parseNotice(learned, pkg, title, text)
    var aiParsed = aiOverride != null
    var edgeIgnored = false
    if (fill == null && parsed == null && !aiHandled && enabled && !isRedacted(text)) {
        when (val d = com.enwei.ledgerly.net.EdgeNotifClient.classify(pkg, title, text, s.baseCurrency)) {
            is com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision.Parsed -> {
                parsed = d.transaction
                aiParsed = true
            }
            is com.enwei.ledgerly.core.edge.EdgeNotifDecoder.EdgeDecision.Ignored -> {
                if (d.confidence >= 0.85f) edgeIgnored = true
            }
            else -> Unit
        }
    }
    if (fill == null && parsed == null && !edgeIgnored && !aiHandled && enabled && !isRedacted(text) && com.enwei.ledgerly.net.GroqAi.enabled) {
        parsed = com.enwei.ledgerly.net.GroqAi.parseNotification(title, text)
        aiParsed = parsed != null
    }
    val online = com.enwei.ledgerly.work.AiHealth.networkProblem(background = false) == null
    if (fill == null && parsed == null) {
        val promoLike = NotificationParser.isPromo(listOfNotNull(title, text).joinToString("\n"))
        if (enabled) {
            val result = when {
                edgeIgnored -> "EDGE_IGNORE"
                !online && com.enwei.ledgerly.net.GroqAi.enabled && !isRedacted(text) && !promoLike -> "OFFLINE"
                promoLike -> "PROMO"
                else -> "UNPARSED"
            }
            log.insert(logAs(result))
            if (result == "UNPARSED") AutoAccuracy.onUnrecognized(postedAt)
        }
        return null
    }
    if (!enabled) {
        log.insert(logAs("CANDIDATE"))
        return null
    }

    if (fill != null) {
        val market = Market.TW
        val (fee, tax) = StockCalc.estimate(market, fill.symbol, fill.side, fill.shares, fill.price, s.feeSettings)
        val broker = fillBroker(pkg, title, text, bankSrc)
        val (bFee, bTax) = if (broker?.feeDiscount != null)
            StockCalc.estimate(market, fill.symbol, fill.side, fill.shares, fill.price, s.feeSettings.copy(discount = broker.feeDiscount)) else fee to tax
        val stamp = fill.at?.let { "T$it" } ?: "${postedAt / 60_000}"
        val tradeDay = fill.at?.toLocalDate()?.takeIf { abs(it.toEpochDay() - postedAt.toLocalDate().toEpochDay()) <= 7 } ?: postedAt.toLocalDate()
        val id = db.stocks().insertTrade(
            StockTradeEntity(
                market = market, symbol = fill.symbol, name = fill.name, side = fill.side, shares = fill.shares,
                price = fill.price, fee = bFee, tax = bTax, date = tradeDay.toEpochDay(),
                cashAccountId = broker?.linkedAccountId ?: broker?.id, brokerAccountId = broker?.id,
                source = TxnSource.NOTIFICATION, note = "由成交通知自動建立",
                externalKey = "N:${fill.symbol}:${fill.side}:${fill.shares}:${fill.price}:$stamp",
            ),
        )
        if (id <= 0) { log.insert(logAs("DUPLICATE")); return null }
        log.insert(logAs("STOCK"))
        val sideLabel = if (fill.side == StockSide.SELL) "賣出" else "買進"
        return IngestResult("STOCK", id, "$sideLabel ${fill.symbol} ${fill.name.orEmpty()} ${fill.shares.toLong()} 股 @ ${fill.price} → ${broker?.name ?: "未指定證券帳戶"}")
    }

    var p = parsed!!
    val occurred = p.occurredAt?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli() ?: postedAt
    val sign = if (p.type == ParsedType.INCOME) "+" else "-"
    val baseKey = if (recordAnyway) null else p.occurredAt?.let { "N:$sign${p.amountMinor}:${it.withNano(0)}:${p.cardLast4 ?: pkg}" }
    val keyTaken = baseKey != null && db.txns().byExternalKey(baseKey) != null

    val raw0 = listOfNotNull(title, text).joinToString("\n")
    val dayMs = 24L * 3600 * 1000
    val rawWindow = if (p.occurredAt != null) dayMs else 30L * 60 * 1000
    val sameText = !recordAnyway && db.txns().between(occurred - rawWindow, occurred + rawWindow).any { it.rawText != null && it.rawText.contains(raw0) }
    val repeat = if (p.occurredAt == null) DupRule.Repeat.NONE else DupRule.repeatNotice(
        sameKey = keyTaken, identicalText = sameText,
        sinceIdenticalMs = log.lastSamePostedAt(pkg, title, text, postedAt)?.let { postedAt - it },
    )
    if (repeat == DupRule.Repeat.SKIP) { log.insert(logAs("DUPLICATE")); return null }
    val key = baseKey?.let { k ->
        if (!keyTaken) k else run {
            val taken = (listOf(k) + (2..50).map { "$k#$it" }).filter { db.txns().byExternalKey(it) != null }.toSet()
            DupRule.freeKey(k) { it in taken }
        }
    }
    val accounts = db.accounts().all().filter { !it.archived }
    val account = resolveAccount(pkg, p, raw0, learned, bankSrc, accounts)
    if (p.type == ParsedType.INCOME && account != null && listOf("股利", "股息", "配息").any { raw0.contains(it) }) {
        val day = Instant.ofEpochMilli(occurred).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        val autoDiv = db.stocks().allTrades().filter {
            it.side == StockSide.CASH_DIVIDEND && it.cashAccountId == account.id && it.externalKey?.startsWith("DIV") == true &&
                day - it.date in -15..75
        }.groupBy { it.date }.values.map { l -> Money.toMinor(l.sumOf { it.cashAmount }) }
        if (autoDiv.any { p.amountMinor in (it * 0.975).toLong() - 100..it + 100 }) { log.insert(logAs("DUPLICATE")); return null }
    }
    val accountByEvidence = resolveAccount(pkg, p, raw0, learned, bankSrc, accounts, fallback = false)
    val aiAmountOk = !aiParsed || amountInText(raw0, p.amountMinor)
    val aiCurrencyOk = !aiParsed || p.currency in knownCurrencies
    val status = when {
        !online || offlineRetry -> TxnStatus.PENDING
        account == null -> TxnStatus.PENDING
        accountByEvidence == null -> TxnStatus.PENDING
        aiParsed && (!p.confident || !aiAmountOk || !aiCurrencyOk) -> TxnStatus.PENDING
        else -> TxnStatus.CONFIRMED
    }
    val raw = listOfNotNull(title, text).joinToString("\n")
    val window = 10 * 60_000L
    val nearby = if (recordAnyway) emptyList() else db.txns().between(occurred - window, occurred + window).filter {
        it.source == TxnSource.NOTIFICATION && it.amount == p.amountMinor && abs(it.date - occurred) <= window
    }

    suspend fun insert(t: TxnEntity, result: String, message: String): IngestResult? {
        val id = db.txns().insert(t)
        if (id <= 0) { log.insert(logAs("DUPLICATE")); return null }
        if (t.type == TxnType.EXPENSE) db.txns().get(id)?.let { absorbIntoAutopay(it) }?.let { ap ->
            log.insert(logAs("MERGED", ap.id))
            return IngestResult("RECORDED", ap.id, "卡費扣繳 ${Money.format(ap.amount, ap.currency)}：${lookupName(ap.toAccountId)}（已有自動扣繳，改為實際扣款日）")
        }
        log.insert(logAs(result, id))
        if (t.type == TxnType.EXPENSE && t.status == TxnStatus.CONFIRMED) runCatching { checkBudgetAlert(t.copy(id = id)) }
        return IngestResult("RECORDED", id, message, pending = t.status == TxnStatus.PENDING)
    }
    suspend fun merged(existing: TxnEntity, updated: TxnEntity, message: String): IngestResult {
        db.txns().upsert(updated.copy(rawText = listOfNotNull(updated.rawText, raw).joinToString("\n—\n")))
        log.insert(logAs("MERGED", existing.id))
        return IngestResult("RECORDED", existing.id, message, pending = updated.status == TxnStatus.PENDING)
    }
    fun wallet(): AccountEntity? {
        val wallets = accounts.filter { it.type == AccountType.EWALLET }
        val aliases = p.walletHint?.let { NotificationParser.walletAliases[it] }.orEmpty()
        return wallets.firstOrNull { w -> aliases.any { w.name.contains(it, ignoreCase = true) } }
            ?: wallets.filter { account != null && it.linkedAccountId == account.id }.singleOrNull()
            ?: s.notifAccountMap[pkg]?.let { id -> wallets.firstOrNull { it.id == id } }
            ?: wallets.singleOrNull()
    }
    val amountText = Money.format(p.amountMinor, p.currency)
    val base = TxnEntity(
        type = TxnType.EXPENSE, amount = p.amountMinor, currency = p.currency, accountId = account?.id,
        date = occurred, source = TxnSource.NOTIFICATION, status = status, externalKey = key, rawText = raw,
    )

    val recentSame = if (s.macros.none { it.fromNotif }) emptyList() else db.txns().between(occurred - 180_000, occurred + 180_000)
        .filter { it.source == TxnSource.NOTIFICATION && (it.type != TxnType.INCOME) == (p.type != ParsedType.INCOME) }
    recentSame.firstOrNull { it.amount != p.amountMinor && splitsOf(it).sumOf { x -> x.amount } + it.amount == p.amountMinor }?.let { other ->
        log.insert(logAs("MERGED", other.id))
        return IngestResult("RECORDED", other.id, "${Money.format(p.amountMinor, p.currency)}（和已記的同一筆）")
    }
    val sameFromOther = recentSame.any { it.amount == p.amountMinor }
    if (!sameFromOther) s.macros.firstOrNull { m ->
        m.fromNotif && (m.keyword.isBlank() || raw0.replace(",", "").replace(" ", "").contains(m.keyword.trim().replace(",", "").replace(" ", ""), ignoreCase = true)) &&
            m.allSteps().any { st -> st.amount == p.amountMinor && (st.type == "INCOME") == (p.type == ParsedType.INCOME) }
    }?.let { m ->
        val hitStep = m.allSteps().first { it.amount == p.amountMinor && (it.type == "INCOME") == (p.type == ParsedType.INCOME) }
        val ids = runMacro(m, base.copy(accountId = account?.id ?: hitStep.accountId, type = if (p.type == ParsedType.INCOME) TxnType.INCOME else TxnType.EXPENSE))
        val id = ids.firstOrNull { it > 0 } ?: run { log.insert(logAs("DUPLICATE")); return null }
        log.insert(logAs("RECORDED", id))
        return IngestResult("RECORDED", id, "套用巨集「${m.name}」：$amountText（${ids.size} 步）")
    }

    if (p.kind == ParsedKind.NORMAL || p.kind == ParsedKind.TRANSFER_IN || p.kind == ParsedKind.TRANSFER_OUT) {
        val inc = p.type == ParsedType.INCOME
        debtMatch(raw0, p.amountMinor, inc, occurred)?.let { (person, named) ->
            val sure = named && account != null && status == TxnStatus.CONFIRMED
            val t = base.copy(
                type = TxnType.TRANSFER, accountId = if (inc) person.id else account?.id, toAccountId = if (inc) account?.id else person.id,
                merchant = null, status = if (sure) TxnStatus.CONFIRMED else TxnStatus.PENDING,
            )
            return insert(t, "RECORDED", "${if (inc) "收回 ${person.name} 欠款" else "償還 ${person.name} 欠款"} $amountText（往來，不算${if (inc) "收入" else "支出"}）" + if (sure) "" else "，請確認")
        }
    }

    if (p.kind == ParsedKind.NORMAL && p.type == ParsedType.EXPENSE) cardPaymentGuess(raw0, p.amountMinor, occurred, accounts)?.let { (card, why, sure) ->
        val from = card.autopayFromId?.takeIf { id -> accounts.any { it.id == id } } ?: account?.id?.takeIf { account.type != AccountType.CREDIT_CARD }
        db.txns().all().firstOrNull {
            it.source == TxnSource.AUTOPAY && it.toAccountId == card.id && abs(it.date - occurred) <= 5L * 86_400_000
        }?.let { ap ->
            return merged(ap, ap.copy(amount = p.amountMinor, date = occurred, accountId = from ?: ap.accountId, rawText = raw),
                "卡費 $amountText：${card.name}（$why，已校正金額）")
        }
        return insert(base.copy(type = TxnType.TRANSFER, accountId = from, toAccountId = card.id, merchant = "${card.name} 卡費", categoryId = null,
            status = if (sure && from != null) status else TxnStatus.PENDING, note = "（$why）"), "RECORDED",
            "卡費 $amountText：${lookupName(from)} → ${card.name}（$why）")
    }

    when (p.kind) {
        ParsedKind.WITHDRAWAL -> {
            val cash = accounts.firstOrNull { it.type == AccountType.CASH }
            if (cash != null && cash.id != account?.id) {
                return insert(base.copy(type = TxnType.TRANSFER, toAccountId = cash.id, merchant = "提款"), "RECORDED",
                    "提款 $amountText → ${cash.name}")
            }
        }
        ParsedKind.TOPUP_OUT -> {
            val w = wallet()
            nearby.firstOrNull { it.type == TxnType.TRANSFER && it.accountId == null && (w == null || it.toAccountId == w.id) }?.let {
                return merged(it, it.copy(accountId = account?.id), "儲值 $amountText：${account?.name ?: "?"} → ${lookupName(it.toAccountId)}")
            }
            if (w != null) db.txns().all().firstOrNull {
                it.source == TxnSource.SCREEN && it.type == TxnType.TRANSFER && it.toAccountId == w.id && it.amount == p.amountMinor &&
                    abs(it.date - occurred) <= 36L * 3600 * 1000
            }?.let {
                return merged(it, it.copy(accountId = account?.id ?: it.accountId, date = occurred, status = TxnStatus.CONFIRMED),
                    "儲值 $amountText：${account?.name ?: "?"} → ${w.name}")
            }
            if (!raw0.contains("儲值") && !raw0.contains("加值")) p = p.copy(kind = ParsedKind.NORMAL)
            else {
                if (w != null && w.id != account?.id) {
                    return insert(base.copy(type = TxnType.TRANSFER, toAccountId = w.id, merchant = "電支儲值"), "RECORDED",
                        "儲值 $amountText：${account?.name ?: "?"} → ${w.name}")
                }
                return insert(base.copy(merchant = "電支儲值", status = TxnStatus.PENDING), "RECORDED", "電支儲值 $amountText（請選擇轉入的錢包）")
            }
        }
        ParsedKind.TOPUP_IN -> {
            val w = wallet() ?: account
            if (nearby.any { it.type == TxnType.TRANSFER && it.toAccountId == w?.id }) { log.insert(logAs("DUPLICATE")); return null }
            nearby.firstOrNull { it.type == TxnType.EXPENSE && it.accountId != w?.id }?.let {
                return merged(it, it.copy(type = TxnType.TRANSFER, toAccountId = w?.id, categoryId = null, merchant = "電支儲值"),
                    "儲值 $amountText → ${w?.name ?: "?"}")
            }
            return insert(base.copy(type = TxnType.TRANSFER, accountId = null, toAccountId = w?.id, merchant = "電支儲值", status = TxnStatus.PENDING),
                "RECORDED", "儲值 $amountText → ${w?.name ?: "?"}（等待扣款通知）")
        }
        ParsedKind.TRANSFER_OUT, ParsedKind.TRANSFER_IN -> {
            val isOut = p.kind == ParsedKind.TRANSFER_OUT
            if (account != null && nearby.any { it.type == TxnType.TRANSFER && (if (isOut) it.accountId else it.toAccountId) == account.id }) {
                log.insert(logAs("DUPLICATE")); return null
            }
            val counterpart = learned?.toAccountId?.let { id -> accounts.firstOrNull { it.id == id } }
            if (counterpart != null && counterpart.id != account?.id && nearby.none {
                    it.type == (if (isOut) TxnType.INCOME else TxnType.EXPENSE) && it.rawText?.startsWith(TRANSFER_TAG) == true && it.accountId == counterpart.id
                }
            ) {
                val from = if (isOut) account?.id else counterpart.id
                val to = if (isOut) counterpart.id else account?.id
                return insert(base.copy(type = TxnType.TRANSFER, accountId = from, toAccountId = to, merchant = "轉帳"), "RECORDED",
                    "轉帳 $amountText：${lookupName(from)} → ${lookupName(to)}")
            }
            nearby.firstOrNull {
                it.type == (if (isOut) TxnType.INCOME else TxnType.EXPENSE) && it.rawText?.startsWith(TRANSFER_TAG) == true &&
                    it.accountId != account?.id
            }?.let { other ->
                val from = if (isOut) account?.id else other.accountId
                val to = if (isOut) other.accountId else account?.id
                return merged(other, other.copy(type = TxnType.TRANSFER, accountId = from, toAccountId = to, categoryId = null, merchant = "轉帳", status = if (status == TxnStatus.CONFIRMED) TxnStatus.CONFIRMED else other.status),
                    "轉帳 $amountText：${lookupName(from)} → ${lookupName(to)}")
            }
        }
        ParsedKind.CARD_PAYMENT -> {
            val cards = accounts.filter { it.type == AccountType.CREDIT_CARD }
            val card = p.cardLast4?.let { l4 -> cards.firstOrNull { it.cardLast4 == l4 } }
                ?: cards.filter { account != null && it.autopayFromId == account.id }.singleOrNull()
                ?: cards.singleOrNull()
            if (card != null) {
                val window5d = 5L * 24 * 3600 * 1000
                db.txns().all().firstOrNull {
                    it.source == TxnSource.AUTOPAY && it.toAccountId == card.id && abs(it.date - occurred) <= window5d
                }?.let { ap ->
                    val actual = Instant.ofEpochMilli(occurred).atZone(ZoneId.systemDefault()).toLocalDate()
                    db.txns().upsert(ap.copy(amount = p.amountMinor, date = occurred, accountId = account?.id ?: ap.accountId, rawText = raw,
                        note = listOfNotNull(ap.note?.substringBefore(" · 實際扣款"), "實際扣款 $actual").joinToString(" · ")))
                    log.insert(logAs("MERGED", ap.id))
                    return IngestResult("RECORDED", ap.id, "卡費扣繳 $amountText：${card.name}（已校正金額）")
                }
                return insert(base.copy(type = TxnType.TRANSFER, toAccountId = card.id, merchant = "${card.name} 卡費"), "RECORDED",
                    "卡費 $amountText：${account?.name ?: "?"} → ${card.name}")
            }
            if (cards.isNotEmpty()) return insert(base.copy(type = TxnType.TRANSFER, toAccountId = null, merchant = "信用卡卡費", status = TxnStatus.PENDING,
                note = "（請選擇繳款的信用卡）"), "RECORDED", "卡費 $amountText（請選擇繳款的信用卡）")
        }
        ParsedKind.NORMAL -> Unit
    }

    val type = if (p.type == ParsedType.INCOME) TxnType.INCOME else TxnType.EXPENSE
    if (type == TxnType.INCOME && account != null && rebateWords.any { raw0.contains(it) }) {
        db.txns().all().filter {
            it.externalKey?.startsWith("REBATE:") == true && it.accountId == account.id && it.rawText == null &&
                abs(it.date - occurred) <= 20L * 86_400_000
        }.minByOrNull { abs(it.date - occurred) }?.let { est ->
            return merged(est, est.copy(amount = p.amountMinor, date = occurred, note = "${est.note.orEmpty()}（已依實際入帳 $amountText 校正）".trim()),
                "手續費退佣 $amountText → ${account.name}（校正估算金額）")
        }
    }
    val receivedAt = postedAt.toLocalDateTime()
    val incoming = DupRule.Incoming(pkg, type == TxnType.INCOME, p.amountMinor, DupRule.dayOf(p.occurredAt, receivedAt), p.occurredAt, p.cardLast4, arrived = receivedAt)
    val seenList = if (recordAnyway) emptyList() else buildList {
        addAll(seenOn(incoming.day))
        val clock = p.occurredAt ?: receivedAt
        val tod = clock.toLocalTime()
        if (tod < LocalTime.of(0, 2) || tod >= LocalTime.of(23, 58))
            addAll(DupRule.adjacentDayCandidates(incoming.day, clock, seenOn(incoming.day.minusDays(1)), seenOn(incoming.day.plusDays(1))))
    }
    val verdict = DupRule.match(incoming, seenList)
    (verdict as? DupRule.Verdict.Possible)?.let { AutoAccuracy.onPossibleDuplicate(it.txnId, postedAt) }
    val sameOther = (verdict as? DupRule.Verdict.Same)?.let { db.txns().get(it.txnId) }
        ?.takeIf { p.kind == ParsedKind.NORMAL || it.source == TxnSource.NOTIFICATION }
    sameOther?.let { other ->
        if (other.source == TxnSource.SCREEN) {
            val name = if (weakMerchant(other.merchant) && !weakMerchant(p.merchant)) p.merchant else other.merchant
            val updated = other.copy(
                accountId = account?.id ?: other.accountId, merchant = name,
                categoryId = other.categoryId ?: suggestCategory(name, type, occurred, p.amountMinor, account?.id)?.categoryId,
            )
            return merged(other, updated, "${type.label} $amountText ${name.orEmpty()}（和錢包畫面的同一筆合併）")
        }
        val otherAcc = accounts.firstOrNull { it.id == other.accountId }
        val sure = resolveAccount(pkg, p, raw0, learned, bankSrc, accounts, fallback = false)
        val walletFirst = otherAcc == null || otherAcc.type == AccountType.EWALLET ||
            WALLET_PACKAGES.any { log.countForTxnFromPkg(other.id, it) > 0 }
        val funded = sure != null && sure.id != other.accountId && sure.type != AccountType.EWALLET && walletFirst
        val fromCard = pkg != LINE_PACKAGE && (p.cardLast4 != null || bankSrc != null)
        if (!funded && sure == null && fromCard && walletFirst) {
            val card = listOfNotNull(bankSrc?.key, p.cardLast4?.let { "末四碼 $it" }).joinToString(" ").ifBlank { "銀行卡" }
            val hint = "（實際由 $card 扣款，請選擇帳戶）"
            val name = if (weakMerchant(other.merchant) && !weakMerchant(p.merchant)) p.merchant else other.merchant
            return merged(other, other.copy(merchant = name, status = TxnStatus.PENDING,
                note = listOfNotNull(other.note?.takeIf { it.isNotBlank() && !it.contains(hint) }, hint).joinToString(" ")),
                "${type.label} $amountText ${name.orEmpty()}（同一筆，實際由 $card 扣款，請選擇帳戶）")
        }
        val betterName = weakMerchant(other.merchant) && !weakMerchant(p.merchant)
        if (funded || betterName) {
            val name = if (betterName) p.merchant else other.merchant
            val cat = if (betterName) suggestCategory(p.merchant, type, occurred, p.amountMinor, account?.id)?.categoryId ?: other.categoryId else other.categoryId
            return merged(other, other.copy(accountId = if (funded) sure!!.id else other.accountId, merchant = name, categoryId = cat),
                "${type.label} $amountText ${name.orEmpty()}（同一筆" +
                    (if (funded) "，實際由 ${sure!!.name} 扣款" else "") + (if (betterName) "，從另一則通知補上店名" else "") + "）")
        }
        log.insert(logAs("DUPLICATE", other.id))
        return null
    }
    val tagged = if (p.kind == ParsedKind.TRANSFER_OUT || p.kind == ParsedKind.TRANSFER_IN) "$TRANSFER_TAG\n$raw" else raw
    val rawKey = p.merchant?.trim()?.takeIf { !PlaceHints.isTypeLabel(it) && !com.enwei.ledgerly.core.MovementWords.isMovement(it) }
    val dictName = if (p.kind == ParsedKind.NORMAL && rawKey != null && s.merchantAlias[rawKey] == null)
        com.enwei.ledgerly.core.MerchantDict.lookup(ServerRules.merchants, rawKey)?.name?.trim()?.takeIf { n -> n.isNotEmpty() }
    else null
    val named = com.enwei.ledgerly.core.MerchantNaming.choose(rawKey, s.merchantAlias, dictName)
    val aliased = named.name.takeIf { named.skipAiRename }
    // 「轉入」「轉出」不是店家：商家留空，標題由 TxnLabels 依交易說明
    var merchant = aliased ?: p.merchant?.takeIf { !com.enwei.ledgerly.core.MovementWords.isMovement(it) }
    var categoryId = if (p.kind == ParsedKind.NORMAL) (suggestCategory(aliased ?: p.merchant, type, occurred, p.amountMinor, account?.id)
        ?: if (dictName != null) suggestCategory(p.merchant, type, occurred, p.amountMinor, account?.id) else null)?.categoryId else null
    var aiNote = if (aiParsed) "（AI 判讀，請確認）" else ""
    var aiGuessed = false
    val pm = p.merchant
    if (p.kind == ParsedKind.NORMAL && pm != null && (categoryId == null || (aliased == null && looksRaw(pm)))) {
        aiNameAndCategory(pm, type, occurred)?.let { (name, cat) ->
            if (name != null && aliased == null && looksRaw(pm)) { merchant = name; aiGuessed = true }
            if (categoryId == null && cat != null) { categoryId = cat; aiNote += "（分類由 AI 推測）"; aiGuessed = true }
        }
    }
    val fresh = abs(System.currentTimeMillis() - postedAt) <= 10 * 60_000L
    val appCtx = com.enwei.ledgerly.LedgerlyApp.instance
    val here = if (s.mapModule && PlaceHints.hasPermission(appCtx) && fresh && p.kind == ParsedKind.NORMAL && type == TxnType.EXPENSE)
        runCatching { PlaceHints.current(appCtx) }.getOrNull() else null
    if (s.mapModule && p.kind == ParsedKind.NORMAL && type == TxnType.EXPENSE) when {
        !fresh -> PlaceHints.note("${merchant ?: amountText}：通知不是剛跳出的，不用位置")
        !PlaceHints.hasPermission(appCtx) -> PlaceHints.note("沒有定位權限")
        !PlaceHints.hasBackground(appCtx) && here == null -> PlaceHints.note("位置權限不是「一律允許」，App 在背景時拿不到位置")
        here == null -> PlaceHints.note("${merchant ?: amountText}：拿不到目前位置（定位關閉或訊號不足）")
    }
    var guessedNearby = false
    var catFromPlace = false
    if (here != null) {
        fun norm(t: String) = t.replace(Regex("\\s"), "").lowercase()
        val invented = merchant != null && aiParsed && !norm(raw).contains(norm(merchant!!))
        val known = merchant?.let { m -> com.enwei.ledgerly.core.MerchantDict.lookup(ServerRules.merchants, m) != null || CategoryGuesser.guess(m) != null } == true
        val weak = invented || merchant.isNullOrBlank() || CategoryGuesser.isGenericMerchant(merchant) || (weakMerchant(merchant) && !known)
        val catGuessed = categoryId == null || (weak && aiNote.contains("分類由 AI 推測"))
        val allTx = db.txns().all()
        val notifName = merchant
        val branch = if (!weak && notifName != null) PlaceHints.branchNear(appCtx, here, allTx, notifName)?.takeIf { it != notifName } else null
        if (branch != null) {
            merchant = branch
            suggestCategory(branch, type, occurred, p.amountMinor, account?.id)?.categoryId?.let { categoryId = it }
            aiNote += "（依位置：通知寫「$notifName」，附近記過「$branch」）"
            PlaceHints.note("$notifName → 「$branch」（附近記過的分店）")
        }
        if (weak || categoryId == null) {
            val hint = if (weak) PlaceHints.typeHint(merchant) else null
            val hinted = hint?.let { h ->
                PlaceHints.historyNear(appCtx, here, allTx, h.radius.toFloat()).firstOrNull { m -> h.brands.any { m.contains(it, ignoreCase = true) } }?.let { m ->
                    PlaceHints.Guess(m, allTx.lastOrNull { it.merchant?.trim() == m && it.categoryId != null }?.categoryId, true)
                } ?: PlaceHints.typedNearby(here, h)?.let { pl -> PlaceHints.Guess(pl.name, placeCategory(pl.kind), false, pl.kind) }
            }
            val g = hinted ?: PlaceHints.fromHistory(appCtx, here, allTx)
                ?: PlaceHints.knownNear(here, allTx.mapNotNull { it.merchant?.trim() }.toSet(), 80f).firstOrNull()?.let { m ->
                    PlaceHints.Guess(m, allTx.lastOrNull { it.merchant?.trim() == m && it.categoryId != null }?.categoryId, true, sure = false)
                }
                ?: if (weak) PlaceHints.nearbyPlace(here)?.let { pl -> PlaceHints.Guess(pl.name, placeCategory(pl.kind), false, pl.kind) } else null
            if (g != null) {
                if (weak) { merchant = g.merchant; if (!g.fromHistory || !g.sure) guessedNearby = true }
                if (catGuessed) {
                    val before = categoryId
                    categoryId = g.categoryId ?: suggestCategory(g.merchant, type, occurred, p.amountMinor, account?.id)?.categoryId ?: categoryId
                    if (!weak && categoryId != before) catFromPlace = true
                }
                aiNote += if (g.fromHistory) "（依位置：常在這裡記「${g.merchant}」）" else "（依位置推測：附近的「${g.merchant}」）"
                PlaceHints.note("$amountText → 「${g.merchant}」" + if (g.fromHistory) "（過去紀錄）" else "（附近店家）")
            } else PlaceHints.note("$amountText：這附近沒有過去紀錄，OpenStreetMap 也查不到 50 公尺內的店（已記下位置，補上店家後下次就會用）")
        } else if (branch == null) PlaceHints.note("${merchant}：通知已有店家與分類，附近沒有記過同一家的分店（已記下位置）")
    }
    val unsure = when {
        p.kind == ParsedKind.TRANSFER_OUT || p.kind == ParsedKind.TRANSFER_IN -> "（單邊轉帳，不確定是不是真正的收支）"
        categoryId == null -> "（沒有分類）"
        NotificationParser.isPromo(raw) -> "（內容像促銷）"
        guessedNearby -> "（店家依位置推測，不確定）"
        catFromPlace -> "（分類依同地點其他店家推測）"
        aiGuessed -> "（店名或分類由 AI 推測）"
        sameText || repeat == DupRule.Repeat.SECOND_PURCHASE -> "（和稍早另一則通知內容相同，請確認不是重複）"
        aiParsed && !aiAmountOk -> "（AI 判讀的金額不在通知原文中）"
        account != null && accountByEvidence == null -> "（帳戶為預設帳戶，請確認）"
        else -> null
    }
    val finalStatus = if (status == TxnStatus.CONFIRMED && unsure != null) TxnStatus.PENDING else status
    if (finalStatus != status || (unsure != null && status == TxnStatus.PENDING)) aiNote += "$unsure，放待確認"
    if (type == TxnType.EXPENSE) habitSplit(merchant)?.let { (owner, _) ->
        merchant = owner
        if (categoryId == null) categoryId = suggestCategory(owner, type, occurred, p.amountMinor, account?.id)?.categoryId
    }
    val result = insert(
        base.copy(type = type, merchant = merchant, note = base.note, rawText = if (aiParsed) "$tagged\n$AI_TAG" else tagged, categoryId = categoryId, status = finalStatus),
        "RECORDED", "${type.label} $amountText ${merchant.orEmpty()}$aiNote",
    )
    if (here != null && result?.txnId != null) runCatching { PlaceHints.record(com.enwei.ledgerly.LedgerlyApp.instance, result.txnId, here) }
    return result
}

private fun looksRaw(m: String): Boolean {
    val letters = m.filter { it.isLetter() }
    return '*' in m || '_' in m || (letters.length >= 4 && letters.all { it in 'A'..'Z' } && m.length > 8)
}

suspend fun Repository.aiNameAndCategory(merchant: String, type: TxnType, at: Long): Pair<String?, Long?>? {
    if (!com.enwei.ledgerly.net.GroqAi.enabled || type == TxnType.TRANSFER) return null
    val all = db.categories().all()
    val cats = all.filter { it.kind == type && !it.archived }.map { c ->
        c.id to (c.parentId?.let { pid -> all.find { it.id == pid }?.let { "${it.name} / ${c.name}" } } ?: c.name)
    }
    if (cats.isEmpty()) return null
    val hour = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).hour
    return com.enwei.ledgerly.net.GroqAi.nameAndCategory(merchant, hour, cats).takeIf { it.first != null || it.second != null }
}

private suspend fun Repository.placeCategory(kind: String?): Long? {
    val words = PlaceHints.categoryWords(kind).ifEmpty { return null }
    val cats = db.categories().all().filter { it.kind == TxnType.EXPENSE && !it.archived }
    return words.firstNotNullOfOrNull { w -> cats.firstOrNull { it.name.contains(w) }?.id }
}

private fun normHabit(x: String) = x.lowercase().replace(Regex("[\\s\\-－·・()（）|｜]"), "")

suspend fun Repository.habitSplit(name: String?): Pair<String, String>? {
    val n = name?.trim()?.let(::normHabit)?.takeIf { it.length >= 2 } ?: return null
    val now = System.currentTimeMillis()
    val owners = db.txns().between(now - 730L * 86_400_000, now + 86_400_000).asSequence()
        .filter { it.type == TxnType.EXPENSE && !it.merchant.isNullOrBlank() && !it.note.isNullOrBlank() }
        .map { it.note!!.split('・', '·').first().trim() to it.merchant!!.trim() }
        .filter { (stall, m) -> stall.length in 2..12 && stall != m }
        .groupBy({ it.first }, { it.second })
        .mapNotNull { (stall, ms) ->
            val top = ms.groupingBy { it }.eachCount().maxByOrNull { it.value } ?: return@mapNotNull null
            if (top.value >= 2 && top.value * 10 >= ms.size * 7) stall to top.key else null
        }.toMap()
    if (owners.values.any { normHabit(it) == n }) return null
    val hits = owners.filter { (stall, _) -> val k = normHabit(stall); k == n || n.contains(k) || k.startsWith(n) }
    return hits.values.distinct().singleOrNull()?.let { owner -> owner to hits.filterValues { it == owner }.keys.maxBy { it.length } }
}

internal fun weakMerchant(m: String?): Boolean = m.isNullOrBlank() || CategoryGuesser.isGenericMerchant(m) || looksRaw(m) || PlaceHints.isTypeLabel(m) ||
    com.enwei.ledgerly.core.MovementWords.isMovement(m) || m == "電支儲值"

private suspend fun Repository.seenOn(day: LocalDate, walletId: Long? = null): List<DupRule.Seen> {
    val zone = ZoneId.systemDefault()
    val from = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val to = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    return seenBetween(from, to, walletId)
}

internal suspend fun Repository.seenBetween(from: Long, to: Long, walletId: Long? = null): List<DupRule.Seen> {
    return db.txns().between(from, to).mapNotNull { t ->
        if (t.type != TxnType.EXPENSE && t.type != TxnType.INCOME) return@mapNotNull null
        val core = t.source == TxnSource.NOTIFICATION || t.source == TxnSource.SCREEN || t.source == TxnSource.MANUAL
        if (!core && (walletId == null || t.accountId != walletId)) return@mapNotNull null
        val sources = HashSet(db.notificationLog().packagesForTxn(t.id))
        if (t.source == TxnSource.SCREEN) sources += DupRule.SCREEN
        if (t.source == TxnSource.MANUAL) sources += DupRule.MANUAL
        if (!core) sources += "SRC:${t.source.name}"
        val local = t.date.toLocalDateTime()
        val last4 = t.externalKey?.takeIf { it.startsWith("N:") }?.substringBefore('#')?.substringAfterLast(':')?.takeIf { it.length == 4 && it.all(Char::isDigit) }
        DupRule.Seen(
            t.id, sources, t.type == TxnType.INCOME, t.amount, local.toLocalDate(), DupRule.seenAt(sources, local, hasNotificationTime = t.externalKey?.startsWith("N:") == true), last4,
            merchant = t.merchant, accountId = t.accountId,
            arrived = if (DupRule.SCREEN in sources || DupRule.MANUAL in sources) null else local,
        )
    }
}

suspend fun Repository.ingestScreenRecords(pkg: String, records: List<ScreenRecord>, dryRun: Boolean = false): Repository.ScreenIngestResult {
    val s = settings.value
    val since = s.screenReadSince[pkg]?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
    val accounts = db.accounts().all().filter { !it.archived }
    val wallet = s.notifAccountMap[pkg]?.let { id -> accounts.firstOrNull { it.id == id } }
        ?: accounts.filter { it.type == AccountType.EWALLET }.singleOrNull()
        ?: return Repository.ScreenIngestResult(null, records.size, 0, 0, 0, since)
    val seen = HashMap<String, Int>()
    var created = 0
    var existing = 0
    var merged = 0
    var aiCalls = 0
    val details = ArrayList<String>()
    val claimed = HashSet<Long>()
    val seenCache = HashMap<LocalDate, MutableList<DupRule.Seen>>()
    val fresh = records.filter { !it.time.toLocalDate().isBefore(since) }
    fresh.forEach { r ->
        val label = "${r.time.toLocalDate()}${if (r.dateOnly) "" else " %02d:%02d".format(r.time.hour, r.time.minute)} " +
            "${r.merchant ?: r.typeLabel ?: ""} ${Money.format(r.amountMinor, wallet.currency)}"
        val base = "${r.time.toLocalDate()}${if (r.dateOnly) "" else "T" + r.time.toLocalTime()}:${if (r.isIncome) "+" else "-"}${r.amountMinor}:${r.merchant}"
        val n = seen.merge(base, 1) { x, y -> x + y }!!
        val key = "AX:$pkg:$base#$n"
        if (db.txns().byExternalKey(key) != null) { existing++; details += "$label：已匯入過"; return@forEach }
        val millis = r.time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (r.isTopUp) {
            val all = db.txns().all()
            val window = if (r.dateOnly) 36L * 3600 * 1000 else 15L * 60 * 1000
            val exists = all.any {
                it.type == TxnType.TRANSFER && it.toAccountId == wallet.id && it.amount == r.amountMinor && abs(it.date - millis) <= window
            }
            if (exists) { existing++; details += "$label：儲值已由銀行通知記成轉帳"; return@forEach }
            details += "$label：${if (dryRun) "會新增" else "新增"}儲值（${lookupName(wallet.linkedAccountId)} → ${wallet.name}）"
            if (dryRun) { created++; return@forEach }
            if (db.txns().insert(
                    TxnEntity(
                        type = TxnType.TRANSFER, amount = r.amountMinor, accountId = wallet.linkedAccountId, toAccountId = wallet.id,
                        merchant = "儲值", date = millis, source = TxnSource.SCREEN,
                        status = if (wallet.linkedAccountId == null) TxnStatus.PENDING else TxnStatus.CONFIRMED, externalKey = key,
                    ),
                ) > 0
            ) created++
            return@forEach
        }
        val type = if (r.isIncome) TxnType.INCOME else TxnType.EXPENSE
        val day = millis.toLocalDate()
        val seenToday = seenCache.getOrPut(day) { seenOn(day, wallet.id).toMutableList() }
        (DupRule.match(DupRule.Incoming(DupRule.SCREEN, r.isIncome, r.amountMinor, day, null, null), seenToday, exclude = claimed)
            as? DupRule.Verdict.Same)?.let { db.txns().get(it.txnId) }?.let { t ->
            merged++; claimed += t.id
            val better = !r.merchant.isNullOrBlank() && weakMerchant(t.merchant)
            details += "$label：和已記的「${t.merchant ?: "未命名"}」是同一筆" + if (better) "，${if (dryRun) "會" else "已"}補上商家名稱" else "，不重複記帳"
            if (!dryRun && (better || t.categoryId == null)) {
                val name = if (better) r.merchant else t.merchant
                val cat = t.categoryId ?: suggestCategory(name ?: r.typeLabel, type, t.date, t.amount, t.accountId)?.categoryId
                db.txns().upsert(t.copy(merchant = name, categoryId = cat, note = t.note ?: r.typeLabel))
            }
            if (!dryRun) db.notificationLog().insert(
                NotificationLogEntity(packageName = SCREEN_LOG_PKG, title = null, text = null, postedAt = System.currentTimeMillis(), result = "MERGED", txnId = t.id),
            )
            seenToday.indexOfFirst { it.txnId == t.id }.takeIf { it >= 0 }?.let { i -> seenToday[i] = seenToday[i].copy(sources = seenToday[i].sources + DupRule.SCREEN, at = null) }
            return@forEach
        }
        details += "$label：${if (dryRun) "會新增" else "新增"}"
        if (dryRun) { created++; return@forEach }
        var cat = suggestCategory(r.merchant ?: r.typeLabel, type, millis, r.amountMinor, wallet.id)?.categoryId
        val rm = r.merchant
        if (cat == null && rm != null && aiCalls < 5) { aiCalls++; cat = aiNameAndCategory(rm, type, millis)?.second }
        val id = db.txns().insert(
            TxnEntity(
                type = type, amount = r.amountMinor, currency = wallet.currency, accountId = wallet.id,
                categoryId = cat, merchant = r.merchant, note = r.typeLabel, date = millis, source = TxnSource.SCREEN,
                status = if (s.notifAutoConfirm) TxnStatus.CONFIRMED else TxnStatus.PENDING, externalKey = key,
            ),
        )
        if (id > 0) {
            created++
            seenCache[millis.toLocalDate()]?.add(DupRule.Seen(id, setOf(DupRule.SCREEN), r.isIncome, r.amountMinor, millis.toLocalDate(), null, null))
        }
    }
    return Repository.ScreenIngestResult(wallet.name, records.size, records.size - fresh.size, existing, created, since, merged, details)
}

internal suspend fun Repository.lookupName(id: Long?) = id?.let { db.accounts().get(it)?.name } ?: "?"
