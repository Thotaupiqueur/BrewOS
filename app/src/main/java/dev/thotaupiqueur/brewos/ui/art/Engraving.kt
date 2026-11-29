package dev.thotaupiqueur.brewos.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Fine-line motifs in the manner of an engraved beer label: hops, barley and rules drawn with thin
 * strokes only. They illustrate and never stand for data; screen readers skip them.
 */

/** A hop cone with its leaf, in fine lines. */
@Composable
fun EngravedHop(color: Color, modifier: Modifier = Modifier, size: Dp = 72.dp, weight: Float = 1f) {
    Canvas(modifier.size(size, size * 1.25f).clearAndSetSemantics {}) { engravedHop(color, weight) }
}

/** An ear of barley, in fine lines. */
@Composable
fun EngravedBarley(color: Color, modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Canvas(modifier.size(size * 0.5f, size).clearAndSetSemantics {}) { engravedBarley(color) }
}

/** Two thin rules with a small diamond in the middle, to close a section like a label. */
@Composable
fun EngravedRule(color: Color, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .clearAndSetSemantics {},
    ) {
        val y = size.height / 2
        val stroke = 1.dp.toPx()
        val gap = 2.5.dp.toPx()
        val mid = size.width / 2
        val diamond = 4.dp.toPx()
        listOf(y - gap, y + gap).forEach { line ->
            drawLine(color, Offset(0f, line), Offset(mid - diamond * 2, line), stroke * 0.7f)
            drawLine(color, Offset(mid + diamond * 2, line), Offset(size.width, line), stroke * 0.7f)
        }
        val path = Path().apply {
            moveTo(mid, y - diamond)
            lineTo(mid + diamond, y)
            lineTo(mid, y + diamond)
            lineTo(mid - diamond, y)
            close()
        }
        drawPath(path, color, style = Stroke(stroke))
    }
}

/**
 * A large hop and fine sun rays drawn behind a feature surface, towards its top end corner, at a
 * low contrast so that text on top keeps its own.
 */
fun Modifier.engravedBackdrop(line: Color, hop: Boolean = true): Modifier = drawBehind {
    val origin = Offset(size.width * 1.02f, -size.height * 0.08f)
    val reach = size.width * 0.75f
    val stroke = 1.dp.toPx() * 0.8f
    // Sun rays, as on the label of the reference.
    val rays = 22
    for (i in 0..rays) {
        val angle = (PI / 2 + PI / 2 * i / rays).toFloat()
        val inner = reach * 0.42f
        drawLine(
            line.copy(alpha = line.alpha * 0.55f),
            Offset(origin.x + cos(angle) * inner, origin.y + sin(angle) * inner),
            Offset(origin.x + cos(angle) * reach, origin.y + sin(angle) * reach),
            strokeWidth = stroke,
        )
    }
    drawCircle(line, radius = reach * 0.4f, center = origin, style = Stroke(stroke))
    drawCircle(line, radius = reach * 0.36f, center = origin, style = Stroke(stroke))
    if (!hop) return@drawBehind
    // A hop hanging in the corner.
    val hopWidth = size.width * 0.2f
    translateHop(Offset(size.width - hopWidth * 1.35f, size.height * 0.08f), Size(hopWidth, hopWidth * 1.25f), line)
}

private fun DrawScope.translateHop(at: Offset, box: Size, color: Color) {
    translate(at.x, at.y) { hopLines(box, color) }
}

private fun DrawScope.engravedHop(color: Color, weight: Float) = hopLines(size, color, weight)

/**
 * A hop cone: overlapping bracts in rows, each one an outline with a midrib, a stem and a serrated
 * leaf with its veins. Strokes only.
 */
