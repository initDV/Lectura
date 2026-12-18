# Parité PC (Linux natif) avec Android

Référence : code Android (`android/src/io/github/initdv/lectura/`), `docs/ANDROID_PARITE.md`, `docs/ANDROID_INVENTAIRE.md`, `README.md`, `linux/README.md` et les notes des releases v1.0.0 à v1.2.3.
Version PC auditée : `linux/` (CMake 1.2.1), sources `linux/src/`.

## Méthode et limites de cet état des lieux

- **Fait** : fonction présente dans le code PC et décrite dans `linux/README.md`.
- **Partiel** : présente, mais une partie du comportement Android manque.
- **Manquant** : absente du code PC.
- **Impossible sur PC** : dépend d'une plateforme Android (raison écrite).
- **À vérifier** : présente dans la documentation ou le code, mais pas testée. Il faut la lancer dans la CI `linux.yml` ou sur une machine réelle.

Le bac à sable de travail ne peut pas compiler la version PC (pas de Qt 6 ni d’en-têtes). La compilation, `ctest` et l’installation du `.deb` passent donc par la CI `linux.yml`. Les « Fait » de l’état des lieux initial viennent de la lecture du code et de la documentation. Depuis le lot 2, chaque « Fait » cite le test qui le prouve. Les captures d’écran sont produites par la CI, mais leur contenu reste à regarder à la main.

## Journal des lots

- **Lot barre du bas et terminal (commits `737b570`, `85c9cbf`, `f7b3ff3`)** : barre comme Android (Lire, Arrêter, −5 s, temps, +5 s, volume, Exporter) ; curseur de volume ; police JetBrains Mono ou système, taille 12–40 px, titre et aperçu (D39). Documents D36 à D38. CI : `49918809395` rouge (erreur de compilation dans le test, corrigée) ; `49919192636` verte ; `49921047442` rouge (`QLatin1String` sur « Système », corrigé) ; `49921623852` verte sur `f7b3ff3`.
- **Lot 1 (commit `ea50dd1`)** : logique de bibliothèque et sous-titres SRT/VTT, sans Qt. Test `linux-pure` ajouté à `ctest`. Run CI `49759856341` : compilation, `ctest` et installation du `.deb` vertes sur Debian 12, Debian 13 et Ubuntu 24.04. Interface : pas encore branchée.
- **Lot Atlas (commits `437fe47`, `51ef422`, `7d63942`)** : packs vérifiés (index schéma 1, comparaison de versions, SHA-256, reprise), fenêtre « Atlas des dessins… », question à l’ouverture seulement (D5, D24). Tests : `atlasPacks`, `atlasDialog` (run `49786068330`, vert).
- **Lot débits (commits `c3537a2`, `6d94052`)** : débits d’export alignés sur Android (96 kb/s mono, 160 kb/s stéréo ; MP3 LAME qualité 3). `c3537a2` rouge sur l’assertion `bit_rate` AAC ; `6d94052` la retire (voir « État des jalons »).
- **Lot échange `.lectura` (commits `d6c18c3`, `b3adf91`)** : fixtures lues depuis le dépôt (`LECTURA_TEST_FIXTURES`), test `lecturaExchange` (run `49790437076`, vert sur trois distributions ; `49789984189` rouge, fixtures absentes du répertoire de build). D27.
- **Point 5 (fond uni, `8853e2d`)** : `reglages.fond` et `reglages.fondUni` dans le projet, dessinés par `SceneCanvas::paint` ; test `solidBackground` ; D32.
- **Point 4 (didacticiel, `3ac8b69`)** : `tutorial_dialog.{hpp,cpp}`, affiché une fois à la première ouverture (`tutoriel/vu`), « Revoir le tutoriel » dans « À propos » ; test `tutorialSteps` ; D31.
- **Point 3 (Journal et « À propos », `6eeef10`, CI `49804406356` verte)** : `journal.{hpp,cpp}` (pur, `linux-pure`), `about_dialog.{hpp,cpp}`, menu « À propos » remplacé ; D30.
- **Point 2 (brouillon automatique, `9cf2d0f`)** : `linux/src/draft.cpp`, minuteur de la fenêtre, test `draftRestore` (D29).
- **Point 1 (émotions de contexte, `69db167`)** : contextes de `direction.json` ajoutés au lexique PC des robots (D28). Le Web n’est pas modifié.
- **Jalon B (commits `514f4bb`, `1bd33ff`, `beca6ec`, `466415e`, `c941d3c`, `978001c`)** : présentation plein écran, décor en perspective (test), onze apparences, quatre thèmes du terminal, médiathèque (liste, filtre, renommage, retrait). Runs CI : `49782817138`, `49784110655` (verts).
- **Jalon B, état initial** :  : présentation plein écran (test `presentationMode`) ; recherche dans la lecture classée « Sans objet » (absente d’Android et du Web, D20). Restent : décor en couche de perspective, dix apparences, quatre thèmes du terminal, cadrage, médiathèque (point 4).
- **Lot 3 (commits `78c1f53`, `52e6284`, `fd6f3e8`, `1fb0dc6`)** : export MP3 par FFmpeg (`libmp3lame`) et export WebM (VP9 + Opus) dans la fenêtre. Réglages alignés sur Android (D19). Tests : `audioAndWebm` (`checks.cpp`). Runs CI : `49769799529` (échec du test MP4 : message d’erreur renommé, corrigé), `49770343377` (échec d’installation : dialogue renommé dans le test `installed.sh`, corrigé), `49772400870` (vert), `49773812471` (vert après alignement mono/stéréo, compilation, `ctest` et trois installations). Captures : non vérifiées.
- **Lot 2 (commits `2d84664`, `8cab385`)** : interface de la bibliothèque (liste, recherche, tri, duplication avec audio, renommage), import et export SRT/VTT dans la fenêtre, reprise de l’audio gardé à côté du projet. Tests : `libraryAndSubtitles` (`checks.cpp`), captures `bibliotheque.png` dans les artefacts. Run CI `49768464779` : compilation, `ctest` et installation du `.deb` vertes sur Debian 12, Debian 13 et Ubuntu 24.04. Non vérifié : les captures n’ont pas pu être téléchargées depuis le bac à sable, donc leur contenu visuel reste à regarder.

