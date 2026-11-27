import Foundation
import BrewCore

enum RecipeDifficulty: String, Codable, CaseIterable, Identifiable {
    case beginner, intermediate, advanced

    var id: String { rawValue }

    var label: String {
        switch self {
        case .beginner: return "Débutant"
        case .intermediate: return "Intermédiaire"
        case .advanced: return "Avancé"
        }
    }
}

enum IngredientKind: String, Codable, CaseIterable, Identifiable {
    case malt, hop, yeast, additive

    var id: String { rawValue }

    var label: String {
        switch self {
        case .malt: return "Malt ou céréale"
        case .hop: return "Houblon"
        case .yeast: return "Levure"
        case .additive: return "Autre ingrédient"
        }
    }

    var pluralLabel: String {
        switch self {
        case .malt: return "Malts et céréales"
        case .hop: return "Houblons"
        case .yeast: return "Levure"
        case .additive: return "Autres ingrédients"
        }
    }
}

/// Moment d'utilisation d'un ingrédient dans le procédé.
enum IngredientStage: String, Codable, CaseIterable, Identifiable {
    case mash, firstWort, boil, whirlpool, dryHop, fermentation, packaging

    var id: String { rawValue }

    var label: String {
        switch self {
        case .mash: return "Empâtage"
        case .firstWort: return "First wort hopping"
        case .boil: return "Ébullition"
        case .whirlpool: return "Whirlpool"
        case .dryHop: return "Dry hop"
        case .fermentation: return "Fermentation"
        case .packaging: return "Conditionnement"
        }
    }
}

enum AmountUnit: String, Codable, CaseIterable, Identifiable {
    case grams, kilograms, milliliters, liters

    var id: String { rawValue }

    var symbol: String {
        switch self {
        case .grams: return "g"
        case .kilograms: return "kg"
        case .milliliters: return "mL"
        case .liters: return "L"
        }
    }

    var isMass: Bool { self == .grams || self == .kilograms }
}

/// Une ligne d'ingrédient d'une recette. Elle référence le catalogue par `catalogID`, ou est « personnalisée »
/// (`catalogID == nil`) : dans ce cas toutes les données techniques sont celles saisies par l'utilisateur.
struct RecipeIngredient: Identifiable, Equatable {
    var id: UUID
    var kind: IngredientKind
    var catalogID: String?
    /// Nom affiché. Copie du nom du catalogue au moment de l'ajout, pour rester lisible si le catalogue évolue.
    var name: String
    var amount: Double?
    var unit: AmountUnit
    var stage: IngredientStage
    /// Ébullition : minutes avant la fin. Whirlpool : minutes de palier.
    var timingMinutes: Int?
    var temperatureC: Double?
    /// Dry hop : durée en jours.
    var durationDays: Double?
    /// Acide alpha réellement utilisé (étiquette du paquet), pour un houblon.
    var alphaAcidPercent: Double?
    var note: String?

    init(id: UUID = UUID(), kind: IngredientKind, catalogID: String? = nil, name: String,
         amount: Double? = nil, unit: AmountUnit = .grams, stage: IngredientStage,
         timingMinutes: Int? = nil, temperatureC: Double? = nil, durationDays: Double? = nil,
         alphaAcidPercent: Double? = nil, note: String? = nil) {
        self.id = id
        self.kind = kind
        self.catalogID = catalogID
        self.name = name
        self.amount = amount
        self.unit = unit
        self.stage = stage
        self.timingMinutes = timingMinutes
        self.temperatureC = temperatureC
        self.durationDays = durationDays
        self.alphaAcidPercent = alphaAcidPercent
        self.note = note
    }

    /// Masse, si la ligne est exprimée en unité de masse et que la quantité est renseignée.
    var mass: Mass? {
        guard let amount, unit.isMass else { return nil }
        return unit == .kilograms ? .kilograms(amount) : .grams(amount)
    }

    /// Volume, si la ligne est exprimée en unité de volume et que la quantité est renseignée.
    var volume: Volume? {
        guard let amount, !unit.isMass else { return nil }
        return unit == .liters ? .liters(amount) : .milliliters(amount)
    }
}

/// Paramètres de procédé : tous facultatifs. Une valeur absente signifie « non définie », jamais une valeur par défaut.
struct ProcessParameters: Equatable {
    var mashTemperatureC: Double?
    var mashDurationMinutes: Int?
    var mashOutTemperatureC: Double?
    var boilDurationMinutes: Int?
    var fermentationTemperatureMinC: Double?
    var fermentationTemperatureMaxC: Double?

    static let none = ProcessParameters()
}

/// Objectifs saisis par l'utilisateur (valeurs théoriques, pas des mesures).
struct RecipeTargets: Equatable {
    var originalGravity: Double?
    var finalGravityMin: Double?
    var finalGravityMax: Double?

    static let none = RecipeTargets()
}

struct Recipe: Identifiable, Equatable {
    var id: UUID
    var name: String
    var summary: String
    /// Style tel que l'utilisateur le nomme (peut ne pas exister dans le BJCP).
    var styleLabel: String
    /// Style de référence du catalogue, pour la comparaison.
    var referenceStyleID: String?
    var packagedVolumeLiters: Double?
    var fermenterVolumeLiters: Double?
    var plannedDurationHours: Double?
    var difficulty: RecipeDifficulty?
    var notes: String
    var isFavorite: Bool
    var isBuiltIn: Bool
    var createdAt: Date
    var updatedAt: Date
    var lastViewedAt: Date?
    var process: ProcessParameters
    var targets: RecipeTargets
    var ingredients: [RecipeIngredient]

    static func empty(now: Date = Date()) -> Recipe {
        Recipe(id: UUID(), name: "", summary: "", styleLabel: "", referenceStyleID: nil,
               packagedVolumeLiters: nil, fermenterVolumeLiters: nil, plannedDurationHours: nil,
               difficulty: nil, notes: "", isFavorite: false, isBuiltIn: false,
               createdAt: now, updatedAt: now, lastViewedAt: nil,
               process: .none, targets: .none, ingredients: [])
    }

    func ingredients(of kind: IngredientKind) -> [RecipeIngredient] {
        ingredients.filter { $0.kind == kind }
    }

    /// Copie indépendante : nouvel identifiant, nouveaux identifiants de lignes, ni favori ni préchargée.
    func duplicated(now: Date = Date()) -> Recipe {
        var copy = self
        copy.id = UUID()
        copy.name = name + " (copie)"
        copy.isBuiltIn = false
        copy.isFavorite = false
        copy.createdAt = now
        copy.updatedAt = now
        copy.lastViewedAt = nil
        copy.ingredients = ingredients.map { line in
            var newLine = line
            newLine.id = UUID()
            return newLine
        }
        return copy
    }
}
