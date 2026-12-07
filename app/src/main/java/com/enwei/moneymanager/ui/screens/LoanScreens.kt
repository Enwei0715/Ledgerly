package com.enwei.moneymanager.ui.screens

import com.enwei.moneymanager.ui.components.blockSurface
import com.enwei.moneymanager.ui.AppText

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.core.Money
import com.enwei.moneymanager.data.AccountEntity
import com.enwei.moneymanager.data.AccountType
import com.enwei.moneymanager.data.Repository
import com.enwei.moneymanager.ui.components.DateField
import com.enwei.moneymanager.ui.components.DropdownField
import com.enwei.moneymanager.ui.components.NumberField
import com.enwei.moneymanager.ui.components.Text
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 往來對象明細上方：目前誰欠誰、借貸細節（有設定時），以及這個人的所有操作（只放在這裡，不在別處重複）：
 * 對方付錢給我／我付錢給對方（還款、借款依目前欠款自動判斷，預設金額＝全部結清）、記一筆分帳、傳對帳單給對方。
 */
@Composable
fun LoanCard(acc: AccountEntity, balance: Long, lk: Lookups, nav: NavController) {
    com.enwei.moneymanager.ui.components.PageTour("loancard2", listOf(
        com.enwei.moneymanager.ui.components.Coach.Step(null, "收付款", "收款與付款皆由這兩個按鈕記錄：系統依目前的應收、應付自動判定為還款或借款；金額預設為全部結清，可修改。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "記一筆分帳", "共同消費、代墊或由對方付款：開啟記帳頁並選定此對象，再選擇付款人與分攤方式。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "傳對帳單", "把最近的往來與目前合計整理成文字，可貼到聊天軟體與對方核對。"),
    ))
    val settings by repo.settings.flow.collectAsStateWithLifecycle()
    val info = settings.loans[acc.id]
    // 0 不顯示、1 對方付錢給我、2 我付錢給對方
    var dialog by remember { mutableStateOf(0) }
    val gray = MaterialTheme.colorScheme.onSurfaceVariant
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val txns by repo.transactions.collectAsStateWithLifecycle(emptyList())
    val who = info?.counterparty?.ifBlank { null } ?: acc.name
    val l = Repository.LoanStatus(acc, info ?: com.enwei.moneymanager.data.LoanInfo(counterparty = who), balance)
    val owedToMe = balance > 0
    // 有設定借貸細節（本金、分期、利息、到期日）才顯示那一塊
    val hasLoan = info != null && (info.principal > 0 || info.installment != null || info.annualRate > 0 || l.dueDate != null)
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (l.outstanding == 0L) "目前沒有欠款" else if (owedToMe) "應收 $who" else "應付 $who", fontSize = AppText.secondary, color = gray,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(Money.withSymbol(l.outstanding, acc.currency), fontSize = AppText.display)
            }
            Surface(
                color = if (l.outstanding == 0L) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    if (l.outstanding == 0L) "已結清" else if (owedToMe) "待收回" else "待償還",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = if (l.outstanding == 0L) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = AppText.secondary,
                )
            }
        }
        if (hasLoan) {
            val verb = if (owedToMe) "收回" else "還款"
            if (info!!.principal > 0) Column(
                Modifier.fillMaxWidth().blockSurface(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("本金進度", Modifier.weight(1f), maxLines = 1, fontSize = AppText.secondary, color = gray)
                    Text("${(l.progress * 100).toInt()}%", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.primary)
                }
                LinearProgressIndicator(progress = { l.progress }, modifier = Modifier.fillMaxWidth())
                LoanDetailLine("本金", Money.withSymbol(info.principal, acc.currency))
                LoanDetailLine("已$verb", Money.withSymbol(l.repaid, acc.currency))
            }
            Column(
                Modifier.fillMaxWidth().blockSurface(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LoanDetailLine("開始日", LocalDate.ofEpochDay(info.startDay).toString())
                LoanDetailLine(
                    "到期日",
                    l.dueDate?.let { due ->
                        val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), due)
                        if (l.overdue) "逾期 ${-daysLeft} 天 · $due" else "$due · 剩餘 $daysLeft 天"
                    } ?: "未設定",
                    alert = l.overdue,
                )
                info.installment?.let { amount ->
                    LoanDetailLine("每月$verb", "${Money.withSymbol(amount, acc.currency)} · ${info.payDay?.let { "每月 $it 日" } ?: "未設定日期"}")
                    l.nextPay?.let { LoanDetailLine("下次收付", "${it.monthValue}/${it.dayOfMonth}") }
                    l.periodsLeft?.let { LoanDetailLine("預估期數", "$it 期") }
                }
                if (info.annualRate > 0) {
                    LoanDetailLine("年利率", "${info.annualRate}%")
                    LoanDetailLine("每月利息估算", Money.withSymbol(l.monthlyInterest, acc.currency))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // 只分錢的方向；是還款還是借款，依目前欠款自動判斷
            androidx.compose.material3.Button(modifier = Modifier.weight(1f), onClick = { dialog = 1 }) { Text("收款", maxLines = 1) }
            androidx.compose.material3.Button(modifier = Modifier.weight(1f), onClick = { dialog = 2 }) { Text("付款", maxLines = 1) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), onClick = { nav.navigate("txn/0?type=EXPENSE&split=${acc.id}") }) { Text("記一筆分帳", maxLines = 1) }
            OutlinedButton(modifier = Modifier.weight(1f), onClick = {
                val text = debtStatement(who, acc, balance, txns)
                ctx.startActivity(android.content.Intent.createChooser(
                    android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text), null))
            }) { Text("傳對帳單", maxLines = 1) }
        }
        if (!hasLoan) Text("設定分期、利息、到期日", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { nav.navigate("account/${acc.id}") }.padding(vertical = 2.dp))
        if (dialog != 0) LoanMoveDialog(acc, l, incoming = dialog == 1, lk = lk) { dialog = 0 }
    }
    com.enwei.moneymanager.ui.components.LineDivider()
}

