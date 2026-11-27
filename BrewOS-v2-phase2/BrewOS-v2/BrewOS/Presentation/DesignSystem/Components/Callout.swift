import SwiftUI

/// Bloc d'explication pédagogique : filet d'accent à gauche, titre court, texte.
struct Callout: View {
    let title: String
    let text: String

    var body: some View {
        HStack(alignment: .top, spacing: Spacing.m) {
            Rectangle()
                .fill(Palette.accent)
                .frame(width: 3)
            VStack(alignment: .leading, spacing: Spacing.xs) {
                Text(title).font(.subheadline.weight(.semibold))
                Text(text).font(.callout).foregroundStyle(.secondary)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityElement(children: .combine)
    }
}
