# BrewOS Android : journal des décisions

Une décision se révise en ajoutant une entrée, sans réécrire l'historique. Les ADR iOS (001 à 023) restent dans `BrewOS-v2-phase2/BrewOS-v2/docs/DECISIONS.md`.

## A-001 · Quatre modules, Compose et Room (2026-11-28)
Architecture et plan validés par l'utilisateur. Voir `ARCHITECTURE.md`. Room sera ajouté en Phase 3.

## A-002 · Identité de l'application (2026-11-28)
Identifiant `dev.thotaupiqueur.brewos`, nom `BrewOS`, `minSdk` 26 (confirmés par l'utilisateur). Le nom du projet Gradle reste `Brew`.

## A-003 · Versions (vérifiées le 2026-11-28)

| Élément | Version | Remarque |
| --- | --- | --- |
| Android Gradle Plugin | 9.4.1 | Inchangé (des versions 9.5.x existent) |
| Gradle | 9.6.0 | Inchangé |
| Kotlin et compilateur Compose | 2.4.21 | Voir la réserve ci-dessous |
| Compose BOM | 2026.09.00 (UI 1.12.1) | Voir A-004 |
| `activity-compose` | 1.13.0 | |
| `compileSdk` / `targetSdk` | 37 | |

**Réserve :** le tableau de compatibilité de JetBrains documente Kotlin 2.4.20 et 2.4.21 jusqu'à AGP **9.3.1** et Gradle 9.7.0. AGP 9.4.1 dépasse cette plage. Les builds et tests de la Phase 0 passent, mais cette combinaison n'est pas officiellement couverte par ce tableau.

AGP 9.4.1 intègre Kotlin (2.2.10 par défaut) ; la version 2.4.21 déclarée pour les plugins Kotlin le remplace. Le plugin `org.jetbrains.kotlin.android` ne doit pas être ajouté.

Relevées mais **non intégrées ni testées** :

| Élément | Dernière version stable relevée | Phase |
| --- | --- | --- |
| `kotlinx-serialization-json` | 1.13.0 | 2 (nécessite aussi le plugin Gradle) |
| Room 3 (`androidx.room3`) | 3.0.3 (KSP obligatoire, API à coroutines) | 3 |
| Room 2 (`androidx.room`) | 2.8.5 | 3 |
| KSP | 2.3.14 (ses notes de version n'indiquent pas de compatibilité Kotlin/AGP) | 3 |

Room 3 contre Room 2 : à trancher au début de la Phase 3, après un essai de build.

Sources : dépôts Google Maven et Maven Central (`maven-metadata.xml`, POM, métadonnées AAR) ;
https://kotlinlang.org/docs/gradle-configure-project.html ;
https://developer.android.com/build/migrate-to-built-in-kotlin ;
https://developer.android.com/develop/ui/compose/compiler ;
https://developer.android.com/jetpack/androidx/releases/room3 ;
https://github.com/google/ksp/releases/tag/2.3.14

## A-004 · Compose BOM 2026.09.00 plutôt que 2026.11.01 (2026-11-28)
- **Constat :** le BOM 2026.11.01 (Compose UI 1.13.0) exige `compileSdk` **37.1** (métadonnées AAR et échec du build). Seule la plateforme 37.0 est installée.
- **Décision :** BOM 2026.09.00, qui accepte 37.0.
- **Pour monter de version :** installer la plateforme 37.1, déclarer la version mineure dans `compileSdk`, puis revérifier.

## A-005 · Limite d'API des modules Kotlin purs (2026-11-28)
- **Constat :** le plugin `com.android.lint` avec `checkDependencies = true` **ne détecte pas** une API trop récente dans un module JVM, qui n'a pas de `minSdk`. Vérifié avec une sonde temporaire (`java.util.List.of`, API 30) : lint réussi à tort.
- **Décision :** `:core` et `:domain` compilent avec `-Xjdk-release=1.8` et un bytecode 1.8. La même sonde échoue alors à la compilation.
- **Limite :** « API Java 8 » n'est pas exactement « API Android 26 ». C'est un garde-fou, complété par les tests sur appareil. Le code source principal est concerné par ce réglage, tout comme les tests de ces modules.

## A-006 · Modifications du modèle Android Studio (2026-11-28, approuvées)
- Deux tests d'exemple supprimés (`com/example/brew`).
- AppCompat et Material (vues) retirés au profit de Compose.
- Les deux `themes.xml` héritent d'un thème de la plateforme (`Theme.BrewOS`), sans barre d'action.

`colors.xml`, dont les 7 couleurs n'étaient plus utilisées, a été supprimé avec l'accord de l'utilisateur.

## A-007 · Optimisation release inchangée (2026-11-28)
Le réglage du modèle (`packageScope` limité à `androidx.**`, `kotlin.**`, `kotlinx.**`) est conservé : le code BrewOS n'est donc pas dans le périmètre d'optimisation. À réexaminer avant une publication.

## Points à traiter en Phase 2
`core.autocrlf` est activé sur le poste : une extraction Git peut convertir les fins de ligne de `catalog.json` en CRLF, ce qui changerait son SHA-256. Avant le test d'empreinte, fixer la règle dans `.gitattributes` ou normaliser les fins de ligne dans le test. Empreinte du fichier iOS commité (fins de ligne LF) :
`30ea0188894af687bd767e6d5d796dc7058748aa6792b3cb8555e622c4384ee6`

## Phase 1 : choix de `:core`

L'utilisateur a validé le 2026-11-28 quatre choix : la saisie invalide signalée par exception avec un `CalculationResult` à deux cas (A-008), la règle d'arrondi et l'espace fine insécable entre les milliers (A-009), et la répartition des textes français (A-010). Les autres précisions d'A-009 et les écarts avec iOS (A-011) ne faisaient pas partie de ces quatre choix.

#**Complément (2026-11-28) :** l'utilisateur a ensuite validé les points restants de formatage d'A-009 (choix entre g et kg, refus des valeurs non finies) et les écarts avec iOS d'A-011.

## A-008 · Saisie invalide et donnée manquante (2026-11-28) · validé
`CalculationResult` garde deux cas, `Computed` et `NonCalculable` (toutes les entrées manquantes). Une saisie invalide lève `InvalidInputException`, qui liste **tous** les problèmes. Elle est prioritaire sur les données manquantes. Elle remplace `BrewCoreError` d'iOS ; le cas `outOfRange`, inutilisé par les calculs portés, n'est pas repris.

### A-009 · Règle d'arrondi et formatage (2026-11-28) · arrondi et séparateur des milliers validés
- Arrondi au plus proche, les égalités s'éloignant de zéro (`HALF_UP`), appliqué à l'écriture décimale la plus courte du `Double` (2,675 donne 2,68). Un résultat de calcul très légèrement sous une égalité à cause de la virgule flottante est arrondi vers le bas.
- La référence iOS ne fixe aucune règle explicite : elle s'en remet au système, et n'a jamais été exécutée.
- Les conventions françaises sont écrites dans le code, sans dépendre des données de locale de la JVM ou d'Android : virgule, U+00A0 avant l'unité, U+202F entre les milliers, point pour la densité SG.
- Le choix entre g et kg se fait sur la valeur arrondie : 999,96 g s'affiche « 1 kg ».
- Une valeur non finie n'est jamais affichée (exception).

### A-010 · Textes français (2026-11-28) · validé
Les textes produits par le moteur (explications, messages de validation, données manquantes, formatage) sont dans `:core`. Les libellés des énumérations (nature d'une mesure, fiabilité, gravité) ne sont pas portés : ils iront dans `:app`.

### A-011 · Écarts volontaires avec iOS (2026-11-28)
- `GrainBillCalculator` : pourcentages et kg/L en format français (iOS affichait « 67.2 % »). Il liste toutes les masses manquantes, signale toutes les valeurs invalides, refuse les valeurs non finies, respecte les unités du formateur reçu et affiche le volume final parmi les entrées.
- `ValueRange` : une plage invalide ou une valeur non finie n'est jamais « contenue ».
- `Reading` : la date d'une mesure est toujours fournie par l'appelant (aucune horloge implicite).
- `TextNormalizer` : davantage de variantes d'apostrophes ; décomposition de compatibilité Unicode (NFKD). Les ligatures comme « œ » ne sont pas transformées.
- Non portés : les tests de sérialisation `Codable` (`kotlinx.serialization` est prévu en Phase 2) et le numéro de version de `BrewCore`.

## Phase 2 : catalogue

L'utilisateur a validé le 2026-11-28 l'intégralité de la Phase 2 et des entrées A-012 à A-015, en cinq points : la copie Android du catalogue avec contrôle SHA-256 (A-012), `kotlinx.serialization` isolé dans `:data` (A-013), le chargement strict (A-014), la validation stricte (A-015) et le report des fiches détaillées et de `CatalogStore` à la Phase 3 (précision à A-015, qui les reportait « à l'interface »).

### A-012 · Fichier embarqué et intégrité (2026-11-28) · validé
- `catalog.json` est **copié** dans `data/src/main/assets/catalog/` ; l'original iOS n'est ni modifié ni déplacé. Les deux copies peuvent diverger : la copie Android fait foi pour Android.
- `.gitattributes` impose `eol=lf` sur cette copie (réponse au point `core.autocrlf` ci-dessus). Le test d'intégrité hache les octets bruts, sans normalisation. Empreinte : `30ea0188894af687bd767e6d5d796dc7058748aa6792b3cb8555e622c4384ee6`.
- L'empreinte détecte une modification du fichier. Elle ne prouve pas que les valeurs sont exactes, et l'application ne la contrôle pas à l'exécution.
- Aucune valeur n'a été recontrôlée auprès des sources en ligne : le portage vérifie seulement que les données sont identiques à la référence.
- Accès par `BundledCatalogRepository`, en lecture seule, sans base de données ni cache. Room reste prévu en Phase 3.

### A-013 · `kotlinx.serialization` 1.13.0 (2026-11-28) · validé
Intégré dans `:data` seulement, avec le plugin de sérialisation en version Kotlin 2.4.21. Les modèles de `:domain` n'ont aucune annotation : `:data` décode des enregistrements puis les convertit. La réserve de compatibilité d'A-003 reste valable.

### A-014 · Chargement plus strict qu'iOS (2026-11-28) · validé
- Une clé inconnue rend le catalogue illisible (iOS l'ignorait) : une clé mal orthographiée ne doit pas faire disparaître une valeur en silence.
- `schemaVersion` est lu avant le reste : un schéma plus récent est signalé comme tel.
- Une URL doit être une adresse `http` ou `https` avec un hôte ; une date doit être un jour existant au format AAAA-MM-JJ.

### A-015 · Validateur : ajouts et périmètre (2026-11-28) · validé
- Ajoutés : valeurs d'eau négatives ou non finies, plage de chlore résiduel, valeurs négatives dans les styles. `CATALOG_FORMAT.md` demande des valeurs positives ou nulles ; seule la température de fermentation peut être négative. Aucune borne haute n'est inventée (pH compris).
- Un champ d'URL vide ou blanc compte comme une URL absente.
- Comme sur iOS, un style n'a pas de note : la règle « entrée indicative avec note » ne le concerne pas.
- Les libellés « Données du fabricant » et « Source bibliographique » sont dans le validateur, car ses messages les citent (précision à A-010).
- Reportés à l'interface : `CatalogDetailBuilder` et ses tests, `CatalogStore` et son test, les catégories d'affichage (titres, icônes) et les libellés des catégories de malt et des formes de levure. Pour `CatalogStore`, seule la partie « ressource absente signalée » est couverte, au niveau du dépôt.
