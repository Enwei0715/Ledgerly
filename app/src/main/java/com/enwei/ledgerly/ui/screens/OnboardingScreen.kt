package com.enwei.ledgerly.ui.screens

import com.enwei.ledgerly.ui.components.sheetListMaxHeight
import com.enwei.ledgerly.ui.components.sheetScroll
import com.enwei.ledgerly.ui.effects.glassEdgeBrush
import com.enwei.ledgerly.ui.components.FitText
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.net.Cloud
import com.enwei.ledgerly.ui.components.GlassModalSheet
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LiquidGlassBackdrop
import com.enwei.ledgerly.ui.effects.LiquidGlassSurface
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.ParticleMorphText
import com.enwei.ledgerly.ui.effects.WelcomeCoinStage
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.effects.rememberSoftKeyClickPlayer
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.LedgerlyThemePalette
import com.enwei.ledgerly.ui.theme.SupportedCurrencies
import com.enwei.ledgerly.ui.theme.SupportedLanguages
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Screen 0: Centered 3D coin drop welcome + tactile 3-step onboarding wizard.
 * Uses smooth crossfades & animated colors for zero-flash language/theme switching,
 * draggable sliding glass tracks with haptic detents, and airy RenderEffect frosted glass.
 */
@Composable
fun OnboardingScreen(
    settings: AppSettings,
    isDark: Boolean,
    cloudUser: Cloud.User? = null,
    onCloudSignIn: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalLedgerlyHaptics.current
    val prefs = remember(context) {
        context.getSharedPreferences("ledgerly_onboarding_profile", Context.MODE_PRIVATE)
    }

    var inWizard by rememberSaveable { mutableStateOf(false) }
    var wizardStep by rememberSaveable { mutableIntStateOf(1) }
    var replayTrigger by remember { mutableIntStateOf(0) }

    var displayName by rememberSaveable(cloudUser?.uid) {
        mutableStateOf(
            cloudUser?.name?.ifBlank { null }
                ?: prefs.getString("name", null).orEmpty(),
        )
    }
    var displayEmail by rememberSaveable(cloudUser?.uid) {
        mutableStateOf(
            cloudUser?.email?.ifBlank { null }
                ?: prefs.getString("email", null).orEmpty(),
        )
    }
    var googleSyncOn by rememberSaveable(cloudUser?.uid) {
        mutableStateOf(cloudUser != null)
    }

    val isZh = !com.enwei.ledgerly.ui.I18n.isEnglish(settings.language)

    BackHandler(enabled = inWizard) {
        haptics.tap()
        if (wizardStep > 1) {
            wizardStep--
        } else {
            inWizard = false
            replayTrigger++
        }
    }

    val topSafe = WindowInsets.statusBars.union(WindowInsets.displayCutout).asPaddingValues().calculateTopPadding()

    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) { backdropMod ->
        Box(modifier = backdropMod.fillMaxSize()) {
            OnboardingAmbientBackground(isDark = isDark)
            if (!inWizard) {
                WelcomeCoinStage(
                    replayTrigger = replayTrigger,
                    soundEnabled = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        AnimatedContent(
            targetState = inWizard,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(tween(260)) { if (targetState) 28 else -28 }) togetherWith
                    fadeOut(tween(180))
            },
            modifier = Modifier.fillMaxSize(),
            label = "onboarding_scene",
        ) { wizardActive ->
            if (!wizardActive) {
                WelcomeHeroScene(
                    isDark = isDark,
                    isZh = isZh,
                    topSafe = topSafe,
                    onStart = {
                        haptics.confirm()
                        wizardStep = 1
                        inWizard = true
                    },
                    onSkip = {
                        haptics.tap()
                        onFinish()
                    },
                )
            } else {
                OnboardingWizardScene(
                    step = wizardStep,
                    isDark = isDark,
                    isZh = isZh,
                    topSafe = topSafe,
                    settings = settings,
                    displayName = displayName,
                    displayEmail = displayEmail,
                    cloudUser = cloudUser,
                    googleSyncOn = googleSyncOn,
                    onNameChange = { displayName = it },
                    onEmailChange = { displayEmail = it },
                    onToggleCloudSync = {
                        if (cloudUser == null) {
                            onCloudSignIn()
                        } else {
                            googleSyncOn = !googleSyncOn
                        }
                    },
                    onUpdateSettings = onUpdateSettings,
                    onBack = {
                        haptics.tap()
                        if (wizardStep > 1) {
                            wizardStep--
                        } else {
                            inWizard = false
                            replayTrigger++
                        }
                    },
                    onNext = {
                        haptics.toggle()
                        // 看過預算這一步、沒有再調整就按下一步：記下畫面上顯示的金額，之後看到的預算才會一致
                        if (wizardStep == 2 && 0L !in settings.budgets) onUpdateSettings { st ->
                            if (0L in st.budgets) st else st.copy(budgets = st.budgets + (0L to 48000_00L))
                        }
                        if (wizardStep < 3) wizardStep++
                    },
                    onSkip = {
                        haptics.tap()
                        onFinish()
                    },
                    onFinish = {
                        haptics.confirm()
                        prefs.edit()
                            .putString("name", displayName.trim())
                            .putString("email", displayEmail.trim())
                            .putBoolean("google_sync", cloudUser != null && googleSyncOn)
                            .apply()
                        onFinish()
                    },
                )
            }
        }
    }
}

@Composable
private fun OnboardingAmbientBackground(isDark: Boolean) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val baseColor by animateColorAsState(
        targetValue = colors.background,
        animationSpec = tween(320),
        label = "ambient_base",
    )
    val blob1 by animateColorAsState(
        targetValue = ext.brandLime.copy(alpha = if (isDark) 0.17f else 0.22f),
        animationSpec = tween(320),
        label = "ambient_blob1",
    )
    val blob2 by animateColorAsState(
        targetValue = colors.secondary.copy(alpha = if (isDark) 0.16f else 0.20f),
        animationSpec = tween(320),
        label = "ambient_blob2",
    )
    val blob3 by animateColorAsState(
        targetValue = colors.tertiary.copy(alpha = if (isDark) 0.13f else 0.18f),
        animationSpec = tween(320),
        label = "ambient_blob3",
    )
    val blob4 by animateColorAsState(
        targetValue = colors.primary.copy(alpha = if (isDark) 0.14f else 0.16f),
        animationSpec = tween(320),
        label = "ambient_blob4",
    )

    Canvas(modifier = Modifier.fillMaxSize().background(baseColor)) {
        val w = size.width
        val h = size.height
        val maxDim = maxOf(w, h)
        val blobs = listOf(
            Triple(Offset(w * 0.14f, h * 0.12f), maxDim * 0.56f, blob1),
            Triple(Offset(w * 0.86f, h * 0.20f), maxDim * 0.50f, blob2),
            Triple(Offset(w * 0.78f, h * 0.76f), maxDim * 0.56f, blob3),
            Triple(Offset(w * 0.18f, h * 0.84f), maxDim * 0.52f, blob4),
        )
        blobs.forEach { (center, radius, color) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color, color.copy(alpha = 0f)),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
    }
}

@Composable
private fun glassFrostedTint(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.58f)

@Composable
private fun glassSubtlePillTint(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.48f)

@Composable
private fun glassInputTint(isDark: Boolean): Color =
    if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.52f)

