import Foundation
import BrewCore

/// Apparence choisie par l'utilisateur.
enum AppearancePreference: String, Codable, CaseIterable, Identifiable {
    case system
    case light
    case dark

    var id: String { rawValue }

    var label: String {
        switch self {
        case .system: return "Système"
        case .light: return "Clair"
        case .dark: return "Sombre"
        }
    }
}

/// Profil local de l'utilisateur. Aucune notion de compte distant : ces données restent sur l'appareil.
struct UserProfile: Equatable, Identifiable {
    var id: UUID
    var displayName: String
    var createdAt: Date
    var avatarJPEG: Data?
    var units: UnitPreferences
    var appearance: AppearancePreference
    var hapticsEnabled: Bool

    static let defaultName = "Brasseur"

    static func makeDefault(now: Date = Date()) -> UserProfile {
        UserProfile(id: UUID(),
                    displayName: defaultName,
                    createdAt: now,
                    avatarJPEG: nil,
                    units: .metric,
                    appearance: .system,
                    hapticsEnabled: true)
    }
}
