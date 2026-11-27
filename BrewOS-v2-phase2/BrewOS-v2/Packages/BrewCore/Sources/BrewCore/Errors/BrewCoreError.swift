import Foundation

public enum BrewCoreError: Error, Equatable, LocalizedError, Sendable {
    case invalidInput(field: String, reason: String)
    case missingData(name: String)
    case outOfRange(field: String, value: Double, allowed: ClosedRange<Double>)

    public var errorDescription: String? {
        switch self {
        case let .invalidInput(field, reason):
            return "Valeur invalide pour « \(field) » : \(reason)"
        case let .missingData(name):
            return "Donnée manquante : \(name)"
        case let .outOfRange(field, value, allowed):
            return "« \(field) » vaut \(value), en dehors de la plage \(allowed.lowerBound) à \(allowed.upperBound)."
        }
    }
}