## État des jalons

Aucun jalon n’est fermé. Le `.deb` et la liste « à vérifier » (5 à 10 lignes) ne sont écrits qu’à la fin de chaque jalon, comme demandé. Les listes des états précédents sont dans l’historique git (`4f9a5c8`, `bfe097e`, `b1608fc`).

- **Jalon A (points 1 et 2) : non fermé.**
  - Débit AAC : prouvé par `videoExports` depuis `0deff5d` (CI `49811167627` verte) : 72 kb/s mesurés sur le ton de test, bornes 58 à 106 (D33). Débit sur voix réelle : à vérifier.
  - Captures `bibliotheque.png` et `atlas.png` : produites par la CI, mais leurs artefacts ne se téléchargent pas depuis le bac à sable (EOF). Contenu non regardé.
  - Atlas : téléchargement prouvé contre un serveur HTTP local (`atlasDownload` : coupure, reprise 206, serveur sans reprise, empreinte fausse). Téléchargement depuis GitHub : à vérifier à la main.
- **Jalon B (points 3 et 4) : points 3 et 4 prouvés ; jalon non fermé.** Restent le classement du décor (`Partiel`, zone de décor D32), le cadrage (`partiel`, D26) et les lignes « Manquant » de la section 8.
- **Jalon C (points 5 et 6) : point 5 prouvé (`8853e2d`), point 6 en cours.** Reste le téléchargement depuis GitHub (à vérifier ; le téléchargement contre serveur local est prouvé par `atlasDownload`) et l’échange avec des fichiers réels d’Android et du Web (preuve locale seulement, Vitest branché en CI depuis `f0737bc`).
- **Ordre de la demande du 2e message** : 1. émotions de contexte (fait, D28, `69db167`) ; 2. brouillon (fait, `9cf2d0f`) ; 3. Journal et « À propos » (`6eeef10`, CI `49804406356` verte) ; 4. didacticiel (`3ac8b69`, `tutorialSteps` vert dans `ctest` sur `8853e2d`, run `49808558403`) ; 5. fond uni (`8853e2d`, D32) ; 6. lignes « À vérifier » : décompte recalculé, lignes prouvées ou précisées (`ef44145`).
- **CI rouge `c941d3c`** : erreur de compilation `QFile::readAll(chemin)` dans `checks.cpp`, corrigée par `978001c` (vert).
- **Installation du `.deb` (`49806931971`, rouge)** : le didacticiel du premier lancement prenait Ctrl+Entrée. `installed.sh` ferme désormais le didacticiel avec Échap (`bc61c3a`, vert sur trois distributions).

