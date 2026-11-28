package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.ui.beer.BeerGlass
import androidx.compose.ui.graphics.lerp
import dev.thotaupiqueur.brewos.ui.theme.BeerColorRenderer
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.TABULAR_NUMBERS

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
 * Key values side by side: a large figure, its label and its origin. A value not computed shows a
 * dash and « à compléter », never a default.
 */
@Composable
fun VitalsRow(cells: List<VitalCellModel>, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val strong = if (onDark) BrewPalette.Foam else MaterialTheme.colorScheme.onSurface
    val soft = if (onDark) BrewPalette.FoamMuted else MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        cells.forEach { cell ->
            val description = cellDescription(cell)
            Column(
                Modifier
                    .weight(1f)
                    .clearAndSetSemantics { contentDescription = description },
            ) {
                Text(
                    cell.value ?: stringResource(R.string.vital_not_set),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
                    color = strong,
                    maxLines = 2,
                )
                Text(cell.label, style = MaterialTheme.typography.labelMedium, color = soft)
                Text(
                    cell.basis ?: if (cell.value == null) stringResource(R.string.vital_missing) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = soft,
                )
            }
        }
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

/** A recipe in the list: its glass, its name and style, and its key values. */
@Composable
fun RecipeCard(
    row: RecipeRow,
    vitals: RecipeVitals,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(
            Modifier
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .background(beerWash(vitals), MaterialTheme.shapes.medium)
                        .padding(horizontal = Spacing.m, vertical = Spacing.s),
                    contentAlignment = Alignment.Center,
                ) {
                    BeerGlass(vitals.color, height = 64.dp, description = glassDescription(vitals))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        row.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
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
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                trailing()
            }
            // Full width under the glass, so that each value keeps room for its origin.
            VitalsRow(vitalCells(vitals, withVolume = false))
        }
    }
}

/** A compact recipe for a horizontal shelf on the home screen. */
@Composable
fun RecipeTile(name: String, style: String, vitals: RecipeVitals, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.width(156.dp),
    ) {
        Column(Modifier.clickable(role = Role.Button, onClick = onOpen)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(beerWash(vitals))
                    .padding(vertical = Spacing.m),
                contentAlignment = Alignment.Center,
            ) {
                BeerGlass(vitals.color, height = 84.dp, description = glassDescription(vitals))
            }
            Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    style.ifBlank { " " },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val alcohol = vitals.alcohol
                val basis = alcohol?.let {
                    stringResource(if (it.basis == VitalBasis.ESTIMATED) R.string.vital_estimated else R.string.vital_target)
                }
                Text(
                    if (alcohol != null) "${alcohol.text} · $basis" else stringResource(R.string.vital_description_missing, stringResource(R.string.vital_alcohol)),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR_NUMBERS),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
