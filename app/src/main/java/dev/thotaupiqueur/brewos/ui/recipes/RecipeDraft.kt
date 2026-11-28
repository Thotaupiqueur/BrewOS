package dev.thotaupiqueur.brewos.ui.recipes

import dev.thotaupiqueur.brewos.domain.recipe.ProcessParameters
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeDifficulty
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets

/** The numeric fields of the recipe editor, typed in base units: L, °C, minutes, hours, SG. */
enum class EditorField(
    val label: String,
    internal val rule: NumberRule,
) {
    PACKAGED_VOLUME("Volume conditionné", NumberRule(0.1, 1000.0, "L")),
    FERMENTER_VOLUME("Volume fermenté", NumberRule(0.1, 1000.0, "L")),
    DURATION("Durée prévue", NumberRule(0.0, 1000.0, "h")),
    MASH_TEMPERATURE("Température d'empâtage", NumberRule(0.0, 100.0, "°C")),
    MASH_DURATION("Durée d'empâtage", NumberRule(0.0, 1000.0, "min", wholeNumber = true)),
    MASH_OUT("Mash-out", NumberRule(0.0, 100.0, "°C")),
    BOIL("Ébullition", NumberRule(0.0, 1000.0, "min", wholeNumber = true)),
    FERMENTATION_MIN("Fermentation, minimum", NumberRule(0.0, 100.0, "°C")),
    FERMENTATION_MAX("Fermentation, maximum", NumberRule(0.0, 100.0, "°C")),
    ORIGINAL_GRAVITY("Densité initiale", NumberRule(0.990, 1.200, isGravity = true)),
    FINAL_GRAVITY_MIN("Densité finale, minimum", NumberRule(0.990, 1.200, isGravity = true)),
    FINAL_GRAVITY_MAX("Densité finale, maximum", NumberRule(0.990, 1.200, isGravity = true)),
    ;

    val unit: String get() = if (rule.isGravity) "SG" else rule.unit

    /** Name used in the error map for the one mandatory text field. */
    companion object {
        val NAME: Any = "name"
    }
}

