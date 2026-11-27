\# BrewOS : document de passation pour Claude Code



Rédigé le 2026-11-28, à partir de l'intégralité de la conversation avec l'utilisateur (Thomas SANTI) et des fichiers produits.

Ce document est la mémoire du projet : une nouvelle session n'a accès à rien d'autre.



\*\*Règle de lecture\*\* : chaque affirmation est classée.

\- \*\*\[Validé]\*\* : l'utilisateur l'a explicitement validé ou demandé.

\- \*\*\[Livré]\*\* : produit par Claude, jamais validé par l'utilisateur.

\- \*\*\[Proposition]\*\* : suggéré par Claude, non tranché.

\- \*\*\[Inconnu]\*\* : l'information n'existe pas dans la conversation. Ne la complète pas par une supposition : demande à l'utilisateur.



\---



\## 1. Qui est l'utilisateur et comment travailler avec lui



\### 1.1 Contexte

\- Il écrit en français et attend des réponses en français. Les documents du projet sont en français.



\### 1.2 Préférences de travail exprimées (à respecter)

1\. \*\*Une phase à la fois, validée avant la suivante.\*\* Ne jamais coder une nouvelle phase sans validation explicite. \[Validé]

2\. \*\*Aucune donnée technique inventée\*\*, aucune fausse API, aucun faux bouton de synchronisation, aucun graphique de production avec des données fictives, aucun bouton décoratif, aucun écran factice. \[Validé]

3\. \*\*Les calculs ne vivent pas dans les vues.\*\* Chaque calcul doit être explicable : formule, hypothèses, limites ; chaque donnée doit avoir une origine. \[Validé]

4\. \*\*Tests unitaires des calculs\*\*, avec références indépendantes, unités et tolérances. \[Validé]

5\. \*\*Fichiers complets, chemin exact, contenu intégral\*\*, arborescence complète, documentation des décisions pour reprendre sans perdre le contexte. \[Validé]

6\. \*\*Valeurs théoriques, calculées, mesurées, corrigées toujours distinguées.\*\* Les estimations ne sont jamais présentées comme des mesures. \[Validé]

