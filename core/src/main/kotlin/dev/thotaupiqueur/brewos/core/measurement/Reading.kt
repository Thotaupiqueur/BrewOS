package dev.thotaupiqueur.brewos.core.measurement

import java.time.Instant

/** Nature of a value. These four kinds must never be confused. */
enum class ReadingKind {
    /** Target or planned value, such as the original gravity aimed at by a recipe. */
    THEORETICAL,

    /** Result of a calculation based on other values. */
    CALCULATED,

    /** Value read on an instrument or entered by the user. */
    MEASURED,

    /** Measured value that was then corrected, for example for temperature. */
    CORRECTED,
}

/** A value with its kind, date and note. The date is always supplied by the caller. */
@ConsistentCopyVisibility
data class Reading<out T> private constructor(
    val value: T,
    val kind: ReadingKind,
    val recordedAt: Instant?,
    val note: String?,
) {
    companion object {
        fun <T> theoretical(value: T, note: String? = null) =
            Reading(value, ReadingKind.THEORETICAL, null, note)

        fun <T> calculated(value: T, note: String? = null) =
            Reading(value, ReadingKind.CALCULATED, null, note)

        fun <T> measured(value: T, recordedAt: Instant, note: String? = null) =
            Reading(value, ReadingKind.MEASURED, recordedAt, note)

        fun <T> corrected(value: T, recordedAt: Instant, note: String? = null) =
            Reading(value, ReadingKind.CORRECTED, recordedAt, note)
    }
}
