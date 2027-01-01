package com.github.inbalboa.baza.presentation

import com.github.inbalboa.baza.presentation.util.TemplateProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TemplateProcessorTest {

    @Test
    fun fillsDateAndTimeAndFallsBackToTheDefaultPattern() {
        val processor = TemplateProcessor(dateFormat = "", timeFormat = "")
        val today = LocalDate.now()
        assertEquals("${today.year} $today $today", processor.process("{{date:yyyy}} {{date}} {{date:bad}}"))
        assertTrue(processor.process("{{time}}").matches(Regex("""\d\d:\d\d""")))
    }

    @Test
    fun aDateFormatMayHoldATimeAsTheSettingsAllow() {
        val out = TemplateProcessor(dateFormat = "dd.MM.yyyy HH:mm", timeFormat = "").process("{{date}}")
        assertTrue(out, out.matches(Regex("""\d\d\.\d\d\.\d{4} \d\d:\d\d""")))
    }
}
