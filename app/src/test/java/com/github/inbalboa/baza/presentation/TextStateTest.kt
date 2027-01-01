package com.github.inbalboa.baza.presentation

import com.github.inbalboa.baza.presentation.state.TextState
import org.junit.Assert.assertEquals
import org.junit.Test

class TextStateTest {

    @Test
    fun everyIdeographIsAWordEvenPastTheBmp() {
        assertEquals(3, TextState.fromText("中文 abc").wordCountWithoutPunctuation)
        // U+20000 (Extension B) and U+2F800 (Compatibility Supplement) are two Chars each
        assertEquals(2, TextState.fromText(String(intArrayOf(0x20000, 0x2F800), 0, 2)).wordCountWithoutPunctuation)
    }

    @Test
    fun blankLinesSeparateParagraphsHoweverManyThereAre() {
        val text = TextState.fromText(listOf("a", "b", "", "", " ", "c", "", "").joinToString("\n"))
        assertEquals(2, text.paragraphCount)
        assertEquals(8, text.lineCount)
    }
}
