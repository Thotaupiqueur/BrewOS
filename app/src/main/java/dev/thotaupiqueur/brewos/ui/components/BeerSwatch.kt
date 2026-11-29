package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.ui.theme.BeerColorRenderer

/** The fill of a swatch: only a computed colour gives one. Null is never replaced by a default. */
fun swatchColor(color: BeerColor?): Color? = color?.takeIf { it.ebc.isFinite() }?.let(BeerColorRenderer::color)

/**
 * The colour of a beer as a round swatch, from the colour computed from its recipe (EBC), a visual
 * estimate. Without a computed colour, the swatch stays empty with a dashed outline.
 *
 * [description] is read by screen readers; without it the swatch is decorative.
 */
@Composable
fun BeerSwatch(color: BeerColor?, description: String?, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val fill = swatchColor(color)
    val outline = MaterialTheme.colorScheme.outline
    val semantics = if (description == null) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier.semantics { contentDescription = description }
    }
    Canvas(modifier.size(size).then(semantics)) {
        val stroke = 1.5.dp.toPx()
        val radius = (this.size.minDimension - stroke) / 2
        if (fill != null) drawCircle(fill, radius)
        val dash = if (fill == null) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null
        drawCircle(outline, radius, style = Stroke(stroke, pathEffect = dash))
    }
}
