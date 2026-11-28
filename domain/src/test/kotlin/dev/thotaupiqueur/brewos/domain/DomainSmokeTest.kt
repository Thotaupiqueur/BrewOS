package dev.thotaupiqueur.brewos.domain

import org.junit.Assert.assertThrows
import org.junit.Test

/** Phase 0 smoke test: the test task runs and this module stays free of Android classes. */
class DomainSmokeTest {
    @Test
    fun androidFrameworkIsNotOnTheClasspath() {
        assertThrows(ClassNotFoundException::class.java) {
            Class.forName("android.os.Bundle")
        }
    }
}
