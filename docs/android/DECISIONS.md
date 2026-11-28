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

**Complément (2026-11-28) :** l'utilisateur a ensuite validé les points restants de formatage d'A-009 (choix entre g et kg, refus des valeurs non finies) et les écarts avec iOS d'A-011.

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

## Phase 3 : base de l'application

L'utilisateur a validé le 2026-11-28 l'intégralité de la Phase 3 et les entrées A-016 à A-021, en cinq points : Room 3.0.3 avec KSP, le schéma v1 exporté et la correction R8 sans `packageScope` (A-016, A-017, A-021) ; la couleur de bière indicative, avec l'accent ambre tant qu'aucune bière n'est affichée et sans sélecteur factice (A-019) ; le périmètre de la phase, photo de profil incluse, sans galerie du design system ni écran « À propos » (A-018, A-020) ; le rattachement des fiches du catalogue et de `CatalogStore` à la Phase 4 ; l'exclusion de la base et des photos de la sauvegarde Android (A-022).

### A-016 · Room 3.0.3 avec KSP 2.3.14 (2026-11-28) · validé
- **Essai :** dans deux copies jetables du projet, le même schéma minimal (une entité, un DAO) avec Room 2.8.5 puis Room 3.0.3, KSP 2.3.14, Kotlin 2.4.21 et AGP 9.4.1. Les deux compilent en debug et release, exportent le schéma et passent sur l'émulateur API 37 un test d'écriture, fermeture et réouverture. L'essai ne les départage donc pas.
- **Décision :** Room 3.0.3. Aucun code Room 2 à reprendre, API à coroutines, génération Kotlin, KSP déjà éprouvé par l'essai ; partir sur Room 3 évite une migration ultérieure.
- **Risque :** branche récente (3.0.0 publiée en juillet 2026), moins de recul que Room 2.
- **Pilote :** `AndroidSQLiteDriver` (SQLite du système, aucune bibliothèque native ajoutée par ce choix). La version de SQLite dépend donc de l'appareil. `BundledSQLiteDriver`, non essayé, reste possible.
- Source : https://developer.android.com/jetpack/androidx/releases/room3

Autres versions ajoutées, dont le build et les tests passent avec `compileSdk` 37.0 : `sqlite-framework` 2.7.1, coroutines 1.11.0, lifecycle 2.11.1, `navigation-compose` 2.10.2, `exifinterface` 1.4.2.

### A-017 · Base v1 et profil (2026-11-28) · validé
- Une table `user_profile` à ligne unique (clé fixe). Schéma exporté et versionné dans `data/schemas/`.
- Les unités et l'apparence sont stockées sous le nom des valeurs d'énumération ; un test fige ces chaînes. Les renommer exige une migration.
- Une valeur inconnue ou une lecture en échec affiche une erreur avec « Réessayer ». Aucun profil par défaut ne remplace le profil illisible (iOS affichait un profil par défaut).
- La migration destructive ne doit jamais être activée.
- La date de création est conservée à la milliseconde. La photo est stockée dans la base.
- Les préférences sont dans la même table que le profil (comme sur iOS) : pas de DataStore.
- Nom : 40 caractères au maximum, comptés en points de code (iOS comptait les graphèmes : un emoji composé compte ici pour plusieurs).

### A-018 · Navigation sans barre d'onglets (2026-11-28) · validé
« Profil et réglages » est la seule section utilisable : c'est l'écran de départ, avec trois sous-écrans (Profil, Unités, Apparence) via Navigation Compose. La barre d'onglets apparaîtra avec la première autre section. Non repris d'iOS : l'accueil, la galerie du design system, le bloc « À propos » et le réglage du retour haptique (aucun retour haptique n'est encore émis).

