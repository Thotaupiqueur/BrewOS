import SwiftUI

struct LibraryRootView: View {
    @Environment(CatalogStore.self) private var catalogStore

    var body: some View {
        List {
            if let error = catalogStore.loadError {
                Section {
                    Label(error, systemImage: "exclamationmark.triangle.fill")
                        .foregroundStyle(Palette.caution)
                        .font(.callout)
                }
            } else {
                Section {
                    ForEach(CatalogCategory.allCases) { category in
                        NavigationLink(value: AppRoute.catalogCategory(category)) {
                            Label(category.title, systemImage: category.systemImage)
                        }
                    }
                } header: {
                    Text("Catalogue d'ingrédients")
                } footer: {
                    Text("Catalogue \(catalogStore.catalog.catalogVersion) · \(catalogStore.catalog.sources.count) sources. Chaque entrée indique son origine ; les données non vérifiées sont marquées « indicatif ».")
                }

                Section {
                    NavigationLink(value: AppRoute.stylesList) {
                        Label("Styles de bière (BJCP 2021)", systemImage: "list.bullet.rectangle")
                    }
                } header: {
                    Text("Références")
                }
            }

            Section {
                Text("Les articles de l'encyclopédie (science du brassage, eau, techniques, glossaire) arrivent en phase 6.")
                    .font(.callout)
                    .foregroundStyle(.secondary)
            } header: {
                Text("Articles")
            }
        }
        .listStyle(.insetGrouped)
    }
}
