import Foundation
import SwiftData
import BrewCore

/// Version 1 du schéma de données.
///
/// Règle : une fois publié, un schéma n'est plus modifié. Tout changement = nouvelle version
/// (BrewOSSchemaV2…) + étape de migration dans `BrewOSMigrationPlan`.
enum BrewOSSchemaV1: VersionedSchema {
    static let versionIdentifier = Schema.Version(1, 0, 0)

    static var models: [any PersistentModel.Type] {
        [UserProfileEntity.self]
    }

    @Model
    final class UserProfileEntity {
        @Attribute(.unique) var id: UUID
        var displayName: String
        var createdAt: Date
        @Attribute(.externalStorage) var avatarJPEG: Data?
        var units: UnitPreferences
        var appearanceRaw: String
        var hapticsEnabled: Bool

        init(id: UUID,
             displayName: String,
             createdAt: Date,
             avatarJPEG: Data?,
             units: UnitPreferences,
             appearanceRaw: String,
             hapticsEnabled: Bool) {
            self.id = id
            self.displayName = displayName
            self.createdAt = createdAt
            self.avatarJPEG = avatarJPEG
            self.units = units
            self.appearanceRaw = appearanceRaw
            self.hapticsEnabled = hapticsEnabled
        }
    }
}

typealias UserProfileEntity = BrewOSSchemaV1.UserProfileEntity
