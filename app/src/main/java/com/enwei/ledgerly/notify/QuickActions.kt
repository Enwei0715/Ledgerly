package com.enwei.ledgerly.notify

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.data.budgetUse
import com.enwei.ledgerly.R
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.ui.MainActivity
import com.enwei.ledgerly.ui.tr
import com.enwei.ledgerly.notify.AppNotices
import com.enwei.ledgerly.notify.NoticeKind
import kotlinx.coroutines.launch

/**
 * 通知記帳後的「已記帳」通知：直接在通知上一鍵改分類（最常用的兩個）或輸入說明，
 * 不必打開 App 也能標清楚這筆是什麼花費。點通知本身可開啟完整編輯。
 */
object QuickActions {
    private const val ACTION_CATEGORY = "com.enwei.ledgerly.SET_CATEGORY"
    private const val ACTION_NOTE = "com.enwei.ledgerly.ADD_NOTE"
    private const val ACTION_AMOUNT = "com.enwei.ledgerly.HIDDEN_AMOUNT"
    private const val ACTION_NOT_PAYMENT = "com.enwei.ledgerly.HIDDEN_NOT_PAYMENT"
    const val KEY_AMOUNT = "amount"
    private const val EXTRA_TXN = "txn"
    private const val EXTRA_CAT = "cat"
    const val KEY_NOTE = "note"

    private fun notifId(txnId: Long) = (txnId % 100_000).toInt() + 20_000

    /** 打開這筆交易（不論從通知本身、通知上的按鈕或 App 內）：收起它的自動記帳通知 */
    fun cancelFor(context: Context, txnId: Long) {
        runCatching { context.getSystemService(NotificationManager::class.java).cancel(notifId(txnId)) }
    }

