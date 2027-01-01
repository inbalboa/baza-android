package com.github.inbalboa.baza.data.local

import com.github.inbalboa.baza.data.local.entity.NoteEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * A markdown note in Notable's layout: optional YAML front matter followed by the body.
 * [entries] keeps every front matter entry as raw lines, so keys this app does not manage
 * (pinned, attachments, anything another client wrote) survive a rewrite untouched.
 */
data class NoteFile(
    val title: String? = null,
    val tags: List<String> = emptyList(),
    val created: Long? = null,
    val modified: Long? = null,
    val favorited: Boolean = false,
    val body: String = "",
    val entries: List<Pair<String, List<String>>> = emptyList()
) {
    /** Missing values fall back to the file's name and time, as Notable does. */
    fun toNoteEntity(id: String?, fallbackTitle: String, fallbackTime: Long): NoteEntity {
        val modified = modified ?: fallbackTime
        return NoteEntity(
            id = id,
            title = title ?: fallbackTitle,
            content = body,
            tags = tags,
            favorited = favorited,
            timestamp = modified,
            created = created ?: modified
        )
    }
}

/** A text file as a new note, read as Notable reads one: the front matter, else the file's name without the extension. */
fun noteFromFile(text: String, fileName: String?) = NotableFormat.parse(text).toNoteEntity(
    id = null,
    fallbackTitle = fileName?.substringBeforeLast(".").orEmpty(),
    fallbackTime = System.currentTimeMillis()
)

object NotableFormat {

    private const val TITLE = "title"
    private const val FAVORITED = "favorited"
    private val createdKeys = listOf("created", "date")
    private val modifiedKeys = listOf("modified", "updated", "lastmod", "lastModified")
    private val tagKeys = listOf("tags", "categories", "keywords")

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    fun parse(raw: String): NoteFile {
        val text = raw.removePrefix("\uFEFF").replace("\r\n", "\n")
        val firstBreak = text.indexOf('\n')
        if (firstBreak == -1 || text.substring(0, firstBreak).trimEnd() != "---") return NoteFile(body = text)

        // Only the front matter is split into lines; the body is cut out in one piece
        val frontMatter = mutableListOf<String>()
        val body: String
        var lineStart = firstBreak + 1
        while (true) {
            val lineEnd = text.indexOf('\n', lineStart).let { if (it == -1) text.length else it }
            val line = text.substring(lineStart, lineEnd)
            if (line.trimEnd() == "---" || line.trimEnd() == "...") {
                body = if (lineEnd == text.length) "" else text.substring(lineEnd + 1).removePrefix("\n")
                break
            }
            if (lineEnd == text.length) return NoteFile(body = text) // never closed
            frontMatter += line
            lineStart = lineEnd + 1
        }

        val entries = mutableListOf<Pair<String, MutableList<String>>>()
        for (line in frontMatter) {
            val startsEntry = line.isNotEmpty() && !line[0].isWhitespace() && line[0] != '-' &&
                    line[0] != '#' && line.contains(':')
            if (startsEntry || entries.isEmpty()) {
                entries += line.substringBefore(':').trim() to mutableListOf(line)
            } else {
                entries.last().second += line
            }
        }
        val values = entries.associate { [key, raw] -> key to raw }
        fun first(keys: List<String>) = keys.firstNotNullOfOrNull { values[it] }

        return NoteFile(
            title = values[TITLE]?.let { scalar(it) }?.takeIf { it.isNotEmpty() },
            tags = first(tagKeys)?.let { list(it) }.orEmpty(),
            created = first(createdKeys)?.let { parseDate(scalar(it)) },
            modified = first(modifiedKeys)?.let { parseDate(scalar(it)) },
            // YAML 1.2 booleans, as Notable reads them: `yes` is a string there
            favorited = values[FAVORITED]?.let { scalar(it) }.equals("true", ignoreCase = true),
            body = body,
            entries = entries
        )
    }

