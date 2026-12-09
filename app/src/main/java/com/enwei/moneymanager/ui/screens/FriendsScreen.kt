package com.enwei.moneymanager.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.enwei.moneymanager.core.Money
import com.enwei.moneymanager.data.AccountType
import com.enwei.moneymanager.data.Friends
import com.enwei.moneymanager.data.TxnEntity
import com.enwei.moneymanager.net.Cloud
import com.enwei.moneymanager.ui.AppText
import com.enwei.moneymanager.ui.components.AppCard
import com.enwei.moneymanager.ui.components.BackTopBar
import com.enwei.moneymanager.ui.components.Text
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

/**
 * 好友與共用帳：登入、好友碼、加好友、好友綁定往來對象、確認好友傳來的共用帳。
 */
@Composable
fun FriendsScreen(nav: NavController) {
    com.enwei.moneymanager.ui.components.PageTour("friends", listOf(
        com.enwei.moneymanager.ui.components.Coach.Step(null, "共用帳", "和好友分帳時，由付錢或記帳的一方記一次；分帳裡的對象綁定好友後，對方會在這裡收到，確認後自動記入他的帳，不會重複記帳。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "好友碼", "把好友碼傳給對方，或輸入對方的好友碼送出邀請；對方接受後即成為好友。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "綁定往來對象", "每位好友綁定一個往來對象（例如「小明」）。分帳、收付款涉及這位對象時，就會同步給這位好友。"),
        com.enwei.moneymanager.ui.components.Coach.Step(null, "隱私", "雲端只保存共用的帳（日期、事由、總額、每人的部分），不包含你的帳戶、餘額與其他交易。App 在背景約每 15 分鐘檢查一次新的共用帳。"),
    ))
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val user by Cloud.user.collectAsStateWithLifecycle()
    val friends by Friends.friends.collectAsStateWithLifecycle()
    val inbox by Friends.inbox.collectAsStateWithLifecycle()
    val code by Friends.code.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var addMsg by remember { mutableStateOf<String?>(null) }
    // 依序執行（不丟掉載入中按下的操作）；訊息在結束載入後才顯示
    val queue = remember { kotlinx.coroutines.sync.Mutex() }
    fun act(block: suspend () -> Unit) {
        scope.launch {
            val err = queue.withLock {
                busy = true
                try { runCatching { block() }.exceptionOrNull() } finally { busy = false }
            }
            if (err != null) snack.showSnackbar(err.message ?: "發生錯誤")
        }
    }
    LaunchedEffect(user?.uid) {
        if (user != null) act { Friends.ensureProfile(); Friends.refresh(); Friends.markSeen() }
        com.enwei.moneymanager.notify.AppNotices.clearFor(ctx, "friends")
        // 停在這頁時每 10 秒更新：對方接受邀請、加你為好友或傳來共用帳，畫面會自己更新
        while (user != null) {
            kotlinx.coroutines.delay(10_000)
            runCatching { Friends.refresh() }
        }
    }
    Scaffold(
        topBar = {
            BackTopBar("好友與共用帳", { nav.popBackStack() }) {
                if (user != null) IconButton(onClick = { act { Friends.refresh() } }) { Icon(Icons.Filled.Refresh, "重新整理") }
            }
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when {
                !Cloud.configured -> Notice("此版本尚未設定雲端服務")
                !Cloud.canSignIn -> Notice("此版本的 Google 登入設定不完整，暫時無法登入；請更新至下一版。")
                user == null -> AppCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("和好友共用分帳", fontSize = AppText.section, fontWeight = FontWeight.SemiBold)
                        Text("一方記帳，另一方確認即可，雙方金額一致、不重複記帳。雲端只保存共用的帳。", fontSize = AppText.secondary,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { nav.navigate("account") }, modifier = Modifier.fillMaxWidth()) { Text("登入帳號") }
                    }
                }
                else -> {
                    ProfileCard(user!!.name, code, onRename = { n -> act { Friends.rename(n) } }, onShare = { c ->
                        ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(android.content.Intent.EXTRA_TEXT, "在帳理加我為好友，好友碼：$c"), null))
                    })
                    AddFriendCard(addMsg) { c -> addMsg = null; act { addMsg = runCatching { Friends.addByCode(c) }.getOrElse { e -> e.message ?: "發生錯誤" } } }
                    // 共用帳統一在「帳本 › 待確認」處理；這裡只提示並帶過去
                    if (inbox.isNotEmpty()) AppCard(Modifier.fillMaxWidth().clickable { nav.navigate("pending") }) {
                        Text("${inbox.size} 筆共用帳待確認 ›", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp))
                    }
                    FriendsCard(friends, nav, act = ::act)
                }
            }
        }
    }
}

