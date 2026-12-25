package com.enwei.ledgerly.ui.components

import com.enwei.ledgerly.ui.components.sheetScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.core.Frequency
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.data.CategoryEntity
import com.enwei.ledgerly.data.RecurringEntity
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.data.deleteRecurring
import com.enwei.ledgerly.data.nextOccurrence
import com.enwei.ledgerly.data.runRecurring
import com.enwei.ledgerly.data.saveRecurring
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import androidx.compose.foundation.lazy.items
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.tr
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 房租、訂閱、薪水這類固定收支：每到日子自動記一筆（或先放待確認）。 */
@Composable
fun RecurringSheet(
    accounts: List<UiAccount>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val onAccent = if (ext.isDark) ext.brandForest else androidx.compose.ui.graphics.Color.White
    val repo = LedgerlyApp.repo
    val scope = rememberCoroutineScope()
    val list by remember { repo.db.recurring().observeAll() }.collectAsState(initial = emptyList())
    var adding by remember { mutableStateOf(false) }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .sheetScroll()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(tr("固定收支"), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp), color = colors.onSurface)
            Text(
                com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("每期到了日子自動記一筆", "Logged automatically each period", "毎回の期日に自動で記録"),
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
            )
            if (list.isNotEmpty()) {
                FrostedGlassCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                        list.forEachIndexed { i, r ->
                            if (i > 0) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = colors.onSurface, maxLines = 1)
                                    val next = repo.nextOccurrence(r)
                                    Text(
                                        (if (r.type == TxnType.INCOME) "+" else "−") + Money.withSymbol(r.amount, r.currency) + " · " +
                                            describe(r) + " · " + tr("下次") + " ${next.monthValue}/${next.dayOfMonth}",
                                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1,
                                    )
                                }
                                Switch(
                                    checked = r.enabled,
                                    onCheckedChange = { on -> scope.launch { repo.saveRecurring(r.copy(enabled = on)) } },
                                    colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = onAccent),
                                )
                                var askDelete by remember(r.id) { mutableStateOf(false) }
                                if (askDelete) ConfirmDeleteDialog(
                                    title = tr("刪除「") + r.name + tr("」？"),
                                    message = tr("之後不會再自動記這筆，已經記下的交易會保留。"),
                                    onConfirm = { scope.launch { repo.deleteRecurring(r.id) } },
                                    onDismiss = { askDelete = false },
                                )
                                IconButton(onClick = { askDelete = true }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = tr("刪除"), tint = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else if (!adding) {
                Text(tr("還沒有固定收支。"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }

            if (adding) {
                RecurringForm(accounts, categories, accent, onAccent, onCancel = { adding = false }) { r ->
                    scope.launch { repo.saveRecurring(r); repo.runRecurringSafe() }
                    adding = false
                }
            } else {
                OutlinedButton(
                    onClick = { adding = true },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                    Text("  " + tr("新增固定收支"), color = colors.onSurface)
                }
            }
        }
    }
}

private suspend fun com.enwei.ledgerly.data.Repository.runRecurringSafe() {
    runCatching { runRecurring() }
}

fun describe(r: RecurringEntity): String = when (r.frequency) {
    Frequency.MONTHLY -> (r.dayOfMonth ?: LocalDate.ofEpochDay(r.anchorDate).dayOfMonth).let { com.enwei.ledgerly.ui.bi("每月 $it 號", "Monthly on day $it") }
    Frequency.WEEKLY -> tr("每週") + com.enwei.ledgerly.core.Recurrence.weekdayName(LocalDate.ofEpochDay(r.anchorDate).dayOfWeek)
    Frequency.YEARLY -> LocalDate.ofEpochDay(r.anchorDate).let { tr("每年") + " ${it.monthValue}/${it.dayOfMonth}" }
    Frequency.DAILY -> tr("每天")
}

