package dev.thotaupiqueur.brewos.recipes

import dev.thotaupiqueur.brewos.domain.recipe.BuiltInRecipes
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeRepository
import java.time.Instant
import java.util.UUID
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

enum class RecipeError { SAVE, DELETE, SEED }

sealed interface RecipesState {
    data object Loading : RecipesState

    /** The stored recipes could not be read. Nothing can be written while it is so. */
    data object LoadFailed : RecipesState

    data class Ready(val recipes: List<Recipe>, val error: RecipeError? = null) : RecipesState
}

/**
 * Shared state of the recipes. A change is stored before it is published. Reads and writes run one
 * at a time in [scope], which outlives the screens.
 */
class RecipeStore(
    private val repository: RecipeRepository,
    private val scope: CoroutineScope,
    private val now: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val onError: (Exception) -> Unit = {},
) {
    private val mutableState = MutableStateFlow<RecipesState>(RecipesState.Loading)
    val state: StateFlow<RecipesState> = mutableState.asStateFlow()

    private val mutex = Mutex()

    init {
        load()
    }

    /** Loads the recipes, or retries after a failure. Does nothing once they are loaded. */
    fun load(): Job = scope.launch {
        mutex.withLock {
            if (mutableState.value is RecipesState.Ready) return@withLock
            mutableState.value = RecipesState.Loading
            var error: RecipeError? = null
            guarded({ error = RecipeError.SEED }) {
                repository.seedOnce(BuiltInRecipes.YUZU_HAZE_SEED_KEY, BuiltInRecipes.yuzuHaze(now()))
            }
            publish(error)
        }
    }

    /** Reads the recipes again after a restore, without adding any built-in recipe. */
    fun reload(): Job = scope.launch { mutex.withLock { publish(error = null) } }

    /**
     * Creates or updates a recipe and stamps its modification date. The favourite mark of the stored
     * recipe is kept: it has its own action.
     */
    fun save(recipe: Recipe): Deferred<Boolean> = write(RecipeError.SAVE) { recipes ->
        val stored = recipes.find { it.id == recipe.id }
        repository.save(recipe.copy(updatedAt = now(), isFavorite = stored?.isFavorite ?: recipe.isFavorite))
    }

    fun delete(id: String): Deferred<Boolean> = write(RecipeError.DELETE) { repository.delete(id) }

    /** A favourite mark is not a modification of the recipe: its date is kept. */
    fun toggleFavorite(id: String): Deferred<Boolean> = write(RecipeError.SAVE) { recipes ->
        recipes.find { it.id == id }?.let { repository.save(it.copy(isFavorite = !it.isFavorite)) }
    }

    /** The identifier of the copy, or null if it could not be stored. */
    fun duplicate(id: String): Deferred<String?> = scope.async {
        var copyId: String? = null
        val stored = write(RecipeError.SAVE) { recipes ->
            val original = checkNotNull(recipes.find { it.id == id }) { "Unknown recipe: $id" }
            val copy = original.duplicated(now(), newId)
            repository.save(copy)
            copyId = copy.id
        }.await()
        copyId.takeIf { stored }
    }

    fun dismissError() {
        mutableState.update { if (it is RecipesState.Ready) it.copy(error = null) else it }
    }

    private fun write(failure: RecipeError, change: suspend (List<Recipe>) -> Unit): Deferred<Boolean> =
        scope.async {
            mutex.withLock {
                val current = mutableState.value as? RecipesState.Ready ?: return@withLock false
                val stored = guarded({ mutableState.value = current.copy(error = failure) }) {
                    change(current.recipes)
                }
                if (stored) publish(error = null)
                stored
            }
        }

    private suspend fun publish(error: RecipeError?) {
        guarded({ mutableState.value = RecipesState.LoadFailed }) {
            mutableState.value = RecipesState.Ready(repository.recipes(), error)
        }
    }

    private suspend fun guarded(onFailure: () -> Unit, block: suspend () -> Unit): Boolean = try {
        block()
        true
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        onError(error)
        onFailure()
        false
    }
}
