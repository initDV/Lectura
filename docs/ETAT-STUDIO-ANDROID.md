# État du studio Android

Fichier tenu à jour à chaque étape. Référence : [Inventaire du studio](INVENTAIRE-STUDIO-ANDROID.md).

Règle de travail : une étape à la fois. Passage à l’étape suivante seulement après validation de l’utilisateur. Aucune fonction hors de l’étape en cours.

## Étapes

| # | Étape | Statut |
| --- | --- | --- |
| 1 | Export vertical : une composition par format (9:16, 1:1, 16:9), aperçu = cadre de sortie | Validée (retouche 9:16 en attente de validation) |
| 2 | Interface : colonne d’icônes, panneau unique, Plus, Exporter compact, scène agrandie | Implémentée, run vert (`47299084208`), **à valider** |
| 3 | Scènes et chronologie (plusieurs scènes, pistes, tête de lecture, sauvegarde, annuler/rétablir, bibliothèque) | À faire |
| 4 | Dialogues (plusieurs personnages, voix, émotion et geste par phrase) | À faire |
| 5 | Décors et caméra (cinq décors, zoom, déplacement, coupe, mise au point, zones sûres) | À faire |
| 6 | Son (musiques libres, ducking, effets, licences dans l’application) | À faire |
| 7 | Sous-titres mot par mot et hologrammes déclenchés | À faire |
| 8 | Personnages et comportements (tenues, repos, réfléchir, hésiter, s’étonner, rire) | À faire |
| 9 | Export avancé (préréglages, HD, 60 i/s, fond transparent, lot, modèles de série) | À faire |
| 10 | Qualité et taille (voix hors ligne validées, tests téléphone, version finale) | À faire |

## Étape 1 — export vertical

Statut : **validée par l’utilisateur** (version `4cecc58`, run `47254430019`). Retouche 9:16 demandée (carte hologramme presque pleine largeur, sous-titres au-dessus de la zone TikTok) : commit `d7641f0`, run `47295020674` **succès** (10/10 `LECTURA_OK`) ; **à valider**, non vérifiée visuellement (captures non récupérables).

### Fait
- Une composition par format : 9:16 = 540×960, 1:1 = 720×720, 16:9 = 960×540 (`SceneLayout.Composition`). Le cadre de sortie est mis à l’échelle uniformément vers HD ou UHD : aucune bande.
- Aperçu = cadre de sortie exact, centré dans la scène (`Stage.placeFrame`). Aperçu et export utilisent la même fonction de dessin (`drawScreen`) et la même mise en page (`forComposition`) : pas de flux d’export parallèle. Export toujours par `MainActivity.record()` / `ExportUi`.
- 9:16 : personnage (et hologramme) dans les 60 % du haut ; texte dans la zone basse, entre 60 % et 80 %, au-dessus des 20 % réservés à l’interface TikTok.
- 1:1 : personnage à gauche, texte à droite. Atlas : le côté permute personnage et texte.
- 16:9 : répartition paysage inchangée.
- Atlas en 9:16 : planche à 30 %, personnage à 50 % (Classic : 20 % / 60 %).
- Test ajouté `StudioChecks.exportFormats` : même texte, même instant, trois exports HD réels, image extraite de chaque vidéo, aperçu capturé pour chaque format.
- Tests `FramingChecks`, `AtlasChecks`, `DeviceChecks`, `VideoQualityChecks` adaptés aux compositions (voir « Décisions »).

### Partiellement fait
- Mode Atlas en 9:16 : fonctionne dans les tests (`atlas-natif`, `atlas-personnage`, `portrait-court`, `portrait-allonge`) ; vérification visuelle non faite (captures non récupérables).
- Côté Atlas en 9:16 : le personnage se déplace dans la bande pleine largeur, taille inchangée, déplacement plus léger qu’en 16:9 (grand personnage). Validé.
- Côté Atlas en 1:1 : implémenté, non couvert par un test dédié.

