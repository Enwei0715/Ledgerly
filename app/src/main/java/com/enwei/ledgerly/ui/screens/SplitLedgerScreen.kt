package com.enwei.ledgerly.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.data.Friends
import com.enwei.ledgerly.ui.LedgerlyUiState
import com.enwei.ledgerly.ui.components.GlassFilterPill
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.components.HeaderGlassPill
import com.enwei.ledgerly.ui.components.LedgerlyEmptyState
import com.enwei.ledgerly.ui.components.SheetScaffold
import com.enwei.ledgerly.ui.components.SlimActionPill
import com.enwei.ledgerly.ui.components.SpoilerMoneyText
import com.enwei.ledgerly.ui.components.horizontalEdgeFeather
import com.enwei.ledgerly.ui.components.iconForKey
import com.enwei.ledgerly.ui.components.verticalEdgeFeather
import com.enwei.ledgerly.ui.components.verticalScrollbar
import com.enwei.ledgerly.ui.effects.FrostedGlassCard
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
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
    onAddSplit: (friendName: String, title: String, totalAmount: Double) -> Unit,
    onSettleAll: () -> Unit,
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
    var periodPickerOpen by remember { mutableStateOf(false) }
    var showNewSplitSheet by remember { mutableStateOf(false) }
    var showFriendQrSheet by remember { mutableStateOf(false) }
    var friendCodeInput by remember { mutableStateOf("") }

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

    val oneMonthCutoff = remember { LocalDate.now().minusMonths(1).toString() }
    val threeMonthCutoff = remember { LocalDate.now().minusMonths(3).toString() }
    val yearPrefix = remember { "${LocalDate.now().year}-" }
    val periodBadgeLabel = remember(splitRange, isZh, customStartDate, customEndDate) {
        when (splitRange) {
            "3M" -> if (isZh) "近 3 個月" else "3 Months"
            "YEAR" -> if (isZh) "今年" else "This Year"
            "ALL" -> if (isZh) "全部期間" else "All Time"
            "CUSTOM" -> {
                val lo = minOf(customStartDate, customEndDate)
                val hi = maxOf(customStartDate, customEndDate)
                "${lo.monthValue}/${lo.dayOfMonth}–${hi.monthValue}/${hi.dayOfMonth}"
            }
            else -> if (isZh) "近 1 個月" else "1 Month"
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
        onClose = onClose,
        headerExtra = {
            val chevronRot by animateFloatAsState(
                targetValue = if (periodPickerOpen) 180f else 0f,
                animationSpec = tween(durationMillis = 220),
                label = "split_period_chevron",
            )
            HeaderGlassPill(
                onClick = { periodPickerOpen = !periodPickerOpen },
                tint = colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.72f else 0.86f),
                borderHighlightAlpha = if (ext.isDark) 0.16f else 0.56f,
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
                FrostedGlassCard(
                    shape = RoundedCornerShape(18.dp),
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
                                "1M" to (if (isZh) "近1月" else "1M"),
                                "3M" to (if (isZh) "近3月" else "3M"),
                                "YEAR" to (if (isZh) "今年" else "Year"),
                                "ALL" to (if (isZh) "全部" else "All"),
                                "CUSTOM" to (if (isZh) "自訂" else "Custom"),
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SlimActionPill(
                                    onClick = {
                                        android.app.DatePickerDialog(
                                            ctx,
                                            { _, y, m, d -> customStartDate = LocalDate.of(y, m + 1, d) },
                                            customStartDate.year,
                                            customStartDate.monthValue - 1,
                                            customStartDate.dayOfMonth,
                                        ).show()
                                    },
                                    containerColor = colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.72f else 0.86f),
                                    horizontalPadding = 12.dp,
                                    verticalPadding = 7.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (isZh) "起 $customStartDate" else "From $customStartDate",
                                        style = MaterialTheme.typography.labelMedium.tabular,
                                        color = colors.onSurface,
                                    )
                                }
                                SlimActionPill(
                                    onClick = {
                                        android.app.DatePickerDialog(
                                            ctx,
                                            { _, y, m, d -> customEndDate = LocalDate.of(y, m + 1, d) },
                                            customEndDate.year,
                                            customEndDate.monthValue - 1,
                                            customEndDate.dayOfMonth,
                                        ).show()
                                    },
                                    containerColor = colors.surfaceContainerLow.copy(alpha = if (ext.isDark) 0.72f else 0.86f),
                                    horizontalPadding = 12.dp,
                                    verticalPadding = 7.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (isZh) "迄 $customEndDate" else "To $customEndDate",
                                        style = MaterialTheme.typography.labelMedium.tabular,
                                        color = colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) {
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(listState)
                .verticalEdgeFeather(
                    topFade = if (listState.canScrollBackward) 14.dp else 0.dp,
                    bottomFade = 0.dp,
                    fadeTop = listState.canScrollBackward,
                    fadeBottom = false,
                ),
            contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Net Friend Balance Hero (Card 1)
            item {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    showGlossyHighlight = true,
                    shadowElevation = if (ext.isDark) 4.dp else 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.netFriendBalance,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentPrimary,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = glassPillTint,
                                    ) {
                                        Text(
                                            text = when {
                                                allSettled -> strings.allSettled
                                                totalNet >= 0 -> strings.owedToYou
                                                else -> strings.youOwe
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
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

                            SlimActionPill(
                                onClick = { showNewSplitSheet = true },
                                containerColor = accentPrimary,
                                horizontalPadding = 14.dp,
                                verticalPadding = 8.dp,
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
                                    .height(40.dp)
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
                                        text = if (isZh) "加好友 / QR" else "Add / QR",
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
                                    .height(40.dp)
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
                                        text = if (isZh) "同步好友" else "Sync",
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

            // Incoming Friend Requests
            if (pendingRequests.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isZh) "好友邀請 (${pendingRequests.size})" else "Friend Requests (${pendingRequests.size})",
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
                                            Text(
                                                text = req.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (isZh) "想與你連結往來帳本" else "Wants to connect split ledger",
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
                                                text = if (isZh) "接受" else "Accept",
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

            if (state.friends.isNotEmpty()) {
                item {
                    val friendRowState = rememberLazyListState()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.friends,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        LazyRow(
                            state = friendRowState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalEdgeFeather(rightFade = 28.dp),
                            contentPadding = PaddingValues(end = 36.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(state.friends, key = { it.accountId }) { friend ->
                                val selected = selectedFriendId == friend.accountId
                                FrostedGlassCard(
                                    shape = RoundedCornerShape(18.dp),
                                    tint = if (selected) {
                                        colors.secondaryContainer.copy(alpha = if (ext.isDark) 0.72f else 0.86f)
                                    } else if (ext.isDark) {
                                        if (ext.brandLime == Color(0xFFE8ECEF)) Color.White.copy(alpha = 0.11f)
                                        else Color(0xFF1F2421).copy(alpha = 0.42f)
                                    } else {
                                        if (ext.brandLime == Color(0xFFE8ECEF)) Color.White.copy(alpha = 0.58f)
                                        else Color(0xFFF6F8F6).copy(alpha = 0.54f)
                                    },
                                    borderOverride = if (selected) BorderStroke(1.dp, accentPrimary) else null,
                                    modifier = Modifier
                                        .width(126.dp)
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
                                            Text(
                                                text = friend.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.recentSplits,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }

            if (visibleSplits.isEmpty()) {
                item {
                    LedgerlyEmptyState(
                        icon = Icons.Rounded.Group,
                        title = strings.emptySplitsTitle,
                        description = strings.emptySplitsDesc,
                        shimmerHint = strings.emptySplitsShimmer,
                        actionLabel = strings.splitBtn,
                        onAction = { showNewSplitSheet = true },
                    )
                }
            } else {
                item {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        showGlossyHighlight = true,
                        shadowElevation = if (ext.isDark) 2.dp else 6.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            visibleSplits.forEachIndexed { idx, split ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                            Text(
                                                text = cleanTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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

    // Frosted New Split Modal
    if (showNewSplitSheet) {
        var friendInput by remember { mutableStateOf(state.friends.firstOrNull()?.name ?: "") }
        var titleInput by remember { mutableStateOf("") }
        var totalInput by remember { mutableStateOf("") }

        GlassModalSheet(
            onDismissRequest = { showNewSplitSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isZh) "新增 50/50 均分帳款" else "New 50/50 Split",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                if (state.friends.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalEdgeFeather(rightFade = 24.dp),
                        contentPadding = PaddingValues(end = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.friends, key = { "chip_${it.accountId}" }) { f ->
                            GlassFilterPill(
                                label = f.name,
                                selected = friendInput.equals(f.name, ignoreCase = true),
                                onClick = {
                                    haptics.selection()
                                    friendInput = f.name
                                },
                            )
                        }
                    }
                }
                SplitFrostedField(
                    label = if (isZh) "朋友姓名 / 對象" else "Friend Name",
                    placeholder = if (isZh) "輸入朋友名稱或點上方選取" else "Enter or pick a friend",
                    value = friendInput,
                    onValueChange = { friendInput = it },
                )
                SplitFrostedField(
                    label = if (isZh) "消費項目" else "Expense Title",
                    placeholder = if (isZh) "例如：聚餐、計程車" else "e.g. Dinner, Taxi",
                    value = titleInput,
                    onValueChange = { titleInput = it },
                )
                SplitFrostedField(
                    label = if (isZh) "總金額（由你先墊付，系統自動均分一半）" else "Total Amount (split 50/50)",
                    placeholder = "0",
                    value = totalInput,
                    onValueChange = { totalInput = it.filter { c -> c.isDigit() || c == '.' } },
                    keyboardType = KeyboardType.Decimal,
                    useTabular = true,
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = {
                        val amt = totalInput.toDoubleOrNull() ?: 0.0
                        if (friendInput.isNotBlank() && amt > 0.0) {
                            haptics.confirm()
                            onAddSplit(friendInput.trim(), titleInput.trim(), amt)
                            showNewSplitSheet = false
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
                    Text(strings.saveLabel, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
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
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isZh) "雲端好友與 QR Code" else "Cloud Friends & QR",
                        style = MaterialTheme.typography.headlineSmall,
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
                                    text = if (isZh) "登入 Google 雲端帳號" else "Sign in with Google",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        } else {
                            Text(
                                text = if (isZh) "我的好友代碼" else "My Friend Code",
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
                                            onShowMessage(if (isZh) "已複製好友代碼：$myCode" else "Copied code: $myCode")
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
                                        text = if (isZh) "複製代碼" else "Copy Code",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.onSurface,
                                    )
                                }

                                SlimActionPill(
                                    onClick = {
                                        if (myCode.isNotBlank()) {
                                            haptics.confirm()
                                            val shareText = if (isZh) {
                                                "來 Ledgerly 一起記分帳！輸入好友代碼 $myCode 或點開連結加我為好友：\n$inviteUri"
                                            } else {
                                                "Join me on Ledgerly split ledger! Code: $myCode\n$inviteUri"
                                            }
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            ctx.startActivity(
                                                Intent.createChooser(
                                                    sendIntent,
                                                    if (isZh) "分享好友邀請" else "Share Friend Invite",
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
                                        text = if (isZh) "分享邀請" else "Share Invite",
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
                            label = if (isZh) "輸入好友代碼或連結" else "Enter Friend Code or Link",
                            placeholder = if (isZh) "例如：A7K9M2" else "e.g. A7K9M2",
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
                                                    onShowMessage(if (isZh) "請先登入 Google 雲端帳號再加入好友" else "Please sign in first")
                                                } else {
                                                    onAddFriendByCode(raw)
                                                }
                                            }
                                        }
                                        .addOnFailureListener {
                                            onShowMessage(if (isZh) "未偵測到 QR Code 或掃碼服務不可用" else "QR scan cancelled or unavailable")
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
                                    text = if (isZh) "掃描 QR" else "Scan QR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurface,
                                )
                            }

                            SlimActionPill(
                                onClick = {
                                    if (state.cloudUser == null) {
                                        onShowMessage(if (isZh) "請先登入 Google 雲端帳號再加入好友" else "Please sign in first")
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
                                    text = if (isZh) "加為好友" else "Add Friend",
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
                            text = if (isZh) "雲端好友列表" else "Cloud Friends",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        FrostedGlassCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                connectedCloudFriends.forEachIndexed { idx, friend ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                text = friend.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.onSurface,
                                            )
                                            Text(
                                                text = if (friend.accepted) {
                                                    if (isZh) "已同步共用帳本" else "Synced"
                                                } else {
                                                    if (isZh) "已送出邀請，等待對方確認" else "Invite pending"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (friend.accepted) accentPrimary else colors.onSurfaceVariant,
                                            )
                                        }
                                        SlimActionPill(
                                            onClick = {
                                                haptics.selection()
                                                onRemoveFriendRequest(friend)
                                            },
                                            containerColor = glassPillTint,
                                            horizontalPadding = 10.dp,
                                            verticalPadding = 5.dp,
                                        ) {
                                            Text(
                                                text = if (isZh) "移除" else "Remove",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
                                            )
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
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
