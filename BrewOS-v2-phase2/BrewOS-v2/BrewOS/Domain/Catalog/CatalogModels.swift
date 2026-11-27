import Foundation
import BrewCore

// MARK: - Entrées du catalogue
//
// Règle : chaque entrée référence au moins une source (`sourceIds`). Toute valeur technique absente de la
// source reste `nil` : elle n'est jamais estimée.

protocol CatalogEntry: Identifiable, Hashable {
    var id: String { get }
    var name: String { get }
    var sourceIds: [String] { get }
    var dataNotes: String? { get }
}

enum MaltCategory: String, Codable, CaseIterable, Hashable {
    case base, specialty, crystal, roasted, adjunct, sugar, hulls

    var label: String {
        switch self {
        case .base: return "Malt de base"
        case .specialty: return "Malt spécial"
        case .crystal: return "Malt caramel"
        case .roasted: return "Malt torréfié"
        case .adjunct: return "Céréale non maltée"
        case .sugar: return "Sucre"
        case .hulls: return "Aide à la filtration"
        }
    }
}

struct MaltEntry: CatalogEntry, Codable {
    var id: String
    var name: String
    var maker: String?
    var category: MaltCategory
    var colorEBC: ValueRange?
    var extractDryBasisPercent: ValueRange?
    var moisturePercent: ValueRange?
    var kolbachIndexPercent: ValueRange?
    var diastaticPowerWK: ValueRange?
    var usageNotes: String?
    var tags: [String]
    var sourceIds: [String]
    var dataNotes: String?
}

struct HopEntry: CatalogEntry, Codable {
    var id: String
    var name: String
    var origin: String?
    var alphaAcidPercent: ValueRange?
    var betaAcidPercent: ValueRange?
    var cohumulonePercentOfAlpha: ValueRange?
    var totalOilMlPer100g: ValueRange?
    var aromaDescriptors: [String]
    var sourceIds: [String]
    var dataNotes: String?
}

enum YeastForm: String, Codable, CaseIterable, Hashable {
    case dry, liquid
    var label: String { self == .dry ? "Sèche" : "Liquide" }
}

struct YeastEntry: CatalogEntry, Codable {
    var id: String
    var name: String
    var maker: String?
    var type: String
    var form: YeastForm
    var fermentationTemperatureC: ValueRange?
    var apparentAttenuationPercent: ValueRange?
    var flocculation: String?
    var dosageGramsPerHectoliter: ValueRange?
    var sourceIds: [String]
    var dataNotes: String?
}

struct AdditiveEntry: CatalogEntry, Codable {
    var id: String
    var name: String
    var category: String
    var usageNotes: String?
    var sourceIds: [String]
    var dataNotes: String?
}

struct WaterProfileEntry: CatalogEntry, Codable {
    var id: String
    var name: String
    var calciumMgPerL: Double?
    var magnesiumMgPerL: Double?
    var sodiumMgPerL: Double?
    var sulfateMgPerL: Double?
    var chlorideMgPerL: Double?
    var bicarbonateMgPerL: Double?
    var ph: Double?
    var totalHardnessFrenchDegrees: Double?
    var alkalinityFrenchDegrees: Double?
    var residualChlorineMgPerL: ValueRange?
    var sourceIds: [String]
    var dataNotes: String?
}

struct BeerStyle: CatalogEntry, Codable {
    var id: String
    var code: String
    var name: String
    var category: String
    var originalGravity: ValueRange
    var finalGravity: ValueRange
    var ibu: ValueRange
    var srm: ValueRange
    var abvPercent: ValueRange
    var sourceIds: [String]
    var dataNotes: String? { nil }

    /// Couleur de référence en EBC (conversion SRM × 1,97).
    var ebc: ValueRange {
        ValueRange(min: srm.min.map { BeerColor.srm($0).ebc }, max: srm.max.map { BeerColor.srm($0).ebc })
    }
}

// MARK: - Provenance

extension Reliability {
    /// Ordre de confiance, du plus fiable (3) au moins fiable (0). Sert à retenir la source la plus faible d'une entrée.
    var trustRank: Int {
        switch self {
        case .manufacturer: return 3
        case .bibliographic: return 2
        case .userEntered: return 1
        case .indicative: return 0
        }
    }
}

/// Résumé de provenance d'une entrée, destiné à l'affichage.
struct ProvenanceSummary: Equatable {
    var reliability: Reliability
    /// Vraie si toutes les sources de l'entrée portent une date de vérification.
    var isVerified: Bool
    /// Date de vérification la plus ancienne parmi les sources vérifiées.
    var verifiedOn: Date?

    var isIndicative: Bool { reliability == .indicative }
}

enum CatalogCategory: String, CaseIterable, Identifiable {
    case malts, hops, yeasts, additives, waters

    var id: String { rawValue }

    var title: String {
        switch self {
        case .malts: return "Malts et céréales"
        case .hops: return "Houblons"
        case .yeasts: return "Levures"
        case .additives: return "Autres ingrédients"
        case .waters: return "Profils d'eau"
        }
    }

    var systemImage: String {
        switch self {
        case .malts: return "leaf"
        case .hops: return "tree"
        case .yeasts: return "circle.hexagongrid"
        case .additives: return "drop.degreesign"
        case .waters: return "drop"
        }
    }
}

// MARK: - Catalogue complet

struct Catalog: Equatable {
    var catalogVersion: String
    var sources: [String: DataSource]
    var malts: [MaltEntry]
    var hops: [HopEntry]
    var yeasts: [YeastEntry]
    var additives: [AdditiveEntry]
    var waterProfiles: [WaterProfileEntry]
    var styles: [BeerStyle]

    static let empty = Catalog(catalogVersion: "", sources: [:], malts: [], hops: [], yeasts: [],
                               additives: [], waterProfiles: [], styles: [])

    func malt(id: String) -> MaltEntry? { malts.first { $0.id == id } }
    func hop(id: String) -> HopEntry? { hops.first { $0.id == id } }
    func yeast(id: String) -> YeastEntry? { yeasts.first { $0.id == id } }
    func additive(id: String) -> AdditiveEntry? { additives.first { $0.id == id } }
    func water(id: String) -> WaterProfileEntry? { waterProfiles.first { $0.id == id } }
    func style(id: String) -> BeerStyle? { styles.first { $0.id == id } }

    func sources(for entry: some CatalogEntry) -> [DataSource] {
        entry.sourceIds.compactMap { sources[$0] }
    }

    func provenance(of entry: some CatalogEntry) -> ProvenanceSummary {
        let list = sources(for: entry)
        guard let weakest = list.min(by: { $0.reliability.trustRank < $1.reliability.trustRank }) else {
            return ProvenanceSummary(reliability: .indicative, isVerified: false, verifiedOn: nil)
        }
        let dates = list.compactMap(\.verifiedOn)
        return ProvenanceSummary(reliability: weakest.reliability,
                                 isVerified: dates.count == list.count,
                                 verifiedOn: dates.min())
    }
}
