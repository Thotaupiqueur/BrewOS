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
}
