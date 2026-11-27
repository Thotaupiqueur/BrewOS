import SwiftUI
import BrewCore

/// Pastille de provenance : icône + libellé. Une donnée indicative est toujours signalée en orange.
struct ProvenanceBadge: View {
    let summary: ProvenanceSummary

    private var icon: String {
        switch summary.reliability {
        case .manufacturer, .bibliographic: return "checkmark.seal"
        case .userEntered: return "person"
        case .indicative: return "exclamationmark.triangle"
        }
    }

    private var tint: Color {
        summary.reliability == .indicative ? Palette.caution : .secondary
    }

    var body: some View {
        Label(ProvenanceText.label(summary), systemImage: icon)
            .font(.caption)
            .foregroundStyle(tint)
            .accessibilityLabel("Provenance : " + ProvenanceText.label(summary))
    }
}

/// Liste des sources d'une entrée, avec lien lorsqu'une URL existe.
struct SourceRows: View {
    let sources: [DataSource]

    var body: some View {
        ForEach(sources, id: \.title) { source in
            VStack(alignment: .leading, spacing: Spacing.xs) {
                if let url = source.url {
                    Link(source.title, destination: url)
                        .font(.subheadline.weight(.semibold))
                } else {
                    Text(source.title).font(.subheadline.weight(.semibold))
                }
                Text(source.reliability.label)
                    .font(.caption)
                    .foregroundStyle(source.reliability == .indicative ? Palette.caution : .secondary)
                if let reference = source.reference {
                    Text(reference).font(.caption).foregroundStyle(.secondary)
                }
                if let date = source.verifiedOn {
                    Text("Vérifié le " + date.formatted(ProvenanceText.dayStyle))
                        .font(.caption).foregroundStyle(.secondary)
                } else {
                    Text("Date de vérification : aucune")
                        .font(.caption).foregroundStyle(.secondary)
                }
            }
            .padding(.vertical, Spacing.xs)
            .accessibilityElement(children: .combine)
        }
    }
}
