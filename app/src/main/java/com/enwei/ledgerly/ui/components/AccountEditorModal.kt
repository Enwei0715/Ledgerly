package com.enwei.ledgerly.ui.components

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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.ui.AddAccountRequest
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.data.amountInputText
import com.enwei.ledgerly.data.initialBalanceMinor
import com.enwei.ledgerly.data.initialBalanceText
import com.enwei.ledgerly.data.parseAmountInput
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular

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

    var selectedType by remember(editing?.id) { mutableStateOf(editing?.type ?: AccountType.BANK) }
    var name by remember(editing?.id) { mutableStateOf(editing?.name ?: "") }
    var balanceStr by remember(editing?.id) {
        mutableStateOf(
            if (editing == null) "" else initialBalanceText(editing.type, editing.initialBalance),
        )
    }
    var currencyCode by remember(editing?.id) { mutableStateOf(editing?.currency ?: state.settings.baseCurrency) }
    var cardLast4 by remember(editing?.id) { mutableStateOf(editing?.cardLast4 ?: "") }
    var creditLimitStr by remember(editing?.id) {
        mutableStateOf(
            editing?.creditLimit?.takeIf { it > 0L }?.let { amountInputText(it) } ?: "",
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
            // 編輯時照實顯示目前的設定；新增時先選第一個銀行，畫面上看得到也能改
            if (editing != null) editing.linkedAccountId
            else state.cashAndBankAccounts.firstOrNull { it.raw.type == AccountType.BANK }?.id,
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
    // 沒填名稱就按儲存：在欄位上說明，不是只震動一下
    var nameMissing by remember(editing?.id) { mutableStateOf(false) }
    val optional = strings.tr("選填", "Optional", "任意")
    fun dayInput(v: String): String = v.filter { it.isDigit() }.take(2).let { d -> d.toIntOrNull()?.let { if (it > 31) d.take(1) else d } ?: d }

    val typeOptions = remember(strings.languageCode) {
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
                .padding(horizontal = 20.dp, vertical = 6.dp),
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
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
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

            val nameField: @Composable () -> Unit = {
                AccountFormField(
                    label = if (nameMissing && name.isBlank()) strings.tr("帳戶名稱（還沒填寫）", "Account Name (still empty)", "口座名（未入力）")
                    else strings.tr("帳戶名稱", "Account Name", "口座名"),
                    value = name,
                    onValueChange = { name = it },
                    highlight = nameMissing && name.isBlank(),
                    placeholder = strings.tr("輸入帳戶名稱", "Enter account name", "口座名を入力"),
                    isDark = ext.isDark,
                )
            }
            // 常見銀行：點一下帶入名稱，信用卡與銀行帳戶都有
            val bankChips: @Composable (String) -> Unit = { suffix ->
                ScrollHintRow {
                    items(CARD_ISSUERS) { bank ->
                        GlassFilterPill(label = bank, selected = name.startsWith(bank), onClick = { name = bank + suffix })
                    }
                }
            }
            // 幣別：新增時可以選；已經有交易的帳戶改幣別會讓舊金額失去意義，所以編輯時不提供
            val currencyChips: @Composable () -> Unit = {
                if (!isEditMode) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(strings.tr("幣別", "Currency", "通貨"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    ScrollHintRow {
                        items((listOf(state.settings.baseCurrency) + com.enwei.ledgerly.net.FxService.common + "TWD").distinct()) { cur ->
                            GlassFilterPill(label = cur, selected = currencyCode == cur, onClick = { currencyCode = cur })
                        }
                    }
                }
            }
            // 證券的交割帳戶、電子支付與票證的儲值來源：會影響自動記帳，所以要看得到、改得了
            val linkedChips: @Composable (String) -> Unit = { label ->
                val options = state.cashAndBankAccounts.filter { it.id != editing?.id }
                if (options.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    ScrollHintRow {
                        item { GlassFilterPill(label = strings.tr("不指定", "None", "指定なし"), selected = linkedBankId == null, onClick = { linkedBankId = null }) }
                        items(options, key = { "link_${it.id}" }) { acc ->
                            GlassFilterPill(label = acc.name, selected = linkedBankId == acc.id, onClick = { linkedBankId = acc.id })
                        }
                    }
                }
            }
            val formScroll = rememberScrollState()
            var formViewportPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
            // 新增時表單高度固定：切換帳戶類型時，標題與類型按鈕留在原位不會跳動
            Box(Modifier.fillMaxWidth().weight(1f, fill = false).then(if (isEditMode) Modifier else Modifier.height(430.dp)).onSizeChanged { formViewportPx = it.height }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp)
                    .verticalScrollbar(formScroll, outset = 14.dp, endInset = 2.dp)
                    .verticalEdgeFeather(
                        topFade = 14.dp,
                        bottomFade = 36.dp,
                        fadeTop = formScroll.canScrollBackward,
                        fadeBottom = formScroll.canScrollForward,
                    )
                    .verticalScroll(formScroll),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {

                // 直接換成新類型的欄位：不做交疊淡入，切換途中不會重疊或被切掉
                val curType = selectedType
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FillLast(
                        minHeight = if (isEditMode) 0 else formViewportPx - with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() },
                        top = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (curType) {
                            AccountType.CREDIT_CARD -> {
                                FormGroup {
                                nameField()
                                bankChips(" 信用卡")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = strings.tr("期初欠款 ($currencyCode)", "Initial Debt ($currencyCode)", "初期残債 ($currencyCode)"),
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("末四碼", "Last 4", "下4桁"),
                                        value = cardLast4,
                                        onValueChange = { v -> cardLast4 = v.filter { it.isDigit() }.take(4) },
                                        placeholder = optional,
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                }
                                FormGroup {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = strings.tr("信用額度", "Credit Limit", "利用限度額"),
                                        value = creditLimitStr,
                                        onValueChange = { creditLimitStr = it },
                                        placeholder = optional,
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1.3f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("結帳日", "Stmt Day", "締め日"),
                                        value = statementDayStr,
                                        onValueChange = { v ->
                                            statementDayStr = dayInput(v)
                                            // 繳款日還沒填：依常見規則（結帳後約 15 天）自動帶入，可再修改
                                            val sd = statementDayStr.toIntOrNull()
                                            if (sd != null && sd in 1..31 && (dueDayStr.isBlank() || dueAutoFilled)) {
                                                dueDayStr = suggestedDueDay(sd.coerceAtMost(28)).toString(); dueAutoFilled = true
                                            }
                                        },
                                        placeholder = "1–31",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.85f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("繳款日", "Due Day", "支払日"),
                                        value = dueDayStr,
                                        onValueChange = { v -> dueDayStr = dayInput(v); dueAutoFilled = false },
                                        placeholder = "1–31",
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = strings.tr("自動扣繳", "Auto-pay", "自動引き落とし"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface,
                                        )
                                        LedgerSwitch(checked = autopayEnabled, onCheckedChange = { autopayEnabled = it })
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
                            }

                            AccountType.BANK, AccountType.BROKERAGE -> {
                                FormGroup {
                                nameField()
                                if (curType == AccountType.BANK) bankChips("")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = strings.tr("期初餘額 ($currencyCode)", "Initial Balance ($currencyCode)", "初期残高 ($currencyCode)"),
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("帳號末四碼", "Last 4", "口座番号下4桁"),
                                        value = cardLast4,
                                        onValueChange = { v -> cardLast4 = v.filter { it.isDigit() }.take(4) },
                                        placeholder = optional,
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                }
                                if (curType == AccountType.BROKERAGE) FormGroup {
                                    ScrollHintRow {
                                        items(BROKER_PRESETS) { b ->
                                            GlassFilterPill(
                                                label = if (strings.languageCode in listOf(1, 3, 4)) brokerLabel(b) else if (b.discount >= 0.999) "No discount" else "${b.name} ×${b.discount}",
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

                            AccountType.EWALLET, AccountType.TRANSIT_CARD -> FormGroup {
                                nameField()
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AccountFormField(
                                        label = strings.tr("期初儲值餘額 ($currencyCode)", "Initial Balance ($currencyCode)", "初期チャージ残高 ($currencyCode)"),
                                        value = balanceStr,
                                        onValueChange = { balanceStr = it },
                                        placeholder = "0",
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(1.4f),
                                    )
                                    AccountFormField(
                                        label = strings.tr("卡號末四碼", "Last 4", "カード番号下4桁"),
                                        value = cardLast4,
                                        onValueChange = { v -> cardLast4 = v.filter { it.isDigit() }.take(4) },
                                        placeholder = optional,
                                        isDark = ext.isDark,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            AccountType.LOAN -> FormGroup {
                                nameField()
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
                                    keyboardType = KeyboardType.Decimal,
                                )
                            }

                            AccountType.CASH, AccountType.OTHER -> FormGroup {
                                nameField()
                                AccountFormField(
                                    label = strings.tr("期初金額 ($currencyCode)", "Initial Amount ($currencyCode)", "初期金額 ($currencyCode)"),
                                    value = balanceStr,
                                    onValueChange = { balanceStr = it },
                                    placeholder = "0",
                                    isDark = ext.isDark,
                                    keyboardType = KeyboardType.Decimal,
                                )
                            }
                        }
                        when (curType) {
                            AccountType.BROKERAGE -> linkedChips(strings.tr("交割帳戶（股款與股利進出）", "Settlement account", "決済口座"))
                            AccountType.EWALLET, AccountType.TRANSIT_CARD -> linkedChips(strings.tr("儲值來源", "Top-up source", "チャージ元"))
                            else -> Unit
                        }
                        currencyChips()
                    }
                        },
                        // 新增時欄位較少的類型，由備註欄補滿剩下的空間，按鈕上方不會空一大塊
                        last = {
                            AccountFormField(
                                label = strings.tr("備註", "Notes", "メモ"),
                                value = description,
                                onValueChange = { description = it },
                                placeholder = optional,
                                isDark = ext.isDark,
                                fillHeight = !isEditMode,
                            )
                        },
                    )
                    if (isEditMode) FormGroup {
                        run {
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
                                LedgerSwitch(checked = isDefault, onCheckedChange = { isDefault = it })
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
                                LedgerSwitch(checked = inStats, onCheckedChange = { on ->
                                    inStats = on
                                    com.enwei.ledgerly.LedgerlyApp.repo.settings.update { st ->
                                        st.copy(statsExcluded = if (on) st.statsExcluded - accKey else st.statsExcluded + accKey)
                                    }
                                })
                            }

                        }
                    }
                }
                // 刪除放在表單最底、灰色小字：要捲到最下面才看得到，不會誤按
                if (isEditMode && state.accounts.size > 1) {
                    Text(
                        text = strings.tr("刪除這個帳戶", "Delete this account", "この口座を削除"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(CircleShape)
                            .clickable { haptics.warning(); confirmDelete = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            // 表單比畫面長（例如信用卡）：提示下面還有欄位，點一下直接捲下去
            val moreScope = androidx.compose.runtime.rememberCoroutineScope()
            // 提示浮在表單底部，不佔版面：捲動時介面不會忽高忽低，捲到底也不會多出空白
            val moreAlpha by androidx.compose.animation.core.animateFloatAsState(
                if (formScroll.canScrollForward && formScroll.value < 40) 1f else 0f, label = "more_hint",
            )
            if (formScroll.maxValue > 0) {
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).graphicsLayer { alpha = moreAlpha }, contentAlignment = Alignment.Center) {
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

            }

            val saveScope = androidx.compose.runtime.rememberCoroutineScope()
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        haptics.confirm()
                        val bal = parseAmountInput(balanceStr) ?: 0.0
                        val finalInit = initialBalanceMinor(selectedType, bal, loanOwedToYou)
                        val linksBank = selectedType == AccountType.BROKERAGE || selectedType == AccountType.EWALLET || selectedType == AccountType.TRANSIT_CARD
                        if (editing != null) {
                            val updated = editing.copy(
                                name = name.trim(),
                                type = selectedType,
                                currency = currencyCode,
                                initialBalance = finalInit,
                                creditLimit = Money.toMinor((parseAmountInput(creditLimitStr) ?: 0.0).coerceAtLeast(0.0)),
                                cardLast4 = cardLast4.filter { it.isDigit() }.take(4).ifBlank { null },
                                statementDay = statementDayStr.toIntOrNull()?.takeIf { it in 1..31 },
                                dueDay = dueDayStr.toIntOrNull()?.takeIf { it in 1..31 },
                                autopayFromId = if (autopayEnabled) autopayAccountId else null,
                                autopayDay = if (autopayEnabled) dueDayStr.toIntOrNull()?.takeIf { it in 1..31 } else null,
                                linkedAccountId = if (linksBank) linkedBankId else editing.linkedAccountId,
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
                                    creditLimitTwd = parseAmountInput(creditLimitStr) ?: 0.0,
                                    statementDay = statementDayStr.toIntOrNull(),
                                    dueDay = dueDayStr.toIntOrNull(),
                                    autopayEnabled = autopayEnabled,
                                    autopayFromId = autopayAccountId,
                                    linkedAccountId = if (linksBank) linkedBankId else null,
                                    feeDiscount = feeDiscountStr.toDoubleOrNull(),
                                    loanOwedToYou = loanOwedToYou,
                                ),
                            )
                        }
                        onDismiss()
                    } else {
                        haptics.warning()
                        nameMissing = true
                        saveScope.launch { formScroll.animateScrollTo(0) }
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
            Spacer(Modifier.height(2.dp))
        }
    }

    if (confirmDelete && editing != null) {
        ConfirmDeleteDialog(
            title = strings.tr("刪除「${editing.name}」？", "Delete \"${editing.name}\"?", "「${editing.name}」を削除しますか？"),
            message = strings.tr("已記下的交易會保留，只是不再連到這個帳戶。", "Entries are kept but no longer linked to this account.", "取引は残り、口座との紐付けだけ外れます。"),
            onConfirm = {
                haptics.rigidImpact()
                onDeleteAccount(editing.id)
                onDismiss()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** 表單的一組欄位：直接放在面板上，不再多疊一層卡片 */
/** 上面照內容高度，最後一個欄位補滿到 [minHeight]（px）；內容本來就比較長時維持最小高度 */
@Composable
private fun FillLast(minHeight: Int, top: @Composable () -> Unit, last: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(contents = listOf(top, last), modifier = Modifier.fillMaxWidth()) { (topM, lastM), c ->
        val loose = c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity)
        val gap = 12.dp.roundToPx()
        val tops = topM.map { it.measure(loose) }
        val topH = tops.sumOf { it.height }
        val fill = if (minHeight > 0) maxOf(64.dp.roundToPx(), minHeight - topH - gap) else 0
        val lasts = lastM.map { it.measure(if (fill > 0) loose.copy(minHeight = fill, maxHeight = fill) else loose) }
        layout(c.maxWidth, topH + gap + lasts.sumOf { it.height }) {
            var y = 0
            tops.forEach { it.place(0, y); y += it.height }
            y += gap
            lasts.forEach { it.place(0, y); y += it.height }
        }
    }
}

@Composable
private fun FormGroup(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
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
    /** 還沒填的必填欄位：框線與標題改用提醒色 */
    highlight: Boolean = false,
    /** 多行欄位：撐滿外層給的高度，文字從左上角開始 */
    fillHeight: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val focusColor = if (isDark) ext.brandLime else ext.brandForest
    val fillTint = if (isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerLow.copy(alpha = 0.84f)
    val rimColor = if (highlight) colors.error else if (isDark) Color.White.copy(alpha = 0.16f) else colors.outline.copy(alpha = 0.22f)

    // 欄位高度與字級平衡，多欄並列時不會上下左右顯得擁擠
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FitText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) colors.error else colors.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.weight(1f, fill = true) else Modifier)
                .heightIn(min = 42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(fillTint)
                .border(0.7.dp, rimColor, RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            contentAlignment = if (fillHeight) Alignment.TopStart else Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                FitText(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = !fillHeight,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(focusColor),
                modifier = Modifier.fillMaxWidth().then(if (fillHeight) Modifier.fillMaxHeight() else Modifier),
            )
        }
    }
}
