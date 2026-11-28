package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GravityTest {
    @Test
    fun gravityPoints() {
        assertEquals(55.0, Gravity.specificGravity(1.055).points, 1e-9)
        assertEquals(1.055, Gravity.points(55.0).specificGravity, 1e-12)
    }

    @Test
    fun platoToSpecificGravityReference() {
        assertEquals(1.0484, Gravity.plato(12.0).specificGravity, 0.0002)
    }

    @Test
    fun specificGravityToPlatoReference() {
        assertEquals(12.0, Gravity.specificGravity(1.048).plato, 0.1)
    }

    @Test
    fun platoRoundTrip() {
        for (plato in listOf(5.0, 10.0, 15.0, 20.0)) {
            assertEquals("plato = $plato", plato, Gravity.plato(plato).plato, 0.02)
        }
    }

    @Test
    fun ordering() {
        assertTrue(Gravity.specificGravity(1.010) < Gravity.specificGravity(1.055))
    }
}
