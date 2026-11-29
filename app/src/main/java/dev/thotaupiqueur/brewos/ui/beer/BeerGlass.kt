package dev.thotaupiqueur.brewos.ui.beer

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.core.units.BeerColor
import dev.thotaupiqueur.brewos.ui.components.rememberAnimationsEnabled
import dev.thotaupiqueur.brewos.ui.theme.BeerColorRenderer
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette

/** Heights in fractions of the glass box, measured from its top: 0 is the rim line, 1 the bottom. */
data class GlassLevels(
    /** Top of the liquid; equal to [GlassGeometry.BOTTOM] when the glass is empty. */
    val liquidTop: Float,
    /** Top of the head; equal to [liquidTop] when there is no head. */
    val foamTop: Float,
)

/**
 * Geometry of the BrewOS glass, apart from drawing so that it can be tested. The fill is a share of
 * the usable height: 1 is a full glass with its head just under the rim.
 */
object GlassGeometry {
    const val RIM = 0.05f
    const val BOTTOM = 0.95f
    const val TOP_WIDTH = 0.92f
    const val BOTTOM_WIDTH = 0.62f

    /** Head of a full glass, as a share of the box height. */
    const val HEAD = 0.13f

    fun levels(fill: Float, head: Boolean): GlassLevels {
        val share = if (fill.isNaN()) 0f else fill.coerceIn(0f, 1f)
        if (share == 0f) return GlassLevels(BOTTOM, BOTTOM)
        val headHeight = if (head) HEAD * share.coerceAtLeast(0.4f) else 0f
        val usable = BOTTOM - RIM - (if (head) HEAD else 0f)
        val liquidTop = BOTTOM - usable * share
        return GlassLevels(liquidTop, liquidTop - headHeight)
    }

    /** Height of the graduation drawn for a stage boundary at [fill], same scale as [levels]. */
    fun markLevel(fill: Float, head: Boolean): Float = levels(fill.coerceIn(0f, 1f), head).liquidTop

    /** Duration of the fill animation, when the system allows animations. */
    const val FILL_MILLIS = 900

    /** Lighter near the surface, deeper at the bottom, as light passes through less beer. */
    fun liquidShades(base: Color): Pair<Color, Color> = lerp(base, Color.White, 0.18f) to lerp(base, Color.Black, 0.28f)
}

/** Neutral liquid of a glass whose colour is not computed: never a beer colour. */
private val UnknownLiquid = Color(0xFF9C9389)
private val Foam = Color(0xFFFFF6E6)
private val FoamShadow = Color(0xFFEADBC3)

/**
 * The beer of BrewOS: a glass whose liquid takes the colour computed from the recipe (EBC), with
 * its head. Without a computed colour, the glass stays empty with a dashed outline; with a fill but
 * no colour, the liquid is grey and hatched, so that no colour is ever made up.
 *
 * [description] is read by screen readers; without it the glass is decorative.
 */
@Composable
fun BeerGlass(
    color: BeerColor?,
    modifier: Modifier = Modifier,
    fill: Float = if (color == null) 0f else 1f,
    height: Dp = 64.dp,
    description: String? = null,
    /** Fill levels where a fine graduation is engraved, such as the boundaries of brew stages. */
    marks: List<Float> = emptyList(),
) {
    val outline = MaterialTheme.colorScheme.onSurfaceVariant
    val glassTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
    GlassCanvas(color, modifier, fill, height, description, marks, outline, glassTint)
}

/** Same drawing on a dark feature surface, where the outline must stay light. */
@Composable
fun BeerGlassOnDark(
    color: BeerColor?,
    modifier: Modifier = Modifier,
    fill: Float = if (color == null) 0f else 1f,
    height: Dp = 120.dp,
    description: String? = null,
    marks: List<Float> = emptyList(),
) {
    GlassCanvas(color, modifier, fill, height, description, marks, Color(0xCCFFF4E2), Color(0x14FFFFFF))
}

/** Same drawing on parchment, light in both themes, where the outline must stay dark. */
@Composable
fun BeerGlassOnParchment(
    color: BeerColor?,
    modifier: Modifier = Modifier,
    fill: Float = if (color == null) 0f else 1f,
    height: Dp = 84.dp,
    description: String? = null,
) {
    GlassCanvas(color, modifier, fill, height, description, emptyList(), BrewPalette.Ink, Color(0x14162136))
}

@Composable
private fun GlassCanvas(
    color: BeerColor?,
    modifier: Modifier,
    fill: Float,
    height: Dp,
    description: String?,
    marks: List<Float>,
    outline: Color,
    glassTint: Color,
) {
    val liquid = color?.let(BeerColorRenderer::color)
    val semantics = if (description == null) {
        Modifier.clearAndSetSemantics {}
    } else {
        Modifier.semantics { contentDescription = description }
    }
    val shown = animatedFill(fill)
    Canvas(modifier.size(height * 0.72f, height).then(semantics)) {
        drawGlass(liquid, shown, outline, glassTint, marks)
    }
}

