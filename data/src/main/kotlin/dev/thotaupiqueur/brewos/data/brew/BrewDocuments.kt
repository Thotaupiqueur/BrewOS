package dev.thotaupiqueur.brewos.data.brew

import dev.thotaupiqueur.brewos.core.calculation.SaltAddition
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.ValueRange
import dev.thotaupiqueur.brewos.core.water.WaterIon
import dev.thotaupiqueur.brewos.domain.brew.BrewSession
import dev.thotaupiqueur.brewos.domain.brew.BrewStep
import dev.thotaupiqueur.brewos.domain.brew.Conditioning
import dev.thotaupiqueur.brewos.domain.brew.FermentationEntry
import dev.thotaupiqueur.brewos.domain.brew.Measurement
import dev.thotaupiqueur.brewos.domain.brew.MeasurementKind
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentField
import dev.thotaupiqueur.brewos.domain.equipment.EquipmentProfile
import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.domain.progress.BadgeRecord
import dev.thotaupiqueur.brewos.domain.progress.BrewerProgress
import dev.thotaupiqueur.brewos.domain.recipe.ProcessParameters
import dev.thotaupiqueur.brewos.domain.recipe.Recipe
import dev.thotaupiqueur.brewos.domain.recipe.RecipeBrewSettings
import dev.thotaupiqueur.brewos.domain.recipe.RecipeIngredient
import dev.thotaupiqueur.brewos.domain.recipe.RecipeTargets
import dev.thotaupiqueur.brewos.domain.recipe.YeastPitchForm
import dev.thotaupiqueur.brewos.domain.water.WaterImportRecord
import dev.thotaupiqueur.brewos.domain.water.WaterObservation
import dev.thotaupiqueur.brewos.domain.water.WaterProfile
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.Serializable

/*
 * Serialized form of the brewing data, used both by the database documents and by the backup file.
 * A published field is never renamed or removed: a change means a new format number and its reader.
 * Enumerations are written under the name of their values. Reading throws on an unknown value or a
 * malformed date; nothing is replaced by a default.
 */

@Serializable
internal data class SourceDocument(
    val title: String,
    val reliability: String,
    val reference: String? = null,
    val url: String? = null,
    val verifiedOn: String? = null,
) {
    fun toDomain() = DataSource(
        title, enumValueOf(reliability), reference, url, verifiedOn?.let(LocalDate::parse),
    )

    companion object {
        fun of(source: DataSource) = SourceDocument(
            source.title, source.reliability.name, source.reference, source.url, source.verifiedOn?.toString(),
        )
    }
}

@Serializable
internal data class ValueDocument(val value: Double, val source: SourceDocument? = null) {
    fun toDomain() = SourcedValue(value, source?.toDomain())

    companion object {
        fun of(value: SourcedValue) = ValueDocument(value.value, value.source?.let(SourceDocument::of))
    }
}

private fun SourcedValue.toDocument() = ValueDocument.of(this)

@Serializable
internal data class EquipmentDocument(
    val id: String,
    val name: String,
    val technique: String? = null,
    val values: Map<String, ValueDocument>,
    val updatedAt: String,
) {
    fun toDomain() = EquipmentProfile(
        id = id,
        name = name,
        technique = technique?.let { enumValueOf(it) },
        values = values.entries.associate { enumValueOf<EquipmentField>(it.key) to it.value.toDomain() },
        updatedAt = Instant.parse(updatedAt),
    )

    companion object {
        fun of(equipment: EquipmentProfile) = with(equipment) {
            EquipmentDocument(
                id, name, technique?.name,
                values.entries.associate { it.key.name to it.value.toDocument() },
                updatedAt.toString(),
            )
        }
    }
}

@Serializable
internal data class ObservationDocument(
    val parameter: String,
    val publishedText: String,
    val unitCode: String,
    val sampledAt: String,
    val sampleCode: String,
    val analysisPlaceCode: String? = null,
) {
    fun toDomain(): WaterObservation {
        Instant.parse(sampledAt) // Refuses a malformed date.
        return WaterObservation(
            enumValueOf(parameter), publishedText, unitCode, sampledAt, sampleCode, analysisPlaceCode,
        )
    }

    companion object {
        fun of(observation: WaterObservation) = with(observation) {
            ObservationDocument(parameter.name, publishedText, unitCode, sampledAt, sampleCode, analysisPlaceCode)
        }
    }
}