### A-019 · Thème et couleur de la bière (2026-11-28) · validé
- `BrewOsTheme(darkTheme, beerColor)` : sans couleur de bière, accent ambre d'iOS (`#9A5B14` clair, `#E0A04A` sombre) ; avec une couleur, l'accent en dérive. Les couleurs Material You (fond d'écran) ne sont pas utilisées.
- La teinte vient de la table SRM vers RVB d'iOS (`BeerColorRenderer`). **Aucune source n'est citée pour cette table** : c'est un rendu visuel indicatif.
- Pour rester lisible, la teinte est assombrie (thème clair) ou éclaircie (thème sombre) jusqu'à un contraste d'au moins 4,5:1. Les bières très pâles ou très foncées s'écartent donc visiblement de leur rendu. Vérifié par test de SRM 0 à 45.
- **Aucun écran ne fournit encore de couleur de bière** : l'application affiche l'ambre. La variante dynamique se voit dans les tests et les aperçus Android Studio, et sera branchée avec les recettes.
- Chiffres tabulaires : le style `measurement` active `tnum`.
- Le choix Clair ou Sombre ne s'applique pas à la fenêtre de démarrage du système, qui suit le réglage de l'appareil.

### A-020 · Photo de profil (2026-11-28) · validé
Sélecteur de photos du système, sans permission. Image redressée selon l'EXIF, réduite à 512 px au plus, fond blanc, JPEG qualité 80. Le réencodage ne recopie pas les métadonnées d'origine (localisation comprise).

### A-021 · R8 sur toute l'application (2026-11-28) · validé · révise A-007
- **Constat :** avec les dépendances de la Phase 3, l'APK release plantait au démarrage (`IllegalAccessError`, classe de `kotlin.collections` devenue inaccessible). Build, tests locaux, tests instrumentés (sur l'APK debug) et lint étaient tous verts.
- **Décision :** suppression de `packageScope` ; R8 optimise toute l'application. L'APK release démarre alors sur API 37 et le parcours profil, unités et apparence fonctionne après arrêt forcé. Un build debug installé par-dessus relit les unités écrites par la version release.
- **Conséquence :** tout changement de dépendance doit être suivi d'un lancement de l'APK release (voir `COMMANDS.md`).

### A-022 · Sauvegarde Android : données locales exclues (2026-11-28) · validé
- **Décision :** la base Room et les fichiers locaux sont exclus de la sauvegarde automatique et du transfert d'appareil d'Android. La sauvegarde officielle de BrewOS sera un export et un import JSON explicites (Phase 9, pas encore construits : **d'ici là, aucune sauvegarde des données BrewOS n'existe**).
- Domaines exclus : `database`, `file` et `external`. La photo de profil est stockée dans la base (A-017) ; `file` et `external` couvrent de futurs fichiers. `data_extraction_rules.xml` vaut pour Android 12 et plus (cloud et transfert), `backup_rules.xml` pour les versions antérieures. `allowBackup` reste à `true` : un nouveau domaine de stockage doit être examiné.
- **Vérifié sur l'émulateur API 37** avec le transport local (`bmgr`), en mode cloud puis en mode transfert : après sauvegarde, effacement et restauration, `databases/` et `files/` reviennent vides, alors qu'un témoin placé dans `shared_prefs/` (non exclu) est restauré.
- **Non vérifié :** Android 11 et antérieurs (fichier contrôlé par un test local seulement), la sauvegarde Google réelle et un transfert entre deux appareils.

### Points ouverts après la Phase 3
- La sauvegarde Android est tranchée (A-022). Les fiches du catalogue et `CatalogStore` sont en Phase 4.
- **`LaunchScreen` :** conservé et réutilisé pour le chargement et l'erreur de chargement.

## Phase 4 : recettes, catalogue et recherche

L'utilisateur a validé le 2026-11-28 les entrées A-023 à A-027, **y compris le comportement du catalogue après un échec de synchronisation** : le catalogue courant est conservé, y compris un téléchargement précédent valide ; un nouveau catalogue n'est appliqué que s'il est valide, strictement plus récent et conserve tous les identifiants embarqués.

### A-023 · Recettes et base v2 (2026-11-28) · validé
- Schéma **v2** : tables `recipe`, `recipe_ingredient` (suppression en cascade) et `applied_seed`, ajoutées par `AutoMigration(1, 2)`. Le schéma v1 n'est pas modifié. La migration est testée sur appareil avec un profil écrit en v1.
- Yuzu Haze est insérée par `seedOnce` : insertion et mémorisation dans **la même transaction** (iOS les séparait, avec `UserDefaults`). Une recette supprimée n'est pas recréée ; une recette existante n'est pas écrasée.
- Valeurs de Yuzu Haze : celles de `CONTEXTE_PROJET.md` §2.3 et de la référence iOS. La dose de levure, les doses de yuzu, les acides alpha et la durée d'empâtage restent vides. Textes passés au vouvoiement, mentions de « phase 3 » retirées.
- Une valeur enregistrée inconnue (type, étape, unité, difficulté) provoque une erreur de lecture avec « Réessayer ». iOS la remplaçait par « additif », « grammes » ou « empâtage ».
- Les identifiants de lignes sont uniques dans toute la base ; un conflit annule l'écriture entière.
- Un favori ne change pas la date de modification (iOS la changeait). La date de dernière consultation d'iOS n'est pas reprise : aucun écran ne l'utilise.

