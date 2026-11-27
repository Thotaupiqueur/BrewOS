import SwiftUI

extension AppearancePreference {
    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

struct RootView: View {
    @Environment(ProfileStore.self) private var store
    @State private var selection: AppTab = .home

    var body: some View {
        TabView(selection: $selection) {
            ForEach(AppTab.allCases) { tab in
                NavigationStack {
                    content(for: tab)
                        .navigationTitle(tab.title)
                        .settingsToolbar()
                        .routeDestinations()
                }
                .tabItem { Label(tab.title, systemImage: tab.systemImage) }
                .tag(tab)
            }
        }
        .tint(Palette.accent)
        .preferredColorScheme(store.profile.appearance.colorScheme)
    }

    @ViewBuilder
    private func content(for tab: AppTab) -> some View {
        switch tab {
        case .home: HomeView()
        case .recipes: RecipesRootView()
        case .brewing: BrewingRootView()
        case .fermentation: FermentationRootView()
        case .library: LibraryRootView()
        }
    }
}