private fun DrawScope.hopLines(box: Size, color: Color, weight: Float = 1f) {
    val w = box.width
    val h = box.height
    val stroke = (w * 0.018f * weight).coerceAtLeast(1f)
    val style = Stroke(stroke, cap = StrokeCap.Round)
    val cx = w * 0.5f
    val top = h * 0.24f
    val bottom = h * 0.96f
    // Stem.
    drawLine(color, Offset(cx, h * 0.02f), Offset(cx, top), stroke, StrokeCap.Round)
    // Leaf on the stem, towards the end.
    leaf(Offset(cx, h * 0.1f), w * 0.34f, -25f, color, stroke)
    // Bracts, row by row; each row is narrower towards the tip.
    val rows = 6
    val rowHeight = (bottom - top) / rows
    for (row in 0 until rows) {
        val y = top + row * rowHeight
        val spread = w * 0.36f * (1f - (row / rows.toFloat()) * 0.55f)
        val count = if (row % 2 == 0) 2 else 3
        for (i in 0 until count) {
            val x = cx - spread / 2 + spread * (i + 0.5f) / count
            bract(Offset(x, y), spread / count * 1.35f, rowHeight * 1.55f, color, style, stroke)
        }
    }
}

private fun DrawScope.bract(top: Offset, width: Float, height: Float, color: Color, style: Stroke, stroke: Float) {
    val path = Path().apply {
        moveTo(top.x - width / 2, top.y + height * 0.15f)
        cubicTo(
            top.x - width / 2, top.y + height * 0.7f,
            top.x - width * 0.1f, top.y + height,
            top.x, top.y + height,
        )
        cubicTo(
            top.x + width * 0.1f, top.y + height,
            top.x + width / 2, top.y + height * 0.7f,
            top.x + width / 2, top.y + height * 0.15f,
        )
    }
    drawPath(path, color, style = style)
    drawLine(color.copy(alpha = color.alpha * 0.7f), Offset(top.x, top.y + height * 0.4f), Offset(top.x, top.y + height * 0.88f), stroke * 0.7f)
}

private fun DrawScope.leaf(base: Offset, length: Float, degrees: Float, color: Color, stroke: Float) {
    rotate(degrees, pivot = base) {
        val tip = Offset(base.x + length, base.y)
        val path = Path().apply {
            moveTo(base.x, base.y)
            // Serrated upper edge.
            val teeth = 5
            for (i in 1..teeth) {
                val t = i / teeth.toFloat()
                val x = base.x + length * t
                val bulge = length * 0.32f * sin(PI.toFloat() * t)
                lineTo(x - length * 0.06f, base.y - bulge * 1.08f)
                lineTo(x, base.y - bulge * 0.86f)
            }
            lineTo(tip.x, tip.y)
            // Smooth lower edge.
            quadraticTo(base.x + length * 0.5f, base.y + length * 0.34f, base.x, base.y)
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
        drawLine(color, base, tip, stroke * 0.8f)
        for (i in 1..3) {
            val x = base.x + length * i / 4f
            drawLine(color, Offset(x, base.y), Offset(x + length * 0.12f, base.y - length * 0.16f), stroke * 0.6f)
            drawLine(color, Offset(x, base.y), Offset(x + length * 0.12f, base.y + length * 0.13f), stroke * 0.6f)
        }
    }
}

private fun DrawScope.engravedBarley(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = (w * 0.035f).coerceAtLeast(1f)
    val cx = w / 2
    drawLine(color, Offset(cx, h * 0.3f), Offset(cx, h), stroke, StrokeCap.Round)
    val grains = 5
    for (i in 0 until grains) {
        val y = h * 0.12f + i * h * 0.1f
        listOf(-1f, 1f).forEach { side ->
            val center = Offset(cx + side * w * 0.17f, y + h * 0.06f)
            rotate(side * 24f, pivot = center) {
                drawOval(
                    color,
                    topLeft = Offset(center.x - w * 0.12f, center.y - h * 0.05f),
                    size = Size(w * 0.24f, h * 0.1f),
                    style = Stroke(stroke),
                )
            }
            // Awn.
            drawLine(
                color.copy(alpha = color.alpha * 0.75f),
                Offset(center.x, center.y - h * 0.04f),
                Offset(center.x + side * w * 0.3f, center.y - h * 0.16f),
                stroke * 0.6f,
            )
        }
    }
}
