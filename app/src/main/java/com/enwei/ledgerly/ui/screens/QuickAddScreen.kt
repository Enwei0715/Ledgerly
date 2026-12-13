package com.enwei.ledgerly.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.ArrowCircleUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.font.FontWeight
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
import com.enwei.ledgerly.ui.components.LedgerlyTileMap
import com.enwei.ledgerly.ui.components.MapPin
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.topSafeBarPadding
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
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
    "日常" to listOf("便利商店", "日用品", "購物", "醫療", "居家"),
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
    ) -> Unit,
    onClose: () -> Unit,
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

    val quickDateOptions = remember(today, nowTime, isZh) {
        val f = DateTimeFormatter.ISO_LOCAL_DATE
        listOf(
            (if (isZh) "現在" else "Now") to (today.format(f) to nowTime),
            (if (isZh) "昨天" else "1d ago") to (today.minusDays(1).format(f) to "19:30"),
            (if (isZh) "前天" else "2d ago") to (today.minusDays(2).format(f) to "12:15"),
            (if (isZh) "月初" else "1st") to (today.withDayOfMonth(1).format(f) to "09:00"),
        )
    }

    val accountNames = remember(state.accounts) {
        state.accounts.map { it.name }.ifEmpty { listOf("現金", "銀行帳戶") }
    }
    var showAccountsManager by remember { mutableStateOf(false) }
    var noteFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density).toFloat()
    val imeMaxPx = with(density) { 260.dp.toPx() }
    val imeFraction = (imeBottomPx / imeMaxPx).coerceIn(0f, 1f)
    val imeOpen = imeBottomPx > 0f
    val focusManager = LocalFocusManager.current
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

    var mode by remember { mutableStateOf(initialMode.ifBlank { "Expense" }) }
    var amountStr by remember { mutableStateOf(initialAmount.ifBlank { "0" }) }
    var currencyIdx by remember { mutableStateOf(0) } // 0 = TWD, 1 = JPY, 2 = USD
    var merchant by remember { mutableStateOf(initialMerchant) }
    var catMain by remember { mutableStateOf(initialCatMain.ifBlank { "餐飲" }) }
    var catSub by remember { mutableStateOf(initialCatSub.ifBlank { "餐飲" }) }
    var selectedAccount by remember(state.defaultAccountName, accountNames, initialAccount) {
        mutableStateOf(
            initialAccount.takeIf { it.isNotBlank() && it in accountNames }
                ?: state.defaultAccountName.takeIf { it in accountNames }
                ?: accountNames.first(),
        )
    }
    var transferFrom by remember(accountNames, initialAccount) {
        mutableStateOf(initialAccount.takeIf { it.isNotBlank() && it in accountNames } ?: accountNames.first())
    }
    var transferTo by remember(accountNames) {
        mutableStateOf(accountNames.getOrElse(1) { accountNames.first() })
    }
    var iouLent by remember { mutableStateOf(true) }
    var iouContact by remember(state.friends) {
        mutableStateOf(state.friends.firstOrNull()?.name ?: "好友")
    }
    var iouAccount by remember(accountNames, initialAccount) {
        mutableStateOf(initialAccount.takeIf { it.isNotBlank() && it in accountNames } ?: accountNames.first())
    }
    var dateIso by remember(initialDateIso) {
        mutableStateOf(initialDateIso.ifBlank { today.format(DateTimeFormatter.ISO_LOCAL_DATE) })
    }
    var timeText by remember(initialTimeText) { mutableStateOf(initialTimeText.ifBlank { nowTime }) }
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var showCategorySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var accountPickTarget by remember { mutableStateOf("quick") }
    var showDateSheet by remember { mutableStateOf(false) }
    var showMerchantSheet by remember { mutableStateOf(false) }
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

    LaunchedEffect(merchant) {
        val m = merchant.trim()
        if (m.isBlank()) {
            merchantLocation = null
            userLocation?.let { mapCenter = it }
            return@LaunchedEffect
        }
        val baseCenter = userLocation ?: mapCenter
        val hit = withContext(Dispatchers.IO) {
            PlaceHints.merchantPins()[m]
                ?: PlaceHints.merchantGeo()[m]
                ?: StoreMapClient.map?.search(m, baseCenter.first, baseCenter.second, 5_000, 1)
                    ?.firstOrNull()?.let { it.lat to it.lon }
        }
        if (hit != null) {
            merchantLocation = hit
            mapCenter = hit
        }
    }

    val numericInput = amountStr.toDoubleOrNull() ?: 0.0
    val jpyPerTwd = state.fxRates["JPY"] ?: 4.65
    val usdPerTwd = state.fxRates["USD"] ?: 0.031
    val twdAmount = when (currencyIdx) {
        1 -> (numericInput / jpyPerTwd).roundToInt().toDouble()
        2 -> (numericInput / usdPerTwd).roundToInt().toDouble()
        else -> numericInput
    }
    val curSymbol = when (currencyIdx) {
        1 -> "¥"
        2 -> "US$"
        else -> "NT$"
    }

    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { 124.dp.toPx() }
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
    val pillGlassRim = remember(ext.isDark, colors.outline) {
        if (ext.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.06f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    colors.outline.copy(alpha = 0.15f),
                    colors.outline.copy(alpha = 0.22f),
                ),
            )
        }
    }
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
                                                contentDescription = "Merchant",
                                                tint = accentPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = merchant.ifBlank { if (isZh) "商家 / 地點" else "Merchant / Place" },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                                                contentDescription = "My Location",
                                                tint = if (hasLocationPerm) accentPrimary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                }
                                if (isLeftHand) {
                                    gpsButton()
                                    merchantChip()
                                } else {
                                    merchantChip()
                                    gpsButton()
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
                                    text = if (Mapbox.tilesEnabled) "© Mapbox © OSM" else "© OpenStreetMap",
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
                                            "Income" -> strings.income
                                            "Transfer" -> strings.transfer
                                            "IOU" -> if (iouLent) "${strings.iou} ${strings.owedToYou}" else "${strings.iou} ${strings.youOwe}"
                                            else -> strings.expense
                                        }
                                        Text(
                                            text = typeTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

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
                                                        onClick = { currencyIdx = (currencyIdx + 1) % 3 },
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
                                                        contentDescription = "Switch Currency",
                                                        tint = colors.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                            val amountFontSize = when {
                                                amountStr.length <= 6 -> 34.sp
                                                amountStr.length <= 9 -> 26.sp
                                                else -> 21.sp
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
                                        if (currencyIdx != 0) {
                                            Text(
                                                text = "≈ NT$ ${twdAmount.roundToInt()}",
                                                style = MaterialTheme.typography.labelSmall.tabular,
                                                color = colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                            tint = if (ext.isDark) Color(0xFF0E1611).copy(alpha = 0.42f) else Color(0xFFF3F6F3).copy(alpha = 0.52f),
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
                                        .border(0.6.dp, Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.55f), CircleShape),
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
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            accountPickTarget = "from"
                                                            showAccountSheet = true
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(42.dp)
                                                            .graphicsLayer {
                                                                translationX = centerPullPx * swapPhase
                                                                scaleX = 1f - 0.18f * swapPhase
                                                                scaleY = 1f - 0.14f * swapPhase
                                                                alpha = (1f - 0.82f * swapPhase).coerceIn(0f, 1f)
                                                            }
                                                            .testTag("transfer_from_button"),
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, pillGlassRim),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 13.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text("轉出", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                                            Text(
                                                                text = transferFrom.take(8),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = colors.onSurface,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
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
                                                                contentDescription = "Swap accounts",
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
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            accountPickTarget = "to"
                                                            showAccountSheet = true
                                                        },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(42.dp)
                                                            .graphicsLayer {
                                                                translationX = -centerPullPx * swapPhase
                                                                scaleX = 1f - 0.18f * swapPhase
                                                                scaleY = 1f - 0.14f * swapPhase
                                                                alpha = (1f - 0.82f * swapPhase).coerceIn(0f, 1f)
                                                            }
                                                            .testTag("transfer_to_button"),
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, pillGlassRim),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 13.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text("轉入", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                                            Text(
                                                                text = transferTo.take(8),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = accentPrimary,
                                                                maxLines = 1,
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    accountNames.take(4).forEach { accName ->
                                                        val isTo = transferTo == accName
                                                        val isFrom = transferFrom == accName
                                                        Surface(
                                                            onClick = {
                                                                haptics.tap()
                                                                if (accName == transferFrom) {
                                                                    val tmp = transferFrom
                                                                    transferFrom = transferTo
                                                                    transferTo = tmp
                                                                } else {
                                                                    transferTo = accName
                                                                }
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(42.dp),
                                                            shape = CircleShape,
                                                            color = if (isTo) accentPrimary.copy(alpha = 0.22f) else glassPillTint,
                                                            border = if (isTo || isFrom) {
                                                                BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.65f))
                                                            } else {
                                                                BorderStroke(0.6.dp, pillGlassRim)
                                                            },
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                                Text(
                                                                    text = accName,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (isTo) colors.onSurface else colors.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        "IOU" -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                // Row 1: Toggle direction pill + full-width Account pill (no truncation for "國泰信用卡"/"國泰簽帳")
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                ) {
                                                    val dirBg by animateColorAsState(
                                                        targetValue = if (iouLent) accentPrimary else glassPillTint,
                                                        animationSpec = tween(200),
                                                        label = "iou_dir_bg",
                                                    )
                                                    val dirBorder = if (iouLent) null else BorderStroke(0.95.dp, colors.error.copy(alpha = 0.72f))
                                                    val dirContent by animateColorAsState(
                                                        targetValue = if (iouLent) accentOnPrimary else colors.onSurface,
                                                        animationSpec = tween(200),
                                                        label = "iou_dir_content",
                                                    )
                                                    val dirIconTint by animateColorAsState(
                                                        targetValue = if (iouLent) accentOnPrimary else colors.error,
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
                                                            .defaultMinSize(minWidth = 96.dp)
                                                            .height(42.dp)
                                                            .testTag("iou_direction_button"),
                                                        shape = CircleShape,
                                                        color = dirBg,
                                                        border = dirBorder,
                                                    ) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.Center,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 13.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.ArrowCircleUp,
                                                                contentDescription = if (isZh) (if (iouLent) "借出" else "借入") else (if (iouLent) "Lent" else "Borrowed"),
                                                                tint = dirIconTint,
                                                                modifier = Modifier
                                                                    .size(17.dp)
                                                                    .graphicsLayer { rotationZ = iouArrowFlip },
                                                            )
                                                            Spacer(Modifier.width(5.dp))
                                                            Text(
                                                                text = if (isZh) (if (iouLent) "借出" else "借入") else (if (iouLent) "Lent" else "Borrowed"),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = dirContent,
                                                                maxLines = 1,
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
                                                                text = if (isZh) "帳戶" else "Account",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.onSurfaceVariant,
                                                            )
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            ) {
                                                                Text(
                                                                    text = iouAccount,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = colors.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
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
                                                // Row 2: Contact picker pill + 3 quick contacts
                                                val quickContacts = remember(state.friends, iouContact) {
                                                    val base = state.friends.map { it.name }.ifEmpty { listOf("好友", "同學", "同事", "家人") }
                                                    (base.filter { it != iouContact } + base.filter { it == iouContact })
                                                        .distinct()
                                                        .take(3)
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            accountPickTarget = "iou-contact"
                                                            showAccountSheet = true
                                                        },
                                                        modifier = Modifier
                                                            .weight(1.35f)
                                                            .height(42.dp)
                                                            .testTag("iou_contact_button"),
                                                        shape = CircleShape,
                                                        color = accentPrimary.copy(alpha = 0.16f),
                                                        border = BorderStroke(0.75.dp, accentPrimary.copy(alpha = 0.55f)),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = iouContact,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = colors.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Rounded.ExpandMore,
                                                                contentDescription = null,
                                                                tint = accentPrimary,
                                                                modifier = Modifier.size(15.dp),
                                                            )
                                                        }
                                                    }
                                                    quickContacts.forEach { contactName ->
                                                        val picked = iouContact == contactName
                                                        Surface(
                                                            onClick = {
                                                                haptics.tap()
                                                                iouContact = contactName
                                                            },
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(42.dp),
                                                            shape = CircleShape,
                                                            color = if (picked) accentPrimary.copy(alpha = 0.22f) else glassPillTint,
                                                            border = if (picked) {
                                                                BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.72f))
                                                            } else {
                                                                BorderStroke(0.6.dp, pillGlassRim)
                                                            },
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                                Text(
                                                                    text = contactName,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (picked) colors.onSurface else colors.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                                Surface(
                                                    onClick = {
                                                        haptics.tap()
                                                        showCategorySheet = true
                                                    },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp)
                                                        .testTag("category_picker_button"),
                                                    shape = CircleShape,
                                                    color = glassPillTint,
                                                    border = BorderStroke(0.6.dp, pillGlassRim),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.LocalCafe,
                                                                contentDescription = "Category",
                                                                tint = accentPrimary,
                                                                modifier = Modifier.size(17.dp),
                                                            )
                                                            Text(catMain, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                                            if (catSub.isNotBlank() && catSub != catMain) {
                                                                Text("/", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant.copy(alpha = 0.42f))
                                                                Text(catSub, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accentPrimary)
                                                            }
                                                        }
                                                        Icon(
                                                            imageVector = Icons.Rounded.ExpandMore,
                                                            contentDescription = "Change category",
                                                            tint = colors.onSurfaceVariant,
                                                            modifier = Modifier.size(17.dp),
                                                        )
                                                    }
                                                }

                                                val accQuickRowState = rememberLazyListState()
                                                LaunchedEffect(selectedAccount, accountNames) {
                                                    val idx = accountNames.indexOf(selectedAccount)
                                                    if (idx >= 0) accQuickRowState.animateScrollToItem(idx)
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    LazyRow(
                                                        state = accQuickRowState,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .horizontalEdgeFeather(rightFade = 24.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        lazyRowItems(accountNames, key = { "qa_acc_$it" }) { accName ->
                                                            val selected = selectedAccount == accName
                                                            Surface(
                                                                onClick = { selectedAccount = accName },
                                                                modifier = Modifier
                                                                    .widthIn(min = 66.dp)
                                                                    .height(40.dp),
                                                                shape = CircleShape,
                                                                color = if (selected) accentPrimary.copy(alpha = 0.22f) else glassPillTint,
                                                                border = if (selected) {
                                                                    BorderStroke(0.85.dp, accentPrimary.copy(alpha = 0.72f))
                                                                } else {
                                                                    BorderStroke(0.6.dp, pillGlassRim)
                                                                },
                                                            ) {
                                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                                    Text(
                                                                        text = accName,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                                                        maxLines = 1,
                                                                        softWrap = false,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            accountPickTarget = "quick"
                                                            showAccountSheet = true
                                                        },
                                                        modifier = Modifier
                                                            .height(40.dp)
                                                            .testTag("acc_all_button"),
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, pillGlassRim),
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                            Text(
                                                                text = "${strings.allLabel} (${accountNames.size})",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.onSurfaceVariant,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    }
                                }

                                // Past note suggestions bar (only shown while Note field is focused)
                                val pastNotes = remember(state.transactions, note) {
                                    val q = note.trim()
                                    state.transactions
                                        .asSequence()
                                        .map { it.note.trim() }
                                        .filter { it.isNotBlank() && it != q && (q.isBlank() || it.contains(q, ignoreCase = true)) }
                                        .distinct()
                                        .take(8)
                                        .toList()
                                }
                                AnimatedVisibility(
                                    visible = noteFocused && pastNotes.isNotEmpty(),
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut(),
                                ) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        lazyRowItems(pastNotes, key = { it }) { hintNote ->
                                            Surface(
                                                onClick = {
                                                    haptics.selection()
                                                    note = hintNote
                                                },
                                                shape = CircleShape,
                                                color = glassPillTint,
                                                border = BorderStroke(0.6.dp, pillGlassRim),
                                            ) {
                                                Text(
                                                    text = hintNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                )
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
                                                    contentDescription = "Date and Time",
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
                                                    contentDescription = "Place",
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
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
                                                    .padding(horizontal = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.EditNote,
                                                    contentDescription = "Note",
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                                Box(modifier = Modifier.weight(1f)) {
                                                    if (note.isEmpty()) {
                                                        Text(
                                                            text = strings.addNoteHint,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = colors.onSurfaceVariant.copy(alpha = 0.72f),
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = note,
                                                        onValueChange = { note = it },
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = colors.onSurface),
                                                        cursorBrush = SolidColor(accentPrimary),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .onFocusChanged { noteFocused = it.isFocused }
                                                            .testTag("quick_add_note_input"),
                                                    )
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

                                // 4x4 Ergonomic Frosted Keypad (synced frame-by-frame with IME insets so amount stays visible)
                                if (imeFraction < 0.99f) {
                                val keypadHeight = (216f * (1f - imeFraction)).dp
                                val keypadAlpha = (1f - imeFraction * 1.4f).coerceIn(0f, 1f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(keypadHeight)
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
                                                    .weight(1f)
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
                                                        contentDescription = "Backspace",
                                                        tint = colors.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(1f)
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
                                                    .weight(2f)
                                                    .pressableScale(
                                                        pressedScale = 0.95f,
                                                        shape = RoundedCornerShape(16.dp),
                                                        haptic = HapticStyle.NONE,
                                                        onClick = {
                                                            if (hasSaved) return@pressableScale
                                                            val freshNum = amountStr.toDoubleOrNull() ?: 0.0
                                                            val freshTwd = when (currencyIdx) {
                                                                1 -> (freshNum / jpyPerTwd).roundToInt().toDouble()
                                                                2 -> (freshNum / usdPerTwd).roundToInt().toDouble()
                                                                else -> freshNum
                                                            }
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
                                                            hasSaved = true
                                                            haptics.confirm()
                                                            val kind = when (mode) {
                                                                "Income" -> "INCOME"
                                                                "Transfer" -> "TRANSFER"
                                                                "IOU" -> "IOU"
                                                                else -> "EXPENSE"
                                                            }
                                                            val fxNote = when (currencyIdx) {
                                                                1 -> "¥$amountStr FX"
                                                                2 -> "US$$amountStr FX"
                                                                else -> ""
                                                            }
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
                                                                iouContact,
                                                                dateIso,
                                                                timeText,
                                                                note.ifBlank { fxNote },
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
                                                        contentDescription = "Save Transaction",
                                                        modifier = Modifier.size(26.dp),
                                                    )
                                                    Text(
                                                        text = if (editingTxId != null) {
                                                            if (strings.locale == AppLocale.ZH_TW_TWD) "更新" else "Update"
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
                                        Column(
                                            modifier = Modifier.weight(3f),
                                            verticalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            keys.forEach { row ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                ) {
                                                    row.forEach { key ->
                                                        val isSecondary = key == "00" || key == "."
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
                                                                    color = colors.onSurface,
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
                    text = if (isZh) {
                        if (catEditMode) "編輯分類" else "選擇分類"
                    } else {
                        if (catEditMode) "Edit Categories" else "Category"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = sheetFg,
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
                                    contentDescription = "Delete selected categories",
                                    tint = colors.error,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isZh) "刪除 (${selectedDeleteCatIds.size})" else "Delete (${selectedDeleteCatIds.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.error,
                                )
                            }
                        }
                    }
                    if (catEditMode) {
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
                                    contentDescription = "Add main category",
                                    tint = accentPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (isZh) "主分類" else "Main",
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
                                text = if (catEditMode) "完成" else "編輯",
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
                        Icon(Icons.Rounded.Search, contentDescription = "Search categories", tint = sheetSubtle)
                        Box(modifier = Modifier.weight(1f)) {
                            if (search.isEmpty()) {
                                Text(
                                    text = if (isZh) "搜尋分類" else "Search categories",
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
                Text(
                    text = if (isZh) "點選刪除・長按拖曳排序" else "Tap to select・Hold & drag to reorder",
                    style = MaterialTheme.typography.labelSmall,
                    color = sheetSubtle,
                )
            }
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalEdgeFeather(leftFade = 6.dp, rightFade = 24.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                lazyRowItems(tree.keys.toList(), key = { "qa_cat_main_$it" }) { main ->
                    val active = activeMain == main
                    Surface(
                        onClick = {
                            activeMain = main
                            selectedDeleteCatIds = emptySet()
                        },
                        modifier = Modifier.height(38.dp),
                        shape = CircleShape,
                        color = if (active) accentPrimary else glassPillTint,
                        border = if (active) null else BorderStroke(0.6.dp, pillGlassRim),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = main,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) accentOnPrimary else sheetFg,
                            )
                        }
                    }
                }
            }

            if (catEditMode) {
                val editScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalEdgeFeather(
                            topFade = 10.dp,
                            bottomFade = 28.dp,
                            fadeTop = editScroll.canScrollBackward,
                            fadeBottom = editScroll.canScrollForward,
                        )
                        .verticalScroll(editScroll),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (currentSubEntities.isEmpty()) {
                        Text(
                            text = if (isZh) "尚無自訂子分類" else "No custom subcategories",
                            style = MaterialTheme.typography.bodySmall,
                            color = sheetSubtle,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    } else {
                        currentSubEntities.forEachIndexed { idx, entity ->
                            key(entity.id) {
                                val checked = entity.id in selectedDeleteCatIds
                                val isDragging = draggingCatId == entity.id
                                val latestIdx by rememberUpdatedState(idx)
                                val latestSubs by rememberUpdatedState(currentSubEntities)
                                val shiftPx by animateFloatAsState(
                                    targetValue = when {
                                        draggingCatId == null || isDragging -> 0f
                                        catDragOriginIdx in 0 until catDragTargetIdx && idx in (catDragOriginIdx + 1)..catDragTargetIdx -> -catRowHeightPx
                                        catDragOriginIdx > catDragTargetIdx && catDragTargetIdx >= 0 && idx in catDragTargetIdx until catDragOriginIdx -> catRowHeightPx
                                        else -> 0f
                                    },
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "catSubShift",
                                )
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .graphicsLayer {
                                            translationY = if (isDragging) catDragOffsetPx else shiftPx
                                            scaleX = if (isDragging) 1.02f else 1f
                                            scaleY = if (isDragging) 1.02f else 1f
                                        }
                                        .pointerInput(entity.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    haptics.selection()
                                                    draggingCatId = entity.id
                                                    catDragOriginIdx = latestIdx
                                                    catDragTargetIdx = latestIdx
                                                    catDragOffsetPx = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val maxIdx = latestSubs.lastIndex
                                                    if (maxIdx > 0) {
                                                        val minOff = -catDragOriginIdx * catRowHeightPx
                                                        val maxOff = (maxIdx - catDragOriginIdx) * catRowHeightPx
                                                        catDragOffsetPx = (catDragOffsetPx + dragAmount.y).coerceIn(minOff, maxOff)
                                                        val deltaSlots = (catDragOffsetPx / catRowHeightPx).roundToInt()
                                                        val nextTarget = (catDragOriginIdx + deltaSlots).coerceIn(0, maxIdx)
                                                        if (nextTarget != catDragTargetIdx) {
                                                            catDragTargetIdx = nextTarget
                                                            haptics.selection()
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    val from = catDragOriginIdx
                                                    val to = catDragTargetIdx
                                                    val snapshot = latestSubs
                                                    draggingCatId = null
                                                    catDragOriginIdx = -1
                                                    catDragTargetIdx = -1
                                                    catDragOffsetPx = 0f
                                                    if (from in snapshot.indices && to in snapshot.indices && from != to) {
                                                        val reordered = snapshot.toMutableList()
                                                        val moved = reordered.removeAt(from)
                                                        reordered.add(to, moved)
                                                        onReorderCategories(reordered.mapIndexed { pos, e -> e.copy(sortOrder = pos) })
                                                        haptics.confirm()
                                                    }
                                                },
                                                onDragCancel = {
                                                    draggingCatId = null
                                                    catDragOriginIdx = -1
                                                    catDragTargetIdx = -1
                                                    catDragOffsetPx = 0f
                                                },
                                            )
                                        }
                                        .clickable {
                                            selectedDeleteCatIds = if (checked) {
                                                selectedDeleteCatIds - entity.id
                                            } else {
                                                selectedDeleteCatIds + entity.id
                                            }
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (checked) colors.error.copy(alpha = 0.14f) else glassPillTint,
                                    border = if (checked) {
                                        BorderStroke(0.7.dp, colors.error.copy(alpha = 0.55f))
                                    } else {
                                        BorderStroke(0.7.dp, pillGlassRim)
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(if (checked) colors.error else Color.Transparent)
                                                    .border(
                                                        1.2.dp,
                                                        if (checked) colors.error else sheetSubtle.copy(alpha = 0.55f),
                                                        CircleShape,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (checked) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = entity.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = sheetFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = "Reorder",
                                            tint = sheetSubtle.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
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
                                Text(
                                    text = if (isZh) "+ 新增「$activeMain」子分類" else "+ Add $activeMain subcategory",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sheetSubtle.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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
                                text = if (isZh) "新增" else "Add",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (newSubCatInput.isNotBlank()) accentOnPrimary else sheetSubtle,
                            )
                        }
                    }
                }
            } else {
                val subs = (tree[activeMain] ?: emptyList()).filter {
                    search.isBlank() || it.contains(search, ignoreCase = true)
                }
                val gridRows = ((subs.size + 2) / 3).coerceIn(1, 3)
                val dynamicGridHeight = (gridRows * 46 + (gridRows - 1) * 8).dp
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(dynamicGridHeight),
                ) {
                    items(subs) { sub ->
                        val active = catMain == activeMain && catSub == sub
                        Surface(
                            onClick = {
                                catMain = activeMain
                                catSub = sub
                                showCategorySheet = false
                            },
                            modifier = Modifier.height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) accentPrimary else glassPillTint,
                            border = if (active) null else BorderStroke(0.6.dp, pillGlassRim),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (active) "$sub ✓" else sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) accentOnPrimary else sheetFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showConfirmCatDelete) {
        GlassAlertDialog(
            onDismissRequest = { showConfirmCatDelete = false },
            title = { Text("確認刪除分類") },
            text = { Text("確定刪除已選取的 ${selectedDeleteCatIds.size} 個分類嗎？歷史交易仍會保留。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.rigidImpact()
                        onDeleteCategories(selectedDeleteCatIds)
                        selectedDeleteCatIds = emptySet()
                        showConfirmCatDelete = false
                    },
                ) {
                    Text("確認刪除", color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmCatDelete = false }) { Text("取消") }
            },
        )
    }

    if (showAddMainCatDialog) {
        GlassAlertDialog(
            onDismissRequest = { showAddMainCatDialog = false },
            title = { Text("新增主分類") },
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
                        Text("輸入主分類名稱...", style = MaterialTheme.typography.bodySmall, color = sheetSubtle.copy(alpha = 0.7f))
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
                    Text("新增", color = accentPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMainCatDialog = false }) { Text("取消") }
            },
        )
    }

    QuickAddGlassOverlay(
        visible = showAccountSheet,
        onDismiss = { showAccountSheet = false },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (accountPickTarget == "iou-contact") "選擇對象" else "所有帳戶 (${accountNames.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = sheetFg,
                )
                if (accountPickTarget != "iou-contact") {
                    Surface(
                        onClick = {
                            haptics.tap()
                            showAccountSheet = false
                            showAccountsManager = true
                        },
                        shape = CircleShape,
                        color = glassPillTint,
                        border = BorderStroke(0.6.dp, pillGlassRim),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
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
                                text = if (strings.locale == AppLocale.ZH_TW_TWD) "管理" else "Manage",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetFg,
                            )
                        }
                    }
                }
            }
            if (accountPickTarget == "iou-contact") {
                val contacts = state.friends.map { it.name }.ifEmpty { listOf("好友", "同事", "家人") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    contacts.take(3).forEach { person ->
                        Surface(
                            onClick = {
                                haptics.tap()
                                iouContact = person
                                showAccountSheet = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = if (iouContact == person) accentPrimary else glassPillTint,
                            border = if (iouContact == person) null else BorderStroke(0.6.dp, pillGlassRim),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = person,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (iouContact == person) accentOnPrimary else sheetFg,
                                )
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
                                                    "from" -> transferFrom = accName
                                                    "to" -> transferTo = accName
                                                    "iou-acc" -> iouAccount = accName
                                                    else -> selectedAccount = accName
                                                }
                                                showAccountSheet = false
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
                                                Text(
                                                    text = accName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isCur) accentOnPrimary else sheetFg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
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
                text = if (isZh) "日期與時間" else "Date & Time",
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
                        Icon(Icons.Rounded.ExpandMore, contentDescription = "Pick Date", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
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
                        Icon(Icons.Rounded.Schedule, contentDescription = "Pick Time", tint = accentPrimary, modifier = Modifier.size(16.dp))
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
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        Text(if (isZh) "取消" else "Cancel", color = colors.onSurfaceVariant)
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
                        Text(if (isZh) "確定" else "Confirm", fontWeight = FontWeight.SemiBold)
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
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (isZh) "調整時間" else "Select Time",
                    style = MaterialTheme.typography.titleLarge,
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
                        Text(if (isZh) "取消" else "Cancel", color = colors.onSurfaceVariant)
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
                        Text(if (isZh) "確定" else "Confirm", fontWeight = FontWeight.SemiBold)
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
        var searchResults by remember { mutableStateOf<List<Mapbox.Place>>(emptyList()) }
        var nearbyPlaces by remember { mutableStateOf<List<Mapbox.Place>>(emptyList()) }
        var isSearchingPlaces by remember { mutableStateOf(false) }

        LaunchedEffect(showMerchantSheet) {
            if (showMerchantSheet) {
                nearbyPlaces = withContext(Dispatchers.IO) {
                    PlaceSearch.nearby(mapCenter.first, mapCenter.second, allowBuiltIn = false)
                }
            }
        }

        LaunchedEffect(merchantDraft, showMerchantSheet) {
            if (!showMerchantSheet) return@LaunchedEffect
            val q = merchantDraft.trim()
            if (q.length < 2) {
                searchResults = emptyList()
                isSearchingPlaces = false
                return@LaunchedEffect
            }
            delay(350)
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
                Text(if (isZh) "商家名稱" else "Merchant", style = MaterialTheme.typography.headlineSmall, color = sheetFg)
                if (isSearchingPlaces) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.6.dp,
                            color = accentPrimary,
                        )
                        Text(
                            text = if (isZh) "搜尋中" else "Searching",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentPrimary,
                        )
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
                    Icon(Icons.Rounded.Search, contentDescription = "Search Merchant", tint = accentPrimary, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (merchantDraft.isEmpty()) {
                            Text(
                                text = if (isZh) "輸入商家關鍵字" else "Search merchant",
                                style = MaterialTheme.typography.bodySmall,
                                color = sheetSubtle.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = sheetSubtle, modifier = Modifier.size(16.dp))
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
                if (cleanDraft.isNotEmpty()) {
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
                            Text(
                                text = if (isZh) "直接使用「$cleanDraft」" else "Use \"$cleanDraft\"",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = sheetFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (searchResults.isNotEmpty()) {
                    Text(if (isZh) "地點搜尋結果" else "Search Results", style = MaterialTheme.typography.labelSmall, color = accentPrimary)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        searchResults.forEach { place ->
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
                                        Text(
                                            text = place.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = sheetFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (place.address.isNotBlank()) {
                                            Text(
                                                text = place.address,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = sheetSubtle,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                } else if (nearbyPlaces.isNotEmpty()) {
                    Text(if (isZh) "附近店家" else "Nearby", style = MaterialTheme.typography.labelSmall, color = accentPrimary)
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

                Text(if (isZh) "常用與最近商家" else "Recent Merchants", style = MaterialTheme.typography.labelSmall, color = accentPrimary)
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
                Spacer(Modifier.height(10.dp))
            }
        }
    }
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
                tint = if (isDark) Color(0xFF0E1611).copy(alpha = 0.52f) else Color(0xFFF3F6F3).copy(alpha = 0.62f),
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
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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

private fun appendKey(current: String, key: String): String {
    return when (key) {
        "." -> if (current.contains(".")) current else "$current."
        "00" -> if (current == "0") "0" else if (current.length < 10) "${current}00" else current
        else -> if (current == "0") key else if (current.length < 11) "$current$key" else current
    }
}
