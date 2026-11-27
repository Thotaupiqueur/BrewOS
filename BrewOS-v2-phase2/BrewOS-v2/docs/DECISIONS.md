# Journal des décisions d'architecture

Format : contexte, décision, conséquences. Une décision se révise en ajoutant une entrée, jamais en réécrivant l'historique.

## ADR-001 · Package local `BrewCore` indépendant de SwiftUI (2026-11-19)
- **Contexte** : les calculs brassicoles sont la partie critique et doivent être testables sans simulateur.
- **Décision** : tout le moteur vit dans un package Swift local, sans SwiftUI/UIKit/SwiftData, avec plateformes iOS 17 et macOS 14.
- **Conséquences** : `swift test` s'exécute directement sur Mac. Le catalogue (données) n'est PAS dans BrewCore : il vit dans l'app, avec sa provenance.

## ADR-002 · Types de grandeurs maison plutôt que `Measurement` (2026-11-19)
- **Contexte** : il faut des grandeurs absentes de Foundation (densité SG/Plato, EBC/SRM, pression avec référence) et des conversions auditables.
- **Décision** : types simples (`Volume`, `Mass`, `Gravity`…) stockés dans une unité de base, avec constantes documentées (définitions exactes quand elles existent).
- **Conséquences** : API cohérente, `Codable` trivial. Une température n'est pas additive : on ne manipule que des écarts.

## ADR-003 · Toute donnée a une origine, tout calcul est expliqué (2026-11-19)
- **Décision** : `DataSource` (titre, référence, URL, date de vérification, fiabilité) et `Explanation`/`CalculationOutcome` sont des fondations de BrewCore, avant tout calcul. `Reading` distingue théorique / calculée / mesurée / corrigée.
- **Conséquences** : aucun calculateur ne renvoie une valeur « nue ». Le catalogue de la phase 2 portera `source`, `verifiedOn`, `reliability`.

## ADR-004 · Pression : référence obligatoire (2026-11-19)
- **Décision** : `Pressure` porte toujours sa référence (`gauge` ou `absolute`) ; la conversion utilise l'atmosphère normale (101 325 Pa), documentée comme approximation.

## ADR-005 · SwiftData versionné dès la V1 (2026-11-19)
- **Décision** : `VersionedSchema` + `SchemaMigrationPlan` dès le premier schéma, modèles imbriqués dans `BrewOSSchemaV1`.
- **Conséquences** : les mises à jour ne feront pas disparaître les données. `UnitPreferences` est stockée comme valeur `Codable` : toute évolution de sa structure exige une nouvelle version de schéma.

## ADR-006 · Profil local, sans simulation de compte (2026-11-19)
- **Décision** : un `UserProfile` local (nom, photo facultative, unités, apparence, haptique). Rien n'évoque un compte en ligne. Les notifications ne figurent pas dans le profil tant qu'elles n'existent pas (phase 4).
- **Conséquences** : `UserProfileRepository` est un protocole ; un dépôt iCloud ou distant pourra le remplacer sans toucher aux vues.

## ADR-007 · `ProfileStore` observable + ViewModels par écran (2026-11-19)
- **Décision** : un store partagé pour le profil (environnement SwiftUI), des ViewModels `@Observable` par écran logique, créés dans une sous-vue privée pour recevoir leurs dépendances par `init`.
- **Conséquences** : pas de ViewModel optionnel, pas de singleton global. Test des ViewModels avec un dépôt en mémoire.

## ADR-008 · Sections non livrées : écran honnête, sans action (2026-11-19)
- **Décision** : chaque section future affiche « Disponible en phase N » et son contenu prévu, sans bouton ni donnée factice.
- **Conséquences** : la navigation générale est jugeable dès la phase 1 sans fausse fonctionnalité.

