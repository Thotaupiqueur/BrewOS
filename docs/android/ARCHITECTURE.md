# BrewOS Android : architecture

Dernière mise à jour : Phase 4.

## État

La Phase 0 met en place les modules, Compose et un écran de lancement. La Phase 1 ajoute le moteur de `:core`. La Phase 2 ajoute le catalogue embarqué. La Phase 3 pose le thème, la navigation, la base Room et le profil. La Phase 4 ajoute les recettes (liste, détail, éditeur, analyse), Yuzu Haze préchargée, le catalogue avec ses fiches et les styles BJCP, la recherche globale et une mise à jour facultative du catalogue. **BrewOS ne calcule encore ni densité, ni amertume, ni couleur, ni alcool** ; le seul calcul affiché est la répartition des céréales. Matériel, brassage, fermentation, conditionnement et export n'existent pas.

La référence fonctionnelle est l'app iOS dans `BrewOS-v2-phase2/`, **en lecture seule**. D'après `docs/CONTEXTE_PROJET.md`, sa phase 2 n'a jamais été compilée : ses tests sont des spécifications à recontrôler, pas des références prouvées.

## Modules

```
:app  ──▶  :data  ──▶  :domain  ──▶  :core
```

`:app` utilise aussi directement `:domain` et `:core`.

| Module | Type | Contenu prévu |
| --- | --- | --- |
| `:core` | Kotlin pur | Unités, provenance, mesures, contrats de calcul, validation, formatage, normalisation de texte. **Seul endroit des formules de brassage.** |
| `:domain` | Kotlin pur | Catalogue et validateur, recettes, analyse, recherche, profil, interfaces des dépôts ; plus tard équipement, brassage, fermentation |
| `:data` | Bibliothèque Android | Lecture du catalogue JSON, base Room, correspondance des entités, dépôts concrets |
| `:app` | Application | Écrans Compose, ViewModels, navigation, thème, textes français, assemblage des dépendances |

`:domain` expose `:core`, et `:data` expose `:domain` (dépendances `api`).

## Catalogue

`assets/catalog/catalog.json` (`:data`) → `BundledCatalogRepository` → décodage → `CatalogValidator` → `Catalog`.

La lecture renvoie un catalogue valide ou lève `CatalogException` (`ResourceMissing`, `Unreadable`, `Invalid`) : jamais de catalogue partiel ou vide par défaut. Le format est décrit dans `BrewOS-v2-phase2/BrewOS-v2/docs/CATALOG_FORMAT.md`, avec les précisions d'A-014 et A-015.

Écrans → `CatalogStore` (`:app`) → `SyncableCatalogRepository` (`:domain`) → `OfflineFirstCatalogRepository` (`:data`) : catalogue embarqué, ou copie téléchargée si elle remplit les conditions d'A-025. Les appels sont bloquants ; `CatalogStore` les lance hors du fil principal. `HttpCatalogFetcher` est le seul accès réseau.

## Recettes

Écrans → `RecipeStore` (`:app`) → `RecipeRepository` (`:domain`) → Room (`:data`).

- `:domain` : modèle `Recipe`, `BuiltInRecipes`, `RecipeAnalyzer`, `RecipeGrainBill`, `GlobalSearch`.
- `:app` : la mise en forme (`RecipePresentation`, `CatalogPresentation`) et la saisie (`RecipeDraft`, `IngredientDraft`) sont des fonctions et des classes sans Compose, testées sur la JVM. Les écrans affichent.

## Profil et stockage

Écrans → `ProfileStore` (`:app`) → `UserProfileRepository` (`:domain`) → `BrewOsStorage` (`:data`) → Room 3 (`brewos.db`).

- `ProfileStore` expose un `StateFlow` : chargement, échec, ou profil. Une modification est enregistrée avant d'être publiée ; les écritures se font une à une, chacune appliquée au dernier profil.
- Room reste interne à `:data`. Le schéma est exporté dans `data/schemas/` : un schéma publié ne se modifie plus (nouvelle version, migration et test).
- La base et les fichiers locaux sont exclus de la sauvegarde et du transfert Android (A-022).
- Schéma courant : v2 (A-023). Migration 1 → 2 testée.
- `AppContainer` (`BrewOsApplication.kt`) assemble les dépendances à la main.
- Une seule Activity, Navigation Compose. Une destination n'existe que si la fonctionnalité est utilisable.

## Interface

- `ui/theme` : `BrewOsTheme` (accent ambre ou dérivé de la couleur d'une bière), espacements, style `measurement` en chiffres tabulaires.
- Toute valeur affichée passe par `QuantityFormatter`.

## Règles

- `:core` et `:domain` n'ont aucune dépendance Android.
- Les écrans ne calculent pas : les ViewModels préparent leur état.
- Aucune valeur de brassage inventée. Une donnée absente reste `null`, jamais zéro ni une valeur par défaut cachée.
- Un calcul impossible renvoie `NonCalculable` avec la liste de **toutes** les données manquantes. Une saisie invalide est signalée séparément.
- Une borne (« au moins 80,5 ») n'est jamais utilisée comme valeur réelle.
- Chaque formule exige une source citée et une référence de test indépendante.
- Aucun écran factice, aucun bouton sans fonction.

Contrat de calcul (une saisie invalide lève `InvalidInputException`, voir A-008) :

```kotlin
sealed interface CalculationResult<out T> {
    data class Computed<T>(val value: T, val explanation: Explanation) : CalculationResult<T>
    data class NonCalculable(val missing: List<MissingInput>) : CalculationResult<Nothing>
}
```

## Choix prévus (pas encore intégrés)

- Plusieurs profils de matériel possibles dans la structure ; la V1 est validée avec un seul, passé explicitement aux calculs.
