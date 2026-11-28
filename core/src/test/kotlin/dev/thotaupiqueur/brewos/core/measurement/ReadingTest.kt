package dev.thotaupiqueur.brewos.core.measurement

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingTest {
    @Test
    fun theFourKindsAreDistinct() {
        assertEquals(
            listOf(ReadingKind.THEORETICAL, ReadingKind.CALCULATED, ReadingKind.MEASURED, ReadingKind.CORRECTED),
            ReadingKind.values().toList(),
        )
        assertNotEquals(Reading.theoretical(1.055), Reading.calculated(1.055))
    }

    @Test
    fun theoreticalAndCalculatedHaveNoDate() {
        assertEquals(ReadingKind.THEORETICAL, Reading.theoretical(1.055).kind)
        assertNull(Reading.theoretical(1.055).recordedAt)
        assertEquals(ReadingKind.CALCULATED, Reading.calculated(1.055).kind)
        assertNull(Reading.calculated(1.055).recordedAt)
    }

    @Test
    fun measuredAndCorrectedKeepTheGivenDate() {
        val date = Instant.ofEpochSecond(1_000)
        val measured = Reading.measured(1.052, date)
        val corrected = Reading.corrected(1.0521, date, note = "corrected at 20 C")
        assertEquals(ReadingKind.MEASURED, measured.kind)
        assertEquals(date, measured.recordedAt)
        assertEquals(ReadingKind.CORRECTED, corrected.kind)
        assertEquals(date, corrected.recordedAt)
        assertEquals("corrected at 20 C", corrected.note)
    }
}
