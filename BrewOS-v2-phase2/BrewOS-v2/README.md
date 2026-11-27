# BrewOS · refonte · Phases 1 (validée) et 2 (livrée)

Application iOS 17+ de brassage amateur (SwiftUI, SwiftData, Swift Charts) et package de calcul `BrewCore`.

**Phase 1 (validée)** : architecture, package `BrewCore`, design system, navigation, profil local.

**Phase 2 (livrée, à valider)** : catalogue sourcé et validé, recettes complètes (création, modification, duplication, favoris,
suppression), « Yuzu Haze » préchargée, styles BJCP 2021, analyse de recette expliquée, recherche globale, schéma SwiftData V2
avec migration depuis la V1, et les tests correspondants.

Les calculateurs, le brassage, la fermentation et l'encyclopédie d'articles arrivent aux phases suivantes (voir `docs/ROADMAP.md`).

## Arborescence

```
BrewOS-v2/
├── README.md
├── project.yml                         génère BrewOS.xcodeproj (XcodeGen)
├── .gitignore
├── docs/
│   ├── ARCHITECTURE.md  DECISIONS.md  DESIGN_SYSTEM.md  ROADMAP.md  RESUME.md
│   └── CATALOG_FORMAT.md  DATA_SOURCES.md      (phase 2)
├── Packages/BrewCore/
│   ├── Package.swift
│   ├── Sources/BrewCore/
│   │   ├── BrewCore.swift
│   │   ├── Units/            ScalarQuantity, Volume, Mass, Temperature, Pressure, Gravity, BeerColor, UnitPreferences, ValueRange
│   │   ├── Search/           TextNormalizer
│   │   ├── Provenance/       DataSource (+ Reliability)
│   │   ├── Measurements/     Reading (+ ReadingKind)
│   │   ├── Calculation/      Explanation, CalculationOutcome, Calculator, GrainBillCalculator
│   │   ├── Validation/       ValidationIssue (+ Validator)
│   │   ├── Errors/           BrewCoreError
│   │   └── Formatting/       QuantityFormatter
│   └── Tests/BrewCoreTests/  UnitsTests, GravityColorTests, FormattingTests, FoundationTypesTests,
│                             ValueRangeAndSearchTests, GrainBillCalculatorTests
├── BrewOS/
│   ├── App/                  BrewOSApp, AppDependencies
│   ├── Domain/               UserProfile, UserProfileRepository, ProfileNameValidator
│   │   ├── Catalog/          CatalogModels, CatalogRepository, CatalogValidator
│   │   ├── Recipes/          Recipe, RecipeRepository, BuiltInRecipes, RecipeAnalyzer
│   │   └── Search/           GlobalSearch
│   ├── Data/                 PersistenceController, SwiftDataUserProfileRepository, SwiftDataRecipeRepository, AvatarImageProcessor
│   │   ├── Catalog/          BundledCatalogRepository
│   │   └── Schema/           BrewOSSchemaV1 (inchangé), BrewOSSchemaV2, CurrentSchema, BrewOSMigrationPlan
│   ├── Presentation/
│   │   ├── State/            ProfileStore, RecipeStore, CatalogStore
│   │   ├── Support/          RangeFormat (+ ProvenanceText)
│   │   ├── DesignSystem/     Palette, Spacing, Typography, Motion, Haptics, BeerColorRenderer
│   │   │   └── Components/   MeasureRow, Callout, BeerSwatch, RangeScale, AvatarView, PhaseUnavailableView,
│   │   │                     ProvenanceViews, ValidationIssueRow, ExplanationView
│   │   ├── Navigation/       AppTab, RootView, SettingsToolbar, AppRoute, RouteDestinations
│   │   ├── Home/             HomeView, HomeViewModel
│   │   ├── Recipes/          RecipesRootView, RecipeListViewModel, RecipeDetailView(+ViewModel),
│   │   │                     RecipeEditorView(+ViewModel), IngredientEditorSheet(+ViewModel)
│   │   ├── Library/          LibraryRootView, CatalogCategoryView, CatalogEntryDetailView, CatalogEntryDetail, CatalogViewModels
│   │   ├── Styles/           StylesListView, StyleDetailView
│   │   ├── Search/           SearchViewModel, SearchResultsView
│   │   ├── Sections/         BrewingRootView, FermentationRootView
│   │   ├── Settings/         SettingsHubView, ProfileEditView(+ViewModel), UnitPreferencesView(+ViewModel), AppearanceView, AppInfo
│   │   └── Gallery/          DesignSystemGalleryView
│   └── Resources/            Assets.xcassets (AccentColor, AppIcon) · Catalog/catalog.json
└── BrewOSTests/              TestSupport, ProfileNameValidatorTests, ProfileStoreTests,
                              SwiftDataUserProfileRepositoryTests, HomeViewModelTests,
                              ProfileEditViewModelTests, UnitPreferencesViewModelTests,
                              CatalogTests, CatalogValidatorTests, CatalogDetailBuilderTests,
                              RecipeAnalyzerTests, GlobalSearchTests, SwiftDataRecipeRepositoryTests,
                              SchemaMigrationTests, RecipeStoreTests, BuiltInRecipesTests,
                              RecipeEditorViewModelTests, IngredientEditorViewModelTests,
                              RecipeDetailViewModelTests, RecipeListViewModelTests
```

## Prérequis

- Mac avec **Xcode 15 ou plus récent** (iOS 17 SDK).
- Pour la méthode A : XcodeGen (`brew install xcodegen`).

## Créer le projet Xcode et intégrer BrewCore

### Méthode A : XcodeGen (recommandée)

