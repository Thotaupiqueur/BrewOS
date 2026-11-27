import Foundation
import Observation
import BrewCore

struct CatalogRow: Identifiable, Equatable {
    var id: String
    var title: String
    var subtitle: String
    var provenance: ProvenanceSummary
    var searchText: String
}

@MainActor
@Observable
final class CatalogCategoryViewModel {
    let category: CatalogCategory
    var query = ""
    private let catalogStore: CatalogStore

    init(category: CatalogCategory, catalogStore: CatalogStore) {
        self.category = category
        self.catalogStore = catalogStore
    }

    var rows: [CatalogRow] {
        let catalog = catalogStore.catalog
        let all: [CatalogRow]
        switch category {
        case .malts:
            all = catalog.malts.map { CatalogRow(id: $0.id, title: $0.name,
                subtitle: [$0.maker, $0.category.label].compactMap { $0 }.joined(separator: " · "),
                provenance: catalog.provenance(of: $0), searchText: [$0.name, $0.maker ?? "", $0.category.label].joined(separator: " ")) }
        case .hops:
            all = catalog.hops.map { CatalogRow(id: $0.id, title: $0.name, subtitle: $0.origin ?? "Houblon",
                provenance: catalog.provenance(of: $0), searchText: ([$0.name, $0.origin ?? ""] + $0.aromaDescriptors).joined(separator: " ")) }
        case .yeasts:
            all = catalog.yeasts.map { CatalogRow(id: $0.id, title: $0.name,
                subtitle: [$0.maker, $0.form.label].compactMap { $0 }.joined(separator: " · "),
                provenance: catalog.provenance(of: $0), searchText: [$0.name, $0.maker ?? "", $0.type].joined(separator: " ")) }
        case .additives:
            all = catalog.additives.map { CatalogRow(id: $0.id, title: $0.name, subtitle: $0.category,
                provenance: catalog.provenance(of: $0), searchText: [$0.name, $0.category].joined(separator: " ")) }
        case .waters:
            all = catalog.waterProfiles.map { CatalogRow(id: $0.id, title: $0.name, subtitle: "Profil d'eau",
                provenance: catalog.provenance(of: $0), searchText: $0.name) }
        }
        let tokens = TextNormalizer.tokens(query)
        let filtered = tokens.isEmpty ? all : all.filter { row in
            let haystack = TextNormalizer.fold(row.searchText)
            return tokens.allSatisfy { haystack.contains($0) }
        }
        return filtered.sorted { $0.title.localizedCaseInsensitiveCompare($1.title) == .orderedAscending }
    }
}

@MainActor
@Observable
final class CatalogEntryDetailViewModel {
    let detail: CatalogEntryDetail?

    init(category: CatalogCategory, entryID: String, catalogStore: CatalogStore, formatter: QuantityFormatter) {
        let builder = CatalogEntryDetailBuilder(catalog: catalogStore.catalog, formatter: formatter)
        detail = builder.detail(category: category, id: entryID)
    }

    init(styleID: String, catalogStore: CatalogStore, formatter: QuantityFormatter) {
        let builder = CatalogEntryDetailBuilder(catalog: catalogStore.catalog, formatter: formatter)
        detail = builder.styleDetail(id: styleID)
    }
}

struct StyleRow: Identifiable, Equatable {
    var id: String
    var code: String
    var name: String
    var category: String
}

struct StyleGroup: Identifiable, Equatable {
    var category: String
    var rows: [StyleRow]
    var id: String { category }
}

@MainActor
@Observable
final class StylesViewModel {
    private let catalogStore: CatalogStore

    init(catalogStore: CatalogStore) {
        self.catalogStore = catalogStore
    }

    /// Styles groupés par catégorie, dans l'ordre des codes BJCP.
    var groups: [StyleGroup] {
        let styles = catalogStore.catalog.styles.sorted { $0.code < $1.code }
        let grouped = Dictionary(grouping: styles, by: \.category)
        return grouped.keys.sorted().map { key in
            StyleGroup(category: key,
                       rows: (grouped[key] ?? []).map { StyleRow(id: $0.id, code: $0.code, name: $0.name, category: $0.category) })
        }
    }
}
