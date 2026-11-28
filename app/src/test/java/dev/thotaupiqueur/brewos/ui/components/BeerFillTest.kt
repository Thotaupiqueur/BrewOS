package dev.thotaupiqueur.brewos.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BeerFillTest {
    private val phases = (0..200).map { it / 200f }

    @Test
    fun theLiquidRisesDuringTheFillThenHolds() {
        val fill = phases.filter { it <= BeerFill.FILL_END }.map { BeerFill.frame(it).liquid }
        fill.zipWithNext().forEach { (before, after) -> assertTrue("$before then $after", after >= before) }
        assertTrue(fill.first() < 0.2f)
        assertEquals(BeerFill.FULL, BeerFill.frame(0.95f).liquid, 1e-4f)
    }

    @Test
    fun liquidAndFoamStayInsideTheGlass() {
        phases.forEach { phase ->
            val frame = BeerFill.frame(phase)
            assertTrue("$phase: $frame", frame.liquid in 0f..1f)
            assertTrue("$phase: $frame", frame.foam >= 0f)
            assertTrue("$phase: $frame", frame.liquid + frame.foam <= 1f)
        }
    }

    @Test
    fun bubblesStayUnderTheSurface() {
        phases.forEach { phase ->
            val frame = BeerFill.frame(phase)
            frame.bubbles.forEach { bubble ->
                assertTrue("$phase: $bubble", bubble.x in 0f..1f)
                assertTrue("$phase: $bubble", bubble.y in 0f..frame.liquid)
            }
        }
    }

    @Test
    fun thePhaseLoops() {
        assertEquals(BeerFill.frame(0.25f), BeerFill.frame(1.25f))
        assertEquals(BeerFill.frame(0.25f), BeerFill.frame(-0.75f))
    }

    @Test
    fun withoutAnimationsTheGlassIsStillAndFull() {
        phases.forEach { phase -> assertEquals(BeerFill.STILL, BeerFill.frame(phase, animate = false)) }
        assertTrue(BeerFill.STILL.bubbles.isEmpty())
        assertEquals(BeerFill.FULL, BeerFill.STILL.liquid, 0f)
    }

    @Test
    fun aZeroAnimatorScaleTurnsAnimationsOff() {
        assertFalse(animationsEnabled(0f))
        assertTrue(animationsEnabled(1f))
        assertTrue(animationsEnabled(0.5f))
    }
}
