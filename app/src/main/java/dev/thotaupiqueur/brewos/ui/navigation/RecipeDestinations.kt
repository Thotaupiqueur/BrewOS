package dev.thotaupiqueur.brewos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.brew.BrewingState
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.catalog.CatalogState
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.recipes.RecipeError
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.recipes.RecipesState
import dev.thotaupiqueur.brewos.share.shareRecipe
import dev.thotaupiqueur.brewos.ui.components.LoadingContent
import dev.thotaupiqueur.brewos.ui.components.MessageContent
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.recipes.RecipeAnalysisScreen
import dev.thotaupiqueur.brewos.ui.recipes.RecipeDetailActions
import dev.thotaupiqueur.brewos.ui.recipes.RecipeDetailScreen
import dev.thotaupiqueur.brewos.ui.recipes.RecipeEditorScreen
import dev.thotaupiqueur.brewos.ui.recipes.RecipeEditorViewModel
import dev.thotaupiqueur.brewos.ui.recipes.RecipeListActions
import dev.thotaupiqueur.brewos.ui.recipes.RecipeListScreen
import dev.thotaupiqueur.brewos.ui.recipes.RecipeVitals
import dev.thotaupiqueur.brewos.ui.recipes.recipeAnalysis
import dev.thotaupiqueur.brewos.ui.recipes.recipeDetail
import dev.thotaupiqueur.brewos.ui.recipes.recipeVitals
import kotlinx.coroutines.launch

/** Shows the recipes once they are read, and their loading or failure before. */
@Composable
internal fun RecipesGate(
    store: RecipeStore,
    onBack: (() -> Unit)?,
    title: String = stringResource(R.string.tab_recipes),
    content: @Composable (RecipesState.Ready) -> Unit,
) {
    val state by store.state.collectAsStateWithLifecycle()
    when (val current = state) {
        is RecipesState.Ready -> content(current)
        RecipesState.Loading -> ScreenScaffold(title, onBack) { LoadingContent() }
        RecipesState.LoadFailed -> ScreenScaffold(title, onBack) {
            MessageContent(
                stringResource(R.string.recipes_load_failed),
                actionLabel = stringResource(R.string.retry),
                onAction = { store.load() },
            )
        }
    }
}

/** One stored recipe, or an explanation when it no longer exists. */
@Composable
private fun RecipeGate(
    store: RecipeStore,
    id: String,
    onBack: () -> Unit,
    content: @Composable (Recipe, RecipesState.Ready) -> Unit,
) {
    RecipesGate(store, onBack) { state ->
        val recipe = state.recipes.find { it.id == id }
        if (recipe != null) {
            content(recipe, state)
        } else {
            ScreenScaffold(stringResource(R.string.tab_recipes), onBack) {
                MessageContent(stringResource(R.string.recipe_not_found))
            }
        }
    }
}

@Composable
internal fun CatalogStore.availableCatalog(): Catalog? {
    val state by state.collectAsStateWithLifecycle()
    return (state as? CatalogState.Ready)?.loaded?.catalog
}

/** The brewing data once read; null while loading or after a failure (shown on its own screens). */
@Composable
internal fun BrewingStore.availableData(): BrewingData? {
    val state by state.collectAsStateWithLifecycle()
    return (state as? BrewingState.Ready)?.data
}

/** Key values of every recipe, computed again only when one of their inputs changes. */
@Composable
internal fun rememberVitals(
    recipes: List<Recipe>,
    catalog: Catalog?,
    brewing: BrewingData?,
    formatter: QuantityFormatter,
): Map<String, RecipeVitals> = remember(recipes, catalog, brewing, formatter.preferences) {
    recipes.associate { it.id to recipeVitals(it, catalog, brewing, formatter) }
}

@Composable
internal fun errorText(error: RecipeError?): String? = error?.let {
    stringResource(
        when (it) {
            RecipeError.SAVE -> R.string.recipe_save_failed
            RecipeError.DELETE -> R.string.recipe_delete_failed
            RecipeError.SEED -> R.string.recipe_seed_failed
        },
    )
}

private val NavBackStackEntry.recipeId: String
    get() = requireNotNull(arguments?.getString("id"))

