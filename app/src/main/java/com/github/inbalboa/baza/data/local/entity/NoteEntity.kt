package com.github.inbalboa.baza.data.local.entity

data class NoteEntity(
    // Path of the markdown file relative to the repository root, e.g. "notes/Ideas.md"; null until saved
    val id: String? = null,
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val favorited: Boolean = false,
    val timestamp: Long,
    val created: Long = timestamp
)

/** Notable treats `a/b` as a child of `a`, so filtering by `a` also shows notes tagged `a/b`. */
fun String.isTagOrChildOf(tag: String) =
    this == tag || (length > tag.length && this[tag.length] == '/' && startsWith(tag))

fun NoteEntity.hasTag(tag: String) = tags.any { it.isTagOrChildOf(tag) }

fun String.retagged(from: String, to: String?): String? = when {
    !isTagOrChildOf(from) -> this
    to == null -> null
    else -> normalizeTag(to) + removePrefix(from)
}

/** `#Work/ Projects ` becomes `Work/ Projects`. */
fun normalizeTag(input: String) = input.trim().removePrefix("#").trim().trim('/')
