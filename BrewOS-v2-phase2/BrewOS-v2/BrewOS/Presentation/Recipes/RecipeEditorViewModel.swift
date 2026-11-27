import Foundation
import Observation

enum EditorField: Hashable {
    case name, packagedVolume, fermenterVolume, duration
    case mashTemperature, mashDuration, mashOut, boil, fermentationMin, fermentationMax
    case originalGravity, finalGravityMin, finalGravityMax
}

/// Création et modification d'une recette. Les nombres sont saisis en unités de base : litres, °C, minutes, heures,
/// densité relative (SG). Un champ laissé vide reste « non défini » : aucune valeur par défaut n'est inventée.
@MainActor
@Observable
final class RecipeEditorViewModel {
    var name: String
    var summary: String
    var styleLabel: String
    /// Identifiant d'un style du catalogue, ou chaîne vide (aucun).
    var referenceStyleID: String
    var difficulty: RecipeDifficulty?
    var packagedVolumeText: String
    var fermenterVolumeText: String
    var durationText: String
    var mashTemperatureText: String
    var mashDurationText: String
    var mashOutText: String
    var boilText: String
    var fermentationMinText: String
    var fermentationMaxText: String
    var originalGravityText: String
    var finalGravityMinText: String
    var finalGravityMaxText: String
    var notes: String
    private(set) var ingredients: [RecipeIngredient]

    let isNew: Bool
    private let original: Recipe
    private let recipeStore: RecipeStore
    private let catalogStore: CatalogStore

    init(recipe: Recipe?, recipeStore: RecipeStore, catalogStore: CatalogStore, now: Date = Date()) {
        let base = recipe ?? Recipe.empty(now: now)
        original = base
        isNew = recipe == nil
        self.recipeStore = recipeStore
        self.catalogStore = catalogStore
        name = base.name
        summary = base.summary
        styleLabel = base.styleLabel
        referenceStyleID = base.referenceStyleID ?? ""
        difficulty = base.difficulty
        packagedVolumeText = base.packagedVolumeLiters.map(IngredientEditorViewModel.text) ?? ""
        fermenterVolumeText = base.fermenterVolumeLiters.map(IngredientEditorViewModel.text) ?? ""
        durationText = base.plannedDurationHours.map(IngredientEditorViewModel.text) ?? ""
        mashTemperatureText = base.process.mashTemperatureC.map(IngredientEditorViewModel.text) ?? ""
        mashDurationText = base.process.mashDurationMinutes.map { String($0) } ?? ""
        mashOutText = base.process.mashOutTemperatureC.map(IngredientEditorViewModel.text) ?? ""
        boilText = base.process.boilDurationMinutes.map { String($0) } ?? ""
        fermentationMinText = base.process.fermentationTemperatureMinC.map(IngredientEditorViewModel.text) ?? ""
        fermentationMaxText = base.process.fermentationTemperatureMaxC.map(IngredientEditorViewModel.text) ?? ""
        originalGravityText = base.targets.originalGravity.map(IngredientEditorViewModel.text) ?? ""
        finalGravityMinText = base.targets.finalGravityMin.map(IngredientEditorViewModel.text) ?? ""
        finalGravityMaxText = base.targets.finalGravityMax.map(IngredientEditorViewModel.text) ?? ""
        notes = base.notes
        ingredients = base.ingredients
    }

    var styleChoices: [CatalogChoice] {
        catalogStore.catalog.styles.sorted { $0.code < $1.code }.map { CatalogChoice(id: $0.id, name: "\($0.code) · \($0.name)") }
    }

    // MARK: Ingrédients

    func upsert(_ line: RecipeIngredient) {
        if let index = ingredients.firstIndex(where: { $0.id == line.id }) {
            ingredients[index] = line
        } else {
            ingredients.append(line)
        }
    }

    func removeIngredient(id: UUID) {
        ingredients.removeAll { $0.id == id }
    }

    func ingredients(of kind: IngredientKind) -> [RecipeIngredient] {
        ingredients.filter { $0.kind == kind }
    }

    // MARK: Validation et construction

