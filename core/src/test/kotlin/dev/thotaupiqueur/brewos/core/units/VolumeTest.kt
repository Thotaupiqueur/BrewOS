package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeTest {
    @Test
    fun usGallonDefinitionIsExact() {
        assertEquals(3.785411784, Volume.gallonsUs(1.0).liters, 1e-12)
    }

    @Test
    fun conversionsRoundTrip() {
        val volume = Volume.liters(20.0)
        assertEquals(20_000.0, volume.milliliters, 1e-9)
        assertEquals(20.0, Volume.gallonsUs(volume.gallonsUs).liters, 1e-9)
        assertEquals(0.25, Volume.milliliters(250.0).liters, 1e-12)
    }

    @Test
    fun arithmeticAndOrdering() {
        val two = Volume.liters(2.0)
        val three = Volume.liters(3.0)
        assertEquals(5.0, (two + three).liters, 1e-12)
        assertEquals(1.0, (three - two).liters, 1e-12)
        assertEquals(8.0, (two * 4.0).liters, 1e-12)
        assertEquals(1.5, (three / 2.0).liters, 1e-12)
        assertEquals(1.5, three / two, 1e-12)
        assertTrue(two < three)
        assertEquals(0.0, Volume.ZERO.liters, 0.0)
        assertEquals(Volume.liters(2.0), two)
    }
}
