import Foundation

/// Contrat de persistance du profil. Le domaine ne connaît pas SwiftData.
@MainActor
protocol UserProfileRepository {
    /// Charge le profil existant, ou crée et enregistre le profil par défaut au premier lancement.
    func loadOrCreate() throws -> UserProfile
    func save(_ profile: UserProfile) throws
}
