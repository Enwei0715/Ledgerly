package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import android.Manifest
import android.annotation.SuppressLint
import android.location.LocationManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.ArrowCircleUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.AccountType
import com.enwei.ledgerly.data.CategoryEntity
import com.enwei.ledgerly.data.PlaceHints
import com.enwei.ledgerly.net.Mapbox
import com.enwei.ledgerly.net.PlaceSearch
import com.enwei.ledgerly.net.StoreMapClient
import com.enwei.ledgerly.ui.AddAccountRequest
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.components.AccountsManagerModal
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.FitText
import com.enwei.ledgerly.ui.components.LedgerlyTileMap
import com.enwei.ledgerly.ui.components.MapPin
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SplitManagerModal
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.ReorderableChips
import com.enwei.ledgerly.ui.components.EditChip
import com.enwei.ledgerly.ui.components.MoreBelowHint
import com.enwei.ledgerly.ui.components.topSafeBarPadding
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.gestureFocusBlur
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private val DEFAULT_CATEGORY_TREE = mapOf(
    "餐飲" to listOf("餐飲", "早餐", "午餐", "晚餐", "咖啡", "飲料"),
    "日常" to listOf("日用品", "購物", "醫療", "居家"),
    "交通" to listOf("交通", "捷運", "油資", "計程車", "高鐵"),
    "娛樂" to listOf("娛樂", "旅遊", "電影", "訂閱"),
    "收入" to listOf("薪資", "獎金", "投資收益", "退款", "副業"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddScreen(
    state: LedgerlyUiState,
    initialMode: String = "Expense",
    initialMerchant: String = "",
    initialAmount: String = "0",
    initialCatMain: String = "餐飲",
    initialCatSub: String = "餐飲",
    editingTxId: Long? = null,
    initialAccount: String = "",
    initialDateIso: String = "",
    initialTimeText: String = "",
    initialNote: String = "",
    initialContact: String = "",
    initialLent: Boolean = true,
    initialToAccount: String = "",
    /** 編輯外幣交易時原本的幣別 */
    initialCurrency: String = "",
    initialSplitOn: Boolean = false,
    initialSplitFriends: List<String> = emptyList(),
    initialSplitPayer: String? = null,
    initialSplitCustom: Map<String, String> = emptyMap(),
    recentMerchants: List<String> = listOf("7-ELEVEN", "全聯福利中心", "星巴克", "台北捷運"),
    onAddCategory: (isIncome: Boolean, mainName: String, subName: String) -> Unit = { _, _, _ -> },
    onDeleteCategory: (isIncome: Boolean, subName: String) -> Unit = { _, _ -> },
    onReorderCategories: (List<CategoryEntity>) -> Unit = {},
    onDeleteCategories: (Set<Long>) -> Unit = {},
    onAddAccountFull: (AddAccountRequest) -> Unit = {},
    onUpdateAccount: (AccountEntity) -> Unit = {},
    onDeleteAccount: (Long) -> Unit = {},
    onReorderAccounts: (List<AccountEntity>) -> Unit = {},
    onSetDefaultAccount: (Long?) -> Unit = {},
    onAddSplitFriend: (String) -> Unit = {},
    onRenameSplitFriend: (Long, String) -> Unit = { _, _ -> },
    onDeleteSplitFriend: (Long) -> Unit = {},
    onUseCloudFriend: (com.enwei.ledgerly.data.Friends.Friend, String) -> Unit = { _, _ -> },
    onLinkCloudFriend: (com.enwei.ledgerly.data.Friends.Friend, Long) -> Unit = { _, _ -> },
    onUpdateTripTag: (tag: String, endIso: String) -> Unit = { _, _ -> },
    onSave: (
        kind: String,
        amountTwd: Double,
        merchant: String,
        catMain: String,
        catSub: String,
        accountName: String,
        toAccountName: String,
        iouLent: Boolean,
        iouContact: String,
        dateIso: String,
        timeText: String,
        note: String,
        manualLat: Double?,
        manualLon: Double?,
        /** 外幣交易的金額與幣別都沒改：保留原本的外幣金額，不換算 */
        keepAmount: Boolean,
    ) -> Unit,
    onClose: () -> Unit,
    onRepeatAsNew: (() -> Unit)? = null,
    onMapAnchorBounds: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    onMapGesture: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = LocalLedgerlyHaptics.current
    BackHandler {
        haptics.tap()
        onClose()
    }

    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val isZh = strings.locale == com.enwei.ledgerly.ui.theme.AppLocale.ZH_TW_TWD
    val isLeftHand = state.settings.leftHanded
    val ctx = LocalContext.current

    val today = remember { LocalDate.now() }
    val nowTime = remember { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }

    val quickDateOptions = remember(today, nowTime, strings.languageCode) {
        val f = DateTimeFormatter.ISO_LOCAL_DATE
        listOf(
            (strings.tr("現在", "Now", "今")) to (today.format(f) to nowTime),
            (strings.tr("昨天", "1d ago", "昨日")) to (today.minusDays(1).format(f) to "19:30"),
            (strings.tr("前天", "2d ago", "一昨日")) to (today.minusDays(2).format(f) to "12:15"),
            (strings.tr("月初", "1st", "月初")) to (today.withDayOfMonth(1).format(f) to "09:00"),
        )
    }

    val accountNames = remember(state.accounts) {
        state.accounts.map { it.name }.ifEmpty { listOf("現金", "銀行帳戶") }
    }
    var showAccountsManager by remember { mutableStateOf(false) }
    var showSplitManager by remember { mutableStateOf(false) }
    var noteFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val imeBottomPx = WindowInsets.ime.getBottom(density).toFloat()
    val extraImePx = (imeBottomPx - navBottomPx).coerceAtLeast(0f)
    val keypadFullPx = with(density) { 216.dp.toPx() }
    val keypadGapPx = with(density) { 8.dp.toPx() }
    val keypadSlotPx = (keypadFullPx + keypadGapPx - extraImePx).coerceAtLeast(0f)
    val keypadSlotDp = with(density) { keypadSlotPx.toDp() }
    val keypadReveal = (keypadSlotPx / (keypadFullPx + keypadGapPx)).coerceIn(0f, 1f)
    val imeOpen = extraImePx > 0f
    val focusManager = LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var imeWasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(imeOpen) {
        if (imeOpen) {
            imeWasOpen = true
        } else if (imeWasOpen) {
            imeWasOpen = false
            focusManager.clearFocus()
            noteFocused = false
        }
    }

    val cursorTransition = rememberInfiniteTransition(label = "quick_add_cursor")
    val cursorAlpha by cursorTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "quick_add_cursor_alpha",
    )

    val baseCurrency = state.settings.baseCurrency.ifBlank { "TWD" }.uppercase()
    val quickCurrencies = remember(baseCurrency, initialCurrency) {
        (listOf(baseCurrency) + listOfNotNull(initialCurrency.uppercase().takeIf { it.isNotBlank() }) + listOf("TWD", "JPY", "USD", "KRW", "EUR", "HKD", "CNY")).distinct().take(4)
    }
    var mode by remember(editingTxId, initialMode) { mutableStateOf(initialMode.ifBlank { "Expense" }) }
    var amountStr by remember(editingTxId, initialAmount) { mutableStateOf(initialAmount.ifBlank { "0" }) }
    var currencyIdx by remember(editingTxId, baseCurrency) { mutableIntStateOf(quickCurrencies.indexOf(initialCurrency.uppercase()).coerceAtLeast(0)) }
    val selectedCurrency = quickCurrencies.getOrElse(currencyIdx) { baseCurrency }
    var merchant by remember(editingTxId, initialMerchant) { mutableStateOf(initialMerchant) }
    val smartDefaultCat = remember(editingTxId, initialCatMain, initialMode, state.transactions) {
        if (editingTxId == null && initialCatMain.isBlank() && initialMode.ifBlank { "Expense" } == "Expense") {
            fun hourBucket(h: Int): Int = when (h) {
                in 5..10 -> 0
                in 11..14 -> 1
                in 15..17 -> 2
                in 18..21 -> 3
                else -> 4
            }
            val nowBucket = hourBucket(java.time.LocalTime.now().hour)
            val counts = HashMap<Pair<String, String>, Int>()
            state.transactions.asSequence()
                .filter { it.kind == "EXPENSE" && it.categoryMain.isNotBlank() }
                .forEach { tx ->
                    val h = tx.timeText.substringBefore(':').toIntOrNull() ?: return@forEach
                    if (hourBucket(h) == nowBucket) {
                        val key = tx.categoryMain to tx.categorySub.ifBlank { tx.categoryMain }
                        counts[key] = (counts[key] ?: 0) + 1
                    }
                }
            counts.maxByOrNull { it.value }?.takeIf { it.value >= 2 }?.key ?: ("餐飲" to "餐飲")
        } else {
            null
        }
    }
    var catMain by remember(editingTxId, initialCatMain) {
        mutableStateOf(initialCatMain.ifBlank { smartDefaultCat?.first ?: "餐飲" })
    }
    var catSub by remember(editingTxId, initialCatSub) {
        mutableStateOf(initialCatSub.ifBlank { smartDefaultCat?.second ?: "餐飲" })
    }
    // 選過的帳戶在名單變動（例如記到一半新增帳戶）時保留，只有真的不見了才換回預設
    val heldAccounts = remember(editingTxId) { mutableMapOf<String, String>() }
    var selectedAccount by remember(state.defaultAccountName, accountNames, initialAccount) {
        mutableStateOf(
            heldAccounts["acc"]?.takeIf { it in accountNames } ?: initialAccount.takeIf { it.isNotBlank() && it in accountNames }
                ?: state.defaultAccountName.takeIf { it in accountNames }
                ?: accountNames.first(),
        )
    }
    var transferFrom by remember(accountNames, initialAccount) {
        mutableStateOf(
            heldAccounts["from"]?.takeIf { it in accountNames } ?: initialAccount.takeIf { it.isNotBlank() && it in accountNames }
                ?: state.defaultAccountName.takeIf { it in accountNames }
                ?: accountNames.first(),
        )
    }
    var transferTo by remember(accountNames, initialToAccount) {
        mutableStateOf(heldAccounts["to"]?.takeIf { it in accountNames } ?: initialToAccount.takeIf { it in accountNames } ?: accountNames.firstOrNull { it != transferFrom } ?: accountNames.first())
    }
    /** 下方快選列要填入的一側："from" 或 "to" */
    var transferTarget by remember { mutableStateOf("to") }
    var transferRowHinted by remember { mutableStateOf(false) }
    val transferQuickOrder = remember(accountNames, state.defaultAccountName) {
        val def = state.defaultAccountName.takeIf { it in accountNames }
        listOfNotNull(def) + accountNames.filter { it != def }
    }
    /** 最近常用的轉帳組合（轉出→轉入），最多 2 組：近 40 筆轉帳裡次數多的優先，同次數取較新的。 */
    val recentTransferPairs = remember(state.transactions, accountNames) {
        state.transactions
            .asSequence()
            .filter { it.kind == "TRANSFER" }
            .sortedByDescending { it.dateIso + it.timeText }
            .take(40)
            .map { it.accountName to it.toAccountOrContact }
            .filter { (f, t) -> f != t && f in accountNames && t in accountNames }
            .withIndex()
            .groupBy({ it.value }, { it.index })
            .entries
            .sortedWith(compareByDescending<Map.Entry<Pair<String, String>, List<Int>>> { it.value.size }.thenBy { it.value.first() })
            .take(2)
            .map { it.key }
            .toList()
    }
    var iouLent by remember { mutableStateOf(initialLent) }
    // 分帳：支出時可勾選一起分攤的好友，由我先付全額或由好友先付
    var splitOn by remember(editingTxId, initialSplitOn) { mutableStateOf(initialSplitOn) }
    var splitFriends by remember(editingTxId, initialSplitFriends) { mutableStateOf(initialSplitFriends) }
    var splitPayer by remember(editingTxId, initialSplitPayer) { mutableStateOf(initialSplitPayer) }
    var sessionCustomContacts by remember(editingTxId, initialSplitFriends) { mutableStateOf(initialSplitFriends) }
    // 改了 App 好友對應後，用來重新讀取對應關係
    var friendLinkTick by remember { mutableIntStateOf(0) }
    // 自訂金額：好友名字 → 輸入的金額字串（與畫面輸入的幣別相同）；沒填的人平分剩下的錢
    var splitCustom by remember(editingTxId, initialSplitCustom) { mutableStateOf(initialSplitCustom) }

    LaunchedEffect(mode, splitFriends) {
        if (mode != "Expense" || (splitPayer != null && splitPayer !in splitFriends)) {
            splitPayer = null
        }
    }

    /** 自訂金額裡代表「我」的鍵 */
    val splitMeKey = "\u0000me"

    /**
     * 分帳計畫：每位好友應付（最小單位）與我的部分。所有自訂金額依序夾在剩餘額度內，加起來永遠不超過總額。
     * 我沒自訂：好友平分剩下的錢、零頭由我負擔；我有自訂：剩下的錢由沒自訂的好友平分，零頭依序分給前面的人；
     * 大家都自訂了但還沒分完：差額算我的。
     */
    fun splitPlan(totalMinor: Long): Pair<List<Pair<String, Long>>, Long> {
        var left = totalMinor.coerceAtLeast(0L)
        fun take(raw: String?): Long? = raw?.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let {
            com.enwei.ledgerly.core.Money.toMinor(it).coerceAtMost(left).also { m -> left -= m }
        }
        val meFixed = take(splitCustom[splitMeKey])
        val custom = splitFriends.mapNotNull { n -> take(splitCustom[n])?.let { n to it } }.toMap()
        val others = splitFriends.filter { it !in custom }
        val auto: Map<String, Long> = when {
            others.isEmpty() -> emptyMap()
            meFixed == null -> {
                val each = com.enwei.ledgerly.core.SplitCalc.equalPayerCovers(left, others.size).first
                others.associateWith { each }
            }
            else -> {
                // 我已固定金額：剩下的全部由其他好友分完，整數元優先，零頭給前面的人
                val n = others.size
                val base = (left / n / 100) * 100
                var extra = left - base * n
                others.associateWith { _ ->
                    val add = when {
                        extra >= 100 -> 100L
                        else -> extra
                    }
                    extra -= add
                    base + add
                }
            }
        }
        val shares = splitFriends.map { n -> n to (custom[n] ?: auto[n] ?: 0L) }
        return shares to (totalMinor - shares.sumOf { it.second })
    }

    /** 存檔用：若為好友先付，於最前加上 \u001DPAYER:好友\u001E我的金額\u001F；其餘為每位好友應付金額 */
    fun splitPayload(totalTwd: Double, totalEntered: Double): String {
        val enteredMinor = com.enwei.ledgerly.core.Money.toMinor(totalEntered)
        val (shares, mine) = splitPlan(enteredMinor)
        val rate = if (totalEntered > 0.0) totalTwd / totalEntered else 1.0
        val prefix = if (mode == "Expense" && splitPayer != null) {
            "\u001DPAYER:${splitPayer}\u001E${kotlin.math.round(mine * rate).toLong()}\u001F"
        } else {
            ""
        }
        return prefix + shares.joinToString("\u001F") { (n, m) -> n + "\u001E" + kotlin.math.round(m * rate).toLong() }
    }
    // 使用者選過就固定：好友名單或餘額在背景更新時，不能把選好的對象換掉
    var pickedContact by remember(editingTxId, initialContact) { mutableStateOf(initialContact) }
    val iouContact = pickedContact.ifBlank { state.friends.firstOrNull()?.name.orEmpty() }
    var iouAccount by remember(accountNames, initialAccount) {
        mutableStateOf(
            heldAccounts["iou"]?.takeIf { it in accountNames } ?: initialAccount.takeIf { it.isNotBlank() && it in accountNames }
                ?: state.defaultAccountName.takeIf { it in accountNames } ?: accountNames.first(),
        )
    }
    androidx.compose.runtime.SideEffect {
        heldAccounts["acc"] = selectedAccount; heldAccounts["from"] = transferFrom; heldAccounts["to"] = transferTo; heldAccounts["iou"] = iouAccount
    }
    var dateIso by remember(initialDateIso) {
        mutableStateOf(initialDateIso.ifBlank { today.format(DateTimeFormatter.ISO_LOCAL_DATE) })
    }
    var timeText by remember(initialTimeText) { mutableStateOf(initialTimeText.ifBlank { nowTime }) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    val effectiveTripTag = remember(state.settings.activeTripTag, state.settings.activeTripEndIso, editingTxId, mode) {
        val raw = state.settings.activeTripTag.trim().removePrefix("#").replace(" ", "")
        val endIso = state.settings.activeTripEndIso.trim()
        val notExpired = endIso.isBlank() || java.time.LocalDate.now().toString() <= endIso
        if (editingTxId == null && (mode == "Expense" || mode == "Income") && raw.isNotBlank() && notExpired) raw else ""
    }
    var tripTagAttached by remember(editingTxId, effectiveTripTag) { mutableStateOf(effectiveTripTag.isNotBlank()) }
    var showTripTagSheet by remember { mutableStateOf(false) }
    var noteField by remember(editingTxId, initialNote) {
        mutableStateOf(TextFieldValue(initialNote, TextRange(initialNote.length)))
    }
    LaunchedEffect(note) {
        if (noteField.text != note) {
            noteField = TextFieldValue(note, TextRange(note.length))
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var showCategorySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var accountPickTarget by remember { mutableStateOf("quick") }
    var returnToSplitAfterAcc by remember { mutableStateOf(false) }
    var showDateSheet by remember { mutableStateOf(false) }
    var showMerchantSheet by remember { mutableStateOf(false) }
    var showNoteSheet by remember { mutableStateOf(false) }
    var showMapPinEditor by remember { mutableStateOf(false) }
    var manualPinCoords by remember(editingTxId) { mutableStateOf<Pair<Double, Double>?>(null) }
    var hasSaved by remember(editingTxId) { mutableStateOf(false) }
    var hasLocationPerm by remember { mutableStateOf(PlaceHints.hasPermission(ctx)) }
    var userLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var merchantLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var mapCenter by remember { mutableStateOf(25.0330 to 121.5654) }
    var mapFocusTick by remember { mutableStateOf(0) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasLocationPerm = grants.values.any { it } || PlaceHints.hasPermission(ctx)
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPerm) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    @SuppressLint("MissingPermission")
    LaunchedEffect(hasLocationPerm) {
        withContext(Dispatchers.IO) {
            val sampleLoc = PlaceHints.samples(ctx).lastOrNull()?.let { it.lat to it.lon }
            if (hasLocationPerm) {
                val lm = ctx.getSystemService(LocationManager::class.java)
                val providers = listOf("fused", LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                val lastKnown = providers.mapNotNull { p -> runCatching { lm?.getLastKnownLocation(p) }.getOrNull() }
                    .maxByOrNull { it.time }
                    ?.let { it.latitude to it.longitude }
                val immediate = lastKnown ?: sampleLoc
                if (immediate != null && userLocation == null) {
                    userLocation = immediate
                    if (merchantLocation == null) {
                        mapCenter = immediate
                    }
                }
                withTimeoutOrNull(6_000) { PlaceHints.current(ctx) }?.let { loc ->
                    val coords = loc.latitude to loc.longitude
                    userLocation = coords
                    if (merchantLocation == null) {
                        mapCenter = coords
                    }
                }
            } else if (sampleLoc != null && userLocation == null && merchantLocation == null) {
                mapCenter = sampleLoc
            }
        }
    }

    LaunchedEffect(merchant, manualPinCoords, editingTxId) {
        val manual = manualPinCoords
        if (manual != null) {
            merchantLocation = manual
            mapCenter = manual
            return@LaunchedEffect
        }
        val m = merchant.trim()
        if (m.isBlank()) {
            val savedSpot = editingTxId?.let { txId ->
                withContext(Dispatchers.IO) {
                    PlaceHints.samples(ctx).firstOrNull { it.txnId == txId }?.let { it.lat to it.lon }
                }
            }
            if (savedSpot != null) {
                merchantLocation = savedSpot
                mapCenter = savedSpot
            } else {
                merchantLocation = null
                userLocation?.let { mapCenter = it }
            }
            return@LaunchedEffect
        }
        val baseCenter = userLocation ?: mapCenter
        val hit = withContext(Dispatchers.IO) {
            PlaceHints.merchantPins()[m]
                ?: PlaceHints.merchantGeo()[m]
                ?: StoreMapClient.map?.search(m, baseCenter.first, baseCenter.second, 5_000, 1)
                    ?.firstOrNull()?.let { it.lat to it.lon }
                ?: editingTxId?.let { txId ->
                    PlaceHints.samples(ctx).firstOrNull { it.txnId == txId }?.let { it.lat to it.lon }
                }
        }
        if (hit != null) {
            merchantLocation = hit
            mapCenter = hit
        }
    }

    val numericInput = evalAmount(amountStr)
    val fxConverter = remember(baseCurrency, state.fxRates) {
        val fallbackPerTwd = mapOf(
            "TWD" to 1.0,
            "JPY" to 4.65,
            "USD" to 0.031,
            "KRW" to 43.0,
            "EUR" to 0.029,
            "HKD" to 0.24,
            "CNY" to 0.225,
        )
        val basePerTwd = fallbackPerTwd[baseCurrency] ?: 1.0
        val effectiveRates = fallbackPerTwd.mapValues { (cur, r) ->
            state.fxRates[cur]?.takeIf { it > 0.0 } ?: (r / basePerTwd)
        } + state.fxRates.filterValues { it > 0.0 }
        com.enwei.ledgerly.core.FxConverter(baseCurrency, effectiveRates)
    }
    fun symbolOf(cur: String): String = when (cur.uppercase()) {
        "TWD" -> "NT$"
        "JPY" -> "¥"
        "USD" -> "US$"
        "KRW" -> "₩"
        "EUR" -> "€"
        "HKD" -> "HK$"
        "CNY" -> "CN¥"
        else -> cur
    }
    fun convertToBase(amount: Double, fromCur: String): Double {
        if (fromCur.equals(baseCurrency, ignoreCase = true)) return amount
        val minor = com.enwei.ledgerly.core.Money.toMinor(amount)
        return com.enwei.ledgerly.core.Money.toDouble(fxConverter.convert(minor, fromCur, baseCurrency))
    }
    val twdAmount = convertToBase(numericInput, selectedCurrency)
    val curSymbol = symbolOf(selectedCurrency)

    val scope = rememberCoroutineScope()
    val dismissThresholdPx = com.enwei.ledgerly.ui.components.PullToClose.thresholdPx(0f, density.density)
    var pullOffsetY by remember { mutableFloatStateOf(0f) }
    var isPullingDown by remember { mutableStateOf(false) }
    var crossedDismissThreshold by remember { mutableStateOf(false) }

    val amountPunch = remember { Animatable(1f) }
    LaunchedEffect(amountStr) {
        amountPunch.snapTo(1.06f)
        amountPunch.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        )
    }
    val zeroShake = remember { Animatable(0f) }
    val transferSwapPhase = remember { Animatable(0f) }
    val transferSwapRotation = remember { Animatable(0f) }
    var isSwappingTransfer by remember { mutableStateOf(false) }

    val modalOpen = showCategorySheet || showAccountSheet || showDateSheet || showMerchantSheet
    val modalBlurFraction by animateFloatAsState(
        targetValue = if (modalOpen) 0.65f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "quick_add_modal_blur",
    )

    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White
    val glassSheetTint = if (ext.isDark) colors.surfaceContainerLow.copy(alpha = 0.72f) else colors.background.copy(alpha = 0.80f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.10f) else colors.surfaceContainerLow.copy(alpha = 0.88f)
    val glassKeyTint = if (ext.isDark) Color.White.copy(alpha = 0.11f) else colors.surfaceContainerLow.copy(alpha = 0.86f)
    val glassKeySubTint = if (ext.isDark) Color.White.copy(alpha = 0.06f) else colors.surfaceContainer.copy(alpha = 0.74f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.56f
    val sheetBg = if (ext.isDark) colors.surfaceContainerHigh.copy(alpha = 0.96f) else colors.background.copy(alpha = 0.97f)
    val sheetFg = colors.onSurface
    val sheetSubtle = colors.onSurfaceVariant

    LaunchedEffect(pullOffsetY, isPullingDown) {
        if (isPullingDown) {
            val over = pullOffsetY > dismissThresholdPx
            if (over && !crossedDismissThreshold) {
                crossedDismissThreshold = true
                haptics.threshold()
            } else if (!over && crossedDismissThreshold) {
                crossedDismissThreshold = false
            }
        } else {
            crossedDismissThreshold = false
        }
    }

    val animatedPullY by animateFloatAsState(
        targetValue = pullOffsetY,
        animationSpec = if (isPullingDown) snap() else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "quick_add_pull_y",
    )
    val pullProgress = (animatedPullY / (dismissThresholdPx * 2.1f)).coerceIn(0f, 1f)
    val pullScale = 1f - pullProgress * 0.11f
    val pullCorner = (pullProgress * 36f).dp
    val topSafe = topSafeBarPadding()
    val pillGlassRim = remember(ext.isDark) { glassEdgeBrush(ext.isDark) }

    val keyGlassRim = remember(ext.isDark, colors.outline) {
        if (ext.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.04f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    colors.outline.copy(alpha = 0.14f),
                    colors.outline.copy(alpha = 0.20f),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(dismissThresholdPx, modalOpen) {
                if (modalOpen) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                        if (!change.isConsumed && overSlop.y > 12f && overSlop.y > kotlin.math.abs(overSlop.x) * 1.8f) {
                            change.consume()
                            isPullingDown = true
                            pullOffsetY = (pullOffsetY + overSlop.y).coerceAtLeast(0f)
                        }
                    }
                    if (dragStart != null && isPullingDown) {
                        verticalDrag(dragStart.id) { change ->
                            val dy = change.positionChange().y
                            change.consume()
                            pullOffsetY = (pullOffsetY + dy).coerceAtLeast(0f)
                        }
                        isPullingDown = false
                        if (pullOffsetY > dismissThresholdPx) {
                            haptics.tap()
                            onClose()
                        } else {
                            pullOffsetY = 0f
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, animatedPullY.roundToInt()) }
                .graphicsLayer {
                    scaleX = pullScale
                    scaleY = pullScale
                }
                .gestureFocusBlur(blurFraction = modalBlurFraction, maxBlur = 10.dp, minScale = 0.97f)
                .clip(RoundedCornerShape(pullCorner))
                .background(colors.background),
            contentAlignment = Alignment.Center,
        ) {
            LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) { backdropMod ->
                val mapPins = remember(merchantLocation, userLocation, merchant, twdAmount) {
                    val mLoc = merchantLocation
                    val overlapsUser = mLoc != null && userLocation != null &&
                        haversineMeters(userLocation!!, mLoc) <= 35.0
                    if (mLoc == null || overlapsUser) {
                        emptyList()
                    } else {
                        listOf(
                            MapPin(
                                id = "merchant",
                                lat = mLoc.first,
                                lon = mLoc.second,
                                label = merchant.trim(),
                                amount = twdAmount.coerceAtLeast(1.0),
                            ),
                        )
                    }
                }
                Box(modifier = backdropMod.fillMaxSize()) {
                    LedgerlyTileMap(
                        pins = mapPins,
                        selectedPinId = if (mapPins.isNotEmpty()) "merchant" else null,
                        focusTick = mapFocusTick,
                        dark = ext.isDark,
                        forestTint = ext.isDark,
                        interactive = true,
                        twoFingerTransformOnly = true,
                        showControls = false,
                        userLocation = userLocation,
                        viewportCenterYFraction = 0.25f,
                        fallbackCenter = mapCenter,
                        fallbackZoom = 16.5,
                        onUserGesture = onMapGesture,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background.copy(alpha = if (ext.isDark) 0.26f else 0.14f)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.58f)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        colors.background.copy(alpha = if (ext.isDark) 0.56f else 0.36f),
                                        colors.background.copy(alpha = if (ext.isDark) 0.90f else 0.72f),
                                    ),
                                ),
                            ),
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Upper Map Stage + Top Merchant Pill + Anchored Amount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .onGloballyPositioned { onMapAnchorBounds(it.boundsInRoot()) }
                                .clipToBounds(),
                        ) {
                            // Top Merchant / Location Chip + Recenter GPS Button
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .padding(top = topSafe, start = 18.dp, end = 18.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val merchantChip: @Composable () -> Unit = {
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        tint = glassPillTint,
                                        blurRadius = 16.dp,
                                        borderHighlightAlpha = glassBorderAlpha,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .pressableScale(
                                                pressedScale = 0.95f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.LIGHT_IMPACT,
                                                onClick = { showMerchantSheet = true },
                                            )
                                            .testTag("quick_add_merchant_chip"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("商家", "Merchant", "店舗"),
                                                tint = accentPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            FitText(
                                                text = merchant.ifBlank {
                                                    if (mode == "Income") strings.tr("收入來源", "Income source", "収入元") else strings.tr("商家 / 地點", "Merchant / Place", "店名／場所")
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                            )
                                        }
                                    }
                                }
                                val mapPinButton: @Composable () -> Unit = {
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        tint = glassPillTint,
                                        blurRadius = 16.dp,
                                        borderHighlightAlpha = glassBorderAlpha,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .pressableScale(
                                                pressedScale = 0.92f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.LIGHT_IMPACT,
                                                onClick = { showMapPinEditor = true },
                                            )
                                            .testTag("quick_add_map_pin_btn"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Rounded.EditLocationAlt,
                                                contentDescription = strings.tr("手動標記地點", "Edit Location Pin", "場所をピン留め"),
                                                tint = if (manualPinCoords != null) accentPrimary else colors.onSurface,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                }
                                val gpsButton: @Composable () -> Unit = {
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        tint = glassPillTint,
                                        blurRadius = 16.dp,
                                        borderHighlightAlpha = glassBorderAlpha,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .pressableScale(
                                                pressedScale = 0.92f,
                                                shape = CircleShape,
                                                haptic = HapticStyle.LIGHT_IMPACT,
                                                onClick = {
                                                    if (!hasLocationPerm) {
                                                        locationPermissionLauncher.launch(
                                                            arrayOf(
                                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                            ),
                                                        )
                                                    } else {
                                                        userLocation?.let {
                                                            manualPinCoords = null
                                                            mapCenter = it
                                                            merchantLocation = null
                                                        }
                                                        mapFocusTick++
                                                    }
                                                },
                                            ),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Icon(
                                                imageVector = Icons.Rounded.MyLocation,
                                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("我的位置", "My Location", "現在地"),
                                                tint = if (hasLocationPerm) accentPrimary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                }
                                if (isLeftHand) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        gpsButton()
                                        mapPinButton()
                                    }
                                    merchantChip()
                                } else {
                                    merchantChip()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        mapPinButton()
                                        gpsButton()
                                    }
                                }
                            }

                            // Legal map attribution badge above keypad sheet
                            Surface(
                                shape = CircleShape,
                                color = colors.background.copy(alpha = if (ext.isDark) 0.76f else 0.88f),
                                modifier = Modifier
                                    .align(if (isLeftHand) Alignment.BottomStart else Alignment.BottomEnd)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "© OpenFreeMap · OSM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = colors.onSurfaceVariant.copy(alpha = 0.85f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }

                            // Amount Display protected in Liquid Glass pill so digits stay legible over white map blocks
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = if (isLeftHand) Arrangement.End else Arrangement.Start,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(20.dp),
                                    tint = if (ext.isDark) colors.surfaceContainerLow.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.68f),
                                    blurRadius = 22.dp,
                                    borderHighlightAlpha = glassBorderAlpha,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .pointerInput(Unit) {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    awaitPointerEvent()
                                                }
                                            }
                                        }
                                        .graphicsLayer {
                                            translationX = zeroShake.value
                                        },
                                ) {
                                    Column(
                                        horizontalAlignment = if (isLeftHand) Alignment.End else Alignment.Start,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        val typeTitle = when (mode) {
                                            "Transfer" -> strings.transfer
                                            "IOU" -> if (iouLent) {
                                                "${strings.iou} · ${strings.tr("借出／還款", "Outflow / Repay", "貸出・返済")}"
                                            } else {
                                                "${strings.iou} · ${strings.tr("借入／收回", "Inflow / Collect", "借入・回収")}"
                                            }
                                            else -> if ((mode == "Expense" || mode == "Income") && splitOn && splitFriends.isNotEmpty()) {
                                                val n = splitFriends.size
                                                val head = when {
                                                    mode == "Income" -> strings.tr("代收", "Collected", "立替受取")
                                                    splitPayer != null -> strings.tr("${splitPayer}先付", "$splitPayer paid", "$splitPayer 立替")
                                                    else -> strings.tr("分帳", "Split", "割り勘")
                                                }
                                                val totalMinor = com.enwei.ledgerly.core.Money.toMinor(evalAmount(amountStr))
                                                if (totalMinor > 0L) {
                                                    // 直接顯示每個人的金額；零頭由我負擔
                                                    val (shares, mine) = splitPlan(totalMinor)
                                                    val m = mine / 100
                                                    val amounts = shares.map { it.second }.distinct()
                                                    when {
                                                        mine < 0L -> strings.tr("$head · 好友的金額超過總額", "$head · over the total", "$head · 合計を超えています")
                                                        splitPayer != null -> strings.tr("$head · 我分攤 $m", "$head · my share $m", "$head · 自分 $m")
                                                        n == 1 -> "$head · ${splitFriends[0]} ${shares[0].second / 100}，${strings.tr("我", "me", "自分")} $m"
                                                        amounts.size == 1 -> strings.tr("$head · 好友各 ${amounts[0] / 100}，我 $m", "$head · friends ${amounts[0] / 100} each, me $m", "$head · 友達 各${amounts[0] / 100}、自分 $m")
                                                        else -> strings.tr("$head · 好友共 ${shares.sumOf { it.second } / 100}，我 $m", "$head · friends ${shares.sumOf { it.second } / 100}, me $m", "$head · 友達 計${shares.sumOf { it.second } / 100}、自分 $m")
                                                    }
                                                } else {
                                                    strings.tr("$head · ${n + 1} 人", "$head · ${n + 1} people", "$head · ${n + 1}人")
                                                }
                                            } else if (mode == "Income") strings.income else strings.expense
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            FitText(
                                                text = typeTitle,
                                                // 右邊的按鈕先留位置，標題太長時自己縮小
                                                modifier = Modifier.weight(1f, fill = false),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentPrimary,
                                            )
                                            if (editingTxId == null && (mode == "Expense" || mode == "Income")) {
                                                when {
                                                    effectiveTripTag.isBlank() -> Surface(
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.65f)),
                                                        modifier = Modifier.pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.TOGGLE,
                                                            onClick = { showTripTagSheet = true },
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = strings.tr("# 期間標籤", "# Period", "# 期間タグ"),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                            fontWeight = FontWeight.Medium,
                                                            color = colors.onSurfaceVariant,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                    tripTagAttached -> Surface(
                                                        shape = CircleShape,
                                                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                        border = BorderStroke(0.6.dp, accentPrimary.copy(alpha = 0.35f)),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = "#$effectiveTripTag",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                                fontWeight = FontWeight.Medium,
                                                                color = accentPrimary,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                modifier = Modifier.clickable {
                                                                    haptics.tap()
                                                                    showTripTagSheet = true
                                                                },
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Rounded.Close,
                                                                contentDescription = null,
                                                                tint = accentPrimary.copy(alpha = 0.8f),
                                                                modifier = Modifier
                                                                    .size(14.dp)
                                                                    .clip(CircleShape)
                                                                    .clickable {
                                                                        haptics.toggle()
                                                                        tripTagAttached = false
                                                                    },
                                                            )
                                                        }
                                                    }
                                                    else -> Surface(
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.65f)),
                                                        modifier = Modifier.pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.TOGGLE,
                                                            onClick = { tripTagAttached = true },
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = "+ #$effectiveTripTag",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                            fontWeight = FontWeight.Medium,
                                                            color = colors.onSurfaceVariant,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            if (editingTxId != null && onRepeatAsNew != null) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                    modifier = Modifier.pressableScale(
                                                        pressedScale = 0.94f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.LIGHT_IMPACT,
                                                        onClick = onRepeatAsNew,
                                                    ),
                                                ) {
                                                    Text(
                                                        text = strings.tr("再記一筆", "Repeat", "再記録"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentPrimary,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            LiquidGlassSurface(
                                                shape = CircleShape,
                                                tint = glassPillTint,
                                                blurRadius = 12.dp,
                                                borderHighlightAlpha = glassBorderAlpha,
                                                shadowElevation = 2.dp,
                                                modifier = Modifier
                                                    .pressableScale(
                                                        pressedScale = 0.94f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.NONE,
                                                        onClick = { currencyIdx = (currencyIdx + 1) % quickCurrencies.size },
                                                    )
                                                    .testTag("quick_add_currency_toggle"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = curSymbol,
                                                        style = MaterialTheme.typography.titleSmall.tabular,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onSurface,
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.ExpandMore,
                                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("切換幣別", "Switch Currency", "通貨を切り替え"),
                                                        tint = colors.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                            val amountFontSize = when {
                                                amountStr.length <= 6 -> 34.sp
                                                amountStr.length <= 9 -> 26.sp
                                                amountStr.length <= 13 -> 21.sp
                                                else -> 17.sp
                                            }
                                            Text(
                                                text = amountStr,
                                                style = MaterialTheme.typography.displayMedium.tabular.copy(fontSize = amountFontSize),
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        scaleX = amountPunch.value
                                                        scaleY = amountPunch.value
                                                    },
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(2.5.dp)
                                                    .height(28.dp)
                                                    .clip(CircleShape)
                                                    .graphicsLayer { alpha = cursorAlpha }
                                                    .background(accentPrimary),
                                            )
                                        }
                                        if (isCalcExpr(amountStr)) {
                                            // 點「= 結果」就把算式收成結果
                                            Text(
                                                text = "= ${formatCalc(numericInput)}",
                                                style = MaterialTheme.typography.titleSmall.tabular,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentPrimary,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { amountStr = formatCalc(numericInput) }
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                        if (!selectedCurrency.equals(baseCurrency, ignoreCase = true)) {
                                            FitText(
                                                text = "≈ ${symbolOf(baseCurrency)} ${formatCalc(twdAmount)}",
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // True GPU-blurred frosted keypad dock over live map (zero white glossy streak glare)
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent()
                                        }
                                    }
                                },
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            tint = com.enwei.ledgerly.ui.components.themedPanel(0.42f, 0.52f),
                            blurRadius = 26.dp,
                            borderOverride = BorderStroke(
                                0.75.dp,
                                Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.74f),
                            ),
                            shadowElevation = 0.dp,
                            showGlossyHighlight = false,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()
                                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.Top,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                // Sliding 4-Mode Segmented Switcher
                                val modeItems = remember(strings.locale) {
                                    listOf(
                                        "Expense" to strings.expense,
                                        "Income" to strings.income,
                                        "Transfer" to strings.transfer,
                                        "IOU" to strings.iou,
                                    )
                                }
                                val selectedModeIdx = modeItems.indexOfFirst { it.first == mode }.coerceAtLeast(0)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clip(CircleShape)
                                        .background(if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                        .border(0.6.dp, glassEdgeBrush(ext.isDark), CircleShape),
                                ) {
                                    BoxWithConstraints(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp),
                                    ) {
                                        val segWidth = maxWidth / modeItems.size
                                        val pillOffset by animateDpAsState(
                                            targetValue = segWidth * selectedModeIdx,
                                            animationSpec = spring(
                                                dampingRatio = 0.80f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                            label = "mode_pill_slide",
                                        )
                                        Box(
                                            modifier = Modifier
                                                .offset(x = pillOffset)
                                                .width(segWidth)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(accentPrimary),
                                        )
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            modeItems.forEach { (itemMode, label) ->
                                                val selected = mode == itemMode
                                                val tabFg by animateColorAsState(
                                                    targetValue = if (selected) accentOnPrimary else colors.onSurfaceVariant,
                                                    animationSpec = tween(durationMillis = 160),
                                                    label = "mode_tab_fg",
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight()
                                                        .pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.NONE,
                                                            onClick = {
                                                                focusManager.clearFocus(force = true)
                                                                noteFocused = false
                                                                keyboardController?.hide()
                                                                showCategorySheet = false
                                                                showAccountSheet = false
                                                                showDateSheet = false
                                                                showMerchantSheet = false
                                                                showNoteSheet = false
                                                                showMapPinEditor = false
                                                                mode = itemMode
                                                                if (itemMode == "Income") {
                                                                    catMain = "收入"
                                                                    catSub = "薪資"
                                                                } else if (itemMode == "Expense" && catMain == "收入") {
                                                                    catMain = "餐飲"
                                                                    catSub = "餐飲"
                                                                }
                                                            },
                                                        )
                                                        .testTag("mode_tab_${itemMode.lowercase()}"),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = tabFg,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Mode-specific Context Selectors inside fixed-height Box so sheet never jumps vertically
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AnimatedContent(
                                        targetState = mode,
                                        transitionSpec = {
                                            fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                                        },
                                        label = "quick_add_mode_context",
                                    ) { activeMode ->
                                    when (activeMode) {
                                        "Transfer" -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                val centerPullPx = with(density) { 42.dp.toPx() }
                                                val swapPhase = transferSwapPhase.value
                                                // 紅綠混入主題的次要文字色，保留方向感但不刺眼
                                                val outTone = lerp(ext.destructive, colors.onSurfaceVariant, 0.45f)
                                                val inTone = lerp(ext.success, colors.onSurfaceVariant, 0.45f)
                                                // 點轉出或轉入決定「下方快選要填哪一格」；再點一次同一格開啟完整帳戶清單
                                                val openOrTarget: (String) -> Unit = { side ->
                                                    if (transferTarget == side) {
                                                        accountPickTarget = side
                                                        showAccountSheet = true
                                                    } else {
                                                        transferTarget = side
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    TransferEndPill(
                                                        label = strings.tr("轉出", "From", "出金元"),
                                                        name = transferFrom,
                                                        active = transferTarget == "from",
                                                        tint = glassPillTint,
                                                        rim = pillGlassRim,
                                                        accent = outTone,
                                                        nameColor = colors.onSurface,
                                                        labelColor = colors.onSurfaceVariant,
                                                        translationPx = centerPullPx * swapPhase,
                                                        swapPhase = swapPhase,
                                                        onClick = { openOrTarget("from") },
                                                        modifier = Modifier.weight(1f).testTag("transfer_from_button"),
                                                    )
                                                    Surface(
                                                        onClick = {
                                                            if (isSwappingTransfer) return@Surface
                                                            isSwappingTransfer = true
                                                            haptics.toggle()
                                                            scope.launch {
                                                                val rotJob = launch {
                                                                    transferSwapRotation.animateTo(
                                                                        targetValue = transferSwapRotation.value + 180f,
                                                                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                                                                    )
                                                                }
                                                                transferSwapPhase.animateTo(
                                                                    targetValue = 1f,
                                                                    animationSpec = tween(145, easing = FastOutSlowInEasing),
                                                                )
                                                                val tmp = transferFrom
                                                                transferFrom = transferTo
                                                                transferTo = tmp
                                                                // 選取框跟著帳戶一起換邊
                                                                transferTarget = if (transferTarget == "from") "to" else "from"
                                                                transferSwapPhase.animateTo(
                                                                    targetValue = 0f,
                                                                    animationSpec = spring(
                                                                        dampingRatio = 0.72f,
                                                                        stiffness = Spring.StiffnessMediumLow,
                                                                    ),
                                                                )
                                                                rotJob.join()
                                                                isSwappingTransfer = false
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(42.dp)
                                                            .testTag("transfer_swap_button"),
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.75.dp, accentPrimary.copy(alpha = 0.55f)),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.SwapHoriz,
                                                                contentDescription = strings.tr("交換帳戶", "Swap accounts", "口座を入れ替え"),
                                                                tint = accentPrimary,
                                                                modifier = Modifier.graphicsLayer {
                                                                    rotationZ = transferSwapRotation.value
                                                                    val s = 1f + 0.12f * swapPhase
                                                                    scaleX = s
                                                                    scaleY = s
                                                                },
                                                            )
                                                        }
                                                    }
                                                    TransferEndPill(
                                                        label = strings.tr("轉入", "To", "入金先"),
                                                        name = transferTo,
                                                        active = transferTarget == "to",
                                                        tint = glassPillTint,
                                                        rim = pillGlassRim,
                                                        accent = inTone,
                                                        nameColor = colors.onSurface,
                                                        labelColor = colors.onSurfaceVariant,
                                                        translationPx = -centerPullPx * swapPhase,
                                                        swapPhase = swapPhase,
                                                        onClick = { openOrTarget("to") },
                                                        modifier = Modifier.weight(1f).testTag("transfer_to_button"),
                                                    )
                                                }
                                                // 快選列：與支出、借貸同一套 4 等寬排法，「全部」固定在最右邊
                                                val sideColor = if (transferTarget == "from") outTone else inTone
                                                val targetName = if (transferTarget == "from") transferFrom else transferTo
                                                val otherName = if (transferTarget == "from") transferTo else transferFrom
                                                QuickPickRow(
                                                    items = transferQuickOrder,
                                                    isSelected = { it == targetName },
                                                    isDimmed = { it == otherName },
                                                    selectedTone = sideColor,
                                                    tint = glassPillTint,
                                                    rim = pillGlassRim,
                                                    textColor = colors.onSurface,
                                                    subtleColor = colors.onSurfaceVariant,
                                                    allLabel = strings.tr("全部", "All", "すべて"),
                                                    allTag = "transfer_all_accounts",
                                                    onPick = { accName ->
                                                        if (accName != targetName) {
                                                            haptics.tap()
                                                            if (accName == otherName) {
                                                                // 選到另一側的帳戶：兩邊互換，不會出現同一帳戶轉給自己
                                                                val tmp = transferFrom
                                                                transferFrom = transferTo
                                                                transferTo = tmp
                                                            } else if (transferTarget == "from") {
                                                                // 填好轉出後自動換到轉入，接著點一下就完成
                                                                transferFrom = accName
                                                                transferTarget = "to"
                                                            } else {
                                                                transferTo = accName
                                                            }
                                                        }
                                                    },
                                                    onAll = {
                                                        haptics.tap()
                                                        accountPickTarget = transferTarget
                                                        showAccountSheet = true
                                                    },
                                                    modifier = Modifier.testTag("transfer_quick_row"),
                                                    autoScroll = false,
                                                    leading = { chipW, chipGap ->
                                                        recentTransferPairs.forEach { (pf, pt) ->
                                                            val isCurrent = transferFrom == pf && transferTo == pt
                                                            Surface(
                                                                onClick = {
                                                                    if (!isCurrent) {
                                                                        haptics.tap()
                                                                        transferFrom = pf
                                                                        transferTo = pt
                                                                        transferTarget = "to"
                                                                    }
                                                                },
                                                                modifier = Modifier
                                                                    .width(chipW * 2 + chipGap)
                                                                    .height(42.dp)
                                                                    .testTag("transfer_recent_pair"),
                                                                shape = CircleShape,
                                                                color = if (isCurrent) accentPrimary.copy(alpha = 0.10f) else glassPillTint,
                                                                border = if (isCurrent) {
                                                                    BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.45f))
                                                                } else {
                                                                    BorderStroke(0.6.dp, pillGlassRim)
                                                                },
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    FitText(
                                                                        text = pf,
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = colors.onSurface,
                                                                        textAlign = TextAlign.Center,
                                                                        minFontSize = 10.sp,
                                                                        modifier = Modifier.weight(1f),
                                                                    )
                                                                    Icon(
                                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                                        contentDescription = null,
                                                                        tint = colors.onSurfaceVariant,
                                                                        modifier = Modifier.size(13.dp),
                                                                    )
                                                                    FitText(
                                                                        text = pt,
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = colors.onSurface,
                                                                        textAlign = TextAlign.Center,
                                                                        minFontSize = 10.sp,
                                                                        modifier = Modifier.weight(1f),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                        "IOU" -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                // Row 1: Toggle direction pill + full-width Account pill (no truncation for "國泰信用卡"/"國泰簽帳")
                                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                                val iouQuarter = (maxWidth - 7.dp * 3) / 4
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                ) {
                                                    // 借出／借入用同一種玻璃底，只靠邊框與圖示的方向色區分，不搶視線
                                                    val iouTone = if (iouLent) {
                                                        lerp(ext.destructive, colors.onSurfaceVariant, 0.45f)
                                                    } else {
                                                        lerp(ext.success, colors.onSurfaceVariant, 0.45f)
                                                    }
                                                    val dirBg by animateColorAsState(
                                                        targetValue = glassPillTint,
                                                        animationSpec = tween(200),
                                                        label = "iou_dir_bg",
                                                    )
                                                    val dirBorder = BorderStroke(0.85.dp, iouTone.copy(alpha = 0.6f))
                                                    val dirContent by animateColorAsState(
                                                        targetValue = colors.onSurface,
                                                        animationSpec = tween(200),
                                                        label = "iou_dir_content",
                                                    )
                                                    val dirIconTint by animateColorAsState(
                                                        targetValue = iouTone,
                                                        animationSpec = tween(200),
                                                        label = "iou_dir_icon",
                                                    )
                                                    val iouArrowFlip by animateFloatAsState(
                                                        targetValue = if (iouLent) 0f else 180f,
                                                        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
                                                        label = "iou_arrow_flip",
                                                    )
                                                    Surface(
                                                        onClick = {
                                                            haptics.toggle()
                                                            iouLent = !iouLent
                                                        },
                                                        modifier = Modifier
                                                            .widthIn(min = iouQuarter, max = iouQuarter * 1.48f)
                                                            .height(42.dp)
                                                            .testTag("iou_direction_button"),
                                                        shape = CircleShape,
                                                        color = dirBg,
                                                        border = dirBorder,
                                                    ) {
                                                        val iouDirLabel = if (iouLent) {
                                                            strings.tr("借出／還款", "Out / Repay", "貸出・返済")
                                                        } else {
                                                            strings.tr("借入／收回", "In / Collect", "借入・回収")
                                                        }
                                                        Row(
                                                            horizontalArrangement = Arrangement.Center,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 10.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.ArrowCircleUp,
                                                                contentDescription = iouDirLabel,
                                                                tint = dirIconTint,
                                                                modifier = Modifier
                                                                    .size(17.dp)
                                                                    .graphicsLayer { rotationZ = iouArrowFlip },
                                                            )
                                                            Spacer(Modifier.width(5.dp))
                                                            FitText(
                                                                text = iouDirLabel,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = dirContent,
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            accountPickTarget = "iou-acc"
                                                            showAccountSheet = true
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(42.dp)
                                                            .testTag("iou_account_button"),
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, pillGlassRim),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 13.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = strings.tr("帳戶", "Account", "口座"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.onSurfaceVariant,
                                                            )
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            ) {
                                                                FitText(
                                                                    text = iouAccount,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = colors.onSurface,
                                                                )
                                                                Icon(
                                                                    imageVector = Icons.Rounded.ExpandMore,
                                                                    contentDescription = null,
                                                                    tint = colors.onSurfaceVariant,
                                                                    modifier = Modifier.size(15.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                }
                                                // Row 2：好友快選，排法與帳戶列相同，「全部」固定在最右邊
                                                val iouContacts = remember(state.friends, iouContact) {
                                                    val base = state.friends.map { it.name }
                                                    (if (iouContact.isNotBlank() && iouContact !in base) listOf(iouContact) + base else base).distinct()
                                                }
                                                QuickPickRow(
                                                    items = iouContacts,
                                                    isSelected = { it == iouContact },
                                                    selectedTone = accentPrimary,
                                                    tint = glassPillTint,
                                                    rim = pillGlassRim,
                                                    textColor = colors.onSurface,
                                                    subtleColor = colors.onSurfaceVariant,
                                                    allLabel = strings.tr("全部", "All", "すべて"),
                                                    allTag = "iou_contact_button",
                                                    onPick = { name ->
                                                        haptics.tap()
                                                        pickedContact = name
                                                    },
                                                    onAll = {
                                                        haptics.tap()
                                                        accountPickTarget = "iou-contact"
                                                        showAccountSheet = true
                                                    },
                                                )
                                            }
                                        }
                                        else -> {
                                            val splitActive = (mode == "Expense" || mode == "Income") && splitOn
                                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                                    val splitW = (maxWidth - 7.dp * 3) / 4
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Surface(
                                                            onClick = {
                                                                haptics.tap()
                                                                showCategorySheet = true
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(42.dp)
                                                                .testTag("category_picker_button"),
                                                            shape = CircleShape,
                                                            color = glassPillTint,
                                                            border = BorderStroke(0.6.dp, pillGlassRim),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                val hideRedundantIncomeMain = mode == "Income" &&
                                                                    (catMain == "收入" || catMain.equals(strings.income, ignoreCase = true)) &&
                                                                    catSub.isNotBlank() && catSub != catMain
                                                                val catLabel = when {
                                                                    hideRedundantIncomeMain -> catSub
                                                                    catSub.isNotBlank() && catSub != catMain -> {
                                                                        if (catMain.length + catSub.length > 5) catSub else "$catMain·$catSub"
                                                                    }
                                                                    else -> catMain
                                                                }
                                                                Row(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.LocalCafe,
                                                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("分類", "Category", "カテゴリ"),
                                                                        tint = accentPrimary,
                                                                        modifier = Modifier.size(15.dp),
                                                                    )
                                                                    FitText(
                                                                        text = catLabel,
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = colors.onSurface,
                                                                    )
                                                                }
                                                                Icon(
                                                                    imageVector = Icons.Rounded.ExpandMore,
                                                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("更換分類", "Change category", "カテゴリを変更"),
                                                                    tint = colors.onSurfaceVariant,
                                                                    modifier = Modifier.size(15.dp),
                                                                )
                                                            }
                                                        }

                                                        Surface(
                                                            onClick = {
                                                                haptics.tap()
                                                                if (mode == "Expense" && splitActive && splitPayer != null) {
                                                                    accountPickTarget = "split-contact"
                                                                } else {
                                                                    returnToSplitAfterAcc = false
                                                                    accountPickTarget = "quick"
                                                                }
                                                                showAccountSheet = true
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(42.dp)
                                                                .testTag("split_account_source_button"),
                                                            shape = CircleShape,
                                                            color = glassPillTint,
                                                            border = BorderStroke(0.6.dp, pillGlassRim),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                                                        contentDescription = null,
                                                                        tint = accentPrimary,
                                                                        modifier = Modifier.size(15.dp),
                                                                    )
                                                                    FitText(
                                                                        text = if (mode == "Expense" && splitActive && splitPayer != null) {
                                                                            strings.tr("${splitPayer}付", "$splitPayer", "$splitPayer")
                                                                        } else selectedAccount,
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = colors.onSurface,
                                                                    )
                                                                }
                                                                Icon(
                                                                    imageVector = Icons.Rounded.ExpandMore,
                                                                    contentDescription = null,
                                                                    tint = colors.onSurfaceVariant,
                                                                    modifier = Modifier.size(15.dp),
                                                                )
                                                            }
                                                        }

                                                        Surface(
                                                            onClick = {
                                                                haptics.toggle()
                                                                splitOn = !splitOn
                                                            },
                                                            modifier = Modifier
                                                                .width(splitW)
                                                                .height(42.dp)
                                                                .testTag("split_toggle_button"),
                                                            shape = CircleShape,
                                                            color = if (splitActive) accentPrimary.copy(alpha = 0.14f) else glassPillTint,
                                                            border = if (splitActive) {
                                                                BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.6f))
                                                            } else {
                                                                BorderStroke(0.6.dp, pillGlassRim)
                                                            },
                                                        ) {
                                                            Row(
                                                                horizontalArrangement = Arrangement.Center,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.People,
                                                                    contentDescription = null,
                                                                    tint = if (splitActive) accentPrimary else colors.onSurfaceVariant,
                                                                    modifier = Modifier.size(15.dp),
                                                                )
                                                                Spacer(Modifier.width(4.dp))
                                                                Text(
                                                                    text = strings.tr("分帳", "Split", "割り勘"),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = colors.onSurface,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                AnimatedContent(
                                                    targetState = splitActive,
                                                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                                                    label = "quick_add_row2_split",
                                                ) { showSplitRow ->
                                                    if (showSplitRow) {
                                                        // 分帳開啟：第二列換成好友多選（不自動預選，也不塞假好友）
                                                        val splitPool = remember(state.friends, splitFriends, sessionCustomContacts, state.cloudFriends, friendLinkTick) {
                                                            // 已對應 App 好友的排前面（分帳會同步給對方）
                                                            val base = state.friends.sortedBy { if (com.enwei.ledgerly.data.Friends.uidOf(it.accountId) != null) 0 else 1 }
                                                                .map { it.name }
                                                            (sessionCustomContacts.filter { it !in base } + splitFriends.filter { it !in base } + base).distinct()
                                                        }
                                                        QuickPickRow(
                                                            items = splitPool,
                                                            isSelected = { it in splitFriends },
                                                            selectedTone = accentPrimary,
                                                            tint = glassPillTint,
                                                            rim = pillGlassRim,
                                                            textColor = colors.onSurface,
                                                            subtleColor = colors.onSurfaceVariant,
                                                            allLabel = strings.tr("分攤", "Split", "分担"),
                                                            allTag = "split_friends_all",
                                                            onPick = { name ->
                                                                haptics.tap()
                                                                splitFriends = if (name in splitFriends) splitFriends - name else splitFriends + name
                                                            },
                                                            onAll = {
                                                                haptics.tap()
                                                                accountPickTarget = "split-contact"
                                                                showAccountSheet = true
                                                            },
                                                            modifier = Modifier.testTag("split_friend_row"),
                                                        )
                                                    } else {
                                                        QuickPickRow(
                                                            items = accountNames,
                                                            isSelected = { it == selectedAccount },
                                                            selectedTone = accentPrimary,
                                                            tint = glassPillTint,
                                                            rim = pillGlassRim,
                                                            textColor = colors.onSurface,
                                                            subtleColor = colors.onSurfaceVariant,
                                                            allLabel = strings.tr("全部", "All", "すべて"),
                                                            allTag = "acc_all_button",
                                                            showAllButton = false,
                                                            onPick = { name ->
                                                                haptics.tap()
                                                                selectedAccount = name
                                                            },
                                                            onAll = {
                                                                haptics.tap()
                                                                accountPickTarget = "quick"
                                                                showAccountSheet = true
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    }
                                }

                                // Date+Time + Thumb-Zone Location Pill + Note Row (mirrored for handedness)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val dateChip: @Composable () -> Unit = {
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                showDateSheet = true
                                            },
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("date_time_button"),
                                            shape = RoundedCornerShape(15.dp),
                                            color = glassPillTint,
                                            border = BorderStroke(0.6.dp, pillGlassRim),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Schedule,
                                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("日期與時間", "Date and Time", "日時"),
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = "${dateIso.substring(5).replace("-", "/")} $timeText",
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    color = colors.onSurface,
                                                )
                                            }
                                        }
                                    }
                                    val locThumbBtn: @Composable () -> Unit = {
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                showMerchantSheet = true
                                            },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .testTag("quick_add_thumb_location"),
                                            shape = RoundedCornerShape(15.dp),
                                            color = glassPillTint,
                                            border = BorderStroke(0.6.dp, pillGlassRim),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("地點", "Place", "場所"),
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                    val allScoredNotes = remember(state.transactions, catMain, catSub, merchant) {
                                        val mKey = merchant.trim()
                                        val scoreMap = LinkedHashMap<String, Pair<Int, Int>>() // note -> (score, firstSeenIdx)
                                        state.transactions.forEachIndexed { idx, tx ->
                                            val n = tx.note.trim()
                                            if (n.isBlank() || n.endsWith(" FX") || Regex("^[^，,\\n]{1,24}\\s?先付(?:（總額[^）]*）)?$").matches(n)) return@forEachIndexed
                                            val prev = scoreMap[n]
                                            val contextBonus = when {
                                                mKey.isNotBlank() && tx.merchantLocation.trim().equals(mKey, ignoreCase = true) -> 100
                                                catSub.isNotBlank() && tx.categorySub == catSub -> 20
                                                catMain.isNotBlank() && tx.categoryMain == catMain -> 8
                                                else -> 1
                                            }
                                            if (prev == null) {
                                                scoreMap[n] = contextBonus to idx
                                            } else {
                                                scoreMap[n] = (prev.first + contextBonus) to minOf(prev.second, idx)
                                            }
                                        }
                                        scoreMap.entries
                                            .sortedWith(compareByDescending<Map.Entry<String, Pair<Int, Int>>> { it.value.first }.thenBy { it.value.second })
                                            .map { it.key }
                                    }
                                    val suggestedNotes = remember(allScoredNotes) { allScoredNotes.take(12) }
                                    val inlineNoteCompletion = remember(noteFocused, note, allScoredNotes) {
                                        val q = note.trim()
                                        if (!noteFocused || q.isEmpty()) null
                                        else allScoredNotes.firstOrNull { cand ->
                                            cand.startsWith(q, ignoreCase = true) && cand.length > q.length
                                        } ?: allScoredNotes.firstOrNull { cand ->
                                            cand.contains(q, ignoreCase = true) && !cand.equals(q, ignoreCase = true)
                                        }
                                    }
                                    val inlineIsPrefix = inlineNoteCompletion != null &&
                                        inlineNoteCompletion.startsWith(note, ignoreCase = true)
                                    val noteBox: @Composable (Modifier) -> Unit = { mod ->
                                        Surface(
                                            modifier = mod.height(44.dp),
                                            shape = RoundedCornerShape(15.dp),
                                            color = glassPillTint,
                                            border = BorderStroke(0.6.dp, pillGlassRim),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(start = 11.dp, end = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.EditNote,
                                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("備註", "Note", "メモ"),
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                                    if (note.isEmpty()) {
                                                        Text(
                                                            text = strings.addNoteHint,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                                            maxLines = 1,
                                                        )
                                                    } else if (inlineNoteCompletion != null && inlineIsPrefix) {
                                                        val ghostText = androidx.compose.ui.text.buildAnnotatedString {
                                                            pushStyle(androidx.compose.ui.text.SpanStyle(color = Color.Transparent))
                                                            append(inlineNoteCompletion.take(note.length))
                                                            pop()
                                                            pushStyle(androidx.compose.ui.text.SpanStyle(color = colors.onSurfaceVariant.copy(alpha = 0.44f)))
                                                            append(inlineNoteCompletion.substring(note.length))
                                                            pop()
                                                        }
                                                        Text(
                                                            text = ghostText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Clip,
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = noteField,
                                                        onValueChange = { tfv ->
                                                            noteField = tfv
                                                            note = tfv.text
                                                        },
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                                                        cursorBrush = SolidColor(accentPrimary),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onFocusChanged { noteFocused = it.isFocused }
                                                            .testTag("quick_add_note_input"),
                                                    )
                                                }
                                                if (inlineNoteCompletion != null) {
                                                    if (inlineIsPrefix) {
                                                        Surface(
                                                            onClick = {
                                                                haptics.tap()
                                                                note = inlineNoteCompletion
                                                                noteField = TextFieldValue(inlineNoteCompletion, TextRange(inlineNoteCompletion.length))
                                                                focusManager.clearFocus(force = true)
                                                                noteFocused = false
                                                                keyboardController?.hide()
                                                            },
                                                            shape = CircleShape,
                                                            color = accentPrimary.copy(alpha = 0.16f),
                                                            modifier = Modifier.size(26.dp),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = strings.tr("套用推薦", "Accept suggestion", "候補を適用"),
                                                                    tint = accentPrimary,
                                                                    modifier = Modifier.size(15.dp),
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        Surface(
                                                            onClick = {
                                                                haptics.tap()
                                                                note = inlineNoteCompletion
                                                                noteField = TextFieldValue(inlineNoteCompletion, TextRange(inlineNoteCompletion.length))
                                                                focusManager.clearFocus(force = true)
                                                                noteFocused = false
                                                                keyboardController?.hide()
                                                            },
                                                            shape = CircleShape,
                                                            color = accentPrimary.copy(alpha = 0.14f),
                                                            border = BorderStroke(0.5.dp, accentPrimary.copy(alpha = 0.35f)),
                                                            modifier = Modifier.widthIn(max = 112.dp).height(26.dp),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 7.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            ) {
                                                                Text(
                                                                    text = inlineNoteCompletion,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = colors.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f, fill = false),
                                                                )
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = strings.tr("套用推薦", "Accept suggestion", "候補を適用"),
                                                                    tint = accentPrimary,
                                                                    modifier = Modifier.size(13.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                } else if (suggestedNotes.isNotEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                haptics.tap()
                                                                focusManager.clearFocus(force = true)
                                                                noteFocused = false
                                                                keyboardController?.hide()
                                                                showNoteSheet = true
                                                            },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.History,
                                                            contentDescription = strings.tr("常用備註", "Recent notes", "よく使うメモ"),
                                                            tint = colors.onSurfaceVariant.copy(alpha = 0.80f),
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (isLeftHand) {
                                        noteBox(Modifier.weight(1f))
                                        locThumbBtn()
                                        dateChip()
                                    } else {
                                        dateChip()
                                        locThumbBtn()
                                        noteBox(Modifier.weight(1f))
                                    }
                                }
                                } // end upper dock controls

                                // 4x4 Ergonomic Frosted Keypad (exact pixel-locked slot so dock never oscillates with IME)
                                if (keypadSlotPx > 0.5f) {
                                val keypadAlpha = ((keypadReveal - 0.15f) / 0.85f).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(keypadSlotDp)
                                        .clipToBounds(),
                                ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .height(216.dp)
                                        .graphicsLayer { alpha = keypadAlpha },
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    val actionCol: @Composable () -> Unit = {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.75.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.92f,
                                                        shape = RoundedCornerShape(16.dp),
                                                        haptic = HapticStyle.KEY_TICK,
                                                        onClick = {
                                                            amountStr = if (amountStr.length <= 1) "0" else amountStr.dropLast(1)
                                                        },
                                                    )
                                                    .testTag("key_backspace"),
                                                shape = RoundedCornerShape(16.dp),
                                                color = glassKeySubTint,
                                                border = BorderStroke(0.6.dp, keyGlassRim),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("刪除一個數字", "Backspace", "1文字削除"),
                                                        tint = colors.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.75.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.92f,
                                                        shape = RoundedCornerShape(16.dp),
                                                        haptic = HapticStyle.RIGID_IMPACT,
                                                        onClick = { amountStr = "0" },
                                                    )
                                                    .testTag("key_clear"),
                                                shape = RoundedCornerShape(16.dp),
                                                color = glassKeySubTint,
                                                border = BorderStroke(0.6.dp, keyGlassRim),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "C",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.5.dp)
                                                    .pressableScale(
                                                        pressedScale = 0.95f,
                                                        shape = RoundedCornerShape(16.dp),
                                                        haptic = HapticStyle.NONE,
                                                        onClick = {
                                                            if (hasSaved) return@pressableScale
                                                            val freshNum = evalAmount(amountStr)
                                                            val freshTwd = convertToBase(freshNum, selectedCurrency)
                                                            if (freshTwd <= 0.0) {
                                                                haptics.warning()
                                                                scope.launch {
                                                                    val shakePx = with(density) { 10.dp.toPx() }
                                                                    for (offset in listOf(-shakePx, shakePx, -shakePx * 0.6f, shakePx * 0.4f, 0f)) {
                                                                        zeroShake.animateTo(offset, tween(45))
                                                                    }
                                                                }
                                                                return@pressableScale
                                                            }
                                                            if ((mode == "Expense" || mode == "Income") && splitOn && splitFriends.isEmpty()) {
                                                                // 開了分帳卻沒選好友：原本會悄悄存成一般支出，現在先停下來提醒
                                                                haptics.warning()
                                                                android.widget.Toast.makeText(
                                                                    ctx,
                                                                    strings.tr("還沒選要分帳的好友，選好再儲存就可以了", "Pick who to split with, then save", "割り勘する友達を選んでから保存してください"),
                                                                    android.widget.Toast.LENGTH_SHORT,
                                                                ).show()
                                                                scope.launch {
                                                                    val shakePx = with(density) { 10.dp.toPx() }
                                                                    for (offset in listOf(-shakePx, shakePx, -shakePx * 0.6f, shakePx * 0.4f, 0f)) {
                                                                        zeroShake.animateTo(offset, tween(45))
                                                                    }
                                                                }
                                                                return@pressableScale
                                                            }
                                                            val missing = when {
                                                                mode == "Transfer" && transferFrom == transferTo ->
                                                                    strings.tr("轉出和轉入是同一個帳戶，換一個就能儲存", "Pick two different accounts to save", "別々の口座を選ぶと保存できます")
                                                                mode == "IOU" && iouContact.isBlank() ->
                                                                    strings.tr("還沒選往來的對象，選好再儲存就可以了", "Pick a person, then save", "相手を選んでから保存してください")
                                                                else -> null
                                                            }
                                                            if (missing != null) {
                                                                haptics.warning()
                                                                android.widget.Toast.makeText(ctx, missing, android.widget.Toast.LENGTH_SHORT).show()
                                                                return@pressableScale
                                                            }
                                                            val isSplit = (mode == "Expense" || mode == "Income") && splitOn && splitFriends.isNotEmpty()
                                                            if (isSplit && splitPlan(com.enwei.ledgerly.core.Money.toMinor(freshNum)).second < 0L) {
                                                                // 好友的自訂金額加起來超過總額：不存，請使用者調整
                                                                haptics.warning()
                                                                scope.launch {
                                                                    val shakePx = with(density) { 10.dp.toPx() }
                                                                    for (offset in listOf(-shakePx, shakePx, -shakePx * 0.6f, shakePx * 0.4f, 0f)) {
                                                                        zeroShake.animateTo(offset, tween(45))
                                                                    }
                                                                }
                                                                return@pressableScale
                                                            }
                                                            if (isSplit && splitPayer != null && splitPlan(com.enwei.ledgerly.core.Money.toMinor(freshNum)).second <= 0L) {
                                                                haptics.warning()
                                                                android.widget.Toast.makeText(
                                                                    ctx,
                                                                    strings.tr("這筆目前沒有你要分攤的金額，填上你的部分就能儲存", "Add your share to save this split", "自分の負担額を入力すると保存できます"),
                                                                    android.widget.Toast.LENGTH_SHORT,
                                                                ).show()
                                                                return@pressableScale
                                                            }
                                                            hasSaved = true
                                                            haptics.confirm()
                                                            val kind = when (mode) {
                                                                "Income" -> "INCOME"
                                                                "Transfer" -> "TRANSFER"
                                                                "IOU" -> "IOU"
                                                                else -> if (isSplit) "SPLIT" else "EXPENSE"
                                                            }.let { k -> if (k == "INCOME" && isSplit) "SPLIT_IN" else k
                                                            }
                                                            val fxNote = if (!selectedCurrency.equals(baseCurrency, ignoreCase = true)) {
                                                                "${curSymbol}${formatCalc(freshNum)} FX"
                                                            } else {
                                                                ""
                                                            }
                                                            val rawNote = note.trim().ifBlank { fxNote }
                                                            val finalNote = if (tripTagAttached && effectiveTripTag.isNotBlank() && !rawNote.contains("#$effectiveTripTag", ignoreCase = true)) {
                                                                if (rawNote.isBlank()) "#$effectiveTripTag" else "$rawNote #$effectiveTripTag"
                                                            } else rawNote
                                                            onSave(
                                                                kind,
                                                                freshTwd,
                                                                merchant,
                                                                catMain,
                                                                catSub,
                                                                when (kind) {
                                                                    "TRANSFER" -> transferFrom
                                                                    "IOU" -> iouAccount
                                                                    else -> selectedAccount
                                                                },
                                                                if (kind == "TRANSFER") transferTo else "",
                                                                iouLent,
                                                                if (kind.startsWith("SPLIT")) splitPayload(freshTwd, freshNum) else iouContact,
                                                                dateIso,
                                                                timeText,
                                                                finalNote,
                                                                manualPinCoords?.first,
                                                                manualPinCoords?.second,
                                                                initialCurrency.isNotBlank() && !initialCurrency.equals(baseCurrency, ignoreCase = true) &&
                                                                    selectedCurrency.equals(initialCurrency, ignoreCase = true) && freshNum == evalAmount(initialAmount),
                                                            )
                                                            onClose()
                                                        },
                                                    )
                                                    .testTag("save_transaction_button"),
                                                shape = RoundedCornerShape(16.dp),
                                                color = accentPrimary,
                                                contentColor = accentOnPrimary,
                                                border = BorderStroke(
                                                    0.6.dp,
                                                    Brush.verticalGradient(
                                                        listOf(Color.White.copy(alpha = 0.50f), Color.Transparent),
                                                    ),
                                                ),
                                                shadowElevation = 6.dp,
                                            ) {
                                                Column(
                                                    modifier = Modifier.background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                                                        ),
                                                    ),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("儲存", "Save Transaction", "保存"),
                                                        modifier = Modifier.size(26.dp),
                                                    )
                                                    Text(
                                                        text = if (editingTxId != null) {
                                                            if (editingTxId != null) strings.tr("更新", "Update", "更新") else strings.saveLabel
                                                        } else {
                                                            strings.saveLabel
                                                        },
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val numpadGrid: @Composable () -> Unit = {
                                        val keys = listOf(
                                            listOf("7", "8", "9"),
                                            listOf("4", "5", "6"),
                                            listOf("1", "2", "3"),
                                            listOf("00", "0", "."),
                                        )
                                        val ops = listOf("÷", "×", "−", "+")
                                        Column(
                                            modifier = Modifier.weight(4f),
                                            verticalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            keys.forEachIndexed { rowIdx, row0 ->
                                                val row = row0 + ops[rowIdx]
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                ) {
                                                    row.forEach { key ->
                                                        val isOp = key in ops
                                                        val isSecondary = key == "00" || key == "." || isOp
                                                        Surface(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .fillMaxSize()
                                                                .pressableScale(
                                                                    pressedScale = 0.92f,
                                                                    shape = RoundedCornerShape(16.dp),
                                                                    haptic = HapticStyle.KEY_TICK,
                                                                    onClick = { amountStr = appendKey(amountStr, key) },
                                                                )
                                                                .testTag("key_$key"),
                                                            shape = RoundedCornerShape(16.dp),
                                                            color = if (isSecondary) glassKeySubTint else glassKeyTint,
                                                            border = BorderStroke(0.6.dp, keyGlassRim),
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Text(
                                                                    text = key,
                                                                    style = MaterialTheme.typography.headlineSmall.tabular,
                                                                    color = if (isOp) accentPrimary else colors.onSurface,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (isLeftHand) {
                                        actionCol()
                                        numpadGrid()
                                    } else {
                                        numpadGrid()
                                        actionCol()
                                    }
                                }
                                }
                                } // end IME-synced keypad
                            }
                        }
                    }
                }
            }
        } // end animated card Box

        AnimatedVisibility(
            visible = isPullingDown && pullOffsetY > 24f,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.9f, animationSpec = tween(120)),
            exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f, animationSpec = tween(110)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topSafe + 6.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (crossedDismissThreshold) accentPrimary else sheetBg,
                border = BorderStroke(
                    0.65.dp,
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (ext.isDark) 0.20f else 0.72f),
                            Color.Transparent,
                        ),
                    ),
                ),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (crossedDismissThreshold) accentOnPrimary else colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (crossedDismissThreshold) strings.releaseToClose else strings.pullToClose,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (crossedDismissThreshold) accentOnPrimary else colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

    var catEditMode by remember { mutableStateOf(false) }
    var selectedDeleteCatIds by remember { mutableStateOf(emptySet<Long>()) }
    var showConfirmCatDelete by remember { mutableStateOf(false) }
    var showAddMainCatDialog by remember { mutableStateOf(false) }
    var newMainCatInput by remember { mutableStateOf("") }
    var newSubCatInput by remember { mutableStateOf("") }

    QuickAddGlassOverlay(
        visible = showCategorySheet,
        onDismiss = {
            catEditMode = false
            selectedDeleteCatIds = emptySet()
            showCategorySheet = false
        },
        sheetColor = sheetBg,
        contentColor = sheetFg,
        isDark = ext.isDark,
    ) {
        val isInc = mode == "Income"
        val roomCats = state.categories.filter {
            it.kind.name == (if (isInc) "INCOME" else "EXPENSE")
        }
        val mainEntities = remember(roomCats) {
            roomCats.filter { it.parentId == null }.sortedBy { it.sortOrder }
        }
        val tree = remember(roomCats, mode) {
            if (roomCats.isEmpty()) DEFAULT_CATEGORY_TREE
            else {
                val map = linkedMapOf<String, List<String>>()
                mainEntities.forEach { p ->
                    val kids = roomCats.filter { it.parentId == p.id }.sortedBy { it.sortOrder }.map { it.name }
                    map[p.name] = kids.ifEmpty { listOf(p.name) }
                }
                if (map.isEmpty()) DEFAULT_CATEGORY_TREE else map
            }
        }
        var activeMain by remember(tree) {
            mutableStateOf(if (catMain in tree) catMain else tree.keys.first())
        }
        val activeMainEntity = remember(mainEntities, activeMain) {
            mainEntities.firstOrNull { it.name == activeMain }
        }
        val currentSubEntities = remember(roomCats, activeMainEntity) {
            activeMainEntity?.let { p ->
                roomCats.filter { it.parentId == p.id }.sortedBy { it.sortOrder }
            }.orEmpty()
        }
        var search by remember { mutableStateOf("") }

        val catRowHeightPx = with(density) { 48.dp.toPx() }
        var draggingCatId by remember { mutableStateOf<Long?>(null) }
        var catDragOriginIdx by remember { mutableStateOf(-1) }
        var catDragTargetIdx by remember { mutableStateOf(-1) }
        var catDragOffsetPx by remember { mutableFloatStateOf(0f) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (catEditMode) {
                        strings.tr("編輯分類", "Edit Categories", "カテゴリ編集")
                    } else {
                        strings.tr("選擇分類", "Category", "カテゴリ")
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = sheetFg,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    // 標題讓位給右邊的按鈕，按鈕永遠保持一行
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (catEditMode && selectedDeleteCatIds.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = colors.error.copy(alpha = 0.18f),
                            border = BorderStroke(0.7.dp, colors.error.copy(alpha = 0.50f)),
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.WARNING,
                                onClick = { showConfirmCatDelete = true },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("刪除選取的分類", "Delete selected categories", "選択したカテゴリを削除"),
                                    tint = colors.error,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.tr("刪除 (${selectedDeleteCatIds.size})", "Delete (${selectedDeleteCatIds.size})", "削除 (${selectedDeleteCatIds.size})"),
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.error,
                                )
                            }
                        }
                    }
                    if (catEditMode && selectedDeleteCatIds.isEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, accentPrimary.copy(alpha = 0.50f)),
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = {
                                    newMainCatInput = ""
                                    showAddMainCatDialog = true
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("新增主分類", "Add main category", "メインカテゴリを追加"),
                                    tint = accentPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.tr("主分類", "Main", "大分類"),
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (catEditMode) accentPrimary else glassPillTint,
                        border = if (catEditMode) null else BorderStroke(0.6.dp, pillGlassRim),
                        modifier = Modifier
                            .pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = {
                                    catEditMode = !catEditMode
                                    if (!catEditMode) {
                                        selectedDeleteCatIds = emptySet()
                                    } else {
                                        search = ""
                                    }
                                },
                            )
                            .testTag("manage_categories_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (catEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (catEditMode) "Done editing" else "Edit Categories",
                                tint = if (catEditMode) accentOnPrimary else sheetFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (catEditMode) strings.tr("完成", "Done", "完了") else strings.tr("編輯", "Edit", "編集"),
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (catEditMode) accentOnPrimary else sheetFg,
                            )
                        }
                    }
                }
            }
            if (!catEditMode) {
                Surface(
                    shape = CircleShape,
                    color = glassPillTint,
                    border = BorderStroke(0.6.dp, pillGlassRim),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("搜尋分類", "Search categories", "カテゴリを検索"), tint = sheetSubtle)
                        Box(modifier = Modifier.weight(1f)) {
                            if (search.isEmpty()) {
                                Text(
                                    text = strings.tr("搜尋分類", "Search categories", "分類を検索"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sheetSubtle.copy(alpha = 0.72f),
                                )
                            }
                            BasicTextField(
                                value = search,
                                onValueChange = { search = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = sheetFg),
                                cursorBrush = SolidColor(accentPrimary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                // 和搜尋列同高：長按進入編輯時下面的分類不會往上跳、手指下的那顆不會跑掉
                Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
                    Text(
                        text = strings.tr("點選要刪除的分類，長按拖曳排序", "Tap to select for deleting, hold and drag to reorder", "タップで選択、長押しでドラッグして並べ替え"),
                        style = MaterialTheme.typography.labelSmall,
                        color = sheetSubtle,
                    )
                }
            }
            // 主分類一列、子分類三欄格：選分類和編輯共用同一個版面
            val mainChips = remember(mainEntities, tree) {
                if (mainEntities.isNotEmpty()) mainEntities.map { EditChip("m${it.id}", it.id, it.name) }
                else tree.keys.map { EditChip("m_$it", null, it) }
            }
            val enterEdit: (EditChip) -> Unit = {
                if (!catEditMode) {
                    catEditMode = true
                    search = ""
                }
            }
            val toggleSel: (Long) -> Unit = { id ->
                selectedDeleteCatIds = if (id in selectedDeleteCatIds) selectedDeleteCatIds - id else selectedDeleteCatIds + id
            }
            ReorderableChips(
                items = mainChips,
                editMode = catEditMode,
                selected = selectedDeleteCatIds,
                grid = false,
                activeKey = mainChips.firstOrNull { it.label == activeMain }?.key,
                accent = accentPrimary,
                onAccent = accentOnPrimary,
                fg = sheetFg,
                pillTint = glassPillTint,
                rim = pillGlassRim,
                moreText = { "" },
                onTap = { c ->
                    val main = c.label
                    if (catEditMode) {
                        // 編輯中：點別的主分類是切過去看它的子分類，再點一次目前這個才是選取
                        if (activeMain == main && c.id != null) toggleSel(c.id) else activeMain = main
                    } else {
                        val hasSubs = (tree[main] ?: emptyList()).any { it != main }
                        if (!hasSubs || activeMain == main) {
                            catMain = main
                            catSub = main
                            showCategorySheet = false
                        }
                        activeMain = main
                    }
                },
                onLongPress = { c -> enterEdit(c); activeMain = c.label },
                onReorder = { list ->
                    val byId = mainEntities.associateBy { it.id }
                    onReorderCategories(list.mapNotNull { it.id?.let(byId::get) })
                },
                onDropNoMove = { c -> c.id?.let { if (it !in selectedDeleteCatIds) toggleSel(it) } },
                onMoved = { c -> c.id?.let { selectedDeleteCatIds = selectedDeleteCatIds - it } },
            )

            val realSubs = (tree[activeMain] ?: emptyList()).filter { it != activeMain }
            val subChips = remember(catEditMode, currentSubEntities, realSubs, activeMain, search) {
                if (catEditMode) {
                    currentSubEntities.map { EditChip("s${it.id}", it.id, it.name) }
                } else if (realSubs.isEmpty()) {
                    emptyList()
                } else {
                    // 有子分類時第一格是主分類本身（「全部…」），可以直接選
                    val idByName = currentSubEntities.associate { it.name to it.id }
                    (listOf(activeMain) + realSubs)
                        .filter { search.isBlank() || it.contains(search, ignoreCase = true) }
                        .map { n ->
                            if (n == activeMain) EditChip("all_$n", null, strings.tr("全部$n", "All $n", "$n 全般"))
                            else EditChip(idByName[n]?.let { "s$it" } ?: "n_$n", idByName[n], n)
                        }
                }
            }
            if (subChips.isNotEmpty()) {
                ReorderableChips(
                    items = subChips,
                    editMode = catEditMode,
                    selected = selectedDeleteCatIds,
                    grid = true,
                    activeKey = if (catMain == activeMain) subChips.firstOrNull { (if (it.id == null) activeMain else it.label) == catSub }?.key else null,
                    accent = accentPrimary,
                    onAccent = accentOnPrimary,
                    fg = sheetFg,
                    pillTint = glassPillTint,
                    rim = pillGlassRim,
                    moreText = { n -> if (n > 0) strings.tr("往下還有 $n 個", "$n more below", "下にあと $n 件") else strings.tr("往下還有更多", "More below", "下にまだあります") },
                    onTap = { c ->
                        if (catEditMode) {
                            c.id?.let(toggleSel)
                        } else {
                            catMain = activeMain
                            catSub = if (c.id == null && c.key.startsWith("all_")) activeMain else c.label
                            showCategorySheet = false
                        }
                    },
                    onLongPress = enterEdit,
                    onReorder = { list ->
                        val byId = currentSubEntities.associateBy { it.id }
                        onReorderCategories(list.mapNotNull { it.id?.let(byId::get) })
                    },
                    onDropNoMove = { c -> c.id?.let { if (it !in selectedDeleteCatIds) toggleSel(it) } },
                    onMoved = { c -> c.id?.let { selectedDeleteCatIds = selectedDeleteCatIds - it } },
                )
            } else if (catEditMode) {
                Text(
                    text = strings.tr("「$activeMain」還沒有子分類", "No subcategories in $activeMain yet", "「$activeMain」に小分類はまだありません"),
                    style = MaterialTheme.typography.bodySmall,
                    color = sheetSubtle,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            if (catEditMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.6.dp, pillGlassRim),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (newSubCatInput.isEmpty()) {
                                FitText(
                                    text = strings.tr("+ 新增「$activeMain」子分類", "+ Add $activeMain subcategory", "+「$activeMain」に小分類を追加"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sheetSubtle.copy(alpha = 0.72f),
                                )
                            }
                            BasicTextField(
                                value = newSubCatInput,
                                onValueChange = { newSubCatInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(color = sheetFg),
                                cursorBrush = SolidColor(accentPrimary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (newSubCatInput.isNotBlank()) accentPrimary else glassPillTint,
                        modifier = Modifier
                            .height(42.dp)
                            .pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = {
                                    val sub = newSubCatInput.trim()
                                    if (sub.isNotBlank()) {
                                        onAddCategory(isInc, activeMain, sub)
                                        newSubCatInput = ""
                                        haptics.confirm()
                                    }
                                },
                            ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.tr("新增", "Add", "追加"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (newSubCatInput.isNotBlank()) accentOnPrimary else sheetSubtle,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showConfirmCatDelete) {
        com.enwei.ledgerly.ui.components.ConfirmDeleteDialog(
            title = strings.tr("刪除 ${selectedDeleteCatIds.size} 個分類？", "Delete ${selectedDeleteCatIds.size} categories?", "${selectedDeleteCatIds.size} 個の分類を削除しますか？"),
            message = if (state.categories.any { it.id in selectedDeleteCatIds && it.parentId == null }) {
                strings.tr("主分類底下的子分類會一起刪除，已記下的交易會保留。", "Subcategories of a main category go too. Existing entries are kept.", "大分類の小分類も一緒に削除されます。記録済みの取引は残ります。")
            } else {
                strings.tr("已記下的交易會保留。", "Existing entries are kept.", "記録済みの取引は残ります。")
            },
            onConfirm = {
                haptics.rigidImpact()
                onDeleteCategories(selectedDeleteCatIds)
                selectedDeleteCatIds = emptySet()
                showConfirmCatDelete = false
            },
            onDismiss = { showConfirmCatDelete = false },
        )
    }

    if (showAddMainCatDialog) {
        GlassAlertDialog(
            onDismissRequest = { showAddMainCatDialog = false },
            title = { Text(com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("新增主分類", "New category", "大カテゴリを追加")) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(glassPillTint)
                        .border(0.7.dp, pillGlassRim, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (newMainCatInput.isEmpty()) {
                        Text(com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("分類名稱", "Category name", "カテゴリ名"), style = MaterialTheme.typography.bodySmall, color = sheetSubtle.copy(alpha = 0.7f))
                    }
                    BasicTextField(
                        value = newMainCatInput,
                        onValueChange = { newMainCatInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = sheetFg),
                        cursorBrush = SolidColor(accentPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newMainCatInput.trim()
                        if (trimmed.isNotBlank()) {
                            onAddCategory(mode == "Income", trimmed, trimmed)
                            haptics.confirm()
                        }
                        showAddMainCatDialog = false
                    },
                ) {
                    Text(com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("新增", "Add", "追加"), color = accentPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMainCatDialog = false }) { Text(com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("取消", "Cancel", "キャンセル")) }
            },
        )
    }

    QuickAddGlassOverlay(
        visible = showAccountSheet,
        onDismiss = {
            if (returnToSplitAfterAcc) {
                returnToSplitAfterAcc = false
                accountPickTarget = "split-contact"
            } else {
                showAccountSheet = false
            }
        },
        sheetColor = sheetBg,
        contentColor = sheetFg,
        isDark = ext.isDark,
    ) {
        var showAppFriendsLink by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when (accountPickTarget) {
                        "split-contact" -> if (mode == "Income") strings.tr("代收分給誰", "Split receipt", "立替受取") else strings.tr("分帳明細", "Split Details", "割り勘詳細")
                        "iou-contact" -> strings.tr("選擇對象", "Select Contact", "相手を選択")
                        "split-acc" -> if (mode == "Income") strings.tr("入帳帳戶", "Deposit Account", "入金口座") else strings.tr("支出帳戶", "Paid From", "支払い口座")
                        else -> "${strings.tr("所有帳戶", "Accounts", "口座")} (${accountNames.size})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = sheetFg,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hasCloudFriends = accountPickTarget == "split-contact" && state.cloudFriends.any { it.accepted }
                    if (hasCloudFriends) {
                        Surface(
                            onClick = {
                                haptics.tap()
                                showAppFriendsLink = !showAppFriendsLink
                            },
                            modifier = Modifier.height(32.dp),
                            shape = CircleShape,
                            color = if (showAppFriendsLink) accentPrimary.copy(alpha = 0.16f) else glassPillTint,
                            border = BorderStroke(
                                0.6.dp,
                                if (showAppFriendsLink) SolidColor(accentPrimary.copy(alpha = 0.6f)) else pillGlassRim,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cloud,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.tr("好友同步", "Sync", "同期"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sheetFg,
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            showAccountSheet = false
                            if (accountPickTarget.endsWith("contact")) {
                                showSplitManager = true
                            } else {
                                returnToSplitAfterAcc = false
                                showAccountsManager = true
                            }
                        },
                        modifier = Modifier.height(32.dp),
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.6.dp, pillGlassRim),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = sheetFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.tr("管理", "Manage", "管理"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetFg,
                            )
                        }
                    }
                }
            }
            if (accountPickTarget.endsWith("contact")) {
                val multi = accountPickTarget == "split-contact"
                val contacts = remember(state.friends, iouContact, splitFriends, sessionCustomContacts, multi) {
                    val base = state.friends.map { it.name }
                    (base + sessionCustomContacts + (if (multi) splitFriends else listOf(iouContact))).filter { it.isNotBlank() }.distinct()
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    // 上方對象多選區（3 欄寬裕呼吸感，固定高度避免單手點選時上下跳動）
                    val contactCols = if (multi) 3 else 4
                    val contactScroll = rememberScrollState()
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (multi) {
                                    Modifier.height(if (contacts.size > 3) 88.dp else 40.dp)
                                } else {
                                    Modifier.heightIn(max = 180.dp)
                                },
                            )
                            .verticalScrollbar(contactScroll, outset = 18.dp, endInset = 2.dp)
                            .verticalEdgeFeather(
                                topFade = 6.dp,
                                bottomFade = 12.dp,
                                fadeTop = contactScroll.canScrollBackward,
                                fadeBottom = contactScroll.canScrollForward,
                            )
                            .verticalScroll(contactScroll),
                    ) {
                        contacts.chunked(contactCols).forEach { rowNames ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowNames.forEach { person ->
                                    val picked = if (multi) person in splitFriends else iouContact == person
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            if (multi) {
                                                splitFriends = if (picked) splitFriends - person else splitFriends + person
                                            } else {
                                                pickedContact = person
                                                showAccountSheet = false
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp),
                                        shape = CircleShape,
                                        color = if (picked) accentPrimary.copy(alpha = 0.14f) else glassPillTint,
                                        border = if (picked) BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.6f)) else BorderStroke(0.6.dp, pillGlassRim),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                            FitText(
                                                text = person,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sheetFg,
                                            )
                                        }
                                    }
                                }
                                repeat(contactCols - rowNames.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    if (multi) {
                        val totalMinor = com.enwei.ledgerly.core.Money.toMinor(evalAmount(amountStr))
                        val (shares, mine) = splitPlan(totalMinor)
                        val meShort = if (mode == "Income") strings.tr("我留下", "I keep", "自分") else strings.tr("我", "Me", "自分")

                        // 固定高度單列：付款人與支出／入帳資產來源
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (mode == "Expense" && splitFriends.isNotEmpty()) {
                                val meLabel = strings.tr("我", "Me", "自分")
                                Text(
                                    text = strings.tr("付款", "Paid", "支払"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = sheetSubtle,
                                    modifier = Modifier.padding(start = 2.dp, end = 2.dp),
                                )
                                val payerChoices = listOf<String?>(null) + splitFriends
                                payerChoices.forEach { cand ->
                                    val selectedPayer = splitPayer == cand
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            splitPayer = cand
                                        },
                                        modifier = Modifier.height(34.dp),
                                        shape = CircleShape,
                                        color = if (selectedPayer) accentPrimary.copy(alpha = 0.16f) else glassPillTint,
                                        border = if (selectedPayer) BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.6f)) else BorderStroke(0.6.dp, pillGlassRim),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                            Text(
                                                text = cand ?: meLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sheetFg,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            if ((mode == "Expense" && splitPayer == null) || mode == "Income") {
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        returnToSplitAfterAcc = true
                                        accountPickTarget = "split-acc"
                                    },
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("split_sheet_account_chip"),
                                    shape = CircleShape,
                                    color = glassPillTint,
                                    border = BorderStroke(0.6.dp, pillGlassRim),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = selectedAccount,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sheetFg,
                                            maxLines = 1,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = sheetSubtle,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // 分攤標題列 + 總額膠囊 + 平分重設鈕
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (splitFriends.isNotEmpty()) {
                                    strings.tr("每人分攤（${splitFriends.size + 1} 人）", "Shares (${splitFriends.size + 1})", "割り勘（${splitFriends.size + 1}人）")
                                } else {
                                    strings.tr("分攤明細", "Split Breakdown", "割り勘内訳")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetSubtle,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                ) {
                                    Text(
                                        text = strings.money(totalMinor / 100.0, masked = false),
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sheetFg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                                if (splitCustom.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            splitCustom = emptyMap()
                                        },
                                        modifier = Modifier
                                            .height(26.dp)
                                            .testTag("split_reset_even"),
                                        shape = CircleShape,
                                        color = accentPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(0.6.dp, accentPrimary.copy(alpha = 0.5f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = accentPrimary,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = strings.tr("平分", "Even", "均等"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sheetFg,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 內凹毛玻璃分攤框（固定高度，點選右側金額膠囊直接輸入，貼壁捲軸＋底部更多提示）
                        val shareScroll = rememberScrollState()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (ext.isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.03f))
                                .border(0.6.dp, pillGlassRim, RoundedCornerShape(18.dp))
                                .verticalScrollbar(shareScroll, outset = 0.dp, endInset = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (splitFriends.isEmpty()) {
                                Text(
                                    text = strings.tr("點選上方對象開始分帳", "Tap contacts above to start splitting", "上の相手を選んで割り勘を開始"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sheetSubtle,
                                )
                            } else {
                                val shareItems = buildList {
                                    add(Triple(splitMeKey, meShort, mine.coerceAtLeast(0L)))
                                    shares.forEach { (p, m) -> add(Triple(p, p, m.coerceAtLeast(0L))) }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalEdgeFeather(
                                            topFade = 8.dp,
                                            bottomFade = 18.dp,
                                            fadeTop = shareScroll.canScrollBackward,
                                            fadeBottom = shareScroll.canScrollForward,
                                        )
                                        .verticalScroll(shareScroll)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    shareItems.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            pair.forEach { (editKey, label, minorShare) ->
                                                val isMe = editKey == splitMeKey
                                                val customText = splitCustom[editKey]
                                                val isCustom = customText != null
                                                val tileBg = when {
                                                    isMe -> accentPrimary.copy(alpha = 0.11f)
                                                    isCustom -> accentPrimary.copy(alpha = 0.08f)
                                                    else -> glassPillTint
                                                }
                                                val tileBorder = when {
                                                    isMe || isCustom -> BorderStroke(0.85.dp, SolidColor(accentPrimary.copy(alpha = 0.48f)))
                                                    else -> BorderStroke(0.6.dp, pillGlassRim)
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(tileBg)
                                                        .border(tileBorder, RoundedCornerShape(14.dp))
                                                        .padding(start = 11.dp, end = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    FitText(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isMe || isCustom) FontWeight.SemiBold else FontWeight.Medium,
                                                        color = sheetFg,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Box(
                                                        contentAlignment = Alignment.CenterEnd,
                                                        modifier = Modifier
                                                            .widthIn(min = 56.dp, max = 78.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(accentPrimary.copy(alpha = if (isCustom) 0.14f else 0.07f))
                                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    ) {
                                                        if (customText == null) {
                                                            Text(
                                                                text = (minorShare / 100).toString(),
                                                                style = MaterialTheme.typography.labelMedium.tabular,
                                                                fontWeight = if (isMe) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (isMe) sheetFg else sheetSubtle,
                                                            )
                                                        }
                                                        BasicTextField(
                                                            value = customText.orEmpty(),
                                                            onValueChange = { raw ->
                                                                val clean = raw.filter { it.isDigit() }.take(9)
                                                                splitCustom = if (clean.isEmpty()) {
                                                                    splitCustom - editKey
                                                                } else {
                                                                    val othersCustom = (splitFriends + splitMeKey)
                                                                        .filter { it != editKey }
                                                                        .sumOf { splitCustom[it]?.toLongOrNull() ?: 0L }
                                                                    val cap = (totalMinor / 100 - othersCustom).coerceAtLeast(0L)
                                                                    val v = clean.toLong().coerceAtMost(cap)
                                                                    splitCustom + (editKey to v.toString())
                                                                }
                                                            },
                                                            singleLine = true,
                                                            textStyle = MaterialTheme.typography.labelMedium.tabular.copy(
                                                                color = accentPrimary,
                                                                fontWeight = FontWeight.Bold,
                                                                textAlign = TextAlign.End,
                                                            ),
                                                            cursorBrush = SolidColor(accentPrimary),
                                                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                                            ),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .testTag(if (isMe) "split_me_amount" else "split_person_amount"),
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                                com.enwei.ledgerly.ui.components.MoreBelowHint(
                                    visible = shareScroll.canScrollForward,
                                    text = strings.tr("下方還有更多", "More below", "下にさらに表示"),
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                                )
                            }
                        }

                        // App 好友對應：由標題「好友同步」開關展開，不影響單手操作區高度
                        val appFriends = state.cloudFriends.filter { it.accepted }
                        if (showAppFriendsLink && appFriends.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 110.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                appFriends.forEach { f ->
                                    val linkedId = remember(f.uid, friendLinkTick) { com.enwei.ledgerly.data.Friends.personOf(f.uid) }
                                    val linkedName = state.friends.firstOrNull { it.accountId == linkedId }?.name
                                    var menuOpen by remember(f.uid) { mutableStateOf(false) }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().height(38.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.Cloud, null, tint = accentPrimary, modifier = Modifier.size(15.dp))
                                        Text(f.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = sheetFg, maxLines = 1, modifier = Modifier.weight(1f))
                                        Text("→", color = sheetSubtle)
                                        Box {
                                            Surface(
                                                onClick = { haptics.tap(); menuOpen = true },
                                                modifier = Modifier.height(34.dp),
                                                shape = CircleShape,
                                                color = glassPillTint,
                                                border = BorderStroke(0.6.dp, pillGlassRim),
                                            ) {
                                                Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(linkedName ?: strings.tr("選擇對象", "Choose", "選択"), style = MaterialTheme.typography.labelSmall, color = sheetFg, maxLines = 1)
                                                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = sheetSubtle, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                            androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                                state.friends.forEach { person ->
                                                    androidx.compose.material3.DropdownMenuItem(
                                                        text = { Text(person.name) },
                                                        onClick = {
                                                            haptics.tap()
                                                            com.enwei.ledgerly.data.Friends.link(person.accountId, f.uid)
                                                            friendLinkTick++
                                                            menuOpen = false
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                        if (linkedName != null) {
                                            val inSplit = linkedName in splitFriends
                                            Surface(
                                                onClick = {
                                                    haptics.tap()
                                                    splitFriends = if (inSplit) splitFriends - linkedName else splitFriends + linkedName
                                                },
                                                modifier = Modifier.height(34.dp),
                                                shape = CircleShape,
                                                color = if (inSplit) accentPrimary.copy(alpha = 0.14f) else glassPillTint,
                                                border = if (inSplit) BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.6f)) else BorderStroke(0.6.dp, pillGlassRim),
                                            ) {
                                                Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                                    Text(if (inSplit) strings.tr("已加入", "Added", "追加済み") else strings.tr("加入", "Add", "追加"), style = MaterialTheme.typography.labelSmall, color = sheetFg)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                haptics.tap()
                                showAccountSheet = false
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentPrimary,
                                contentColor = accentOnPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                        ) {
                            Text(
                                text = strings.tr("完成", "Done", "完了"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        var newName by remember { mutableStateOf("") }
                        val addName: () -> Unit = {
                            val n = newName.trim()
                            if (n.isNotEmpty()) {
                                haptics.tap()
                                if (n !in sessionCustomContacts) {
                                    sessionCustomContacts = sessionCustomContacts + n
                                }
                                pickedContact = n
                                showAccountSheet = false
                                newName = ""
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = CircleShape,
                                color = glassPillTint,
                                border = BorderStroke(0.6.dp, pillGlassRim),
                            ) {
                                Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 16.dp)) {
                                    if (newName.isEmpty()) {
                                        Text(
                                            text = strings.tr("輸入其他人的名字", "Someone else's name", "ほかの人の名前"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = sheetSubtle,
                                        )
                                    }
                                    BasicTextField(
                                        value = newName,
                                        onValueChange = { newName = it.take(20) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.labelMedium.copy(color = sheetFg),
                                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accentPrimary),
                                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { addName() }),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    if (newName.isNotBlank()) addName()
                                },
                                modifier = Modifier.height(46.dp),
                                shape = CircleShape,
                                color = accentPrimary,
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                                    Text(
                                        text = strings.tr("加入", "Add", "追加"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accentOnPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val accSheetScroll = rememberScrollState()
                val groupedAccounts = remember(state.accounts, accountNames) {
                    if (state.accounts.isNotEmpty()) {
                        state.accounts.groupBy { it.raw.type }.map { (type, list) ->
                            type.label to list.map { it.name }
                        }
                    } else {
                        listOf("帳戶" to accountNames)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 390.dp)
                        .verticalEdgeFeather(
                            topFade = 10.dp,
                            bottomFade = 32.dp,
                            fadeTop = accSheetScroll.canScrollBackward,
                            fadeBottom = accSheetScroll.canScrollForward,
                        )
                        .verticalScroll(accSheetScroll),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    groupedAccounts.forEach { (groupLabel, groupNames) ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = groupLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetSubtle,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                            groupNames.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { accName ->
                                        val isCur = when (accountPickTarget) {
                                            "from" -> transferFrom == accName
                                            "to" -> transferTo == accName
                                            "iou-acc" -> iouAccount == accName
                                            else -> selectedAccount == accName
                                        }
                                        Surface(
                                            onClick = {
                                                when (accountPickTarget) {
                                                    "from" -> {
                                                        if (accName == transferTo) transferTo = transferFrom
                                                        transferFrom = accName
                                                        transferTarget = "to"
                                                    }
                                                    "to" -> {
                                                        if (accName == transferFrom) transferFrom = transferTo
                                                        transferTo = accName
                                                    }
                                                    "iou-acc" -> iouAccount = accName
                                                    else -> selectedAccount = accName
                                                }
                                                if (returnToSplitAfterAcc) {
                                                    returnToSplitAfterAcc = false
                                                    accountPickTarget = "split-contact"
                                                } else {
                                                    showAccountSheet = false
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isCur) accentPrimary else glassPillTint,
                                            border = if (isCur) null else BorderStroke(0.6.dp, pillGlassRim),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                FitText(
                                                    text = accName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCur) accentOnPrimary else sheetFg,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (isCur) {
                                                    Text("✓", color = accentOnPrimary, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showAccountsManager) {
        AccountsManagerModal(
            state = state,
            onDismiss = { showAccountsManager = false },
            onAddAccountFull = onAddAccountFull,
            onUpdateAccount = onUpdateAccount,
            onDeleteAccount = onDeleteAccount,
            onReorderAccounts = onReorderAccounts,
            onSetDefaultAccount = onSetDefaultAccount,
        )
    }

    if (showSplitManager) {
        SplitManagerModal(
            friends = state.friends,
            onAddFriend = onAddSplitFriend,
            onRenameFriend = onRenameSplitFriend,
            onDeleteFriend = onDeleteSplitFriend,
            cloudFriends = state.cloudFriends,
            onUseCloudFriend = onUseCloudFriend,
            onLinkCloudFriend = onLinkCloudFriend,
            onDismiss = { showSplitManager = false },
        )
    }

    if (showMapPinEditor) {
        var draftPin by remember(showMapPinEditor) {
            mutableStateOf(manualPinCoords ?: merchantLocation ?: userLocation ?: mapCenter)
        }
        var spotNameDraft by remember(showMapPinEditor) {
            mutableStateOf(merchant)
        }
        var showMapHelp by remember(showMapPinEditor) { mutableStateOf(false) }
        GlassModalSheet(
            onDismissRequest = { showMapPinEditor = false },
            dragToClose = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.tr("手動標記地點", "Edit Location Pin", "場所を手動でピン留め"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (userLocation != null) {
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    userLocation?.let { draftPin = it }
                                },
                                shape = CircleShape,
                                color = glassPillTint,
                                border = BorderStroke(0.6.dp, pillGlassRim),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        tint = accentPrimary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = strings.tr("目前定位", "Current GPS", "現在地"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = {
                                haptics.tap()
                                showMapHelp = !showMapHelp
                            },
                            shape = CircleShape,
                            color = if (showMapHelp) accentPrimary.copy(alpha = 0.16f) else glassPillTint,
                            border = BorderStroke(
                                0.6.dp,
                                if (showMapHelp) SolidColor(accentPrimary.copy(alpha = 0.55f)) else pillGlassRim,
                            ),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    imageVector = Icons.Rounded.HelpOutline,
                                    contentDescription = strings.tr("操作教學", "Help", "ヘルプ"),
                                    tint = if (showMapHelp) accentPrimary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(258.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(0.75.dp, pillGlassRim, RoundedCornerShape(20.dp)),
                ) {
                    LedgerlyTileMap(
                        pins = emptyList(),
                        dark = ext.isDark,
                        fallbackCenter = draftPin,
                        fallbackZoom = 17.0,
                        showControls = false,
                        twoFingerTransformOnly = true,
                        userLocation = userLocation,
                        onTapLocation = { la, lo ->
                            haptics.tap()
                            showMapHelp = false
                            draftPin = la to lo
                        },
                        marker = draftPin,
                        markerColor = accentPrimary,
                        modifier = Modifier.fillMaxSize(),
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showMapHelp,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(120)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .widthIn(max = 236.dp),
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            tint = sheetBg,
                            blurRadius = 18.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = 4.dp,
                            modifier = Modifier.clickable { showMapHelp = false },
                        ) {
                            Text(
                                text = strings.tr(
                                    "雙指拖曳與縮放地圖，單指點擊目標位置即可放置標記。",
                                    "Use two fingers to pan and zoom, tap to drop the pin.",
                                    "2本指で移動・拡大縮小、タップでピンを配置。",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = CircleShape,
                    color = glassPillTint,
                    border = BorderStroke(0.6.dp, pillGlassRim),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = accentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        BasicTextField(
                            value = spotNameDraft,
                            onValueChange = { spotNameDraft = it.take(40) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(accentPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (spotNameDraft.isEmpty()) {
                                        FitText(
                                            text = strings.tr("地點／店家名稱", "Place / Store name", "場所／店名"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant.copy(alpha = 0.70f),
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        Text(
                            text = "%.4f, %.4f".format(draftPin.first, draftPin.second),
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { showMapPinEditor = false },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, pillGlassRim),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface)
                    }
                    Button(
                        onClick = {
                            haptics.confirm()
                            manualPinCoords = draftPin
                            merchantLocation = draftPin
                            mapCenter = draftPin
                            mapFocusTick++
                            val cleanSpot = spotNameDraft.trim()
                            if (cleanSpot.isNotEmpty()) {
                                merchant = cleanSpot
                                PlaceHints.setMerchantPin(
                                    cleanSpot,
                                    draftPin.first,
                                    draftPin.second,
                                    strings.tr("自訂", "Custom", "カスタム"),
                                )
                            }
                            showMapPinEditor = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = accentOnPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(
                            text = strings.tr("儲存地點", "Save Spot", "場所を保存"),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    QuickAddGlassOverlay(
        visible = showDateSheet,
        onDismiss = { showDateSheet = false },
        sheetColor = sheetBg,
        contentColor = sheetFg,
        isDark = ext.isDark,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.tr("日期與時間", "Date & Time", "日付と時刻"),
                style = MaterialTheme.typography.headlineSmall,
                color = sheetFg,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickDateOptions.forEach { (label, pair) ->
                    val active = dateIso == pair.first && timeText == pair.second
                    Surface(
                        onClick = {
                            haptics.tap()
                            dateIso = pair.first
                            timeText = pair.second
                            showDateSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = CircleShape,
                        color = if (active) accentPrimary else glassPillTint,
                        border = if (active) null else BorderStroke(0.6.dp, pillGlassRim),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) accentOnPrimary else sheetFg,
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        showDatePicker = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = glassPillTint,
                    border = BorderStroke(0.6.dp, pillGlassRim),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(dateIso.replace("-", "/"), style = MaterialTheme.typography.titleMedium.tabular, color = sheetFg)
                        Icon(Icons.Rounded.ExpandMore, contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("選擇日期", "Pick Date", "日付を選択"), tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = {
                        haptics.tap()
                        showTimePicker = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = glassPillTint,
                    border = BorderStroke(0.6.dp, pillGlassRim),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(timeText, style = MaterialTheme.typography.titleMedium.tabular, color = accentPrimary)
                        Icon(Icons.Rounded.Schedule, contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("選擇時間", "Pick Time", "時刻を選択"), tint = accentPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dateIso) {
            runCatching { LocalDate.parse(dateIso) }
                .getOrDefault(today)
                .atStartOfDay(ZoneId.of("UTC"))
                .toInstant()
                .toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        val accentFg = if (ext.isDark) ext.brandForest else Color.White
        GlassModalSheet(
            onDismissRequest = { showDatePicker = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DatePicker(
                    state = datePickerState,
                    colors = DatePickerDefaults.colors(
                        containerColor = Color.Transparent,
                        titleContentColor = colors.onSurfaceVariant,
                        headlineContentColor = colors.onSurface,
                        weekdayContentColor = colors.onSurfaceVariant,
                        subheadContentColor = colors.onSurface,
                        navigationContentColor = colors.onSurface,
                        yearContentColor = colors.onSurface,
                        currentYearContentColor = accentPrimary,
                        selectedYearContentColor = accentFg,
                        selectedYearContainerColor = accentPrimary,
                        dayContentColor = colors.onSurface,
                        todayContentColor = accentPrimary,
                        todayDateBorderColor = accentPrimary,
                        selectedDayContentColor = accentFg,
                        selectedDayContainerColor = accentPrimary,
                    ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { showDatePicker = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                dateIso = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneId.of("UTC"))
                                    .toLocalDate()
                                    .format(DateTimeFormatter.ISO_LOCAL_DATE)
                            }
                            haptics.confirm()
                            showDatePicker = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary, contentColor = accentFg),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.tr("確定", "Confirm", "決定"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showTimePicker) {
        val (initHour, initMin) = remember(timeText) {
            val parts = timeText.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 12
            val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            h to m
        }
        val timePickerState = rememberTimePickerState(initialHour = initHour, initialMinute = initMin, is24Hour = true)
        val accentFg = if (ext.isDark) ext.brandForest else Color.White
        GlassModalSheet(
            onDismissRequest = { showTimePicker = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = strings.tr("調整時間", "Select Time", "時刻を選択"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = colors.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Color.White.copy(alpha = if (ext.isDark) 0.08f else 0.60f),
                        clockDialSelectedContentColor = accentFg,
                        clockDialUnselectedContentColor = colors.onSurface,
                        selectorColor = accentPrimary,
                        containerColor = Color.Transparent,
                        timeSelectorSelectedContainerColor = accentPrimary.copy(alpha = if (ext.isDark) 0.24f else 0.16f),
                        timeSelectorUnselectedContainerColor = Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.50f),
                        timeSelectorSelectedContentColor = accentPrimary,
                        timeSelectorUnselectedContentColor = colors.onSurface,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { showTimePicker = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            timeText = "%02d:%02d".format(timePickerState.hour, timePickerState.minute)
                            haptics.confirm()
                            showTimePicker = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = accentPrimary, contentColor = accentFg),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.tr("確定", "Confirm", "決定"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    QuickAddGlassOverlay(
        visible = showMerchantSheet,
        onDismiss = { showMerchantSheet = false },
        sheetColor = sheetBg,
        contentColor = sheetFg,
        isDark = ext.isDark,
    ) {
        var merchantDraft by remember(merchant) { mutableStateOf(merchant) }
        // 收入要填的是「誰給的」（公司、銀行、朋友），不是店家：不搜尋地點，也只列過去的收入來源
        val incomeSource = mode == "Income"
        var searchResults by remember { mutableStateOf<List<Mapbox.Place>>(emptyList()) }
        var nearbyPlaces by remember { mutableStateOf<List<Mapbox.Place>>(emptyList()) }
        var isSearchingPlaces by remember { mutableStateOf(false) }
        var googleSearchError by remember(merchantDraft, showMerchantSheet) { mutableStateOf<String?>(null) }

        val savedPins = remember(showMerchantSheet) {
            if (showMerchantSheet) PlaceHints.merchantPins() else emptyMap()
        }
        val historyMerchants = remember(state.transactions, savedPins, showMerchantSheet, incomeSource) {
            if (!showMerchantSheet) {
                emptyList()
            } else {
                val bookkeepingTags = listOf("代墊", "代收", "還款", "轉帳", "收款", "分帳", "共用帳", "不明")
                val byKey = linkedMapOf<String, Triple<String, Int, Long>>()
                state.transactions
                    .asSequence()
                    .filter { it.kind == if (incomeSource) "INCOME" else "EXPENSE" }
                    .forEach { tx ->
                        val name = tx.merchantLocation.trim()
                        if (name.isBlank() || bookkeepingTags.any { name.startsWith(it) }) return@forEach
                        val k = name.lowercase()
                        val prev = byKey[k]
                        val ts = tx.raw.date
                        if (prev == null) {
                            byKey[k] = Triple(name, 1, ts)
                        } else {
                            val displayName = if (ts >= prev.third) name else prev.first
                            byKey[k] = Triple(displayName, prev.second + 1, maxOf(prev.third, ts))
                        }
                    }
                if (!incomeSource) savedPins.keys.forEach { pinName ->
                    val clean = pinName.trim()
                    if (clean.isBlank() || bookkeepingTags.any { clean.startsWith(it) }) return@forEach
                    val k = clean.lowercase()
                    if (k !in byKey) {
                        byKey[k] = Triple(clean, 1, 0L)
                    }
                }
                byKey.values
                    .map { (name, count, lastMs) ->
                        HistoryMerchantEntry(
                            name = name,
                            count = count,
                            lastEpochMs = lastMs,
                            coords = savedPins[name] ?: savedPins.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value,
                        )
                    }
                    .sortedWith(compareByDescending<HistoryMerchantEntry> { it.count }.thenByDescending { it.lastEpochMs })
            }
        }

        LaunchedEffect(showMerchantSheet) {
            if (showMerchantSheet && !incomeSource) {
                nearbyPlaces = withContext(Dispatchers.IO) {
                    PlaceSearch.nearby(mapCenter.first, mapCenter.second, allowBuiltIn = false)
                }
            }
        }

        LaunchedEffect(merchantDraft, showMerchantSheet) {
            if (!showMerchantSheet) return@LaunchedEffect
            val q = merchantDraft.trim()
            // 已經選好的店名不必一打開就再搜尋一次；改了字才搜尋
            if (q.length < 2 || incomeSource || q == merchant.trim()) {
                searchResults = emptyList()
                isSearchingPlaces = false
                return@LaunchedEffect
            }
            // Only query free offline/local store map or user's own API key during typing —
            // NEVER burn built-in Google Places API quota automatically while typing!
            delay(450)
            isSearchingPlaces = true
            searchResults = withContext(Dispatchers.IO) {
                PlaceSearch.search(q, mapCenter, limit = 6, allowBuiltIn = false)
            }
            isSearchingPlaces = false
        }

        fun pickPlace(place: Mapbox.Place) {
            haptics.confirm()
            merchant = place.name
            mapCenter = place.lat to place.lon
            PlaceHints.setMerchantPin(place.name, place.lat, place.lon, via = "搜尋")
            showMerchantSheet = false
        }

        fun pickHistoryMerchant(item: HistoryMerchantEntry) {
            haptics.confirm()
            merchant = item.name
            item.coords?.let { mapCenter = it }
            showMerchantSheet = false
        }

        val isZh = strings.locale == AppLocale.ZH_TW_TWD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Pinned top Header + Search Input (stays anchored when keyboard opens / results change)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (incomeSource) strings.tr("收入來源", "Income source", "収入元") else strings.tr("商家名稱", "Merchant", "店名"), style = MaterialTheme.typography.headlineSmall, color = sheetFg)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!incomeSource) Surface(
                        onClick = {
                            haptics.tap()
                            showMerchantSheet = false
                            showMapPinEditor = true
                        },
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.6.dp, pillGlassRim),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EditLocationAlt,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.tr("地圖標記", "Pin Map", "地図で指定"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetFg,
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                color = glassPillTint,
                border = BorderStroke(0.6.dp, pillGlassRim),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 搜尋中：放大鏡原地換成轉圈，標題列不會多出一塊字
                    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                        if (isSearchingPlaces) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accentPrimary, trackColor = accentPrimary.copy(alpha = 0.22f))
                        else Icon(Icons.Rounded.Search, contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("搜尋商家", "Search Merchant", "店舗を検索"), tint = accentPrimary, modifier = Modifier.size(18.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (merchantDraft.isEmpty()) {
                            FitText(
                                text = if (incomeSource) strings.tr("例如公司、銀行或朋友", "e.g. employer, bank or friend", "会社・銀行・友人など") else strings.tr("輸入商家關鍵字", "Search merchant", "店名を検索"),
                                style = MaterialTheme.typography.bodySmall,
                                color = sheetSubtle.copy(alpha = 0.72f),
                            )
                        }
                        BasicTextField(
                            value = merchantDraft,
                            onValueChange = { merchantDraft = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = sheetFg),
                            cursorBrush = SolidColor(accentPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (merchantDraft.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    merchantDraft = ""
                                }
                                .padding(4.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("清除", "Clear", "消去"), tint = sheetSubtle, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Bounded Scrollable Results below pinned Search Input so user's gaze never jumps
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val cleanDraft = merchantDraft.trim()
                val matchedHistory = remember(cleanDraft, historyMerchants) {
                    if (cleanDraft.isEmpty()) {
                        emptyList()
                    } else {
                        historyMerchants
                            .filter { it.name.contains(cleanDraft, ignoreCase = true) }
                            .sortedWith(
                                compareBy<HistoryMerchantEntry> {
                                    when {
                                        it.name.equals(cleanDraft, ignoreCase = true) -> 0
                                        it.name.startsWith(cleanDraft, ignoreCase = true) -> 1
                                        else -> 2
                                    }
                                }.thenByDescending { it.count }.thenByDescending { it.lastEpochMs },
                            )
                            .take(8)
                    }
                }
                val hasExactHistoryMatch = cleanDraft.isNotEmpty() &&
                    matchedHistory.firstOrNull()?.name?.equals(cleanDraft, ignoreCase = true) == true
                val historyNamesLower = remember(matchedHistory) { matchedHistory.map { it.name.lowercase() }.toSet() }
                val dedupSearchResults = remember(searchResults, historyNamesLower) {
                    searchResults.filter { it.name.trim().lowercase() !in historyNamesLower }
                }

                // 1. PRIORITY #1 when typing: Past user-entered merchant records (0ms, 0 API tokens)
                if (cleanDraft.isNotEmpty() && matchedHistory.isNotEmpty()) {
                    Text(
                        text = if (incomeSource) strings.tr("過去的來源", "Past sources", "過去の収入元") else strings.tr("過去輸入紀錄", "Past Merchants", "過去の入力履歴"),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentPrimary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchedHistory.forEach { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressableScale(
                                        pressedScale = 0.97f,
                                        shape = RoundedCornerShape(14.dp),
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = { pickHistoryMerchant(item) },
                                    ),
                                shape = RoundedCornerShape(14.dp),
                                color = if (item.name.equals(cleanDraft, ignoreCase = true)) {
                                    accentPrimary.copy(alpha = 0.16f)
                                } else {
                                    glassPillTint
                                },
                                border = BorderStroke(
                                    0.65.dp,
                                    if (item.name.equals(cleanDraft, ignoreCase = true)) SolidColor(accentPrimary.copy(alpha = 0.55f)) else pillGlassRim,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (item.coords != null) Icons.Rounded.LocationOn else Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = if (item.coords != null) accentPrimary else sheetSubtle,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        FitText(
                                            text = item.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sheetFg,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${item.count}×",
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        color = sheetSubtle,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Direct custom name button (placed right after exact/matching history)
                if (cleanDraft.isNotEmpty() && !hasExactHistoryMatch) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressableScale(
                                pressedScale = 0.97f,
                                shape = RoundedCornerShape(14.dp),
                                haptic = HapticStyle.CONFIRM,
                                onClick = {
                                    merchant = cleanDraft
                                    showMerchantSheet = false
                                },
                            ),
                        shape = RoundedCornerShape(14.dp),
                        color = accentPrimary.copy(alpha = 0.16f),
                        border = BorderStroke(0.7.dp, accentPrimary.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                            FitText(
                                text = strings.tr("直接使用「$cleanDraft」", "Use \"$cleanDraft\"", "「$cleanDraft」を使う"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetFg,
                            )
                        }
                    }
                }

                // 3. Free offline/local place search results (deduplicated against matched history)
                if (cleanDraft.isNotEmpty() && dedupSearchResults.isNotEmpty()) {
                    Text(strings.tr("地點搜尋結果", "Search Results", "検索結果"), style = MaterialTheme.typography.labelSmall, color = accentPrimary)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dedupSearchResults.forEach { place ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressableScale(
                                        pressedScale = 0.97f,
                                        shape = RoundedCornerShape(14.dp),
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = { pickPlace(place) },
                                    ),
                                shape = RoundedCornerShape(14.dp),
                                color = glassPillTint,
                                border = BorderStroke(0.6.dp, pillGlassRim),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        FitText(
                                            text = place.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = sheetFg,
                                        )
                                        if (place.address.isNotBlank()) {
                                            FitText(
                                                text = place.address,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = sheetSubtle,
                                            )
                                        }
                                    }
                                    place.meters?.let { m ->
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (m >= 1000f) "${"%.1f".format(m / 1000f)}km" else "${m.roundToInt()}m",
                                            style = MaterialTheme.typography.labelSmall.tabular,
                                            color = accentPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Explicit on-demand Google Places lookup button (saves API quota!)
                if (!incomeSource && cleanDraft.length >= 2 && !PlaceSearch.userKey) {
                    val signedInGoogle = com.enwei.ledgerly.net.Cloud.user.value != null
                    if (signedInGoogle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = {
                                    if (isSearchingPlaces) return@Surface
                                    haptics.tap()
                                    isSearchingPlaces = true
                                    googleSearchError = null
                                    scope.launch {
                                        val res = PlaceSearch.searchGoogleExplicit(cleanDraft, mapCenter, limit = 6)
                                        isSearchingPlaces = false
                                        res.onSuccess { list ->
                                            if (list.isNotEmpty()) searchResults = list
                                            else googleSearchError = strings.tr("Google 未找到相符地點", "No Google Places match", "一致する場所がありません")
                                        }.onFailure { e ->
                                            googleSearchError = e.message ?: strings.tr("查詢失敗", "Search failed", "検索に失敗しました")
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = glassPillTint,
                                border = BorderStroke(0.6.dp, pillGlassRim),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = strings.tr("用 Google 搜尋", "Search via Google", "Googleで検索"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sheetFg,
                                    )
                                }
                            }
                            googleSearchError?.let { err ->
                                FitText(
                                    text = err,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.error,
                                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = strings.tr("登入 Google 可使用少量 Google 地點查詢", "Sign in with Google for limited Google Places lookup", "Googleログインで少量の場所検索が使えます"),
                            style = MaterialTheme.typography.labelSmall,
                            color = sheetSubtle,
                        )
                    }
                }

                // When input is empty: show top frequent/recent history FIRST, then free nearby places
                if (cleanDraft.isEmpty()) {
                    if (!incomeSource || historyMerchants.isNotEmpty()) Text(if (incomeSource) strings.tr("最近的來源", "Recent sources", "最近の収入元") else strings.tr("常用與最近商家", "Recent Merchants", "最近の店"), style = MaterialTheme.typography.labelSmall, color = accentPrimary)
                    if (historyMerchants.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            historyMerchants.take(8).chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { entry ->
                                        MerchantPresetChip(entry.name, Modifier.weight(1f)) {
                                            pickHistoryMerchant(entry)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else if (!incomeSource) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentMerchants.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { m ->
                                        MerchantPresetChip(m, Modifier.weight(1f)) {
                                            merchant = it
                                            showMerchantSheet = false
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (nearbyPlaces.isNotEmpty()) {
                        Text(strings.tr("附近店家", "Nearby", "近くの店"), style = MaterialTheme.typography.labelSmall, color = accentPrimary)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            nearbyPlaces.take(4).chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { p ->
                                        MerchantPresetChip(p.name, Modifier.weight(1f)) {
                                            pickPlace(p)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    QuickAddGlassOverlay(
        visible = showNoteSheet,
        onDismiss = { showNoteSheet = false },
        sheetColor = sheetBg,
        contentColor = sheetFg,
        isDark = ext.isDark,
    ) {
        val mKey = merchant.trim()
        val sheetNotes = remember(state.transactions, catMain, catSub, merchant, note) {
            val scoreMap = LinkedHashMap<String, Pair<Int, Int>>()
            state.transactions.forEachIndexed { idx, tx ->
                val n = tx.note.trim()
                if (n.isBlank() || n.endsWith(" FX") || Regex("^[^，,\\n]{1,24}\\s?先付(?:（總額[^）]*）)?$").matches(n)) return@forEachIndexed
                val prev = scoreMap[n]
                val contextBonus = when {
                    mKey.isNotBlank() && tx.merchantLocation.trim().equals(mKey, ignoreCase = true) -> 100
                    catSub.isNotBlank() && tx.categorySub == catSub -> 20
                    catMain.isNotBlank() && tx.categoryMain == catMain -> 8
                    else -> 1
                }
                if (prev == null) scoreMap[n] = contextBonus to idx
                else scoreMap[n] = (prev.first + contextBonus) to minOf(prev.second, idx)
            }
            val ranked = scoreMap.entries
                .sortedWith(compareByDescending<Map.Entry<String, Pair<Int, Int>>> { it.value.first }.thenBy { it.value.second })
                .map { it.key }
            val q = note.trim()
            if (q.isNotEmpty()) {
                val matched = ranked.filter { it.contains(q, ignoreCase = true) }
                if (matched.isNotEmpty()) matched.take(16) else ranked.take(16)
            } else {
                ranked.take(16)
            }
        }
        val hasContextMatch = remember(state.transactions, catMain, catSub, merchant) {
            state.transactions.any { tx ->
                val nt = tx.note.trim()
                nt.isNotBlank() && !nt.endsWith(" FX") && !Regex("^[^，,\\n]{1,24}\\s?先付(?:（總額[^）]*）)?$").matches(nt) && (
                    (mKey.isNotBlank() && tx.merchantLocation.trim().equals(mKey, ignoreCase = true)) ||
                        (catSub.isNotBlank() && tx.categorySub == catSub)
                    )
            }
        }
        val noteListScroll = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.tr("常用備註", "Recent Notes", "よく使うメモ"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = sheetFg,
                )
                if (hasContextMatch) {
                    Text(
                        text = mKey.ifBlank { catSub },
                        style = MaterialTheme.typography.labelSmall,
                        color = accentPrimary,
                        maxLines = 1,
                    )
                }
            }
            if (sheetNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.tr("尚無歷史備註紀錄", "No recent notes yet", "まだメモ履歴がありません"),
                        style = MaterialTheme.typography.bodySmall,
                        color = sheetSubtle,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScrollbar(noteListScroll, outset = 18.dp, endInset = 2.dp)
                        .verticalEdgeFeather(
                            topFade = 6.dp,
                            bottomFade = 16.dp,
                            fadeTop = noteListScroll.canScrollBackward,
                            fadeBottom = noteListScroll.canScrollForward,
                        )
                        .verticalScroll(noteListScroll),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sheetNotes.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { n ->
                                val active = note == n
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        note = n
                                        noteField = TextFieldValue(n, TextRange(n.length))
                                        showNoteSheet = false
                                        focusManager.clearFocus(force = true)
                                        noteFocused = false
                                        keyboardController?.hide()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) accentPrimary.copy(alpha = 0.14f) else glassPillTint,
                                    border = if (active) BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.55f)) else BorderStroke(0.6.dp, pillGlassRim),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    ) {
                                        FitText(
                                            text = n,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = sheetFg,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
    }

    if (showTripTagSheet) {
        com.enwei.ledgerly.ui.components.TripTagModalSheet(
            currentTag = state.settings.activeTripTag,
            currentEndIso = state.settings.activeTripEndIso,
            onSave = { tag, endIso ->
                onUpdateTripTag(tag, endIso)
                tripTagAttached = true
                showTripTagSheet = false
            },
            onClear = {
                onUpdateTripTag("", "")
                tripTagAttached = false
                showTripTagSheet = false
            },
            onDismiss = { showTripTagSheet = false },
        )
    }
}

/**
 * Unified snappy frosted overlay sheet for QuickAdd pickers so tapping blank space
 * and selecting an item dismiss with the exact same crisp 180ms slide/fade curve.
 */
@Composable
private fun QuickAddGlassOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    sheetColor: Color,
    contentColor: Color,
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalLedgerlyHaptics.current
    val dismissThresholdPx = with(density) { 96.dp.toPx() }
    var dragY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var crossedThreshold by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (!visible) {
            dragY = 0f
            isDragging = false
            crossedThreshold = false
        }
    }

    val animatedDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = if (isDragging) snap() else spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "quick_add_overlay_drag_y",
    )

    val overscrollDeadzonePx = with(density) { 28.dp.toPx() }
    val nestedPullConnection = remember(dismissThresholdPx, overscrollDeadzonePx) {
        var pendingOverscrollPx = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < 0f) pendingOverscrollPx = 0f
                if (dy < 0f && dragY > 0f) {
                    isDragging = true
                    val prev = dragY
                    dragY = (prev + dy).coerceAtLeast(0f)
                    return Offset(0f, dragY - prev)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val dy = available.y
                if (dy > 0f) {
                    if (!isDragging && dragY <= 0f) {
                        pendingOverscrollPx += dy
                        if (pendingOverscrollPx < overscrollDeadzonePx) {
                            return Offset(0f, dy * 0.15f)
                        }
                        isDragging = true
                        dragY = (dragY + (pendingOverscrollPx - overscrollDeadzonePx)).coerceAtLeast(0f)
                        return Offset(0f, dy)
                    }
                    isDragging = true
                    dragY = (dragY + dy).coerceAtLeast(0f)
                    val over = dragY > dismissThresholdPx
                    if (over && !crossedThreshold) {
                        crossedThreshold = true
                        haptics.threshold()
                    } else if (!over && crossedThreshold) {
                        crossedThreshold = false
                    }
                    return Offset(0f, dy)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                pendingOverscrollPx = 0f
                if (isDragging) {
                    isDragging = false
                    if (dragY > dismissThresholdPx || (dragY > dismissThresholdPx * 0.45f && available.y > 700f)) {
                        haptics.tap()
                        onDismiss()
                    } else {
                        dragY = 0f
                    }
                }
                return Velocity.Zero
            }
        }
    }

    BackHandler(enabled = visible) {
        onDismiss()
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.50f else 0.30f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { it },
            ),
            exit = slideOutVertically(
                animationSpec = tween(180, easing = FastOutSlowInEasing),
                targetOffsetY = { it },
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .graphicsLayer { translationY = animatedDragY }
                    .nestedScroll(nestedPullConnection)
                    .pointerInput(visible, dismissThresholdPx) {
                        if (!visible) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                                if (!change.isConsumed && overSlop.y > 12f && overSlop.y > kotlin.math.abs(overSlop.x) * 1.8f) {
                                    change.consume()
                                    isDragging = true
                                    dragY = (dragY + overSlop.y).coerceAtLeast(0f)
                                }
                            }
                            if (dragStart != null && isDragging) {
                                verticalDrag(dragStart.id) { change ->
                                    val dy = change.positionChange().y
                                    change.consume()
                                    dragY = (dragY + dy).coerceAtLeast(0f)
                                    val over = dragY > dismissThresholdPx
                                    if (over && !crossedThreshold) {
                                        crossedThreshold = true
                                        haptics.threshold()
                                    } else if (!over && crossedThreshold) {
                                        crossedThreshold = false
                                    }
                                }
                                isDragging = false
                                if (dragY > dismissThresholdPx) {
                                    haptics.tap()
                                    onDismiss()
                                } else {
                                    dragY = 0f
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                tint = com.enwei.ledgerly.ui.components.themedPanel(0.52f, 0.62f),
                blurRadius = 26.dp,
                borderOverride = BorderStroke(
                    0.75.dp,
                    Color.White.copy(alpha = if (isDark) 0.16f else 0.74f),
                ),
                shadowElevation = 12.dp,
                showGlossyHighlight = false,
            ) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding(),
                    ) {
                        Spacer(Modifier.height(8.dp))
                        content()
                    }
                }
            }
        }
    }
}

private data class HistoryMerchantEntry(
    val name: String,
    val count: Int,
    val lastEpochMs: Long,
    val coords: Pair<Double, Double>?,
)

@Composable
private fun MerchantPresetChip(
    label: String,
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val rim = remember(ext.isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (ext.isDark) 0.20f else 0.75f),
                Color.White.copy(alpha = if (ext.isDark) 0.04f else 0.16f),
            ),
        )
    }
    Surface(
        modifier = modifier
            .height(46.dp)
            .pressableScale(
                pressedScale = 0.95f,
                shape = RoundedCornerShape(14.dp),
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = { onPick(label) },
            ),
        shape = RoundedCornerShape(14.dp),
        color = if (ext.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.66f),
        border = BorderStroke(0.6.dp, rim),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            FitText(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface,
            )
        }
    }
}

private fun haversineMeters(a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(b.first - a.first)
    val dLon = Math.toRadians(b.second - a.second)
    val sinLat = sin(dLat / 2.0)
    val sinLon = sin(dLon / 2.0)
    val c = 2.0 * atan2(
        sqrt(sinLat * sinLat + cos(Math.toRadians(a.first)) * cos(Math.toRadians(b.first)) * sinLon * sinLon),
        sqrt((1.0 - (sinLat * sinLat + cos(Math.toRadians(a.first)) * cos(Math.toRadians(b.first)) * sinLon * sinLon)).coerceAtLeast(0.0)),
    )
    return r * c
}

private val CALC_OPS = setOf('+', '−', '×', '÷')

/** 計算機輸入：數字、小數點、運算子。連按兩個運算子時換成後按的那個。 */
private fun appendKey(current: String, key: String): String {
    val last = current.lastOrNull()
    val lastNumber = current.takeLastWhile { it !in CALC_OPS }
    if (current.length >= 24 && key.first() !in CALC_OPS) return current
    return when {
        key.length == 1 && key.first() in CALC_OPS ->
            if (last != null && last in CALC_OPS) current.dropLast(1) + key
            else if (current == "0") current
            else if (last == '.') current.dropLast(1) + key
            else current + key
        key == "." -> when {
            lastNumber.contains(".") -> current
            last != null && last in CALC_OPS -> current + "0."
            else -> "$current."
        }
        key == "00" -> if (lastNumber == "0" || lastNumber.isEmpty() || lastNumber.length >= 10) current else current + "00"
        else -> when {
            current == "0" -> key
            lastNumber == "0" -> current.dropLast(1) + key
            lastNumber.length >= 11 -> current
            else -> current + key
        }
    }
}

/** 算式裡有沒有運算子（開頭的負號不算） */
internal fun isCalcExpr(s: String): Boolean = s.drop(1).any { it in CALC_OPS }

/** 算出算式的結果：先乘除後加減；最後多按的運算子或小數點會被忽略。算不出來時當 0。 */
internal fun evalAmount(expr: String): Double {
    var e = expr.trimEnd { it in CALC_OPS || it == '.' }
    if (e.isEmpty()) return 0.0
    val nums = mutableListOf<Double>()
    val ops = mutableListOf<Char>()
    val buf = StringBuilder()
    for (c in e) {
        if (c in CALC_OPS && buf.isNotEmpty()) {
            nums += buf.toString().toDoubleOrNull() ?: return 0.0
            ops += c; buf.clear()
        } else buf.append(c)
    }
    nums += buf.toString().toDoubleOrNull() ?: return 0.0
    // 先乘除
    val n2 = mutableListOf(nums[0]); val o2 = mutableListOf<Char>()
    ops.forEachIndexed { i, op ->
        val v = nums[i + 1]
        when (op) {
            '×' -> n2[n2.lastIndex] = n2.last() * v
            '÷' -> n2[n2.lastIndex] = if (v == 0.0) 0.0 else n2.last() / v
            else -> { o2 += op; n2 += v }
        }
    }
    var r = n2[0]
    o2.forEachIndexed { i, op -> r = if (op == '+') r + n2[i + 1] else r - n2[i + 1] }
    // 金額取到小數第二位
    return Math.round(r * 100.0) / 100.0
}

/** 結果顯示：整數不帶小數點，其他最多兩位 */
internal fun formatCalc(v: Double): String =
    if (v == Math.floor(v) && !v.isInfinite()) v.toLong().toString()
    else java.math.BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** 轉帳的轉出／轉入膠囊：目前要被下方快選填入的一側會亮起主色框；名稱完整顯示，放不下時縮字。 */
@Composable
private fun TransferEndPill(
    label: String,
    name: String,
    active: Boolean,
    tint: Color,
    rim: Brush,
    accent: Color,
    nameColor: Color,
    labelColor: Color,
    translationPx: Float,
    swapPhase: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLevel by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "transfer_pill_active",
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                translationX = translationPx
                scaleX = 1f - 0.18f * swapPhase
                scaleY = 1f - 0.14f * swapPhase
                alpha = (1f - 0.82f * swapPhase).coerceIn(0f, 1f)
            },
        shape = CircleShape,
        color = lerp(tint, accent.copy(alpha = 0.10f), activeLevel),
        border = if (active) {
            BorderStroke(0.85.dp, accent.copy(alpha = 0.5f))
        } else {
            BorderStroke(0.6.dp, rim)
        },
    ) {
        // 與借貸列同一套：一行、左標籤右名稱、同字級（labelMedium）
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1,
                softWrap = false,
            )
            FitText(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = nameColor,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 新增交易頁共用的快選列：4 等寬膠囊，左側 3 格可橫向滑動，「全部」固定在最右邊。
 * 支出、收入、轉帳、借貸、分帳都用這一列，大小與位置一致。
 */
@Composable
private fun QuickPickRow(
    items: List<String>,
    isSelected: (String) -> Boolean,
    selectedTone: Color,
    tint: Color,
    rim: androidx.compose.ui.graphics.Brush,
    textColor: Color,
    subtleColor: Color,
    allLabel: String,
    onPick: (String) -> Unit,
    onAll: () -> Unit,
    modifier: Modifier = Modifier,
    isDimmed: (String) -> Boolean = { false },
    allTag: String = "quick_pick_all",
    showAllButton: Boolean = true,
    autoScroll: Boolean = true,
    leading: @Composable (chipW: androidx.compose.ui.unit.Dp, gap: androidx.compose.ui.unit.Dp) -> Unit = { _, _ -> },
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val gap = 7.dp
        val chipW = (maxWidth - gap * 3) / 4
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        val firstSelected = items.indexOfFirst(isSelected)
        LaunchedEffect(firstSelected) {
            // 選中的項目在畫面外時自動捲過去
            if (autoScroll && firstSelected >= 3) {
                val px = with(density) { ((chipW + gap) * (firstSelected - 2)).roundToPx() }
                scroll.animateScrollTo(px.coerceAtMost(scroll.maxValue))
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = if (showAllButton) Modifier else Modifier.fillMaxWidth()) {
            Row(
                modifier = (if (showAllButton) Modifier.width(chipW * 3 + gap * 2) else Modifier.fillMaxWidth())
                    .horizontalEdgeFeather(
                        leftFade = if (scroll.canScrollBackward) 18.dp else 0.dp,
                        rightFade = if (scroll.canScrollForward) 24.dp else 0.dp,
                    )
                    .horizontalScroll(scroll),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leading(chipW, gap)
                items.forEach { name ->
                    val sel = isSelected(name)
                    Surface(
                        onClick = { onPick(name) },
                        modifier = Modifier
                            .width(chipW)
                            .height(42.dp),
                        shape = CircleShape,
                        color = if (sel) selectedTone.copy(alpha = 0.14f) else tint,
                        border = if (sel) BorderStroke(0.85.dp, selectedTone.copy(alpha = 0.6f)) else BorderStroke(0.6.dp, rim),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                            FitText(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                minFontSize = 10.sp,
                                color = if (isDimmed(name)) subtleColor.copy(alpha = 0.55f) else textColor,
                            )
                        }
                    }
                }
            }
                // 還有項目在右邊／左邊：顯示小箭頭提示可以滑
                androidx.compose.animation.AnimatedVisibility(scroll.canScrollForward, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = textColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp).background(textColor.copy(alpha = 0.08f), CircleShape))
                }
                androidx.compose.animation.AnimatedVisibility(scroll.canScrollBackward, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = textColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp).background(textColor.copy(alpha = 0.08f), CircleShape))
                }
            }
            if (showAllButton) Surface(
                onClick = onAll,
                modifier = Modifier
                    .width(chipW)
                    .height(42.dp)
                    .testTag(allTag),
                shape = CircleShape,
                color = tint,
                border = BorderStroke(0.6.dp, rim),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = allLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = subtleColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}


