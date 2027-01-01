package com.github.inbalboa.baza.data.local

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.net.URLDecoder

const val ATTACHMENTS_DIR = "attachments"
const val ATTACHMENT_PREFIX = "@attachment/"
const val TEMPLATES_DIR = "templates"

/** The git working tree with the notes. */
fun repoDir(context: Context) = File(context.filesDir, "repo")

/** Notable keeps images, audio and video in `attachments/`, linked as `@attachment/<name>`. */
fun attachmentsDir(context: Context) = File(repoDir(context), ATTACHMENTS_DIR)

/** Note templates live in the repository too, so they sync like the notes. */
fun templatesDir(context: Context) = File(repoDir(context), TEMPLATES_DIR)

// Path separators and what other systems reject in a file name
private const val RESERVED = """\\/:*?"<>|#\p{Cntrl}"""

/** Notable's rule for naming a file after [title]: no path separators or characters other systems reject. */
fun fileNameFor(title: String) = title.replace(Regex("[$RESERVED]"), " ").trim()
    .take(80).trimEnd(Char::isHighSurrogate).trim('.', ' ').ifEmpty { "Untitled" }

fun templateFile(context: Context, name: String) = File(templatesDir(context), fileNameFor(name) + ".md")

/** Saves [content] as the template `<name>.md`, replacing one with the same name. */
fun saveTemplate(context: Context, name: String, content: String) =
    templateFile(context, name).apply { parentFile?.mkdirs() }.writeText(content)

/** The file behind `@attachment/x.png`, `../attachments/x.png` or a bare `x.png`, if there is one. */
fun resolveAttachment(context: Context, src: String): File? =
    // Decoded first, so an escaped `/` stays inside the folder
    decodeLink(src).substringAfterLast('/').takeIf { it.isNotEmpty() }
        ?.let { File(attachmentsDir(context), it) }?.takeIf { it.isFile }

private val percentEscapes = Regex("(?:%[0-9A-Fa-f]{2})+")

fun decodeLink(link: String) = percentEscapes.replace(link) { URLDecoder.decode(it.value, Charsets.UTF_8) }

/** `<name>_<time>.<ext>`, with `_` for what would break the link in a note (a space, a parenthesis, `%`) and for what [fileNameFor] keeps out. */
fun attachmentFileName(name: String, time: Long): String {
    val safe = name.replace(Regex("""[\s()%$RESERVED]+"""), "_")
    val extension = safe.substringAfterLast('.', "")
    return safe.substringBeforeLast('.').trimEnd('_') + "_" + time + if (extension.isEmpty()) "" else ".$extension"
}

/** Opens a document another app passed: only a `content://` one, as through `file://` any app could have this one read its own private files, the git token among them. */
fun Context.openSharedDocument(uri: Uri): InputStream? {
    require(uri.scheme == ContentResolver.SCHEME_CONTENT) { "Not a content URI: $uri" }
    return contentResolver.openInputStream(uri)
}

/** Copies [uri] into the attachments folder as [attachmentFileName]; returns the link to put in the note. */
fun copyToAttachments(context: Context, uri: Uri, name: String): String? {
    val input = context.openSharedDocument(uri) ?: return null
    val fileName = attachmentFileName(name, System.currentTimeMillis())
    val target = File(attachmentsDir(context).apply { mkdirs() }, fileName)
    input.use { source -> target.outputStream().use { source.copyTo(it) } }
    return ATTACHMENT_PREFIX + fileName
}
