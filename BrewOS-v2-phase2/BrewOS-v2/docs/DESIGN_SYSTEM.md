# Design system BrewOS

Principe : une application sobre, technique et native. Le design sert le logiciel.

## Tokens (`Presentation/DesignSystem`)

| Token | Fichier | Valeurs |
| --- | --- | --- |
| Accent ambre | `Palette.swift` | Clair `#9A5B14` (contraste ≥ 4,5:1 sur blanc), sombre `#E0A04A` |
| Couleurs système | `Palette.swift` | fond, surface, séparateur, positif, attention, critique : couleurs UIKit sémantiques (clair/sombre automatiques) |
| Espacements | `Spacing.swift` | 4, 8, 12, 16, 24, 32 pt |
| Rayons | `Spacing.swift` | 4 pt (échantillons), 10 pt (rare) |
| Typographie | `Typography.swift` | Styles de texte système ; chiffres tabulaires pour les mesures |
| Mouvement | `Motion.swift` | `standard` (0,25 s), `emphasized` (ressort) ; coupés si « Réduire les animations » |
| Haptique | `Haptics.swift` | sélection, succès ; désactivable dans le profil |

## Composants

| Composant | Usage |
| --- | --- |
| `MeasureRow` | Ligne libellé + valeur tabulaire (paramètres, mesures) |
| `RangeScale` | Instrument : échelle graduée, zone cible, repère animé |
| `BeerSwatch` + `BeerColorRenderer` | Échantillon de couleur de bière (estimation visuelle, jamais une mesure) |
| `Callout` | Explication pédagogique (filet d'accent, titre, texte) |
| `AvatarView` | Photo ou initiales |
| `PhaseUnavailableView` | Section non encore livrée, sans action factice |
| `ProvenanceBadge` / `SourceRows` | Origine d'une donnée : fabricant, bibliographie, saisie utilisateur ; « Indicatif » toujours en orange ; liste des sources avec lien et date |
| `ValidationIssueRow` | Un constat d'analyse : gravité, explication, correction possible |
| `ExplanationView` | « Comment c'est calculé » : formule, étapes, hypothèses, limites (repliée par défaut) |

## Règles

- Les listes sont des `List`/`Form` natifs. Un composant ressemble à sa fonction : liste = liste, instrument = instrument.
- La couleur de la bière est le seul accent. Pas de néon, de verre systématique, de dégradé décoratif, de cartes imbriquées, de boutons en pilule.
- Toute valeur affichée passe par `QuantityFormatter` (unités de l'utilisateur).
- Accessibilité : Dynamic Type via les styles système, éléments VoiceOver combinés, zones tactiles ≥ 44 pt, contrastes vérifiés pour l'accent.
- La galerie (Profil et réglages ▸ Développement ▸ Design system) montre chaque token et composant ; ses valeurs sont des exemples d'illustration.

## Règles ajoutées en phase 2

- Une donnée indicative n'est jamais présentée comme une mesure : badge orange « Indicatif · non vérifié ».
- Une valeur absente s'écrit « Non défini » (paramètre de recette) ou est listée « Non renseigné par la source » (catalogue) ; jamais un zéro ni une valeur moyenne.
- Un constat d'analyse explique le problème et propose une correction ; les règles empiriques le disent.