### Non fait (et pourquoi)
- Vérification visuelle des images : les artefacts de capture (`Lectura-comparaison`) et l’APK ne se téléchargent pas depuis le bac à sable (erreur EOF). Les captures `apercu-vertical`, `apercu-carre`, `apercu-paysage`, `export-vertical`, `export-carre`, `export-paysage` sont produites par le test ; leur contenu n’a pas été relu.
- `Decor.export` : code mort (aucun appel), laissé en place (aucune fonction retirée). Le décor de l’export passe par le cadre de la composition (`backdropWidth/Height`).
- Aïcha (`AichaStage.paintBackdrop`) : reçoit déjà le cadre de la composition ; rendu non vérifié visuellement.
- Test sur appareil réel : non fait (émulateur API 31 seulement).

### Décisions
- Dimensions virtuelles figées (voir ci-dessus). Pas de remplissage : taille APK non modifiée pour atteindre un objectif.
- Curseurs de cadrage Largeur/Hauteur actifs dans chaque format. Valeurs par défaut propres au format : 9:16 = 88 % / 100 % ; 1:1 = 46 % / 88 % ; 16:9 = 62 % / 100 %.
- `closePortrait` (téléphone allongé) est transmis à la composition : il ne change que les réglages de repli portrait ; la composition ne dépend que du format choisi.
- Côté Atlas conservé dans tous les formats (retirer le réglage en 9:16 aurait supprimé une fonction existante, vérifiée par `portrait-court`).
- Geste de présentation en 9:16 : la main reste dans la bande du personnage (pas de traversée du texte). Validé.

### Tests
- Run `47254430019` (commit `4cecc58`) : **succès**. Étape `Test Android 12` : succès. Tests de fonctionnalité visibles dans les annotations (`LECTURA_OK`) : `atlas-natif`, `atlas-personnage`, `estelle-auto-en-avion`, `kokoro-en-avion`, `mise-a-jour`, `portrait-allonge`, `portrait-court`, `rotation-scene`, `siwis-piper-en-avion`, `studio-paysage`.
- Compilation, signature, vérification des ABI et des certificats : succès.
- Non exécutés : tests sur téléphone réel ; tests d’autres versions d’Android (le workflow n’exécute que l’API 31).
- Instabilité connue hors studio : `tts-local` (voix eSpeak absente sur l’émulateur) échoue un run sur deux environ ; non modifié.

### Dernière version signée
- Run : https://github.com/initDV/Lectura/actions/runs/47295020674 — commit `d7641f0` (retouche 9:16). Taille APK identique à `4cecc58` (123 943 714 octets) ; SHA-256 non relevé pour ce run (artefact non téléchargeable).
- Run précédent validé : https://github.com/initDV/Lectura/actions/runs/47254430019 — commit `4cecc58`.
- Artefact : `Lectura-Android-API31+` (ID 15801774708, archive 118 755 864 octets).
- APK : `Lectura.apk`, **123 943 714 octets (118,20 Mio)**, SHA-256 `bbade0767e377a604e1945c5915952b9f966b4fd0d13b2df4c5f74641f68bad6`.
- Certificat : même empreinte qu’aux versions précédentes (`b6873c0f…`, vérifiée par le workflow) ; versionCode = numéro du run (`GITHUB_RUN_NUMBER`).
- Précédente version signée de référence : v1.1.6 publique (`versionCode` 67).

## Réponses demandées avant l’étape 2

**1. Pourquoi l’APK passe d’environ 112 à 124 Mo.** APK de référence `10d1980` : 111 830 506 octets (106,6 Mio). Version actuelle : 123 943 714 octets (118,2 Mio), soit +12,1 Mo. Cause : les catalogues SVG (70 fichiers, 99,4 Mio bruts, 4,63 Mio compressés) et les JSON de calage et de répertoire (113,3 Mio bruts contre 33,7 ; 10,29 Mio compressés contre 3,69). Les dessins SVG individuels (25 005 fichiers, 134,5 Mio bruts, 27,89 Mio compressés) ne changent pas.

