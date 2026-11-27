\# BrewOS — contexte du projet



\## Objectif

BrewOS est une application tout-en-un de brassage amateur. Elle doit permettre de créer et adapter des recettes selon l’équipement, calculer les paramètres de brassage, guider l’utilisateur pendant les étapes, puis suivre fermentation et conditionnement.



\## Décision actuelle

Le développement cible désormais Android. L’application iOS existante reste une référence fonctionnelle et documentaire ; ne la modifie pas et ne la supprime pas sans demande explicite.



\## Avant de coder

1\. Inspecte le dépôt, les fichiers de documentation, la roadmap, le code existant et les tests.

2\. Présente un audit bref : ce qui existe, ce qui fonctionne, les problèmes connus et ce qui manque.

3\. Propose une architecture Android native et un plan de migration progressif.

4\. Attends ma validation avant de modifier les fichiers ou de générer l’application.



\## Règles de travail

\- Travaille sur la branche Git `android`.

\- Avance une phase à la fois, avec des changements ciblés.

\- Ne réécris pas tout le projet pour une petite fonctionnalité.

\- Ne supprime et ne déplace aucun fichier sans expliquer pourquoi et obtenir mon accord.

\- Ne prétends pas qu’une fonctionnalité fonctionne si elle n’a pas été vérifiée.

\- N’invente pas de données de brassage, de valeurs de catalogue ou de résultats de calcul.

\- Rends explicites les hypothèses et les données manquantes.

\- Ajoute ou adapte les tests pour les calculs et les comportements importants.

\- Lance les vérifications pertinentes avant de déclarer une phase terminée.

\- À la fin de chaque phase, résume les fichiers modifiés, les tests effectués, les résultats et les prochaines étapes.



\## Git

Avant une modification importante, vérifie la branche et l’état du dépôt.

Ne fais jamais de commit, de push, de reset ou de suppression de branche sans me le demander.

