import Foundation
import SwiftData
import BrewCore

/// Version 2 du schéma de données : ajoute les recettes et leurs lignes d'ingrédients.
/// `BrewOSSchemaV1` n'est pas modifié ; `UserProfileEntity` est redéclarée à l'identique pour une migration légère.
enum BrewOSSchemaV2: VersionedSchema {
    static let versionIdentifier = Schema.Version(2, 0, 0)

    static var models: [any PersistentModel.Type] {
        [UserProfileEntity.self, RecipeEntity.self, RecipeIngredientEntity.self]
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

    @Model
    final class RecipeEntity {
        @Attribute(.unique) var id: UUID
        var name: String
        var summary: String
        var styleLabel: String
        var referenceStyleID: String?
        var packagedVolumeLiters: Double?
        var fermenterVolumeLiters: Double?
        var plannedDurationHours: Double?
        var difficultyRaw: String?
        var notes: String
        var isFavorite: Bool
        var isBuiltIn: Bool
        var createdAt: Date
        var updatedAt: Date
        var lastViewedAt: Date?

        var mashTemperatureC: Double?
        var mashDurationMinutes: Int?
        var mashOutTemperatureC: Double?
        var boilDurationMinutes: Int?
        var fermentationTemperatureMinC: Double?
        var fermentationTemperatureMaxC: Double?

        var targetOriginalGravity: Double?
        var targetFinalGravityMin: Double?
        var targetFinalGravityMax: Double?

        @Relationship(deleteRule: .cascade, inverse: \RecipeIngredientEntity.recipe)
        var ingredients: [RecipeIngredientEntity] = []

        init(id: UUID, name: String, createdAt: Date) {
            self.id = id
            self.name = name
            self.summary = ""
            self.styleLabel = ""
            self.notes = ""
            self.isFavorite = false
            self.isBuiltIn = false
            self.createdAt = createdAt
            self.updatedAt = createdAt
        }
    }

    @Model
    final class RecipeIngredientEntity {
        var id: UUID
        var sortIndex: Int
        var kindRaw: String
        var catalogID: String?
        var name: String
        var amount: Double?
        var unitRaw: String
        var stageRaw: String
        var timingMinutes: Int?
        var temperatureC: Double?
        var durationDays: Double?
        var alphaAcidPercent: Double?
        var note: String?
        var recipe: RecipeEntity?

        init(id: UUID, sortIndex: Int, kindRaw: String, name: String, unitRaw: String, stageRaw: String) {
            self.id = id
            self.sortIndex = sortIndex
            self.kindRaw = kindRaw
            self.name = name
            self.unitRaw = unitRaw
            self.stageRaw = stageRaw
        }
    }
}
