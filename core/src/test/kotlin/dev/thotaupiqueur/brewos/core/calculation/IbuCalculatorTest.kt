package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.units.Gravity
import dev.thotaupiqueur.brewos.core.units.Mass
import dev.thotaupiqueur.brewos.core.units.Volume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IbuCalculatorTest {
    private val calculator = IbuCalculator()

    private fun hop(
        id: String,
        use: HopUse = HopUse.BOIL,
        grams: Double? = 30.0,
        alpha: SourcedValue? = sourced(10.0),
        minutes: Int? = 60,
        temperatureC: Double? = null,
    ) = HopAddition(id, id, use, grams?.let(Mass::grams), alpha, minutes, temperatureC)

    private fun input(vararg hops: HopAddition) =
        IbuInput(hops.toList(), Volume.liters(20.0), Gravity.specificGravity(1.050))

    /** Glenn Tinseth's published utilisation table (gravity, minutes, decimal utilisation). */
    @Test
    fun matchesTinsethsPublishedTable() {
        val table = listOf(
            Triple(1.050, 60, 0.231),
            Triple(1.060, 60, 0.211),
            Triple(1.040, 15, 0.125),
            Triple(1.080, 90, 0.188),
            Triple(1.030, 30, 0.212),
            Triple(1.100, 3, 0.018),
        )
        for ((gravity, minutes, expected) in table) {
            val estimate = calculator.calculate(
                IbuInput(listOf(hop("a", minutes = minutes)), Volume.liters(20.0), Gravity.specificGravity(gravity)),
            ).computed().value
            assertEquals("$gravity / $minutes", expected, estimate.contributions.single().utilization, 0.00051)
        }
    }

    @Test
    fun concentrationFollowsTinsethsFormula() {
        // 30 g at 10 % in 20 L is 150 mg/L of added alpha acids; utilisation 0.231 from the table.
        val estimate = calculator.calculate(input(hop("a"))).computed().value
        assertEquals(150 * 0.231, estimate.total, 0.1)
    }

    @Test
    fun whirlpoolIsScaledByTemperature() {
        val boil = calculator.calculate(input(hop("a", minutes = 20))).computed().value.total
        val stand = calculator.calculate(
            input(hop("a", HopUse.WHIRLPOOL, minutes = 20, temperatureC = 78.0)),
        ).computed().value
        // 2.39e11 * exp(-9773 / 351.15), computed independently.
        assertEquals(0.1956, checkNotNull(stand.contributions.single().temperatureFactor), 0.0001)
        assertEquals(boil * 0.1956, stand.total, 0.01)
    }

    @Test
    fun temperatureFactorNeverExceedsBoiling() {
        val estimate = calculator.calculate(
            input(hop("a", HopUse.WHIRLPOOL, temperatureC = 100.0)),
        ).computed().value
        assertEquals(1.0, checkNotNull(estimate.contributions.single().temperatureFactor), 1e-12)
    }

    @Test
    fun coldAdditionsAreListedAsNotCounted() {
        val result = calculator.calculate(
            input(hop("a"), hop("dry", HopUse.COLD, grams = null, alpha = null, minutes = null)),
        ).computed()
        assertEquals(listOf("dry"), result.value.notCounted)
        assertEquals(listOf("a"), result.value.contributions.map { it.id })
        assertTrue(result.explanation.limitations.any { "dry" in it && "non compté" in it })
    }

    @Test
    fun anUnmodelledAdditionBlocksTheTotal() {
        val keys = calculator.calculate(input(hop("a"), hop("fwh", HopUse.UNMODELLED))).missingKeys()
        assertEquals(listOf("ibu.model.fwh"), keys)
    }

    @Test
    fun everyMissingInputIsListed() {
        val keys = calculator.calculate(
            IbuInput(
                listOf(hop("w", HopUse.WHIRLPOOL, grams = null, alpha = unsourced(10.0), minutes = null)),
                finishedVolume = null,
                boilGravity = null,
            ),
        ).missingKeys()
        assertEquals(
            listOf("ibu.mass.w", "ibu.alpha.w.source", "ibu.minutes.w", "ibu.temperature.w", "ibu.volume", "ibu.boilGravity"),
            keys,
        )
    }

    @Test
    fun noHopLineIsNotCalculable() {
        assertEquals(listOf("ibu.hops"), calculator.calculate(input()).missingKeys())
    }

    @Test
    fun invalidValues() {
        val fields = invalidFields {
            calculator.calculate(input(hop("a", HopUse.WHIRLPOOL, grams = -1.0, minutes = -5, temperatureC = 120.0)))
        }
        assertEquals(listOf("ibu.mass.a", "ibu.minutes.a", "ibu.temperature.a"), fields)
    }
}
