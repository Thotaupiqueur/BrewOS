import Foundation

public enum VolumeUnit: String, Codable, CaseIterable, Sendable { case liters, gallonsUS }
public enum MassUnit: String, Codable, CaseIterable, Sendable { case metric, pounds }
public enum TemperatureUnit: String, Codable, CaseIterable, Sendable { case celsius, fahrenheit }
public enum GravityUnit: String, Codable, CaseIterable, Sendable { case specificGravity, plato }
public enum ColorUnit: String, Codable, CaseIterable, Sendable { case ebc, srm }
public enum PressureUnit: String, Codable, CaseIterable, Sendable { case bar, psi }

/// Unités d'affichage choisies par l'utilisateur. Les calculs restent toujours dans les unités de base.
public struct UnitPreferences: Hashable, Codable, Sendable {
    public var volume: VolumeUnit
    public var mass: MassUnit
    public var temperature: TemperatureUnit
    public var gravity: GravityUnit
    public var color: ColorUnit
    public var pressure: PressureUnit

    public init(volume: VolumeUnit = .liters,
                mass: MassUnit = .metric,
                temperature: TemperatureUnit = .celsius,
                gravity: GravityUnit = .specificGravity,
                color: ColorUnit = .ebc,
                pressure: PressureUnit = .bar) {
        self.volume = volume
        self.mass = mass
        self.temperature = temperature
        self.gravity = gravity
        self.color = color
        self.pressure = pressure
    }

    /// Réglage par défaut : L, g/kg, °C, SG, EBC, bar.
    public static let metric = UnitPreferences()
}