internal fun NavGraphBuilder.recipeDestinations(
    navController: NavController,
    recipes: RecipeStore,
    catalog: CatalogStore,
    brewing: BrewingStore,
    exchanges: ExchangeRepository,
    formatter: () -> QuantityFormatter,
) {
    composable(Routes.RECIPES) {
        RecipesGate(recipes, onBack = null) { state ->
            val units = formatter()
            RecipeListScreen(
                recipes = state.recipes,
                vitals = rememberVitals(state.recipes, catalog.availableCatalog(), brewing.availableData(), units),
                formatter = units,
                errorMessage = errorText(state.error),
                onDismissError = recipes::dismissError,
                actions = RecipeListActions(
                    open = { navController.open(Routes.recipe(it)) },
                    create = dropUnlessResumed { navController.open(Routes.NEW_RECIPE) },
                    toggleFavorite = { recipes.toggleFavorite(it) },
                    duplicate = { recipes.duplicate(it) },
                    delete = { recipes.delete(it) },
                    openCatalog = dropUnlessResumed { navController.open(Routes.CATALOG) },
                ),
            )
        }
    }
    composable(Routes.RECIPE) { entry ->
        val id = entry.recipeId
        val scope = rememberCoroutineScope()
        val back: () -> Unit = { navController.close(Routes.RECIPE) }
        val context = LocalContext.current
        var shareFailed by rememberSaveable { mutableStateOf(false) }
        RecipeGate(recipes, id, back) { recipe, state ->
            val available = catalog.availableCatalog()
            val units = formatter()
            val detail = remember(recipe, available, units.preferences) { recipeDetail(recipe, available, units) }
            val analysis = remember(recipe, available, units.preferences) {
                available?.let { recipeAnalysis(recipe, it, units) }
            }
            val data = brewing.availableData()
            val vitals = remember(recipe, available, data, units.preferences) {
                recipeVitals(recipe, available, data, units)
            }
            RecipeDetailScreen(
                recipe = recipe,
                detail = detail,
                vitals = vitals,
                analysis = analysis,
                errorMessage = if (shareFailed) stringResource(R.string.share_failed) else errorText(state.error),
                onDismissError = {
                    shareFailed = false
                    recipes.dismissError()
                },
                actions = RecipeDetailActions(
                    back = back,
                    edit = dropUnlessResumed { navController.open(Routes.editRecipe(id)) },
                    toggleFavorite = { recipes.toggleFavorite(id) },
                    duplicate = {
                        scope.launch {
                            val copy = recipes.duplicate(id).await() ?: return@launch
                            // The copy takes the place of the original on the screen stack.
                            navController.navigate(Routes.recipe(copy)) {
                                popUpTo(Routes.RECIPE) { inclusive = true }
                            }
                        }
                    },
                    delete = { scope.launch { if (recipes.delete(id).await()) back() } },
                    openAnalysis = dropUnlessResumed { navController.open(Routes.analysis(id)) },
                    openCalculations = dropUnlessResumed { navController.open(Routes.calculations(id)) },
                    openCatalogEntry = { navController.open(Routes.entry(it.category, it.id)) },
                    share = dropUnlessResumed {
                        scope.launch { shareFailed = !shareRecipe(context, exchanges, recipe) }
                    },
                    export = dropUnlessResumed { navController.open(Routes.exchange(id)) },
                ),
            )
        }
    }
    composable(Routes.ANALYSIS) { entry ->
        val back: () -> Unit = { navController.close(Routes.ANALYSIS) }
        RecipeGate(recipes, entry.recipeId, back) { recipe, _ ->
            val available = catalog.availableCatalog()
            val units = formatter()
            if (available == null) {
                ScreenScaffold(stringResource(R.string.analysis_title), back) {
                    MessageContent(stringResource(R.string.analysis_no_catalog))
                }
            } else {
                val analysis = remember(recipe, available, units.preferences) {
                    recipeAnalysis(recipe, available, units)
                }
                RecipeAnalysisScreen(recipe.name, analysis, back)
            }
        }
    }
    composable(Routes.NEW_RECIPE) {
        val close: () -> Unit = { navController.close(Routes.NEW_RECIPE) }
        RecipesGate(recipes, close) {
            RecipeEditorScreen(
                viewModel = viewModel { RecipeEditorViewModel(recipes, original = null) },
                catalog = catalog.availableCatalog(),
                formatter = formatter(),
                onClose = close,
            )
        }
    }
    composable(Routes.EDIT_RECIPE) { entry ->
        val close: () -> Unit = { navController.close(Routes.EDIT_RECIPE) }
        RecipeGate(recipes, entry.recipeId, close) { recipe, _ ->
            RecipeEditorScreen(
                // The factory runs once: later changes of the stored recipe keep the draft.
                viewModel = viewModel { RecipeEditorViewModel(recipes, original = recipe) },
                catalog = catalog.availableCatalog(),
                formatter = formatter(),
                onClose = close,
            )
        }
    }
}
