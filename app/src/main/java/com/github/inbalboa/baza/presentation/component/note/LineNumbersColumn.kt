package com.github.inbalboa.baza.presentation.component.note

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

@Composable
fun LineNumbersColumn(
    currentLine: Int,
    actualLinePositions: List<Pair<Int, Float>>, // line start index to line top position
    bodyStyle: TextStyle,
    scrollProvider: () -> Int
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textStyle = bodyStyle.copy(fontFamily = FontFamily.Monospace)
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    val maxDigits = remember(actualLinePositions.size) {
        actualLinePositions.size.toString().length + 1
    }
    val columnWidth = remember(maxDigits, textStyle) {
        val maxLineNumber = "9".repeat(maxDigits)
        val measureResult = textMeasurer.measure(
            text = maxLineNumber,
            style = textStyle,
            maxLines = 1
        )
        with(density) { measureResult.size.width.toDp() }
    }

    val lineLayoutsCache = remember(textStyle) { mutableMapOf<String, TextLayoutResult>() }

    Box(
        Modifier
            .width(columnWidth)
            .padding(horizontal = 4.dp)
            .fillMaxHeight()
            .clipToBounds(),
        contentAlignment = Alignment.TopEnd
    ) {
        Canvas(modifier = Modifier.fillMaxHeight()) {
            val scrollOffset = scrollProvider()

            actualLinePositions.forEachIndexed { index, [_, top] ->
                val lineY = top - scrollOffset

                if (lineY >= -50 && lineY < size.height) {
                    val lineNumber = (index + 1).toString()
                    val textLayoutResult = lineLayoutsCache.getOrPut(lineNumber) {
                        textMeasurer.measure(
                            text = lineNumber,
                            style = textStyle,
                            maxLines = 1
                        )
                    }

                    drawText(
                        textLayoutResult = textLayoutResult,
                        color = textColor,
                        alpha = if (currentLine == index) 1f else 0.5f,
                        topLeft = Offset(
                            x = size.width - textLayoutResult.size.width,
                            y = lineY
                        )
                    )
                }
            }
        }
    }
}
