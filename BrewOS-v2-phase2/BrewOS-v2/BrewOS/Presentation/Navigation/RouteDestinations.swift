import SwiftUI

/// Enregistre les destinations de navigation sur la racine d'une `NavigationStack`.
struct RouteDestinationsModifier: ViewModifier {
    func body(content: Content) -> some View {
        content.navigationDestination(for: AppRoute.self) { route in
            switch route {
            case .recipe(let id): RecipeDetailView(recipeID: id)
            case .stylesList: StylesListView()
            case .style(let id): StyleDetailView(styleID: id)
            case .catalogCategory(let category): CatalogCategoryView(category: category)
            case .catalogEntry(let category, let id): CatalogEntryDetailView(category: category, entryID: id)
            }
        }
    }
}

extension View {
    func routeDestinations() -> some View {
        modifier(RouteDestinationsModifier())
    }
}
