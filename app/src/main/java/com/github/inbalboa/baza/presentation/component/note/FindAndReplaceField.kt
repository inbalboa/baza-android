package com.github.inbalboa.baza.presentation.component.note

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults.Container
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.theme.ArrowDownward
import com.github.inbalboa.baza.presentation.theme.ArrowUpward
import com.github.inbalboa.baza.presentation.theme.Autorenew
import com.github.inbalboa.baza.presentation.theme.LocationSearching

@Stable
data class FindAndReplaceState(
    val search: TextFieldState = TextFieldState(),
    val replace: TextFieldState = TextFieldState(),
    val scrollDirection: ScrollDirection? = null,
    val replaceType: ReplaceType? = null
) {
    val searchWord get() = search.text.toString()
    val replaceWord get() = replace.text.toString()
}

enum class ScrollDirection {
    NEXT, PREVIOUS
}

enum class ReplaceType {
    ALL, CURRENT
}

@Composable
fun FindAndReplaceField(
    state: FindAndReplaceState,
    matchCount: Int,
    onStateUpdate: (FindAndReplaceState) -> Unit
) = Column(
    modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
) {
    Row(
        modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
    ) {
        CustomTextField(
            modifier = Modifier.weight(1f),
            state = state.search,
            leadingIcon = Icons.Outlined.LocationSearching,
            suffix = {
                Text(
                    modifier = Modifier.padding(end = 8.dp),
                    text = if (state.searchWord.isBlank()) "" else matchCount.toString(),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            },
            placeholderText = stringResource(R.string.find)
        )
        IconButton(onClick = {
            onStateUpdate(state.copy(scrollDirection = ScrollDirection.PREVIOUS))
        }) {
            Icon(
                imageVector = Icons.Outlined.ArrowUpward, contentDescription = "PREVIOUS"
            )
        }
        IconButton(onClick = {
            onStateUpdate(state.copy(scrollDirection = ScrollDirection.NEXT))
        }) {
            Icon(
                imageVector = Icons.Outlined.ArrowDownward, contentDescription = "Next"
            )
        }

        IconButton(onClick = {
            state.search.clearText()
            state.replace.clearText()
        }) {
            Icon(
                imageVector = Icons.Outlined.Close, contentDescription = "Clear"
            )
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
    ) {
        CustomTextField(
            modifier = Modifier
                .padding(end = 8.dp)
                .weight(1f),
            state = state.replace,
            leadingIcon = Icons.Outlined.Autorenew,
            placeholderText = stringResource(R.string.replace)
        )
        IconButton(onClick = { onStateUpdate(state.copy(replaceType = ReplaceType.CURRENT)) }) {
            Icon(
                painter = painterResource(id = R.drawable.replace),
                contentDescription = "Replace"
            )
        }
        IconButton(onClick = { onStateUpdate(state.copy(replaceType = ReplaceType.ALL)) }) {
            Icon(
                painter = painterResource(id = R.drawable.replace_all),
                contentDescription = "Replace all"
            )
        }
    }
    Spacer(modifier = Modifier.height(4.dp))
}

// A BasicTextField, since OutlinedTextField's built-in padding and height do not fit here
@Composable
fun CustomTextField(
    modifier: Modifier = Modifier,
    state: TextFieldState,
    isError: Boolean = false,
    leadingIcon: ImageVector,
    suffix: @Composable (() -> Unit)? = null,
    placeholderText: String = ""
) {
    val focusManager = LocalFocusManager.current
    val interactionSource = remember { MutableInteractionSource() }

    BasicTextField(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        interactionSource = interactionSource,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onKeyboardAction = { focusManager.clearFocus() },
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = TextFieldDefaults.decorator(
            state = state,
            enabled = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            outputTransformation = null,
            interactionSource = interactionSource,
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null
                )
            },
            placeholder = {
                Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                )
            },
            suffix = suffix,
            contentPadding = PaddingValues(0.dp),
            container = {
                Container(
                    enabled = true,
                    isError = isError,
                    interactionSource = interactionSource,
                    colors = OutlinedTextFieldDefaults.colors()
                        .copy(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            errorContainerColor = MaterialTheme.colorScheme.errorContainer,
                            focusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            errorTextColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                    shape = MaterialTheme.shapes.small
                )
            }
        )
    )
}
