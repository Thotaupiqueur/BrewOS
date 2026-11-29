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

## Interface, progression, levure et fichiers (P1 à P7)

Le 2026-11-28, l'utilisateur a validé le plan en sept phases (P1 à P7, en TDD), les badges calculés à partir de l'état enregistré avec une date d'obtention mémorisée, l'import de recettes en copie en cas de conflit, les nouveaux textes dans `strings.xml` avec migration progressive des écrans modifiés, et demandé d'enchaîner les phases sans validation intermédiaire. Les entrées A-041 à A-047 décrivent les choix faits pendant ce travail.

L'utilisateur a validé le 2026-11-28 **les entrées A-041 à A-047**, y compris : les badges recalculés à partir des données enregistrées localement, aussi après un import (la progression n'est pas échangée) ; la rigueur de la P4 et de la P7, sans constante non vérifiée ni valeur de lot inventée. Pour open-brewing-data (ODbL), il autorise **uniquement des entrées de référence soigneusement recoupées**, marquées indicatives, avec source, licence et date de collecte complètes.

### A-041 · Thème et badges de fiabilité (P1, 2026-11-28) · validé · complète A-019 et A-027
- **Thème :** neutres légèrement chauds (crème en clair, brun très sombre en sombre), bornés par le contraste de l'ambre de référence (9A5B14 et E0A04A inchangés). Coins arrondis : 10 dp pour les champs et boutons, 16 dp pour les cartes, 24 dp pour les feuilles. Titres en demi-gras. Le test de contraste existant (toutes les couleurs de bière, deux thèmes) couvre les nouveaux neutres.
- **Cartes :** `SectionCard` regroupe un contenu sur un fond un peu détaché. Utilisée sur les écrans modifiés : fiche du catalogue, détail de recette, cartes d'estimation. Les autres écrans migreront quand ils seront touchés.
- **Badges :** `ReliabilityBadge` (logique testée sur la JVM) donne un mot court (« Fabricant », « Bibliographie », « Votre saisie », « Indicatif ») et une phrase complète, lue par TalkBack et écrite en entier sur la fiche. Couleurs fixes, indépendantes de la bière : vert pour un document vérifié, neutre pour une saisie, orange pour une prudence. **Un document fabricant ou bibliographique sans date de vérification est affiché en prudence** (orange), avec « jamais vérifiées ». Une valeur indicative ou saisie n'affiche jamais de date.
- **Mention du catalogue :** le long avertissement n'est plus répété sur chaque écran. L'accueil du catalogue et chaque fiche ont un volet « Fiabilité des valeurs » replié : une phrase visible (« À recouper avec la fiche technique ou l'étiquette du lot avant un brassin. ») et le texte complet en un appui. La liste d'une catégorie ne montre plus que le badge de chaque ligne. Les raisons de refus d'un catalogue téléchargé restent affichées en clair.
- **Retirés :** `ProvenanceLabel` et `provenanceText`, remplacés par les badges ; leur test est repris sur les badges.

### A-042 · Indicateur « verre qui se remplit » et micro-animations (P2, 2026-11-28) · validé
- **Indicateur :** `BeerFillIndicator` (Canvas) : verre à pinte, liquide ambré qui monte, tête de mousse festonnée, bulles qui remontent. Cycle de 2,6 s : remplissage puis repos plein. Les images sont calculées par `BeerFill.frame` (sans Compose), testé : niveau croissant pendant le remplissage, liquide et mousse dans le verre, bulles sous la surface, boucle sans saut.
- **Aucune progression n'est prétendue :** l'indicateur dit qu'une attente est en cours, jamais combien il reste. TalkBack l'annonce comme progression indéterminée, avec un texte (« Chargement », « Téléchargement en cours »…).
- **Animations réduites :** si l'échelle de durée des animations d'Android vaut 0, le verre est fixe et plein, sans bulles. Les autres animations (finies) suivent l'échelle système, que Compose applique lui-même.
- **Utilisé pour :** chargements d'écran (`LoadingContent`), écran de lancement, synchronisation du catalogue (remplace la barre), restauration d'une sauvegarde, import de la photo. Les calculs de BrewOS sont instantanés : aucun indicateur n'y est ajouté pour simuler une attente. L'écran de démarrage système (A-036) n'est pas modifié.
- **Micro-animations :** transitions de navigation (fondu de 220 ms et léger glissement) ; cartes qui s'agrandissent en douceur (volets, « Comment c'est calculé ») ; étape de brassin terminée : la carte passe au vert et « ✓ Fait » apparaît (mots et couleur). Le déblocage d'un badge sera animé en P6.

### A-043 · Éditeur de recette en onglets (P3, 2026-11-28) · validé · complète A-026
- **Cinq onglets** dans l'ordre du brassage : Général (nom, résumé, style, difficulté, volumes et durée) ; Malts (malts et céréales, empâtage) ; Houblons (houblons et autres ingrédients, ébullition) ; Levure (levure, températures de fermentation) ; Eau et cibles (densités visées, notes). Chaque champ et chaque type d'ingrédient appartient à un seul onglet (`EditorSection`, testé).
- **Interface seulement :** le modèle de recette, la validation et l'enregistrement ne changent pas. La recette ne contient pas d'eau : l'onglet le dit et renvoie à « Calculs et brassage », où l'eau est déjà choisie (A-030, A-032).
- Un ingrédient ajouté depuis un onglet commence avec le type de cet onglet (malt, houblon ou levure) ; il reste modifiable. Depuis « Houblons », un « autre ingrédient » s'obtient en changeant le type.
- **Erreurs cachées :** un onglet qui contient des erreurs porte leur nombre (pastille, et « Houblons, 1 erreur(s) » pour TalkBack). « Enregistrer » reste désactivé tant qu'une erreur existe, comme avant.
- L'onglet et la position de défilement de chaque onglet sont conservés après la modification d'un ingrédient et à la rotation (pas à la fermeture du processus, comme A-026).
- La saisie détaillée de la levure (forme, cellules, starter) vient en P4.

