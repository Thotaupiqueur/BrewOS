package dev.thotaupiqueur.brewos.ui.navigation

import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import dev.thotaupiqueur.brewos.R
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.progress.BadgeStat
import dev.thotaupiqueur.brewos.domain.progress.Progression
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.profile.ProfileState
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.ui.home.HomeActions
import dev.thotaupiqueur.brewos.ui.home.HomeBrew
import dev.thotaupiqueur.brewos.ui.home.HomeContent
import dev.thotaupiqueur.brewos.ui.home.HomeScreen
import dev.thotaupiqueur.brewos.ui.home.RecipeWithVitals
import dev.thotaupiqueur.brewos.ui.home.activeSessions
import dev.thotaupiqueur.brewos.ui.home.nextAction
import dev.thotaupiqueur.brewos.ui.home.recentActivity
import dev.thotaupiqueur.brewos.ui.home.recipeOnTheBench
import dev.thotaupiqueur.brewos.ui.home.sessionFill
import dev.thotaupiqueur.brewos.ui.profile.ProfileActions
import dev.thotaupiqueur.brewos.ui.profile.ProfileScreen
import dev.thotaupiqueur.brewos.ui.profile.ProfileStats
import dev.thotaupiqueur.brewos.ui.recipes.recipeVitals
import java.text.Collator
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** Recipes shown on a home shelf, at most. */
private const val SHELF_SIZE = 8

/** What the home screen shows, from the stored data only. */
internal fun homeContent(
    profile: UserProfile,
    recipes: List<Recipe>,
    brewing: BrewingData,
    catalog: Catalog?,
    formatter: QuantityFormatter,
    today: LocalDate,
    zone: ZoneId,
): HomeContent {
    fun withVitals(recipe: Recipe) = RecipeWithVitals(recipe, recipeVitals(recipe, catalog, brewing, formatter))

    val active = activeSessions(brewing.sessions)
    val brew = active.firstOrNull()?.let {
        // The colour of a brew is that of its recipe copy; the equipment does not change it.
        HomeBrew(it, recipeVitals(it.recipe, catalog, null, formatter), sessionFill(it), nextAction(it))
    }
    val bench = recipeOnTheBench(recipes, excluding = brew?.session?.recipe?.id)?.let(::withVitals)
    val featured = setOfNotNull(bench?.recipe?.id)
    val collator = Collator.getInstance(Locale.FRANCE)
    val report = Progression.report(Progression.stats(recipes, brewing), brewing.progress.badges, today)
    val held = report.statuses.mapNotNull { status -> status.obtainedOn?.takeIf { status.earned }?.let { status.badge to it } }
    return HomeContent(
        profile = profile,
        brew = brew,
        otherActiveBrews = (active.size - 1).coerceAtLeast(0),
        bench = bench,
        recent = recipes.filter { it.id !in featured }.sortedByDescending { it.updatedAt }.take(SHELF_SIZE).map(::withVitals),
        favorites = recipes.filter { it.isFavorite }.sortedWith { a, b -> collator.compare(a.name, b.name) }.map(::withVitals),
        activity = recentActivity(recipes, brewing.sessions, held, zone),
    )
}

internal fun NavGraphBuilder.homeDestinations(
    navController: NavController,
    profileStore: ProfileStore,
    state: () -> ProfileState.Ready,
    recipes: RecipeStore,
    catalog: CatalogStore,
    brewing: BrewingStore,
    formatter: () -> QuantityFormatter,
) {
    composable(Routes.HOME) {
        val available = catalog.availableCatalog()
        RecipesGate(recipes, onBack = null, title = stringResource(R.string.tab_home)) { recipeState ->
            BrewingGate(brewing, onBack = null) { brewState ->
                val units = formatter()
                val profile = state().profile
                val today = remember { LocalDate.now() }
                val content = remember(profile, recipeState.recipes, brewState.data, available, units.preferences) {
                    homeContent(profile, recipeState.recipes, brewState.data, available, units, today, ZoneId.systemDefault())
                }
                HomeScreen(
                    content = content,
                    errorMessage = errorText(recipeState.error),
                    onDismissError = recipes::dismissError,
                    actions = HomeActions(
                        openProfile = dropUnlessResumed { navController.openTab(Routes.ME) },
                        openSession = { navController.open(Routes.session(it)) },
                        openRecipe = { navController.open(Routes.recipe(it)) },
                        openCalculations = { navController.open(Routes.calculations(it)) },
                        createRecipe = dropUnlessResumed { navController.open(Routes.NEW_RECIPE) },
                        openBrewing = dropUnlessResumed { navController.openTab(Routes.BREW) },
                        openCatalog = dropUnlessResumed { navController.open(Routes.CATALOG) },
                    ),
                )
            }
        }
    }

    composable(Routes.ME) {
        RecipesGate(recipes, onBack = null, title = stringResource(R.string.tab_profile)) { recipeState ->
            BrewingGate(brewing, onBack = null) { brewState ->
                val today = remember { LocalDate.now() }
                val data = brewState.data
                val stats = remember(recipeState.recipes, data) { Progression.stats(recipeState.recipes, data) }
                val report = remember(stats, data.progress, today) { Progression.report(stats, data.progress.badges, today) }
                ProfileScreen(
                    profile = state().profile,
                    report = report,
                    stats = ProfileStats(
                        ownRecipes = stats[BadgeStat.OWN_RECIPES] ?: 0,
                        brews = stats[BadgeStat.SESSIONS] ?: 0,
                        readings = stats[BadgeStat.FERMENTATION_READINGS] ?: 0,
                        equipment = data.equipment.size,
                        waters = data.waterProfiles.size,
                    ),
                    saveFailed = state().saveFailed,
                    onDismissError = profileStore::dismissSaveError,
                    actions = ProfileActions(
                        edit = dropUnlessResumed { navController.open(Routes.PROFILE) },
                        openSettings = dropUnlessResumed { navController.open(Routes.SETTINGS) },
                        openProgress = dropUnlessResumed { navController.open(Routes.PROGRESS) },
                        openEquipment = dropUnlessResumed { navController.open(Routes.EQUIPMENT_LIST) },
                        openWater = dropUnlessResumed { navController.open(Routes.WATER_LIST) },
                    ),
                )
            }
        }
    }
}
