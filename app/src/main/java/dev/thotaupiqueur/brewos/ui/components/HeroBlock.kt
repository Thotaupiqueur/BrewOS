package dev.thotaupiqueur.brewos.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.art.EngravedBarley
import dev.thotaupiqueur.brewos.ui.art.EngravedHop
import dev.thotaupiqueur.brewos.ui.art.engravedBackdrop
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import dev.thotaupiqueur.brewos.ui.theme.overline

/** Height of the glass at the centre of a hero. */
val HERO_GLASS_HEIGHT = 156.dp

/** Below this width per unit of font scale, the emblem goes above the specs instead of beside them. */
private val SPLIT_MIN_WIDTH = 220.dp

/**
 * The full-bleed slate block that opens a screen, as tall as its content, ending on a sharp edge
 * with a double rule. Behind its content, [watermark] is drawn as a large outline: it is a drawing, not a text, so screen
 * readers and tests never meet it twice.
 */
@Composable
fun HeroBlock(
    modifier: Modifier = Modifier,
    watermark: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.displayLarge
    val words = watermark.uppercase().split(' ').filter { it.isNotBlank() }.take(2)
    Column(
        modifier
            .fillMaxWidth()
            .background(BrewPalette.cellarGradient)
            .clipToBounds()
            .engravedBackdrop(BrewPalette.CellarLine, hop = false)
            .drawBehind {
                if (words.isEmpty()) return@drawBehind
                // A fixed size in pixels: the drawing does not follow the font scale.
                val size = (120.dp.toPx() / fontScale / density).sp
                var top = this.size.height * 0.1f
                words.forEach { word ->
                    val layout = measurer.measure(word, style.copy(fontSize = size, lineHeight = size), softWrap = false)
                    drawText(
                        layout,
                        color = BrewPalette.CellarLine.copy(alpha = 0.5f),
                        topLeft = Offset(Spacing.s.toPx(), top),
                        drawStyle = Stroke(1.dp.toPx()),
                    )
                    top += layout.size.height * 0.86f
                }
            },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
            content = content,
        )
        HorizontalDivider(thickness = 3.dp, color = BrewPalette.EngravingOnDark)
        Box(Modifier.height(3.dp))
        HorizontalDivider(thickness = 1.dp, color = BrewPalette.EngravingOnDark)
        Box(Modifier.height(3.dp))
    }
}

/**
 * The split of a hero: [specs] aligned on the left, the [emblem] on the right. With large fonts or
 * a narrow screen, the emblem goes on top so that the specs keep the whole width.
 */
@Composable
fun HeroSplit(emblem: @Composable () -> Unit, modifier: Modifier = Modifier, specs: @Composable ColumnScope.() -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth / fontScale < SPLIT_MIN_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { emblem() }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.m), content = specs)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.m), content = specs)
                emblem()
            }
        }
    }
}

/** The centrepiece of a hero: a glass framed by a hanging hop and an ear of barley, beside it. */
@Composable
fun FramedEmblem(glass: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.Bottom) {
        EngravedBarley(BrewPalette.EngravingOnDark, size = 88.dp)
        glass()
        Column(Modifier.size(48.dp, HERO_GLASS_HEIGHT), verticalArrangement = Arrangement.Top) {
            EngravedHop(BrewPalette.EngravingOnDark, size = 48.dp, weight = 2f)
        }
    }
}

/** The malts and the hops of a recipe, each name once, in the order of the recipe. */
@Composable
fun IngredientSpecs(recipe: Recipe) {
    fun names(kind: IngredientKind) =
        recipe.ingredientsOf(kind).map { it.name }.distinct().joinToString(", ").ifEmpty { null }
    HeroSpec(stringResource(R.string.spec_malts), names(IngredientKind.MALT))
    HeroSpec(stringResource(R.string.spec_hops), names(IngredientKind.HOP))
}

/**
 * One spec of a hero: a micro-label over its value. Without a value, it says it is to be completed.
 * It is read as one sentence.
 */
@Composable
fun HeroSpec(label: String, value: String?, modifier: Modifier = Modifier) {
    val missing = stringResource(R.string.vital_missing)
    val description = "$label : ${value ?: missing}"
    Column(modifier.clearAndSetSemantics { contentDescription = description }) {
        Text(label.uppercase(), style = MaterialTheme.typography.overline, color = BrewPalette.CopperLight)
        Text(
            value ?: "${stringResource(R.string.vital_not_set)} $missing",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = if (value == null) BrewPalette.FoamMuted else BrewPalette.Foam,
        )
    }
}
