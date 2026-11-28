package dev.thotaupiqueur.brewos.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.ui.settings.AppearanceScreen
import dev.thotaupiqueur.brewos.ui.settings.ProfileEditScreen
import dev.thotaupiqueur.brewos.ui.settings.ProfileEditViewModel
import dev.thotaupiqueur.brewos.ui.settings.SettingsScreen
import dev.thotaupiqueur.brewos.ui.settings.UnitsScreen

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    RECIPES(Routes.RECIPES, R.string.tab_recipes, R.drawable.ic_recipes),
    BREW(Routes.BREW, R.string.tab_brew, R.drawable.ic_brew),
    CATALOG(Routes.CATALOG, R.string.tab_catalog, R.drawable.ic_catalog),
    SETTINGS(Routes.SETTINGS, R.string.tab_settings, R.drawable.ic_settings),
}

@Composable
fun BrewOsNavHost(
    profileStore: ProfileStore,
    state: ProfileState.Ready,
    recipeStore: RecipeStore,
    catalogStore: CatalogStore,
    brewing: BrewingServices,
) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route
    // The destinations are built once: they read the latest values through these.
    val profileState by rememberUpdatedState(state)
    val formatter = { QuantityFormatter(profileState.profile.units) }

    Scaffold(
        // Each screen handles the system bars itself; only the tab bar takes room here.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // Shown on the three sections only, so that a form cannot be left by a tab.
            if (Tab.entries.any { it.route == currentRoute }) TabBar(navController, currentRoute)
        },
    ) { padding ->
        val bottom = PaddingValues(bottom = padding.calculateBottomPadding())
        NavHost(
            navController = navController,
            startDestination = Routes.RECIPES,
            // A short fade with a slight slide: the system animator scale shortens or removes it.
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 12 } },
            modifier = Modifier
                .padding(bottom)
                .consumeWindowInsets(bottom),
        ) {
            recipeDestinations(navController, recipeStore, catalogStore, formatter)
            brewDestinations(navController, brewing, recipeStore, catalogStore, formatter)
            catalogDestinations(navController, catalogStore, recipeStore, formatter)
            settingsDestinations(navController, profileStore) { profileState }
        }
    }
}

@Composable
private fun TabBar(navController: NavController, currentRoute: String?) {
    NavigationBar {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

private fun NavGraphBuilder.settingsDestinations(
    navController: NavController,
    store: ProfileStore,
    state: () -> ProfileState.Ready,
) {
    val dismissError = store::dismissSaveError

    composable(Routes.SETTINGS) {
        SettingsScreen(
            profile = state().profile,
            saveFailed = state().saveFailed,
            onDismissError = dismissError,
            // A tap during a transition is ignored.
            onOpenProfile = dropUnlessResumed { navController.open(Routes.PROFILE) },
            onOpenUnits = dropUnlessResumed { navController.open(Routes.UNITS) },
            onOpenAppearance = dropUnlessResumed { navController.open(Routes.APPEARANCE) },
            onOpenEquipment = dropUnlessResumed { navController.open(Routes.EQUIPMENT_LIST) },
            onOpenWater = dropUnlessResumed { navController.open(Routes.WATER_LIST) },
            onOpenBackup = dropUnlessResumed { navController.open(Routes.BACKUP) },
            onOpenExchange = dropUnlessResumed { navController.open(Routes.exchange()) },
            onOpenProgress = dropUnlessResumed { navController.open(Routes.PROGRESS) },
        )
    }
    composable(Routes.PROFILE) {
        ProfileEditScreen(
            viewModel = viewModel { ProfileEditViewModel(store) },
            saveFailed = state().saveFailed,
            onDismissError = dismissError,
            onClose = { navController.close(Routes.PROFILE) },
        )
    }
    composable(Routes.UNITS) {
        UnitsScreen(
            units = state().profile.units,
            onUnitsChange = { change -> store.update { it.copy(units = change(it.units)) } },
            saveFailed = state().saveFailed,
            onDismissError = dismissError,
            onBack = { navController.close(Routes.UNITS) },
        )
    }
    composable(Routes.APPEARANCE) {
        AppearanceScreen(
            appearance = state().profile.appearance,
            onAppearanceChange = { choice -> store.update { it.copy(appearance = choice) } },
            saveFailed = state().saveFailed,
            onDismissError = dismissError,
            onBack = { navController.close(Routes.APPEARANCE) },
        )
    }
}
