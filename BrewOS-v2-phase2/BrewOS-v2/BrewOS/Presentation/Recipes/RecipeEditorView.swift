import SwiftUI

private struct IngredientTarget: Identifiable {
    let id = UUID()
    let existing: RecipeIngredient?
}

struct RecipeEditorView: View {
    let recipe: Recipe?
    @Environment(RecipeStore.self) private var recipeStore
    @Environment(CatalogStore.self) private var catalogStore

    var body: some View {
        RecipeEditorContent(recipe: recipe, recipeStore: recipeStore, catalogStore: catalogStore)
    }
}

private struct RecipeEditorContent: View {
    @State private var viewModel: RecipeEditorViewModel
    @State private var ingredientTarget: IngredientTarget?
    @State private var confirmDiscard = false
    @Environment(\.dismiss) private var dismiss

    init(recipe: Recipe?, recipeStore: RecipeStore, catalogStore: CatalogStore) {
        _viewModel = State(initialValue: RecipeEditorViewModel(recipe: recipe, recipeStore: recipeStore,
                                                              catalogStore: catalogStore))
    }

    var body: some View {
        let errors = viewModel.fieldErrors
        NavigationStack {
            Form {
                Section("Général") {
                    TextField("Nom", text: $viewModel.name)
                    fieldError(errors[.name])
                    TextField("Description (facultatif)", text: $viewModel.summary, axis: .vertical)
                    TextField("Style (comme tu le nommes)", text: $viewModel.styleLabel)
                    Picker("Style de référence", selection: $viewModel.referenceStyleID) {
                        Text("Aucun").tag("")
                        ForEach(viewModel.styleChoices) { Text($0.name).tag($0.id) }
                    }
                    Picker("Difficulté", selection: $viewModel.difficulty) {
                        Text("Non définie").tag(RecipeDifficulty?.none)
                        ForEach(RecipeDifficulty.allCases) { Text($0.label).tag(RecipeDifficulty?.some($0)) }
                    }
                }

                Section {
                    NumberRow(title: "Volume conditionné", text: $viewModel.packagedVolumeText, unit: "L", error: errors[.packagedVolume])
                    NumberRow(title: "Volume fermenté", text: $viewModel.fermenterVolumeText, unit: "L", error: errors[.fermenterVolume])
                    NumberRow(title: "Durée prévue", text: $viewModel.durationText, unit: "h", error: errors[.duration])
                } header: {
                    Text("Volumes et durée")
                } footer: {
                    Text("Saisie en litres et en heures. Un champ vide reste non défini.")
                }

                Section {
                    NumberRow(title: "Température d'empâtage", text: $viewModel.mashTemperatureText, unit: "°C", error: errors[.mashTemperature])
                    NumberRow(title: "Durée d'empâtage", text: $viewModel.mashDurationText, unit: "min", error: errors[.mashDuration])
                    NumberRow(title: "Mash-out", text: $viewModel.mashOutText, unit: "°C", error: errors[.mashOut])
                    NumberRow(title: "Ébullition", text: $viewModel.boilText, unit: "min", error: errors[.boil])
                    NumberRow(title: "Fermentation, minimum", text: $viewModel.fermentationMinText, unit: "°C", error: errors[.fermentationMin])
                    NumberRow(title: "Fermentation, maximum", text: $viewModel.fermentationMaxText, unit: "°C", error: errors[.fermentationMax])
                } header: {
                    Text("Procédé")
                } footer: {
                    Text("Saisie en °C et en minutes. Aucune valeur n'est imposée.")
                }

                Section {
                    NumberRow(title: "Densité initiale", text: $viewModel.originalGravityText, unit: "SG", error: errors[.originalGravity])
                    NumberRow(title: "Densité finale, minimum", text: $viewModel.finalGravityMinText, unit: "SG", error: errors[.finalGravityMin])
                    NumberRow(title: "Densité finale, maximum", text: $viewModel.finalGravityMaxText, unit: "SG", error: errors[.finalGravityMax])
                } header: {
                    Text("Objectifs (valeurs théoriques)")
                } footer: {
                    Text("Densité relative, par exemple 1.055. Ce sont tes objectifs, pas des résultats calculés.")
                }

                ForEach(IngredientKind.allCases) { kind in
                    let lines = viewModel.ingredients(of: kind)
                    if !lines.isEmpty {
                        Section(kind.pluralLabel) {
                            ForEach(lines) { line in
                                Button {
                                    ingredientTarget = IngredientTarget(existing: line)
                                } label: {
                                    HStack {
                                        Text(line.name).foregroundStyle(.primary)
                                        Spacer()
                                        if let amount = line.amount {
                                            Text(IngredientEditorViewModel.text(amount) + QuantityFormatter.nbsp + line.unit.symbol)
                                                .font(Typography.measurement)
                                                .foregroundStyle(.secondary)
                                        } else {
                                            Text("À définir").foregroundStyle(.secondary)
                                        }
                                    }
                                }
                                .swipeActions {
                                    Button(role: .destructive) {
                                        viewModel.removeIngredient(id: line.id)
                                    } label: {
                                        Label("Supprimer", systemImage: "trash")
                                    }
                                }
                            }
                        }
                    }
                }

                Section {
                    Button {
                        ingredientTarget = IngredientTarget(existing: nil)
                    } label: {
                        Label("Ajouter un ingrédient", systemImage: "plus.circle")
                    }
                } footer: {
                    Text("Choisis un ingrédient du catalogue (avec sa source) ou crée un ingrédient personnalisé.")
                }

                Section("Notes") {
                    TextField("Notes personnelles", text: $viewModel.notes, axis: .vertical)
                }
            }
            .navigationTitle(viewModel.isNew ? "Nouvelle recette" : "Modifier la recette")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Annuler") {
                        if viewModel.hasChanges { confirmDiscard = true } else { dismiss() }
                    }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Enregistrer") {
                        if viewModel.save() { dismiss() }
                    }
                    .disabled(!viewModel.canSave)
                }
            }
            .interactiveDismissDisabled(viewModel.hasChanges)
            .confirmationDialog("Abandonner les modifications ?", isPresented: $confirmDiscard, titleVisibility: .visible) {
                Button("Abandonner", role: .destructive) { dismiss() }
                Button("Continuer à modifier", role: .cancel) {}
            }
            .sheet(item: $ingredientTarget) { target in
                IngredientEditorSheet(existing: target.existing, defaultKind: .malt) { line in
                    viewModel.upsert(line)
                }
            }
        }
    }

    @ViewBuilder
    private func fieldError(_ message: String?) -> some View {
        if let message {
            Text(message).font(.caption).foregroundStyle(Palette.critical)
        }
    }
}

private struct NumberRow: View {
    let title: String
    @Binding var text: String
    let unit: String
    let error: String?

    var body: some View {
        VStack(alignment: .leading, spacing: Spacing.xs) {
            HStack {
                Text(title)
                Spacer(minLength: Spacing.s)
                TextField("Non défini", text: $text)
                    .keyboardType(.decimalPad)
                    .multilineTextAlignment(.trailing)
                    .frame(maxWidth: 110)
                    .accessibilityLabel("\(title), en \(unit)")
                Text(unit).foregroundStyle(.secondary)
            }
            if let error {
                Text(error).font(.caption).foregroundStyle(Palette.critical)
            }
        }
    }
}
