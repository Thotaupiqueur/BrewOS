package dev.thotaupiqueur.brewos.ui.art

import androidx.compose.ui.graphics.Color
import dev.thotaupiqueur.brewos.domain.progress.Badge
import dev.thotaupiqueur.brewos.ui.theme.MIN_TEXT_CONTRAST
import dev.thotaupiqueur.brewos.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmblemStyleTest {
    private fun Color.saturation(): Float {
        val max = maxOf(red, green, blue)
        val min = minOf(red, green, blue)
        return if (max == 0f) 0f else (max - min) / max
    }

    @Test
    fun everyBadgeHasItsOwnGlyph() {
        assertEquals(Badge.entries.size, Badge.entries.map { it.glyph }.toSet().size)
    }

    @Test
    fun aLockedEmblemIsMutedAndAnEarnedOneIsVivid() {
        Badge.entries.forEach { badge ->
            val earned = emblemPalette(badge, earned = true)
            val locked = emblemPalette(badge, earned = false)
            assertNotEquals(earned, locked)
            assertTrue(badge.name, locked.face.saturation() < earned.face.saturation())
            assertTrue(badge.name, locked.face.saturation() <= 0.2f)
        }
    }

    @Test
    fun theGlyphStaysReadableOnItsMedal() {
        Badge.entries.forEach { badge ->
            listOf(true, false).forEach { earned ->
                val palette = emblemPalette(badge, earned)
                assertTrue(
                    "${badge.name} earned=$earned",
                    contrastRatio(palette.glyph, palette.face) >= MIN_TEXT_CONTRAST - 1.5f,
                )
            }
        }
    }

    @Test
    fun theRankMetalFollowsTheLevel() {
        assertEquals(RankTier.COPPER, rankTier(1))
        assertEquals(RankTier.COPPER, rankTier(2))
        assertEquals(RankTier.SILVER, rankTier(3))
        assertEquals(RankTier.GOLD, rankTier(5))
        assertEquals(RankTier.AMBER, rankTier(8))
        assertEquals(RankTier.AMBER, rankTier(10))
    }

    /** The bar says what is held, never more: it is the share of badges held. */
    @Test
    fun theLevelBarIsTheShareOfBadgesHeld() {
        assertEquals(0f, levelProgress(held = 0, total = 9), 0f)
        assertEquals(1f / 3, levelProgress(held = 3, total = 9), 1e-6f)
        assertEquals(1f, levelProgress(held = 9, total = 9), 0f)
        assertEquals(0f, levelProgress(held = 0, total = 0), 0f)
    }
}