    private struct Evaluation {
        var errors: [EditorField: String] = [:]
        var recipe: Recipe
    }

    private func evaluate() -> Evaluation {
        var result = Evaluation(recipe: original)
        var r = original

        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmedName.isEmpty { result.errors[.name] = "Le nom est obligatoire." }
        r.name = trimmedName
        r.summary = summary.trimmingCharacters(in: .whitespacesAndNewlines)
        r.styleLabel = styleLabel.trimmingCharacters(in: .whitespacesAndNewlines)
        r.referenceStyleID = referenceStyleID.isEmpty ? nil : referenceStyleID
        r.difficulty = difficulty
        r.notes = notes.trimmingCharacters(in: .whitespacesAndNewlines)
        r.ingredients = ingredients

        r.packagedVolumeLiters = number(packagedVolumeText, .packagedVolume, 0.1...1_000, "L", &result.errors)
        r.fermenterVolumeLiters = number(fermenterVolumeText, .fermenterVolume, 0.1...1_000, "L", &result.errors)
        r.plannedDurationHours = number(durationText, .duration, 0...1_000, "h", &result.errors)
        r.process.mashTemperatureC = number(mashTemperatureText, .mashTemperature, 0...100, "°C", &result.errors)
        r.process.mashDurationMinutes = number(mashDurationText, .mashDuration, 0...1_000, "min", &result.errors).map { Int($0.rounded()) }
        r.process.mashOutTemperatureC = number(mashOutText, .mashOut, 0...100, "°C", &result.errors)
        r.process.boilDurationMinutes = number(boilText, .boil, 0...1_000, "min", &result.errors).map { Int($0.rounded()) }
        r.process.fermentationTemperatureMinC = number(fermentationMinText, .fermentationMin, 0...100, "°C", &result.errors)
        r.process.fermentationTemperatureMaxC = number(fermentationMaxText, .fermentationMax, 0...100, "°C", &result.errors)
        r.targets.originalGravity = number(originalGravityText, .originalGravity, 0.990...1.200, "", &result.errors, digits: 3)
        r.targets.finalGravityMin = number(finalGravityMinText, .finalGravityMin, 0.990...1.200, "", &result.errors, digits: 3)
        r.targets.finalGravityMax = number(finalGravityMaxText, .finalGravityMax, 0.990...1.200, "", &result.errors, digits: 3)

        result.recipe = r
        return result
    }

    var fieldErrors: [EditorField: String] { evaluate().errors }

    func error(for field: EditorField) -> String? { fieldErrors[field] }

    /// La recette construite à partir des champs, ou `nil` si un champ est invalide.
    func buildRecipe() -> Recipe? {
        let evaluation = evaluate()
        return evaluation.errors.isEmpty ? evaluation.recipe : nil
    }

    var hasChanges: Bool {
        let evaluation = evaluate()
        if isNew { return !evaluation.recipe.name.isEmpty || !ingredients.isEmpty }
        return evaluation.errors.isEmpty ? evaluation.recipe != original : true
    }

    var canSave: Bool {
        let evaluation = evaluate()
        guard evaluation.errors.isEmpty else { return false }
        return isNew || evaluation.recipe != original
    }

    @discardableResult
    func save() -> Bool {
        guard let recipe = buildRecipe() else { return false }
        return recipeStore.save(recipe)
    }

    private func number(_ text: String, _ field: EditorField, _ range: ClosedRange<Double>, _ unit: String,
                        _ errors: inout [EditorField: String], digits: Int = 1) -> Double? {
        let trimmed = text.trimmingCharacters(in: .whitespaces)
        guard !trimmed.isEmpty else { return nil }
        guard let value = IngredientEditorViewModel.parse(trimmed) else {
            errors[field] = "Ce n'est pas un nombre."
            return nil
        }
        guard range.contains(value) else {
            let low = RangeFormat.number(range.lowerBound, fraction: digits...digits)
            let high = RangeFormat.number(range.upperBound, fraction: digits...digits)
            errors[field] = "Valeur attendue entre \(low) et \(high)" + (unit.isEmpty ? "." : " \(unit).")
            return nil
        }
        return value
    }
}
