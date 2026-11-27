import Foundation
import Observation

/// Catalogue chargé au démarrage. En cas d'échec (fichier absent ou invalide), l'erreur est conservée et affichée ;
/// aucun catalogue de remplacement n'est inventé.
@MainActor
@Observable
final class CatalogStore {
    private(set) var catalog: Catalog = .empty
    private(set) var loadError: String?

    init(repository: any CatalogRepository) {
        do {
            catalog = try repository.loadCatalog()
        } catch {
            loadError = error.localizedDescription
        }
    }

    var isAvailable: Bool { loadError == nil }
}
