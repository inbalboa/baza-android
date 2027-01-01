package com.github.inbalboa.baza.presentation.event

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import com.github.inbalboa.baza.data.local.entity.NoteEntity

sealed interface DatabaseEvent {

    data object RemoveUselessFiles : DatabaseEvent

    data class ImportFiles(
        val context: Context,
        val tags: List<String>,
        val uriList: List<Uri>
    ) : DatabaseEvent

    data class ExportFiles(
        val context: Context,
        val notes: List<NoteEntity>,
        val folder: Uri
    ) : DatabaseEvent


    data class ImportImages(
        val context: Context,
        val uriList: List<Uri>,
        val into: TextFieldState
    ) : DatabaseEvent

    data class ImportMedia(
        val context: Context,
        val uri: Uri,
        val element: String,
        val into: TextFieldState
    ) : DatabaseEvent
}