## ADR-009 · Navigation : 5 onglets + bouton de profil (2026-11-19)
- **Décision** : Accueil, Recettes, Brassage, Fermentation, Documentation en onglets ; « Matériel et paramètres » via le bouton de profil de chaque écran.
- **Raison** : iOS limite proprement la barre à 5 onglets ; les réglages sont des destinations transversales, pas un espace de travail.

## ADR-010 · Direction artistique sobre (2026-11-19)
- **Décision** : typographie système (SF Pro, styles Dynamic Type), `List`/`Form` natifs, un seul accent (ambre), deux rayons, aucun effet de verre, de néon ni de dégradé. Mouvements centralisés et coupés si « Réduire les animations » est actif. Voir `DESIGN_SYSTEM.md`.

## ADR-011 · Génération du projet Xcode avec XcodeGen (2026-11-19)
- **Contexte** : un `.xcodeproj` écrit à la main est fragile et illisible en revue.
- **Décision** : `project.yml` décrit le projet ; `xcodegen generate` produit `BrewOS.xcodeproj`. Procédure manuelle équivalente documentée dans le README.
- **Conséquences** : `*.xcodeproj` est ignoré par Git.

## ADR-012 · Limite connue : code non compilé dans l'environnement de rédaction (2026-11-19)
- **Constat** : aucun compilateur Swift n'est disponible là où le code est écrit.
- **Décision** : la compilation et les tests sont effectués par l'utilisateur à la fin de chaque phase ; les erreurs sont renvoyées et corrigées avant de passer à la phase suivante.

---

# Phase 2 (2026-11-20)

## ADR-013 · Catalogue embarqué en JSON, validé, en lecture seule (2026-11-20)
- **Contexte** : le catalogue doit être inspectable, sourçable ligne par ligne et indépendant des recettes de l'utilisateur.
- **Décision** : `catalog.json` dans le bundle, chargé par `BundledCatalogRepository`, validé par `CatalogValidator`. Il n'est pas stocké dans SwiftData. Les recettes le référencent par identifiant stable et gardent une copie du nom.
- **Conséquences** : un catalogue invalide n'est pas chargé et l'erreur est affichée (jamais de données de remplacement). Le format est documenté dans `CATALOG_FORMAT.md`. Une mise à jour distante ou un import utilisateur (phase 6) passera par le même validateur. Le catalogue vit dans l'app, pas dans BrewCore (ADR-001).

## ADR-014 · Provenance obligatoire, valeurs absentes jamais estimées (2026-11-20)
- **Décision** : toute entrée référence des sources (`DataSource`). Un fabricant ou une norme exige URL + date de vérification. Une entrée indicative exige une note expliquant l'origine. Toute valeur absente d'une source reste `nil` et est listée « Non renseigné ». La fiabilité affichée est celle de la source la plus faible de l'entrée.
- **Conséquences** : les ingrédients génériques de Yuzu Haze (Munich Light, blé, flocons, balles de riz, yuzu) n'ont aucune valeur technique et sont marqués « Indicatif ». L'alcalinité de l'eau d'Anglet reste absente.

## ADR-015 · Sources retenues et divergences documentées (2026-11-20)
- **Décision** : fabricant d'abord (Fermentis, Weyermann, Hopsteiner/BarthHaas, John I. Haas), BJCP 2021 pour les styles. Quand des sources divergent (plage de température de l'US-05 selon la révision, plages d'alpha de Citra, Mosaic et Magnum selon le fournisseur), la plage du fabricant ou de la page courante est retenue et la divergence figure dans `dataNotes`.
- **Conséquences** : journal complet dans `DATA_SOURCES.md`. L'acide alpha d'une recette se saisit depuis l'étiquette, jamais depuis la moyenne du catalogue.