### A-024 · Analyseur de recette (2026-11-28) · validé
- Règles portées d'iOS. Aucun calcul de densité, d'amertume, de couleur ni d'alcool. Températures et densités suivent les unités choisies.
- **Écart principal :** si une céréale (hors balles de riz) n'a pas de masse, la répartition est « non calculable » avec **toutes** les masses manquantes, et les règles de composition ne sont pas évaluées. iOS calculait les parts sur les seules lignes remplies.
- Une référence à une entrée d'un autre type (houblon pointant vers un malt) est signalée comme introuvable.
- **Règles empiriques, sans source, à confirmer :** malts spéciaux au-delà de 20 % ; risque de colmatage à partir de 25 % de blé ou d'avoine sans balles de riz. Les messages les disent « non normatives ».
- Les phrases d'explication brassicole des constats (enzymes des malts de base, colmatage, effet de la température au whirlpool) viennent d'iOS et **ne citent aucune source**.
- La répartition « par litre » utilise le volume conditionné, comme iOS.

### A-025 · Catalogue : cache et synchronisation facultative (2026-11-28) · validé
- `OfflineFirstCatalogRepository` (`:data`) et `CatalogStore` (`:app`). Le chargement ne fait **aucune requête**.
- Aucune adresse n'est fournie. La synchronisation n'a lieu que sur appui, avec une adresse `https` saisie par l'utilisateur. La permission `INTERNET` a été ajoutée pour elle seule.
- Interprétation retenue du « repli hors ligne strict » : un téléchargement n'est utilisé que s'il (1) passe la lecture et la validation strictes, (2) porte une version `AAAA-MM-JJ.N` **strictement plus récente**, (3) conserve **tous les identifiants** du catalogue embarqué. Sinon le catalogue embarqué est utilisé, et l'écran dit pourquoi si une copie existe. Un échec de synchronisation laisse le catalogue courant (embarqué, ou dernier téléchargement valide) ; « Revenir au catalogue de l'application » supprime la copie.
- Après une mise à jour de l'application, une copie devenue moins récente que l'embarqué est ignorée.
- Limites : 2 Mio, délais de 15 s, UTF-8 strict. Copie et adresse dans `files/catalog/`, exclues de la sauvegarde (A-022).
- **La validation ne prouve pas l'exactitude des valeurs**, ni l'authenticité du fichier (pas de signature). Un catalogue tiers peut déclarer n'importe quelle fiabilité : l'écran signale qu'il s'agit d'un téléchargement.

### A-026 · Navigation et saisie (2026-11-28) · validé · complète A-018
- Barre à trois onglets : Recettes (départ), Catalogue (recherche globale, catégories, styles, synchronisation), Réglages. La barre n'apparaît que sur ces trois écrans. Pas d'accueil.
- L'analyse a son propre écran, ouvert depuis le détail.
- **Saisie en unités de base** (L, °C, min, h, SG ; g, kg, mL, L), comme la limite ADR-021 d'iOS ; l'écran le dit.
- Les nombres préremplis gardent toutes leurs décimales (iOS arrondissait à 3). Un nombre entier attendu n'est pas arrondi en silence : il est refusé. Les bornes de saisie sont celles d'iOS ; ce sont des garde-fous de frappe.
- Un acide alpha saisi est effacé si l'on change d'entrée du catalogue.
- Le brouillon survit à la rotation, **pas à la fermeture du processus par le système**.
- Couleur d'accent : toujours ambre. Les recettes n'ont pas de couleur calculée, et la couleur d'un style de référence ne serait pas celle de la bière (révise la dernière phrase d'A-019 sur le branchement avec les recettes).

### A-027 · Fiches et mentions de fiabilité (2026-11-28) · validé
- Fiches, styles BJCP et libellés sont dans `:app` ; la recherche globale est dans `:domain` et reçoit les libellés français. Plages mises en forme par `QuantityFormatter` ; une borne reste « ≥ » ou « ≤ ».
- Chaque écran du catalogue et chaque fiche affichent « Valeurs indicatives à recouper avec les fiches techniques », avec la limite de relevé (extraits de recherche web, copies de revendeurs) pour le catalogue embarqué. La provenance est écrite en toutes lettres.
- Aucune valeur du catalogue n'a été recontrôlée en ligne pendant la Phase 4 ; `catalog.json` est inchangé.

