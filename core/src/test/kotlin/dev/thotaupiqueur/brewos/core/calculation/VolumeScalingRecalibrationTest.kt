package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.units.Gravity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeScalingRecalibrationTest {
    /** Illustrative test values, not data about any real equipment. */
    private val volumes = WaterVolumeInput(
        fermenterVolume = Volume.liters(20.0),
        grainMass = Mass.kilograms(5.0),
        boilMinutes = 90,
        kettleHopMass = Mass.grams(100.0),
        evaporationLitersPerHour = sourced(3.0),
        coolingShrinkagePercent = sourced(4.0),
        kettleLossLiters = sourced(1.5),
        grainAbsorptionLitersPerKg = sourced(1.0),
        mashLossLiters = sourced(0.5),
        hopAbsorptionLitersPerKg = sourced(5.0),
        fermenterLossLiters = sourced(2.0),
    )

    @Test
    fun volumesAreChainedBackwardsFromTheFermenter() {
        val result = WaterVolumeCalculator().calculate(volumes).computed().value
        assertEquals(22.0, result.cooledPostBoil.liters, 1e-9)
        assertEquals(22.0 / 0.96, result.hotPostBoil.liters, 1e-9)
        assertEquals(22.0 / 0.96 + 4.5, result.preBoil.liters, 1e-9)
        assertEquals(22.0 / 0.96 + 4.5 + 5.0 + 0.5, result.totalWater.liters, 1e-9)
        assertEquals(18.0, checkNotNull(result.expectedPackaged).liters, 1e-9)
    }

    @Test
    fun theFermenterLossIsOptional() {
        val result = WaterVolumeCalculator().calculate(volumes.copy(fermenterLossLiters = null)).computed().value
        assertNull(result.expectedPackaged)
    }

    @Test
    fun hopAbsorptionIsOnlyRequiredWithKettleHops() {
        val without = volumes.copy(kettleHopMass = Mass.ZERO, hopAbsorptionLitersPerKg = null)
        assertEquals(21.5, WaterVolumeCalculator().calculate(without).computed().value.cooledPostBoil.liters, 1e-9)
        assertEquals(
            listOf("volumes.hopAbsorption"),
            WaterVolumeCalculator().calculate(volumes.copy(hopAbsorptionLitersPerKg = null)).missingKeys(),
        )
    }

    @Test
    fun unsourcedAndAbsentValuesAreAllListed() {
        val keys = WaterVolumeCalculator().calculate(
            volumes.copy(boilMinutes = null, evaporationLitersPerHour = unsourced(3.0), kettleLossLiters = null),
        ).missingKeys()
        assertEquals(listOf("volumes.boilMinutes", "volumes.evaporation.source", "volumes.kettleLoss"), keys)
    }

    @Test
    fun invalidShrinkage() {
        invalidFields { WaterVolumeCalculator().calculate(volumes.copy(coolingShrinkagePercent = sourced(100.0))) }
    }

    // Scaling

    private val items = listOf(
        ScaleItem("grain", "Pilsner", 4.0, followsEfficiency = true),
        ScaleItem("hop", "Citra", 20.0),
        ScaleItem("yuzu", "Yuzu", null),
    )

    @Test
    fun volumeOnlyScalingKeepsUndefinedAmountsUndefined() {
        val result = ScalingCalculator().calculate(
            ScaleInput(items, Volume.liters(20.0), Volume.liters(30.0)),
        ).computed().value
        assertEquals(6.0, checkNotNull(result.amounts["grain"]), 1e-9)
        assertEquals(30.0, checkNotNull(result.amounts["hop"]), 1e-9)
        assertNull(result.amounts.getValue("yuzu"))
    }

    @Test
    fun efficiencyOnlyAffectsGrain() {
        val result = ScalingCalculator().calculate(
            ScaleInput(items, Volume.liters(20.0), Volume.liters(20.0), sourced(75.0), sourced(60.0)),
        ).computed().value
        assertEquals(5.0, checkNotNull(result.amounts["grain"]), 1e-9)
        assertEquals(20.0, checkNotNull(result.amounts["hop"]), 1e-9)
    }

    @Test
    fun scalingListsMissingInputs() {
        assertEquals(
            listOf("scaling.fromVolume", "scaling.toEfficiency"),
            ScalingCalculator().calculate(ScaleInput(items, null, Volume.liters(20.0), sourced(75.0), null))
                .missingKeys(),
        )
    }

    // Recalibration

    @Test
    fun evaporationFromTwoMeasuredVolumes() {
        val rate = EvaporationCalibration().calculate(
            EvaporationMeasurement(Volume.liters(28.0), Volume.liters(23.5), 90),
        ).computed().value
        assertEquals(3.0, rate, 1e-9)
    }

    @Test
    fun efficiencyIsTheInverseOfTheGravityCalculation() {
        val grain = Fermentable("a", "a", Mass.kilograms(5.0), sourced(80.0), sourced(4.0))
        val estimate = GravityCalculator().calculate(
            GravityInput(listOf(grain), sourced(68.0), Volume.liters(20.0)),
        ).computed().value
        val percent = EfficiencyCalibration().calculate(
            EfficiencyMeasurement(estimate.originalGravity, Volume.liters(20.0), estimate.potentialPointLiters),
        ).computed().value
        assertEquals(68.0, percent, 1e-9)
    }

    @Test
    fun impossibleMeasurementsAreRejected() {
        invalidFields {
            EvaporationCalibration().calculate(EvaporationMeasurement(Volume.liters(20.0), Volume.liters(25.0), 60))
        }
        invalidFields {
            EfficiencyCalibration().calculate(
                EfficiencyMeasurement(Gravity.specificGravity(1.100), Volume.liters(20.0), 1000.0),
            )
        }
        assertEquals(
            listOf("calibration.preBoil", "calibration.postBoil", "calibration.minutes"),
            EvaporationCalibration().calculate(EvaporationMeasurement(null, null, null)).missingKeys(),
        )
    }
}
