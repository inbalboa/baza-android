package com.github.inbalboa.baza.presentation.component.setting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.component.dialog.ProgressDialog
import com.github.inbalboa.baza.presentation.event.DatabaseEvent
import com.github.inbalboa.baza.presentation.theme.CleaningServices
import com.github.inbalboa.baza.presentation.viewmodel.SharedViewModel

@Composable
fun DataPane(sharedViewModel: SharedViewModel) {

    val actionState by sharedViewModel.dataActionStateFlow.collectAsStateWithLifecycle()

    val hapticFeedback = LocalHapticFeedback.current

    Column(Modifier.verticalScroll(rememberScrollState())) {

        ListItem(
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.CleaningServices,
                    contentDescription = "Clean"
                )
            },
            content = { Text(text = stringResource(R.string.free_up_space)) },
            supportingContent = {
                Text(
                    text = stringResource(R.string.free_up_detail)
                )
            },
            trailingContent = {
                TextButton(
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                        sharedViewModel.onDatabaseEvent(DatabaseEvent.RemoveUselessFiles)
                    },
                    colors = ButtonDefaults.textButtonColors().copy(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.tertiary
                    )
                ) {
                    Text(text = stringResource(R.string.clean))
                }
            },
        )

        Spacer(Modifier.navigationBarsPadding())
    }

    ProgressDialog(state = actionState, onDismissRequest = sharedViewModel::cancelDataAction)
}