## Brassage complet (après la Phase 4)

L'utilisateur a demandé le 2026-11-28 d'enchaîner en TDD sur l'ensemble des fonctions de brassage, avec des sources et API existantes quand elles existent. Les entrées A-028 à A-035 décrivent les choix faits pendant ce travail.

L'utilisateur a validé le 2026-11-28 **l'intégralité des entrées A-028 à A-035**, dont : l'IBU rapporté au volume conditionné, le facteur d'alcool 131,25, la distinction claire des sources et des niveaux de fiabilité, la provenance exigée par ingrédient (acide alpha compris), le taux de majoration de la levure au-delà de 1.060 saisi avec sa source, le stockage en documents JSON en base v3, et la restauration qui remplace les données en conservant le profil actuel s'il est absent de la sauvegarde. Cette validation porte sur les choix ; elle ne change ni le niveau de fiabilité des formules (tableau d'A-029) ni la liste de ce qui n'est pas vérifié (`COMMANDS.md`).

### A-028 · Provenance des valeurs de calcul (2026-11-28) · validé
- `SourcedValue` et `SourcedRange` (`:core`) : une valeur sans source, ou à titre de source vide, compte comme **manquante** (clé `….source`).
- Les valeurs de lot (extrait sur sec, humidité, couleur, atténuation, **acide alpha compris**) se saisissent sur la ligne d'ingrédient avec une source par ligne. Les recettes existantes, dont Yuzu Haze, n'ont pas de source : leurs calculs sont non calculables tant qu'elle n'est pas saisie.
- Une plage du catalogue n'est utilisée que pour l'atténuation et le dosage de levure, avec ses **deux** bornes, et donne une plage. Extrait, couleur et acide alpha ne viennent jamais du catalogue.
- BrewOS ne vérifie pas que la source citée est exacte.

### A-029 · Formules et sources (2026-11-28) · validé
Pages consultées le 2026-11-28 ; les références sont aussi dans `BrewingReferences` et affichées dans « Comment c'est calculé ».

| Calcul | Formule retenue | Source | Référence de test indépendante | Solidité |
| --- | --- | --- | --- | --- |
| DI | masse × extrait sur sec × (1 − humidité) × 46 ppg × rendement ÷ volume | Palmer, How to Brew, ch. 18 | saccharose 1,046 ; exemple 81,7 % → ≈ 37 ppg | bibliographique ; la correction d'humidité est une définition de BrewOS |
| DF | points × (1 − atténuation) | définition de l'atténuation apparente | calcul manuel | théorique |
| ABV | (DI − DF) × 131,25 | Brewer's Friend | 5,64 % pour 1,055 / 1,012 | indicative ; 131,25 retenu contre 131 |
| IBU | Tinseth | page d'origine, copie d'archive | **tableau publié par Tinseth** | bibliographique |
| Whirlpool | × 2,39·10¹¹ × e^(−9773/T), plafonné à 1 | blog Alchemy Overlord | 0,1956 à 78 °C | **indicative** : 49 % à 90 °C, alors qu'une page secondaire cite environ 43 % ; publication de Malowicki non lue |
| Couleur | Morey | BeerSmith | 10 MCU → 7,24 SRM | indicative ; article de Morey non lu |
| Carbonatation forcée | polynôme PSI, °F | Brew Your Own | exemple 2,3 vol. à 46 °F → 13 PSI ; 0,60 et 0,75 bar de la passation | indicative ; origine du polynôme non citée |
| CO₂ résiduel | 3,0378 − 0,050062 T + 0,00026555 T², **T en °F** | Beer & Brewing ; unité d'après Brew Your Own | 0,86 vol. à 68 °F | indicative ; l'exemple de la page Beer & Brewing applique la formule en °C et est faux |
| Sucre de resucrage | saccharose : 342,297 ÷ (4 × 22,414) g/L par volume | stœchiométrie | la même méthode redonne 4,01 g/L de glucose (Brew Your Own) | ne déduit pas la croissance de la levure |
| Sels | masses molaires | CIAAW (valeurs abrégées) | fractions massiques de la passation | solide |

