package dev.thotaupiqueur.brewos.ui

import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.domain.catalog.ProvenanceSummary
import dev.thotaupiqueur.brewos.ui.theme.BadgeTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ReliabilityBadgeTest {
    private val day = LocalDate.of(2026, 3, 4)

    @Test
    fun anIndicativeValueIsACautionWhateverItsDate() {
        val badge = reliabilityBadge(Reliability.INDICATIVE, verifiedOn = day)

        assertEquals(R.string.badge_indicative, badge.label)
        assertEquals(R.string.badge_indicative_description, badge.description)
        assertEquals(BadgeTone.CAUTION, badge.tone)
        assertNull("An indicative value never claims a check.", badge.verifiedOn)
    }

    @Test
    fun aCheckedDocumentKeepsItsDate() {
        val manufacturer = reliabilityBadge(Reliability.MANUFACTURER, verifiedOn = day)
        val book = reliabilityBadge(Reliability.BIBLIOGRAPHIC, verifiedOn = day)

        assertEquals(R.string.badge_manufacturer, manufacturer.label)
        assertEquals(R.string.badge_manufacturer_checked, manufacturer.description)
        assertEquals(BadgeTone.CHECKED, manufacturer.tone)
        assertEquals(day, manufacturer.verifiedOn)
        assertEquals(R.string.badge_bibliographic, book.label)
        assertEquals(R.string.badge_bibliographic_checked, book.description)
        assertEquals(day, book.verifiedOn)
    }

    @Test
    fun aDocumentWithoutCheckDateSaysSoAndIsNotShownAsChecked() {
        val manufacturer = reliabilityBadge(Reliability.MANUFACTURER, verifiedOn = null)
        val book = reliabilityBadge(Reliability.BIBLIOGRAPHIC, verifiedOn = null)

        assertEquals(R.string.badge_manufacturer_unchecked, manufacturer.description)
        assertEquals(R.string.badge_bibliographic_unchecked, book.description)
        assertEquals(BadgeTone.CAUTION, manufacturer.tone)
        assertEquals(BadgeTone.CAUTION, book.tone)
    }

    @Test
    fun aUserValueIsTheUsersOwn() {
        val badge = reliabilityBadge(Reliability.USER_ENTERED, verifiedOn = day)

        assertEquals(R.string.badge_user, badge.label)
        assertEquals(R.string.badge_user_description, badge.description)
        assertEquals(BadgeTone.USER, badge.tone)
        assertNull(badge.verifiedOn)
    }

    @Test
    fun aSummaryUsesItsWeakestReliabilityAndOldestDate() {
        val summary = ProvenanceSummary(Reliability.BIBLIOGRAPHIC, isVerified = true, verifiedOn = day)

        assertEquals(reliabilityBadge(Reliability.BIBLIOGRAPHIC, day), reliabilityBadge(summary))
    }

    @Test
    fun everyReliabilityHasABadge() {
        Reliability.entries.forEach { reliabilityBadge(it, null) }
    }
}
