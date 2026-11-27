import SwiftUI

struct LibraryRootView: View {
    var body: some View {
        PhaseUnavailableView(
            phase: 6,
            summary: "L'encyclopédie sera rédigée et sourcée article par article, hors ligne.",
            planned: [
                "Science du brassage, eau, ingrédients, techniques, styles",
                "Articles reliés entre eux, avec leurs références",
                "Glossaire et formules documentées",
                "Catalogue enrichi avec source et date de vérification"
            ])
    }
}