## 1. Personnages et dessins

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Sept personnages (cinq lectrices, deux robots) | Oui | Oui (Aïcha, Charlotte, Doriane, Monique, Prisca, Robot Lectura, Robot rouge) | Fait | `linux/README.md` |
| Poses, gestes, lèvres, clignements | Oui, 43 rigs dessinés | Oui, via `linux/motion/runtime.js` et QuickJS | Fait | Test `allRigs` : chaque rig du catalogue (icône), pose de repos, bouche qui bouge, pas de NaN. Le rendu visuel reste à comparer à la main |
| Quatre gestes du Robot Lectura | Oui | Non documenté | À vérifier | Aucun test ni description PC. À comparer à `MISE-EN-SCENE.md` |
| 38 expressions, détection FR/EN | Oui | Émotions présentes dans `model.cpp` et `window.cpp` | Partiel | Nombre et détection FR/EN non vérifiés |
| Phrases de contexte qui donnent une émotion (`direction.json`, poids 1,55, hors lectrices) | Oui (`Mood.java`) | Oui : `linux/motion/runtime.js` ajoute les contextes au lexique des robots ; Aïcha ne les reçoit pas | Fait | D28. Test : `tests/linux-contextes.test.js` (Vitest, lancé par `npm test`, pas par `linux.yml`). |
| Réglage « auto, technique, récit » des émotions | Oui (`contexteHolo`) | Non | Manquant | Hors périmètre : planificateur des hologrammes (autre branche). |

