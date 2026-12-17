package com.example.security

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class BiometricAvailability {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE
}

data class PinHashRecord(
    val saltBase64: String,
    val hashBase64: String
)

object AppLockManager {
    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private val secureRandom = SecureRandom()

    val TIMEOUT_OPTIONS: List<Pair<Int, String>> = listOf(
        0 to "מיידית ביציאה מהאפליקציה",
        60 to "לאחר דקה אחת",
        300 to "לאחר 5 דקות",
        3600 to "לאחר שעה אחת",
        18000 to "לאחר 5 שעות"
    )

    fun formatTimeoutLabel(seconds: Int): String =
        TIMEOUT_OPTIONS.firstOrNull { it.first == seconds }?.second ?: "לאחר דקה אחת"

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == 4 && pin.all { it.isDigit() }

    fun hashPin(pin: String): PinHashRecord {
        require(isValidPinFormat(pin)) { "PIN must be 4 digits" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        return PinHashRecord(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        )
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (pin.isBlank() || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = pbkdf2(pin, salt)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    fun computeLockoutCooldownMs(failedAttempts: Int): Long {
        if (failedAttempts < 5) return 0L
        val step = (failedAttempts - 5).coerceIn(0, 4)
        val seconds = 15L shl step // 15s, 30s, 60s, 120s, 240s
        return seconds * 1000L
    }

    fun biometricAvailability(context: Context): BiometricAvailability {
        val bm = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        return when (bm.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun biometricUnavailableReason(availability: BiometricAvailability): String = when (availability) {
        BiometricAvailability.AVAILABLE -> ""
        BiometricAvailability.NOT_ENROLLED -> "לא הוגדרה טביעת אצבע או זיהוי ביומטרי בהגדרות המכשיר"
        BiometricAvailability.UNAVAILABLE -> "חיישן ביומטרי אינו זמין במכשיר זה"
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "אימות טביעת אצבע",
        subtitle: String = "גע בחיישן כדי לפתוח את 2ixgram",
        negativeText: String = "השתמש בקוד PIN",
        onSucceeded: () -> Unit,
        onUsePinFallback: () -> Unit,
        onErrorMessage: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSucceeded()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> onUsePinFallback()
                    else -> onErrorMessage(errString.toString())
                }
            }
        }
        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()
        prompt.authenticate(info)
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
