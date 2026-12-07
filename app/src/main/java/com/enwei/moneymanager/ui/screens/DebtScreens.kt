package com.enwei.moneymanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.core.Money
import com.enwei.moneymanager.data.AccountType
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.ExpenseColor
import com.enwei.moneymanager.ui.IncomeColor
import com.enwei.moneymanager.ui.components.BackTopBar
import com.enwei.moneymanager.ui.components.EmptyHint
import com.enwei.moneymanager.ui.components.Text
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 往來：借貸與代墊都依「人」整理。每個人一列（對方欠我／我欠對方與金額），
 * 可記代墊、記他幫我付、收回或還款；收付款是轉帳，不會多算收入或支出。
 */
@Composable
fun DebtsScreen(nav: NavController) {
    // 第一次打開這頁：介紹往來
    com.enwei.moneymanager.ui.components.PageTour("debts", listOf(
        com.enwei.moneymanager.ui.components.Coach.Step(null, "往來對象", "每位對象一列：藍色為應收，紅色為應付。還款與借款不計入收入或支出，僅記錄應收、應付。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "分帳", "記支出時在最下方點選一起分攤的人，選付款人與分法（平均、份數或指定金額）；最下方一行顯示你的支出與應收、應付金額。收回欠款不計入收入。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "好友", "右上角的好友圖示：加好友並綁定往來對象後，分帳與結清會同步給對方確認，雙方不必各記一次。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "還款與借款", "點選對象進入對象頁，按「收款」或「付款」；系統依目前的應收、應付自動判定為還款或借款。還款與借款不計入收入或支出。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "結清", "欠款歸零就顯示「已結清」。點對象可看每一筆往來，也能設定分期、利息、到期日。"),
    ))
    val lk = rememberLookups()
    val balances by repo.balances.collectAsStateWithLifecycle(emptyList())
    val all by repo.transactions.collectAsStateWithLifecycle(emptyList())
    val st by repo.settings.flow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var showSettled by remember { mutableStateOf(false) }
    val people = balances.filter { it.account.type == AccountType.LOAN && !it.account.archived }
    val open = people.filter { it.balance != 0L }.sortedByDescending { kotlin.math.abs(lk.fx.convert(it.balance, it.account.currency)) }
    val settled = people.filter { it.balance == 0L }.sortedBy { it.account.name }
    val owedToMe = open.filter { it.balance > 0 }.sumOf { lk.fx.convert(it.balance, it.account.currency) }
    val iOwe = -open.filter { it.balance < 0 }.sumOf { lk.fx.convert(it.balance, it.account.currency) }
    // 每個人最近一次往來的日期
    val lastMove = remember(all) {
        all.flatMap { t -> listOfNotNull(t.accountId, t.toAccountId).map { it to t.date } }.groupBy({ it.first }, { it.second }).mapValues { it.value.max() }
    }

    Scaffold(topBar = {
        BackTopBar("往來", { nav.popBackStack() }) {
            // 好友與共用帳：有待確認的共用帳時加紅點
            val inbox by com.enwei.moneymanager.data.Friends.inbox.collectAsStateWithLifecycle()
            if (com.enwei.moneymanager.net.Cloud.configured) com.enwei.moneymanager.ui.components.BadgedIconButton({ nav.navigate("friends") }, inbox.size, "好友與共用帳") {
                Icon(Icons.Filled.Group, "好友與共用帳")
            }
            IconButton(onClick = { adding = true }) { Icon(Icons.Filled.PersonAdd, "新增對象") }
        }
    }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            item {
                SummaryBarCustom(listOf(
                    "應收合計" to (Money.full(owedToMe) to IncomeColor),
                    "應付合計" to (Money.full(iOwe) to ExpenseColor),
                    "淨額" to (Money.full(owedToMe - iOwe) to MaterialTheme.colorScheme.onSurface),
                ))
                com.enwei.moneymanager.ui.components.LineDivider()
            }
            if (people.isEmpty()) item {
                EmptyHint("目前沒有往來對象。可於記帳時使用「往來」，或點選右上角新增")
            }
            items(open, key = { "p${it.account.id}" }) { b -> PersonRow(nav, b.account, b.balance, st.loans[b.account.id], lastMove[b.account.id]) }
            if (settled.isNotEmpty()) item {
                com.enwei.moneymanager.ui.components.CardMore((if (showSettled) "收起" else "已結清") + "（${settled.size}）", open = showSettled, modifier = Modifier.padding(horizontal = 16.dp)) { showSettled = !showSettled }
            }
            if (showSettled) items(settled, key = { "s${it.account.id}" }) { b -> PersonRow(nav, b.account, 0, st.loans[b.account.id], lastMove[b.account.id]) }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("新增往來對象") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("名字") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch { val id = repo.debtPerson(name); adding = false; nav.navigate("acct/$id") }
                }) { Text("新增") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun PersonRow(nav: NavController, a: com.enwei.moneymanager.data.AccountEntity, balance: Long, info: com.enwei.moneymanager.data.LoanInfo?, last: Long?) {
    val due = info?.dueDay?.let(LocalDate::ofEpochDay)
    val sub = listOfNotNull(
        when { balance > 0 -> "應收"; balance < 0 -> "應付"; else -> "已結清" },
        info?.installment?.takeIf { it > 0 && balance != 0L }?.let { "每月 ${Money.withSymbol(it, a.currency)}" },
        due?.takeIf { balance != 0L }?.let { if (it.isBefore(LocalDate.now())) "已逾期" else "${it.monthValue}/${it.dayOfMonth} 到期" },
        last?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }?.let { "最近 ${it.monthValue}/${it.dayOfMonth}" },
    ).joinToString(" · ")
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).clickable { nav.navigate("acct/${a.id}") }
            .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(info?.counterparty?.ifBlank { null } ?: a.name, fontSize = AppText.body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, fontSize = AppText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(Money.withSymbol(kotlin.math.abs(balance), a.currency), fontSize = AppText.body,
            color = if (balance > 0) IncomeColor else if (balance < 0) ExpenseColor else MaterialTheme.colorScheme.onSurfaceVariant)
        // 收付款、記分帳、對帳單都在對象頁（點這一列進入），列表不重複放操作
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    com.enwei.moneymanager.ui.components.LineDivider()
}
