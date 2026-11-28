package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.ui.components.ConfirmDialog
import dev.thotaupiqueur.brewos.ui.components.IconAction
import dev.thotaupiqueur.brewos.ui.components.MessageContent
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.theme.Spacing

class RecipeListActions(
    val open: (String) -> Unit,
    val create: () -> Unit,
    val toggleFavorite: (String) -> Unit,
    val duplicate: (String) -> Unit,
    val delete: (String) -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeListScreen(
    recipes: List<Recipe>,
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
        errorMessage = errorMessage,
        onDismissError = onDismissError,
        actions = { SortMenu(sort) { sort = it } },
        floatingActionButton = {
            val label = stringResource(R.string.recipe_new)
            ExtendedFloatingActionButton(
                onClick = actions.create,
                // The button hides the semantics of its text: the icon carries the label.
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = label) },
                text = { Text(label) },
            )
        },
    ) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            RecipeFilter.entries.forEach {
                FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it.label) })
            }
        }
        if (rows.isEmpty()) {
            MessageContent(
                stringResource(
                    if (recipes.isEmpty()) R.string.recipes_empty else R.string.recipes_empty_filter,
                ),
                illustrated = true,
            )
        } else {
            // The bottom space keeps the last row reachable above the floating button.
            LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                items(rows, key = { it.id }) { row ->
                    RecipeListItem(row, actions, onAskDeletion = { pendingDeletion = row.id })
                    HorizontalDivider()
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
        TextButton(onClick = { open = true }) { Text(stringResource(R.string.recipe_sort)) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeListItem(row: RecipeRow, actions: RecipeListActions, onAskDeletion: () -> Unit) {
    ListItem(
        headlineContent = { Text(row.name, style = MaterialTheme.typography.titleMedium) },
        supportingContent = {
            val details = listOfNotNull(
                row.styleLabel.ifBlank { null },
                row.volume,
                stringResource(R.string.recipe_ingredient_count, row.ingredientCount),
                if (row.isBuiltIn) stringResource(R.string.recipe_built_in) else null,
                if (row.isFavorite) stringResource(R.string.favorite) else null,
            )
            Text(details.joinToString(" · "))
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RecipeRowMenu(row, actions, onAskDeletion)
            }
        },
        modifier = Modifier.clickable(role = Role.Button) { actions.open(row.id) },
    )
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
