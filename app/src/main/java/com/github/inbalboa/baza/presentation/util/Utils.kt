package com.github.inbalboa.baza.presentation.util

import android.content.Context
import android.content.Intent
import android.icu.text.DateFormat
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.documentfile.provider.DocumentFile
import com.github.inbalboa.baza.data.local.openSharedDocument
import kotlinx.serialization.Serializable

fun Intent.isTextMimeType() = type?.startsWith(Constants.MIME_TYPE_TEXT) == true

@Stable
@Serializable
data class SharedContent(val fileName: String = "", val content: String = "")

fun Intent.parseSharedContent() = SharedContent(
    fileName = getStringExtra(Intent.EXTRA_SUBJECT).orEmpty(),
    content = getStringExtra(Intent.EXTRA_TEXT).orEmpty()
)

fun Context.readText(uri: Uri): String =
    requireNotNull(openSharedDocument(uri)).bufferedReader().use { it.readText() }

fun getFileName(context: Context, uri: Uri): String? {
    val docFile = DocumentFile.fromSingleUri(context, uri)
    return docFile?.name
}

fun findAllIndices(text: String, word: String): List<Pair<Int, Int>> {
    if (word.isBlank()) return emptyList()

    return buildList {
        var index = text.indexOf(word)
        while (index != -1) {
            add(index to (index + word.length))
            index = text.indexOf(word, index + word.length)
        }
    }
}

@Composable
fun rememberDateTimeFormatter(): DateFormat {
    return remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
}

@Composable
fun rememberCustomTabsIntent(): CustomTabsIntent {
    return remember {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
    }
}