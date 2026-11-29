package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.ui.theme.ticket
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.LabelShapes
import dev.thotaupiqueur.brewos.ui.theme.BrewPalette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.components.ConfirmDialog
import dev.thotaupiqueur.brewos.ui.components.IconAction
import dev.thotaupiqueur.brewos.ui.components.MessageContent
import dev.thotaupiqueur.brewos.ui.components.PillFilterRow
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold

/** Key of the line above the cards; it cannot clash with a recipe identifier. */
private const val HINT_KEY = "recipe-list-hint"

class RecipeListActions(
    val open: (String) -> Unit,
    val create: () -> Unit,
    val toggleFavorite: (String) -> Unit,
    val duplicate: (String) -> Unit,
    val delete: (String) -> Unit,
    val openCatalog: () -> Unit,
)

@Composable
fun RecipeListScreen(
    recipes: List<Recipe>,
    /** Key values by recipe identifier; a recipe without an entry shows none. */
    vitals: Map<String, RecipeVitals>,
    formatter: QuantityFormatter,
    errorMessage: String?,
    onDismissError: () -> Unit,
    actions: RecipeListActions,
) {
    var filter by rememberSaveable { mutableStateOf(RecipeFilter.ALL) }
    var sort by rememberSaveable { mutableStateOf(RecipeSort.RECENT) }
    var pendingDeletion by rememberSaveable { mutableStateOf<String?>(null) }
    val rows = remember(recipes, filter, sort, formatter.preferences) {
        recipeRows(recipes, filter, sort, formatter)
    }

    ScreenScaffold(
        title = stringResource(R.string.tab_recipes),
        slateTopBar = true,
        errorMessage = errorMessage,
        onDismissError = onDismissError,
        actions = {
            IconAction(R.drawable.ic_catalog, stringResource(R.string.recipe_open_catalog), actions.openCatalog)
            SortMenu(sort) { sort = it }
        },
        floatingActionButton = {
            val label = stringResource(R.string.recipe_new)
            // The ticket of the label: cut corners, copper, and a slate edge that parts it from the cards.
            ExtendedFloatingActionButton(
                onClick = actions.create,
                shape = LabelShapes.ticket,
                containerColor = BrewPalette.CopperLight,
                contentColor = BrewPalette.Ink,
                modifier = Modifier.border(2.dp, BrewPalette.Ink, LabelShapes.ticket),
                // The button hides the semantics of its text: the icon carries the label.
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = label) },
                text = { Text(label, style = MaterialTheme.typography.ticket) },
            )
        },
    ) {
        PillFilterRow(RecipeFilter.entries.map { it to it.label }, filter, onSelect = { filter = it })
        if (rows.isEmpty()) {
            MessageContent(
                stringResource(
                    if (recipes.isEmpty()) R.string.recipes_empty else R.string.recipes_empty_filter,
                ),
                illustrated = true,
            )
        } else {
            // The bottom space keeps the last row reachable above the floating button.
            LazyColumn(
                contentPadding = PaddingValues(top = Spacing.xs, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                item(key = HINT_KEY) {
                    Text(
                        stringResource(R.string.recipes_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.l),
                    )
                }
                itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                    RecipeCard(
                        row = row,
                        vitals = vitals[row.id] ?: RecipeVitals.NONE,
                        tone = if (index % 2 == 0) RecipeCardTone.NAVY else RecipeCardTone.PARCHMENT,
                        onOpen = { actions.open(row.id) },
                        trailing = { RecipeRowMenu(row, actions, onAskDeletion = { pendingDeletion = row.id }) },
                    )
                }
            }
        }
    }

    recipes.find { it.id == pendingDeletion }?.let { recipe ->
        DeleteRecipeDialog(
            name = recipe.name,
            onConfirm = {
                pendingDeletion = null
                actions.delete(recipe.id)
            },
            onDismiss = { pendingDeletion = null },
        )
    }
}

@Composable
fun DeleteRecipeDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.recipe_delete_title),
        message = stringResource(R.string.recipe_delete_message, name),
        confirmLabel = stringResource(R.string.delete),
        dismissLabel = stringResource(R.string.cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun SortMenu(selected: RecipeSort, onSelect: (RecipeSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        // It sits on the slate bar.
        TextButton(
            onClick = { open = true },
            colors = ButtonDefaults.textButtonColors(contentColor = BrewPalette.Foam),
        ) { Text(stringResource(R.string.recipe_sort)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            RecipeSort.entries.forEach {
                DropdownMenuItem(
                    text = { Text(if (it == selected) "✓ ${it.label}" else it.label) },
                    onClick = {
                        open = false
                        onSelect(it)
                    },
                )
            }
        }
    }
}

@Composable
private fun RecipeRowMenu(row: RecipeRow, actions: RecipeListActions, onAskDeletion: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconAction(R.drawable.ic_more, stringResource(R.string.more_actions_for, row.name)) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun choose(action: () -> Unit) {
                open = false
                action()
            }
            val favorite = if (row.isFavorite) R.string.favorite_remove else R.string.favorite_add
            DropdownMenuItem(
                text = { Text(stringResource(favorite)) },
                onClick = { choose { actions.toggleFavorite(row.id) } },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicate)) },
                onClick = { choose { actions.duplicate(row.id) } },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete)) },
                onClick = { choose(onAskDeletion) },
            )
        }
    }
}
