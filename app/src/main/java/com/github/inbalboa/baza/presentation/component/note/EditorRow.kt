package com.github.inbalboa.baza.presentation.component.note

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.theme.AddChart
import com.github.inbalboa.baza.presentation.theme.CheckBox
import com.github.inbalboa.baza.presentation.theme.Code
import com.github.inbalboa.baza.presentation.theme.DataArray
import com.github.inbalboa.baza.presentation.theme.DataObject
import com.github.inbalboa.baza.presentation.theme.Feedback
import com.github.inbalboa.baza.presentation.theme.FormatBold
import com.github.inbalboa.baza.presentation.theme.FormatIndentDecrease
import com.github.inbalboa.baza.presentation.theme.FormatIndentIncrease
import com.github.inbalboa.baza.presentation.theme.FormatItalic
import com.github.inbalboa.baza.presentation.theme.FormatPaint
import com.github.inbalboa.baza.presentation.theme.FormatQuote
import com.github.inbalboa.baza.presentation.theme.FormatUnderlined
import com.github.inbalboa.baza.presentation.theme.HorizontalRule
import com.github.inbalboa.baza.presentation.theme.Image
import com.github.inbalboa.baza.presentation.theme.Label
import com.github.inbalboa.baza.presentation.theme.Lightbulb
import com.github.inbalboa.baza.presentation.theme.Link
import com.github.inbalboa.baza.presentation.theme.Mic
import com.github.inbalboa.baza.presentation.theme.ReportGmailerrorred
import com.github.inbalboa.baza.presentation.theme.StrikethroughS
import com.github.inbalboa.baza.presentation.theme.TableChart
import com.github.inbalboa.baza.presentation.theme.TextSnippet
import com.github.inbalboa.baza.presentation.theme.Title
import com.github.inbalboa.baza.presentation.theme.VideoFile

@Preview(showBackground = true)
@Composable
fun MarkdownEditorRowPreview() {
    MarkdownEditorRow(
        state = TextFieldState(),
        onTableButtonClick = {},
        onListButtonClick = {},
        onTaskButtonClick = {},
        onLinkButtonClick = {},
        onImageButtonClick = {},
        onAudioButtonClick = {},
        onVideoButtonClick = {},
        onTemplateClick = {}
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconButtonWithTooltip(
    enabled: Boolean = true,
    imageVector: ImageVector? = null,
    painter: Int? = null,
    tint: Color = LocalContentColor.current,
    contentDescription: String,
    shortCutDescription: String? = null,
    onClick: () -> Unit
) = TooltipBox(
    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
    tooltip = {
        if (shortCutDescription != null) {
            PlainTooltip(
                content = { Text(shortCutDescription) }
            )
        }
    },
    state = rememberTooltipState(),
    focusable = false,
    enableUserInput = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors().copy(contentColor = tint)
    ) {
        if (imageVector != null) {
            Icon(
                imageVector = imageVector,
                contentDescription = contentDescription
            )
        } else {
            Icon(
                painter = painterResource(id = painter!!),
                contentDescription = contentDescription
            )
        }
    }
}

private val headingIcons = listOf(
    R.drawable.format_h1, R.drawable.format_h2, R.drawable.format_h3,
    R.drawable.format_h4, R.drawable.format_h5, R.drawable.format_h6
)

/** The heading toggle and its H1–H6 buttons. */
@Composable
private fun RowScope.HeadingButtons(onEdit: (TextFieldBuffer.() -> Unit) -> Unit) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.Title,
        contentDescription = "Heading Level"
    ) {
        isExpanded = !isExpanded
    }

    AnimatedVisibility(visible = isExpanded) {
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            headingIcons.forEachIndexed { index, icon ->
                IconButtonWithTooltip(
                    painter = icon,
                    contentDescription = "H${index + 1}",
                    shortCutDescription = "Ctrl + ${index + 1}"
                ) {
                    onEdit { addHeader(index + 1) }
                }
            }
        }
    }
}

