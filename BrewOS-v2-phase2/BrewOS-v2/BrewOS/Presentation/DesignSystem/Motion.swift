import SwiftUI

/// Mouvements de l'application, définis en un seul endroit.
enum Motion {
    static let standard = Animation.easeInOut(duration: 0.25)
    static let emphasized = Animation.spring(duration: 0.4, bounce: 0.15)
}

/// Applique une animation sauf si l'utilisateur a activé « Réduire les animations » dans iOS.
struct BrewAnimationModifier<Value: Equatable>: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    let animation: Animation
    let value: Value

    func body(content: Content) -> some View {
        content.animation(reduceMotion ? nil : animation, value: value)
    }
}

extension View {
    func brewAnimation<Value: Equatable>(_ animation: Animation = Motion.standard, value: Value) -> some View {
        modifier(BrewAnimationModifier(animation: animation, value: value))
    }
}