## 2. Lecture, terminal et voix

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Terminal (`$ ` et `# ` silencieux, curseur, mots-clés) | Oui | Oui (README) | Partiel | Test `terminalThemes` : couleur de l’invite `$`, du commentaire `#`, de la parole, quatre thèmes, choix sans changer le projet. Markdown et mots-clés : non testés |
| Lecture pause / reprise / arrêt | Oui | Oui | Fait | Test `audioControls` : pause qui gèle la position, recherche, fin, arrêt. Exige une sortie audio (`LECTURA_REQUIRE_AUDIO=1` dans `with-desktop.sh`) |
| Barre de lecture (Lire, Arrêter, −5 s, temps, +5 s, volume, Exporter) | Oui | Oui : même ordre, curseur de volume gardé entre les lancements, Ctrl+M coupe ou rétablit le son | Fait | Test `interfaceText` (ordre de gauche à droite, pas de bouton « Couper le son »). Volume réel : à vérifier |
| Police, taille et titre du terminal, aperçu | Oui (JetBrains Mono ou Système, 12–40 px, titre) | Oui (D39) : police, taille par projet ; titre global ; aperçu dans la page Texte | Fait | Test `terminalThemes` : taille 30 px appliquée, police Système, titre affiché et enregistré |
| Avance / recul (y compris en pause) | Oui | Oui (`Alt+←` / `Alt+→`) | Fait | `linux/README.md` |
| Vitesse et cadence | Oui | Oui (`model.cpp`) | À vérifier | Aucun test. Curseur de vitesse et cadence à contrôler à la main |
| Recherche dans la lecture | Non (absente du code Android et du Web) | Non | Sans objet | Le « Oui » de l’état des lieux initial était faux : aucune recherche dans le texte lu. Non portée (D20) |
| Voix système | `TextToSpeech` Android | eSpeak NG (« Voix française locale ») | Partiel | Impossible de reproduire les voix Android telles quelles |
| Siwis HD (téléchargement, reprise, vérification SHA-256, activation) | Oui, téléchargement avec reprise | Oui : bouton unique « Télécharger » dans Voix et son, sans navigateur (D37) | Fait | Test `voiceDownload` (`185d921`) : coupure, reprise en 206, empreinte fausse refusée. Téléchargement depuis l’adresse publique sur machine réelle : à vérifier |
| Import d'un modèle Siwis sans réseau (clé USB) | Oui | Oui (« Importer le fichier… ») | Fait | |
| Kokoro (Siwis, voix 30) | Oui (Sherpa-ONNX) | Non | Manquant | Porté après le moteur, téléchargement à la demande (D38) |
| Estelle (Pocket TTS) et Mimi | Oui | Non | Manquant | Porté après le moteur, téléchargement à la demande (D38) |
| Voix Piper Lectura HD (Siwis, Tom, UPMC, MLS 1–6 ; Gilles retiré du PC, D43) | Oui, sauf Gilles (même noms) | Partiel : catalogue, téléchargement avec reprise et SHA-256, configuration, locuteurs MLS (`sid`), taux de la voix ; sélecteur « Voix Lectura HD » dans Voix et son | Partiel | Tests CI `hdVoiceCatalogue` et `hdVoiceDownload` (serveur local, `LECTURA_TEST_HD_BASE`). Synthèse avec un vrai modèle Piper non testée en CI (aucune fixture). Index publié : doit contenir `sha256` (généré par `tools/fetch_voice.mjs`, `e89e070`). Tom (AGPLv3) et UPMC (CC BY-SA) : licence à trancher, voir THIRD_PARTY_LICENSES.md |
| Sans son (lecture muette et lip-sync) | Oui | Oui | Fait | README |
| Importer un fichier audio (WAV, MP3, Ogg, FLAC, M4A) | Oui | Oui | Fait | README |
| Décodage MP3 | Oui (LAME/Mp3.java) | Oui (`window.cpp`) | Fait | Test `importedAudio` : WAV et MP3 décodés, fichier MP3 invalide refusé |

## 3. Projets et bibliothèque

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Ouvrir un `.lectura` (menu, double-clic, ligne de commande) | Oui | Oui | Fait | README |
| Enregistrer un `.lectura` (sans audio ni chemin absolu) | Oui | Oui | Fait | README |
| Bibliothèque de projets (liste, projets récents) | Oui | Oui : liste, recherche, tri, duplication, renommage (`library_dialog`), bouton « Bibliothèque… » et Ctrl+L | Fait | Dossier `~/Lectura/Projets` (D7). Tests : `libraryAndSubtitles` (`checks.cpp`), `linux-pure`. Capture `bibliotheque.png` dans la CI |
| Recherche dans les projets sans accents | Oui | Oui (champ « Rechercher par titre ») | Fait | Test : « lecon » trouve « Leçon 1 » |
| Tri des projets | Oui | Oui (Plus récents, Plus anciens, Titre A–Z) | Fait | Tests `linux-pure` (ordre) et `libraryAndSubtitles` (liste triée) |
| Duplication avec audio et repères | Oui | Oui : copie du `.lectura`, de l’audio voisin et des repères | Fait | D11. Test : `libraryAndSubtitles` (audio copié, projet d’origine intact, refus si audio absent). Bouton non cliqué en test |
| Renommage | Oui | Oui : titre nettoyé, titre vide refusé, fichier jamais écrasé | Fait | D15 : le projet ouvert se renomme dans le champ Titre. Test : `libraryAndSubtitles` |
| Import de sous-titres SRT | Oui | Oui : bouton « Importer des sous-titres », ouverture d’un `.srt` | Fait | Même lecture qu’Android (D14). Tests : `linux-pure`, `libraryAndSubtitles` |

