import SwiftUI

struct HomeView: View {
    @Environment(ProfileStore.self) private var store
    @Environment(RecipeStore.self) private var recipeStore
    @State private var searchText = ""

    var body: some View {
        Group {
            if searchText.trimmingCharacters(in: .whitespaces).isEmpty {
                HomeContent(store: store, recipeStore: recipeStore)
            } else {
                SearchResultsView(query: searchText)
            }
        }
        .searchable(text: $searchText, prompt: "Recettes, ingrédients, styles")
    }
}

private struct HomeContent: View {
    @State private var viewModel: HomeViewModel

    init(store: ProfileStore, recipeStore: RecipeStore) {
        _viewModel = State(initialValue: HomeViewModel(store: store, recipeStore: recipeStore))
    }

    var body: some View {
        List {
            if !viewModel.warnings.isEmpty {
                Section {
                    ForEach(viewModel.warnings, id: \.self) { warning in
                        Label(warning, systemImage: "exclamationmark.triangle.fill")
                            .foregroundStyle(Palette.caution)
                            .font(.callout)
                    }
                }
            }

            Section {
                HStack(spacing: Spacing.l) {
                    AvatarView(data: viewModel.avatarJPEG, name: viewModel.displayName, size: 56)
                    VStack(alignment: .leading, spacing: Spacing.xs) {
                        Text(viewModel.greeting).font(.title3.weight(.semibold))
                        Text(viewModel.memberSinceText)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
                .padding(.vertical, Spacing.xs)
                .accessibilityElement(children: .combine)
            }

            Section {
                if viewModel.recentRecipes.isEmpty {
                    Text("Aucune recette consultée pour l'instant.")
                        .foregroundStyle(.secondary)
                } else {
                    ForEach(viewModel.recentRecipes) { recipe in
                        NavigationLink(value: AppRoute.recipe(recipe.id)) {
                            VStack(alignment: .leading, spacing: Spacing.xs) {
                                Text(recipe.name).font(.headline)
                                if !recipe.styleLabel.isEmpty {
                                    Text(recipe.styleLabel).font(.subheadline).foregroundStyle(.secondary)
                                }
                            }
                            .accessibilityElement(children: .combine)
                        }
                    }
                }
            } header: {
                Text("Recettes récemment consultées")
            }

            Section {
                Text("Aucun brassin en cours.")
                    .foregroundStyle(.secondary)
            } header: {
                Text("Brassin en cours")
            } footer: {
                Text("Le suivi de brassage sera disponible en phase 4.")
            }

            Section {
                Text("Aucune fermentation active.")
                    .foregroundStyle(.secondary)
            } header: {
                Text("Fermentations actives")
            } footer: {
                Text("Le suivi de fermentation sera disponible en phase 5.")
            }

            Section {
                MeasureRow(title: "Application", value: viewModel.appVersionText)
                MeasureRow(title: "Moteur de calcul (BrewCore)", value: viewModel.brewCoreVersionText)
                MeasureRow(title: "Schéma de données", value: viewModel.schemaVersionText)
                MeasureRow(title: "Recettes enregistrées", value: "\(viewModel.recipeCount)")
                MeasureRow(title: "Stockage", value: "Sur cet appareil")
            } header: {
                Text("État de l'application")
            } footer: {
                Text("Aucun compte en ligne : tes données restent sur cet appareil.")
            }
        }
        .listStyle(.insetGrouped)
    }
}
