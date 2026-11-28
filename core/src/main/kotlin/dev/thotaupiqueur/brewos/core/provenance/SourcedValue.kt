package dev.thotaupiqueur.brewos.core.provenance

import dev.thotaupiqueur.brewos.core.units.ValueRange

/**
 * A technical value together with its origin. Calculations treat a value without a source, or with
 * a blank source title, as missing: it is never used silently.
 */
data class SourcedValue(val value: Double, val source: DataSource?) {
    val citedSource: DataSource? get() = source?.takeIf { it.title.isNotBlank() }
}

/** A range together with its origin, with the same rule as [SourcedValue]. */
data class SourcedRange(val range: ValueRange, val source: DataSource?) {
    val citedSource: DataSource? get() = source?.takeIf { it.title.isNotBlank() }
}