@Serializable
internal data class ImportRecordDocument(
    val source: SourceDocument,
    val consultedOn: String,
    val listedYear: Int? = null,
    val supplySince: String? = null,
    val observations: List<ObservationDocument>,
) {
    fun toDomain() = WaterImportRecord(
        source.toDomain(), LocalDate.parse(consultedOn), listedYear, supplySince, observations.map { it.toDomain() },
    )

    companion object {
        fun of(record: WaterImportRecord) = with(record) {
            ImportRecordDocument(
                SourceDocument.of(source), consultedOn.toString(), listedYear, supplySince,
                observations.map(ObservationDocument::of),
            )
        }
    }
}

@Serializable
internal data class WaterDocument(
    val id: String,
    val name: String,
    val commune: String? = null,
    val communeCode: String? = null,
    val district: String? = null,
    val networkCode: String? = null,
    val networkName: String? = null,
    val ions: Map<String, ValueDocument>,
    val alkalinity: ValueDocument? = null,
    val hardness: ValueDocument? = null,
    val ph: ValueDocument? = null,
    val notes: String,
    /** Added by document format 2 and backup version 3. */
    val importRecord: ImportRecordDocument? = null,
) {
    fun toDomain() = WaterProfile(
        id, name, commune, communeCode, district, networkCode, networkName,
        ions.entries.associate { enumValueOf<WaterIon>(it.key) to it.value.toDomain() },
        alkalinity?.toDomain(), hardness?.toDomain(), ph?.toDomain(), notes, importRecord?.toDomain(),
    )

    companion object {
        fun of(water: WaterProfile) = with(water) {
            WaterDocument(
                id, name, commune, communeCode, district, networkCode, networkName,
                ions.entries.associate { it.key.name to it.value.toDocument() },
                alkalinityFrenchDegrees?.toDocument(), totalHardnessFrenchDegrees?.toDocument(),
                ph?.toDocument(), notes, importRecord?.let(ImportRecordDocument::of),
            )
        }
    }
}

@Serializable
internal data class SaltDocument(val salt: String, val grams: Double? = null)

@Serializable
internal data class SettingsDocument(
    val recipeId: String,
    val equipmentId: String? = null,
    val yeastSurcharge: ValueDocument? = null,
    val targetCo2Volumes: Double? = null,
    val carbonationTemperatureC: Double? = null,
    val waterProfileId: String? = null,
    val salts: List<SaltDocument>,
    val saltWaterLiters: Double? = null,
) {
    fun toDomain() = RecipeBrewSettings(
        recipeId, equipmentId, yeastSurcharge?.toDomain(), targetCo2Volumes, carbonationTemperatureC,
        waterProfileId, salts.map { SaltAddition(enumValueOf(it.salt), it.grams) }, saltWaterLiters,
    )

    companion object {
        fun of(settings: RecipeBrewSettings) = with(settings) {
            SettingsDocument(
                recipeId, equipmentId, yeastSurcharge?.toDocument(), targetCo2Volumes, carbonationTemperatureC,
                waterProfileId, salts.map { SaltDocument(it.salt.name, it.grams) }, saltWaterLiters,
            )
        }
    }
}

@Serializable
internal data class BadgeRecordDocument(val badge: String, val obtainedOn: String)

/** Added by backup version 5: default equipment and water, and the first date of each badge. */
@Serializable
internal data class ProgressDocument(
    val defaultEquipmentId: String? = null,
    val defaultWaterId: String? = null,
    val badges: List<BadgeRecordDocument> = emptyList(),
) {
    fun toDomain() = BrewerProgress(
        defaultEquipmentId,
        defaultWaterId,
        badges.map { BadgeRecord(enumValueOf<Badge>(it.badge), LocalDate.parse(it.obtainedOn)) },
    )

    companion object {
        fun of(progress: BrewerProgress) = with(progress) {
            ProgressDocument(
                defaultEquipmentId,
                defaultWaterId,
                badges.map { BadgeRecordDocument(it.badge.name, it.obtainedOn.toString()) },
            )
        }
    }
}

