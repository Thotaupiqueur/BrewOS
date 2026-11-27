import Foundation

/// Met en forme les grandeurs selon les unités choisies par l'utilisateur.
///
/// Les nombres suivent la locale (virgule décimale en français) ; la densité SG est toujours écrite
/// avec un point (1.055), comme dans la pratique brassicole.
public struct QuantityFormatter: Sendable {
    /// Espace insécable entre le nombre et l'unité.
    public static let nbsp = "\u{00A0}"

    public var preferences: UnitPreferences
    public var locale: Locale

    public init(preferences: UnitPreferences = .metric, locale: Locale = Locale(identifier: "fr_FR")) {
        self.preferences = preferences
        self.locale = locale
    }

    private func number(_ value: Double, fraction: ClosedRange<Int>) -> String {
        value.formatted(.number.precision(.fractionLength(fraction)).locale(locale))
    }

    private func fixed(_ value: Double, digits: Int) -> String {
        value.formatted(.number.precision(.fractionLength(digits)).locale(locale))
    }

    private func join(_ number: String, _ unit: String) -> String {
        number + QuantityFormatter.nbsp + unit
    }

    public func volume(_ volume: Volume, fraction: ClosedRange<Int> = 0...1) -> String {
        switch preferences.volume {
        case .liters: return join(number(volume.liters, fraction: fraction), "L")
        case .gallonsUS: return join(number(volume.gallonsUS, fraction: fraction), "gal")
        }
    }

    public func mass(_ mass: Mass) -> String {
        switch preferences.mass {
        case .metric:
            if abs(mass.kilograms) < 1 {
                return join(number(mass.grams, fraction: 0...1), "g")
            }
            return join(number(mass.kilograms, fraction: 0...3), "kg")
        case .pounds:
            return join(number(mass.pounds, fraction: 0...2), "lb")
        }
    }

    public func temperature(_ temperature: Temperature, fraction: ClosedRange<Int> = 0...1) -> String {
        switch preferences.temperature {
        case .celsius: return join(number(temperature.celsius, fraction: fraction), "°C")
        case .fahrenheit: return join(number(temperature.fahrenheit, fraction: fraction), "°F")
        }
    }

    public func gravity(_ gravity: Gravity) -> String {
        switch preferences.gravity {
        case .specificGravity: return String(format: "%.3f", gravity.specificGravity)
        case .plato: return join(fixed(gravity.plato, digits: 1), "°P")
        }
    }

    public func color(_ color: BeerColor) -> String {
        switch preferences.color {
        case .ebc: return join(number(color.ebc, fraction: 0...1), "EBC")
        case .srm: return join(number(color.srm, fraction: 0...1), "SRM")
        }
    }

    /// Pression dans sa propre référence. `showsReference` ajoute « manométrique » ou « absolue ».
    public func pressure(_ pressure: Pressure, showsReference: Bool = false) -> String {
        let base: String
        switch preferences.pressure {
        case .bar: base = join(number(pressure.bars, fraction: 0...2), "bar")
        case .psi: base = join(number(pressure.psi, fraction: 0...1), "PSI")
        }
        guard showsReference else { return base }
        switch pressure.reference {
        case .gauge: return base + " (manométrique)"
        case .absolute: return base + " (absolue)"
        }
    }
}
