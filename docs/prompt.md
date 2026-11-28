1\. Oui, je valide la Phase 0.

2\. Oui, supprime `colors.xml` qui ne sert plus, vérifie que le build et les tests restent verts, puis commite proprement toute la Phase 0 sur la branche `android` (avec un message de commit en anglais).

3\. Passe ensuite à la Phase 1 (cœur de calcul dans le module pur `:core`, en approche tests d'abord — TDD), étapes 1.1 à 1.6 une par une en vérifiant `.\\gradlew test` à chaque étape :

\- 1.1 : Unités de volume, masse, température et pression (valeurs exactes de conversion selon la référence iOS §7.1).

\- 1.2 : Densité (SG et °Plato), couleur (EBC / SRM), plages de valeurs et préférences d'unités.

\- 1.3 : Provenance des données, types de mesures, erreurs de validation, explications détaillées et contrat `CalculationResult` (`Computed` / `NonCalculable` listant toutes les entrées manquantes).

\- 1.4 : Formateur français (virgule décimale, espace insécable, point conservé pour la densité SG, règles d'arrondi).

\- 1.5 : Normalisation de texte insensible aux accents, apostrophes et espaces.

\- 1.6 : Calculateur de grain (`GrainBillCalculator`) avec correction du bug de formatage français (67,2 % au lieu de 67.2 %) et tests sur cas nominaux, invalides et incomplets.



Arrête-toi à la fin de la Phase 1 et présente-moi le bilan des tests avant de toucher à `:domain` ou `:data`.