@Serializable
internal data class IngredientDocument(
    val id: String,
    val kind: String,
    val name: String,
    val stage: String,
    val catalogId: String? = null,
    val amount: Double? = null,
    val unit: String,
    val timingMinutes: Int? = null,
    val temperatureC: Double? = null,
    val durationDays: Double? = null,
    val alphaAcidPercent: Double? = null,
    val note: String? = null,
    val extractDryBasisPercent: Double? = null,
    val moisturePercent: Double? = null,
    val colorEbc: Double? = null,
    val attenuationPercent: Double? = null,
    val propertiesSource: String? = null,
    /** Yeast details, added by backup version 4; absent (null) in older files and documents. */
    val yeastForm: String? = null,
    val packageCount: Int? = null,
    val cellsPerPackageBillions: Double? = null,
    val manufacturedOn: String? = null,
    val starterVolumeLiters: Double? = null,
    val starterGravity: Double? = null,
) {
    val hasYeastDetails: Boolean
        get() = yeastForm != null || packageCount != null || cellsPerPackageBillions != null ||
            manufacturedOn != null || starterVolumeLiters != null || starterGravity != null

    fun toDomain() = RecipeIngredient(
        id, enumValueOf(kind), name, enumValueOf(stage), catalogId, amount, enumValueOf(unit), timingMinutes,
        temperatureC, durationDays, alphaAcidPercent, note, extractDryBasisPercent, moisturePercent, colorEbc,
        attenuationPercent, propertiesSource,
        yeastForm?.let { enumValueOf<YeastPitchForm>(it) }, packageCount, cellsPerPackageBillions,
        manufacturedOn?.let(LocalDate::parse), starterVolumeLiters, starterGravity,
    )

    companion object {
        fun of(line: RecipeIngredient) = with(line) {
            IngredientDocument(
                id, kind.name, name, stage.name, catalogId, amount, unit.name, timingMinutes, temperatureC,
                durationDays, alphaAcidPercent, note, extractDryBasisPercent, moisturePercent, colorEbc,
                attenuationPercent, propertiesSource,
                yeastForm?.name, packageCount, cellsPerPackageBillions, manufacturedOn?.toString(),
                starterVolumeLiters, starterGravity,
            )
        }
    }
}

@Serializable
internal data class ProcessDocument(
    val mashTemperatureC: Double? = null,
    val mashDurationMinutes: Int? = null,
    val mashOutTemperatureC: Double? = null,
    val boilDurationMinutes: Int? = null,
    val fermentationTemperatureMinC: Double? = null,
    val fermentationTemperatureMaxC: Double? = null,
)

@Serializable
internal data class TargetsDocument(
    val originalGravity: Double? = null,
    val finalGravityMin: Double? = null,
    val finalGravityMax: Double? = null,
)

@Serializable
internal data class RecipeDocument(
    val id: String,
    val name: String,
    val createdAt: String,
    val updatedAt: String,
    val summary: String,
    val styleLabel: String,
    val referenceStyleId: String? = null,
    val packagedVolumeLiters: Double? = null,
    val fermenterVolumeLiters: Double? = null,
    val plannedDurationHours: Double? = null,
    val difficulty: String? = null,
    val notes: String,
    val isFavorite: Boolean,
    val isBuiltIn: Boolean,
    val process: ProcessDocument,
    val targets: TargetsDocument,
    val ingredients: List<IngredientDocument>,
) {
    fun toDomain() = Recipe(
        id, name, Instant.parse(createdAt), Instant.parse(updatedAt), summary, styleLabel, referenceStyleId,
        packagedVolumeLiters, fermenterVolumeLiters, plannedDurationHours, difficulty?.let { enumValueOf(it) },
        notes, isFavorite, isBuiltIn,
        with(process) {
            ProcessParameters(
                mashTemperatureC, mashDurationMinutes, mashOutTemperatureC, boilDurationMinutes,
                fermentationTemperatureMinC, fermentationTemperatureMaxC,
            )
        },
        with(targets) { RecipeTargets(originalGravity, finalGravityMin, finalGravityMax) },
        ingredients.map { it.toDomain() },
    )

    companion object {
        fun of(recipe: Recipe) = with(recipe) {
            RecipeDocument(
                id, name, createdAt.toString(), updatedAt.toString(), summary, styleLabel, referenceStyleId,
                packagedVolumeLiters, fermenterVolumeLiters, plannedDurationHours, difficulty?.name, notes,
                isFavorite, isBuiltIn,
                with(process) {
                    ProcessDocument(
                        mashTemperatureC, mashDurationMinutes, mashOutTemperatureC, boilDurationMinutes,
                        fermentationTemperatureMinC, fermentationTemperatureMaxC,
                    )
                },
                with(targets) { TargetsDocument(originalGravity, finalGravityMin, finalGravityMax) },
                ingredients.map(IngredientDocument::of),
            )
        }
    }
}

