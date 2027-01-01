package com.github.inbalboa.baza.presentation.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.icu.text.DateFormat
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.documentfile.provider.DocumentFile
import kotlinx.serialization.Serializable

fun Intent.isTextMimeType() = type?.startsWith(Constants.MIME_TYPE_TEXT) == true

/** Text another app sent, or a whole file it opened with this one ([isFile]), which is read like an imported file. */
@Stable
@Serializable
data class SharedContent(val fileName: String = "", val content: String = "", val isFile: Boolean = false)

@SuppressLint("Range")
fun Intent.parseSharedContent(context: Context): SharedContent {
    return when (action) {
        Intent.ACTION_SEND -> {
            SharedContent(
                fileName = getStringExtra(Intent.EXTRA_SUBJECT).orEmpty(),
                content = getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            )
        }

        Intent.ACTION_VIEW, Intent.ACTION_EDIT -> {
            var text = ""
            var fileName = ""
            val uri = data
            if (uri != null && isTextMimeType()) {
                try {
                    fileName = getFileName(context, uri).orEmpty()
                    text = context.readText(uri)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            SharedContent(fileName, text, isFile = true)
        }

        else -> SharedContent()
    }
}

/** Reads a `content://` or `file://` document as text. */
fun Context.readText(uri: Uri): String =
    requireNotNull(contentResolver.openInputStream(uri)).bufferedReader().use { it.readText() }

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
            index = text.indexOf(word, index + 1)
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

fun IntRange.overlaps(other: IntRange): Boolean {
    return this.first <= other.last && other.first <= this.last
}