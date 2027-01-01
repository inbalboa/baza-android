package com.github.inbalboa.baza.presentation

import androidx.compose.ui.text.font.FontWeight
import com.github.inbalboa.baza.presentation.util.parseMarkdownContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownStylesTest {

    @Test
    fun markupStylesStayInsideTheText() {
        assertTrue(parseMarkdownContent("a **b**").spanStyles.any {
            it.item.fontWeight == FontWeight.Bold && it.start == 2 && it.end == 3
        })
        listOf(
            "", "#", "#\n", "## \n", "x\n=\n", "~x~", "==x==", "- [ ] ", "1. [x] a\n", "```\n", "```kt\ncode\n```",
            " ```\n\tx\n ```", "| a |\n|---|\n| b |", "---\ntitle: x\n---\n", "[a](b) ![c](d)", "> **a**\n",
            "| a | b |\n|---|---|\n| c |", "> - ```\n>   x"
        ).forEach { parseMarkdownContent(it) }
    }

    @Test
    fun blocksShowWithoutTheirMarkup() {
        val markdown = """
            |# Title
            |
            |a
            |b
            |
            |    indented code
            |
            |```kt
            |fun x() = 1
            |```
            |
            || A | B |
            ||---|--:|
            || long | 2 |
            |
            |> quoted
            |
            |- one
            |  - [x] done
            |
            |3. three
            |
            |-
            |
            |end
        """.trimMargin()
        assertEquals(
            """
                |Title
                |a b
                |indented code
                |fun x() = 1
                |│ quoted
                |• one
                |    ☑ done
                |3. three
                |• 
                |end
            """.trimMargin(),
            parseMarkdownContent(markdown).text
        )
    }
}
