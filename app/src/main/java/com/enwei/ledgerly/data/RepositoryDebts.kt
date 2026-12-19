package com.enwei.ledgerly.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * 好友往來、借貸與均分代墊（從 Repository 拆出的領域擴充檔）。
 */

suspend fun Repository.debtPerson(name: String): Long {
    val n = name.trim()
    db.accounts().all().firstOrNull { a ->
        a.type == AccountType.LOAN && !a.archived && (a.name == n || settings.value.loans[a.id]?.counterparty == n)
    }?.let { return it.id }
    val id = saveAccount(AccountEntity(name = n, type = AccountType.LOAN, currency = settings.value.baseCurrency))
    settings.update { it.copy(loans = it.loans + (id to LoanInfo(counterparty = n, lent = true))) }
    return id
}

internal fun advGroupPrefix(key: String?): String? {
    if (key == null || !key.startsWith("ADV:")) return null
    val rest = key.removePrefix("ADV:")
    val head = rest.substringBefore(':').trim()
    return head.takeIf { it.isNotEmpty() }?.let { "ADV:$it" }
}

suspend fun Repository.splitsOf(t: TxnEntity): List<TxnEntity> {
    if (t.id == 0L) return emptyList()
    return db.txns().byKeyPrefix("SPLIT:${t.id}", "SPLIT:${t.id}:%").filter { it.type == TxnType.TRANSFER }
}

/** 找出與 [t] 同一組分帳的所有交易（主支出/收入 + 全部關聯代墊/代收，或同群組全額代墊）。 */
suspend fun Repository.splitGroupOf(t: TxnEntity): List<TxnEntity> {
    if (t.externalKey?.startsWith("SPLIT:") == true) {
        val parent = splitParent(t)
        if (parent != null) return (listOf(parent) + splitsOf(parent)).distinctBy { it.id }
    }
    if (t.id != 0L) {
        val kids = splitsOf(t)
        if (kids.isNotEmpty()) return (listOf(t) + kids).distinctBy { it.id }
    }
    advGroupPrefix(t.externalKey)?.let { prefix ->
        val sibs = db.txns().byKeyPrefix(prefix, "$prefix:%").filter { it.type == TxnType.TRANSFER }
        if (sibs.isNotEmpty()) return sibs.distinctBy { it.id }
    }
    return listOf(t)
}

suspend fun Repository.saveWithSplits(t: TxnEntity, shares: List<Pair<Long, Long>>): Long = db.withTransaction {
    val parts = shares.filter { it.second > 0 }
    val own = (t.amount - parts.sumOf { it.second }).coerceAtLeast(0)
    // 收入分帳（代收）：錢進我的帳戶，好友那份是我欠他們的，方向與代墊相反
    val incoming = t.type == TxnType.INCOME
    val label = listOfNotNull(if (incoming) "代收" else "代墊", t.merchant?.takeIf { it.isNotBlank() }).joinToString("：")
    val existing = splitsOf(t).toMutableList()
    val existingAdv = advGroupPrefix(t.externalKey)?.let { prefix ->
        db.txns().byKeyPrefix(prefix, "$prefix:%").filter { it.type == TxnType.TRANSFER && it.id != t.id }
    }.orEmpty()
    if (own == 0L && parts.isNotEmpty()) {
        existing.forEach { db.txns().delete(it.id) }
        existingAdv.forEach { db.txns().delete(it.id) }
        val grp = advGroupPrefix(t.externalKey) ?: "ADV:${System.nanoTime()}"
        val (p0, v0) = parts.first()
        val firstId = saveTxn(
            t.copy(
                type = TxnType.TRANSFER, amount = v0,
                accountId = if (incoming) p0 else t.accountId, toAccountId = if (incoming) t.accountId else p0,
                categoryId = null, merchant = label,
                externalKey = "$grp:$p0",
            ),
        )
        parts.drop(1).forEach { (pid, v) ->
            saveTxn(
                TxnEntity(
                    type = TxnType.TRANSFER, amount = v, currency = t.currency,
                    accountId = if (incoming) pid else t.accountId, toAccountId = if (incoming) t.accountId else pid,
                    merchant = label, note = t.note, date = t.date, source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED,
                    externalKey = "$grp:$pid",
                ),
            )
        }
        return@withTransaction firstId
    }
    existingAdv.forEach { db.txns().delete(it.id) }
    val cleanMain = if (t.externalKey?.startsWith("ADV:") == true) t.copy(externalKey = null) else t
    val mainId = saveTxn(cleanMain.copy(amount = own))
    parts.forEach { (pid, v) ->
        val old = existing.firstOrNull { (if (incoming) it.accountId else it.toAccountId) == pid }?.also { existing.remove(it) }
        saveTxn(
            TxnEntity(
                id = old?.id ?: 0L, type = TxnType.TRANSFER, amount = v, currency = t.currency,
                accountId = if (incoming) pid else t.accountId, toAccountId = if (incoming) t.accountId else pid,
                merchant = label, date = t.date, source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED,
                externalKey = old?.externalKey ?: "SPLIT:$mainId:$pid",
            ),
        )
    }
    existing.forEach { db.txns().delete(it.id) }
    mainId
}

