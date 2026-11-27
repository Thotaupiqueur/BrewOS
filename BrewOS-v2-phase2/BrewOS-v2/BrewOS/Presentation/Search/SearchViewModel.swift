import Foundation
import Observation

struct SearchGroup: Identifiable, Equatable {
    var kind: SearchResultKind
    var results: [SearchResult]
    var id: String { kind.rawValue }
}

@MainActor
@Observable
final class SearchViewModel {
    private let recipeStore: RecipeStore
    private let catalogStore: CatalogStore
    private let search = GlobalSearch()

    init(recipeStore: RecipeStore, catalogStore: CatalogStore) {
        self.recipeStore = recipeStore
        self.catalogStore = catalogStore
    }

    /// Résultats groupés par type, dans l'ordre d'affichage.
    func groups(for query: String) -> [SearchGroup] {
        let results = search.search(query, recipes: recipeStore.recipes, catalog: catalogStore.catalog)
        return SearchResultKind.allCases.compactMap { kind in
            let matching = results.filter { $0.kind == kind }
            return matching.isEmpty ? nil : SearchGroup(kind: kind, results: matching)
        }
    }
}
