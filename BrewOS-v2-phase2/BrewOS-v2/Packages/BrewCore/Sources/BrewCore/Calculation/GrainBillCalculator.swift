import Foundation

public struct GrainBillLine: Hashable, Sendable {
    public var id: String
    public var name: String
    public var mass: Mass

    public init(id: String, name: String, mass: Mass) {
        self.id = id
        self.name = name
        self.mass = mass
    }
}

public struct GrainBillInput: Sendable {
    public var lines: [GrainBillLine]
    /// Volume final, si connu, pour la quantité de grain par litre.
    public var finalVolume: Volume?

    public init(lines: [GrainBillLine], finalVolume: Volume? = nil) {
        self.lines = lines
        self.finalVolume = finalVolume
    }
}

public struct GrainBillShare: Hashable, Sendable {
    public var id: String
    public var name: String
    public var mass: Mass
    /// Part de la masse totale, en pourcentage (0 à 100).
    public var percent: Double
}

public struct GrainBillSummary: Hashable, Sendable {
    public var totalMass: Mass
    public var shares: [GrainBillShare]
    /// kg de grain par litre de volume final, si le volume est connu.
    public var kilogramsPerLiter: Double?
}

/// Répartition massique d'une céréale ou d'un ensemble de céréales : masse totale, pourcentage de chaque ligne,
/// quantité par litre. N'utilise ni extrait ni couleur : ces calculs viendront avec les données du catalogue (phase 3).
public struct GrainBillCalculator: Calculator {
    public init() {}

    public var methodName: String { "Répartition massique" }

    public func calculate(_ input: GrainBillInput) throws -> CalculationOutcome<GrainBillSummary> {
        guard !input.lines.isEmpty else { throw BrewCoreError.missingData(name: "céréales") }
        for line in input.lines where line.mass.kilograms < 0 {
            throw BrewCoreError.invalidInput(field: line.name, reason: "la masse ne peut pas être négative")
        }
        if let volume = input.finalVolume, volume.liters <= 0 {
            throw BrewCoreError.invalidInput(field: "volume final", reason: "le volume doit être strictement positif")
        }
        let total = input.lines.reduce(Mass.zero) { $0 + $1.mass }
        guard total.kilograms > 0 else { throw BrewCoreError.missingData(name: "masse de céréales") }

        let shares = input.lines.map {
            GrainBillShare(id: $0.id, name: $0.name, mass: $0.mass, percent: $0.mass / total * 100)
        }
        let perLiter = input.finalVolume.map { total.kilograms / $0.liters }

        let formatter = QuantityFormatter()
        var steps = shares.map { "\($0.name) : \(formatter.mass($0.mass)) = \(String(format: "%.1f", $0.percent)) %" }
        steps.append("Masse totale : \(formatter.mass(total))")
        if let perLiter, let volume = input.finalVolume {
            steps.append("Pour \(formatter.volume(volume)) : \(String(format: "%.3f", perLiter)) kg/L")
        }

        let explanation = Explanation(
            title: "Répartition des céréales",
            formula: "part d'une ligne (%) = masse de la ligne ÷ masse totale × 100",
            inputs: input.lines.map {
                ExplainedInput(name: $0.name, value: formatter.mass($0.mass), kind: .theoretical)
            },
            steps: steps,
            assumptions: ["Seules les lignes transmises sont comptées : l'appelant décide si les balles de riz en font partie."],
            limitations: ["Ne tient compte ni de l'extrait ni de la couleur des céréales."])

        return CalculationOutcome(value: GrainBillSummary(totalMass: total, shares: shares, kilogramsPerLiter: perLiter),
                                  explanation: explanation)
    }
}
