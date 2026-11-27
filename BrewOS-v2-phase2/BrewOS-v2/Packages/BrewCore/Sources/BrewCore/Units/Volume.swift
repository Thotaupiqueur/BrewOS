import Foundation

/// Volume. Unité de base : le litre.
public struct Volume: ScalarQuantity {
    public var baseValue: Double

    public init(baseValue: Double) { self.baseValue = baseValue }

    /// Définition exacte du gallon américain : 231 pouces cubes = 3,785411784 L.
    public static let litersPerUSGallon = 3.785411784

    public static func liters(_ value: Double) -> Volume { Volume(baseValue: value) }
    public static func milliliters(_ value: Double) -> Volume { Volume(baseValue: value / 1000) }
    public static func gallonsUS(_ value: Double) -> Volume { Volume(baseValue: value * litersPerUSGallon) }

    public var liters: Double { baseValue }
    public var milliliters: Double { baseValue * 1000 }
    public var gallonsUS: Double { baseValue / Volume.litersPerUSGallon }
}
