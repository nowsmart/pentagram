package com.zaheer.pentagram

import android.annotation.SuppressLint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun lineIntersection(p1: Offset, p2: Offset, p3: Offset, p4: Offset): Offset {
    val x1 = p1.x; val y1 = p1.y
    val x2 = p2.x; val y2 = p2.y
    val x3 = p3.x; val y3 = p3.y
    val x4 = p4.x; val y4 = p4.y

    val denom = (x1 - x2) * (y3 - y4) - (y1 - y2) * (x3 - x4)
    val px = ((x1 * y2 - y1 * x2) * (x3 - x4) - (x1 - x2) * (x3 * y4 - y3 * x4)) / denom
    val py = ((x1 * y2 - y1 * x2) * (y3 - y4) - (y1 - y2) * (x3 * y4 - y3 * x4)) / denom
    return Offset(px, py)
}

private fun polygonCentroid(vertices: List<Offset>): Offset {
    var signedArea = 0.0
    var cx = 0.0
    var cy = 0.0

    for (i in vertices.indices) {
        val curr = vertices[i]
        val next = vertices[(i + 1) % vertices.size]
        val cross = curr.x * next.y - next.x * curr.y
        signedArea += cross
        cx += (curr.x + next.x) * cross
        cy += (curr.y + next.y) * cross
    }

    val area = signedArea * 0.5
    if (abs(area) < 1e-6) {
        return Offset(
            vertices.map { it.x }.average().toFloat(),
            vertices.map { it.y }.average().toFloat()
        )
    }

    return Offset((cx / (6.0 * area)).toFloat(), (cy / (6.0 * area)).toFloat())
}

/**
 * Computes the exact geometric centroid for all 16 regions formed by K5 inside a circle:
 *  - Index 0      : Central polygon (5-sided core)
 *  - Indices 1..5 : 5 small inner triangles (between central polygon and outer pentagon sides)
 *  - Indices 6..10: 5 larger outer triangles (pointing to circle vertices V0..V4)
 *  - Indices 11..15: 5 circular-arc strips (between chord V[i]-V[i+1] and the circle arc)
 */