@Serializable
internal data class StepDocument(
    val id: String,
    val title: String,
    val detail: String,
    val plannedMinutes: Int? = null,
    val startedAt: String? = null,
    val completedAt: String? = null,
)

@Serializable
internal data class RangeDocument(val min: Double? = null, val max: Double? = null)

@Serializable
internal data class MeasurementDocument(
    val id: String,
    val kind: String,
    val value: Double,
    val recordedAt: String,
    val note: String,
)

@Serializable
internal data class FermentationDocument(
    val id: String,
    val recordedAt: String,
    val gravity: Double? = null,
    val temperatureC: Double? = null,
    val note: String,
)

@Serializable
internal data class ConditioningDocument(
    val method: String,
    val startedAt: String,
    val targetCo2Volumes: Double? = null,
    val temperatureC: Double? = null,
    val note: String,
)

@Serializable
internal data class SessionDocument(
    val id: String,
    val recipe: RecipeDocument,
    val equipment: EquipmentDocument? = null,
    val startedAt: String,
    val updatedAt: String,
    val status: String,
    val steps: List<StepDocument>,
    val planned: Map<String, RangeDocument>,
    val measurements: List<MeasurementDocument>,
    val fermentation: List<FermentationDocument>,
    val conditioning: ConditioningDocument? = null,
    val notes: String,
) {
    fun toDomain() = BrewSession(
        id = id,
        recipe = recipe.toDomain(),
        equipment = equipment?.toDomain(),
        startedAt = Instant.parse(startedAt),
        updatedAt = Instant.parse(updatedAt),
        status = enumValueOf(status),
        steps = steps.map {
            BrewStep(
                it.id, it.title, it.detail, it.plannedMinutes,
                it.startedAt?.let(Instant::parse), it.completedAt?.let(Instant::parse),
            )
        },
        planned = planned.entries.associate {
            enumValueOf<MeasurementKind>(it.key) to
                ValueRange(it.value.min, it.value.max)
        },
        measurements = measurements.map {
            Measurement(it.id, enumValueOf(it.kind), it.value, Instant.parse(it.recordedAt), it.note)
        },
        fermentation = fermentation.map {
            FermentationEntry(it.id, Instant.parse(it.recordedAt), it.gravity, it.temperatureC, it.note)
        },
        conditioning = conditioning?.let {
            Conditioning(
                enumValueOf(it.method), Instant.parse(it.startedAt), it.targetCo2Volumes, it.temperatureC, it.note,
            )
        },
        notes = notes,
    )

    companion object {
        fun of(session: BrewSession) = with(session) {
            SessionDocument(
                id = id,
                recipe = RecipeDocument.of(recipe),
                equipment = equipment?.let(EquipmentDocument::of),
                startedAt = startedAt.toString(),
                updatedAt = updatedAt.toString(),
                status = status.name,
                steps = steps.map {
                    StepDocument(
                        it.id, it.title, it.detail, it.plannedMinutes,
                        it.startedAt?.toString(), it.completedAt?.toString(),
                    )
                },
                planned = planned.entries.associate { it.key.name to RangeDocument(it.value.min, it.value.max) },
                measurements = measurements.map {
                    MeasurementDocument(it.id, it.kind.name, it.value, it.recordedAt.toString(), it.note)
                },
                fermentation = fermentation.map {
                    FermentationDocument(it.id, it.recordedAt.toString(), it.gravity, it.temperatureC, it.note)
                },
                conditioning = conditioning?.let {
                    ConditioningDocument(
                        it.method.name, it.startedAt.toString(), it.targetCo2Volumes, it.temperatureC, it.note,
                    )
                },
                notes = notes,
            )
        }
    }
}
