# BrewOS Android : architecture

Dernière mise à jour : résultats Hub'Eau censurés et houblons en données ouvertes (A-039, A-040).

## État

Les phases 0 à 4 posent les modules, le moteur de base, le catalogue, le profil et les recettes. Le travail suivant ajoute les calculs de recette, le matériel, l'eau (dont Hub'Eau), le brassin, la fermentation, le conditionnement, le recalibrage et la sauvegarde JSON (A-028 à A-035). **Non construits :** alarmes en arrière-plan, courbes, adaptation des étapes selon la technique, encyclopédie, statistiques, estimation du pH (refusée).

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

La lecture renvoie un catalogue valide ou lève `CatalogException` (`ResourceMissing`, `Unreadable`, `Invalid`) : jamais de catalogue partiel ou vide par défaut. Le format est décrit dans `BrewOS-v2-phase2/BrewOS-v2/docs/CATALOG_FORMAT.md`, avec les précisions d'A-014, A-015 et A-040 (`collectedOn`).

`assets/catalog/open-hops-listehoublon.json` (319 houblons, CC BY 4.0) est un second fichier au même format, produit par `tools/import_listehoublon.py`. `SupplementedCatalogRepository` l'ajoute au catalogue utilisé (A-040).

Écrans → `CatalogStore` (`:app`) → `SyncableCatalogRepository` (`:domain`) → `OfflineFirstCatalogRepository` (`:data`) : catalogue embarqué, ou copie téléchargée si elle remplit les conditions d'A-025. Les appels sont bloquants ; `CatalogStore` les lance hors du fil principal. `HttpCatalogFetcher` est le seul accès réseau.

## Recettes

Écrans → `RecipeStore` (`:app`) → `RecipeRepository` (`:domain`) → Room (`:data`).

- `:domain` : modèle `Recipe`, `BuiltInRecipes`, `RecipeAnalyzer`, `RecipeGrainBill`, `GlobalSearch`.
- `:app` : la mise en forme (`RecipePresentation`, `CatalogPresentation`) et la saisie (`RecipeDraft`, `IngredientDraft`) sont des fonctions et des classes sans Compose, testées sur la JVM. Les écrans affichent.

## Brassage

Écrans → `BrewingStore` (`:app`) → `BrewRepository` (`:domain`) → table `brew_document` (`:data`).

- `:core` : tous les calculateurs, leurs références (`BrewingReferences`) et les sels (`core/water`). `InputCheck` rassemble **toutes** les données manquantes et invalides.
- `:domain` : `equipment`, `water` (profil, interface `WaterQualitySource`, sélection des résultats publiés), `recipe/RecipeEstimator` et `RecipeScaling` (rassemblent les entrées ; seule la densité moyenne d'ébullition y est dérivée), `brew` (brassin, plan, recalibrage), `backup`.
- `:data` : `HubEauWaterQualitySource` (second accès réseau, avec le catalogue), `BrewDocuments` (structures partagées par la base et la sauvegarde), `BackupCodec`.
- `:app` : brouillons et présentation sans Compose (`BrewDrafts`, `EstimatePresentation`), `WaterSearchViewModel`, `BackupViewModel`.

## Profil et stockage

Écrans → `ProfileStore` (`:app`) → `UserProfileRepository` (`:domain`) → `BrewOsStorage` (`:data`) → Room 3 (`brewos.db`).

- `ProfileStore` expose un `StateFlow` : chargement, échec, ou profil. Une modification est enregistrée avant d'être publiée ; les écritures se font une à une, chacune appliquée au dernier profil.
- Room reste interne à `:data`. Le schéma est exporté dans `data/schemas/` : un schéma publié ne se modifie plus (nouvelle version, migration et test).
- La base et les fichiers locaux sont exclus de la sauvegarde et du transfert Android (A-022).
- Schéma courant : v5 (A-044). Migrations 1 → 2, 2 → 3, 3 → 4 et 4 → 5 testées.
- Documents de brassage en format 1, sauf une eau importée de Hub'Eau, en format 2. Sauvegarde en version 5, versions 1 à 4 relues (A-039, A-044, A-046). Fichiers d'échange rewos-export version 1 (A-045). Progression dans le document progress (A-046).
- Premier lancement (A-037) : tant que `setupPending` est vrai, `BrewOsApp` affiche `ui/setup` à la place de la navigation. `SetupViewModel` garde le brouillon, puis écrit par `BrewingStore` et en dernier par `ProfileStore`.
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
