import CoreGraphics

/// Échelle d'espacement sur une base de 4 pt.
enum Spacing {
    static let xs: CGFloat = 4
    static let s: CGFloat = 8
    static let m: CGFloat = 12
    static let l: CGFloat = 16
    static let xl: CGFloat = 24
    static let xxl: CGFloat = 32
}

/// Deux rayons seulement : la sobriété passe aussi par la retenue sur les coins arrondis.
enum Radius {
    static let small: CGFloat = 4
    static let medium: CGFloat = 10
}
