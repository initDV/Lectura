# Parité PC (Linux natif) avec Android

Référence : code Android (`android/src/io/github/initdv/lectura/`), `docs/ANDROID_PARITE.md`, `docs/ANDROID_INVENTAIRE.md`, `README.md`, `linux/README.md` et les notes des releases v1.0.0 à v1.2.3.
Version PC auditée : `linux/` (CMake 1.2.1), sources `linux/src/`.

## Méthode et limites de cet état des lieux

- **Fait** : fonction présente dans le code PC et décrite dans `linux/README.md`.
- **Partiel** : présente, mais une partie du comportement Android manque.
- **Manquant** : absente du code PC.
- **Impossible sur PC** : dépend d'une plateforme Android (raison écrite).
- **À vérifier** : présente dans la documentation ou le code, mais pas testée. Il faut la lancer dans la CI `linux.yml` ou sur une machine réelle.

Cet environnement de travail ne peut ni compiler la version PC (pas de Qt 6, pas de librsvg, pas de cmake, pas d'accès `apt`), ni la lancer. Les statuts « fait » ci-dessous viennent donc de la lecture du code et de la documentation, pas d'une exécution. Aucun statut n'a encore été validé en conditions réelles.

## Journal des lots

- **Lot 1 (commit `ea50dd1`)** : logique de bibliothèque et sous-titres SRT/VTT, sans Qt. Test `linux-pure` ajouté à `ctest`. Run CI `49759856341` : compilation, `ctest` et installation du `.deb` vertes sur Debian 12, Debian 13 et Ubuntu 24.04. Interface : pas encore branchée.

## 1. Personnages et dessins

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Sept personnages (cinq lectrices, deux robots) | Oui | Oui (Aïcha, Charlotte, Doriane, Monique, Prisca, Robot Lectura, Robot rouge) | Fait | `linux/README.md` |
| Poses, gestes, lèvres, clignements | Oui, 43 rigs dessinés | Oui, via `linux/motion/runtime.js` et QuickJS | À vérifier | Test de rendu SVG dans `linux/tests/checks.cpp` |
| Quatre gestes du Robot Lectura | Oui | Non documenté | À vérifier | `MISE-EN-SCENE.md` |
| 38 expressions, détection FR/EN | Oui | Émotions présentes dans `model.cpp` et `window.cpp` | Partiel | Nombre et détection FR/EN non vérifiés |
| Émotions selon le contexte (auto, technique, récit) | Oui (`contexteHolo`) | Non | Manquant | Le réglage n'existe pas sur PC |

## 2. Lecture, terminal et voix

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Terminal (`$ ` et `# ` silencieux, curseur, mots-clés) | Oui | Oui (README) | À vérifier | Markdown et coloration à confirmer |
| Lecture pause / reprise / arrêt | Oui | Oui | À vérifier | `transport.cpp` |
| Avance / recul (y compris en pause) | Oui | Oui (`Alt+←` / `Alt+→`) | Fait | `linux/README.md` |
| Vitesse et cadence | Oui | Oui (`model.cpp`) | À vérifier | |
| Recherche dans la lecture | Oui | Non trouvée dans le code | Manquant | |
| Voix système | `TextToSpeech` Android | eSpeak NG (« Voix française locale ») | Partiel | Impossible de reproduire les voix Android telles quelles |
| Siwis HD (installation, vérification SHA-256, reprise) | Oui, téléchargement avec reprise | Oui, installation et vérification SHA-256 ; reprise trouvée dans `window.cpp` | Fait | À vérifier : reprise après coupure |
| Import d'un modèle Siwis sans réseau (clé USB) | Oui | Oui (« Importer le fichier… ») | Fait | |
| Kokoro (Siwis, voix 30) | Oui (Sherpa-ONNX) | Non | Manquant | Moteur Android seulement pour l'instant |
| Estelle (Pocket TTS) et Mimi | Oui | Non | Manquant | Moteur Android seulement |
| Piper (Gilles) | Oui | Non | Manquant | Moteur Android seulement |
| Sans son (lecture muette et lip-sync) | Oui | Oui | Fait | README |
| Importer un fichier audio (WAV, MP3, Ogg, FLAC, M4A) | Oui | Oui | Fait | README |
| Décodage MP3 | Oui (LAME/Mp3.java) | Oui (`window.cpp`) | À vérifier | |

## 3. Projets et bibliothèque

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Ouvrir un `.lectura` (menu, double-clic, ligne de commande) | Oui | Oui | Fait | README |
| Enregistrer un `.lectura` (sans audio ni chemin absolu) | Oui | Oui | Fait | README |
| Bibliothèque de projets (liste, projets récents) | Oui | Logique testée (`library_core`), interface à brancher | Partiel | Dossier par défaut ~/Lectura/Projets (D7). Test : `ctest -R linux-pure` |
| Recherche dans les projets sans accents | Oui | Logique testée, interface à brancher | Partiel | Même règle que Web et Android : sous-chaîne sur le titre replié |
| Tri des projets | Oui | Logique testée, interface à brancher | Partiel | Récents, anciens, titre (A–Z avec repli sur la date) |
| Duplication avec audio et repères | Oui | Nom de copie testé ; copie des fichiers à coder | Partiel | Voir D11 : l’audio sera copié à côté du projet |
| Renommage | Oui | Validation du titre et nom de fichier unique testés ; interface à brancher | Partiel | Pas d’écrasement de fichier existant |
| Import de sous-titres SRT | Oui | Logique testée, interface à brancher | Partiel | Même lecture que Android (blocs, balises, temps) |

## 4. Exports

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Capture PNG de la scène | Oui | Oui | Fait | README |
| Vidéo MP4 (H.264/AAC), paysage et portrait | Oui (16:9 et 9:16, HD et 4K UHD) | Oui (1280×720 et 720×1280, 30 im/s) | Partiel | Pas de choix HD ou 4K UHD |
| Vidéo WebM (VPx/Opus) | Oui, alternative | Non | Manquant | |
| Audio MP3 | Oui (LAME) | Non (WAV seulement) | Manquant | |
| Audio WAV | Oui | Oui | Fait | README |
| Sous-titres SRT | Oui | Logique testée, interface à brancher | Partiel | Numérotés, virgule décimale |
| Sous-titres VTT | Oui | Logique testée, interface à brancher | Partiel | En-tête WEBVTT, point décimal |
| Export vidéo sans bloquer l'interface | Oui | Oui | À vérifier | Annulation sans fichier incomplet, décrite dans le README |

## 5. Médiathèque (Mes vidéos)

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Liste des vidéos et des MP3 exportés | Oui (MediaStore et bibliothèque privée) | Non | Manquant | |
| Lecture depuis la médiathèque | Oui | Non | Manquant | |
| Renommage | Oui | Non | Manquant | Médiathèque : fichiers exportés, à faire après le point 5 |
| Partage (URI, application réceptrice) | Oui | Non | Manquant | Concept Android (URI et autorisation temporaire) : l'équivalent PC serait un dossier ou un gestionnaire de fichiers |

## 6. Échange de fichiers

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| `.lectura` : format v1 partagé avec Android et le Web | Oui | Oui, format conservé | À vérifier | Aucun test croisé Android ↔ PC n'a encore été fait |
| Textes `.txt` et `.md` | Oui | Oui (`.txt` UTF-8) | Partiel | `.md` non vérifié |
| Sous-titres `.srt` et `.vtt` à l'import | Oui | Logique testée, interface à brancher | Partiel | |
| Brouillon automatique | Oui | Non | Manquant | |

## 7. Atlas et hologrammes

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Répertoire HOLO (95 005 sujets, recherche hors ligne) | Oui | Oui (téléchargement d'environ 7 Mo, vérification par lot) | Fait | README PC |
| Dessins des hologrammes (400 SVG) | Oui | Non | Manquant | README PC : « restent à porter » |
| Lecture HOLO | Oui | Non | Manquant | |
| Planificateur des hologrammes (`HoloPreplanner`, déclencheurs) | Oui | Non | Manquant | |
| Export des hologrammes | Oui | Non | Manquant | |

## 8. Mise en scène et réglages

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Dix apparences | Oui | Thèmes (`themes.inc`, `theme.qss`) | Partiel | Nombre à confirmer |
| Quatre thèmes du terminal | Oui | Non vérifié | À vérifier | |
| Deux polices | Oui | Oui (`video.cpp`, `window.cpp`) | À vérifier | |
| Décor (couche de perspective) | Oui | Non | Manquant | |
| Présentation plein écran | Oui | Non | Manquant | |
| Cadrage (portrait, paysage, personnage agrandi) | Oui | Non décrit | À vérifier | |
| Langue FR et EN | Oui | Non décrit | À vérifier | |

## 9. Général

| Fonction | Android | PC | Statut | Note |
|---|---|---|---|---|
| Hors ligne, sans compte, sans licence d'accès | Oui | Oui | Fait | README PC |
| Sans statistique | Oui (télémétrie vide tant qu'aucun serveur n'est défini) | Aucune télémétrie | Fait | `Telemetry.java` reste vide par défaut |
| Mise à jour de l'application | Oui (`Updater`, lecture de `releases/latest`) | Non | Impossible sur PC | Le paquet se met à jour par `apt` ; un dépôt apt n'existe pas encore |
| Didacticiel | Oui | Non | Manquant | |
| Journal et écran « À propos » | Oui | Non | Manquant | |
| Gestion du stockage (libérer l'espace, voix) | Oui | Partiel (suppression de la voix Siwis) | Partiel | |

## Synthèse

Décompte sur les 61 lignes des tableaux ci-dessus :

| Statut | Nombre |
|---|---:|
| Fait | 13 |
| Partiel | 6 |
| À vérifier | 12 |
| Manquant | 29 |
| Impossible sur PC | 1 |

- **Les plus lourds à porter** : les hologrammes (dessins, planificateur, lecture, export), la bibliothèque de projets, la médiathèque, et les exports MP3, WebM, SRT et VTT.
- **Impossible sur PC** : la mise à jour automatique de l'application, à remplacer par `apt` une fois qu'un dépôt existe.
- **Les statuts « à vérifier » ne sont pas des succès** : ils attendent une exécution de la CI `linux.yml` ou un test sur machine réelle.

Voir `docs/DECISIONS-PC.md` pour les choix faits et leur raison.
