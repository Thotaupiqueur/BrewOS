import SwiftUI

struct BrewingRootView: View {
    var body: some View {
        PhaseUnavailableView(
            phase: 4,
            summary: "L'assistant de brassage dépend des recettes (phase 2) et des calculs (phase 3).",
            planned: [
                "Préparation du brassin et checklist",
                "Étapes guidées avec quantités, températures et explications",
                "Minuteurs multiples, notifications, cohérents en arrière-plan",
                "Saisie des mesures : théorique, calculée, mesurée, corrigée",
                "Historique des brassins"
            ])
    }
}
