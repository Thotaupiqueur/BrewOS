import SwiftUI
import BrewCore

/// Échantillon de couleur de bière (estimation visuelle).
struct BeerSwatch: View {
    let color: BeerColor
    var size = CGSize(width: 44, height: 28)

    var body: some View {
        RoundedRectangle(cornerRadius: Radius.small, style: .continuous)
            .fill(BeerColorRenderer.color(for: color))
            .overlay(
                RoundedRectangle(cornerRadius: Radius.small, style: .continuous)
                    .strokeBorder(Palette.separator, lineWidth: 0.5)
            )
            .frame(width: size.width, height: size.height)
            .accessibilityLabel("Échantillon de couleur, \(Int(color.ebc.rounded())) EBC")
    }
}