## ADR-016 · SwiftData V2 : V1 intact, alias de schéma courant, migration légère (2026-11-20)
- **Décision** : `BrewOSSchemaV2` redéclare `UserProfileEntity` à l'identique et ajoute `RecipeEntity` et `RecipeIngredientEntity`. `BrewOSSchemaV1.swift` n'est pas modifié (son alias de type historique y reste). Le code applicatif n'utilise que `CurrentSchema`, `ProfileEntity`, `RecipeEntity`, `RecipeIngredientEntity` (`CurrentSchema.swift`). Plan : `lightweight(V1 → V2)`.
- **Conséquences** : un test (`SchemaMigrationTests`) crée un magasin V1 sur disque, l'ouvre en V2 et vérifie que le profil est conservé. Les futures versions suivent le même schéma de travail.

## ADR-017 · Modèle de recette : entités plates et champs facultatifs (2026-11-20)
- **Décision** : `RecipeEntity` + lignes `RecipeIngredientEntity` (relation en cascade, ordre conservé). Tous les paramètres de procédé, objectifs et volumes sont facultatifs : « non défini » n'est jamais remplacé par une valeur par défaut. Le style est un libellé libre, avec un style de référence optionnel du catalogue (« Hazy Pale Ale » n'existe pas dans le BJCP).
- **Reporté** : image de recette, versions de recette (liées aux brassins, phase 4).

## ADR-018 · Analyse en phase 2 : ce qui est vérifiable sans calcul (2026-11-20)
- **Décision** : `RecipeAnalyzer` (Domain, implémente la logique de `Validator`) vérifie complétude, volumes, objectifs théoriques, procédé, houblons, levure (plage du fabricant) et composition des céréales. Les règles **fondées sur une donnée** citent la source ; les **règles empiriques** (part de malts spéciaux, risque de colmatage) sont signalées « non normatives » et leurs seuils sont regroupés dans `RecipeAnalyzer.Thresholds`. Aucun calcul de densité, d'amertume ni de couleur (phase 3).
- **Conséquences** : chaque constat a un code stable, un message, une explication et une correction ; ils sont triés par gravité.

## ADR-019 · BrewCore 0.2.0 : répartition des céréales expliquée (2026-11-20)
- **Décision** : `GrainBillCalculator` (masse totale, pourcentage par ligne, kg/L) est le premier `Calculator` de BrewCore, avec `Explanation`. `ValueRange` et `TextNormalizer` rejoignent BrewCore.
- **Conséquences** : le détail de recette affiche « Comment c'est calculé » ; les balles de riz ne sont pas comptées dans les pourcentages.

## ADR-020 · Recherche globale (2026-11-20)
- **Décision** : `GlobalSearch` (Domain) cherche dans les recettes (nom, style, ingrédients), les styles et le catalogue ; insensible à la casse et aux accents ; tous les mots doivent correspondre ; classement par nom d'abord. Point d'entrée : barre de recherche de l'Accueil. Les articles et termes techniques s'ajouteront en phase 6.

## ADR-021 · Éditeur de recette : saisie en unités de base (2026-11-20)
- **Décision** : l'affichage suit toujours `QuantityFormatter` ; la saisie utilise des unités de base explicites sur chaque champ (L, °C, min, h, SG, g/kg, mL/L). **Limite connue** : un utilisateur en °F ou en gallons saisit quand même en °C et en L. À lever quand les unités de saisie seront gérées (phase 7 ou avant, selon la validation).

## ADR-022 · Recettes préchargées (2026-11-20)
- **Décision** : « Yuzu Haze » est insérée une seule fois (`SeedTracker`), reste modifiable, dupliquable et supprimable, et n'est pas recréée après suppression. Toutes ses valeurs viennent de la recette fournie ; la dose de levure, l'acide alpha et la dose de yuzu restent non renseignés.

## ADR-023 · Navigation par routes (2026-11-20)
- **Décision** : `AppRoute` (Hashable) + `routeDestinations()` sur la racine de chaque onglet ; les résultats de recherche, les fiches du catalogue, les styles et les recettes s'ouvrent depuis n'importe quel onglet. Les vues ne construisent pas leur ViewModel dans `body` : une sous-vue privée le reçoit par `init`.
