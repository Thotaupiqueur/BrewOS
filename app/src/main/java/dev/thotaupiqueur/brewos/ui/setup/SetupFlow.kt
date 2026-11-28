package dev.thotaupiqueur.brewos.ui.setup

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.brew.WaterSearchViewModel
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.ui.brew.WaterSearchScreen

/** The first launch setup, shown instead of the application until it is finished or skipped. */
@Composable
fun SetupFlow(profiles: ProfileStore, services: BrewingServices) {
    val setup = viewModel { SetupViewModel(profiles, services.store) }
    var isSearchingWater by rememberSaveable { mutableStateOf(false) }

    if (isSearchingWater) {
        val search = viewModel(key = "setup-water-search") { WaterSearchViewModel(services.water) }
        val state by search.state.collectAsStateWithLifecycle()
        val close = {
            search.closePreview()
            isSearchingWater = false
        }
        BackHandler { if (state.preview != null) search.closePreview() else close() }
        WaterSearchScreen(
            state = state,
            onSearch = { search.search(it) },
            onSelect = search::select,
            onSave = { profile ->
                setup.chooseWater(profile)
                close()
            },
            onClosePreview = search::closePreview,
            onBack = close,
            saveLabel = stringResource(R.string.setup_water_keep),
        )
    } else {
        // On the welcome, the system back leaves the application as usual.
        BackHandler(enabled = setup.step != SetupStep.WELCOME) { setup.back() }
        SetupScreen(setup, onSearchWater = { isSearchingWater = true })
    }
}
