package dev.thotaupiqueur.brewos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import dev.thotaupiqueur.brewos.brew.BackupViewModel
import dev.thotaupiqueur.brewos.brew.ExchangeViewModel
import dev.thotaupiqueur.brewos.ui.brew.ExchangeScreen
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.brew.BrewingState
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.brew.WaterSearchViewModel
import dev.thotaupiqueur.brewos.catalog.CatalogState
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.core.formatting.QuantityFormatter
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.brew.Recalibration
import dev.thotaupiqueur.brewos.domain.catalog.Catalog
import dev.thotaupiqueur.brewos.domain.progress.Progression
import dev.thotaupiqueur.brewos.domain.progress.initialSettings
import dev.thotaupiqueur.brewos.ui.settings.ProgressScreen
import dev.thotaupiqueur.brewos.R
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimates
import dev.thotaupiqueur.brewos.domain.recipe.RecipeEstimator
import dev.thotaupiqueur.brewos.domain.recipe.RecipeScaling
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.recipes.RecipesState
import dev.thotaupiqueur.brewos.ui.brew.BackupScreen
import dev.thotaupiqueur.brewos.ui.brew.BrewHomeScreen
import dev.thotaupiqueur.brewos.ui.brew.EquipmentDraft
import dev.thotaupiqueur.brewos.ui.brew.EquipmentEditorScreen
import dev.thotaupiqueur.brewos.ui.brew.EquipmentListScreen
import dev.thotaupiqueur.brewos.ui.brew.RecipeCalculationScreen
import dev.thotaupiqueur.brewos.ui.brew.SessionActions
import dev.thotaupiqueur.brewos.ui.brew.SessionScreen
import dev.thotaupiqueur.brewos.ui.brew.WaterDraft
import dev.thotaupiqueur.brewos.ui.brew.WaterEditorScreen
import dev.thotaupiqueur.brewos.ui.brew.WaterListScreen
import dev.thotaupiqueur.brewos.ui.brew.WaterSaltsScreen
import dev.thotaupiqueur.brewos.ui.brew.WaterSearchScreen
import dev.thotaupiqueur.brewos.ui.components.LoadingContent
import dev.thotaupiqueur.brewos.ui.components.MessageContent
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.recipes.recipeVitals
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.launch

private const val SAVE_FAILED = "L'enregistrement a échoué : les données précédentes sont conservées."

/** A draft kept while the screen is on the stack, rotation included. */
private class DraftHolder<T>(initial: T) : ViewModel() {
    var draft by mutableStateOf(initial)
}

/** Shows the brewing data once it is read, and its loading or failure before. */
@Composable
internal fun BrewingGate(
    store: BrewingStore,
    onBack: (() -> Unit)?,
    content: @Composable (BrewingState.Ready) -> Unit,
) {
    val state by store.state.collectAsStateWithLifecycle()
    when (val current = state) {
        is BrewingState.Ready -> content(current)
        BrewingState.Loading -> ScreenScaffold("Brassage", onBack) { LoadingContent() }
        BrewingState.LoadFailed -> ScreenScaffold("Brassage", onBack) {
            MessageContent(
                "Les données de brassage sont illisibles. Aucune n'a été modifiée.",
                actionLabel = "Réessayer",
                onAction = { store.load() },
            )
        }
    }
}

private val BrewingState.Ready.error: String? get() = if (saveFailed) SAVE_FAILED else null

/** A recipe never set starts with the brewer's default equipment and water (A-046). */
private fun BrewingData.settingsFor(recipeId: String) = initialSettings(recipeId, this)

private val NavBackStackEntry.itemId: String
    get() = requireNotNull(arguments?.getString("id"))

/** What the calculation screens of a recipe need. */
private class CalculationContext(
    val recipe: Recipe,
    val catalog: Catalog,
    val brewing: BrewingState.Ready,
    val settings: RecipeBrewSettings,
    val estimates: RecipeEstimates,
)

@Composable
private fun CalculationGate(
    services: BrewingServices,
    recipes: RecipeStore,
    catalog: CatalogStore,
    formatter: QuantityFormatter,
    id: String,
    onBack: () -> Unit,
    content: @Composable (CalculationContext) -> Unit,
) {
    val recipeState by recipes.state.collectAsStateWithLifecycle()
    val catalogState by catalog.state.collectAsStateWithLifecycle()
    BrewingGate(services.store, onBack) { brewing ->
        val recipe = (recipeState as? RecipesState.Ready)?.recipes?.find { it.id == id }
        val available = (catalogState as? CatalogState.Ready)?.loaded?.catalog
        if (recipe == null || available == null) {
            ScreenScaffold("Calculs et brassage", onBack) {
                MessageContent(if (recipe == null) "Recette indisponible." else "Le catalogue est indisponible.")
            }
        } else {
            val settings = brewing.data.settingsFor(id)
            val equipment = brewing.data.equipment.find { it.id == settings.equipmentId }
            val estimates = remember(recipe, available, equipment, settings, formatter.preferences) {
                RecipeEstimator(formatter).estimate(recipe, available, equipment, settings)
            }
            content(CalculationContext(recipe, available, brewing, settings, estimates))
        }
    }
}