@Composable
private fun LoanDetailLine(label: String, value: String, alert: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text(label, Modifier.width(88.dp), fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            modifier = Modifier.weight(1f),
            fontSize = AppText.secondary,
            color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun LoanMoveDialog(acc: AccountEntity, l: Repository.LoanStatus, incoming: Boolean, lk: Lookups, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val info = l.info
    val accounts = lk.accounts.filter { !it.archived && it.type != AccountType.LOAN && it.type != AccountType.BROKERAGE }
    // 先用借貸設定的帳戶，其次是上次在這裡選的帳戶
    var other by remember {
        mutableStateOf(info.payAccountId?.let { lk.account(it) }
            ?: repo.settings.value.lastPicks["loan.account"]?.let { n -> accounts.firstOrNull { it.name == n } } ?: accounts.firstOrNull())
    }
    val who = info.counterparty.ifBlank { acc.name }
    // 這筆會把欠款結清（收回或還款）：對方欠你時對方給你錢、你欠對方時你給對方錢
    val repay = l.outstanding > 0 && (incoming == (l.balance > 0))
    // 預設全部結清（有設定分期時預設一期）
    val suggested = if (repay) minOf(info.installment ?: l.outstanding, l.outstanding) else 0L
    var amount by remember { mutableStateOf(if (suggested > 0) Money.fromMinor(suggested).stripTrailingZeros().toPlainString() else "") }
    var interest by remember { mutableStateOf(if (repay && l.monthlyInterest > 0) Money.fromMinor(l.monthlyInterest).stripTrailingZeros().toPlainString() else "") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    val title = when {
        incoming && repay -> "收回 $who 欠款"
        incoming -> "向 $who 借入"
        repay -> "償還 $who 欠款"
        else -> "借出予 $who"
    }
    val amt = Money.parseMinor(amount)?.let { kotlin.math.abs(it) } ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(amount, { amount = it }, "金額")
                if (repay && amt != l.outstanding) Text("全部結清 ${Money.withSymbol(l.outstanding, acc.currency)}", fontSize = AppText.secondary,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { amount = Money.fromMinor(l.outstanding).stripTrailingZeros().toPlainString() })
                if (repay && info.annualRate > 0) NumberField(interest, { interest = it }, "其中利息（另記為利息${if (incoming) "收入" else "支出"}）")
                DropdownField(if (incoming) "存入哪個帳戶" else "從哪個帳戶付", accounts, other, { it.name }, { other = it }, memoryKey = "loan.account")
                DateField(date, { date = it })
                if (repay && amt > l.outstanding) Text("超過尚欠金額 ${Money.withSymbol(l.outstanding, acc.currency)}", color = MaterialTheme.colorScheme.error, fontSize = AppText.secondary)
            }
        },
        confirmButton = {
            TextButton(enabled = amt > 0 && other != null, onClick = {
                val o = other ?: return@TextButton
                scope.launch {
                    repo.recordDebtMove(acc.id, o.id, amt, Money.parseMinor(interest)?.let { kotlin.math.abs(it) } ?: 0L, date, incoming)
                    onDismiss()
                }
            }) { Text("記下") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}


/**
 * 給對方看的對帳單（以「我」的角度）：最近幾筆往來＋目前合計。
 * ＋＝對方欠我增加（我付、我借他），－＝對方欠我減少或我欠他增加（他付、他還我）。
 */
internal fun debtStatement(who: String, acc: AccountEntity, balance: Long, txns: List<com.enwei.moneymanager.data.TxnEntity>): String {
    val mine = txns.filter { (it.accountId == acc.id || it.toAccountId == acc.id) && it.status != com.enwei.moneymanager.data.TxnStatus.PENDING }
        .sortedBy { it.date }.takeLast(15)
    val fmt = java.time.format.DateTimeFormatter.ofPattern("M/d")
    return buildString {
        appendLine("【對帳】與 $who")
        mine.forEach { t ->
            val sign = if (t.toAccountId == acc.id) "＋" else "－"
            val amt = if (t.toAccountId == acc.id) (t.toAmount ?: t.amount) else t.amount
            val day = java.time.Instant.ofEpochMilli(t.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(fmt)
            val what = (t.merchant ?: com.enwei.moneymanager.data.stripSplitNote(t.note))?.trim()?.ifBlank { null } ?: if (sign == "＋") "本人付款" else "您付款"
            appendLine("$day $what $sign${Money.withSymbol(amt, acc.currency)}")
        }
        if (mine.isNotEmpty()) appendLine("（＋＝您的應付增加，－＝您的應付減少）")
        append(when {
            balance > 0 -> "目前合計：您尚欠 ${Money.withSymbol(balance, acc.currency)}"
            balance < 0 -> "目前合計：本人尚欠您 ${Money.withSymbol(-balance, acc.currency)}"
            else -> "目前已結清"
        })
    }
}
