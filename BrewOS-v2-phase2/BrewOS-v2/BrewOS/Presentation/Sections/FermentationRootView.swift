import SwiftUI

struct FermentationRootView: View {
    var body: some View {
        PhaseUnavailableView(
            phase: 5,
            summary: "Le suivi de fermentation repose sur les brassins enregistrés (phase 4).",
            planned: [
                "Fiche de fermentation et courbes de température et de densité",
                "Ajouts : dry hop, fruits, épices, clarifiants",
                "Aide à la détection de la fin de fermentation",
                "Conditionnement en fût et en bouteilles"
            ])
    }
}
