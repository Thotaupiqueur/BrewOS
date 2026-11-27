import Foundation

enum CatalogError: Error, Equatable, LocalizedError {
    case resourceMissing(String)
    case decoding(String)
    case validation([String])

    var errorDescription: String? {
        switch self {
        case .resourceMissing(let name):
            return "Le fichier du catalogue « \(name) » est introuvable dans l'application."
        case .decoding(let message):
            return "Le catalogue est illisible : \(message)"
        case .validation(let problems):
            return "Le catalogue est invalide (\(problems.count) problème(s)) : " + problems.prefix(3).joined(separator: " ; ")
        }
    }
}

/// Contrat de chargement du catalogue. Le domaine ne sait pas d'où viennent les données.
protocol CatalogRepository {
    func loadCatalog() throws -> Catalog
}
