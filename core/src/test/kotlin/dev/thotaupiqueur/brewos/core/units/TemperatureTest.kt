package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemperatureTest {
    @Test
    fun fixedPoints() {
        assertEquals(32.0, Temperature.celsius(0.0).fahrenheit, 1e-12)
        assertEquals(212.0, Temperature.celsius(100.0).fahrenheit, 1e-12)
        assertEquals(-40.0, Temperature.fahrenheit(-40.0).celsius, 1e-12)
        assertEquals(-40.0, Temperature.celsius(-40.0).fahrenheit, 1e-12)
    }

    @Test
    fun differencesAreInDegrees() {
        val mash = Temperature.celsius(66.5)
        val strike = Temperature.celsius(69.0)
        assertEquals(2.5, strike - mash, 1e-12)
        assertEquals(68.0, mash.addingDegrees(1.5).celsius, 1e-12)
        assertTrue(mash < strike)
    }
}