@Composable
private fun glassBorderAlpha(isDark: Boolean): Float = if (isDark) 0.12f else 0.48f

@Composable
private fun WelcomeHeroScene(
    isDark: Boolean,
    isZh: Boolean,
    topSafe: Dp,
    onStart: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val featureTint = if (isDark) ext.brandLime else colors.primary

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactWidth = maxWidth < 380.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp)
                .padding(top = topSafe + 4.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
        ) {
            // Subtle top-right Skip action with tactile bounce
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                    .pressableScale(
                        pressedScale = 0.92f,
                        shape = CircleShape,
                        haptic = HapticStyle.LIGHT_IMPACT,
                        onClick = onSkip,
                    )
                    .padding(horizontal = 8.dp)
                    .testTag("onboarding_skip_btn"),
            ) {
                Text(
                    text = strings.tr("略過", "Skip", "スキップ"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium,
                )
            }

            // Editorial Hero lowered slightly for harmonious vertical rhythm above centered 3D coin
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (compactWidth) 72.dp else 86.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = strings.tr("歡迎來到", "WELCOME TO", "ようこそ"),
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (strings.languageCode in listOf(1, 3, 4)) 2.5.sp else 1.8.sp,
                    color = if (isDark) ext.brandLime.copy(alpha = 0.88f) else colors.primary.copy(alpha = 0.88f),
                )

                Spacer(Modifier.height(6.dp))

                ShimmerTitleText(
                    text = strings.tr("帳理 Ledgerly", "Ledgerly", "Ledgerly"),
                    isDark = isDark,
                    fontSize = if (compactWidth) 32.sp else 36.sp,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = strings.tr("簡單記帳，把時間留給重要的人事物", "Simple bookkeeping, more time for what matters", "シンプル記帳で、大切なことに時間を"),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (compactWidth) 14.5.sp else 15.5.sp,
                        lineHeight = 22.sp,
                    ),
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 316.dp),
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FeatureGlassBadge(
                        icon = Icons.Rounded.Bolt,
                        label = strings.tr("單手快記", "Quick Log", "片手記録"),
                        tint = featureTint,
                        isDark = isDark,
                    )
                    FeatureGlassBadge(
                        icon = Icons.Rounded.Shield,
                        label = strings.tr("預算守護", "Budget", "予算管理"),
                        tint = featureTint,
                        isDark = isDark,
                    )
                    FeatureGlassBadge(
                        icon = Icons.AutoMirrored.Rounded.ShowChart,
                        label = strings.tr("投資追蹤", "Stocks", "株式"),
                        tint = featureTint,
                        isDark = isDark,
                    )
                }
            }

            // Single Dominant Primary CTA with tactile spring press bounce
            Surface(
                shape = CircleShape,
                color = if (isDark) ext.brandLime else ext.brandForest,
                shadowElevation = if (isDark) 6.dp else 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .pressableScale(
                        pressedScale = 0.955f,
                        shape = CircleShape,
                        haptic = HapticStyle.CONFIRM,
                        onClick = onStart,
                    )
                    .testTag("onboarding_next_btn"),
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 15.dp, horizontal = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ctaFg = if (isDark) ext.brandForest else Color.White
                    Text(
                        text = strings.tr("開始使用", "Get Started", "はじめる"),
                        style = MaterialTheme.typography.titleMedium,
                        color = ctaFg,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = ctaFg,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShimmerTitleText(
    text: String,
    isDark: Boolean,
    fontSize: TextUnit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val transition = rememberInfiniteTransition(label = "shimmer_title")
    val phase by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_phase",
    )

    val stops = if (isDark) {
        listOf(colors.onBackground, ext.brandLime, Color.White, ext.brandLime, colors.onBackground)
    } else {
        listOf(colors.onBackground, colors.primary, ext.brandForest, colors.primary, colors.onBackground)
    }

    val brush = Brush.linearGradient(
        colors = stops,
        start = Offset(phase * 520f - 220f, 0f),
        end = Offset(phase * 520f + 220f, 80f),
    )

    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall.copy(
            brush = brush,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
        ),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun FeatureGlassBadge(
    icon: ImageVector,
    label: String,
    tint: Color,
    isDark: Boolean,
) {
    LiquidGlassSurface(
        shape = CircleShape,
        tint = glassSubtlePillTint(isDark),
        blurRadius = 12.dp,
        borderHighlightAlpha = if (isDark) 0.08f else 0.36f,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = tint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun OnboardingWizardScene(
    step: Int,
    isDark: Boolean,
    isZh: Boolean,
    topSafe: Dp,
    settings: AppSettings,
    displayName: String,
    displayEmail: String,
    cloudUser: Cloud.User?,
    googleSyncOn: Boolean,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onToggleCloudSync: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            focusManager.clearFocus(force = true)
        }
        wasImeVisible = isImeVisible
    }

    val activeAccentText = if (isDark) ext.brandLime else colors.primary
    val progress by animateFloatAsState(
        targetValue = step / 3f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "wizard_progress",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusManager.clearFocus() },
    ) {
        val tallScreen = maxHeight > 700.dp
        val contentSpacing = if (tallScreen) 16.dp else 12.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp)
                .padding(top = topSafe + 4.dp)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Borderless progress header with glyph particle morph on language change
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ParticleMorphText(
                            text = "${strings.tr("步驟", "Step", "ステップ")} ",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = activeAccentText,
                        )
                        StepKnockOffDigit(
                            step = step,
                            style = MaterialTheme.typography.labelLarge.tabular.copy(fontWeight = FontWeight.Bold),
                            color = activeAccentText,
                        )
                        Text(
                            text = " / 3",
                            style = MaterialTheme.typography.labelLarge.tabular.copy(fontWeight = FontWeight.SemiBold),
                            color = activeAccentText,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.CenterEnd,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                            .pressableScale(
                                pressedScale = 0.92f,
                                shape = CircleShape,
                                haptic = HapticStyle.LIGHT_IMPACT,
                                onClick = onSkip,
                            )
                            .padding(horizontal = 6.dp)
                            .testTag("onboarding_skip_btn"),
                    ) {
                        ParticleMorphText(
                            text = strings.tr("略過", "Skip", "スキップ"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurfaceVariant.copy(alpha = 0.85f),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(glassSubtlePillTint(isDark)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(activeAccentText),
                    )
                }
            }

            // Scrollable Step Content (applies imePadding + bottom edge feather fade when IME open)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        if (isImeVisible) {
                            val fadeH = 16.dp.toPx()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black,
                                    1f to Color.Transparent,
                                    startY = (size.height - fadeH).coerceAtLeast(0f),
                                    endY = size.height,
                                ),
                                topLeft = Offset(0f, (size.height - fadeH).coerceAtLeast(0f)),
                                size = Size(size.width, fadeH.coerceAtMost(size.height)),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { if (forward) it / 8 else -it / 8 }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { if (forward) -it / 10 else it / 10 })
                    },
                    modifier = Modifier.fillMaxSize(),
                    label = "wizard_step_content",
                ) { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .sheetScroll()
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(contentSpacing),
                    ) {
                        when (currentStep) {
                            1 -> WizardStepOne(
                                isDark = isDark,
                                isZh = isZh,
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                            2 -> WizardStepTwo(
                                isDark = isDark,
                                isZh = isZh,
                                settings = settings,
                                onUpdateSettings = onUpdateSettings,
                            )
                            else -> WizardStepThree(
                                isDark = isDark,
                                isZh = isZh,
                                settings = settings,
                                displayName = displayName,
                                displayEmail = displayEmail,
                                cloudUser = cloudUser,
                                googleSyncOn = googleSyncOn,
                                onNameChange = onNameChange,
                                onEmailChange = onEmailChange,
                                onToggleCloudSync = onToggleCloudSync,
                            )
                        }
                    }
                }
            }

            // One-Handed Side-by-Side Footer (hides cleanly when IME opens so cards stay unclipped)
            AnimatedVisibility(
                visible = !isImeVisible,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(100)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                LiquidGlassSurface(
                    shape = CircleShape,
                    tint = glassSubtlePillTint(isDark),
                    blurRadius = 16.dp,
                    borderHighlightAlpha = glassBorderAlpha(isDark),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .height(52.dp)
                        .pressableScale(
                            pressedScale = 0.95f,
                            shape = CircleShape,
                            haptic = HapticStyle.LIGHT_IMPACT,
                            onClick = onBack,
                        )
                        .testTag("onboarding_back_btn"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(17.dp),
                            )
                            ParticleMorphText(
                                text = strings.tr("上一步", "Back", "戻る"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isDark) ext.brandLime else ext.brandForest,
                    shadowElevation = if (isDark) 4.dp else 8.dp,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .pressableScale(
                            pressedScale = 0.955f,
                            shape = CircleShape,
                            haptic = if (step == 3) HapticStyle.CONFIRM else HapticStyle.TOGGLE,
                            onClick = if (step < 3) onNext else onFinish,
                        )
                        .testTag(if (step == 3) "onboarding_finish_btn" else "onboarding_next_btn"),
                ) {
                    val primaryFg = if (isDark) ext.brandForest else Color.White
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ParticleMorphText(
                            text = if (step == 3) {
                                strings.tr("完成", "Done", "完了")
                            } else {
                                strings.tr("下一步", "Next", "次へ")
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = primaryFg,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(7.dp))
                        Icon(
                            imageVector = if (step == 3) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = primaryFg,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Reusable tactile sliding frosted-glass track supporting both 1:1 horizontal drag and tap
 * with spring thumb motion and crisp haptic detents.
 */
@Composable
private fun <T> SlidingGlassSegmentTrack(
    options: List<T>,
    selectedIndex: Int,
    isDark: Boolean,
    activeBg: Color,
    activeFg: Color,
    onSelect: (Int, T) -> Unit,
    itemContent: @Composable (item: T, selected: Boolean, contentColor: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalLedgerlyHaptics.current
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    var dragDeltaPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    val count = options.size.coerceAtLeast(1)
    val padPx = with(density) { 4.dp.toPx() }
    val slotPx = ((trackWidthPx - padPx * 2f) / count).coerceAtLeast(1f)
    val maxOffsetPx = padPx + slotPx * (count - 1)
    val restX = padPx + slotPx * selectedIndex.coerceIn(0, count - 1)
    val dragX = (restX + dragDeltaPx).coerceIn(padPx, maxOffsetPx)

    val animatedThumbX by animateFloatAsState(
        targetValue = if (dragging) dragX else restX,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 650f),
        label = "sliding_segment_thumb",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(CircleShape)
            .background(glassInputTint(isDark))
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(selectedIndex, trackWidthPx, count) {
                detectTapGestures { offset ->
                    val slotW = size.width.toFloat() / count
                    val idx = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                    if (idx != selectedIndex) {
                        haptics.toggle()
                        onSelect(idx, options[idx])
                    }
                }
            }
            .pointerInput(selectedIndex, trackWidthPx, count) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        dragDeltaPx = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragDeltaPx += dragAmount
                    },
                    onDragEnd = {
                        val finalX = (restX + dragDeltaPx).coerceIn(padPx, maxOffsetPx)
                        val idx = ((finalX - padPx + slotPx * 0.5f) / slotPx).toInt().coerceIn(0, count - 1)
                        dragging = false
                        dragDeltaPx = 0f
                        if (idx != selectedIndex) {
                            haptics.toggle()
                            onSelect(idx, options[idx])
                        }
                    },
                    onDragCancel = {
                        dragging = false
                        dragDeltaPx = 0f
                    },
                )
            },
    ) {
        if (trackWidthPx > 0f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedThumbX.roundToInt(), padPx.roundToInt()) }
                    .width(with(density) { slotPx.toDp() })
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(activeBg),
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIndex
                val fg = if (isSelected) activeFg else colors.onSurface
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    itemContent(item, isSelected, fg)
                }
            }
        }
    }
}

