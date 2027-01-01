package com.github.inbalboa.baza.presentation.screen

import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.MainActivity
import com.github.inbalboa.baza.presentation.component.login.NumberLockScreen
import com.github.inbalboa.baza.presentation.util.BiometricPromptManager

@Composable
fun LoginOverlayScreen(
    storedPassword: String,
    biometricAuthEnabled: Boolean,
    isCreatingPassword: Boolean,
    onCreatingCanceled: () -> Unit,
    onPassCreated: (String) -> Unit,
    onAuthenticated: () -> Unit
) {
    val activity = LocalActivity.current as MainActivity
    val promptManager = activity.biometricPromptManager
    val biometricPromptResult by promptManager.promptResult.collectAsStateWithLifecycle(initialValue = null)

    val enrollBiometricsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {}

    LaunchedEffect(biometricPromptResult) {
        when (biometricPromptResult) {
            is BiometricPromptManager.BiometricPromptResult.AuthenticationError -> {
                val error =
                    (biometricPromptResult as BiometricPromptManager.BiometricPromptResult.AuthenticationError).errString
                Toast.makeText(activity, error, Toast.LENGTH_SHORT).show()
            }

            BiometricPromptManager.BiometricPromptResult.AuthenticationFailed -> {
                Toast.makeText(activity, "Authentication Failed", Toast.LENGTH_SHORT).show()
            }

            BiometricPromptManager.BiometricPromptResult.AuthenticationSucceeded -> {
                onAuthenticated()
            }

            BiometricPromptManager.BiometricPromptResult.AuthenticationNotEnrolled -> {
                enrollBiometricsLauncher.launch(promptManager.createEnrollBiometricsIntent())
            }

            null -> Unit
        }
    }

    // Opened on every return to the lock screen, but not after a rotation: the prompt stays open through it
    var offerBiometrics by rememberSaveable { mutableStateOf(true) }
    LifecycleStartEffect(biometricAuthEnabled) {
        // With nothing enrolled the prompt would send the user to enroll on every start
        if (offerBiometrics && biometricAuthEnabled && promptManager.canAuthenticate()) {
            offerBiometrics = false
            promptManager.showBiometricPrompt()
        }
        onStopOrDispose { if (!activity.isChangingConfigurations) offerBiometrics = true }
    }

    NumberLockScreen(
        storedPassword = storedPassword,
        isBiometricAuthEnabled = biometricAuthEnabled,
        isCreatingPassword = isCreatingPassword,
        onCreatingCanceled = onCreatingCanceled,
        onPassCreated = onPassCreated,
        onFingerprintClick = promptManager::showBiometricPrompt,
        onAuthenticated = onAuthenticated
    )
}
