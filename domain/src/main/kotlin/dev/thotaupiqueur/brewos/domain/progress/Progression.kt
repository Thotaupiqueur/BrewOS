package dev.thotaupiqueur.brewos.domain.progress

import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import java.time.LocalDate

/** What the badges count, always read from the stored data. */
enum class BadgeStat {
    /** Recipes created, copied or imported by the brewer: built-in recipes do not count. */
    OWN_RECIPES,
    SESSIONS,
    /** Brew sessions with a conditioning entered. */
    PACKAGED_SESSIONS,
    EQUIPMENT,
    /** Water profiles imported from Hub'Eau. */
    IMPORTED_WATERS,
    FERMENTATION_READINGS,
    MEASUREMENTS,
}

/**
 * The badges. Their names are stored with the date they were first obtained: renaming one needs a
 * migration. Targets are game rules, not brewing values.
 */
enum class Badge(val stat: BadgeStat, val target: Int) {
    FIRST_RECIPE(BadgeStat.OWN_RECIPES, 1),
    FIVE_RECIPES(BadgeStat.OWN_RECIPES, 5),
    FIRST_BREW(BadgeStat.SESSIONS, 1),
    FIVE_BREWS(BadgeStat.SESSIONS, 5),
    FIRST_PACKAGING(BadgeStat.PACKAGED_SESSIONS, 1),
    EQUIPMENT_SET(BadgeStat.EQUIPMENT, 1),
    WATER_IMPORTED(BadgeStat.IMPORTED_WATERS, 1),
    FERMENTATION_LOG(BadgeStat.FERMENTATION_READINGS, 10),
    CAREFUL_MEASURER(BadgeStat.MEASUREMENTS, 10),
}

data class BadgeRecord(val badge: Badge, val obtainedOn: LocalDate)

/** What the brewer chose, and the first date of each badge. */
data class BrewerProgress(
    val defaultEquipmentId: String? = null,
    val defaultWaterId: String? = null,
    val badges: List<BadgeRecord> = emptyList(),
)

data class BadgeStatus(
    val badge: Badge,
    /** Progress towards the target, never above it. */
    val current: Int,
    val earned: Boolean,
    /** Date the badge was first obtained; null while it is not held. */
    val obtainedOn: LocalDate?,
)

data class ProgressReport(
    val statuses: List<BadgeStatus>,
    val level: Int,
    /** Held now and never recorded before: shown as new. */
    val newlyEarned: List<Badge>,
    /** Every first date to keep, the new ones added. */
    val records: List<BadgeRecord>,
)

/**
 * Badges follow the current data (A-046): deleting the last recipe removes its badge. The first date
 * a badge was obtained is kept and shown again if it comes back.
 */
object Progression {
    fun stats(recipes: List<Recipe>, brewing: BrewingData): Map<BadgeStat, Int> = mapOf(
        BadgeStat.OWN_RECIPES to recipes.count { !it.isBuiltIn },
        BadgeStat.SESSIONS to brewing.sessions.size,
        BadgeStat.PACKAGED_SESSIONS to brewing.sessions.count { it.conditioning != null },
        BadgeStat.EQUIPMENT to brewing.equipment.size,
        BadgeStat.IMPORTED_WATERS to brewing.waterProfiles.count { it.importRecord != null },
        BadgeStat.FERMENTATION_READINGS to brewing.sessions.sumOf { it.fermentation.size },
        BadgeStat.MEASUREMENTS to brewing.sessions.sumOf { it.measurements.size },
    )

    fun report(stats: Map<BadgeStat, Int>, stored: List<BadgeRecord>, today: LocalDate): ProgressReport {
        val known = stored.associateBy { it.badge }
        val statuses = Badge.entries.map { badge ->
            val value = stats[badge.stat] ?: 0
            val earned = value >= badge.target
            BadgeStatus(
                badge = badge,
                current = value.coerceAtMost(badge.target),
                earned = earned,
                obtainedOn = if (earned) known[badge]?.obtainedOn ?: today else null,
            )
        }
        val newlyEarned = statuses.filter { it.earned && it.badge !in known }.map { it.badge }
        return ProgressReport(
            statuses = statuses,
            level = 1 + statuses.count { it.earned },
            newlyEarned = newlyEarned,
            records = stored + newlyEarned.map { BadgeRecord(it, today) },
        )
    }
}

/**
 * The settings of a recipe: the stored ones, or for a recipe never set, the brewer's default
 * equipment and water when they still exist. Nothing else is filled in.
 */
fun initialSettings(recipeId: String, brewing: BrewingData): RecipeBrewSettings =
    brewing.recipeSettings.find { it.recipeId == recipeId } ?: RecipeBrewSettings(
        recipeId = recipeId,
        equipmentId = brewing.progress.defaultEquipmentId?.takeIf { id -> brewing.equipment.any { it.id == id } },
        waterProfileId = brewing.progress.defaultWaterId?.takeIf { id -> brewing.waterProfiles.any { it.id == id } },
    )