## 4. Exports

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Capture PNG de la scène | Oui | Oui | Fait | README |
| Vidéo MP4 (H.264/AAC), trois formats | Oui (16:9, 1:1 et 9:16 ; HD et 4K UHD) | Oui : 16:9 (1280×720), 1:1 (720×720), 9:16 (720×1280), défaut 9:16 comme Android (D40) ; 30 im/s | Partiel | Pas de choix HD ou 4K UHD. Débits alignés sur Android : AAC 96 kb/s mono, 160 kb/s stéréo (D25). Test `videoExports` : dimensions des trois formats ; débit mesuré sur les paquets (72 kb/s sur le ton de test, cible 96 : bornes 58 à 106, D33). `installed.sh` : export depuis le `.deb`. Débit sur une voix réelle et rendu du carré à l’écran : à vérifier |
| Vidéo WebM (VPx/Opus) | Oui, alternative | Oui : VP9 à 1,2 Mb/s, Opus 96 kb/s mono ou 160 kb/s stéréo | Fait | D19. Test : `audioAndWebm` (ffprobe : vp9, opus, 1280×720). Run CI `49773812471` |
| Audio MP3 | Oui (LAME) | Oui : FFmpeg `libmp3lame`, 128 kb/s mono ou 192 kb/s stéréo, qualité 3, sans étiquette | Fait | D19, D25. Test : `audioAndWebm` (ffprobe : mp3, mono 128 kb/s pour la voix de test, stéréo 192 kb/s, dossier propre). |
| Audio WAV | Oui | Oui | Fait | README |
| Sous-titres SRT | Oui | Oui : export des répliques parlées, numérotées | Fait | Après une lecture préparée (D17). Tests : `libraryAndSubtitles`, `linux-pure` |
| Sous-titres VTT | Oui | Oui : export avec en-tête `WEBVTT` | Fait | Après une lecture préparée (D17). Tests : `libraryAndSubtitles`, `linux-pure` |
| Export vidéo sans bloquer l'interface | Oui | Oui | Partiel | Test `videoExports` : annulation, fichier précédent intact, aucun fichier temporaire restant, dossier bloquant signalé. Non prouvé : l’interface reste fluide pendant l’export (à vérifier à la main) |

## 5. Médiathèque (Mes vidéos)

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Liste des vidéos et des MP3 exportés | Oui (MediaStore et bibliothèque privée) | Oui : médiathèque, filtre Tous, Vidéo, Audio | Fait | D22. Test : `mediaLibrary` (liste, filtre, fichiers disparus exclus). Run CI `49784110655` |
| Lecture depuis la médiathèque | Oui | Oui : « Lire » ouvre le fichier avec le lecteur du système | À vérifier | D22. Le lecteur système n’est pas testé en CI : à vérifier à la main |
| Renommage | Oui | Oui : renomme le fichier sur le disque, sans jamais écraser (« (2) ») | Fait | D22. Test : `mediaLibrary`, `linux-pure` (`checkMedia`) |
| Partage (URI, application réceptrice) | Oui | Non | Impossible sur PC | Android partage par URI avec autorisation temporaire, mécanisme absent des bureaux Linux. Le fichier reste sur le disque, son chemin est affiché (info-bulle) |

## 6. Échange de fichiers

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| `.lectura` : format v1 partagé avec Android et le Web | Oui | Oui, format conservé ; clés inconnues gardées | Partiel | PC : `lecturaExchange` (ctest, CI). Android et Web : `tests/lectura-echange.test.js` (Vitest, en local seulement, non branché en CI, D27). Limite : Android et le Web perdent `decor` et `camera` du PC. Un fichier réel d’appareil reste à ouvrir à la main |
| Textes `.txt` et `.md` | Oui | Oui (`.txt` UTF-8) | Partiel | `.md` non vérifié |
| Sous-titres `.srt` et `.vtt` à l'import | Oui | Oui : dans le projet ouvert, ou en nouveau projet à l’ouverture | Fait | Test : `libraryAndSubtitles` (texte importé, commande « $ » conservée) |
| Brouillon automatique | Oui (`draft.json`, toutes les 5 s, repris au lancement) | Oui : `brouillon.json` dans les données de l’application, toutes les 5 s si l’état change, repris au lancement, supprimé si le texte est vide | Fait | D29. Test : `draftRestore` (module et fenêtre). Non testé : la suppression après « Ne pas enregistrer » à la fermeture (boîte modale) : à vérifier. |