/** Bold to braces plus indentation. */
@Composable
private fun InlineFormatButtons(onEdit: (TextFieldBuffer.() -> Unit) -> Unit) {
    IconButtonWithTooltip(
        imageVector = Icons.Outlined.FormatBold,
        contentDescription = stringResource(id = R.string.bold),
        shortCutDescription = "Ctrl + B"
    ) {
        onEdit { bold() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.FormatItalic,
        contentDescription = stringResource(id = R.string.italic),
        shortCutDescription = "Ctrl + I"
    ) {
        onEdit { italic() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.FormatUnderlined,
        contentDescription = stringResource(id = R.string.underline),
        shortCutDescription = "Ctrl + U"
    ) {
        onEdit { underline() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.StrikethroughS,
        contentDescription = stringResource(id = R.string.strikethrough),
        shortCutDescription = "Ctrl + D"
    ) {
        onEdit { strikeThrough() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.FormatPaint,
        contentDescription = stringResource(id = R.string.mark),
        shortCutDescription = "Ctrl + M"
    ) {
        onEdit { highlight() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.Code,
        contentDescription = stringResource(id = R.string.code),
        shortCutDescription = "Ctrl + Shift + K"
    ) {
        onEdit { inlineCode() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.DataArray,
        contentDescription = "Brackets"
    ) {
        onEdit { inlineBrackets() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.Outlined.DataObject,
        contentDescription = "Braces"
    ) {
        onEdit { inlineBraces() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.AutoMirrored.Outlined.FormatIndentIncrease,
        contentDescription = "Tab"
    ) {
        onEdit { tab() }
    }

    IconButtonWithTooltip(
        imageVector = Icons.AutoMirrored.Outlined.FormatIndentDecrease,
        contentDescription = "unTab"
    ) {
        onEdit { unTab() }
    }
}

@Composable
fun MarkdownEditorRow(
    state: TextFieldState,
    onTableButtonClick: () -> Unit,
    onListButtonClick: () -> Unit,
    onTaskButtonClick: () -> Unit,
    onLinkButtonClick: () -> Unit,
    onImageButtonClick: () -> Unit,
    onAudioButtonClick: () -> Unit,
    onVideoButtonClick: () -> Unit,
    onTemplateClick: () -> Unit
) {

    val onEdit: (TextFieldBuffer.() -> Unit) -> Unit = { state.edit(it) }
    var isAlertExpanded by rememberSaveable { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .background(BottomAppBarDefaults.containerColor)
            .navigationBarsPadding()
            .height(48.dp)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {

        IconButtonWithTooltip(
            enabled = state.undoState.canUndo,
            painter = R.drawable.undo,
            contentDescription = stringResource(id = R.string.undo),
            shortCutDescription = "Ctrl + Z"
        ) {
            state.undoState.undo()
        }

        IconButtonWithTooltip(
            enabled = state.undoState.canRedo,
            painter = R.drawable.redo,
            contentDescription = stringResource(id = R.string.redo),
            shortCutDescription = "Ctrl + Y"
        ) {
            state.undoState.redo()
        }

        HeadingButtons(onEdit)
        InlineFormatButtons(onEdit)

        IconButtonWithTooltip(
            painter = R.drawable.function,
            contentDescription = stringResource(id = R.string.math),
            shortCutDescription = "Ctrl + Shift + M"
        ) {
            onEdit { inlineMath() }
        }

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.FormatQuote,
            contentDescription = stringResource(id = R.string.quote),
            shortCutDescription = "Ctrl + Shift + Q"
        ) {
            onEdit { quote() }
        }

        IconButtonWithTooltip(
            imageVector = Icons.AutoMirrored.Outlined.Label,
            contentDescription = stringResource(id = R.string.alert),
        ) {
            isAlertExpanded = !isAlertExpanded
        }

        AnimatedVisibility(visible = isAlertExpanded) {
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButtonWithTooltip(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.note_alert),
                ) {
                    onEdit { alert("NOTE") }
                }

                IconButtonWithTooltip(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = stringResource(R.string.tip_alert),
                ) {
                    onEdit { alert("TIP") }
                }

                IconButtonWithTooltip(
                    imageVector = Icons.Outlined.Feedback,
                    contentDescription = stringResource(R.string.important_alert),
                ) {
                    onEdit { alert("IMPORTANT") }

                }
                IconButtonWithTooltip(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = stringResource(R.string.warning_alert),
                ) {
                    onEdit { alert("WARNING") }
                }

                IconButtonWithTooltip(
                    imageVector = Icons.Outlined.ReportGmailerrorred,
                    contentDescription = stringResource(R.string.caution_alert),
                ) {
                    onEdit { alert("CAUTION") }

                }
            }
        }

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.HorizontalRule,
            contentDescription = stringResource(id = R.string.horizontal_rule),
            shortCutDescription = "Ctrl + Shift + R"
        ) {
            onEdit { addRule() }
        }

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.TableChart,
            contentDescription = stringResource(id = R.string.table),
            shortCutDescription = "Ctrl + T",
            onClick = onTableButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.AddChart,
            contentDescription = stringResource(id = R.string.mermaid_diagram),
            shortCutDescription = "Ctrl + Shift + D"
        ) {
            onEdit { addMermaid() }
        }

        IconButtonWithTooltip(
            imageVector = Icons.AutoMirrored.Outlined.List,
            contentDescription = stringResource(id = R.string.list),
            shortCutDescription = "Ctrl + Shift + L",
            onClick = onListButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.CheckBox,
            contentDescription = stringResource(id = R.string.task_list),
            shortCutDescription = "Ctrl + Shift + T",
            onClick = onTaskButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.Link,
            contentDescription = stringResource(id = R.string.link),
            shortCutDescription = "Ctrl + K",
            onClick = onLinkButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.Mic,
            contentDescription = stringResource(id = R.string.audio),
            shortCutDescription = "Ctrl + Shift + A",
            onClick = onAudioButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.VideoFile,
            contentDescription = stringResource(id = R.string.video),
            shortCutDescription = "Ctrl + Shift + V",
            onClick = onVideoButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.Outlined.Image,
            contentDescription = stringResource(id = R.string.image),
            shortCutDescription = "Ctrl + Shift + I",
            onClick = onImageButtonClick
        )

        IconButtonWithTooltip(
            imageVector = Icons.AutoMirrored.Outlined.TextSnippet,
            contentDescription = stringResource(id = R.string.templates),
            shortCutDescription = "Ctrl + Shift + P",
            onClick = onTemplateClick
        )
    }
}
