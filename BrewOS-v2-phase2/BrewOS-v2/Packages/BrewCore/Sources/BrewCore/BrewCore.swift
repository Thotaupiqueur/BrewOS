import Foundation

/// BrewCore : fondations du moteur de calcul de BrewOS.
///
/// Règles du package :
/// - aucune dépendance à SwiftUI, UIKit ni SwiftData ;
/// - aucune donnée de catalogue (elle vit dans l'application, avec sa provenance) ;
/// - chaque calcul futur renvoie un `CalculationOutcome` expliqué (formule, entrées, hypothèses, limites).
public enum BrewCore {
    /// Version sémantique du package. À incrémenter à chaque changement de comportement d'un calcul.
    public static let version = "0.2.0"
}
