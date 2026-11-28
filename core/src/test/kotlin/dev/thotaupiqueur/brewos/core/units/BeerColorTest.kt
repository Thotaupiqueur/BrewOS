package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeerColorTest {
    @Test
    fun srmToEbc() {
        assertEquals(19.7, BeerColor.srm(10.0).ebc, 1e-9)
        assertEquals(10.0, BeerColor.ebc(19.7).srm, 1e-9)
    }

    @Test
    fun lovibondRelation() {
        // SRM = 1.3546 * L - 0.76, so 10 L = 12.786 SRM.
        assertEquals(12.786, BeerColor.lovibond(10.0).srm, 1e-9)
        assertEquals(10.0, BeerColor.lovibond(10.0).lovibond, 1e-9)
    }

    @Test
    fun ordering() {
        assertTrue(BeerColor.ebc(6.0) < BeerColor.ebc(8.0))
    }
}
