package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Volume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class YeastPitchCalculatorTest {
    private val calculator = YeastPitchCalculator()

    private fun input(
        packages: Int? = 2,
        cells: Double? = 100.0,
        sourcedCells: Boolean = true,
        volume: Double? = 20.0,
        gravity: Gravity? = Gravity.specificGravity(1.048),
    ) = YeastPitchInput(
        packageCount = packages,
        cellsPerPackageBillions = cells?.let { if (sourcedCells) sourced(it) else unsourced(it) },
        volume = volume?.let(Volume::liters),
        originalGravity = gravity,
    )

    @Test
    fun theLabelledCellsAreThePackagesTimesTheCellsPerPackage() {
        assertEquals(200.0, calculator.labelledCells(input()).computed().value, 1e-9)
    }

    /** By hand: 120 billion cells in 20 000 mL of a 12 °P wort is 120 000 / (20 000 × 12) = 0.5. */
    @Test
    fun thePitchRateIsTheDefinitionInMillionCellsPerMillilitrePerDegreePlato() {
        val result = calculator.calculate(
            input(packages = 1, cells = 120.0, gravity = Gravity.plato(12.0)),
        ).computed()

        // The two ASBC approximations (Plato to SG, then SG to Plato) agree to about 0.01 °P.
        assertEquals(0.5, result.value, 1e-3)
    }

    /** 1.048 is 11.91 °P (ASBC polynomial): 200 000 / (20 000 × 11.91) = 0.8396. */
    @Test
    fun aGravityIsConvertedToPlato() {
        assertEquals(0.8396, calculator.calculate(input()).computed().value, 5e-4)
    }

    @Test
    fun everyMissingInputIsListedAndAnUnsourcedCellCountIsMissing() {
        assertEquals(
            listOf("yeast.packageCount", "yeast.cellsPerPackage.source", "yeast.volume", "yeast.originalGravity"),
            calculator.calculate(input(packages = null, sourcedCells = false, volume = null, gravity = null))
                .missingKeys(),
        )
    }

    @Test
    fun zeroPackagesOrCellsAreRejected() {
        assertEquals(listOf("yeast.packageCount"), invalidFields { calculator.calculate(input(packages = 0)) })
        assertEquals(listOf("yeast.cellsPerPackage"), invalidFields { calculator.calculate(input(cells = -1.0)) })
    }

    @Test
    fun theExplanationSaysTheCellsAreThoseOfTheLabelAndNoTargetIsProposed() {
        val explanation = calculator.calculate(input()).computed().explanation

        assertTrue(explanation.limitations.any { "viabilité" in it })
        assertTrue(explanation.limitations.any { "aucun taux cible" in it })
        assertTrue(explanation.references.contains(testSource))
    }

    @Test
    fun viabilityAndStarterGrowthAreNeverEstimated() {
        assertEquals(listOf("yeast.viability.model"), calculator.viability(LocalDate.of(2026, 1, 1)).missingKeys())
        assertEquals(listOf("yeast.starter.model"), calculator.starterGrowth().missingKeys())
    }

    @Test
    fun theAgeIsCountedInDaysFromTheManufacturingDate() {
        assertEquals(31L, YeastPitchCalculator.ageInDays(LocalDate.of(2026, 10, 28), LocalDate.of(2026, 11, 28)))
        assertEquals(null, YeastPitchCalculator.ageInDays(null, LocalDate.of(2026, 11, 28)))
        assertEquals(null, YeastPitchCalculator.ageInDays(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 11, 28)))
    }
}