### A-044 · Levure détaillée, base v5 et sauvegarde version 4 (P4, 2026-11-28) · validé · complète A-028, A-029 et A-038
- **Saisie** (onglet Levure, puis la ligne de levure) : forme (sèche ; liquide, en vrac ou récoltée ; sachet ou fiole ; starter), nombre de paquets, cellules par paquet selon l'étiquette (milliards), date de fabrication (jj/mm/aaaa ou AAAA-MM-JJ, pas dans le futur), et pour un starter son volume et la densité de son moût. Tout est facultatif, **aucune valeur par défaut**. La quantité d'une levure peut aussi être en mL.
- Les cellules par paquet sont une valeur de lot : elles exigent la source de la ligne (A-028), comme l'acide alpha. Changer d'entrée du catalogue efface cellules et date de fabrication, pas la forme ni le nombre de paquets. Quitter « Starter » efface les valeurs du starter.
- **Calculé :** cellules annoncées = paquets × cellules par paquet ; taux d'ensemencement = cellules (millions) ÷ (volume en fermenteur (mL) × densité initiale estimée (°P, approximation ASBC de `Gravity`)). Ce sont des **définitions**, sans constante empirique. Références de test calculées à la main : 120 milliards dans 20 L à 12 °P → 0,5 ; 1.048 = 11,91 °P → 0,8396 pour 200 milliards. Le taux est une carte de « Calculs et brassage » ; il nomme toutes les valeurs manquantes, en amont comprises.
- **Non calculé, toujours :** perte de viabilité avec l'âge, croissance en starter, taux cible recommandé. Aucune de ces relations n'a de source vérifiée par BrewOS ; les modèles connus (calculateurs en ligne, livres) n'ont pas été lus ni testés. L'écran l'écrit en toutes lettres et montre seulement l'âge en jours depuis la fabrication. La plage de température du catalogue est affichée comme repère, nommée « du fabricant » ou « indicative du catalogue » (A-040).
- **Base v5** (`AutoMigration(4, 5)`) : six colonnes facultatives sur `recipe_ingredient` (`yeast_form`, `package_count`, `cells_per_package_billions`, `manufactured_on` en date ISO, `starter_volume_liters`, `starter_gravity`). Migration testée sur appareil : une ligne de levure v4 garde ses valeurs, les nouvelles restent vides.
- **Sauvegarde version 4** : ces champs dans chaque ligne d'ingrédient (recettes et copies de recette des brassins). Les versions 1 à 3 restent lues ; un fichier version 3 qui contient des détails de levure est refusé.
- **Écart assumé avec A-034 :** les documents de brassin (copie de la recette) gardent leurs numéros de format 1 et 2 alors que leurs lignes d'ingrédient peuvent porter les nouveaux champs. Le nouveau lecteur lit les anciens documents (champs absents = vides). Une version antérieure de l'application ne lirait pas un document récent, mais elle ne peut de toute façon pas ouvrir une base v5 (Room refuse de revenir en arrière).
- Libellés des formes dans `Labels.kt` (A-010, testables) ; textes de l'écran dans `strings.xml` ; phrases de retour calculées en Kotlin et testées, comme le repère d'acide alpha.

