package dev.thotaupiqueur.brewos.ui.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.share.IgnoredContent
import dev.thotaupiqueur.brewos.share.IncomingRecipe
import dev.thotaupiqueur.brewos.share.SharedImportState
import dev.thotaupiqueur.brewos.ui.components.BeerSwatch
import dev.thotaupiqueur.brewos.ui.components.Disclosure
import dev.thotaupiqueur.brewos.ui.components.FactRows
import dev.thotaupiqueur.brewos.ui.components.LoadingContent
import dev.thotaupiqueur.brewos.ui.components.Notice
import dev.thotaupiqueur.brewos.ui.components.PrimaryButton
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SecondaryButton
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.recipes.IngredientCard
import dev.thotaupiqueur.brewos.ui.recipes.VitalsGrid
import dev.thotaupiqueur.brewos.ui.recipes.recipeDetail
import dev.thotaupiqueur.brewos.ui.recipes.recipeVitals
import dev.thotaupiqueur.brewos.ui.recipes.swatchDescription
import dev.thotaupiqueur.brewos.ui.recipes.vitalCells
import dev.thotaupiqueur.brewos.ui.theme.Spacing

class ImportScreenActions(
    val confirm: () -> Unit,
    val close: () -> Unit,
    val openRecipe: (String) -> Unit,
)

/** A received recipe file: its preview, then what happened. Nothing is stored before « Ajouter ». */
@Composable
fun ImportScreen(
    state: SharedImportState,
    catalog: Catalog?,
    brewing: BrewingData?,
    formatter: QuantityFormatter,
    actions: ImportScreenActions,
) {
    val adding = (state as? SharedImportState.Preview)?.isAdding == true
    ScreenScaffold(
        title = stringResource(R.string.import_title),
        // An addition in progress cannot be left.
        onBack = if (adding) null else actions.close,
    ) {
        when (state) {
            SharedImportState.Idle -> Unit
            SharedImportState.Reading -> LoadingContent()
            is SharedImportState.Preview -> PreviewContent(state, catalog, brewing, formatter, actions)
            is SharedImportState.Done -> Outcome(stringResource(R.string.import_done, state.added)) {
                state.recipeId?.let { id ->
                    PrimaryButton(
                        stringResource(R.string.import_open_recipe),
                        { actions.openRecipe(id) },
                        Modifier.fillMaxWidth(),
                    )
                }
                SecondaryButton(stringResource(R.string.import_close), actions.close, Modifier.fillMaxWidth())
            }
            is SharedImportState.Failed -> Outcome(state.message) {
                PrimaryButton(stringResource(R.string.import_close), actions.close, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Outcome(message: String, buttons: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
    ) {
        Text(
            message,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        buttons()
    }
}

@Composable
private fun PreviewContent(
    state: SharedImportState.Preview,
    catalog: Catalog?,
    brewing: BrewingData?,
    formatter: QuantityFormatter,
    actions: ImportScreenActions,
) = Column(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f)) {
        item {
            SupportingText(stringResource(R.string.import_explanation))
            if (!state.ignored.isEmpty) Notice(ignoredText(state.ignored))
        }
        items(state.recipes, key = { it.recipe.id }) { incoming ->
            RecipePreview(incoming, catalog, brewing, formatter)
        }
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            SecondaryButton(
                stringResource(R.string.cancel),
                actions.close,
                Modifier.weight(1f),
                enabled = !state.isAdding,
            )
            PrimaryButton(
                stringResource(R.string.import_confirm),
                actions.confirm,
                Modifier.weight(1f),
                enabled = !state.isAdding,
            )
        }
    }
}

@Composable
private fun ignoredText(ignored: IgnoredContent): String {
    val parts = listOfNotNull(
        ignored.equipment.takeIf { it > 0 }?.let { stringResource(R.string.import_ignored_equipment, it) },
        ignored.waters.takeIf { it > 0 }?.let { stringResource(R.string.import_ignored_waters, it) },
        ignored.sessions.takeIf { it > 0 }?.let { stringResource(R.string.import_ignored_sessions, it) },
        if (ignored.profile) stringResource(R.string.import_ignored_profile) else null,
    )
    return stringResource(R.string.import_ignored, parts.joinToString(", "))
}

/** Everything a recipe holds, with the same origins as on its sheet, before it is added. */
@Composable
private fun RecipePreview(
    incoming: IncomingRecipe,
    catalog: Catalog?,
    brewing: BrewingData?,
    formatter: QuantityFormatter,
) {
    val recipe = incoming.recipe
    val detail = remember(recipe, catalog, formatter.preferences) { recipeDetail(recipe, catalog, formatter) }
    val vitals = remember(recipe, catalog, brewing, formatter.preferences) {
        recipeVitals(recipe, catalog, brewing, formatter)
    }
    Column(Modifier.padding(bottom = Spacing.l)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BeerSwatch(vitals.color, swatchDescription(vitals))
            Column(Modifier.weight(1f)) {
                Text(
                    recipe.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                if (recipe.styleLabel.isNotBlank()) {
                    Text(
                        recipe.styleLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (incoming.isCopy) Notice(stringResource(R.string.import_copy))
        if (recipe.summary.isNotEmpty()) SupportingText(recipe.summary)
        SectionCard {
            Column(
                Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                VitalsGrid(vitalCells(vitals))
                Text(
                    stringResource(R.string.vitals_footnote),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        detail.groups.forEach { group ->
            // No link to the catalogue here: the preview is read before anything is added.
            IngredientCard(group.copy(rows = group.rows.map { it.copy(catalogLink = null) }), onOpenCatalogEntry = {})
        }
        if (detail.groups.isEmpty()) SupportingText(stringResource(R.string.import_no_ingredient))
        Disclosure(
            title = stringResource(R.string.recipe_technical_sheet),
            summary = stringResource(R.string.recipe_technical_sheet_summary),
        ) {
            FactRows(detail.general)
            FactRows(detail.process)
            FactRows(detail.targets)
            SupportingText(stringResource(R.string.targets_footer))
        }
        if (recipe.notes.isNotEmpty()) {
            SupportingText("${stringResource(R.string.section_notes)} : ${recipe.notes}")
        }
    }
}
