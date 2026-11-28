package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.progress.Progression
import dev.thotaupiqueur.brewos.recipes.RecipeStore
import dev.thotaupiqueur.brewos.recipes.RecipesState
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/**
 * Records the first date of each badge as soon as the stored data earns it, whether or not the
 * progress screen is open. It only reads the stores and writes the progress document.
 */
class ProgressRecorder(
    recipes: RecipeStore,
    private val brewing: BrewingStore,
    scope: CoroutineScope,
    private val today: () -> LocalDate = LocalDate::now,
    /** Called once the new records are stored, for the level-up sound. */
    private val onEarned: () -> Unit = {},
) {
    private val job: Job = scope.launch {
        combine(recipes.state, brewing.state) { recipeState, brewingState ->
            val ready = recipeState as? RecipesState.Ready ?: return@combine null
            val data = (brewingState as? BrewingState.Ready)?.data ?: return@combine null
            Progression.report(Progression.stats(ready.recipes, data), data.progress.badges, today())
                .takeIf { it.newlyEarned.isNotEmpty() }
        }.filterNotNull().distinctUntilChanged().collect { report ->
            // The latest stored progress is read again: only the missing records are added.
            val stored = brewing.updateProgress { progress ->
                val known = progress.badges.map { it.badge }.toSet()
                progress.copy(badges = progress.badges + report.records.filter { it.badge !in known })
            }.await()
            if (stored) onEarned()
        }
    }

    fun stop() = job.cancel()
}