    /**
     * 每一筆自動記帳都發一則通知，內容和帳理裡記下的一樣：日期、金額、分類、帳戶、內容（與說明）。
     * 支出、收入可直接在通知上改分類或輸入說明；改完會用同一則通知更新內容。
     */
    suspend fun notifyRecorded(context: Context, txnId: Long?, message: String, pending: Boolean, silent: Boolean = false) {
        if (!AppNotices.allowed(context, NoticeKind.RECORDED)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val repo = LedgerlyApp.repo
        val t = txnId?.let { repo.getTxn(it) }
        val nid = notifId(txnId ?: System.currentTimeMillis())
        val masked = repo.settings.value.privacyMask
        if (t == null) {
            // 股票成交等不是一般交易的紀錄：開啟隱私遮罩時不透露金額與內容
            val safeBody = if (masked) tr("隱私遮罩已開啟 · 點擊查看") else message
            val b = AppNotices.builder(context, NoticeKind.RECORDED, nid, tr(if (pending) "已記下，待確認" else "已自動記帳"), safeBody,
                if (pending) "pending" else "txns").setOnlyAlertOnce(silent)
            nm.notify(nid, b.build())
            return
        }
        if (com.enwei.ledgerly.core.HiddenNotice.isHidden(t.amount, t.note)) { notifyHidden(context, t, retry = false); return }
        // 已確認、也有分類的交易不需要使用者處理：預設不通知（設定裡可改成每筆都通知）；
        // 之後在通知上改分類、寫說明時（silent）仍會更新原本那則
        if (!pending && !silent && (t.categoryId != null || t.type == TxnType.TRANSFER) && !repo.settings.value.notifyEveryTxn) return
        val cats = repo.db.categories().all().associateBy { it.id }
        val accs = repo.db.accounts().all().associateBy { it.id }
        val cat = t.categoryId?.let { id -> cats[id]?.let { c -> listOfNotNull(c.parentId?.let { cats[it]?.name }, c.name).joinToString("／") } }
        val account = when (t.type) {
            TxnType.TRANSFER -> "${accs[t.accountId]?.name ?: "?"} → ${accs[t.toAccountId]?.name ?: "?"}"
            else -> accs[t.accountId]?.name ?: tr("未指定")
        }
        val dt = java.time.Instant.ofEpochMilli(t.date).atZone(java.time.ZoneId.systemDefault())
        val date = "%d/%d（%s）%02d:%02d".format(dt.monthValue, dt.dayOfMonth,
            com.enwei.ledgerly.core.Recurrence.weekdayName(dt.dayOfWeek), dt.hour, dt.minute)
        val amount = Money.withSymbol(t.amount, t.currency)
        val what = com.enwei.ledgerly.data.TxnLabels.merchantOf(t)
        val budget = runCatching { repo.budgetUse(t.categoryId, t.date) }.getOrDefault(emptyList()).firstOrNull()
        // 版型：標題只放「支出 NT$140」（OPPO 等標題很短也看得到金額），
        // 摘要「京都日式料理 · 餐飲 · 現金」；展開後再列時間、說明、預算
        val lines = listOfNotNull(
            tr("時間") + "：$date",
            t.note?.takeIf { it.isNotBlank() }?.let { tr("說明") + "：$it" },
            budget?.let { u ->
                tr("預算") + "：" + u.name + " " + tr("已用") + " ${u.pct}%・" +
                    if (u.left >= 0) tr("剩") + " " + Money.withSymbol(u.left, repo.settings.value.baseCurrency)
                    else tr("超出") + " " + Money.withSymbol(-u.left, repo.settings.value.baseCurrency)
            },
            if (pending) tr("點選確認或修改") else if (t.categoryId == null && t.type != TxnType.TRANSFER) tr("還沒有分類，可直接按下方按鈕") else null,
        )
        val b = if (masked) {
            AppNotices.builder(
                context, NoticeKind.RECORDED, notifId(t.id),
                if (pending) tr("待確認 · 新交易") else tr("已自動記帳"),
                tr("隱私遮罩已開啟 · 點擊查看"),
                "txn/${t.id}", emptyList(),
            ).setOnlyAlertOnce(silent)
        } else {
            AppNotices.builder(
                context, NoticeKind.RECORDED, notifId(t.id),
                (if (pending) tr("待確認") + " · " else "") + "${tr(t.type.label)} $amount",
                listOfNotNull(what, if (t.type != TxnType.TRANSFER) (cat?.let(::tr) ?: tr("未分類")) else null, account).joinToString(" · "),
                // 通知時間用發出的時間（交易時間已列在內容裡），才會排在最新的位置
                "txn/${t.id}", lines,
            ).setOnlyAlertOnce(silent)
        }
        if (t.type == TxnType.TRANSFER) { nm.notify(notifId(t.id), b.build()); return }
        // 輸入說明（通知上直接回覆）
        val noteIntent = PendingIntent.getBroadcast(
            context, notifId(t.id) * 10 + 9,
            Intent(context, TxnActionReceiver::class.java).setAction(ACTION_NOTE).putExtra(EXTRA_TXN, t.id),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        b.addAction(
            NotificationCompat.Action.Builder(0, tr("輸入說明"), noteIntent)
                .addRemoteInput(RemoteInput.Builder(KEY_NOTE).setLabel(tr("這筆是什麼？")).build())
                .build(),
        )
        // 「記錯了」：直接打開這筆交易修改；通知最多三個按鈕，分類快捷保留一個
        if (!pending) b.addAction(0, tr("記錯了"), AppNotices.openIntent(context, "txn/${t.id}", notifId(t.id) * 10 + 7))
        repo.frequentCategories(t.type, if (pending) 2 else 1, t.categoryId).forEachIndexed { i, c ->
            val pi = PendingIntent.getBroadcast(
                context, notifId(t.id) * 10 + i,
                Intent(context, TxnActionReceiver::class.java).setAction(ACTION_CATEGORY).putExtra(EXTRA_TXN, t.id).putExtra(EXTRA_CAT, c.id),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            b.addAction(0, tr(c.name), pi)
        }
        nm.notify(notifId(t.id), b.build())
    }

    /**
     * 被系統隱藏內容的通知：直接在通知上輸入金額（記成支出），或按「不是消費」刪掉這筆。
     * [retry]：上次輸入的金額看不懂，提示重新輸入。
     */
    fun notifyHidden(context: Context, t: com.enwei.ledgerly.data.TxnEntity, retry: Boolean) {
        if (!AppNotices.allowed(context, NoticeKind.RECORDED)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val app = t.merchant ?: ""
        val body = tr(if (retry) "看不懂剛剛的金額，可以再輸入一次" else "如果是消費，可以直接在這裡輸入金額")
        val b = AppNotices.builder(context, NoticeKind.RECORDED, notifId(t.id), app + tr("的通知內容被系統隱藏"), body, "pending")
            .setOnlyAlertOnce(retry)
        val amountIntent = PendingIntent.getBroadcast(
            context, notifId(t.id) * 10 + 8,
            Intent(context, TxnActionReceiver::class.java).setAction(ACTION_AMOUNT).putExtra(EXTRA_TXN, t.id),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        b.addAction(
            NotificationCompat.Action.Builder(0, tr("輸入金額"), amountIntent)
                .addRemoteInput(RemoteInput.Builder(KEY_AMOUNT).setLabel(tr("輸入金額")).build())
                .build(),
        )
        val notPay = PendingIntent.getBroadcast(
            context, notifId(t.id) * 10 + 6,
            Intent(context, TxnActionReceiver::class.java).setAction(ACTION_NOT_PAYMENT).putExtra(EXTRA_TXN, t.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        b.addAction(0, tr("不是消費"), notPay)
        nm.notify(notifId(t.id), b.build())
    }

    class TxnActionReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val id = intent.getLongExtra(EXTRA_TXN, 0)
            if (id <= 0) return
            val pending = goAsync()
            LedgerlyApp.instance.appScope.launch {
                try {
                    when (intent.action) {
                        ACTION_CATEGORY -> LedgerlyApp.repo.quickUpdateTxn(id, categoryId = intent.getLongExtra(EXTRA_CAT, 0).takeIf { it > 0 })
                        ACTION_NOTE -> {
                            val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_NOTE)?.toString()
                            LedgerlyApp.repo.quickUpdateTxn(id, note = text)
                        }
                        ACTION_NOT_PAYMENT -> {
                            LedgerlyApp.repo.deleteTxn(id)
                            cancelFor(context, id)
                            return@launch
                        }
                        ACTION_AMOUNT -> {
                            val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_AMOUNT)?.toString().orEmpty()
                            val amount = com.enwei.ledgerly.core.HiddenNotice.parseAmount(text)
                            if (amount == null) {
                                LedgerlyApp.repo.getTxn(id)?.let { notifyHidden(context, it, retry = true) }
                                return@launch
                            }
                            LedgerlyApp.repo.confirmHidden(id, amount)
                        }
                    }
                    // 已入帳的那筆：按了分類、說明或金額就算處理完，收起通知
                    // 待確認的：用同一則通知更新內容（還需要確認），不另外發一則
                    val t = LedgerlyApp.repo.getTxn(id)
                    if (t?.status == com.enwei.ledgerly.data.TxnStatus.PENDING) notifyRecorded(context, id, "", true, silent = true)
                    else cancelFor(context, id)
                } finally { pending.finish() }
            }
        }
    }
}