suspend fun Repository.keyLegacyAdvances() {
    if (settings.value.advancesKeyed) return
    db.withTransaction {
        val all = db.txns().all()
        val loans = db.accounts().all().filter { it.type == AccountType.LOAN }.map { it.id }.toSet()
        val used = all.mapNotNull { it.externalKey }.toHashSet()
        all.filter { it.type == TxnType.TRANSFER && it.externalKey == null && it.toAccountId in loans && it.merchant?.startsWith("代墊") == true }.forEach { a ->
            val cands = all.filter { p ->
                p.type == TxnType.EXPENSE && p.date == a.date && p.accountId == a.accountId && p.accountId != null &&
                    p.externalKey?.startsWith("FEE:") != true && p.merchant?.contains("手續費") != true
            }
            val name = a.merchant?.removePrefix("代墊")?.trimStart('：', ':', ' ').orEmpty()
            val parent = cands.singleOrNull() ?: cands.firstOrNull { name.isNotBlank() && it.merchant?.trim() == name }
            val key = parent?.let { "SPLIT:${it.id}:${a.toAccountId}" }?.takeIf { it !in used } ?: "ADV:${a.id}"
            used += key
            db.txns().upsert(a.copy(externalKey = key))
        }
    }
    settings.update { it.copy(advancesKeyed = true) }
}

internal suspend fun Repository.splitParent(t: TxnEntity): TxnEntity? {
    if (t.type != TxnType.TRANSFER) return null
    val pid = t.externalKey?.takeIf { it.startsWith("SPLIT:") }?.removePrefix("SPLIT:")?.substringBefore(':')?.toLongOrNull() ?: return null
    return db.txns().get(pid)?.takeIf { (it.type == TxnType.EXPENSE || it.type == TxnType.INCOME) && it.currency == t.currency }
}

suspend fun Repository.deleteSplitRows(list: List<TxnEntity>) = list.forEach { db.txns().delete(it.id) }

suspend fun Repository.dropZeroAdvanceExpenses() {
    if (settings.value.zeroAdvanceCleaned) return
    db.withTransaction {
        val all = db.txns().all()
        all.filter { it.type == TxnType.EXPENSE && it.amount == 0L }.forEach { main ->
            val splits = all.filter { it.externalKey == "SPLIT:${main.id}" || it.externalKey?.startsWith("SPLIT:${main.id}:") == true }
            if (splits.isEmpty()) return@forEach
            splits.forEach { db.txns().upsert(it.copy(externalKey = "ADV:${it.id}", accountId = it.accountId ?: main.accountId, note = it.note ?: main.note)) }
            db.txns().delete(main.id)
        }
    }
    settings.update { it.copy(zeroAdvanceCleaned = true) }
}

