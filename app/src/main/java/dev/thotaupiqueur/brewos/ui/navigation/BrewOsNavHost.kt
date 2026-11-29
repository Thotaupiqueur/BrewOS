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
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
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
import dev.thotaupiqueur.brewos.share.SharedImportState
import dev.thotaupiqueur.brewos.share.SharedImportStore
import dev.thotaupiqueur.brewos.ui.components.BottomBar
import dev.thotaupiqueur.brewos.ui.components.BottomTab
import dev.thotaupiqueur.brewos.ui.settings.AppearanceScreen
import dev.thotaupiqueur.brewos.ui.settings.ProfileEditScreen
import dev.thotaupiqueur.brewos.ui.settings.ProfileEditViewModel
import dev.thotaupiqueur.brewos.ui.settings.SettingsScreen
import dev.thotaupiqueur.brewos.ui.settings.UnitsScreen

/**
 * Four sections, by use: the dashboard, the recipes, the brews and the brewer. The catalogue opens
 * from the recipes and the home screen; the settings from the profile.
 */
private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    HOME(Routes.HOME, R.string.tab_home, R.drawable.ic_home),
    RECIPES(Routes.RECIPES, R.string.tab_recipes, R.drawable.ic_recipes),
    BREW(Routes.BREW, R.string.tab_brew, R.drawable.ic_brew),
    PROFILE(Routes.ME, R.string.tab_profile, R.drawable.ic_profile),
}

@Composable
fun BrewOsNavHost(
    profileStore: ProfileStore,
    state: ProfileState.Ready,
    recipeStore: RecipeStore,
    catalogStore: CatalogStore,
    brewing: BrewingServices,
    sharedImport: SharedImportStore,
) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route
    // The destinations are built once: they read the latest values through these.
    val profileState by rememberUpdatedState(state)
    val formatter = { QuantityFormatter(profileState.profile.units) }

    // A received recipe file opens its preview above the current screen, which is kept.
    val importState by sharedImport.state.collectAsStateWithLifecycle()
    val importing = importState != SharedImportState.Idle
    LaunchedEffect(importing, currentRoute) {
        // The route is null until the graph is set.
        if (importing && currentRoute != null && currentRoute != Routes.IMPORT) navController.open(Routes.IMPORT)
    }

    Scaffold(
        // Each screen handles the system bars itself; only the tab bar takes room here.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            // Shown on the sections only, so that a form cannot be left by a tab.
            if (Tab.entries.any { it.route == currentRoute }) TabBar(navController, currentRoute)
        },
    ) { padding ->
        val bottom = PaddingValues(bottom = padding.calculateBottomPadding())
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            // A short fade with a slight slide: the system animator scale shortens or removes it.
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 12 } },
            modifier = Modifier
                .padding(bottom)
                .consumeWindowInsets(bottom),
        ) {
            homeDestinations(navController, profileStore, { profileState }, recipeStore, catalogStore, brewing.store, formatter)
            recipeDestinations(navController, recipeStore, catalogStore, brewing.store, brewing.exchanges, formatter)
            importDestination(navController, sharedImport, catalogStore, brewing.store, formatter)
            brewDestinations(navController, brewing, recipeStore, catalogStore, formatter)
            catalogDestinations(navController, catalogStore, recipeStore, formatter)
            settingsDestinations(navController, profileStore) { profileState }
        }
    }
}

@Composable
private fun TabBar(navController: NavController, currentRoute: String?) {
    BottomBar(
        tabs = Tab.entries.map { BottomTab(it, stringResource(it.label), it.icon) },
        selected = Tab.entries.firstOrNull { it.route == currentRoute },
        onSelect = { navController.openTab(it.route) },
    )
}

private fun NavGraphBuilder.settingsDestinations(
    navController: NavController,
    store: ProfileStore,
    state: () -> ProfileState.Ready,
) {
    val dismissError = store::dismissSaveError

    composable(Routes.SETTINGS) {
        SettingsScreen(
            saveFailed = state().saveFailed,
            onDismissError = dismissError,
            // A tap during a transition is ignored.
            onOpenUnits = dropUnlessResumed { navController.open(Routes.UNITS) },
            onOpenAppearance = dropUnlessResumed { navController.open(Routes.APPEARANCE) },
            onOpenBackup = dropUnlessResumed { navController.open(Routes.BACKUP) },
            onOpenExchange = dropUnlessResumed { navController.open(Routes.exchange()) },
            onBack = { navController.close(Routes.SETTINGS) },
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
