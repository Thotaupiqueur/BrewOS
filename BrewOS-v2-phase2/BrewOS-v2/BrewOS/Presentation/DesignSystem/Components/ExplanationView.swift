import SwiftUI
import BrewCore

/// Explication d'un calcul : formule, entrées, étapes, hypothèses, limites. Repliée par défaut.
struct ExplanationView: View {
    let explanation: Explanation

    var body: some View {
        DisclosureGroup("Comment c'est calculé : \(explanation.title)") {
            VStack(alignment: .leading, spacing: Spacing.m) {
                block("Formule", [explanation.formula])
                if !explanation.steps.isEmpty { block("Étapes", explanation.steps) }
                if !explanation.assumptions.isEmpty { block("Hypothèses", explanation.assumptions) }
                if !explanation.limitations.isEmpty { block("Limites", explanation.limitations) }
            }
            .padding(.top, Spacing.s)
        }
        .font(.subheadline)
    }

    private func block(_ title: String, _ lines: [String]) -> some View {
        VStack(alignment: .leading, spacing: Spacing.xs) {
            Text(title).font(Typography.sectionLabel).foregroundStyle(.secondary)
            ForEach(lines, id: \.self) { line in
                Text(line).font(.footnote)
            }
        }
    }
}
