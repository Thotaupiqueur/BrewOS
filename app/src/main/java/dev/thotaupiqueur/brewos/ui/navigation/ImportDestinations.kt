package dev.thotaupiqueur.brewos.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.share.SharedImportState
import dev.thotaupiqueur.brewos.share.SharedImportStore
import dev.thotaupiqueur.brewos.ui.share.ImportScreen
import dev.thotaupiqueur.brewos.ui.share.ImportScreenActions

/** The preview of a recipe file received from another application. It closes once the import is left. */
internal fun NavGraphBuilder.importDestination(
    navController: NavController,
    imports: SharedImportStore,
    catalog: CatalogStore,
    brewing: BrewingStore,
    formatter: () -> QuantityFormatter,
) {
    composable(Routes.IMPORT) {
        val state by imports.state.collectAsStateWithLifecycle()
        // Also closes a destination restored after the process was stopped: its file is gone.
        LaunchedEffect(state == SharedImportState.Idle) {
            if (state == SharedImportState.Idle) navController.close(Routes.IMPORT)
        }
        // Back leaves the import; the store refuses while recipes are being added.
        BackHandler(onBack = imports::dismiss)
        ImportScreen(
            state = state,
            catalog = catalog.availableCatalog(),
            brewing = brewing.availableData(),
            formatter = formatter(),
            actions = ImportScreenActions(
                confirm = imports::confirm,
                close = imports::dismiss,
                openRecipe = { id ->
                    imports.dismiss()
                    // The sheet takes the place of the import.
                    navController.navigate(Routes.recipe(id)) {
                        popUpTo(Routes.IMPORT) { inclusive = true }
                    }
                },
            ),
        )
    }
}
