package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.ui.beer.BeerGlassOnDark
import dev.thotaupiqueur.brewos.ui.components.Disclosure
import dev.thotaupiqueur.brewos.ui.theme.BadgeTone
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import dev.thotaupiqueur.brewos.ui.theme.LocalDarkTheme
import dev.thotaupiqueur.brewos.ui.theme.badgeColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.components.FactRows
import dev.thotaupiqueur.brewos.ui.components.IconAction
import dev.thotaupiqueur.brewos.ui.components.ReliabilityBadgeView
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.pluralLabel
import dev.thotaupiqueur.brewos.ui.reliabilityBadge
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.measurement

class RecipeDetailActions(
    val back: () -> Unit,
    val edit: () -> Unit,
    val toggleFavorite: () -> Unit,
    val duplicate: () -> Unit,
    val delete: () -> Unit,
    val openAnalysis: () -> Unit,
    val openCalculations: () -> Unit,
    val openCatalogEntry: (CatalogLink) -> Unit,
    val export: () -> Unit,
)

@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    detail: RecipeDetail,
    vitals: RecipeVitals,
    /** Null while the catalogue is unavailable: the analysis needs it. */
    analysis: RecipeAnalysis?,
    errorMessage: String?,
    onDismissError: () -> Unit,
    actions: RecipeDetailActions,
) {
    var confirmDeletion by rememberSaveable { mutableStateOf(false) }

    ScreenScaffold(
        title = recipe.name,
        onBack = actions.back,
        errorMessage = errorMessage,
        onDismissError = onDismissError,
        actions = {
            IconAction(
                icon = if (recipe.isFavorite) R.drawable.ic_star else R.drawable.ic_star_outline,
                description = stringResource(
                    if (recipe.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                ),
                onClick = actions.toggleFavorite,
            )
            DetailMenu(actions, onAskDeletion = { confirmDeletion = true })
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            RecipeHero(recipe, vitals)
            if (recipe.summary.isNotEmpty()) {
                Text(
                    recipe.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                )
            }

            Button(
                onClick = actions.openCalculations,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = Spacing.l, vertical = Spacing.xs),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.calculations_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.calculations_summary), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (analysis != null) {
                AnalysisCard(analysis, actions.openAnalysis)
            } else {
                SupportingText(stringResource(R.string.analysis_no_catalog))
            }

            if (detail.groups.isNotEmpty()) SectionHeader(stringResource(R.string.recipe_ingredients_title))
            detail.groups.forEach { group ->
                Text(
                    group.kind.pluralLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = Spacing.xl, top = Spacing.s)
                        .semantics { heading() },
                )
                SectionCard {
                    group.rows.forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        IngredientListItem(row, actions.openCatalogEntry)
                    }
                }
            }

            // The technical sheet stays one tap away: the head of the screen already says the essential.
            Disclosure(
                title = stringResource(R.string.recipe_technical_sheet),
                summary = stringResource(R.string.recipe_technical_sheet_summary),
            ) {
                TechnicalTitle(stringResource(R.string.section_general))
                FactRows(detail.general)
                TechnicalTitle(stringResource(R.string.section_process))
                FactRows(detail.process)
                TechnicalTitle(stringResource(R.string.section_targets))
                FactRows(detail.targets)
                SupportingText(stringResource(R.string.targets_footer))
            }

            if (recipe.notes.isNotEmpty()) {
                SectionHeader(stringResource(R.string.section_notes))
                SupportingText(recipe.notes)
            }
        }
    }

    if (confirmDeletion) {
        DeleteRecipeDialog(
            name = recipe.name,
            onConfirm = {
                confirmDeletion = false
                actions.delete()
            },
            onDismiss = { confirmDeletion = false },
        )
    }
}

/**
 * The head of a recipe: its glass in the computed colour on a roasted-malt surface, its style and
 * its key values. The values say whether they are estimated or targeted; none is a measurement.
 */
