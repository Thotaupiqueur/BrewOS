package dev.thotaupiqueur.brewos

import android.app.Application
import android.content.Context
import android.util.Log
import dev.thotaupiqueur.brewos.brew.BrewingServices
import dev.thotaupiqueur.brewos.brew.BrewingStore
import dev.thotaupiqueur.brewos.brew.ProgressRecorder
import dev.thotaupiqueur.brewos.catalog.CatalogStore
import dev.thotaupiqueur.brewos.data.BrewOsStorage
import dev.thotaupiqueur.brewos.data.catalog.OfflineFirstCatalogRepository
import dev.thotaupiqueur.brewos.data.water.HubEauWaterQualitySource
import dev.thotaupiqueur.brewos.profile.ProfileStore
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.share.sharedImportStore
import dev.thotaupiqueur.brewos.sound.SoundEffect
import dev.thotaupiqueur.brewos.sound.SoundEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency assembly: the only place that chooses the concrete implementations. */
class AppContainer(context: Context) {
    private val storage = BrewOsStorage(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val profileStore = ProfileStore(storage.userProfiles, scope) { error ->
        Log.e("BrewOS", "Profile storage failed", error)
    }

    val recipeStore = RecipeStore(storage.recipes, scope, onError = { Log.e("BrewOS", "Recipe storage failed", it) })

    val catalogStore = CatalogStore(OfflineFirstCatalogRepository.create(context), scope) { error ->
        Log.e("BrewOS", "Catalogue failed", error)
    }

    private val brewingStore = BrewingStore(storage.brewing, scope) { error ->
        Log.e("BrewOS", "Brewing storage failed", error)
    }

    val sounds = SoundEffects(context)

    /** Records the first date of each badge while the application runs; a new badge is a level up. */
    @Suppress("unused")
    private val progressRecorder = ProgressRecorder(recipeStore, brewingStore, scope) {
        sounds.play(SoundEffect.LEVEL_UP)
    }

    val brewing = BrewingServices(brewingStore, HubEauWaterQualitySource(), storage.backups, storage.exchanges) {
        profileStore.reload()
        recipeStore.reload()
        brewingStore.reload()
    }

    val sharedImport = sharedImportStore(storage.exchanges, profileStore, recipeStore, catalogStore, brewingStore, scope) {
        Log.e("BrewOS", "Shared file failed", it)
    }
}

class BrewOsApplication : Application() {
    val container by lazy { AppContainer(this) }
}
