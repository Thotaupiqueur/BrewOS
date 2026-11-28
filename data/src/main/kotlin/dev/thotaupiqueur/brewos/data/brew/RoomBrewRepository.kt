package dev.thotaupiqueur.brewos.data.brew

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Query
import androidx.room3.Upsert
import dev.thotaupiqueur.brewos.domain.brew.BrewRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import kotlinx.serialization.json.Json

/**
 * One brewing item stored as a JSON document. [format] is the version of the document: a change of
 * its shape needs a new number and a reader for the old one.
 */
@Entity(tableName = "brew_document", primaryKeys = ["type", "id"])
internal data class BrewDocumentEntity(
    val type: String,
    val id: String,
    @ColumnInfo(name = "format") val format: Int,
    val payload: String,
)

@Dao
internal interface BrewDocumentDao {
    @Query("SELECT * FROM brew_document ORDER BY type, id")
    suspend fun all(): List<BrewDocumentEntity>

    @Upsert
    suspend fun upsert(document: BrewDocumentEntity)

    @Query("DELETE FROM brew_document WHERE type = :type AND id = :id")
    suspend fun delete(type: String, id: String)
}

/** Conversion between the domain and the stored documents. */
internal object BrewDocumentMapping {
    const val FORMAT = 1

    /** A water document with an import record. Every other document is in [FORMAT]. */
    const val WATER_IMPORT_FORMAT = 2
    const val EQUIPMENT = "equipment"
    const val WATER = "water"
    const val SETTINGS = "settings"
    const val SESSION = "session"
    const val PROGRESS = "progress"

    /** The single progress document. */
    private const val PROGRESS_ID = "brewer"

    private val json = Json

    fun entity(equipment: EquipmentProfile) =
        entity(EQUIPMENT, equipment.id, json.encodeToString(EquipmentDocument.of(equipment)))

    fun entity(water: WaterProfile) = entity(
        WATER, water.id, json.encodeToString(WaterDocument.of(water)),
        if (water.importRecord == null) FORMAT else WATER_IMPORT_FORMAT,
    )

    fun entity(settings: RecipeBrewSettings) =
        entity(SETTINGS, settings.recipeId, json.encodeToString(SettingsDocument.of(settings)))

    fun entity(session: BrewSession) = entity(SESSION, session.id, json.encodeToString(SessionDocument.of(session)))

    fun entity(progress: BrewerProgress) =
        entity(PROGRESS, PROGRESS_ID, json.encodeToString(ProgressDocument.of(progress)))

    /** With [withProgress] false, the progress is left out: an import adds items, it does not change it. */
    fun entities(data: BrewingData, withProgress: Boolean = true): List<BrewDocumentEntity> =
        data.equipment.map(::entity) + data.waterProfiles.map(::entity) +
            data.recipeSettings.map(::entity) + data.sessions.map(::entity) +
            listOfNotNull(entity(data.progress).takeIf { withProgress && data.progress != BrewerProgress() })

    /** Throws on an unreadable document or an unknown format: nothing is skipped silently. */
    fun data(entities: List<BrewDocumentEntity>): BrewingData {
        entities.firstOrNull { !isKnown(it) }?.let(::refuse)
        fun payloads(type: String) = entities.filter { it.type == type }.map { it.payload }
        return BrewingData(
            equipment = payloads(EQUIPMENT).map { json.decodeFromString<EquipmentDocument>(it).toDomain() }
                .sortedBy { it.name.lowercase() },
            waterProfiles = entities.filter { it.type == WATER }.map(::water)
                .sortedBy { it.name.lowercase() },
            recipeSettings = payloads(SETTINGS).map { json.decodeFromString<SettingsDocument>(it).toDomain() },
            sessions = payloads(SESSION).map { json.decodeFromString<SessionDocument>(it).toDomain() }
                .sortedByDescending { it.startedAt },
            progress = payloads(PROGRESS).singleOrNull()
                ?.let { json.decodeFromString<ProgressDocument>(it).toDomain() }
                ?: BrewerProgress(),
        )
    }

    private fun isKnown(entity: BrewDocumentEntity) = when (entity.type) {
        WATER -> entity.format == FORMAT || entity.format == WATER_IMPORT_FORMAT
        EQUIPMENT, SETTINGS, SESSION -> entity.format == FORMAT
        PROGRESS -> entity.format == FORMAT && entity.id == PROGRESS_ID
        else -> false
    }

    private fun refuse(entity: BrewDocumentEntity): Nothing =
        error("Unknown brewing document: ${entity.type}, format ${entity.format}")

    /** Each format has an exact shape. */
    private fun water(entity: BrewDocumentEntity): WaterProfile {
        val document = json.decodeFromString<WaterDocument>(entity.payload)
        if ((document.importRecord != null) != (entity.format == WATER_IMPORT_FORMAT)) refuse(entity)
        return document.toDomain()
    }

    private fun entity(type: String, id: String, payload: String, format: Int = FORMAT) =
        BrewDocumentEntity(type, id, format, payload)
}

internal class RoomBrewRepository(private val dao: BrewDocumentDao) : BrewRepository {
    override suspend fun load(): BrewingData = BrewDocumentMapping.data(dao.all())

    override suspend fun saveEquipment(equipment: EquipmentProfile) =
        dao.upsert(BrewDocumentMapping.entity(equipment))

    override suspend fun deleteEquipment(id: String) = dao.delete(BrewDocumentMapping.EQUIPMENT, id)

    override suspend fun saveWaterProfile(profile: WaterProfile) = dao.upsert(BrewDocumentMapping.entity(profile))

    override suspend fun deleteWaterProfile(id: String) = dao.delete(BrewDocumentMapping.WATER, id)

    override suspend fun saveRecipeSettings(settings: RecipeBrewSettings) =
        dao.upsert(BrewDocumentMapping.entity(settings))

    override suspend fun saveSession(session: BrewSession) = dao.upsert(BrewDocumentMapping.entity(session))

    override suspend fun deleteSession(id: String) = dao.delete(BrewDocumentMapping.SESSION, id)

    override suspend fun saveProgress(progress: BrewerProgress) = dao.upsert(BrewDocumentMapping.entity(progress))
}
