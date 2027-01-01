package com.github.inbalboa.baza.presentation.state

import androidx.compose.runtime.Stable

@Stable
data class TextState(
    val charCount: Int = 0,
    val wordCountWithPunctuation: Int = 0,
    val wordCountWithoutPunctuation: Int = 0,
    val lineCount: Int = 0,
    val paragraphCount: Int = 0
) {
    companion object {
        private val cjkRanges = arrayOf(
            0x4E00..0x9FFF,  // CJK Unified Ideographs
            0x3400..0x4DBF,  // CJK Extension A
            0x20000..0x2A6DF,// CJK Extension B
            0xF900..0xFAFF,  // CJK Compatibility Ideographs
            0x2F800..0x2FA1F // CJK Compatibility Ideographs Supplement
        )

        private fun isCJK(ch: Int): Boolean {
            return cjkRanges.any { ch in it }
        }

        private fun isPunctuation(ch: Char): Boolean {
            return ch in "，。、：；？！\"'（）《》「」【】!§$%&/()=?`*_:;><|,.#+~\\´{[]}"
        }

        fun fromText(text: CharSequence): TextState {
            if (text.isBlank()) return TextState()

            val charCount = text.length
            var lineCount = 1
            var paragraphCount = 0
            var punctuationIncludedWordCount = 0
            var nonPunctuationWordCount = 0
            var inWord = false
            // A paragraph is a run of lines with text: any number of blank lines is one break
            var lineHasText = false
            var newParagraph = true

            var i = 0
            while (i < text.length) {
                val ch = text[i]
                // Ideographs past U+FFFF (Extension B, …) take two Chars
                val codePoint = Character.codePointAt(text, i)
                if (ch == '\n') {
                    lineCount++
                    if (!lineHasText) newParagraph = true
                    lineHasText = false
                } else if (!lineHasText && !ch.isWhitespace()) {
                    lineHasText = true
                    if (newParagraph) paragraphCount++
                    newParagraph = false
                }
                when {
                    ch.isWhitespace() -> inWord = false

                    isCJK(codePoint) -> {
                        punctuationIncludedWordCount++
                        nonPunctuationWordCount++
                        inWord = false
                    }

                    isPunctuation(ch) -> {
                        punctuationIncludedWordCount++
                        inWord = false
                    }

                    !inWord -> {
                        inWord = true
                        punctuationIncludedWordCount++
                        nonPunctuationWordCount++
                    }
                }
                i += Character.charCount(codePoint)
            }

            return TextState(
                charCount = charCount,
                wordCountWithPunctuation = punctuationIncludedWordCount,
                wordCountWithoutPunctuation = nonPunctuationWordCount,
                lineCount = lineCount,
                paragraphCount = paragraphCount
            )
        }
    }
}
