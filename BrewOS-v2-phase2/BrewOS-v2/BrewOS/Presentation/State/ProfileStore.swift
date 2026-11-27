import Foundation
import Observation
import BrewCore

/// État partagé du profil local. Toute modification passe par `update`, qui persiste avant de publier.
@MainActor
@Observable
final class ProfileStore {
    private(set) var profile: UserProfile
    /// Dernière erreur d'écriture ou de lecture, affichée à l'utilisateur.
    private(set) var errorMessage: String?
    /// Avertissement permanent si le stockage persistant est indisponible.
    let storageWarning: String?

    @ObservationIgnored private let repository: any UserProfileRepository

    init(repository: any UserProfileRepository, storageWarning: String? = nil) {
        self.repository = repository
        self.storageWarning = storageWarning
        do {
            profile = try repository.loadOrCreate()
        } catch {
            profile = UserProfile.makeDefault()
            errorMessage = "Impossible de charger le profil : \(error.localizedDescription)"
        }
    }

    var formatter: QuantityFormatter {
        QuantityFormatter(preferences: profile.units)
    }

    /// Applique une modification, l'enregistre, puis la publie. En cas d'échec, l'état précédent est conservé.
    func update(_ change: (inout UserProfile) -> Void) {
        var updated = profile
        change(&updated)
        guard updated != profile else { return }
        do {
            try repository.save(updated)
            profile = updated
            errorMessage = nil
        } catch {
            errorMessage = "Enregistrement impossible : \(error.localizedDescription)"
        }
    }

    func dismissError() {
        errorMessage = nil
    }
}
