import SwiftUI

/// Résultats de la recherche globale (recettes, styles, catalogue). Affichés à la place de l'accueil pendant la saisie.
struct SearchResultsView: View {
    let query: String
    @Environment(RecipeStore.self) private var recipeStore
    @Environment(CatalogStore.self) private var catalogStore

    var body: some View {
        SearchResultsContent(query: query, recipeStore: recipeStore, catalogStore: catalogStore)
    }
}

private struct SearchResultsContent: View {
    let query: String
    @State private var viewModel: SearchViewModel

    init(query: String, recipeStore: RecipeStore, catalogStore: CatalogStore) {
        self.query = query
        _viewModel = State(initialValue: SearchViewModel(recipeStore: recipeStore, catalogStore: catalogStore))
    }

    var body: some View {
        let groups = viewModel.groups(for: query)
        List {
            ForEach(groups) { group in
                Section(group.kind.title) {
                    ForEach(group.results) { result in
                        NavigationLink(value: AppRoute(result.target)) {
                            VStack(alignment: .leading, spacing: Spacing.xs) {
                                Text(result.title).font(.headline)
                                if !result.subtitle.isEmpty {
                                    Text(result.subtitle).font(.subheadline).foregroundStyle(.secondary)
                                }
                            }
                            .accessibilityElement(children: .combine)
                        }
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .overlay {
            if groups.isEmpty {
                ContentUnavailableView.search(text: query)
            }
        }
    }
}