/** What the editor holds. A blank field stays "not defined": no default value is invented. */
data class RecipeDraft(
    val name: String = "",
    val summary: String = "",
    val styleLabel: String = "",
    val referenceStyleId: String? = null,
    val difficulty: RecipeDifficulty? = null,
    val packagedVolume: String = "",
    val fermenterVolume: String = "",
    val duration: String = "",
    val mashTemperature: String = "",
    val mashDuration: String = "",
    val mashOut: String = "",
    val boil: String = "",
    val fermentationMin: String = "",
    val fermentationMax: String = "",
    val originalGravity: String = "",
    val finalGravityMin: String = "",
    val finalGravityMax: String = "",
    val notes: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
) {
    fun text(field: EditorField): String = when (field) {
        EditorField.PACKAGED_VOLUME -> packagedVolume
        EditorField.FERMENTER_VOLUME -> fermenterVolume
        EditorField.DURATION -> duration
        EditorField.MASH_TEMPERATURE -> mashTemperature
        EditorField.MASH_DURATION -> mashDuration
        EditorField.MASH_OUT -> mashOut
        EditorField.BOIL -> boil
        EditorField.FERMENTATION_MIN -> fermentationMin
        EditorField.FERMENTATION_MAX -> fermentationMax
        EditorField.ORIGINAL_GRAVITY -> originalGravity
        EditorField.FINAL_GRAVITY_MIN -> finalGravityMin
        EditorField.FINAL_GRAVITY_MAX -> finalGravityMax
    }

    fun withText(field: EditorField, text: String): RecipeDraft = when (field) {
        EditorField.PACKAGED_VOLUME -> copy(packagedVolume = text)
        EditorField.FERMENTER_VOLUME -> copy(fermenterVolume = text)
        EditorField.DURATION -> copy(duration = text)
        EditorField.MASH_TEMPERATURE -> copy(mashTemperature = text)
        EditorField.MASH_DURATION -> copy(mashDuration = text)
        EditorField.MASH_OUT -> copy(mashOut = text)
        EditorField.BOIL -> copy(boil = text)
        EditorField.FERMENTATION_MIN -> copy(fermentationMin = text)
        EditorField.FERMENTATION_MAX -> copy(fermentationMax = text)
        EditorField.ORIGINAL_GRAVITY -> copy(originalGravity = text)
        EditorField.FINAL_GRAVITY_MIN -> copy(finalGravityMin = text)
        EditorField.FINAL_GRAVITY_MAX -> copy(finalGravityMax = text)
    }

    /** Keys are [EditorField] values, or [EditorField.NAME]. Messages are in French. */
    fun errors(): Map<Any, String> = buildMap {
        if (name.isBlank()) put(EditorField.NAME, "Le nom est obligatoire.")
        EditorField.entries.forEach { field ->
            field.rule.problem(text(field))?.let { put(field, it) }
        }
    }

    /** [original] with the typed values, or null while a field is invalid. */
    fun toRecipe(original: Recipe): Recipe? {
        if (errors().isNotEmpty()) return null
        fun number(field: EditorField) = NumberInput.parse(text(field))
        fun whole(field: EditorField) = number(field)?.toInt()
        return original.copy(
            name = name.trim(),
            summary = summary.trim(),
            styleLabel = styleLabel.trim(),
            referenceStyleId = referenceStyleId,
            difficulty = difficulty,
            notes = notes.trim(),
            packagedVolumeLiters = number(EditorField.PACKAGED_VOLUME),
            fermenterVolumeLiters = number(EditorField.FERMENTER_VOLUME),
            plannedDurationHours = number(EditorField.DURATION),
            process = ProcessParameters(
                mashTemperatureC = number(EditorField.MASH_TEMPERATURE),
                mashDurationMinutes = whole(EditorField.MASH_DURATION),
                mashOutTemperatureC = number(EditorField.MASH_OUT),
                boilDurationMinutes = whole(EditorField.BOIL),
                fermentationTemperatureMinC = number(EditorField.FERMENTATION_MIN),
                fermentationTemperatureMaxC = number(EditorField.FERMENTATION_MAX),
            ),
            targets = RecipeTargets(
                originalGravity = number(EditorField.ORIGINAL_GRAVITY),
                finalGravityMin = number(EditorField.FINAL_GRAVITY_MIN),
                finalGravityMax = number(EditorField.FINAL_GRAVITY_MAX),
            ),
            ingredients = ingredients,
        )
    }

    companion object {
        fun of(recipe: Recipe) = RecipeDraft(
            name = recipe.name,
            summary = recipe.summary,
            styleLabel = recipe.styleLabel,
            referenceStyleId = recipe.referenceStyleId,
            difficulty = recipe.difficulty,
            packagedVolume = NumberInput.text(recipe.packagedVolumeLiters),
            fermenterVolume = NumberInput.text(recipe.fermenterVolumeLiters),
            duration = NumberInput.text(recipe.plannedDurationHours),
            mashTemperature = NumberInput.text(recipe.process.mashTemperatureC),
            mashDuration = recipe.process.mashDurationMinutes?.toString().orEmpty(),
            mashOut = NumberInput.text(recipe.process.mashOutTemperatureC),
            boil = recipe.process.boilDurationMinutes?.toString().orEmpty(),
            fermentationMin = NumberInput.text(recipe.process.fermentationTemperatureMinC),
            fermentationMax = NumberInput.text(recipe.process.fermentationTemperatureMaxC),
            originalGravity = NumberInput.gravityText(recipe.targets.originalGravity),
            finalGravityMin = NumberInput.gravityText(recipe.targets.finalGravityMin),
            finalGravityMax = NumberInput.gravityText(recipe.targets.finalGravityMax),
            notes = recipe.notes,
            ingredients = recipe.ingredients,
        )
    }
}
