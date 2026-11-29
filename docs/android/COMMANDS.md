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

## Résultats de la P1 : thème et badges (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Tests avant modification (`:core`, `:domain`, `testDebugUnitTest`) | Réussis |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements (comme avant) |
| Tests `:core` / `:domain` / `:data` locaux | 135 / 75 / 134 |
| Tests locaux `:app` | 149 sur 149 (11 nouveaux : badges, couleurs, formes, typographie) |
| Tests instrumentés `:data` / `:app`, émulateur API 37 | 19 sur 19 / 33 sur 33 |
| APK debug, émulateur : catégorie, fiche en clair et en sombre | Badges lisibles, volet replié puis déplié |

La phrase résumée du volet a été reformulée après la capture (elle disait « Indicatives » sur une fiche fabricant vérifiée) ; seul ce texte a changé.

**Non vérifié :** TalkBack (description des badges), grandes polices, paysage ; APK release.

## Résultats de la P2 : indicateur et animations (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements |
| Tests locaux `:app` | 155 sur 155 (6 nouveaux : `BeerFillTest`) |
| Tests instrumentés `:data` / `:app` | 19 sur 19 / 33 sur 33, puis `BeerFillIndicatorTest` (nouveau, annonce indéterminée) réussi seul |
| APK debug : synchronisation vers une adresse injoignable | Verre animé (liquide, mousse, bulles) avec « Téléchargement en cours… » |

**Non vérifié :** rendu avec les animations désactivées sur appareil (couvert par le test local de `BeerFill`) ; transitions et étape terminée sur appareil ; fluidité sur un appareil lent.

## Résultats de la P3 : éditeur en onglets (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements (une chaîne devenue inutile, `editor_ingredients`, retirée) |
| Tests locaux `:app` | 161 sur 161 (`EditorSectionTest`, ajout depuis un onglet) |
| Tests instrumentés `:data` / `:app` | 19 sur 19 / 35 sur 35 (création adaptée aux onglets ; erreur comptée sur un autre onglet) |
| APK debug : Yuzu Haze, onglet Houblons | Houblons, autres ingrédients et ébullition affichés en cartes |

**Non vérifié :** onglets en grande police et en paysage ; TalkBack sur les pastilles d'erreur.

## Résultats de la P4 : levure détaillée (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 77 / 138 / 169 (nouveaux : `YeastPitchCalculatorTest`, taux dans l'estimateur, aller-retour et versions de sauvegarde, brouillon et fiche de levure) |
| Tests instrumentés `:data` / `:app` | 20 sur 20 (migration 4 → 5) / 36 sur 36 (saisie d'une levure) |
| APK release signé avec la clé de debug, installation neuve | Yuzu Haze, « Calculs et brassage » : carte du taux non calculable avec ses manques ; journal des plantages vide |

**Non vérifié :** mise à niveau d'une base v4 réelle par l'APK release (la migration est couverte par le test sur appareil) ; restauration sur appareil d'une sauvegarde version 4 ; saisie de la date avec le clavier d'un téléphone physique.

## Résultats de la P5 : fichiers d'échange (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 84 / 146 / 177 (fusion, format d'échange, ViewModel) |
| Tests instrumentés `:data` / `:app` | 22 sur 22 (import en copie, import en échec sans effet) / 37 sur 37 (export depuis la fiche) |
| APK release, installation neuve : export de Yuzu Haze par le sélecteur Android, puis réimport | Fichier `brewos-recettes-2026-11-28.json` écrit ; confirmation « 1 élément en copie » ; « Yuzu Haze (importée) » ajoutée, l'originale reste préchargée |
| APK release : import d'une sauvegarde **version 1** d'une session antérieure | Lue ; 1 recette, 1 eau, 1 brassin proposés ; ajoutés en copie si besoin ; profil non remplacé ; journal des plantages vide |

**Non vérifié :** import d'un fichier venant d'un autre appareil ou de Google Drive ; fichiers de plus de quelques kilo-octets ; remplacement du profil sur appareil (couvert par les tests locaux).

## Résultats de la P6 : progression et défauts (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 91 / 148 / 179 (progression, défauts, sauvegarde v5, enregistreur des dates) |
| Tests instrumentés `:data` / `:app` | 22 sur 22 / 38 sur 38. Au premier passage, `BrewFlowTest.aBrewKeepsOnlyTheMeasurementsThatWereTyped` a échoué **à la fermeture de l'activité de test** (« Activity never becomes requested state DESTROYED »), pas sur une assertion ; la classe seule puis la suite complète relancées ont réussi |
| APK release, installation neuve, import d'une ancienne sauvegarde | Progression : niveau 3, « Première recette » et « Premier brassin » obtenus le 28 novembre 2026 ; journal des plantages vide |

**Non vérifié :** choix du matériel par défaut puis ouverture des calculs d'une recette sur appareil (couvert par le test local d'`initialSettings`) ; animation de rebond sur appareil ; badge qui disparaît puis revient sur appareil.