    fun serialize(note: NoteFile): String {
        // Write each value back under the key the file already uses (e.g. `date` instead of `created`)
        fun keyOf(aliases: List<String>) =
            aliases.firstOrNull { alias -> note.entries.any { it.first == alias } } ?: aliases.first()
        val tagKey = keyOf(tagKeys)
        // With no tags left the key stays as `[]` if dropping it would let another, such as `keywords`, be read instead
        val noTags = "[]".takeIf { note.entries.any { it.first in tagKeys && it.first != tagKey } }
        val managed = linkedMapOf(
            TITLE to note.title?.replace('\n', ' ')?.trim()?.takeIf { it.isNotEmpty() }?.let { quote(it) },
            keyOf(createdKeys) to note.created?.let { "'${dateFormatter.format(Instant.ofEpochMilli(it))}'" },
            keyOf(modifiedKeys) to note.modified?.let { "'${dateFormatter.format(Instant.ofEpochMilli(it))}'" },
            tagKey to (note.tags.takeIf { it.isNotEmpty() }?.joinToString(", ", "[", "]") { quote(it) } ?: noTags),
            FAVORITED to "true".takeIf { note.favorited }
        )
        val out = mutableListOf<String>()
        // A repeated key is written once: the parser would read the last, stale one
        val managedKeys = managed.keys.toSet()
        for ([key, raw] in note.entries) {
            if (key in managedKeys) managed.remove(key)?.let { out += "$key: $it" } else out += raw
        }
        managed.forEach { (key, value) -> if (value != null) out += "$key: $value" }
        return if (out.isEmpty()) note.body
        else "---\n${out.joinToString("\n")}\n---\n\n${note.body}"
    }

    /** Value of a `key: value` entry, without quotes. */
    private fun scalar(raw: List<String>): String =
        unquote(raw.first().substringAfter(':').trim())

    /** Items of `key: [a, b]`, `key: a b` or a block list of `- a` lines. */
    private fun list(raw: List<String>): List<String> {
        val inline = raw.first().substringAfter(':').trim()
        val items = when {
            inline.startsWith("[") -> splitFlow(inline.removePrefix("[").removeSuffix("]"))
            inline.isNotEmpty() -> inline.split(separators)
            else -> raw.drop(1).map { it.trim() }.filter { it.startsWith("-") }
                .map { it.removePrefix("-").trim() }
        }
        return items.map { unquote(it.trim()).removePrefix("#") }.filter { it.isNotEmpty() }.distinct()
    }

    private fun splitFlow(s: String): List<String> {
        val items = mutableListOf<String>()
        val current = StringBuilder()
        var quote: Char? = null
        for (c in s) {
            when {
                quote != null -> { current.append(c); if (c == quote) quote = null }
                c == '\'' || c == '"' -> { current.append(c); quote = c }
                c == ',' -> { items += current.toString(); current.clear() }
                else -> current.append(c)
            }
        }
        items += current.toString()
        return items
    }

    private fun unquote(s: String): String = when {
        s.length >= 2 && s.startsWith("'") && s.endsWith("'") -> s.substring(1, s.length - 1).replace("''", "'")
        s.length >= 2 && s.startsWith("\"") && s.endsWith("\"") ->
            s.substring(1, s.length - 1).replace("\\\"", "\"").replace("\\\\", "\\")
        else -> s
    }

    private val separators = Regex("[\\s,]+")

    private val plainUnsafe = Regex("""^[-?:,\[\]{}#&*!|>'"%@`\s]|\s#|\s$|[:,\[\]{}]|^(true|false|null|~|yes|no|on|off|[-+]?[\d.]+)$""", RegexOption.IGNORE_CASE)

    private fun quote(s: String): String =
        if (s.isNotEmpty() && !plainUnsafe.containsMatchIn(s)) s else "'${s.replace("'", "''")}'"

    private fun parseDate(s: String): Long? {
        if (s.isEmpty()) return null
        s.toLongOrNull()?.let { return if (it < 100_000_000_000L) it * 1000 else it }
        return runCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }
            .recoverCatching { Instant.parse(s).toEpochMilli() }
            .recoverCatching { LocalDateTime.parse(s.replace(' ', 'T')).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            .recoverCatching { LocalDate.parse(s).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            .getOrNull()
    }
}
