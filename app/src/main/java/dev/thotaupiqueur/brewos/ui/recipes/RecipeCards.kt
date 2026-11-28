package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.beer.BeerGlass
import androidx.compose.ui.graphics.lerp
import dev.thotaupiqueur.brewos.ui.theme.BeerColorRenderer
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import dev.thotaupiqueur.brewos.ui.theme.overline
import dev.thotaupiqueur.brewos.ui.theme.specFigure

/** Smallest size of a key figure squeezed into its cell: still larger than body text. */
private val MIN_FIGURE_SIZE = 14.sp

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
private fun cellDescription(cell: VitalCellModel): String = when {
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
fun VitalsRow(cells: List<VitalCellModel>, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val strong = if (onDark) BrewPalette.Foam else MaterialTheme.colorScheme.onSurface
    val soft = if (onDark) BrewPalette.FoamMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (onDark) BrewPalette.CopperLight else MaterialTheme.colorScheme.primary
    val rule = if (onDark) BrewPalette.CellarLine else MaterialTheme.colorScheme.outlineVariant
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = rule)
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(vertical = Spacing.s),
        ) {
            cells.forEachIndexed { index, cell ->
                if (index > 0) {
                    VerticalDivider(thickness = 1.dp, color = rule, modifier = Modifier.padding(horizontal = Spacing.s))
                }
                val description = cellDescription(cell)
                Column(
                    Modifier
                        .weight(1f)
                        .clearAndSetSemantics { contentDescription = description },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(cell.label.uppercase(), style = MaterialTheme.typography.overline, color = accent, maxLines = 1)
                    // One line: a range such as « 5,5 à 5,8 % » shrinks to fit its cell rather than wrapping.
                    val figure = MaterialTheme.typography.specFigure
                    BasicText(
                        cell.value ?: stringResource(R.string.vital_not_set),
                        style = figure.copy(color = strong),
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
                        color = soft,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = rule)
    }
}

@Composable
fun glassDescription(vitals: RecipeVitals): String =
    vitals.colorText?.let { stringResource(R.string.glass_color_estimated, it) }
        ?: stringResource(R.string.glass_color_unknown)

/** A soft wash of the beer colour behind its glass; neutral when the colour is not computed. */
@Composable
fun beerWash(vitals: RecipeVitals): Color {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val beer = vitals.color?.let(BeerColorRenderer::color) ?: return base
    return lerp(base, beer, 0.22f)
}

/**
 * A recipe in a list: its glass on a wash of its colour, its name and style, and its spec plate.
 * No card: lists part their items with hairlines.
 */
@Composable
fun RecipeCard(
    row: RecipeRow,
    vitals: RecipeVitals,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .background(beerWash(vitals), MaterialTheme.shapes.large)
                    .padding(horizontal = Spacing.m, vertical = Spacing.s),
                contentAlignment = Alignment.Center,
            ) {
                BeerGlass(vitals.color, height = 64.dp, description = glassDescription(vitals))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val tags = listOfNotNull(
                    row.styleLabel.ifBlank { null },
                    if (row.isBuiltIn) stringResource(R.string.recipe_built_in) else null,
                    if (row.isFavorite) stringResource(R.string.favorite) else null,
                )
                if (tags.isNotEmpty()) {
                    Text(
                        tags.joinToString(" · "),
                        style = MaterialTheme.typography.overline,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    row.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                vitals.volume?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailing()
        }
        // Full width under the glass, so that each value keeps room for its origin.
        VitalsRow(vitalCells(vitals, withVolume = false))
    }
}

/** A compact recipe for a horizontal shelf: the glass on a wash of its colour, the words under it. */
@Composable
fun RecipeTile(name: String, style: String, vitals: RecipeVitals, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(148.dp)
            .clickable(role = Role.Button, onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(beerWash(vitals), MaterialTheme.shapes.large)
                .padding(vertical = Spacing.l),
            contentAlignment = Alignment.Center,
        ) {
            BeerGlass(vitals.color, height = 84.dp, description = glassDescription(vitals))
        }
        Text(
            style.ifBlank { " " },
            style = MaterialTheme.typography.overline,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Spacing.s),
        )
        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val alcohol = vitals.alcohol
        val basis = alcohol?.let {
            stringResource(if (it.basis == VitalBasis.ESTIMATED) R.string.vital_estimated else R.string.vital_target)
        }
        Text(
            if (alcohol != null) "${alcohol.text} · $basis" else stringResource(R.string.vital_description_missing, stringResource(R.string.vital_alcohol)),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
