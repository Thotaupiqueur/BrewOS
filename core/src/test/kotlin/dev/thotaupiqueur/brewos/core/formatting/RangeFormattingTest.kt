package dev.thotaupiqueur.brewos.core.formatting

import dev.thotaupiqueur.brewos.core.units.ValueRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RangeFormattingTest {
    private val formatter = QuantityFormatter()
    private val nb = "\u00A0"

    @Test
    fun aRangeWithBothBoundsNamesTheUnitOnce() {
        assertEquals("2 à 3,5${nb}EBC", formatter.numberRange(ValueRange(2.0, 3.5), "EBC", maxDecimals = 1))
    }

    @Test
    fun anOpenRangeStaysABoundAndIsNeverShownAsAValue() {
        assertEquals("≥ 80,5$nb%", formatter.numberRange(ValueRange(min = 80.5), "%", maxDecimals = 1))
        assertEquals("≤ 4,5$nb%", formatter.numberRange(ValueRange(max = 4.5), "%", maxDecimals = 1))
    }

    @Test
    fun equalBoundsAreShownOnce() {
        assertEquals("12$nb%", formatter.numberRange(ValueRange.exactly(12.0), "%", maxDecimals = 1))
    }

    @Test
    fun aCustomValueFormatIsAppliedToEachBound() {
        assertEquals("[1] à [2]", formatter.range(ValueRange(1.0, 2.0)) { "[${it.toInt()}]" })
    }

    @Test
    fun anInvalidRangeIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { formatter.range(ValueRange()) { "$it" } }
        assertThrows(IllegalArgumentException::class.java) { formatter.range(ValueRange(2.0, 1.0)) { "$it" } }
    }
}
