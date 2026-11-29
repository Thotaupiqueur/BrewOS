package dev.thotaupiqueur.brewos.share

import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeMerger
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ImportPlan
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.time.Instant
import java.util.UUID
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A recipe of a received file, as it will be added. [isCopy]: its identifier is already used. */
data class IncomingRecipe(val recipe: Recipe, val isCopy: Boolean)

/** What a received file holds besides recipes. None of it is imported from here. */
data class IgnoredContent(
    val equipment: Int = 0,
    val waters: Int = 0,
    val sessions: Int = 0,
    val profile: Boolean = false,
) {
    val isEmpty: Boolean get() = equipment == 0 && waters == 0 && sessions == 0 && !profile
}

sealed interface SharedImportState {
    data object Idle : SharedImportState

    data object Reading : SharedImportState

    /** The file is read and nothing is stored yet. */
    data class Preview(
        val recipes: List<IncomingRecipe>,
        val ignored: IgnoredContent,
        val plan: ImportPlan,
        val isAdding: Boolean = false,
    ) : SharedImportState

    /** [recipeId] is set when exactly one recipe was added. */
    data class Done(val added: Int, val recipeId: String?) : SharedImportState

    /** [message] is in French and shown to the user. Nothing was added. */
    data class Failed(val message: String) : SharedImportState
}

private const val UNSUPPORTED = "BrewOS ne peut pas ouvrir cet élément. Partagez ou ouvrez un fichier de recette BrewOS (.json)."
private const val UNREADABLE = "Le fichier n'a pas pu être lu : rien n'a été importé."
private const val NO_RECIPE = "Ce fichier ne contient aucune recette."
private const val NO_RECIPE_BUT_DATA = "Ce fichier ne contient aucune recette. Pour ses autres données, " +
    "utilisez Réglages puis « Échanger des fichiers »."
private const val UNDISPLAYABLE = "Ce fichier contient des valeurs que BrewOS ne peut pas afficher : rien n'a été importé."
private const val IMPORT_FAILED = "L'import a échoué : rien n'a été ajouté."

/**
 * A recipe file received from another application: it is read, previewed, and added only once the
 * user confirms. Only its recipes are added, next to the stored ones (A-045). The state outlives
 * the screens.
 */
class SharedImportStore(
    private val repository: ExchangeRepository,
    private val scope: CoroutineScope,
    /** Makes the screens read the added recipes; returns once they are read. */
    private val onImported: suspend () -> Unit,
    /** False when a screen could not show one of these recipes. */
    private val canDisplay: suspend (List<Recipe>) -> Boolean,
    private val work: CoroutineContext = Dispatchers.Default,
    private val now: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val onError: (Exception) -> Unit = {},
) {
    private val mutableState = MutableStateFlow<SharedImportState>(SharedImportState.Idle)
    val state: StateFlow<SharedImportState> = mutableState.asStateFlow()

    private var reading: Job? = null

    private val isAdding: Boolean
        get() = (mutableState.value as? SharedImportState.Preview)?.isAdding == true

    /** Reads a received file, without storing anything. A newer file replaces the one on screen. */
    fun open(read: suspend () -> String) {
        if (isAdding) return
        reading?.cancel()
        mutableState.value = SharedImportState.Reading
        reading = scope.launch {
            mutableState.value = try {
                preview(read())
            } catch (error: ExchangeException) {
                SharedImportState.Failed(error.message ?: UNREADABLE)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // The file comes from another application: any failure of its provider ends here.
                onError(error)
                SharedImportState.Failed(UNREADABLE)
            }
        }
    }

    /** Something was shared that is not a readable file. */
    fun reject() {
        if (isAdding) return
        reading?.cancel()
        mutableState.value = SharedImportState.Failed(UNSUPPORTED)
    }

    /** Adds the previewed recipes. */
    fun confirm() {
        val preview = mutableState.value as? SharedImportState.Preview ?: return
        if (preview.isAdding) return
        mutableState.value = preview.copy(isAdding = true)
        scope.launch {
            try {
                repository.import(preview.plan)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                onError(error)
                mutableState.value = SharedImportState.Failed(IMPORT_FAILED)
                return@launch
            }
            onImported()
            val added = preview.plan.recipes
            mutableState.value = SharedImportState.Done(added.size, added.singleOrNull()?.id)
        }
    }

    /** Leaves the import. It cannot interrupt an addition in progress. */
    fun dismiss() {
        if (isAdding) return
        reading?.cancel()
        mutableState.value = SharedImportState.Idle
    }

    private suspend fun preview(text: String): SharedImportState {
        val data = withContext(work) { repository.read(text) }
        val ignored = IgnoredContent(
            data.equipment.size, data.waterProfiles.size, data.sessions.size, data.profile != null,
        )
        if (data.recipes.isEmpty()) {
            return SharedImportState.Failed(if (ignored.isEmpty) NO_RECIPE else NO_RECIPE_BUT_DATA)
        }
        val recipesOnly = ExchangeData(data.createdAt, setOf(ExchangeModule.RECIPES), recipes = data.recipes)
        val merged = ExchangeMerger.plan(recipesOnly, repository.existingIds(), newId, now())
        // A favourite mark is personal: the one of the sender is not kept.
        val recipes = merged.recipes.map { it.copy(isFavorite = false) }
        if (!canDisplay(recipes)) return SharedImportState.Failed(UNDISPLAYABLE)
        return SharedImportState.Preview(
            // The plan keeps the order of the file: a new identifier marks a copy.
            recipes = data.recipes.zip(recipes) { sent, added -> IncomingRecipe(added, added.id != sent.id) },
            ignored = ignored,
            plan = merged.copy(recipes = recipes),
        )
    }
}
