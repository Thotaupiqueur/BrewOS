package dev.thotaupiqueur.brewos.core.provenance

import java.time.LocalDate

/** Reliability level of a technical value. */
enum class Reliability {
    /** Data sheet from the manufacturer or supplier. */
    MANUFACTURER,

    /** Reference book or standard (BJCP, ASBC, brewing handbook). */
    BIBLIOGRAPHIC,

    /** Common or approximate value, not cross-checked against a precise source. */
    INDICATIVE,

    /** Entered or measured by the user. */
    USER_ENTERED,
}

/** Origin of a catalogue value or of a calculation constant. */
data class DataSource(
    val title: String,
    val reliability: Reliability,
    /** Edition, page, sheet number or document version. */
    val reference: String? = null,
    val url: String? = null,
    /** Date the value was checked in the source. Null means never checked. */
    val verifiedOn: LocalDate? = null,
    /** Date the value was copied from a data set. Copying is not checking: see [verifiedOn]. */
    val collectedOn: LocalDate? = null,
) {
    val isVerified: Boolean get() = verifiedOn != null
}
