package com.github.inbalboa.baza.presentation.component.dialog

import android.content.ActivityNotFoundException
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.documentfile.provider.DocumentFile
import com.github.inbalboa.baza.R
import com.github.inbalboa.baza.presentation.component.TextOptionButton
import com.github.inbalboa.baza.data.local.copyToAttachments

@Composable
fun AudioSelectionDialog(
    onDismiss: () -> Unit,
    onAudioSelected: (String) -> Unit
) {
    val context = LocalContext.current

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            saveAudioToAttachments(context, it, onAudioSelected)
        }
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.data?.let { uri ->
            saveAudioToAttachments(context, uri, onAudioSelected)
        }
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

private fun saveAudioToAttachments(
    context: Context,
    sourceUri: Uri,
    onAudioSelected: (String) -> Unit
) {
    try {
        copyToAttachments(context, sourceUri, "audio.${getFileExtension(context, sourceUri)}")?.let(onAudioSelected)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun getFileExtension(context: Context, uri: Uri): String {
    val sourceFile = DocumentFile.fromSingleUri(context, uri)

    sourceFile?.name?.let { name ->
        val lastDot = name.lastIndexOf('.')
        if (lastDot > 0) {
            return name.substring(lastDot + 1)
        }
    }

    val mimeType = sourceFile?.type ?: context.contentResolver.getType(uri)
    return when (mimeType) {
        "audio/mpeg" -> "mp3"
        "audio/wav", "audio/x-wav" -> "wav"
        "audio/ogg" -> "ogg"
        "audio/aac" -> "aac"
        "audio/x-m4a" -> "m4a"
        else -> "mp3"
    }
}
