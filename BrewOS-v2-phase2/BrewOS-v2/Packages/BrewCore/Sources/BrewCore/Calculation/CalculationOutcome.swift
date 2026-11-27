import Foundation

/// Résultat d'un calcul : la valeur ET son explication. Aucun calcul ne renvoie une valeur « nue ».
public struct CalculationOutcome<Value: Sendable>: Sendable {
    public let value: Value
    public let explanation: Explanation

    public init(value: Value, explanation: Explanation) {
        self.value = value
        self.explanation = explanation
    }
}

extension CalculationOutcome: Equatable where Value: Equatable {}
extension CalculationOutcome: Codable where Value: Codable {}
