import SwiftUI

/// Écran d'une section dont la phase de développement n'est pas encore livrée.
/// Il le dit franchement et décrit le contenu prévu ; il ne contient aucune action factice.
struct PhaseUnavailableView: View {
    let phase: Int
    let summary: String
    let planned: [String]

    var body: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: Spacing.s) {
                    Label("Disponible en phase \(phase)", systemImage: "hammer")
                        .font(.headline)
                    Text(summary)
                        .font(.callout)
                        .foregroundStyle(.secondary)
                }
                .padding(.vertical, Spacing.xs)
            }
            Section("Contenu prévu") {
                ForEach(planned, id: \.self) { item in
                    Text(item)
                }
            }
        }
        .listStyle(.insetGrouped)
    }
}
