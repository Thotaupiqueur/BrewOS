package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import dev.thotaupiqueur.brewos.ui.components.LinkRow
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
            if (recipe.summary.isNotEmpty()) SupportingText(recipe.summary)

            if (analysis != null) {
                LinkRow(
                    title = stringResource(R.string.analysis_title),
                    supporting = stringResource(
                        R.string.analysis_summary,
                        analysis.count(ValidationSeverity.ERROR),
                        analysis.count(ValidationSeverity.WARNING),
                        analysis.count(ValidationSeverity.INFO),
                    ),
                    onClick = actions.openAnalysis,
                )
            } else {
                SupportingText(stringResource(R.string.analysis_no_catalog))
            }
            LinkRow(
                title = stringResource(R.string.calculations_title),
                supporting = stringResource(R.string.calculations_summary),
                onClick = actions.openCalculations,
            )
            HorizontalDivider()

            SectionHeader(stringResource(R.string.section_general))
            SectionCard { FactRows(detail.general) }
            SectionHeader(stringResource(R.string.section_process))
            SectionCard { FactRows(detail.process) }
            SectionHeader(stringResource(R.string.section_targets))
            SectionCard {
                FactRows(detail.targets)
                SupportingText(stringResource(R.string.targets_footer))
            }

            detail.groups.forEach { group ->
                SectionHeader(group.kind.pluralLabel)
                SectionCard {
                    group.rows.forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        IngredientListItem(row, actions.openCatalogEntry)
                    }
                }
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
