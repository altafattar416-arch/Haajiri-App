package com.example.util

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

/**
 * Zero-dependency device App Lock helper powered by native Android BiometricPrompt (API 29+)
 * and KeyguardManager device credential fallback (API 24-28).
 */
object AppLockManager {

    fun isDeviceLockAvailable(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km?.isDeviceSecure == true) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(Context.BIOMETRIC_SERVICE) as? BiometricManager
            val canAuth = bm?.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            return canAuth == BiometricManager.BIOMETRIC_SUCCESS
        }
        return false
    }

    /**
     * Triggers biometric / device PIN / pattern authentication.
     * On API 24-28, returns an Intent via [onLegacyConfirmIntent] for ActivityResult launching.
     */
    fun authenticate(
        context: Context,
        title: String = "Unlock Haajiri",
        subtitle: String = "Verify with fingerprint, face, or device PIN",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        onLegacyConfirmIntent: (Intent) -> Unit
    ) {
        if (!isDeviceLockAvailable(context)) {
            onError("No screen lock or biometric is set up on this phone.")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val executor = ContextCompat.getMainExecutor(context)
                val builder = BiometricPrompt.Builder(context)
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }

                val prompt = builder.build()
                val cancellationSignal = CancellationSignal()
                prompt.authenticate(
                    cancellationSignal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            val cancelled = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                                errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                            if (!cancelled) {
                                onError(errString?.toString().orEmpty().ifBlank { "Authentication failed." })
                            }
                        }

                        override fun onAuthenticationFailed() {
                            // System dialog stays open for retry
                        }
                    }
                )
                return
            } catch (_: Exception) {
                // Fall back to KeyguardManager confirm intent below
            }
        }

        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        @Suppress("DEPRECATION")
        val confirmIntent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
        if (confirmIntent != null) {
            onLegacyConfirmIntent(confirmIntent)
        } else {
            onError("Unable to open device lock screen.")
        }
    }

    fun isLegacyUnlockOk(resultCode: Int): Boolean = resultCode == Activity.RESULT_OK
}
