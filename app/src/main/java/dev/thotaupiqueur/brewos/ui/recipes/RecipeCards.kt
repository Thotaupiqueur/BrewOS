package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import dev.thotaupiqueur.brewos.ui.components.BeerSwatch
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS
import dev.thotaupiqueur.brewos.ui.theme.measurement

/** Smallest size of a key figure squeezed into its cell: still the size of body text. */
private val MIN_FIGURE_SIZE = 14.sp

/** Below this width per unit of font scale, the grid of key values has a single column. */
private val TWO_COLUMNS_MIN_WIDTH = 240.dp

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
 * One key value: its name, a figure and, under it, where the value comes from. A value not computed
 * shows a dash and « à compléter », never a default. It is read as one sentence.
 */
@Composable
private fun VitalCell(cell: VitalCellModel, modifier: Modifier = Modifier) {
    val description = cellDescription(cell)
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier.clearAndSetSemantics { contentDescription = description }) {
        Text(cell.label, style = MaterialTheme.typography.labelMedium, color = soft, maxLines = 1)
        // One line: a range such as « 5,5 à 5,8 % » shrinks to fit its cell rather than wrapping.
        val figure = MaterialTheme.typography.measurement
        val color = MaterialTheme.colorScheme.onSurface
        BasicText(
            cell.value ?: stringResource(R.string.vital_not_set),
            style = figure.copy(color = color),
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

/** Key values side by side. */
@Composable
fun VitalsRow(cells: List<VitalCellModel>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        cells.forEach { VitalCell(it, Modifier.weight(1f)) }
    }
}

/** Key values two per line, or one with large fonts. */
@Composable
fun VitalsGrid(cells: List<VitalCellModel>, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = if (maxWidth / fontScale < TWO_COLUMNS_MIN_WIDTH) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            cells.chunked(columns).forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    line.forEach { VitalCell(it, Modifier.weight(1f)) }
                    if (line.size < columns) Column(Modifier.weight(1f)) {}
                }
            }
        }
    }
}

/** What a screen reader says of a colour swatch. */
@Composable
fun swatchDescription(vitals: RecipeVitals): String =
    vitals.colorText?.let { stringResource(R.string.swatch_color_estimated, it) }
        ?: stringResource(R.string.swatch_color_unknown)

/** A recipe in a list: its swatch, name and mentions, then its key values. */
@Composable
fun RecipeCard(
    row: RecipeRow,
    vitals: RecipeVitals,
    onOpen: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    SectionCard {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(start = Spacing.l, end = Spacing.s, top = Spacing.xs, bottom = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BeerSwatch(vitals.color, swatchDescription(vitals))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val tags = listOfNotNull(
                        row.styleLabel.ifBlank { null },
                        vitals.volume,
                        if (row.isBuiltIn) stringResource(R.string.recipe_built_in) else null,
                        if (row.isFavorite) stringResource(R.string.favorite) else null,
                    )
                    if (tags.isNotEmpty()) {
                        Text(
                            tags.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                trailing()
            }
            // Full width under the name, so that each value keeps room for its origin.
            VitalsRow(vitalCells(vitals, withVolume = false), Modifier.padding(end = Spacing.s))
        }
    }
}

/**
 * A compact recipe for a horizontal shelf: its swatch and names, then the alcohol and, on its own
 * line, where that value comes from. It widens with large fonts.
 */
@Composable
fun RecipeTile(name: String, style: String, vitals: RecipeVitals, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val width = (TILE_WIDTH * LocalDensity.current.fontScale).coerceIn(TILE_WIDTH, TILE_MAX_WIDTH)
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onOpen,
        color = if (LocalDarkTheme.current) scheme.surfaceContainerLow else scheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = modifier.width(width),
    ) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            BeerSwatch(vitals.color, swatchDescription(vitals), size = 32.dp)
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                style.ifBlank { " " },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val alcohol = vitals.alcohol
            Text(
                alcohol?.text
                    ?: stringResource(R.string.vital_description_missing, stringResource(R.string.vital_alcohol)),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_NUMBERS),
            )
            alcohol?.let {
                Text(
                    stringResource(
                        if (it.basis == VitalBasis.ESTIMATED) R.string.vital_estimated else R.string.vital_target,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