internal fun NavGraphBuilder.brewDestinations(
    navController: NavController,
    services: BrewingServices,
    recipes: RecipeStore,
    catalog: CatalogStore,
    formatter: () -> QuantityFormatter,
) {
    val store = services.store
    val dismiss = store::dismissError

    composable(Routes.BREW) {
        val available = catalog.availableCatalog()
        BrewingGate(store, onBack = null) { state ->
            val units = formatter()
            // Only the colour of each recipe copy is drawn: no equipment is needed for it.
            val vitals = remember(state.data.sessions, available, units.preferences) {
                state.data.sessions.associate { it.id to recipeVitals(it.recipe, available, null, units) }
            }
            BrewHomeScreen(
                sessions = state.data.sessions,
                vitals = vitals,
                onOpenSession = { navController.open(Routes.session(it)) },
                onOpenEquipment = { navController.open(Routes.EQUIPMENT_LIST) },
                onOpenWater = { navController.open(Routes.WATER_LIST) },
            )
        }
    }

    composable(Routes.CALCULATIONS) { entry ->
        val id = entry.itemId
        val back: () -> Unit = { navController.close(Routes.CALCULATIONS) }
        val units = formatter()
        val scope = rememberCoroutineScope()
        CalculationGate(services, recipes, catalog, units, id, back) { context ->
            RecipeCalculationScreen(
                recipe = context.recipe,
                catalog = context.catalog,
                formatter = units,
                equipment = context.brewing.data.equipment,
                settings = context.settings,
                estimates = context.estimates,
                errorMessage = context.brewing.error,
                onDismissError = dismiss,
                onSettings = { store.saveSettings(it) },
                onOpenWater = { navController.open(Routes.salts(id)) },
                onCreateScaled = { liters ->
                    val result = RecipeScaling.compute(context.recipe, context.catalog, liters)
                    if (result is dev.thotaupiqueur.brewos.core.calculation.CalculationResult.Computed) {
                        val copy = RecipeScaling.apply(context.recipe, result.value, liters, Instant.now()) {
                            UUID.randomUUID().toString()
                        }
                        scope.launch {
                            if (recipes.save(copy).await()) {
                                navController.navigate(Routes.recipe(copy.id)) {
                                    popUpTo(Routes.RECIPE) { inclusive = true }
                                }
                            }
                        }
                    }
                },
                onStartBrew = {
                    val session = BrewSession.start(
                        id = UUID.randomUUID().toString(),
                        recipe = context.recipe,
                        equipment = context.brewing.data.equipment.find { it.id == context.settings.equipmentId },
                        estimates = context.estimates,
                        now = Instant.now(),
                        newId = { UUID.randomUUID().toString() },
                    )
                    scope.launch {
                        if (store.saveSession(session).await()) navController.open(Routes.session(session.id))
                    }
                },
                onBack = back,
            )
        }
    }

    composable(Routes.SALTS) { entry ->
        val back: () -> Unit = { navController.close(Routes.SALTS) }
        val units = formatter()
        CalculationGate(services, recipes, catalog, units, entry.itemId, back) { context ->
            WaterSaltsScreen(
                waters = context.brewing.data.waterProfiles,
                settings = context.settings,
                calculatedWaterLiters = context.estimates.volumes.valueOrNull?.totalWater?.liters,
                formatter = units,
                errorMessage = context.brewing.error,
                onDismissError = dismiss,
                onSettings = { store.saveSettings(it) },
                onBack = back,
            )
        }
    }

    composable(Routes.SESSION) { entry ->
        val id = entry.itemId
        val back: () -> Unit = { navController.close(Routes.SESSION) }
        val catalogState by catalog.state.collectAsStateWithLifecycle()
        BrewingGate(store, back) { state ->
            val session = state.data.sessions.find { it.id == id }
            if (session == null) {
                ScreenScaffold("Brassage", back) { MessageContent("Ce brassin n'existe plus.") }
            } else {
                val equipment = state.data.equipment.find { it.id == session.equipment?.id }
                val available = (catalogState as? CatalogState.Ready)?.loaded?.catalog
                val proposals = if (equipment != null && available != null) {
                    remember(session, available, equipment) {
                        Recalibration.proposals(session, available, equipment)
                    }
                } else {
                    null
                }
                SessionScreen(
                    session = session,
                    formatter = formatter(),
                    proposals = proposals,
                    errorMessage = state.error,
                    onDismissError = dismiss,
                    actions = SessionActions(
                        update = { change -> store.updateSession(id, change) },
                        applyRecalibration = { proposal ->
                            if (equipment != null) {
                                store.saveEquipment(Recalibration.apply(equipment, proposal, session, Instant.now()))
                            }
                        },
                        delete = {
                            store.deleteSession(id)
                            back()
                        },
                        back = back,
                    ),
                )
            }
        }
    }

    composable(Routes.EQUIPMENT_LIST) {
        val back: () -> Unit = { navController.close(Routes.EQUIPMENT_LIST) }
        BrewingGate(store, back) { state ->
            EquipmentListScreen(
                equipment = state.data.equipment,
                onOpen = { navController.open(Routes.equipment(it)) },
                onNew = { navController.open(Routes.equipment(UUID.randomUUID().toString())) },
                onBack = back,
            )
        }
    }

    composable(Routes.EQUIPMENT) { entry ->
        val id = entry.itemId
        val back: () -> Unit = { navController.close(Routes.EQUIPMENT) }
        val scope = rememberCoroutineScope()
        BrewingGate(store, back) { state ->
            val stored = state.data.equipment.find { it.id == id }
            val holder = viewModel {
                DraftHolder(stored?.let(EquipmentDraft::of) ?: EquipmentDraft.new(id))
            }
            EquipmentEditorScreen(
                draft = holder.draft,
                isNew = stored == null,
                onChange = { holder.draft = it },
                onSave = {
                    holder.draft.toProfile(Instant.now())?.let { profile ->
                        scope.launch { if (store.saveEquipment(profile).await()) back() }
                    }
                },
                onDelete = { scope.launch { if (store.deleteEquipment(id).await()) back() } },
                errorMessage = state.error,
                onDismissError = dismiss,
                onBack = back,
            )
        }
    }

    composable(Routes.WATER_LIST) {
        val back: () -> Unit = { navController.close(Routes.WATER_LIST) }
        val catalogState by catalog.state.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        BrewingGate(store, back) { state ->
            val available = (catalogState as? CatalogState.Ready)?.loaded?.catalog
            WaterListScreen(
                waters = state.data.waterProfiles,
                catalogWaters = available?.waterProfiles?.map { it.id to it.name }.orEmpty(),
                onOpen = { navController.open(Routes.water(it)) },
                onNew = { navController.open(Routes.water(UUID.randomUUID().toString())) },
                onSearch = { navController.open(Routes.WATER_SEARCH) },
                onCopyFromCatalog = { entryId ->
                    val source = available?.waterProfile(entryId)
                    if (source != null) {
                        val copy = WaterProfile.fromCatalog(source, available, UUID.randomUUID().toString())
                        scope.launch {
                            if (store.saveWaterProfile(copy).await()) navController.open(Routes.water(copy.id))
                        }
                    }
                },
                onBack = back,
            )
        }
    }

    composable(Routes.WATER) { entry ->
        val id = entry.itemId
        val back: () -> Unit = { navController.close(Routes.WATER) }
        val scope = rememberCoroutineScope()
        BrewingGate(store, back) { state ->
            val stored = state.data.waterProfiles.find { it.id == id }
            val holder = viewModel { DraftHolder(stored?.let(WaterDraft::of) ?: WaterDraft.new(id)) }
            WaterEditorScreen(
                draft = holder.draft,
                isNew = stored == null,
                onChange = { holder.draft = it },
                onSave = {
                    holder.draft.toProfile()?.let { profile ->
                        scope.launch { if (store.saveWaterProfile(profile).await()) back() }
                    }
                },
                onDelete = { scope.launch { if (store.deleteWaterProfile(id).await()) back() } },
                errorMessage = state.error,
                onDismissError = dismiss,
                onBack = back,
            )
        }
    }

    composable(Routes.WATER_SEARCH) {
        val back: () -> Unit = { navController.close(Routes.WATER_SEARCH) }
        val search = viewModel { WaterSearchViewModel(services.water) }
        val state by search.state.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        WaterSearchScreen(
            state = state,
            onSearch = { search.search(it) },
            onSelect = search::select,
            onSave = { profile -> scope.launch { if (store.saveWaterProfile(profile).await()) back() } },
            onClosePreview = search::closePreview,
            onBack = back,
        )
    }

    composable(Routes.BACKUP) {
        BackupScreen(
            viewModel = viewModel { BackupViewModel(services.backups, services.onRestored) },
            onBack = { navController.close(Routes.BACKUP) },
        )
    }

    composable(Routes.PROGRESS) {
        val back = { navController.close(Routes.PROGRESS) }
        val recipeState by recipes.state.collectAsStateWithLifecycle()
        BrewingGate(store, back) { brewing ->
            val today = remember { LocalDate.now() }
            val ready = recipeState as? RecipesState.Ready
            if (ready == null) {
                ScreenScaffold(stringResource(R.string.progress_title), back) { LoadingContent() }
            } else {
                val report = Progression.report(
                    Progression.stats(ready.recipes, brewing.data), brewing.data.progress.badges, today,
                )
                ProgressScreen(report, brewing.data, today, onProgress = { store.updateProgress(it) }, onBack = back)
            }
        }
    }

    composable(
        Routes.EXCHANGE,
        arguments = listOf(
            navArgument("recipe") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) { entry ->
        val preselected = entry.arguments?.getString("recipe")
        val recipeState by recipes.state.collectAsStateWithLifecycle()
        ExchangeScreen(
            viewModel = viewModel { ExchangeViewModel(services.exchanges, services.onRestored, preselected) },
            recipes = (recipeState as? RecipesState.Ready)?.recipes.orEmpty(),
            onBack = { navController.popBackStack(Routes.EXCHANGE, inclusive = true) },
        )
    }
}
