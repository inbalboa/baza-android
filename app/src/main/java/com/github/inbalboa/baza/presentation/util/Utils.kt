package com.github.inbalboa.baza.presentation.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.icu.text.DateFormat
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.github.inbalboa.baza.data.local.openSharedDocument
import com.github.inbalboa.baza.presentation.component.note.isWebLink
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
fun rememberCustomTabsUriHandler(): UriHandler {
    val context = LocalContext.current
    return remember(context) {
        val customTabsIntent = CustomTabsIntent.Builder().setShowTitle(true).build()
        object : UriHandler {
            override fun openUri(uri: String) {
                if (uri.isWebLink()) try {
                    customTabsIntent.launchUrl(context, uri.toUri())
                } catch (_: ActivityNotFoundException) {
                    // No browser installed
                }
            }
        }
    }
}