@Composable
private fun Notice(text: String) = AppCard(Modifier.fillMaxWidth()) {
    Text(text, Modifier.padding(16.dp), fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ProfileCard(name: String, code: String?, onRename: (String) -> Unit, onShare: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("我的好友碼", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(code ?: "……", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 3.sp)
                }
                if (code != null) {
                    TextButton(onClick = { clip.setText(androidx.compose.ui.text.AnnotatedString(code)) }) { Text("複製") }
                    TextButton(onClick = { onShare(code) }) { Text("分享") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("顯示名稱：$name", Modifier.weight(1f), fontSize = AppText.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("修改", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { editing = true }.padding(4.dp))
            }
        }
    }
    if (editing) {
        var v by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("顯示名稱") },
            text = { OutlinedTextField(v, { v = it.take(20) }, singleLine = true) },
            confirmButton = { TextButton(onClick = { editing = false; onRename(v) }) { Text("儲存") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun AddFriendCard(msg: String?, onAdd: (String) -> Unit) {
    var v by remember { mutableStateOf("") }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(v, { v = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) }, Modifier.weight(1f),
                    singleLine = true, placeholder = { Text("輸入好友碼") })
                Button(onClick = { focus.clearFocus(); onAdd(v); v = "" }, enabled = v.length == 6) { Text("加好友") }
            }
            // 結果直接顯示在卡片內（鍵盤開著時，底部提示會被遮住）
            if (msg != null) Text(msg, fontSize = AppText.secondary, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun InboxCard(inbox: List<Friends.Share>, onDone: (String) -> Unit, act: (suspend () -> Unit) -> Unit) {
    val lk = rememberLookups()
    var pick by remember { mutableStateOf<Friends.Share?>(null) }
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("待確認的共用帳（${inbox.size}）", fontSize = AppText.section, fontWeight = FontWeight.SemiBold)
            inbox.forEach { s ->
                var cands by remember(s.id, s.version) { mutableStateOf<List<TxnEntity>>(emptyList()) }
                LaunchedEffect(s.id, s.version) { cands = runCatching { Friends.candidates(s) }.getOrDefault(emptyList()) }
                val linked = Friends.linkedTxn(s) != null
                val day = Instant.ofEpochMilli(s.date).atZone(ZoneId.systemDefault()).toLocalDate()
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row {
                        Text(s.title, Modifier.weight(1f), fontSize = AppText.body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${day.monthValue}/${day.dayOfMonth}", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(Friends.describe(s), fontSize = AppText.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (linked && !s.deleted) Text("對方修改了這筆", fontSize = AppText.label, color = MaterialTheme.colorScheme.primary)
                    // 可能已經自己記過：合併成同一筆（不會重複）
                    cands.forEach { c ->
                        val cd = Instant.ofEpochMilli(c.date).atZone(ZoneId.systemDefault()).toLocalDate()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("已記過？${cd.monthValue}/${cd.dayOfMonth} ${c.merchant.orEmpty()} ${Money.withSymbol(c.amount, c.currency)}", Modifier.weight(1f),
                                fontSize = AppText.label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("合併", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable {
                                act { Friends.apply(s, mergeInto = c.id); onDone("已合併") }
                            }.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                        if (s.deleted) {
                            TextButton(onClick = { act { Friends.skip(s) } }) { Text("保留我的") }
                            Button(onClick = { act { Friends.apply(s); onDone("已刪除") } }) { Text("刪除我的這筆") }
                        } else {
                            TextButton(onClick = { act { Friends.skip(s) } }) { Text("略過") }
                            Button(onClick = {
                                if (Friends.needsAccount(s)) pick = s
                                else act { Friends.apply(s); onDone(if (linked) "已更新" else "已加入") }
                            }) { Text(if (linked) "更新" else if (cands.isNotEmpty()) "仍然新增" else "加入") }
                        }
                    }
                }
            }
        }
    }
    // 我付款或還款：選自己的帳戶
    pick?.let { s ->
        val accounts = lk.accounts.filter { !it.archived && it.type != AccountType.LOAN && it.type != AccountType.BROKERAGE }
        AlertDialog(
            onDismissRequest = { pick = null },
            title = { Text(if (s.kind == "SETTLE") "從哪個帳戶" else "用哪個帳戶付的") },
            text = {
                LazyColumn {
                    items(accounts, key = { it.id }) { a ->
                        Text(a.name, Modifier.fillMaxWidth().clickable {
                            pick = null
                            act { Friends.apply(s, accountId = a.id); onDone("已加入") }
                        }.padding(vertical = 12.dp), fontSize = AppText.body)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pick = null }) { Text("取消") } },
        )
    }
}

@Composable
private fun FriendsCard(friends: List<Friends.Friend>, nav: NavController, act: (suspend () -> Unit) -> Unit) {
    val lk = rememberLookups()
    val balances by com.enwei.moneymanager.MoneyApp.repo.balances.collectAsStateWithLifecycle(emptyList())
    var version by remember { mutableStateOf(0) }
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("好友（${friends.count { it.accepted }}）", fontSize = AppText.section, fontWeight = FontWeight.SemiBold)
            if (friends.isEmpty()) Text("還沒有好友", fontSize = AppText.secondary, color = MaterialTheme.colorScheme.onSurfaceVariant)
            friends.forEach { f ->
                val person = remember(version, f.uid, friends) { Friends.personOf(f.uid) }
                val bal = balances.firstOrNull { it.account.id == person }?.balance ?: 0L
                // 點好友：打開對應的往來對象（和他之間的分帳、收付款與應收應付都在那裡）
                Row(Modifier.fillMaxWidth().clickable(enabled = f.accepted && person != null) { nav.navigate("acct/$person") }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(f.name, fontSize = AppText.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when {
                                !f.accepted && f.incoming -> "想加你為好友"
                                !f.accepted -> "等待對方接受"
                                else -> "往來對象：" + (lk.account(person)?.name ?: "建立中…")
                            },
                            fontSize = AppText.label, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        )
                    }
                    if (f.accepted && person != null) Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 4.dp)) {
                        Text(when { bal > 0 -> "應收"; bal < 0 -> "應付"; else -> "已結清" }, fontSize = AppText.label,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (bal != 0L) Text(Money.full(kotlin.math.abs(bal)), fontSize = AppText.body,
                            color = if (bal > 0) com.enwei.moneymanager.ui.IncomeColor else com.enwei.moneymanager.ui.ExpenseColor)
                    }
                    when {
                        !f.accepted && f.incoming -> {
                            TextButton(onClick = { act { Friends.remove(f) } }) { Text("拒絕") }
                            Button(onClick = { act { Friends.accept(f) } }) { Text("接受") }
                        }
                        !f.accepted -> TextButton(onClick = { act { Friends.remove(f) } }) { Text("取消邀請") }
                        else -> {
                            var menu by remember { mutableStateOf(false) }
                            androidx.compose.foundation.layout.Box {
                                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "更多") }
                                DropdownMenu(menu, { menu = false }) {
                                    // 改對應到另一位往來對象（例如原本就用暱稱記帳的人）
                                    lk.accounts.filter { it.type == AccountType.LOAN && !it.archived && it.id != person }.forEach { p ->
                                        DropdownMenuItem(text = { Text("改為「${p.name}」") }, onClick = { menu = false; Friends.link(p.id, f.uid); version++ })
                                    }
                                    DropdownMenuItem(text = { Text("刪除好友", color = MaterialTheme.colorScheme.error) }, onClick = {
                                        menu = false; act { Friends.remove(f) }
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
