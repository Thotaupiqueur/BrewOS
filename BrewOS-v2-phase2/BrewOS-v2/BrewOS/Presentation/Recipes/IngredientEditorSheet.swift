import SwiftUI

struct IngredientEditorSheet: View {
    let existing: RecipeIngredient?
    let defaultKind: IngredientKind
    let onSave: (RecipeIngredient) -> Void

    @Environment(CatalogStore.self) private var catalogStore

    var body: some View {
        IngredientEditorContent(existing: existing, defaultKind: defaultKind, catalogStore: catalogStore, onSave: onSave)
    }
}

private struct IngredientEditorContent: View {
    @State private var viewModel: IngredientEditorViewModel
    @Environment(\.dismiss) private var dismiss
    private let onSave: (RecipeIngredient) -> Void

    init(existing: RecipeIngredient?, defaultKind: IngredientKind, catalogStore: CatalogStore,
         onSave: @escaping (RecipeIngredient) -> Void) {
        _viewModel = State(initialValue: IngredientEditorViewModel(existing: existing, defaultKind: defaultKind,
                                                                  catalogStore: catalogStore))
        self.onSave = onSave
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    if viewModel.isNew {
                        Picker("Type", selection: $viewModel.kind) {
                            ForEach(IngredientKind.allCases) { Text($0.label).tag($0) }
                        }
                    }
                    Picker("Catalogue", selection: $viewModel.catalogSelection) {
                        Text("Ingrédient personnalisé").tag("")
                        ForEach(viewModel.choices) { Text($0.name).tag($0.id) }
                    }
                    TextField("Nom", text: $viewModel.name)
                } footer: {
                    Text(viewModel.catalogSelection.isEmpty
                         ? "Un ingrédient personnalisé n'a aucune donnée technique du catalogue : seules tes saisies comptent."
                         : "Les données techniques viennent du catalogue, avec leur source.")
                }

                Section("Quantité") {
                    HStack {
                        TextField("Quantité (facultatif)", text: $viewModel.amountText)
                            .keyboardType(.decimalPad)
                        Picker("Unité", selection: $viewModel.unit) {
                            ForEach(viewModel.unitChoices) { Text($0.symbol).tag($0) }
                        }
                        .labelsHidden()
                    }
                }

                Section("Moment d'utilisation") {
                    Picker("Étape", selection: $viewModel.stage) {
                        ForEach(viewModel.stageChoices) { Text($0.label).tag($0) }
                    }
                    if viewModel.showsTiming {
                        TextField(viewModel.timingLabel, text: $viewModel.timingText).keyboardType(.numberPad)
                    }
                    if viewModel.showsTemperature {
                        TextField("Température du palier (°C)", text: $viewModel.temperatureText).keyboardType(.decimalPad)
                    }
                    if viewModel.showsDuration {
                        TextField("Durée du dry hop (jours)", text: $viewModel.durationText).keyboardType(.decimalPad)
                    }
                }

                if viewModel.showsAlpha {
                    Section {
                        TextField("Acide alpha du paquet (%)", text: $viewModel.alphaText).keyboardType(.decimalPad)
                    } header: {
                        Text("Acide alpha")
                    } footer: {
                        Text((viewModel.alphaHint.map { $0 + ". " } ?? "") + "Relève la valeur sur l'étiquette : elle varie selon le lot.")
                    }
                }

                Section("Note") {
                    TextField("Note (facultatif)", text: $viewModel.note, axis: .vertical)
                }

                if !viewModel.errors.isEmpty {
                    Section {
                        ForEach(viewModel.errors, id: \.self) { error in
                            Label(error, systemImage: "exclamationmark.triangle")
                                .font(.footnote)
                                .foregroundStyle(Palette.critical)
                        }
                    }
                }
            }
            .navigationTitle(viewModel.isNew ? "Nouvel ingrédient" : "Modifier l'ingrédient")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Annuler") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("OK") {
                        if let line = viewModel.build() {
                            onSave(line)
                            dismiss()
                        }
                    }
                    .disabled(!viewModel.canSave)
                }
            }
            .onChange(of: viewModel.kind) { _, _ in viewModel.kindChanged() }
            .onChange(of: viewModel.catalogSelection) { _, _ in viewModel.catalogSelectionChanged() }
            .onChange(of: viewModel.stage) { _, _ in viewModel.stageChanged() }
        }
    }
}