7\. \*\*Honnêteté sur la fiabilité\*\* : les valeurs non vérifiées sont marquées « indicatif » ; ce qui manque reste manquant (exemple explicite : l'alcalinité de l'eau d'Anglet reste « non renseignée »). \[Validé]

8\. \*\*Design sobre, technique, premium\*\* (SF Pro, hiérarchie claire, un accent lié à la couleur de la bière). Sont rejetés : néon, effets de verre systématiques, dégradés décoratifs, cartes imbriquées, boutons en pilule partout, tableaux de bord « générés par IA ». Respect de « Réduire les animations ». \[Validé]

9\. \*\*Affichage\*\* : interface en français, unités métriques par défaut, °C, litres, g/kg, densité SG, couleur EBC, pression en bar et PSI. \[Validé]

10\. \*\*Architecture MVVM\*\*, séparation Presentation / Domain / Data / Core, SwiftData versionné (jamais de modification d'un schéma publié : nouvelle version + migration). \[Validé]

11\. \*\*Pour la phase 2\*\*, il a demandé d'exécuter directement sans validation intermédiaire du plan. Pour la feuille de route révisée, il a demandé de \*\*proposer d'abord\*\*, sans coder. \[Validé]

12\. Pour les documents destinés à des tiers (BDE, Junior ISA) : ton demandé « cool, étudiant, transparent, réaliste » pour le BDE ; « professionnel, étudiant-ingénieur rigoureux mais accessible » pour la Junior ISA ; jamais de discours « start-up » ni de promesse impossible. \[Validé]

13\. Il relit de près : il a corrigé lui-même des phrases dans un document (voir §3.4). Il attend des signalements des contradictions plutôt que des choix silencieux.



\### 1.3 Limite de l'environnement de rédaction (importante)

\- Le code Swift a été écrit \*\*sans compilateur Swift\*\* ni Xcode : Claude n'a jamais compilé ni exécuté BrewOS. \[Fait]

\- Le protocole convenu : l'utilisateur compile, lance les tests, et renvoie les erreurs exactes (fichier, ligne, message) ; Claude corrige avant validation. \[Validé]

\- \*\*Claude Code a un environnement différent\*\* : il peut exécuter des commandes. Il doit compiler et lancer les tests à chaque étape, et ne jamais déclarer un code correct sans l'avoir exécuté.



\---



\## 2. Objectif produit et fonctionnalités attendues



\### 2.1 Objectif final \[Validé : message de l'utilisateur]

Une application \*\*tout-en-un pour concevoir, adapter, calculer et suivre un brassin réel\*\*.



Fonctions attendues :

1\. Définir un \*\*profil d'eau\*\* et calculer les ajustements, avec des hypothèses explicites.

2\. \*\*Créer ou modifier une recette\*\* en saisissant les ingrédients et leurs quantités.

3\. \*\*Estimer et expliquer\*\* densité, alcool, amertume, couleur et autres paramètres pertinents.

4\. \*\*Enregistrer l'équipement\*\* et ses caractéristiques vérifiées.

5\. \*\*Choisir une technique\*\* (BIAB, cuve tout-en-un, infusion, etc.) qui adapte la recette, les volumes et les étapes, selon le matériel.

6\. \*\*Guider pendant le brassage\*\* : étapes, températures, durées, mesures réelles.

7\. \*\*Suivre la fermentation\*\*, les ajouts et le conditionnement.

8\. \*\*Comparer prévu et mesuré\*\*, sans inventer de données.



\### 2.2 Cahier des charges détaillé (refonte) \[Validé : texte fourni par l'utilisateur]

Le cahier des charges initial de la refonte « BrewOS » décrit : accueil, recettes, brassage, fermentation, documentation, matériel et paramètres ; profil local sans simulation de compte distant ; import/export JSON ; moteur de calcul indépendant (WaterCalculator, MashCalculator, GravityCalculator, HopCalculator, YeastCalculator, ColorCalculator, FermentationCalculator, CarbonationCalculator) ; chimie de l'eau (ions, sels avec formes hydratées, pH mesuré prioritaire) ; assistant de brassage « minute par minute » ; minuteurs multiples fiables en arrière-plan ; fermentation avec courbes alimentées par des données réelles ; conditionnement fût et bouteilles ; encyclopédie hors ligne sourcée ; catalogue avec source, date de vérification et fiabilité ; styles BJCP ; analyseur de recette explicable ; historique et statistiques ; accessibilité (Dynamic Type, VoiceOver) ; tests de persistance et de navigation.

Les 7 phases d'origine (fondations, recettes, calculs, brassage, fermentation et conditionnement, documentation et données, finition) sont décrites au §9.



\### 2.3 Recette de référence « Yuzu Haze » \[Validé : valeurs fournies par l'utilisateur]

Hazy Pale Ale au yuzu. Nom du style : « Hazy Pale Ale » (\*\*n'existe pas dans le BJCP\*\*).



| Ingrédient | Quantité | Moment |

| --- | --- | --- |

| Pilsner (gamme Weyermann à confirmer) | 3,690 kg | Empâtage |

| Munich Light | 432 g | Empâtage |

| Wheat Malt (blé) | 768 g | Empâtage |

| Flocons d'avoine | 600 g | Empâtage |

| Rice hulls (balles de riz) | 180 g | Empâtage |

| Magnum | 10,8 g | Début d'ébullition, 60 min |

| Citra | 21 g | Whirlpool 78 °C, 20 min |

| Mosaic | 15 g | Whirlpool 78 °C, 20 min |

| Citra | 21 g | Dry hop |

| Mosaic | 15 g | Dry hop |

| SafAle US-05 | \*\*dose selon le protocole choisi\*\* (non définie) | Fermentation |

| Yuzu | \*\*dose à déterminer par essais\*\* | Conditionnement |



Paramètres :

\- Volume conditionné : 18 L. Volume fermenté : environ 20 L, « à ajuster selon les pertes réelles ».

\- Empâtage 66,5 °C ; mash-out 78 °C ; ébullition 60 min ; fermentation 18-19 °C.

\- DI visée 1.055 ; DF visée 1.011-1.013 (objectifs indicatifs).

\- Yuzu : l'utilisateur a indiqué des réserves (jus pur 250 mL ; teinture de 10 g de zeste dans 100 mL de vodka 40 %) et une règle d'essai sur 200 mL avec dose recommandée à 70 % de la dose brute. \*\*La règle des 70 % vient de son cahier des charges de l'ancienne version, jamais vérifiée par une source.\*\*

\- L'acide alpha du Magnum, du Citra et du Mosaic doit se lire \*\*sur l'étiquette du lot\*\* : aucune valeur n'est fixée.



\### 2.4 Matériel : informations contradictoires (à clarifier, ne pas trancher) \[Inconnu]

L'utilisateur a décrit \*\*trois configurations différentes\*\* au fil de la conversation :



| Configuration | Origine dans la conversation |

| --- | --- |

| \*\*Gaz, BIAB\*\* : garage sans électricité, marmite inox 33 L (30-35 L), réchaud à gaz type paëlla 8-9 kW, seau de fermentation, fût Cornelius 19 L d'occasion | Dossiers Junior ISA et guide d'auto-formation |

| \*\*Électrique\*\* : cuve VEVOR DM-N60 3000 W (évaporation 3,5 L/h, pompe interdite au-dessus de 40 °C), fermenteur KADAX 33 L non pressurisable, fût Cornelius 19 L, densimètre QWORK | Cahier des charges de l'ancienne app « Yuzu Haze Edition » et de la refonte |

| \*\*Lot de 30 L\*\* : fût de 30 L, volume ébullition 39,7 L, 9,2 kg de grains, US-05 22 g | Analyse de la recette Little Bock |



\- Capacité nominale de la VEVOR DM-N60 : le cahier des charges dit « 60 L » ; \*\*jamais vérifié dans la documentation constructeur\*\*.

\- Évaporation 3,5 L/h et rendement d'empâtage 72 % : valeurs fournies par l'utilisateur pour la VEVOR, \*\*non mesurées à notre connaissance\*\*.

\- Le garage « sans électricité » concerne l'autre configuration : ne pas supposer que les deux sont vraies en même temps.

\- \*\*Question ouverte\*\* : quel est le matériel réel, ou lequel sert d'acceptation pour la V1 ?



\### 2.5 Eau d'Anglet \[Validé : valeurs fournies]

Calcium 42,2 mg/L ; magnésium 7,34 mg/L ; sodium 11,4 mg/L ; sulfates 26 mg/L ; chlorures 14 mg/L ; pH moyen 7,8 ; dureté 14,1 °f ; chlore résiduel du réseau environ 0,10 à 0,17 mg/L (traité au comprimé de Campden).

\*\*Alcalinité (TAC) et bicarbonates : non fournis, ne pas les estimer.\*\*



\### 2.6 Expérience de brassage de l'utilisateur \[Inconnu / contradictoire]

\- Message : « je n'ai encore jamais brassé » (plusieurs fois).

\- Dans un document, il a lui-même saisi : « j'ai déjà brassé, mais en très petite quantité ».

\- Non tranché. Le dossier Junior ISA dit « Je débute ».



\---



\## 3. Historique du projet (chronologie)



1\. \*\*Concours de jeunes entrepreneurs\*\* : dossier, recette phare, pitch, plan d'investissement pour un Keezer connecté (congélateur transformé en tireuse, deux ESP32 en ESP-NOW, interface web mobile, habillage palettes). Premier test en soirée avec un fût du commerce : froid validé, mousse et débit à améliorer (circuit type Vevor sans compensateur). Il a retiré le débitmètre pour simplifier.

2\. \*\*Recadrage\*\* : il n'a jamais brassé ; demande d'un fonds d'amorçage R\&D.

3\. \*\*BDE de l'ISA BTP\*\*, puis \*\*Junior ISA\*\* (Junior-Entreprise de l'ISA BTP, Anglet ; contact jisabtp@gmail.com ; co-présidentes Emma Bossard et Anouk Millet). Documents rédigés (voir §11).

4\. \*\*Guide d'auto-formation\*\* « De zéro à la pinte » (BIAB, gaz) : ressources, déroulé H+0 à H+5, fermentation, fût Cornelius, hygiène, sécurité gaz.

5\. \*\*Analyse de la recette Little Bock\*\* (lot de 30 L) : constats techniques (§8.3).

6\. \*\*Première app « BrewOS / Yuzu Haze Edition »\*\* (SwiftUI, 13 fichiers, cockpit néon) : \*\*abandonnée\*\*, jugée trop décorative. Dossier `BrewOS/` : plus la référence. \[Validé]

7\. \*\*Cahier des charges de reconstruction\*\* → audit de l'ancienne version → plan.

8\. \*\*Phase 1\*\* (`BrewOS-v2/`) livrée puis \*\*validée\*\* par l'utilisateur.

9\. \*\*Phase 2\*\* livrée (catalogue sourcé, recettes, styles, analyse, recherche globale, SwiftData V2) : \*\*en attente de validation\*\*.

10\. \*\*Audit de la feuille de route\*\* par rapport à l'objectif final → `ROADMAP\_PROPOSITION.md` rédigée : \*\*en attente de réponse\*\* (le résumé de cette analyse n'a pas été envoyé dans le chat ; seul le fichier existe).

11\. \*\*Maintenant\*\* : l'utilisateur veut reprendre dans Claude Code et « repartir sur Android avec Kotlin dans Android Studio ».



\---



\## 4. État réel du projet iOS (`BrewOS-v2/`)



\### 4.1 Où sont les fichiers

\- Dans l'espace de travail de la conversation : `/mnt/user-data/outputs/BrewOS-v2/` et l'archive `/mnt/user-data/outputs/BrewOS-v2-phase2.zip`.

\- \*\*\[Inconnu]\*\* : où l'utilisateur les a copiés chez lui. La nouvelle session doit lui demander le zip ou le dépôt.

\- L'ancien dossier `/mnt/user-data/outputs/BrewOS/` (13 fichiers, première version) est obsolète. Ne pas le réutiliser.



\### 4.2 Contenu

Environ 124 fichiers Swift et 7 970 lignes (tests inclus), plus `project.yml`, un catalogue JSON, des assets et 9 documents.



```

BrewOS-v2/

├── README.md · project.yml (XcodeGen) · .gitignore

├── docs/  ARCHITECTURE · DECISIONS (ADR-001 à 023) · DESIGN\_SYSTEM · ROADMAP · ROADMAP\_PROPOSITION

│          · RESUME · CATALOG\_FORMAT · DATA\_SOURCES · HANDOFF\_CLAUDE\_CODE (ce fichier)

├── Packages/BrewCore/            package Swift sans SwiftUI/UIKit/SwiftData, version 0.2.0

│   ├── Sources/BrewCore/  Units · Provenance · Measurements · Calculation · Validation · Errors · Formatting · Search

│   └── Tests/BrewCoreTests/       6 fichiers de tests

├── BrewOS/                        application iOS 17+

│   ├── App/  Domain/ (Catalog, Recipes, Search)  Data/ (Catalog, Schema)  Presentation/  Resources/

└── BrewOSTests/                   21 fichiers de tests

```



\### 4.3 Phase 1 : fonctionne \[Validé par l'utilisateur]

5 onglets (Accueil, Recettes, Brassage, Fermentation, Documentation), profil local (nom, photo), unités avec aperçu, apparence clair/sombre/système, retour haptique, galerie du design system, bouton de profil ouvrant « Profil et réglages ».

L'utilisateur a validé la phase 1 après l'avoir exécutée ; \*\*aucun message d'erreur de compilation ne m'a été communiqué\*\*. \*\*\[Inconnu]\*\* : a-t-il lancé `swift test` et `BrewOSTests` (⌘U) ?



\### 4.4 Phase 2 : livrée, jamais validée ni compilée \[Livré]

Contenu :

\- \*\*Catalogue embarqué\*\* `BrewOS/Resources/Catalog/catalog.json`, chargé par `BundledCatalogRepository`, validé par `CatalogValidator`, en lecture seule. 13 sources, 5 malts, 3 houblons, 1 levure, 1 additif, 1 profil d'eau, 4 styles.

\- \*\*Recettes\*\* : liste (filtres, tri, favoris, duplication, suppression avec confirmation), détail (quantités, provenance par ingrédient, répartition des céréales avec « Comment c'est calculé », analyse), éditeur complet, éditeur d'ingrédient (catalogue ou personnalisé). « Yuzu Haze » préchargée une seule fois (`SeedTracker`), modifiable, supprimable.

\- \*\*Analyse de recette\*\* (`RecipeAnalyzer`) : complétude, volumes, objectifs théoriques, houblons, plage de température de la levure (fabricant), composition des céréales (règles empiriques signalées). Pas de calcul de DI/IBU/couleur.

\- \*\*Styles BJCP 2021\*\* (18A, 18B, 21A, 21C) et \*\*recherche globale\*\* (barre de l'Accueil, insensible aux accents).

\- \*\*SwiftData V2\*\* : `BrewOSSchemaV2` (recettes + lignes d'ingrédients), `BrewOSSchemaV1` \*\*non modifié\*\*, migration légère V1 → V2, alias `CurrentSchema`.

\- \*\*BrewCore 0.2.0\*\* : `GrainBillCalculator` (premier calculateur expliqué), `ValueRange`, `TextNormalizer`.

\- \*\*Tests\*\* : catalogue réel et validateur, analyseur, recherche, dépôt SwiftData, migration V1 → V2 sur disque, stores, ViewModels, recette préchargée.



\### 4.5 Ce qui n'existe pas

Calculateurs (densité, alcool, amertume, couleur, eau, levure, carbonatation, correction du densimètre), équipement, techniques, matériel, brassage, minuteurs, mesures, fermentation, conditionnement, historique, import/export, encyclopédie d'articles, image de recette, versions de recette. Les onglets Brassage et Fermentation affichent « Disponible en phase N » sans action.



\### 4.6 Limites connues de l'existant

\- \*\*ADR-021\*\* : l'éditeur de recette saisit en unités de base (L, °C, SG, g/kg, mL/L, minutes, heures) même si l'affichage suit les préférences. Un utilisateur en °F ou en gallons saisit quand même en °C et en L. À lever (la proposition le place en phase 3).

\- Un ingrédient personnalisé n'a \*\*aucune propriété technique\*\* (extrait, couleur…), sauf l'acide alpha pour un houblon : aucun calcul ne sera possible sur lui tant que ce n'est pas ajouté.

\- Dans le catalogue, 4 malts sur 5 n'ont aucune valeur technique (Munich Light, blé, flocons d'avoine, balles de riz) : ils sont marqués « indicatif ». Seul le Weyermann Premium Pilsner a des valeurs sourcées.

\- Le style de Yuzu Haze n'a pas de style de référence du catalogue (aucun style BJCP ne correspond).

\- La recherche globale couvre recettes, styles et catalogue ; pas les articles (inexistants).



\---



\## 5. Architecture et décisions



\### 5.1 Validé par l'utilisateur

\- Architecture en couches Presentation → Domain ← Data, avec BrewCore ; ViewModels `@Observable` injectés dans des sous-vues privées ; `QuantityFormatter` pour tout affichage ; `DESIGN\_SYSTEM.md` ; SwiftData versionné avec `BrewOSSchemaV2` + `SchemaMigrationPlan` sans toucher à la V1 ; catalogue sourcé ; tests unitaires ; `project.yml` à jour. (Le message de demande de la phase 2 les cite comme « exigences impératives et ADR à respecter strictement ».)

\- Phase 1 validée dans son ensemble.



\### 5.2 ADR 001 à 012 (phase 1, validés avec la phase 1)

001 package BrewCore indépendant · 002 types de grandeurs maison (Volume, Mass, Temperature, Pressure, Gravity, BeerColor) plutôt que `Measurement` · 003 provenance et explication des calculs dès les fondations · 004 pression avec référence obligatoire · 005 SwiftData versionné dès la V1 · 006 profil local sans simulation de compte · 007 `ProfileStore` + ViewModels par écran · 008 sections non livrées : écran honnête, sans action · 009 navigation à 5 onglets + bouton de profil · 010 direction artistique sobre · 011 XcodeGen · 012 limite : code non compilé dans l'environnement de rédaction.



\### 5.3 ADR 013 à 023 (phase 2) : \[Livré], non validés

013 catalogue JSON embarqué, validé, en lecture seule, hors SwiftData · 014 provenance obligatoire, valeurs absentes jamais estimées, fiabilité = source la plus faible · 015 sources retenues et divergences documentées · 016 SwiftData V2 : V1 intact, `CurrentSchema`, migration légère · 017 recette en entités plates, champs facultatifs, style libre + style de référence · 018 analyse sans calcul (règles fondées sur des données vs règles empiriques non normatives, seuils dans `RecipeAnalyzer.Thresholds`) · 019 BrewCore 0.2.0 et `GrainBillCalculator` · 020 recherche globale (point d'entrée : Accueil) · 021 saisie en unités de base (limite connue) · 022 recettes préchargées (seed unique) · 023 navigation par routes (`AppRoute`).



\### 5.4 Points d'architecture à connaître

\- \*\*Règle de provenance\*\* : toute entrée référence des `DataSource` ; un fabricant ou une norme exige URL + date de vérification ; une entrée indicative exige une note ; une valeur absente est `nil` et affichée « Non renseigné ».

\- \*\*Règles empiriques de l'analyse\*\* (non normatives, à confirmer par l'utilisateur) : malts spéciaux > 20 % de la céréale ; céréales à risque de colmatage ≥ 25 % sans aide à la filtration. Ce sont des usages courants, \*\*pas des données sourcées\*\*.

\- \*\*Stores\*\* : `ProfileStore`, `RecipeStore`, `CatalogStore` injectés dans l'environnement SwiftUI.

\- \*\*Composition\*\* : `AppDependencies` (seul endroit qui choisit les implémentations) ; mode dégradé en mémoire avec avertissement permanent si le stockage est indisponible.

\- \*\*Recettes\*\* : lignes d'ingrédients avec `catalogID` + copie du nom ; une ligne sans `catalogID` est un ingrédient personnalisé.



\---



\## 6. Catalogue et données sourcées



Date de vérification : \*\*2026-11-20\*\*. Les valeurs ont été relevées dans les \*\*extraits renvoyés par une recherche web\*\* ; les PDF n'ont pas tous été ouverts en entier ; certaines fiches sont des \*\*copies hébergées par des revendeurs\*\*. À recouper avec la fiche d'origine avant de s'y fier pour un brassin.



| Entrée | Valeurs | Source | Remarques |

| --- | --- | --- | --- |

| SafAle US-05 | Dosage 50-80 g/hL ; température idéale 18-26 °C ; atténuation apparente 78-82 % ; sédimentation moyenne | Fermentis (page produit https://fermentis.com/en/product/safale-us-05 ; fiche technique via un revendeur) | La plage de température change selon la révision (par exemple 12-25 °C en 2015). Tolérance à l'alcool non renseignée (sources divergentes) |

| Weyermann Premium Pilsner Malt | Couleur 2-3,5 EBC ; extrait (sur sec) 80,5 ; humidité 4,5 ; Kolbach 37,5-40 % | Spécification Weyermann, récolte 2022 (copie d'un distributeur) | Extrait et humidité n'ont qu'une valeur dans l'extrait lu : interprétées minimum et maximum. Gamme exacte de la recette à confirmer |

| Hallertauer Magnum | Alpha 11-16 % ; bêta 5-7 % ; cohumulone 21-29 % ; huiles 1,6-2,6 mL/100 g | Hopsteiner (https://pim.hopsteiner.de/en/varieties/hmg) ; BarthHaas (copie revendeur) | D'autres fournisseurs publient des plages plus étroites |

| Citra | Alpha 11-13 % ; bêta 3,5-4,5 % ; cohumulone 22-24 % ; huiles 2,2-2,8 | John I. Haas (https://www.johnihaas.com/products/hops/citra/) | Yakima Chief Hops : plages plus larges (alpha 10-16 %). Unité des huiles ambiguë (« mL ») |

| Mosaic | Alpha 11,5-13,5 % ; bêta 3,2-3,9 % ; cohumulone 24-26 % ; huiles 1,0-1,5 mL/100 g | John I. Haas (fiche PDF MiniSpecSheets-Mosaic) | YCH : alpha plus large (10-15 %) |

| Styles BJCP 2021 | 18A, 18B, 21A, 21C : DI, DF, IBU, SRM, ABV | bjcp.org et styles.bjcp.org | Repères, pas des obligations |

| Eau d'Anglet | voir §2.5 | Fournie par l'utilisateur | Alcalinité non fournie |

| Munich Light, blé, flocons d'avoine, balles de riz, yuzu | Nom et catégorie indicative uniquement | Recette Yuzu Haze | Aucune donnée technique ; fabricant non précisé |



Valeurs BJCP du catalogue : 21C Hazy IPA DI 1.060-1.085, DF 1.010-1.015, IBU 25-60, SRM 3-7, ABV 6,0-9,0 ; 18B American Pale Ale DI 1.045-1.060, DF 1.010-1.015, IBU 30-50, SRM 5-10, ABV 4,5-6,2 ; 21A American IPA DI 1.056-1.070, DF 1.008-1.014, IBU 40-70, SRM 6-14, ABV 5,5-7,5 ; 18A Blonde Ale DI 1.038-1.054, DF 1.008-1.013, IBU 15-28, SRM 3-6, ABV 3,8-5,5.

Le format complet du JSON est dans `docs/CATALOG\_FORMAT.md`, le journal détaillé dans `docs/DATA\_SOURCES.md`.



\---



\## 7. Calculs : ce qui est implémenté, discuté, ou seulement proposé



\### 7.1 Implémenté dans BrewCore (iOS) \[Livré]

\- \*\*Conversions de grandeurs\*\* (constantes exactes) : 1 gallon US = 3,785411784 L ; 1 livre = 0,45359237 kg ; 1 once = 28,349523125 g ; 1 PSI = 0,06894757293168 bar ; °F = °C × 9/5 + 32 ; atmosphère normale 1,01325 bar (conversion manométrique/absolue, approximation signalée).

\- \*\*Densité\*\* : points = (SG − 1) × 1000 ; Plato → SG : SG = 1 + P / (258,6 − (P/258,2) × 227,1) ; SG → Plato : −616,868 + 1111,14·SG − 630,272·SG² + 135,997·SG³ (les deux s'accordent à environ 0,01 °P entre 5 et 20 °P ; vérifié à la main sur 12 °P ≈ 1.0484 et 20 °P).

\- \*\*Couleur\*\* : EBC = SRM × 1,97 ; SRM = 1,3546 × °Lovibond − 0,76.

\- \*\*Répartition des céréales\*\* (`GrainBillCalculator`) : part (%) = masse de la ligne ÷ masse totale × 100 ; kg/L si le volume est connu. Les balles de riz ne sont pas comptées.

\- \*\*Formatage\*\* (`QuantityFormatter`) : virgule décimale, espace insécable avant l'unité, densité SG avec un point (1.055).



Vecteurs de test déjà utilisés (à reproduire à l'identique ailleurs) :

\- 1 gal US = 3,785411784 L ; 1 lb = 0,45359237 kg ; 1 oz = 28,349523125 g ; 0 °C = 32 °F ; 100 °C = 212 °F ; −40 °C = −40 °F.

\- 1 bar = 14,503773773 PSI ; pression manométrique 0,75 bar = 1,76325 bar absolus.

\- SRM 10 = 19,7 EBC ; 10 °Lovibond = 12,786 SRM.

\- Plato 12 → SG 1.0484 (tolérance 0,0002) ; SG 1.048 → 12 °P (tolérance 0,1).

\- Grain de Yuzu Haze (Pilsner 3,69 / Munich 0,432 / blé 0,768 / avoine 0,6 kg ; balles de riz exclues) : total 5,49 kg ; Pilsner = 67,2131 % ; 5,49 kg pour 20 L = 0,2745 kg/L ; pour 18 L = 0,305 kg/L.

\- Formatage : 20,1 L → « 20,1 L » ; 20 L en gallons → « 5,3 gal » ; 432 g → « 432 g » ; 3,69 kg → « 3,69 kg » ; 66,5 °C → « 151,7 °F » ; 0,75 bar → « 10,9 PSI ».



\### 7.2 Discuté et proposé, jamais implémenté dans v2 ni validé \[Proposition]

\- \*\*ABV\*\* : formule indiquée par l'utilisateur dans son cahier des charges de l'ancienne app : `(DI − DF) × 131,25`. Le guide d'auto-formation utilisait `× 131`. À fixer et documenter avec sa source.

\- \*\*Tinseth\*\* (IBU) : bigness = 1,65 × 0,000125^(SG − 1) ; facteur temps = (1 − e^(−0,04 t)) / 4,15 ; IBU = mg/L d'alpha × bigness × facteur. Le \*\*facteur thermique du whirlpool\*\* (2,39·10¹¹ × e^(−9773/T)) est un modèle communautaire, pas la formule d'origine : à documenter, désactivable. Le dry hop n'entre pas dans les IBU.

\- \*\*Couleur\*\* : Morey (MCU / SRM) ; limites à indiquer.

\- \*\*Densité par points\*\* : DI = Σ(masse × potentiel × rendement) ÷ volume ; la conversion 1 ppg = 8,3454 points·L/kg a été utilisée dans l'ancienne app ; \*\*aucune donnée de potentiel n'est actuellement sourcée\*\* pour 4 des 5 malts.

\- \*\*Carbonatation\*\* : formule courante en PSI relatifs, P = −16,6999 − 0,0101059 T + 0,00116512 T² + 0,173354 T·V + 4,24267 V − 0,0684226 V² (T en °F, V en volumes de CO₂). Valeurs calculées : 2,2 vol. à 4 °C ≈ 0,60 bar ; 2,4 vol. à 4 °C ≈ 0,75 bar ; à 5 °C ≈ 0,65 et 0,81 bar. \*\*Source de la formule non citée à ce jour.\*\*

\- \*\*Correction du densimètre\*\* par la température : polynôme classique en °F (calibration à 20 °C). \*\*Source non citée.\*\*

\- \*\*Dosage de levure\*\* : dose fabricant (g/hL, majorée au-delà de 1.060 dans l'ancienne app : ×1,25 jusqu'à 1.075, ×1,5 au-delà ; ces facteurs sont \*\*une règle de l'ancienne app, non sourcée\*\*) ; méthode cellulaire en option.

\- \*\*Volumes d'eau\*\* (BIAB) : eau totale = volume avant ébullition + absorption des grains ; absorption de l'ordre de 0,8 à 1 L/kg selon l'égouttage (valeur \*\*à mesurer\*\*, pas une constante) ; pertes de houblons et de dépôts ; évaporation mesurée.

\- \*\*Température d'attaque\*\* : formule d'infusion avec grain à 20 °C (approximation : masse thermique de la cuve non modélisée).

\- \*\*Sels\*\* : composition massique par formule chimique ; chlorure de calcium dihydraté (fractions Ca 0,2726 et Cl 0,4822) et gypse dihydraté (Ca 0,2328, SO₄ 0,5579). \*\*Anhydre et dihydraté ne doivent pas être confondus.\*\*

\- \*\*pH\*\* : décision proposée : pas d'estimation tant qu'un modèle sourcé n'est pas implémenté et testé ; mesure + cible + historique.



\### 7.3 Constats de l'analyse de la recette Little Bock (lot de 30 L) \[Conseil de Claude, non validé par l'utilisateur]

\- OG 1.066 / 6,8 % : au-dessus de l'objectif initial de 5,5-6 %.

\- Une marmite de 33 L ne convient pas : environ 47 L d'eau + 9,2 kg de grain (\~6 L de volume) exigent ≥ 60 L. Volume d'eau de départ estimé : environ 47 L (fourchette 45-49 L selon l'égouttage).

\- Un seau de 30 L ne peut pas fermenter 30 L (il faut 20 à 25 % de vide) ; un fût de 30 L se remplit à environ 26-27 L au maximum.

\- Dose indiquée : environ 9 g de chlorure de calcium dihydraté + 2 g de gypse pour 47 L (cible ≈ Ca 100, Cl 105, SO₄ 50 mg/L). \*\*La TAC est indispensable pour le pH\*\* et n'a pas été fournie.

\- US-05 22 g pour 30 L : dans la fourchette du fabricant (0,5-0,8 g/L).

\- Ligne de tirage : ordre de grandeur de 1,5 à 2 m de tuyau de 4,8 mm de diamètre intérieur pour 0,7-0,8 bar : \*\*à valider par essai\*\*.

\- Le coût des ingrédients à 30 L est d'environ 200-250 € pour trois brassins, pas 90 €.



\---



\## 8. Roadmap et critères de validation



\### 8.1 Feuille de route actuelle (`docs/ROADMAP.md`) \[Validé pour la phase 1 ; phase 2 livrée]



| Phase | Contenu | État |

| --- | --- | --- |

| 1 | Fondations : BrewCore, architecture, navigation, design system, profil local | \*\*Validée\*\* (2026-11-20) |

| 2 | Catalogue sourcé, recettes, styles, analyse, recherche globale | \*\*Livrée, en attente de validation\*\* |

| 3 | Calculateurs : eau, malt, densité, houblons, levure, couleur, chimie de l'eau, carbonatation | À faire |

| 4 | Assistant de brassage, minuteurs, mesures, historique (et versions de recette) | À faire |

| 5 | Fermentation, ajouts, fûts, bouteilles | À faire |

| 6 | Encyclopédie, catalogue enrichi, import/export JSON | À faire |

| 7 | Animations, accessibilité, optimisations | À faire |



Critères de validation de la phase 2 (à exécuter par l'utilisateur) :

1\. `swift test` dans `Packages/BrewCore` : tout passe.

2\. `xcodegen generate`, l'app compile ; ⌘U : tous les tests passent, y compris `SchemaMigrationTests` et `CatalogTests`.

3\. Yuzu Haze est présente et marquée « Préchargée » ; son détail affiche les quantités exactes, la provenance de chaque ingrédient, la répartition des céréales avec « Comment c'est calculé », et l'analyse (aucun avertissement, des informations).

4\. Création, modification, duplication, favoris, suppression d'une recette ; données conservées après fermeture.

5\. Documentation : catalogue par catégorie et styles BJCP ; chaque fiche indique ses sources, la date de vérification et les valeurs non renseignées ; ingrédients génériques « Indicatif · non vérifié ».

6\. Accueil : la recherche trouve « citra », « peche », « hazy », « anglet ».

7\. L'eau d'Anglet n'affiche aucune alcalinité.

8\. Les unités des Réglages changent l'affichage des recettes, fiches et styles.



\### 8.2 Proposition de feuille de route révisée (`docs/ROADMAP\_PROPOSITION.md`) \[Proposition, NON validée]

\*\*Constat de l'audit\*\* : le \*\*matériel\*\* et la \*\*technique\*\* n'ont pas de phase ; la phase 3 actuelle est surchargée ; les ingrédients n'ont pas de propriétés exploitables ; il manque une règle « non calculable + données manquantes » ; la boucle prévu → mesuré → recalage du matériel n'est pas planifiée ; la sauvegarde arrive trop tard.



| Phase | Contenu | Usage possible après |

| --- | --- | --- |

| 3 | Matériel, techniques et volumes d'eau (+ correction de l'ADR-021, schéma V3) | Définir son matériel, choisir une technique, plan de volumes |

| 4 | Calculs de recette et adaptation (ingrédients personnels avec propriétés saisies, calculateurs, règle de calculabilité, mise à l'échelle) | Concevoir une recette calculée |

| 5 | Eau : profils, sels, ajustements (pas d'estimation de pH sans modèle sourcé) | Concevoir avec l'eau |

| 6 | Plan de brassage et suivi du jour J (brassin avec copie de la recette et du matériel, minuteurs en arrière-plan, mesures, schéma V4) | Brasser avec guidage |

| 7 | Fermentation, conditionnement, comparaison prévu/réel, recalage du matériel validé par l'utilisateur, sauvegarde JSON (schéma V5) | \*\*V1 de bout en bout\*\* |

| 8 | Encyclopédie, catalogue enrichi, import de catalogues, statistiques | |

| 9 | Finition, accessibilité complète | |



Critères de validation proposés par phase (extraits ; le détail est dans le fichier) :

\- \*\*Phase 3\*\* : chaque caractéristique d'équipement porte son origine ; un champ non renseigné reste « non défini » ; Yuzu Haze avec la technique choisie donne les volumes avec formules et hypothèses, ou « non calculable : il manque … » ; changement de technique recalcule volumes et alertes de capacité ; tests de référence calculés à la main ; migration V2 → V3 testée.

\- \*\*Phase 4\*\* : tant que Munich Light, blé et avoine n'ont pas de propriétés, « non calculable » nomme exactement ce qui manque ; après saisie, DI, alcool, IBU, couleur s'affichent avec explication pas à pas ; chaque calcul est vérifié contre un calcul indépendant documenté ; l'ajustement proposé n'est jamais appliqué sans validation.

\- \*\*Phase 5\*\* : l'eau d'Anglet refuse les calculs dépendant de la TAC ; doses de gypse et de chlorure de calcium pour les volumes de la technique ; tests de masses de sels (anhydre ≠ dihydraté).

\- \*\*Phase 6\*\* : déroulé complet d'un brassin ; un minuteur reste exact après 10 minutes en arrière-plan ; mesures conservées après fermeture ; aucune mesure pré-remplie.

\- \*\*Phase 7\*\* : scénario d'acceptation complet (ci-dessous) ; comparaisons avec seulement des mesures saisies ; recalage jamais automatique ; export puis import dans une installation vide = mêmes données.



Scénario d'acceptation de la V1 (avec Yuzu Haze) : (1) saisir l'équipement avec origines ; (2) choisir une technique ; (3) renseigner l'eau et calculer les sels ou refuser en disant ce qui manque ; (4) estimer densité, alcool, amertume, couleur avec explications ou « non calculable » ; (5) générer le plan du jour J ; (6) suivre le brassage avec minuteurs et mesures ; (7) suivre fermentation et conditionnement ; (8) comparer prévu et mesuré et proposer (à valider) un recalage du matériel ; (9) sauvegarder et restaurer.



Données que l'utilisateur doit fournir (d'après la proposition) : modèle exact et documentation de chaque équipement (cuve, fermenteur, fût, densimètre, thermomètres), valeurs déjà mesurées avec méthode ; fabricant et référence de chaque malt, extrait/couleur/humidité, acide alpha des houblons ; TAC de l'eau d'Anglet, source et valeurs de l'eau osmosée, sels disponibles (forme exacte) ; un brassin réel (ou joué) à enregistrer.



\*\*Décisions en attente de l'utilisateur\*\* : matériel de référence pour l'acceptation ; pH sans estimation en V1 ; densité finale en plage ; modèle thermique du whirlpool ; saisie dans les unités de l'utilisateur ; sauvegarde en phase 7.



\---



\## 9. Problèmes techniques connus et pistes déjà essayées



\### 9.1 Non vérifié (aucun compilateur en face)

\- \*\*Aucune exécution de `swift test`, de `xcodebuild` ni de l'app par Claude.\*\* Les erreurs de compilation possibles n'ont pas été relevées.

\- \*\*Risques identifiés à la relecture\*\* (à vérifier en premier, pas confirmés) :

&#x20; - Migration V1 → V2 : `SchemaMigrationTests` crée un magasin V1 sur disque puis l'ouvre en V2 avec le plan ; la redéclaration de `UserProfileEntity` dans la V2 est la partie la plus fragile.

&#x20; - SwiftData : modèles imbriqués dans des `enum` conformes à `VersionedSchema`, `#Predicate` sur des alias de type, relation en cascade avec `inverse`.

&#x20; - Le catalogue JSON doit se retrouver dans le bundle : `project.yml` l'exclut de `sources: BrewOS` puis l'ajoute avec `buildPhase: resources`. En méthode manuelle (sans XcodeGen), il faut cocher la cible. Les tests utilisent `Bundle(for:)` sur une classe de l'app.

&#x20; - `\[any CatalogEntry]` dans `CatalogTests` ; `ContentUnavailableView` ; `navigationDestination(item:)` ; `LabeledContent` : API iOS 17.

&#x20; - Tests de formatage : dépendent de la locale `fr\_FR` et d'espaces insécables ; `Locale` et `FormatStyle` peuvent varier selon la version de l'OS.

&#x20; - Le test de rendu `RecipeDetailViewModelTests` attend « 4,8 gal » pour 18 L, « 151,7 °F », « 67,2 % » : à recalculer si les arrondis diffèrent.



\### 9.2 Corrigés pendant la relecture (sans compilateur)

\- Clés de chemin sur des tuples (`ForEach(..., id: \\.name)`) remplacées par des structures `Identifiable`.

\- Conflit de surcharge sur `strokeBorder` (extension de `Shape` supprimée).

\- Tableau hétérogène avec `+` dans un test, remplacé par `append(contentsOf:)` avec transtypage.

\- Dépôt SwiftData du profil : référence à l'alias V1 remplacée par `ProfileEntity` (alias courant) sans toucher à `BrewOSSchemaV1.swift`.

\- Test cible `BrewOSTests` : `BrewCore` ajouté à ses dépendances dans `project.yml`.

\- Initialiseur de `HomeViewModel` : `recipeStore` ajouté ; tests mis à jour.

\- Commande shell : l'expansion d'accolades `{a,b}` n'est pas supportée par `/bin/sh` ; les dossiers sont créés explicitement.



\### 9.3 Choix déjà essayés ou écartés

\- \*\*Projet Xcode manuel vs XcodeGen\*\* : XcodeGen retenu (`project.yml`), procédure manuelle documentée dans le README.

\- \*\*`Measurement` de Foundation\*\* : écarté pour les grandeurs brassicoles (voir ADR-002).

\- \*\*API publique brassicole\*\* (OpenBeerDB, catalogues GitHub) : \*\*aucune API vérifiée\*\* ; l'ancienne app proposait une synchronisation vers une URL à configurer, \*\*supprimée de la refonte\*\* (pas de faux bouton). Phase 6 actuelle : import de catalogues documentés.

\- \*\*YouTube francophone\*\* : aucune chaîne n'a pu être vérifiée ; aucune n'est citée.

\- \*\*Ancienne app (BrewOS/)\*\* : cockpit néon, calculs dans le code sans sources, seed de catalogue écrit de mémoire (valeurs non vérifiées, par exemple Magnum 12-14 % d'alpha alors que le fabricant indique 11-16 %) : \*\*abandonnée\*\*, ne pas la réutiliser comme source de données.



\### 9.4 Divergences de données déjà notées

Voir §6 : température de l'US-05 selon la révision ; plages d'alpha de Magnum, Citra, Mosaic selon le fournisseur ; unité des huiles du Citra ambiguë ; extrait/humidité du Premium Pilsner interprétés minimum/maximum.



\---



\## 10. Questions ouvertes (à poser à l'utilisateur avant d'avancer)



1\. \*\*Pourquoi Android, et quel statut pour l'app iOS ?\*\* Suite en parallèle, abandon, ou simple extension ? \[Inconnu]

2\. \*\*Port ou nouveau départ ?\*\* Reprendre fidèlement la phase 1 et 2 en Kotlin, ou repartir de la feuille de route révisée ? \[Inconnu]

3\. \*\*Choix Android\*\* : version minimale d'Android, Jetpack Compose ou vues XML, base de données (Room ou autre), injection de dépendances, Kotlin Multiplatform pour partager le moteur de calcul avec iOS : rien n'est décidé. \[Inconnu]

4\. \*\*Matériel réel\*\* (§2.4) et \*\*expérience de brassage\*\* (§2.6).

5\. \*\*Validation de la phase 2 iOS\*\* (critères §8.1) et de la \*\*feuille de route révisée\*\* (§8.2).

6\. Où se trouve la dernière version du code (zip ou dépôt) et existe-t-il un dépôt Git ? \[Inconnu]

7\. Quelle est la \*\*TAC\*\* de l'eau d'Anglet ? Quels sont les \*\*produits exacts\*\* (malts, houblons, levure) et les \*\*acides alpha\*\* des lots ?

8\. L'ABV doit-il suivre `× 131,25` (cahier des charges de l'ancienne app) ou `× 131` ?



\---



\## 11. Documents non logiciels produits (pour mémoire)



Ces livrables existent mais ne sont pas liés au code. Ne pas les modifier sans demande.



\- \*\*Dossier de sponsoring Junior ISA\*\* (Claude Doc, \~2 pages), adressé à Emma Bossard et Anouk Millet : alliance ISA NUM × ISA BTP, tireuse connectée (ESP32, ESP-NOW), brassage BIAB au gaz, contreparties (tireuse gratuite pour les événements associatifs et caritatifs, logo, bilan financier), budget indicatif ≈ 530 € (fourchette 500-600 €), cadre légal (aucune revente d'alcool, dégustations gratuites encadrées). Lien : https://claude.ai/artifact/9fgp9psJMhAgsv83biCijG. Il décrit un brassage \*\*au gaz avec marmite 33 L\*\* : il n'a pas été mis à jour pour la VEVOR électrique ni pour le lot de 30 L.

\- \*\*Guide d'auto-formation « Du zéro à la pinte »\*\* (Claude Doc) : lots de 15 L en marmite 33 L, brassin à l'eau d'abord, déroulé H+0 à H+5, fermentation, fût Cornelius, hygiène, sécurité gaz. Lien : https://claude.ai/artifact/BEuMta4v95Tu1PBKVyHXze.

\- Rappel : le dossier initial pour le concours puis pour le BDE ont été remplacés par la version Junior ISA.



\---



\## 12. Reprise sur Android avec Kotlin dans Android Studio



\### 12.1 Ce qui est décidé et ce qui ne l'est pas

\- \*\*Décidé\*\* : l'utilisateur veut repartir sur Android avec Kotlin dans Android Studio. \[Validé : sa demande]

\- \*\*Non décidé\*\* : tout le reste (voir §10, questions 1 à 3). Ne choisis ni framework d'interface, ni base de données, ni structure de modules sans l'avoir confirmé.



\### 12.2 Ce qui se réutilise tel quel (indépendant de la plateforme)

1\. \*\*Le cahier des charges\*\* (§2) et les \*\*exigences de fiabilité\*\* (§1.2).

2\. \*\*Le catalogue `catalog.json`\*\*, son format (`CATALOG\_FORMAT.md`), ses données, ses sources et ses règles de validation. C'est du JSON : il peut être embarqué tel quel dans les ressources Android.

3\. \*\*Les règles de validation du catalogue\*\* (sources existantes, dates et URL obligatoires pour fabricant et bibliographie, note obligatoire pour une entrée indicative, plages cohérentes, identifiants uniques) : à retranscrire en Kotlin avec les mêmes tests.

4\. \*\*Les vecteurs de test numériques\*\* (§7.1) : à reprendre à l'identique pour valider le port de BrewCore.

5\. \*\*La recette Yuzu Haze\*\* (§2.3), l'eau d'Anglet (§2.5), les décisions et ADR (§5), la feuille de route (§8), le journal des sources (§6).

6\. \*\*Les textes d'interface en français\*\* (libellés, messages d'analyse, explications) présents dans le code Swift et les docs.



\### 12.3 Ce qui doit être réécrit

Tout le code Swift (SwiftUI, SwiftData, Swift Charts, UIKit) : les types, les vues, le stockage, les migrations, les notifications, l'haptique, la sélection de photo, le tri des résultats de recherche (insensible aux accents).



\### 12.4 Équivalences possibles à étudier \[Proposition, rien n'est décidé]

| Côté iOS | Piste Android à confirmer avec l'utilisateur |

| --- | --- |

| BrewCore (Swift, sans UI) | Module Kotlin pur (sans dépendance Android), testé avec JUnit |

| Domain | Module Kotlin pur (entités, règles, analyseur, recherche) |

| Data (SwiftData, JSON embarqué) | Base locale versionnée avec migrations testées ; JSON dans les ressources de l'app |

| Presentation (SwiftUI + ViewModels `@Observable`) | Interface déclarative ou vues + ViewModels exposant un état observable |

| Minuteurs en arrière-plan + notifications locales | Mécanisme à étudier et \*\*à valider sur appareil réel\*\* (contraintes d'arrière-plan d'Android) |

| `QuantityFormatter` | Formatage localisé (virgule décimale, espace insécable) avec tests |

| Retour haptique, sélection de photo | API Android correspondantes, à confirmer |



\### 12.5 Plan de reprise proposé \[Proposition, à faire valider]

Principe : même discipline qu'à l'origine (une phase à la fois, validée avant la suivante ; fiabilité des données ; tests ; compilation exécutée par Claude Code à chaque étape, ce qui était impossible en iOS).



0\. \*\*Cadrage\*\* : poser à l'utilisateur les questions du §10 ; confirmer le périmètre (port fidèle, ou reprise selon la feuille de route révisée).

1\. \*\*Récupération du contexte\*\* : obtenir le zip ou le dépôt de `BrewOS-v2` ; lire `docs/` (surtout ce fichier, `DECISIONS.md`, `ROADMAP\*.md`, `DATA\_SOURCES.md`, `CATALOG\_FORMAT.md`).

2\. \*\*Dépôt et projet Android\*\* : créer le dépôt Git et le projet Android Studio ; vérifier que le build et un test vide s'exécutent ; \*\*écrire dans la documentation les choix techniques réellement confirmés\*\*.

3\. \*\*Noyau de calcul (équivalent de BrewCore 0.2.0)\*\* : grandeurs et conversions, densité (Plato/SG), couleur, `ValueRange`, normalisation de texte, `GrainBillCalculator` avec `Explanation`, formatage français ; \*\*tests en premier\*\* avec les vecteurs du §7.1 ; exécuter les tests.

4\. \*\*Catalogue\*\* : chargement du `catalog.json`, validation, tests équivalents à `CatalogTests` et `CatalogValidatorTests` ; recontrôler que les valeurs du JSON n'ont pas changé.

5\. \*\*Profil local et unités\*\* (équivalent phase 1) : validation par l'utilisateur.

6\. \*\*Recettes, styles, analyse, recherche\*\* (équivalent phase 2) : validation par l'utilisateur.

7\. \*\*Ensuite seulement\*\* : phases suivantes selon la feuille de route que l'utilisateur aura validée (§8.2 ou une autre).



\### 12.6 Pièges à ne pas reproduire

\- Ne pas écrire de valeurs de catalogue de mémoire : \*\*toute valeur technique doit venir d'une source ouverte et datée\*\*, sinon elle reste absente ou « indicative ».

\- Ne pas imposer de valeur par défaut (absorption, évaporation, rendement, pH, température d'attaque, rinçage…) : tout vient du matériel mesuré, de la recette ou de l'utilisateur.

\- Ne pas afficher un bouton ou un écran sans fonction livrée.

\- Ne pas passer à la phase suivante sans validation de la précédente.

\- Ne pas confondre capacité nominale et volume utilisable ; anhydre et dihydraté ; pression manométrique et absolue ; mesuré et estimé.

\- Ne pas supposer que le garage a l'électricité, ni qu'il n'en a pas : voir §2.4.



\---



\## 13. Annexes



\### 13.1 Fichiers de documentation (`BrewOS-v2/docs/`)

| Fichier | Rôle |

| --- | --- |

| `ARCHITECTURE.md` | Couches, flux de données, stratégie de test (à jour jusqu'à la phase 2) |

| `DECISIONS.md` | ADR-001 à ADR-023 |

| `DESIGN\_SYSTEM.md` | Tokens et composants (palette ambre, espacements, typographie, mouvement) |

| `ROADMAP.md` | Feuille de route actuelle et critères de la phase 2 |

| `ROADMAP\_PROPOSITION.md` | Feuille de route révisée, non validée |

| `RESUME.md` | Résumé de reprise iOS (antérieur à ce document) |

| `CATALOG\_FORMAT.md` | Format et règles du `catalog.json` |

| `DATA\_SOURCES.md` | Journal de vérification des données |

| `HANDOFF\_CLAUDE\_CODE.md` | Ce document |



\### 13.2 Commandes iOS (si l'on revient sur iOS)

```

cd BrewOS-v2 \&\& xcodegen generate \&\& open BrewOS.xcodeproj

cd Packages/BrewCore \&\& swift test

xcodebuild test -project BrewOS.xcodeproj -scheme BrewOS -destination 'platform=iOS Simulator,name=iPhone 15'

```



\### 13.3 Liste des tests iOS existants

BrewCore : `UnitsTests`, `GravityColorTests`, `FormattingTests`, `FoundationTypesTests`, `ValueRangeAndSearchTests`, `GrainBillCalculatorTests`.

Application : `ProfileNameValidatorTests`, `ProfileStoreTests`, `SwiftDataUserProfileRepositoryTests`, `HomeViewModelTests`, `ProfileEditViewModelTests`, `UnitPreferencesViewModelTests`, `CatalogTests`, `CatalogValidatorTests`, `CatalogDetailBuilderTests`, `RecipeAnalyzerTests`, `GlobalSearchTests`, `SwiftDataRecipeRepositoryTests`, `SchemaMigrationTests`, `RecipeStoreTests`, `BuiltInRecipesTests`, `RecipeEditorViewModelTests`, `IngredientEditorViewModelTests`, `RecipeDetailViewModelTests`, `RecipeListViewModelTests`.



\### 13.4 Règles empiriques et seuils actuels de l'analyseur (à confirmer)

Part maximale de malts spéciaux : 20 % ; risque de colmatage à partir de 25 % de céréales à risque sans aide à la filtration. Le repère « risque de colmatage » du catalogue (blé, avoine) est \*\*indicatif\*\*.



\### 13.5 Dernier état de la conversation

La dernière demande de l'utilisateur est ce document de passation et la reprise sur Android. La dernière proposition en attente est `ROADMAP\_PROPOSITION.md` (aucune réponse de l'utilisateur à ce stade). La phase 2 iOS n'est pas validée. Aucune phase 3 n'a été commencée.

