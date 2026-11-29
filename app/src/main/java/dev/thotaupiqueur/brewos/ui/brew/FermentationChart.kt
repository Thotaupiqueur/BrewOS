package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.ui.components.rememberAnimationsEnabled
import dev.thotaupiqueur.brewos.ui.recipes.NumberInput
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM", Locale.FRANCE)

private fun Instant.day(): String = DAY.format(atZone(ZoneId.systemDefault()))

private fun sg(value: Double): String = NumberInput.gravityText(Math.round(value * 1000) / 1000.0)

/**
 * The fermentation of a brew drawn from its readings only: the gravity curve, the measured original
 * gravity apart, the planned final gravity as a band named « estimation », and the temperature
 * under it. Nothing is drawn with fewer than two points. The curve draws itself in once when
 * animations are allowed. Screen readers get the whole curve in one sentence.
 */
@Composable
fun FermentationChart(series: FermentationSeries, formatter: QuantityFormatter, modifier: Modifier = Modifier) {
    val gravityScale = gravityScale(series)
    val curve = series.gravityCurve
    if (!series.canDrawGravity || gravityScale == null) {
        if (series.gravity.size == 1 || series.originalGravity != null) {
            ChartNote("Une courbe s'affiche à partir de deux densités relevées.")
        }
        return
    }
    val reveal = rememberReveal(curve.size)
    val line = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val background = MaterialTheme.colorScheme.background
    val planned = series.plannedFinal
    val summary = buildString {
        append("Courbe de densité, ${curve.size} points : de ${sg(curve.first().value)} le ${curve.first().at.day()}")
        append(" à ${sg(curve.last().value)} le ${curve.last().at.day()}.")
        if (series.originalGravity != null) append(" Le premier point est la densité initiale mesurée.")
        if (planned != null) append(" Densité finale prévue, estimation : ${plannedText(planned.min, planned.max)}.")
    }

    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Column(Modifier.clearAndSetSemantics { contentDescription = summary }) {
            Text("Densité relevée (SG)", style = MaterialTheme.typography.labelLarge)
            Row {
                AxisLabels(sg(gravityScale.max), sg(gravityScale.min), 168.dp)
                Canvas(
                    Modifier
                        .weight(1f)
                        .height(168.dp),
                ) {
                    drawGrid(grid)
                    if (planned != null) drawBand(gravityScale, planned.min, planned.max, line)
                    val points = curve.map { Offset(size.width * gravityScale.x(it.at), size.height * gravityScale.y(it.value)) }
                    clipRect(right = size.width * reveal.value) {
                        drawPolyline(points, line, 2.5.dp.toPx())
                        curve.forEachIndexed { index, point ->
                            val center = points[index]
                            if (point == series.originalGravity) {
                                drawCircle(background, 5.dp.toPx(), center)
                                drawCircle(line, 5.dp.toPx(), center, style = Stroke(2.dp.toPx()))
                            } else {
                                drawCircle(line, 4.dp.toPx(), center)
                            }
                        }
                    }
                }
            }
            DateLabels(curve.first().at, curve.last().at)
        }
        Legend(series, line, soft)
        if (series.canDrawTemperature) TemperatureStrip(series, formatter, soft, grid)
    }
}

private fun plannedText(min: Double?, max: Double?): String = when {
    min != null && max != null && min != max -> "${sg(min)} à ${sg(max)}"
    else -> sg(min ?: max ?: 0.0)
}

/** 0 to 1, once: the curve draws itself in from the left. Immediate when animations are removed. */
@Composable
private fun rememberReveal(key: Any): Animatable<Float, *> {
    val motion = rememberAnimationsEnabled()
    val reveal = remember(key) { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(key) {
        if (motion) reveal.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
    }
    return reveal
}

@Composable
private fun AxisLabels(top: String, bottom: String, height: Dp) {
    Column(
        Modifier
            .height(height)
            .padding(end = Spacing.s),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        val style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMBERS)
        Text(top, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(bottom, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DateLabels(first: Instant, last: Instant) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMBERS)
        Text(first.day(), style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 40.dp))
        if (last != first) Text(last.day(), style = style, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Legend(series: FermentationSeries, line: Color, soft: Color) {
    // The legend is read: it says which mark is a measurement and which an estimate.
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        LegendRow("Relevés de fermentation", soft) { drawCircle(line, 4.dp.toPx()) }
        if (series.originalGravity != null) {
            LegendRow("Densité initiale mesurée", soft) { drawCircle(line, 4.dp.toPx(), style = Stroke(2.dp.toPx())) }
        }
        if (series.plannedFinal != null) {
            LegendRow("Densité finale prévue (estimation, pas une mesure)", soft) {
                drawRect(line.copy(alpha = 0.14f), Offset(0f, size.height * 0.25f), Size(size.width, size.height * 0.5f))
            }
        }
    }
}

@Composable
private fun LegendRow(text: String, color: Color, swatch: DrawScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Canvas(Modifier.size(14.dp), onDraw = swatch)
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

/** Temperature readings as a slim line under the gravity, with their lowest and highest values. */
@Composable
private fun TemperatureStrip(series: FermentationSeries, formatter: QuantityFormatter, soft: Color, grid: Color) {
    val scale = temperatureScale(series) ?: return
    val points = series.temperature
    val low = points.minOf { it.value }
    val high = points.maxOf { it.value }
    val summary = "Température relevée, ${points.size} points, de " +
        "${formatter.measure(low, "°C", maxDecimals = 1)} à ${formatter.measure(high, "°C", maxDecimals = 1)}."
    val color = MaterialTheme.colorScheme.tertiary
    Column(
        Modifier
            .padding(top = Spacing.s)
            .clearAndSetSemantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text("Température relevée", style = MaterialTheme.typography.labelLarge, color = soft)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            val offsets = points.map { Offset(size.width * scale.x(it.at), size.height * scale.y(it.value)) }
            drawPolyline(offsets, color.copy(alpha = 0.8f), 1.5.dp.toPx(), dashed = true)
            offsets.forEach { drawCircle(color, 2.5.dp.toPx(), it) }
        }
        Text(
            "Min. ${formatter.measure(low, "°C", maxDecimals = 1)} · max. ${formatter.measure(high, "°C", maxDecimals = 1)}",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = soft,
        )
    }
}

@Composable
private fun ChartNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs),
    )
}

private fun DrawScope.drawGrid(color: Color) {
    val stroke = 1.dp.toPx()
    for (i in 0..3) {
        val y = size.height * i / 3f
        drawLine(color, Offset(0f, y), Offset(size.width, y), stroke * if (i == 3) 1f else 0.6f)
    }
}

private fun DrawScope.drawBand(scale: ChartScale, min: Double?, max: Double?, color: Color) {
    val top = size.height * scale.y(max ?: min ?: return)
    val bottom = size.height * scale.y(min ?: max ?: return)
    val height = (bottom - top).coerceAtLeast(2.dp.toPx())
    drawRect(color.copy(alpha = 0.12f), Offset(0f, top), Size(size.width, height))
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
    listOf(top, top + height).forEach { y ->
        drawLine(color.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = dash)
    }
}

private fun DrawScope.drawPolyline(points: List<Offset>, color: Color, width: Float, dashed: Boolean = false) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(
        path,
        color,
        style = Stroke(
            width,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(width * 3, width * 2)) else null,
        ),
    )
}
