package dev.thotaupiqueur.brewos.data.backup

import dev.thotaupiqueur.brewos.core.units.UnitPreferences
import dev.thotaupiqueur.brewos.data.brew.EquipmentDocument
import dev.thotaupiqueur.brewos.data.brew.ProgressDocument
import dev.thotaupiqueur.brewos.data.brew.RecipeDocument
import dev.thotaupiqueur.brewos.data.brew.SessionDocument
import dev.thotaupiqueur.brewos.data.brew.SettingsDocument
import dev.thotaupiqueur.brewos.data.brew.WaterDocument
import dev.thotaupiqueur.brewos.domain.backup.BackupData
import dev.thotaupiqueur.brewos.domain.backup.BackupException
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.profile.Avatar
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.profile.UserProfile
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

@Serializable
internal data class ProfileDocument(
    val displayName: String,
    val createdAt: String,
    val avatarJpegBase64: String? = null,
    val volumeUnit: String,
    val massUnit: String,
    val temperatureUnit: String,
    val gravityUnit: String,
    val colorUnit: String,
    val pressureUnit: String,
    val appearance: String,
    /** Added by version 2: absent from a version 1 file. */
    val breweryName: String? = null,
)

/** No section has a default value: a file without one of them is refused. */
@Serializable
internal data class BackupDocument(
    val format: String,
    val version: Int,
    val createdAt: String,
    val profile: ProfileDocument? = null,
    val recipes: List<RecipeDocument>,
    val equipment: List<EquipmentDocument>,
    val waterProfiles: List<WaterDocument>,
    val recipeSettings: List<SettingsDocument>,
    val sessions: List<SessionDocument>,
    val appliedSeeds: List<String>,
    /** Added by version 5: absent from older files. */
    val progress: ProgressDocument? = null,
)

/** The BrewOS backup file: strict on reading, so that a restore never loses data silently. */
internal object BackupCodec {
    const val FORMAT = "brewos-backup"
    const val VERSION = 5

    /** The first version with the brewery name. Older files are still read. */
    private const val BREWERY_NAME_VERSION = 2

    /** The first version with the water import record. */
    private const val IMPORT_RECORD_VERSION = 3

    /** The first version with the yeast details of an ingredient line. */
    private const val YEAST_DETAILS_VERSION = 4

    /** The first version with the default equipment and water and the badge dates. */
    private const val PROGRESS_VERSION = 5

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun encode(data: BackupData): String = json.encodeToString(
        BackupDocument(
            format = FORMAT,
            version = VERSION,
            createdAt = data.createdAt.toString(),
            profile = data.profile?.let(::document),
            recipes = data.recipes.map(RecipeDocument::of),
            equipment = data.brewing.equipment.map(EquipmentDocument::of),
            waterProfiles = data.brewing.waterProfiles.map(WaterDocument::of),
            recipeSettings = data.brewing.recipeSettings.map(SettingsDocument::of),
            sessions = data.brewing.sessions.map(SessionDocument::of),
            appliedSeeds = data.appliedSeeds,
            progress = ProgressDocument.of(data.brewing.progress),
        ),
    )

    fun decode(text: String): BackupData = try {
        val root = json.parseToJsonElement(text) as? JsonObject
        if ((root?.get("format") as? JsonPrimitive)?.content != FORMAT) {
            throw BackupException("Ce fichier n'est pas une sauvegarde BrewOS.")
        }
        // The version is read first, so that a newer backup is named as such.
        val version = (root["version"] as? JsonPrimitive)?.intOrNull
            ?: throw BackupException("Sauvegarde sans numéro de version.")
        if (version > VERSION) {
            throw BackupException("Sauvegarde créée par une version plus récente de BrewOS (format $version).")
        }
        if (version < 1) throw BackupException("Version de sauvegarde inconnue : $version.")
        val document = json.decodeFromString<BackupDocument>(text)
        document.profile?.let { profile ->
            // Each version has an exact shape: nothing is added or ignored silently.
            require((profile.breweryName != null) == (version >= BREWERY_NAME_VERSION)) {
                "The brewery name does not match the backup version."
            }
        }
        require(version >= IMPORT_RECORD_VERSION || document.waterProfiles.all { it.importRecord == null }) {
            "A water import record does not match the backup version."
        }
        val lines = document.recipes.flatMap { it.ingredients } +
            document.sessions.flatMap { it.recipe.ingredients }
        require(version >= YEAST_DETAILS_VERSION || lines.none { it.hasYeastDetails }) {
            "Yeast details do not match the backup version."
        }
        require((document.progress != null) == (version >= PROGRESS_VERSION)) {
            "The progress section does not match the backup version."
        }
        val data = toDomain(document)
        checkIdentifiers(data)
        data
    } catch (error: SerializationException) {
        throw unreadable(error)
    } catch (error: DateTimeParseException) {
        throw unreadable(error)
    } catch (error: IllegalArgumentException) {
        throw unreadable(error)
    }

    private fun unreadable(cause: Exception) =
        BackupException("Sauvegarde illisible ou incomplète : rien n'a été modifié.", cause)

    private fun checkIdentifiers(data: BackupData) {
        fun unique(ids: List<String>, what: String) {
            if (ids.size != ids.toSet().size) {
                throw BackupException("Sauvegarde incohérente : identifiant en double ($what).")
            }
        }
        unique(data.recipes.map { it.id }, "recettes")
        unique(data.recipes.flatMap { recipe -> recipe.ingredients.map { it.id } }, "ingrédients")
        unique(data.brewing.equipment.map { it.id }, "matériel")
        unique(data.brewing.waterProfiles.map { it.id }, "eaux")
        unique(data.brewing.recipeSettings.map { it.recipeId }, "réglages de recette")
        unique(data.brewing.sessions.map { it.id }, "brassins")
        unique(data.appliedSeeds, "recettes préchargées")
    }

    private fun toDomain(document: BackupDocument) = BackupData(
        createdAt = Instant.parse(document.createdAt),
        profile = document.profile?.let(::profile),
        recipes = document.recipes.map { it.toDomain() },
        brewing = BrewingData(
            equipment = document.equipment.map { it.toDomain() },
            waterProfiles = document.waterProfiles.map { it.toDomain() },
            recipeSettings = document.recipeSettings.map { it.toDomain() },
            sessions = document.sessions.map { it.toDomain() },
            progress = document.progress?.toDomain() ?: BrewerProgress(),
        ),
        appliedSeeds = document.appliedSeeds,
    )

    fun document(profile: UserProfile) = with(profile) {
        ProfileDocument(
            displayName, createdAt.toString(),
            avatar?.let { Base64.getEncoder().encodeToString(it.toByteArray()) },
            units.volume.name, units.mass.name, units.temperature.name, units.gravity.name,
            units.color.name, units.pressure.name, appearance.name, breweryName,
        )
    }

    fun profile(document: ProfileDocument) = with(document) {
        UserProfile(
            displayName, Instant.parse(createdAt),
            avatarJpegBase64?.let { Avatar(Base64.getDecoder().decode(it)) },
            UnitPreferences(
                enumValueOf(volumeUnit), enumValueOf(massUnit), enumValueOf(temperatureUnit),
                enumValueOf(gravityUnit), enumValueOf(colorUnit), enumValueOf(pressureUnit),
            ),
            enumValueOf(appearance),
            breweryName = breweryName.orEmpty(),
            // A profile that was backed up has been used: the first launch setup is not shown again.
            setupPending = false,
        )
    }
}
