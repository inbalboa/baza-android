package com.github.inbalboa.baza.presentation

import com.github.inbalboa.baza.presentation.component.note.ListEnter
import com.github.inbalboa.baza.presentation.component.note.listEnter
import org.junit.Assert.assertEquals
import org.junit.Test

class ListEnterTest {

    private fun enterAtEnd(text: String) = listEnter(text, text.length)

    @Test
    fun continuesListMarkersWithIndentation() {
        assertEquals(ListEnter.NewLine("- "), enterAtEnd("- a"))
        assertEquals(ListEnter.NewLine("  * "), enterAtEnd("x\n  * b"))
        assertEquals(ListEnter.NewLine("- [ ] "), enterAtEnd("- [x] done"))
        assertEquals(ListEnter.NewLine("10. "), enterAtEnd("9. nine"))
        assertEquals(ListEnter.NewLine("3) "), enterAtEnd("2) two"))
    }

    @Test
    fun plainAndBlankLinesGetABareLineBreak() {
        assertEquals(ListEnter.NewLine(""), enterAtEnd("plain"))
        assertEquals(ListEnter.NewLine(""), enterAtEnd("a\n"))
        assertEquals(ListEnter.NewLine(""), listEnter("", 0))
        assertEquals(ListEnter.NewLine(""), enterAtEnd("1.5 is not a list"))
    }

    @Test
    fun anEmptyItemIsClearedOnlyWithTheCursorAtItsEnd() {
        assertEquals(ListEnter.ClearItem(2, 5), enterAtEnd("a\n  -"))
        assertEquals(ListEnter.ClearItem(0, 5), enterAtEnd("- [ ]"))
        assertEquals(ListEnter.ClearItem(0, 2), enterAtEnd("1."))
        assertEquals(ListEnter.NewLine(""), listEnter("1.", 1))
    }
}
