package dev.thotaupiqueur.brewos.ui.settings

import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.domain.progress.Badge
import org.junit.Assert.assertEquals
import org.junit.Test

class LevelTitleTest {
    @Test
    fun everyReachableLevelHasATitle() {
        assertEquals(R.string.level_apprentice, levelTitle(1))
        assertEquals(R.string.level_amateur, levelTitle(3))
        assertEquals(R.string.level_confirmed, levelTitle(7))
        // Every badge held: the highest level.
        assertEquals(R.string.level_master, levelTitle(1 + Badge.entries.size))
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
