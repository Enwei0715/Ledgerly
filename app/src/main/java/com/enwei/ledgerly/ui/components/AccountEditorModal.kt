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
import kotlinx.coroutines.launch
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
    /** 功能導覽帶進來時，顯示在視窗最上方的說明 */
    topHint: (@Composable () -> Unit)? = null,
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
    var dueAutoFilled by remember(editing?.id) { mutableStateOf(false) }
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
            AccountType.BANK to strings.tr("銀行帳戶", "Bank", "銀行口座"),
            AccountType.CASH to strings.tr("現金", "Cash", "現金"),
            AccountType.CREDIT_CARD to strings.tr("信用卡", "Card", "カード"),
            AccountType.EWALLET to strings.tr("電子支付", "E-Pay", "電子マネー"),
            AccountType.TRANSIT_CARD to strings.tr("電子票證", "Transit", "交通系IC"),
            AccountType.BROKERAGE to strings.tr("證券交割", "Brokerage", "証券口座"),
            AccountType.LOAN to strings.tr("借貸", "Loan", "貸し借り"),
            AccountType.OTHER to strings.tr("自訂義", "Custom", "カスタム"),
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
            topHint?.invoke()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEditMode) (strings.tr("編輯帳戶資訊", "Edit Account", "口座を編集")) else strings.addAccount,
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
                } else if (!expandTypePicker) {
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
                                        .height(40.dp)
                                        .pressableScale(
                                            pressedScale = 0.94f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.NONE,
                                            onClick = { selectedType = type },
                                        ),
                                    shape = CircleShape,
                                    color = if (active) accentPrimary else glassPillTint,
                                    border = if (active) null else BorderStroke(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        FitText(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) accentOnPrimary else colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                    .verticalScrollbar(formScroll, endInset = 0.dp)
                    .verticalScroll(formScroll)
                    // 右邊留一條給捲軸，欄位不會被它壓到
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccountSectionLabel(
                    title = strings.tr("基本資訊", "Basic Info", "基本情報"),
                    accentColor = accentPrimary,
                )
                AccountFormField(
                    label = strings.tr("帳戶名稱", "Account Name", "口座名"),
                    value = name,
                    onValueChange = { name = it },
                    placeholder = strings.tr("輸入帳戶名稱", "Enter account name", "口座名を入力"),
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
                                // 發卡銀行：點一下帶入名稱
                                ScrollHintRow {
                                    items(CARD_ISSUERS) { bank ->
                                        GlassFilterPill(
                                            label = bank,
                                            selected = name.startsWith(bank),
                                            onClick = { name = if (name.isBlank() || CARD_ISSUERS.any { name.startsWith(it) }) "$bank 信用卡" else name },
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = strings.tr("期初欠款 ($currencyCode)", "Initial Debt ($currencyCode)", "初期残債 ($currencyCode)"),
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("末四碼", "Last 4", "下4桁"),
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
                                    title = strings.tr("額度與帳期", "Credit Limit & Cycle", "限度額と締め日"),
                                    accentColor = accentPrimary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = strings.tr("信用額度", "Credit Limit", "利用限度額"),
                                        value = creditLimitStr,
                                        onValueChange = { creditLimitStr = it },
                                        placeholder = "150000",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("結帳日", "Stmt Day", "締め日"),
                                        value = statementDayStr,
                                        onValueChange = { v ->
                                            statementDayStr = v.filter { it.isDigit() }.take(2)
                                            // 繳款日還沒填：依常見規則（結帳後約 15 天）自動帶入，可再修改
                                            val sd = statementDayStr.toIntOrNull()
                                            if (sd != null && sd in 1..31 && (dueDayStr.isBlank() || dueAutoFilled)) {
                                                dueDayStr = suggestedDueDay(sd.coerceAtMost(28)).toString(); dueAutoFilled = true
                                            }
                                        },
                                        placeholder = "15",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.85f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("繳款日", "Due Day", "支払日"),
                                        value = dueDayStr,
                                        onValueChange = { v -> dueDayStr = v.filter { it.isDigit() }.take(2); dueAutoFilled = false },
                                        placeholder = "2",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.85f),
                                    )
                                }
                                if (dueAutoFilled) {
                                    Text(
                                        strings.tr("繳款日已依常見規則（結帳後約 15 天）自動帶入，可以再修改。", "Due day filled as statement + ~15 days; edit if needed.", "支払日は締め日の約15日後で自動入力しました。"),
                                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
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
                                        title = strings.tr("自動扣繳", "Auto-Pay", "自動引き落とし"),
                                        accentColor = accentPrimary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = strings.tr("週期自動扣繳", "Auto-Pay Billing", "定期自動引き落とし"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurface,
                                        )
                                        Switch(checked = autopayEnabled, onCheckedChange = { autopayEnabled = it })
                                    }
                                    if (autopayEnabled) {
                                        val apListState = rememberLazyListState()
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = strings.tr("扣款來源帳戶", "Autopay Source Account", "引き落とし元口座"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                            com.enwei.ledgerly.ui.components.ScrollHintRow(
                                                state = apListState,
                                                modifier = Modifier
                                                    .fillMaxWidth(),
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
                                        label = strings.tr("期初餘額 ($currencyCode)", "Initial Balance ($currencyCode)", "初期残高 ($currencyCode)"),
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("帳號末四碼", "Last 4", "口座番号下4桁"),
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
                                        title = strings.tr("證券費率", "Brokerage Fee", "証券手数料"),
                                        accentColor = accentPrimary,
                                    )
                                    ScrollHintRow {
                                        items(BROKER_PRESETS) { b ->
                                            GlassFilterPill(
                                                label = brokerLabel(b),
                                                selected = feeDiscountStr.toDoubleOrNull()?.let { kotlin.math.abs(it - b.discount) < 0.001 } == true,
                                                onClick = {
                                                    feeDiscountStr = b.discount.toString()
                                                    if (name.isBlank()) name = "${b.name}證券"
                                                },
                                            )
                                        }
                                    }
                                    AccountFormField(
                                        label = strings.tr("手續費折數（如 0.28）", "Fee Discount", "手数料割引率（例 0.28）"),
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
                                        label = strings.tr("期初儲值餘額 ($currencyCode)", "Initial Balance", "初期チャージ残高 ($currencyCode)"),
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("卡號末四碼", "Last 4", "カード番号下4桁"),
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
                                        true to strings.tr("別人欠我", "Owed to Me", "貸している"),
                                        false to strings.tr("我欠別人", "I Owe", "借りている"),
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
                                    label = strings.tr("期初金額 ($currencyCode)", "Amount ($currencyCode)", "金額 ($currencyCode)"),
                                    value = balanceStr,
                                    onValueChange = { balanceStr = it },
                                    placeholder = "0",
                                    isDark = ext.isDark,
                                    keyboardType = KeyboardType.Number,
                                )
                            }

                            AccountType.CASH, AccountType.OTHER -> {
                                AccountFormField(
                                    label = strings.tr("期初金額 ($currencyCode)", "Initial Amount ($currencyCode)", "初期金額 ($currencyCode)"),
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
                            title = strings.tr("補充說明與設定", "Notes & Preferences", "メモと設定"),
                            accentColor = accentPrimary,
                        )
                        AccountFormField(
                            label = strings.tr("說明 / 銀行與備註", "Description / Notes", "説明／銀行とメモ"),
                            value = description,
                            onValueChange = { description = it },
                            placeholder = strings.tr("選填", "Optional", "任意"),
                            isDark = ext.isDark,
                        )

                        if (isEditMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.tr("設為預設扣款帳戶", "Set as Default Account", "既定の口座にする"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                            }
                            // 例如公司代墊卡、家用共同帳戶：餘額照算，但不算進每月收支與預算
                            val accKey = editing!!.id.toString()
                            var inStats by remember(accKey) { mutableStateOf(accKey !in com.enwei.ledgerly.LedgerlyApp.repo.settings.value.statsExcluded) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(strings.tr("納入收支統計", "Count in income & spending", "収支集計に含める"), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                    Text(
                                        strings.tr("關閉後這個帳戶的交易不算進每月收支、統計與預算，餘額照常計算", "Off: entries stay in the balance but not in monthly stats or budget", "オフにすると月次集計と予算から除外されます"),
                                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = inStats, onCheckedChange = { on ->
                                    inStats = on
                                    com.enwei.ledgerly.LedgerlyApp.repo.settings.update { st ->
                                        st.copy(statsExcluded = if (on) st.statsExcluded - accKey else st.statsExcluded + accKey)
                                    }
                                })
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
                                            text = strings.tr("刪除此帳戶", "Delete Account", "この口座を削除"),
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

            // 表單比畫面長（例如信用卡）：提示下面還有欄位，點一下直接捲下去
            val moreScope = androidx.compose.runtime.rememberCoroutineScope()
            AnimatedVisibility(visible = formScroll.canScrollForward && formScroll.value < 40) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.6.dp, com.enwei.ledgerly.ui.effects.glassEdgeBrush(ext.isDark)),
                        modifier = Modifier.pressableScale(
                            pressedScale = 0.95f,
                            shape = CircleShape,
                            haptic = HapticStyle.NONE,
                            onClick = { moreScope.launch { formScroll.animateScrollTo(formScroll.maxValue) } },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.tr("下方還有更多欄位", "More fields below", "下にほかの項目があります"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                            Icon(Icons.Rounded.ExpandMore, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                    }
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
            title = { Text(strings.tr("刪除帳戶", "Delete Account", "口座を削除")) },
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
                    Text(strings.tr("確認刪除", "Delete", "削除"), color = colors.error, fontWeight = FontWeight.SemiBold)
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
internal fun AccountFormField(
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

    // 欄位高度跟著字的大小走（系統字體放大時不會擠），文字與外框比例一致
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FitText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(fillTint)
                .border(0.7.dp, rimColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                FitText(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(focusColor),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
