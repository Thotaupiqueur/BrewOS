package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.brew.BrewRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface BrewingState {
    data object Loading : BrewingState

    /** The stored data could not be read. Nothing can be written while it is so. */
    data object LoadFailed : BrewingState

    data class Ready(val data: BrewingData, val saveFailed: Boolean = false) : BrewingState
}

/**
 * Shared state of equipment, water, calculation settings and brews. A change is stored before it is
 * published. Reads and writes run one at a time in [scope], which outlives the screens.
 */
class BrewingStore(
    private val repository: BrewRepository,
    private val scope: CoroutineScope,
    private val onError: (Exception) -> Unit = {},
) {
    private val mutableState = MutableStateFlow<BrewingState>(BrewingState.Loading)
    val state: StateFlow<BrewingState> = mutableState.asStateFlow()

    private val mutex = Mutex()

    init {
        load()
    }

    /** Loads the data, or retries after a failure. Does nothing once it is loaded. */
    fun load(): Job = scope.launch {
        mutex.withLock {
            if (mutableState.value is BrewingState.Ready) return@withLock
            mutableState.value = BrewingState.Loading
            read()
        }
    }

    /** Reads the storage again, after a restore. */
    fun reload(): Job = scope.launch { mutex.withLock { read() } }

    fun saveEquipment(equipment: EquipmentProfile) = write { repository.saveEquipment(equipment) }

    fun deleteEquipment(id: String) = write { repository.deleteEquipment(id) }

    fun saveWaterProfile(profile: WaterProfile) = write { repository.saveWaterProfile(profile) }

    fun deleteWaterProfile(id: String) = write { repository.deleteWaterProfile(id) }

    fun saveSettings(settings: RecipeBrewSettings) = write { repository.saveRecipeSettings(settings) }

    fun saveSession(session: BrewSession) = write { repository.saveSession(session) }

    /** Applies [change] to the latest stored brew, so that two quick actions do not overwrite each other. */
    fun updateSession(id: String, change: (BrewSession) -> BrewSession) = write { data ->
        val session = checkNotNull(data.sessions.find { it.id == id }) { "Unknown brew: $id" }
        repository.saveSession(change(session))
    }

    fun deleteSession(id: String) = write { repository.deleteSession(id) }

    /** Applies [change] to the latest stored progress. */
    fun updateProgress(change: (BrewerProgress) -> BrewerProgress) = write { data ->
        val changed = change(data.progress)
        if (changed != data.progress) repository.saveProgress(changed)
    }

    fun dismissError() {
        mutableState.update { if (it is BrewingState.Ready) it.copy(saveFailed = false) else it }
    }

    private fun write(change: suspend (BrewingData) -> Unit): Deferred<Boolean> = scope.async {
        mutex.withLock {
            val current = mutableState.value as? BrewingState.Ready ?: return@withLock false
            try {
                change(current.data)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error)
                mutableState.value = current.copy(saveFailed = true)
                return@withLock false
            }
            read()
            true
        }
    }

    private suspend fun read() {
        mutableState.value = try {
            BrewingState.Ready(repository.load())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            onError(error)
            BrewingState.LoadFailed
        }
    }
}
