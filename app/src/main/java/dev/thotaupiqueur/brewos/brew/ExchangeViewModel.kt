package dev.thotaupiqueur.brewos.brew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeMerger
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.exchange.ImportPlan
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A file read and planned, waiting for the confirmation. */
data class PendingImport(val data: ExchangeData, val plan: ImportPlan, val includeProfile: Boolean) {
    val offersProfile: Boolean get() = data.profile != null
}

data class ExchangeState(
    val modules: Set<ExchangeModule> = setOf(ExchangeModule.RECIPES),
    /** Recipes to export; null means every recipe, including ones created later. */
    val recipeIds: Set<String>? = null,
    val pending: PendingImport? = null,
    val busy: Boolean = false,
    val message: String? = null,
) {
    val canExport: Boolean get() = modules.isNotEmpty() && recipeIds?.isEmpty() != true
}

class ExchangeViewModel(
    private val repository: ExchangeRepository,
    /** Makes the screens read the added data. */
    private val onImported: () -> Unit,
    /** A recipe opened from its sheet: only it is exported, unless the choice changes. */
    preselectedRecipe: String? = null,
    private val now: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    scope: CoroutineScope? = null,
) : ViewModel() {
    private val workScope = scope ?: viewModelScope
    private val mutableState = MutableStateFlow(ExchangeState(recipeIds = preselectedRecipe?.let(::setOf)))
    val state: StateFlow<ExchangeState> = mutableState.asStateFlow()

    fun toggleModule(module: ExchangeModule) = mutableState.update {
        it.copy(modules = if (module in it.modules) it.modules - module else it.modules + module, message = null)
    }

    /** Choosing back every recipe of [all] means "all recipes". */
    fun toggleRecipe(id: String, all: List<String>) = mutableState.update { state ->
        val current = state.recipeIds ?: all.toSet()
        val changed = if (id in current) current - id else current + id
        state.copy(recipeIds = changed.takeUnless { it.containsAll(all) }, message = null)
    }

    fun selectAllRecipes() = mutableState.update { it.copy(recipeIds = null) }

    fun fileName(): String {
        val day = now().atZone(ZoneId.systemDefault()).toLocalDate()
        val what = if (state.value.modules == setOf(ExchangeModule.RECIPES)) "recettes" else "donnees"
        return "brewos-$what-$day.json"
    }

    /** The file text, or null when nothing is chosen or it could not be produced. */
    suspend fun export(): String? {
        val current = state.value
        if (!current.canExport) return null
        val recipes = current.recipeIds.takeIf { ExchangeModule.RECIPES in current.modules }
        return try {
            repository.export(ExportRequest(current.modules, recipes), now())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            report("Le fichier n'a pas pu être préparé.")
            null
        }
    }

    /** Reads a file and plans the import, without changing anything. */
    fun prepare(text: String) {
        mutableState.update { it.copy(busy = true, pending = null, message = null) }
        workScope.launch {
            try {
                val data = repository.read(text)
                mutableState.update { it.copy(busy = false, pending = plan(data, includeProfile = false)) }
            } catch (error: ExchangeException) {
                report(error.message ?: "Fichier illisible.")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                report("Le fichier n'a pas pu être lu.")
            }
        }
    }

    fun setIncludeProfile(include: Boolean) {
        val pending = state.value.pending ?: return
        workScope.launch {
            val replanned = plan(pending.data, include)
            mutableState.update { it.copy(pending = replanned) }
        }
    }

    fun cancelImport() = mutableState.update { it.copy(pending = null) }

    fun confirmImport() {
        val pending = state.value.pending ?: return
        mutableState.update { it.copy(busy = true, pending = null, message = null) }
        workScope.launch {
            try {
                repository.import(pending.plan)
                onImported()
                report(summary(pending.plan))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                report("L'import a échoué : rien n'a été ajouté.")
            }
        }
    }

    fun report(message: String) = mutableState.update { it.copy(busy = false, message = message) }

    private suspend fun plan(data: ExchangeData, includeProfile: Boolean) = PendingImport(
        data,
        ExchangeMerger.plan(data, repository.existingIds(), newId, now(), includeProfile),
        includeProfile,
    )

    private fun summary(plan: ImportPlan): String {
        val counts = plan.counts
        val added = "Ajouté : ${counts.recipes} recette(s), ${counts.equipment} matériel(s), " +
            "${counts.waterProfiles} eau(x), ${counts.sessions} brassin(s)."
        val profile = if (counts.profile) " Profil remplacé." else ""
        val copies = if (plan.copies > 0) " ${plan.copies} copie(s) à cause d'identifiants déjà utilisés." else ""
        return added + profile + copies
    }
}
