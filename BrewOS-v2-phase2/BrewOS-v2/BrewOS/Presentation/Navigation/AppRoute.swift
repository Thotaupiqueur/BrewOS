import Foundation

/// Destinations de navigation (valeurs Hashable pour `NavigationLink(value:)`).
enum AppRoute: Hashable {
    case recipe(UUID)
    case stylesList
    case style(String)
    case catalogCategory(CatalogCategory)
    case catalogEntry(CatalogCategory, String)

    init(_ target: SearchTarget) {
        switch target {
        case .recipe(let id): self = .recipe(id)
        case .style(let id): self = .style(id)
        case .catalog(let category, let id): self = .catalogEntry(category, id)
        }
    }
}
