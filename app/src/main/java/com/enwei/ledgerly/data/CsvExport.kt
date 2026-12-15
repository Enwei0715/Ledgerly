package com.enwei.ledgerly.data

import android.content.Context
import android.net.Uri
import com.enwei.ledgerly.core.Money
import java.time.Instant
import java.time.ZoneId

/**
 * 匯出所有交易成 CSV（UTF-8 + BOM，Excel、Numbers、Google 試算表直接開不會亂碼）。
 * 欄位：日期、時間、類型、金額、幣別、大分類、子分類、帳戶、轉入帳戶、商家、備註、狀態。
 */
object CsvExport {
    private fun cell(s: String?): String {
        val v = s.orEmpty()
        return if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
    }

    suspend fun write(context: Context, repo: Repository, uri: Uri): Int {
        val cats = repo.db.categories().all().associateBy { it.id }
        val accs = repo.db.accounts().all().associateBy { it.id }
        val txns = repo.allTxns().sortedBy { it.date }
        val zone = ZoneId.systemDefault()
        val sb = StringBuilder("\uFEFF")
        sb.append("日期,時間,類型,金額,幣別,大分類,子分類,帳戶,轉入帳戶,商家,備註,狀態\n")
        txns.forEach { t ->
            val dt = Instant.ofEpochMilli(t.date).atZone(zone)
            val c = t.categoryId?.let { cats[it] }
            val main = c?.parentId?.let { cats[it]?.name } ?: c?.name
            val sub = if (c?.parentId != null) c.name else null
            val type = when (t.type) { TxnType.EXPENSE -> "支出"; TxnType.INCOME -> "收入"; TxnType.TRANSFER -> "轉帳" }
            sb.append(listOf(
                dt.toLocalDate().toString(), "%02d:%02d".format(dt.hour, dt.minute), type,
                Money.format(t.amount, t.currency).replace(",", ""), t.currency, main, sub,
                t.accountId?.let { accs[it]?.name }, t.toAccountId?.let { accs[it]?.name },
                t.merchant, t.note, if (t.status == TxnStatus.PENDING) "待確認" else "已確認",
            ).joinToString(",") { cell(it) }).append('\n')
        }
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
            ?: error("無法寫入檔案")
        return txns.size
    }
}
