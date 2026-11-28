package dev.thotaupiqueur.brewos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.ui.settings.AppearanceScreen
import dev.thotaupiqueur.brewos.ui.settings.ProfileEditScreen
import dev.thotaupiqueur.brewos.ui.settings.ProfileEditViewModel
import dev.thotaupiqueur.brewos.ui.settings.SettingsScreen
import dev.thotaupiqueur.brewos.ui.settings.UnitsScreen

/**
 * Only delivered features have a destination. The profile and its settings are the only ones so far,
 * so they are the start screen; a navigation bar will appear with the first other section.
 */
private object Routes {
    const val SETTINGS = "settings"
    const val PROFILE = "settings/profile"
    const val UNITS = "settings/units"
    const val APPEARANCE = "settings/appearance"
}

private fun NavController.open(route: String) = navigate(route) { launchSingleTop = true }

/** Closing a given destination is idempotent: a double tap cannot also remove the screen below. */
private fun NavController.close(route: String) {
    popBackStack(route, inclusive = true)
}

@Composable
fun BrewOsNavHost(store: ProfileStore, state: ProfileState.Ready) {
    val navController = rememberNavController()
    val dismissError = store::dismissSaveError

    NavHost(navController = navController, startDestination = Routes.SETTINGS) {
        composable(Routes.SETTINGS) {
            SettingsScreen(
                profile = state.profile,
                saveFailed = state.saveFailed,
                onDismissError = dismissError,
                // A tap during a transition is ignored.
                onOpenProfile = dropUnlessResumed { navController.open(Routes.PROFILE) },
                onOpenUnits = dropUnlessResumed { navController.open(Routes.UNITS) },
                onOpenAppearance = dropUnlessResumed { navController.open(Routes.APPEARANCE) },
            )
        }
        composable(Routes.PROFILE) {
            ProfileEditScreen(
                viewModel = viewModel { ProfileEditViewModel(store) },
                saveFailed = state.saveFailed,
                onDismissError = dismissError,
                onClose = { navController.close(Routes.PROFILE) },
            )
        }
        composable(Routes.UNITS) {
            UnitsScreen(
                units = state.profile.units,
                onUnitsChange = { change -> store.update { it.copy(units = change(it.units)) } },
                saveFailed = state.saveFailed,
                onDismissError = dismissError,
                onBack = { navController.close(Routes.UNITS) },
            )
        }
        composable(Routes.APPEARANCE) {
            AppearanceScreen(
                appearance = state.profile.appearance,
                onAppearanceChange = { choice -> store.update { it.copy(appearance = choice) } },
                saveFailed = state.saveFailed,
                onDismissError = dismissError,
                onBack = { navController.close(Routes.APPEARANCE) },
            )
        }
    }
}
