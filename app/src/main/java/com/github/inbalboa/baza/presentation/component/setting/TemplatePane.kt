package com.github.inbalboa.baza.presentation.component.setting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.github.inbalboa.baza.presentation.theme.AccessTime
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.component.note.CustomTextField
import com.github.inbalboa.baza.presentation.util.Constants
import com.github.inbalboa.baza.data.local.TEMPLATES_DIR
import com.github.inbalboa.baza.presentation.util.TemplateProcessor.Companion.DEFAULT_DATE_FORMAT
import com.github.inbalboa.baza.presentation.util.TemplateProcessor.Companion.DEFAULT_TIME_FORMAT
import com.github.inbalboa.baza.presentation.util.rememberCustomTabsIntent
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.drop

@Composable
fun TemplatePane(sharedViewModel: SharedViewModel) {

    val settingsState by sharedViewModel.settingsStateFlow.collectAsStateWithLifecycle()

    val dateFormatter = rememberTextFieldState(settingsState.dateFormatter)
    val timeFormatter = rememberTextFieldState(settingsState.timeFormatter)

    // What each pattern gives now, as templates will insert it; null when the pattern is invalid
    val datePreview = preview(dateFormatter.text.toString().ifBlank { DEFAULT_DATE_FORMAT })
    val timePreview = preview(timeFormatter.text.toString().ifBlank { DEFAULT_TIME_FORMAT })

    Column(
        Modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        ListItem(
            content = { Text(text = stringResource(R.string.template_folder_location)) },
            supportingContent = { Text(text = stringResource(R.string.files_in_this_folder_will_be_available_as_templates)) },
            overlineContent = { Text(text = "$TEMPLATES_DIR/") })

        HorizontalDivider()

        FormatSetting(
            title = stringResource(R.string.date_format),
            hint = stringResource(R.string.date_in_the_template_file_will_be_replaced_with_this_value) +
                    stringResource(R.string.you_can_also_use_date_yyyy_mm_dd_to_override_the_format_once),
            preview = datePreview.orEmpty(),
            state = dateFormatter,
            isError = datePreview == null,
            icon = Icons.Outlined.DateRange,
            placeholder = "YYYY-MM-DD"
        ) {
            sharedViewModel.putPreferenceValue(Constants.Preferences.DATE_FORMATTER, it)
        }

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalDivider()

        FormatSetting(
            title = stringResource(R.string.time_format),
            hint = stringResource(R.string.time_in_the_template_file_will_be_replaced_with_this_value) +
                    stringResource(R.string.you_can_also_use_time_hh_mm_to_override_the_format_once),
            preview = timePreview.orEmpty(),
            state = timeFormatter,
            isError = timePreview == null,
            icon = Icons.Outlined.AccessTime,
            placeholder = "HH:mm"
        ) {
            sharedViewModel.putPreferenceValue(Constants.Preferences.TIME_FORMATTER, it)
        }

        Spacer(Modifier.navigationBarsPadding())
    }
}

private fun preview(pattern: String): String? =
    runCatching { LocalDateTime.now().format(DateTimeFormatter.ofPattern(pattern)) }.getOrNull()

@Composable
private fun FormatSetting(
    title: String,
    hint: String,
    preview: String,
    state: TextFieldState,
    isError: Boolean,
    icon: ImageVector,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    // drop(1): the first value is already saved
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.drop(1).collect { onValueChange(it) } }
    val customTabsIntent = rememberCustomTabsIntent()
    val context = LocalContext.current

    ListItem(
        content = { Text(text = title) },
        supportingContent = {
            val linkColor = MaterialTheme.colorScheme.primary
            val annotatedString = buildAnnotatedString {
                append(hint)
                append(stringResource(R.string.for_more_syntax_refer_to))
                withLink(
                    LinkAnnotation.Url(
                        "https://developer.android.com/reference/java/time/format/DateTimeFormatter",
                        TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor, textDecoration = TextDecoration.Underline
                            )
                        )
                    ) {
                        val url = (it as LinkAnnotation.Url).url
                        customTabsIntent.launchUrl(context, url.toUri())
                    }) {
                    append(stringResource(R.string.format_reference))
                }
                append(stringResource(R.string.your_current_syntax_looks_like_this, preview))
            }
            Text(text = annotatedString)
        })

    Row(
        Modifier
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp)
    ) {
        CustomTextField(
            state = state,
            isError = isError,
            leadingIcon = icon,
            placeholderText = placeholder
        )
    }
}
