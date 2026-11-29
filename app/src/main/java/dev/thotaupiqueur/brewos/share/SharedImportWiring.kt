package dev.thotaupiqueur.brewos.share

import dev.thotaupiqueur.brewos.brew.BrewingState
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.catalog.CatalogState
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first

/** The [SharedImportStore] of the application, wired to its stores. */
fun sharedImportStore(
    exchanges: ExchangeRepository,
    profile: ProfileStore,
    recipes: RecipeStore,
    catalog: CatalogStore,
    brewing: BrewingStore,
    scope: CoroutineScope,
    onError: (Exception) -> Unit = {},
) = SharedImportStore(
    repository = exchanges,
    scope = scope,
    onImported = { recipes.reload().join() },
    canDisplay = { incoming ->
        // A file can start the application: the check waits for what the screens will read.
        val loadedCatalog = catalog.state.first { it !is CatalogState.Loading } as? CatalogState.Ready
        val data = brewing.state.first { it !is BrewingState.Loading } as? BrewingState.Ready
        val user = profile.state.first { it !is ProfileState.Loading } as? ProfileState.Ready
        val formatter = user?.let { QuantityFormatter(it.profile.units) } ?: QuantityFormatter()
        canDisplay(incoming, loadedCatalog?.loaded?.catalog, data?.data, formatter)
    },
    onError = onError,
)
