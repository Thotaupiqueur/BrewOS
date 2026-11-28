package dev.thotaupiqueur.brewos.core.provenance

import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataSourceTest {
    @Test
    fun sourceWithoutDateIsNotVerified() {
        val source = DataSource(title = "Common value", reliability = Reliability.INDICATIVE)
        assertFalse(source.isVerified)
        assertNull(source.url)
        assertNull(source.reference)
        assertNull(source.verifiedOn)
    }

    @Test
    fun datedSourceIsVerified() {
        val source = DataSource(
            title = "Data sheet",
            reliability = Reliability.MANUFACTURER,
            url = "https://example.org/sheet",
            verifiedOn = LocalDate.of(2026, 11, 20),
        )
        assertTrue(source.isVerified)
    }
}
