import Foundation
import Observation

@MainActor
@Observable
final class ProfileEditViewModel {
    var name: String
    private(set) var avatarJPEG: Data?
    private(set) var avatarError: String?

    private let store: ProfileStore

    init(store: ProfileStore) {
        self.store = store
        self.name = store.profile.displayName
        self.avatarJPEG = store.profile.avatarJPEG
    }

    var createdAt: Date { store.profile.createdAt }

    /// Message de validation du nom, ou `nil` s'il est valide.
    var nameError: String? {
        if case .failure(let error) = ProfileNameValidator.validate(name) {
            return error.message
        }
        return nil
    }

    var hasChanges: Bool {
        let cleaned = name.trimmingCharacters(in: .whitespacesAndNewlines)
        return cleaned != store.profile.displayName || avatarJPEG != store.profile.avatarJPEG
    }

    var canSave: Bool { nameError == nil && hasChanges }

    /// Redimensionne et conserve la photo choisie. Renvoie `false` si les données ne sont pas une image.
    @discardableResult
    func setAvatar(from data: Data) -> Bool {
        guard let jpeg = AvatarImageProcessor.jpegData(from: data) else {
            avatarError = "Cette image n'a pas pu être lue."
            return false
        }
        avatarJPEG = jpeg
        avatarError = nil
        return true
    }

    func removeAvatar() {
        avatarJPEG = nil
        avatarError = nil
    }

    /// Enregistre le profil. Renvoie `true` si l'enregistrement a eu lieu.
    @discardableResult
    func save() -> Bool {
        guard case .success(let cleaned) = ProfileNameValidator.validate(name) else { return false }
        let avatar = avatarJPEG
        store.update {
            $0.displayName = cleaned
            $0.avatarJPEG = avatar
        }
        name = cleaned
        return true
    }
}
