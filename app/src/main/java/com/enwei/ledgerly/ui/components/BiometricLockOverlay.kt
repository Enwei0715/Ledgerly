package com.enwei.ledgerly.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.enwei.ledgerly.security.AppLockController
import com.enwei.ledgerly.ui.effects.HapticStyle
import com.enwei.ledgerly.ui.effects.LocalLedgerlyHaptics
import com.enwei.ledgerly.ui.effects.heroGradientFlow
import com.enwei.ledgerly.ui.effects.pressableScale
import com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent
import com.enwei.ledgerly.ui.theme.LedgerlyTheme
import com.enwei.ledgerly.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen Vault Lock overlay supporting hardware BiometricPrompt and rate-limited
 * PBKDF2-SHA256 PIN unlock.
 */
@Composable
fun BiometricLockOverlay(
    passcodeHash: String,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val colors = MaterialTheme.colorScheme
    val ext = LedgerlyTheme.colors
    val strings = LedgerlyStringsCurrent
    val haptics = LocalLedgerlyHaptics.current
    val scope = rememberCoroutineScope()

    val hasPin = passcodeHash.isNotEmpty()
    val canBio = remember(context, biometricEnabled) {
        biometricEnabled && activity != null && AppLockController.canUseBiometric(context)
    }

    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var cooldownMs by remember { mutableLongStateOf(AppLockController.remainingCooldownMs(context)) }
    val shakeX = remember { Animatable(0f) }

    fun triggerBio() {
        if (activity == null || !canBio) return
        AppLockController.launchBiometricPrompt(
            activity = activity,
            title = strings.vaultLockedTitle,
            subtitle = strings.vaultLockedSub,
            onSuccess = {
                haptics.confirm()
                onUnlocked()
            },
            onError = { msg ->
                if (!hasPin) errorText = msg
            },
        )
    }

    LaunchedEffect(Unit) {
        if (canBio) triggerBio()
    }

    LaunchedEffect(cooldownMs) {
        while (cooldownMs > 0L) {
            delay(1000L)
            cooldownMs = AppLockController.remainingCooldownMs(context)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // 先鋪一層不透明底，後面的帳本完全看不到；再疊主題色與漸層
            .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
            .background(ext.brandForest.copy(alpha = 0.94f))
            // 吃掉所有點擊，不會點到後面的畫面
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }
            .heroGradientFlow(isDark = true)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ext.brandLime.copy(alpha = 0.14f))
                    .border(
                        0.75.dp,
                        Brush.verticalGradient(
                            listOf(ext.brandLime.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f)),
                        ),
                        RoundedCornerShape(24.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = strings.vaultLockedTitle,
                    tint = ext.brandLime,
                    modifier = Modifier.size(32.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = strings.vaultLockedTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ext.heroCardOnBg,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (hasPin) strings.enterPinHint else strings.vaultLockedSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.heroCardSubtle,
                    textAlign = TextAlign.Center,
                )
            }

            if (hasPin) {
                // PIN indicator dots
                Row(
                    modifier = Modifier.offset { IntOffset(shakeX.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val dots = 6
                    repeat(dots) { idx ->
                        val filled = idx < pin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .padding(if (filled) 0.dp else 1.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) ext.brandLime else ext.heroCardOnBg.copy(alpha = 0.22f),
                                ),
                        )
                    }
                }

                if (cooldownMs > 0L) {
                    val secs = ((cooldownMs + 999L) / 1000L).toInt()
                    Text(
                        text = "${strings.wrongPinMsg} (${secs}s)",
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = colors.error,
                    )
                } else if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.error,
                    )
                } else {
                    Spacer(Modifier.height(16.dp))
                }

                val submitPin: (String) -> Unit = { candidate ->
                    if (AppLockController.verifyPin(context, candidate, passcodeHash)) {
                        haptics.confirm()
                        onUnlocked()
                    } else {
                        haptics.error()
                        pin = ""
                        cooldownMs = AppLockController.remainingCooldownMs(context)
                        errorText = strings.wrongPinMsg
                        scope.launch {
                            for (offset in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) {
                                shakeX.animateTo(offset, tween(45))
                            }
                        }
                    }
                }

                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    keypadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { digit ->
                                PinPadKey(
                                    label = digit,
                                    enabled = cooldownMs <= 0L,
                                    onClick = {
                                        errorText = null
                                        if (pin.length < 6) {
                                            val next = pin + digit
                                            pin = next
                                            if (next.length >= 4 && AppLockController.remainingCooldownMs(context) <= 0L) {
                                                // Auto-unlock smoothly when 4+ digits match stored hash
                                                if (com.enwei.ledgerly.data.checkPasscode(next, passcodeHash)) {
                                                    AppLockController.resetFailures(context)
                                                    haptics.confirm()
                                                    onUnlocked()
                                                } else if (next.length == 6) {
                                                    submitPin(next)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (canBio) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .pressableScale(
                                        pressedScale = 0.93f,
                                        shape = RoundedCornerShape(18.dp),
                                        haptic = HapticStyle.SOFT_IMPACT,
                                        onClick = { triggerBio() },
                                    )
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(
                                        0.6.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f)),
                                        ),
                                        RoundedCornerShape(18.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = strings.unlockWithBiometric,
                                    tint = ext.brandLime,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(58.dp))
                        }
                        PinPadKey(
                            label = "0",
                            enabled = cooldownMs <= 0L,
                            onClick = {
                                errorText = null
                                if (pin.length < 6) {
                                    val next = pin + "0"
                                    pin = next
                                    if (next.length >= 4 && com.enwei.ledgerly.data.checkPasscode(next, passcodeHash)) {
                                        AppLockController.resetFailures(context)
                                        haptics.confirm()
                                        onUnlocked()
                                    } else if (next.length == 6) {
                                        submitPin(next)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .pressableScale(
                                    pressedScale = 0.93f,
                                    shape = RoundedCornerShape(18.dp),
                                    haptic = HapticStyle.KEY_TICK,
                                    onClick = {
                                        if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                    },
                                )
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(
                                    0.6.dp,
                                    Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f)),
                                    ),
                                    RoundedCornerShape(18.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = com.enwei.ledgerly.ui.theme.LedgerlyStringsCurrent.tr("刪除一個數字", "Backspace", "1文字削除"),
                                tint = ext.heroCardSubtle,
                            )
                        }
                    }
                }

                // 位置一直留著，只改透明度：輸入到第四碼時鍵盤才不會往上跳
                val confirmAlpha by androidx.compose.animation.core.animateFloatAsState(if (pin.length >= 4) 1f else 0f, tween(140), label = "pin_confirm")
                run {
                    Button(
                        onClick = { submitPin(pin) },
                        enabled = cooldownMs <= 0L && pin.length >= 4,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.brandLime,
                            contentColor = ext.brandForest,
                        ),
                        modifier = Modifier
                            .graphicsLayer { alpha = confirmAlpha }
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text(
                            text = strings.confirm,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else if (canBio) {
                Button(
                    onClick = {
                        haptics.tap()
                        triggerBio()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.brandLime,
                        contentColor = ext.brandForest,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = strings.unlockWithBiometric,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                // Edge fallback if lock was enabled without PIN or enrolled biometrics
                Button(
                    onClick = {
                        haptics.confirm()
                        onUnlocked()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.brandLime,
                        contentColor = ext.brandForest,
                    ),
                ) {
                    Text(strings.confirm, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PinPadKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LedgerlyTheme.colors
    val rim = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color.White.copy(alpha = 0.03f),
            ),
        )
    }
    Box(
        modifier = modifier
            .height(58.dp)
            .pressableScale(
                enabled = enabled,
                pressedScale = 0.93f,
                shape = RoundedCornerShape(18.dp),
                haptic = HapticStyle.KEY_TICK,
                onClick = onClick,
            )
            .background(Color.White.copy(alpha = 0.10f))
            .border(0.6.dp, rim, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.tabular,
            color = ext.heroCardOnBg,
        )
    }
}
