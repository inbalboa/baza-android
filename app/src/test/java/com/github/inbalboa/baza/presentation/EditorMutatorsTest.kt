package com.github.inbalboa.baza.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import com.github.inbalboa.baza.presentation.component.note.add
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorMutatorsTest {

    @Test
    fun addOverASelectionPutsTheCursorAfterSoTheNextAddFollows() {
        val state = TextFieldState("one two", TextRange(4, 7))
        state.edit {
            add("2")
            add("!")
        }
        assertEquals("one 2!", state.text.toString())
        assertEquals(TextRange(6), state.selection)
    }
}
