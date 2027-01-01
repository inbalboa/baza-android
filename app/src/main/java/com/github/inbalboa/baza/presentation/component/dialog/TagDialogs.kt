package com.github.inbalboa.baza.presentation.component.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import com.github.inbalboa.baza.presentation.theme.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.data.local.entity.normalizeTag

/** Pick any number of existing tags or type new ones. */
@Composable
fun TagsDialog(
    hint: String,
    selected: List<String>,
    allTags: List<String>,
    onDismissRequest: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var checked by remember { mutableStateOf(selected) }
    var newTag by remember { mutableStateOf("") }
    val options = remember(allTags, checked) { (allTags + checked).distinct() }

    fun addNewTag() {
        val tag = normalizeTag(newTag)
        if (tag.isNotEmpty() && tag !in checked) checked = checked + tag
        newTag = ""
    }

    AlertDialog(
        title = { Text(text = hint) },
        text = {
            Column {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = newTag,
                    onValueChange = { newTag = it },
                    singleLine = true,
                    placeholder = { Text(text = stringResource(R.string.new_tag)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addNewTag() }),
                    trailingIcon = {
                        IconButton(enabled = newTag.isNotBlank(), onClick = ::addNewTag) {
                            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.new_tag))
                        }
                    }
                )
                HorizontalDivider(Modifier.padding(top = 8.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(options, key = { it }) { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    checked = if (tag in checked) checked - tag else checked + tag
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = tag in checked, onCheckedChange = null, modifier = Modifier.padding(vertical = 12.dp))
                            Icon(
                                modifier = Modifier.padding(start = 16.dp),
                                imageVector = Icons.Outlined.Tag,
                                tint = MaterialTheme.colorScheme.primary,
                                contentDescription = null
                            )
                            Text(
                                text = tag,
                                modifier = Modifier.padding(start = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(Modifier.fillMaxWidth())
            }
        },
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(id = android.R.string.cancel))
            }
        },
        confirmButton = {
            val haptic = LocalHapticFeedback.current
            Button(onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                addNewTag() // a typed but not yet added tag counts too
                onConfirm(checked)
                onDismissRequest()
            }) {
                Text(text = stringResource(id = android.R.string.ok))
            }
        }
    )
}

@Composable
fun RenameTagDialog(
    tag: String,
    onDismissRequest: () -> Unit,
    onRename: (String) -> Unit
) {
    var text by remember { mutableStateOf(tag) }
    val name = normalizeTag(text)
    AlertDialog(
        title = { Text(text = stringResource(R.string.rename_tag)) },
        text = {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text(text = stringResource(R.string.name)) }
            )
        },
        onDismissRequest = onDismissRequest,
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(id = android.R.string.cancel))
            }
        },
        confirmButton = {
            val haptic = LocalHapticFeedback.current
            Button(
                enabled = name.isNotEmpty(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    if (name != tag) onRename(name)
                    onDismissRequest()
                }
            ) {
                Text(text = stringResource(id = android.R.string.ok))
            }
        }
    )
}
