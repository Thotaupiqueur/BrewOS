import SwiftUI

struct RecipeDetailView: View {
    let recipeID: UUID
    @Environment(RecipeStore.self) private var recipeStore
    @Environment(CatalogStore.self) private var catalogStore
    @Environment(ProfileStore.self) private var profileStore

    var body: some View {
        RecipeDetailContent(recipeID: recipeID, recipeStore: recipeStore,
                            catalogStore: catalogStore, profileStore: profileStore)
    }
}

private struct RecipeDetailContent: View {
    @State private var viewModel: RecipeDetailViewModel
    @State private var showEditor = false
    @State private var confirmDeletion = false
    @State private var openedCopy: UUID?
    @Environment(\.dismiss) private var dismiss

    init(recipeID: UUID, recipeStore: RecipeStore, catalogStore: CatalogStore, profileStore: ProfileStore) {
        _viewModel = State(initialValue: RecipeDetailViewModel(recipeID: recipeID, recipeStore: recipeStore,
                                                              catalogStore: catalogStore, profileStore: profileStore))
    }

    var body: some View {
        Group {
            if let recipe = viewModel.recipe {
                content(recipe)
            } else {
                ContentUnavailableView("Recette introuvable", systemImage: "questionmark.folder",
                                       description: Text("Cette recette a été supprimée."))
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .navigationDestination(item: $openedCopy) { id in
            RecipeDetailView(recipeID: id)
        }
    }

    @ViewBuilder
    private func content(_ recipe: Recipe) -> some View {
        List {
            if !recipe.summary.isEmpty {
                Section { Text(recipe.summary).font(.callout) }
            }

            Section("Général") {
                ForEach(viewModel.generalFacts) { MeasureRow(title: $0.title, value: $0.value) }
            }

            Section("Procédé") {
                ForEach(viewModel.processFacts) { MeasureRow(title: $0.title, value: $0.value) }
            }

            Section {
                ForEach(viewModel.targetFacts) { MeasureRow(title: $0.title, value: $0.value) }
            } header: {
                Text("Objectifs")
            } footer: {
                Text("Valeurs théoriques saisies. Les valeurs calculées arrivent en phase 3.")
            }

            ForEach(viewModel.ingredientGroups) { group in
                Section(group.kind.pluralLabel) {
                    ForEach(group.rows) { row in
                        IngredientRowView(row: row)
                    }
                }
            }

            if let grain = viewModel.grainSection {
                Section {
                    ForEach(grain.shares) { share in
                        MeasureRow(title: share.name, value: share.percentText, detail: share.massText)
                    }
                    MeasureRow(title: "Masse totale", value: grain.totalText)
                    if let perLiter = grain.perLiterText {
                        MeasureRow(title: "Par litre conditionné", value: perLiter)
                    }
                    ExplanationView(explanation: grain.explanation)
                } header: {
                    Text("Répartition des céréales")
                } footer: {
                    Text("Les balles de riz ne sont pas comptées. Densité et couleur : phase 3.")
                }
            }

            Section {
                let issues = viewModel.issues
                if issues.isEmpty {
                    Label("Aucun point à signaler.", systemImage: "checkmark.circle")
                        .foregroundStyle(.secondary)
                } else {
                    ForEach(issues) { ValidationIssueRow(issue: $0) }
                }
            } header: {
                Text("Analyse")
            } footer: {
                Text("Les règles « empiriques » sont des usages courants, non normatifs. Les calculs complets arrivent en phase 3.")
            }

            if !recipe.notes.isEmpty {
                Section("Notes") { Text(recipe.notes).font(.callout) }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle(recipe.name)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    viewModel.toggleFavorite()
                } label: {
                    Label(recipe.isFavorite ? "Retirer des favoris" : "Ajouter aux favoris",
                          systemImage: recipe.isFavorite ? "star.fill" : "star")
                }
            }
            ToolbarItem(placement: .topBarTrailing) {
                Menu {
                    Button { showEditor = true } label: { Label("Modifier", systemImage: "pencil") }
                    Button { openedCopy = viewModel.duplicate() } label: { Label("Dupliquer", systemImage: "plus.square.on.square") }
                    Button(role: .destructive) { confirmDeletion = true } label: { Label("Supprimer", systemImage: "trash") }
                } label: {
                    Label("Actions", systemImage: "ellipsis.circle")
                }
            }
        }
        .sheet(isPresented: $showEditor) {
            RecipeEditorView(recipe: recipe)
        }
        .confirmationDialog("Supprimer cette recette ?", isPresented: $confirmDeletion, titleVisibility: .visible) {
            Button("Supprimer « \(recipe.name) »", role: .destructive) {
                viewModel.delete()
                dismiss()
            }
        } message: {
            Text("Cette action est définitive.")
        }
        .task { viewModel.markViewed() }
    }
}

private struct IngredientRowView: View {
    let row: IngredientRowModel

    var body: some View {
        if let route = row.route {
            NavigationLink(value: route) { rowContent }
        } else {
            rowContent
        }
    }

    private var rowContent: some View {
        VStack(alignment: .leading, spacing: Spacing.xs) {
            HStack(alignment: .firstTextBaseline) {
                Text(row.name).font(.body.weight(.semibold))
                Spacer(minLength: Spacing.s)
                Text(row.amountText).font(Typography.measurement)
            }
            Text(row.detail).font(.caption).foregroundStyle(.secondary)
            if let note = row.note {
                Text(note).font(.caption).foregroundStyle(.secondary)
            }
            if let provenance = row.provenance {
                ProvenanceBadge(summary: provenance)
            } else {
                Label("Ingrédient personnalisé", systemImage: "person")
                    .font(.caption).foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, Spacing.xs)
        .accessibilityElement(children: .combine)
    }
}
