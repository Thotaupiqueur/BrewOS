# Architecture de BrewOS (refonte)

Dernière mise à jour : phase 2.

## Vue d'ensemble

Deux unités de code :

1. **`Packages/BrewCore`** : package Swift local, sans dépendance à SwiftUI, UIKit ni SwiftData. Il contient les grandeurs physiques, les conversions, les contrats de calcul (explication, validation), la provenance des données et le formatage. Il est testé seul avec `swift test`.
2. **`BrewOS/`** : application iOS 17 (SwiftUI + SwiftData), organisée en couches.

## Couches de l'application

```
Presentation  →  Domain  ←  Data
      ↘            ↓          ↙
               BrewCore
```

| Couche | Dossier | Contenu | Peut dépendre de |
| --- | --- | --- | --- |
| Presentation | `BrewOS/Presentation` | Vues SwiftUI, ViewModels, design system, navigation, état partagé (`ProfileStore`) | Domain, BrewCore |
| Domain | `BrewOS/Domain` | Entités (`UserProfile`), protocoles de dépôts, règles métier (`ProfileNameValidator`) | BrewCore |
| Data | `BrewOS/Data` | SwiftData (schémas, migrations, dépôts concrets), traitement d'image | Domain, BrewCore |
| Composition | `BrewOS/App` | `BrewOSApp`, `AppDependencies` (seul endroit qui choisit les implémentations) | Tout |

Règles :
- Le Domain ne connaît ni SwiftUI ni SwiftData.
- Les vues ne contiennent aucune règle métier ni aucun calcul ; elles affichent l'état d'un ViewModel ou d'un store.
- Un ViewModel par écran qui a de la logique. Il reçoit ses dépendances par son `init` (injection explicite).
- Aucune formule de brassage dans l'application : elles vivent dans `BrewCore` (à partir de la phase 3).

## Flux de données (profil, phase 1)

```
SwiftData (UserProfileEntity)
   ⇅  SwiftDataUserProfileRepository (mapping entité ⇄ UserProfile)
ProfileStore (@Observable)  ── publie ──▶  vues et ViewModels
   ▲ update { … } : écrit d'abord, publie ensuite ; en cas d'échec l'état précédent est conservé
```

`ProfileStore` est injecté dans l'environnement SwiftUI à la racine. Les ViewModels d'écran sont créés dans un sous-vue
privée (`HomeContent`, `ProfileEditContent`…) dont l'`init` reçoit le store, ce qui évite les ViewModels optionnels.

## Persistance

- SwiftData, avec `VersionedSchema` et `SchemaMigrationPlan` dès la V1 (`BrewOSSchemaV1`, `BrewOSMigrationPlan`).
- Règle : un schéma publié n'est jamais modifié ; tout changement crée `BrewOSSchemaV2` et une étape de migration.
- Si le conteneur persistant ne peut pas s'ouvrir, l'app démarre en mémoire et affiche un avertissement permanent sur l'accueil (jamais de perte silencieuse).
- Pas de compte distant. Le profil est local. L'architecture permet d'ajouter plus tard un dépôt iCloud ou distant derrière `UserProfileRepository`.

## Navigation

- `TabView` à 5 onglets : Accueil, Recettes, Brassage, Fermentation, Documentation.
- « Matériel et paramètres » : bouton de profil (avatar) en barre de navigation de chaque onglet, qui ouvre `SettingsHubView` en feuille.
- Chaque onglet possède sa `NavigationStack`.
- Recherche globale : prévue en phase 2, quand il existe des données à chercher.

## Fondations de `BrewCore`

| Fichier | Rôle |
| --- | --- |
| `Units/*` | `Volume`, `Mass`, `Temperature`, `Pressure` (avec référence manométrique/absolue), `Gravity`, `BeerColor`, `UnitPreferences` |
| `Provenance/DataSource.swift` | `DataSource`, `Reliability` : origine et fiabilité de toute donnée |
| `Measurements/Reading.swift` | `Reading<Value>` + `ReadingKind` : théorique, calculée, mesurée, corrigée |
| `Calculation/*` | `Explanation`, `CalculationOutcome`, protocole `Calculator` : tout calcul renvoie sa valeur ET son explication |
| `Validation/ValidationIssue.swift` | Constats de validation explicables (code stable, message, détail, suggestion) |
| `Errors/BrewCoreError.swift` | Erreurs en français |
| `Formatting/QuantityFormatter.swift` | Mise en forme selon les unités choisies |

## Stratégie de test

- `BrewCoreTests` : conversions (constantes exactes), densité (ASBC), couleur, formatage, sérialisation des types de base. Lancés par `swift test`.
- `BrewOSTests` : validation, `ProfileStore` (dépôt en mémoire), dépôt SwiftData (conteneur en mémoire), ViewModels, traitement d'image.
- Les futurs calculs auront des valeurs de référence indépendantes (publications, fiches) avec unité et tolérance.

## Phase 2 : catalogue, recettes, analyse, recherche

```
catalog.json ──▶ BundledCatalogRepository ──▶ CatalogValidator ──▶ Catalog ──▶ CatalogStore (@Observable)
SwiftData (RecipeEntity + RecipeIngredientEntity) ⇅ SwiftDataRecipeRepository ──▶ RecipeStore (@Observable)
RecipeStore + CatalogStore ──▶ RecipeAnalyzer / GlobalSearch (Domain, sans dépendance à SwiftUI) ──▶ ViewModels ──▶ vues
BrewCore (GrainBillCalculator, TextNormalizer, ValueRange, QuantityFormatter) ──▶ Domain et ViewModels
```

| Zone | Fichiers | Rôle |
| --- | --- | --- |
| Domain/Catalog | `CatalogModels`, `CatalogRepository`, `CatalogValidator` | Entrées sourcées, provenance (`ProvenanceSummary`), règles d'intégrité |
| Domain/Recipes | `Recipe`, `RecipeRepository`, `BuiltInRecipes`, `RecipeAnalyzer` | Recette et lignes d'ingrédients, seed, analyse expliquée |
| Domain/Search | `GlobalSearch` | Recherche dans recettes, styles et catalogue |
| Data | `BrewOSSchemaV2`, `CurrentSchema`, `BrewOSMigrationPlan`, `SwiftDataRecipeRepository`, `BundledCatalogRepository` | Persistance, migration V1 → V2, chargement du JSON |
| Presentation/State | `CatalogStore`, `RecipeStore` | État partagé, injecté dans l'environnement |
| Presentation/Recipes | liste, détail, éditeur, éditeur d'ingrédient (+ ViewModels) | Gestion complète des recettes |
| Presentation/Library, Styles | catalogue par catégorie, fiches, styles | Navigation dans le catalogue, provenance affichée |
| Presentation/Search | `SearchViewModel`, `SearchResultsView` | Recherche globale depuis l'Accueil |

Règles ajoutées : le code applicatif ne cite que les alias de `CurrentSchema` ; aucune vue ne calcule (le détail de recette lit des modèles de ligne préparés par son ViewModel).

## Ce que la phase 2 ne contient pas (volontairement)

Calculs de densité, amertume, couleur, eau, levure, carbonatation (phase 3) ; matériel ; brassage ; fermentation ; encyclopédie d'articles ; import/export ; image et versions de recette.
Les sections concernées affichent un écran honnête « Disponible en phase N » sans action factice.
