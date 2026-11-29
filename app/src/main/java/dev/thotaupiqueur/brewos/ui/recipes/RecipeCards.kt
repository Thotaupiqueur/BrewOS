package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnDark
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnParchment
import dev.thotaupiqueur.brewos.ui.components.LabelInk
import dev.thotaupiqueur.brewos.ui.components.labelFrame
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import dev.thotaupiqueur.brewos.ui.theme.overline
import dev.thotaupiqueur.brewos.ui.theme.specFigure

/** The glass of a recipe card. */
private val CARD_GLASS_HEIGHT = 72.dp

/** Smallest size of a key figure squeezed into its cell: still larger than body text. */
private val MIN_FIGURE_SIZE = 14.sp

private val TILE_WIDTH = 164.dp
private val TILE_MAX_WIDTH = 260.dp

/** One key value with its origin, or « à compléter » when it is not computed. */
data class VitalCellModel(val label: String, val value: String?, val basis: String?)

@Composable
fun vitalCells(vitals: RecipeVitals, withVolume: Boolean = true): List<VitalCellModel> {
    @Composable
    fun basis(vital: Vital?) = vital?.let {
        stringResource(if (it.basis == VitalBasis.ESTIMATED) R.string.vital_estimated else R.string.vital_target)
    }
    val estimated = stringResource(R.string.vital_estimated)
    return listOfNotNull(
        VitalCellModel(stringResource(R.string.vital_alcohol), vitals.alcohol?.text, basis(vitals.alcohol)),
        VitalCellModel(stringResource(R.string.vital_bitterness), vitals.bitterness?.text, basis(vitals.bitterness)),
        VitalCellModel(stringResource(R.string.vital_color), vitals.colorText, vitals.colorText?.let { estimated }),
        if (withVolume) VitalCellModel(stringResource(R.string.vital_volume), vitals.volume, null) else null,
    )
}

@Composable
internal fun cellDescription(cell: VitalCellModel): String = when {
    cell.value == null -> stringResource(R.string.vital_description_missing, cell.label)
    cell.basis == null -> "${cell.label} : ${cell.value}"
    else -> stringResource(R.string.vital_description, cell.label, cell.value, cell.basis)
}

/**
 * Key values set as the spec plate of a label: spaced capitals for the name, a large figure, its
 * origin underneath, the cells parted by fine rules. A value not computed shows a dash and
 * « à compléter », never a default.
 */
@Composable
fun VitalsRow(cells: List<VitalCellModel>, ink: LabelInk, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = ink.rule)
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = Spacing.s),
        ) {
            cells.forEachIndexed { index, cell ->
                if (index > 0) {
                    VerticalDivider(thickness = 1.dp, color = ink.rule, modifier = Modifier.padding(horizontal = Spacing.s))
                }
                val description = cellDescription(cell)
                Column(
                    Modifier
                        .weight(1f)
                        .clearAndSetSemantics { contentDescription = description },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(cell.label.uppercase(), style = MaterialTheme.typography.overline, color = ink.accent, maxLines = 1)
                    // One line: a range such as « 5,5 à 5,8 % » shrinks to fit its cell rather than wrapping.
                    val figure = MaterialTheme.typography.specFigure
                    BasicText(
                        cell.value ?: stringResource(R.string.vital_not_set),
                        style = figure.copy(color = ink.strong),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MIN_FIGURE_SIZE,
                            maxFontSize = figure.fontSize,
                            stepSize = 0.5.sp,
                        ),
                    )
                    Text(
                        cell.basis ?: if (cell.value == null) stringResource(R.string.vital_missing) else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.soft,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = ink.rule)
    }
}

@Composable
fun glassDescription(vitals: RecipeVitals): String =
    vitals.colorText?.let { stringResource(R.string.glass_color_estimated, it) }
        ?: stringResource(R.string.glass_color_unknown)

/** The two faces a recipe card takes in turn down a list. */
enum class RecipeCardTone { NAVY, PARCHMENT }

/**
 * A recipe in a list, as a label: its style and name beside its glass, then its spec plate. The
 * glass takes the outline that suits its surface: light on navy, dark on parchment.
 */
@Composable
fun RecipeCard(
    row: RecipeRow,
    vitals: RecipeVitals,
    tone: RecipeCardTone,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val navy = tone == RecipeCardTone.NAVY
    val ink = if (navy) LabelInk.OnSlate else LabelInk.OnParchment
    val shape = MaterialTheme.shapes.extraSmall
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l)
            .clip(shape)
            .background(if (navy) BrewPalette.cellarGradient else SolidColor(BrewPalette.Parchment))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(Spacing.xs)
            .labelFrame(ink.rule)
            .padding(start = Spacing.m, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            val description = glassDescription(vitals)
            Box(Modifier.align(Alignment.CenterVertically)) {
                if (navy) {
                    BeerGlassOnDark(vitals.color, height = CARD_GLASS_HEIGHT, description = description)
                } else {
                    BeerGlassOnParchment(vitals.color, height = CARD_GLASS_HEIGHT, description = description)
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val tags = listOfNotNull(
                    row.styleLabel.ifBlank { null },
                    if (row.isBuiltIn) stringResource(R.string.recipe_built_in) else null,
                    if (row.isFavorite) stringResource(R.string.favorite) else null,
                )
                if (tags.isNotEmpty()) {
                    Text(
                        tags.joinToString(" · "),
                        style = MaterialTheme.typography.overline,
                        color = ink.accent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    row.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ink.strong,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                vitals.volume?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
                        color = ink.soft,
                    )
                }
            }
            CompositionLocalProvider(LocalContentColor provides ink.strong) { trailing() }
        }
        // Full width under the glass, so that each value keeps room for its origin.
        VitalsRow(vitalCells(vitals, withVolume = false), ink)
    }
}

/**
 * A compact recipe for a horizontal shelf, as a parchment label: the glass, the words, then the
 * alcohol and, on its own line, where that value comes from. It widens with large fonts.
 */
@Composable
fun RecipeTile(name: String, style: String, vitals: RecipeVitals, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val ink = LabelInk.OnParchment
    val width = (TILE_WIDTH * LocalDensity.current.fontScale).coerceIn(TILE_WIDTH, TILE_MAX_WIDTH)
    Column(
        modifier
            .width(width)
            .background(BrewPalette.Parchment, MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(Spacing.xs)
            .labelFrame(ink.rule)
            .padding(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.s),
            contentAlignment = Alignment.Center,
        ) {
            BeerGlassOnParchment(vitals.color, description = glassDescription(vitals))
        }
        Text(
            style.ifBlank { " " },
            style = MaterialTheme.typography.overline,
            color = ink.accent,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            name,
            style = MaterialTheme.typography.titleLarge,
            color = ink.strong,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        val alcohol = vitals.alcohol
        Text(
            alcohol?.text
                ?: stringResource(R.string.vital_description_missing, stringResource(R.string.vital_alcohol)),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = ink.strong,
        )
        alcohol?.let {
            Text(
                stringResource(if (it.basis == VitalBasis.ESTIMATED) R.string.vital_estimated else R.string.vital_target),
                style = MaterialTheme.typography.labelSmall,
                color = ink.soft,
            )
        }
    }
}
