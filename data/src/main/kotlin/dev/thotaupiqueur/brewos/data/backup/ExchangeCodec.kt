package dev.thotaupiqueur.brewos.data.backup

import dev.thotaupiqueur.brewos.data.brew.EquipmentDocument
import dev.thotaupiqueur.brewos.data.brew.RecipeDocument
import dev.thotaupiqueur.brewos.data.brew.SessionDocument
import dev.thotaupiqueur.brewos.data.brew.WaterDocument
import dev.thotaupiqueur.brewos.domain.backup.BackupException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeException
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeModule
import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** A section is present exactly when its module is listed: an absent section is null. */
@Serializable
internal data class ExchangeDocument(
    val format: String,
    val version: Int,
    val createdAt: String,
    val modules: List<String>,
    val profile: ProfileDocument? = null,
    val recipes: List<RecipeDocument>? = null,
    val equipment: List<EquipmentDocument>? = null,
    val waterProfiles: List<WaterDocument>? = null,
    val sessions: List<SessionDocument>? = null,
)

/**
 * The BrewOS exchange file: recipes or whole modules, added to the data of the device that reads it.
 * It uses the documents of the backup, so a line has the same shape in both files. A full backup
 * (versions 1 to 4) is also read as an exchange of every module.
 */
internal object ExchangeCodec {
    const val FORMAT = "brewos-export"
    const val VERSION = 1

    private val json = Json {
        prettyPrint = true
        encodeDefaults = false
    }

    fun encode(data: ExchangeData): String = json.encodeToString(
        ExchangeDocument(
            format = FORMAT,
            version = VERSION,
            createdAt = data.createdAt.toString(),
            // Without a profile, the profile module is not written: its section would be empty.
            modules = ExchangeModule.entries
                .filter { it in data.modules && (it != ExchangeModule.PROFILE || data.profile != null) }
                .map { it.name },
            profile = data.profile?.takeIf { ExchangeModule.PROFILE in data.modules }?.let(BackupCodec::document),
            recipes = data.recipes.map(RecipeDocument::of).takeIf { ExchangeModule.RECIPES in data.modules },
            equipment = data.equipment.map(EquipmentDocument::of).takeIf { ExchangeModule.EQUIPMENT in data.modules },
            waterProfiles = data.waterProfiles.map(WaterDocument::of).takeIf { ExchangeModule.WATERS in data.modules },
            sessions = data.sessions.map(SessionDocument::of).takeIf { ExchangeModule.SESSIONS in data.modules },
        ),
    )

    fun decode(text: String): ExchangeData {
        val root = try {
            json.parseToJsonElement(text) as? JsonObject
        } catch (error: SerializationException) {
            throw ExchangeException("Ce fichier n'est pas un fichier BrewOS lisible.", error)
        }
        return when ((root?.get("format") as? JsonPrimitive)?.content) {
            FORMAT -> decodeExchange(text, root)
            BackupCodec.FORMAT -> fromBackup(text)
            else -> throw ExchangeException("Ce fichier n'est pas un fichier BrewOS de recettes ou de données.")
        }
    }

    private fun fromBackup(text: String): ExchangeData {
        val backup = try {
            BackupCodec.decode(text)
        } catch (error: BackupException) {
            throw ExchangeException(error.message ?: "Sauvegarde illisible.", error)
        }
        return ExchangeData(
            createdAt = backup.createdAt,
            modules = ExchangeModule.entries.toSet(),
            profile = backup.profile,
            recipes = backup.recipes,
            equipment = backup.brewing.equipment,
            waterProfiles = backup.brewing.waterProfiles,
            sessions = backup.brewing.sessions,
        )
    }

    private fun decodeExchange(text: String, root: JsonObject): ExchangeData {
        val version = (root["version"] as? JsonPrimitive)?.intOrNull
            ?: throw ExchangeException("Fichier sans numéro de version.")
        if (version > VERSION) {
            throw ExchangeException("Fichier créé par une version plus récente de BrewOS (format $version).")
        }
        if (version < 1) throw ExchangeException("Version de fichier inconnue : $version.")
        return try {
            val document = json.decodeFromString<ExchangeDocument>(text)
            val modules = document.modules.map { enumValueOf<ExchangeModule>(it) }.toSet()
            require(modules.size == document.modules.size) { "A module is listed twice." }
            fun check(module: ExchangeModule, section: Any?) =
                require((module in modules) == (section != null)) { "Module $module does not match its section." }
            check(ExchangeModule.PROFILE, document.profile)
            check(ExchangeModule.RECIPES, document.recipes)
            check(ExchangeModule.EQUIPMENT, document.equipment)
            check(ExchangeModule.WATERS, document.waterProfiles)
            check(ExchangeModule.SESSIONS, document.sessions)
            val data = ExchangeData(
                createdAt = Instant.parse(document.createdAt),
                modules = modules,
                profile = document.profile?.let(BackupCodec::profile),
                recipes = document.recipes.orEmpty().map { it.toDomain() },
                equipment = document.equipment.orEmpty().map { it.toDomain() },
                waterProfiles = document.waterProfiles.orEmpty().map { it.toDomain() },
                sessions = document.sessions.orEmpty().map { it.toDomain() },
            )
            checkIdentifiers(data)
            data
        } catch (error: SerializationException) {
            throw unreadable(error)
        } catch (error: DateTimeParseException) {
            throw unreadable(error)
        } catch (error: IllegalArgumentException) {
            throw unreadable(error)
        }
    }

    private fun unreadable(cause: Exception) =
        ExchangeException("Fichier illisible ou incomplet : rien n'a été importé.", cause)

    private fun checkIdentifiers(data: ExchangeData) {
        fun unique(ids: List<String>, what: String) {
            if (ids.size != ids.toSet().size) {
                throw ExchangeException("Fichier incohérent : identifiant en double ($what).")
            }
        }
        unique(data.recipes.map { it.id }, "recettes")
        unique(data.recipes.flatMap { recipe -> recipe.ingredients.map { it.id } }, "ingrédients")
        unique(data.equipment.map { it.id }, "matériel")
        unique(data.waterProfiles.map { it.id }, "eaux")
        unique(data.sessions.map { it.id }, "brassins")
    }
}