1. Dans Terminal : `cd BrewOS-v2`
2. `xcodegen generate` : crée `BrewOS.xcodeproj`, avec le package local `BrewCore` déjà lié à la cible `BrewOS`
   et la cible de tests `BrewOSTests`.
3. `open BrewOS.xcodeproj`
4. Sélectionne la cible `BrewOS` ▸ onglet *Signing & Capabilities* ▸ choisis ton *Team* (nécessaire pour un iPhone ;
   le simulateur n'en demande pas).

### Méthode B : manuelle (sans XcodeGen)

1. Xcode ▸ *File ▸ New ▸ Project ▸ iOS ▸ App* : Product Name `BrewOS`, Interface *SwiftUI*, Language *Swift*,
   Storage *None*, coche *Include Tests* seulement si tu veux le gabarit (sinon on ajoute la cible ensuite).
2. Supprime les fichiers générés `BrewOSApp.swift` et `ContentView.swift` (« Move to Trash »).
3. Glisse dans le navigateur de projet les dossiers `App`, `Domain`, `Data`, `Presentation` et `Resources` du dossier
   `BrewOS-v2/BrewOS/` (coche *Copy items if needed*, *Create groups*, cible `BrewOS`).
   **Phase 2 : vérifie que `Resources/Catalog/catalog.json` figure dans *Build Phases ▸ Copy Bundle Resources*** de la cible `BrewOS`
   (sinon l'app affichera « Le fichier du catalogue est introuvable »).
   Supprime l'`Assets.xcassets` généré par Xcode si le tien le remplace.
4. Réglages de la cible : *Minimum Deployments* = **iOS 17.0**.
5. **Intégrer BrewCore** : *File ▸ Add Package Dependencies…* ▸ bouton *Add Local…* ▸ sélectionne
   `BrewOS-v2/Packages/BrewCore` ▸ *Add Package*, produit `BrewCore` coché pour la cible `BrewOS`.
   Vérifie : cible `BrewOS` ▸ *General ▸ Frameworks, Libraries* contient `BrewCore`.
6. **Tests de l'app** : *File ▸ New ▸ Target ▸ Unit Testing Bundle* nommé `BrewOSTests`, *Target to be tested* = `BrewOS`.
   Supprime le fichier de test généré, glisse les fichiers de `BrewOS-v2/BrewOSTests/` dans cette cible.
   Puis cible `BrewOSTests` ▸ *General ▸ Frameworks and Libraries* ▸ **+** ▸ ajoute le produit `BrewCore` (les tests l'importent).

## Compiler et tester

1. **Tests de BrewCore (le plus rapide, sans simulateur)**
   ```
   cd BrewOS-v2/Packages/BrewCore
   swift test
   ```
   (ou dans Xcode : ouvre `Package.swift`, schéma `BrewCore`, ⌘U.)
2. **Compiler l'application** : ouvre `BrewOS.xcodeproj`, choisis un simulateur iOS 17 (par exemple *iPhone 15*), ⌘B.
3. **Tests de l'application** : ⌘U, ou en ligne de commande :
   ```
   xcodebuild test -project BrewOS.xcodeproj -scheme BrewOS \
     -destination 'platform=iOS Simulator,name=iPhone 15'
   ```
4. **Lancer** : ⌘R.

> Ce code a été écrit sans compilateur Swift à disposition. Si Xcode ou `swift test` signale une erreur, envoie-moi le message
> exact (fichier, ligne, texte) : je corrige avant de passer à la phase 2.

## Mise à jour depuis la phase 1

Si tu as déjà un projet généré : refais simplement `xcodegen generate` (le `project.yml` déclare désormais `catalog.json` comme ressource),
puis ⌘B. Les données de la phase 1 (profil) sont conservées : le schéma passe automatiquement de la V1 à la V2.
En méthode manuelle : ajoute les nouveaux fichiers et `catalog.json` à la cible, puis recompile.

## Ce que tu peux juger visuellement (phase 2)

- **Recettes** : « Yuzu Haze » (préchargée), filtres, tri, favoris (balayage vers la droite), duplication et suppression (balayage vers la gauche), bouton « + ».
  Ouvre Yuzu Haze : quantités, provenance par ingrédient, répartition des céréales (« Comment c'est calculé »), analyse.
- **Éditeur** : volumes, procédé, objectifs, ingrédients du catalogue ou personnalisés. Un champ vide reste « Non défini ».
- **Documentation** : catalogue par catégorie, fiches avec sources et valeurs non renseignées ; styles BJCP 2021.
- **Accueil** : barre de recherche globale (essaie « citra », « peche », « hazy », « anglet ») et recettes consultées récemment.

## Ce que tu peux juger visuellement (phase 1)

- **Accueil** : profil, avertissements éventuels, états vides honnêtes, informations de version.
- **Onglets** Recettes, Brassage, Fermentation, Documentation : écrans « Disponible en phase N » sans action factice.
- **Avatar (haut à droite)** ▸ *Profil et réglages* : profil (nom, photo), unités avec aperçu, apparence clair/sombre/système, haptique.
- **Profil et réglages ▸ Développement ▸ Design system** : couleurs, typographie, espacements, mesures, couleurs de bière,
  instrument (curseur animé), bloc pédagogique, graphique (données d'illustration), test haptique.
- Essaie le mode sombre, les grandes tailles de texte (Réglages iOS ▸ Accessibilité ▸ Taille du texte) et *Réduire les animations*.

## Documentation

Voir `docs/` : `ARCHITECTURE.md`, `DECISIONS.md`, `DESIGN_SYSTEM.md`, `ROADMAP.md`, `RESUME.md` (contexte pour reprendre le développement).
