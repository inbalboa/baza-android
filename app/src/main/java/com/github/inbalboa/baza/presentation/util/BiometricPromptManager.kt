package com.github.inbalboa.baza.presentation.util

import android.content.Intent
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultCallback
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.registerForAuthenticationResult
import com.github.inbalboa.baza.R
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

class BiometricPromptManager(private val activity: AppCompatActivity) {
    private val resultChannel = Channel<BiometricPromptResult>()
    val promptResult = resultChannel.receiveAsFlow()

    val requestAuthentication = activity.registerForAuthenticationResult(object : AuthenticationResultCallback {
        override fun onAuthAttemptFailed() {
            resultChannel.trySend(BiometricPromptResult.AuthenticationFailed)
        }

        override fun onAuthResult(result: AuthenticationResult) {
            when (result) {
            is AuthenticationResult.Error -> when (result.errorCode) {
                BiometricPrompt.ERROR_NO_BIOMETRICS ->
                    resultChannel.trySend(BiometricPromptResult.AuthenticationNotEnrolled)

                // Swiped away, or closed by the system as the app left the screen: nothing to report
                BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED -> Unit

                else -> resultChannel.trySend(
                    BiometricPromptResult.AuthenticationError("${result.errorCode} ${result.errString}")
                )
            }

            is AuthenticationResult.Success -> {
                resultChannel.trySend(BiometricPromptResult.AuthenticationSucceeded)
            }

            // The user chose the cancel button: stay on the PIN screen without an error
            is AuthenticationResult.CustomFallbackSelected -> Unit
            }
        }
    })

    fun showBiometricPrompt() {
        val authRequest = AuthenticationRequest.biometricRequest(
            activity.getString(R.string.unlock_to_use_app),
            AuthenticationRequest.Biometric.Fallback.CustomOption(activity.getString(android.R.string.cancel))
        ) {
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
            setIsConfirmationRequired(false)
        }
        requestAuthentication.launch(authRequest)
    }

    fun canAuthenticate() = BiometricManager.from(activity)
        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS

    fun createEnrollBiometricsIntent(): Intent =
        Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(
            Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        )

    sealed interface BiometricPromptResult {
        data object AuthenticationFailed : BiometricPromptResult
        data class AuthenticationError(val errString: String) : BiometricPromptResult
        data object AuthenticationSucceeded : BiometricPromptResult
        data object AuthenticationNotEnrolled : BiometricPromptResult
    }
}