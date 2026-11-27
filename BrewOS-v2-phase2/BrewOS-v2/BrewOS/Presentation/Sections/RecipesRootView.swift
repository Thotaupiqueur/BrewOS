import SwiftUI

struct RecipesRootView: View {
    var body: some View {
        PhaseUnavailableView(
            phase: 2,
            summary: "La gestion des recettes arrive avec le catalogue d'ingrédients et leurs sources.",
            planned: [
                "Mes recettes, favoris et recettes préchargées (dont Yuzu Haze)",
                "Création complète : malts, houblons, levures, autres ingrédients",
                "Styles de bière de référence (BJCP) et comparaison avec la recette",
                "Analyse de recette expliquée",
                "Recherche globale"
            ])
    }
}
