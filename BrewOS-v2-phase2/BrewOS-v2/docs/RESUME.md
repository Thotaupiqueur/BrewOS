# Reprise du développement : état et contexte

À lire (et à coller dans une nouvelle conversation) pour reprendre sans perdre le contexte.

## Projet
BrewOS : application iOS de brassage amateur (iOS 17, SwiftUI, SwiftData, Swift Charts, MVVM), refonte complète d'une première version jugée trop décorative. Priorités : fiabilité, pédagogie, expérience d'usage. Le design sert le logiciel.

## Exigences impératives (cahier des charges)
Pas de donnée technique inventée, pas de fausse API ni de faux bouton de synchronisation, pas de graphique de production avec des données fictives, pas de calcul dans les vues, formules documentées avec hypothèses, tests unitaires sur les calculs, pas de bouton décoratif ni d'écran factice. Une phase à la fois, validée avant la suivante.

## État
- Phase 1 validée. Phase 2 (catalogue sourcé, recettes, styles, analyse, recherche globale) livrée, en attente de validation : voir `ROADMAP.md` et ses critères.
- Documents clés : `DATA_SOURCES.md` (ce qui a été vérifié, où, quand), `CATALOG_FORMAT.md` (comment ajouter une entrée).
- Dossier racine : `BrewOS-v2/` (l'ancienne version `BrewOS/` n'est plus la référence).
- Décisions : `DECISIONS.md`. Architecture : `ARCHITECTURE.md`. Design : `DESIGN_SYSTEM.md`.

## Contexte de l'utilisateur utile à la suite
- Recette de référence : « Yuzu Haze » (Hazy Pale Ale) ; volume conditionné 18 L, fermenté ≈ 20 L ; Pilsner 3,690 kg, Munich Light 432 g, blé 768 g, flocons d'avoine 600 g, balles de riz 180 g ; Magnum 10,8 g ; Citra 21 g + 21 g, Mosaic 15 g + 15 g (whirlpool 78 °C 20 min + dry hop) ; US-05 ; empâtage 66,5 °C, mash-out 78 °C, ébullition 60 min ; fermentation 18-19 °C ; OG ≈ 1.055, FG ≈ 1.011-1.013.
- Profil matériel à préremplir : VEVOR DM-N60 (3000 W, panier à malt, pompe, serpentin). La capacité nominale (60 L dans le cahier des charges) est à vérifier dans la documentation constructeur.
- Le garage n'a pas d'électricité dans un autre projet de l'utilisateur (brassage au gaz) : ne pas supposer un seul mode de chauffe.
- Eau d'Anglet : Ca 42,2 / Mg 7,34 / Na 11,4 / SO₄ 26 / Cl 14 mg/L, pH 7,8, TH 14,1 °f ; alcalinité (TAC) non fournie.
- Limite connue : le code est écrit sans compilateur ; l'utilisateur compile et renvoie les erreurs.

## Règles de travail confirmées par l'utilisateur
Une phase à la fois, validée avant la suivante ; `BrewOSSchemaV1` ne se modifie jamais (nouvelle version + migration) ; aucune donnée technique inventée ; l'alcalinité (TAC) de l'eau d'Anglet reste non renseignée tant que l'utilisateur ne la fournit pas ; l'acide alpha d'un houblon se saisit depuis l'étiquette.

## Prochaine étape
Valider la phase 2 (critères dans `ROADMAP.md`), puis démarrer la phase 3 (calculateurs : eau, malt, densité, houblons, levure, couleur, chimie de l'eau, carbonatation). La phase 3 doit commencer par lire la documentation du VEVOR DM-N60.