suspend fun Repository.revertPayerExpense() {
    if (settings.value.payerExpenseReverted) return
    val loans = db.accounts().all().filter { it.type == AccountType.LOAN }.map { it.id }.toSet()
    db.withTransaction {
        val all = db.txns().all()
        val byId = all.associateBy { it.id }
        val sub = HashMap<Long, Long>()
        all.filter { it.type == TxnType.TRANSFER && it.accountId == null && it.toAccountId in loans && it.externalKey?.startsWith("SPLIT:") == true }.forEach { a ->
            val parent = a.externalKey!!.removePrefix("SPLIT:").substringBefore(':').toLongOrNull()?.let { byId[it] } ?: return@forEach
            if (parent.type != TxnType.EXPENSE || parent.accountId == null) return@forEach
            sub.merge(parent.id, a.amount, Long::plus)
            db.txns().upsert(a.copy(accountId = parent.accountId))
        }
        sub.forEach { (id, v) -> byId[id]?.let { db.txns().upsert(it.copy(amount = (it.amount - v).coerceAtLeast(0))) } }
    }
    dropZeroAdvanceExpenses()
    settings.update { it.copy(payerExpenseReverted = true, payerExpenseMigrated = true) }
}

internal suspend fun Repository.debtMatch(raw: String, amount: Long, income: Boolean, at: Long): Pair<AccountEntity, Boolean>? {
    val people = db.accounts().all().filter { it.type == AccountType.LOAN && !it.archived }
    if (people.isEmpty()) return null
    val bal = balances.first().associate { it.account.id to it.balance }
    fun names(a: AccountEntity) = listOfNotNull(a.name, settings.value.loans[a.id]?.counterparty).map { it.trim() }.filter { it.length >= 2 }
    val open = people.filter { a -> val b = bal[a.id] ?: 0; if (income) b > 0 && amount <= b else b < 0 && amount <= -b }
    open.firstOrNull { a -> names(a).any { raw.contains(it) } }?.let { return it to true }
    if (!income) return null
    val since = at - 180L * 86_400_000
    val txns = db.txns().all()
    return open.filter { a ->
        bal[a.id] == amount || txns.any { it.type == TxnType.TRANSFER && it.toAccountId == a.id && it.amount == amount && it.date >= since }
    }.singleOrNull()?.let { it to false }
}

suspend fun Repository.clearDebtMerchants() {
    val loans = db.accounts().all().filter { it.type == AccountType.LOAN }.map { it.id }.toSet()
    if (loans.isEmpty()) return
    db.txns().all().filter { it.type == TxnType.TRANSFER && ((it.accountId in loans) xor (it.toAccountId in loans)) && TxnLabels.isDebtPhrase(it.merchant) }
        .map { it.id }.chunked(500).forEach { db.txns().clearMerchant(it) }
}

suspend fun Repository.recordDebtMove(loanId: Long, otherId: Long, amount: Long, interest: Long, date: LocalDate, incoming: Boolean) {
    val acc = db.accounts().get(loanId) ?: return
    val info = settings.value.loans[loanId] ?: LoanInfo()
    val who = info.counterparty.ifBlank { acc.name }
    val bal = balances.first().firstOrNull { it.account.id == loanId }?.balance ?: 0L
    val millis = date.toMillis(LocalTime.now())
    val kind = if (incoming) (if (bal > 0) DebtKind.COLLECT else DebtKind.BORROW) else (if (bal < 0) DebtKind.REPAY else DebtKind.LEND)
    if (amount > 0) db.txns().insert(
        TxnEntity(
            type = TxnType.TRANSFER, amount = amount, currency = acc.currency,
            accountId = if (incoming) loanId else otherId, toAccountId = if (incoming) otherId else loanId,
            merchant = null,
            date = millis, source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED,
        ),
    ).let { id -> Friends.afterSave(id) }
    if (interest > 0 && (kind == DebtKind.COLLECT || kind == DebtKind.REPAY)) {
        val type = if (incoming) TxnType.INCOME else TxnType.EXPENSE
        val cat = db.categories().all().firstOrNull { it.kind == type && !it.archived && it.name.contains("利息") }?.id
        db.txns().insert(
            TxnEntity(
                type = type, amount = interest, currency = acc.currency, accountId = otherId, categoryId = cat,
                merchant = "$who 利息", date = millis, source = TxnSource.MANUAL, status = TxnStatus.CONFIRMED,
            ),
        )
    }
}
