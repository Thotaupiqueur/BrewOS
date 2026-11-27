# Feuille de route

| Phase | Contenu | État |
| --- | --- | --- |
| 1 | Fondations : BrewCore, architecture, navigation, design system, profil local | **Validée** (2026-11-20) |
| 2 | Catalogue sourcé, recettes, styles, analyse, recherche globale | **Livrée, en attente de validation** |
| 3 | Calculateurs : eau, malt, densité, houblons, levure, couleur, chimie de l'eau, carbonatation | À faire |
| 4 | Assistant de brassage, minuteurs, mesures, historique (et versions de recette) | À faire |
| 5 | Fermentation, ajouts, fûts, bouteilles | À faire |
| 6 | Encyclopédie, catalogue enrichi et sourcé, import/export JSON | À faire |
| 7 | Animations, accessibilité, optimisations | À faire |

On ne passe à la phase suivante qu'après validation de la phase en cours.

## Critères de validation de la phase 2

1. `swift test` dans `Packages/BrewCore` : tous les tests passent (version 0.2.0).
2. `xcodegen generate`, l'app compile ; ⌘U : tous les tests de `BrewOSTests` passent, y compris `SchemaMigrationTests` (migration V1 → V2) et `CatalogTests` (le JSON est bien dans le bundle).
3. Onglet **Recettes** : « Yuzu Haze » est présente et marquée « Préchargée ». Son détail affiche les quantités exactes (3,69 kg, 432 g, 768 g, 600 g, 180 g, 10,8 g, 21 g, 15 g), la provenance de chaque ingrédient, la répartition des céréales avec « Comment c'est calculé », et l'analyse (aucun avertissement, des informations).
4. Création d'une recette complète (volumes, procédé, ingrédients du catalogue et personnalisés) ; modification ; duplication ; favori ; suppression avec confirmation ; les données survivent à la fermeture de l'app.
5. Onglet **Documentation** : les 5 catégories du catalogue et les styles BJCP s'ouvrent ; chaque fiche indique ses sources, sa date de vérification, et liste ce que la source ne fournit pas. Les ingrédients génériques sont marqués « Indicatif · non vérifié ».
6. **Accueil** : la recherche trouve « citra », « pêche » (sans accent : « peche »), « hazy », « anglet » et ouvre la bonne fiche.
7. L'eau d'Anglet affiche les valeurs fournies et **n'affiche aucune alcalinité** (listée comme non renseignée).
8. Les unités des Réglages (gallons, °F, plato, SRM) changent l'affichage des recettes, des fiches et des styles.

## Points reportés (non oubliés)

- Image de recette, versions de recette (phase 4, avec les brassins), import/export (phase 6).
- Sels minéraux (composition chimique) et profils d'eau cibles : phase 3, avec la chimie de l'eau.
- Saisie dans les unités de l'utilisateur dans l'éditeur (aujourd'hui : unités de base L, °C, SG, indiquées sur chaque champ).
- Catalogue : seuls les ingrédients de Yuzu Haze et 4 styles sont inclus ; chaque ajout exige une source (voir `CATALOG_FORMAT.md`).

## Points repris de l'audit pour les phases suivantes

- VEVOR DM-N60 : capacité et caractéristiques à lire dans la documentation constructeur avant de les fixer (phase 3).
- Aucune constante de procédé figée : tout vient du profil de matériel ou de la recette.
- Tinseth + whirlpool : documenter le modèle thermique et ses hypothèses, désactivable.
- Chimie de l'eau : bicarbonates, magnésium, alcalinité, formes hydratées des sels, pH mesuré prioritaire.
