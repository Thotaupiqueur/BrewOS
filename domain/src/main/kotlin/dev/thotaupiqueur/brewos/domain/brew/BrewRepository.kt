package dev.thotaupiqueur.brewos.domain.brew

import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterProfile

/** Everything stored for brewing. A read never replaces unreadable data with defaults. */
data class BrewingData(
    val equipment: List<EquipmentProfile> = emptyList(),
    val waterProfiles: List<WaterProfile> = emptyList(),
    val recipeSettings: List<RecipeBrewSettings> = emptyList(),
    val sessions: List<BrewSession> = emptyList(),
    val progress: BrewerProgress = BrewerProgress(),
)

/** Every function may throw. Saving replaces the item with the same identifier. */
interface BrewRepository {
    suspend fun load(): BrewingData
    suspend fun saveEquipment(equipment: EquipmentProfile)
    suspend fun deleteEquipment(id: String)
    suspend fun saveWaterProfile(profile: WaterProfile)
    suspend fun deleteWaterProfile(id: String)
    suspend fun saveRecipeSettings(settings: RecipeBrewSettings)
    suspend fun saveSession(session: BrewSession)
    suspend fun deleteSession(id: String)
    suspend fun saveProgress(progress: BrewerProgress)
}
