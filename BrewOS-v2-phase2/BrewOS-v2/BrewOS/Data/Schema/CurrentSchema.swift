import SwiftData

/// Alias vers la version courante du schéma. Le code applicatif n'utilise QUE ces alias : lors d'un changement
/// de schéma, seul ce fichier (et le plan de migration) change.
typealias CurrentSchema = BrewOSSchemaV2
typealias ProfileEntity = CurrentSchema.UserProfileEntity
typealias RecipeEntity = CurrentSchema.RecipeEntity
typealias RecipeIngredientEntity = CurrentSchema.RecipeIngredientEntity
