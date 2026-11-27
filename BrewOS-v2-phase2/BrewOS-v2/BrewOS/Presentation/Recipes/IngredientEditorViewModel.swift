import Foundation
import Observation

struct CatalogChoice: Identifiable, Equatable {
    var id: String
    var name: String
}

/// Édition d'une ligne d'ingrédient : choix dans le catalogue ou ingrédient personnalisé.
/// Les nombres sont saisis en unités de base (g/kg, mL/L, °C, minutes, jours).
@MainActor
@Observable
final class IngredientEditorViewModel {
    var kind: IngredientKind
    /// Identifiant du catalogue, ou chaîne vide pour un ingrédient personnalisé.
    var catalogSelection: String
    var name: String
    var amountText: String
    var unit: AmountUnit
    var stage: IngredientStage
    var timingText: String
    var temperatureText: String
    var durationText: String
    var alphaText: String
    var note: String

    let isNew: Bool
    private let lineID: UUID
    private let catalogStore: CatalogStore

    init(existing: RecipeIngredient?, defaultKind: IngredientKind = .malt, catalogStore: CatalogStore) {
        self.catalogStore = catalogStore
        isNew = existing == nil
        lineID = existing?.id ?? UUID()
        let kind = existing?.kind ?? defaultKind
        self.kind = kind
        catalogSelection = existing?.catalogID ?? ""
        name = existing?.name ?? ""
        amountText = existing?.amount.map { Self.text($0) } ?? ""
        unit = existing?.unit ?? Self.defaultUnit(kind)
        stage = existing?.stage ?? Self.defaultStage(kind)
        timingText = existing?.timingMinutes.map { String($0) } ?? ""
        temperatureText = existing?.temperatureC.map { Self.text($0) } ?? ""
        durationText = existing?.durationDays.map { Self.text($0) } ?? ""
        alphaText = existing?.alphaAcidPercent.map { Self.text($0) } ?? ""
        note = existing?.note ?? ""
    }

    // MARK: Choix

    var choices: [CatalogChoice] {
        let catalog = catalogStore.catalog
        switch kind {
        case .malt: return catalog.malts.map { CatalogChoice(id: $0.id, name: $0.name) }
        case .hop: return catalog.hops.map { CatalogChoice(id: $0.id, name: $0.name) }
        case .yeast: return catalog.yeasts.map { CatalogChoice(id: $0.id, name: $0.name) }
        case .additive: return catalog.additives.map { CatalogChoice(id: $0.id, name: $0.name) }
        }
    }

    var stageChoices: [IngredientStage] {
        switch kind {
        case .malt: return [.mash, .boil]
        case .hop: return [.firstWort, .boil, .whirlpool, .dryHop]
        case .yeast: return [.fermentation]
        case .additive: return [.mash, .boil, .whirlpool, .fermentation, .packaging]
        }
    }

    var unitChoices: [AmountUnit] {
        switch kind {
        case .malt: return [.kilograms, .grams]
        case .hop, .yeast: return [.grams]
        case .additive: return [.grams, .kilograms, .milliliters, .liters]
        }
    }

    var showsTiming: Bool { kind == .hop && (stage == .boil || stage == .whirlpool) }
    var showsTemperature: Bool { kind == .hop && stage == .whirlpool }
    var showsDuration: Bool { kind == .hop && stage == .dryHop }
    var showsAlpha: Bool { kind == .hop && stage != .dryHop }

    /// Plage d'acide alpha du fabricant, affichée comme repère (jamais appliquée automatiquement).
    var alphaHint: String? {
        guard kind == .hop, let range = catalogStore.catalog.hop(id: catalogSelection)?.alphaAcidPercent else { return nil }
        return "Plage du fabricant : " + RangeFormat.plain(range, unit: "%", fraction: 0...1)
    }

    var timingLabel: String { stage == .boil ? "Minutes avant la fin de l'ébullition" : "Durée du palier (min)" }

    // MARK: Réactions aux changements

    func kindChanged() {
        catalogSelection = ""
        unit = Self.defaultUnit(kind)
        stage = Self.defaultStage(kind)
        if isNew { name = "" }
    }

    func catalogSelectionChanged() {
        guard let choice = choices.first(where: { $0.id == catalogSelection }) else { return }
        name = choice.name
    }

    func stageChanged() {
        if stage != .whirlpool { temperatureText = "" }
        if stage != .dryHop { durationText = "" }
        if !(stage == .boil || stage == .whirlpool) { timingText = "" }
    }

    // MARK: Validation

    var errors: [String] {
        var errors: [String] = []
        if name.trimmingCharacters(in: .whitespaces).isEmpty { errors.append("Le nom est obligatoire.") }
        if let message = numberError(amountText, label: "La quantité", range: 0...100_000, exclusiveLowerBound: true) { errors.append(message) }
        if showsAlpha, let message = numberError(alphaText, label: "L'acide alpha", range: 0...40, exclusiveLowerBound: true) { errors.append(message) }
        if showsTiming, let message = numberError(timingText, label: "La durée", range: 0...1_000, exclusiveLowerBound: false) { errors.append(message) }
        if showsTemperature, let message = numberError(temperatureText, label: "La température", range: 0...100, exclusiveLowerBound: false) { errors.append(message) }
        if showsDuration, let message = numberError(durationText, label: "La durée de dry hop", range: 0...60, exclusiveLowerBound: false) { errors.append(message) }
        return errors
    }

    var canSave: Bool { errors.isEmpty }

    func build() -> RecipeIngredient? {
        guard canSave else { return nil }
        return RecipeIngredient(
            id: lineID,
            kind: kind,
            catalogID: catalogSelection.isEmpty ? nil : catalogSelection,
            name: name.trimmingCharacters(in: .whitespaces),
            amount: Self.parse(amountText),
            unit: unit,
            stage: stage,
            timingMinutes: showsTiming ? Self.parse(timingText).map { Int($0.rounded()) } : nil,
            temperatureC: showsTemperature ? Self.parse(temperatureText) : nil,
            durationDays: showsDuration ? Self.parse(durationText) : nil,
            alphaAcidPercent: showsAlpha ? Self.parse(alphaText) : nil,
            note: note.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? nil : note.trimmingCharacters(in: .whitespacesAndNewlines))
    }

    // MARK: Utilitaires

    private func numberError(_ text: String, label: String, range: ClosedRange<Double>, exclusiveLowerBound: Bool) -> String? {
        let trimmed = text.trimmingCharacters(in: .whitespaces)
        guard !trimmed.isEmpty else { return nil }
        guard let value = Self.parse(trimmed) else { return "\(label) n'est pas un nombre." }
        if value < range.lowerBound || (exclusiveLowerBound && value == range.lowerBound) || value > range.upperBound {
            return "\(label) est hors de la plage admise."
        }
        return nil
    }

    static func parse(_ text: String) -> Double? {
        let cleaned = text.trimmingCharacters(in: .whitespaces).replacingOccurrences(of: ",", with: ".")
        return cleaned.isEmpty ? nil : Double(cleaned)
    }

    static func text(_ value: Double) -> String {
        value.formatted(.number.precision(.fractionLength(0...3)).locale(Locale(identifier: "fr_FR")).grouping(.never))
    }

    private static func defaultUnit(_ kind: IngredientKind) -> AmountUnit {
        kind == .malt ? .kilograms : .grams
    }

    private static func defaultStage(_ kind: IngredientKind) -> IngredientStage {
        switch kind {
        case .malt: return .mash
        case .hop: return .boil
        case .yeast: return .fermentation
        case .additive: return .fermentation
        }
    }
}
