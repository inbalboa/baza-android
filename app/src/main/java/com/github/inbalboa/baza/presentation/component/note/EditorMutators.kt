package com.github.inbalboa.baza.presentation.component.note

import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.TextRange

private fun TextFieldBuffer.inlineWrap(
    startWrappedString: String,
    endWrappedString: String = startWrappedString,
    initialSelection: TextRange = selection
) = if (initialSelection.collapsed) {
    replace(initialSelection.min, initialSelection.min, startWrappedString + endWrappedString)
    selection = TextRange(
        initialSelection.min + startWrappedString.length,
        initialSelection.min + startWrappedString.length
    )
} else {
    replace(initialSelection.min, initialSelection.min, startWrappedString)
    replace(
        initialSelection.max + startWrappedString.length,
        initialSelection.max + startWrappedString.length,
        endWrappedString
    )
    selection = TextRange(
        initialSelection.min,
        initialSelection.max + startWrappedString.length + endWrappedString.length
    )
}

fun TextFieldBuffer.bold() = inlineWrap("**")

fun TextFieldBuffer.italic() = inlineWrap("_")

fun TextFieldBuffer.underline() = inlineWrap("++")

fun TextFieldBuffer.strikeThrough() = inlineWrap("~~")

fun TextFieldBuffer.highlight() = inlineWrap("==")

fun TextFieldBuffer.inlineBrackets() = inlineWrap("[", "]")

fun TextFieldBuffer.inlineBraces() = inlineWrap("{", "}")

fun TextFieldBuffer.inlineCode() = inlineWrap("`")

fun TextFieldBuffer.inlineMath() = inlineWrap("$")

fun TextFieldBuffer.quote() {
    val text = toString()
    val lineStart = text.take(selection.min)
        .lastIndexOf('\n')
        .takeIf { it != -1 }
        ?.let { it + 1 }
        ?: 0

    val initialSelection = selection

    replace(lineStart, lineStart, "> ")
    selection = TextRange(
        initialSelection.min + 2,
        initialSelection.max + 2
    )
}

fun TextFieldBuffer.alert(type: String) {
    val text = toString()
    val lineStart = text.take(selection.min)
        .lastIndexOf('\n')
        .takeIf { it != -1 }
        ?.let { it + 1 }
        ?: 0

    val initialSelection = selection
    val alertType = "> [!$type]"
    replace(lineStart, lineStart, alertType)
    replace(
        lineStart + alertType.length,
        lineStart + alertType.length,
        "\n> "
    )
    selection = TextRange(
        initialSelection.min + type.length + 8,
        initialSelection.max + type.length + 8
    )
}


fun TextFieldBuffer.tab() {
    val text = toString()
    val lineStart = text.take(selection.min)
        .lastIndexOf('\n')
        .takeIf { it != -1 }
        ?.let { it + 1 }
        ?: 0

    val initialSelection = selection

    replace(lineStart, lineStart, "    ")
    selection = TextRange(
        initialSelection.min + 4,
        initialSelection.max + 4
    )
}

fun TextFieldBuffer.unTab() {
    val text = toString()
    val lineStart = text.take(selection.min)
        .lastIndexOf('\n')
        .takeIf { it != -1 }
        ?.let { it + 1 }
        ?: 0

    val tabIndex = text.indexOf("    ", lineStart)
    val initialSelection = selection

    if (tabIndex != -1 && tabIndex < selection.min) {
        replace(tabIndex, tabIndex + 4, "")
        selection = TextRange(
            initialSelection.min - 4,
            initialSelection.max - 4
        )
    }
}

fun TextFieldBuffer.add(str: String) {
    replace(selection.min, selection.max, str)
    // replace() would leave text put over a selection selected, so the next add would overwrite it
    selection = TextRange(selection.max)
}

fun TextFieldBuffer.addInNewLine(str: String) {
    val text = toString()
    if (selection.min != 0 && text[selection.min - 1] != '\n') {
        add("\n")
    }
    add(str)
}

fun TextFieldBuffer.addMermaid() {
    addInNewLine("<pre class=\"mermaid\">\n</pre>")
}

fun TextFieldBuffer.addHeader(level: Int) {
    addInNewLine("#".repeat(level) + " ")
}

fun TextFieldBuffer.addRule() {
    addInNewLine("\n")
    add("------")
    add("\n")
    add("\n")
}

fun TextFieldBuffer.addTask(task: String, checked: Boolean) {
    if (checked) {
        addInNewLine("- [x] $task")
    } else {
        addInNewLine("- [ ] $task")
    }
}

fun TextFieldBuffer.addTable(row: Int, column: Int) = addInNewLine(
    buildString {
        append("|")
        repeat(column) { append(" HEADER |") }
        append("\n|")
        repeat(column) { append(" :-----------: |") }
        repeat(row) {
            append("\n|")
            repeat(column) { append(" Element |") }
        }
    }
)

/** What Enter does on a list line. */
sealed interface ListEnter {
    /** The line [start, end) holds only a list marker: Enter clears it. */
    data class ClearItem(val start: Int, val end: Int) : ListEnter

    /** A line break followed by [prefix]: the indentation and next marker of a list item, or "". */
    data class NewLine(val prefix: String) : ListEnter
}

private val emptyListItem = Regex("""- \[ ]|[-*+]|\d+[.)]""")
private val orderedListItem = Regex("""(\d+)([.)])\s.*""")

/** Continues the list item at [cursor] (`- `, `* `, `+ `, `- [ ] `, `1. `, `1) `) on the next line. */
fun listEnter(text: CharSequence, cursor: Int): ListEnter {
    val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceIn(0, text.length)) + 1
    val lineEnd = text.indexOf('\n', cursor).let { if (it == -1) text.length else it }
    if (lineStart >= lineEnd) return ListEnter.NewLine("")

    val line = text.substring(lineStart, lineEnd)
    val trimmed = line.trim()
    if (cursor == lineEnd && emptyListItem.matches(trimmed)) return ListEnter.ClearItem(lineStart, lineEnd)

    val ordered = orderedListItem.matchEntire(trimmed)
    val marker = when {
        trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ") -> "- [ ] "
        ordered != null -> "${ordered.groupValues[1].toIntOrNull()?.plus(1) ?: 1}${ordered.groupValues[2]} "
        trimmed.startsWith("- ") -> "- "
        trimmed.startsWith("* ") -> "* "
        trimmed.startsWith("+ ") -> "+ "
        else -> ""
    }
    return ListEnter.NewLine(if (marker.isEmpty()) "" else line.takeWhile { it.isWhitespace() } + marker)
}
