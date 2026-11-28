package dev.thotaupiqueur.brewos.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val HopGreen = Color(0xFF7FA650)
private val Copper = Color(0xFFB8692A)
private val Beer = Color(0xFFF0B44C)

/** A small hop cone set before a section title. Decorative: screen readers skip it. */
@Composable
fun HopAccent(modifier: Modifier = Modifier, size: Dp = 14.dp) {
    val tint = lerp(HopGreen, MaterialTheme.colorScheme.primary, 0.25f)
    Canvas(modifier.size(size).clearAndSetSemantics {}) { hop(center, this.size.minDimension / 2, tint) }
}

/**
 * A brewing scene for an empty list: a copper kettle with steam, a few hops and a glass of beer.
 * It illustrates; it never stands for data. Decorative: screen readers skip it.
 */
@Composable
fun BrewScene(modifier: Modifier = Modifier, size: Dp = 140.dp) {
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.size(size, size * 0.75f).clearAndSetSemantics {}) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.02f
        // Kettle.
        val kettleLeft = w * 0.08f
        val kettleTop = h * 0.38f
        val kettle = Size(w * 0.48f, h * 0.5f)
        drawRoundRect(
            Brush.verticalGradient(listOf(lerp(Copper, Color.White, 0.25f), Copper), kettleTop, kettleTop + kettle.height),
            Offset(kettleLeft, kettleTop), kettle, CornerRadius(w * 0.05f),
        )
        drawRoundRect(line, Offset(kettleLeft, kettleTop), kettle, CornerRadius(w * 0.05f), style = Stroke(stroke))
        drawLine(line, Offset(kettleLeft - w * 0.03f, kettleTop), Offset(kettleLeft + kettle.width + w * 0.03f, kettleTop), stroke * 1.5f)
        // Steam.
        listOf(0.2f, 0.32f, 0.44f).forEachIndexed { i, x ->
            drawArc(
                line.copy(alpha = 0.6f), 160f + i * 10, 150f, false,
                Offset(w * x - w * 0.04f, h * (0.12f + i * 0.04f)), Size(w * 0.08f, h * 0.2f), style = Stroke(stroke),
            )
        }
        // Hops next to the kettle.
        hop(Offset(w * 0.66f, h * 0.8f), w * 0.05f, HopGreen)
        hop(Offset(w * 0.6f, h * 0.9f), w * 0.04f, lerp(HopGreen, Color.Black, 0.15f))
        // A glass of beer with its head.
        val glassLeft = w * 0.74f
        val glassTop = h * 0.42f
        val glass = Size(w * 0.18f, h * 0.48f)
        drawRect(Brush.verticalGradient(listOf(Beer, Copper), glassTop, glassTop + glass.height), Offset(glassLeft, glassTop + glass.height * 0.18f), Size(glass.width, glass.height * 0.82f))
        drawRoundRect(Color(0xFFFFF5E1), Offset(glassLeft - w * 0.01f, glassTop), Size(glass.width + w * 0.02f, glass.height * 0.2f), CornerRadius(w * 0.03f))
        drawRect(line, Offset(glassLeft, glassTop), glass, style = Stroke(stroke))
    }
}

private fun DrawScope.hop(at: Offset, r: Float, color: Color) {
    val dark = lerp(color, Color.Black, 0.25f)
    for (row in 0..3) {
        val half = r * (1f - row * 0.18f)
        val y = at.y - r + row * r * 0.55f
        drawOval(if (row % 2 == 0) color else dark, Offset(at.x - half, y), Size(half * 2, r * 0.8f))
    }
    drawLine(dark, Offset(at.x, at.y - r * 1.1f), Offset(at.x + r * 0.4f, at.y - r * 1.5f), r * 0.2f)
}
