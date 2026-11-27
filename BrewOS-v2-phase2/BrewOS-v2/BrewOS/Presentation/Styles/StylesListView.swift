import SwiftUI

struct StylesListView: View {
    @Environment(CatalogStore.self) private var catalogStore

    var body: some View {
        StylesListContent(catalogStore: catalogStore)
    }
}

private struct StylesListContent: View {
    @State private var viewModel: StylesViewModel

    init(catalogStore: CatalogStore) {
        _viewModel = State(initialValue: StylesViewModel(catalogStore: catalogStore))
    }

    var body: some View {
        let groups = viewModel.groups
        List {
            ForEach(groups) { group in
                Section(group.category) {
                    ForEach(group.rows) { row in
                        NavigationLink(value: AppRoute.style(row.id)) {
                            HStack {
                                Text(row.code)
                                    .font(Typography.measurement)
                                    .foregroundStyle(Palette.accent)
                                    .frame(width: 44, alignment: .leading)
                                Text(row.name)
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
                ContentUnavailableView("Aucun style", systemImage: "list.bullet.rectangle",
                                       description: Text("Le catalogue ne contient aucun style."))
            }
        }
        .navigationTitle("Styles de bière")
        .navigationBarTitleDisplayMode(.inline)
    }
}
