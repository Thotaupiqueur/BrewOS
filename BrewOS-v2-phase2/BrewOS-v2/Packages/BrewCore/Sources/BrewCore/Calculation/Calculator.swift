import Foundation

/// Contrat commun des futurs calculateurs (eau, malt, densité, houblons, levure, couleur,
/// chimie de l'eau, carbonatation).
///
/// Un calculateur est une valeur sans état, indépendante de l'interface et testable seule.
public protocol Calculator: Sendable {
    associatedtype Input: Sendable
    associatedtype Output: Sendable

    /// Nom de la méthode retenue (par exemple « Tinseth »). Affiché à l'utilisateur.
    var methodName: String { get }

    func calculate(_ input: Input) throws -> CalculationOutcome<Output>
}
