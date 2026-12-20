package com.enwei.ledgerly.ui

import androidx.lifecycle.repeatOnLifecycle
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import com.enwei.ledgerly.ui.effects.ambientGlassCanvas
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.viewinterop.AndroidView
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import com.enwei.ledgerly.ui.components.LiquidLogoLoadingView
import com.enwei.ledgerly.ui.components.SpotlightWalkthroughOverlay
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalModalBlurCoordinator
import com.enwei.ledgerly.ui.effects.ModalBlurCoordinator
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.enwei.ledgerly.LedgerlyApp
import com.enwei.ledgerly.security.AppLockController
import com.enwei.ledgerly.ui.components.BiometricLockOverlay
import com.enwei.ledgerly.ui.components.FloatingNavDock
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import com.enwei.ledgerly.ui.components.PrimaryTab
import com.enwei.ledgerly.ui.components.QuickAddRadialMenuOverlay
import com.enwei.ledgerly.ui.effects.LedgerlyMotion
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.gestureFocusBlur
import com.enwei.ledgerly.ui.effects.rememberLedgerlyHaptics
import com.enwei.ledgerly.ui.screens.AccountDetailScreen
import com.enwei.ledgerly.ui.screens.AiStockReportScreen
import com.enwei.ledgerly.ui.screens.AssetsScreen
import com.enwei.ledgerly.ui.screens.CalendarScreen
import com.enwei.ledgerly.ui.screens.FilterSearchScreen
import com.enwei.ledgerly.ui.screens.LedgerHomeScreen
import com.enwei.ledgerly.ui.screens.OnboardingScreen
import com.enwei.ledgerly.ui.screens.PendingReviewScreen
import com.enwei.ledgerly.ui.screens.QuickAddScreen
import com.enwei.ledgerly.ui.screens.SettingsScreen
import com.enwei.ledgerly.ui.screens.SplitLedgerScreen
import com.enwei.ledgerly.ui.screens.StatisticsMapScreen
import com.enwei.ledgerly.ui.screens.StockDetailScreen
import com.enwei.ledgerly.ui.screens.StocksScreen
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.LedgerlyThemePalette
import com.enwei.ledgerly.ui.theme.LocalLedgerlyStrings
import com.enwei.ledgerly.ui.theme.stringsForLanguageCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private object Routes {
    const val LEDGER = "ledger"
    const val ASSETS = "assets"
    const val STOCKS = "stocks"
    const val SETTINGS = "settings"
    const val QUICK_ADD = "quick_add"
    const val REVIEW = "review"
    const val STATS = "stats"
    const val CALENDAR = "calendar"
    const val FILTER = "filter"
    const val SPLIT = "split"
}

private sealed interface SheetPopup {
    data class QuickAdd(
        val mode: String = "Expense",
        val merchant: String = "",
        val amount: String = "0",
        val catMain: String = "餐飲",
        val catSub: String = "餐飲",
        val editTxId: Long? = null,
        val accountName: String = "",
        val dateIso: String = "",
        val timeText: String = "",
        val note: String = "",
        /** 編輯借貸時：原本的對象與方向 */
        val contact: String = "",
        val lent: Boolean = true,
        val splitOn: Boolean = false,
        val splitFriends: List<String> = emptyList(),
        val splitPayer: String? = null,
        val splitCustom: Map<String, String> = emptyMap(),
    ) : SheetPopup

    data object PendingReview : SheetPopup
    data object StatsMap : SheetPopup
    data object Calendar : SheetPopup
    data class FilterSearch(val initialCategory: String? = null) : SheetPopup
    data class AccountDetail(val accountId: Long?) : SheetPopup
    data class StockDetail(val ticker: String?) : SheetPopup
    data object SplitLedger : SheetPopup
    data object AiReport : SheetPopup
    data object Settings : SheetPopup
}

class MainActivity : FragmentActivity() {

    private val viewModel: LedgerlyViewModel by viewModels {
        LedgerlyViewModelFactory(application)
    }

    private var pendingExternalRoute by mutableStateOf<String?>(null)
    private var pendingFriendInviteCode by mutableStateOf<String?>(null)
    private var isUnlocked by mutableStateOf(false)
    private var lastBackgroundMs: Long = 0L

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Permission result handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialSettings = LedgerlyApp.repo.settings.value
        isUnlocked = !AppLockController.isLockEnabled(initialSettings)
        I18n.init(this, initialSettings.language)

        handleIncomingIntent(intent)
        requestNotificationsIfNeeded()

