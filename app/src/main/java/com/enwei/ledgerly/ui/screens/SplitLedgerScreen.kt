package com.enwei.ledgerly.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.components.CustomPeriodRangeRow
import com.enwei.ledgerly.ui.components.FrostedFlowLoadingCard
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SheetTitle
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SplitManagerModal
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.ThemedDatePickerDialog
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.iconForKey
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.components.FitText
import com.enwei.ledgerly.core.Money
import com.enwei.ledgerly.core.SplitCalc
import com.enwei.ledgerly.core.SplitMode
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.AppLocale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.time.LocalDate
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitLedgerScreen(
    state: LedgerlyUiState,
    /** 多人分帳：項目、總額（最小單位）、每位好友應付、先付好友（null 代表我先付）、我應攤金額、我方付款帳戶 */
    onAddSplit: (
        title: String,
        totalMinor: Long,
        friendShares: List<Pair<String, Long>>,
        paidByFriendName: String?,
        myShareMinor: Long,
        accountName: String,
    ) -> Unit,
    onClose: () -> Unit,
    onRefreshFriends: () -> Unit = {},
    onAddFriendByCode: (String) -> Unit = {},
    onAcceptFriendRequest: (Friends.Friend) -> Unit = {},
    onRemoveFriendRequest: (Friends.Friend) -> Unit = {},
    onApplyFriendShare: (Friends.Share, Long?) -> Unit = { _, _ -> },
    onSkipFriendShare: (Friends.Share) -> Unit = {},
    onCloudSignIn: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    initialFriendCode: String? = null,
    onConsumeInitialFriendCode: () -> Unit = {},
    onAddSplitFriend: (String) -> Unit = {},
    onRenameSplitFriend: (Long, String) -> Unit = { _, _ -> },
    onDeleteSplitFriend: (Long) -> Unit = {},
    onUseCloudFriend: (Friends.Friend, String) -> Unit = { _, _ -> },
    onLinkCloudFriend: (Friends.Friend, Long) -> Unit = { _, _ -> },
    onOpenCloudFriends: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val ctx = LocalContext.current
    val masked = state.settings.privacyMask
    val isZh = strings.locale == AppLocale.ZH_TW_TWD

    var selectedFriendId by remember { mutableStateOf<Long?>(null) }
    var splitRange by remember { mutableStateOf("1M") } // 1M, 3M, YEAR, ALL, CUSTOM
    var customStartDate by remember { mutableStateOf(LocalDate.now().minusMonths(1)) }
    var customEndDate by remember { mutableStateOf(LocalDate.now()) }
    var pickingDateTarget by remember { mutableStateOf(0) } // 1 = start, 2 = end
    var periodPickerOpen by remember { mutableStateOf(false) }
    var showNewSplitSheet by remember { mutableStateOf(false) }
    var showSplitManager by remember { mutableStateOf(false) }
    var showFriendQrSheet by remember { mutableStateOf(false) }
    var friendCodeInput by remember { mutableStateOf("") }
    var linkTick by remember { mutableIntStateOf(0) }
    var usingCloudFriend by remember { mutableStateOf<Friends.Friend?>(null) }
    var cloudDirectNameDraft by remember { mutableStateOf("") }
    var linkingCloudFriend by remember { mutableStateOf<Friends.Friend?>(null) }
    var heroCollapseRaw by remember { mutableFloatStateOf(0f) }
    var blockPullCloseUntilRelease by remember { mutableStateOf(false) }
    LaunchedEffect(heroCollapseRaw) {
        if (heroCollapseRaw > 0.01f) blockPullCloseUntilRelease = true
    }

    LaunchedEffect(initialFriendCode) {
        val code = initialFriendCode?.trim()?.takeIf { it.isNotEmpty() }
        if (code != null) {
            friendCodeInput = code
            showFriendQrSheet = true
            onConsumeInitialFriendCode()
        }
    }

    LaunchedEffect(Unit) {
        if (state.cloudUser != null && state.myFriendCode.isBlank()) {
            onRefreshFriends()
        }
    }

    val glassPillTint = if (ext.isDark) Color.White.copy(alpha = 0.095f) else Color.White.copy(alpha = 0.68f)
    val accentPrimary = if (ext.isDark) ext.brandLime else ext.brandForest
    val accentOnPrimary = if (ext.isDark) ext.brandForest else Color.White

    val totalNet = remember(state.friends) { state.friends.sumOf { it.netSigned } }
    val allSettled = abs(totalNet) < 1.0 && state.friends.all { abs(it.netSigned) < 1.0 }

    val pendingRequests = remember(state.cloudFriends) {
        state.cloudFriends.filter { !it.accepted && it.incoming }
    }
    val connectedCloudFriends = remember(state.cloudFriends) {
        state.cloudFriends.filter { it.accepted || !it.incoming }
    }
    val unlinkedCloudFriends = remember(connectedCloudFriends, linkTick, state.friends) {
        connectedCloudFriends.filter { it.accepted && Friends.personOf(it.uid) == null }
    }

    val oneMonthCutoff = remember { LocalDate.now().minusMonths(1).toString() }
    val threeMonthCutoff = remember { LocalDate.now().minusMonths(3).toString() }
    val yearPrefix = remember { "${LocalDate.now().year}-" }
    val periodBadgeLabel = remember(splitRange, strings.languageCode, customStartDate, customEndDate) {
        when (splitRange) {
            "3M" -> strings.tr("近 3 個月", "3 Months", "直近 3 か月")
            "YEAR" -> strings.tr("今年", "This Year", "今年")
            "ALL" -> strings.tr("全部期間", "All Time", "全期間")
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate)
                val hi = maxOf(customStartDate, customEndDate)
                "${lo.monthValue}/${lo.dayOfMonth}–${hi.monthValue}/${hi.dayOfMonth}"
            }
            else -> strings.tr("近 1 個月", "1 Month", "直近 1 か月")
        }
    }

    val visibleSplits = remember(
        state.splits,
        selectedFriendId,
        splitRange,
        oneMonthCutoff,
        threeMonthCutoff,
        yearPrefix,
        customStartDate,
        customEndDate,
    ) {
        val byFriend = if (selectedFriendId == null) state.splits
        else state.splits.filter { it.friendId == selectedFriendId }
        when (splitRange) {
            "1M" -> byFriend.filter { it.dateIso.isBlank() || it.dateIso >= oneMonthCutoff }
            "3M" -> byFriend.filter { it.dateIso.isBlank() || it.dateIso >= threeMonthCutoff }
            "YEAR" -> byFriend.filter { it.dateIso.isBlank() || it.dateIso.startsWith(yearPrefix) }
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate).toString()
                val hi = maxOf(customStartDate, customEndDate).toString()
                byFriend.filter { it.dateIso.isBlank() || it.dateIso in lo..hi }
            }
            else -> byFriend
        }
    }

    SheetScaffold(
        title = strings.splitTitle,
        backdropTitle = strings.friends,
        backdropMetricLabel = strings.netFriendBalance,
        backdropMetricValue = strings.money(totalNet, signed = true, masked = masked),
        backdropBadge = strings.splitTitle,
        backLabel = strings.backToLedger,
        isLeftHandMode = state.settings.leftHanded,
        showBackButton = true,
        isPushScreen = true,
        pullToCloseEnabled = heroCollapseRaw <= 0.01f && !blockPullCloseUntilRelease,
        onClose = onClose,
        headerExtra = {
            val chevronRot by animateFloatAsState(
                targetValue = if (periodPickerOpen) 180f else 0f,
                animationSpec = tween(durationMillis = 220),
                label = "split_period_chevron",
            )
            HeaderGlassPill(
                onClick = { periodPickerOpen = !periodPickerOpen },
                tint = if (ext.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f),
                borderHighlightAlpha = if (ext.isDark) 0.16f else 0.70f,
                horizontalPadding = 10.dp,
                verticalPadding = 5.dp,
            ) {
                Text(
                    text = periodBadgeLabel,
                    style = MaterialTheme.typography.labelMedium.tabular,
                    fontWeight = FontWeight.SemiBold,
                    color = accentPrimary,
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accentPrimary,
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer { rotationZ = chevronRot },
                )
            }
        },
        overlayActive = periodPickerOpen,
        onOverlayDismiss = { periodPickerOpen = false },
        overlayContent = {
            AnimatedVisibility(
                visible = periodPickerOpen,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(160)),
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tint = com.enwei.ledgerly.ui.components.themedPanel(0.50f, 0.64f),
                    blurRadius = 26.dp,
                    borderOverride = BorderStroke(
                        0.8.dp,
                        Color.White.copy(alpha = if (ext.isDark) 0.16f else 0.72f),
                    ),
                    shadowElevation = 10.dp,
                    showGlossyHighlight = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val opts = listOf(
                                "1M" to (strings.tr("近1月", "1M", "1か月")),
                                "3M" to (strings.tr("近3月", "3M", "3か月")),
                                "YEAR" to (strings.tr("今年", "Year", "今年")),
                                "ALL" to (strings.tr("全部", "All", "すべて")),
                                "CUSTOM" to (strings.tr("自訂", "Custom", "カスタム")),
                            )
                            opts.forEach { (key, lbl) ->
                                GlassFilterPill(
                                    label = lbl,
                                    selected = splitRange == key,
                                    onClick = {
                                        splitRange = key
                                        if (key != "CUSTOM") periodPickerOpen = false
                                    },
                                    horizontalPadding = 4.dp,
                                    centerText = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (splitRange == "CUSTOM") {
                            CustomPeriodRangeRow(
                                startDate = customStartDate,
                                endDate = customEndDate,
                                isZh = isZh,
                                onPickStart = { pickingDateTarget = 1 },
                                onPickEnd = { pickingDateTarget = 2 },
                            )
                        }
                    }
                }
            }
        },
    ) {
        val density = LocalDensity.current
        val listState = rememberLazyListState()
        val maxCollapsePx = with(density) { 128.dp.toPx() }
        var isNestedDragging by remember { mutableStateOf(false) }
        var expandedHeroHeightPx by remember(
            state.settings.fontStyle,
            state.settings.uiScale,
            density.fontScale,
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

        LaunchedEffect(Unit) {
            snapshotFlow { Triple(heroCollapseRaw, isNestedDragging, listState.isScrollInProgress) }
                .collectLatest { (raw, dragging, scrolling) ->
                    if (dragging || scrolling || raw <= 0f || raw >= 1f) return@collectLatest
                    kotlinx.coroutines.delay(200)
                    heroCollapseRaw = if (raw >= 0.42f) 1f else 0f
                }
        }

        val heroNestedScroll = remember(listState, maxCollapsePx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    if (dy < 0f && heroCollapseRaw < 1f) {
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
            label = "split_hero_collapse",
        )
        val expandedHeightDp = if (expandedHeroHeightPx > 0) {
            with(density) { expandedHeroHeightPx.toDp() }
        } else {
            126.dp
        }
        val currentHeroHeight = lerp(expandedHeightDp, 46.dp, collapseProgress.coerceIn(0f, 1f))
        val heroOutT = (collapseProgress / 0.45f).coerceIn(0f, 1f)
        val miniInT = ((collapseProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)
        val isCollapsing = collapseProgress > 0.005f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Final)
                            if (ev.changes.none { it.pressed }) {
                                if (isNestedDragging && !listState.isScrollInProgress) {
                                    isNestedDragging = false
                                }
                                if (heroCollapseRaw <= 0.01f) {
                                    blockPullCloseUntilRelease = false
                                }
                            }
                        }
                    }
                }
                .pointerInput(maxCollapsePx, listState) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tracker = VelocityTracker()
                        tracker.addPointerInputChange(down)
                        var handlingExpand = false
                        val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            if (!change.isConsumed && overSlop > 0f && heroCollapseRaw > 0.01f) {
                                val listAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                                if (listAtTop) {
                                    handlingExpand = true
                                    isNestedDragging = true
                                    blockPullCloseUntilRelease = true
                                    change.consume()
                                    tracker.addPointerInputChange(change)
                                    heroCollapseRaw = (heroCollapseRaw - overSlop / maxCollapsePx).coerceIn(0f, 1f)
                                }
                            }
                        }
                        if (dragStart != null && handlingExpand) {
                            verticalDrag(dragStart.id) { change ->
                                tracker.addPointerInputChange(change)
                                val dy = change.positionChange().y
                                change.consume()
                                heroCollapseRaw = (heroCollapseRaw - dy / maxCollapsePx).coerceIn(0f, 1f)
                            }
                            snapHeroState(tracker.calculateVelocity().y)
                        }
                    }
                }
                .nestedScroll(heroNestedScroll),
        ) {
            // Collapsible Net Friend Balance Hero Stage (sucks smoothly upward into a 1-line frosted summary pill)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 6.dp)
                    .then(
                        if (isCollapsing && expandedHeroHeightPx > 0) {
                            Modifier
                                .height(currentHeroHeight)
                                .clipToBounds()
                        } else {
                            Modifier.wrapContentHeight()
                        },
                    )
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { dy ->
                            isNestedDragging = true
                            heroCollapseRaw = (heroCollapseRaw - dy / maxCollapsePx).coerceIn(0f, 1f)
                        },
                        onDragStopped = { vy -> snapHeroState(vy) },
                    ),
            ) {
                if (heroOutT < 0.99f) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        showGlossyHighlight = true,
                        shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCollapsing) {
                                    Modifier.wrapContentHeight(unbounded = true, align = Alignment.Top)
                                } else {
                                    Modifier
                                },
                            )
                            .onSizeChanged { sz ->
                                if (collapseProgress <= 0.005f && sz.height > 0) {
                                    expandedHeroHeightPx = sz.height
                                }
                            }
                            .graphicsLayer {
                                scaleY = 1f - heroOutT * 0.24f
                                scaleX = 1f - heroOutT * 0.06f
                                translationY = -heroOutT * with(density) { 10.dp.toPx() }
                                alpha = (1f - heroOutT * 1.15f).coerceIn(0f, 1f)
                                transformOrigin = TransformOrigin(0.5f, 0f)
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    FitText(
                                        text = strings.netFriendBalance,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                    )
                                    SpoilerMoneyText(
                                        amount = totalNet,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.displaySmall.tabular.copy(
                                            fontSize = 26.sp,
                                            lineHeight = 30.sp,
                                        ),
                                        color = colors.onSurface,
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = accentPrimary,
                                    modifier = Modifier.pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = { showNewSplitSheet = true },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = accentOnPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = strings.splitBtn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentOnPrimary,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillTint,
                                    border = BorderStroke(
                                        0.75.dp,
                                        Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.72f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .pressableScale(
                                            pressedScale = 0.96f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.LIGHT_IMPACT,
                                            onClick = { showFriendQrSheet = true },
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.QrCode2,
                                            contentDescription = null,
                                            tint = accentPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = strings.tr("加好友 / QR", "Add / QR", "友だち追加 / QR"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = glassPillTint,
                                    border = BorderStroke(
                                        0.75.dp,
                                        Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.72f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .pressableScale(
                                            pressedScale = 0.96f,
                                            shape = CircleShape,
                                            haptic = HapticStyle.LIGHT_IMPACT,
                                            onClick = onRefreshFriends,
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (state.friendSyncBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 1.7.dp,
                                                color = accentPrimary,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Sync,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Text(
                                            text = strings.tr("同步好友", "Sync", "友だちを同期"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Collapsed 1-line Frosted Summary Pill
                if (miniInT > 0.01f) {
                    LiquidGlassSurface(
                        shape = CircleShape,
                        blurRadius = 18.dp,
                        shadowElevation = if (ext.isDark) 3.dp else 6.dp,
                        showGlossyHighlight = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .align(Alignment.Center)
                            .graphicsLayer {
                                alpha = miniInT
                                val s = 0.94f + 0.06f * miniInT
                                scaleX = s
                                scaleY = s
                            }
                            .pressableScale(
                                pressedScale = 0.98f,
                                shape = CircleShape,
                                haptic = HapticStyle.TOGGLE,
                                onClick = { heroCollapseRaw = 0f },
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = strings.netFriendBalance,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                SpoilerMoneyText(
                                    amount = totalNet,
                                    signed = true,
                                    masked = masked,
                                    compact = abs(totalNet) >= 100_000.0,
                                    style = MaterialTheme.typography.titleMedium.tabular,
                                    color = colors.onSurface,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentPrimary,
                                    modifier = Modifier.pressableScale(
                                        pressedScale = 0.94f,
                                        shape = CircleShape,
                                        haptic = HapticStyle.LIGHT_IMPACT,
                                        onClick = { showNewSplitSheet = true },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = accentOnPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = strings.splitBtn,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentOnPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScrollbar(listState)
                    .verticalEdgeFeather(
                        topFade = if (collapseProgress > 0.05f || listState.canScrollBackward) 14.dp else 0.dp,
                        bottomFade = 0.dp,
                        fadeTop = collapseProgress > 0.05f || listState.canScrollBackward,
                        fadeBottom = false,
                    ),
                contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {

            // Incoming Friend Requests
            if (pendingRequests.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.tr("好友邀請 (${pendingRequests.size})", "Friend Requests (${pendingRequests.size})", "友だち申請 (${pendingRequests.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        pendingRequests.forEach { req ->
                            FrostedGlassCard(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = accentPrimary.copy(alpha = 0.16f),
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PersonAdd,
                                                    contentDescription = null,
                                                    tint = accentPrimary,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                        }
                                        Column {
                                            FitText(
                                                text = req.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = strings.tr("想與你連結往來帳本", "Wants to connect split ledger", "割り勘帳の共有を希望しています"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SlimActionPill(
                                            onClick = {
                                                haptics.selection()
                                                onRemoveFriendRequest(req)
                                            },
                                            containerColor = glassPillTint,
                                            horizontalPadding = 10.dp,
                                            verticalPadding = 6.dp,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                        SlimActionPill(
                                            onClick = {
                                                haptics.confirm()
                                                onAcceptFriendRequest(req)
                                            },
                                            containerColor = accentPrimary,
                                            horizontalPadding = 12.dp,
                                            verticalPadding = 6.dp,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = accentOnPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = strings.tr("接受", "Accept", "承認"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentOnPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.friends.isNotEmpty() || unlinkedCloudFriends.isNotEmpty()) {
                item {
                    val friendRowState = rememberLazyListState()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.friends,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = glassPillTint,
                                border = BorderStroke(
                                    0.7.dp,
                                    Color.White.copy(alpha = if (ext.isDark) 0.14f else 0.70f),
                                ),
                                modifier = Modifier.pressableScale(
                                    pressedScale = 0.94f,
                                    shape = CircleShape,
                                    haptic = HapticStyle.LIGHT_IMPACT,
                                    onClick = { showSplitManager = true },
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = strings.tr("管理", "Manage", "管理"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                        if (unlinkedCloudFriends.isNotEmpty()) {
                            FrostedGlassCard(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    unlinkedCloudFriends.forEachIndexed { idx, cf ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.14f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = cf.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accentPrimary,
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = cf.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = strings.tr("雲端好友 · 可用於分帳", "App friend · ready to split", "アプリ友達・割り勘可能"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                SlimActionPill(
                                                    onClick = {
                                                        cloudDirectNameDraft = cf.name
                                                        usingCloudFriend = cf
                                                    },
                                                    containerColor = accentPrimary,
                                                    horizontalPadding = 10.dp,
                                                    verticalPadding = 5.dp,
                                                ) {
                                                    Text(
                                                        text = strings.tr("直接使用", "Use", "使う"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentOnPrimary,
                                                    )
                                                }
                                                if (state.friends.isNotEmpty()) {
                                                    SlimActionPill(
                                                        onClick = { linkingCloudFriend = cf },
                                                        containerColor = glassPillTint,
                                                        horizontalPadding = 9.dp,
                                                        verticalPadding = 5.dp,
                                                    ) {
                                                        Text(
                                                            text = strings.tr("連結", "Link", "紐付け"),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.onSurface,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (idx < unlinkedCloudFriends.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 12.dp),
                                                thickness = 0.5.dp,
                                                color = colors.outlineVariant.copy(alpha = 0.30f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // 好友卡片：3 位以內平均撐滿整排（不留一大塊空白），更多才改成左右滑
                        @Composable
                        fun FriendCard(friend: com.enwei.ledgerly.ui.UiFriendSummary, cardMod: Modifier) {
                                val selected = selectedFriendId == friend.accountId
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(18.dp),
                                    tint = if (selected) {
                                        colors.secondaryContainer.copy(alpha = if (ext.isDark) 0.72f else 0.86f)
                                    } else if (ext.isDark) {
                                        if (ext.brandLime == Color(0xFFE8ECEF)) Color.White.copy(alpha = 0.11f)
                                        else Color.White.copy(alpha = 0.075f)
                                    } else {
                                        if (ext.brandLime == Color(0xFFE8ECEF)) Color.White.copy(alpha = 0.58f)
                                        else Color(0xFFF6F8F6).copy(alpha = 0.54f)
                                    },
                                    borderOverride = if (selected) BorderStroke(1.dp, accentPrimary) else null,
                                    modifier = Modifier
                                        .then(cardMod)
                                        .pressableScale(
                                            pressedScale = 0.96f,
                                            shape = RoundedCornerShape(18.dp),
                                            haptic = HapticStyle.NONE,
                                            onClick = {
                                                selectedFriendId = if (selected) null else friend.accountId
                                            },
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(11.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = accentPrimary.copy(alpha = if (ext.isDark) 0.20f else 0.14f),
                                                border = BorderStroke(0.6.dp, accentPrimary.copy(alpha = 0.40f)),
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                                                    Text(
                                                        text = friend.name.trim().take(1),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = accentPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                            FitText(
                                                text = friend.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                            )
                                        }
                                        SpoilerMoneyText(
                                            amount = friend.netSigned,
                                            signed = true,
                                            masked = masked,
                                            style = MaterialTheme.typography.labelLarge.tabular,
                                            color = if (friend.netSigned >= 0) ext.success else colors.error,
                                        )
                                    }
                                }
                        }
                        if (state.friends.isEmpty()) {
                            // 尚無本地分帳對象時只顯示上方未連結 App 好友卡片
                        } else if (state.friends.size <= 3) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                state.friends.forEach { f -> FriendCard(f, Modifier.weight(1f)) }
                                repeat(maxOf(0, 2 - state.friends.size)) { Spacer(Modifier.weight(1f)) }
                            }
                        } else com.enwei.ledgerly.ui.components.ScrollHintRow(
                            state = friendRowState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(end = 36.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(state.friends, key = { it.accountId }) { friend -> FriendCard(friend, Modifier.width(132.dp)) }
                        }
                    }
                }
            }

            if (!state.isLoaded || (state.friendSyncBusy && visibleSplits.isEmpty())) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.recentSplits,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        FrostedFlowLoadingCard(
                            caption = strings.tr("同步好友與往來明細中…", "Syncing friends & split ledger…", "友だちと割り勘を同期中…"),
                        )
                    }
                }
            } else if (visibleSplits.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.recentSplits,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        LedgerlyEmptyState(
                            icon = Icons.Rounded.Group,
                            title = strings.emptySplitsTitle,
                            description = strings.emptySplitsDesc,
                            shimmerHint = strings.emptySplitsShimmer,
                            actionLabel = strings.splitBtn,
                            onAction = { showNewSplitSheet = true },
                        )
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.recentSplits,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        showGlossyHighlight = true,
                        shadowElevation = if (ext.isDark) 2.dp else 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            val editTxn = com.enwei.ledgerly.ui.components.LocalEditTxn.current
                            visibleSplits.forEachIndexed { idx, split ->
                                val splitTx = state.transactions.firstOrNull { it.id == split.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = splitTx != null && editTxn != null) { splitTx?.let { editTxn?.invoke(it) } }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = glassPillTint,
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = iconForKey(split.iconKey),
                                                    contentDescription = null,
                                                    tint = colors.secondary,
                                                    modifier = Modifier.size(17.dp),
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            val cleanTitle = if (split.tag == "代墊") {
                                                split.title.removePrefix("代墊：").removePrefix("代墊:").trim().ifBlank { split.title }
                                            } else {
                                                split.title
                                            }
                                            FitText(
                                                text = cleanTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = "${split.friendName}  ${split.dateShort}  ${split.tag}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    SpoilerMoneyText(
                                        amount = split.amountSigned,
                                        signed = true,
                                        masked = masked,
                                        style = MaterialTheme.typography.titleSmall.tabular,
                                        color = if (split.amountSigned >= 0) ext.success else colors.error,
                                    )
                                }
                                if (idx < visibleSplits.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 58.dp, end = 12.dp),
                                        thickness = 0.5.dp,
                                        color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.25f else 0.35f),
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
    }

    // Frosted New Split Modal：多人分帳，支援選擇先付款人（我／好友）與扣款帳戶
    if (showNewSplitSheet) {
        val me = strings.tr("我", "Me", "自分")
        val participants = remember { mutableStateListOf(me).apply { state.friends.firstOrNull()?.name?.let { add(it) } } }
        val inputs = remember { mutableStateMapOf<String, String>() }
        var paidBy by remember { mutableStateOf(me) }
        val availableAccounts = remember(state.accounts) {
            state.accounts.filter { !it.raw.archived }.map { it.name }
        }
        var payAccount by remember(state.defaultAccountName, availableAccounts) {
            mutableStateOf(
                state.defaultAccountName.takeIf { it.isNotBlank() && it in availableAccounts }
                    ?: availableAccounts.firstOrNull()
                    ?: "現金",
            )
        }
        var titleInput by remember { mutableStateOf("") }
        var totalInput by remember { mutableStateOf("") }
        var newNameInput by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf(SplitMode.EQUAL) }

        LaunchedEffect(participants.toList()) {
            if (paidBy != me && paidBy !in participants) {
                paidBy = me
            }
        }

        val totalMinor = Money.toMinor(totalInput.toDoubleOrNull() ?: 0.0)
        val allocation = remember(totalMinor, mode, participants.toList(), inputs.toMap()) {
            SplitCalc.allocate(
                totalMinor,
                mode,
                participants.map { name ->
                    val v = inputs[name]?.toDoubleOrNull() ?: 0.0
                    if (mode == SplitMode.AMOUNT) Money.toMinor(v).toDouble() else v
                },
            )
        }
        val left = SplitCalc.remaining(totalMinor, allocation)
        val allocatedPairs = participants.zip(allocation)
        val myShareMinor = allocatedPairs.firstOrNull { it.first == me }?.second ?: 0L
        val friendShares = allocatedPairs.filter { it.first != me && it.second > 0L }
        val canSave = totalMinor > 0L && left == 0L && if (paidBy == me) friendShares.isNotEmpty() else myShareMinor > 0L
        // 分配剛好平衡時輕震一次
        LaunchedEffect(left == 0L && totalMinor > 0L && mode != SplitMode.EQUAL) {
            if (left == 0L && totalMinor > 0L && mode != SplitMode.EQUAL) haptics.selection()
        }
        val addPerson: (String) -> Unit = { raw ->
            val name = raw.trim()
            if (name.isNotEmpty() && name !in participants) {
                haptics.selection()
                participants.add(name)
            }
        }

        GlassModalSheet(
            onDismissRequest = { showNewSplitSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = strings.tr("新增分帳", "New Split", "割り勘を追加"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = colors.onSurface,
                )
                SplitFrostedField(
                    label = strings.tr("項目", "Item", "項目"),
                    placeholder = strings.tr("聚餐", "Dinner", "食事"),
                    value = titleInput,
                    onValueChange = { titleInput = it },
                )
                SplitFrostedField(
                    label = if (paidBy == me) {
                        strings.tr("總金額（我先付）", "Total (I paid)", "合計（自分が支払い）")
                    } else {
                        strings.tr("總金額（$paidBy 先付）", "Total ($paidBy paid)", "合計（$paidBy が支払い）")
                    },
                    placeholder = "0",
                    value = totalInput,
                    onValueChange = { totalInput = it.filter { c -> c.isDigit() || c == '.' } },
                    keyboardType = KeyboardType.Decimal,
                    useTabular = true,
                )
                // 付款人：可選「我」或任何參與分帳的好友
                Text(
                    text = strings.tr("付款人", "Paid by", "支払った人"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                val payerOptions = remember(participants.toList()) {
                    (listOf(me) + participants.filter { it != me }).distinct()
                }
                com.enwei.ledgerly.ui.components.ScrollHintRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(payerOptions, key = { "payer_$it" }) { person ->
                        GlassFilterPill(
                            label = person,
                            selected = paidBy == person,
                            onClick = {
                                haptics.selection()
                                paidBy = person
                            },
                        )
                    }
                }
                if (paidBy == me && availableAccounts.isNotEmpty()) {
                    Text(
                        text = strings.tr("付款帳戶", "Account", "支払い口座"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                    com.enwei.ledgerly.ui.components.ScrollHintRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(end = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(availableAccounts, key = { "split_acc_$it" }) { accName ->
                            GlassFilterPill(
                                label = accName,
                                selected = payAccount == accName,
                                onClick = {
                                    haptics.selection()
                                    payAccount = accName
                                },
                            )
                        }
                    }
                }
                // 參與者：點選好友加入或移出；「我」可移除代表全額代墊
                Text(
                    text = strings.tr("參與者", "People", "参加者"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                val chipNames = remember(state.friends, participants.toList()) {
                    (listOf(me) + state.friends.map { it.name } + participants).distinct()
                }
                com.enwei.ledgerly.ui.components.ScrollHintRow(
                    modifier = Modifier
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(chipNames, key = { "p_$it" }) { name ->
                        GlassFilterPill(
                            label = name,
                            selected = name in participants,
                            onClick = {
                                haptics.selection()
                                if (name in participants) participants.remove(name) else participants.add(name)
                            },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(Modifier.weight(1f)) {
                        SplitFrostedField(
                            label = strings.tr("加入其他人", "Add someone", "ほかの人を追加"),
                            placeholder = strings.tr("名字", "Name", "名前"),
                            value = newNameInput,
                            onValueChange = { newNameInput = it },
                        )
                    }
                    Surface(
                        onClick = {
                            addPerson(newNameInput)
                            newNameInput = ""
                        },
                        enabled = newNameInput.isNotBlank(),
                        shape = CircleShape,
                        color = accentPrimary.copy(alpha = if (newNameInput.isNotBlank()) 1f else 0.35f),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.tr("加入", "Add", "追加"), tint = accentOnPrimary)
                        }
                    }
                }
                // 收據照片：對著明細輸入每個人的金額，照片只留在這個畫面，不會上傳
                val receiptCtx = androidx.compose.ui.platform.LocalContext.current
                var receipt by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                var receiptBig by remember { mutableStateOf(false) }
                val receiptPicker = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) receipt = runCatching {
                        if (android.os.Build.VERSION.SDK_INT < 28) {
                            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                            return@runCatching receiptCtx.contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, opts)!! }.asImageBitmap()
                        }
                        val src = android.graphics.ImageDecoder.createSource(receiptCtx.contentResolver, uri)
                        android.graphics.ImageDecoder.decodeBitmap(src) { dec, info, _ ->
                            val w = info.size.width; val h = info.size.height
                            val scale = (1600f / maxOf(w, h)).coerceAtMost(1f)
                            dec.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                        }.asImageBitmap()
                    }.getOrNull()
                }
                if (receipt == null) {
                    androidx.compose.material3.TextButton(
                        onClick = { receiptPicker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                    ) { Text(strings.tr("附上收據照片，對著明細分", "Attach receipt photo", "レシート写真を添付"), color = colors.onSurfaceVariant) }
                } else {
                    androidx.compose.foundation.Image(
                        bitmap = receipt!!,
                        contentDescription = strings.tr("收據", "Receipt", "レシート"),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (receiptBig) 460.dp else 180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.onSurface.copy(alpha = 0.05f))
                            .clickable { receiptBig = !receiptBig },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.tr("點照片可放大／縮小", "Tap to zoom", "タップで拡大"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        Text(
                            strings.tr("移除", "Remove", "削除"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
                            modifier = Modifier.clickable { receipt = null; receiptBig = false },
                        )
                    }
                }

                // 分法
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        SplitMode.EQUAL to strings.tr("均分", "Equal", "均等"),
                        SplitMode.AMOUNT to strings.tr("金額", "Amount", "金額"),
                        SplitMode.PERCENT to strings.tr("比例", "Percent", "割合"),
                        SplitMode.SHARES to strings.tr("份數", "Shares", "口数"),
                    ).forEach { (m, label) ->
                        GlassFilterPill(
                            label = label,
                            selected = mode == m,
                            onClick = {
                                if (mode != m) {
                                    haptics.selection()
                                    mode = m
                                    inputs.clear()
                                    if (m == SplitMode.SHARES) participants.forEach { inputs[it] = "1" }
                                }
                            },
                            centerText = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                // 每人金額
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        participants.forEachIndexed { idx, name ->
                            // 點整列就能輸入，不必準準點到數字上
                            val fr = remember(name) { androidx.compose.ui.focus.FocusRequester() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null,
                                        enabled = mode != SplitMode.EQUAL,
                                    ) { runCatching { fr.requestFocus() } },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // 左邊名字圓章，和好友卡片一致
                                Box(
                                    modifier = Modifier.size(30.dp).clip(CircleShape).background(accentPrimary.copy(alpha = if (ext.isDark) 0.18f else 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) { Text(name.trim().take(1), style = MaterialTheme.typography.labelLarge, color = accentPrimary, fontWeight = FontWeight.Bold) }
                                Column(Modifier.weight(1f)) {
                                    FitText(text = name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                    // 分法不是均分時：算出的金額放在名字下面，右邊留給輸入框
                                    if (mode != SplitMode.EQUAL) SpoilerMoneyText(
                                        amount = allocation.getOrElse(idx) { 0L } / 100.0,
                                        masked = masked,
                                        style = MaterialTheme.typography.labelSmall.tabular,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                if (mode != SplitMode.EQUAL) {
                                    BasicTextField(
                                        value = inputs[name] ?: "",
                                        onValueChange = { v -> inputs[name] = v.filter { c -> c.isDigit() || c == '.' } },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.tabular.copy(
                                            color = colors.onSurface,
                                            textAlign = TextAlign.End,
                                        ),
                                        cursorBrush = SolidColor(accentPrimary),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.width(110.dp).focusRequester(fr),
                                        decorationBox = { inner ->
                                            Box(
                                                contentAlignment = Alignment.CenterEnd,
                                                modifier = Modifier
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(colors.onSurface.copy(alpha = 0.06f))
                                                    .border(0.7.dp, colors.onSurface.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 12.dp),
                                            ) {
                                                if ((inputs[name] ?: "").isEmpty()) {
                                                    Text(
                                                        text = when (mode) {
                                                            SplitMode.PERCENT -> "0%"
                                                            SplitMode.SHARES -> "0"
                                                            else -> "0"
                                                        },
                                                        style = MaterialTheme.typography.bodyMedium.tabular,
                                                        color = colors.onSurfaceVariant.copy(alpha = 0.5f),
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                    )
                                }
                                if (mode == SplitMode.EQUAL) SpoilerMoneyText(
                                    amount = allocation.getOrElse(idx) { 0L } / 100.0,
                                    masked = masked,
                                    style = MaterialTheme.typography.bodyMedium.tabular,
                                    color = if (name == me) colors.onSurfaceVariant else colors.onSurface,
                                )
                            }
                            if (idx < participants.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = colors.outlineVariant.copy(alpha = if (ext.isDark) 0.25f else 0.35f),
                                )
                            }
                        }
                    }
                }
                // 未分配金額：分配完成時改成主色
                if (mode != SplitMode.EQUAL && totalMinor > 0L) {
                    val balanced = left == 0L
                    Text(
                        text = when {
                            balanced -> strings.tr("已分配完成", "All assigned", "配分完了")
                            left > 0L -> strings.tr("尚未分配 ", "Unassigned ", "未配分 ") + strings.money(left / 100.0)
                            else -> strings.tr("超過 ", "Over by ", "超過 ") + strings.money(-left / 100.0)
                        },
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = when {
                            balanced -> accentPrimary
                            left > 0L -> colors.onSurfaceVariant
                            else -> colors.error
                        },
                        modifier = Modifier.align(Alignment.End),
                    )
                }
                Button(
                    onClick = {
                        if (canSave) {
                            haptics.confirm()
                            onAddSplit(
                                titleInput.trim(),
                                totalMinor,
                                friendShares,
                                paidBy.takeIf { it != me },
                                myShareMinor,
                                payAccount,
                            )
                            showNewSplitSheet = false
                        }
                    },
                    enabled = canSave,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentPrimary,
                        contentColor = accentOnPrimary,
                        disabledContainerColor = accentPrimary.copy(alpha = 0.3f),
                        disabledContentColor = accentOnPrimary.copy(alpha = 0.6f),
                    ),
                ) {
                    Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showSplitManager) {
        SplitManagerModal(
            friends = state.friends,
            onAddFriend = onAddSplitFriend,
            onRenameFriend = onRenameSplitFriend,
            onDeleteFriend = onDeleteSplitFriend,
            onOpenCloudFriends = onOpenCloudFriends ?: {
                showSplitManager = false
                showFriendQrSheet = true
            },
            cloudFriends = state.cloudFriends,
            onUseCloudFriend = onUseCloudFriend,
            onLinkCloudFriend = onLinkCloudFriend,
            onDismiss = { showSplitManager = false },
        )
    }

    usingCloudFriend?.let { cf ->
        GlassModalSheet(onDismissRequest = { usingCloudFriend = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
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
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = null,
                                tint = accentPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Text(
                        text = strings.tr("設為分帳好友", "Use as Split Friend", "割り勘フレンドに追加"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, lineHeight = 28.sp),
                        color = colors.onSurface,
                    )
                }
                Text(
                    text = strings.tr(
                        "將建立「${cf.name}」的同步分帳帳戶，可依習慣修改顯示名稱。",
                        "Create & auto-sync a split account for ${cf.name}. You can rename it below.",
                        "${cf.name} の同期用アカウントを作成します。表示名は変更できます。",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = cloudDirectNameDraft,
                    onValueChange = { cloudDirectNameDraft = it },
                    label = { Text(strings.tr("顯示名稱", "Display Name", "表示名")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentPrimary,
                        unfocusedBorderColor = colors.outline.copy(alpha = 0.45f),
                        focusedLabelColor = accentPrimary,
                        unfocusedLabelColor = colors.onSurfaceVariant,
                        cursorColor = accentPrimary,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        focusedContainerColor = Color.White.copy(alpha = if (ext.isDark) 0.06f else 0.56f),
                        unfocusedContainerColor = Color.White.copy(alpha = if (ext.isDark) 0.04f else 0.42f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { usingCloudFriend = null },
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface)
                    }
                    Button(
                        enabled = cloudDirectNameDraft.trim().isNotEmpty(),
                        onClick = {
                            onUseCloudFriend(cf, cloudDirectNameDraft.trim())
                            linkTick++
                            haptics.confirm()
                            usingCloudFriend = null
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = accentOnPrimary,
                            disabledContainerColor = accentPrimary.copy(alpha = if (ext.isDark) 0.24f else 0.28f),
                            disabledContentColor = accentOnPrimary.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text(strings.tr("建立並同步", "Create & Sync", "作成して同期"), fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    linkingCloudFriend?.let { cf ->
        val currentLinkedId = remember(cf.uid, linkTick) { Friends.personOf(cf.uid) }
        GlassModalSheet(onDismissRequest = { linkingCloudFriend = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetTitle(
                    title = strings.tr("變更同步對象", "Change Sync Contact", "同期先を変更"),
                    subtitle = strings.tr(
                        "選擇要與雲端好友「${cf.name}」同步的本地對象",
                        "Choose which local contact syncs with ${cf.name}",
                        "${cf.name} と同期する相手を選択",
                    ),
                )
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                    ) {
                        state.friends.forEachIndexed { idx, acc ->
                            val isCurrent = acc.accountId == currentLinkedId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLinkCloudFriend(cf, acc.accountId)
                                        linkTick++
                                        haptics.confirm()
                                        linkingCloudFriend = null
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(accentPrimary.copy(alpha = if (isCurrent) 0.24f else 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = acc.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accentPrimary,
                                    )
                                }
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = accentPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (idx < state.friends.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    thickness = 0.5.dp,
                                    color = colors.outlineVariant.copy(alpha = 0.30f),
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { linkingCloudFriend = null },
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, glassEdgeBrush(ext.isDark)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(strings.tr("取消", "Cancel", "キャンセル"), color = colors.onSurface)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }

    // Add Friend / My Friend Code + QR + Share Modal
    if (showFriendQrSheet) {
        val myCode = state.myFriendCode
        val inviteUri = remember(myCode) {
            if (myCode.isNotBlank()) "ledgerly://friend/$myCode" else ""
        }
        val qrBitmap = remember(inviteUri) {
            if (inviteUri.isNotBlank()) generateQrBitmap(inviteUri, 360) else null
        }

        GlassModalSheet(
            onDismissRequest = { showFriendQrSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.tr("雲端好友與 QR Code", "Cloud Friends & QR", "クラウドの友だちと QR"),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                        color = colors.onSurface,
                    )
                    if (state.friendSyncBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accentPrimary,
                        )
                    }
                }

                // My Code & QR Card
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.cloudUser == null) {
                            Text(
                                text = if (isZh) {
                                    "登入 Google 雲端帳號後，即可產生你的 6 碼好友代碼與 QR Code，跨手機即時同步分帳。"
                                } else {
                                    "Sign in with Google to generate your friend code and QR for cloud split sync."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    haptics.confirm()
                                    onCloudSignIn()
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentPrimary,
                                    contentColor = accentOnPrimary,
                                ),
                            ) {
                                Text(
                                    text = strings.tr("登入 Google 雲端帳號", "Sign in with Google", "Google でログイン"),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        } else {
                            Text(
                                text = strings.tr("我的好友代碼", "My Friend Code", "自分の友だちコード"),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                text = myCode.ifBlank { "------" },
                                style = MaterialTheme.typography.headlineMedium.tabular.copy(
                                    letterSpacing = 4.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = accentPrimary,
                            )
                            if (qrBitmap != null) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(156.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            bitmap = qrBitmap,
                                            contentDescription = "Friend QR Code",
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SlimActionPill(
                                    onClick = {
                                        if (myCode.isNotBlank()) {
                                            haptics.selection()
                                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Ledgerly Friend Code", myCode))
                                            onShowMessage(strings.tr("已複製好友代碼：$myCode", "Copied code: $myCode", "コードをコピーしました：$myCode"))
                                        }
                                    },
                                    containerColor = glassPillTint,
                                    horizontalPadding = 14.dp,
                                    verticalPadding = 10.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = strings.tr("複製代碼", "Copy Code", "コードをコピー"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSurface,
                                    )
                                }

                                SlimActionPill(
                                    onClick = {
                                        if (myCode.isNotBlank()) {
                                            haptics.confirm()
                                            val shareText = "${strings.tr("來 Ledgerly 一起記分帳！好友代碼", "Join me on Ledgerly split ledger! Code", "Ledgerlyで割り勘しましょう！コード")}: $myCode\n$inviteUri"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            ctx.startActivity(
                                                Intent.createChooser(
                                                    sendIntent,
                                                    strings.tr("分享好友邀請", "Share Friend Invite", "友だち招待を共有"),
                                                ),
                                            )
                                        }
                                    },
                                    containerColor = accentPrimary,
                                    horizontalPadding = 14.dp,
                                    verticalPadding = 10.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        tint = accentOnPrimary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = strings.tr("分享邀請", "Share Invite", "招待を共有"),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentOnPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Enter Friend Code or Scan QR
                FrostedGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SplitFrostedField(
                            label = strings.tr("輸入好友代碼或連結", "Enter Friend Code or Link", "友だちコードまたはリンクを入力"),
                            placeholder = strings.tr("例如：A7K9M2", "e.g. A7K9M2", "例：A7K9M2"),
                            value = friendCodeInput,
                            onValueChange = { friendCodeInput = it.uppercase() },
                            capitalization = KeyboardCapitalization.Characters,
                            useTabular = true,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SlimActionPill(
                                onClick = {
                                    haptics.selection()
                                    val options = GmsBarcodeScannerOptions.Builder()
                                        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                                        .enableAutoZoom()
                                        .build()
                                    GmsBarcodeScanning.getClient(ctx, options).startScan()
                                        .addOnSuccessListener { barcode ->
                                            val raw = barcode.rawValue.orEmpty()
                                            if (raw.isNotBlank()) {
                                                friendCodeInput = raw
                                                if (state.cloudUser == null) {
                                                    onShowMessage(strings.tr("請先登入 Google 雲端帳號再加入好友", "Please sign in first", "友だち追加の前に Google にログインしてください"))
                                                } else {
                                                    onAddFriendByCode(raw)
                                                }
                                            }
                                        }
                                        .addOnFailureListener {
                                            onShowMessage(strings.tr("未偵測到 QR Code 或掃碼服務不可用", "QR scan cancelled or unavailable", "QR コードが読み取れないか、スキャンが使えません"))
                                        }
                                },
                                containerColor = glassPillTint,
                                horizontalPadding = 14.dp,
                                verticalPadding = 10.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = null,
                                    tint = accentPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = strings.tr("掃描 QR", "Scan QR", "QR を読み取る"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurface,
                                )
                            }

                            SlimActionPill(
                                onClick = {
                                    if (state.cloudUser == null) {
                                        onShowMessage(strings.tr("請先登入 Google 雲端帳號再加入好友", "Please sign in first", "友だち追加の前に Google にログインしてください"))
                                        return@SlimActionPill
                                    }
                                    if (friendCodeInput.isNotBlank()) {
                                        haptics.confirm()
                                        onAddFriendByCode(friendCodeInput)
                                    }
                                },
                                containerColor = accentPrimary,
                                horizontalPadding = 14.dp,
                                verticalPadding = 10.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = null,
                                    tint = accentOnPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = strings.tr("加為好友", "Add Friend", "友だちに追加"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentOnPrimary,
                                )
                            }
                        }
                    }
                }

                if (connectedCloudFriends.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.tr("雲端好友列表", "Cloud Friends", "クラウドの友だち"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        FrostedGlassCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                connectedCloudFriends.forEachIndexed { idx, friend ->
                                    val linkedId = remember(friend.uid, linkTick) { Friends.personOf(friend.uid) }
                                    val linkedAcc = remember(state.friends, linkedId) {
                                        state.friends.firstOrNull { it.accountId == linkedId }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                        ) {
                                            Text(
                                                text = friend.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = when {
                                                    linkedAcc != null -> strings.tr("已同步：${linkedAcc.name}", "Synced: ${linkedAcc.name}", "同期済み：${linkedAcc.name}")
                                                    friend.accepted -> strings.tr("已互連 · 未加入分帳對象", "Connected · ready for splits", "接続済み・未紐付け")
                                                    else -> strings.tr("已送出邀請，等待對方確認", "Invite pending", "招待済み、承認待ち")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (friend.accepted) accentPrimary else colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        var askRemove by remember(friend) { mutableStateOf(false) }
                                        if (askRemove) com.enwei.ledgerly.ui.components.ConfirmDeleteDialog(
                                            title = strings.tr("移除好友「${friend.name}」？", "Remove ${friend.name}?", "${friend.name} を削除しますか？"),
                                            message = strings.tr("之後不會再同步彼此的分帳，已記下的紀錄會保留。", "Shared splits stop syncing; existing entries stay.", "同期は止まりますが記録は残ります。"),
                                            confirmLabel = strings.tr("移除", "Remove", "削除"),
                                            onConfirm = { onRemoveFriendRequest(friend) },
                                            onDismiss = { askRemove = false },
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (friend.accepted && linkedAcc == null) {
                                                SlimActionPill(
                                                    onClick = {
                                                        cloudDirectNameDraft = friend.name
                                                        usingCloudFriend = friend
                                                    },
                                                    containerColor = accentPrimary,
                                                    horizontalPadding = 10.dp,
                                                    verticalPadding = 5.dp,
                                                ) {
                                                    Text(
                                                        text = strings.tr("直接使用", "Use", "使う"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentOnPrimary,
                                                    )
                                                }
                                            }
                                            if (friend.accepted && state.friends.isNotEmpty()) {
                                                SlimActionPill(
                                                    onClick = { linkingCloudFriend = friend },
                                                    containerColor = glassPillTint,
                                                    horizontalPadding = 9.dp,
                                                    verticalPadding = 5.dp,
                                                ) {
                                                    Text(
                                                        text = if (linkedAcc == null) strings.tr("連結", "Link", "紐付け") else strings.tr("改連結", "Relink", "変更"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurface,
                                                    )
                                                }
                                            }
                                            SlimActionPill(
                                                onClick = {
                                                    haptics.selection()
                                                    askRemove = true
                                                },
                                                containerColor = glassPillTint,
                                                horizontalPadding = 10.dp,
                                                verticalPadding = 5.dp,
                                            ) {
                                                Text(
                                                    text = strings.tr("移除", "Remove", "削除"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                    if (idx < connectedCloudFriends.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            thickness = 0.5.dp,
                                            color = colors.outlineVariant.copy(alpha = 0.25f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (pickingDateTarget != 0) {
        val isStart = pickingDateTarget == 1
        ThemedDatePickerDialog(
            initialDate = if (isStart) customStartDate else customEndDate,
            title = if (isStart) (strings.tr("選擇開始日期", "Start Date", "開始日を選択")) else (strings.tr("選擇結束日期", "End Date", "終了日を選択")),
            isZh = isZh,
            onDismiss = { pickingDateTarget = 0 },
            onConfirm = { picked ->
                if (isStart) customStartDate = picked else customEndDate = picked
                pickingDateTarget = 0
            },
        )
    }
}

@Composable
private fun SplitFrostedField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    useTabular: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accent = if (ext.isDark) ext.brandLime else colors.primary
    var isFocused by remember { mutableStateOf(false) }

    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.012f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "split_field_scale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) {
            accent
        } else if (ext.isDark) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.70f)
        },
        animationSpec = tween(180),
        label = "split_field_border",
    )
    val fillColor by animateColorAsState(
        targetValue = if (isFocused) {
            if (ext.isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.72f)
        } else {
            if (ext.isDark) Color.White.copy(alpha = 0.065f) else Color.White.copy(alpha = 0.48f)
        },
        animationSpec = tween(180),
        label = "split_field_fill",
    )

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = (if (useTabular) MaterialTheme.typography.bodyLarge.tabular else MaterialTheme.typography.bodyMedium)
                .copy(color = colors.onSurface, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(accent),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(fillColor)
                        .border(width = if (isFocused) 1.3.dp else 0.85.dp, color = borderColor, shape = RoundedCornerShape(15.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        FitText(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.62f),
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): ImageBitmap? = runCatching {
    val hints = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
    bmp.asImageBitmap()
}.getOrNull()