private fun computeAll16CellCenters(center: Offset, radius: Float): List<Offset> {
    val n = 5
    fun idx(i: Int) = ((i % n) + n) % n

    // 5 outer vertices on the circle (V0 at top: -90°)
    val v = List(n) { i ->
        val angle = (2.0 * PI * i / n) - (PI / 2.0)
        Offset(
            x = center.x + radius * cos(angle).toFloat(),
            y = center.y + radius * sin(angle).toFloat()
        )
    }

    // 5 inner intersection vertices forming the central polygon:
    // P[i] is the intersection of diagonal (V[i], V[i+2]) and diagonal (V[i-1], V[i+1])
    val p = List(n) { i ->
        lineIntersection(v[idx(i)], v[idx(i + 2)], v[idx(i - 1)], v[idx(i + 1)])
    }

    // 1) Central cell (1 cell)
    val centralCell = polygonCentroid(p)

    // 2) 5 small inner triangles:
    // Bounded by central polygon edge (P[i] -> P[i+1]) and outer pentagon side (V[i] -> V[i+1]).
    // Notice P[i] lies on (V[i], V[i+2]) and P[i+1] lies on (V[i+1], V[i-1]),
    // and both rays extend to intersect the chord (V[i], V[i+1]) at V[i] and V[i+1]!
    // Wait: let's trace the exact 3 vertices of each small triangle:
    // The two diagonals crossing inside sector (V[i], V[i+1]) are:
    //   d1 = line(V[i], V[i+2])
    //   d2 = line(V[i+1], V[i-1])
    // They meet at P[i+1]... let's check both crossings cleanly:
    // Diagonal (V[i], V[i+2]) meets (V[i+1], V[i-1]) at C_mid,
    // Diagonal (V[i], V[i+2]) meets (V[i-1], V[i+1]) -> same line!
    // Specifically, the 3 lines bounding small triangle i are:
    //   Line A: chord(V[i], V[i+1])
    //   Line B: diagonal(V[i], V[i+2])
    //   Line C: diagonal(V[i+1], V[i-1])
    // Their 3 pairwise intersections are:
    //   1. Line A ∩ Line B = V[i]
    //   2. Line A ∩ Line C = V[i+1]
    //   3. Line B ∩ Line C = P[i+1]
    val smallTriangles = List(n) { i ->
        val apex = lineIntersection(v[idx(i)], v[idx(i + 2)], v[idx(i + 1)], v[idx(i - 1)])
        polygonCentroid(listOf(v[idx(i)], v[idx(i + 1)], apex))
    }

    // 3) 5 larger outer star-tip triangles:
    // Bounded by chord(V[i-1], V[i+1]), diagonal(V[i], V[i+2]), and diagonal(V[i], V[i-2]).
    // Their 3 vertices are V[i], P[i], and P[i-1] (or the intersections with chord(V[i-1], V[i+1])).
    // Wait: let's verify!
    // In a pentagram:
    //   - Star tip triangle at V[i] has base on chord(V[i-1], V[i+1])? No:
    //     chord(V[i-1], V[i+1]) passes BEHIND V[i], forming the triangle:
    //     V[i], intersection(V[i]V[i+2], V[i-1]V[i+1]), intersection(V[i]V[i-2], V[i-1]V[i+1])!
    //     And the small inner triangles sit INSIDE the central pentagon's surrounding ring:
    //     specifically between P[i], P[i+1], and intersection(V[i]V[i+2], V[i+1]V[i-2])?
    // Let's trace ALL 15 interior regions of K5 in a circle to be 100% exact:
    //   - 5 circular segments outside the outer pentagon: bounded by arc(V[i], V[i+1]) and chord(V[i], V[i+1]).
    //   - 5 triangles between outer pentagon side (V[i], V[i+1]) and the two diagonals from V[i] and V[i+1]:
    //     Vertices: V[i], V[i+1], and intersection(V[i]V[i+2], V[i+1]V[i-1]).  <-- LARGER triangles!
    //   - 5 triangles between central pentagon side (P[i], P[i+1]) and the two diagonals:
    //     Vertices: P[i], P[i+1], and intersection(V[i]V[i+3], V[i+1]V[i+3]) = V[i+3]? No, V[i]V[i-2] and V[i+1]V[i+2]!
    //     Let's intersect line(V[i], V[i-2]) and line(V[i+1], V[i+2]) -> they meet at V[i+3] (wait: i-2 ≡ i+3 mod 5, and i+2 is NOT i+3!).
    //     Line(V[i], V[i+3]) and Line(V[i+1], V[i+2]) are chord(V[i+1], V[i+2]) and diagonal(V[i], V[i+3])!
    val innerSmallTriangles = List(n) { i ->
        // Triangle sitting on central pentagon edge P[i] -> P[i+1], pointing outward toward sector (V[i], V[i+1]):
        // Its 3 sides are:
        //   1. Diagonal(V[i], V[i+2])
        //   2. Diagonal(V[i+1], V[i-1])
        //   3. Diagonal(V[i-1], V[i+2])? No:
        //      Side 1: line(V[i], V[i+2])
        //      Side 2: line(V[i+1], V[i-1])
        //      Side 3: line(V[i-1], V[i+2]) -> meets Side 1 at V[i+2], Side 2 at V[i-1] (too far).
        //      Instead, Side 3 is line(V[i], V[i-2])? Meets Side 1 at V[i].
        //      Let's list the 5 diagonals:
        //        d0: V0-V2, d1: V1-V3, d2: V2-V4, d3: V3-V0, d4: V4-V1.
        //      Central pentagon is bounded by all 5 diagonals:
        //        vertex0 = d0 ∩ d4 (near V0)
        //        vertex1 = d1 ∩ d0 (near V1)
        //        vertex2 = d2 ∩ d1 (near V2)
        //        vertex3 = d3 ∩ d2 (near V3)
        //        vertex4 = d4 ∩ d3 (near V4)
        //      Small triangle i (pointing toward V[i], outside central pentagon edge vertex[i]-vertex[i]?):
        //        Wait: d0 (V0-V2) and d3 (V0-V3) meet at V0!
        //        Between d0, d3, and d4 (V4-V1), the 3 intersections are:
        //          d0 ∩ d3 = V0
        //          d0 ∩ d4 = vertex0
        //          d3 ∩ d4 = vertex4
        //        YES! That is the exact small triangle pointing to V0: (V0, vertex0, vertex4)!
        val dA = Pair(v[idx(i)], v[idx(i + 2)]) // diagonal from V[i] to V[i+2]
        val dB = Pair(v[idx(i)], v[idx(i - 2)]) // diagonal from V[i] to V[i-2]
        val dC = Pair(v[idx(i - 1)], v[idx(i + 1)]) // diagonal behind V[i]

        val pt1 = v[idx(i)]
        val pt2 = lineIntersection(dA.first, dA.second, dC.first, dC.second)
        val pt3 = lineIntersection(dB.first, dB.second, dC.first, dC.second)
        polygonCentroid(listOf(pt1, pt2, pt3))
    }

    val outerLargerTriangles = List(n) { i ->
        // Bounded by outer chord(V[i], V[i+1]), diagonal(V[i], V[i+2]), and diagonal(V[i+1], V[i-1])
        val apex = lineIntersection(v[idx(i)], v[idx(i + 2)], v[idx(i + 1)], v[idx(i - 1)])
        polygonCentroid(listOf(v[idx(i)], v[idx(i + 1)], apex))
    }

    // 4) 5 outer strips (circular segments between chord V[i]-V[i+1] and arc V[i]-V[i+1])
    val theta = 2.0 * PI / n
    val segDist = ((4.0 * radius * sin(theta / 2.0) * sin(theta / 2.0) * sin(theta / 2.0)) /
            (3.0 * (theta - sin(theta)))).toFloat()

    val outerArcStrips = List(n) { i ->
        val bisectorAngle = (2.0 * PI * i / n) - (PI / 2.0) + (PI / n)
        Offset(
            x = center.x + segDist * cos(bisectorAngle).toFloat(),
            y = center.y + segDist * sin(bisectorAngle).toFloat()
        )
    }

    // 16 cells total:
    // [0]      : Central pentagon
    // [1..5]   : 5 small inner triangles (pointing to V0..V4)
    // [6..10]  : 5 larger outer triangles (along chords V0V1..V4V0)
    // [11..15] : 5 circular-arc strips (outside chords V0V1..V4V0)
    return listOf(centralCell) + innerSmallTriangles + outerLargerTriangles + outerArcStrips
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun GeometricFigureWithText(
    ebaraat: SnapshotStateList<String>,
    cellAngles: List<Float>,
    modifier: Modifier = Modifier,
    strokeColor: Color = Color.Black,
    strokeWidth: Float = 3.5f,
    fontSize: TextUnit
) {

    val density = LocalDensity.current
    val fieldSize = (fontSize.value.toInt()*4).dp
    val fieldSizePx = with(density) { fieldSize.toPx() }

    BoxWithConstraints(modifier = modifier) {
        val boxWidthPx = with(density) { maxWidth.toPx() }
        val boxHeightPx = with(density) { maxHeight.toPx() }
        val center = Offset(boxWidthPx / 2f, boxHeightPx / 2f)
        val radius = minOf(boxWidthPx, boxHeightPx) / 2f * 0.92f

        val cellCenters = remember(center, radius) {
            computeAll16CellCenters(center, radius)
        }

        // 1. Draw circle and all chords connecting the 5 vertices
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasCenter = Offset(size.width / 2f, size.height / 2f)
            val canvasRadius = size.minDimension / 2f * 0.92f

            val points = List(5) { i ->
                val angle = (2.0 * PI * i / 5.0) - (PI / 2.0)
                Offset(
                    x = canvasCenter.x + canvasRadius * cos(angle).toFloat(),
                    y = canvasCenter.y + canvasRadius * sin(angle).toFloat()
                )
            }

            drawCircle(
                color = strokeColor,
                radius = canvasRadius,
                center = canvasCenter,
                style = Stroke(width = strokeWidth)
            )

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

        // 2. Place editable text centered inside each of the 16 cells
        cellCenters.forEachIndexed { index, cellCenter ->
            val offsetX = (cellCenter.x - fieldSizePx / 2f).roundToInt()
            val offsetY = (cellCenter.y - fieldSizePx / 2f).roundToInt()
            val angleDeg = cellAngles[index]
            BasicTextField(
                value = ebaraat[index],
                onValueChange = { ebaraat[index] = it },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(offsetX, offsetY) }
                    .graphicsLayer {
                        rotationZ = angleDeg
                    }
                    .size(fieldSize),
                textStyle = TextStyle(
                    fontSize = fontSize,
                    textAlign = TextAlign.Center,
                    color = Color.Black
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                singleLine = true,
                cursorBrush = SolidColor(Color.Blue),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        innerTextField()
                    }
                }
            )
        }
    }
}