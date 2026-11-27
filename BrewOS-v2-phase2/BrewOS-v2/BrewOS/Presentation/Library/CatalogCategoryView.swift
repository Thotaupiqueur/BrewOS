import SwiftUI

struct CatalogCategoryView: View {
    let category: CatalogCategory
    @Environment(CatalogStore.self) private var catalogStore

    var body: some View {
        CatalogCategoryContent(category: category, catalogStore: catalogStore)
    }
}

private struct CatalogCategoryContent: View {
    @State private var viewModel: CatalogCategoryViewModel

    init(category: CatalogCategory, catalogStore: CatalogStore) {
        _viewModel = State(initialValue: CatalogCategoryViewModel(category: category, catalogStore: catalogStore))
    }

    var body: some View {
        let rows = viewModel.rows
        List {
            ForEach(rows) { row in
                NavigationLink(value: AppRoute.catalogEntry(viewModel.category, row.id)) {
                    VStack(alignment: .leading, spacing: Spacing.xs) {
                        Text(row.title).font(.headline)
                        if !row.subtitle.isEmpty {
                            Text(row.subtitle).font(.subheadline).foregroundStyle(.secondary)
                        }
                        ProvenanceBadge(summary: row.provenance)
                    }
                    .padding(.vertical, Spacing.xs)
                    .accessibilityElement(children: .combine)
                }
            }
        }
        .listStyle(.insetGrouped)
        .searchable(text: $viewModel.query, prompt: "Rechercher dans \(viewModel.category.title.lowercased())")
        .overlay {
            if rows.isEmpty {
                ContentUnavailableView.search(text: viewModel.query)
            }
        }
        .navigationTitle(viewModel.category.title)
        .navigationBarTitleDisplayMode(.inline)
    }
}
