package com.github.inbalboa.baza.presentation.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.github.inbalboa.baza.R

/** A top bar's ⋮ button and its menu; each item is a label, an icon and what it does. */
@Composable
fun OverflowMenu(vararg items: Triple<Int, ImageVector, () -> Unit>) {
    var isMenuVisible by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isMenuVisible = true }) {
            Icon(imageVector = Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = isMenuVisible, onDismissRequest = { isMenuVisible = false }) {
            items.forEach { (label, icon, onClick) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
                    onClick = {
                        isMenuVisible = false
                        onClick()
                    }
                )
            }
        }
    }
}
