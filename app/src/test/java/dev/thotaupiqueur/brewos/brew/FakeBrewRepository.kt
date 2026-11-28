package dev.thotaupiqueur.brewos.brew

import dev.thotaupiqueur.brewos.domain.brew.BrewRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import java.io.IOException
import kotlinx.coroutines.delay

class FakeBrewRepository : BrewRepository {
    var data = BrewingData()
    var failOnLoad = false
    var failOnWrite = false
    var writeDelayMillis = 0L
    var failOnEquipment = false
    var writeCount = 0
        private set

    override suspend fun load(): BrewingData {
        if (failOnLoad) throw IOException("lecture impossible")
        return data
    }

    private suspend fun write(change: BrewingData.() -> BrewingData) {
        delay(writeDelayMillis)
        if (failOnWrite) throw IOException("écriture impossible")
        writeCount++
        data = data.change()
    }

    override suspend fun saveEquipment(equipment: EquipmentProfile) {
        if (failOnEquipment) throw IOException("simulated failure")
        write { copy(equipment = this.equipment.filterNot { it.id == equipment.id } + equipment) }
    }

    override suspend fun deleteEquipment(id: String) = write { copy(equipment = equipment.filterNot { it.id == id }) }

    override suspend fun saveWaterProfile(profile: WaterProfile) =
        write { copy(waterProfiles = waterProfiles.filterNot { it.id == profile.id } + profile) }

    override suspend fun deleteWaterProfile(id: String) =
        write { copy(waterProfiles = waterProfiles.filterNot { it.id == id }) }

    override suspend fun saveRecipeSettings(settings: RecipeBrewSettings) =
        write { copy(recipeSettings = recipeSettings.filterNot { it.recipeId == settings.recipeId } + settings) }

    override suspend fun saveSession(session: BrewSession) =
        write { copy(sessions = sessions.filterNot { it.id == session.id } + session) }

    override suspend fun deleteSession(id: String) = write { copy(sessions = sessions.filterNot { it.id == id }) }

    override suspend fun saveProgress(progress: dev.thotaupiqueur.brewos.domain.progress.BrewerProgress) =
        write { copy(progress = progress) }
}
