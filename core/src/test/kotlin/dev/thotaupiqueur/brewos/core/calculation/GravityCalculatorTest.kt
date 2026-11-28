package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GravityCalculatorTest {
    private val calculator = GravityCalculator()
    private val gallon = Volume.gallonsUs(1.0)

    private fun grain(
        id: String,
        mass: Mass? = Mass.pounds(1.0),
        extract: SourcedValue? = sourced(100.0),
        moisture: SourcedValue? = sourced(0.0),
    ) = Fermentable(id, id, mass, extract, moisture)

    private fun input(vararg grains: Fermentable) =
        GravityInput(grains.toList(), efficiencyPercent = sourced(100.0), volume = gallon)

    @Test
    fun onePoundOfSucroseInOneGallonIs1046() {
        // Palmer, How to Brew, chapter 18: the sucrose reference.
        val estimate = calculator.calculate(input(grain("sucre"))).computed().value
        assertEquals(1.046, estimate.originalGravity.specificGravity, 1e-6)
    }

    @Test
    fun palmerTwoRowExample() {
        // Same chapter: 81.7 % dry basis extract gives a maximum of about 37 points per pound per gallon.
        val estimate = calculator.calculate(input(grain("2 rangs", extract = sourced(81.7)))).computed().value
        assertEquals(37.0, estimate.originalGravity.points, 0.6)
    }

    @Test
    fun moistureAndEfficiencyBothReduceThePoints() {
        val result = calculator.calculate(
            GravityInput(listOf(grain("a", moisture = sourced(4.0))), sourced(75.0), gallon),
        ).computed()
        assertEquals(46 * 0.96 * 0.75, result.value.originalGravity.points, 1e-6)
        assertTrue(result.explanation.references.contains(testSource))
        assertTrue(result.explanation.references.contains(BrewingReferences.PALMER_EXTRACT))
    }

    @Test
    fun potentialIgnoresEfficiency() {
        val estimate = calculator.calculate(
            GravityInput(listOf(grain("a")), sourced(50.0), gallon),
        ).computed().value
        assertEquals(46 * Volume.LITERS_PER_US_GALLON, estimate.potentialPointLiters, 1e-6)
    }

    @Test
    fun everyMissingInputIsListed() {
        val keys = calculator.calculate(
            GravityInput(
                listOf(grain("a", mass = null, extract = null, moisture = unsourced(4.0))),
                efficiencyPercent = null,
                volume = null,
            ),
        ).missingKeys()
        assertEquals(
            listOf("gravity.mass.a", "gravity.extract.a", "gravity.moisture.a.source", "gravity.efficiency", "gravity.volume"),
            keys,
        )
    }

    @Test
    fun aBlankSourceTitleIsNoSource() {
        val blank = SourcedValue(80.0, testSource.copy(title = "  "))
        val keys = calculator.calculate(input(grain("a", extract = blank))).missingKeys()
        assertEquals(listOf("gravity.extract.a.source"), keys)
    }

    @Test
    fun noFermentableIsNotCalculable() {
        assertEquals(listOf("gravity.fermentables"), calculator.calculate(input()).missingKeys())
    }

    @Test
    fun invalidValuesTakePrecedence() {
        val fields = invalidFields {
            calculator.calculate(
                GravityInput(
                    listOf(grain("a", mass = Mass.kilograms(-1.0), extract = sourced(120.0))),
                    efficiencyPercent = sourced(0.0),
                    volume = null,
                ),
            )
        }
        assertEquals(listOf("gravity.mass.a", "gravity.extract.a", "gravity.efficiency"), fields)
    }

    // Final gravity

    @Test
    fun finalGravityFollowsTheAttenuationRange() {
        val range = FinalGravityCalculator().calculate(
            FinalGravityInput(Gravity.specificGravity(1.050), sourcedRange(78.0, 82.0)),
        ).computed().value
        assertEquals(1.009, range.low.specificGravity, 1e-9)
        assertEquals(1.011, range.high.specificGravity, 1e-9)
    }

    @Test
    fun aSingleBoundIsNotAnAttenuation() {
        val keys = FinalGravityCalculator().calculate(
            FinalGravityInput(Gravity.specificGravity(1.050), sourcedRange(78.0, null)),
        ).missingKeys()
        assertEquals(listOf("finalGravity.attenuation.max"), keys)
    }

    @Test
    fun finalGravityNeedsGravityAndSourcedAttenuation() {
        val keys = FinalGravityCalculator().calculate(FinalGravityInput(null, null)).missingKeys()
        assertEquals(listOf("finalGravity.originalGravity", "finalGravity.attenuation"), keys)
    }

    // Alcohol

    @Test
    fun alcoholWithTheStandardFactor() {
        val abv = AbvCalculator().calculate(
            AbvInput(Gravity.specificGravity(1.055), Gravity.specificGravity(1.012), Gravity.specificGravity(1.012)),
        ).computed().value
        assertEquals(5.64375, checkNotNull(abv.min), 1e-6)
        assertEquals(checkNotNull(abv.min), checkNotNull(abv.max), 1e-12)
    }

    @Test
    fun alcoholRangeIsOrdered() {
        val abv = AbvCalculator().calculate(
            AbvInput(Gravity.specificGravity(1.050), Gravity.specificGravity(1.009), Gravity.specificGravity(1.011)),
        ).computed().value
        assertEquals(0.039 * 131.25, checkNotNull(abv.min), 1e-6)
        assertEquals(0.041 * 131.25, checkNotNull(abv.max), 1e-6)
    }

    @Test
    fun alcoholNeedsBothGravitiesAndRejectsAnInvertedPair() {
        assertEquals(
            listOf("abv.originalGravity", "abv.finalGravity"),
            AbvCalculator().calculate(AbvInput(null, null, null)).missingKeys(),
        )
        invalidFields {
            AbvCalculator().calculate(
                AbvInput(Gravity.specificGravity(1.010), Gravity.specificGravity(1.050), Gravity.specificGravity(1.050)),
            )
        }
    }
}