@Composable
private fun RecurringForm(
    accounts: List<UiAccount>,
    categories: List<CategoryEntity>,
    accent: androidx.compose.ui.graphics.Color,
    onAccent: androidx.compose.ui.graphics.Color,
    onCancel: () -> Unit,
    onSave: (RecurringEntity) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TxnType.EXPENSE) }
    var freq by remember { mutableStateOf(Frequency.MONTHLY) }
    var day by remember { mutableStateOf(LocalDate.now().dayOfMonth.toString()) }
    var accountId by remember { mutableStateOf(accounts.firstOrNull { !it.raw.archived }?.id) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var autoConfirm by remember { mutableStateOf(true) }
    val minor = amount.toDoubleOrNull()?.let { Money.toMinor(it) } ?: 0L
    val dayNum = day.toIntOrNull()?.coerceIn(1, 31)

    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
        Column(Modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PillRow(listOf(tr("支出") to TxnType.EXPENSE, tr("收入") to TxnType.INCOME), type) { type = it; categoryId = null }
            AccountFormField(label = tr("名稱"), value = name, onValueChange = { name = it }, placeholder = tr("房租、Netflix、薪水"), isDark = LedgerlyTheme.colors.isDark, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccountFormField(label = tr("金額"), value = amount, onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' } }, placeholder = "0",
                    isDark = LedgerlyTheme.colors.isDark, keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1f))
                if (freq == Frequency.MONTHLY) AccountFormField(label = tr("每月幾號"), value = day, onValueChange = { v -> day = v.filter(Char::isDigit).take(2) }, placeholder = "5",
                    isDark = LedgerlyTheme.colors.isDark, keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
            }
            PillRow(listOf(tr("每月") to Frequency.MONTHLY, tr("每週") to Frequency.WEEKLY, tr("每年") to Frequency.YEARLY), freq) { freq = it }
            Text(tr("帳戶"), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(accounts.filter { !it.raw.archived }, key = { it.id }) { a ->
                    GlassFilterPill(label = a.name, selected = accountId == a.id, onClick = { accountId = a.id })
                }
            }
            Text(tr("分類"), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            ScrollHintRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories.filter { !it.archived && it.kind == type && it.parentId == null }, key = { it.id }) { c ->
                    GlassFilterPill(label = c.name, selected = categoryId == c.id, onClick = { categoryId = c.id })
                }
            }
            PillRow(listOf(tr("自動入帳") to true, tr("先放待確認") to false), autoConfirm) { autoConfirm = it }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onCancel, shape = CircleShape, border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(46.dp)) { Text(tr("取消"), color = colors.onSurface) }
                Button(
                    onClick = {
                        val today = LocalDate.now()
                        // 起始日：今天之後第一個符合的日子，不會補記過去的
                        val anchor = if (freq == Frequency.MONTHLY && dayNum != null) {
                            val thisMonth = com.enwei.ledgerly.core.Recurrence.dayInMonth(java.time.YearMonth.from(today), dayNum)
                            if (thisMonth.isBefore(today)) com.enwei.ledgerly.core.Recurrence.dayInMonth(java.time.YearMonth.from(today).plusMonths(1), dayNum) else thisMonth
                        } else today
                        onSave(RecurringEntity(
                            name = name.trim(), type = type, amount = minor, accountId = accountId, categoryId = categoryId,
                            frequency = freq, dayOfMonth = if (freq == Frequency.MONTHLY) dayNum else null,
                            anchorDate = anchor.toEpochDay(), autoConfirm = autoConfirm,
                        ))
                    },
                    enabled = name.isNotBlank() && minor > 0 && accountId != null && (freq != Frequency.MONTHLY || dayNum != null),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.weight(1f).height(46.dp),
                ) { Text(tr("儲存"), fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun <T> PillRow(options: List<Pair<String, T>>, selected: T, onPick: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (label, v) ->
            GlassFilterPill(label = label, selected = selected == v, onClick = { onPick(v) }, centerText = true, modifier = Modifier.weight(1f))
        }
    }
}