**2. Atlas.** Compressé (deflate sans en-têtes zip, estimation locale) : 31,6 Mio → 42,8 Mio (+11,2 Mio). Archive complète des assets : 35,9 → 47,4 Mio. Sujets distincts : 95 005 identifiants uniques dans les paquets de calage (25 005 éditoriaux + 70 000 SVG), plus 40 hologrammes Android locaux, soit 95 045 planches embarquées (contre 25 045 avant). 743 lots dans `atlas/index.json`.

**3. Dix hologrammes tirés au hasard** (un par domaine, graine 20261118), dans `docs/preuves-holo/` : 01 Animé (`01-android-holo-anime-exposure-sheet.png`), 02 Assistants IA (`02-…chatgpt-tool-cycle`), 03 Bureau et logiciels (`03-…wayland-frame-cycle`), 04 Cybersécurité (`04-…pentest-scope-evidence`), 05 Linux (`05-…linux-user-namespace-map`), 06 Matériel (`06-…ddr5-subchannels`), 07 Réseaux (`07-…dhcpv4-dora`), 08 Scripting (`08-…asyncio-backpressure`), 09 TikTok (`09-…tiktok-vertical-edit`), 10 Web (`10-…http-cache-vary-304`). Planche : `planche-10-domaines.png`. Défauts visibles sur la planche, non corrigés : étiquettes coupées ou superposées dans 05 (« UID 0 »), 06 (« trc »), 09 (« SOUS-TITRES », « AUDIO / COUPS »). Les PNG ne sont pas committés (binaires, 1,2 Mo).

## Étape 2 — interface

Statut : **implémentée ; run CI vert (`47299084208`, commit `d29700a`) ; en attente de validation utilisateur.** Captures non relues (non récupérables depuis le bac à sable).

### Fait
- Colonne gauche d’icônes seules (`rail`) : Projet, Texte, Perso, Caméra, Décor, Son, HOLO, Plus en bas. Chaque icône a une description d’accessibilité ; cible de 48 px minimum.
- Panneau unique : l’icône touchée remplace tout le contenu, de haut en bas, avec défilement (`pageScroll`). Plus de panneau coupé en deux ni de section Projet repliable.
- Projet : nom, durée, choix du format, enregistrement, projets (`buildProjectPage`).
- Son : vitesse et volume (`buildSoundPage`).
- HOLO : panneau au titre unique (`buildHoloPage`).
- Plus : réglages généraux, côté du panneau (gauche ou droite, réglage `panneauCote`, défaut « gauche »), rubrique unique « À venir », « Autres actions » (projets, import, export, aperçu sans son, plein écran, capture, export vidéo, mes vidéos). L’enregistrement passe par `MainActivity.saveProject()`.
- Bouton Exporter compact à droite de la barre de lecture (`projectExportButton`), visible en permanence.
- Barre de lecture conservée : pause, arrêt, −5 s, temps, progression, +5 s.
- Pied « Options en préparation · bientôt » supprimé, titres en double supprimés.
- Icône `captions` ajoutée à `Ui.EXTRA_ICONS` : elle manquait dans `src/ui/icons.js` (aussi à HEAD, onglet Texte et bouton « expressions »).
- Clés `android.studio.projectToggle` et `android.studio.soon` retirées de `assets.mjs` (plus référencées). `android.studio.future` retirée plus tôt.

### Partiel
- Portrait : inchangé en intention, non vérifié. `panel` et `dock` restent attachés en portrait ; les références `scene.panel` et `scene.dock` des tests sont cohérentes avec ce chemin.
- Tests `StudioChecks` : compilés (ECJ, 0 erreur), jamais exécutés. Le `||true` placeholder est supprimé, un bloc `d.main` mal fermé est corrigé, l’ordre d’ouverture de Plus est corrigé avant la recherche de « Réglages généraux ».