### A-045 · Fichiers d'échange : recettes et modules (P5, 2026-11-28) · validé · complète A-035
- **Format `brewos-export` version 1**, distinct de la sauvegarde : `modules` (RECIPES, SESSIONS, EQUIPMENT, WATERS, PROFILE) et une section par module listé, **ni plus ni moins** (lecture stricte : clé inconnue, module sans section, section sans module, identifiant en double, version plus récente refusés). Il réutilise les documents de la sauvegarde : une ligne de recette a la même forme dans les deux fichiers. Non chiffré.
- **Import = ajout, jamais remplacement.** Validé par l'utilisateur : un élément dont l'identifiant existe déjà est ajouté **en copie** (nouvel identifiant ; « (importée) » pour une recette ou une eau, « (importé) » pour un matériel ; nouveaux identifiants de lignes pour une recette copiée). Une ligne d'ingrédient dont l'identifiant est déjà pris ailleurs reçoit aussi un nouvel identifiant. Une recette importée n'est jamais « préchargée » ; une copie perd son statut de favori.
- Le profil du fichier ne remplace le profil actuel que si l'utilisateur coche « Remplacer mon profil par celui du fichier » ; il ne redemande jamais la configuration de premier lancement.
- Tout est écrit en **une transaction** : un échec n'ajoute rien (testé sur appareil). Un fichier est d'abord lu et résumé (« 1 recette(s)… 1 élément(s) en copie »), puis ajouté sur confirmation.
- **Compatibilité :** une sauvegarde `brewos-backup` versions 1 à 4 s'importe aussi, comme un échange de tous les modules (ajout, pas restauration). La restauration complète reste dans « Sauvegarde et restauration ».
- **Non échangé :** les réglages de calcul des recettes (ils désignent le matériel et les eaux de l'appareil), le catalogue, la mémoire des recettes préchargées. Les badges s'ajouteront au module Profil en P6.
- **Accès :** Réglages › Données › « Échanger des fichiers » (modules à cocher, recettes à cocher ou toutes) ; fiche d'une recette › menu › « Exporter » (cette recette seule cochée). Sélecteur de fichiers Android (SAF), 20 Mio au plus en lecture comme la sauvegarde.

### A-046 · Progression, badges, matériel et eau par défaut (P6, 2026-11-28) · validé · complète A-030 et A-045
- **Règle validée (a) :** les badges sont calculés à partir des **données enregistrées** à l'instant présent (`Progression`, `:domain`, testé). Supprimer ce qui a valu un badge le retire. La **première date d'obtention** est mémorisée et réaffichée si le badge revient. Aucun journal d'événements.
- **Neuf badges** (règles de jeu, pas des valeurs de brassage) : 1 et 5 recettes à soi (les recettes préchargées ne comptent pas ; une recette importée compte), 1 et 5 brassins, 1 conditionnement saisi, 1 matériel, 1 eau importée de Hub'Eau, 10 relevés de fermentation, 10 mesures de brassin. **Niveau = 1 + nombre de badges détenus** ; intitulés : apprenti (1-2), amateur (3-4), confirmé (5-7), maître (8 et plus).
- **Pas de badge de sauvegarde :** exporter un fichier ne laisse aucune trace dans les données, et la règle (a) n'en invente pas.
- `ProgressRecorder` (`:app`) note la date dès que les données valent un badge, même si l'écran n'est pas ouvert (application lancée). Un badge obtenu le jour même apparaît avec un léger rebond (supprimé si les animations sont coupées).
- **Matériel et eau par défaut** (Réglages › Progression) : proposés **uniquement** pour une recette dont les réglages de calcul n'ont jamais été enregistrés, et seulement s'ils existent encore (`initialSettings`, testé). Le choix reste visible et modifiable sur l'écran de calcul ; aucune autre valeur n'est préremplie. L'assistant de premier lancement ne les règle pas automatiquement.
- **Stockage :** document `progress` (format 1, identifiant unique `brewer`) dans `brew_document` : pas de nouveau schéma Room. Un nom de badge inconnu rend les données illisibles, comme tout document (A-034).
- **Sauvegarde version 5 :** section `progress` (défauts et dates). Les versions 1 à 4 restent lues, sans progression. **Fichier d'échange :** la progression n'est pas échangée, même avec le module Profil — les badges se recalculent sur les données de l'appareil qui lit le fichier, et les défauts désignent son matériel. Écart avec la demande initiale (« profil et badges »), assumé.

### A-047 · Catalogue : sources ouvertes pour malts, levures et sels (P7, 2026-11-28) · validé · complète A-040
Recherche menée le 2026-11-28 (deux recherches web approfondies, lecture du dépôt retenu, recoupement d'une fiche). **Aucune valeur n'est ajoutée au catalogue dans cette phase.**

| Source | Constat | Décision |
| --- | --- | --- |
| [j-loewen/open-brewing-data](https://github.com/j-loewen/open-brewing-data) | Données sous **ODbL 1.0** (valeurs sous Database Contents License 1.0), mention « Contains data from open-brewing-data, available under the ODbL. ». Un fichier YAML par produit ; **chaque enregistrement cite ses sources** (`url`, `title`, `publisher`, `document_version`, `retrieved`) et porte `verified`. D'après la page : 559 fermentescibles (458 vérifiés), 561 levures et bactéries (519), 14 divers, 8 eaux. Les non vérifiés viennent de « common-beer-data ». **Premier commit le 2026-11-26**, dernière version 1.2.0 le 2026-11-27, commits signés en partie « claude » (saisie assistée par IA). | **Meilleur candidat, non intégré : à trancher par l'utilisateur** |
| [leebsmith/malt-database](https://github.com/leebsmith/malt-database) | Pages de malteurs collectées automatiquement ; aucune licence vue dans les résultats | Écartée (licence non établie) |
| [andybarilla/openbeerdata](https://github.com/andybarilla/openbeerdata) | ODbL d'après les résultats ; levures Wyeast et White Labs ; semble ancien | Non évaluée plus avant |
| [atlefren/beercalc](https://github.com/atlefren/beercalc/blob/master/data/yeast.sql), [w210_beer_demand](https://github.com/raybuhr/w210_beer_demand/blob/master/brewdb-data-retrieval/yeast-brewdb.csv) | Pas de licence visible ; copie de BreweryDB pour le second | Écartées |
| [Revue FAN et floculation (OSF)](https://osf.io/yctbg/overview) | CC0, mais protocole de revue, pas un catalogue de souches | Hors périmètre |

**Recoupement fait par BrewOS (un seul enregistrement) :** `weyermann/caramunich-type-3.yaml` comparé au PDF de Weyermann qu'il cite (texte extrait du PDF le 2026-11-28) : récolte 2026, couleur 140 à 160 EBC (53,2 à 60,8 °L), extrait sur sec ≥ 73 %, humidité ≤ 8 %, jusqu'à 10 %, valable après le 2026-09-03 — **tout concorde**. Un seul échantillon ne valide pas le jeu.

**Pourquoi rien n'est intégré :**
1. **Licence à accepter :** l'ODbL impose, pour une base dérivée diffusée (le fichier embarqué dans l'APK), de la proposer elle aussi sous ODbL et d'afficher l'attribution. C'est compatible avec un fichier séparé comme celui des houblons (A-040), mais c'est une obligation nouvelle de partage à l'identique, que l'utilisateur doit choisir.
2. **Maturité :** jeu de deux jours, sans historique de corrections ; une partie de la saisie est assistée par IA. Le drapeau `verified` est une déclaration du dépôt, pas une vérification de BrewOS.

**Proposition si l'utilisateur accepte l'ODbL :** fichier séparé `open-brewing-data.json`, produit par un script comme `tools/import_listehoublon.py` à partir d'une version figée et de son empreinte ; **enregistrements `verified: true` seulement** ; source de chaque entrée reprise (URL, éditeur, version du document, date de relevé) ; fiabilité « Indicatif » tant que BrewOS n'a pas recoupé un échantillon plus large (par exemple 20 fiches tirées au hasard) ; plages gardées telles quelles ; aucune valeur de lot. Les identifiants existants du catalogue l'emportent, comme pour les houblons.

**Sels :** aucun ajout au catalogue. Les six sels sont déjà modélisés dans `:core` avec les masses molaires CIAAW (A-029, A-032) ; une fiche commerciale de sel n'apporterait pas de donnée de calcul supplémentaire.

## Données ouvertes recoupées et personnalité visuelle

### A-048 · Entrées open-brewing-data recoupées (2026-11-28) · complète A-047
- **Autorisation de l'utilisateur :** seulement des entrées de référence soigneusement recoupées, marquées indicatives, avec source, licence et date de collecte complètes.
- **Fichier séparé** `assets/catalog/open-brewing-data.json`, ajouté au catalogue après celui des houblons (`SupplementedCatalogRepository` en chaîne). Le catalogue de base l'emporte sur un identifiant commun. Préfixe `obd` dans les identifiants.
- **Quatre entrées**, chacune comparée par BrewOS le 2026-11-28 au document du fabricant qu'elle cite : Weyermann CARAMUNICH Type 3 et Munich Malt Type 1 (spécifications PDF, récolte 2026, valables après le 2026-09-03, texte extrait du PDF) ; Fermentis SafAle S-04 et SafLager W-34/70 (pages produit). **Toutes les valeurs reprises concordent.** Fichiers lus au commit `6d2f76b` du dépôt.
- **Champs repris :** couleur, extrait sur sec, humidité, Kolbach (malts) ; atténuation apparente, température, dosage, sédimentation (levures). Non repris : protéines, viscosité, friabilité, tolérance à l'alcool, nombre de cellules viables (cfu/g, une autre grandeur que les cellules par paquet d'A-044). Le pouvoir diastasique n'est pas publié sur la fiche Munich : il reste absent.
- **Provenance de chaque entrée :** fiabilité « Indicatif » ; titre et URL du document du fabricant ; référence avec le dépôt, son commit, la licence **ODbL 1.0** et son lien, la mention « contient des données de open-brewing-data, disponibles sous ODbL », et « Adapté par BrewOS » ; `collectedOn` 2026-11-28 ; **aucune date de vérification** (recouper n'est pas une vérification de lot). La note de chaque entrée dit « recoupé par BrewOS le 2026-11-28 » et rappelle que l'étiquette du lot fait foi.
- **Obligation ODbL :** ce fichier est une base dérivée ; il reste un fichier JSON lisible séparé, sous ODbL. L'avertissement du catalogue le mentionne.
- Contrôle : `OpenBrewingDataTest` (valeurs lues dans les documents des fabricants, provenance complète, quatre entrées seulement) et lecture depuis les ressources de l'APK sur appareil.

### A-049 · Personnalité visuelle et sons (2026-11-28) · complète A-041, A-042 et A-046
- **Emblèmes dessinés (Canvas, sans image) :** une médaille crantée par badge avec son dessin propre (fiche, livre, cuve, deux cuves, bouteille, cuve d'empâtage, goutte, densimètre, thermomètre). Débloquée : couleur vive et encre sombre. Verrouillée : gris presque sans saturation et petit cadenas ; l'état est aussi écrit (« Obtenu le… », « 1 sur 5 ») et annoncé par TalkBack. Testé : glyphes distincts, saturation, lisibilité.
- **Carte de rang :** médaille étoilée dont le métal suit le niveau (cuivre 1-2, argent 3-4, or 5-7, ambre 8 et plus) avec le numéro, l'intitulé, et une **barre égale à la part des badges détenus** (jamais plus).
- **Moins de texte :** la règle générale est derrière « Règles » dans la barre du haut ; la règle d'un badge s'affiche en touchant sa médaille. Les badges sont en grille de deux.
- **Sons :** trois carillons courts **synthétisés sur l'appareil** (aucun fichier audio) : niveau gagné (arpège do-mi-sol-do, joué quand un nouveau badge est enregistré), étape de brassin confirmée, minuteur arrivé à zéro **pendant que l'écran du brassin est ouvert** (A-031 inchangé : pas d'alarme en arrière-plan). Volume crête à 30 %, attaque et fin douces (testé). Usage Android « sonification ».
- **Contrôles :** interrupteur « Sons » dans Réglages (activé par défaut). Aucun son en mode silencieux ou vibreur, en Ne pas déranger, ni si les animations sont supprimées (`SoundPolicy`, testé). Le choix est une préférence de l'appareil (préférences Android), **hors des sauvegardes BrewOS**.
- **Ailleurs :** petit cône de houblon décoratif devant chaque titre de section (ignoré par TalkBack) ; scène de brassage (cuve, vapeur, houblons, verre) pour la liste de recettes vide et l'accueil Brassage sans brassin. Ces illustrations n'affichent aucun chiffre et ne remplacent aucune donnée.

## Refonte visuelle, Phase 1 : accueil, navigation, profil, cartes de recette

Demande de l'utilisateur (`docs/prompt.md`, 2026-11-28) : interface moins textuelle et moins « réglages Android », accueil personnel, profil directement accessible, cartes et fiches de recette visuelles avec une représentation de la bière. Mise en œuvre **sans validation intermédiaire**, à la demande ; les entrées A-050 à A-053 ont été **validées** le 2026-11-28. Aucun changement de schéma Room, de format de sauvegarde ni de calcul.

### A-050 · Navigation en quatre onglets (2026-11-28) · validé · révise A-026 et A-035
- **Onglets :** Accueil (départ), Recettes, Brassage, Profil. L'icône de profil de l'accueil ouvre aussi l'onglet Profil.
- **Catalogue :** n'est plus un onglet. Il s'ouvre depuis la liste des recettes (icône de la barre du haut) et depuis un raccourci de l'accueil, avec un bouton retour. Raison : il sert surtout pendant la conception d'une recette.
- **Réglages :** secondaires, derrière l'icône d'engrenage du Profil. Ils ne gardent qu'Affichage (unités, apparence, sons) et Données (échange, sauvegarde). Le profil, la progression, le matériel et les eaux sont sur l'écran Profil ; matériel et eaux restent aussi dans l'onglet Brassage. Titre « Réglages » (au lieu de « Profil et réglages »).
- **Communauté :** pas d'onglet. Rien ne la justifie techniquement aujourd'hui (aucun compte, aucun serveur, A-017, A-022) ; c'est l'objet de la Phase 3, à étudier avant toute construction.
- Chaînes `tab_catalog`, `tab_settings`, `brewing_setup_section` et `recipe_ingredient_count`, devenues inutiles, retirées de `strings.xml`.

### A-051 · Valeurs clés d'une recette et origine affichée (2026-11-28) · validé
- `recipeVitals` (`:app`, testé) donne alcool, amertume, couleur et volume conditionné à partir de **`RecipeEstimator`**, le même que « Calculs et brassage », avec les réglages de la recette ou les défauts d'A-046. Aucune formule nouvelle.
- **Alcool :** l'estimation si elle est calculable ; sinon l'alcool **entre les densités visées** saisies (même formule × 131,25, A-029), marqué « visé ». Yuzu Haze affiche donc « 5,5 à 5,8 % · visé » (DI 1.055, DF 1.011 à 1.013).
- **Amertume et couleur :** estimations seulement, la recette n'ayant pas de cible pour elles. Sinon « — » et « à compléter » ; TalkBack lit « non calculé ».
- Chaque valeur porte son origine écrite (« estimé » ou « visé ») ; la carte rappelle qu'aucune n'est une mesure. Les valeurs sans source (A-028) ne sont pas utilisées : la couleur d'une recette sans valeurs de lot sourcées reste inconnue.
- Les estimations de toutes les recettes sont recalculées à l'affichage de la liste et de l'accueil (calculs instantanés, non mesurés sur une longue liste).

### A-052 · Le verre BrewOS (2026-11-28) · validé · complète A-019 et A-042
- `BeerGlass` (Canvas) : verre « nonic », liquide dégradé, tête de mousse, reflet. **La couleur du liquide vient uniquement de la couleur estimée (EBC, Morey)** rendue par `BeerColorRenderer` (table sans source, A-019 : rendu indicatif).
- **Sans couleur calculée :** verre vide à contour pointillé, jamais une couleur par défaut ni celle du style de référence (A-026). Un brassin en cours sans couleur montre un liquide gris hachuré, sans mousse.
- **Niveau de remplissage :** plein pour une recette dont la couleur est connue ; pour un brassin, part des étapes franchies (jour de brassage = premier tiers réparti entre ses étapes, fermentation = 1/3, conditionnement = 2/3, terminé = plein). Il ne représente ni un volume, ni un temps restant. Testé (`GlassGeometryTest`, `HomePresentationTest`).
- **Palette fixe** `BrewPalette` (malt torréfié, cuivre, mousse, houblon) pour les surfaces vedettes (en-tête d'accueil, de fiche, de profil), identique en clair et en sombre ; texte clair dessus. Ce n'est jamais une couleur de bière. L'accent du thème reste l'ambre (A-026). *Surfaces vedettes passées à l'ardoise par A-054.*
- Statique : aucune animation ajoutée (Phase 2). *Révisé par A-056 : remplissage animé et graduations d'étape.*

### A-053 · Accueil et profil (2026-11-28) · validé
- **Accueil :** salutation avec le nom et la brasserie ; accès au profil par l'avatar ; carte vedette du brassin le plus récemment modifié et non terminé (étape, « prochaine action » lue dans les données : premier minuteur en cours, première étape non faite, dernier relevé, conditionnement), ou à défaut la recette en préparation (la dernière modifiée) avec « Préparer le brassin » ; raccourcis Nouvelle recette, Brassins, Catalogue ; étagères « Récemment modifiées » et « Vos favoris » ; activité récente.
- **BrewOS ne décide pas à la place du brasseur :** « Étapes du jour terminées » invite à passer à la fermentation quand il le décide ; aucune fin de fermentation n'est déduite (A-031).
- **Activité :** reconstruite à partir des dates enregistrées (création ou modification de recette, brassin démarré, relevé, conditionnement, badge détenu avec sa première date). Aucun journal n'est ajouté. Une recette préchargée jamais modifiée n'y figure pas. Tout enregistrement d'une recette compte comme une modification : `RecipeStore.save` le date toujours (comportement existant).
- **Profil :** identité (photo, nom, brasserie, « Modifier le profil »), compteurs (recettes à soi, brassins, relevés : les mêmes que les badges), carte de rang ouvrant la Progression, badges obtenus, « Ma brasserie » (matériel, eaux).
- **Fiche de recette :** en-tête vedette (verre, style, valeurs clés), bouton principal « Calculs et brassage », carte d'analyse avec pastille d'état (la phrase dit aussi les nombres), ingrédients, puis « Fiche technique » repliée (général, procédé, objectifs).
- **Liste des recettes :** cartes avec verre, nom, style, mentions, et quatre valeurs clés ; le nombre d'ingrédients n'est plus affiché.
- **Brassage :** brassins en cours puis terminés, en cartes avec verre et prochaine action ; matériel et eaux en dessous.
- Textes nouveaux dans `strings.xml` ; ceux des écrans de brassage repris restent en Kotlin (écart d'A-035).

## Refonte visuelle, Phase 2 : direction éditoriale et gravure (2026-11-28)

Demande de l'utilisateur (`docs/prompt.md`, références dans `docs/Img/`) : identité moins « modèle Material », inspirée d'une étiquette gravée (Hopfest) et d'interfaces éditoriales à fort contraste, sans copier leurs codes e-commerce. Mise en œuvre **sans validation intermédiaire**, à la demande ; A-054 à A-056 ont été **validées** le 2026-11-28. Uniquement dans `:app` : aucun changement de `:core`, `:domain`, `:data`, de schéma Room, de format de sauvegarde ni de calcul.

### A-054 · Surfaces, typographie et motifs gravés (2026-11-28) · validé · révise A-052 (palette)
- **Surfaces vedettes en ardoise** (`BrewPalette.Cellar`, `CellarRaised`) au lieu du malt torréfié, avec cuivre et mousse pour le texte (contraste ≥ 4,5:1 testé, `BrewPaletteTest`). Composant commun `FeatureSurface` (accueil, fiche de recette ; profil sur la même palette).
- **Motifs au trait** (`ui/art/Engraving.kt`) : houblon, orge, filets doubles, rayons « soleil » en fond des surfaces vedettes, à faible contraste (< 3:1, testé). Décoratifs, ignorés par TalkBack ; ils ne représentent jamais une donnée.
- **Typographie :** titres `ExtraBold` resserrés, surtitres en petites capitales espacées (`overline`), chiffres clés tabulaires (`specFigure`). Le texte saisi par le brasseur (style, nom de brasserie) garde sa casse.
- **Moins de cartes :** `SectionCard` devient une section ouverte par un filet (effet sur tous les écrans qui l'utilisent) ; listes de recettes et de brassins séparées par des filets ; raccourcis de l'accueil et compteurs du profil en bandeau à filets ; activité en frise.
- **Filtres en pilules** (`PillFilterRow`) : pilule sombre pour le choix courant, mots simples pour les autres, état « sélectionné » exposé à TalkBack.

### A-055 · Plaque technique des valeurs clés (2026-11-28) · validé · complète A-051
- `VitalsRow` prend la forme d'une plaque d'étiquette (ALCOOL, AMERTUME, COULEUR entre filets). **Mêmes données et même origine affichée** qu'A-051 (« estimé », « visé », « — à compléter ») ; descriptions TalkBack inchangées.

### A-056 · Progression du brassin, animations et courbe de fermentation (2026-11-28) · validé · révise A-052 (« statique »)
- **Verre animé :** il se remplit jusqu'à sa valeur à l'affichage et suit ses changements (900 ms). **Graduations** gravées aux limites d'étape (1/3, 2/3), alignées sur le niveau du liquide (`GlassGeometry.markLevel`, testé). Le sens du remplissage ne change pas (A-052).
- **Rail d'étapes** (`BrewStageRail`) : quatre étapes nommées, progression = même part que le verre (`sessionFill`), jamais un temps restant ; accueil, liste des brassins, en-tête de l'écran de brassin. Le verre de l'écran de brassin n'a pas de couleur (cet écran n'en calcule pas) : liquide gris hachuré, comme prévu par A-052.
- **Courbe de fermentation** (`FermentationChart`, modèle `FermentationSeries` testé) : uniquement les relevés saisis, triés par date, sans lissage, interpolation ni extrapolation ; aucune fin de fermentation déduite (A-031). La densité initiale **mesurée** ouvre la courbe (point creux) ; la DF **prévue** au démarrage est une bande nommée « estimation, pas une mesure ». Rien n'est tracé sous deux points. Température en bandeau séparé (min., max.). Échelle avec marge de 10 % et étendue minimale (0,004 SG, 2 °C) pour ne pas grossir de petites variations. TalkBack lit la courbe en une phrase.
- **Mouvement réduit :** toutes les animations (verre, rail, courbe, pilules) sont immédiates quand l'échelle d'animation du système vaut 0 (`rememberAnimationsEnabled`, déjà utilisé par `BeerFillIndicator`). Aucun son ni vibration ajouté.

## Refonte visuelle, Phase 3 : composition d'affiche (2026-11-28)

Demande de l'utilisateur (`docs/prompt.md`) : refonte nettement visible de l'accueil, de la fiche de recette, de la liste et du profil. Plan écran par écran **validé** le 2026-11-28, avec la police. Uniquement dans `:app`.

### A-057 · Fondations : police, couleurs, éléments d'étiquette, barre d'onglets (2026-11-28) · validé · révise A-054
- **Police Barlow Condensed** (SIL OFL 1.1) pour les titres, les chiffres clés, les micro-libellés, les onglets et le bouton principal ; le texte courant garde la police système. Fichiers `res/font/barlow_condensed_*.ttf` (Medium, SemiBold, Bold, ExtraBold), non modifiés, repris de `github.com/google/fonts`, dossier `ofl/barlowcondensed`, le 2026-11-28. Licence distribuée dans l'APK : `assets/licenses/barlow-condensed-OFL.txt`. L'application n'affiche pas encore cette licence dans un écran.
- **Couleurs :** ardoise plus bleue, fond clair ivoire plus chaud, parchemin et ses encres, identiques dans les deux thèmes pour les blocs parchemin (contrastes testés).
- **Deux encres de gravure :** les lignes de fond restent discrètes (A-054) ; les gravures d'encadrement sont franchement visibles (au moins 3:1, testé) et placées à côté du texte, jamais dessous.
- **Éléments d'étiquette** (`LabelElements.kt`) : cadre à double filet, grille de valeurs 2×2 (mêmes origines affichées et mêmes descriptions TalkBack qu'A-055), bouton « ticket » à coins coupés, titre encadré de houblons. Les écrans les adoptent aux étapes suivantes.
- **Barre d'onglets** (`BrewTabBar`) : bande ardoise aux épaules arrondies, onglet choisi en étiquette claire, exposé comme sélectionné. Chaque nom tient sur une ligne et rétrécit avec les grandes polices. Icônes de navigation système claires tant que la barre est affichée.

### A-058 · Accueil et fiche de recette en composition d'affiche (2026-11-28) · plan validé · révise A-053 et A-054
- **Bloc principal** (`HeroBlock`) : ardoise bord à bord, au moins 46 % de la hauteur disponible et plus si son contenu le demande ; double filet en bas. Le style en filigrane au contour est **dessiné**, sans texte accessible. Il remplace `FeatureSurface`.
- **Accueil :** salutation, titre, malts et houblons à gauche du verre, grille 2×2 (alcool, amertume, couleur, volume), actions. Pendant un brassin : verre, rail et prochaine action ; la recette en préparation devient une bannière parchemin. Étagères en étiquettes parchemin.
- **Fiche :** barre « Détails » ardoise ; bloc avec nom, malts, houblons et valeurs clés à gauche du verre ; puis résumé, analyse, calculs, grille 2×2 avec sa note de provenance, ingrédients encadrés. Les valeurs clés figurent donc deux fois, comme dans le plan validé. L'analyse passe avant les calculs.
- **Aucun ingrédient tronqué :** les noms sont tous affichés. Chaque caractéristique du bloc est lue en une phrase.
- **Grandes polices et écrans étroits :** verre au-dessus des caractéristiques, grille sur une colonne si deux ne tiennent plus, raccourcis empilés, et une phrase d'étape à la place des quatre noms du rail.
- **Barres système** (`SlateBars`) : les surfaces ardoise sont comptées, et un seul endroit choisit la couleur des icônes.

### A-059 · Accueil « application d'abord » et fiche sans doublon (2026-11-28) · demandé par l'utilisateur · révise A-058
Retour après essai sur téléphone (`docs/prompt.md`) : l'identité visuelle est retenue, mais l'accueil ressemblait à une affiche.
- **En-tête compact :** `HeroBlock` n'a plus de hauteur minimale (la règle des 46 % est abandonnée) ; il prend la hauteur de son contenu. L'accueil n'a plus de filigrane, de grille de valeurs, de listes de malts et houblons ni de gravures autour du verre. La bannière « Recette en préparation », pendant un brassin, perd aussi sa grille.
- **Un seul bouton principal :** « Reprendre le brassin », « Préparer le brassin » ou « Créer ma première recette ». « Ouvrir la recette » reste un lien discret à côté du verre.
- **Guide en trois étapes** (Choisir une recette, Brasser étape par étape, Suivre la fermentation), affiché tant qu'aucun brassin n'est en cours et lu en une phrase par TalkBack.
- **Trois entrées** (Nouvelle recette, Brassins, Catalogue) en lignes avec une phrase d'explication chacune, dans un cadre unique ; elles remplacent les trois blocs côte à côte.
- **Fiche de recette :** le bloc ardoise garde mentions, nom, malts, houblons et verre. Alcool, amertume, couleur et volume ne figurent plus que dans la grille, avec les mêmes origines (« estimé », « visé », « à compléter »). L'ordre sous le bloc est inchangé. La description du verre cite toujours la couleur estimée à TalkBack.

### A-060 · Liste des recettes et profil en étiquettes (2026-11-28) · demandé par l'utilisateur · révise A-053 et A-055
- **Liste :** barre ardoise ; cartes alternativement ardoise et parchemin selon leur **position** (l'alternance ne dit rien de la recette et change avec le tri ou le filtre) ; verre à contour clair sur ardoise, foncé sur parchemin ; une phrase dit à quoi sert un appui ; « Nouvelle recette » en bouton ticket. Le lavis de couleur derrière le verre est supprimé. `VitalsRow` reçoit les encres de sa surface (`LabelInk`).
- **Profil :** en-tête ardoise compact (photo, nom, brasserie, « Modifier le profil », réglages) ; trois compteurs en bandeau parchemin ; rang et badges inchangés ; « Ma brasserie » en bloc encadré, chaque ligne avec son compte et son usage.
- Uniquement dans `:app` ; aucun changement de calcul, de données, de schéma ou de sauvegarde.

## Système de design unique

Demande de l'utilisateur (`docs/prompt.md`, 2026-11-29) : abandonner l'allure « modèle généré » au profit d'un seul système de design sobre, sur tous les écrans, puis terminer le partage de recettes. Plan en cinq étapes **validé** le 2026-11-29, avec un bilan avant chaque étape suivante. Choix retenus : pastille de couleur à la place du verre, progression en liste sans médailles, partage par le menu Android (aucune galerie en ligne), périmètre limité au partage et à l'import. Suppressions autorisées une fois les éléments inutilisés.

### A-061 · Étape 1 : fondations (2026-11-29) · révise A-054, A-056 (pilules) et A-057
- **Police du système** partout, échelle Material 3 ; titres et libellés en semi-gras. Barlow Condensed et sa licence sont retirés de l'APK.
- **Couleurs :** tons pierre chauds en clair, ardoise en sombre. L'ambre reste l'accent. L'écran de lancement passe à l'ardoise.
- **Formes :** un même arrondi de 12 dp pour cartes, champs et boutons ; 8 dp pour les petits éléments, 16 et 24 dp pour les grandes surfaces.
- **Composants communs :** `PrimaryButton` et `SecondaryButton` (48 dp au moins), une seule carte (`SectionCard`, toujours plus claire que le fond), `FilterRow` (puces Material), `BottomBar` (barre de navigation Material 3), barres du haut standard, titres de section sans dessin.
- **Retirés :** bouton à coins coupés, pilules, barre d'onglets ardoise, `BrewArt.kt` (petit houblon et scène de brassage).
- **Transitoire :** l'accueil, la liste, la fiche, le profil et la progression gardent leurs blocs ardoise ou parchemin, leurs gravures, le verre et les médailles jusqu'aux étapes 2 et 3. Les styles `overline`, `specFigure`, `posterFigure` et `ticket` ne servent plus qu'à ces écrans et suivent déjà l'échelle commune.

Les étapes 2 à 5 ont été menées d'affilée, à la demande de l'utilisateur (`docs/prompt.md`, 2026-11-29). Uniquement dans `:app` : aucun changement de `:core`, `:domain`, `:data`, de schéma Room, de format de sauvegarde ou d'échange, ni de calcul. Le caractère transitoire noté en A-061 prend fin.

### A-062 · Étape 2 : accueil (2026-11-29) · révise A-058 et A-059
- Salutation, nom de la brasserie et avatar sur le fond de page ; **une carte principale** (brassin à reprendre, sinon recette en préparation, sinon première recette) avec un seul bouton principal.
- **Retirés :** guide en trois étapes (et ses chaînes), bloc ardoise, gravures, cadres, verre. Les trois entrées, les étagères et l'activité sont des cartes et des lignes standard.
- Les données affichées sont les mêmes qu'avant (`homeContent`, inchangé hors la part de remplissage, devenue inutile).

### A-063 · Étape 3 : autres écrans (2026-11-29) · révise A-052, A-056, A-060 et A-049 (emblèmes)
- **Pastille de couleur** (`BeerSwatch`) à la place du verre. Sa couleur vient uniquement de la couleur estimée (EBC) par `BeerColorRenderer`, rendu indicatif (A-019). Sans couleur calculée : cercle vide en pointillé. TalkBack lit « Pastille de couleur estimée … » ou « Couleur non calculée ».
- **Liste :** une seule sorte de carte (l'alternance ardoise et parchemin disparaît). **Fiche :** nom et pastille, résumé, valeurs clés (`VitalsGrid`), analyse, « Calculs et brassage », ingrédients par famille, fiche technique. La ligne « malts et houblons » de l'ancien en-tête, qui répétait la liste des ingrédients, est retirée.
- **Origines inchangées** (A-028, A-051) : « estimé », « visé », « à compléter » et « — », mêmes phrases pour TalkBack.
- **Profil et progression :** barre standard, cartes ; badges **en liste** (coche ou cercle vide, état dit aussi en mots et à TalkBack, règle au toucher), sans médailles ni animation d'apparition. La barre de niveau reste la part des badges détenus. Les sons (A-049) ne changent pas.
- **Brassage :** rail d'étapes seul (plus de verre ni de graduations) ; même part qu'avant (`sessionFill`). La courbe de fermentation ne change que ses titres.
- **Attente :** indicateur circulaire Material à la place du verre qui se remplit (A-042) ; `BeerFill.kt` est supprimé. Plus aucune surface ardoise sous les barres système : leurs icônes suivent le thème.
- **Suppression en attente d'autorisation :** `ui/art/Emblems.kt`, `ui/art/Engraving.kt`, `ui/beer/BeerGlass.kt`, `ui/components/{HeroBlock,LabelElements,Editorial}.kt`, `ui/theme/BrewPalette.kt` et `ui/SystemBars.kt` **ne sont plus utilisés par l'application** mais restent dans le dépôt : leur suppression a été refusée par le contrôle de permissions de l'outil de développement. Restent avec eux leurs tests (`EmblemStyleTest`, `GlassGeometryTest`, `BrewPaletteTest`, `SlateBarsTest`, `LabelElementsTest`), les styles `overline`, `specFigure`, `posterFigure`, `ticket` de `Tokens.kt`, la visibilité `internal` de `cellDescription` et les chaînes `spec_malts`, `spec_hops`. `BeerFillTest.kt` et `BeerFillIndicatorTest.kt` testent désormais la pastille, les animations et l'indicateur, sous les classes `SwatchAndMotionTest` et `LoadingIndicatorTest` ; leurs fichiers sont à renommer.

### A-064 · Étape 4 : partage et import d'une recette (2026-11-29) · complète A-045
- **Partager** (fiche de recette) : le fichier d'échange existant (`brewos-export` version 1) limité à cette recette, nommé d'après elle (`brewos-recette-….json`, caractères sûrs), écrit dans `cache/shared/` puis proposé au menu Android. BrewOS est exclu des destinataires. Le destinataire reçoit un accès en lecture à ce seul fichier (`FileProvider`, `res/xml/shared_paths.xml`). Les fichiers de plus d'un jour sont effacés au partage suivant. **Le fichier contient les notes de la recette** et n'est pas chiffré ; les réglages de calcul ne sont pas échangés (A-045). Aucun serveur ni galerie en ligne.
- **Réception :** « Ouvrir avec » (`VIEW`) et menu de partage (`SEND`), type `application/json` uniquement. **Limite :** une application qui annonce le fichier sous un autre type (`application/octet-stream`, `text/plain`) ne propose pas BrewOS ; « Importer un fichier » (Réglages) reste possible. Déclarer ces types aurait proposé BrewOS pour des fichiers quelconques.
- **Adresses `content://` seulement** : un chemin `file://` envoyé par une autre application pourrait viser les données de BrewOS. Taille limitée à 20 Mo, comme une sauvegarde.
- **Aperçu avant tout ajout** (`SharedImportStore`, `ImportScreen`) : nom, pastille, valeurs clés avec leur origine, ingrédients avec leur provenance, fiche technique, notes, mention « ajoutée en copie ». Les estimations de l'aperçu utilisent le catalogue et le matériel par défaut **de l'appareil qui reçoit**. L'écran s'ouvre au-dessus de l'écran courant, qui est conservé ; pendant la configuration initiale, il attend sa fin.
- **Recettes seules :** matériel, eaux, brassins et profil d'un fichier ou d'une sauvegarde sont comptés, signalés et jamais importés par cette voie. Le **favori de l'expéditeur est retiré**. Les copies suivent A-045.
- **Refus d'une recette impossible à afficher** (`canDisplay`) : une valeur finie mais démesurée déborde à la conversion et le formateur lève une erreur ; une fois enregistrée, la recette ferait planter la liste à chaque ouverture. **Reste ouvert :** l'import par les Réglages (A-045) ne fait pas ce contrôle, et les écrans « Calculs et brassage » et l'éditeur n'en font pas partie.
- **`MainActivity` en `singleTask`** : une seule instance reçoit les fichiers, y compris depuis une autre application.
