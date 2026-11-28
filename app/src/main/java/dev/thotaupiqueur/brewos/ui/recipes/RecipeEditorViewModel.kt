package dev.thotaupiqueur.brewos.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thotaupiqueur.brewos.domain.recipe.IngredientKind
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorState(
    val draft: RecipeDraft,
    val isNew: Boolean,
    val errors: Map<Any, String> = emptyMap(),
    val hasChanges: Boolean = false,
    val canSave: Boolean = false,
    val saveFailed: Boolean = false,
    /** Set once the recipe is stored: the editor can close. */
    val savedId: String? = null,
    /** The ingredient line being edited, if any. */
    val ingredient: IngredientDraft? = null,
)

/**
 * Creates ([original] null) or edits a recipe. The draft survives a configuration change, not the
 * death of the process.
 */
class RecipeEditorViewModel(
    private val store: RecipeStore,
    original: Recipe?,
    now: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ViewModel() {

    private val isNew = original == null
    private val base: Recipe = original ?: Recipe(id = newId(), name = "", createdAt = now())
    private val initialDraft = RecipeDraft.of(base)
    private var saving = false

    private val mutableState = MutableStateFlow(evaluate(EditorState(initialDraft, isNew)))
    val state: StateFlow<EditorState> = mutableState.asStateFlow()

    fun edit(change: (RecipeDraft) -> RecipeDraft) {
        mutableState.update { evaluate(it.copy(draft = change(it.draft))) }
    }

    /** Opens the line [lineId], or a new line when it is null. */
    /** Edits the line [lineId], or starts a new one of [kind]. */
    fun startIngredient(lineId: String?, kind: IngredientKind = IngredientKind.MALT) {
        mutableState.update { state ->
            val line = state.draft.ingredients.find { it.id == lineId }
            state.copy(ingredient = line?.let(IngredientDraft::of) ?: IngredientDraft.new(newId(), kind))
        }
    }

    fun editIngredient(change: (IngredientDraft) -> IngredientDraft) {
        mutableState.update { it.copy(ingredient = it.ingredient?.let(change)) }
    }

    /** Does nothing while the line is invalid. */
    fun confirmIngredient() {
        val line = mutableState.value.ingredient?.toIngredient() ?: return
        edit { draft ->
            val replaced = draft.ingredients.map { if (it.id == line.id) line else it }
            draft.copy(ingredients = if (line in replaced) replaced else replaced + line)
        }
        cancelIngredient()
    }

    fun cancelIngredient() {
        mutableState.update { it.copy(ingredient = null) }
    }

    fun removeIngredient(lineId: String) {
        edit { draft -> draft.copy(ingredients = draft.ingredients.filterNot { it.id == lineId }) }
    }

    fun dismissSaveError() {
        mutableState.update { it.copy(saveFailed = false) }
    }

    fun save() {
        if (!mutableState.value.canSave) return
        val recipe = mutableState.value.draft.toRecipe(base) ?: return
        saving = true
        mutableState.update { evaluate(it.copy(saveFailed = false)) }
        viewModelScope.launch {
            val stored = store.save(recipe).await()
            saving = false
            mutableState.update {
                evaluate(it.copy(saveFailed = !stored, savedId = recipe.id.takeIf { stored }))
            }
        }
    }

    private fun evaluate(state: EditorState): EditorState {
        val errors = state.draft.errors()
        val hasChanges = state.draft != initialDraft
        val differs = isNew || state.draft.toRecipe(base) != base
        return state.copy(
            errors = errors,
            hasChanges = hasChanges,
            canSave = errors.isEmpty() && differs && !saving && state.savedId == null,
        )
    }
}
