package com.github.inbalboa.baza.presentation.component.setting

import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun SettingItem(
    headlineText: String,
    supportingText: String,
    modifier: Modifier = Modifier,
    leadingContent: @Composable (() -> Unit)? = null
) = ListItem(
    modifier = modifier,
    content = {
        Text(
            text = headlineText,
            maxLines = 1
        )
    },
    supportingContent = {
        Text(
            text = supportingText,
            maxLines = 1,
            modifier = Modifier.basicMarquee()
        )
    },
    leadingContent = leadingContent,
    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
)

/** A row of [options] of which one, at index [selected], is chosen; [label] draws each button's content. */
@Composable
fun SegmentedSetting(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (index: Int, option: String) -> Unit = { _, option ->
        Text(option, maxLines = 1, modifier = Modifier.basicMarquee())
    }
) {
    val hapticFeedback = LocalHapticFeedback.current
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onSelect(index)
                },
                selected = index == selected
            ) {
                label(index, option)
            }
        }
    }
}

/** A setting turned on and off with a switch, which gives the toggle haptic. */
@Composable
fun SwitchSetting(
    icon: ImageVector,
    contentDescription: String,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supportingText: String? = null
) {
    val hapticFeedback = LocalHapticFeedback.current
    ListItem(
        leadingContent = { Icon(imageVector = icon, contentDescription = contentDescription) },
        content = { Text(text = title) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = { isChecked ->
                    hapticFeedback.performHapticFeedback(
                        if (isChecked) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                    )
                    onCheckedChange(isChecked)
                }
            )
        },
        supportingContent = supportingText?.let { { Text(text = it) } }
    )
}

@Preview
@Composable
fun SettingItemPreview() {
    SettingItem(
        headlineText = "Headline",
        supportingText = "Supporting"
    )
}