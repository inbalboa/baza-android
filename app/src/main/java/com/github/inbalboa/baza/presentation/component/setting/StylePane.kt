package com.github.inbalboa.baza.presentation.component.setting

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.github.inbalboa.baza.presentation.theme.Colorize
import com.github.inbalboa.baza.presentation.theme.DarkMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.state.AppColor
import com.github.inbalboa.baza.presentation.state.AppColor.Companion.toInt
import com.github.inbalboa.baza.presentation.state.AppTheme
import com.github.inbalboa.baza.presentation.state.AppTheme.Companion.toInt
import com.github.inbalboa.baza.presentation.theme.DarkBlueColors
import com.github.inbalboa.baza.presentation.theme.DarkGreenColors
import com.github.inbalboa.baza.presentation.theme.DarkOrangeColors
import com.github.inbalboa.baza.presentation.theme.DarkPurpleColors
import com.github.inbalboa.baza.presentation.theme.DarkRedColors
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun StylePane(sharedViewModel: SharedViewModel) {

    val settingsState by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()

    val modeOptions = listOf(
        stringResource(R.string.system_default),
        stringResource(R.string.light),
        stringResource(R.string.dark)
    )

    val colorSchemes = listOf(
        Pair(AppColor.PURPLE, DarkPurpleColors),
        Pair(AppColor.BLUE, DarkBlueColors),
        Pair(AppColor.GREEN, DarkGreenColors),
        Pair(AppColor.ORANGE, DarkOrangeColors),
        Pair(AppColor.RED, DarkRedColors)
    )

    val isSystemDarkTheme = isSystemInDarkTheme()
    val hapticFeedback = LocalHapticFeedback.current

    Column(Modifier.verticalScroll(rememberScrollState())) {

        Box(
            modifier = Modifier
                .sizeIn(maxWidth = 673.dp)
                .padding(16.dp)
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            PaletteImage()
        }

        SettingsHeader(text = stringResource(R.string.color_platte))

        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    sharedViewModel.putPreferenceValue(
                        Constants.Preferences.APP_COLOR,
                        AppColor.DYNAMIC.toInt()
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                modifier = Modifier.padding(start = 32.dp),
                selected = settingsState.color == AppColor.DYNAMIC,
                onClick = null
            )
            Icon(
                modifier = Modifier
                    .padding(start = 16.dp),
                imageVector = Icons.Default.Colorize,
                tint = MaterialTheme.colorScheme.secondary,
                contentDescription = ""
            )
            Text(
                text = stringResource(R.string.dynamic_color),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 16.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(
                8.dp,
                Alignment.Start
            )
        ) {
            Spacer(modifier = Modifier.width(24.dp))
            colorSchemes.forEach { colorSchemePair ->
                SelectableColorPlatte(
                    selected = settingsState.color == colorSchemePair.first,
                    colorScheme = colorSchemePair.second
                ) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    sharedViewModel.putPreferenceValue(
                        Constants.Preferences.APP_COLOR,
                        colorSchemePair.first.toInt()
                    )
                }
            }
            Spacer(modifier = Modifier.width(32.dp))
        }

        SwitchSetting(
            icon = Icons.Default.DarkMode,
            contentDescription = "AMOLED",
            title = stringResource(R.string.amoled_mode),
            checked = settingsState.isAppInAmoledMode,
            onCheckedChange = { sharedViewModel.putPreferenceValue(Constants.Preferences.IS_APP_IN_AMOLED_MODE, it) }
        )

        SettingsHeader(text = stringResource(R.string.mode))

        SegmentedSetting(
            options = modeOptions,
            selected = settingsState.theme.toInt(),
            onSelect = { index ->
                if (settingsState.theme.toInt() != index) {
                    when (index) {
                        0 -> {
                            if (isSystemDarkTheme != settingsState.isAppInDarkMode) {
                                sharedViewModel.putPreferenceValue(
                                    Constants.Preferences.IS_SWITCH_ACTIVE,
                                    true
                                )
                            } else {
                                sharedViewModel.putPreferenceValue(
                                    Constants.Preferences.APP_THEME,
                                    AppTheme.SYSTEM.toInt()
                                )
                            }
                            sharedViewModel.putPreferenceValue(
                                Constants.Preferences.SHOULD_FOLLOW_SYSTEM,
                                true
                            )
                        }

                        1 -> {
                            if (settingsState.isAppInDarkMode) {
                                sharedViewModel.putPreferenceValue(
                                    Constants.Preferences.IS_SWITCH_ACTIVE,
                                    true
                                )
                            }
                            sharedViewModel.putPreferenceValue(
                                Constants.Preferences.SHOULD_FOLLOW_SYSTEM,
                                false
                            )
                            sharedViewModel.putPreferenceValue(
                                Constants.Preferences.APP_THEME,
                                AppTheme.LIGHT.toInt()
                            )
                        }

                        2 -> {
                            if (!settingsState.isAppInDarkMode) {
                                sharedViewModel.putPreferenceValue(
                                    Constants.Preferences.IS_SWITCH_ACTIVE,
                                    true
                                )
                            }
                            sharedViewModel.putPreferenceValue(
                                Constants.Preferences.SHOULD_FOLLOW_SYSTEM,
                                false
                            )
                            sharedViewModel.putPreferenceValue(
                                Constants.Preferences.APP_THEME,
                                AppTheme.DARK.toInt()
                            )
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        )

        Spacer(Modifier.navigationBarsPadding())
    }
}
