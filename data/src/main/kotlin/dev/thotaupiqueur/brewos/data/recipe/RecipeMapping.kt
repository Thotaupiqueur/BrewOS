package dev.thotaupiqueur.brewos.data.recipe

import dev.thotaupiqueur.brewos.domain.recipe.ProcessParameters
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import java.time.Instant
import java.time.LocalDate

/** Dates are stored to the millisecond. */
internal fun Recipe.toEntity() = RecipeEntity(
    id = id,
    name = name,
    summary = summary,
    styleLabel = styleLabel,
    referenceStyleId = referenceStyleId,
    packagedVolumeLiters = packagedVolumeLiters,
    fermenterVolumeLiters = fermenterVolumeLiters,
    plannedDurationHours = plannedDurationHours,
    difficulty = difficulty?.name,
    notes = notes,
    isFavorite = isFavorite,
    isBuiltIn = isBuiltIn,
    createdAtEpochMillis = createdAt.toEpochMilli(),
    updatedAtEpochMillis = updatedAt.toEpochMilli(),
    mashTemperatureC = process.mashTemperatureC,
    mashDurationMinutes = process.mashDurationMinutes,
    mashOutTemperatureC = process.mashOutTemperatureC,
    boilDurationMinutes = process.boilDurationMinutes,
    fermentationTemperatureMinC = process.fermentationTemperatureMinC,
    fermentationTemperatureMaxC = process.fermentationTemperatureMaxC,
    targetOriginalGravity = targets.originalGravity,
    targetFinalGravityMin = targets.finalGravityMin,
    targetFinalGravityMax = targets.finalGravityMax,
)

internal fun Recipe.toIngredientEntities() = ingredients.mapIndexed { position, line ->
    RecipeIngredientEntity(
        id = line.id,
        recipeId = id,
        position = position,
        kind = line.kind.name,
        catalogId = line.catalogId,
        name = line.name,
        amount = line.amount,
        unit = line.unit.name,
        stage = line.stage.name,
        timingMinutes = line.timingMinutes,
        temperatureC = line.temperatureC,
        durationDays = line.durationDays,
        alphaAcidPercent = line.alphaAcidPercent,
        note = line.note,
        extractDryBasisPercent = line.extractDryBasisPercent,
        moisturePercent = line.moisturePercent,
        colorEbc = line.colorEbc,
        attenuationPercent = line.attenuationPercent,
        propertiesSource = line.propertiesSource,
        yeastForm = line.yeastForm?.name,
        packageCount = line.packageCount,
        cellsPerPackageBillions = line.cellsPerPackageBillions,
        manufacturedOn = line.manufacturedOn?.toString(),
        starterVolumeLiters = line.starterVolumeLiters,
        starterGravity = line.starterGravity,
    )
}

/** Throws [IllegalArgumentException] on an unknown stored value. */
internal fun RecipeWithIngredients.toDomain(): Recipe = with(recipe) {
    Recipe(
        id = id,
        name = name,
        createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
        updatedAt = Instant.ofEpochMilli(updatedAtEpochMillis),
        summary = summary,
        styleLabel = styleLabel,
        referenceStyleId = referenceStyleId,
        packagedVolumeLiters = packagedVolumeLiters,
        fermenterVolumeLiters = fermenterVolumeLiters,
        plannedDurationHours = plannedDurationHours,
        difficulty = difficulty?.let { enumValueOf(it) },
        notes = notes,
        isFavorite = isFavorite,
        isBuiltIn = isBuiltIn,
        process = ProcessParameters(
            mashTemperatureC = mashTemperatureC,
            mashDurationMinutes = mashDurationMinutes,
            mashOutTemperatureC = mashOutTemperatureC,
            boilDurationMinutes = boilDurationMinutes,
            fermentationTemperatureMinC = fermentationTemperatureMinC,
            fermentationTemperatureMaxC = fermentationTemperatureMaxC,
        ),
        targets = RecipeTargets(targetOriginalGravity, targetFinalGravityMin, targetFinalGravityMax),
        ingredients = ingredients.sortedBy { it.position }.map { it.toDomain() },
    )
}

private fun RecipeIngredientEntity.toDomain() = RecipeIngredient(
    id = id,
    kind = enumValueOf(kind),
    name = name,
    stage = enumValueOf(stage),
    catalogId = catalogId,
    amount = amount,
    unit = enumValueOf(unit),
    timingMinutes = timingMinutes,
    temperatureC = temperatureC,
    durationDays = durationDays,
    alphaAcidPercent = alphaAcidPercent,
    note = note,
    extractDryBasisPercent = extractDryBasisPercent,
    moisturePercent = moisturePercent,
    colorEbc = colorEbc,
    attenuationPercent = attenuationPercent,
    propertiesSource = propertiesSource,
    yeastForm = yeastForm?.let { enumValueOf<YeastPitchForm>(it) },
    packageCount = packageCount,
    cellsPerPackageBillions = cellsPerPackageBillions,
    manufacturedOn = manufacturedOn?.let(LocalDate::parse),
    starterVolumeLiters = starterVolumeLiters,
    starterGravity = starterGravity,
)
