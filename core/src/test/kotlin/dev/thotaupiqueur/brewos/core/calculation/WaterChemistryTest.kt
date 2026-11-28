package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.units.Volume
import dev.thotaupiqueur.brewos.core.water.Salt
import dev.thotaupiqueur.brewos.core.water.WaterIon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterChemistryTest {
    private val calculator = SaltAdditionCalculator()

    private fun perGramPerLitre(salt: Salt) = calculator.calculate(
        SaltInput(emptyMap(), listOf(SaltAddition(salt, 1.0)), Volume.liters(1.0)),
    ).computed().value.added

    @Test
    fun dihydrateFractionsMatchTheHandoverDocument() {
        val chloride = perGramPerLitre(Salt.CALCIUM_CHLORIDE_DIHYDRATE)
        assertEquals(272.6, chloride.getValue(WaterIon.CALCIUM), 0.1)
        assertEquals(482.2, chloride.getValue(WaterIon.CHLORIDE), 0.15)
        val gypsum = perGramPerLitre(Salt.GYPSUM)
        assertEquals(232.8, gypsum.getValue(WaterIon.CALCIUM), 0.1)
        assertEquals(557.9, gypsum.getValue(WaterIon.SULFATE), 0.1)
    }

    @Test
    fun anhydrousAndDihydrateDiffer() {
        val anhydrous = perGramPerLitre(Salt.CALCIUM_CHLORIDE_ANHYDROUS)
        assertEquals(361.1, anhydrous.getValue(WaterIon.CALCIUM), 0.1)
        assertEquals(638.9, anhydrous.getValue(WaterIon.CHLORIDE), 0.1)
    }

    @Test
    fun otherSalts() {
        assertEquals(98.6, perGramPerLitre(Salt.EPSOM).getValue(WaterIon.MAGNESIUM), 0.1)
        assertEquals(393.4, perGramPerLitre(Salt.SODIUM_CHLORIDE).getValue(WaterIon.SODIUM), 0.1)
        assertEquals(726.3, perGramPerLitre(Salt.SODIUM_BICARBONATE).getValue(WaterIon.BICARBONATE), 0.1)
    }

    @Test
    fun anUnknownIonStaysUnknownAfterAnAddition() {
        val result = calculator.calculate(
            SaltInput(
                base = mapOf(WaterIon.CALCIUM to 40.0),
                additions = listOf(SaltAddition(Salt.GYPSUM, 2.0), SaltAddition(Salt.SODIUM_BICARBONATE, 1.0)),
                volume = Volume.liters(20.0),
            ),
        ).computed()
        assertEquals(40 + 232.8 / 10, result.value.resulting.getValue(WaterIon.CALCIUM)!!, 0.05)
        assertNull(result.value.resulting.getValue(WaterIon.SULFATE))
        assertNull(result.value.resulting.getValue(WaterIon.BICARBONATE))
        assertEquals(726.3 / 20, result.value.added.getValue(WaterIon.BICARBONATE), 0.05)
        assertTrue(result.explanation.limitations.any { "Bicarbonates" in it })
    }

    @Test
    fun missingAndInvalidInputs() {
        assertEquals(
            listOf("salts.additions", "salts.volume"),
            calculator.calculate(SaltInput(emptyMap(), emptyList(), null)).missingKeys(),
        )
        assertEquals(
            listOf("salts.grams.GYPSUM"),
            calculator.calculate(SaltInput(emptyMap(), listOf(SaltAddition(Salt.GYPSUM, null)), Volume.liters(1.0)))
                .missingKeys(),
        )
        invalidFields {
            calculator.calculate(
                SaltInput(
                    mapOf(WaterIon.CALCIUM to -1.0),
                    listOf(SaltAddition(Salt.GYPSUM, -2.0)),
                    Volume.liters(0.0),
                ),
            )
        }
    }

    @Test
    fun phIsNeverEstimated() {
        assertEquals(listOf("ph.model"), PhEstimator().calculate(Unit).missingKeys())
    }
}
