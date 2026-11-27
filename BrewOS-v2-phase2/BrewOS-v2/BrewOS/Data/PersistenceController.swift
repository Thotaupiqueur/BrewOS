import SwiftData

enum PersistenceController {
    /// Crée le conteneur SwiftData (schéma courant + plan de migration). `inMemory` sert aux tests et aux aperçus.
    static func makeContainer(inMemory: Bool) throws -> ModelContainer {
        let schema = Schema(versionedSchema: CurrentSchema.self)
        let configuration = ModelConfiguration(schema: schema, isStoredInMemoryOnly: inMemory)
        return try ModelContainer(for: schema,
                                  migrationPlan: BrewOSMigrationPlan.self,
                                  configurations: configuration)
    }
}
