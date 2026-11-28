package dev.thotaupiqueur.brewos.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** A bubble, in fractions of the glass: [x] across, [y] up from the bottom. */
data class Bubble(val x: Float, val y: Float, val radius: Float)

/** One image of the glass: heights are fractions of the glass height. */
data class BeerFillFrame(val liquid: Float, val foam: Float, val bubbles: List<Bubble>)

/**
 * The beer-filling loading indicator, computed apart from drawing so that it can be tested. It
 * shows that something is happening, never how far: no progress is claimed.
 */
object BeerFill {
    const val CYCLE_MILLIS = 2600

    /** Share of the cycle spent filling; the rest of the cycle the glass rests full. */
    const val FILL_END = 0.75f
    const val FULL = 0.78f
    private const val EMPTY = 0.08f

    /** Horizontal position, speed (whole turns per cycle, so that the loop is seamless) and size. */
    private val bubbleSeeds = listOf(
        Triple(0.30f, 1, 0.030f),
        Triple(0.45f, 2, 0.022f),
        Triple(0.58f, 1, 0.026f),
        Triple(0.70f, 3, 0.018f),
        Triple(0.38f, 2, 0.020f),
    )

    /** Shown when the system turns animations off: a full, still glass. */
    val STILL = BeerFillFrame(liquid = FULL, foam = 0.12f, bubbles = emptyList())

    fun frame(phase: Float, animate: Boolean = true): BeerFillFrame {
        if (!animate) return STILL
        val t = ((phase % 1f) + 1f) % 1f
        val progress = min(1f, t / FILL_END)
        val eased = 1f - (1f - progress) * (1f - progress)
        val liquid = if (progress >= 1f) FULL else EMPTY + (FULL - EMPTY) * eased
        val wobble = 0.01f * sin(2f * PI.toFloat() * 3f * t)
        val foam = 0.03f + 0.09f * eased + wobble
        val bubbles = bubbleSeeds.mapIndexed { index, (x, speed, radius) ->
            val rise = (t * speed + index / bubbleSeeds.size.toFloat()) % 1f
            Bubble(x, rise * liquid * 0.92f, radius)
        }
        return BeerFillFrame(liquid, foam.coerceAtLeast(0f), bubbles)
    }
}

/** Android sets the animator scale to 0 when the user removes animations. */
fun animationsEnabled(animatorDurationScale: Float): Boolean = animatorDurationScale > 0f

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        animationsEnabled(
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f),
        )
    }
}

private val BeerLight = Color(0xFFF0B44C)
private val BeerDeep = Color(0xFFB8691A)
private val Foam = Color(0xFFFFF5E1)
private val BubbleColor = Color(0x99FFF8EC)

/** A glass that fills with beer, for a wait of unknown length. */
@Composable
fun BeerFillIndicator(description: String, modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val animate = rememberAnimationsEnabled()
    val phase by if (animate) {
        rememberInfiniteTransition(label = "beer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(BeerFill.CYCLE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "fill",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val outline = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(
        modifier
            .size(size, size * 1.25f)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
    ) {
        val frame = BeerFill.frame(phase, animate)
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.05f
        // A pint glass, a little wider at the rim.
        val glass = Path().apply {
            moveTo(w * 0.12f, stroke)
            lineTo(w * 0.88f, stroke)
            lineTo(w * 0.78f, h - stroke)
            lineTo(w * 0.22f, h - stroke)
            close()
        }
        val inner = h - 2 * stroke
        fun yOf(fraction: Float) = h - stroke - inner * fraction
        clipPath(glass) {
            val surface = yOf(frame.liquid)
            drawRect(
                Brush.verticalGradient(listOf(BeerLight, BeerDeep), startY = surface, endY = h),
                topLeft = Offset(0f, surface),
            )
            val foamTop = yOf(frame.liquid + frame.foam)
            drawRect(Foam, topLeft = Offset(0f, foamTop), size = androidx.compose.ui.geometry.Size(w, surface - foamTop))
            // A scalloped head.
            val bumps = 5
            for (i in 0..bumps) {
                drawCircle(Foam, radius = w / bumps * 0.6f, center = Offset(w * i / bumps, foamTop))
            }
            frame.bubbles.forEach {
                drawCircle(BubbleColor, radius = w * it.radius, center = Offset(w * it.x, yOf(it.y)))
            }
        }
        drawPath(glass, outline, style = Stroke(width = stroke))
    }
}
