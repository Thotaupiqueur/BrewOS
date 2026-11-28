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
.\gradlew :data:connectedDebugAndroidTest :app:connectedDebugAndroidTest
```

## Contrôle de l'APK release

Les tests instrumentés tournent sur l'APK **debug** : ils ne détectent pas un plantage causé par R8 (voir A-021). Après un changement de dépendance ou de réglage de build, signer une copie avec la clé de debug, l'installer et la lancer :

```powershell
.\gradlew assembleRelease
$bt = (Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" | Select-Object -Last 1).FullName
& "$bt\apksigner.bat" sign --ks "$HOME\.android\debug.keystore" --ks-pass pass:android --out "$env:TEMP\brewos-release.apk" app\build\outputs\apk\release\app-release-unsigned.apk
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r "$env:TEMP\brewos-release.apk"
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

Les tests de fumée de `:core` et `:domain` vérifient qu'aucune classe Android n'est accessible ; celui de `:core` est conservé à côté des vrais tests comme garde-fou. Celui de `:data` vérifie seulement que les tests locaux s'exécutent. Depuis la Phase 3, `:app` a aussi des tests locaux.

## Résultats à la fin de la Phase 1 (2026-11-28)

`.\gradlew test assembleDebug assembleRelease assembleDebugAndroidTest lintDebug :core:lint :domain:lint --rerun-tasks` : réussi.

| Vérification | Résultat |
| --- | --- |
| Tests `:core` | 76 sur 76 (dont 1 test de fumée) |
| Tests `:domain` et `:data` (fumée) | 2 sur 2 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements |
| Tests sur appareil | Non relancés en Phase 1 |

## Résultats à la fin de la Phase 2 (2026-11-28)

La commande de vérification complète ci-dessus, avec `--rerun-tasks`, puis les tests sur appareil : réussi.

| Vérification | Résultat |
| --- | --- |
| Tests `:core` | 76 sur 76 |
| Tests `:domain` | 21 sur 21 (dont 1 test de fumée) |
| Tests `:data` | 31 sur 31 (dont 1 test de fumée) |
| Tests instrumentés `:data` et `:app`, émulateur API 37 | 1 sur 1 et 2 sur 2 |
| Catalogue dans les APK | Présent en debug et release ; empreinte vérifiée sur l'APK debug |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements |

**Non vérifié :** lecture du catalogue dans un build release (R8) sur appareil, car `:app` ne l'appelle pas encore ; exécution sur API 26 ; extraction Git neuve avec la règle de fins de ligne (seul `git check-attr` a été contrôlé).

## Résultats à la fin de la Phase 3 (2026-11-28)

`.\gradlew assembleDebug assembleRelease assembleDebugAndroidTest test lintDebug :core:lint :domain:lint --rerun-tasks`, puis les tests sur appareil : réussi. La tâche `clean` n'a pas pu être exécutée au premier passage (dossier verrouillé sous `app/build`). Après l'ajout des règles de sauvegarde (A-022), la vérification complète avec `clean` a réussi et les tests sur appareil ont été relancés ; le tableau donne ces derniers chiffres.

| Vérification | Résultat |
| --- | --- |
| Tests `:core` | 76 sur 76 |
| Tests `:domain` | 28 sur 28 |
| Tests locaux `:data` | 36 sur 36 |
| Tests locaux `:app` | 27 sur 27 |
| Tests instrumentés `:data`, émulateur API 37 | 6 sur 6 |
| Tests instrumentés `:app`, émulateur API 37 | 12 sur 12 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements (les mêmes catégories qu'avant) |
| APK release signé avec la clé de debug, émulateur API 37 | Démarrage ; °F, °P, thème sombre, puis nom et photo conservés après arrêt forcé ; thème clair et sélecteur de photos vus |

**Non vérifié :** API 26 à 36 (dont la photo et son orientation sur API 26) ; téléphone physique ; redémarrage de l'appareil (seul l'arrêt forcé de l'application a été essayé) ; écran d'échec de chargement sur appareil (logique couverte par les tests locaux) ; bandeau d'échec d'enregistrement à l'écran ; TalkBack, grandes tailles de police, mode paysage ; aperçus du thème dans Android Studio.

## Contrôle de l'exclusion de sauvegarde (A-022)

Sur l'émulateur : activer `adb shell bmgr enable true`, choisir `com.android.localtransport/.LocalTransport`, placer un témoin dans `files/` et un témoin de contrôle dans `shared_prefs/`, mettre l'application en arrière-plan (**sans arrêt forcé**, sinon la réponse est « Backup is not allowed »), puis `bmgr backupnow`, `pm clear`, `bmgr restore 1 <paquet>`. Le mode transfert s'active avec `settings put secure backup_local_transport_parameters 'is_device_transfer=true'`. Remettre ensuite le transport d'origine.

## Résultats à la fin de la Phase 4 (2026-11-28)

La commande de vérification complète (avec `clean` et `--rerun-tasks`), puis les tests sur appareil : réussi.

| Vérification | Résultat |
| --- | --- |
| Tests `:core` | 81 sur 81 |
| Tests `:domain` | 36 sur 36 |
| Tests locaux `:data` | 93 sur 93 |
| Tests locaux `:app` | 87 sur 87 |
| Tests instrumentés `:data`, émulateur API 37 | 14 sur 14 |
| Tests instrumentés `:app`, émulateur API 37 | 22 sur 22 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements (les mêmes qu'à la Phase 3) |
| APK release, mise à niveau depuis l'APK release de la Phase 3 | Préférence °F conservée, Yuzu Haze ajoutée |
| APK release, parcours | Détail et analyse, eau d'Anglet, refus d'un fichier HTTPS qui n'est pas un catalogue (`https://example.com/`), recette créée conservée après arrêt forcé, éditeur, thème sombre ; aucun plantage relevé |

**Non vérifié :** synchronisation réussie avec un vrai serveur (le succès n'est couvert que par les tests locaux, avec un téléchargement simulé) ; API 26 à 36 ; téléphone physique ; TalkBack, grandes polices, paysage ; ouverture d'une source dans le navigateur ; reprise après fermeture du processus par le système ; listes longues (le catalogue est petit).

Après un changement de schéma Room, le premier `connectedDebugAndroidTest` peut ne pas encore embarquer le nouveau fichier de schéma : relancer la commande.

## Résultats après le brassage complet (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Référence avant modification (après l'ajout de `core/src`) : build debug et release, tests, lint | Réussi, 297 sur 297 |
| Vérification complète avec `clean` et `--rerun-tasks` | Réussi |
| Tests `:core` | 135 sur 135 |
| Tests `:domain` | 65 sur 65 |
| Tests locaux `:data` | 109 sur 109 |
| Tests locaux `:app` | 110 sur 110 |
| Tests instrumentés `:data`, émulateur API 37 | 17 sur 17 |
| Tests instrumentés `:app`, émulateur API 37 | 27 sur 27 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements (les mêmes qu'avant) |
| APK release, Hub'Eau réel (code INSEE 35238) | Recherche et import réussis après correction du paramètre `annee` ; valeurs identiques à une lecture directe |
| APK release, eau et brassin | Conservés après arrêt forcé |
| APK release, export, effacement des données, restauration, redémarrage | Brassin et eau retrouvés |
| APK release, mise à niveau depuis l'APK release du commit de la Phase 4 | Recette dupliquée conservée, aucun plantage relevé |

**Non vérifié :** API 26 à 36 (dont le sélecteur de fichiers et `java.util.Base64` sur API 26) ; téléphone physique ; TalkBack, grandes polices, paysage, thème sombre sur les nouveaux écrans ; recherche Hub'Eau par nom sur appareil ; minuteur sur une durée longue réelle ; saisie du matériel, calculs complets, sels et recalibrage sur l'APK release (couverts par les tests locaux et, en partie, par les tests sur appareil en debug) ; exactitude des calculs face à un brassin réel.

L'APK release n'est pas couvert par les tests instrumentés : refaire le contrôle après tout changement des documents JSON (R8).

## Résultats après la configuration au premier lancement (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Avant le commit de l'icône et du démarrage (A-036) : vérification complète | Réussie, 419 tests locaux et 44 sur appareil ; APK release lancé, icône vue dans la fiche système |
| Vérification complète avec `clean` et `--rerun-tasks` | Réussie |
| Tests `:core` | 135 sur 135 |
| Tests `:domain` | 68 sur 68 |
| Tests locaux `:data` | 112 sur 112 |
| Tests locaux `:app` | 131 sur 131 |
| Tests instrumentés `:data`, émulateur API 37 | 18 sur 18 |
| Tests instrumentés `:app`, émulateur API 37 | 31 sur 31 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements (versions disponibles et dossier `mipmap-anydpi-v26`) |
| APK release, mise à niveau depuis l'APK release d'A-036 | Pas d'assistant ; nom et préférence °F conservés |
| APK release, première installation | Assistant complet avec photo, recherche Hub'Eau réelle (INSEE 35238) et matériel ; conservé après arrêt forcé |
| APK release, export, effacement, assistant passé, restauration | Fichier version 2 ; nom de brasserie et eau retrouvés après arrêt forcé |

Le parcours sur l'APK release a révélé un chevauchement de textes au récapitulatif avec un nom d'eau long, qu'aucun test ne détectait : corrigé et revu sur le même écran. Une faute d'accord (« Aucun » pour la photo et l'eau) a ensuite été corrigée.

**Non vérifié :** API 26 à 36 ; téléphone physique ; TalkBack, grandes polices, paysage et rotation pendant l'assistant ; thème sombre sur l'assistant ; fermeture du processus par le système pendant l'assistant ; écrans d'échec d'enregistrement de l'assistant (logique couverte par les tests locaux) ; restauration d'une sauvegarde version 1 sur appareil (couverte par les tests locaux).

## Mettre à jour les houblons de listehoublon.fr

Télécharger le fichier JSON indiqué sur <https://listehoublon.fr/donnees/>, hors du dépôt, puis :

```powershell
python -X utf8 tools\import_listehoublon.py <chemin>\listehoublon-varietes.json --collected-on AAAA-MM-JJ
```

Relire les différences, la licence et le journal de la source, lancer les tests, puis mettre à jour l'empreinte et les effectifs dans `OpenHopsTest`, `PackagedCatalogTest` et A-040. La liste des variétés écartées est dans le script. Un identifiant publié ne doit pas disparaître : des recettes peuvent y faire référence, et **aucun test ne le contrôle encore** pour ce fichier.

## Résultats après l'eau censurée et les données ouvertes (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Avant le commit de la configuration au premier lancement : vérification complète avec `clean` et `--rerun-tasks` | Réussie, 446 tests locaux et 49 sur émulateur |
| Vérification complète avec `clean` et `--rerun-tasks` | Réussie |
| Tests `:core` | 135 sur 135 |
| Tests `:domain` | 75 sur 75 |
| Tests locaux `:data` | 134 sur 134 |
| Tests locaux `:app` | 138 sur 138 |
| Tests instrumentés `:data`, émulateur API 37 | 19 sur 19 |
| Tests instrumentés `:app`, émulateur API 37 | 33 sur 33 |
| Lint `:core`, `:domain`, `:data` | Aucun problème |
| Lint `:app` | 0 erreur, 5 avertissements (comme avant) |
| APK release, mise à niveau depuis l'APK release du commit `a4e895f` | Eau de Rennes importée par l'ancienne version relue après mise à niveau |
| APK release, Hub'Eau réel (INSEE 73109) | Chlorures « sous le seuil (<0,50) » ; eau enregistrée, relue après arrêt forcé |
| APK release, fiche Strisselspalt | Plages, licence, date de collecte, « Date de vérification : aucune » ; journal des plantages vide |

Pendant ce contrôle, le vrai service Hub'Eau a dépassé le délai une fois (avec l'ancienne version) ; une lecture directe de l'API a aussi reçu un 502. L'application signale l'échec et permet de réessayer ; elle ne réessaie pas d'elle-même.

**Non vérifié :** API 26 à 36 ; téléphone physique ; TalkBack, grandes polices, paysage, thème sombre sur les nouveaux écrans ; rotation avec la fenêtre de choix ouverte ; sélection avec recherche d'un houblon sur l'APK release (couverte par un test instrumenté en debug) ; durée de chargement du catalogue élargi (non mesurée) ; restauration sur appareil d'une sauvegarde version 2 ou 3 contenant un import (couverte par les tests locaux) ; exactitude des valeurs de listehoublon face aux fiches des obtenteurs.