### Non fait
- Test 2400×1080 : `tests/emulator.sh` fixe `wm size` à 1200×675 et ne peut pas être modifié. Aucune voie de test définie pour ce format.
- Test d’un écran plus petit : non fait.
- Captures de chaque icône : prévues par le test (`studio-icone-*`, `studio-projet-format`, `studio-plus-export`), non récupérables depuis le bac à sable.
- Tests exécutés : aucun local ; le run CI de l’étape 2 est le premier.

### Tests
- Compilation locale : `/tmp/lectura-ecj/javac` sur `src/**/*.java` + LAME : 0 erreur ; `tests/java` compilé avec le même classpath : 0 erreur.
- Génération des assets : `node android/assets.mjs` exit 0.
- Run `47296944237` (`46d151c`) : **échec d’infrastructure** à l’étape « Dépendances natives et catalogue original » (`curl --fail`, sortie 22 ; cette étape est identique dans les runs verts). Relancé.
- Run `47297105851` (`46d151c`) : échec à « Test Android 12 ». Cause : les tests de l’étape 2 écrivaient `android-studio-icone-*.png` alors que `emulator.sh` attend `android-studio-projet-texte`, `-perso`, `-son`, `-projet-format`, `-plus-export`. La récupération a échoué, et `emulator.sh` ne lance pas la suite voix quand l’étape studio échoue (d’où l’absence de `estelle-auto-en-avion`, `kokoro-en-avion`, `siwis-piper-en-avion`). Corrigé dans `d29700a`.
- Run `47299084208` (`d29700a`) : **succès**, 10/10 `LECTURA_OK` (`atlas-natif`, `atlas-personnage`, `estelle-auto-en-avion`, `kokoro-en-avion`, `mise-a-jour`, `portrait-allonge`, `portrait-court`, `rotation-scene`, `siwis-piper-en-avion`, `studio-paysage`). Aucune annotation d’échec. APK 123 943 714 octets (118,20 Mio), SHA-256 `765d0e5ee00151b60050a6aa5702cd823cf62bf5aa6420d20c38be7761356851`, certificat `b6873c0f…`.
- Journal `logcat` : `MediaExport$Unavailable` « Aucun encodeur vidéo utilisable en 2160 × 3840 » est journalisé en erreur pendant le test de sortie 4K ; l’échec n’est pas remonté, à vérifier si l’exigence 4K change.
- Non fait : test à 2400×1080 du studio (`studio-paysage` tourne à 1200×675 ; `rotation-scene` contrôle la rotation 1080×2400 ↔ 2400×1080 mais pas la disposition du studio) ; test d’un écran plus petit ; relecture visuelle des captures.

## Étape 2 — suite (commits `17e429a`, `eafccd6`)

**État : étape 2 non validée. Interface (points 1 à 6) non commencée dans cette passe ; captures 2400×1080 non produites.**

