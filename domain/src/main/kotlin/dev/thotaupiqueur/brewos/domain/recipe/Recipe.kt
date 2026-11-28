package dev.thotaupiqueur.brewos.domain.recipe

import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import java.time.Instant
import java.time.LocalDate

/*
 * The names of these enumeration values are stored in the database: renaming one needs a migration.
 */

enum class RecipeDifficulty { BEGINNER, INTERMEDIATE, ADVANCED }

enum class IngredientKind { MALT, HOP, YEAST, ADDITIVE }

/** When an ingredient is used in the process. */
enum class IngredientStage { MASH, FIRST_WORT, BOIL, WHIRLPOOL, DRY_HOP, FERMENTATION, PACKAGING }

/** How a yeast is pitched: dry, liquid in bulk or harvested, a pack or vial, or a starter. */
enum class YeastPitchForm { DRY, LIQUID, PACK, STARTER }

enum class AmountUnit(val isMass: Boolean) {
    GRAMS(true),
    KILOGRAMS(true),
    MILLILITERS(false),
    LITERS(false),
}

/**
 * One ingredient line. It refers to the catalogue through [catalogId], or is a custom ingredient
 * ([catalogId] null) whose only technical data are those typed by the user.
 */
data class RecipeIngredient(
    val id: String,
    val kind: IngredientKind,
    /** Copied from the catalogue when the line is added, so it stays readable if the catalogue changes. */
    val name: String,
    val stage: IngredientStage,
    val catalogId: String? = null,
    /** Null while the quantity is not defined. */
    val amount: Double? = null,
    val unit: AmountUnit = AmountUnit.GRAMS,
    /** Boil: minutes before the end. Whirlpool: length of the stand. */
    val timingMinutes: Int? = null,
    val temperatureC: Double? = null,
    /** Dry hop duration. */
    val durationDays: Double? = null,
    /** Alpha acid actually used (read on the package), for a hop. */
    val alphaAcidPercent: Double? = null,
    val note: String? = null,
    /** Fermentable: laboratory extract, fine grind, dry basis, of the lot used. */
    val extractDryBasisPercent: Double? = null,
    val moisturePercent: Double? = null,
    val colorEbc: Double? = null,
    /** Yeast: apparent attenuation retained for this recipe; replaces the catalogue range. */
    val attenuationPercent: Double? = null,
    /**
     * Origin of the technical values typed on this line (lot certificate, package label, data
     * sheet). Without it, calculations treat those values as unsourced.
     */
    val propertiesSource: String? = null,
    /** Yeast: how it is pitched. The fields below are typed by the user; none has a default. */
    val yeastForm: YeastPitchForm? = null,
    val packageCount: Int? = null,
    /** Cells per package at manufacture, as printed on the label, in billions; sourced by [propertiesSource]. */
    val cellsPerPackageBillions: Double? = null,
    val manufacturedOn: LocalDate? = null,
    val starterVolumeLiters: Double? = null,
    /** Starter wort, as specific gravity. */
    val starterGravity: Double? = null,
) {
    /** Null unless the quantity is defined and expressed as a mass. */
    val mass: Mass?
        get() = when {
            amount == null || !unit.isMass -> null
            unit == AmountUnit.KILOGRAMS -> Mass.kilograms(amount)
            else -> Mass.grams(amount)
        }

    /** Null unless the quantity is defined and expressed as a volume. */
    val volume: Volume?
        get() = when {
            amount == null || unit.isMass -> null
            unit == AmountUnit.LITERS -> Volume.liters(amount)
            else -> Volume.milliliters(amount)
        }
}

/** Process settings, all optional: null means "not defined", never a default value. */
data class ProcessParameters(
    val mashTemperatureC: Double? = null,
    val mashDurationMinutes: Int? = null,
    val mashOutTemperatureC: Double? = null,
    val boilDurationMinutes: Int? = null,
    val fermentationTemperatureMinC: Double? = null,
    val fermentationTemperatureMaxC: Double? = null,
)

/** Goals typed by the user: theoretical values, neither calculated nor measured. */
data class RecipeTargets(
    val originalGravity: Double? = null,
    val finalGravityMin: Double? = null,
    val finalGravityMax: Double? = null,
)

data class Recipe(
    val id: String,
    val name: String,
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
    val summary: String = "",
    /** The style as the user names it; it may not exist in any guideline. */
    val styleLabel: String = "",
    /** Catalogue style used for comparison. */
    val referenceStyleId: String? = null,
    val packagedVolumeLiters: Double? = null,
    val fermenterVolumeLiters: Double? = null,
    val plannedDurationHours: Double? = null,
    val difficulty: RecipeDifficulty? = null,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val isBuiltIn: Boolean = false,
    val process: ProcessParameters = ProcessParameters(),
    val targets: RecipeTargets = RecipeTargets(),
    val ingredients: List<RecipeIngredient> = emptyList(),
) {
    fun ingredientsOf(kind: IngredientKind): List<RecipeIngredient> = ingredients.filter { it.kind == kind }

    /** Independent copy: new identifiers, neither favourite nor built in. */
    fun duplicated(now: Instant, newId: () -> String): Recipe = copy(
        id = newId(),
        name = "$name (copie)",
        createdAt = now,
        updatedAt = now,
        isBuiltIn = false,
        isFavorite = false,
        ingredients = ingredients.map { it.copy(id = newId()) },
    )
}
