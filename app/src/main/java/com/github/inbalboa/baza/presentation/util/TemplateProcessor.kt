package com.github.inbalboa.baza.presentation.util

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class TemplateProcessor(dateFormat: String, timeFormat: String) {

    private val dateFormat = dateFormat.ifBlank { DEFAULT_DATE_FORMAT }
    private val timeFormat = timeFormat.ifBlank { DEFAULT_TIME_FORMAT }

    /** Fills in `{{date}}`, `{{time}}`, `{{date:<pattern>}}` and `{{time:<pattern>}}`; a bad pattern gets the default one. */
    fun process(content: String): String {
        if (content.isBlank()) return content
        // LocalDateTime, like the settings check, so a date format may hold a time too
        val now = LocalDateTime.now()
        return placeholder.replace(content) { match ->
            val isDate = match.groupValues[1] == "date"
            val pattern = match.groupValues[2].ifEmpty { if (isDate) dateFormat else timeFormat }
            runCatching { DateTimeFormatter.ofPattern(pattern).format(now) }.getOrElse {
                DateTimeFormatter.ofPattern(if (isDate) DEFAULT_DATE_FORMAT else DEFAULT_TIME_FORMAT).format(now)
            }
        }
    }

    companion object {
        const val DEFAULT_DATE_FORMAT = "yyyy-MM-dd"
        const val DEFAULT_TIME_FORMAT = "HH:mm"
        private val placeholder = Regex("""\{\{(date|time)(?::([^}]+))?\}\}""")
    }
}
