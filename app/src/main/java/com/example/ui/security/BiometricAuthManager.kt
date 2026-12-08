package com.example.ui.security

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R

enum class BiometricAvailability {
    AVAILABLE,
    DEVICE_CREDENTIAL_ONLY,
    NONE_ENROLLED,
    NO_HARDWARE,
    HW_UNAVAILABLE,
    SECURITY_UPDATE_REQUIRED,
    UNSUPPORTED
}

data class BiometricStatus(
    val availability: BiometricAvailability,
    val description: String,
    val canAuthenticate: Boolean,
    val hasBiometricEnrolled: Boolean = false
)

object BiometricAuthManager {

    private const val PREFS_NAME = "coinbridge_security_prefs"
    private const val KEY_BIOMETRIC_ENABLED = "key_biometric_enabled"
    private const val KEY_HISTORY_PROTECTION_ENABLED = "key_history_protection_enabled"
    private const val KEY_SENSITIVE_CONVERSION_AUTH_ENABLED = "key_sensitive_conversion_auth_enabled"

    const val SENSITIVE_CONVERSION_AMOUNT_THRESHOLD = 1000.0

    fun isBiometricLockEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun isHistoryProtectionEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HISTORY_PROTECTION_ENABLED, true)
    }

    fun setHistoryProtectionEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HISTORY_PROTECTION_ENABLED, enabled).apply()
    }

    fun isSensitiveConversionAuthEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SENSITIVE_CONVERSION_AUTH_ENABLED, true)
    }

    fun setSensitiveConversionAuthEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SENSITIVE_CONVERSION_AUTH_ENABLED, enabled).apply()
    }

    fun isSensitiveConversion(amount: Double, isBaseCrypto: Boolean): Boolean {
        if (amount <= 0.0) return false
        return isBaseCrypto || amount >= SENSITIVE_CONVERSION_AMOUNT_THRESHOLD
    }

    private fun allowedAuthenticators(): Int {
        // BIOMETRIC_STRONG | DEVICE_CREDENTIAL throws IllegalArgumentException on API < 30.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        }
    }

    fun checkBiometricStatus(context: Context): BiometricStatus {
        val biometricManager = BiometricManager.from(context)
        val combinedResult = biometricManager.canAuthenticate(allowedAuthenticators())
        val biometricOnlyAuth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK
        } else {
            BIOMETRIC_WEAK
        }
        val biometricOnlyResult = biometricManager.canAuthenticate(biometricOnlyAuth)

        if (biometricOnlyResult == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricStatus(
                availability = BiometricAvailability.AVAILABLE,
                description = context.getString(R.string.biometric_status_ready),
                canAuthenticate = true,
                hasBiometricEnrolled = true
            )
        }

        if (combinedResult == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricStatus(
                availability = BiometricAvailability.DEVICE_CREDENTIAL_ONLY,
                description = context.getString(R.string.biometric_status_pin_only),
                canAuthenticate = true,
                hasBiometricEnrolled = false
            )
        }

        return when (biometricOnlyResult) {
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                BiometricStatus(
                    availability = BiometricAvailability.NONE_ENROLLED,
                    description = context.getString(R.string.biometric_status_none),
                    canAuthenticate = false,
                    hasBiometricEnrolled = false
                )
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                BiometricStatus(
                    availability = BiometricAvailability.NO_HARDWARE,
                    description = context.getString(R.string.biometric_status_no_hw),
                    canAuthenticate = false,
                    hasBiometricEnrolled = false
                )
            }
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                BiometricStatus(
                    availability = BiometricAvailability.HW_UNAVAILABLE,
                    description = context.getString(R.string.biometric_status_hw_unavailable),
                    canAuthenticate = false,
                    hasBiometricEnrolled = false
                )
            }
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> {
                BiometricStatus(
                    availability = BiometricAvailability.SECURITY_UPDATE_REQUIRED,
                    description = context.getString(R.string.biometric_status_update_req),
                    canAuthenticate = false,
                    hasBiometricEnrolled = false
                )
            }
            else -> {
                BiometricStatus(
                    availability = BiometricAvailability.UNSUPPORTED,
                    description = context.getString(R.string.biometric_status_unavailable),
                    canAuthenticate = false,
                    hasBiometricEnrolled = false
                )
            }
        }
    }

    fun createBiometricEnrollIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BIOMETRIC_STRONG or DEVICE_CREDENTIAL
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun promptBiometric(
        activity: FragmentActivity,
        title: String = activity.getString(R.string.biometric_prompt_default_title),
        subtitle: String = activity.getString(R.string.app_locked_subtitle),
        description: String? = activity.getString(R.string.biometric_prompt_default_desc),
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onCancel: () -> Unit = {}
    ) {
        val status = checkBiometricStatus(activity)
        if (!status.canAuthenticate) {
            onError(status.description)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onCancel()
                    } else {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // Biometric attempted but not recognized; system prompt lets user retry
                }
            }
        )

        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (!description.isNullOrEmpty()) {
            promptInfoBuilder.setDescription(description)
        }

        // Support Fingerprint / Face Unlock + Device Credential (PIN / Pattern / Password)
        // Note: setNegativeButtonText cannot be set when DEVICE_CREDENTIAL is included
        promptInfoBuilder.setAllowedAuthenticators(allowedAuthenticators())

        try {
            val promptInfo = promptInfoBuilder.build()
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: activity.getString(R.string.biometric_status_unavailable))
        }
    }
}
