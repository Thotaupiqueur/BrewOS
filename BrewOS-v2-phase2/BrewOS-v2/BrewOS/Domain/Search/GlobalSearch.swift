import Foundation
import BrewCore

enum SearchResultKind: String, CaseIterable, Identifiable {
    case recipe, style, malt, hop, yeast, additive, water

    var id: String { rawValue }

    var title: String {
        switch self {
        case .recipe: return "Recettes"
        case .style: return "Styles"
        case .malt: return "Malts et céréales"
        case .hop: return "Houblons"
        case .yeast: return "Levures"
        case .additive: return "Autres ingrédients"
        case .water: return "Profils d'eau"
        }
    }
}

/// Destination d'un résultat. Le domaine décrit la cible ; la navigation la traduit en route.
enum SearchTarget: Hashable {
    case recipe(UUID)
    case catalog(CatalogCategory, String)
    case style(String)
}

struct SearchResult: Identifiable, Equatable {
    var kind: SearchResultKind
    var title: String
    var subtitle: String
    var target: SearchTarget
    var id: String { kind.rawValue + "|" + String(describing: target) }
}

/// Recherche globale : recettes, styles et catalogue. Insensible à la casse et aux accents ;
/// tous les mots de la requête doivent être présents. Les articles de documentation seront ajoutés en phase 6.
struct GlobalSearch {
    var maxResultsPerKind = 20

    func search(_ query: String, recipes: [Recipe], catalog: Catalog) -> [SearchResult] {
        let tokens = TextNormalizer.tokens(query)
        guard !tokens.isEmpty else { return [] }

        var scored: [(score: Int, result: SearchResult)] = []

        func consider(_ kind: SearchResultKind, title: String, subtitle: String, target: SearchTarget, fields: [String]) {
            let name = TextNormalizer.fold(title)
            let haystack = ([name] + fields.map(TextNormalizer.fold)).joined(separator: " ")
            guard tokens.allSatisfy({ haystack.contains($0) }) else { return }
            let score: Int
            if let first = tokens.first, name.hasPrefix(first) { score = 0 }
            else if tokens.allSatisfy({ name.contains($0) }) { score = 1 }
            else { score = 2 }
            scored.append((score, SearchResult(kind: kind, title: title, subtitle: subtitle, target: target)))
        }

        for recipe in recipes {
            let names = recipe.ingredients.map(\.name)
            consider(.recipe, title: recipe.name, subtitle: recipe.styleLabel.isEmpty ? "Recette" : recipe.styleLabel,
                     target: .recipe(recipe.id),
                     fields: [recipe.styleLabel, recipe.summary, recipe.notes] + names)
        }
        for style in catalog.styles {
            consider(.style, title: style.name, subtitle: "BJCP \(style.code) · \(style.category)",
                     target: .style(style.id), fields: [style.code, style.category])
        }
        for m in catalog.malts {
            consider(.malt, title: m.name, subtitle: [m.maker, m.category.label].compactMap { $0 }.joined(separator: " · "),
                     target: .catalog(.malts, m.id), fields: [m.maker ?? "", m.category.label, m.usageNotes ?? ""] + m.tags)
        }
        for h in catalog.hops {
            consider(.hop, title: h.name, subtitle: h.origin ?? "Houblon",
                     target: .catalog(.hops, h.id), fields: [h.origin ?? ""] + h.aromaDescriptors)
        }
        for y in catalog.yeasts {
            consider(.yeast, title: y.name, subtitle: [y.maker, y.form.label].compactMap { $0 }.joined(separator: " · "),
                     target: .catalog(.yeasts, y.id), fields: [y.maker ?? "", y.type, y.flocculation ?? ""])
        }
        for a in catalog.additives {
            consider(.additive, title: a.name, subtitle: a.category,
                     target: .catalog(.additives, a.id), fields: [a.category, a.usageNotes ?? ""])
        }
        for w in catalog.waterProfiles {
            consider(.water, title: w.name, subtitle: "Profil d'eau",
                     target: .catalog(.waters, w.id), fields: [])
        }

        let kindOrder = SearchResultKind.allCases
        let sorted = scored.sorted {
            if $0.score != $1.score { return $0.score < $1.score }
            let a = kindOrder.firstIndex(of: $0.result.kind) ?? 0
            let b = kindOrder.firstIndex(of: $1.result.kind) ?? 0
            if a != b { return a < b }
            return $0.result.title.localizedCaseInsensitiveCompare($1.result.title) == .orderedAscending
        }
        var counts: [SearchResultKind: Int] = [:]
        return sorted.compactMap { item in
            let count = counts[item.result.kind, default: 0]
            guard count < maxResultsPerKind else { return nil }
            counts[item.result.kind] = count + 1
            return item.result
        }
    }
}
