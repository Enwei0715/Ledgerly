package com.enwei.ledgerly.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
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
import com.enwei.ledgerly.ui.components.GlassAlertDialog
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.GlassSegmentedControl
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SlimIconCircle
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

@OptIn(ExperimentalMaterial3Api::class)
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
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val scope = rememberCoroutineScope()
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    var selectedTab by remember { mutableIntStateOf(0) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupPwDialog by remember { mutableStateOf(false) }
    var showAiVaultDialog by remember { mutableStateOf(false) }
    var showMapKeysDialog by remember { mutableStateOf(false) }
    var showLockDelayDialog by remember { mutableStateOf(false) }
    var showAdbUnlockDialog by remember { mutableStateOf(false) }
    var showAccountsManager by remember { mutableStateOf(false) }
    var showCategoriesManager by remember { mutableStateOf(false) }
    var showMerchantsManager by remember { mutableStateOf(false) }
    var mapboxTestMsg by remember { mutableStateOf<String?>(null) }
    var gplacesTestMsg by remember { mutableStateOf<String?>(null) }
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
    LaunchedEffect(Unit) {
        onCheckUpdate { res ->
            res.onSuccess { info ->
                if (info != null) availableUpdate = info
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants.values.any { it } || PlaceHints.hasPermission(context)
        if (granted) {
            onUpdateSettings { it.copy(locationHints = true) }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) onExportBackupUri(uri)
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
                        updateMessage = err.message ?: if (isZh) "還原失敗" else "Restore failed"
                    }
                }
            }
        }
    }

    val securityActive = AppLockController.isLockEnabled(state.settings)
    val screenShieldEnabled = state.settings.screenProtect ?: securityActive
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

    LiquidGlassBackdrop(modifier = modifier.fillMaxSize()) { backdropMod ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropMod)
                    .ambientGlassCanvas(isDark),
            )
            val hPad = adaptiveHorizontalPadding(maxWidth)
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(top = topSafe),
            ) {
                // Screen 1 Proportion Header (matches Home exact height & Hero Y offset)
                val headerStatus = when {
                    state.isSyncing -> if (isZh) "同步中" else "Syncing"
                    state.cloudUser != null || state.newsData.lastSyncMs > 0L -> if (isZh) "已同步" else "Synced"
                    else -> if (isZh) "本地" else "Local"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = 8.dp),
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
                                                    updateMessage = if (isZh) "目前已是最新版本 v${BuildConfig.VERSION_NAME}" else "Up to date (v${BuildConfig.VERSION_NAME})"
                                                }
                                            },
                                            onFailure = { e ->
                                                updateMessage = e.message ?: if (isZh) "檢查更新失敗" else "Update check failed"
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
                                    updateChecking -> if (isZh) "檢查中…" else "Checking…"
                                    availableUpdate != null -> "v${BuildConfig.VERSION_NAME}  ${if (isZh) "可更新" else "Update"}"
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
                var expandedHeroHeightPx by remember { mutableIntStateOf(0) }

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

                val settingsNestedScroll = remember(listState, maxCollapsePx) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            val dy = available.y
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
                            return Offset.Zero
                        }

                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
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
                val syncTimeText = remember(state.newsData.lastSyncMs) {
                    if (state.newsData.lastSyncMs > 0L) {
                        Instant.ofEpochMilli(state.newsData.lastSyncMs)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("HH:mm"))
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
                                    val layoutH = if (expandedHeroHeightPx > 0) heroClipH else p.height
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
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                                        Text(
                                                            text = cloudUser?.name?.ifBlank {
                                                                cloudUser.email.substringBefore("@")
                                                            } ?: if (isZh) "Google 帳號" else "Google Account",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = colors.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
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
                                                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha)),
                                                                modifier = Modifier.pressableScale(
                                                                    pressedScale = 0.94f,
                                                                    shape = CircleShape,
                                                                    haptic = HapticStyle.NONE,
                                                                    onClick = onCloudSignOut,
                                                                ),
                                                            ) {
                                                                Text(
                                                                    text = if (isZh) "登出" else "Sign Out",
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
                                                                    text = if (isZh) "登入" else "Sign In",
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
                                                                border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha)),
                                                                modifier = Modifier.pressableScale(
                                                                    pressedScale = 0.94f,
                                                                    shape = CircleShape,
                                                                    haptic = HapticStyle.NONE,
                                                                    onClick = onSyncNews,
                                                                ),
                                                            ) {
                                                                Text(
                                                                    text = if (isZh) "同步" else "Sync",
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
                                                Text(
                                                    text = cloudUser?.email ?: if (isZh) {
                                                        "登入以啟用雲端還原與分帳"
                                                    } else {
                                                        "Sign in for cloud restore & splits"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.25f else 0.35f),
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .pressableScale(
                                                        pressedScale = 0.97f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.NONE,
                                                        onClick = onSyncNews,
                                                    )
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = if (syncTimeText != null && !state.isSyncing) Icons.Rounded.CloudDone else Icons.Rounded.Sync,
                                                    contentDescription = null,
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = when {
                                                        state.isSyncing -> if (isZh) "同步中…" else "Syncing…"
                                                        syncTimeText != null -> if (isZh) "已同步 $syncTimeText" else "Synced $syncTimeText"
                                                        else -> if (isZh) "同步伺服器" else "Sync server"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (cloudUser != null) {
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            onDriveBackupNow()
                                                        },
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = glassBorderAlpha)),
                                                    ) {
                                                        Text(
                                                            text = if (driveBusy) (if (isZh) "處理中..." else "Busy...") else (if (isZh) "雲端備份" else "Backup"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurface,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        )
                                                    }
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            onDriveRestore()
                                                        },
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = glassBorderAlpha)),
                                                    ) {
                                                        Text(
                                                            text = if (isZh) "雲端還原" else "Restore",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurface,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        )
                                                    }
                                                }
                                                if (state.settings.featureSplit) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = glassPillTint,
                                                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = glassBorderAlpha)),
                                                        modifier = Modifier.pressableScale(
                                                            pressedScale = 0.94f,
                                                            shape = CircleShape,
                                                            haptic = HapticStyle.NONE,
                                                            onClick = onOpenSplit,
                                                        ),
                                                    ) {
                                                        Text(
                                                            text = strings.friends,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = accentPrimary,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentPrimary,
                                                    modifier = Modifier.pressableScale(
                                                        pressedScale = 0.94f,
                                                        shape = CircleShape,
                                                        haptic = HapticStyle.NONE,
                                                        onClick = { backupLauncher.launch("ledgerly-backup.lgbak") },
                                                    ),
                                                ) {
                                                    Text(
                                                        text = strings.backup,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentOnPrimary,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                    )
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
                                    Icon(
                                        imageVector = if (cloudUser != null) Icons.Rounded.CloudDone else Icons.Rounded.Cloud,
                                        contentDescription = null,
                                        tint = accentPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = cloudUser?.name?.ifBlank { cloudUser.email.substringBefore("@") }
                                            ?: if (isZh) "尚未登入 Google 帳號" else "Not signed in",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (syncTimeText != null) {
                                        Text(
                                            text = syncTimeText,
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
                                                text = if (isZh) "雲端備份" else "Backup",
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
                                                text = if (isZh) "登入" else "Sign In",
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

                // Pinned 4 Tabs anchored below the account card
                val tabs = if (isZh) {
                    listOf("一般", "記帳", "連線", "安全")
                } else {
                    listOf("General", "Ledger", "Connect", "Security")
                }
                GlassSegmentedControl(
                    options = tabs,
                    selectedIndex = selectedTab,
                    onSelect = {
                        haptics.toggle()
                        selectedTab = it
                    },
                    modifier = Modifier.padding(horizontal = hPad, vertical = 4.dp),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(settingsNestedScroll)
                        .verticalScrollbar(listState)
                        .verticalEdgeFeather(
                            topFade = if (listState.canScrollBackward) 16.dp else 0.dp,
                            bottomFade = 0.dp,
                            fadeTop = listState.canScrollBackward,
                            fadeBottom = false,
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
                                title = if (isZh) "跟隨系統" else "System",
                                previewMode = 0,
                                selected = state.settings.themeMode !in listOf(1, 2),
                                onClick = { onUpdateSettings { it.copy(themeMode = 0) } },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeModePreviewCard(
                                title = strings.lightMode,
                                previewMode = 1,
                                selected = state.settings.themeMode == 1,
                                onClick = { onToggleThemeDark(false) },
                                modifier = Modifier.weight(1f),
                            )
                            ThemeModePreviewCard(
                                title = strings.darkMode,
                                previewMode = 2,
                                selected = state.settings.themeMode == 2,
                                onClick = { onToggleThemeDark(true) },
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
                                Text(
                                    text = if (isZh) "主題色調" else "Theme Color",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onSurface,
                                )
                                ThemePaletteGrid(
                                    selected = LedgerlyThemePalette.fromKey(state.settings.themePreset),
                                    onSelect = { chosen ->
                                        onUpdateSettings { it.copy(themePreset = chosen.key) }
                                    },
                                )
                            }
                        }
                    }

                    item {
                        val currentLangName = SupportedLanguages.firstOrNull { it.code == state.settings.language }?.nativeName ?: "繁體中文"
                        val currentCurrencyLabel = SupportedCurrencies.firstOrNull { it.code == state.settings.baseCurrency.uppercase() }?.label ?: "TWD (NT$)"
                        val currentFontLabel = when (state.settings.fontStyle) {
                            "noto_sans_tc" -> if (isZh) "思源黑體" else "Noto Sans"
                            "inter", "clean", "mono" -> if (isZh) "俐落無襯線" else "Clean Sans"
                            "serif" -> if (isZh) "襯線體" else "Serif"
                            else -> if (isZh) "系統預設" else "System Default"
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
                                        Text(
                                            text = if (isZh) "介面縮放" else "UI Scale",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    run {
                                        val scaleSteps = listOf(
                                            0.92f to (if (isZh) "緊湊" else "S"),
                                            1.0f to (if (isZh) "標準" else "M"),
                                            1.08f to (if (isZh) "放大" else "L"),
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
                                                    Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.60f),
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
                                                                    onUpdateSettings { it.copy(uiScale = scaleVal) }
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
                                    title = if (isZh) "介面字體" else "Font Style",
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
                                    title = if (isZh) "顯示幣別" else "Currency",
                                    subtitle = currentCurrencyLabel,
                                    onClick = { showCurrencyDialog = true },
                                )
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    title = strings.privacyMask,
                                    checked = state.settings.privacyMask,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(privacyMask = checked) }
                                    },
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
                                    title = strings.replayOnboarding,
                                    onClick = onReplayOnboarding,
                                )
                                HorizontalDivider(thickness = 0.75.dp, color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.40f else 0.50f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = if (isZh) "功能導覽" else "Feature Guide",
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
                                    Column {
                                        Text(
                                            text = strings.monthlyCap,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = strings.cycleStartsFirst,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.72f else 0.90f),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.58f)),
                                            modifier = Modifier
                                                .size(32.dp)
                                                .pressableScale(
                                                    pressedScale = 0.88f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.KEY_TICK,
                                                    onClick = {
                                                        val nextCap = (cap - 5000).coerceAtLeast(5000)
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
                                        Text(
                                            text = strings.money(cap.toDouble()),
                                            style = MaterialTheme.typography.titleSmall.tabular,
                                            color = colors.onSurface,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.surfaceContainerHigh.copy(alpha = if (ext.isDark) 0.72f else 0.90f),
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.58f)),
                                            modifier = Modifier
                                                .size(32.dp)
                                                .pressableScale(
                                                    pressedScale = 0.88f,
                                                    shape = CircleShape,
                                                    haptic = HapticStyle.KEY_TICK,
                                                    onClick = {
                                                        val nextCap = (cap + 5000).coerceAtMost(500_000)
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
                                                border = if (active) null else BorderStroke(0.6.dp, Color.White.copy(alpha = if (ext.isDark) 0.12f else 0.55f)),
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
                                    title = if (isZh) "帳戶管理" else "Manage Accounts",
                                    subtitle = if (isZh) "${state.accounts.count { !it.raw.archived }} 個帳戶・預設 ${state.defaultAccountName}" else "${state.accounts.count { !it.raw.archived }} accounts・Default ${state.defaultAccountName}",
                                    onClick = { showAccountsManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Category,
                                    title = if (isZh) "類別管理" else "Manage Categories",
                                    subtitle = if (isZh) "${state.categories.size} 個自訂分類" else "${state.categories.size} categories",
                                    onClick = { showCategoriesManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Storefront,
                                    title = if (isZh) "自訂商家與地點" else "Custom Shops & Places",
                                    subtitle = if (isZh) "$pinCount 筆手動標記店家" else "$pinCount saved pins",
                                    onClick = { showMerchantsManager = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Refresh,
                                    title = strings.budgetRollover,
                                    subtitle = if (isZh) "結餘自動累計至下月預算" else "Carry unused budget forward",
                                    checked = state.settings.budgetRollover,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(budgetRollover = checked) }
                                    },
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
                                    driveBusy -> if (isZh) "正在同步 Google 雲端硬碟..." else "Syncing Google Drive..."
                                    driveState.error.isNotBlank() -> driveState.error
                                    driveState.last > 0L -> {
                                        val timeTxt = Instant.ofEpochMilli(driveState.last)
                                            .atZone(ZoneId.systemDefault())
                                            .format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))
                                        if (isZh) "上次備份：$timeTxt" else "Last backup: $timeTxt"
                                    }
                                    state.cloudUser != null -> if (isZh) "點擊立即加密備份至 Google 雲端硬碟" else "Back up encrypted snapshot to Drive"
                                    else -> if (isZh) "登入 Google 帳號並自動備份" else "Sign in with Google to back up"
                                }
                                SettingsNavRow(
                                    icon = Icons.Rounded.CloudDone,
                                    title = if (isZh) "Google 雲端立即備份" else "Back Up to Google Drive",
                                    subtitle = driveBackupSubtitle,
                                    onClick = {
                                        if (!driveBusy) onDriveBackupNow()
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Sync,
                                    title = if (isZh) "從 Google 雲端還原歷史備份" else "Restore History from Google Drive",
                                    subtitle = if (state.cloudUser != null) {
                                        if (isZh) "檢查並匯入雲端最新 .lgbak 備份" else "Check & restore latest Drive backup"
                                    } else {
                                        if (isZh) "先登入 Google 帳號後自動檢查還原" else "Sign in with Google & restore history"
                                    },
                                    onClick = {
                                        if (!driveBusy) onDriveRestore()
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Backup,
                                    title = if (isZh) "匯出加密備份 (.lgbak)" else "Export Encrypted Backup",
                                    subtitle = if (isZh) "AES-256 完整帳務匯出" else "Full local encrypted snapshot",
                                    onClick = { backupLauncher.launch("ledgerly-backup.lgbak") },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Restore,
                                    title = if (isZh) "還原備份檔案" else "Restore Backup",
                                    subtitle = if (isZh) "匯入 .lgbak 並保留還原前快照" else "Import .lgbak snapshot",
                                    onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Password,
                                    title = if (isZh) "備份密碼" else "Backup Password",
                                    subtitle = if (backupPwConfigured) (if (isZh) "已設定" else "Configured") else (if (isZh) "未設定" else "Not set"),
                                    onClick = { showBackupPwDialog = true },
                                )
                            }
                        }
                    }
                }

                // Tab 2: Connect & Integrations (Notifications, Feature Modules, API Keys & Cloud)
                2 -> {
                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = strings.notificationAutoLog,
                                    subtitle = if (notifConnected) (if (isZh) "系統通知存取已連線" else "Listener active") else (if (isZh) "需授權通知讀取權限" else "Grant listener permission"),
                                    checked = state.settings.featureNotif,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(featureNotif = checked) }
                                        if (checked && !notifConnected) {
                                            TxnNotificationListener.openSettings(context)
                                        }
                                    },
                                )
                                if (!notifConnected) {
                                    TextButton(
                                        onClick = {
                                            haptics.tap()
                                            TxnNotificationListener.openSettings(context)
                                        },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                                    ) {
                                        Text(strings.openNotifAccess)
                                    }
                                }
                                if (Build.VERSION.SDK_INT >= 35 && !AdbUnlock.granted(context)) {
                                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                    SettingsNavRow(
                                        icon = Icons.Rounded.NotificationsPaused,
                                        title = if (isZh) "Android 15 敏感通知授權" else "Android 15 Notice Access",
                                        subtitle = if (isZh) "解除銀行推播金額隱藏" else "Unredact bank alerts via ADB",
                                        onClick = { showAdbUnlockDialog = true },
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
                                    subtitle = if (isZh) "自動歸類與每日財經彙整" else "Smart classification & digest",
                                    checked = state.settings.aiEnabled,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(aiEnabled = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Group,
                                    title = strings.splitTitle,
                                    subtitle = if (isZh) "好友分帳與往來借貸追蹤" else "Friend splits & debt tracking",
                                    checked = state.settings.featureSplit,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(featureSplit = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Refresh,
                                    title = strings.navStocks,
                                    subtitle = if (isZh) "台 / 美 / 日 / 韓報價與走勢" else "TW / US / JP / KR quotes",
                                    checked = state.settings.featureStocks,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(featureStocks = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Shield,
                                    title = strings.tabMap,
                                    subtitle = if (isZh) "統計消費足跡地圖分頁" else "Location clusters in Statistics",
                                    checked = state.settings.mapModule,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(mapModule = checked) }
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.LocationOn,
                                    title = if (isZh) "記帳自動定位" else "GPS Location Hints",
                                    subtitle = if (PlaceHints.hasPermission(context)) (if (isZh) "依座標對焦附近商家" else "Match nearby shops via GPS") else (if (isZh) "授權定位以記錄消費位置" else "Grant location access"),
                                    checked = state.settings.locationHints && PlaceHints.hasPermission(context),
                                    onCheckedChange = { checked ->
                                        if (checked && !PlaceHints.hasPermission(context)) {
                                            locationPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                ),
                                            )
                                        } else {
                                            onUpdateSettings { it.copy(locationHints = checked) }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsNavRow(
                                    icon = Icons.Rounded.Key,
                                    title = if (isZh) "AI 模型金鑰" else "AI Model Keys",
                                    subtitle = if (isZh) "Gemini / Groq 雲端推論金鑰" else "Gemini & Groq API vault",
                                    onClick = { showAiVaultDialog = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Map,
                                    title = if (isZh) "地圖與地點金鑰" else "Map & Places Keys",
                                    subtitle = if (isZh) "來源：${PlaceSearch.source}" else "Source: ${PlaceSearch.source}",
                                    onClick = {
                                        mapboxTestMsg = null
                                        gplacesTestMsg = null
                                        showMapKeysDialog = true
                                    },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Sync,
                                    title = strings.syncServerNow,
                                    subtitle = if (state.isSyncing) "..." else "data.enwei.org",
                                    onClick = onSyncNews,
                                )
                                if (Cloud.canSignIn) {
                                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                    val user = state.cloudUser
                                    SettingsNavRow(
                                        icon = Icons.Rounded.Cloud,
                                        title = if (user != null) (if (isZh) "Google 雲端已連結" else "Google Connected") else (if (isZh) "登入 Google 雲端" else "Sign In Google"),
                                        subtitle = user?.email ?: (if (isZh) "同步分帳與雲端問答" else "Cloud sync & Q&A"),
                                        onClick = {
                                            if (user != null) onCloudSignOut() else onCloudSignIn()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Tab 3: Security Vault (Purely App Security & Screen Protection)
                else -> {
                    item {
                        FrostedGlassCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                SettingsToggleRow(
                                    icon = Icons.Rounded.Fingerprint,
                                    title = if (isZh) "生物辨識解鎖" else "Biometric Unlock",
                                    subtitle = if (isZh) "指紋或臉部驗證進入" else "Fingerprint / Face unlock",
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
                                    title = if (isZh) "PIN 密碼鎖" else "PIN Passcode",
                                    subtitle = if (state.settings.passcodeOn) (if (isZh) "已啟用" else "Enabled") else (if (isZh) "未啟用" else "Disabled"),
                                    onClick = { showPinDialog = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsNavRow(
                                    icon = Icons.Rounded.Security,
                                    title = if (isZh) "自動上鎖時間" else "Auto-Lock Delay",
                                    subtitle = when (state.settings.lockDelaySec) {
                                        0 -> if (isZh) "立即上鎖" else "Immediately"
                                        60 -> if (isZh) "1 分鐘" else "1 minute"
                                        300 -> if (isZh) "5 分鐘" else "5 minutes"
                                        else -> "${state.settings.lockDelaySec}s"
                                    },
                                    onClick = { showLockDelayDialog = true },
                                )
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    icon = Icons.Rounded.PhonelinkLock,
                                    title = if (isZh) "背景畫面保護" else "Screen Shield",
                                    subtitle = if (isZh) "防止切換程式時預覽與截圖" else "Prevent recents preview & capture",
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

            if (onClose == null) {
                BottomEdgeFadeScrim(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(2f),
                )
            }
        }
    }

    if (pendingRestoreUri != null) {
        var pwInput by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text(if (isZh) "輸入備份解密密碼" else "Backup Password Required") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isZh) "這份 .lgbak 備份檔已加密，請輸入匯出時設定的密碼：" else "Enter the password used to encrypt this backup:",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = pwInput,
                        onValueChange = { pwInput = it },
                        label = { Text(if (isZh) "備份密碼" else "Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (!restoreError.isNullOrBlank()) {
                        Text(text = restoreError!!, style = MaterialTheme.typography.labelSmall, color = colors.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text(strings.dismiss) }
            },
            confirmButton = {
                Button(
                    enabled = pwInput.isNotEmpty(),
                    onClick = {
                        val target = pendingRestoreUri ?: return@Button
                        haptics.confirm()
                        onImportBackupUri(target, pwInput) { res ->
                            if (res.isSuccess) {
                                pendingRestoreUri = null
                            } else {
                                restoreError = res.exceptionOrNull()?.message ?: if (isZh) "密碼錯誤或檔案損毀" else "Invalid password or file"
                            }
                        }
                    },
                ) { Text(if (isZh) "還原" else "Restore") }
            },
        )
    }

    updateInfo?.let { info ->
        GlassModalSheet(
            onDismissRequest = { if (updateProgress == null) updateInfo = null },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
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
                                text = if (isZh) "發現新版本" else "Update Available",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = if (isZh) "v${BuildConfig.VERSION_NAME} → ${info.display}" else "v${BuildConfig.VERSION_NAME} → ${info.display}",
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
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val noteLines = remember(info.notes) {
                            info.notes.lines()
                                .map { it.trim().removePrefix("- ").removePrefix("* ").removePrefix("• ").trim() }
                                .filter { it.isNotBlank() && !it.startsWith("#") }
                        }
                        if (noteLines.isEmpty()) {
                            Text(
                                text = if (isZh) "包含效能與穩定性修正。" else "Includes performance and stability improvements.",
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
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(strings.dismiss)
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
                                        updateMessage = e.message ?: if (isZh) "更新失敗" else "Update failed"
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
                                if (isZh) "下載並安裝" else "Download & Install"
                            } else {
                                if (isZh) "授權安裝" else "Allow Install"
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
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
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
                            text = if (isZh) "版本更新檢查" else "Version Check",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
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

    if (showAdbUnlockDialog) {
        GlassAlertDialog(
            onDismissRequest = { showAdbUnlockDialog = false },
            title = { Text(if (isZh) "解除 Android 15 敏感通知隱藏" else "Android 15 Sensitive Notifications") },
            text = {
                Text(
                    text = if (isZh) {
                        "Android 15 會隱藏疑似含驗證碼的銀行推播內容。請於電腦連線 ADB 執行一次以下指令即可開放帳理讀取：\n\n${AdbUnlock.command(context.packageName)}"
                    } else {
                        "Run once via ADB to permit reading OTP-flagged payment alerts:\n\n${AdbUnlock.command(context.packageName)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showAdbUnlockDialog = false }) { Text(strings.confirm) }
            },
        )
    }

    // Language Modal Sheet (10 common languages, decoupled from currency)
    if (showLanguageDialog) {
        GlassModalSheet(
            onDismissRequest = { showLanguageDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.selectLanguageTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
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
                                    color = if (active) colors.secondaryContainer else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                                    border = BorderStroke(0.85.dp, if (active) accentPrimary.copy(alpha = 0.58f) else Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.78f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isZh) "關閉" else "Close")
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
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isZh) "選擇顯示幣別" else "Select Currency",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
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
                                    color = if (active) colors.secondaryContainer else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                                    border = BorderStroke(0.85.dp, if (active) accentPrimary.copy(alpha = 0.58f) else Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.78f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = cur.label,
                                            style = MaterialTheme.typography.bodyMedium.tabular,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isZh) "關閉" else "Close")
                }
            }
        }
    }

    // Font Picker Modal Sheet (consistent bottom popup flow)
    if (showFontDialog) {
        val fontChoices = listOf(
            "system" to (if (isZh) "系統預設" else "System Default"),
            "noto_sans_tc" to (if (isZh) "思源黑體" else "Noto Sans"),
            "clean" to (if (isZh) "俐落無襯線" else "Clean Sans"),
            "serif" to (if (isZh) "襯線體" else "Serif"),
        )
        GlassModalSheet(
            onDismissRequest = { showFontDialog = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isZh) "選擇介面字體" else "Choose Font Style",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fontChoices.forEach { (key, label) ->
                        val normalizedCurrent = when (state.settings.fontStyle) {
                            "inter", "mono" -> "clean"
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
                            color = if (active) colors.secondaryContainer else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(0.85.dp, if (active) accentPrimary.copy(alpha = 0.58f) else Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.78f)),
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
                                    color = colors.onSurface,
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isZh) "關閉" else "Close")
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.defaultAccount,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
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
                            color = if (selected) colors.secondaryContainer else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(0.85.dp, if (selected) accentPrimary.copy(alpha = 0.58f) else Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.78f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(acc.name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                Text(acc.category, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showAccountDialog = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isZh) "關閉" else "Close")
                }
            }
        }
    }

    // PIN Setup / Clear Dialog
    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var confirmInput by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(strings.pinPasscodeTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isZh) "設定 4 至 6 位數字 PIN 碼（以 PBKDF2 雜湊儲存）" else "Set a 4–6 digit PIN (PBKDF2 hashed)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirmInput,
                        onValueChange = { confirmInput = it.filter(Char::isDigit).take(6) },
                        label = { Text(if (isZh) "再次輸入確認" else "Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                }
            },
            dismissButton = {
                if (state.settings.passcodeOn) {
                    TextButton(
                        onClick = {
                            haptics.warning()
                            AppLockController.resetFailures(context)
                            onUpdateSettings { it.copy(passcodeHash = "") }
                            showPinDialog = false
                        },
                    ) {
                        Text(if (isZh) "移除 PIN" else "Remove PIN", color = colors.error)
                    }
                } else {
                    TextButton(onClick = { showPinDialog = false }) { Text(strings.dismiss) }
                }
            },
            confirmButton = {
                Button(
                    enabled = pinInput.length >= 4 && pinInput == confirmInput,
                    onClick = {
                        haptics.confirm()
                        AppLockController.resetFailures(context)
                        onUpdateSettings { it.copy(passcodeHash = hashPasscode(pinInput)) }
                        showPinDialog = false
                    },
                ) {
                    Text(strings.saveLabel)
                }
            },
        )
    }

    // Backup Password Dialog
    if (showBackupPwDialog) {
        var pwInput by remember { mutableStateOf(BackupPassword.get()?.concatToString().orEmpty()) }
        GlassAlertDialog(
            onDismissRequest = { showBackupPwDialog = false },
            title = { Text(strings.backupPasswordTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isZh) "密文以 AndroidKeyStore 硬體金鑰加密保存於本機" else "Stored encrypted using AndroidKeyStore AES-GCM",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = pwInput,
                        onValueChange = { pwInput = it },
                        label = { Text(if (isZh) "備份解密密碼 (留空清除)" else "Backup password (blank clears)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupPwDialog = false }) { Text(strings.dismiss) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        BackupPassword.set(pwInput.trim().takeIf { it.isNotEmpty() })
                        backupPwConfigured = BackupPassword.isSet()
                        showBackupPwDialog = false
                    },
                ) { Text(strings.saveLabel) }
            },
        )
    }

    // AI Keys Vault Dialog
    if (showAiVaultDialog) {
        var geminiInput by remember { mutableStateOf(state.settings.geminiKey) }
        var groqInput by remember { mutableStateOf(state.settings.groqKey) }
        GlassAlertDialog(
            onDismissRequest = { showAiVaultDialog = false },
            title = { Text(strings.aiVaultKeysTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.aiVaultKeysSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = geminiInput,
                        onValueChange = { geminiInput = it.trim() },
                        label = { Text("Gemini API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = groqInput,
                        onValueChange = { groqInput = it.trim() },
                        label = { Text("Groq API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiVaultDialog = false }) { Text(strings.dismiss) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        onUpdateSettings {
                            it.copy(
                                geminiKey = geminiInput.trim(),
                                groqKey = groqInput.trim(),
                            )
                        }
                        showAiVaultDialog = false
                    },
                ) { Text(strings.saveLabel) }
            },
        )
    }

    // Mapbox & Google Places Keys Vault Dialog
    if (showMapKeysDialog) {
        var mapboxInput by remember { mutableStateOf(Mapbox.token) }
        var gplacesInput by remember { mutableStateOf(GooglePlaces.key) }
        GlassAlertDialog(
            onDismissRequest = { showMapKeysDialog = false },
            title = { Text(if (isZh) "地圖與地點搜尋金鑰" else "Mapbox & Google Places Keys") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isZh) {
                            "填入自己的 Mapbox (`pk.`) 或 Google Places (`AIza`) 金鑰，即可啟用即時街道圖磚與精準店家搜尋。金鑰僅加密儲存在本機。"
                        } else {
                            "Enter your own Mapbox (pk.) or Google Places (AIza) keys for live street tiles and store lookup. Keys stay encrypted on-device."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = mapboxInput,
                        onValueChange = { mapboxInput = it.trim() },
                        label = { Text("Mapbox Public Token (pk.)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mapboxTestMsg ?: if (Mapbox.enabled) {
                                if (isZh) "Mapbox 已設定" else "Mapbox configured"
                            } else {
                                if (isZh) "目前預設使用 OpenStreetMap" else "Using OpenStreetMap fallback"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = !testingMapbox,
                            onClick = {
                                Mapbox.token = mapboxInput
                                testingMapbox = true
                                mapboxTestMsg = null
                                scope.launch {
                                    val err = Mapbox.test()
                                    testingMapbox = false
                                    mapboxTestMsg = err ?: if (isZh) "Mapbox 連線成功" else "Mapbox connected"
                                }
                            },
                        ) {
                            Text(if (testingMapbox) "..." else if (isZh) "測試連線" else "Test")
                        }
                    }

                    OutlinedTextField(
                        value = gplacesInput,
                        onValueChange = { gplacesInput = it.trim() },
                        label = { Text("Google Places API Key (AIza)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = gplacesTestMsg ?: if (isZh) {
                                "今日用量 ${GooglePlaces.usedToday} 次 / 本月 ${GooglePlaces.usedThisMonth} 次"
                            } else {
                                "Used today ${GooglePlaces.usedToday} / Month ${GooglePlaces.usedThisMonth}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = !testingGplaces,
                            onClick = {
                                GooglePlaces.key = gplacesInput
                                testingGplaces = true
                                gplacesTestMsg = null
                                scope.launch {
                                    val err = GooglePlaces.test()
                                    testingGplaces = false
                                    gplacesTestMsg = err ?: if (isZh) "Google Places 連線成功" else "Google Places connected"
                                }
                            },
                        ) {
                            Text(if (testingGplaces) "..." else if (isZh) "測試連線" else "Test")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showMapKeysDialog = false }) { Text(strings.dismiss) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        Mapbox.token = mapboxInput
                        GooglePlaces.key = gplacesInput
                        showMapKeysDialog = false
                    },
                ) { Text(strings.saveLabel) }
            },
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

    // Custom Merchants & Locations Frosted Sheet (for small local shops missing from OSM / Google Places)
    if (showMerchantsManager) {
        var shopName by remember { mutableStateOf("") }
        var pinRefreshTick by remember { mutableIntStateOf(0) }
        val savedPins = remember(pinRefreshTick) { PlaceHints.merchantPins().toList() }
        GlassModalSheet(onDismissRequest = { showMerchantsManager = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isZh) "自訂商家與地點" else "Custom Shops & Places",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Text(
                    text = if (isZh) "在地圖搜尋找不到的小店，可用目前 GPS 座標直接建立" else "Pin small local shops using current GPS coordinates",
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
                                text = if (isZh) "輸入商家名稱（如：巷口麵攤）" else "Shop name…",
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
                                        PlaceHints.setMerchantPin(clean, la, lo, if (isZh) "自訂" else "Custom")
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
                            Text(if (isZh) "釘選" else "Pin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accentOnPrimary)
                        }
                    }
                }
                savedPins.forEach { (name, coords) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceContainerLow.copy(alpha = 0.65f))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                            Text(
                                text = "%.4f, %.4f".format(coords.first, coords.second),
                                style = MaterialTheme.typography.labelSmall.tabular,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                PlaceHints.clearMerchantPin(name)
                                pinRefreshTick++
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = if (isZh) "刪除" else "Delete",
                                tint = colors.error,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.autoLockDelayTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        0 to (if (isZh) "立即上鎖" else "Immediately"),
                        60 to (if (isZh) "離開 1 分鐘後" else "After 1 minute"),
                        300 to (if (isZh) "離開 5 分鐘後" else "After 5 minutes"),
                    ).forEach { (sec, label) ->
                        val selected = state.settings.lockDelaySec == sec
                        Surface(
                            onClick = {
                                haptics.tap()
                                onUpdateSettings { it.copy(lockDelaySec = sec) }
                                showLockDelayDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.secondaryContainer else Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                            border = BorderStroke(0.85.dp, if (selected) accentPrimary.copy(alpha = 0.58f) else Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.78f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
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
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isZh) "關閉" else "Close")
                }
            }
        }
    }
}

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
            BorderStroke(
                0.75.dp,
                if (ext.isDark) Color.White.copy(alpha = 0.14f) else colors.outline.copy(alpha = 0.28f),
            )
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
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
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
            BorderStroke(
                0.75.dp,
                if (ext.isDark) Color.White.copy(alpha = 0.14f) else colors.outline.copy(alpha = 0.28f),
            )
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
                    .background(colors.surfaceContainerHigh.copy(alpha = 0.85f))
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
                Text(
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
                        maxLines = 1,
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
                Text(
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
                        maxLines = 1,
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
