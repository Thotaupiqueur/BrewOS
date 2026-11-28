package dev.thotaupiqueur.brewos.core.units

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValueRangeTest {
    @Test
    fun validity() {
        assertTrue(ValueRange(min = 11.0, max = 16.0).isValid)
        assertTrue(ValueRange(min = 80.5).isValid)
        assertTrue(ValueRange(max = 4.5).isValid)
        assertTrue(ValueRange.exactly(3.0).isValid)
        assertFalse(ValueRange().isValid)
        assertFalse(ValueRange(min = 5.0, max = 1.0).isValid)
    }

    @Test
    fun nonFiniteBoundsAreInvalid() {
        assertFalse(ValueRange(min = Double.NaN).isValid)
        assertFalse(ValueRange(max = Double.POSITIVE_INFINITY).isValid)
    }

    @Test
    fun containsRespectsPresentBounds() {
        val both = ValueRange(min = 18.0, max = 26.0)
        assertTrue(18.0 in both)
        assertTrue(26.0 in both)
        assertFalse(17.9 in both)
        assertFalse(26.1 in both)
        assertTrue(90.0 in ValueRange(min = 80.5))
        assertFalse(80.0 in ValueRange(min = 80.5))
        assertTrue(0.0 in ValueRange(max = 4.5))
        assertFalse(5.0 in ValueRange(max = 4.5))
    }

    @Test
    fun invalidRangeOrNonFiniteValueIsNeverContained() {
        assertFalse(1.0 in ValueRange())
        assertFalse(3.0 in ValueRange(min = 5.0, max = 1.0))
        assertFalse(Double.NaN in ValueRange(min = 0.0, max = 1.0))
    }

    @Test
    fun missingBoundStaysMissing() {
        assertNull(ValueRange(min = 80.5).max)
        assertEquals(ValueRange(min = 3.0, max = 3.0), ValueRange.exactly(3.0))
    }
}
