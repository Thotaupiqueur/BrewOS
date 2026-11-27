import Foundation
import Observation
import BrewCore

struct IngredientRowModel: Identifiable, Equatable {
    var id: UUID
    var name: String
    var amountText: String
    var detail: String
    var note: String?
    var provenance: ProvenanceSummary?
    var route: AppRoute?
}

struct IngredientGroupModel: Identifiable, Equatable {
    var kind: IngredientKind
    var rows: [IngredientRowModel]
    var id: String { kind.rawValue }
}

struct ShareRowModel: Identifiable, Equatable {
    var id: String
    var name: String
    var massText: String
    var percentText: String
}

struct GrainSectionModel {
    var shares: [ShareRowModel]
    var totalText: String
    var perLiterText: String?
    var explanation: Explanation
}

@MainActor
@Observable
final class RecipeDetailViewModel {
    let recipeID: UUID
    private let recipeStore: RecipeStore
    private let catalogStore: CatalogStore
    private let profileStore: ProfileStore

    init(recipeID: UUID, recipeStore: RecipeStore, catalogStore: CatalogStore, profileStore: ProfileStore) {
        self.recipeID = recipeID
        self.recipeStore = recipeStore
        self.catalogStore = catalogStore
        self.profileStore = profileStore
    }

    var recipe: Recipe? { recipeStore.recipe(id: recipeID) }
    private var formatter: QuantityFormatter { profileStore.formatter }
    private var catalog: Catalog { catalogStore.catalog }

    // MARK: Faits

    var generalFacts: [FactRow] {
        guard let recipe else { return [] }
        var rows = [FactRow(title: "Style", value: recipe.styleLabel.isEmpty ? "Non défini" : recipe.styleLabel)]
        if let id = recipe.referenceStyleID {
            rows.append(FactRow(title: "Style de référence", value: catalog.style(id: id).map { "\($0.code) · \($0.name)" } ?? "Introuvable (\(id))"))
        }
        rows.append(FactRow(title: "Volume conditionné", value: recipe.packagedVolumeLiters.map { formatter.volume(.liters($0)) } ?? "Non défini"))
        rows.append(FactRow(title: "Volume fermenté", value: recipe.fermenterVolumeLiters.map { formatter.volume(.liters($0)) } ?? "Non défini"))
        rows.append(FactRow(title: "Durée prévue", value: recipe.plannedDurationHours.map { RangeFormat.number($0, fraction: 0...1) + QuantityFormatter.nbsp + "h" } ?? "Non définie"))
        rows.append(FactRow(title: "Difficulté", value: recipe.difficulty?.label ?? "Non définie"))
        return rows
    }

    var processFacts: [FactRow] {
        guard let recipe else { return [] }
        let p = recipe.process
        func temperature(_ value: Double?) -> String { value.map { formatter.temperature(.celsius($0)) } ?? "Non défini" }
        func minutes(_ value: Int?) -> String { value.map { "\($0)" + QuantityFormatter.nbsp + "min" } ?? "Non défini" }
        var fermentation = "Non définie"
        switch (p.fermentationTemperatureMinC, p.fermentationTemperatureMaxC) {
        case let (low?, high?):
            fermentation = low == high ? formatter.temperature(.celsius(low)) : "\(formatter.temperature(.celsius(low))) à \(formatter.temperature(.celsius(high)))"
        case let (low?, nil): fermentation = "≥ " + formatter.temperature(.celsius(low))
        case let (nil, high?): fermentation = "≤ " + formatter.temperature(.celsius(high))
        default: break
        }
        return [
            FactRow(title: "Température d'empâtage", value: temperature(p.mashTemperatureC)),
            FactRow(title: "Durée d'empâtage", value: minutes(p.mashDurationMinutes)),
            FactRow(title: "Mash-out", value: temperature(p.mashOutTemperatureC)),
            FactRow(title: "Ébullition", value: minutes(p.boilDurationMinutes)),
            FactRow(title: "Fermentation", value: fermentation)
        ]
    }

    var targetFacts: [FactRow] {
        guard let recipe else { return [] }
        let t = recipe.targets
        func gravity(_ value: Double?) -> String { value.map { formatter.gravity(Gravity(specificGravity: $0)) } ?? "Non définie" }
        var fg = "Non définie"
        switch (t.finalGravityMin, t.finalGravityMax) {
        case let (low?, high?): fg = low == high ? gravity(low) : "\(gravity(low)) à \(gravity(high))"
        case let (low?, nil): fg = "≥ " + gravity(low)
        case let (nil, high?): fg = "≤ " + gravity(high)
        default: break
        }
        return [FactRow(title: "Densité initiale visée", value: gravity(t.originalGravity)),
                FactRow(title: "Densité finale visée", value: fg)]
    }

