package dev.thotaupiqueur.brewos.data.catalog

import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Detects any change to the shipped catalogue, line endings included. The expected value is the
 * fingerprint of the iOS reference file. When the data is changed on purpose: check each new value
 * against its source, raise `catalogVersion`, then update this fingerprint.
 */
class CatalogIntegrityTest {

    @Test
    fun shippedCatalogMatchesTheReviewedFingerprint() {
        val digest = MessageDigest.getInstance("SHA-256").digest(CatalogFile.file.readBytes())
        assertEquals(
            "30ea0188894af687bd767e6d5d796dc7058748aa6792b3cb8555e622c4384ee6",
            digest.joinToString("") { "%02x".format(it) },
        )
    }
}
