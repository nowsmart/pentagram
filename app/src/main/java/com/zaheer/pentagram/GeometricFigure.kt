package com.zaheer.pentagram

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin


@Composable
fun GeometricFigure(
    modifier: Modifier = Modifier,
    strokeColor: Color = Color.Black,
    strokeWidth: Float = 4f
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f * 0.92f   // small padding from edges

        // 5 vertices of a regular pentagon (pointing up)
        val points = List(5) { i ->
            val angle = (2.0 * PI * i / 5.0) - (PI / 2.0)   // start from top
            Offset(
                x = center.x + radius * cos(angle).toFloat(),
                y = center.y + radius * sin(angle).toFloat()
            )
        }

        // 1. Outer circle
        drawCircle(
            color = strokeColor,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // 2. All sides + all diagonals of the pentagon
        // This produces the exact star + intersecting lines you see
        for (i in 0 until 5) {
            for (j in i + 1 until 5) {
                drawLine(
                    color = strokeColor,
                    start = points[i],
                    end = points[j],
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
