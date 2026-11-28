package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.PressureReference
import dev.thotaupiqueur.brewos.core.units.Temperature
import dev.thotaupiqueur.brewos.core.units.Volume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorYeastCarbonationTest {

    // Colour (Morey)

    /** One pound of a 10 degrees Lovibond grain in one US gallon is 10 MCU. */
    private fun tenMcu(): ColorGrain {
        val srm = 1.3546 * 10 - 0.76
        return ColorGrain("a", "a", Mass.pounds(1.0), sourced(srm * 1.97))
    }

    @Test
    fun moreyAtTenMcu() {
        val estimate = ColorCalculator().calculate(ColorInput(listOf(tenMcu()), Volume.gallonsUs(1.0)))
            .computed().value
        assertEquals(10.0, estimate.maltColorUnits, 1e-9)
        assertEquals(7.2398, estimate.color.srm, 0.0001)
    }

    @Test
    fun colourMissingInputs() {
        val keys = ColorCalculator().calculate(
            ColorInput(listOf(ColorGrain("a", "a", null, unsourced(3.0))), null),
        ).missingKeys()
        assertEquals(listOf("color.mass.a", "color.colour.a.source", "color.volume"), keys)
    }

    // Dry yeast

    private val dose = sourcedRange(50.0, 80.0)

    private fun yeast(gravity: Double?, factor: Double? = null) = YeastDoseInput(
        Volume.liters(20.0),
        dose,
        gravity?.let(Gravity::specificGravity),
        factor?.let { sourced(it) },
    )

    @Test
    fun manufacturerDoseForTwentyLitres() {
        val grams = YeastDoseCalculator().manufacturerDose(Volume.liters(20.0), dose).computed().value
        assertEquals(10.0, checkNotNull(grams.min), 1e-9)
        assertEquals(16.0, checkNotNull(grams.max), 1e-9)
    }

    @Test
    fun noSurchargeUpTo1060() {
        val result = YeastDoseCalculator().calculate(yeast(1.060)).computed().value
        assertFalse(result.surcharged)
        assertEquals(10.0, checkNotNull(result.grams.min), 1e-9)
    }

    @Test
    fun above1060TheRateMustBeSupplied() {
        assertEquals(
            listOf("yeast.surchargeFactor"),
            YeastDoseCalculator().calculate(yeast(1.061)).missingKeys(),
        )
        assertEquals(
            listOf("yeast.surchargeFactor.source"),
            YeastDoseCalculator().calculate(yeast(1.070).copy(surchargeFactor = unsourced(1.25))).missingKeys(),
        )
    }

    @Test
    fun aSuppliedRateIsApplied() {
        val result = YeastDoseCalculator().calculate(yeast(1.070, 1.25)).computed().value
        assertTrue(result.surcharged)
        assertEquals(12.5, checkNotNull(result.grams.min), 1e-9)
        assertEquals(20.0, checkNotNull(result.grams.max), 1e-9)
    }

    @Test
    fun yeastNeedsGravityVolumeAndBothDoseBounds() {
        val keys = YeastDoseCalculator().calculate(
            YeastDoseInput(null, sourcedRange(50.0, null), null, null),
        ).missingKeys()
        assertEquals(listOf("yeast.volume", "yeast.dose.max", "yeast.originalGravity"), keys)
    }

    @Test
    fun aReducingRateIsInvalid() {
        invalidFields { YeastDoseCalculator().calculate(yeast(1.070, 0.8)) }
    }

    // Carbonation

    private fun forced(celsius: Double?, volumes: Double?) = ForcedCarbonationCalculator()
        .calculate(ForcedCarbonationInput(celsius?.let(Temperature::celsius), volumes))

    @Test
    fun forcedCarbonationMatchesTheBrewYourOwnExample() {
        // 2.3 volumes at 46 degrees Fahrenheit: 13 PSI.
        val pressure = ForcedCarbonationCalculator()
            .calculate(ForcedCarbonationInput(Temperature.fahrenheit(46.0), 2.3)).computed().value
        assertEquals(13.0, pressure.psi, 0.1)
        assertEquals(PressureReference.GAUGE, pressure.reference)
    }

    @Test
    fun forcedCarbonationMatchesTheHandoverValues() {
        assertEquals(0.75, forced(4.0, 2.4).computed().value.bars, 0.01)
        assertEquals(0.60, forced(4.0, 2.2).computed().value.bars, 0.01)
    }

    @Test
    fun forcedCarbonationRefusesNegativePressureAndListsMissing() {
        invalidFields { forced(0.0, 0.5) }
        assertEquals(
            listOf("carbonation.temperature", "carbonation.targetVolumes"),
            forced(null, null).missingKeys(),
        )
    }

    private fun priming(fahrenheit: Double, volumes: Double) = PrimingCalculator().calculate(
        PrimingInput(Temperature.fahrenheit(fahrenheit), volumes, Volume.liters(19.0)),
    )

    @Test
    fun primingUsesResidualCarbonDioxideInFahrenheit() {
        val result = priming(68.0, 2.4).computed().value
        assertEquals(0.8615, result.residualVolumes, 0.0001)
        // Stoichiometry: 342.297 g of sucrose give 4 mol of CO2, one volume is 1 / 22.414 mol per litre.
        val gramsPerLitrePerVolume = 342.297 / (4 * 22.414)
        assertEquals((2.4 - 0.8615) * gramsPerLitrePerVolume * 19, result.sucroseGrams, 0.05)
    }

    @Test
    fun theSameStoichiometryGivesBrewYourOwnGlucoseFactor() {
        assertEquals(4.01, 180.156 / (2 * PrimingCalculator.MOLAR_VOLUME_LITERS), 0.011)
    }

    @Test
    fun aTargetAlreadyReachedIsInvalid() {
        invalidFields { priming(32.0, 1.0) }
    }
}