        setContent {
            val state by viewModel.uiState.collectAsState()
            val isDark = isDarkTheme(state.settings.themeMode)
            val palette = LedgerlyThemePalette.fromKey(state.settings.themePreset)
            val lockEnabled = AppLockController.isLockEnabled(state.settings)
            val needsUnlock = lockEnabled && !isUnlocked

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            LaunchedEffect(state.settings.language) {
                I18n.init(this@MainActivity, state.settings.language)
                applyAppLocale(this@MainActivity, state.settings.language)
            }

            val screenProtect = state.settings.screenProtect ?: lockEnabled
            LaunchedEffect(screenProtect) {
                if (screenProtect) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val haptics = rememberLedgerlyHaptics(state.settings.hapticsEnabled)
            val strings = remember(state.settings.language, state.settings.baseCurrency, state.fxRates) {
                stringsForLanguageCode(
                    language = state.settings.language,
                    baseCurrency = state.settings.baseCurrency,
                    fxRates = state.fxRates,
                )
            }

            var crashTrace by remember {
                mutableStateOf(
                    runCatching {
                        val file = File(filesDir, LedgerlyApp.CRASH_FILE)
                        if (file.exists()) {
                            file.readText().also { file.delete() }
                        } else null
                    }.getOrNull(),
                )
            }

            val baseDensity = LocalDensity.current
            val uiScale = state.settings.uiScale.coerceIn(0.88f, 1.12f)
            val themeTransition = remember { com.enwei.ledgerly.ui.effects.ThemeTransitionController() }
            // 介面大小與跨機統一基準寬度：所有直式手機都以 362dp 等比例縮放，確保大／小螢幕與不同系統 DPI 下比例一致
            val cfg = androidx.compose.ui.platform.LocalConfiguration.current
            val screenWdp = cfg.screenWidthDp
            val widthPx = androidx.compose.ui.platform.LocalContext.current.resources.displayMetrics.widthPixels
            val refDensity = if (screenWdp in 280..599 && widthPx > 0) {
                (widthPx / 362f).coerceIn(baseDensity.density * 0.78f, baseDensity.density * 1.35f)
            } else {
                baseDensity.density
            }
            val scaledDensity = remember(baseDensity, refDensity, uiScale) {
                Density(
                    density = refDensity * uiScale,
                    fontScale = baseDensity.fontScale.coerceIn(0.95f, 1.05f),
                )
            }

            LedgerlyTheme(
                darkTheme = isDark,
                palette = palette,
                locale = strings.locale,
                fontStyle = state.settings.fontStyle,
            ) {
                CompositionLocalProvider(
                    LocalDensity provides scaledDensity,
                    LocalLedgerlyHaptics provides haptics,
                    LocalLedgerlyStrings provides strings,
                    com.enwei.ledgerly.ui.effects.LocalThemeTransition provides themeTransition,
                ) {
                    com.enwei.ledgerly.ui.effects.ThemeTransitionHost(controller = themeTransition) {
                        MainRoot(
                            state = state,
                            isDark = isDark,
                            needsUnlock = needsUnlock,
                            pendingRoute = pendingExternalRoute,
                            pendingFriendCode = pendingFriendInviteCode,
                            onConsumePendingRoute = { pendingExternalRoute = null },
                            onConsumeFriendCode = { pendingFriendInviteCode = null },
                            onUnlocked = { isUnlocked = true },
                            viewModel = viewModel,
                        )
                    }

                    crashTrace?.let { trace ->
                        val isCrashZh = state.settings.language != 2 &&
                            (state.settings.language == 1 || java.util.Locale.getDefault().language.startsWith("zh"))
                        GlassAlertDialog(
                            onDismissRequest = { crashTrace = null },
                            title = { Text(if (isCrashZh) "上次發生異常中斷" else "Unexpected Error Detected") },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .height(220.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    Text(
                                        text = if (isCrashZh) {
                                            "已過濾敏感情資。您可以複製診斷資訊以協助除錯："
                                        } else {
                                            "Sensitive info redacted. Copy diagnostics for debugging:"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = trace.take(1500),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { crashTrace = null }) {
                                    Text(if (isCrashZh) "忽略" else "Ignore")
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val cm = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Ledgerly Crash", trace))
                                        crashTrace = null
                                    },
                                ) {
                                    Text(if (isCrashZh) "複製並關閉" else "Copy & Close")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data
        if (data != null && data.scheme == "ledgerly" && data.host == "friend") {
            val code = data.lastPathSegment?.trim()?.takeIf { it.isNotEmpty() }
            if (code != null) {
                pendingFriendInviteCode = code
                pendingExternalRoute = Routes.SPLIT
                return
            }
        }
        pendingExternalRoute = mapExternalRoute(intent?.getStringExtra(EXTRA_ROUTE))
    }

    private var lastFriendSyncMs = 0L

    override fun onStart() {
        super.onStart()
        val settings = LedgerlyApp.repo.settings.value
        if (AppLockController.isLockEnabled(settings) && lastBackgroundMs > 0L) {
            val elapsedMs = System.currentTimeMillis() - lastBackgroundMs
            if (elapsedMs >= settings.lockDelaySec * 1000L) {
                isUnlocked = false
            }
        }
        // 離開超過 10 分鐘再回來：回到這個月（短暫切去選照片等不會跳）
        if (lastBackgroundMs > 0L && System.currentTimeMillis() - lastBackgroundMs > 10 * 60_000L) {
            val now = java.time.LocalDate.now()
            viewModel.setPeriod(now.year, now.monthValue)
        }
        val nowMs = System.currentTimeMillis()
        if (com.enwei.ledgerly.net.Cloud.configured &&
            com.enwei.ledgerly.net.Cloud.user.value != null &&
            nowMs - lastFriendSyncMs >= 20_000L
        ) {
            lastFriendSyncMs = nowMs
            LedgerlyApp.instance.appScope.launch {
                runCatching { com.enwei.ledgerly.data.Friends.sync() }
            }
        }
        lastBackgroundMs = 0L
    }

    override fun onStop() {
        super.onStop()
        lastBackgroundMs = System.currentTimeMillis()
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun mapExternalRoute(raw: String?): String? {
        val rawTrim = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val r = rawTrim.lowercase()
        return when {
            r == "add" || r == "quick_add" -> Routes.QUICK_ADD
            r == "pending" || r == "review" -> Routes.REVIEW
            r == "stats" || r == "analytics" -> Routes.STATS
            r == "stocks" || r == "invest" -> Routes.STOCKS
            r == "assets" || r == "accounts" -> Routes.ASSETS
            r == "settings" || r == "more" || r == "config" -> Routes.SETTINGS
            r == "split" || r == "loans" || r == "friends" -> Routes.SPLIT
            r == "calendar" -> Routes.CALENDAR
            r == "search" || r == "filter" -> Routes.FILTER
            r.startsWith("txn/") -> rawTrim // 通知編輯 & 小工具快捷鍵
            else -> Routes.LEDGER
        }
    }

    companion object {
        const val EXTRA_ROUTE = "route"
    }
}

@Composable
private fun MainRoot(
    state: LedgerlyUiState,
    isDark: Boolean,
    needsUnlock: Boolean,
    pendingRoute: String?,
    pendingFriendCode: String?,
    onConsumePendingRoute: () -> Unit,
    onConsumeFriendCode: () -> Unit,
    onUnlocked: () -> Unit,
    viewModel: LedgerlyViewModel,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showReplayOnboarding by rememberSaveable { mutableStateOf(false) }
    var popupStack by remember { mutableStateOf<List<SheetPopup>>(emptyList()) }
    var radialActive by remember { mutableStateOf(false) }
    var radialHovered by remember { mutableIntStateOf(-1) }
    var quickAddOpenedTick by remember { mutableIntStateOf(0) }
    var quickAddClosedTick by remember { mutableIntStateOf(0) }
    var popupOpenedTick by remember { mutableIntStateOf(0) }
    var mapGestureTick by remember { mutableIntStateOf(0) }
    var assetsAddOpen by remember { mutableStateOf(false) }

    val driveState by viewModel.driveState.collectAsState()
    val driveBusy by viewModel.driveBusy.collectAsState()
    val pendingDriveConsent by viewModel.pendingDriveConsent.collectAsState()
    val pendingDriveRestorePrompt by viewModel.pendingDriveRestorePrompt.collectAsState()
    var activeDriveOp by remember { mutableStateOf<LedgerlyViewModel.PendingDriveOp?>(null) }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { res ->
        val op = activeDriveOp
        activeDriveOp = null
        if (op != null) {
            viewModel.completeDriveConsent(ctx, op, res.data)
        }
    }

    LaunchedEffect(pendingDriveConsent) {
        val pair = pendingDriveConsent ?: return@LaunchedEffect
        val sender = pair.first.pendingIntent?.intentSender ?: return@LaunchedEffect
        activeDriveOp = pair.second
        driveConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    var showCalendarRecurring by remember { mutableStateOf(false) }
    var wasQuickAddShowing by remember { mutableStateOf(false) }
    LaunchedEffect(popupStack) {
        val hasQa = popupStack.any { it is SheetPopup.QuickAdd }
        if (wasQuickAddShowing && !hasQa) {
            quickAddClosedTick++
        }
        wasQuickAddShowing = hasQa
    }

    val showStocksTab = state.settings.featureStocks
    val visibleTabs = remember(showStocksTab) {
        buildList {
            add(PrimaryTab.LEDGER)
            add(PrimaryTab.ASSETS)
            if (showStocksTab) add(PrimaryTab.STOCKS)
        }
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { visibleTabs.size })
    val rootFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val rootKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    LaunchedEffect(pagerState.currentPage) {
        rootFocusManager.clearFocus(force = true)
        rootKeyboard?.hide()
    }
    LaunchedEffect(state.cloudUser?.uid) {
        if (state.cloudUser != null && com.enwei.ledgerly.net.Cloud.configured) {
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { com.enwei.ledgerly.data.Friends.sync() }
                }
            }
        }
    }

    val pushPopup: (SheetPopup) -> Unit = { popup ->
        popupStack = popupStack + popup
        if (popup !is SheetPopup.QuickAdd) {
            popupOpenedTick++
        }
    }
    val popPopup: () -> Unit = {
        if (popupStack.isNotEmpty()) {
            popupStack = popupStack.dropLast(1)
        }
    }

    fun openQuickAdd(
        mode: String = "Expense",
        merchant: String = "",
        amount: String = "0",
        catMain: String = "餐飲",
        catSub: String = "餐飲",
        editTxId: Long? = null,
        accountName: String = "",
        dateIso: String = "",
        timeText: String = "",
        note: String = "",
        contact: String = "",
        lent: Boolean = true,
        splitOn: Boolean = false,
        splitFriends: List<String> = emptyList(),
        splitPayer: String? = null,
        splitCustom: Map<String, String> = emptyMap(),
    ) {
        quickAddOpenedTick++
        pushPopup(
            SheetPopup.QuickAdd(
                mode = mode,
                merchant = merchant,
                amount = amount,
                catMain = catMain,
                catSub = catSub,
                editTxId = editTxId,
                accountName = accountName,
                dateIso = dateIso,
                timeText = timeText,
                note = note,
                contact = contact,
                lent = lent,
                splitOn = splitOn,
                splitFriends = splitFriends,
                splitPayer = splitPayer,
                splitCustom = splitCustom,
            ),
        )
    }

    LaunchedEffect(Unit) {
        delay(400)
        withContext(Dispatchers.IO) {
            runCatching {
                com.enwei.ledgerly.data.PlaceHints.samples(ctx)
                com.enwei.ledgerly.data.PlaceHints.merchantPins()
            }
        }
    }

    LaunchedEffect(pendingRoute, needsUnlock, state.isLoaded) {
        if (!needsUnlock && state.isLoaded && pendingRoute != null) {
            val route = pendingRoute
            onConsumePendingRoute()
            when {
                route.startsWith("txn/", ignoreCase = true) -> {
                    val pathPart = route.substringAfter("txn/").substringBefore("?")
                    val queryPart = route.substringAfter("?", "")
                    val queryMap = queryPart.split("&")
                        .mapNotNull { kv ->
                            val idx = kv.indexOf('=')
                            if (idx > 0) kv.substring(0, idx).lowercase() to kv.substring(idx + 1) else null
                        }
                        .toMap()
                    val txnId = pathPart.toLongOrNull() ?: 0L
                    if (txnId > 0L) {
                        val seed = viewModel.loadTxnForQuickAdd(txnId)
                        if (seed != null) {
                            com.enwei.ledgerly.notify.QuickActions.cancelFor(ctx, txnId)
                            openQuickAdd(
                                mode = seed.mode,
                                merchant = seed.merchant,
                                amount = seed.amount,
                                catMain = seed.catMain,
                                catSub = seed.catSub,
                                editTxId = seed.editTxId,
                                accountName = seed.accountName,
                                dateIso = seed.dateIso,
                                timeText = seed.timeText,
                                note = seed.note,
                                contact = seed.contact,
                                lent = seed.lent,
                                splitOn = seed.splitOn,
                                splitFriends = seed.splitFriends,
                                splitPayer = seed.splitPayer,
                                splitCustom = seed.splitCustom,
                            )
                        } else {
                            pushPopup(SheetPopup.PendingReview)
                        }
                    } else {
                        val modeName = when (queryMap["type"]?.lowercase()) {
                            "income" -> "Income"
                            "transfer" -> "Transfer"
                            "iou" -> "IOU"
                            else -> "Expense"
                        }
                        val accName = queryMap["account"]?.toLongOrNull()?.let { id ->
                            state.accounts.firstOrNull { it.id == id }?.name
                        }.orEmpty()
                        openQuickAdd(mode = modeName, accountName = accName)
                    }
                }
                route == Routes.QUICK_ADD -> openQuickAdd()
                route == Routes.REVIEW -> pushPopup(SheetPopup.PendingReview)
                route == Routes.STATS -> pushPopup(SheetPopup.StatsMap)
                route == Routes.CALENDAR -> pushPopup(SheetPopup.Calendar)
                route == Routes.FILTER -> pushPopup(SheetPopup.FilterSearch())
                route == Routes.SPLIT -> pushPopup(SheetPopup.SplitLedger)
                route == Routes.ASSETS -> pagerState.animateScrollToPage(visibleTabs.indexOf(PrimaryTab.ASSETS).coerceAtLeast(0))
                route == Routes.STOCKS -> pagerState.animateScrollToPage(visibleTabs.indexOf(PrimaryTab.STOCKS).coerceAtLeast(0))
                route == Routes.SETTINGS -> pushPopup(SheetPopup.Settings)
                else -> pagerState.animateScrollToPage(0)
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearStatusMessage()
        }
    }

    val hasModalOverlay = needsUnlock || popupStack.any { it is SheetPopup.PendingReview || it is SheetPopup.QuickAdd }
    val backdropProgress by animateFloatAsState(
        targetValue = if (hasModalOverlay) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "main_backdrop_depth",
    )
    val radialBlurProgress by animateFloatAsState(
        targetValue = if (radialActive && popupStack.isEmpty()) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "radial_focus_blur",
    )

    val isShowingOnboarding = (state.isLoaded && !state.settings.onboarded) || showReplayOnboarding
    var showWalkthrough by remember { mutableStateOf(false) }
    // 每次開始導覽都用新的進度（放在毛玻璃容器外，彈窗開關不會重設）
    val walkthroughProgress = remember(showWalkthrough) { com.enwei.ledgerly.ui.components.WalkthroughProgress() }
    var showWelcomeSplash by remember { mutableStateOf(false) }
    var splashPhase by remember { mutableIntStateOf(0) }
    var splashShouldStartWalkthrough by remember { mutableStateOf(false) }
    val walkthroughAnchors = remember { mutableStateMapOf<String, Rect>() }
    var heroCollapsedTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(showWelcomeSplash) {
        if (showWelcomeSplash) {
            splashPhase = 0
            // Safety fallback in case onFirstCycleFinished didn't trigger in 2.65s
            kotlinx.coroutines.delay(2650)
            if (splashPhase == 0) {
                splashPhase = 1
            }
        }
    }
    LaunchedEffect(showWelcomeSplash, splashPhase) {
        if (showWelcomeSplash && splashPhase == 1) {
            kotlinx.coroutines.delay(900)
            showWelcomeSplash = false
            if (splashShouldStartWalkthrough) {
                splashShouldStartWalkthrough = false
                showWalkthrough = true
            }
        }
    }
    val modalBlurCoordinator = remember { ModalBlurCoordinator() }
    // 彈出視窗本身已由系統模糊背後（blur-behind）時，不再對整頁做逐格變化的 RenderEffect 模糊：
    // 兩層模糊疊在一起，開關彈出介面的動畫每一格都要重畫整頁，部分手機（如 Galaxy S24+）會明顯卡頓
    val ctxForBlur = androidx.compose.ui.platform.LocalContext.current
    val systemBlursPopups = remember(ctxForBlur) {
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
            (ctxForBlur.getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager).isCrossWindowBlurEnabled
    }
    val globalModalBlurFraction by animateFloatAsState(
        targetValue = if (modalBlurCoordinator.activeCount > 0) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "global_modal_blur_fraction",
    )
    // 任何畫面的交易列點一下都直接開編輯（日曆、帳戶明細、搜尋、統計、首頁），分帳紀錄會解析主筆後回到支出／分帳編輯
    val editTxn: (com.enwei.ledgerly.ui.UiTransaction) -> Unit = { tx ->
        scope.launch {
            val seed = viewModel.loadTxnForQuickAdd(tx.id)
            if (seed != null) {
                openQuickAdd(
                    mode = seed.mode,
                    merchant = seed.merchant,
                    amount = seed.amount,
                    catMain = seed.catMain,
                    catSub = seed.catSub,
                    editTxId = seed.editTxId,
                    accountName = seed.accountName,
                    dateIso = seed.dateIso,
                    timeText = seed.timeText,
                    note = seed.note,
                    contact = seed.contact,
                    lent = seed.lent,
                    splitOn = seed.splitOn,
                    splitFriends = seed.splitFriends,
                    splitPayer = seed.splitPayer,
                    splitCustom = seed.splitCustom,
                )
            } else {
                val amtStr = if (tx.amount % 1.0 == 0.0) {
                    tx.amount.toInt().toString()
                } else {
                    "%.2f".format(tx.amount).trimEnd('0').trimEnd('.')
                }
                val modeName = when (tx.kind) {
                    "INCOME" -> "Income"
                    "TRANSFER" -> "Transfer"
                    "IOU" -> "IOU"
                    else -> "Expense"
                }
                val mainCat = state.categories.firstOrNull { it.name == tx.categorySub }
                    ?.parentId?.let { pid -> state.categories.firstOrNull { it.id == pid }?.name }
                    ?: tx.categorySub.ifBlank { "餐飲" }
                openQuickAdd(
                    mode = modeName,
                    merchant = tx.merchantLocation,
                    amount = amtStr,
                    catMain = mainCat,
                    catSub = tx.categorySub.ifBlank { mainCat },
                    editTxId = tx.id,
                    accountName = tx.accountName,
                    dateIso = tx.dateIso,
                    timeText = tx.timeText,
                    note = tx.note,
                    contact = if (tx.kind == "IOU") tx.toAccountOrContact else "",
                    lent = !tx.iouAssetIncreases,
                )
            }
        }
    }
    // App 在前景時每 15 秒同步一次好友共用帳，對方記的分帳不用等背景排程（最快 15 分鐘）
    val friendPollOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(friendPollOwner) {
        friendPollOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.pollFriendsQuietly()
                kotlinx.coroutines.delay(15_000)
            }
        }
    }
    val glassModalHost = remember { com.enwei.ledgerly.ui.components.GlassModalHost() }
    val hasInWindowModal = glassModalHost.entries.isNotEmpty()
    val inWindowModalBlur by animateFloatAsState(
        targetValue = if (hasInWindowModal) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "in_window_modal_blur",
    )
    CompositionLocalProvider(
        LocalModalBlurCoordinator provides modalBlurCoordinator,
        com.enwei.ledgerly.ui.components.LocalGlassModalHost provides glassModalHost,
        com.enwei.ledgerly.ui.components.LocalEditTxn provides editTxn,
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .gestureFocusBlur(blurFraction = if (systemBlursPopups) 0f else globalModalBlurFraction, maxBlur = 20.dp, minScale = 1f),
    ) {
        LiquidGlassBackdrop(
            modifier = Modifier.fillMaxSize(),
            active = hasInWindowModal || inWindowModalBlur > 0.01f,
        ) { modalBackdropMod ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(modalBackdropMod)
                    .gestureFocusBlur(blurFraction = inWindowModalBlur, maxBlur = 14.dp, minScale = 1f),
            ) {
        androidx.compose.animation.AnimatedContent(
            targetState = isShowingOnboarding,
            transitionSpec = {
                fadeIn(tween(320)) togetherWith fadeOut(tween(240))
            },
            modifier = Modifier.fillMaxSize(),
            label = "onboarding_to_home_transition",
        ) { onboardingActive ->
        if (onboardingActive) {
            OnboardingScreen(
                settings = state.settings,
                isDark = isDark,
                cloudUser = state.cloudUser,
                onCloudSignIn = { viewModel.signInCloud(ctx) },
                onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                onFinish = {
                    scope.launch {
                        pagerState.scrollToPage(0)
                    }
                    val firstTimeFinish = !state.settings.onboarded
                    showReplayOnboarding = false
                    if (firstTimeFinish) {
                        viewModel.updateSettings { it.copy(onboarded = true) }
                    }
                    splashShouldStartWalkthrough = firstTimeFinish
                    showWelcomeSplash = true
                },
            )
        } else {
            val activeTab = visibleTabs.getOrElse(pagerState.currentPage) { PrimaryTab.LEDGER }
            val pagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (visibleTabs.size - 1).coerceAtLeast(0).toFloat())

            val safeBackdrop = backdropProgress.coerceIn(0f, 1f)
            val safeRadialBlur = radialBlurProgress.coerceIn(0f, 1f)
            // 導覽列與「＋」永遠拿「頁面內容」當霧化來源：外層的來源只在彈窗開著時才有，
            // 以前導覽列讀到外層，關掉待審核等彈窗後外層停用，霧化就不見了
            val pageGlassCtx = remember { mutableStateOf<com.enwei.ledgerly.ui.effects.LiquidGlassContext?>(null) }
            LiquidGlassBackdrop(
                modifier = Modifier.fillMaxSize(),
                active = popupStack.isNotEmpty() || safeBackdrop > 0.01f,
            ) { sheetBackdropMod ->
                LiquidGlassBackdrop(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(sheetBackdropMod)
                        .graphicsLayer {
                            val modalS = 1f - 0.042f * safeBackdrop
                            scaleX = modalS
                            scaleY = modalS
                        }
                        .then(
                            if (safeBackdrop > 0.005f) {
                                Modifier.clip(RoundedCornerShape((28f * safeBackdrop).dp))
                            } else {
                                Modifier
                            },
                        )
                        .gestureFocusBlur(safeBackdrop, maxBlur = 18.dp, minScale = 1f),
                ) { backdropSourceModifier ->
                    val innerCtx = com.enwei.ledgerly.ui.effects.LocalLiquidGlassContext.current
                    SideEffect { pageGlassCtx.value = innerCtx }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(backdropSourceModifier)
                            .gestureFocusBlur(safeRadialBlur * 0.9f, maxBlur = 18.dp, minScale = 1f)
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        // 放開後順順地停到下一頁，不會彈一下
                        flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
                            state = pagerState,
                            snapAnimationSpec = spring(dampingRatio = 1f, stiffness = 420f),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) { pageIndex ->
                        val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                            .coerceIn(-1f, 1f)
                        val absOff = abs(pageOffset)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                // 兩頁邊貼著邊一起滑（不縮小、不留縫），只讓離開的那頁稍微變淡
                                .graphicsLayer {
                                    alpha = 1f - absOff * 0.10f
                                },
                        ) {
                            when (visibleTabs.getOrElse(pageIndex) { PrimaryTab.LEDGER }) {
                            PrimaryTab.LEDGER -> LedgerHomeScreen(
                                state = state,
                                isForeground = popupStack.isEmpty() && pagerState.currentPage == pageIndex,
                                isPageActive = pagerState.currentPage == pageIndex,
                                onSelectPeriod = { y, m -> viewModel.setPeriod(y, m) },
                                onTogglePrivacyMask = {
                                    viewModel.togglePrivacyMask()
                                },
                                onQuickAdd = { openQuickAdd() },
                                onOpenStats = { pushPopup(SheetPopup.StatsMap) },
                                onOpenReview = { pushPopup(SheetPopup.PendingReview) },
                                onOpenSplit = { pushPopup(SheetPopup.SplitLedger) },
                                onOpenCalendar = { pushPopup(SheetPopup.Calendar) },
                                onOpenFilter = { pushPopup(SheetPopup.FilterSearch(null)) },
                                onOpenSettings = { pushPopup(SheetPopup.Settings) },
                                onEditTransaction = { tx ->
                                    editTxn(tx)
                                },
                                onHeroAnchorBounds = { rect ->
                                    walkthroughAnchors["hero"] = rect
                                },
                                onSettingsAnchorBounds = { rect ->
                                    walkthroughAnchors["dock_settings"] = rect
                                },
                                onSplitAnchorBounds = { rect ->
                                    walkthroughAnchors["home_split"] = rect
                                },
                                onReviewAnchorBounds = { rect ->
                                    walkthroughAnchors["home_review"] = rect
                                },
                                onSaveMonthlyBudget = { cap ->
                                    viewModel.updateSettings { st ->
                                        st.copy(budgets = st.budgets + (0L to cap * 100L))
                                    }
                                },
                                onHeroCollapsed = { heroCollapsedTick++ },
                                onDeleteTransaction = { uiTx ->
                                    val isSnackZh = state.settings.language != 2 &&
                                        (state.settings.language == 1 || java.util.Locale.getDefault().language.startsWith("zh"))
                                    viewModel.deleteTransaction(uiTx.id) { deletedEntity ->
                                        scope.launch {
                                            // 復原固定留 8 秒，不受系統無障礙設定縮短
                                            val res = kotlinx.coroutines.withTimeoutOrNull(8000) { snackbarHostState.showSnackbar(
                                                message = if (isSnackZh) "已刪除 ${uiTx.title}" else "Deleted ${uiTx.title}",
                                                actionLabel = if (isSnackZh) "復原" else "Undo",
                                                duration = SnackbarDuration.Indefinite,
                                            ) }
                                            if (res == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreTransaction(deletedEntity)
                                            }
                                        }
                                    }
                                },
                                onDeleteSplitGroup = { uiTx ->
                                    val isSnackZh = state.settings.language != 2 &&
                                        (state.settings.language == 1 || java.util.Locale.getDefault().language.startsWith("zh"))
                                    viewModel.deleteSplitGroup(uiTx.id) { gone ->
                                        scope.launch {
                                            val res = kotlinx.coroutines.withTimeoutOrNull(8000) { snackbarHostState.showSnackbar(
                                                message = if (isSnackZh) "已刪除整組分帳（${gone.size} 筆）" else "Deleted split group (${gone.size})",
                                                actionLabel = if (isSnackZh) "復原" else "Undo",
                                                duration = SnackbarDuration.Indefinite,
                                            ) }
                                            if (res == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreTransactionGroup(gone)
                                            }
                                        }
                                    }
                                },
                                onDeleteMany = { list, includeSplits ->
                                    val zh = state.settings.language != 2
                                    viewModel.deleteTransactions(list.map { it.id }, includeSplitGroups = includeSplits) { gone ->
                                        scope.launch {
                                            // 復原固定留 8 秒，不受系統無障礙設定縮短
                                            val res = kotlinx.coroutines.withTimeoutOrNull(8000) { snackbarHostState.showSnackbar(
                                                message = if (zh) "已刪除 ${gone.size} 筆" else "Deleted ${gone.size}",
                                                actionLabel = if (zh) "復原" else "Undo",
                                                duration = SnackbarDuration.Indefinite,
                                            ) }
                                            if (res == SnackbarResult.ActionPerformed) viewModel.restoreTransactionGroup(gone)
                                        }
                                    }
                                },
                                onSetCategoryMany = { ids, c -> viewModel.setCategoryFor(ids, c) },
                                onMakeRecurring = { tx ->
                                    viewModel.makeRecurringFrom(tx.id) { next ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (state.settings.language != 2) "已設為每月固定，下次 ${next.monthValue}/${next.dayOfMonth} 自動記"
                                                else "Repeats monthly, next ${next.monthValue}/${next.dayOfMonth}",
                                            )
                                        }
                                    }
                                },
                                onSetAccountMany = { ids, a -> viewModel.setAccountFor(ids, a) },
                            )

                            PrimaryTab.ASSETS -> AssetsScreen(
                                state = state,
                                isPageActive = pagerState.currentPage == pageIndex,
                                onTogglePrivacyMask = {
                                    viewModel.togglePrivacyMask()
                                },
                                onAddAccount = { name, cat, bal, sub ->
                                    viewModel.addAccount(name, cat, bal, sub)
                                },
                                onAddAccountFull = { req ->
                                    viewModel.addAccount(req)
                                },
                                onOpenAccountDetail = { accKey ->
                                    val accId = state.accounts.firstOrNull {
                                        it.name == accKey || it.id.toString() == accKey
                                    }?.id
                                    pushPopup(SheetPopup.AccountDetail(accId))
                                },
                                onOpenSettings = { pushPopup(SheetPopup.Settings) },
                                onAddAccountAnchorBounds = { rect ->
                                    walkthroughAnchors["assets_add_account"] = rect
                                },
                                addSheetHint = if (showWalkthrough) walkthroughProgress.pageHint else null,
                                onAddSheetVisible = { open ->
                                    if (open && !assetsAddOpen) popupOpenedTick++
                                    assetsAddOpen = open
                                },
                            )

                            PrimaryTab.STOCKS -> StocksScreen(
                                state = state,
                                isPageActive = pagerState.currentPage == pageIndex,
                                onTogglePrivacyMask = {
                                    viewModel.togglePrivacyMask()
                                },
                                onOpenStockDetail = { ticker ->
                                    pushPopup(SheetPopup.StockDetail(ticker))
                                },
                                onOpenAiReport = { pushPopup(SheetPopup.AiReport) },
                                onAddHolding = { d -> viewModel.addTrade(d) },
                                onToggleWatchlist = { t -> viewModel.toggleWatchlist(t) },
                                onSyncNews = { viewModel.refreshMarketAndNews() },
                                onSetNewsTopics = { t -> viewModel.updateSettings { it.copy(newsTopics = t) } },
                                onAutoRefreshQuotes = { viewModel.refreshMarketAndNews(silent = true) },
                                onImportCsv = { uri, done -> viewModel.importBrokerCsv(uri, done) },
                                onSaveFeeSettings = { discount, minFee, oddMinFee ->
                                    viewModel.updateSettings {
                                        it.copy(
                                            feeDiscount = discount,
                                            minFee = minFee,
                                            oddLotMinFee = oddMinFee,
                                        )
                                    }
                                },
                                onOpenSettings = { pushPopup(SheetPopup.Settings) },
                            )
                            }
                        }
                    }

                    // Light vertical dissolve behind FloatingNavDock (preserves card visibility for real frosted blur)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.background.copy(alpha = if (isDark) 0.18f else 0.12f),
                                    ),
                                ),
                            ),
                    )
                }

                // 提示列（含「復原」）：小膠囊、緊貼在導覽列上方；導覽列收起時（彈窗開著）就貼近螢幕底部
                val snackBottom by androidx.compose.animation.core.animateDpAsState(
                    if (popupStack.isEmpty()) 86.dp else 14.dp, label = "snack_bottom",
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = snackBottom, start = 24.dp, end = 24.dp),
                ) { data ->
                    val ext = LedgerlyTheme.colors
                    val colors = MaterialTheme.colorScheme
                    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
                    val onAccent = if (ext.isDark) ext.brandForest else Color.White
                    val snackDensity = LocalDensity.current
                    val dismissThresholdPx = with(snackDensity) { 72.dp.toPx() }
                    val flingOutPx = with(snackDensity) { 340.dp.toPx() }
                    val swipeOffsetX = remember(data) { Animatable(0f) }
                    LiquidGlassSurface(
                        shape = CircleShape,
                        tint = com.enwei.ledgerly.ui.components.themedPanel(0.92f, 0.94f),
                        blurRadius = 26.dp,
                        borderOverride = androidx.compose.foundation.BorderStroke(
                            0.75.dp,
                            Color.White.copy(alpha = if (ext.isDark) 0.18f else 0.74f),
                        ),
                        shadowElevation = 8.dp,
                        showGlossyHighlight = false,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .offset { IntOffset(swipeOffsetX.value.roundToInt(), 0) }
                            .graphicsLayer {
                                alpha = (1f - (abs(swipeOffsetX.value) / (dismissThresholdPx * 1.6f))).coerceIn(0f, 1f)
                            }
                            .pointerInput(data) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            if (abs(swipeOffsetX.value) >= dismissThresholdPx) {
                                                val dir = if (swipeOffsetX.value >= 0f) 1f else -1f
                                                swipeOffsetX.animateTo(dir * flingOutPx, tween(150, easing = FastOutSlowInEasing))
                                                data.dismiss()
                                            } else {
                                                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium))
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium))
                                        }
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            swipeOffsetX.snapTo(swipeOffsetX.value + dragAmount)
                                        }
                                    },
                                )
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = data.visuals.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                maxLines = 2,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            data.visuals.actionLabel?.let { actLabel ->
                                // 復原：主題色實心小膠囊，一眼就看得到
                                Surface(
                                    onClick = { data.performAction() },
                                    shape = CircleShape,
                                    color = accent,
                                    modifier = Modifier.height(34.dp),
                                ) {
                                    Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                        Text(actLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = onAccent)
                                    }
                                }
                            }
                        }
                    }
                }

                if (radialBlurProgress > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = radialBlurProgress * if (isDark) 0.30f else 0.15f)),
                    )
                }

                // Long-press radial 4-mode Quick-Add bubbles fanning out from FAB
                QuickAddRadialMenuOverlay(
                    fabBounds = walkthroughAnchors["dock_quickadd"],
                    isLeftHandMode = state.settings.leftHanded,
                    active = radialActive && popupStack.isEmpty(),
                    hoveredIndex = radialHovered,
                )

                // Liquid Glass Floating Nav Dock synchronized live with HorizontalPager
                AnimatedVisibility(
                    visible = popupStack.isEmpty(),
                    enter = slideInVertically(
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    ) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(140)),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    CompositionLocalProvider(
                        com.enwei.ledgerly.ui.effects.LocalLiquidGlassContext provides
                            (pageGlassCtx.value ?: com.enwei.ledgerly.ui.effects.LocalLiquidGlassContext.current),
                    ) {
                    FloatingNavDock(
                        currentTab = activeTab,
                        isLeftHandMode = state.settings.leftHanded,
                        showStocksTab = showStocksTab,
                        pagerPosition = pagerPosition,
                        radialActive = radialActive && popupStack.isEmpty(),
                        onAnchorBounds = { id, rect -> walkthroughAnchors[id] = rect },
                        onSelectTab = { tab ->
                            rootFocusManager.clearFocus(force = true)
                            rootKeyboard?.hide()
                            val targetIdx = visibleTabs.indexOf(tab)
                            val cur = pagerState.currentPage
                            // 已經在帳本再點一次：回到這個月
                            if (targetIdx == cur && tab == PrimaryTab.LEDGER) {
                                val now = java.time.LocalDate.now()
                                viewModel.setPeriod(now.year, now.monthValue)
                            }
                            if (targetIdx >= 0 && targetIdx != cur) {
                                scope.launch {
                                    if (abs(targetIdx - cur) > 1) {
                                        pagerState.scrollToPage(if (targetIdx > cur) targetIdx - 1 else targetIdx + 1)
                                    }
                                    pagerState.animateScrollToPage(
                                        page = targetIdx,
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            }
                        },
                        onQuickAdd = { openQuickAdd() },
                        onQuickAddMode = { mode -> openQuickAdd(mode = mode) },
                        onRadialStateChange = { act, idx ->
                            radialActive = act
                            radialHovered = idx
                        },
                    )
                    }
                }

                // Subtle depth dim so frosted popups still refract rich blurred color behind them
                if (backdropProgress > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = backdropProgress * if (isDark) 0.34f else 0.16f)),
                    )
                }
            } // end inner LiquidGlassBackdrop

            BackHandler(enabled = popupStack.isNotEmpty()) {
                popPopup()
            }

            val topPopup = popupStack.lastOrNull()
            val quickAddVisible = topPopup is SheetPopup.QuickAdd

            // Non-QuickAdd Sheet & Deep-Detail overlays (placed BELOW QuickAdd in Box z-order so editing from Map/Filter/Calendar opens ON TOP)
            val sheetPopup = if (topPopup is SheetPopup.QuickAdd) {
                popupStack.dropLast(1).lastOrNull { it !is SheetPopup.QuickAdd }
            } else {
                topPopup
            }

            AnimatedContent(
                targetState = sheetPopup,
                transitionSpec = {
                    val isDeepDetail = targetState is SheetPopup.AccountDetail ||
                        targetState is SheetPopup.StockDetail ||
                        targetState is SheetPopup.AiReport ||
                        targetState is SheetPopup.StatsMap ||
                        targetState is SheetPopup.Calendar ||
                        targetState is SheetPopup.FilterSearch ||
                        targetState is SheetPopup.SplitLedger ||
                        targetState is SheetPopup.Settings
                    val wasDeepDetail = initialState is SheetPopup.AccountDetail ||
                        initialState is SheetPopup.StockDetail ||
                        initialState is SheetPopup.AiReport ||
                        initialState is SheetPopup.StatsMap ||
                        initialState is SheetPopup.Calendar ||
                        initialState is SheetPopup.FilterSearch ||
                        initialState is SheetPopup.SplitLedger ||
                        initialState is SheetPopup.Settings
                    val pushTransform = when {
                        targetState == null && wasDeepDetail ->
                            EnterTransition.None togetherWith fadeOut(tween(220, easing = FastOutSlowInEasing))
                        targetState == null ->
                            EnterTransition.None togetherWith (slideOutVertically(tween(210, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(170)))
                        isDeepDetail && wasDeepDetail ->
                            fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(220, easing = FastOutSlowInEasing))
                        isDeepDetail ->
                            fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                                ExitTransition.None
                        else ->
                            (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(160)))
                    }
                    pushTransform using null
                },
                label = "sheet_popup_host",
            ) { popup ->
                when (popup) {
                    null -> Unit
                    is SheetPopup.QuickAdd -> Unit
                    SheetPopup.PendingReview -> PendingReviewScreen(
                        state = state,
                        onConfirmItem = { viewModel.confirmPendingItem(it) },
                        onDismissItem = { viewModel.dismissPendingItem(it) },
                        onMarkPromo = { item ->
                            viewModel.markPendingAsPromo(item) { words ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (words.isEmpty()) "已移除，之後類似的推播會略過"
                                        else "已記住「${words.take(3).joinToString("、")}」，之後這類推播不會記帳",
                                    )
                                }
                            }
                        },
                        onConfirmAll = { viewModel.confirmAllPending() },
                        onConfirmIds = { viewModel.confirmPendingIds(it) },
                        onDismissIds = { viewModel.dismissPendingIds(it) },
                        onEditItem = { item ->
                            popPopup()
                            scope.launch {
                                val seed = viewModel.loadTxnForQuickAdd(item.id)
                                if (seed != null) {
                                    com.enwei.ledgerly.notify.QuickActions.cancelFor(ctx, item.id)
                                    openQuickAdd(
                                        mode = seed.mode,
                                        merchant = seed.merchant,
                                        amount = seed.amount,
                                        catMain = seed.catMain,
                                        catSub = seed.catSub,
                                        editTxId = seed.editTxId,
                                        accountName = seed.accountName,
                                        dateIso = seed.dateIso,
                                        timeText = seed.timeText,
                                        note = seed.note,
                                        contact = seed.contact,
                                        lent = seed.lent,
                                        splitOn = seed.splitOn,
                                        splitFriends = seed.splitFriends,
                                        splitPayer = seed.splitPayer,
                                        splitCustom = seed.splitCustom,
                                    )
                                } else {
                                    val amtStr = if (item.amount % 1.0 == 0.0) {
                                        item.amount.toLong().toString()
                                    } else {
                                        "%.2f".format(item.amount).trimEnd('0').trimEnd('.')
                                    }
                                    openQuickAdd(
                                        mode = "Expense",
                                        merchant = item.raw.merchant.orEmpty(),
                                        amount = amtStr,
                                        catMain = item.categoryMain,
                                        catSub = item.categorySub,
                                        editTxId = item.id,
                                        accountName = item.accountName,
                                    )
                                }
                            }
                        },
                        onApplyFriendShare = { share, accId -> viewModel.applyFriendShare(share, accId) },
                        onSkipFriendShare = { share -> viewModel.skipFriendShare(share) },
                        onAssignAccount = { txnId, accId -> viewModel.assignPendingAccount(txnId, accId) },
                        onUpdateSettings = { fn -> viewModel.updateSettings(fn) },
                        onClose = popPopup,
                    )

                    SheetPopup.StatsMap -> StatisticsMapScreen(
                        state = state,
                        onSelectPeriod = { y, m -> viewModel.setPeriod(y, m) },
                        onOpenFilterForCategory = { cat ->
                            pushPopup(SheetPopup.FilterSearch(cat))
                        },
                        onEditTransaction = { tx ->
                            editTxn(tx)
                        },
                        onSetCategoryBudget = { catId, budgetMinor ->
                            viewModel.updateSettings { s ->
                                s.copy(
                                    budgets = if (budgetMinor == null || budgetMinor <= 0L) {
                                        s.budgets - catId
                                    } else {
                                        s.budgets + (catId to budgetMinor)
                                    },
                                )
                            }
                        },
                        onClose = popPopup,
                    )

                    SheetPopup.Calendar -> CalendarScreen(
                        state = state,
                        onSelectPeriod = { y, m -> viewModel.setPeriod(y, m) },
                        onEditTransaction = { tx -> editTxn(tx) },
                        onOpenRecurring = { showCalendarRecurring = true },
                        onQuickAddForDate = { iso -> openQuickAdd(dateIso = iso) },
                        onClose = popPopup,
                    )

                    is SheetPopup.FilterSearch -> FilterSearchScreen(
                        state = state,
                        initialCategory = popup.initialCategory,
                        onSearchHistory = { q -> viewModel.searchHistory(q) },
                        onEditTransaction = { tx -> editTxn(tx) },
                        onClose = popPopup,
                    )

                    is SheetPopup.AccountDetail -> AccountDetailScreen(
                        state = state,
                        initialAccountId = popup.accountId,
                        onTransferFromAccount = { accName ->
                            openQuickAdd(mode = "Transfer", merchant = "$accName 轉帳")
                        },
                        onClose = popPopup,
                        onUpdateAccount = { entity -> viewModel.updateAccount(entity) },
                        onDeleteAccount = { id -> viewModel.deleteAccount(id) },
                        onAdjustBalance = { id, v -> viewModel.adjustBalance(id, v) },
                        onSetDefaultAccount = { id -> viewModel.updateSettings { it.copy(defaultAccountId = id) } },
                        onEditTransaction = { tx -> editTxn(tx) },
                    )

                    is SheetPopup.StockDetail -> StockDetailScreen(
                        state = state,
                        initialTicker = popup.ticker,
                        onToggleWatchlist = { t -> viewModel.toggleWatchlist(t) },
                        onSavePriceAlert = { t, above, below, enabled ->
                            viewModel.savePriceAlert(t, above, below, enabled)
                        },
                        onClose = popPopup,
                    )

                    SheetPopup.SplitLedger -> SplitLedgerScreen(
                        state = state,
                        onAddSplit = { title, totalMinor, shares, paidByFriend, myShareMinor, accName ->
                            viewModel.addSplit(
                                title = title,
                                totalMinor = totalMinor,
                                friendShares = shares,
                                paidByFriendName = paidByFriend,
                                myShareMinor = myShareMinor,
                                accountName = accName,
                            )
                        },
                        onClose = popPopup,
                        onRefreshFriends = { viewModel.refreshFriends() },
                        onAddFriendByCode = { code -> viewModel.addFriendByCode(code) },
                        onAcceptFriendRequest = { f -> viewModel.acceptFriendRequest(f) },
                        onRemoveFriendRequest = { f -> viewModel.removeFriendRequest(f) },
                        onApplyFriendShare = { share, accId -> viewModel.applyFriendShare(share, accId) },
                        onSkipFriendShare = { share -> viewModel.skipFriendShare(share) },
                        onCloudSignIn = { viewModel.signInCloud(ctx) },
                        onShowMessage = { msg -> viewModel.postStatusMessage(msg) },
                        initialFriendCode = pendingFriendCode,
                        onConsumeInitialFriendCode = onConsumeFriendCode,
                        onAddSplitFriend = { name -> viewModel.addSplitFriend(name) },
                        onRenameSplitFriend = { id, newName -> viewModel.renameSplitFriend(id, newName) },
                        onDeleteSplitFriend = { id -> viewModel.deleteSplitFriend(id) },
                        onUseCloudFriend = { f, customName -> viewModel.useCloudFriendDirectly(f, customName) },
                        onLinkCloudFriend = { f, accId -> viewModel.linkCloudFriendToExisting(f, accId) },
                        onOpenCloudFriends = null,
                    )

                    SheetPopup.AiReport -> AiStockReportScreen(
                        state = state,
                        onSyncNews = { viewModel.refreshMarketAndNews() },
                        onOpenStockDetail = { ticker ->
                            pushPopup(SheetPopup.StockDetail(ticker))
                        },
                        onAskStockAi = { q -> viewModel.askServerStockAi(q) },
                        onRequestLogin = { viewModel.signInCloud(ctx) },
                        onClose = popPopup,
                    )

                    SheetPopup.Settings -> SettingsScreen(
                        state = state,
                        isDark = isDark,
                        onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                        onToggleThemeDark = { nextDark ->
                            viewModel.updateSettings {
                                it.copy(themeMode = if (nextDark) 2 else 1)
                            }
                        },
                        onOpenSplit = { pushPopup(SheetPopup.SplitLedger) },
                        onSyncNews = { viewModel.refreshMarketAndNews() },
                        onExportBackupUri = { uri ->
                            val isExpZh = state.settings.language != 2 &&
                                (state.settings.language == 1 || java.util.Locale.getDefault().language.startsWith("zh"))
                            viewModel.exportEncryptedBackupToUri(ctx, uri) { res ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (res.isSuccess) {
                                            if (isExpZh) "已匯出加密備份檔案" else "Encrypted backup exported"
                                        } else {
                                            friendlyError(res.exceptionOrNull() ?: Exception(if (isExpZh) "備份匯出失敗" else "Backup export failed"))
                                        },
                                    )
                                }
                            }
                        },
                        onImportBackupUri = { uri, pw, cb ->
                            viewModel.importEncryptedBackupFromUri(ctx, uri, pw, cb)
                        },
                        onCheckUpdate = { cb -> viewModel.checkAppUpdate(cb) },
                        onDownloadAndInstallUpdate = { info, onProg, cb ->
                            viewModel.downloadAndInstallUpdate(ctx, info, onProg, cb)
                        },
                        onCloudSignIn = { viewModel.signInCloud(ctx) },
                        onCloudSignOut = { viewModel.signOutCloud() },
                        driveState = driveState,
                        driveBusy = driveBusy,
                        onDriveBackupNow = { viewModel.backupToDriveNow(ctx) },
                        onDriveRestore = { viewModel.checkOrRestoreDriveBackup(ctx, userInitiated = true) },
                        onReplayOnboarding = {
                            popPopup()
                            showReplayOnboarding = true
                        },
                        onReplayWalkthrough = {
                            popPopup()
                            scope.launch { pagerState.scrollToPage(0) }
                            showWalkthrough = true
                        },
                        onOpenAccountDetail = { accId -> pushPopup(SheetPopup.AccountDetail(accId)) },
                        onAddAccountFull = { req -> viewModel.addAccount(req) },
                        onUpdateAccount = { entity -> viewModel.updateAccount(entity) },
                        onDeleteAccount = { id -> viewModel.deleteAccount(id) },
                        onReorderAccounts = { ordered -> viewModel.reorderAccounts(ordered) },
                        onAddCategory = { isInc, main, sub -> viewModel.addCustomCategory(isInc, main, sub) },
                        onDeleteCategory = { isInc, sub -> viewModel.deleteCustomCategory(isInc, sub) },
                        onReorderCategories = { ordered -> viewModel.reorderCategories(ordered) },
                        onDeleteCategories = { ids -> viewModel.deleteCategoriesByIds(ids) },
                        onAddSplitFriend = { name -> viewModel.addSplitFriend(name) },
                        onRenameSplitFriend = { id, newName -> viewModel.renameSplitFriend(id, newName) },
                        onDeleteSplitFriend = { id -> viewModel.deleteSplitFriend(id) },
                        onUseCloudFriend = { f, customName -> viewModel.useCloudFriendDirectly(f, customName) },
                        onLinkCloudFriend = { f, accId -> viewModel.linkCloudFriendToExisting(f, accId) },
                        onClose = popPopup,
                    )
                }
            }

            AnimatedVisibility(
                visible = quickAddVisible,
                // 記一筆用淡入淡出，不再從下方彈上來
                enter = fadeIn(tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(180, easing = FastOutSlowInEasing)),
            ) {
                val q = topPopup as? SheetPopup.QuickAdd
                if (q != null) {
                    key(q.editTxId, q.mode, q.amount, q.merchant, q.splitOn, q.splitFriends, quickAddOpenedTick) {
                        QuickAddScreen(
                        state = state,
                        onMapAnchorBounds = { rect -> walkthroughAnchors["quickadd_map"] = rect },
                        onMapGesture = { mapGestureTick++ },
                        initialMode = q.mode,
                        initialMerchant = q.merchant,
                        initialAmount = q.amount,
                        initialCatMain = q.catMain,
                        initialCatSub = q.catSub,
                        editingTxId = q.editTxId,
                        initialAccount = q.accountName,
                        initialDateIso = q.dateIso,
                        initialTimeText = q.timeText,
                        initialNote = q.note,
                        initialContact = q.contact,
                        initialLent = q.lent,
                        initialSplitOn = q.splitOn,
                        initialSplitFriends = q.splitFriends,
                        initialSplitPayer = q.splitPayer,
                        initialSplitCustom = q.splitCustom,
                        recentMerchants = viewModel.recentMerchantPresets(),
                        onAddCategory = { isIncome, mainName, subName ->
                            viewModel.addCustomCategory(isIncome, mainName, subName)
                        },
                        onDeleteCategory = { isIncome, subName ->
                            viewModel.deleteCustomCategory(isIncome, subName)
                        },
                        onReorderCategories = { ordered -> viewModel.reorderCategories(ordered) },
                        onDeleteCategories = { ids -> viewModel.deleteCategoriesByIds(ids) },
                        onAddAccountFull = { req -> viewModel.addAccount(req) },
                        onUpdateAccount = { entity -> viewModel.updateAccount(entity) },
                        onDeleteAccount = { id -> viewModel.deleteAccount(id) },
                        onReorderAccounts = { ordered -> viewModel.reorderAccounts(ordered) },
                        onSetDefaultAccount = { id -> viewModel.updateSettings { it.copy(defaultAccountId = id) } },
                        onAddSplitFriend = { name -> viewModel.addSplitFriend(name) },
                        onRenameSplitFriend = { id, newName -> viewModel.renameSplitFriend(id, newName) },
                        onDeleteSplitFriend = { id -> viewModel.deleteSplitFriend(id) },
                        onUseCloudFriend = { f, customName -> viewModel.useCloudFriendDirectly(f, customName) },
                        onLinkCloudFriend = { f, accId -> viewModel.linkCloudFriendToExisting(f, accId) },
                        onUpdateTripTag = { tag, endIso ->
                            viewModel.updateSettings { it.copy(activeTripTag = tag, activeTripEndIso = endIso) }
                        },
                        onSave = { kind, amt, merch, cMain, cSub, acc, toAcc, lent, contact, dateIso, time, note, manualLat, manualLon ->
                            val editId = q.editTxId
                            if (editId != null && kind.startsWith("SPLIT")) {
                                // 編輯時開了分帳：照分帳存（原本會被忽略）
                                viewModel.updateTransactionAsSplit(
                                    id = editId, kind = kind, amountTwd = amt, merchant = merch,
                                    catMain = cMain, catSub = cSub, accountName = acc, contacts = contact,
                                    dateIso = dateIso, timeText = time, note = note,
                                    manualLat = manualLat, manualLon = manualLon,
                                )
                            } else if (editId != null) {
                                // 編輯：類型、分類、日期時間、對象等全部都存（原本只存名稱、金額、子分類、帳戶、備註）
                                viewModel.updateTransactionFull(
                                    id = editId, kind = kind, amountTwd = amt, merchant = merch,
                                    catMain = cMain, catSub = cSub, accountName = acc, toAccountName = toAcc,
                                    iouLent = lent, iouContact = contact, dateIso = dateIso, timeText = time, note = note,
                                    manualLat = manualLat, manualLon = manualLon,
                                )
                            } else {
                                viewModel.saveQuickTransaction(
                                    kind = kind,
                                    amountTwd = amt,
                                    merchant = merch,
                                    catMain = cMain,
                                    catSub = cSub,
                                    accountName = acc,
                                    toAccountName = toAcc,
                                    iouLent = lent,
                                    iouContact = contact,
                                    dateIso = dateIso,
                                    timeText = time,
                                    note = note,
                                    manualLat = manualLat,
                                    manualLon = manualLon,
                                )
                            }
                        },
                        onClose = popPopup,
                        onRepeatAsNew = if (q.editTxId != null) {
                            {
                                popPopup()
                                openQuickAdd(
                                    mode = q.mode,
                                    merchant = q.merchant,
                                    amount = q.amount,
                                    catMain = q.catMain,
                                    catSub = q.catSub,
                                    accountName = q.accountName,
                                    note = q.note,
                                )
                            }
                        } else null,
                        )
                    }
                }
            }

            if (showCalendarRecurring) {
                com.enwei.ledgerly.ui.components.RecurringSheet(
                    accounts = state.accounts,
                    categories = state.categories,
                    onDismiss = { showCalendarRecurring = false },
                )
            }

            if (showWalkthrough && !isShowingOnboarding && !needsUnlock) {
                SpotlightWalkthroughOverlay(
                    anchors = walkthroughAnchors,
                    showStocksTab = showStocksTab,
                    heroCollapsedSignal = heroCollapsedTick,
                    quickAddOpenedSignal = quickAddOpenedTick,
                    quickAddClosedSignal = quickAddClosedTick,
                    popupOpenedSignal = popupOpenedTick,
                    mapGestureSignal = mapGestureTick,
                    currentTabKey = when (visibleTabs.getOrNull(pagerState.currentPage)) {
                        PrimaryTab.STOCKS -> "stocks"
                        PrimaryTab.ASSETS -> "assets"
                        else -> "ledger"
                    },
                    hostPopupOpen = assetsAddOpen || popupStack.any { it !is SheetPopup.QuickAdd },
                    radialOpen = radialActive && popupStack.isEmpty(),
                    progress = walkthroughProgress,
                    onStepTargetTab = { anchorKey ->
                        if (anchorKey.startsWith("quickadd")) {
                            if (popupStack.none { it is SheetPopup.QuickAdd }) {
                                popupStack = listOf(SheetPopup.QuickAdd())
                            }
                        } else {
                            if (popupStack.isNotEmpty()) {
                                popupStack = emptyList()
                            }
                            val targetPage = when (anchorKey) {
                                "dock_assets", "assets_add_account" -> visibleTabs.indexOf(PrimaryTab.ASSETS).coerceAtLeast(0)
                                // 股市那步要使用者自己點，留在原頁
                                "dock_stocks" -> pagerState.currentPage
                                else -> 0
                            }
                            if (pagerState.currentPage != targetPage) {
                                scope.launch { pagerState.animateScrollToPage(targetPage) }
                            }
                        }
                    },
                    onFinish = {
                        popupStack = emptyList()
                        showWalkthrough = false
                    },
                )
            }
            } // end outer sheet LiquidGlassBackdrop
        }
        }

        AnimatedVisibility(
            visible = showWelcomeSplash,
            enter = fadeIn(tween(300, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(460, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize(),
        ) {
            val isSplashZh = state.settings.language != 2 &&
                (state.settings.language == 1 || java.util.Locale.getDefault().language.startsWith("zh"))
            val splashColors = MaterialTheme.colorScheme

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .ambientGlassCanvas(isDark)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (splashPhase == 0) {
                                splashPhase = 1
                            } else {
                                showWelcomeSplash = false
                                if (splashShouldStartWalkthrough) {
                                    splashShouldStartWalkthrough = false
                                    showWalkthrough = true
                                }
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = splashPhase,
                    transitionSpec = {
                        fadeIn(tween(360, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(320, easing = FastOutSlowInEasing))
                    },
                    label = "welcome_loading_to_ready",
                ) { phase ->
                    if (phase == 0) {
                        Column(
                            modifier = Modifier.padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AndroidView(
                                factory = { viewCtx ->
                                    LiquidLogoLoadingView(viewCtx).apply {
                                        loop = false
                                        drawDuration = 1280L
                                        holdDuration = 120L
                                        retractDuration = 800L
                                        restDuration = 120L
                                        trackAlpha = if (isDark) 0.14f else 0.10f
                                        onFirstCycleFinished = {
                                            splashPhase = 1
                                        }
                                    }
                                },
                                modifier = Modifier.size(164.dp),
                            )
                            Text(
                                text = if (isSplashZh) "正在準備專屬帳理…" else "Preparing your Ledgerly workspace…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = splashColors.onSurfaceVariant,
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (isSplashZh) "歡迎來到帳理 Ledgerly" else "Welcome to Ledgerly",
                                style = MaterialTheme.typography.headlineMedium,
                                color = splashColors.onBackground,
                            )
                            Text(
                                text = if (isSplashZh) "一切就緒，開始掌握你的財務節奏" else "All set. Ready to master your rhythm.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = splashColors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Android 15+：問一次要不要解除通知隱藏；選「不需要」也不再自動跳出，之後在設定裡找得到
        var showUnhideSheet by remember { mutableStateOf(false) }
        val ctxUnhide = androidx.compose.ui.platform.LocalContext.current
        val askUnhide = remember(state.settings.unhidePromptSeen, state.settings.featureNotif, state.settings.onboarded) {
            com.enwei.ledgerly.ui.components.needsUnhide && state.settings.onboarded && state.settings.featureNotif &&
                !state.settings.unhidePromptSeen && com.enwei.ledgerly.notify.TxnNotificationListener.isEnabled(ctxUnhide) &&
                !com.enwei.ledgerly.net.AdbUnlock.granted(ctxUnhide)
        }
        if (askUnhide && pendingDriveRestorePrompt == null) {
            val s = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
            GlassAlertDialog(
                onDismissRequest = { viewModel.updateSettings { it.copy(unhidePromptSeen = true) } },
                title = { Text(s.tr("有些付款通知可能讀不到", "Some payment notices may be hidden", "一部の支払い通知が読めない可能性")) },
                text = {
                    Text(s.tr(
                        "你的手機是 Android 15 以上，系統可能會把部分銀行通知的內容藏起來，帳理就沒辦法自動記帳。要現在花一分鐘設定嗎？全程只在手機上進行，不需要電腦或其他 App。",
                        "On Android 15+, the system may hide some bank notification text, so Ledgerly can't log it. Set it up now? It takes a minute, entirely on your phone.",
                        "Android 15 以降、一部の銀行通知の内容が隠されることがあります。今設定しますか？端末だけで完了します。",
                    ))
                },
                confirmButton = {
                    androidx.compose.material3.Button(onClick = {
                        viewModel.updateSettings { it.copy(unhidePromptSeen = true) }
                        showUnhideSheet = true
                    }) { Text(s.tr("現在設定", "Set up now", "今すぐ設定")) }
                },
                dismissButton = {
                    androidx.compose.material3.OutlinedButton(onClick = {
                        viewModel.updateSettings { it.copy(unhidePromptSeen = true) }
                        android.widget.Toast.makeText(ctxUnhide, s.tr("之後可以在「設定 › 記帳與資料」找到", "You can find it later in Settings", "後から設定で変更できます"), android.widget.Toast.LENGTH_LONG).show()
                    }) { Text(s.tr("不需要", "Not now", "不要")) }
                },
            )
        }
        if (showUnhideSheet) com.enwei.ledgerly.ui.components.UnhideNotificationsSheet(onDismiss = { showUnhideSheet = false })

        // 人在國外、那國的商店地圖還沒下載：問一次（說明大小、用途、流量），說「不用了」就不再問那一國
        var abroadOffer by remember { mutableStateOf<com.enwei.ledgerly.core.places.StoreMapIndex?>(null) }
        LaunchedEffect(state.settings.onboarded) {
            if (state.settings.onboarded && com.enwei.ledgerly.data.PlaceHints.hasPermission(ctxUnhide)) {
                abroadOffer = runCatching {
                    com.enwei.ledgerly.ui.components.storeMapCountryToOffer(ctxUnhide, state.settings.storeMapDeclined)
                }.getOrNull()
            }
        }
        val abroadScope = rememberCoroutineScope()
        abroadOffer?.takeIf { !askUnhide && pendingDriveRestorePrompt == null }?.let { c ->
            val s = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
            val name = com.enwei.ledgerly.ui.components.storeMapCountryName(c.cc)
            com.enwei.ledgerly.ui.components.StoreMapDownloadDialog(
                country = c,
                intro = s.tr("看起來你人在$name。", "Looks like you're in $name.", "${name}にいるようです。"),
                onConfirm = { metered ->
                    abroadOffer = null
                    abroadScope.launch {
                        val err = com.enwei.ledgerly.net.StoreMapClient.downloadCountry(ctxUnhide, c.cc, allowMetered = metered)
                        if (err != null && !metered) com.enwei.ledgerly.work.PlacesWorker.queueCountry(ctxUnhide, c.cc)
                        android.widget.Toast.makeText(
                            ctxUnhide,
                            when {
                                err == null -> s.tr("${name}的商店地圖已下載", "$name store map downloaded", "${name}の地図を保存しました")
                                !metered -> s.tr("連上 Wi-Fi 後會自動下載", "It will download on Wi-Fi", "Wi-Fi 接続時にダウンロードします")
                                else -> err
                            },
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onDecline = {
                    abroadOffer = null
                    viewModel.updateSettings { it.copy(storeMapDeclined = it.storeMapDeclined + c.cc) }
                    android.widget.Toast.makeText(ctxUnhide, s.tr("之後可以在「設定 › 國外商店地圖」下載", "You can download it later in Settings", "後から設定でダウンロードできます"), android.widget.Toast.LENGTH_LONG).show()
                },
            )
        }

        when (val prompt = pendingDriveRestorePrompt) {
            is LedgerlyViewModel.DriveRestorePrompt.NeedsPassword -> {
                var pwInput by remember(prompt.fileId) { mutableStateOf("") }
                val isZhPrompt = state.settings.language != 2
                GlassAlertDialog(
                    onDismissRequest = { viewModel.dismissDriveRestorePrompt() },
                    title = { Text(if (isZhPrompt) "Google 雲端歷史備份已加密" else "Encrypted Drive Backup Found") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (prompt.wrongPassword) {
                                    if (isZhPrompt) "密碼不正確，請重新輸入備份密碼以匯入雲端歷史資料。" else "Wrong password. Please retry."
                                } else {
                                    if (isZhPrompt) "偵測到 Google 雲端硬碟備份檔，請輸入當時設定的備份密碼。" else "Enter your backup password to restore from Drive."
                                },
                            )
                            androidx.compose.material3.OutlinedTextField(
                                value = pwInput,
                                onValueChange = { pwInput = it },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                label = { Text(if (isZhPrompt) "備份密碼" else "Backup password") },
                                isError = prompt.wrongPassword,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = { viewModel.submitDriveRestorePassword(pwInput) },
                            enabled = pwInput.isNotBlank() && !driveBusy,
                        ) {
                            Text(if (isZhPrompt) "解密還原" else "Unlock & Restore")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { viewModel.dismissDriveRestorePrompt() },
                        ) {
                            Text(if (isZhPrompt) "略過" else "Skip")
                        }
                    },
                )
            }

            is LedgerlyViewModel.DriveRestorePrompt.ConfirmOverwrite -> {
                val isZhPrompt = state.settings.language != 2
                val dateTxt = remember(prompt.modifiedTime) {
                    if (prompt.modifiedTime > 0L) {
                        java.time.Instant.ofEpochMilli(prompt.modifiedTime)
                            .atZone(java.time.ZoneId.systemDefault())
                            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))
                    } else ""
                }
                GlassAlertDialog(
                    onDismissRequest = { viewModel.dismissDriveRestorePrompt() },
                    title = { Text(if (isZhPrompt) "發現 Google 雲端歷史備份" else "Google Drive Backup Found") },
                    text = {
                        Text(
                            text = if (isZhPrompt) {
                                "雲端備份時間：$dateTxt\n內含 ${prompt.accountCount} 個帳戶與 ${prompt.txCount} 筆交易。是否匯入並取代本機目前資料？（還原前將自動保存本機快照）"
                            } else {
                                "Drive backup ($dateTxt) has ${prompt.accountCount} accounts and ${prompt.txCount} transactions. Replace local data? A safety snapshot will be kept."
                            },
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = { viewModel.confirmDriveOverwriteRestore() },
                            enabled = !driveBusy,
                        ) {
                            Text(if (isZhPrompt) "立即還原" else "Restore Now")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { viewModel.dismissDriveRestorePrompt() },
                        ) {
                            Text(if (isZhPrompt) "取消" else "Cancel")
                        }
                    },
                )
            }

            null -> Unit
        }
            } // end top-level modal backdrop recorded Box
            com.enwei.ledgerly.ui.components.GlassModalHostOverlay(
                host = glassModalHost,
                modifier = Modifier.fillMaxSize(),
            )
        } // end top-level modal LiquidGlassBackdrop

        if (needsUnlock) {
            BiometricLockOverlay(
                passcodeHash = state.settings.passcodeHash,
                biometricEnabled = state.settings.biometric,
                onUnlocked = onUnlocked,
            )
        }

        // Full-screen LiquidLogoLoadingView blocking overlay until main DB/home data finishes loading
        androidx.compose.animation.AnimatedVisibility(
            visible = !state.isLoaded,
            enter = androidx.compose.animation.EnterTransition.None,
            exit = fadeOut(tween(420, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 1.03f, animationSpec = tween(420, easing = FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .ambientGlassCanvas(isDark)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { viewCtx ->
                        com.enwei.ledgerly.ui.components.LiquidLogoLoadingView(viewCtx).apply {
                            trackAlpha = if (isDark) 0.14f else 0.12f
                        }
                    },
                    modifier = Modifier.size(164.dp),
                )
            }
        }
    }
    }
}
