package dev.thotaupiqueur.brewos.ui.brew

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import dev.thotaupiqueur.brewos.core.calculation.Explanation
import dev.thotaupiqueur.brewos.core.provenance.DataSource
import dev.thotaupiqueur.brewos.core.provenance.Reliability
import dev.thotaupiqueur.brewos.ui.components.SectionCard
import dev.thotaupiqueur.brewos.ui.theme.Spacing
import dev.thotaupiqueur.brewos.ui.theme.measurement

internal val Reliability.sourceLabel: String
    get() = when (this) {
        Reliability.MANUFACTURER -> "Donnée du fabricant"
        Reliability.BIBLIOGRAPHIC -> "Source bibliographique ou publique"
        Reliability.INDICATIVE -> "Indicatif, non vérifié"
        Reliability.USER_ENTERED -> "Saisi ou mesuré par vous"
    }

/** A source in words: title, reliability, reference and dates. */
internal fun DataSource.describe(): String = listOfNotNull(
    "$title (${reliability.sourceLabel})",
    reference,
    verifiedOn?.let { "Consulté ou relevé le $it" },
    url,
).joinToString("\n")

/** The scrolling body of a brewing screen. */
@Composable
internal fun ScrollingColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Spacing.xl),
        content = content,
    )
}

@Composable
internal fun PrimaryAction(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) { Text(label) }
}

@Composable
internal fun SecondaryAction(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) { Text(label) }
}

@Composable
internal fun Problems(messages: List<String>) {
    messages.forEach {
        Text(
            it,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs),
        )
    }
}

/** An estimate: its value, or in words why it cannot be given, and how it is computed. */
@Composable
internal fun EstimateCardView(card: EstimateCard) {
    var expanded by rememberSaveable(card.title) { mutableStateOf(false) }
    SectionCard(Modifier.animateContentSize()) {
        Column(Modifier.padding(horizontal = Spacing.l)) {
            Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(card.title, style = MaterialTheme.typography.titleMedium)
                when {
                    card.value != null -> {
                        Text(card.value, style = MaterialTheme.typography.measurement)
                        Text("Valeur calculée, non mesurée", style = MaterialTheme.typography.labelMedium)
                    }
                    card.invalid.isNotEmpty() -> card.invalid.forEach {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                    else -> Text(
                        "Non calculable. Il manque : " + card.missing.joinToString(" ; ") + ".",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            card.explanation?.let { explanation ->
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Masquer le calcul" else "Comment c'est calculé")
                }
                if (expanded) ExplanationText(explanation)
            }
        }
    }
}

@Composable
private fun ExplanationText(explanation: Explanation) {
    @Composable
    fun section(title: String, lines: List<String>) {
        if (lines.isEmpty()) return
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = Spacing.s))
        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
    section("Formule", listOf(explanation.formula))
    section("Entrées", explanation.inputs.map { "${it.name} : ${it.value}" })
    section("Étapes", explanation.steps)
    section("Hypothèses", explanation.assumptions)
    section("Limites", explanation.limitations)
    section("Sources", explanation.references.distinct().map { it.describe() })
}
