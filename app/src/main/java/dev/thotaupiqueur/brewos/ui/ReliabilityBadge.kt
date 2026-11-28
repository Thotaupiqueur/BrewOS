package dev.thotaupiqueur.brewos.ui

import androidx.annotation.StringRes
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.domain.catalog.ProvenanceSummary
import dev.thotaupiqueur.brewos.ui.theme.BadgeTone
import java.time.LocalDate

/**
 * A compact reliability badge: a short [label], and a full [description] read by screen readers
 * and shown on demand. A date is only kept for a document that claims a check (A-041).
 */
data class ReliabilityBadge(
    @param:StringRes val label: Int,
    @param:StringRes val description: Int,
    val tone: BadgeTone,
    /** Argument of [description] when it states a check date. */
    val verifiedOn: LocalDate?,
)

fun reliabilityBadge(reliability: Reliability, verifiedOn: LocalDate?): ReliabilityBadge = when (reliability) {
    Reliability.MANUFACTURER -> documentBadge(
        R.string.badge_manufacturer,
        R.string.badge_manufacturer_checked,
        R.string.badge_manufacturer_unchecked,
        verifiedOn,
    )
    Reliability.BIBLIOGRAPHIC -> documentBadge(
        R.string.badge_bibliographic,
        R.string.badge_bibliographic_checked,
        R.string.badge_bibliographic_unchecked,
        verifiedOn,
    )
    Reliability.USER_ENTERED ->
        ReliabilityBadge(R.string.badge_user, R.string.badge_user_description, BadgeTone.USER, null)
    Reliability.INDICATIVE ->
        ReliabilityBadge(R.string.badge_indicative, R.string.badge_indicative_description, BadgeTone.CAUTION, null)
}

/** The weakest reliability of an entry, with the oldest check date. */
fun reliabilityBadge(summary: ProvenanceSummary): ReliabilityBadge =
    reliabilityBadge(summary.reliability, summary.verifiedOn)

/** A document never checked is a caution: its origin is claimed, not confirmed. */
private fun documentBadge(label: Int, checked: Int, unchecked: Int, verifiedOn: LocalDate?) =
    if (verifiedOn != null) {
        ReliabilityBadge(label, checked, BadgeTone.CHECKED, verifiedOn)
    } else {
        ReliabilityBadge(label, unchecked, BadgeTone.CAUTION, null)
    }
