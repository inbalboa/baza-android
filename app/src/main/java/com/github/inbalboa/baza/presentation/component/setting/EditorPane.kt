package com.github.inbalboa.baza.presentation.component.setting

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.github.inbalboa.baza.presentation.theme.FormatAlignLeft
import com.github.inbalboa.baza.presentation.theme.FormatAlignRight
import com.github.inbalboa.baza.presentation.theme.MenuBook
import com.github.inbalboa.baza.presentation.theme.EditNote
import com.github.inbalboa.baza.presentation.theme.FormatAlignCenter
import com.github.inbalboa.baza.presentation.theme.FormatListNumbered
import com.github.inbalboa.baza.presentation.theme.FormatSize
import com.github.inbalboa.baza.presentation.theme.Save
import com.github.inbalboa.baza.presentation.theme.Spellcheck
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun EditorPane(sharedViewModel: SharedViewModel) {

    val settingsState by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()
    val hapticFeedback = LocalHapticFeedback.current

    Column(Modifier.verticalScroll(rememberScrollState())) {

        ListItem(
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.FormatSize,
                    contentDescription = "Font size"
                )
            },
            content = { Text(text = stringResource(R.string.font_size)) },
            supportingContent = {
                Text(
                    text = stringResource(R.string.font_size_detail)
                )
            }
        )

        val sliderState = rememberSliderState(
            value = settingsState.fontScale,
            steps = 9, // 10 intervals of 0.05
            trackRange = 0.75f..1.25f
        )

        Slider(
            state = sliderState,
            onValueChange = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                sliderState.value = it
            },
            onValueChangeFinished = {
                sharedViewModel.putPreferenceValue(
                    Constants.Preferences.FONT_SCALE,
                    sliderState.value
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        )

        HorizontalDivider()

        ListItem(
            content = { Text(text = stringResource(R.string.default_view)) },
            supportingContent = {
                Text(
                    text = stringResource(R.string.default_view_for_note)
                )
            }
        )

        val viewOptions =
            listOf(stringResource(R.string.editing_view), stringResource(R.string.reading_view))

        SegmentedSetting(
            options = viewOptions,
            selected = if (settingsState.isDefaultViewForReading) 1 else 0,
            onSelect = { sharedViewModel.putPreferenceValue(Constants.Preferences.IS_DEFAULT_VIEW_FOR_READING, it == 1) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) { index, option ->
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (index == 0) Icons.Outlined.EditNote else Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = option
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(option, maxLines = 1, modifier = Modifier.basicMarquee())
            }
        }

        HorizontalDivider()

        ListItem(content = { Text(text = stringResource(R.string.title_align)) })

        val alignOptions = listOf(
            stringResource(R.string.left),
            stringResource(R.string.center),
            stringResource(R.string.right)
        )
        val alignIcons = remember {
            listOf(
                Icons.AutoMirrored.Outlined.FormatAlignLeft,
                Icons.Outlined.FormatAlignCenter,
                Icons.AutoMirrored.Outlined.FormatAlignRight
            )
        }

        SegmentedSetting(
            options = alignOptions,
            selected = settingsState.titleAlignment,
            onSelect = { sharedViewModel.putPreferenceValue(Constants.Preferences.TITLE_ALIGN, it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) { index, option ->
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = alignIcons[index],
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(option, maxLines = 1, modifier = Modifier.basicMarquee())
            }
        }

        HorizontalDivider()

        SwitchSetting(
            icon = Icons.Outlined.Save,
            contentDescription = "Auto save",
            title = stringResource(R.string.auto_save),
            checked = settingsState.isAutoSaveEnabled,
            onCheckedChange = { sharedViewModel.putPreferenceValue(Constants.Preferences.IS_AUTO_SAVE_ENABLED, it) }
        )

        HorizontalDivider()

        SwitchSetting(
            icon = Icons.Outlined.FormatListNumbered,
            contentDescription = "Line Numbers",
            title = stringResource(R.string.line_numbers),
            checked = settingsState.showLineNumbers,
            onCheckedChange = { sharedViewModel.putPreferenceValue(Constants.Preferences.SHOW_LINE_NUMBERS, it) }
        )

        HorizontalDivider()

        SwitchSetting(
            icon = Icons.Outlined.Spellcheck,
            contentDescription = "Lint",
            title = "Markdown " + stringResource(R.string.lint),
            checked = settingsState.isLintActive,
            onCheckedChange = { sharedViewModel.putPreferenceValue(Constants.Preferences.IS_LINT_ACTIVE, it) },
            supportingText = stringResource(R.string.lint_description)
        )

        Spacer(Modifier.navigationBarsPadding())
    }
}
