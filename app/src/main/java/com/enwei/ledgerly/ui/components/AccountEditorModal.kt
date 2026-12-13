package com.enwei.ledgerly.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.ui.AddAccountRequest
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlin.math.roundToLong

@Composable
fun AccountEditorModal(
    state: LedgerlyUiState,
    initialAccount: UiAccount? = null,
    onDismiss: () -> Unit,
    onAddAccount: (AddAccountRequest) -> Unit,
    onUpdateAccount: (entity: AccountEntity, isDefault: Boolean) -> Unit,
    onDeleteAccount: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val isZh = strings.locale == AppLocale.ZH_TW_TWD
    val editing = initialAccount?.raw
    val isEditMode = editing != null

    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f

    val initialInitMajor = editing?.initialBalance?.let { Money.toDouble(it) } ?: 0.0
    var selectedType by remember(editing?.id) { mutableStateOf(editing?.type ?: AccountType.BANK) }
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var balanceStr by remember(editing?.id) {
        mutableStateOf(
            if (editing == null) ""
            else {
                val displayVal = if (editing.type == AccountType.CREDIT_CARD && initialInitMajor < 0.0) -initialInitMajor else kotlin.math.abs(initialInitMajor)
                if (displayVal == 0.0) "0" else displayVal.roundToLong().toString()
            },
        )
    }
    var currencyCode by remember(editing?.id) { mutableStateOf(editing?.currency ?: state.settings.baseCurrency) }
    var cardLast4 by remember(editing?.id) { mutableStateOf(editing?.cardLast4 ?: "") }
    var creditLimitStr by remember(editing?.id) {
        mutableStateOf(
            editing?.creditLimit?.takeIf { it > 0L }?.let { Money.toDouble(it).roundToLong().toString() } ?: "",
        )
    }
    var statementDayStr by remember(editing?.id) { mutableStateOf(editing?.statementDay?.toString() ?: "") }
    var dueDayStr by remember(editing?.id) { mutableStateOf(editing?.dueDay?.toString() ?: "") }
    var autopayEnabled by remember(editing?.id) { mutableStateOf(editing?.autopayFromId != null) }
    var autopayAccountId by remember(editing?.id, state.cashAndBankAccounts) {
        mutableStateOf(
            editing?.autopayFromId
                ?: state.cashAndBankAccounts.firstOrNull { it.raw.type == AccountType.BANK }?.id
                ?: state.cashAndBankAccounts.firstOrNull()?.id,
        )
    }
    var linkedBankId by remember(editing?.id, state.cashAndBankAccounts) {
        mutableStateOf(
            editing?.linkedAccountId
                ?: state.cashAndBankAccounts.firstOrNull { it.raw.type == AccountType.BANK }?.id,
        )
    }
    var feeDiscountStr by remember(editing?.id) {
        mutableStateOf(editing?.feeDiscount?.let { it.toString() } ?: "")
    }
    var loanOwedToYou by remember(editing?.id) {
        mutableStateOf(editing == null || editing.initialBalance >= 0L)
    }
    var description by remember(editing?.id) { mutableStateOf(editing?.description ?: "") }
    var isDefault by remember(editing?.id, state.defaultAccountName) {
        mutableStateOf(initialAccount != null && initialAccount.name == state.defaultAccountName)
    }
    var expandTypePicker by remember(editing?.id) { mutableStateOf(!isEditMode) }
    var confirmDelete by remember { mutableStateOf(false) }

    val typeOptions = remember(isZh) {
        listOf(
            AccountType.BANK to if (isZh) "銀行帳戶" else "Bank",
            AccountType.CASH to if (isZh) "現金" else "Cash",
            AccountType.CREDIT_CARD to if (isZh) "信用卡" else "Card",
            AccountType.EWALLET to if (isZh) "電子支付" else "E-Pay",
            AccountType.TRANSIT_CARD to if (isZh) "電子票證" else "Transit",
            AccountType.BROKERAGE to if (isZh) "證券交割" else "Brokerage",
            AccountType.LOAN to if (isZh) "借貸" else "Loan",
            AccountType.OTHER to if (isZh) "自訂義" else "Custom",
        )
    }

    GlassModalSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEditMode) (if (isZh) "編輯帳戶資訊" else "Edit Account") else strings.addAccount,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                if (isEditMode) {
                    Surface(
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.65.dp, colors.outline.copy(alpha = if (ext.isDark) 0.20f else 0.24f)),
                        modifier = Modifier.pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = HapticStyle.NONE,
                            onClick = { expandTypePicker = !expandTypePicker },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = typeOptions.firstOrNull { it.first == selectedType }?.second ?: selectedType.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accentPrimary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = typeOptions.firstOrNull { it.first == selectedType }?.second ?: selectedType.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentPrimary,
                    )
                }
            }

            AnimatedVisibility(visible = expandTypePicker) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    typeOptions.chunked(4).forEach { rowTypes ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowTypes.forEach { (type, label) ->
                                val active = selectedType == type
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .pressableScale(
                                            pressedScale = 0.94f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.NONE,
                                            onClick = { selectedType = type },
                                        ),
                                    shape = CircleShape,
                                    color = if (active) accentPrimary else glassPillTint,
                                    border = if (active) null else BorderStroke(0.6.dp, colors.outline.copy(alpha = if (ext.isDark) 0.20f else 0.24f)),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) accentOnPrimary else colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            val formScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalEdgeFeather(
                        topFade = 18.dp,
                        bottomFade = 44.dp,
                        fadeTop = formScroll.canScrollBackward,
                        fadeBottom = formScroll.canScrollForward,
                    )
                    .verticalScroll(formScroll),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccountSectionLabel(
                    title = if (isZh) "基本資訊" else "Basic Info",
                    accentColor = accentPrimary,
                )
                AccountFormField(
                    label = if (isZh) "帳戶名稱" else "Account Name",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = if (isZh) "輸入帳戶名稱" else "Enter account name",
                    isDark = ext.isDark,
                )

                AnimatedContent(
                    targetState = selectedType,
                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                    label = "account_editor_fields",
                ) { curType ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (curType) {
                            AccountType.CREDIT_CARD -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = if (isZh) "期初欠款 ($currencyCode)" else "Initial Debt ($currencyCode)",
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    AccountFormField(
                                        label = if (isZh) "末四碼" else "Last 4",
                                        value = cardLast4,
                                        onValueChange = { v -> cardLast4 = v.filter { it.isDigit() }.take(4) },
                                        placeholder = "1234",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.30f else 0.38f),
                                )
                                AccountSectionLabel(
                                    title = if (isZh) "額度與帳期" else "Credit Limit & Cycle",
                                    accentColor = accentPrimary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = if (isZh) "信用額度" else "Credit Limit",
                                        value = creditLimitStr,
                                        onValueChange = { creditLimitStr = it },
                                        placeholder = "150000",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    AccountFormField(
                                        label = if (isZh) "結帳日" else "Stmt Day",
                                        value = statementDayStr,
                                        onValueChange = { v -> statementDayStr = v.filter { it.isDigit() }.take(2) },
                                        placeholder = "15",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.85f),
                                    )
                                    AccountFormField(
                                        label = if (isZh) "繳款日" else "Due Day",
                                        value = dueDayStr,
                                        onValueChange = { v -> dueDayStr = v.filter { it.isDigit() }.take(2) },
                                        placeholder = "2",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.85f),
                                    )
                                }
                                val autopayOptions = remember(state.cashAndBankAccounts, editing?.id) {
                                    state.cashAndBankAccounts.filter { it.id != editing?.id }
                                }
                                if (autopayOptions.isNotEmpty()) {
                                    HorizontalDivider(
                                        thickness = 0.6.dp,
                                        color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.30f else 0.38f),
                                    )
                                    AccountSectionLabel(
                                        title = if (isZh) "自動扣繳" else "Auto-Pay",
                                        accentColor = accentPrimary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (isZh) "週期自動扣繳" else "Auto-Pay Billing",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurface,
                                        )
                                        Switch(checked = autopayEnabled, onCheckedChange = { autopayEnabled = it })
                                    }
                                    if (autopayEnabled) {
                                        val apListState = rememberLazyListState()
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = if (isZh) "扣款來源帳戶" else "Autopay Source Account",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            LazyRow(
                                                state = apListState,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalEdgeFeather(rightFade = 24.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                items(autopayOptions, key = { "ed_ap_${it.id}" }) { acc ->
                                                    val picked = autopayAccountId == acc.id
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (picked) accentPrimary else colors.surfaceContainerHigh,
                                                        modifier = Modifier.pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.NONE,
                                                            onClick = { autopayAccountId = acc.id },
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = acc.name,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (picked) accentOnPrimary else colors.onSurface,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AccountType.BANK, AccountType.BROKERAGE -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = if (isZh) "期初餘額 ($currencyCode)" else "Initial Balance ($currencyCode)",
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                    AccountFormField(
                                        label = if (isZh) "帳號末四碼" else "Last 4",
                                        value = cardLast4,
                                        onValueChange = { v -> cardLast4 = v.filter { it.isDigit() }.take(4) },
                                        placeholder = "5678",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (curType == AccountType.BROKERAGE) {
                                    HorizontalDivider(
                                        thickness = 0.6.dp,
                                        color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.30f else 0.38f),
                                    )
                                    AccountSectionLabel(
                                        title = if (isZh) "證券費率" else "Brokerage Fee",
                                        accentColor = accentPrimary,
                                    )
                                    AccountFormField(
                                        label = if (isZh) "手續費折數（如 0.28）" else "Fee Discount",
                                        value = feeDiscountStr,
                                        onValueChange = { feeDiscountStr = it },
                                        placeholder = "0.28",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Decimal,
                                    )
                                }
                            }

                            AccountType.EWALLET, AccountType.TRANSIT_CARD -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = if (isZh) "期初儲值餘額 ($currencyCode)" else "Initial Balance",
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                    AccountFormField(
                                        label = if (isZh) "卡號末四碼" else "Last 4",
                                        value = cardLast4,
                                        onValueChange = { v -> cardLast4 = v.filter { it.isDigit() }.take(4) },
                                        placeholder = "0000",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            AccountType.LOAN -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        true to if (isZh) "別人欠我" else "Owed to Me",
                                        false to if (isZh) "我欠別人" else "I Owe",
                                    ).forEach { (isLend, lbl) ->
                                        val picked = loanOwedToYou == isLend
                                        Surface(
                                            shape = CircleShape,
                                            color = if (picked) accentPrimary else glassPillTint,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp)
                                                .pressableScale(
                                                    pressedScale = 0.95f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.NONE,
                                                    onClick = { loanOwedToYou = isLend },
                                                ),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = lbl,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (picked) accentOnPrimary else colors.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                                AccountFormField(
                                    label = if (isZh) "期初金額 ($currencyCode)" else "Amount ($currencyCode)",
                                    value = balanceStr,
                                    onValueChange = { balanceStr = it },
                                    placeholder = "0",
                                    isDark = ext.isDark,
                                    keyboardType = KeyboardType.Number,
                                )
                            }

                            AccountType.CASH, AccountType.OTHER -> {
                                AccountFormField(
                                    label = if (isZh) "期初金額 ($currencyCode)" else "Initial Amount ($currencyCode)",
                                    value = balanceStr,
                                    onValueChange = { balanceStr = it },
                                    placeholder = "0",
                                    isDark = ext.isDark,
                                    keyboardType = KeyboardType.Number,
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.30f else 0.38f),
                        )
                        AccountSectionLabel(
                            title = if (isZh) "補充說明與設定" else "Notes & Preferences",
                            accentColor = accentPrimary,
                        )
                        AccountFormField(
                            label = if (isZh) "說明 / 銀行與備註" else "Description / Notes",
                            value = description,
                            onValueChange = { description = it },
                            placeholder = if (isZh) "選填" else "Optional",
                            isDark = ext.isDark,
                        )

                        if (isEditMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isZh) "設為預設扣款帳戶" else "Set as Default Account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                            }
                            if (state.accounts.size > 1) {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.35f else 0.45f),
                                )
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    TextButton(
                                        onClick = {
                                            haptics.warning()
                                            confirmDelete = true
                                        },
                                    ) {
                                        Text(
                                            text = if (isZh) "刪除此帳戶" else "Delete Account",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.error.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        haptics.confirm()
                        val bal = balanceStr.toDoubleOrNull() ?: 0.0
                        val minor = Money.toMinor(bal)
                        val finalInit = when (selectedType) {
                            AccountType.CREDIT_CARD -> if (minor > 0) -minor else minor
                            AccountType.LOAN -> if (loanOwedToYou) kotlin.math.abs(minor) else -kotlin.math.abs(minor)
                            else -> minor
                        }
                        if (editing != null) {
                            val updated = editing.copy(
                                name = name.trim(),
                                type = selectedType,
                                currency = currencyCode,
                                initialBalance = finalInit,
                                creditLimit = Money.toMinor((creditLimitStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)),
                                cardLast4 = cardLast4.filter { it.isDigit() }.take(4).ifBlank { null },
                                statementDay = statementDayStr.toIntOrNull()?.takeIf { it in 1..31 },
                                dueDay = dueDayStr.toIntOrNull()?.takeIf { it in 1..31 },
                                autopayFromId = if (autopayEnabled) autopayAccountId else null,
                                autopayDay = if (autopayEnabled) dueDayStr.toIntOrNull()?.takeIf { it in 1..31 } else null,
                                linkedAccountId = linkedBankId,
                                feeDiscount = feeDiscountStr.toDoubleOrNull()?.takeIf { it > 0.0 },
                                description = description.trim().ifBlank { null },
                            )
                            onUpdateAccount(updated, isDefault)
                        } else {
                            onAddAccount(
                                AddAccountRequest(
                                    name = name.trim(),
                                    accountType = selectedType,
                                    balanceTwd = bal,
                                    currency = currencyCode,
                                    description = description.trim(),
                                    cardLast4 = cardLast4.trim(),
                                    creditLimitTwd = creditLimitStr.toDoubleOrNull() ?: 0.0,
                                    statementDay = statementDayStr.toIntOrNull(),
                                    dueDay = dueDayStr.toIntOrNull(),
                                    autopayEnabled = autopayEnabled,
                                    autopayFromId = autopayAccountId,
                                    linkedAccountId = linkedBankId,
                                    feeDiscount = feeDiscountStr.toDoubleOrNull(),
                                    loanOwedToYou = loanOwedToYou,
                                ),
                            )
                        }
                        onDismiss()
                    } else {
                        haptics.warning()
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentPrimary,
                    contentColor = accentOnPrimary,
                ),
            ) {
                Text(
                    text = if (isEditMode) strings.saveLabel else strings.addAccount,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (confirmDelete && editing != null) {
        GlassAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isZh) "刪除帳戶" else "Delete Account") },
            text = {
                Text(
                    text = if (isZh) "確定要刪除「${editing.name}」嗎？歷史交易將保留並解除帳戶連結。"
                    else "Delete \"${editing.name}\"? Transactions will be kept unlinked.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.rigidImpact()
                        onDeleteAccount(editing.id)
                        confirmDelete = false
                        onDismiss()
                    },
                ) {
                    Text(if (isZh) "確認刪除" else "Delete", color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(strings.dismiss) }
            },
        )
    }
}

@Composable
private fun AccountSectionLabel(
    title: String,
    accentColor: Color,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = accentColor,
    )
}

@Composable
private fun AccountFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val focusColor = if (isDark) ext.brandLime else ext.brandForest
    val fillTint = if (isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerLow.copy(alpha = 0.84f)
    val rimColor = if (isDark) Color.White.copy(alpha = 0.16f) else colors.outline.copy(alpha = 0.22f)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fillTint)
                .border(0.7.dp, rimColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(focusColor),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
