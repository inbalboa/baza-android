package com.github.inbalboa.baza.presentation.component

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.cos
import kotlin.math.sin

/** A circle whose radius follows a sine wave: [curlCount] curls, [curlAmplitude] px deep. */
class CurlyCircleShape(
    private val curlAmplitude: Double = 16.0,
    private val curlCount: Int = 12,
) : Shape {

    private fun calculateCurlyCirclePoint(
        centerX: Double,
        centerY: Double,
        baseRadius: Double,
        angle: Double,
    ): Pair<Double, Double> {
        val radius = baseRadius + curlAmplitude * sin(curlCount * angle)
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        return Pair(x, y)
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val centerX = size.width / 2.0
        val centerY = size.height / 2.0
        val baseRadius = centerX - curlAmplitude
        val path = Path()

        val startPoint = calculateCurlyCirclePoint(centerX, centerY, baseRadius, 0.0)
        path.moveTo(startPoint.first.toFloat(), startPoint.second.toFloat())

        for (angleDegrees in 1..360) {
            val angleRadians = Math.toRadians(angleDegrees.toDouble())
            val currentPoint = calculateCurlyCirclePoint(centerX, centerY, baseRadius, angleRadians)

            path.lineTo(currentPoint.first.toFloat(), currentPoint.second.toFloat())
        }

        path.close()
        return Outline.Generic(path)
    }
}
