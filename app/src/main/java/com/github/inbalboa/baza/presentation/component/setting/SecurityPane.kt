package com.github.inbalboa.baza.presentation.component.setting

import android.app.KeyguardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.github.inbalboa.baza.presentation.theme.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import com.github.inbalboa.baza.presentation.theme.LockOpen
import com.github.inbalboa.baza.presentation.theme.Visibility
import com.github.inbalboa.baza.presentation.theme.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun SecurityPane(sharedViewModel: SharedViewModel) {

    val context = LocalContext.current
    val resources = LocalResources.current
    val settingsState by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()
    val isCreatingPass by sharedViewModel.isCreatingPassword.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {

        SwitchSetting(
            icon = if (settingsState.isScreenProtected) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            contentDescription = "Visibility",
            title = stringResource(R.string.screen_protection),
            checked = settingsState.isScreenProtected,
            onCheckedChange = { sharedViewModel.putPreferenceValue(Constants.Preferences.IS_SCREEN_PROTECTED, it) },
            supportingText = stringResource(R.string.screen_protection_detail)
        )

        SwitchSetting(
            icon = if (settingsState.password.isEmpty()) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
            contentDescription = "Password",
            title = stringResource(R.string.password),
            checked = settingsState.password.isNotEmpty() || isCreatingPass,
            onCheckedChange = { checked ->
                if (checked) {
                    if (settingsState.password.isEmpty()) {
                        sharedViewModel.isCreatingPassword.value = true
                    }
                } else {
                    sharedViewModel.putPreferenceValue(Constants.Preferences.PASSWORD, "")
                    sharedViewModel.putPreferenceValue(Constants.Preferences.BIOMETRIC_AUTH_ENABLED, false)
                    sharedViewModel.isCreatingPassword.value = false
                    sharedViewModel.authenticated.value = false
                }
            },
            supportingText = stringResource(R.string.password_description)
        )

        AnimatedVisibility(settingsState.password.isNotEmpty()) {
            SwitchSetting(
                icon = Icons.Outlined.Fingerprint,
                contentDescription = "Fingerprint",
                title = stringResource(R.string.biometric),
                checked = settingsState.biometricAuthEnabled,
                onCheckedChange = { checked ->
                    val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                    if (keyguardManager.isKeyguardSecure) {
                        sharedViewModel.putPreferenceValue(Constants.Preferences.BIOMETRIC_AUTH_ENABLED, checked)
                    } else {
                        Toast.makeText(context, resources.getString(R.string.no_password_set), Toast.LENGTH_LONG).show()
                    }
                }
            )
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}