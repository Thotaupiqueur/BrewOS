package dev.thotaupiqueur.brewos.core.calculation

import dev.thotaupiqueur.brewos.core.measurement.ReadingKind
import dev.thotaupiqueur.brewos.core.provenance.DataSource

/** An input of a calculation, with its formatted value and its kind. */
data class ExplainedInput(
    val name: String,
    val value: String,
    val unit: String? = null,
    val kind: ReadingKind? = null,
)

/** Everything needed to understand a result without reading the code. Texts are in French. */
data class Explanation(
    val title: String,
    /** Formula in plain words. */
    val formula: String,
    val inputs: List<ExplainedInput> = emptyList(),
    /** Intermediate results, in order. */
    val steps: List<String> = emptyList(),
    val assumptions: List<String> = emptyList(),
    val limitations: List<String> = emptyList(),
    val references: List<DataSource> = emptyList(),
)
