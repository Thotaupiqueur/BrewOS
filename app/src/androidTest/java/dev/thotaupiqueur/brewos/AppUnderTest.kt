package dev.thotaupiqueur.brewos

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.data.catalog.BundledCatalogRepository
import dev.thotaupiqueur.brewos.data.catalog.OfflineFirstCatalogRepository
import dev.thotaupiqueur.brewos.data.catalog.SupplementedCatalogRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.water.WaterImport
import dev.thotaupiqueur.brewos.domain.water.WaterQualitySource
import dev.thotaupiqueur.brewos.domain.water.WaterSector
import dev.thotaupiqueur.brewos.domain.water.WaterSourceException
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.share.SharedImportStore
import dev.thotaupiqueur.brewos.share.sharedImportStore
import dev.thotaupiqueur.brewos.ui.BrewOsApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException
import java.net.URI
import java.time.Instant
import java.time.LocalDate

/**
 * The real screens, storage and bundled catalogue, in a database and a folder of their own. Only the
 * network is replaced.
 */
class AppUnderTest(
    private val composeRule: ComposeContentTestRule,
    name: String,
    /** Starts on the first launch setup. Otherwise the setup is already done. */
    private val firstLaunch: Boolean = false,
    private val water: WaterQualitySource = UnavailableWater,
) {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = "$name.db"
    private val catalogDirectory = File(context.cacheDir, "$name-catalog")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var storage: BrewOsStorage
    private lateinit var sharedImport: SharedImportStore

    val requests = mutableListOf<URI>()

    /**
     * Starts on the home screen; with [onRecipes], goes on to the recipe list, where most flows
     * begin.
     */
    fun start(onRecipes: Boolean = true) {
        context.deleteDatabase(database)
        catalogDirectory.deleteRecursively()
        storage = BrewOsStorage(context, database)
        val catalog = SupplementedCatalogRepository(
            base = OfflineFirstCatalogRepository(
                bundled = BundledCatalogRepository.fromAssets(context.assets),
                directory = catalogDirectory,
                fetch = {
                    requests += it
                    throw IOException("réseau coupé pour le test")
                },
            ),
            supplement = BundledCatalogRepository.fromAssets(
                context.assets, BundledCatalogRepository.OPEN_HOPS_ASSET_PATH,
            ),
        )
        if (!firstLaunch) {
            runBlocking {
                storage.userProfiles.save(storage.userProfiles.loadOrCreate().copy(setupPending = false))
            }
        }
        val profileStore = ProfileStore(storage.userProfiles, scope)
        val recipeStore = RecipeStore(storage.recipes, scope)
        val catalogStore = CatalogStore(catalog, scope)
        val brewingStore = BrewingStore(storage.brewing, scope)
        val brewing = BrewingServices(brewingStore, water, storage.backups, storage.exchanges) {
            profileStore.reload()
            recipeStore.reload()
            brewingStore.reload()
        }
        sharedImport = sharedImportStore(
            storage.exchanges, profileStore, recipeStore, catalogStore, brewingStore, scope,
        )
        composeRule.setContent { BrewOsApp(profileStore, recipeStore, catalogStore, brewing, sharedImport) }
        waitForText(if (firstLaunch) "Préparez votre profil de brassage" else "Yuzu Haze")
        if (!firstLaunch && onRecipes) openTab("Recettes")
    }

    /** Taps a tab of the bottom bar. */
    fun openTab(label: String) {
        composeRule.onNode(hasText(label) and isSelectable()).performClick()
        composeRule.waitForIdle()
    }

    fun stop() {
        scope.cancel()
        storage.close()
        context.deleteDatabase(database)
        catalogDirectory.deleteRecursively()
    }

    /** The exchange file of every stored recipe. */
    fun exportRecipes(): String = runBlocking {
        storage.exchanges.export(ExportRequest(setOf(ExchangeModule.RECIPES)), Instant.now())
    }

    /** Receives a file, as when another application opens or shares it. */
    fun receive(text: String) = composeRule.runOnIdle { sharedImport.open { text } }

    fun storedProfile() = runBlocking { storage.userProfiles.loadOrCreate() }

    fun storedBrewing() = runBlocking { storage.brewing.load() }

    fun storedRecipes() = runBlocking { storage.recipes.recipes() }

    fun waitForText(text: String, substring: Boolean = false) = composeRule.waitUntil(TIMEOUT_MILLIS) {
        composeRule.onAllNodes(hasText(text, substring = substring)).fetchSemanticsNodes().isNotEmpty()
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}

private object UnavailableWater : WaterQualitySource {
    override fun searchSectors(query: String): List<WaterSector> =
        throw WaterSourceException("réseau coupé pour le test")

    override fun fetchProfile(sector: WaterSector, consultedOn: LocalDate, id: String): WaterImport =
        throw WaterSourceException("réseau coupé pour le test")
}
