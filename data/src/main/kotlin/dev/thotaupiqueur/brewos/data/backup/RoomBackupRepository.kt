package dev.thotaupiqueur.brewos.data.backup

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import dev.thotaupiqueur.brewos.data.brew.BrewDocumentEntity
import dev.thotaupiqueur.brewos.data.brew.BrewDocumentMapping
import dev.thotaupiqueur.brewos.data.profile.UserProfileEntity
import dev.thotaupiqueur.brewos.data.profile.toDomain
import dev.thotaupiqueur.brewos.data.profile.toEntity
import dev.thotaupiqueur.brewos.data.recipe.AppliedSeedEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeIngredientEntity
import dev.thotaupiqueur.brewos.data.recipe.RecipeWithIngredients
import dev.thotaupiqueur.brewos.data.recipe.toDomain
import dev.thotaupiqueur.brewos.data.recipe.toEntity
import dev.thotaupiqueur.brewos.data.recipe.toIngredientEntities
import dev.thotaupiqueur.brewos.domain.backup.BackupData
import dev.thotaupiqueur.brewos.domain.backup.BackupRepository
import dev.thotaupiqueur.brewos.domain.brew.BrewingData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeData
import dev.thotaupiqueur.brewos.domain.exchange.ExchangeRepository
import dev.thotaupiqueur.brewos.domain.exchange.ExistingIds
import dev.thotaupiqueur.brewos.domain.exchange.ExportRequest
import dev.thotaupiqueur.brewos.domain.exchange.ImportPlan
import java.time.Instant

/** Every table, as read in one transaction. */
internal class StoredData(
    val profile: UserProfileEntity?,
    val recipes: List<RecipeWithIngredients>,
    val documents: List<BrewDocumentEntity>,
    val seeds: List<String>,
)

@Dao
internal interface BackupDao {
    @Query("SELECT * FROM user_profile LIMIT 1")
    suspend fun profile(): UserProfileEntity?

    @Transaction
    @Query("SELECT * FROM recipe ORDER BY id")
    suspend fun recipes(): List<RecipeWithIngredients>

    @Query("SELECT * FROM brew_document ORDER BY type, id")
    suspend fun documents(): List<BrewDocumentEntity>

    @Query("SELECT seed_key FROM applied_seed ORDER BY seed_key")
    suspend fun seeds(): List<String>

    @Query("DELETE FROM user_profile")
    suspend fun deleteProfile()

    /** The ingredient lines are deleted by the foreign key. */
    @Query("DELETE FROM recipe")
    suspend fun deleteRecipes()

    @Query("DELETE FROM brew_document")
    suspend fun deleteDocuments()

    @Query("DELETE FROM applied_seed")
    suspend fun deleteSeeds()

    @Insert
    suspend fun insertProfile(profile: UserProfileEntity)

    @Insert
    suspend fun insertRecipes(recipes: List<RecipeEntity>)

    @Insert
    suspend fun insertIngredients(ingredients: List<RecipeIngredientEntity>)

    @Insert
    suspend fun insertDocuments(documents: List<BrewDocumentEntity>)

    @Insert
    suspend fun insertSeeds(seeds: List<AppliedSeedEntity>)

    @Transaction
    suspend fun snapshot(): StoredData = StoredData(profile(), recipes(), documents(), seeds())

    /** Everything is replaced, or nothing changes. */
    @Transaction
    suspend fun replaceAll(
        profile: UserProfileEntity?,
        recipes: List<RecipeEntity>,
        ingredients: List<RecipeIngredientEntity>,
        documents: List<BrewDocumentEntity>,
        seeds: List<AppliedSeedEntity>,
    ) {
        // A backup without a profile keeps the current one.
        if (profile != null) {
            deleteProfile()
            insertProfile(profile)
        }
        deleteRecipes()
        deleteDocuments()
        deleteSeeds()
        insertRecipes(recipes)
        insertIngredients(ingredients)
        insertDocuments(documents)
        insertSeeds(seeds)
    }

    /** Adds items next to the stored ones; an identifier already used makes the whole addition fail. */
    @Transaction
    suspend fun addAll(
        profile: UserProfileEntity?,
        recipes: List<RecipeEntity>,
        ingredients: List<RecipeIngredientEntity>,
        documents: List<BrewDocumentEntity>,
    ) {
        if (profile != null) {
            deleteProfile()
            insertProfile(profile)
        }
        insertRecipes(recipes)
        insertIngredients(ingredients)
        insertDocuments(documents)
    }
}

internal class RoomExchangeRepository(private val dao: BackupDao) : ExchangeRepository {
    override suspend fun export(request: ExportRequest, now: Instant): String {
        val stored = dao.snapshot()
        val brewing = BrewDocumentMapping.data(stored.documents)
        val chosen = request.recipeIds
        val recipes = stored.recipes.map { it.toDomain() }.filter { chosen == null || it.id in chosen }
        return ExchangeCodec.encode(
            ExchangeData(
                createdAt = now,
                modules = request.modules,
                profile = stored.profile?.toDomain(),
                recipes = recipes,
                equipment = brewing.equipment,
                waterProfiles = brewing.waterProfiles,
                sessions = brewing.sessions,
            ),
        )
    }

    override fun read(text: String): ExchangeData = ExchangeCodec.decode(text)

    override suspend fun existingIds(): ExistingIds {
        val stored = dao.snapshot()
        val brewing = BrewDocumentMapping.data(stored.documents)
        return ExistingIds(
            recipes = stored.recipes.map { it.recipe.id }.toSet(),
            ingredientLines = stored.recipes.flatMap { recipe -> recipe.ingredients.map { it.id } }.toSet(),
            equipment = brewing.equipment.map { it.id }.toSet(),
            waterProfiles = brewing.waterProfiles.map { it.id }.toSet(),
            sessions = brewing.sessions.map { it.id }.toSet(),
        )
    }

    override suspend fun import(plan: ImportPlan) {
        dao.addAll(
            profile = plan.profile?.toEntity(),
            recipes = plan.recipes.map { it.toEntity() },
            ingredients = plan.recipes.flatMap { it.toIngredientEntities() },
            documents = BrewDocumentMapping.entities(
                BrewingData(
                    equipment = plan.equipment,
                    waterProfiles = plan.waterProfiles,
                    recipeSettings = emptyList(),
                    sessions = plan.sessions,
                ),
                withProgress = false,
            ),
        )
    }
}

internal class RoomBackupRepository(private val dao: BackupDao) : BackupRepository {
    override suspend fun export(now: Instant): String {
        val stored = dao.snapshot()
        return BackupCodec.encode(
            BackupData(
                createdAt = now,
                profile = stored.profile?.toDomain(),
                recipes = stored.recipes.map { it.toDomain() },
                brewing = BrewDocumentMapping.data(stored.documents),
                appliedSeeds = stored.seeds,
            ),
        )
    }

    override fun read(text: String): BackupData = BackupCodec.decode(text)

    override suspend fun restore(data: BackupData) {
        dao.replaceAll(
            profile = data.profile?.toEntity(),
            recipes = data.recipes.map { it.toEntity() },
            ingredients = data.recipes.flatMap { it.toIngredientEntities() },
            documents = BrewDocumentMapping.entities(data.brewing),
            seeds = data.appliedSeeds.map(::AppliedSeedEntity),
        )
    }
}
