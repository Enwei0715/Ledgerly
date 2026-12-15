package com.enwei.ledgerly.ui.effects

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * iOS-inspired low-latency Taptic Engine haptic choreography built on
 * Android VibrationEffect.Composition primitives (API 30–35) with
 * VibrationAttributes.USAGE_TOUCH (API 33+) and crisp HapticFeedbackConstants fallbacks.
 */
@Immutable
class LedgerlyHaptics(
    private val context: Context,
    private val view: View,
    val enabled: Boolean,
) {
    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun vibrateEffect(effect: VibrationEffect) {
        if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_MEDIA)
                    .build()
                vib.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(effect)
            }
        }
    }

    private var lastDetentAtMs: Long = 0L

    private fun shouldEmitDetent(minIntervalMs: Long = 22L): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastDetentAtMs < minIntervalMs) return false
        lastDetentAtMs = now
        return true
    }

    private fun vibratePredefinedOrOneShot(
        @Suppress("UNUSED_PARAMETER") predefinedId: Int,
        fallbackMs: Long,
        fallbackAmp: Int,
    ) {
        vibrateEffect(VibrationEffect.createOneShot(fallbackMs, fallbackAmp.coerceIn(1, 255)))
    }

    private fun supportsAll(vararg primitives: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        val vib = vibrator ?: return false
        if (!vib.hasVibrator()) return false
        return runCatching { vib.areAllPrimitivesSupported(*primitives) }.getOrDefault(false)
    }

    private fun composeSupported(
        primitivesToCheck: IntArray,
        @Suppress("UNUSED_PARAMETER") fallbackConstant: Int,
        @Suppress("UNUSED_PARAMETER") predefinedFallbackId: Int,
        fallbackMs: Long,
        fallbackAmp: Int,
        build: VibrationEffect.Composition.() -> Unit,
    ) {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(*primitivesToCheck)) {
            runCatching {
                val comp = VibrationEffect.startComposition().apply(build).compose()
                vibrateEffect(comp)
                return
            }
        }
        vibrateEffect(VibrationEffect.createOneShot(fallbackMs, fallbackAmp.coerceIn(1, 255)))
    }

    /** iOS UISelectionFeedbackGenerator: crisp physical detent with swipe throttling */
    fun selection() {
        if (!enabled || !shouldEmitDetent()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsAll(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK), 0, 0, 14L, 165) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK), 0, 0, 14L, 165) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.52f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(14L, 165))
        }
    }

    fun tap() = selection()

    /** 滑過圖表（K 線）時的極輕刻度：力道很小、而且間隔拉長，不會一路震個不停 */
    fun chartTick() {
        if (!enabled || !shouldEmitDetent(55L)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsAll(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK), 0, 0, 5L, 30) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.16f)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK), 0, 0, 5L, 30) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.14f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(5L, 30))
        }
    }

    /** Ultra-light detent when swiping across pager tabs or dock slots */
    fun glide() {
        if (!enabled || !shouldEmitDetent()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsAll(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK), 0, 0, 10L, 125) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.42f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(10L, 125))
        }
    }

    /** iOS UIImpactFeedbackGenerator(.light): crisp light tap for UI controls and keypads */
    fun lightImpact() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK), 0, 0, 14L, 175) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.56f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(14L, 175))
        }
    }

    /** iOS UIImpactFeedbackGenerator(.soft): rounded plush thump for primary floating FAB / pills */
    fun softImpact() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsAll(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_LOW_TICK), 0, 0, 18L, 195) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.64f)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_TICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK), 0, 0, 18L, 195) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.58f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(18L, 195))
        }
    }

    /** iOS UIImpactFeedbackGenerator(.rigid): firm crisp snap for hard detents */
    fun rigidImpact() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK), 0, 0, 22L, 235) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.82f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(22L, 235))
        }
    }

    /** iOS UIImpactFeedbackGenerator(.light): crisp dry tap for keypad digits */
    fun keyTick() = lightImpact()

    /** iOS UIImpactFeedbackGenerator(.medium): tactile switch / tab toggle */
    fun toggle() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK), 0, 0, 18L, 210) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(18L, 210))
        }
    }

    /** iOS UINotificationFeedbackGenerator(.success): clean two-beat X-axis transient */
    fun confirm() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            supportsAll(VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            composeSupported(
                intArrayOf(VibrationEffect.Composition.PRIMITIVE_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK),
                0,
                0,
                24L,
                235,
            ) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.48f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.82f, 52)
            }
        } else {
            vibrateEffect(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 16, 48, 24),
                    intArrayOf(0, 175, 0, 235),
                    -1,
                ),
            )
        }
    }

    /** iOS UIImpactFeedbackGenerator(.rigid): threshold crossing when pulling down */
    fun threshold() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            supportsAll(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        ) {
            composeSupported(
                intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_LOW_TICK),
                0,
                0,
                20L,
                220,
            ) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.70f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f, 18)
            }
        } else {
            vibrateEffect(VibrationEffect.createOneShot(20L, 220))
        }
    }

    /** iOS UINotificationFeedbackGenerator(.warning): crisp two-beat caution tap */
    fun warning() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            supportsAll(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            composeSupported(
                intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK, VibrationEffect.Composition.PRIMITIVE_TICK),
                0,
                0,
                22L,
                220,
            ) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f, 85)
            }
        } else {
            vibrateEffect(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 22, 42, 22),
                    intArrayOf(0, 220, 0, 220),
                    -1,
                ),
            )
        }
    }

    /** iOS UINotificationFeedbackGenerator(.error): crisp three-beat dry pulse */
    fun error() {
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsAll(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
            composeSupported(intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK), 0, 0, 24L, 235) {
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.68f)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.68f, 55)
                addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 55)
            }
        } else {
            vibrateEffect(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 20, 40, 20, 40, 26),
                    intArrayOf(0, 200, 0, 200, 0, 240),
                    -1,
                ),
            )
        }
    }
}

val LocalLedgerlyHaptics = staticCompositionLocalOf<LedgerlyHaptics> {
    error("LocalLedgerlyHaptics not provided")
}

@Composable
fun rememberLedgerlyHaptics(enabled: Boolean): LedgerlyHaptics {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view, enabled) {
        LedgerlyHaptics(context = context, view = view, enabled = enabled)
    }
}
