import SwiftUI

/// Ajoute à un écran racine le bouton de profil qui ouvre « Profil, matériel et réglages ».
struct SettingsToolbarModifier: ViewModifier {
    @Environment(ProfileStore.self) private var store
    @State private var isPresented = false

    func body(content: Content) -> some View {
        content
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        isPresented = true
                    } label: {
                        AvatarView(data: store.profile.avatarJPEG, name: store.profile.displayName, size: 30)
                    }
                    .accessibilityLabel("Profil et réglages")
                }
            }
            .sheet(isPresented: $isPresented) {
                SettingsHubView()
            }
    }
}

extension View {
    func settingsToolbar() -> some View {
        modifier(SettingsToolbarModifier())
    }
}