    // MARK: Ingrédients

    var ingredientGroups: [IngredientGroupModel] {
        guard let recipe else { return [] }
        return IngredientKind.allCases.compactMap { kind in
            let lines = recipe.ingredients(of: kind)
            guard !lines.isEmpty else { return nil }
            return IngredientGroupModel(kind: kind, rows: lines.map(row))
        }
    }

    private func row(_ line: RecipeIngredient) -> IngredientRowModel {
        var provenance: ProvenanceSummary?
        var route: AppRoute?
        if let id = line.catalogID {
            switch line.kind {
            case .malt:
                if let entry = catalog.malt(id: id) { provenance = catalog.provenance(of: entry); route = .catalogEntry(.malts, id) }
            case .hop:
                if let entry = catalog.hop(id: id) { provenance = catalog.provenance(of: entry); route = .catalogEntry(.hops, id) }
            case .yeast:
                if let entry = catalog.yeast(id: id) { provenance = catalog.provenance(of: entry); route = .catalogEntry(.yeasts, id) }
            case .additive:
                if let entry = catalog.additive(id: id) { provenance = catalog.provenance(of: entry); route = .catalogEntry(.additives, id) }
            }
        }
        return IngredientRowModel(id: line.id, name: line.name, amountText: amountText(line),
                                  detail: detailText(line), note: line.note, provenance: provenance, route: route)
    }

    private func amountText(_ line: RecipeIngredient) -> String {
        guard line.amount != nil else { return "À définir" }
        if let mass = line.mass { return formatter.mass(mass) }
        guard let volume = line.volume else { return "À définir" }
        if formatter.preferences.volume == .liters && volume.liters < 1 {
            return RangeFormat.number(volume.milliliters, fraction: 0...1) + QuantityFormatter.nbsp + "mL"
        }
        return formatter.volume(volume)
    }

    private func detailText(_ line: RecipeIngredient) -> String {
        var parts = [line.stage.label]
        switch line.stage {
        case .boil:
            if let minutes = line.timingMinutes { parts.append("\(minutes) min avant la fin") }
        case .whirlpool:
            if let minutes = line.timingMinutes { parts.append("palier de \(minutes) min") }
            if let t = line.temperatureC { parts.append("à " + formatter.temperature(.celsius(t))) }
        case .dryHop:
            if let days = line.durationDays { parts.append(RangeFormat.number(days, fraction: 0...1) + " j") }
        default:
            break
        }
        if let alpha = line.alphaAcidPercent { parts.append("α " + RangeFormat.number(alpha, fraction: 0...1) + " %") }
        return parts.joined(separator: " · ")
    }

    // MARK: Céréales

    var grainSection: GrainSectionModel? {
        guard let recipe else { return nil }
        var lines: [GrainBillLine] = []
        for line in recipe.ingredients(of: .malt) {
            if line.catalogID.flatMap({ catalog.malt(id: $0)?.category }) == .hulls { continue }
            guard let mass = line.mass else { continue }
            lines.append(GrainBillLine(id: line.id.uuidString, name: line.name, mass: mass))
        }
        let volume = recipe.packagedVolumeLiters.flatMap { $0 > 0 ? Volume.liters($0) : nil }
        guard let outcome = try? GrainBillCalculator().calculate(GrainBillInput(lines: lines, finalVolume: volume)) else { return nil }
        let value = outcome.value
        return GrainSectionModel(
            shares: value.shares.map {
                ShareRowModel(id: $0.id, name: $0.name, massText: formatter.mass($0.mass),
                              percentText: RangeFormat.number($0.percent, fraction: 1...1) + QuantityFormatter.nbsp + "%")
            },
            totalText: formatter.mass(value.totalMass),
            perLiterText: value.kilogramsPerLiter.map { RangeFormat.number($0, fraction: 0...3) + QuantityFormatter.nbsp + "kg/L" },
            explanation: outcome.explanation)
    }

    // MARK: Analyse

    var issues: [ValidationIssue] {
        guard let recipe else { return [] }
        return RecipeAnalyzer().analyze(recipe, catalog: catalog)
    }

    // MARK: Actions

    func markViewed() { recipeStore.markViewed(id: recipeID) }
    func toggleFavorite() { recipeStore.toggleFavorite(id: recipeID) }
    func duplicate() -> UUID? { recipeStore.duplicate(id: recipeID)?.id }
    func delete() { recipeStore.delete(id: recipeID) }
}
