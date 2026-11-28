package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PressureTest {
    @Test
    fun psiDefinition() {
        assertEquals(14.503773773, Pressure.bars(1.0, PressureReference.GAUGE).psi, 1e-6)
        assertEquals(1.0, Pressure.psi(14.503773773, PressureReference.GAUGE).bars, 1e-8)
        assertEquals(0.06894757293168, Pressure.psi(1.0, PressureReference.GAUGE).bars, 1e-15)
    }

    @Test
    fun gaugeAndAbsoluteAreDistinct() {
        val gauge = Pressure.bars(0.75, PressureReference.GAUGE)
        assertEquals(1.76325, gauge.absoluteBars, 1e-9)
        assertEquals(1.76325, gauge.convertedTo(PressureReference.ABSOLUTE).bars, 1e-9)
        assertEquals(PressureReference.ABSOLUTE, gauge.convertedTo(PressureReference.ABSOLUTE).reference)
        assertEquals(0.0, Pressure.bars(1.01325, PressureReference.ABSOLUTE).gaugeBars, 1e-12)
        assertEquals(gauge, gauge.convertedTo(PressureReference.GAUGE))
        assertNotEquals(gauge, Pressure.bars(0.75, PressureReference.ABSOLUTE))
    }

    @Test
    fun orderingUsesAbsoluteValue() {
        val gauge = Pressure.bars(0.5, PressureReference.GAUGE) // 1.51325 bar absolute
        val absolute = Pressure.bars(1.2, PressureReference.ABSOLUTE)
        assertTrue(absolute < gauge)
    }
}
