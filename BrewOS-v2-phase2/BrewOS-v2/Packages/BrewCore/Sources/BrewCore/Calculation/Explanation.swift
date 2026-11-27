import Foundation

/// Une entrée d'un calcul, avec sa valeur formatée et son statut.
public struct ExplainedInput: Hashable, Codable, Sendable {
    public var name: String
    public var value: String
    public var unit: String?
    public var kind: ReadingKind?

    public init(name: String, value: String, unit: String? = nil, kind: ReadingKind? = nil) {
        self.name = name
        self.value = value
        self.unit = unit
        self.kind = kind
    }
}

/// Explication complète d'un calcul : de quoi comprendre le résultat sans lire le code.
public struct Explanation: Hashable, Codable, Sendable {
    public var title: String
    /// Formule en clair, par exemple « DI = points du grain × rendement ÷ volume ».
    public var formula: String
    public var inputs: [ExplainedInput]
    /// Résultats intermédiaires, dans l'ordre.
    public var steps: [String]
    /// Hypothèses sur lesquelles repose le résultat.
    public var assumptions: [String]
    /// Limites connues de la méthode.
    public var limitations: [String]
    public var references: [DataSource]

    public init(title: String,
                formula: String,
                inputs: [ExplainedInput] = [],
                steps: [String] = [],
                assumptions: [String] = [],
                limitations: [String] = [],
                references: [DataSource] = []) {
        self.title = title
        self.formula = formula
        self.inputs = inputs
        self.steps = steps
        self.assumptions = assumptions
        self.limitations = limitations
        self.references = references
    }
}
