package com.enwei.ledgerly.ui.screens

import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.EventRepeat
import com.enwei.ledgerly.ui.components.sheetListMaxHeight
import com.enwei.ledgerly.ui.components.sheetScroll
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.components.FitText
import android.Manifest
import android.annotation.SuppressLint
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.fragment.app.FragmentActivity
import com.enwei.ledgerly.BuildConfig
import com.enwei.ledgerly.data.AccountEntity
import com.enwei.ledgerly.data.CategoryEntity
import com.enwei.ledgerly.data.TxnType
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.data.BackupPassword
import com.enwei.ledgerly.data.FullBackupIO
import com.enwei.ledgerly.data.PlaceHints
import com.enwei.ledgerly.data.hashPasscode
import com.enwei.ledgerly.net.AdbUnlock
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.net.GooglePlaces
import com.enwei.ledgerly.net.Mapbox
import com.enwei.ledgerly.net.PlaceSearch
import com.enwei.ledgerly.net.ReleaseInfo
import com.enwei.ledgerly.net.Updater
import com.enwei.ledgerly.notify.TxnNotificationListener
import com.enwei.ledgerly.security.AppLockController
import com.enwei.ledgerly.ui.AddAccountRequest
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.UiAccount
import com.enwei.ledgerly.ui.components.AccountEditorModal
import com.enwei.ledgerly.ui.components.AccountsManagerModal
import com.enwei.ledgerly.ui.components.BottomEdgeFadeScrim
import com.enwei.ledgerly.ui.components.CategoryManagerModal
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.GlassSegmentedControl
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SlimIconCircle
import com.enwei.ledgerly.ui.components.SplitManagerModal
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.adaptiveHorizontalPadding
import com.enwei.ledgerly.ui.components.bottomDockClearance
import com.enwei.ledgerly.ui.components.iconForKey
import com.enwei.ledgerly.ui.components.topSafeBarPadding
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.LocalThemeTransition
import com.enwei.ledgerly.ui.effects.ParticleMorphText
import com.enwei.ledgerly.ui.effects.ambientGlassCanvas
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.LedgerlyThemePalette
import com.enwei.ledgerly.ui.theme.SupportedCurrencies
import com.enwei.ledgerly.ui.theme.SupportedLanguages
import com.enwei.ledgerly.ui.theme.tabular
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    state: LedgerlyUiState,
    isDark: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleThemeDark: (Boolean) -> Unit,
    onOpenSplit: () -> Unit,
    onSyncNews: () -> Unit,
    onExportBackupUri: (Uri) -> Unit,
    onImportBackupUri: (Uri, String?, (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onCheckUpdate: ((Result<ReleaseInfo?>) -> Unit) -> Unit = { cb -> cb(Result.success(null)) },
    onDownloadAndInstallUpdate: (ReleaseInfo, (Float) -> Unit, (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onCloudSignIn: () -> Unit = {},
    onCloudSignOut: () -> Unit = {},
    driveState: com.enwei.ledgerly.net.DriveBackup.State = com.enwei.ledgerly.net.DriveBackup.State(),
    driveBusy: Boolean = false,
    onDriveBackupNow: () -> Unit = {},
    onDriveRestore: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {},
    onOpenAccountDetail: (Long?) -> Unit = {},
    onAddAccountFull: (AddAccountRequest) -> Unit = {},
    onUpdateAccount: (AccountEntity) -> Unit = {},
    onDeleteAccount: (Long) -> Unit = {},
    onReorderAccounts: (List<AccountEntity>) -> Unit = {},
    onAddCategory: (isIncome: Boolean, mainName: String, subName: String) -> Unit = { _, _, _ -> },
    onDeleteCategory: (isIncome: Boolean, subName: String) -> Unit = { _, _ -> },
    onReorderCategories: (List<CategoryEntity>) -> Unit = {},
    onDeleteCategories: (Set<Long>) -> Unit = {},
    onAddSplitFriend: (String) -> Unit = {},
    onRenameSplitFriend: (Long, String) -> Unit = { _, _ -> },
    onDeleteSplitFriend: (Long) -> Unit = {},
    onUseCloudFriend: (com.enwei.ledgerly.data.Friends.Friend, String) -> Unit = { _, _ -> },
    onLinkCloudFriend: (com.enwei.ledgerly.data.Friends.Friend, Long) -> Unit = { _, _ -> },
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val themeTransition = LocalThemeTransition.current
    val scope = rememberCoroutineScope()
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    var selectedTab by remember { mutableIntStateOf(0) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showFileBackup by remember { mutableStateOf(false) }
    var showBackupPwDialog by remember { mutableStateOf(false) }
    var showLockDelayDialog by remember { mutableStateOf(false) }
    var showAccountsManager by remember { mutableStateOf(false) }
    var showCategoriesManager by remember { mutableStateOf(false) }
    var showSplitManager by remember { mutableStateOf(false) }
    var showRecurring by remember { mutableStateOf(false) }
    var showTripSheet by remember { mutableStateOf(false) }
    var showMerchantsManager by remember { mutableStateOf(false) }
    var testingMapbox by remember { mutableStateOf(false) }
    var testingGplaces by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var restoreError by remember { mutableStateOf<String?>(null) }
    var updateInfo by remember { mutableStateOf<ReleaseInfo?>(null) }
    var availableUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf<Float?>(null) }
    var backupPwConfigured by remember { mutableStateOf(BackupPassword.isSet()) }

    // Silent background update check on launch so top-right version pill surfaces updates automatically
    if (BuildConfig.SELF_UPDATE) LaunchedEffect(Unit) {
        onCheckUpdate { res ->
            res.onSuccess { info ->
                if (info != null) availableUpdate = info
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) onExportBackupUri(uri)
    }

    val csvScope = androidx.compose.runtime.rememberCoroutineScope()
    var csvMessage by remember { mutableStateOf<String?>(null) }
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) csvScope.launch {
            csvMessage = runCatching { com.enwei.ledgerly.data.CsvExport.write(context, com.enwei.ledgerly.LedgerlyApp.repo, uri) }
                .fold({ strings.tr("已匯出 $it 筆交易", "Exported $it entries", "$it 件を書き出しました") }, { strings.tr("匯出失敗：", "Export failed: ", "書き出しに失敗：") + (it.message ?: "") })
        }
    }
    csvMessage?.let { m ->
        LaunchedEffect(m) { kotlinx.coroutines.delay(3000); csvMessage = null }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportBackupUri(uri, null) { res ->
                res.exceptionOrNull()?.let { err ->
                    if (err is FullBackupIO.PasswordNeeded) {
                        restoreError = null
                        pendingRestoreUri = uri
                    } else {
                        updateMessage = err.message ?: strings.tr("還原失敗", "Restore failed", "復元に失敗しました")
                    }
                }
            }
        }
    }

    val securityActive = AppLockController.isLockEnabled(state.settings)
    val screenShieldEnabled = state.settings.screenProtect ?: securityActive
    var showUnhide by remember { mutableStateOf(false) }
    if (BuildConfig.NOTIF_IMPORT && showUnhide) com.enwei.ledgerly.ui.components.UnhideNotificationsSheet(onDismiss = { showUnhide = false })
    var showStoreMaps by remember { mutableStateOf(false) }
    if (showStoreMaps) com.enwei.ledgerly.ui.components.StoreMapCountriesSheet(onDismiss = { showStoreMaps = false })
    val notifConnected = remember(selectedTab, state.totalNotifCount) {
        TxnNotificationListener.isEnabled(context)
    }

    if (onClose != null) {
        androidx.activity.compose.BackHandler(onBack = onClose)
    }

    val topSafe = topSafeBarPadding()
    val bottomClearance = if (onClose != null) 28.dp else bottomDockClearance()
    val glassCardTint = if (ext.isDark) Color.White.copy(alpha = 0.075f) else Color.White.copy(alpha = 0.48f)
    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f)
    val glassBorderAlpha = if (ext.isDark) 0.16f else 0.70f
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White
    val settingsFocus = androidx.compose.ui.platform.LocalFocusManager.current
    val settingsKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val pullDensity = LocalDensity.current
    var pageHeightPx by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val pullDismissThresholdPx = com.enwei.ledgerly.ui.components.PullToClose.thresholdPx(pageHeightPx, pullDensity.density)
    val pullScope = androidx.compose.runtime.rememberCoroutineScope()
    var pullSlidingOut by remember { mutableStateOf(false) }
    val pullDeadzonePx = with(pullDensity) { com.enwei.ledgerly.ui.components.PullToClose.DEAD_ZONE.toPx() }
    var pullDragY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var isPullDragging by remember { mutableStateOf(false) }
    var pullCrossed by remember { mutableStateOf(false) }
    val latestOnClose by androidx.compose.runtime.rememberUpdatedState(onClose)
    fun pullClose(close: () -> Unit) {
        if (pullSlidingOut) return
        pullSlidingOut = true
        pullDragY = pageHeightPx * 1.1f / com.enwei.ledgerly.ui.components.PullToClose.FOLLOW
        pullScope.launch {
            kotlinx.coroutines.delay(com.enwei.ledgerly.ui.components.PullToClose.EXIT_MS.toLong())
            close()
        }
    }
    LaunchedEffect(pullDragY, isPullDragging) {
        if (isPullDragging) {
            val over = pullDragY > pullDismissThresholdPx
            if (over && !pullCrossed) {
                pullCrossed = true
                haptics.threshold()
            } else if (!over && pullCrossed) {
                pullCrossed = false
            }
        } else {
            pullCrossed = false
        }
    }
    val animatedPullY by animateFloatAsState(
        targetValue = pullDragY,
        animationSpec = if (isPullDragging) snap() else if (pullSlidingOut) tween(com.enwei.ledgerly.ui.components.PullToClose.EXIT_MS) else spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "settings_pull_offset",
    )

    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) { backdropMod ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val boxWidth = maxWidth
            val fullHpx = with(pullDensity) { maxHeight.toPx() }.coerceAtLeast(1f)
            androidx.compose.runtime.SideEffect { pageHeightPx = fullHpx }
            val pullCollapse = (animatedPullY / (fullHpx * 0.42f)).coerceIn(0f, 1f)
            val pullScale = if (onClose != null) 1f - pullCollapse * 0.085f else 1f
            val pullCorner = if (onClose != null) (28f * (animatedPullY / with(pullDensity) { 40.dp.toPx() }).coerceIn(0f, 1f)).dp else 0.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (onClose != null) {
                            Modifier
                                .offset { IntOffset(0, (animatedPullY * com.enwei.ledgerly.ui.components.PullToClose.FOLLOW).roundToInt()) }
                                .graphicsLayer {
                                    scaleX = pullScale
                                    scaleY = pullScale
                                }
                                .clip(RoundedCornerShape(topStart = pullCorner, topEnd = pullCorner))
                        } else {
                            Modifier
                        },
                    ),
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropMod)
                    .ambientGlassCanvas(isDark),
            )
            val hPad = adaptiveHorizontalPadding(boxWidth)
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .padding(top = topSafe),
            ) {
                // Screen 1 Proportion Header (matches Home exact height & Hero Y offset)
                val headerStatus = when {
                    // 沒登入就沒有雲端同步：只顯示「本地」
                    state.cloudUser == null -> strings.tr("本地", "Local", "ローカル")
                    state.isSyncing -> strings.tr("同步中", "Syncing", "同期中")
                    state.newsData.lastSyncMs > 0L -> strings.tr("已同步", "Synced", "同期済み")
                    else -> strings.tr("本地", "Local", "ローカル")
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (onClose != null) {
                                Modifier.pointerInput(pullDismissThresholdPx) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val dragStart = awaitTouchSlopOrCancellation(down.id) { change, overSlop ->
                                            if (!change.isConsumed && overSlop.y > 0f && overSlop.y > abs(overSlop.x) * 1.5f) {
                                                change.consume()
                                                isPullDragging = true
                                                pullDragY = (pullDragY + overSlop.y).coerceAtLeast(0f)
                                            }
                                        }
                                        if (dragStart != null && isPullDragging) {
                                            verticalDrag(dragStart.id) { change ->
                                                if (!change.isConsumed) {
                                                    val dy = change.positionChange().y
                                                    change.consume()
                                                    pullDragY = (pullDragY + dy).coerceAtLeast(0f)
                                                }
                                            }
                                            isPullDragging = false
                                            val cb = latestOnClose
                                            if (cb != null && pullDragY > pullDismissThresholdPx) {
                                                pullClose(cb)
                                            } else {
                                                pullDragY = 0f
                                            }
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            },
                        )
                        .padding(start = hPad, end = hPad, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onClose != null) {
                            SlimIconCircle(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.backToLedger,
                                onClick = onClose,
                                visualSize = 36.dp,
                                iconSize = 18.dp,
                                containerColor = colors.surfaceContainerHigh,
                            )
                        }
                        Text(
                            text = strings.settingsTitle,
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                            color = colors.onSurface,
                        )
                    }
                    LiquidGlassSurface(
                        shape = CircleShape,
                        tint = glassPillTint,
                        blurRadius = 14.dp,
                        borderHighlightAlpha = glassBorderAlpha,
                        shadowElevation = 2.dp,
                        modifier = Modifier.pressableScale(
                            pressedScale = 0.94f,
                            shape = CircleShape,
                            haptic = HapticStyle.LIGHT_IMPACT,
                            enabled = BuildConfig.SELF_UPDATE,
                            onClick = {
                                val cached = availableUpdate
                                if (cached != null) {
                                    updateProgress = null
                                    updateInfo = cached
                                } else if (!updateChecking) {
                                    updateChecking = true
                                    onCheckUpdate { res ->
                                        updateChecking = false
                                        res.fold(
                                            onSuccess = { info ->
                                                if (info != null) {
                                                    availableUpdate = info
                                                    updateProgress = null
                                                    updateInfo = info
                                                } else {
                                                    updateMessage = strings.tr("目前已是最新版本 v${BuildConfig.VERSION_NAME}", "Up to date (v${BuildConfig.VERSION_NAME})", "最新版です v${BuildConfig.VERSION_NAME}")
                                                }
                                            },
                                            onFailure = { e ->
                                                updateMessage = e.message ?: strings.tr("檢查更新失敗", "Update check failed", "更新の確認に失敗しました")
                                            },
                                        )
                                    }
                                }
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (availableUpdate != null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentPrimary),
                                )
                            }
                            Text(
                                text = when {
                                    updateChecking -> strings.tr("檢查中…", "Checking…", "確認中…")
                                    availableUpdate != null -> "v${BuildConfig.VERSION_NAME}  ${strings.tr("可更新", "Update", "更新あり")}"
                                    else -> "v${BuildConfig.VERSION_NAME}  $headerStatus"
                                },
                                style = MaterialTheme.typography.labelMedium.tabular,
                                fontWeight = FontWeight.Medium,
                                color = accentPrimary,
                            )
                        }
                    }
                }

                val density = LocalDensity.current
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                val maxCollapsePx = with(density) { 132.dp.toPx() }
                var heroCollapseRaw by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                var isNestedDragging by remember { mutableStateOf(false) }
                var expandedHeroHeightPx by remember(
                    state.settings.fontStyle,
                    state.settings.uiScale,
                    density.fontScale,
                    boxWidth,
                ) { mutableIntStateOf(0) }

                val snapHeroState: (Float) -> Unit = remember {
                    { vy ->
                        isNestedDragging = false
                        if (vy > 850f &&
                            heroCollapseRaw > 0f &&
                            listState.firstVisibleItemIndex == 0 &&
                            listState.firstVisibleItemScrollOffset == 0
                        ) {
                            haptics.selection()
                            heroCollapseRaw = 0f
                        } else if (heroCollapseRaw in 0.04f..0.96f) {
                            val next = when {
                                vy > 420f -> 0f
                                vy < -420f -> 1f
                                heroCollapseRaw >= 0.42f -> 1f
                                else -> 0f
                            }
                            if ((next >= 0.5f) != (heroCollapseRaw >= 0.5f)) {
                                haptics.selection()
                            }
                            heroCollapseRaw = next
                        }
                    }
                }

                LaunchedEffect(listState.isScrollInProgress, isNestedDragging) {
                    if (!listState.isScrollInProgress && !isNestedDragging && heroCollapseRaw in 0.03f..0.97f) {
                        heroCollapseRaw = if (heroCollapseRaw >= 0.42f) 1f else 0f
                    }
                }

                // Auto-expand card if current tab fits comfortably without overflowing the viewport
                LaunchedEffect(selectedTab, listState.canScrollForward, listState.canScrollBackward) {
                    if (!listState.canScrollForward && !listState.canScrollBackward && heroCollapseRaw > 0f) {
                        heroCollapseRaw = 0f
                    }
                }

                val settingsNestedScroll = remember(listState, maxCollapsePx, onClose != null, pullDismissThresholdPx, pullDeadzonePx) {
                    var pendingPullPx = 0f
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            val dy = available.y
                            if (dy < 0f) pendingPullPx = 0f
                            if (onClose != null && source == NestedScrollSource.UserInput && pullDragY > 0f) {
                                if (dy < 0f) {
                                    isPullDragging = true
                                    val prev = pullDragY
                                    pullDragY = (pullDragY + dy).coerceAtLeast(0f)
                                    return Offset(0f, pullDragY - prev)
                                } else if (dy > 0f) {
                                    isPullDragging = true
                                    pullDragY = (pullDragY + dy).coerceAtLeast(0f)
                                    return Offset(0f, dy)
                                }
                            }
                            if (dy < 0f && heroCollapseRaw < 1f && (listState.canScrollForward || heroCollapseRaw > 0.01f)) {
                                isNestedDragging = true
                                val prev = heroCollapseRaw
                                heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                                val consumedDelta = (heroCollapseRaw - prev) * maxCollapsePx
                                return Offset(0f, -consumedDelta)
                            }
                            if (dy > 0f && heroCollapseRaw > 0f &&
                                listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset == 0
                            ) {
                                isNestedDragging = true
                                val prev = heroCollapseRaw
                                heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                                val consumedDelta = (prev - heroCollapseRaw) * maxCollapsePx
                                return Offset(0f, consumedDelta)
                            }
                            return Offset.Zero
                        }

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            val dy = available.y
                            if (dy > 0f && heroCollapseRaw > 0f) {
                                isNestedDragging = true
                                val prev = heroCollapseRaw
                                heroCollapseRaw = (prev - dy / maxCollapsePx).coerceIn(0f, 1f)
                                val consumedDelta = (prev - heroCollapseRaw) * maxCollapsePx
                                return Offset(0f, consumedDelta)
                            }
                            if (onClose != null && source == NestedScrollSource.UserInput && dy > 0f && heroCollapseRaw <= 0.01f) {
                                if (!isPullDragging && pullDragY <= 0f) {
                                    pendingPullPx += dy
                                    if (pendingPullPx < pullDeadzonePx) {
                                        return Offset(0f, dy * 0.15f)
                                    }
                                    isPullDragging = true
                                    pullDragY = (pullDragY + (pendingPullPx - pullDeadzonePx)).coerceAtLeast(0f)
                                    return Offset(0f, dy)
                                }
                                isPullDragging = true
                                pullDragY = (pullDragY + dy).coerceAtLeast(0f)
                                return Offset(0f, dy)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            pendingPullPx = 0f
                            val cb = latestOnClose
                            if (cb != null && com.enwei.ledgerly.ui.components.PullToClose.shouldClose(pullDragY, pullDismissThresholdPx, available.y)) {
                                isPullDragging = false
                                pullClose(cb)
                                return available
                            }
                            return Velocity.Zero
                        }

                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                            pendingPullPx = 0f
                            val cb = latestOnClose
                            if (cb != null && com.enwei.ledgerly.ui.components.PullToClose.shouldClose(pullDragY, pullDismissThresholdPx, available.y)) {
                                isPullDragging = false
                                pullClose(cb)
                                return Velocity.Zero
                            }
                            if (!pullSlidingOut && (isPullDragging || pullDragY > 0f)) {
                                isPullDragging = false
                                pullDragY = 0f
                            }
                            snapHeroState(available.y)
                            return Velocity.Zero
                        }
                    }
                }

                val collapseProgress by animateFloatAsState(
                    targetValue = heroCollapseRaw,
                    animationSpec = if (isNestedDragging) {
                        snap()
                    } else {
                        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                    },
                    label = "settings_hero_collapse",
                )
                val heroOutT = (collapseProgress / 0.42f).coerceIn(0f, 1f)
                val miniInT = ((collapseProgress - 0.56f) / 0.44f).coerceIn(0f, 1f)

                val cloudUser = state.cloudUser
                val driveBackupTimeText = remember(cloudUser?.uid, driveState.last) {
                    if (cloudUser != null && driveState.last > 0L) {
                        Instant.ofEpochMilli(driveState.last)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
                    } else null
                }

                // Sticky Account / Cloud Card morphing cleanly into a compact single-line frosted strip on scroll
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad),
                ) {
                    val miniHeightPx = with(density) { 48.dp.toPx() }
                    val showHeroCard = collapseProgress < 0.78f
                    if (showHeroCard) {
                        val heroGapPx = with(density) { 8.dp.toPx() }
                        val rawBaseH = if (expandedHeroHeightPx > 0) expandedHeroHeightPx.toFloat() else miniHeightPx * 3.1f
                        val heroClipH = ((rawBaseH + heroGapPx) - (rawBaseH + heroGapPx - miniHeightPx) * collapseProgress)
                            .roundToInt()
                            .coerceAtLeast(0)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .layout { measurable, constraints ->
                                    val p = measurable.measure(constraints)
                                    val layoutH = if (collapseProgress > 0.005f && expandedHeroHeightPx > 0) {
                                        heroClipH
                                    } else {
                                        p.height
                                    }
                                    layout(p.width, layoutH) {
                                        p.place(0, 0)
                                    }
                                },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { sz ->
                                        if (heroCollapseRaw <= 0.01f && sz.height > 0) {
                                            expandedHeroHeightPx = sz.height
                                        }
                                    }
                                    .padding(bottom = 8.dp)
                                    .graphicsLayer {
                                        val s = 1f - 0.055f * heroOutT
                                        scaleX = s
                                        scaleY = s
                                        alpha = 1f - heroOutT
                                    },
                            ) {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(22.dp),
                                    tint = glassCardTint,
                                    blurRadius = 18.dp,
                                    borderHighlightAlpha = glassBorderAlpha,
                                    shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                border = BorderStroke(0.8.dp, accentPrimary.copy(alpha = 0.35f)),
                                                modifier = Modifier.size(42.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (cloudUser != null) {
                                                        val initials = cloudUser.name
                                                            .ifBlank { cloudUser.email }
                                                            .trim()
                                                            .take(2)
                                                            .uppercase()
                                                        Text(
                                                            text = initials,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = accentPrimary,
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Cloud,
                                                            contentDescription = null,
                                                            tint = accentPrimary,
                                                        )
                                                    }
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        FitText(
                                                            text = cloudUser?.name?.ifBlank {
                                                                cloudUser.email.substringBefore("@")
                                                            } ?: strings.tr("Google 帳號", "Google Account", "Google アカウント"),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = colors.onSurface,
                                                            modifier = Modifier.weight(1f, fill = false),
                                                        )
                                                        if (cloudUser != null) {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                                                            ) {
                                                                Text(
                                                                    text = "Google",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = accentPrimary,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                                )
                                                            }
                                                        }
                                                    }

                                                    when {
                                                        cloudUser != null -> {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = glassPillTint,
                                                                border = BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark)),
                                                                modifier = Modifier.pressableScale(
                                                                    pressedScale = 0.94f,
                                                                    shape = CircleShape,
                                                                    haptic = HapticStyle.NONE,
                                                                    onClick = onCloudSignOut,
                                                                ),
                                                            ) {
                                                                Text(
                                                                    text = strings.tr("登出", "Sign Out", "ログアウト"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = colors.onSurface,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                                )
                                                            }
                                                        }
                                                        Cloud.canSignIn -> {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = accentPrimary,
                                                                modifier = Modifier.pressableScale(
                                                                    pressedScale = 0.94f,
                                                                    shape = CircleShape,
                                                                    haptic = HapticStyle.NONE,
                                                                    onClick = onCloudSignIn,
                                                                ),
                                                            ) {
                                                                Text(
                                                                    text = strings.tr("登入", "Sign In", "ログイン"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    color = accentOnPrimary,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                                )
                                                            }
                                                        }
                                                        else -> {
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = glassPillTint,
                                                                border = BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark)),
                                                                modifier = Modifier.pressableScale(
                                                                    pressedScale = 0.94f,
                                                                    shape = CircleShape,
                                                                    haptic = HapticStyle.NONE,
                                                                    onClick = onSyncNews,
                                                                ),
                                                            ) {
                                                                Text(
                                                                    text = strings.tr("同步", "Sync", "同期"),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = colors.onSurface,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                FitText(
                                                    text = cloudUser?.email ?: strings.tr(
                                                        "登入以啟用雲端還原與分帳",
                                                        "Sign in for cloud restore & splits",
                                                        "ログインして復元と割り勘を有効化",
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.25f else 0.35f),
                                        )

                                        // 同步狀態、雲端備份、雲端還原維持同一列，避免縮放時換行或擠壓跑版
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val staleBackup = cloudUser != null && driveState.last > 0L && (System.currentTimeMillis() - driveState.last) > 7L * 86_400_000L
                                            val hasBackupIssue = cloudUser != null && (driveState.needsAuth || driveState.error.isNotBlank())
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .pressableScale(
                                                        pressedScale = 0.97f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.NONE,
                                                        onClick = {
                                                            if (cloudUser != null && !driveBusy) onDriveBackupNow()
                                                        },
                                                    )
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        cloudUser == null -> Icons.Rounded.Cloud
                                                        driveBusy -> Icons.Rounded.Sync
                                                        hasBackupIssue || staleBackup -> Icons.Rounded.CloudOff
                                                        driveBackupTimeText != null -> Icons.Rounded.CloudDone
                                                        else -> Icons.Rounded.CloudQueue
                                                    },
                                                    contentDescription = null,
                                                    tint = when {
                                                        hasBackupIssue -> colors.error
                                                        staleBackup -> ext.warning
                                                        cloudUser == null || driveBackupTimeText == null -> colors.onSurfaceVariant
                                                        else -> accentPrimary
                                                    },
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                FitText(
                                                    text = when {
                                                        cloudUser == null -> strings.tr("資料只存在這支手機", "Stored on this phone only", "この端末のみに保存")
                                                        driveBusy -> strings.tr("雲端備份中…", "Backing up…", "バックアップ中…")
                                                        driveState.needsAuth -> strings.tr("需重新授權雲端", "Drive auth needed", "再認証が必要")
                                                        driveState.error.isNotBlank() -> strings.tr("備份未完成 · 點此重試", "Backup failed · Retry", "失敗・タップで再試行")
                                                        staleBackup -> strings.tr("已超過 7 天未備份 · 點此備份", "Not backed up for 7+ days", "7日以上未バックアップ")
                                                        driveBackupTimeText != null -> strings.tr("已備份 $driveBackupTimeText", "Backed up $driveBackupTimeText", "保存済 $driveBackupTimeText")
                                                        else -> strings.tr("尚未備份 · 點此備份", "Not backed up yet", "未バックアップ")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when {
                                                        hasBackupIssue -> colors.error
                                                        staleBackup -> ext.warning
                                                        else -> colors.onSurfaceVariant
                                                    },
                                                )
                                            }

                                            if (cloudUser != null) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                                                        modifier = Modifier.pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.LIGHT_IMPACT,
                                                            onClick = { onDriveBackupNow() },
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = if (driveBusy) (strings.tr("處理中...", "Busy...", "処理中...")) else (strings.tr("雲端備份", "Backup", "バックアップ")),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurface,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        )
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                                                        modifier = Modifier.pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.LIGHT_IMPACT,
                                                            onClick = { onDriveRestore() },
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = strings.tr("雲端還原", "Restore", "復元"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurface,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact single-line frosted strip when scrolled
                    if (miniInT > 0.01f) {
                        LiquidGlassSurface(
                            shape = CircleShape,
                            tint = glassCardTint,
                            blurRadius = 18.dp,
                            borderHighlightAlpha = glassBorderAlpha,
                            shadowElevation = if (ext.isDark) 3.dp else 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .graphicsLayer {
                                    alpha = miniInT
                                    scaleX = 0.96f + 0.04f * miniInT
                                    scaleY = 0.96f + 0.04f * miniInT
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val miniBackupIssue = cloudUser != null && (driveState.needsAuth || driveState.error.isNotBlank())
                                    Icon(
                                        imageVector = when {
                                            cloudUser == null -> Icons.Rounded.Cloud
                                            miniBackupIssue -> Icons.Rounded.CloudOff
                                            driveBackupTimeText != null -> Icons.Rounded.CloudDone
                                            else -> Icons.Rounded.CloudQueue
                                        },
                                        contentDescription = null,
                                        tint = if (miniBackupIssue) colors.error else accentPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    FitText(
                                        text = cloudUser?.name?.ifBlank { cloudUser.email.substringBefore("@") }
                                            ?: strings.tr("尚未登入 Google 帳號", "Not signed in", "Google 未ログイン"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                    if (driveBackupTimeText != null && cloudUser != null && !miniBackupIssue) {
                                        Text(
                                            text = driveBackupTimeText,
                                            style = MaterialTheme.typography.labelSmall.tabular,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (cloudUser != null) {
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                onDriveBackupNow()
                                            },
                                            shape = CircleShape,
                                            color = accentPrimary,
                                        ) {
                                            Text(
                                                text = strings.tr("雲端備份", "Backup", "バックアップ"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentOnPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    } else if (Cloud.canSignIn) {
                                        Surface(
                                            onClick = onCloudSignIn,
                                            shape = CircleShape,
                                            color = accentPrimary,
                                        ) {
                                            Text(
                                                text = strings.tr("登入", "Sign In", "ログイン"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentOnPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3 個分頁固定在帳號卡下方
                val tabs = listOf(
                    strings.tr("一般", "General", "一般"),
                    strings.tr("記帳與資料", "Ledger & Data", "記帳・データ"),
                    strings.tr("安全", "Security", "安全"),
                )
                GlassSegmentedControl(
                    options = tabs,
                    selectedIndex = selectedTab,
                    onSelect = {
                        settingsFocus.clearFocus(force = true)
                        settingsKeyboard?.hide()
                        haptics.toggle()
                        selectedTab = it
                    },
                    modifier = Modifier.padding(horizontal = hPad, vertical = 4.dp),
                )

                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.foundation.LocalOverscrollConfiguration provides (
                        if (onClose != null) null else androidx.compose.foundation.LocalOverscrollConfiguration.current
                    ),
                ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(settingsNestedScroll)
                        .verticalScrollbar(listState)
                        .verticalEdgeFeather(
                            topFade = if (listState.canScrollBackward) 16.dp else 0.dp,
                            bottomFade = 24.dp,
                            fadeTop = listState.canScrollBackward,
                            fadeBottom = listState.canScrollForward,
                        ),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = hPad, end = hPad, top = 6.dp, bottom = bottomClearance),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {

            when (selectedTab) {
                // Tab 0: General (Appearance, Handedness, Language, Feedback)
                0 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeModePreviewCard(
                                title = strings.tr("跟隨系統", "System", "システム"),
                                previewMode = 0,
                                selected = state.settings.themeMode !in listOf(1, 2),
                                onClick = {
                                    val act = { onUpdateSettings { it.copy(themeMode = 0) } }
                                    themeTransition?.runCrossfade(act) ?: act()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeModePreviewCard(
                                title = strings.lightMode,
                                previewMode = 1,
                                selected = state.settings.themeMode == 1,
                                onClick = {
                                    val act = { onToggleThemeDark(false) }
                                    themeTransition?.runCrossfade(act) ?: act()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeModePreviewCard(
                                title = strings.darkMode,
                                previewMode = 2,
                                selected = state.settings.themeMode == 2,
                                onClick = {
                                    val act = { onToggleThemeDark(true) }
                                    themeTransition?.runCrossfade(act) ?: act()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HandModePreviewCard(
                                title = strings.leftHand,
                                subtitle = strings.leftHandSub,
                                leftHand = true,
                                selected = state.settings.leftHanded,
                                onClick = { onUpdateSettings { it.copy(leftHanded = true) } },
                                modifier = Modifier.weight(1f),
                            )
                            HandModePreviewCard(
                                title = strings.rightHand,
                                subtitle = strings.rightHandSub,
                                leftHand = false,
                                selected = !state.settings.leftHanded,
                                onClick = { onUpdateSettings { it.copy(leftHanded = false) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ParticleMorphText(
                                    text = strings.tr("主題色調", "Theme Color", "テーマカラー"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                ThemePaletteGrid(
                                    selected = LedgerlyThemePalette.fromKey(state.settings.themePreset),
                                    onSelect = { chosen ->
                                        val act = { onUpdateSettings { it.copy(themePreset = chosen.key) } }
                                        themeTransition?.runCrossfade(act) ?: act()
                                    },
                                )
                            }
                        }
                    }

                    item {
                        val currentLangName = SupportedLanguages.firstOrNull { it.code == state.settings.language }?.nativeName ?: "繁體中文"
                        val currentCurrencyLabel = SupportedCurrencies.firstOrNull { it.code == state.settings.baseCurrency.uppercase() }?.label ?: "TWD (NT$)"
                        val currentFontLabel = when (state.settings.fontStyle) {
                            "noto_sans_tc" -> strings.tr("思源黑體", "Noto Sans", "Noto Sans")
                            "inter", "clean", "mono" -> strings.tr("系統預設", "System Default", "システム既定")
                            "serif" -> strings.tr("思源宋體", "Noto Serif", "Noto Serif")
                            "wenkai" -> strings.tr("霞鶩文楷", "LXGW WenKai", "霞鶩文楷")
                            else -> strings.tr("系統預設", "System Default", "システム既定")
                        }
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                // UI Scale row (Home TransactionRow rhythm & spacing)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerHigh.copy(alpha = 0.72f),
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        ParticleMorphText(
                                            text = strings.tr("介面縮放", "UI Scale", "表示サイズ"),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    run {
                                        val scaleSteps = listOf(
                                            0.92f to (strings.tr("緊湊", "S", "小")),
                                            1.0f to (strings.tr("標準", "M", "中")),
                                            1.08f to (strings.tr("放大", "L", "大")),
                                        )
                                        val selectedScaleIdx = scaleSteps.indexOfFirst {
                                            kotlin.math.abs(state.settings.uiScale - it.first) < 0.03f
                                        }.let { if (it >= 0) it else 1 }
                                        val bubbleIdx by animateFloatAsState(
                                            targetValue = selectedScaleIdx.toFloat(),
                                            animationSpec = spring(
                                                dampingRatio = 0.54f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                            label = "ui_scale_bubble_idx",
                                        )
                                        val wobbleEnergy = (kotlin.math.abs(bubbleIdx - kotlin.math.round(bubbleIdx)) * 2f)
                                            .coerceIn(0f, 1f)
                                        val slotW = 46.dp
                                        val slotH = 28.dp
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(colors.surfaceContainerHigh.copy(alpha = 0.65f))
                                                .border(
                                                    0.5.dp,
                                                    glassEdgeBrush(ext.isDark),
                                                    CircleShape,
                                                )
                                                .padding(3.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .graphicsLayer {
                                                        translationX = (slotW * bubbleIdx).toPx()
                                                        scaleX = 1f + wobbleEnergy * 0.18f
                                                        scaleY = 1f - wobbleEnergy * 0.12f
                                                    }
                                                    .size(width = slotW, height = slotH)
                                                    .clip(CircleShape)
                                                    .background(accentPrimary),
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                scaleSteps.forEachIndexed { idx, (scaleVal, lbl) ->
                                                    val picked = idx == selectedScaleIdx
                                                    val textColor by animateColorAsState(
                                                        targetValue = if (picked) accentOnPrimary else colors.onSurfaceVariant,
                                                        animationSpec = tween(160),
                                                        label = "ui_scale_txt_$idx",
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(width = slotW, height = slotH)
                                                            .pressableScale(
                                                                pressedScale = 0.92f,
                                                                shape = CircleShape,
                                                                haptic = HapticStyle.TOGGLE,
                                                                onClick = {
                                                                    haptics.toggle()
                                                                    val act = { onUpdateSettings { it.copy(uiScale = scaleVal) } }
                                                                    themeTransition?.runCrossfade(act) ?: act()
                                                                },
                                                            ),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = lbl,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                                            color = textColor,
                                                            maxLines = 1,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.TextFields,
                                    title = strings.tr("介面字體", "Font Style", "フォント"),
                                    subtitle = currentFontLabel,
                                    onClick = { showFontDialog = true },
                                )
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Language,
                                    title = strings.selectLanguageTitle,
                                    subtitle = currentLangName,
                                    onClick = { showLanguageDialog = true },
                                )
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.CurrencyExchange,
                                    title = strings.tr("顯示幣別", "Currency", "表示通貨"),
                                    subtitle = currentCurrencyLabel,
                                    onClick = { showCurrencyDialog = true },
                                )
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Vibration,
                                    title = strings.hapticsTitle,
                                    checked = state.settings.hapticsEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(hapticsEnabled = checked) }
                                    },
                                )
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.AutoStories,
                                    title = strings.tr("功能導覽", "Feature Guide", "機能ガイド"),
                                    onClick = onReplayWalkthrough,
                                )
                            }
                        }
                    }
                }

                // Tab 1: Ledger & Data (Budget + Account/Category/Merchant Management + Encrypted Backup)
                1 -> {
                    item {
                        val cap = state.monthlyBudgetCap
                        var showBudgetInput by remember { mutableStateOf(false) }
                        if (showBudgetInput) {
                            // 和帳本首頁同一個預算轉輪：左右滑選常用金額，點中間可直接輸入
                            var wheelValue by remember { mutableStateOf(state.budgetPickerStart) }
                            GlassModalSheet(onDismissRequest = { showBudgetInput = false }, dragToClose = false) {
                                Column(
                                    Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    com.enwei.ledgerly.ui.components.SheetTitle(
                                        title = strings.monthlyCap,
                                        subtitle = strings.tr("左右滑動選擇，點中間可直接輸入", "Swipe to pick, or tap the middle to type", "スワイプで選択、中央をタップで入力"),
                                    )
                                    BudgetWheelPicker(
                                        currentBudget = wheelValue,
                                        isDark = ext.isDark,
                                        isZh = strings.locale == AppLocale.ZH_TW_TWD,
                                        activeBg = accentPrimary,
                                        activeFg = if (ext.isDark) ext.brandForest else Color.White,
                                        onSelectBudget = { wheelValue = it },
                                    )
                                    androidx.compose.material3.Button(
                                        onClick = {
                                            onUpdateSettings { st -> st.copy(budgets = st.budgets + (0L to wheelValue * 100L)) }
                                            showBudgetInput = false
                                        },
                                        shape = CircleShape,
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                            containerColor = accentPrimary,
                                            contentColor = if (ext.isDark) ext.brandForest else Color.White,
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(50.dp),
                                    ) { Text(strings.tr("儲存", "Save", "保存"), fontWeight = FontWeight.SemiBold) }
                                }
                            }
                        }
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = strings.monthlyCap,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = strings.cycleStartsFirst,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (cap > 0) Surface(
                                            shape = CircleShape,
                                            color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.72f else 0.90f),
                                            border = BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark)),
                                            modifier = Modifier
                                                .size(32.dp)
                                                .pressableScale(
                                                    pressedScale = 0.88f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.KEY_TICK,
                                                    onClick = {
                                                        val nextCap = (cap - 1000).coerceAtLeast(1000)
                                                        onUpdateSettings { st ->
                                                            st.copy(budgets = st.budgets + (0L to nextCap * 100L))
                                                        }
                                                    },
                                                ),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("-", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                            }
                                        }
                                        // 點金額直接輸入任意數字
                                        Text(
                                            text = if (cap > 0) strings.money(cap.toDouble()) else strings.tr("設定預算", "Set Budget", "予算を設定"),
                                            style = MaterialTheme.typography.titleSmall.tabular,
                                            color = if (cap > 0) colors.onSurface else accentPrimary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showBudgetInput = true }
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
                                        if (cap > 0) Surface(
                                            shape = CircleShape,
                                            color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.72f else 0.90f),
                                            border = BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark)),
                                            modifier = Modifier
                                                .size(32.dp)
                                                .pressableScale(
                                                    pressedScale = 0.88f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.KEY_TICK,
                                                    onClick = {
                                                        val nextCap = (cap + 1000).coerceAtMost(9_999_000)
                                                        onUpdateSettings { st ->
                                                            st.copy(budgets = st.budgets + (0L to nextCap * 100L))
                                                        }
                                                    },
                                                ),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("+", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant.copy(alpha = 0.35f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.alertThreshold,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSurface,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(75, 80, 90).forEach { pct ->
                                            val active = state.settings.budgetAlertPct == pct
                                            Surface(
                                                shape = CircleShape,
                                                color = if (active) accentPrimary else colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.65f else 0.85f),
                                                border = if (active) null else BorderStroke(0.6.dp, glassEdgeBrush(ext.isDark)),
                                                modifier = Modifier.pressableScale(
                                                    pressedScale = 0.94f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.TOGGLE,
                                                    onClick = {
                                                        onUpdateSettings { it.copy(budgetAlertPct = pct) }
                                                    },
                                                ),
                                            ) {
                                                Text(
                                                    text = "$pct%",
                                                    style = MaterialTheme.typography.labelSmall.tabular,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (active) accentOnPrimary else colors.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Accounts, Categories & Custom Merchants Management
                    item {
                        val pinCount = remember(showMerchantsManager) { PlaceHints.merchantPins().size }
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsNavRow(
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    title = strings.tr("帳戶管理", "Manage Accounts", "口座の管理"),
                                    subtitle = strings.tr("${state.accounts.count { !it.raw.archived }} 個帳戶，預設 ${state.defaultAccountName}", "${state.accounts.count { !it.raw.archived }} accounts, Default ${state.defaultAccountName}", "${state.accounts.count { !it.raw.archived }} 口座、既定 ${state.defaultAccountName}"),
                                    onClick = { showAccountsManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Category,
                                    title = strings.tr("類別管理", "Manage Categories", "分類の管理"),
                                    subtitle = strings.tr("${state.categories.size} 個分類", "${state.categories.size} categories", "分類 ${state.categories.size} 件"),
                                    onClick = { showCategoriesManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Group,
                                    title = strings.tr("分帳管理", "Manage Splits & Friends", "割り勘・取引相手管理"),
                                    subtitle = strings.tr("${state.friends.size} 位往來好友", "${state.friends.size} friends", "取引相手 ${state.friends.size} 人"),
                                    onClick = { showSplitManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.EventRepeat,
                                    title = strings.tr("固定收支", "Recurring", "定期の収支"),
                                    subtitle = strings.tr("週期收支自動記帳", "Auto-log repeating entries", "定期的な収支を自動記録"),
                                    onClick = { showRecurring = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.LocalOffer,
                                    title = strings.tr("期間標籤", "Period Tag", "期間タグ"),
                                    subtitle = state.settings.activeTripTag.trim().removePrefix("#").let { tag ->
                                        if (tag.isBlank()) strings.tr("未啟用", "Off", "オフ")
                                        else if (state.settings.activeTripEndIso.isNotBlank()) "#$tag · ~${state.settings.activeTripEndIso.takeLast(5).replace("-", "/")}"
                                        else "#$tag"
                                    },
                                    onClick = { showTripSheet = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Storefront,
                                    title = strings.tr("自訂商家與地點", "Custom Shops & Places", "店と場所の登録"),
                                    subtitle = strings.tr("$pinCount 筆手動標記店家", "$pinCount saved pins", "登録済みの店 $pinCount 件"),
                                    onClick = { showMerchantsManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Savings,
                                    title = strings.budgetRollover,
                                    subtitle = strings.tr("結餘自動累計至下月預算", "Carry unused budget forward", "余った予算を翌月に繰り越す"),
                                    checked = state.settings.budgetRollover,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(budgetRollover = checked) }
                                    },
                                )
                            }
                        }
                    }

                    if (BuildConfig.NOTIF_IMPORT) item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                // 有權限就等於開啟：不另外放開關，只放一顆授權按鈕（已授權時顯示狀態）
                                LaunchedEffect(notifConnected) {
                                    if (notifConnected && !state.settings.featureNotif) onUpdateSettings { it.copy(featureNotif = true) }
                                }
                                SettingsPermissionRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = strings.notificationAutoLog,
                                    subtitle = if (notifConnected) strings.tr("收到付款通知時自動記帳", "Payment notices are logged automatically", "支払い通知を自動で記録")
                                    else strings.tr("授權後即可自動記帳", "Allow access to auto-log", "許可すると自動記録"),
                                    granted = notifConnected,
                                    onClick = { haptics.tap(); TxnNotificationListener.openSettings(context) },
                                )
                                // Android 15 以上才需要：讓帳理讀得到被系統隱藏內容的付款通知
                                if (com.enwei.ledgerly.ui.components.needsUnhide && notifConnected) {
                                    val unhidden = remember(showUnhide, selectedTab) { com.enwei.ledgerly.net.AdbUnlock.granted(context) }
                                    SettingsPermissionRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        title = com.enwei.ledgerly.ui.theme.FlavorText.unhideTitle(strings),
                                        subtitle = com.enwei.ledgerly.ui.theme.FlavorText.unhideSubtitle(strings, unhidden),
                                        granted = unhidden,
                                        actionLabel = strings.tr("設定", "Set up", "設定"),
                                        onClick = { haptics.tap(); showUnhide = true },
                                    )
                                }
                            }
                        }
                    }

                    // 通知：每一種 App 會發的通知都能在這裡個別開關（系統設定可再調聲音、震動）
                    item {
                        val kinds = com.enwei.ledgerly.notify.NoticeKind.entries.filter { it.available(state.settings) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.tr("通知", "Notifications", "通知"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                            )
                            FrostedGlassCard(
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    kinds.forEachIndexed { i, k ->
                                        if (i > 0) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                        val on = k.name !in state.settings.noticeOff && (k != com.enwei.ledgerly.notify.NoticeKind.STOCK || state.settings.stockAlertsOn)
                                        SettingsToggleRow(
                                            icon = noticeIcon(k),
                                            title = com.enwei.ledgerly.ui.tr(k.label),
                                            subtitle = com.enwei.ledgerly.ui.tr(k.desc),
                                            checked = on,
                                            onCheckedChange = { checked ->
                                                onUpdateSettings {
                                                    val off = if (checked) it.noticeOff - k.name else it.noticeOff + k.name
                                                    if (k == com.enwei.ledgerly.notify.NoticeKind.STOCK) it.copy(noticeOff = off, stockAlertsOn = checked) else it.copy(noticeOff = off)
                                                }
                                            },
                                        )
                                        if (k == com.enwei.ledgerly.notify.NoticeKind.RECORDED && on) {
                                            SettingsToggleRow(
                                                icon = Icons.Rounded.Notifications,
                                                title = strings.tr("每一筆都通知", "Notify every entry", "すべて通知"),
                                                subtitle = if (state.settings.notifyEveryTxn) strings.tr("每筆自動記帳都會通知", "Every auto-logged entry", "自動記録のたびに通知")
                                                else strings.tr("只通知待確認、沒有分類的交易", "Only entries that need a look", "確認が必要なものだけ"),
                                                checked = state.settings.notifyEveryTxn,
                                                onCheckedChange = { checked -> onUpdateSettings { it.copy(notifyEveryTxn = checked) } },
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                    SettingsNavRow(
                                        icon = Icons.Rounded.Vibration,
                                        title = strings.tr("聲音與震動", "Sound & vibration", "音とバイブ"),
                                        subtitle = strings.tr("在系統設定調整每種通知的提示方式", "Adjust each type in system settings", "システム設定で種類ごとに調整"),
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = strings.smartCategoryAssist,
                                    subtitle = strings.tr("自動歸類與每日財經彙整", "Smart classification & digest", "自動分類と毎日の市況まとめ"),
                                    checked = state.settings.aiEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(aiEnabled = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Group,
                                    title = strings.splitTitle,
                                    subtitle = strings.tr("好友分帳與往來借貸追蹤", "Friend splits & debt tracking", "友だちとの割り勘と貸し借り"),
                                    checked = state.settings.featureSplit,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(featureSplit = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                                    title = strings.navStocks,
                                    subtitle = strings.tr("台 / 美 / 日 / 韓報價與走勢", "TW / US / JP / KR quotes", "台湾／米国／日本／韓国の株価"),
                                    checked = state.settings.featureStocks,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(featureStocks = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Map,
                                    title = strings.tabMap,
                                    subtitle = strings.tr("統計消費足跡地圖分頁", "Location clusters in Statistics", "統計に支出マップを表示"),
                                    checked = state.settings.mapModule,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(mapModule = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Public,
                                    title = strings.tr("國外商店地圖", "Store maps abroad", "海外の店舗マップ"),
                                    subtitle = strings.tr("出國時下載，離線也能找到附近店名", "Find nearby shops offline when travelling", "旅行先でも近くの店を探せます"),
                                    onClick = { showStoreMaps = true },
                                )
                            }
                        }
                    }

                    // Data Backup & Restore (grouped cleanly under Ledger/Data, not Security)
                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                val driveBackupSubtitle = when {
                                    driveBusy -> strings.tr("正在同步 Google 雲端硬碟...", "Syncing Google Drive...", "Google ドライブと同期中...")
                                    driveState.error.isNotBlank() -> driveState.error
                                    driveState.last > 0L -> {
                                        val timeTxt = Instant.ofEpochMilli(driveState.last)
                                            .atZone(ZoneId.systemDefault())
                                            .format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))
                                        strings.tr("上次備份：$timeTxt", "Last backup: $timeTxt", "前回のバックアップ：$timeTxt")
                                    }
                                    state.cloudUser != null -> strings.tr("點擊立即加密備份至 Google 雲端硬碟", "Back up encrypted snapshot to Drive", "タップして Google ドライブに暗号化バックアップ")
                                    else -> strings.tr("登入 Google 帳號並自動備份", "Sign in with Google to back up", "Google にログインしてバックアップ")
                                }
                                SettingsNavRow(
                                    icon = Icons.Rounded.CloudDone,
                                    title = strings.tr("Google 雲端立即備份", "Back Up to Google Drive", "Google ドライブにバックアップ"),
                                    subtitle = driveBackupSubtitle,
                                    onClick = {
                                        if (!driveBusy) onDriveBackupNow()
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Sync,
                                    title = strings.tr("從 Google 雲端還原歷史備份", "Restore History from Google Drive", "Google ドライブから復元"),
                                    subtitle = if (state.cloudUser != null) {
                                        strings.tr("檢查並匯入雲端最新 .lgbak 備份", "Check & restore latest Drive backup", "最新の .lgbak バックアップを確認して復元")
                                    } else {
                                        strings.tr("先登入 Google 帳號後自動檢查還原", "Sign in with Google & restore history", "Google にログインして復元")
                                    },
                                    onClick = {
                                        if (!driveBusy) onDriveRestore()
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Backup,
                                    title = strings.tr("匯出 CSV（Excel 可開）", "Export CSV (Excel)", "CSV 書き出し"),
                                    subtitle = csvMessage ?: strings.tr("所有交易，給會計或自己分析", "All entries for spreadsheets", "全取引を表計算用に"),
                                    onClick = { csvLauncher.launch("ledgerly-${java.time.LocalDate.now()}.csv") },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Backup,
                                    title = strings.tr("檔案備份", "File Backup", "ファイルバックアップ"),
                                    subtitle = if (backupPwConfigured) {
                                        strings.tr("已設定密碼", "Password set", "パスワード設定済み")
                                    } else {
                                        strings.tr("匯出或還原本機備份", "Export or restore local backup", "端末内バックアップを書き出し・復元")
                                    },
                                    onClick = { showFileBackup = true },
                                )
                            }
                        }
                    }
                }

                // Tab 2: Security (Purely App Security & Screen Protection)
                else -> {
                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Fingerprint,
                                    title = strings.tr("生物辨識解鎖", "Biometric Unlock", "生体認証でロック解除"),
                                    subtitle = strings.tr("指紋或臉部驗證進入", "Fingerprint / Face unlock", "指紋または顔で解除"),
                                    checked = state.settings.biometric,
                                    onCheckedChange = { checked ->
                                        if (checked && activity != null && AppLockController.canUseBiometric(context)) {
                                            AppLockController.launchBiometricPrompt(
                                                activity = activity,
                                                title = strings.biometricLockTitle,
                                                subtitle = strings.biometricLockSub,
                                                onSuccess = {
                                                    haptics.confirm()
                                                    onUpdateSettings { it.copy(biometric = true) }
                                                },
                                                onError = {},
                                            )
                                        } else {
                                            onUpdateSettings { it.copy(biometric = checked) }
                                        }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Lock,
                                    title = strings.tr("PIN 密碼鎖", "PIN Passcode", "PIN ロック"),
                                    subtitle = if (state.settings.passcodeOn) (strings.tr("已啟用", "Enabled", "有効")) else (strings.tr("未啟用", "Disabled", "無効")),
                                    onClick = { showPinDialog = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Security,
                                    title = strings.tr("自動上鎖時間", "Auto-Lock Delay", "自動ロックまでの時間"),
                                    subtitle = when (state.settings.lockDelaySec) {
                                        0 -> strings.tr("立即上鎖", "Immediately", "すぐにロック")
                                        60 -> strings.tr("1 分鐘", "1 minute", "1 分")
                                        300 -> strings.tr("5 分鐘", "5 minutes", "5 分")
                                        else -> "${state.settings.lockDelaySec}s"
                                    },
                                    onClick = { showLockDelayDialog = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.PhonelinkLock,
                                    title = strings.tr("背景畫面保護", "Screen Shield", "画面の保護"),
                                    subtitle = strings.tr("防止切換程式時預覽與截圖", "Prevent recents preview & capture", "アプリ切替時のプレビューとスクショを防止"),
                                    checked = screenShieldEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(screenProtect = checked) }
                                    },
                                )
                            }
                        }
                    }
                }
            }
                }
                }
            }
            }

            } // end pull-to-close outer Box

            if (onClose != null) {
                com.enwei.ledgerly.ui.components.PullToCloseHint(
                    visible = isPullDragging && pullDragY > with(pullDensity) { 56.dp.toPx() },
                    past = pullCrossed,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 6.dp)
                        .zIndex(30f),
                )
                com.enwei.ledgerly.ui.components.PullToClose.ReportPagePull(pullDragY > 0f && !pullSlidingOut)
            }

            if (onClose == null) {
                BottomEdgeFadeScrim(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(2f),
                )
            }
        }
    }

    // File Backup Modal Sheet
    if (showFileBackup) {
        GlassModalSheet(
            onDismissRequest = { showFileBackup = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Backup,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.tr("檔案備份", "File Backup", "ファイルバックアップ"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.onSurface,
                    )
                }
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.Backup,
                            title = strings.tr("匯出加密備份 (.lgbak)", "Export Encrypted Backup", "暗号化バックアップを書き出す (.lgbak)"),
                            subtitle = strings.tr("完整本機加密帳務匯出", "Full local encrypted snapshot", "全データを暗号化して書き出し"),
                            onClick = {
                                showFileBackup = false
                                backupLauncher.launch("ledgerly-backup.lgbak")
                            },
                        )
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                        SettingsNavRow(
                            icon = Icons.Rounded.Restore,
                            title = strings.tr("還原備份檔案", "Restore Backup", "バックアップから復元"),
                            subtitle = strings.tr("匯入 .lgbak 並保留還原前快照", "Import .lgbak snapshot", ".lgbak を読み込み、復元前の状態も保存"),
                            onClick = {
                                showFileBackup = false
                                restoreLauncher.launch(arrayOf("*/*"))
                            },
                        )
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                        SettingsNavRow(
                            icon = Icons.Rounded.Password,
                            title = strings.tr("備份密碼", "Backup Password", "バックアップのパスワード"),
                            subtitle = if (backupPwConfigured) strings.tr("已設定", "Configured", "設定済み") else strings.tr("未設定", "Not set", "未設定"),
                            onClick = {
                                showFileBackup = false
                                showBackupPwDialog = true
                            },
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showFileBackup = false },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"), color = colors.onSurface)
                }
            }
        }
    }

    if (pendingRestoreUri != null) {
        var pwInput by remember { mutableStateOf("") }
        GlassModalSheet(
            onDismissRequest = { pendingRestoreUri = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.tr("輸入備份解密密碼", "Backup Password Required", "バックアップのパスワードを入力"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = strings.tr("這份 .lgbak 備份檔已加密，請輸入匯出時設定的密碼：", "Enter the password used to encrypt this backup:", "この .lgbak は暗号化されています。書き出し時のパスワードを入力してください："),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pwInput,
                    onValueChange = { pwInput = it },
                    label = { Text(strings.tr("備份密碼", "Password", "パスワード")) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = settingsTextFieldColors(accentPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!restoreError.isNullOrBlank()) {
                    Text(text = restoreError!!, style = MaterialTheme.typography.labelSmall, color = colors.error)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { pendingRestoreUri = null },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.dismiss, color = colors.onSurface)
                    }
                    Button(
                        enabled = pwInput.isNotEmpty(),
                        colors = settingsPrimaryButtonColors(accentPrimary, accentOnPrimary),
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        onClick = {
                            val target = pendingRestoreUri ?: return@Button
                            haptics.confirm()
                            onImportBackupUri(target, pwInput) { res ->
                                if (res.isSuccess) {
                                    pendingRestoreUri = null
                                } else {
                                    restoreError = res.exceptionOrNull()?.message ?: strings.tr("密碼錯誤或檔案損毀", "Invalid password or file", "パスワードが違うか、ファイルが壊れています")
                                }
                            }
                        },
                    ) {
                        Text(strings.tr("還原", "Restore", "復元"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (BuildConfig.SELF_UPDATE) updateInfo?.let { info ->
        GlassModalSheet(
            onDismissRequest = { if (updateProgress == null) updateInfo = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.14f),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.tr("發現新版本", "Update Available", "新しいバージョンがあります"),
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                                color = colors.onSurface,
                            )
                            Text(
                                text = strings.tr("v${BuildConfig.VERSION_NAME} → ${info.display}", "v${BuildConfig.VERSION_NAME} → ${info.display}", "v${BuildConfig.VERSION_NAME} → ${info.display}"),
                                style = MaterialTheme.typography.labelMedium.tabular,
                                color = accentPrimary,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        border = BorderStroke(0.8.dp, accentPrimary.copy(alpha = 0.40f)),
                    ) {
                        Text(
                            text = info.display,
                            style = MaterialTheme.typography.labelMedium.tabular,
                            fontWeight = FontWeight.SemiBold,
                            color = accentPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .sheetScroll()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val noteLines = remember(info.notes) {
                            info.notes.lines()
                                .map { it.trim().trimStart('-', '*', '•', '·', '・', ' ').trim() }
                                .filter { it.isNotBlank() && !it.startsWith("#") }
                        }
                        if (noteLines.isEmpty()) {
                            Text(
                                text = strings.tr("包含效能與穩定性修正。", "Includes performance and stability improvements.", "パフォーマンスと安定性を改善しました。"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        } else {
                            noteLines.forEach { line ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(accentPrimary),
                                    )
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }

                updateProgress?.let { p ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { p.coerceIn(0f, 1f) },
                            color = accentPrimary,
                            trackColor = glassPillTint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                        Text(
                            text = "${(p.coerceIn(0f, 1f) * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        enabled = updateProgress == null,
                        onClick = { updateInfo = null },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.dismiss, color = colors.onSurface)
                    }
                    Button(
                        enabled = updateProgress == null,
                        onClick = {
                            if (!Updater.canInstall(context)) {
                                Updater.openInstallPermission(context)
                            } else {
                                updateProgress = 0.02f
                                onDownloadAndInstallUpdate(
                                    info,
                                    { p -> updateProgress = p },
                                ) { res ->
                                    updateProgress = null
                                    updateInfo = null
                                    res.exceptionOrNull()?.let { e ->
                                        updateMessage = e.message ?: strings.tr("更新失敗", "Update failed", "更新に失敗しました")
                                    }
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = accentOnPrimary,
                        ),
                        modifier = Modifier.weight(1.4f),
                    ) {
                        Text(
                            text = if (Updater.canInstall(context)) {
                                strings.tr("下載並安裝", "Download & Install", "ダウンロードしてインストール")
                            } else {
                                strings.tr("授權安裝", "Allow Install", "インストールを許可")
                            },
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    updateMessage?.let { msg ->
        GlassModalSheet(
            onDismissRequest = { updateMessage = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.14f),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.tr("版本更新檢查", "Version Check", "バージョン確認"),
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                            color = colors.onSurface,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium.tabular,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
                Button(
                    onClick = { updateMessage = null },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentPrimary,
                        contentColor = accentOnPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.confirm, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Language Modal Sheet (10 common languages, decoupled from currency)
    if (showLanguageDialog) {
        GlassModalSheet(
            onDismissRequest = { showLanguageDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.selectLanguageTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = sheetListMaxHeight())
                        .sheetScroll(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SupportedLanguages.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { lang ->
                                val active = state.settings.language == lang.code
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        onUpdateSettings { it.copy(language = lang.code) }
                                        showLanguageDialog = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f) else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                                    border = BorderStroke(0.85.dp, if (active) SolidColor(accentPrimary.copy(alpha = 0.65f)) else glassEdgeBrush(ext.isDark)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        FitText(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (active) accentPrimary else colors.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = accentPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showLanguageDialog = false },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"), color = colors.onSurface)
                }
            }
        }
    }

    // Separate Currency Modal Sheet (12 currencies)
    if (showCurrencyDialog) {
        GlassModalSheet(
            onDismissRequest = { showCurrencyDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.tr("選擇顯示幣別", "Select Currency", "表示通貨を選択"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = sheetListMaxHeight())
                        .sheetScroll(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SupportedCurrencies.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { cur ->
                                val active = state.settings.baseCurrency.equals(cur.code, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        onUpdateSettings { it.copy(baseCurrency = cur.code) }
                                        showCurrencyDialog = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f) else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                                    border = BorderStroke(0.85.dp, if (active) SolidColor(accentPrimary.copy(alpha = 0.65f)) else glassEdgeBrush(ext.isDark)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        FitText(
                                            text = cur.label,
                                            style = MaterialTheme.typography.bodyMedium.tabular,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (active) accentPrimary else colors.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = accentPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showCurrencyDialog = false },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"), color = colors.onSurface)
                }
            }
        }
    }

    // Font Picker Modal Sheet (consistent bottom popup flow)
    if (showFontDialog) {
        val fontChoices = listOf(
            "system" to (strings.tr("系統預設", "System Default", "システム既定")),
            "noto_sans_tc" to (strings.tr("思源黑體", "Noto Sans", "Noto Sans")),
            "serif" to (strings.tr("思源宋體", "Noto Serif", "Noto Serif")),
            "wenkai" to (strings.tr("霞鶩文楷", "LXGW WenKai", "霞鶩文楷")),
        )
        GlassModalSheet(
            onDismissRequest = { showFontDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.tr("選擇介面字體", "Choose Font Style", "フォントを選択"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fontChoices.forEach { (key, label) ->
                        val normalizedCurrent = when (state.settings.fontStyle) {
                            "inter", "mono", "clean" -> "system"
                            else -> state.settings.fontStyle
                        }
                        val active = normalizedCurrent == key
                        Surface(
                            onClick = {
                                haptics.tap()
                                onUpdateSettings { it.copy(fontStyle = key) }
                                showFontDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f) else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(0.85.dp, if (active) SolidColor(accentPrimary.copy(alpha = 0.65f)) else glassEdgeBrush(ext.isDark)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) accentPrimary else colors.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accentPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showFontDialog = false },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"), color = colors.onSurface)
                }
            }
        }
    }

    // Default Account Modal Sheet
    if (showAccountDialog) {
        GlassModalSheet(
            onDismissRequest = { showAccountDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.defaultAccount,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = sheetListMaxHeight())
                        .sheetScroll(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.accounts.forEach { acc ->
                        val selected = acc.id == state.settings.defaultAccountId
                        Surface(
                            onClick = {
                                haptics.tap()
                                onUpdateSettings { it.copy(defaultAccountId = acc.id) }
                                showAccountDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f) else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(0.85.dp, if (selected) SolidColor(accentPrimary.copy(alpha = 0.65f)) else glassEdgeBrush(ext.isDark)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    acc.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accentPrimary else colors.onSurface,
                                )
                                Text(acc.category, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showAccountDialog = false },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"), color = colors.onSurface)
                }
            }
        }
    }

    // PIN Setup / Clear Bottom Sheet (2-step dot indicator + frosted numeric pad)
    if (showPinDialog) {
        var pinStep by remember { mutableIntStateOf(0) } // 0 = new PIN, 1 = confirm PIN
        var firstPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var mismatchMsg by remember { mutableStateOf(false) }
        val shakeX = remember { Animatable(0f) }
        val activePin = if (pinStep == 0) firstPin else confirmPin

        fun handleDigit(d: String) {
            mismatchMsg = false
            if (pinStep == 0) {
                if (firstPin.length < 6) firstPin += d
            } else {
                if (confirmPin.length < firstPin.length) {
                    val next = confirmPin + d
                    confirmPin = next
                    if (next.length == firstPin.length) {
                        if (next == firstPin) {
                            haptics.confirm()
                            AppLockController.resetFailures(context)
                            onUpdateSettings { it.copy(passcodeHash = hashPasscode(next)) }
                            showPinDialog = false
                        } else {
                            haptics.error()
                            mismatchMsg = true
                            confirmPin = ""
                            scope.launch {
                                for (dx in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) {
                                    shakeX.animateTo(dx, tween(42))
                                }
                            }
                        }
                    }
                }
            }
        }

        fun handleBackspace() {
            mismatchMsg = false
            if (pinStep == 0) {
                if (firstPin.isNotEmpty()) firstPin = firstPin.dropLast(1)
            } else {
                if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1)
            }
        }

        GlassModalSheet(
            onDismissRequest = { showPinDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.pinPasscodeTitle,
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                            color = colors.onSurface,
                        )
                    }
                    if (state.settings.passcodeOn) {
                        Surface(
                            shape = CircleShape,
                            color = colors.error.copy(alpha = if (ext.isDark) 0.18f else 0.12f),
                            border = BorderStroke(0.7.dp, colors.error.copy(alpha = 0.45f)),
                            modifier = Modifier.pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.WARNING,
                                onClick = {
                                    AppLockController.resetFailures(context)
                                    onUpdateSettings { it.copy(passcodeHash = "") }
                                    showPinDialog = false
                                },
                            ),
                        ) {
                            Text(
                                text = strings.tr("移除 PIN", "Remove PIN", "解除"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.error,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = if (ext.isDark) 0.08f else 0.56f),
                        ) {
                            Text(
                                text = strings.tr("未啟用", "Off", "オフ"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = pinStep to mismatchMsg,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "pin_step_prompt",
                ) { (step, mismatch) ->
                    Text(
                        text = when {
                            mismatch -> strings.tr("兩次輸入不一致，請再試一次", "PINs don't match, try again", "一致しません。もう一度入力してください")
                            step == 0 -> strings.tr("輸入 4–6 位新密碼", "Enter 4–6 digit PIN", "4〜6 桁の新しい PIN")
                            else -> strings.tr("再次輸入以確認", "Re-enter to confirm", "確認のため再入力")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (mismatch) colors.error else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Dot indicator row (symmetric vertical spacing above and below)
                val dotCount = if (pinStep == 0) 6 else firstPin.length.coerceIn(4, 6)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeX.value.roundToInt(), 0) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(dotCount) { idx ->
                        val filled = idx < activePin.length
                        Box(
                            modifier = Modifier
                                .size(if (filled) 13.dp else 11.dp)
                                .clip(CircleShape)
                                .background(if (filled) accentPrimary else Color.Transparent)
                                .border(
                                    width = 1.4.dp,
                                    color = if (filled) accentPrimary else colors.outline.copy(alpha = 0.48f),
                                    shape = CircleShape,
                                ),
                        )
                    }
                }

                // Compact 3×4 frosted glass numeric pad
                val keyBg = Color.White.copy(alpha = if (ext.isDark) 0.08f else 0.62f)
                val keyBorder = glassEdgeBrush(ext.isDark)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                    ).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { d ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .pressableScale(
                                            pressedScale = 0.94f,
                                            shape = RoundedCornerShape(14.dp),
                                            haptic = HapticStyle.KEY_TICK,
                                            onClick = { handleDigit(d) },
                                        )
                                        .background(keyBg, RoundedCornerShape(14.dp))
                                        .border(0.7.dp, keyBorder, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = d,
                                        style = MaterialTheme.typography.titleLarge.tabular,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressableScale(
                                    pressedScale = 0.94f,
                                    shape = RoundedCornerShape(14.dp),
                                    haptic = HapticStyle.TAP,
                                    onClick = {
                                        mismatchMsg = false
                                        if (pinStep == 0) firstPin = "" else confirmPin = ""
                                    },
                                )
                                .background(keyBg.copy(alpha = keyBg.alpha * 0.65f), RoundedCornerShape(14.dp))
                                .border(0.7.dp, keyBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.tr("清空", "Clear", "消去"),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressableScale(
                                    pressedScale = 0.94f,
                                    shape = RoundedCornerShape(14.dp),
                                    haptic = HapticStyle.KEY_TICK,
                                    onClick = { handleDigit("0") },
                                )
                                .background(keyBg, RoundedCornerShape(14.dp))
                                .border(0.7.dp, keyBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "0",
                                style = MaterialTheme.typography.titleLarge.tabular,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressableScale(
                                    pressedScale = 0.94f,
                                    shape = RoundedCornerShape(14.dp),
                                    haptic = HapticStyle.KEY_TICK,
                                    onClick = { handleBackspace() },
                                )
                                .background(keyBg.copy(alpha = keyBg.alpha * 0.65f), RoundedCornerShape(14.dp))
                                .border(0.7.dp, keyBorder, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = strings.tr("刪除", "Backspace", "削除"),
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (pinStep == 0) {
                                showPinDialog = false
                            } else {
                                mismatchMsg = false
                                pinStep = 0
                                confirmPin = ""
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(
                            text = if (pinStep == 0) strings.dismiss else strings.tr("上一步", "Back", "戻る"),
                            color = colors.onSurface,
                        )
                    }
                    Button(
                        enabled = if (pinStep == 0) firstPin.length >= 4 else (confirmPin == firstPin && firstPin.length >= 4),
                        colors = settingsPrimaryButtonColors(accentPrimary, accentOnPrimary),
                        onClick = {
                            if (pinStep == 0) {
                                haptics.tap()
                                pinStep = 1
                                confirmPin = ""
                                mismatchMsg = false
                            } else {
                                haptics.confirm()
                                AppLockController.resetFailures(context)
                                onUpdateSettings { it.copy(passcodeHash = hashPasscode(confirmPin)) }
                                showPinDialog = false
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(
                            text = if (pinStep == 0) strings.tr("下一步", "Next", "次へ") else strings.tr("完成", "Done", "完了"),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    // Backup Password Bottom Sheet
    if (showBackupPwDialog) {
        var pwInput by remember { mutableStateOf(BackupPassword.get()?.concatToString().orEmpty()) }
        GlassModalSheet(
            onDismissRequest = { showBackupPwDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Password,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.backupPasswordTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = strings.tr("留空即取消備份密碼", "Leave blank to clear password", "空欄でパスワードを解除"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = pwInput,
                    onValueChange = { pwInput = it },
                    label = { Text(strings.tr("備份密碼", "Backup password", "バックアップパスワード")) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = settingsTextFieldColors(accentPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showBackupPwDialog = false },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.dismiss, color = colors.onSurface)
                    }
                    Button(
                        colors = settingsPrimaryButtonColors(accentPrimary, accentOnPrimary),
                        onClick = {
                            haptics.confirm()
                            BackupPassword.set(pwInput.trim().takeIf { it.isNotEmpty() })
                            backupPwConfigured = BackupPassword.isSet()
                            showBackupPwDialog = false
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Active Trip / Project Tag Bottom Sheet
    if (showTripSheet) {
        com.enwei.ledgerly.ui.components.TripTagModalSheet(
            currentTag = state.settings.activeTripTag,
            currentEndIso = state.settings.activeTripEndIso,
            onSave = { clean, endIso ->
                onUpdateSettings { it.copy(activeTripTag = clean, activeTripEndIso = endIso) }
                showTripSheet = false
            },
            onClear = {
                onUpdateSettings { it.copy(activeTripTag = "", activeTripEndIso = "") }
                showTripSheet = false
            },
            onDismiss = { showTripSheet = false },
        )
    }

    // Accounts Management Frosted Sheet (Shared with QuickAdd: Default badge only + Drag Reorder)
    if (showAccountsManager) {
        AccountsManagerModal(
            state = state,
            onDismiss = { showAccountsManager = false },
            onAddAccountFull = onAddAccountFull,
            onUpdateAccount = onUpdateAccount,
            onDeleteAccount = onDeleteAccount,
            onReorderAccounts = onReorderAccounts,
            onSetDefaultAccount = { id -> onUpdateSettings { it.copy(defaultAccountId = id) } },
        )
    }

    // Categories Management Frosted Sheet (Reorder, Add Main/Sub, Confirm & Multi-Select Delete)
    if (showRecurring) {
        com.enwei.ledgerly.ui.components.RecurringSheet(
            accounts = state.accounts, categories = state.categories, onDismiss = { showRecurring = false },
        )
    }
    if (showCategoriesManager) {
        CategoryManagerModal(
            state = state,
            initialIsIncome = false,
            onDismiss = { showCategoriesManager = false },
            onAddCategory = onAddCategory,
            onReorderCategories = onReorderCategories,
            onDeleteCategories = onDeleteCategories,
        )
    }
    if (showSplitManager) {
        SplitManagerModal(
            friends = state.friends,
            onAddFriend = onAddSplitFriend,
            onRenameFriend = onRenameSplitFriend,
            onDeleteFriend = onDeleteSplitFriend,
            onOpenCloudFriends = {
                showSplitManager = false
                onOpenSplit()
            },
            cloudFriends = state.cloudFriends,
            onUseCloudFriend = onUseCloudFriend,
            onLinkCloudFriend = onLinkCloudFriend,
            onDismiss = { showSplitManager = false },
        )
    }

    // Custom Merchants & Locations Frosted Sheet (for small local shops missing from OSM / Google Places)
    if (showMerchantsManager) {
        var shopName by remember { mutableStateOf("") }
        var pinRefreshTick by remember { mutableIntStateOf(0) }
        // 在地圖上調整店家位置：拖動地圖讓中間的圖釘對準，按「儲存位置」
        var mapEditing by remember { mutableStateOf<Triple<String, Double, Double>?>(null) }
        mapEditing?.let { (pinName, lat0, lon0) ->
            var center by remember(pinName) { mutableStateOf(lat0 to lon0) }
            var showPinHelp by remember(pinName) { mutableStateOf(false) }
            val parentDensity = LocalDensity.current
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { mapEditing = null },
                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            ) {
                androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides parentDensity) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = com.enwei.ledgerly.ui.components.themedPanel(1f, 1f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pinName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    showPinHelp = !showPinHelp
                                },
                                shape = CircleShape,
                                color = if (showPinHelp) accentPrimary.copy(alpha = 0.16f) else colors.surfaceContainerHigh,
                                border = BorderStroke(0.6.dp, colors.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Rounded.HelpOutline,
                                        contentDescription = strings.tr("操作教學", "Help", "ヘルプ"),
                                        tint = if (showPinHelp) accentPrimary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(18.dp))) {
                            com.enwei.ledgerly.ui.components.LedgerlyTileMap(
                                pins = emptyList(),
                                dark = ext.isDark,
                                fallbackCenter = lat0 to lon0,
                                fallbackZoom = 17.0,
                                showControls = false,
                                twoFingerTransformOnly = true,
                                onTapLocation = { la, lo ->
                                    haptics.tap()
                                    showPinHelp = false
                                    center = la to lo
                                },
                                marker = center,
                                markerColor = accentPrimary,
                                modifier = Modifier.fillMaxSize(),
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showPinHelp,
                                enter = androidx.compose.animation.fadeIn(tween(150)),
                                exit = androidx.compose.animation.fadeOut(tween(120)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .widthIn(max = 236.dp),
                            ) {
                                Surface(
                                    onClick = { showPinHelp = false },
                                    shape = RoundedCornerShape(14.dp),
                                    color = com.enwei.ledgerly.ui.components.themedPanel(0.92f, 0.94f),
                                    border = BorderStroke(0.6.dp, accentPrimary.copy(alpha = 0.45f)),
                                    shadowElevation = 4.dp,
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
                        Text("%.5f, %.5f".format(center.first, center.second), style = MaterialTheme.typography.labelSmall.tabular, color = colors.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { mapEditing = null }, shape = CircleShape,
                                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) { Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface) }
                            androidx.compose.material3.Button(
                                onClick = {
                                    PlaceHints.setMerchantPin(pinName, center.first, center.second, strings.tr("自訂", "Custom", "カスタム"))
                                    pinRefreshTick++
                                    mapEditing = null
                                },
                                shape = CircleShape,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = accentPrimary, contentColor = accentOnPrimary),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) { Text(strings.tr("儲存位置", "Save spot", "保存"), fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
                }
            }
        }
        val savedPins = remember(pinRefreshTick) { PlaceHints.merchantPins().toList() }
        val pinVisits = remember(state.transactions) { state.transactions.groupingBy { it.merchantLocation.trim() }.eachCount() }
        GlassModalSheet(onDismissRequest = { showMerchantsManager = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .sheetScroll()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = strings.tr("自訂商家與地點", "Custom Shops & Places", "店と場所の登録"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                    color = colors.onSurface,
                )
                Text(
                    text = strings.tr("在地圖搜尋找不到的小店，可用目前 GPS 座標直接建立", "Pin small local shops using current GPS coordinates", "地図で見つからない店は、現在地の GPS で登録できます"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh.copy(alpha = 0.72f))
                            .border(0.6.dp, Color.White.copy(alpha = glassBorderAlpha * 0.6f), CircleShape)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (shopName.isEmpty()) {
                            Text(
                                text = strings.tr("輸入商家名稱（如：巷口麵攤）", "Shop name…", "店名を入力（例：近所のラーメン屋）"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                            )
                        }
                        BasicTextField(
                            value = shopName,
                            onValueChange = { shopName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(accentPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary,
                        modifier = Modifier
                            .height(42.dp)
                            .pressableScale(
                                pressedScale = 0.94f,
                                shape = CircleShape,
                                haptic = HapticStyle.CONFIRM,
                                onClick = {
                                    val clean = shopName.trim()
                                    if (clean.isNotEmpty()) {
                                        @SuppressLint("MissingPermission")
                                        val lm = context.getSystemService(LocationManager::class.java)
                                        val gps = if (PlaceHints.hasPermission(context)) {
                                            listOf("fused", LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                                                .mapNotNull { p -> runCatching { lm?.getLastKnownLocation(p) }.getOrNull() }
                                                .maxByOrNull { it.time }
                                                ?.let { it.latitude to it.longitude }
                                        } else null
                                        val fallback = PlaceHints.samples(context).lastOrNull()?.let { it.lat to it.lon }
                                            ?: (25.0330 to 121.5654)
                                        val (la, lo) = gps ?: fallback
                                        PlaceHints.setMerchantPin(clean, la, lo, strings.tr("自訂", "Custom", "カスタム"))
                                        shopName = ""
                                        pinRefreshTick++
                                    }
                                },
                            ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = accentOnPrimary, modifier = Modifier.size(16.dp))
                            Text(strings.tr("釘選", "Pin", "ピン留め"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accentOnPrimary)
                        }
                    }
                }
                if (savedPins.isNotEmpty()) Text(
                    strings.tr("點店家可以在地圖上調整位置", "Tap a shop to fix its spot on the map", "タップで地図上の位置を調整"),
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
                )
                savedPins.forEach { (name, coords) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerLow.copy(alpha = 0.65f))
                            .clickable { haptics.tap(); mapEditing = Triple(name, coords.first, coords.second) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                            Text(
                                // 經緯度看不出是哪裡，改說在這裡記過幾筆
                                text = (pinVisits[name] ?: 0).let { n ->
                                    if (n > 0) strings.tr("記過 $n 筆", "$n entries", "$n 件の記録") else strings.tr("還沒有交易", "No entries yet", "記録なし")
                                },
                                style = MaterialTheme.typography.labelSmall.tabular,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        var askDelete by remember(name) { mutableStateOf(false) }
                        if (askDelete) com.enwei.ledgerly.ui.components.ConfirmDeleteDialog(
                            title = strings.tr("刪除「$name」？", "Delete \"$name\"?", "「$name」を削除しますか？"),
                            message = strings.tr("之後在這附近記帳時，就不會自動帶入這間店。", "This shop won't be suggested nearby any more.", "この店は候補に出なくなります。"),
                            onConfirm = { PlaceHints.clearMerchantPin(name); pinRefreshTick++ },
                            onDismiss = { askDelete = false },
                        )
                        IconButton(
                            onClick = {
                                haptics.tap()
                                askDelete = true
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = strings.tr("刪除", "Delete", "削除"),
                                tint = colors.error,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Auto-Lock Delay Modal Sheet
    if (showLockDelayDialog) {
        GlassModalSheet(
            onDismissRequest = { showLockDelayDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentPrimary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.autoLockDelayTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.onSurface,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to (strings.tr("立即上鎖", "Immediately", "すぐにロック")),
                        60 to (strings.tr("離開 1 分鐘後", "After 1 minute", "1 分後")),
                        300 to (strings.tr("離開 5 分鐘後", "After 5 minutes", "5 分後")),
                    ).forEach { (sec, label) ->
                        val selected = state.settings.lockDelaySec == sec
                        Surface(
                            onClick = {
                                haptics.tap()
                                onUpdateSettings { it.copy(lockDelaySec = sec) }
                                showLockDelayDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.13f) else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(0.85.dp, if (selected) SolidColor(accentPrimary.copy(alpha = 0.65f)) else glassEdgeBrush(ext.isDark)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accentPrimary else colors.onSurface,
                                )
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showLockDelayDialog = false },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"), color = colors.onSurface)
                }
            }
        }
    }
}

@Composable
private fun settingsTextFieldColors(accentPrimary: Color) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = accentPrimary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
    focusedLabelColor = accentPrimary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = accentPrimary,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedContainerColor = Color.White.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.06f else 0.56f),
    unfocusedContainerColor = Color.White.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.04f else 0.42f),
    errorBorderColor = MaterialTheme.colorScheme.error,
    errorLabelColor = MaterialTheme.colorScheme.error,
    errorCursorColor = MaterialTheme.colorScheme.error,
)

@Composable
private fun settingsPrimaryButtonColors(
    accentPrimary: Color,
    accentOnPrimary: Color,
) = ButtonDefaults.buttonColors(
    containerColor = accentPrimary,
    contentColor = accentOnPrimary,
    disabledContainerColor = accentPrimary.copy(alpha = if (LedgerlyTheme.colors.isDark) 0.24f else 0.28f),
    disabledContentColor = accentOnPrimary.copy(alpha = 0.55f),
)

@Composable
private fun ThemeModePreviewCard(
    title: String,
    previewMode: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    val cardScale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.985f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "theme_preview_scale_$previewMode",
    )
    FrostedGlassCard(
        shape = RoundedCornerShape(20.dp),
        tint = if (selected) {
            if (ext.isDark) accent.copy(alpha = 0.12f) else accent.copy(alpha = 0.09f)
        } else {
            colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.68f else 0.86f)
        },
        borderOverride = if (selected) {
            BorderStroke(
                1.05.dp,
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.72f), accent.copy(alpha = 0.26f)),
                ),
            )
        } else {
            null
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .pressableScale(
                pressedScale = 0.96f,
                shape = RoundedCornerShape(20.dp),
                haptic = HapticStyle.TOGGLE,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Miniature wireframe UI preview: Split half-light / half-dark for Follow System (0)
            if (previewMode == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFFF5F8F4))
                            .padding(5.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 20.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(ext.brandForest),
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 24.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD1DDD2)),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFF1A2620))
                            .padding(5.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 20.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent),
                        )
                    }
                }
            } else {
                val previewDark = previewMode == 2
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (previewDark) Color(0xFF1A2620) else Color(0xFFF5F8F4))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 30.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (previewDark) accent else ext.brandForest),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 34.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(if (previewDark) Color(0xFF36453E) else Color(0xFFD1DDD2)),
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (previewDark) accent else ext.brandForest),
                        )
                    }
                }
            }
            ParticleMorphText(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HandModePreviewCard(
    title: String,
    subtitle: String,
    leftHand: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    FrostedGlassCard(
        shape = RoundedCornerShape(20.dp),
        tint = if (selected) {
            if (ext.isDark) accent.copy(alpha = 0.12f) else accent.copy(alpha = 0.09f)
        } else {
            colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.68f else 0.86f)
        },
        borderOverride = if (selected) {
            BorderStroke(
                1.05.dp,
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.72f), accent.copy(alpha = 0.26f)),
                ),
            )
        } else {
            null
        },
        modifier = modifier
            .pressableScale(
                pressedScale = 0.96f,
                shape = RoundedCornerShape(20.dp),
                haptic = HapticStyle.TOGGLE,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Stitch miniature phone frame showing lime + FAB anchored right vs left
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    // 小手機外框要和卡片底色分得開：淡淡的反色底＋細框
                    .background(colors.onSurface.copy(alpha = if (ext.isDark) 0.10f else 0.06f))
                    .border(1.dp, colors.onSurface.copy(alpha = if (ext.isDark) 0.28f else 0.22f), RoundedCornerShape(9.dp))
                    .padding(4.dp),
                contentAlignment = if (leftHand) Alignment.BottomStart else Alignment.BottomEnd,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (ext.isDark) ext.brandLime else ext.brandForest),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                ParticleMorphText(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FitText(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** 權限列：左邊圖示和說明，右邊未授權時是「開啟權限」按鈕、已授權時是「已開啟」狀態 */
@Composable
private fun SettingsPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
    actionLabel: String = LedgerlyStringsCurrent.tr("開啟權限", "Allow", "許可する"),
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else ext.brandForest
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerHigh.copy(alpha = 0.72f),
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp)) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            ParticleMorphText(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 2)
        }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (granted) Color.Transparent else accent.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
            border = BorderStroke(0.6.dp, if (granted) colors.onSurface.copy(alpha = 0.18f) else accent.copy(alpha = 0.45f)),
        ) {
            Text(
                if (granted) LedgerlyStringsCurrent.tr("已開啟", "On", "オン") else actionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (granted) colors.onSurfaceVariant else accent,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val haptics = LocalLedgerlyHaptics.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.toggle()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerHigh.copy(alpha = 0.72f),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                }
            }
            Column(
                modifier = Modifier.padding(end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                ParticleMorphText(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = { next ->
                haptics.toggle()
                onCheckedChange(next)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (ext.isDark) ext.brandForest else Color.White,
                checkedTrackColor = if (ext.isDark) ext.brandLime else ext.brandForest,
            ),
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(14.dp),
                haptic = HapticStyle.LIGHT_IMPACT,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (ext.isDark) Color.White.copy(alpha = 0.08f) else colors.surfaceContainerHigh.copy(alpha = 0.72f),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
                }
            }
            Column(
                modifier = Modifier.padding(end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                ParticleMorphText(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
        )
    }
}

private fun noticeIcon(k: com.enwei.ledgerly.notify.NoticeKind): ImageVector = when (k) {
    com.enwei.ledgerly.notify.NoticeKind.RECORDED -> Icons.Rounded.EditNote
    com.enwei.ledgerly.notify.NoticeKind.BUDGET -> Icons.Rounded.Speed
    com.enwei.ledgerly.notify.NoticeKind.SHARED -> Icons.Rounded.Group
    com.enwei.ledgerly.notify.NoticeKind.BILLS -> Icons.Rounded.CreditCard
    com.enwei.ledgerly.notify.NoticeKind.STOCK -> Icons.AutoMirrored.Rounded.ShowChart
    com.enwei.ledgerly.notify.NoticeKind.REPORT -> Icons.Rounded.AutoAwesome
    com.enwei.ledgerly.notify.NoticeKind.BACKUP -> Icons.Rounded.Backup
    com.enwei.ledgerly.notify.NoticeKind.UPDATE -> Icons.Rounded.SystemUpdate
    else -> Icons.Rounded.NotificationsActive
}