@Composable
private fun RecipeHero(recipe: Recipe, vitals: RecipeVitals) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = BrewPalette.MaltDeep,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Column(
            Modifier
                .background(BrewPalette.maltGradient)
                .padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
                BeerGlassOnDark(vitals.color, height = 132.dp, description = glassDescription(vitals))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Text(
                        recipe.styleLabel.ifBlank { recipe.name },
                        style = MaterialTheme.typography.headlineSmall,
                        color = BrewPalette.Foam,
                    )
                    val tags = listOfNotNull(
                        if (recipe.isBuiltIn) stringResource(R.string.recipe_built_in) else null,
                        if (recipe.isFavorite) stringResource(R.string.favorite) else null,
                    )
                    if (tags.isNotEmpty()) {
                        Text(tags.joinToString(" · "), style = MaterialTheme.typography.labelLarge, color = BrewPalette.CopperLight)
                    }
                    vitals.volume?.let {
                        Text(
                            "${stringResource(R.string.vital_volume)} : $it",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrewPalette.FoamMuted,
                        )
                    }
                }
            }
            VitalsRow(vitalCells(vitals, withVolume = false), onDark = true)
            Text(stringResource(R.string.vitals_footnote), style = MaterialTheme.typography.bodySmall, color = BrewPalette.FoamMuted)
        }
    }
}

@Composable
private fun AnalysisCard(analysis: RecipeAnalysis, onOpen: () -> Unit) {
    val errors = analysis.count(ValidationSeverity.ERROR)
    val warnings = analysis.count(ValidationSeverity.WARNING)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) {
        Row(
            Modifier
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // A status dot: its meaning is also in the sentence next to it.
            val dot = when {
                errors > 0 -> MaterialTheme.colorScheme.error
                warnings > 0 -> badgeColors(BadgeTone.CAUTION, LocalDarkTheme.current).content
                else -> badgeColors(BadgeTone.CHECKED, LocalDarkTheme.current).content
            }
            Box(
                Modifier
                    .size(12.dp)
                    .background(dot, CircleShape),
            )
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.analysis_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.analysis_summary, errors, warnings, analysis.count(ValidationSeverity.INFO)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TechnicalTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = Spacing.l, top = Spacing.m)
            .semantics { heading() },
    )
}

@Composable
private fun DetailMenu(actions: RecipeDetailActions, onAskDeletion: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconAction(R.drawable.ic_more, stringResource(R.string.more_actions)) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun choose(action: () -> Unit) {
                open = false
                action()
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { choose(actions.edit) })
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicate)) },
                onClick = { choose(actions.duplicate) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.export_recipe)) },
                onClick = { choose(actions.export) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete)) },
                onClick = { choose(onAskDeletion) },
            )
        }
    }
}

@Composable
private fun IngredientListItem(row: IngredientRow, onOpenCatalogEntry: (CatalogLink) -> Unit) {
    val link = row.catalogLink
    val openLabel = stringResource(R.string.open_catalog_sheet)
    val clickable = if (link == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        Modifier.clickable(onClickLabel = openLabel, role = Role.Button) { onOpenCatalogEntry(link) }
    }
    Column(
        clickable
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Text(row.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(row.amount, style = MaterialTheme.typography.measurement)
        }
        val secondary = MaterialTheme.colorScheme.onSurfaceVariant
        Text(row.details, style = MaterialTheme.typography.bodyMedium, color = secondary)
        row.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = secondary) }
        val origin = when (row.origin) {
            IngredientOrigin.CATALOG -> null
            IngredientOrigin.CUSTOM -> R.string.custom_ingredient
            IngredientOrigin.NOT_IN_CATALOG -> R.string.ingredient_not_in_catalog
            IngredientOrigin.CATALOG_UNAVAILABLE -> R.string.ingredient_catalog_unavailable
        }
        origin?.let { Text(stringResource(it), style = MaterialTheme.typography.labelMedium, color = secondary) }
        row.provenance?.let { ReliabilityBadgeView(reliabilityBadge(it)) }
    }
}
