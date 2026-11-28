package dev.thotaupiqueur.brewos.ui.beer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassGeometryTest {

    @Test
    fun anEmptyGlassHasNeitherLiquidNorHead() {
        val levels = GlassGeometry.levels(0f, head = true)
        assertEquals(GlassGeometry.BOTTOM, levels.liquidTop)
        assertEquals(GlassGeometry.BOTTOM, levels.foamTop)
    }

    @Test
    fun aFullGlassKeepsItsHeadInsideTheRim() {
        val levels = GlassGeometry.levels(1f, head = true)
        assertTrue(levels.foamTop >= GlassGeometry.RIM - 1e-6f)
        assertTrue(levels.foamTop < levels.liquidTop)
    }

    @Test
    fun theLiquidRisesWithTheFill() {
        val heights = listOf(0.1f, 1f / 3f, 2f / 3f, 1f).map { GlassGeometry.levels(it, head = true).liquidTop }
        assertEquals(heights.sortedDescending(), heights)
    }

    @Test
    fun anOutOfRangeFillIsBounded() {
        assertEquals(GlassGeometry.levels(1f, true), GlassGeometry.levels(3f, true))
        assertEquals(GlassGeometry.levels(0f, true), GlassGeometry.levels(-1f, true))
        assertEquals(GlassGeometry.levels(0f, true), GlassGeometry.levels(Float.NaN, true))
    }

    /** A liquid without a computed colour has no head either: nothing suggests a real beer. */
    @Test
    fun withoutAHeadTheFoamTopIsTheSurface() {
        val levels = GlassGeometry.levels(0.5f, head = false)
        assertEquals(levels.liquidTop, levels.foamTop)
    }

    @Test
    fun theLiquidIsLighterAtTheSurfaceThanAtTheBottom() {
        listOf(Color(0xFFF6F513), Color(0xFFBC6733), Color(0xFF261716)).forEach { beer ->
            val (top, bottom) = GlassGeometry.liquidShades(beer)
            assertTrue(top.luminance() > bottom.luminance())
        }
    }
}