- **Tinseth, volume :** le volume « de bière finie » est pris égal au **volume conditionné**, selon le texte de la source. Beaucoup de logiciels prennent le volume en fermenteur : le résultat y est plus faible (environ 10 % pour 18 L contre 20 L).
- **Densité d'ébullition :** moyenne du début et de la fin, par conservation de l'extrait ; elle exige donc le bilan des volumes.
- **IBU :** dry hop et ajouts à froid listés « non comptés ». Un houblonnage à l'empâtage ou au premier moût rend le total non calculable.
- **Levure :** au-delà de 1.060, la majoration doit être saisie avec sa source. Les facteurs de l'ancienne app (×1,25 et ×1,5) ne sont pas repris.
- **pH :** `PhEstimator` répond toujours non calculable.

### A-030 · Matériel, volumes et mise à l'échelle (2026-11-28) · validé
- Plusieurs profils possibles ; **aucune valeur par défaut**. La recette désigne celui qui sert au calcul.
- Bilan à rebours depuis le fermenteur. L'absorption des houblons n'est exigée qu'avec des houblons en cuve. La dilatation de l'eau avant ébullition et le volume du grain ne sont pas modélisés.
- Les alertes de capacité n'existent que si le volume utilisable est renseigné et sourcé. En BIAB, c'est l'eau totale qui est comparée à la cuve.
- La technique ne change **que** cette alerte : elle n'adapte pas encore les étapes ni les volumes.
- La mise à l'échelle crée une copie. L'interface ne change que le volume ; le changement de rendement existe dans le calculateur, pas à l'écran.

### A-031 · Brassage, suivi et recalibrage (2026-11-28) · validé
- Un brassin garde une copie de la recette et du matériel. Les valeurs prévues ne remplissent jamais une mesure.
- Minuteurs calculés depuis l'heure de départ : justes après arrière-plan ou fermeture. **Aucune alarme ni notification.** Un changement manuel de l'horloge les fausse.
- Les étapes avancent d'une à la fois, sur confirmation, sans retour. BrewOS ne juge pas si la fermentation est terminée.
- Recalibrage proposé pour l'évaporation et le rendement, d'après les dernières mesures d'un seul brassin, appliqué après confirmation, avec une source qui nomme le brassin.
- Pas de courbe de fermentation.

### A-032 · Eau : Hub'Eau et sels (2026-11-28) · validé
- API ouverte « Qualité de l'eau potable » (France), sans clé. Seuls la recherche et le réseau choisi sont envoyés, sur appui.
- Recherche par nom ou **code INSEE**, limitée à l'année en cours puis à la précédente. **Constat sur le service réel :** sans `annee`, `communes_udi` dépasse le délai ou répond 502. Les tests simulés ne le détectaient pas.
- HTTP 206 est un succès (liste paginée).
- **`resultat_numerique` n'est pas lu** : il vaut 0 pour un résultat « <5 ».
- Pour chaque paramètre, seul le dernier résultat publié compte. Un seuil ou une unité inattendue laisse la valeur absente ; aucun résultat plus ancien ne le remplace. Les bicarbonates ne sont pas déduits du TAC.
- Les valeurs d'une même eau peuvent donc avoir des dates différentes, et un seul prélèvement ne représente pas la variation d'un réseau. Chaque valeur garde son prélèvement, sa date et la date de consultation.
- Une requête en échec fait échouer tout l'import : pas de profil partiel silencieux.
- Six sels, chacun dans une forme chimique précise. Un ion inconnu au départ reste inconnu après ajout.

### A-033 · Ingrédients et catalogue : sources externes (2026-11-28) · validé
- Aucune API ouverte et fiable d'ingrédients n'a été recherchée de façon approfondie ni intégrée pendant ce travail ; la passation n'en avait vérifié aucune. La source externe configurable reste le catalogue téléchargé depuis une adresse `https` saisie (A-025). Aucune valeur de catalogue n'a été ajoutée.

### A-034 · Base v3 et documents de brassage (2026-11-28) · validé
- v3 (`AutoMigration(2, 3)`) : cinq colonnes facultatives sur `recipe_ingredient` et table `brew_document`.
- Matériel, eaux, réglages de calcul et brassins sont stockés en **documents JSON** numérotés (`format` 1), avec les mêmes structures que la sauvegarde. Compromis : moins de tables, mais aucune requête SQL sur leur contenu. Un changement de forme exige un nouveau numéro et un lecteur de l'ancien.
- Un document illisible bloque la lecture des données de brassage avec « Réessayer » : rien n'est ignoré en silence.
- Les réglages de calcul d'une recette supprimée restent stockés.

