import Foundation

/// Sections principales affichées dans la barre d'onglets.
/// « Matériel et paramètres » est accessible depuis le bouton de profil de chaque écran.
enum AppTab: String, CaseIterable, Identifiable {
    case home
    case recipes
    case brewing
    case fermentation
    case library

    var id: String { rawValue }

    var title: String {
        switch self {
        case .home: return "Accueil"
        case .recipes: return "Recettes"
        case .brewing: return "Brassage"
        case .fermentation: return "Fermentation"
        case .library: return "Documentation"
        }
    }

    var systemImage: String {
        switch self {
        case .home: return "house"
        case .recipes: return "book.closed"
        case .brewing: return "timer"
        case .fermentation: return "thermometer.medium"
        case .library: return "books.vertical"
        }
    }
}
