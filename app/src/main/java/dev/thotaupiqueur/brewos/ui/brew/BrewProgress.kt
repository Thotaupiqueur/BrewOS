package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.ui.components.rememberAnimationsEnabled
import dev.thotaupiqueur.brewos.ui.home.sessionFill
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette

enum class StageState { DONE, CURRENT, UPCOMING }

data class StageNode(val status: BrewStatus, val state: StageState)

/**
 * The four stages of a brew as a rail. [progress] is the same share as the glass (see
 * [sessionFill]): it shows the stages passed and the steps done on brew day, never a time left.
 */
data class StageRail(val nodes: List<StageNode>, val progress: Float)

/** Fill levels where fermentation and conditioning begin: graduations of a brew's glass. */
val STAGE_MARKS: List<Float> = listOf(1f / 3f, 2f / 3f)

fun stageRail(session: BrewSession): StageRail {
    val current = session.status
    val nodes = BrewStatus.entries.map { status ->
        val state = when {
            current == BrewStatus.DONE -> StageState.DONE
            status.ordinal < current.ordinal -> StageState.DONE
            status == current -> StageState.CURRENT
            else -> StageState.UPCOMING
        }
        StageNode(status, state)
    }
    return StageRail(nodes, sessionFill(session))
}

/**
 * The stage rail: four nodes on a fine line, the part behind the brewer drawn in copper, every
 * stage named under its node. The progress pours along the line when animations are allowed.
 */
@Composable
fun BrewStageRail(session: BrewSession, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val rail = stageRail(session)
    val track = if (onDark) BrewPalette.CellarLine else MaterialTheme.colorScheme.outlineVariant
    val progressColor = if (onDark) BrewPalette.CopperLight else MaterialTheme.colorScheme.primary
    val strong = if (onDark) BrewPalette.Foam else MaterialTheme.colorScheme.onSurface
    val soft = if (onDark) BrewPalette.FoamMuted else MaterialTheme.colorScheme.onSurfaceVariant
    // Inside of a stage not reached: the surface under the rail, so that the track does not cross it.
    val hole = if (onDark) BrewPalette.Cellar else MaterialTheme.colorScheme.background
    val description = stringResource(R.string.home_stage_fill, session.status.ordinal + 1, session.status.label)

    val motion = rememberAnimationsEnabled()
    var appeared by remember { mutableStateOf(!motion) }
    LaunchedEffect(Unit) { appeared = true }
    val progress by animateFloatAsState(
        targetValue = if (appeared) rail.progress else 0f,
        animationSpec = if (motion) tween(1100, easing = FastOutSlowInEasing) else snap(),
        label = "stageRail",
    )

    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(22.dp),
        ) {
            val y = size.height / 2
            // Nodes sit at the centre of four equal columns, so that each label is centred under its node.
            val start = size.width / 8
            val span = size.width * 6 / 8
            val stroke = 2.dp.toPx()
            drawLine(track, Offset(start, y), Offset(start + span, y), stroke, StrokeCap.Round)
            drawLine(progressColor, Offset(start, y), Offset(start + span * progress, y), stroke * 1.5f, StrokeCap.Round)
            rail.nodes.forEachIndexed { index, node ->
                val center = Offset(start + span * index / 3f, y)
                val reached = progress >= index / 3f - 0.001f
                when (node.state) {
                    StageState.DONE -> drawCircle(if (reached) progressColor else track, 5.dp.toPx(), center)
                    StageState.CURRENT -> {
                        drawCircle(progressColor, 9.dp.toPx(), center, style = Stroke(stroke))
                        drawCircle(progressColor, 4.5.dp.toPx(), center)
                    }
                    StageState.UPCOMING -> {
                        drawCircle(hole, 5.dp.toPx(), center)
                        drawCircle(track, 5.dp.toPx(), center, style = Stroke(stroke))
                    }
                }
            }
        }
        StageNames(rail, description, strong, soft)
    }
}

/** Below this width per unit of font scale, four names side by side no longer fit whole. */
private val STAGE_NAMES_MIN_WIDTH = 240.dp

/**
 * Every stage named under its node. With large fonts or a narrow screen, one sentence says the
 * current stage instead, at its full size.
 */
@Composable
private fun StageNames(rail: StageRail, sentence: String, strong: Color, soft: Color) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth / fontScale < STAGE_NAMES_MIN_WIDTH) {
            Text(
                sentence,
                style = MaterialTheme.typography.labelLarge,
                color = strong,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(Modifier.fillMaxWidth()) {
                rail.nodes.forEach { node ->
                    val now = node.state == StageState.CURRENT
                    // One line: a long name shrinks a little to fit its column rather than breaking mid-word.
                    val style = if (now) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall
                    BasicText(
                        node.status.label,
                        style = style.copy(color = if (now) strong else soft, textAlign = TextAlign.Center),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 1.dp),
                    )
                }
            }
        }
    }
}
