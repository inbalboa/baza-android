package com.github.inbalboa.baza.presentation.component.dialog

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.component.TextOptionButton

@Composable
fun AudioSelectionDialog(
    onDismiss: () -> Unit,
    onAudioSelected: (Uri) -> Unit
) {
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let(onAudioSelected)
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.data?.let(onAudioSelected)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TextOptionButton(
                    buttonText = stringResource(R.string.select_audio),
                    onButtonClick = {
                        audioPickerLauncher.launch("audio/*")
                    }
                )

                TextOptionButton(
                    buttonText = stringResource(R.string.record_audio),
                    onButtonClick = {
                        val intent = Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION)
                        try {
                            recordAudioLauncher.launch(intent)
                        } catch (e: ActivityNotFoundException) {
                            e.printStackTrace()
                        }
                    }
                )
            }
        },
        confirmButton = {}
    )
}
