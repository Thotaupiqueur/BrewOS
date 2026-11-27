import SwiftData

/// Plan de migration. Chaque nouvelle version de schéma ajoute ici son étape ; les anciennes ne sont jamais supprimées.
enum BrewOSMigrationPlan: SchemaMigrationPlan {
    static var schemas: [any VersionedSchema.Type] {
        [BrewOSSchemaV1.self, BrewOSSchemaV2.self]
    }

    static var stages: [MigrationStage] {
        [migrateV1toV2]
    }

    /// V1 → V2 : ajout des entités de recettes. Les profils existants sont conservés tels quels.
    static let migrateV1toV2 = MigrationStage.lightweight(fromVersion: BrewOSSchemaV1.self,
                                                          toVersion: BrewOSSchemaV2.self)
}