- **Générateur des 70 000 dessins** : recherché dans l'historique, toutes les branches et les scripts (`tools/`, `android/atlas-hologrammes-preview/generer.mjs`, `tools/atlas-data/*.py`). Non trouvé : aucun outil du dépôt n'écrit les `catalogue-NNN.svg` (ajoutés tels quels en `44a765b`). `generer.mjs` régénère seulement `index.html` de l'aperçu.
- **Correction catalogue par catalogue** : seul le catalogue 061 a été traité (`eafccd6`). Titres de cartes réduits pour rentrer dans le cadre : 507 textes réduits (taille minimale 6,01 px), 36 laissés car leur réduction passerait sous 6 px. Hors cadre : 543 → 36. Chevauchements : 46 → 46 (non traités, pas de règle sûre). `index.json` mis à jour pour ce seul fichier (taille et SHA-256) ; `tests/atlas-catalogues-svg.test.js` et `tests/atlas-catalogue.test.js` passent (12/12).
- **Commit `eafccd6`** : son message annonce « 503 textes réduits », chiffre erroné ; le compte exact est 507.
- **Autres catalogues** : 48 catalogues contenant des problèmes restent non traités.
- **Périmètre par domaine** (70 000 dessins, classement `mt`) : Géographie 16 698 ; Astronomie 8 704 ; Animalier 2 900 ; Mathématiques 1 221 ; Sciences 387 ; Société et culture 32 ; Récits 10 ; Vie quotidienne 8 ; hors périmètre probable : Programmation — Java 13 495, Programmation — Go 6 252, Programmation (générique) 827, Bases de données 759, Données 25. Dans le périmètre probable : Développement Web 6 988, Python 3 781, Cybersécurité défensive 1 865, Termux paquets Android 1 833, Linux/Termux/réseau 1 268, Node.js 901, Électronique 467, Git 455, IA 385, GitHub 300, Systèmes 54, Sécurité numérique 34, Distributions 135, Réseaux 32, Infrastructure 22, Web et API 24, Scripts 78, Développement 20, GNU/Linux 15, Mécanique 2, Holo 40.
- **Unicité** (structures distinctes / part du gabarit le plus répété) : Développement Web 21 / 72,44 % ; Python 19 / 21,53 % ; Cybersécurité défensive 4 / 59,68 % ; Linux/Termux/réseau 8 / 74,76 % ; Java 40 / 28,50 % ; Go 25 / 28,89 % ; Géographie 430 / 33,67 % ; Astronomie 95 / 58,54 % ; Animalier 114 / 31,00 %.
- **Vingt hologrammes** (`docs/preuves-holo/vingt/`, planche `planche-20.png`) : deux par domaine. Animé et TikTok n'ont qu'une fiche chacun dans le jeu Android, donc 18 fiches Android + 2 tirés dans les groupes Animé et TikTok du catalogue 070 (autre série « candidat »). Les deux vignettes du catalogue apparaissent en noir : limite du moteur de rendu (variables CSS `var(--…)` non résolues), pas un défaut du dessin.
- **APK** : téléchargement de `Lectura-Android-API31+` (run `47299084208`) impossible : erreur EOF trois fois, l'hôte de stockage des artefacts n'étant pas accessible depuis le bac à sable. Taille imprimée par le workflow : 123 943 714 octets, non vérifiée localement.

## Décisions du 2026-12-04 (après étape 2 partielle)

- Catalogues : arrêt. Aucun des 48 catalogues restants n'est traité. Périmètre : Java, Python, Node.js, Go, bases de données, développement web, cybersécurité, Linux, Termux, réseau, électronique, Git, GitHub et IA sont dans le périmètre ; géographie, astronomie, animaux, mathématiques, sciences, société, récits et vie quotidienne sont hors périmètre (aucun travail).
- Opérations de masse sur les 70 000 dessins : aucune (ni correction, ni suppression, ni génération) jusqu'à décision.
- Taille de l'APK : mesure laissée à l'utilisateur.
- Taille à l'écran des titres corrigés (catalogue 061) : `AtlasSvg` place chaque carte dans un cadre 420 × 248 à l'échelle 1,3778 ; en 9:16, la fenêtre fait 518 px (96 % de 540), soit 1,234 px par unité de cadre, donc 1,701 px par unité de carte. Titre d'origine 10 unités = 17,0 px. Titres réduits (507) : minimum 10,2 px, médiane 15,5 px, maximum 16,8 px ; 42 sont sous 12 px, 12 sont sous 11 px.
- Conséquence : un commit d'annulation de `eafccd6` (`44c163c`) a été **préparé et poussé par erreur**, sans validation. Décision de l'utilisateur en attente : garder l'annulation, ou rétablir la correction par un commit de plus.
- Vingt hologrammes : `docs/preuves-holo/vingt/planche-20.png` (commit `e009f99`).
- Interface : non commencée dans cette passe. Blocage à lever avant les captures : `.github/workflows/android.yml` et `android/tests/emulator.sh` ne doivent pas être modifiés, et ils ne produisent pas de capture 2400×1080 ; il faut un choix de voie pour ces captures.
