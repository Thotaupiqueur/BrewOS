# Format du catalogue (`BrewOS/Resources/Catalog/catalog.json`)

Le catalogue est un fichier JSON embarqué, **en lecture seule**, chargé et validé au démarrage (`BundledCatalogRepository` + `CatalogValidator`).
Un catalogue qui ne respecte pas les règles ci-dessous n'est pas chargé : l'application l'indique au lieu d'inventer des données.

## Structure

```json
{
  "schemaVersion": 1,
  "catalogVersion": "2026-11-20.1",
  "sources": { "<sourceId>": { "title", "reference?", "url?", "verifiedOn?", "reliability" } },
  "malts": [], "hops": [], "yeasts": [], "additives": [], "waterProfiles": [], "styles": []
}
```

## Sources

| Champ | Règle |
| --- | --- |
| `reliability` | `manufacturer`, `bibliographic`, `indicative` ou `userEntered` |
| `verifiedOn` | « AAAA-MM-JJ » (UTC). **Obligatoire** pour `manufacturer` et `bibliographic` |
| `url` | **Obligatoire** pour `manufacturer` et `bibliographic` |
| `reference` | Ce qui a été lu dans la source, les limites (copie d'un revendeur, unité ambiguë…) |

## Entrées

- `id` unique dans tout le catalogue ; stable (les recettes y font référence).
- `sourceIds` : au moins une source existante. La fiabilité affichée est celle de la source la **plus faible**.
- Toute valeur que la source ne fournit pas est **absente** (jamais estimée). L'app la liste sous « Non renseigné ».
- Une entrée dont la fiabilité est `indicative` **doit** avoir une `dataNotes` qui explique l'origine des données.
- Plages : `{ "min": x, "max": y }` ; une borne peut manquer (`{ "min": 80.5 }` = « au moins 80,5 »). `min ≤ max`, valeurs ≥ 0.
- `dataNotes` : divergences entre sources, interprétations, limites. À lire avant d'utiliser une valeur.

## Champs par type

| Type | Champs |
| --- | --- |
| `malts` | `name`, `maker?`, `category`, `colorEBC?`, `extractDryBasisPercent?`, `moisturePercent?`, `kolbachIndexPercent?`, `diastaticPowerWK?`, `usageNotes?`, `tags` |
| `hops` | `name`, `origin?`, `alphaAcidPercent?`, `betaAcidPercent?`, `cohumulonePercentOfAlpha?`, `totalOilMlPer100g?`, `aromaDescriptors` |
| `yeasts` | `name`, `maker?`, `type`, `form`, `fermentationTemperatureC?`, `apparentAttenuationPercent?`, `flocculation?`, `dosageGramsPerHectoliter?` |
| `additives` | `name`, `category`, `usageNotes?` |
| `waterProfiles` | `name`, `calciumMgPerL?`, `magnesiumMgPerL?`, `sodiumMgPerL?`, `sulfateMgPerL?`, `chlorideMgPerL?`, `bicarbonateMgPerL?`, `ph?`, `totalHardnessFrenchDegrees?`, `alkalinityFrenchDegrees?`, `residualChlorineMgPerL?` |
| `styles` | `code`, `name`, `category`, `originalGravity`, `finalGravity`, `ibu`, `srm`, `abvPercent` (toutes obligatoires) |

Les `tags` de malts (`filtration-risk`, `filtration-aid`) sont des repères **indicatifs** utilisés par les règles empiriques de l'analyse.

## Ajouter une entrée

1. Ouvrir la fiche du fabricant (ou la norme) et noter l'URL et la date.
2. Ajouter la source dans `sources` (avec `verifiedOn`).
3. Ajouter l'entrée avec uniquement les valeurs lues. Noter dans `dataNotes` toute interprétation.
4. Lancer `CatalogTests` : le validateur refuse toute entrée sans source ou incohérente.
