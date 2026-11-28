package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.SourcedValue
import dev.thotaupiqueur.brewos.core.validation.InvalidInputException
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity

/** Accepted values of a numeric input. A non-finite value is never accepted. */
internal enum class Rule(val requirement: String) {
    ANY("un nombre fini"),
    NON_NEGATIVE("un nombre positif ou nul"),
    POSITIVE("un nombre strictement positif"),
    PERCENT("un pourcentage entre 0 et 100"),
    POSITIVE_PERCENT("un pourcentage supérieur à 0 et au plus égal à 100"),
    ;

    fun accepts(value: Double): Boolean = value.isFinite() && when (this) {
        ANY -> true
        NON_NEGATIVE -> value >= 0
        POSITIVE -> value > 0
        PERCENT -> value in 0.0..100.0
        POSITIVE_PERCENT -> value > 0 && value <= 100
    }
}

/**
 * Collects the inputs of one calculation: every missing one and every invalid one, in the order they
 * are read. It also keeps the sources of the values that were used.
 */
internal class InputCheck {
    private val missing = mutableListOf<MissingInput>()
    private val issues = mutableListOf<ValidationIssue>()
    private val usedSources = linkedSetOf<DataSource>()

    val sources: List<DataSource> get() = usedSources.toList()

    fun missing(key: String, label: String) {
        missing.add(MissingInput(key, label))
    }

    fun invalid(field: String, message: String) {
        issues.add(ValidationIssue("$field.invalid", ValidationSeverity.ERROR, message, relatedFields = listOf(field)))
    }

    /** The value when it is present and accepted by [rule]; otherwise null, and the reason is kept. */
    fun number(value: Double?, key: String, label: String, rule: Rule): Double? {
        if (value == null) {
            missing(key, label)
            return null
        }
        if (!rule.accepts(value)) {
            invalid(key, "$label : ${rule.requirement} est attendu.")
            return null
        }
        return value
    }

    /** Like [number], but a value without a cited source counts as missing. */
    fun sourced(value: SourcedValue?, key: String, label: String, rule: Rule): Double? {
        if (value == null) {
            missing(key, label)
            return null
        }
        if (!rule.accepts(value.value)) {
            invalid(key, "$label : ${rule.requirement} est attendu.")
            return null
        }
        val source = value.citedSource
        if (source == null) {
            missing("$key.source", "source de la valeur « $label »")
            return null
        }
        usedSources.add(source)
        return value.value
    }

    fun use(source: DataSource) {
        usedSources.add(source)
    }

    /** Invalid values take precedence over missing ones (see the [Calculator] contract). */
    inline fun <T> result(block: () -> CalculationResult.Computed<T>): CalculationResult<T> {
        throwIfInvalid()
        val absent = missingInputs()
        return if (absent.isEmpty()) block() else CalculationResult.NonCalculable(absent)
    }

    fun throwIfInvalid() {
        if (issues.isNotEmpty()) throw InvalidInputException(issues.toList())
    }

    fun missingInputs(): List<MissingInput> = missing.toList()
}
