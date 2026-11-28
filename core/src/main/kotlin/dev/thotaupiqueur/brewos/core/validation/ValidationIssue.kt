package dev.thotaupiqueur.brewos.core.validation

/** Severity of a validation issue, from least to most severe. */
enum class ValidationSeverity { INFO, WARNING, ERROR }

/** An explainable validation finding. Texts are shown to the user, so they are in French. */
data class ValidationIssue(
    /** Stable code for tests and documentation, such as "water.volume.exceedsCapacity". */
    val code: String,
    val severity: ValidationSeverity,
    /** What is wrong, in one sentence. */
    val message: String,
    /** Why it is a problem. */
    val detail: String? = null,
    /** Possible fix. */
    val suggestion: String? = null,
    val relatedFields: List<String> = emptyList(),
) {
    val id: String get() = code + "|" + relatedFields.joinToString(",")
}

fun interface Validator<in T> {
    fun validate(subject: T): List<ValidationIssue>
}
