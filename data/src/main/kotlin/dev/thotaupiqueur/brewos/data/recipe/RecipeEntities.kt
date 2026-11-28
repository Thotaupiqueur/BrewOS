package dev.thotaupiqueur.brewos.data.recipe

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

/** Enumerations are stored under the name of their values (see the mapping tests). */
@Entity(tableName = "recipe")
internal data class RecipeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val summary: String,
    @ColumnInfo(name = "style_label") val styleLabel: String,
    @ColumnInfo(name = "reference_style_id") val referenceStyleId: String?,
    @ColumnInfo(name = "packaged_volume_liters") val packagedVolumeLiters: Double?,
    @ColumnInfo(name = "fermenter_volume_liters") val fermenterVolumeLiters: Double?,
    @ColumnInfo(name = "planned_duration_hours") val plannedDurationHours: Double?,
    val difficulty: String?,
    val notes: String,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean,
    @ColumnInfo(name = "is_built_in") val isBuiltIn: Boolean,
    @ColumnInfo(name = "created_at_epoch_millis") val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updated_at_epoch_millis") val updatedAtEpochMillis: Long,
    @ColumnInfo(name = "mash_temperature_c") val mashTemperatureC: Double?,
    @ColumnInfo(name = "mash_duration_minutes") val mashDurationMinutes: Int?,
    @ColumnInfo(name = "mash_out_temperature_c") val mashOutTemperatureC: Double?,
    @ColumnInfo(name = "boil_duration_minutes") val boilDurationMinutes: Int?,
    @ColumnInfo(name = "fermentation_temperature_min_c") val fermentationTemperatureMinC: Double?,
    @ColumnInfo(name = "fermentation_temperature_max_c") val fermentationTemperatureMaxC: Double?,
    @ColumnInfo(name = "target_original_gravity") val targetOriginalGravity: Double?,
    @ColumnInfo(name = "target_final_gravity_min") val targetFinalGravityMin: Double?,
    @ColumnInfo(name = "target_final_gravity_max") val targetFinalGravityMax: Double?,
)

@Entity(
    tableName = "recipe_ingredient",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipe_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipe_id")],
)
internal data class RecipeIngredientEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "recipe_id") val recipeId: String,
    /** Order of the line in the recipe. */
    val position: Int,
    val kind: String,
    @ColumnInfo(name = "catalog_id") val catalogId: String?,
    val name: String,
    val amount: Double?,
    val unit: String,
    val stage: String,
    @ColumnInfo(name = "timing_minutes") val timingMinutes: Int?,
    @ColumnInfo(name = "temperature_c") val temperatureC: Double?,
    @ColumnInfo(name = "duration_days") val durationDays: Double?,
    @ColumnInfo(name = "alpha_acid_percent") val alphaAcidPercent: Double?,
    val note: String?,
    @ColumnInfo(name = "extract_dry_basis_percent") val extractDryBasisPercent: Double? = null,
    @ColumnInfo(name = "moisture_percent") val moisturePercent: Double? = null,
    @ColumnInfo(name = "color_ebc") val colorEbc: Double? = null,
    @ColumnInfo(name = "attenuation_percent") val attenuationPercent: Double? = null,
    @ColumnInfo(name = "properties_source") val propertiesSource: String? = null,
    // Added by version 5: yeast pitching details.
    @ColumnInfo(name = "yeast_form") val yeastForm: String? = null,
    @ColumnInfo(name = "package_count") val packageCount: Int? = null,
    @ColumnInfo(name = "cells_per_package_billions") val cellsPerPackageBillions: Double? = null,
    /** ISO date, such as 2026-11-28. */
    @ColumnInfo(name = "manufactured_on") val manufacturedOn: String? = null,
    @ColumnInfo(name = "starter_volume_liters") val starterVolumeLiters: Double? = null,
    @ColumnInfo(name = "starter_gravity") val starterGravity: Double? = null,
)

/** Remembers the built-in recipes already inserted, so that a deleted one is not recreated. */
@Entity(tableName = "applied_seed")
internal data class AppliedSeedEntity(@PrimaryKey @ColumnInfo(name = "seed_key") val seedKey: String)

internal data class RecipeWithIngredients(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipe_id"])
    val ingredients: List<RecipeIngredientEntity>,
)
