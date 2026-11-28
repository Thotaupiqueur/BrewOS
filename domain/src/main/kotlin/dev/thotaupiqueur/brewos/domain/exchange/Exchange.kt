package dev.thotaupiqueur.brewos.domain.exchange

import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import java.time.Instant

/** The parts of the data that can be exported and imported separately. */
enum class ExchangeModule { RECIPES, SESSIONS, EQUIPMENT, WATERS, PROFILE }

/**
 * A file shared between devices or people: some recipes, or whole modules. Unlike a backup, it is
 * added to the current data, never in place of it (A-045).
 */
data class ExchangeData(
    val createdAt: Instant,
    /** The modules the file contains: a module may be present and empty. */
    val modules: Set<ExchangeModule>,
    val profile: UserProfile? = null,
    val recipes: List<Recipe> = emptyList(),
    val equipment: List<EquipmentProfile> = emptyList(),
    val waterProfiles: List<WaterProfile> = emptyList(),
    val sessions: List<BrewSession> = emptyList(),
)

/** What to export: [recipeIds] narrows the recipe module to some recipes; null means all. */
data class ExportRequest(val modules: Set<ExchangeModule>, val recipeIds: Set<String>? = null)

/** Identifiers already used in the database. Ingredient line identifiers are unique across all recipes. */
data class ExistingIds(
    val recipes: Set<String> = emptySet(),
    val ingredientLines: Set<String> = emptySet(),
    val equipment: Set<String> = emptySet(),
    val waterProfiles: Set<String> = emptySet(),
    val sessions: Set<String> = emptySet(),
)

data class ImportCounts(
    val recipes: Int = 0,
    val equipment: Int = 0,
    val waterProfiles: Int = 0,
    val sessions: Int = 0,
    val profile: Boolean = false,
)

/** What an import will add. Nothing already stored is changed, except the profile when asked. */
data class ImportPlan(
    val profile: UserProfile?,
    val recipes: List<Recipe>,
    val equipment: List<EquipmentProfile>,
    val waterProfiles: List<WaterProfile>,
    val sessions: List<BrewSession>,
    /** Items added as copies because their identifier was already used. */
    val copies: Int,
) {
    val counts: ImportCounts
        get() = ImportCounts(recipes.size, equipment.size, waterProfiles.size, sessions.size, profile != null)
}

/** A file that cannot be imported. The message is in French and shown to the user. */
class ExchangeException(message: String, cause: Throwable? = null) : Exception(message, cause)

interface ExchangeRepository {
    /** The selected data as the text of an exchange file. */
    suspend fun export(request: ExportRequest, now: Instant): String

    /**
     * Reads an exchange file, or a full backup, without changing anything.
     *
     * @throws ExchangeException when it cannot be read.
     */
    fun read(text: String): ExchangeData

    suspend fun existingIds(): ExistingIds

    /** Adds the plan in one transaction: everything is added, or nothing. */
    suspend fun import(plan: ImportPlan)
}

/** Adds imported items next to the current ones, as copies when an identifier is already used. */
object ExchangeMerger {
    fun plan(
        incoming: ExchangeData,
        existing: ExistingIds,
        newId: () -> String,
        now: Instant,
        includeProfile: Boolean = false,
    ): ImportPlan {
        var copies = 0
        val usedLines = existing.ingredientLines.toMutableSet()
        val usedRecipes = existing.recipes.toMutableSet()

        val recipes = incoming.recipes.map { recipe ->
            val conflict = recipe.id in usedRecipes
            if (conflict) copies++
            val lines = recipe.ingredients.map { line ->
                // A copy gets new lines throughout, so that it shares nothing with the original.
                if (conflict || line.id in usedLines) line.copy(id = newId()) else line
            }
            usedLines += lines.map { it.id }
            val imported = recipe.copy(isBuiltIn = false, ingredients = lines)
            val result = if (conflict) {
                imported.copy(id = newId(), name = "${recipe.name} (importée)", isFavorite = false, updatedAt = now)
            } else {
                imported
            }
            usedRecipes += result.id
            result
        }

        fun <T> copiesOf(items: List<T>, used: Set<String>, id: (T) -> String, copy: (T, String) -> T): List<T> {
            val taken = used.toMutableSet()
            return items.map { item ->
                if (id(item) in taken) {
                    copies++
                    copy(item, newId())
                } else {
                    item
                }.also { taken += id(it) }
            }
        }

        val equipment = copiesOf(incoming.equipment, existing.equipment, { it.id }) { item, id ->
            item.copy(id = id, name = "${item.name} (importé)")
        }
        val waters = copiesOf(incoming.waterProfiles, existing.waterProfiles, { it.id }) { item, id ->
            item.copy(id = id, name = "${item.name} (importée)")
        }
        val sessions = copiesOf(incoming.sessions, existing.sessions, { it.id }) { item, id -> item.copy(id = id) }

        return ImportPlan(
            profile = incoming.profile?.takeIf { includeProfile }?.copy(setupPending = false),
            recipes = recipes,
            equipment = equipment,
            waterProfiles = waters,
            sessions = sessions,
            copies = copies,
        )
    }
}
