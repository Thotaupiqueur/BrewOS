import Foundation
import SwiftData

@MainActor
final class SwiftDataRecipeRepository: RecipeRepository {
    private let context: ModelContext

    init(context: ModelContext) {
        self.context = context
    }

    func allRecipes() throws -> [Recipe] {
        let descriptor = FetchDescriptor<RecipeEntity>(sortBy: [SortDescriptor(\.updatedAt, order: .reverse)])
        return try context.fetch(descriptor).map(Self.makeRecipe)
    }

    func save(_ recipe: Recipe) throws {
        let id = recipe.id
        let descriptor = FetchDescriptor<RecipeEntity>(predicate: #Predicate { $0.id == id })
        let entity: RecipeEntity
        if let existing = try context.fetch(descriptor).first {
            entity = existing
            for old in existing.ingredients { context.delete(old) }
            existing.ingredients = []
        } else {
            entity = RecipeEntity(id: recipe.id, name: recipe.name, createdAt: recipe.createdAt)
            context.insert(entity)
        }
        Self.apply(recipe, to: entity)
        for (index, line) in recipe.ingredients.enumerated() {
            let row = RecipeIngredientEntity(id: line.id, sortIndex: index, kindRaw: line.kind.rawValue,
                                             name: line.name, unitRaw: line.unit.rawValue, stageRaw: line.stage.rawValue)
            row.catalogID = line.catalogID
            row.amount = line.amount
            row.timingMinutes = line.timingMinutes
            row.temperatureC = line.temperatureC
            row.durationDays = line.durationDays
            row.alphaAcidPercent = line.alphaAcidPercent
            row.note = line.note
            context.insert(row)
            entity.ingredients.append(row)
        }
        try context.save()
    }

    func delete(id: UUID) throws {
        let descriptor = FetchDescriptor<RecipeEntity>(predicate: #Predicate { $0.id == id })
        for entity in try context.fetch(descriptor) { context.delete(entity) }
        try context.save()
    }

    // MARK: Mapping

    private static func apply(_ recipe: Recipe, to entity: RecipeEntity) {
        entity.name = recipe.name
        entity.summary = recipe.summary
        entity.styleLabel = recipe.styleLabel
        entity.referenceStyleID = recipe.referenceStyleID
        entity.packagedVolumeLiters = recipe.packagedVolumeLiters
        entity.fermenterVolumeLiters = recipe.fermenterVolumeLiters
        entity.plannedDurationHours = recipe.plannedDurationHours
        entity.difficultyRaw = recipe.difficulty?.rawValue
        entity.notes = recipe.notes
        entity.isFavorite = recipe.isFavorite
        entity.isBuiltIn = recipe.isBuiltIn
        entity.createdAt = recipe.createdAt
        entity.updatedAt = recipe.updatedAt
        entity.lastViewedAt = recipe.lastViewedAt
        entity.mashTemperatureC = recipe.process.mashTemperatureC
        entity.mashDurationMinutes = recipe.process.mashDurationMinutes
        entity.mashOutTemperatureC = recipe.process.mashOutTemperatureC
        entity.boilDurationMinutes = recipe.process.boilDurationMinutes
        entity.fermentationTemperatureMinC = recipe.process.fermentationTemperatureMinC
        entity.fermentationTemperatureMaxC = recipe.process.fermentationTemperatureMaxC
        entity.targetOriginalGravity = recipe.targets.originalGravity
        entity.targetFinalGravityMin = recipe.targets.finalGravityMin
        entity.targetFinalGravityMax = recipe.targets.finalGravityMax
    }

    private static func makeRecipe(from entity: RecipeEntity) -> Recipe {
        let lines = entity.ingredients
            .sorted { $0.sortIndex < $1.sortIndex }
            .map { row in
                RecipeIngredient(
                    id: row.id,
                    kind: IngredientKind(rawValue: row.kindRaw) ?? .additive,
                    catalogID: row.catalogID,
                    name: row.name,
                    amount: row.amount,
                    unit: AmountUnit(rawValue: row.unitRaw) ?? .grams,
                    stage: IngredientStage(rawValue: row.stageRaw) ?? .mash,
                    timingMinutes: row.timingMinutes,
                    temperatureC: row.temperatureC,
                    durationDays: row.durationDays,
                    alphaAcidPercent: row.alphaAcidPercent,
                    note: row.note)
            }
        return Recipe(
            id: entity.id,
            name: entity.name,
            summary: entity.summary,
            styleLabel: entity.styleLabel,
            referenceStyleID: entity.referenceStyleID,
            packagedVolumeLiters: entity.packagedVolumeLiters,
            fermenterVolumeLiters: entity.fermenterVolumeLiters,
            plannedDurationHours: entity.plannedDurationHours,
            difficulty: entity.difficultyRaw.flatMap(RecipeDifficulty.init(rawValue:)),
            notes: entity.notes,
            isFavorite: entity.isFavorite,
            isBuiltIn: entity.isBuiltIn,
            createdAt: entity.createdAt,
            updatedAt: entity.updatedAt,
            lastViewedAt: entity.lastViewedAt,
            process: ProcessParameters(mashTemperatureC: entity.mashTemperatureC,
                                       mashDurationMinutes: entity.mashDurationMinutes,
                                       mashOutTemperatureC: entity.mashOutTemperatureC,
                                       boilDurationMinutes: entity.boilDurationMinutes,
                                       fermentationTemperatureMinC: entity.fermentationTemperatureMinC,
                                       fermentationTemperatureMaxC: entity.fermentationTemperatureMaxC),
            targets: RecipeTargets(originalGravity: entity.targetOriginalGravity,
                                   finalGravityMin: entity.targetFinalGravityMin,
                                   finalGravityMax: entity.targetFinalGravityMax),
            ingredients: lines)
    }
}
