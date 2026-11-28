# BrewOS Android : commandes et vérifications

## Préparation (PowerShell)

`JAVA_HOME` n'est pas défini sur le poste. Pour la session en cours :

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

Le chemin du SDK vient de `local.properties` (non versionné).

## Vérification complète

```powershell
.\gradlew clean assembleDebug assembleRelease assembleDebugAndroidTest :core:test :domain:test testDebugUnitTest lintDebug :core:lint :domain:lint
```

`testDebugUnitTest` seul ne lance **pas** les tests de `:core` et `:domain` : leur tâche est `test`.

## Tests sur appareil ou émulateur

Démarrer l'AVD `Medium_Phone_API_37.0`, puis :

```powershell
.\gradlew :app:connectedDebugAndroidTest
```

## Rapports

- Lint de l'app et de ses dépendances : `app/build/reports/lint-results-debug.html`
- Tests locaux : `<module>/build/reports/tests/`
- Tests sur appareil : `app/build/reports/androidTests/`

## Résultats de référence à la fin de la Phase 0 (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Modèle intact, avant modification : build debug et release, 1 test, lint | Réussi |
| Build debug, release (R8) et APK de test | Réussi |
| Tests locaux `:core`, `:domain`, `:data` | 3 sur 3 |
| Tests instrumentés `:app`, émulateur API 37 | 2 sur 2 |
| APK release (copie signée avec la clé de debug) : démarrage sur API 37 | Écran affiché, aucun crash relevé |
| Lint | 0 erreur, 5 avertissements sur `:app` (voir ci-dessous) |

Avertissements : 4 versions plus récentes signalées (AGP ou dépendances), 1 dossier `mipmap-anydpi-v26` rendu superflu par `minSdk` 26.

**Non vérifié :** exécution sur un appareil Android 8.0 (API 26), sur un téléphone physique, et en thème sombre.

## Tests de fumée

Les tests de fumée de `:core` et `:domain` vérifient qu'aucune classe Android n'est accessible ; celui de `:core` est conservé à côté des vrais tests comme garde-fou. Celui de `:data` vérifie seulement que les tests locaux s'exécutent. `:app` n'a pas de test local, seulement des tests instrumentés.

## Résultats à la fin de la Phase 1 (2026-11-28)

`.\gradlew test assembleDebug assembleRelease assembleDebugAndroidTest lintDebug :core:lint :domain:lint --rerun-tasks` : réussi.

| Vérification | Résultat |
| --- | --- |
| Tests `:core` | 76 sur 76 (dont 1 test de fumée) |
| Tests `:domain` et `:data` (fumée) | 2 sur 2 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements |
| Tests sur appareil | Non relancés en Phase 1 |