/**
 * The glass pours up to [target] when it first appears and follows its changes; with animations
 * removed in the system settings, it shows [target] at once.
 */
@Composable
private fun animatedFill(target: Float): Float {
    val motion = rememberAnimationsEnabled()
    var appeared by remember { mutableStateOf(!motion) }
    LaunchedEffect(Unit) { appeared = true }
    val value by animateFloatAsState(
        targetValue = if (appeared) target else 0f,
        animationSpec = if (motion) tween(GlassGeometry.FILL_MILLIS, easing = FastOutSlowInEasing) else snap(),
        label = "glassFill",
    )
    return value
}

private fun glassPath(w: Float, h: Float): Path {
    val top = h * GlassGeometry.RIM
    val bottom = h * GlassGeometry.BOTTOM
    val topInset = w * (1 - GlassGeometry.TOP_WIDTH) / 2
    val bottomInset = w * (1 - GlassGeometry.BOTTOM_WIDTH) / 2
    val corner = w * 0.08f
    // A nonic pint: tapered sides with a slight bulge under the rim, and a rounded heavy base.
    return Path().apply {
        moveTo(topInset, top)
        lineTo(w - topInset, top)
        quadraticTo(w - topInset * 0.2f, top + (bottom - top) * 0.18f, w - topInset * 1.6f, top + (bottom - top) * 0.32f)
        lineTo(w - bottomInset, bottom - corner)
        quadraticTo(w - bottomInset, bottom, w - bottomInset - corner, bottom)
        lineTo(bottomInset + corner, bottom)
        quadraticTo(bottomInset, bottom, bottomInset, bottom - corner)
        lineTo(topInset * 1.6f, top + (bottom - top) * 0.32f)
        quadraticTo(topInset * 0.2f, top + (bottom - top) * 0.18f, topInset, top)
        close()
    }
}

private fun DrawScope.drawGlass(liquid: Color?, fill: Float, outline: Color, glassTint: Color, marks: List<Float>) {
    val w = size.width
    val h = size.height
    val stroke = (w * 0.045f).coerceAtLeast(1.5f)
    val glass = glassPath(w, h)
    val known = liquid != null
    val levels = GlassGeometry.levels(fill, head = known)
    drawPath(glass, glassTint)
    clipPath(glass) {
        val surface = h * levels.liquidTop
        if (levels.liquidTop < GlassGeometry.BOTTOM) {
            if (liquid != null) {
                val (light, deep) = GlassGeometry.liquidShades(liquid)
                drawRect(Brush.verticalGradient(listOf(light, deep), startY = surface, endY = h), Offset(0f, surface))
                // A few still bubbles, kept away from the walls.
                listOf(0.42f to 0.35f, 0.55f to 0.6f, 0.48f to 0.82f).forEach { (x, y) ->
                    val cy = surface + (h * GlassGeometry.BOTTOM - surface) * y
                    drawCircle(Color.White.copy(alpha = 0.35f), radius = w * 0.022f, center = Offset(w * x, cy))
                }
            } else {
                drawRect(UnknownLiquid.copy(alpha = 0.55f), Offset(0f, surface))
                // Hatching: this liquid has no computed colour.
                val gap = w * 0.12f
                var x = -h
                while (x < w) {
                    drawLine(
                        UnknownLiquid,
                        Offset(x, h),
                        Offset(x + (h - surface), surface),
                        strokeWidth = stroke * 0.6f,
                    )
                    x += gap
                }
            }
            val foamTop = h * levels.foamTop
            if (foamTop < surface) {
                drawRect(
                    Brush.verticalGradient(listOf(Foam, FoamShadow), startY = foamTop, endY = surface),
                    Offset(0f, foamTop),
                    Size(w, surface - foamTop),
                )
                val bumps = 5
                for (i in 0..bumps) {
                    drawCircle(Foam, radius = w / bumps * 0.62f, center = Offset(w * i / bumps, foamTop))
                }
            }
        }
        // Engraved graduations on the right wall, clipped by the glass.
        marks.forEach { mark ->
            val y = h * GlassGeometry.markLevel(mark, head = known)
            drawLine(outline.copy(alpha = 0.7f), Offset(w * 0.66f, y), Offset(w, y), strokeWidth = stroke * 0.5f)
        }
        // Reflection on the left wall.
        drawLine(
            Color.White.copy(alpha = 0.32f),
            Offset(w * 0.2f, h * 0.2f),
            Offset(w * 0.27f, h * 0.82f),
            strokeWidth = stroke * 1.2f,
            cap = StrokeCap.Round,
        )
    }
    val dashed = if (!known && levels.liquidTop >= GlassGeometry.BOTTOM) {
        PathEffect.dashPathEffect(floatArrayOf(stroke * 2.2f, stroke * 1.6f))
    } else {
        null
    }
    drawPath(glass, outline, style = Stroke(width = stroke, pathEffect = dashed))
}
