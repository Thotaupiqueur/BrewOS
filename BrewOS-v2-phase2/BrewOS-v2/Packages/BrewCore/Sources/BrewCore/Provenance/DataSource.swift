import Foundation

/// Niveau de fiabilité d'une donnée technique.
public enum Reliability: String, Codable, CaseIterable, Sendable {
    /// Fiche technique du fabricant ou du fournisseur.
    case manufacturer
    /// Ouvrage ou norme de référence (BJCP, ASBC, manuel de brassage…).
    case bibliographic
    /// Valeur courante ou approximative, non recoupée avec une source précise.
    case indicative
    /// Valeur saisie ou mesurée par l'utilisateur.
    case userEntered

    public var label: String {
        switch self {
        case .manufacturer: return "Données du fabricant"
        case .bibliographic: return "Source bibliographique"
        case .indicative: return "Valeur indicative"
        case .userEntered: return "Saisie par l'utilisateur"
        }
    }
}

/// Origine d'une donnée : toute donnée technique du catalogue ou toute constante d'un calcul
/// doit pouvoir pointer vers une `DataSource`.
public struct DataSource: Hashable, Codable, Sendable {
    public var title: String
    /// Édition, page, numéro de fiche, version du document…
    public var reference: String?
    public var url: URL?
    /// Date à laquelle la donnée a été vérifiée dans la source. `nil` = jamais vérifiée.
    public var verifiedOn: Date?
    public var reliability: Reliability

    public init(title: String,
                reference: String? = nil,
                url: URL? = nil,
                verifiedOn: Date? = nil,
                reliability: Reliability) {
        self.title = title
        self.reference = reference
        self.url = url
        self.verifiedOn = verifiedOn
        self.reliability = reliability
    }

    public var isVerified: Bool { verifiedOn != nil }
}
