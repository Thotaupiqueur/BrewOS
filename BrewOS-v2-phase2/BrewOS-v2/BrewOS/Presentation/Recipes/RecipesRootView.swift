import SwiftUI

private struct EditorTarget: Identifiable {
    let id = UUID()
    let recipe: Recipe?
}

struct RecipesRootView: View {
    @Environment(RecipeStore.self) private var recipeStore
    @Environment(ProfileStore.self) private var profileStore

    var body: some View {
        RecipesRootContent(recipeStore: recipeStore, profileStore: profileStore)
    }
}

private struct RecipesRootContent: View {
    @State private var viewModel: RecipeListViewModel
    @State private var editorTarget: EditorTarget?
    @State private var pendingDeletion: RecipeRow?

    init(recipeStore: RecipeStore, profileStore: ProfileStore) {
        _viewModel = State(initialValue: RecipeListViewModel(recipeStore: recipeStore, profileStore: profileStore))
    }

    var body: some View {
        let rows = viewModel.rows
        List {
            if let error = viewModel.errorMessage {
                Section {
                    Label(error, systemImage: "exclamationmark.triangle.fill")
                        .foregroundStyle(Palette.caution)
                        .font(.callout)
                }
            }

            Section {
                Picker("Filtre", selection: $viewModel.filter) {
                    ForEach(RecipeFilter.allCases) { Text($0.label).tag($0) }
                }
                .pickerStyle(.segmented)
            }

            Section("Recettes") {
                ForEach(rows) { row in
                    NavigationLink(value: AppRoute.recipe(row.id)) {
                        RecipeRowView(row: row)
                    }
                    .swipeActions(edge: .leading) {
                        Button {
                            viewModel.toggleFavorite(id: row.id)
                        } label: {
                            Label(row.isFavorite ? "Retirer des favoris" : "Favori", systemImage: row.isFavorite ? "star.slash" : "star")
                        }
                        .tint(Palette.accent)
                    }
                    .swipeActions(edge: .trailing) {
                        Button(role: .destructive) {
                            pendingDeletion = row
                        } label: {
                            Label("Supprimer", systemImage: "trash")
                        }
                        Button {
                            viewModel.duplicate(id: row.id)
                        } label: {
                            Label("Dupliquer", systemImage: "plus.square.on.square")
                        }
                    }
                }
            }

            Section("Références") {
                NavigationLink(value: AppRoute.stylesList) {
                    Label("Styles de bière (BJCP 2021)", systemImage: "list.bullet.rectangle")
                }
            }
        }
        .listStyle(.insetGrouped)
        .overlay {
            if rows.isEmpty {
                emptyState
            }
        }
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Menu {
                    Picker("Tri", selection: $viewModel.sort) {
                        ForEach(RecipeSort.allCases) { Text($0.label).tag($0) }
                    }
                } label: {
                    Label("Trier", systemImage: "arrow.up.arrow.down")
                }
            }
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    editorTarget = EditorTarget(recipe: nil)
                } label: {
                    Label("Nouvelle recette", systemImage: "plus")
                }
            }
        }
        .sheet(item: $editorTarget) { target in
            RecipeEditorView(recipe: target.recipe)
        }
        .confirmationDialog("Supprimer cette recette ?",
                            isPresented: Binding(get: { pendingDeletion != nil }, set: { if !$0 { pendingDeletion = nil } }),
                            titleVisibility: .visible,
                            presenting: pendingDeletion) { row in
            Button("Supprimer « \(row.name) »", role: .destructive) {
                viewModel.delete(id: row.id)
            }
        } message: { _ in
            Text("Cette action est définitive.")
        }
    }

    @ViewBuilder
    private var emptyState: some View {
        if viewModel.totalCount == 0 {
            ContentUnavailableView {
                Label("Aucune recette", systemImage: "book.closed")
            } description: {
                Text("Crée ta première recette.")
            } actions: {
                Button("Créer une recette") { editorTarget = EditorTarget(recipe: nil) }
            }
        } else {
            ContentUnavailableView("Aucune recette dans ce filtre", systemImage: "line.3.horizontal.decrease.circle")
        }
    }
}

private struct RecipeRowView: View {
    let row: RecipeRow

    var body: some View {
        HStack(spacing: Spacing.m) {
            VStack(alignment: .leading, spacing: Spacing.xs) {
                Text(row.name).font(.headline)
                if !row.styleLabel.isEmpty {
                    Text(row.styleLabel).font(.subheadline).foregroundStyle(.secondary)
                }
                HStack(spacing: Spacing.s) {
                    if let volume = row.volumeText { Text(volume) }
                    Text("\(row.ingredientCount) ingrédients")
                    if row.isBuiltIn { Text("Préchargée") }
                }
                .font(.caption)
                .foregroundStyle(.secondary)
            }
            Spacer(minLength: 0)
            if row.isFavorite {
                Image(systemName: "star.fill").foregroundStyle(Palette.accent)
                    .accessibilityLabel("Favori")
            }
        }
        .padding(.vertical, Spacing.xs)
        .accessibilityElement(children: .combine)
    }
}
