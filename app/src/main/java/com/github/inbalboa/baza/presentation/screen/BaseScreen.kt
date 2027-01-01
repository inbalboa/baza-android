package com.github.inbalboa.baza.presentation.screen

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.github.inbalboa.baza.MainActivity
import com.github.inbalboa.baza.presentation.component.MaskAnimModel
import com.github.inbalboa.baza.presentation.component.MaskBox
import com.github.inbalboa.baza.presentation.navigation.AnimatedNavHost
import com.github.inbalboa.baza.presentation.state.AppTheme
import com.github.inbalboa.baza.presentation.state.AppTheme.Companion.toInt
import com.github.inbalboa.baza.presentation.theme.BazaTheme
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun BaseScreen(
    sharedViewModel: SharedViewModel = hiltViewModel(LocalActivity.current as MainActivity)
) {

    val settingsState by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()
    val authState by sharedViewModel.authenticated.collectAsStateWithLifecycle()
    val isCreatingPass by sharedViewModel.isCreatingPassword.collectAsStateWithLifecycle()
    val activity = LocalActivity.current

    LaunchedEffect(settingsState.isScreenProtected) {
        activity?.window?.let { window ->
            if (settingsState.isScreenProtected) {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    val loggedIn by remember {
        derivedStateOf {
            (settingsState.password.isEmpty() && !isCreatingPass) || authState
        }
    }

    val isSystemInDarkTheme = isSystemInDarkTheme()

    LaunchedEffect(settingsState.theme) {
        if (settingsState.theme == AppTheme.SYSTEM) {
            sharedViewModel.putPreferenceValue(
                Constants.Preferences.IS_APP_IN_DARK_MODE,
                isSystemInDarkTheme
            )
        }
    }

    BazaTheme(
        color = settingsState.color,
        darkMode = settingsState.isAppInDarkMode,
        amoledMode = settingsState.isAppInAmoledMode
    ) {

        MaskBox(
            onMaskAnimationComplete = {
                sharedViewModel.putPreferenceValue(
                    Constants.Preferences.IS_APP_IN_DARK_MODE,
                    !settingsState.isAppInDarkMode
                )
            },
            onAnimationFinished = {
                sharedViewModel.putPreferenceValue(Constants.Preferences.IS_SWITCH_ACTIVE, false)
                if (settingsState.shouldFollowSystem) {
                    sharedViewModel.putPreferenceValue(
                        Constants.Preferences.APP_THEME,
                        AppTheme.SYSTEM.toInt()
                    )
                }
            }
        ) { maskActiveEvent ->

            LaunchedEffect(settingsState.isSwitchActive) {
                if (!settingsState.isSwitchActive) return@LaunchedEffect

                maskActiveEvent(if (settingsState.isAppInDarkMode) MaskAnimModel.SHRINK else MaskAnimModel.EXPEND)
            }

            val blur by animateDpAsState(
                targetValue = if (!loggedIn) 16.dp else 0.dp,
                label = "Blur"
            )

            val isLargeScreen = currentWindowAdaptiveInfoV2().windowSizeClass.isAtLeastBreakpoint(
                WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND,
                WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND
            )

            val semanticsModifier = if (loggedIn) Modifier else Modifier.clearAndSetSemantics {
                hideFromAccessibility()
            }

            AnimatedNavHost(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .blur(blur)
                    .then(semanticsModifier),
                isLargeScreen = isLargeScreen
            )

            AnimatedVisibility(visible = !loggedIn, enter = fadeIn(), exit = fadeOut()) {
                LoginOverlayScreen(
                    storedPassword = settingsState.password,
                    biometricAuthEnabled = settingsState.biometricAuthEnabled,
                    isCreatingPassword = isCreatingPass,
                    onCreatingCanceled = {
                        sharedViewModel.isCreatingPassword.value = false
                    },
                    onPassCreated = {
                        sharedViewModel.putPreferenceValue(Constants.Preferences.PASSWORD, it)
                        sharedViewModel.isCreatingPassword.value = false
                        sharedViewModel.authenticated.value = true
                    },
                    onAuthenticated = {
                        sharedViewModel.authenticated.value = true
                    }
                )
            }
        }
    }
}
