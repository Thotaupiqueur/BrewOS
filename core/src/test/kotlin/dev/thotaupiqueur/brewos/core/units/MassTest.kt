package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MassTest {
    @Test
    fun avoirdupoisDefinitionsAreExact() {
        assertEquals(0.45359237, Mass.pounds(1.0).kilograms, 1e-12)
        assertEquals(28.349523125, Mass.ounces(1.0).grams, 1e-9)
        assertEquals(16.0, Mass.pounds(1.0).ounces, 1e-9)
        assertEquals(1.0, Mass.kilograms(0.45359237).pounds, 1e-12)
    }

    @Test
    fun metricConversions() {
        assertEquals(0.432, Mass.grams(432.0).kilograms, 1e-12)
        assertEquals(3690.0, Mass.kilograms(3.69).grams, 1e-9)
    }

    @Test
    fun arithmeticAndOrdering() {
        val one = Mass.kilograms(1.0)
        val three = Mass.kilograms(3.0)
        assertEquals(4.0, (one + three).kilograms, 1e-12)
        assertEquals(2.0, (three - one).kilograms, 1e-12)
        assertEquals(6.0, (three * 2.0).kilograms, 1e-12)
        assertEquals(1.5, (three / 2.0).kilograms, 1e-12)
        assertEquals(3.0, three / one, 1e-12)
        assertTrue(one < three)
        assertEquals(0.0, Mass.ZERO.kilograms, 0.0)
    }
}
