package com.github.inbalboa.baza.presentation.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.github.inbalboa.baza.presentation.theme.linkColor
import com.github.inbalboa.baza.presentation.util.extension.highlight.Highlight
import com.github.inbalboa.baza.presentation.util.extension.highlight.HighlightExtension
import org.commonmark.ext.front.matter.YamlFrontMatterExtension
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.ins.Ins
import org.commonmark.ext.ins.InsExtension
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.BlockQuote
import org.commonmark.node.Code
import org.commonmark.node.CustomBlock
import org.commonmark.node.CustomNode
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.SourceSpan
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser

val PARSER: Parser =
    Parser.builder().extensions(
        listOf(
            StrikethroughExtension.create(),
            InsExtension.create(),
            HighlightExtension.create(),
            TablesExtension.create(),
            TaskListItemsExtension.create(),
            YamlFrontMatterExtension.create()
        )
    ).includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES).build()

private val BOLD_STYLE = SpanStyle(fontWeight = FontWeight.Bold)
private val ITALIC_STYLE = SpanStyle(fontStyle = FontStyle.Italic)
private val HIGHLIGHT_STYLE = SpanStyle(color = Color.Black, background = Color.Yellow)
private val CODE_STYLE = SpanStyle(fontFamily = FontFamily.Monospace, background = Color.LightGray.copy(alpha = 0.3f))
private val MUTED_STYLE = SpanStyle(color = Color.Gray)
// Links look the same in the note cards and in the preview
val LINK_STYLE = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)

// A span cannot raise the card's fixed line height, so bigger headings would overlap the lines next to them
private val HEADING_STYLES = listOf(1.2, 1.1, 1.0, 1.0, 1.0, 1.0).map {
    SpanStyle(fontSize = it.em, fontWeight = FontWeight.Bold)
}

/** The text range a parsed node came from. */
val SourceSpan.range get() = inputIndex until inputIndex + length

/** Renders a note's Markdown for its card in the note list: a line per paragraph, no markup left. */
fun parseMarkdownContent(text: String): AnnotatedString =
    buildAnnotatedString { PARSER.parse(text).accept(CardRenderer(this)) }

private class CardRenderer(private val out: AnnotatedString.Builder) : AbstractVisitor() {
    // Starts every line: quote bars and the indentation of list items
    private var indent = ""

    // The marker of a list item, written by the item's first line
    private var marker = ""

    private fun newLine() {
        if (out.length > 0) out.append('\n')
        out.withStyle(MUTED_STYLE) { append(indent) }
        if (marker.isNotEmpty()) {
            out.append(marker)
            indent += "    "
            marker = ""
        }
    }

    override fun visit(paragraph: Paragraph) {
        newLine()
        visitChildren(paragraph)
    }

    override fun visit(heading: Heading) {
        newLine()
        out.withStyle(HEADING_STYLES[heading.level - 1]) { visitChildren(heading) }
    }

    override fun visit(blockQuote: BlockQuote) {
        val outer = indent
        indent += "│ "
        visitChildren(blockQuote)
        indent = outer
    }

    override fun visit(listItem: ListItem) {
        val outer = indent
        val task = listItem.firstChild as? TaskListItemMarker
        val list = listItem.parent
        marker = when {
            task != null -> if (task.isChecked) "☑ " else "☐ "
            list is OrderedList -> {
                val number = (list.markerStartNumber ?: 1) + generateSequence(listItem.previous) { it.previous }.count()
                "$number${list.markerDelimiter ?: "."} "
            }

            else -> "• "
        }
        visitChildren(listItem)
        if (marker.isNotEmpty()) newLine() // an empty item
        indent = outer
    }

    override fun visit(fencedCodeBlock: FencedCodeBlock) = code(fencedCodeBlock.literal)

    override fun visit(indentedCodeBlock: IndentedCodeBlock) = code(indentedCodeBlock.literal)

    private fun code(literal: String) = literal.trimEnd('\n').lines().forEach {
        newLine()
        out.withStyle(CODE_STYLE) { append(it) }
    }

    // A card is too narrow for a table, so it is left out
    override fun visit(customBlock: CustomBlock) {
        if (customBlock !is TableBlock) visitChildren(customBlock)
    }

    override fun visit(text: Text) {
        out.append(text.literal)
    }

    override fun visit(code: Code) {
        out.withStyle(CODE_STYLE) { append(code.literal) }
    }

    override fun visit(emphasis: Emphasis) {
        out.withStyle(ITALIC_STYLE) { visitChildren(emphasis) }
    }

    override fun visit(strongEmphasis: StrongEmphasis) {
        out.withStyle(BOLD_STYLE) { visitChildren(strongEmphasis) }
    }

    override fun visit(link: Link) {
        out.withStyle(LINK_STYLE) { visitChildren(link) }
    }

    override fun visit(image: Image) {
        out.withStyle(LINK_STYLE) { visitChildren(image) }
    }

    override fun visit(softLineBreak: SoftLineBreak) {
        out.append(' ')
    }

    override fun visit(hardLineBreak: HardLineBreak) = newLine()

    override fun visit(customNode: CustomNode) {
        val style = when (customNode) {
            is Highlight -> HIGHLIGHT_STYLE
            // Nested, each decoration would replace the other
            is Strikethrough, is Ins -> SpanStyle(textDecoration = TextDecoration.combine(
                generateSequence<Node>(customNode) { it.parent }.mapNotNull {
                    when (it) {
                        is Ins -> TextDecoration.Underline
                        is Strikethrough -> TextDecoration.LineThrough
                        else -> null
                    }
                }.toList()
            ))

            else -> null
        }
        if (style == null) visitChildren(customNode) else out.withStyle(style) { visitChildren(customNode) }
    }
}
