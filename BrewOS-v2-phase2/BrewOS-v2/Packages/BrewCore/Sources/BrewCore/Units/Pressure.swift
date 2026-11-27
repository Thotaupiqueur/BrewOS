import Foundation

/// Référence d'une pression : manométrique (relative à l'atmosphère) ou absolue.
public enum PressureReference: String, Codable, CaseIterable, Sendable {
    case gauge
    case absolute
}

/// Pression, toujours accompagnée de sa référence.
///
/// Les manomètres de détendeur lisent une pression **manométrique**. Les formules de solubilité du CO₂
/// utilisent parfois une pression **absolue**. Le type interdit de confondre les deux sans le dire.
public struct Pressure: Hashable, Codable, Comparable, Sendable {
    /// Valeur en bar, exprimée dans `reference`.
    public var bars: Double
    public var reference: PressureReference

    public init(bars: Double, reference: PressureReference) {
        self.bars = bars
        self.reference = reference
    }

    /// Atmosphère normale : 101 325 Pa (définition exacte). La pression ambiante réelle varie avec
    /// l'altitude et la météo : la conversion manométrique/absolue est donc une approximation documentée.
    public static let standardAtmosphereBars = 1.01325
    /// 1 PSI = 6 894,757293168 Pa (par définition de la livre-force et du pouce).
    public static let barsPerPSI = 0.06894757293168

    public static func bars(_ value: Double, _ reference: PressureReference) -> Pressure {
        Pressure(bars: value, reference: reference)
    }

    public static func psi(_ value: Double, _ reference: PressureReference) -> Pressure {
        Pressure(bars: value * barsPerPSI, reference: reference)
    }

    public var psi: Double { bars / Pressure.barsPerPSI }

    public var absoluteBars: Double {
        reference == .absolute ? bars : bars + Pressure.standardAtmosphereBars
    }

    public var gaugeBars: Double {
        reference == .gauge ? bars : bars - Pressure.standardAtmosphereBars
    }

    public func converted(to target: PressureReference) -> Pressure {
        switch target {
        case .gauge: return Pressure(bars: gaugeBars, reference: .gauge)
        case .absolute: return Pressure(bars: absoluteBars, reference: .absolute)
        }
    }

    public static func < (lhs: Pressure, rhs: Pressure) -> Bool { lhs.absoluteBars < rhs.absoluteBars }
}
