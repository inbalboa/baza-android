package com.github.inbalboa.baza.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

val Typography = Typography()

/** The editor's font size setting, which only the note's own text follows; the line height goes with it to keep the spacing. */
fun TextStyle.scaled(fontScale: Float) = copy(fontSize = fontSize * fontScale, lineHeight = lineHeight * fontScale)