## 7. Atlas et hologrammes

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Répertoire HOLO (95 005 sujets, recherche hors ligne) | Oui | Oui (téléchargement d'environ 7 Mo, vérification par lot) | Fait | README PC |
| Atlas : packs à la demande (index, vérification, reprise, « Installer » / « Plus tard ») | Oui (`AtlasPacks`, `HoloAtlas`, `Updater`) | Oui : menu « Atlas des dessins… » ; rien à l’ouverture, « Vérifier les mises à jour », détection par version, reprise 206/200/416, SHA-256 (D24, D5, D35) | Fait | Tests `atlasPacks` (index, versions, empreinte, une version par domaine, reprise), `atlasDialog` (propositions, « Plus tard », capture `atlas.png`) et `atlasDownload` (serveur HTTP local : coupure à 20 000 octets, reprise 206, serveur sans reprise, empreinte fausse). Restent à vérifier à la main : le téléchargement depuis GitHub (pas de réseau en CI). |
| Dessins des hologrammes (400 SVG) | Oui | Non | Manquant | Hors périmètre : hologrammes développés sur une autre branche. Les packs se téléchargent (ligne Atlas ci-dessus). |
| Lecture HOLO | Oui | Non | Manquant | Hors périmètre : autre branche. |
| Planificateur des hologrammes (`HoloPreplanner`, déclencheurs) | Oui | Non | Manquant | Hors périmètre : autre branche. |
| Export des hologrammes | Oui | Non | Manquant | Hors périmètre : autre branche. |

## 8. Mise en scène et réglages

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Dix apparences | Oui (onze identifiants dans `Screens.THEME_IDS`) | Oui : les mêmes onze, dans le même ordre (`themes.inc`, `theme.qss`) | Fait | Le libellé « dix » de l’état des lieux était faux : onze des deux côtés. Test : `appearances` |
| Quatre thèmes du terminal | Oui | Oui : Sombre, Matrix, Ambre, Océan, dans le terminal, la barre et la vidéo | Fait | D23. Test : `terminalThemes` (couleurs par type de ligne, choix dans la fenêtre) |
| Deux polices | Oui | Oui : JetBrains Mono (fournie, `linux/desktop/jetbrains-mono.ttf`) ou police à chasse fixe du système (D39) | À vérifier | Terminal : test `terminalThemes`. Vidéo et rendu à l’écran : aucun test |
| Fond de la scène (`reglages.fond`) et fond uni (sans décor) | Oui (couleur de fond du projet ; « Fond uni » global, Stage.drawScreen) | Oui : couleur de fond du projet dessinée, case « Fond uni, sans décor » dans Décors, enregistrées dans le projet | Partiel | D32. Test : `solidBackground` (pixels des coins et du centre). Écart : le décor PC couvre toute la scène, Android ne le dessine que dans sa zone : hors fond uni, le fond PC ne se voit pas. |
| Décor (couche de perspective) | Oui | Oui : couche de perspective de `scene-decor.js`, couleurs du projet (mur, sol, horizon, néon) | Fait | Test : `decorLayer` (le sol change le bas de l’image, le mur le haut). Test de projection : `allRigs` |
| Présentation plein écran | Oui | Oui : bouton « Présenter », F5, Échap ; la scène et la lecture seules, plein écran | Fait | D21. Test : `presentationMode`. Run CI `49775810720` |
| Cadrage (portrait, paysage, personnage agrandi) | Oui (`FramingPanel.java`, mode Classic) | Oui pour la taille (1–5000 %), le zoom (5–1000 %) et les décalages horizontal et vertical (±100 %) : page Caméra, « Cadrage par défaut ». Pas de largeur, hauteur ni position du texte sur la scène PC | Partiel | Test `framing` (zoom, bornes, décalages, défauts inchangés). Run CI `49788930630`. D26. |
| Langue FR et EN (réglage « Français / English », textes EN d’`android/assets.mjs`) | Oui (`Screens.java` l.310) | Non : interface PC en français seulement, pas de réglage de langue | Manquant | À porter : une table de textes FR/EN pour l’interface PC, puis le réglage. Hors lot 6 ; à faire avant la recette. Pas de test aujourd’hui. |

## 9. Général

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Texte coupé sur les pages (Texte, Appli, Caméra) | Oui (mise en page Android) | Oui : aucun libellé ni bouton coupé à 900 et 1280 px | Fait | Test `noClippedText` (`e5638a9`) : compare la largeur utile à la taille du texte sur les huit pages. Ne voit pas les champs ni les listes, ni les textes à retour de ligne |
| Hors ligne, sans compte, sans licence d'accès | Oui | Oui | Fait | README PC |
| Sans statistique | Oui (télémétrie vide tant qu'aucun serveur n'est défini) | Aucune télémétrie | Fait | `Telemetry.java` reste vide par défaut |
| Mise à jour de l'application | Oui (`Updater`, lecture de `releases/latest`) | Oui : « Rechercher une mise à jour » dans « À propos » ; aucun appel réseau au démarrage ; lit les pré-versions `linux-v…` (pas `releases/latest`) ; reprise, SHA-256, installation par `pkexec`, puis « Relancer » | À vérifier | D41. Tests `releaseParsing` et `updateDownload` (serveur local, faux `pkexec`). Vérifier à la main : fenêtre `pkexec`, relance, vraie mise à jour entre deux pré-versions |
| Didacticiel (trois étapes, « Passer », « Revoir le tutoriel ») | Oui | Oui : `tutorial_dialog`, trois étapes, ouvert une fois à la première ouverture, « Revoir » dans « À propos » | Fait | D31. Test : `tutorialSteps` (module et fenêtre ; capture `tutoriel.png`). |
| Journal et écran « À propos » | Oui (50 erreurs, copier, vider ; licences ; confidentialité) | Partiel : fenêtre « À propos » avec journal des 50 dernières erreurs affichées (copier, vider), confidentialité, licences. Manquent la liste des raccourcis et le lien de téléchargement | Partiel | D30. Tests : `aboutAndJournal` (capture `apropos.png`), `journal` (`linux-pure`). Licences PC : à relire avant une release. |
| Gestion du stockage (libérer l'espace, voix) | Oui | Partiel (suppression de la voix Siwis) | Partiel | |

## Synthèse

Décompte sur les 67 lignes des tableaux ci-dessus (recalculé après le lot voix Lectura HD, CI `8557d8d` ; Piper passe de « Manquant » à « Partiel ») :

| Statut | Nombre |
|---|---:|
| Fait | 40 |
| Partiel | 12 |
| À vérifier | 5 |
| Manquant | 8 |
| Sans objet (absente d’Android) | 1 |
| Impossible sur PC | 1 |

- **Les plus lourds à porter** : le cadrage (écart à traiter, D26), le décor en zone (écart D32), la médiathèque (lecture à vérifier), l’échange `.lectura` avec Android et le Web (preuve locale), et la langue EN. Les hologrammes restent hors périmètre (autre branche), comme demandé.
- **Mise à jour** : sur PC, elle se fait à la demande (D41) depuis les pré-versions `linux-v…`, pas par un dépôt `apt`. Les pré-versions ne sont pas « Latest » et ne sont publiées qu’après une CI verte (D42).
- **Les statuts « à vérifier » ne sont pas des succès** : ils attendent une exécution de la CI `linux.yml` ou un test sur machine réelle.

Voir `docs/DECISIONS-PC.md` pour les choix faits et leur raison.
