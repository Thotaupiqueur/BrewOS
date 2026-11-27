import Foundation

/// Masse. Unité de base : le kilogramme.
public struct Mass: ScalarQuantity {
    public var baseValue: Double

    public init(baseValue: Double) { self.baseValue = baseValue }

    /// Livre avoirdupois : 0,45359237 kg (définition exacte).
    public static let kilogramsPerPound = 0.45359237
    /// Once avoirdupois : 1/16 de livre = 28,349523125 g (exact).
    public static let gramsPerOunce = 28.349523125

    public static func kilograms(_ value: Double) -> Mass { Mass(baseValue: value) }
    public static func grams(_ value: Double) -> Mass { Mass(baseValue: value / 1000) }
    public static func pounds(_ value: Double) -> Mass { Mass(baseValue: value * kilogramsPerPound) }
    public static func ounces(_ value: Double) -> Mass { Mass(baseValue: value * gramsPerOunce / 1000) }

    public var kilograms: Double { baseValue }
    public var grams: Double { baseValue * 1000 }
    public var pounds: Double { baseValue / Mass.kilogramsPerPound }
    public var ounces: Double { baseValue * 1000 / Mass.gramsPerOunce }
}