### A-035 · Sauvegarde JSON et interface (2026-11-28) · validé · complète A-022 et A-026
- Format `brewos-backup` version 1, lecture stricte (clés inconnues, sections manquantes, doublons et versions plus récentes refusés). Contenu : profil et photo, recettes, matériel, eaux, réglages, brassins, mémoire des recettes préchargées. Pas le catalogue ni son adresse. **Non chiffré.**
- La restauration **remplace** tout, en une transaction, après confirmation. Pas de fusion. Une sauvegarde sans profil conserve le profil actuel.
- Quatre onglets : Recettes, Brassage, Catalogue, Réglages.
- Les nouveaux écrans ont leurs textes français dans le code Kotlin, non dans `strings.xml` : **écart** avec la convention des écrans précédents, à reprendre si une traduction est envisagée.
- Saisie en unités de base ; les résultats suivent les préférences, mais les écrans de brassin affichent les mesures en unités de base.

## Icône et démarrage

### A-036 · Icône adaptative et écran de démarrage (2026-11-28) · validé
- Icône : chope de bière ambrée à anse cuivrée sur fond brun cuivré, en vecteurs, avec une couche monochrome dédiée pour les icônes à thème.
- `androidx.core:core-splashscreen` 1.2.0. L'écran de démarrage reste affiché pendant le chargement du profil, qui contient l'apparence choisie ; il se ferme aussi si ce chargement échoue, pour laisser accès à « Réessayer ».
- Fond de démarrage identique en clair et en sombre.
- Les dix anciennes icônes `ic_launcher*.webp` des dossiers `mipmap-*dpi` sont supprimées avec l'accord de l'utilisateur : avec `minSdk` 26, l'icône adaptative de `mipmap-anydpi-v26` les remplace.
- Validé par l'utilisateur le 2026-11-28.

## Configuration au premier lancement

La demande de l'utilisateur fixe le périmètre : accueil local, nom et brasserie, photo facultative, unités, recherche d'eau Hub'Eau facultative, premier matériel, le tout passable puis modifiable dans les réglages, sans authentification externe. Les choix ci-dessous ont été faits pendant le travail.

L'utilisateur a validé A-037 et A-038 le 2026-11-28. La liste de ce qui n'est pas vérifié (`COMMANDS.md`) reste inchangée.

