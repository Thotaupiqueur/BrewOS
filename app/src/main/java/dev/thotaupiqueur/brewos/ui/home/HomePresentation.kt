package dev.thotaupiqueur.brewos.ui.home

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStatus
import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The next useful thing to do on a brew, read from what is stored. BrewOS never decides for the brewer. */
sealed interface NextAction {
    /** The first step not yet done. */
    data class Step(val title: String) : NextAction

    /** A step whose timer runs. */
    data class Timer(val title: String) : NextAction

    /** Every step of the brew day is done; moving on stays the brewer's choice. */
    data object StepsDone : NextAction

    data object NoSteps : NextAction

    data object FirstReading : NextAction

    data class LastReading(val at: Instant) : NextAction

    data class ConditioningSince(val at: Instant) : NextAction

    data object ConditioningMissing : NextAction

    data object Finished : NextAction
}

/** Brews not marked as finished, the most recently touched first. */
fun activeSessions(sessions: List<BrewSession>): List<BrewSession> =
    sessions.filter { it.status != BrewStatus.DONE }.sortedByDescending { it.updatedAt }

/**
 * Share of the brew behind the brewer, for the glass that fills: the brew day counts for a third,
 * shared between its steps; fermentation and conditioning each start a new third; a finished brew
 * is a full glass. It shows stages passed, never a quantity of beer nor how long is left.
 */
fun sessionFill(session: BrewSession): Float = when (session.status) {
    BrewStatus.BREWING -> {
        val total = session.steps.size
        if (total == 0) 0f else session.steps.count { it.completedAt != null } / total.toFloat() / 3f
    }
    BrewStatus.FERMENTING -> 1f / 3f
    BrewStatus.CONDITIONING -> 2f / 3f
    BrewStatus.DONE -> 1f
}

fun nextAction(session: BrewSession): NextAction = when (session.status) {
    BrewStatus.BREWING -> {
        val running = session.steps.firstOrNull {
            it.startedAt != null && it.completedAt == null && it.plannedMinutes != null
        }
        val pending = session.steps.firstOrNull { it.completedAt == null }
        when {
            session.steps.isEmpty() -> NextAction.NoSteps
            running != null -> NextAction.Timer(running.title)
            pending != null -> NextAction.Step(pending.title)
            else -> NextAction.StepsDone
        }
    }
    BrewStatus.FERMENTING -> session.fermentation.maxByOrNull { it.recordedAt }
        ?.let { NextAction.LastReading(it.recordedAt) }
        ?: NextAction.FirstReading
    BrewStatus.CONDITIONING -> session.conditioning
        ?.let { NextAction.ConditioningSince(it.startedAt) }
        ?: NextAction.ConditioningMissing
    BrewStatus.DONE -> NextAction.Finished
}

/** The recipe last modified, other than [excluding]: the one the brewer is working on. */
fun recipeOnTheBench(recipes: List<Recipe>, excluding: String? = null): Recipe? =
    recipes.filter { it.id != excluding }.maxByOrNull { it.updatedAt }

enum class ActivityKind { BREW_STARTED, FERMENTATION_READING, CONDITIONING, RECIPE_CREATED, RECIPE_UPDATED, BADGE }

/** One stored event. [subject] is a recipe name, or empty for a badge. */
data class ActivityItem(val kind: ActivityKind, val subject: String, val at: Instant, val badge: Badge? = null)

/**
 * The latest events found in the stored data; nothing is logged for this list. A built-in recipe
 * never modified is not an activity of the brewer. Badges come with their first date (a day, set to
 * its start in [zone]) and only while they are held.
 */
fun recentActivity(
    recipes: List<Recipe>,
    sessions: List<BrewSession>,
    heldBadges: List<Pair<Badge, LocalDate>>,
    zone: ZoneId,
    limit: Int = 5,
): List<ActivityItem> {
    val items = mutableListOf<ActivityItem>()
    recipes.forEach { recipe ->
        when {
            recipe.updatedAt != recipe.createdAt ->
                items += ActivityItem(ActivityKind.RECIPE_UPDATED, recipe.name, recipe.updatedAt)
            !recipe.isBuiltIn -> items += ActivityItem(ActivityKind.RECIPE_CREATED, recipe.name, recipe.createdAt)
        }
    }
    sessions.forEach { session ->
        val name = session.recipe.name
        items += ActivityItem(ActivityKind.BREW_STARTED, name, session.startedAt)
        session.fermentation.forEach { items += ActivityItem(ActivityKind.FERMENTATION_READING, name, it.recordedAt) }
        session.conditioning?.let { items += ActivityItem(ActivityKind.CONDITIONING, name, it.startedAt) }
    }
    heldBadges.forEach { (badge, day) ->
        items += ActivityItem(ActivityKind.BADGE, "", day.atStartOfDay(zone).toInstant(), badge)
    }
    return items.sortedByDescending { it.at }.take(limit)
}
