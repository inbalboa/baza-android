package com.github.inbalboa.baza.presentation.util.extension.highlight

import org.commonmark.Extension
import org.commonmark.parser.Parser

class HighlightExtension : Parser.ParserExtension {

    companion object {
        @JvmStatic
        fun create(): Extension {
            return HighlightExtension()
        }
    }

    override fun extend(parserBuilder: Parser.Builder) {
        parserBuilder.customDelimiterProcessor(HighlightDelimiterProcessor())
    }
}