### A-037 · Assistant de premier lancement (2026-11-28) · validé
- **Étapes :** accueil, puis profil, unités, eau, matériel (quatre étapes numérotées) et récapitulatif. L'accueil permet de tout passer ; chaque étape se passe séparément. « Passer cette étape » abandonne ce qui a été saisi sur cette étape seulement.
- **Quand :** uniquement pour un profil créé par cette version (`setupPending`). Un profil existant, mis à niveau depuis le schéma 3, ne voit pas l'assistant. Une fois terminé ou passé, il ne réapparaît pas, et aucun écran ne permet de le relancer.
- **Écriture :** rien n'est enregistré avant « Terminer ». L'eau et le matériel sont écrits d'abord, le profil en dernier : tant qu'il ne l'est pas, l'assistant reste ouvert. Si l'utilisateur abandonne après un échec, ce que la tentative avait écrit est supprimé.
- **Limite :** l'eau, le matériel et le profil ne sont pas écrits dans une même transaction. Le brouillon survit à la rotation, **pas à la fermeture du processus** (comme A-026). Si le processus est fermé entre ces écritures, une eau ou un matériel peut rester alors que l'assistant revient.
- **Nom :** laissé vide, le profil garde « Brasseur ». Le nom de brasserie est facultatif, 60 points de code au maximum (**limite choisie, sans référence**).
- **Matériel :** tous les champs vides ne créent aucun matériel. Sinon le nom est obligatoire ; aucune valeur par défaut (A-030). L'assistant ne rattache ni le matériel ni l'eau à une recette.
- **Eau :** seule la recherche Hub'Eau (A-032) est proposée ; la saisie manuelle et la copie depuis le catalogue restent dans « Eaux ».
- **Réglages :** nouvelle section « Brasserie » avec les écrans existants « Matériel » et « Eaux », aussi accessibles depuis l'onglet Brassage. Le nom de brasserie se modifie dans l'écran Profil et s'affiche sous le nom dans les réglages. L'apparence n'est pas dans l'assistant.
- Les textes de l'assistant sont dans `strings.xml` ; les champs repris du matériel et de la recherche d'eau gardent leurs textes en Kotlin (écart d'A-035).

### A-038 · Base v4 et sauvegarde version 2 (2026-11-28) · validé · complète A-017 et A-035
- Schéma **v4** (`AutoMigration(3, 4)`) : `brewery_name` (défaut vide) et `setup_pending` (défaut 0, pour les profils existants) dans `user_profile`.
- Sauvegarde `brewos-backup` **version 2** : ajoute `breweryName` au profil. La version 1 reste lue ; chaque version a une forme exacte. Une version antérieure de l'application refuse un fichier version 2.
- `setupPending` n'est pas sauvegardé : un profil restauré ne redemande pas la configuration.

## Eau censurée et données ouvertes

La demande de l'utilisateur fixe le périmètre : résultats Hub'Eau sous le seuil, conservation des dates, des réseaux, des communes et de la provenance, aucune valeur devinée ; enrichissement du catalogue par des données ouvertes avec source, date de collecte et plages indicatives, sans valeur de lot inventée. Les choix ci-dessous ont été faits pendant le travail.

L'utilisateur a validé le 2026-11-28 les entrées A-039 et A-040, **y compris** : les lectures contradictoires (comme le pH de Rennes) laissées sans choix et toutes deux visibles ; le rapprochement du « Magnum » d'Allemagne avec Hallertauer Magnum, en gardant « Magnum (USA) » ; l'exclusion des 24 houblons « douteuses ou renommages ».

### A-039 · Résultats Hub'Eau conservés tels que publiés (2026-11-28) · validé · complète A-032, A-034 et A-038
- **Constat sur le service réel (2026-11-28) :** un résultat sous le seuil est publié « <0,50 », « <1 » ou « <12,2 » avec `resultat_numerique` à 0 ; « N.M. » avec une valeur numérique nulle. `resultat_numerique` n'est toujours pas lu.
- Chaque profil importé garde, pour la dernière date de chaque paramètre : texte publié, code d'unité, date et heure, code du prélèvement et lieu d'analyse (`T` terrain, `L` laboratoire, d'après la documentation de l'API). La lecture (mesure, sous le seuil, au-dessus du seuil, inexploitable) en est **déduite**, jamais enregistrée.
- Un seuil ne devient **ni zéro, ni le seuil, ni la moitié du seuil** : la concentration reste absente, et l'écran dit pourquoi. Elle est donc inconnue pour les calculs.
- **Choix nouveau :** plusieurs résultats différents à la même date et heure laissent la valeur absente, et tous sont conservés. Cas réel : Rennes publie pour un même prélèvement un pH de terrain (8,0) et un pH de laboratoire (8,3). Auparavant, l'ordre de la réponse décidait. Aucune préférence entre terrain et laboratoire n'est appliquée.
- Le profil garde aussi l'unité de distribution, la commune (INSEE), le secteur, l'année de la liste, la date de début d'alimentation (`debut_alim`) et le jour de consultation. Les paramètres sans aucun résultat publié sont nommés. Bicarbonates et TAC ne sont jamais déduits l'un de l'autre.
- Seuls les résultats de la dernière date sont gardés : pas d'historique.
- Une eau importée avant cette version n'a pas ces informations ; elles ne sont pas reconstituées. Il faut refaire l'import.
- **Formats :** un document d'eau avec import est en `format` 2 ; les autres documents restent en format 1, inchangés. Sauvegarde `brewos-backup` **version 3** ; les versions 1 et 2 restent lues. Le schéma Room reste en v4. Une version antérieure de l'application refuse un fichier version 3 et ne peut pas lire un document en format 2.

### A-040 · Houblons de listehoublon.fr (2026-11-28) · validé · complète A-014, A-025 et A-027, révise A-033
- **Source :** jeu « Variétés de houblon » de listehoublon.fr, publié aussi sur [data.gouv.fr](https://www.data.gouv.fr/datasets/varietes-de-houblon-composition-chimique-aromes-et-culture-listehoublon-fr) par l'organisation HOPSTOCK. Journal : <https://listehoublon.fr/donnees/>.
- **Licence : CC BY 4.0** (<https://creativecommons.org/licenses/by/4.0/deed.fr>), réutilisation commerciale comprise, avec la mention « listehoublon.fr ». Attribution, lien vers la licence et indication de la modification sont dans la source de **chaque** entrée ; l'avertissement du catalogue cite aussi la source et la licence. La licence couvre ces données, non le reste du projet.
- **Collecte :** 2026-11-28. Données datées par la source du 2026-11-19. SHA-256 du fichier lu : `05d9222461d29143add6c30e67c0effd098295574ac86e2d0f1220cb9beaae3d`. Le fichier brut n'est pas versionné.
- **Fichier séparé** `assets/catalog/open-hops-listehoublon.json`, produit par `tools/import_listehoublon.py` et contrôlé par empreinte. `catalog.json` reste identique à la référence iOS. `SupplementedCatalogRepository` ajoute ce complément au catalogue utilisé, embarqué ou téléchargé. Sur un identifiant commun, le catalogue de base l'emporte ; la version affichée reste la sienne.
- **Repris :** nom, pays, acides alpha et bêta, cohumulone, huiles totales, texte des descripteurs d'arôme (non découpé), statut de référence et avertissement éventuel. **Non repris :** année, usage, composition des huiles, familles d'arômes, styles, substituts, culture, protection, disponibilité, fiches PDF.
- **319 variétés sur 356.** Écartées : 24 « douteuses ou renommages » ; 10 sans aucune des quatre valeurs ; 3 déjà au catalogue d'après des documents de fabricants (Citra, Mosaic, et « Magnum » d'Allemagne, rapproché de Hallertauer Magnum — **rapprochement fait par BrewOS**). « Magnum (USA) » est gardé. Les variétés sans statut renseigné sont gardées, avec la mention.
- **Fiabilité : « Indicatif », non vérifié.** La source dit reprendre des fiches d'obtenteurs et de négociants ; BrewOS **n'a recontrôlé aucune valeur** auprès d'eux. Contrôle fait : les 2 552 bornes des quatre champs repris (min et max, absences comprises) concordent avec le fichier lu.
- Une valeur non publiée reste absente. Deux bornes égales sont gardées telles quelles. Aucune valeur de lot : l'acide alpha d'une recette reste saisi avec sa source (A-028) ; la plage n'est qu'un repère, nommé « Plage indicative du catalogue » et non « du fabricant » (même règle dans l'analyse).
- **Écarts constatés, non corrigés** (alpha, %) : Citra 10-15 ici contre 11-13 au catalogue ; Magnum 12-14 contre 11-16 pour Hallertauer Magnum. Mosaic concorde sur l'alpha (11,5-13,5). Les entrées du catalogue existant ne changent pas.
- **Format :** `collectedOn` (facultatif) est ajouté aux sources de catalogue, avec `DataSource.collectedOn`. Une date de collecte n'est pas une date de vérification. Ajout de BrewOS au format iOS, `schemaVersion` inchangé : une version antérieure refuserait un fichier qui l'emploie. Une eau copiée depuis le catalogue garde cette date dans sa référence.
- **Interface :** listes de 25 choix ou plus (houblons) dans une fenêtre avec recherche ; ingrédients du catalogue triés par ordre alphabétique.

#### Autres sources examinées le 2026-11-28 (examen limité, aucune intégrée)

| Source | Constat | Décision |
| --- | --- | --- |
| data.gouv.fr, recherches « malt », « levure », « houblon », « brassage », « biere » (12 premiers résultats de chacune) | Aucun jeu de caractéristiques de malts ou de levures vu. Pour le houblon : listehoublon et un indice de prix (Brewstock) | Prix hors périmètre |
| [beerproto/dataset](https://github.com/beerproto/dataset) | MIT ; fichiers de malts, sucres et levures. Dans les extraits lus : ni URL source ni date de collecte par ligne, descriptions de style commercial, valeurs de floculation et d'atténuation recodées en nombres | Écartée : provenance non traçable. La licence du dépôt ne prouve pas les droits sur les contenus |
| [hoparoma.com](https://hoparoma.com/terms.html) | Les conditions interdisent la collecte automatisée et la constitution de jeux de données | Écartée |
| [sboulema/BrewDB](https://github.com/sboulema/BrewDB) | CC BY-SA 4.0 d'après un résumé de recherche web ; dépôt **non ouvert** | Non évaluée |
| [andybarilla/openbeerdata](https://github.com/andybarilla/openbeerdata) | ODbL d'après un résumé de recherche web ; dépôt **non ouvert** | Non évaluée |

**Malts et levures : aucun ajout.** Les catalogues de malts et de levures ne changent pas.

#### Hub'Eau : licence
La page de l'API ne nomme pas de licence. Le jeu « Résultats du contrôle sanitaire de l'eau distribuée commune par commune » est publié sur data.gouv.fr sous **Licence Ouverte 2.0** (`lov2`, lu par l'API de data.gouv.fr le 2026-11-28). Qu'il s'agisse du même jeu que celui servi par Hub'Eau vient de la page de l'API, d'après un résumé automatique de cette page.