## Résultats de la P7 : sources ouvertes (2026-11-28)

Phase de recherche : **aucun fichier de code ni de catalogue modifié**, donc pas de nouvelle compilation ; la dernière vérification complète est celle de la P6. Recoupement d'une fiche de `open-brewing-data` avec le PDF du fabricant : concordant (A-047).

## Résultats : données ODbL recoupées, emblèmes et sons (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint | Réussis ; lint `:app` 0 erreur, 5 avertissements (un avertissement `UseKtx` apparu, corrigé) |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 91 / 152 / 189 (`OpenBrewingDataTest`, `EmblemStyleTest`, `SoundEffectsTest`, enregistreur et son) |
| Tests instrumentés `:data` / `:app` | 23 sur 23 (fichier ODbL dans l'APK) / 40 sur 40 (règles repliées, interrupteur Sons) |
| APK release : Progression en clair et en sombre, Brassage vide | Médailles débloquées et verrouillées distinctes, carte de rang, scène de brassage ; journal des plantages vide. Le petit houblon de la médaille de rang chevauchait le chiffre : corrigé, revu sur l'APK debug |

**Non vérifié :** **écoute réelle des sons** (l'émulateur n'a pas été écouté ; seule la forme d'onde est testée) ; comportement en Ne pas déranger et en mode vibreur sur un appareil ; son au déblocage d'un badge sur appareil ; TalkBack sur les médailles ; grandes polices sur la grille de badges.

## Tests instrumentés : un seul appareil

Si un téléphone personnel est branché ou appairé, `connectedDebugAndroidTest` installe et lance les tests **sur tous les appareils**. Pour n'utiliser que l'émulateur :

```powershell
$env:ANDROID_SERIAL = "emulator-5554"
```

Pour une seule classe : `-Pandroid.testInstrumentationRunnerArguments.class=dev.thotaupiqueur.brewos.HomeFlowTest`. **Une liste séparée par des virgules n'a lancé que la première classe** depuis PowerShell : lancer les classes une par une.

## Résultats de la refonte visuelle, Phase 1 (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| Build debug, release, APK de test ; lint (avec `--rerun-tasks`) | Réussis ; lint `:app` 0 erreur, 5 avertissements (les mêmes qu'avant ; 5 chaînes devenues inutiles retirées) |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 91 / 152 / 209 (nouveaux : `RecipeVitalsTest`, `GlassGeometryTest`, `HomePresentationTest`, `HomeContentTest`) |
| Tests instrumentés `:app`, suite complète, émulateur API 37 | 43 sur 44. Échec : `SetupFlowTest.theWholeSetupCanBeSkippedAndIsNotShownAgain`, **à la fermeture de l'activité** (« Activity never becomes requested state DESTROYED »), pas sur une assertion, comme en P6. `SetupFlowTest` seul : 3 sur 3 |
| Après la dernière retouche des cartes : `HomeFlowTest`, `RecipeFlowTest`, `LaunchSmokeTest` relancés | 3 / 10 / 2, réussis |
| APK debug sur l'émulateur (données existantes), thème clair | Accueil, liste et fiche de recette, Profil, Brassage vus. Corrigés après capture : valeurs clés trop serrées dans la carte de liste, « Nouvelle recette » tronqué, titre « Recettes » pendant le chargement de l'accueil |

Pendant la suite complète, l'émulateur a redémarré une fois (après la fin des tests).

**Non vérifié :** APK release (aucune dépendance ni réglage de build modifié) ; thème sombre ; brassin en cours à l'écran (verre partiellement rempli, prochaine action : couvert par les tests locaux) ; couleur estimée réelle d'un verre (aucune recette de l'émulateur n'a de valeurs de lot sourcées) ; TalkBack, grandes polices, paysage ; tests instrumentés de `:data` (non touché) ; téléphone physique.

## Résultats de la refonte visuelle, Phase 2 (2026-11-28)

| Vérification | Résultat |
| --- | --- |
| `assembleDebug assembleRelease assembleDebugAndroidTest :core:test :domain:test :data:testDebugUnitTest :app:testDebugUnitTest lintDebug :core:lint :domain:lint` | Réussi |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 91 / 152 / 225 (nouveaux : `BrewProgressTest`, `FermentationSeriesTest`, `BrewPaletteTest`) |
| Lint `:app` | 0 erreur ; 2 avertissements `ModifierParameter` introduits puis corrigés ; restent les 5 avertissements connus |
| Tests instrumentés `:app`, suite complète, émulateur API 37 (`ANDROID_SERIAL=emulator-5554`) | 47 sur 48 ; échec dans le nouveau `EditorialComponentsTest` (légende du graphique masquée à TalkBack) corrigé, classe relancée : 4 sur 4 |
| APK debug sur l'émulateur, thème clair, données neuves | Accueil, liste, fiche, profil vus. Corrigé après capture : verre de la fiche sous le houblon gravé, double filet sous les compteurs du profil |

**Non vérifié :** la courbe de fermentation et le rail avec un vrai brassin à l'écran (aucun brassin sur l'émulateur ; couverts par les tests locaux et instrumentés de composants) ; thème sombre ; animation désactivée sur appareil ; TalkBack, grandes polices, paysage ; APK release lancé ; téléphone physique (non utilisé : `connectedDebugAndroidTest` désinstalle l'app). Après les deux dernières retouches (fiche, profil), seuls les tests locaux, le lint et `RecipeFlowTest`, `SettingsFlowTest`, `HomeFlowTest` ont été relancés (réussis), pas la suite instrumentée complète.

### Vérification finale de la Phase 2, avant commit (2026-11-28)

Après la validation d'A-050 à A-056 et le passage du chiffre clé sur une ligne (`VitalsRow` : taille automatique de 22 à 14 sp, « 5,5 à 5,8 % » tient sur une ligne dans l'en-tête de l'accueil et de la fiche, vu sur l'émulateur).

| Vérification | Résultat |
| --- | --- |
| `clean assembleDebug assembleRelease assembleDebugAndroidTest :core:test :domain:test :data:testDebugUnitTest :app:testDebugUnitTest lintDebug :core:lint :domain:lint` (avec `--rerun-tasks`) | Réussi |
| Tests `:core` / `:domain` / `:data` / `:app` locaux | 143 / 91 / 152 / 225, aucun échec |
| Lint `:app` | 0 erreur, 5 avertissements connus (versions AGP et BOM, dossier `mipmap-anydpi-v26`) |
| Tests instrumentés **complets**, émulateur API 37 (`ANDROID_SERIAL=emulator-5554`) | `:data` 23 sur 23 ; `:app` 48 sur 48 |

**Non vérifié :** téléphone physique, thème sombre, animations désactivées, TalkBack, grandes polices, paysage, APK release lancé ; brassin réel avec relevés à l'écran.

## Émulateur bloqué pendant les tests

`connectedDebugAndroidTest` peut afficher `BUILD SUCCESSFUL` **sans avoir lancé de test** quand les services de l'émulateur sont tombés (`cmd: Can't find service: package` dans la sortie, aucun fichier XML de résultats). Toujours compter les résultats dans `<module>/build/outputs/androidTest-results/connected/debug/*.xml`. Redémarrer alors l'émulateur seul (`adb -s emulator-5554 reboot`) et relancer avec `--rerun-tasks`.

## Résultats : accueil simplifié, liste et profil (A-059, A-060, 2026-11-28)

| Vérification | Résultat |
| --- | --- |
| `assembleDebug assembleRelease assembleDebugAndroidTest :core:test :domain:test testDebugUnitTest lintDebug :core:lint :domain:lint` | Réussi |
| Tests locaux `:core` / `:domain` / `:data` / `:app` | 143 / 91 / 152 / 230, aucun échec |
| Lint `:app` | 0 erreur, 5 avertissements connus (versions AGP et dépendance, dossier `mipmap-anydpi-v26`) |
| Tests instrumentés **complets**, `ANDROID_SERIAL=emulator-5554`, dernier passage (`--rerun-tasks`) | `:data` 23 sur 23 ; `:app` 53 sur 53 |

Premier passage instrumenté : 2 échecs dans `LabelElementsTest`, dont un à la fermeture de l'activité (« Activity never becomes requested state DESTROYED », comme en P6), l'autre sans message. L'émulateur a ensuite perdu ses services ; après redémarrage, la suite complète a réussi.

APK debug sur l'émulateur : accueil sans recette, avec recette et avec brassin en cours ; liste (cartes des deux tons), fiche et profil. Thème clair ; thème sombre vu sur l'accueil, la liste et le profil. Densité 480 dpi (360 × 800 dp) : les trois entrées de l'accueil restent visibles sans défiler.

**ANR observé sur l'émulateur :** une fois « BrewOS ne répond pas » au démarrage, avec le brassin en cours. La trace montre le fil principal actif dans la première composition de l'accueil, l'essentiel de son temps dans le noyau ; le compositeur graphique, `system_server` et SystemUI étaient saturés de même, et au repos l'application ne redessinait rien. Après redémarrage, le Pixel Launcher a eu le même message ; ensuite, la navigation entre les onglets s'est faite sans ANR. La lenteur est attribuée à l'émulateur, **sans mesure sur un appareil réel**.

**Non vérifié :** téléphone physique (non utilisé par ces vérifications), donc temps de démarrage réel ; TalkBack ; grandes polices (listes verticales du guide) ; paysage ; verre avec une couleur calculée ; thème sombre de la fiche ; APK release lancé ; API 26 à 36.

## Résultats : système de design, étape 1 (A-061, 2026-11-29)

| Vérification | Résultat |
| --- | --- |
| `clean assembleDebug assembleRelease assembleDebugAndroidTest :core:test :domain:test testDebugUnitTest lintDebug :core:lint :domain:lint --rerun-tasks` | Réussi |
| Tests locaux `:core` / `:domain` / `:data` / `:app` | 143 / 91 / 152 / 229, aucun échec |
| Lint `:app` | 0 erreur, 5 avertissements connus |
| Tests instrumentés `:data` / `:app`, `ANDROID_SERIAL=emulator-5554` | 23 sur 23 / 53 sur 53 (`DesignSystemTest` nouveau) |
| APK debug sur l'émulateur | Clair : accueil, liste, brassage, réglages, calculs ; sombre : liste et calculs. Corrigé après capture : cartes plus foncées que le fond en sombre |

**Émulateur « unauthorized » :** après chargement de l'instantané par défaut, `adb` a refusé l'appareil, même après `adb kill-server`. Un démarrage à froid (`-no-snapshot-load`), sans effacer les données, a réglé le problème.

**Non vérifié :** APK release lancé (compilé seulement) ; téléphone physique ; TalkBack, grandes polices, paysage.

## Essayer la réception d'un fichier sur l'émulateur

Copier un fichier de recette, relever son numéro, puis l'ouvrir avec un accès en lecture. Pour tester le menu de partage, remplacer `VIEW` par `SEND` et ajouter `--eu android.intent.extra.STREAM <adresse>`.

```powershell
adb -s emulator-5554 push recette.json /sdcard/Download/recette.json
adb -s emulator-5554 shell "content query --uri content://media/external/file --projection _id --where ""_display_name='recette.json'"""
adb -s emulator-5554 shell am start -a android.intent.action.VIEW -d content://media/external/file/<numéro> -t application/json --grant-read-uri-permission -n dev.thotaupiqueur.brewos/.MainActivity
```

## Résultats : système de design, étapes 2 à 5 (A-062 à A-064, 2026-11-29)

| Vérification | Résultat |
| --- | --- |
| `clean assembleDebug assembleRelease assembleDebugAndroidTest :core:test :domain:test testDebugUnitTest lintDebug :core:lint :domain:lint --rerun-tasks`, après les dernières modifications | Réussi |
| Tests locaux `:core` / `:domain` / `:data` / `:app` | 143 / 91 / 152 / 242, aucun échec (nouveaux : `SharedImportStoreTest`, `RecipeFilesTest`, `DisplayableTest`) |
| Lint `:app` | 0 erreur, 5 avertissements connus |
| Tests instrumentés complets `:data` / `:app`, `ANDROID_SERIAL=emulator-5554`, après les dernières modifications | 23 sur 23 / 62 sur 62 (nouveau : `SharedRecipeFlowTest`, 8 tests) |
| APK release signé avec la clé de debug, émulateur API 37 | Démarrage ; fichier ouvert à froid (`VIEW`) et reçu à chaud (`SEND`) par une adresse `content://media` ; ajout, « Voir la recette », annulation ; menu de partage Android ouvert avec le fichier, BrewOS exclu ; mémoire des plantages vide |
| Écrans vus sur l'APK release | Sombre : accueil, aperçu d'import. Clair : fiche, liste, profil, progression, accueil et liste avec un brassin en cours, écran du brassin |

Premier passage instrumenté : 1 échec dans `SettingsFlowTest` (le compte de matériel partage désormais son texte avec l'explication de la ligne) ; test adapté, puis suites complètes réussies.

La première installation release a porté sur une version antérieure à un dernier nettoyage (retrait de la part de remplissage inutilisée) ; la version finale a été réinstallée : démarrage et aperçu d'un fichier reçu, sans plantage.

**Non vérifié :** envoi réel vers une autre application et ouverture depuis une application tierce (messagerie, gestionnaire de fichiers) ; fichier annoncé sous un autre type que `application/json` ; courbe de fermentation avec des relevés réels à l'écran ; pastille avec une couleur calculée (couverte par les tests) ; thème sombre de la fiche, de la liste, du profil et des brassins ; TalkBack, grandes polices, paysage ; téléphone physique ; API 26 à 36.