@Composable
private fun WizardStepOne(
    isDark: Boolean,
    isZh: Boolean,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val activeRing = if (isDark) ext.brandLime else colors.primary
    val currentPalette = LedgerlyThemePalette.fromKey(settings.themePreset)
    val haptics = LocalLedgerlyHaptics.current
    val strings = LedgerlyStringsCurrent
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        ParticleMorphText(
            text = strings.tr("打造你的專屬外觀", "Personalize Your Look", "見た目をカスタマイズ"),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onBackground,
        )
        ParticleMorphText(
            text = strings.tr("選擇偏好的語言、幣別與外觀主題", "Pick your language, currency, and look", "言語、通貨、テーマを選択"),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        tint = glassFrostedTint(isDark),
        blurRadius = 24.dp,
        borderHighlightAlpha = glassBorderAlpha(isDark),
        shadowElevation = if (isDark) 4.dp else 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Interface Language Picker (full SupportedLanguages)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ParticleMorphText(
                    text = strings.tr("介面語言", "Interface Language", "表示言語"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurfaceVariant,
                )
                val currentLangName = SupportedLanguages.firstOrNull { it.code == settings.language }?.nativeName
                    ?: "繁體中文"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = glassInputTint(isDark),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (isDark) 0.14f else 0.58f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressableScale(
                            pressedScale = 0.97f,
                            shape = RoundedCornerShape(16.dp),
                            haptic = HapticStyle.TOGGLE,
                            onClick = { showLanguageSheet = true },
                        )
                        .testTag("onboarding_lang_selector"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ParticleMorphText(
                            text = currentLangName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // 2. Default Currency Picker (full SupportedCurrencies)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ParticleMorphText(
                    text = strings.tr("預設幣別", "Default Currency", "既定の通貨"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurfaceVariant,
                )
                val currentCurrencyLabel = SupportedCurrencies
                    .firstOrNull { it.code.equals(settings.baseCurrency, ignoreCase = true) }?.label
                    ?: "TWD (NT$)"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = glassInputTint(isDark),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = if (isDark) 0.14f else 0.58f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pressableScale(
                            pressedScale = 0.97f,
                            shape = RoundedCornerShape(16.dp),
                            haptic = HapticStyle.TOGGLE,
                            onClick = { showCurrencySheet = true },
                        )
                        .testTag("onboarding_currency_selector"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ParticleMorphText(
                            text = currentCurrencyLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // 3. Appearance Mode (System / Light / Dark)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ParticleMorphText(
                    text = strings.tr("外觀主題", "Appearance", "テーマ"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to Pair(
                            strings.tr("跟隨系統", "System", "システム"),
                            Icons.Rounded.AutoAwesome,
                        ),
                        1 to Pair(
                            strings.tr("淺色玻璃", "Light", "ライト"),
                            Icons.Rounded.LightMode,
                        ),
                        2 to Pair(
                            strings.tr("深色玻璃", "Dark", "ダーク"),
                            Icons.Rounded.DarkMode,
                        ),
                    ).forEach { (modeCode, meta) ->
                        val selected = settings.themeMode == modeCode
                        val pillScale by animateFloatAsState(
                            targetValue = if (selected) 1.0f else 0.985f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                            label = "ob_theme_mode_scale_$modeCode",
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                if (isDark) activeRing.copy(alpha = 0.14f) else activeRing.copy(alpha = 0.10f)
                            } else {
                                glassInputTint(isDark)
                            },
                            border = if (selected) BorderStroke(1.35.dp, activeRing) else null,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 52.dp)
                                .graphicsLayer {
                                    scaleX = pillScale
                                    scaleY = pillScale
                                }
                                .pressableScale(
                                    pressedScale = 0.95f,
                                    shape = RoundedCornerShape(16.dp),
                                    haptic = HapticStyle.TOGGLE,
                                    onClick = { onUpdateSettings { it.copy(themeMode = modeCode) } },
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = meta.second,
                                    contentDescription = null,
                                    tint = if (selected) activeRing else colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                ParticleMorphText(
                                    text = meta.first,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant.copy(alpha = 0.25f))

            // 4. Theme Color Palette integrated into Step 1 to fill empty lower space cleanly
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ParticleMorphText(
                    text = strings.tr("主題色調", "Theme Color", "テーマカラー"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.onSurfaceVariant,
                )
                ThemePaletteGrid(
                    selected = currentPalette,
                    onSelect = { chosen ->
                        onUpdateSettings { it.copy(themePreset = chosen.key) }
                    },
                )
            }
        }
    }

    if (showLanguageSheet) {
        GlassModalSheet(
            onDismissRequest = { showLanguageSheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = strings.selectLanguageTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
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
                                val active = settings.language == lang.code
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        onUpdateSettings { it.copy(language = lang.code) }
                                        showLanguageSheet = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) colors.secondaryContainer else Color.White.copy(alpha = if (isDark) 0.06f else 0.56f),
                                    border = BorderStroke(
                                        0.85.dp,
                                        if (active) activeRing.copy(alpha = 0.58f) else Color.White.copy(alpha = if (isDark) 0.16f else 0.78f),
                                    ),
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
                                            color = colors.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = activeRing,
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
                    onClick = { showLanguageSheet = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"))
                }
            }
        }
    }

    if (showCurrencySheet) {
        GlassModalSheet(
            onDismissRequest = { showCurrencySheet = false },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = strings.tr("選擇預設幣別", "Select Currency", "通貨を選択"),
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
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
                                val active = settings.baseCurrency.equals(cur.code, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        onUpdateSettings { it.copy(baseCurrency = cur.code) }
                                        showCurrencySheet = false
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) colors.secondaryContainer else Color.White.copy(alpha = if (isDark) 0.06f else 0.56f),
                                    border = BorderStroke(
                                        0.85.dp,
                                        if (active) activeRing.copy(alpha = 0.58f) else Color.White.copy(alpha = if (isDark) 0.16f else 0.78f),
                                    ),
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
                                            color = colors.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (active) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = activeRing,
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
                    onClick = { showCurrencySheet = false },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(strings.tr("關閉", "Close", "閉じる"))
                }
            }
        }
    }
}

@Composable
private fun WizardStepTwo(
    isDark: Boolean,
    isZh: Boolean,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val activeBg = if (isDark) ext.brandLime else ext.brandForest
    val activeFg = if (isDark) ext.brandForest else Color.White

    val savedBudgetTw = ((settings.budgets[0L] ?: 48000_00L) / 100L).coerceAtLeast(1000L)
    var budgetText by remember(savedBudgetTw) { mutableStateOf(savedBudgetTw.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        ParticleMorphText(
            text = strings.tr("設定記帳節奏", "Set Your Pace", "記帳スタイルを設定"),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onBackground,
        )
        ParticleMorphText(
            text = strings.tr("調整每月預算、自動記帳與單手操作習慣", "Budget, auto-log, and hand preference", "予算・自動記帳・片手操作を調整"),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    LiquidGlassSurface(
        shape = RoundedCornerShape(24.dp),
        tint = glassFrostedTint(isDark),
        blurRadius = 24.dp,
        borderHighlightAlpha = glassBorderAlpha(isDark),
        shadowElevation = if (isDark) 4.dp else 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. Draggable Budget Wheel Picker
            val curSpec = SupportedCurrencies.firstOrNull {
                it.code.equals(settings.baseCurrency, ignoreCase = true)
            } ?: SupportedCurrencies.first()
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "${strings.tr("每月總預算上限", "Monthly Budget Cap", "月間予算上限")} (${curSpec.symbol})",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )

                BudgetWheelPicker(
                    currentBudget = savedBudgetTw,
                    isDark = isDark,
                    isZh = isZh,
                    activeBg = activeBg,
                    activeFg = activeFg,
                    onSelectBudget = { picked ->
                        budgetText = picked.toString()
                        onUpdateSettings { st -> st.copy(budgets = st.budgets + (0L to picked * 100L)) }
                    },
                )
            }

            // 2. Smart Logging toggle card
            if (com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT) Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = strings.tr("智慧記帳", "Smart Logging", "スマート記帳"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )

                // 通知自動記帳：開啟時若還沒有通知存取權，先說明再問要不要前往開啟（和設定頁一致）
                val ctxN = LocalContext.current
                var notifTick by remember { mutableIntStateOf(0) }
                val lifecycleOwnerN = androidx.lifecycle.compose.LocalLifecycleOwner.current
                androidx.compose.runtime.DisposableEffect(lifecycleOwnerN) {
                    val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) notifTick++ }
                    lifecycleOwnerN.lifecycle.addObserver(obs)
                    onDispose { lifecycleOwnerN.lifecycle.removeObserver(obs) }
                }
                val notifConnected = remember(notifTick) { com.enwei.ledgerly.notify.TxnNotificationListener.isEnabled(ctxN) }
                var askAccess by remember { mutableStateOf(false) }
                var showUnhide by remember { mutableStateOf(false) }
                OnboardingGlassToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.tr("通知自動記帳", "Notification Auto-Log", "通知自動記帳"),
                    subtitle = when {
                        !settings.featureNotif -> strings.tr("辨識刷卡與行動支付通知", "Detect card & e-pay alerts", "決済通知を自動検出")
                        notifConnected -> strings.tr("已取得通知讀取權限", "Notification access granted", "通知アクセス許可済み")
                        else -> strings.tr("還需要通知讀取權限，點一下前往開啟", "Needs notification access — tap to grant", "通知アクセス許可が必要です")
                    },
                    checked = settings.featureNotif && notifConnected,
                    isDark = isDark,
                    onCheckedChange = { checked ->
                        if (checked) {
                            onUpdateSettings { it.copy(featureNotif = true) }
                            if (!notifConnected) askAccess = true
                        } else onUpdateSettings { it.copy(featureNotif = false) }
                    },
                )
                if (com.enwei.ledgerly.ui.components.needsUnhide && settings.featureNotif) {
                    val unhidden = remember(notifTick, showUnhide) { com.enwei.ledgerly.net.AdbUnlock.granted(ctxN) }
                    OnboardingGlassToggleRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = com.enwei.ledgerly.ui.theme.FlavorText.unhideTitle(strings),
                        subtitle = com.enwei.ledgerly.ui.theme.FlavorText.unhideSubtitle(strings, unhidden),
                        checked = unhidden,
                        isDark = isDark,
                        onCheckedChange = {
                            onUpdateSettings { it.copy(unhidePromptSeen = true) }
                            showUnhide = true
                        },
                    )
                }
                if (showUnhide) com.enwei.ledgerly.ui.components.UnhideNotificationsSheet(onDismiss = { showUnhide = false })
                if (askAccess) {
                    com.enwei.ledgerly.ui.components.GlassAlertDialog(
                        onDismissRequest = { askAccess = false },
                        title = { Text(strings.tr("開啟通知讀取權限？", "Allow notification access?", "通知アクセスを許可しますか？")) },
                        text = {
                            Text(
                                strings.tr(
                                    "帳理需要讀取銀行與支付 App 的通知，才能自動幫你記帳。通知會先在手機上辨識；只有你開啟 AI 功能時，手機認不出來的通知才會傳給你選的 AI 服務判讀。要現在前往系統設定開啟嗎？",
                                    "Ledgerly reads bank and payment notifications to log them automatically. They are read on your phone first; only if you turn on AI are the ones it cannot read sent to the AI service you chose. Open system settings now?",
                                    "決済通知を読み取り自動で記帳します。まず端末内で解析し、AI 機能をオンにした場合のみ、読み取れない通知を選択した AI サービスに送信します。設定を開きますか？",
                                ),
                            )
                        },
                        confirmButton = {
                            androidx.compose.material3.Button(onClick = {
                                askAccess = false
                                com.enwei.ledgerly.notify.TxnNotificationListener.openSettings(ctxN)
                            }) { Text(strings.tr("前往開啟", "Open settings", "設定を開く")) }
                        },
                        dismissButton = {
                            androidx.compose.material3.OutlinedButton(onClick = { askAccess = false }) { Text(strings.tr("稍後再說", "Later", "後で")) }
                        },
                    )
                }
            }

            // 3. Optional Feature Modules (Stocks & AI)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = strings.tr("自訂啟用模組", "Feature Modules", "機能モジュール"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )

                OnboardingGlassToggleRow(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    title = strings.tr("台美股投資追蹤", "Stocks & Portfolio", "株式・ポートフォリオ"),
                    subtitle = strings.tr("顯示股市分頁與 K 線走勢", "Enable Stocks tab & K-line", "株式タブとチャートを表示"),
                    checked = settings.featureStocks,
                    isDark = isDark,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(featureStocks = checked) }
                    },
                )

                OnboardingGlassToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = strings.tr("AI 財務與選股分析", "AI Insights", "AI 分析"),
                    subtitle = strings.tr("智慧整理消費與持股診斷", "Smart spend & portfolio briefs", "支出と保有株の要約"),
                    checked = settings.aiEnabled,
                    isDark = isDark,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(aiEnabled = checked) }
                    },
                )
            }

            // 4. Handedness placed comfortably in lower-middle thumb zone (no redundant right label)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = strings.tr("單手操作慣用手", "One-Handed Preference", "片手操作"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )

                val handOptions = remember(strings.languageCode) {
                    listOf(
                        true to strings.tr("左手模式", "Left-Handed", "左手"),
                        false to strings.tr("右手模式", "Right-Handed", "右手"),
                    )
                }
                val handIndex = if (settings.leftHanded) 0 else 1
                SlidingGlassSegmentTrack(
                    options = handOptions,
                    selectedIndex = handIndex,
                    isDark = isDark,
                    activeBg = activeBg,
                    activeFg = activeFg,
                    onSelect = { _, pair ->
                        onUpdateSettings { it.copy(leftHanded = pair.first) }
                    },
                ) { pair, _, fg ->
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag(if (pair.first) "onboarding_left_hand" else "onboarding_right_hand"),
                    ) {
                        if (pair.first) {
                            Icon(Icons.Rounded.SwipeLeft, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            text = pair.second,
                            style = MaterialTheme.typography.labelMedium,
                            color = fg,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!pair.first) {
                            Spacer(Modifier.width(5.dp))
                            Icon(Icons.Rounded.SwipeRight, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetWheelPicker(
    currentBudget: Long,
    isDark: Boolean,
    isZh: Boolean,
    activeBg: Color,
    activeFg: Color,
    onSelectBudget: (Long) -> Unit,
) {
    val haptics = LocalLedgerlyHaptics.current
    val softKeyClick = rememberSoftKeyClickPlayer()
    val scope = rememberCoroutineScope()
    val basePresets = remember {
        listOf(
            500L, 1_000L, 2_000L, 3_000L, 4_000L,
            5_000L, 10_000L, 15_000L, 20_000L, 25_000L, 30_000L, 35_000L, 40_000L, 48_000L, 55_000L,
            65_000L, 80_000L, 100_000L, 120_000L, 150_000L, 200_000L,
        )
    }
    var editingCenter by remember { mutableStateOf(false) }
    var editField by remember { mutableStateOf(TextFieldValue(currentBudget.toString())) }
    val editFocusRequester = remember { FocusRequester() }
    var scrollAnchorBudget by remember { mutableStateOf(currentBudget) }
    var programmaticScroll by remember { mutableStateOf(false) }
    var pendingScrollValue by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(currentBudget, editingCenter) {
        if (!editingCenter) {
            scrollAnchorBudget = currentBudget
        }
    }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    val presets = remember(scrollAnchorBudget) {
        (basePresets + scrollAnchorBudget.coerceIn(1L, 999_999_999L)).distinct().sorted()
    }
    val initialIdx = remember(scrollAnchorBudget, presets) {
        presets.indices.minByOrNull { abs(presets[it] - scrollAnchorBudget) } ?: 5
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIdx)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    LaunchedEffect(presets, pendingScrollValue) {
        val target = pendingScrollValue ?: return@LaunchedEffect
        val idx = presets.indexOf(target)
        if (idx >= 0) {
            programmaticScroll = true
            try {
                listState.scrollToItem(idx)
            } finally {
                programmaticScroll = false
                pendingScrollValue = null
            }
        }
    }

    val centerIndex by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
            layout.visibleItemsInfo.minByOrNull { info ->
                abs((info.offset + info.size / 2) - viewportCenter)
            }?.index ?: initialIdx
        }
    }

    var isNudging by remember { mutableStateOf(false) }
    var userInteracted by remember { mutableStateOf(false) }

    val capsuleTint = glassInputTint(isDark)
    val chevronColor = MaterialTheme.colorScheme.onSurfaceVariant
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    var hasGainedFocus by remember(editingCenter) { mutableStateOf(false) }
    var imeWasVisible by remember(editingCenter) { mutableStateOf(false) }

    fun cancelInlineEdit() {
        if (!editingCenter) return
        editingCenter = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                userInteracted = true
                if (editingCenter) {
                    cancelInlineEdit()
                }
            }
        }
    }

    // Gentle one-time nudge peek so users immediately discover horizontal scrolling
    // without touching saved custom budget values
    LaunchedEffect(Unit) {
        delay(380)
        if (!userInteracted) {
            isNudging = true
            runCatching {
                listState.animateScrollBy(26f, tween(210))
                listState.animateScrollBy(-26f, tween(230))
                listState.scrollToItem(initialIdx)
            }
            isNudging = false
        }
    }

    LaunchedEffect(presets) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                if (!isNudging && userInteracted && !programmaticScroll && !editingCenter) {
                    haptics.selection()
                    softKeyClick.play()
                    if (idx in presets.indices) {
                        val chosen = presets[idx]
                        if (chosen != currentBudget) {
                            onSelectBudget(chosen)
                        }
                    }
                }
            }
    }

    fun commitInlineEdit() {
        if (!editingCenter) return
        editingCenter = false
        focusManager.clearFocus()
        keyboardController?.hide()
        val parsed = editField.text.filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 999_999_999L)
        if (parsed != null) {
            userInteracted = true
            scrollAnchorBudget = parsed
            onSelectBudget(parsed)
            pendingScrollValue = parsed
        }
    }

    LaunchedEffect(editingCenter) {
        if (editingCenter) {
            delay(50)
            runCatching { editFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    LaunchedEffect(imeBottom, editingCenter) {
        if (!editingCenter) {
            imeWasVisible = false
        } else if (imeBottom > 0) {
            imeWasVisible = true
        } else if (imeWasVisible && imeBottom == 0) {
            commitInlineEdit()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(capsuleTint)
            .border(
                width = 0.7.dp,
                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                shape = CircleShape,
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    userInteracted = true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
            val itemWidth = 86.dp
            val sidePad = ((maxWidth - itemWidth) / 2f).coerceAtLeast(0.dp)

            // Live-scrolling precision ruler ticks synced to listState scroll offset
            val tickStepPx = with(LocalDensity.current) { 90.dp.toPx() }
            val scrollPhasePx by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex * tickStepPx + listState.firstVisibleItemScrollOffset
                }
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val subStep = 14.dp.toPx()
                val shift = ((scrollPhasePx % (subStep * 4f)) + subStep * 4f) % (subStep * 4f)
                val count = (size.width / subStep).toInt() + 6
                for (i in -4..count) {
                    val x = i * subStep - shift
                    if (x < 2f || x > size.width - 2f) continue
                    val distFromEdge = minOf(x, size.width - x)
                    val edgeAlpha = (distFromEdge / (size.width * 0.14f)).coerceIn(0f, 1f)
                    val isMajor = ((i % 4) + 4) % 4 == 0
                    val tickH = if (isMajor) 7.5.dp.toPx() else 4.dp.toPx()
                    drawLine(
                        color = chevronColor.copy(alpha = (if (isMajor) 0.24f else 0.11f) * edgeAlpha),
                        start = Offset(x, size.height - tickH),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }

            LazyRow(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(horizontal = sidePad),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val fadeW = 28.dp.toPx().coerceAtMost(size.width * 0.2f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Transparent,
                                1f to Color.Black,
                                startX = 0f,
                                endX = fadeW,
                            ),
                            topLeft = Offset.Zero,
                            size = Size(fadeW, size.height),
                            blendMode = BlendMode.DstIn,
                        )
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Black,
                                1f to Color.Transparent,
                                startX = size.width - fadeW,
                                endX = size.width,
                            ),
                            topLeft = Offset(size.width - fadeW, 0f),
                            size = Size(fadeW, size.height),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                itemsIndexed(presets) { index, value ->
                    val isCentered = index == centerIndex
                    val dist = abs(index - centerIndex).coerceIn(0, 3)
                    val itemScale = when (dist) {
                        0 -> 1.0f
                        1 -> 0.88f
                        else -> 0.78f
                    }
                    val itemAlpha = when (dist) {
                        0 -> 1.0f
                        1 -> 0.65f
                        else -> 0.38f
                    }
                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(34.dp)
                            .graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                                alpha = itemAlpha
                            }
                            .clip(CircleShape)
                            .background(if (isCentered && !editingCenter) activeBg else Color.Transparent)
                            .clickable {
                                userInteracted = true
                                if (isCentered && !editingCenter) {
                                    haptics.tap()
                                    val txt = value.toString()
                                    editField = TextFieldValue(txt, selection = TextRange(0, txt.length))
                                    editingCenter = true
                                } else {
                                    if (editingCenter) cancelInlineEdit()
                                    haptics.selection()
                                    softKeyClick.play()
                                    scrollAnchorBudget = value
                                    onSelectBudget(value)
                                    scrollJob?.cancel()
                                    scrollJob = scope.launch {
                                        programmaticScroll = true
                                        try { listState.animateScrollToItem(index) }
                                        finally { programmaticScroll = false }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "%,d".format(value),
                                style = MaterialTheme.typography.labelMedium.tabular,
                                fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCentered) activeFg else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            if (isCentered) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("編輯預算", "Edit budget", "予算を編集"),
                                    tint = activeFg.copy(alpha = 0.80f),
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (editingCenter) {
                Box(
                    modifier = Modifier
                        .width(itemWidth + 24.dp)
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(activeBg)
                        .border(1.dp, activeFg.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = editField,
                        onValueChange = { nv ->
                            val digits = nv.text.filter { it.isDigit() }.take(9)
                            editField = nv.copy(text = digits)
                            val parsed = digits.toLongOrNull()
                            if (parsed != null && parsed >= 1L) {
                                // Live-update so tapping Save directly while keyboard is open uses the exact typed number
                                val exact = parsed.coerceIn(1L, 999_999_999L)
                                onSelectBudget(exact)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { commitInlineEdit() }),
                        textStyle = MaterialTheme.typography.labelMedium.tabular.copy(
                            color = activeFg,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(activeFg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(editFocusRequester)
                            .onFocusChanged { st ->
                                if (st.isFocused) {
                                    hasGainedFocus = true
                                } else if (hasGainedFocus && editingCenter) {
                                    commitInlineEdit()
                                }
                            },
                    )
                }
            }

            // Clickable edge stepper chevrons so anyone can tap step-by-step without guessing drag
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (centerIndex > 0) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pressableScale(
                                pressedScale = 0.88f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = {
                                    if (editingCenter) cancelInlineEdit()
                                    val nextIdx = (centerIndex - 1).coerceAtLeast(0)
                                    userInteracted = true
                                    haptics.selection()
                                    softKeyClick.play()
                                    val v = presets[nextIdx]
                                    scrollAnchorBudget = v
                                    onSelectBudget(v)
                                    scrollJob?.cancel()
                                    scrollJob = scope.launch {
                                        programmaticScroll = true
                                        try { listState.animateScrollToItem(nextIdx) }
                                        finally { programmaticScroll = false }
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "‹",
                            style = MaterialTheme.typography.titleMedium,
                            color = chevronColor.copy(alpha = 0.78f),
                        )
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
                }
                if (centerIndex < presets.lastIndex) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pressableScale(
                                pressedScale = 0.88f,
                                shape = CircleShape,
                                haptic = HapticStyle.NONE,
                                onClick = {
                                    if (editingCenter) cancelInlineEdit()
                                    val nextIdx = (centerIndex + 1).coerceAtMost(presets.lastIndex)
                                    userInteracted = true
                                    haptics.selection()
                                    softKeyClick.play()
                                    val v = presets[nextIdx]
                                    scrollAnchorBudget = v
                                    onSelectBudget(v)
                                    scrollJob?.cancel()
                                    scrollJob = scope.launch {
                                        programmaticScroll = true
                                        try { listState.animateScrollToItem(nextIdx) }
                                        finally { programmaticScroll = false }
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "›",
                            style = MaterialTheme.typography.titleMedium,
                            color = chevronColor.copy(alpha = 0.78f),
                        )
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
                }
            }
        }
    }

@Composable
private fun StepKnockOffDigit(
    step: Int,
    style: TextStyle,
    color: Color,
) {
    val density = LocalDensity.current
    var currentStep by remember { mutableIntStateOf(step) }
    var previousStep by remember { mutableIntStateOf(step) }
    var direction by remember { mutableIntStateOf(1) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(step) {
        if (step != currentStep) {
            direction = if (step > currentStep) 1 else -1
            previousStep = currentStep
            currentStep = step
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            )
        }
    }

    val t = progress.value
    val isAnimating = t < 0.995f
    val enterDistPx = with(density) { 32.dp.toPx() }
    val knockDistPx = with(density) { 44.dp.toPx() }
    val arcHeightPx = with(density) { 14.dp.toPx() }

    Box(contentAlignment = Alignment.Center) {
        if (isAnimating) {
            val kick = ((t - 0.28f) / 0.72f).coerceIn(0f, 1f)
            Text(
                text = previousStep.toString(),
                style = style,
                color = color,
                modifier = Modifier.graphicsLayer {
                    translationX = -direction * kick * knockDistPx
                    translationY = -sin(kick * PI.toFloat()) * arcHeightPx
                    rotationZ = -direction * kick * 42f
                    alpha = (1f - kick).coerceIn(0f, 1f)
                },
            )
        }
        val overshoot = if (t < 0.7f) {
            0.85f + 0.23f * (t / 0.7f)
        } else {
            1.08f - 0.08f * ((t - 0.7f) / 0.3f)
        }
        val inScale = if (isAnimating) overshoot else 1f
        Text(
            text = currentStep.toString(),
            style = style,
            color = color,
            modifier = Modifier.graphicsLayer {
                if (isAnimating) {
                    translationX = direction * (1f - t) * enterDistPx
                    scaleX = inScale
                    scaleY = inScale
                    alpha = (t / 0.25f).coerceIn(0f, 1f)
                }
            },
        )
    }
}

@Composable
private fun OnboardingGlassToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val activeAccent = if (isDark) ext.brandLime else ext.brandForest
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glassInputTint(isDark),
        border = if (checked) BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .pressableScale(
                pressedScale = 0.985f,
                shape = RoundedCornerShape(16.dp),
                haptic = HapticStyle.TOGGLE,
                onClick = { onCheckedChange(!checked) },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (checked) activeAccent.copy(alpha = 0.16f) else glassSubtlePillTint(isDark),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) activeAccent else colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                FitText(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!subtitle.isNullOrBlank()) {
                    FitText(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.scale(0.86f),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (isDark) ext.brandForest else Color.White,
                    checkedTrackColor = activeAccent,
                    uncheckedThumbColor = colors.onSurfaceVariant.copy(alpha = 0.8f),
                    uncheckedTrackColor = colors.surfaceContainerHighest.copy(alpha = 0.5f),
                    uncheckedBorderColor = colors.outlineVariant.copy(alpha = 0.45f),
                ),
            )
        }
    }
}

@Composable
private fun WizardStepThree(
    isDark: Boolean,
    isZh: Boolean,
    settings: AppSettings,
    displayName: String,
    displayEmail: String,
    cloudUser: Cloud.User?,
    googleSyncOn: Boolean,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onToggleCloudSync: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val activeBg = if (isDark) ext.brandLime else ext.brandForest
    val activeFg = if (isDark) ext.brandForest else Color.White
    val accentFg = if (isDark) ext.brandLime else colors.primary
    val isCloudLinked = cloudUser != null
    val effectiveName = displayName.trim().ifEmpty {
        cloudUser?.name?.ifBlank { null }
            ?: strings.tr("尚未設定名稱", "Guest User", "ゲスト")
    }
    val effectiveEmail = cloudUser?.email?.ifBlank { null }
        ?: displayEmail.trim().ifEmpty {
            strings.tr("尚未登入 Google 帳號", "Not signed in", "未ログイン")
        }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        ParticleMorphText(
            text = strings.tr("建立個人資訊", "Your Profile", "プロフィール"),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.onBackground,
        )
        ParticleMorphText(
            text = strings.tr("設定顯示名稱並開啟雲端同步備份", "Set your display name and cloud backup", "表示名とバックアップを設定"),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    // Balanced Profile Card: Avatar anchored on left, Name + Status + Email tightly grouped in right Column
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tint = glassFrostedTint(isDark),
        blurRadius = 24.dp,
        borderHighlightAlpha = glassBorderAlpha(isDark),
        shadowElevation = if (isDark) 4.dp else 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(activeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = effectiveName.firstOrNull()?.uppercaseChar()?.toString() ?: "L",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = activeFg,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FitText(
                    text = effectiveName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )

                FitText(
                    text = effectiveEmail,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = colors.onSurfaceVariant,
                )
            }

            Surface(
                shape = CircleShape,
                color = if (isCloudLinked) accentFg.copy(alpha = 0.14f) else colors.onSurfaceVariant.copy(alpha = 0.10f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isCloudLinked) accentFg else colors.onSurfaceVariant.copy(alpha = 0.65f)),
                    )
                    Text(
                        text = if (isCloudLinked) {
                            strings.tr("已同步", "Synced", "同期済み")
                        } else {
                            strings.tr("未登入", "Not signed in", "未ログイン")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (isCloudLinked) accentFg else colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }

    // Compact Form Card
    LiquidGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tint = glassFrostedTint(isDark),
        blurRadius = 24.dp,
        borderHighlightAlpha = glassBorderAlpha(isDark),
        shadowElevation = if (isDark) 4.dp else 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = strings.tr("顯示名稱", "Display Name", "表示名"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                CompactGlassField(
                    value = displayName,
                    onValueChange = onNameChange,
                    placeholder = strings.tr("請輸入你的暱稱", "Enter your nickname", "ニックネームを入力"),
                    isDark = isDark,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = strings.tr("電子郵件（用於雲端備份）", "Email (Cloud Backup)", "メール（バックアップ用）"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
                CompactGlassField(
                    value = displayEmail,
                    onValueChange = onEmailChange,
                    placeholder = "you@gmail.com",
                    isDark = isDark,
                    keyboardType = KeyboardType.Email,
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant.copy(alpha = 0.25f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .pressableScale(
                        pressedScale = 0.985f,
                        shape = RoundedCornerShape(12.dp),
                        haptic = HapticStyle.TOGGLE,
                        onClick = onToggleCloudSync,
                    )
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = accentFg,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = strings.tr("Google 雲端同步", "Google Cloud Sync", "Google クラウド同期"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FitText(
                            text = if (isCloudLinked) {
                                cloudUser?.email ?: strings.tr("備份帳本與好友分帳", "Backup & Friend Split Sync", "バックアップと割り勘同期")
                            } else {
                                strings.tr("登入以啟用雲端還原與分帳", "Sign in for Drive restore & sync", "ログインして復元と同期を有効化")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isCloudLinked) {
                        strings.tr("已連結", "Connected", "連携済み")
                    } else {
                        strings.tr("登入", "Sign In", "ログイン")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = accentFg,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    // Readiness Summary Card filling lower Step 3 breathing space
    ReadinessSummaryGlassCard(
        isDark = isDark,
        isZh = isZh,
        settings = settings,
    )
}

@Composable
private fun ReadinessSummaryGlassCard(
    isDark: Boolean,
    isZh: Boolean,
    settings: AppSettings,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val accentFg = if (isDark) ext.brandLime else colors.primary
    val strings = LedgerlyStringsCurrent
    val budgetVal = ((settings.budgets[0L] ?: 48000_00L) / 100L).coerceAtLeast(1000L)
    val paletteName = strings.paletteLabel(LedgerlyThemePalette.fromKey(settings.themePreset))

    val pulseTransition = rememberInfiniteTransition(label = "ready_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ready_dot_alpha",
    )

    LiquidGlassSurface(
        shape = RoundedCornerShape(20.dp),
        tint = glassFrostedTint(isDark),
        blurRadius = 20.dp,
        borderHighlightAlpha = glassBorderAlpha(isDark),
        shadowElevation = if (isDark) 2.dp else 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentFg.copy(alpha = pulseAlpha)),
                )
                Text(
                    text = strings.tr("一切就緒  你的專屬配置", "All Set  Your Workspace", "準備完了  あなたの設定"),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SummaryMiniChip(
                    label = paletteName,
                    isDark = isDark,
                    modifier = Modifier.weight(0.95f),
                )
                SummaryMiniChip(
                    label = if (settings.leftHanded) {
                        strings.tr("左手模式", "Left Hand", "左手")
                    } else {
                        strings.tr("右手模式", "Right Hand", "右手")
                    },
                    isDark = isDark,
                    modifier = Modifier.weight(0.95f),
                )
                SummaryMiniChip(
                    label = "${settings.baseCurrency} ${"%,d".format(budgetVal)}",
                    isDark = isDark,
                    modifier = Modifier.weight(1.25f),
                )
            }
            val langTag = SupportedLanguages.firstOrNull { it.code == settings.language }?.nativeName
                ?: "繁體中文"
            val modulesTag = when {
                settings.featureStocks && settings.aiEnabled -> strings.tr("股市 + AI", "Stocks + AI", "株式 + AI")
                settings.featureStocks -> strings.tr("投資股市", "Stocks", "株式")
                settings.aiEnabled -> strings.tr("AI 分析", "AI Insights", "AI 分析")
                else -> strings.tr("純淨記帳", "Core Ledger", "家計簿のみ")
            }
            val guardTag = if (com.enwei.ledgerly.BuildConfig.NOTIF_IMPORT && settings.notifAutoConfirm) {
                strings.tr("通知自動入帳", "Auto-Log", "自動記録")
            } else {
                strings.tr("手動審核", "Manual Entry", "手動入力")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SummaryMiniChip(
                    label = langTag,
                    isDark = isDark,
                    modifier = Modifier.weight(0.95f),
                )
                SummaryMiniChip(
                    label = modulesTag,
                    isDark = isDark,
                    modifier = Modifier.weight(1.0f),
                )
                SummaryMiniChip(
                    label = guardTag,
                    isDark = isDark,
                    modifier = Modifier.weight(1.20f),
                )
            }
        }
    }
}

@Composable
private fun SummaryMiniChip(
    label: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = glassInputTint(isDark),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabular.copy(fontSize = 11.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun CompactGlassField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isDark: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    useTabular: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) 1.012f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "field_focus_scale",
    )
    val focusBorderColor by animateColorAsState(
        targetValue = if (isFocused) {
            if (isDark) ext.brandLime else colors.primary
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "field_focus_border",
    )
    val textStyle = (if (useTabular) MaterialTheme.typography.bodyLarge.tabular else MaterialTheme.typography.bodyMedium)
        .copy(color = colors.onSurface, fontWeight = FontWeight.Medium)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(if (isDark) ext.brandLime else colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
                    .height(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (isFocused) {
                            glassFrostedTint(isDark)
                        } else {
                            glassInputTint(isDark)
                        },
                    )
                    .then(
                        if (isFocused) {
                            Modifier.border(1.4.dp, focusBorderColor, RoundedCornerShape(13.dp))
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
fun ThemePaletteGrid(
    selected: LedgerlyThemePalette,
    onSelect: (LedgerlyThemePalette) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val colorRows = remember { LedgerlyThemePalette.entries.chunked(2) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        colorRows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { palette ->
                    val isSelected = palette == selected
                    val isPure = palette == LedgerlyThemePalette.PURE_GLASS
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            if (isPure) {
                                if (ext.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.78f)
                            } else if (ext.isDark) {
                                palette.previewPrimary.copy(alpha = 0.52f)
                            } else {
                                palette.previewAccent.copy(alpha = 0.14f)
                            }
                        } else {
                            glassInputTint(ext.isDark)
                        },
                        border = if (isSelected) {
                            val rimHi = if (isPure) {
                                if (ext.isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF1C1F22).copy(alpha = 0.72f)
                            } else {
                                palette.previewAccent.copy(alpha = 0.78f)
                            }
                            val rimLo = if (isPure) {
                                if (ext.isDark) Color.White.copy(alpha = 0.25f) else Color(0xFF1C1F22).copy(alpha = 0.22f)
                            } else {
                                palette.previewAccent.copy(alpha = 0.25f)
                            }
                            BorderStroke(
                                1.05.dp,
                                Brush.linearGradient(listOf(rimHi, rimLo)),
                            )
                        } else {
                            BorderStroke(0.75.dp, glassEdgeBrush(ext.isDark))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .pressableScale(
                                pressedScale = 0.95f,
                                shape = RoundedCornerShape(14.dp),
                                haptic = HapticStyle.TOGGLE,
                                onClick = { onSelect(palette) },
                            )
                            .testTag("theme_palette_${palette.key}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isPure) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color.White.copy(alpha = if (ext.isDark) 0.44f else 0.92f),
                                                    Color.White.copy(alpha = if (ext.isDark) 0.12f else 0.44f),
                                                ),
                                            ),
                                        )
                                        .border(
                                            width = 0.9.dp,
                                            color = Color.White.copy(alpha = if (ext.isDark) 0.62f else 0.96f),
                                            shape = RoundedCornerShape(6.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (ext.isDark) Color.White else Color(0xFF1C1F22),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            } else {
                                val solidBg = palette.previewAccent
                                val checkInk = if (
                                    solidBg.red * 0.299f + solidBg.green * 0.587f + solidBg.blue * 0.114f > 0.62f
                                ) Color(0xFF112217) else Color.White
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(solidBg)
                                        .border(
                                            width = 0.75.dp,
                                            color = if (ext.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(6.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = checkInk,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                            ParticleMorphText(
                                text = strings.paletteLabel(palette),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected && ext.isDark) Color.White else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}
