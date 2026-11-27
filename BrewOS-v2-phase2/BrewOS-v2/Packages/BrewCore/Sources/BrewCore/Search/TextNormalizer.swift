import Foundation

/// Normalisation de texte pour la recherche : insensible à la casse, aux accents et aux apostrophes typographiques.
public enum TextNormalizer {
    public static func fold(_ text: String) -> String {
        let unified = text
            .replacingOccurrences(of: "\u{2019}", with: "'")
            .replacingOccurrences(of: "\u{2018}", with: "'")
        let folded = unified.folding(options: [.diacriticInsensitive, .caseInsensitive, .widthInsensitive],
                                     locale: Locale(identifier: "fr_FR"))
        return folded
            .split(whereSeparator: { $0.isWhitespace })
            .joined(separator: " ")
    }

    /// Mots d'une requête, normalisés. Une requête vide ne donne aucun mot.
    public static func tokens(_ query: String) -> [String] {
        fold(query).split(separator: " ").map(String.init)
    }
}
