package com.enwei.ledgerly.security

import android.content.Context
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.enwei.ledgerly.data.AppSettings
import com.enwei.ledgerly.data.checkPasscode

/**
 * Manages biometric/PIN app lock state, persisted exponential backoff rate-limiting
 * against brute-force PIN attempts, and BiometricPrompt invocation.
 */
object AppLockController {
    private const val PREF_NAME = "lock_state"
    private const val KEY_FAIL_COUNT = "fail_count"
    private const val KEY_LOCKED_UNTIL = "locked_until_ms"

    private const val AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isLockEnabled(settings: AppSettings): Boolean =
        settings.passcodeOn || settings.biometric

    fun canUseBiometric(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    fun getFailCount(context: Context): Int =
        prefs(context).getInt(KEY_FAIL_COUNT, 0)

    fun remainingCooldownMs(context: Context, nowMs: Long = System.currentTimeMillis()): Long {
        val until = prefs(context).getLong(KEY_LOCKED_UNTIL, 0L)
        return (until - nowMs).coerceAtLeast(0L)
    }

    fun verifyPin(context: Context, pin: String, storedHash: String): Boolean {
        if (remainingCooldownMs(context) > 0L) return false
        val ok = checkPasscode(pin, storedHash)
        if (ok) {
            resetFailures(context)
        } else {
            recordFailure(context)
        }
        return ok
    }

    fun resetFailures(context: Context) {
        prefs(context).edit()
            .remove(KEY_FAIL_COUNT)
            .remove(KEY_LOCKED_UNTIL)
            .apply()
    }

    private fun recordFailure(context: Context) {
        val p = prefs(context)
        val next = p.getInt(KEY_FAIL_COUNT, 0) + 1
        val cooldownSec = when {
            next < 5 -> 0L
            next == 5 -> 30L
            next == 6 -> 60L
            next == 7 -> 180L
            else -> 300L
        }
        val until = if (cooldownSec > 0L) System.currentTimeMillis() + cooldownSec * 1000L else 0L
        p.edit()
            .putInt(KEY_FAIL_COUNT, next)
            .putLong(KEY_LOCKED_UNTIL, until)
            .apply()
    }

    fun launchBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!canUseBiometric(activity)) {
            onError("Biometric authentication unavailable")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                resetFailures(activity)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {
                // System prompt handles per-attempt UI feedback
            }
        }
        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
