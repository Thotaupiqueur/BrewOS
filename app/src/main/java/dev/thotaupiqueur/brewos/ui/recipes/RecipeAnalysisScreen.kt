package dev.thotaupiqueur.brewos.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import dev.thotaupiqueur.brewos.R
import dev.thotaupiqueur.brewos.core.calculation.Explanation
import dev.thotaupiqueur.brewos.core.validation.ValidationIssue
import dev.thotaupiqueur.brewos.core.validation.ValidationSeverity
import dev.thotaupiqueur.brewos.ui.catalog.Fact
import dev.thotaupiqueur.brewos.ui.components.FactRows
import dev.thotaupiqueur.brewos.ui.components.ScreenScaffold
import dev.thotaupiqueur.brewos.ui.components.SectionHeader
import dev.thotaupiqueur.brewos.ui.components.SupportingText
import dev.thotaupiqueur.brewos.ui.label
import dev.thotaupiqueur.brewos.ui.theme.Spacing

@Composable
fun RecipeAnalysisScreen(recipeName: String, analysis: RecipeAnalysis, onBack: () -> Unit) {
    ScreenScaffold(title = stringResource(R.string.analysis_title), onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.xl),
        ) {
            SupportingText(recipeName)
            SectionHeader(stringResource(R.string.analysis_findings))
            if (analysis.issues.isEmpty()) {
                SupportingText(stringResource(R.string.analysis_none))
            } else {
                analysis.issues.forEach {
                    IssueRow(it)
                    HorizontalDivider()
                }
            }
            analysis.grain?.let { GrainContent(it) }
            SupportingText(stringResource(R.string.analysis_footer))
            SupportingText(stringResource(R.string.no_calculation))
        }
    }
}

/** The severity is written, not only coloured. */
@Composable
private fun IssueRow(issue: ValidationIssue) {
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(
            issue.severity.label,
            style = MaterialTheme.typography.labelMedium,
            color = when (issue.severity) {
                ValidationSeverity.ERROR -> MaterialTheme.colorScheme.error
                ValidationSeverity.WARNING -> MaterialTheme.colorScheme.primary
                ValidationSeverity.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(issue.message, style = MaterialTheme.typography.titleSmall)
        issue.detail?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        issue.suggestion?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun GrainContent(grain: GrainSection) {
    SectionHeader(stringResource(R.string.grain_title))
    when (grain) {
        is GrainSection.Computed -> {
            FactRows(grain.shares.map { Fact("${it.name} (${it.mass})", it.percent) })
            FactRows(
                listOfNotNull(
                    Fact(stringResource(R.string.grain_total), grain.total),
                    grain.perLiter?.let { Fact(stringResource(R.string.grain_per_liter), it) },
                ),
            )
            SupportingText(stringResource(R.string.grain_footer))
            ExplanationContent(grain.explanation)
        }
        is GrainSection.NotCalculable -> Problems(stringResource(R.string.not_calculable), grain.missing)
        is GrainSection.Invalid -> Problems(stringResource(R.string.grain_invalid), grain.problems)
    }
}

@Composable
private fun Problems(title: String, lines: List<String>) {
    SupportingText(title)
    lines.forEach { SupportingText("• $it") }
}

/** Formula, steps, assumptions and limits; folded by default. */
@Composable
private fun ExplanationContent(explanation: Explanation) {
    var shown by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { shown = !shown }, modifier = Modifier.padding(horizontal = Spacing.s)) {
        Text(stringResource(if (shown) R.string.explanation_hide else R.string.explanation_show))
    }
    if (!shown) return
    listOf(
        R.string.explanation_formula to listOf(explanation.formula),
        R.string.explanation_steps to explanation.steps,
        R.string.explanation_assumptions to explanation.assumptions,
        R.string.explanation_limitations to explanation.limitations,
    ).forEach { (title, lines) ->
        if (lines.isNotEmpty()) {
            SectionHeader(stringResource(title))
            lines.forEach { SupportingText(it) }
        }
    }
}
