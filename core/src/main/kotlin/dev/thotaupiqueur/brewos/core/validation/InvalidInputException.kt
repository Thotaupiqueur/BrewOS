package dev.thotaupiqueur.brewos.core.validation

/**
 * Thrown by a calculator when supplied values are invalid. This is distinct from missing values,
 * which are reported by a non-calculable result. [issues] lists every invalid value found.
 */
class InvalidInputException(val issues: List<ValidationIssue>) :
    IllegalArgumentException(issues.joinToString(" ; ") { it.message }) {
    init {
        require(issues.isNotEmpty()) { "At least one validation issue is required." }
    }
}
