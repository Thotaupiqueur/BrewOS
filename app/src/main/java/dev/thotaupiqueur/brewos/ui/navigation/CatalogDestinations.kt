package dev.thotaupiqueur.brewos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.catalog.CatalogState
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.catalog.CatalogCategory
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.recipes.RecipesState
import dev.thotaupiqueur.brewos.ui.catalog.CatalogCategoryScreen
import dev.thotaupiqueur.brewos.ui.catalog.CatalogDetailBuilder
import dev.thotaupiqueur.brewos.ui.catalog.CatalogScreen
import dev.thotaupiqueur.brewos.ui.catalog.CatalogSyncScreen
import dev.thotaupiqueur.brewos.ui.catalog.EntryDetailScreen
import dev.thotaupiqueur.brewos.ui.components.LoadingContent
import dev.thotaupiqueur.brewos.ui.components.MessageContent
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold

/** Shows the catalogue once loaded; a failure is explained, never replaced by invented data. */
@Composable
private fun CatalogGate(
    store: CatalogStore,
    onBack: (() -> Unit)?,
    content: @Composable (CatalogState.Ready) -> Unit,
) {
    val state by store.state.collectAsStateWithLifecycle()
    val title = stringResource(R.string.catalog_title)
    when (val current = state) {
        is CatalogState.Ready -> content(current)
        CatalogState.Loading -> ScreenScaffold(title, onBack) { LoadingContent() }
        is CatalogState.Failed -> ScreenScaffold(title, onBack) {
            MessageContent(
                stringResource(R.string.catalog_load_failed) + "\n" + current.reason,
                actionLabel = stringResource(R.string.retry),
                onAction = { store.load() },
            )
        }
    }
}

private fun NavBackStackEntry.argument(name: String): String =
    requireNotNull(arguments?.getString(name))

private val NavBackStackEntry.category: CatalogCategory
    get() = CatalogCategory.valueOf(argument("category"))

internal fun NavGraphBuilder.catalogDestinations(
    navController: NavController,
    catalog: CatalogStore,
    recipes: RecipeStore,
    formatter: () -> QuantityFormatter,
) {
    composable(Routes.CATALOG) {
        // No longer a tab (A-050): it opens from the recipes and the home screen.
        val back: () -> Unit = { navController.close(Routes.CATALOG) }
        CatalogGate(catalog, back) { state ->
            val stored by recipes.state.collectAsStateWithLifecycle()
            CatalogScreen(
                loaded = state.loaded,
                recipes = (stored as? RecipesState.Ready)?.recipes.orEmpty(),
                onOpenCategory = { navController.open(Routes.category(it)) },
                onOpen = { navController.open(Routes.target(it)) },
                onOpenSync = dropUnlessResumed { navController.open(Routes.SYNC) },
                onBack = back,
            )
        }
    }
    composable(Routes.CATEGORY) { entry ->
        val category = entry.category
        val back: () -> Unit = { navController.close(Routes.CATEGORY) }
        CatalogGate(catalog, back) { state ->
            CatalogCategoryScreen(
                loaded = state.loaded,
                category = category,
                onOpenEntry = { navController.open(Routes.entry(category, it)) },
                onBack = back,
            )
        }
    }
    composable(Routes.ENTRY) { entry ->
        val category = entry.category
        val id = entry.argument("id")
        val back: () -> Unit = { navController.close(Routes.ENTRY) }
        CatalogGate(catalog, back) { state ->
            val units = formatter()
            val detail = remember(state.loaded, units.preferences) {
                CatalogDetailBuilder(state.loaded.catalog, units).entry(category, id)
            }
            EntryDetailScreen(detail, state.loaded.origin, back)
        }
    }
    composable(Routes.STYLE) { entry ->
        val id = entry.argument("id")
        val back: () -> Unit = { navController.close(Routes.STYLE) }
        CatalogGate(catalog, back) { state ->
            val units = formatter()
            val detail = remember(state.loaded, units.preferences) {
                CatalogDetailBuilder(state.loaded.catalog, units).style(id)
            }
            EntryDetailScreen(detail, state.loaded.origin, back)
        }
    }
    composable(Routes.SYNC) {
        val back: () -> Unit = { navController.close(Routes.SYNC) }
        CatalogGate(catalog, back) { state ->
            CatalogSyncScreen(
                state = state,
                onSynchronize = { catalog.synchronize(it) },
                onRemoveDownload = { catalog.removeDownload() },
                onBack = back,
            )
        }
    }
}
