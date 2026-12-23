# Parité Linux ← Android : état par partie

Référence : code Android (`android/src/io/github/initdv/lectura/`, `src/i18n/fr.js`, `android/assets.mjs` pour les libellés `android.*`).
Pas de rapport intermédiaire : cette note suit le brief « parity part NN ».

| Partie | Titre | État | Commit | Écarts restants |
|---|---|---|---|---|
| 1 | Cycle de vie et fenêtre | Faite | `57eb7d1` | Ordre Retour Atlas → Scène : Linux n’a pas de route Atlas |
| 2 | Modèle projet `.lectura` | Faite | `b2583ec` | Champs inconnus conservés (Linux) ; tutoriel sans exemple final (partie 29) |
| 3 | Bibliothèque des projets | Faite | `b0d9039` | Renommer et choix de dossier gardés (Android n’a ni l’un ni l’autre ici) ; confirmation avant ouverture gardée (Android remplace le brouillon sans demander) : **décision à prendre** |
| 4 | Navigation globale | Faite (sauf écarts listés) | `parity part 04` | Affichage : qualité et fréquence d’Android sans équivalent PC. Langue : français seul sur PC. « Réduire les animations » absent. Atlas : état et désactivation seulement (pas de téléchargement depuis ce menu, comme Android). Onglet Cerveau : partage le panneau HOLO/Cerveau existant (accord de Rak à obtenir pour l’interface) |
| 5 | Réglages | Faite (voix locale) | `parity part 05` | Carte HD et Cerveau : voir parties 15 et 4. Lecture progressive, volume Estelle, « Écouter un exemple », choix de voix système : absents (parties 11, 16) |
| 6 | Scène | Faite (décor) | `parity part 06` | Fond uni et couleur de fond : encore par projet (Android : réglage global). Décor appliqué tout de suite, pas au retour à la scène (Android). Aperçu de scène et lecture : pas comparés ligne à ligne |
| 7 | Personnages | Partielle | `parity part 07` | Expressions par phrase (liste « Expressions (N) », choix par segment) : absentes, dépendent de l’analyse d’humeur (partie 9) et du modèle de segments. Mouvements et émotions : libellés et textes Android |
| 8 | Robots | Faite (vérifiée) | `parity part 08` | Révérence finale : Android prolonge la durée de lecture (`track.end`), Linux ne le fait pas encore (partie 12). Le moteur de chorégraphie est partagé avec le PWA (`planRobot`, `poseRobot`) |
| 9 | Mood | Non portée, absent | — | `Mood.java`, `HoloMoodGate.java` : aucune trace côté Linux |
| 10 | Intro | Audit, non portée | — | `Intro.java` ; Linux a un tutoriel (`tutorial_dialog.cpp`), pas l’intro Android |
| 11 | Lecture | Audit, non portée | — | `Reading.java`, `ProgressivePlayback.java` vs `reading.cpp`, `transport.cpp` |
| 12 | Script | Audit, non portée | — | `Script.java` vs `script.hpp` |
| 13 | Voix | Audit, non portée | — | Sources différentes : Android TTS/HD/Estelle ; Linux Kokoro, Siwis, voix locale |
| 14 | Import | Audit, non portée | — | Import texte et audio Linux présents (`importText`, `importAudio`), non comparés à Android |
| 15 | HD | Audit, non portée | — | `Hd.java`, `HdPanel.java` vs `hd_voices.cpp`. Limite 12 000 caractères déjà faite (partie 2) |
| 16 | Estelle | Non portée, absent | — | `EstelleGain.java`, `EstelleVariant.java` : aucune trace côté Linux |
| 17 | Atlas | Audit, non portée | — | `Atlas*.java` (≈ 10 fichiers) vs `atlas*.cpp` (présents) |
| 18 | Planification, affichage HOLO, projection, export, médiathèque | Audit, non portée | — | `FrameCadence.java`, `AtlasProjection.java`, `MediaExport.java`, `HoloPlan.java` vs `holo_*.cpp`, `media_dialog.cpp`. Non comparés ligne à ligne |

## Partie 1 — fichiers
- Android lus : `MainActivity.java` (onCreate, onPause, onDestroy, onBackPressed), `ExportUi.java` (background/foreground), `Project.java` (`Library.draft`).
- Linux touchés : `linux/src/window.cpp`, `linux/src/window.hpp`.

## Partie 2 — fichiers
- Android lus : `Project.java` (fromJson, json, recalc), `Library` (draft, save, duplicate), `SpeechPlan.java` (limite 12 000).
- Linux touchés : `linux/src/model.cpp`, `linux/src/draft.cpp`, `linux/src/draft.hpp`, `linux/src/window.cpp`, `linux/tests/checks.cpp` (`projectNormalisation`, `draftAfterSave`).

## Partie 3 — fichiers
- Android lus : `Screens.java` (ProjectBrowser), `MainActivity.java` (open), `src/i18n/fr.js` (accueil.*), `android/tests/java/.../ProjectLibraryChecks.java`.
- Linux touchés : `linux/src/library_dialog.cpp`, `linux/src/library_dialog.hpp`, `linux/tests/checks.cpp` (`libraryPagingAndDelete`).

## Partie 4 — fichiers
- Android lus : `ScenePage.java` (`RAIL_ORDER`, `TAB_KEYS`), `Screens.java` (`appMenu`, `appearance`, `atlasCard`, `affichage`, `updates`, `privacy`, `help`), `MainActivity.java` (`appMenu`), `android/assets.mjs` (libellés `android.studio.rail.*`, `app.*`).
- Linux touchés : `linux/src/window.cpp` (rail à 10 onglets, table `pageFor`, menu Appli), `linux/tests/checks.cpp` (`interfaceText`).
- Ordre : Projet, Persos, Décors, Texte, Caméra, Export, Réglages, Cerveau, Appli, HOLO. Cerveau et HOLO ouvrent le même panneau.
- Menu Appli : Apparence, Affichage, Atlas HOLO, Mises à jour, Données d’usage, Aide, À propos.

## Vérification
- Compilation Qt et `lectura-tests` : **non exécutées en local** (pas de Qt dans le sandbox). Valider par la CI « Lectura Linux — paquet natif » et par `linux-desktop`.
- `lectura-pure-tests` : passe en local (cœur sans Qt).

## Partie 5 — fichiers
- Android lus : `Screens.java` (`settings`, `voicePanel`), `src/ui/voix-panel.js` et `src/i18n/fr-reglages.js` (`voix.hauteur`, `voix.hauteurIndispo`).
- Linux touchés : `linux/src/window.cpp` (curseur « Hauteur », `applyPitch`, `refreshPitch`), `linux/src/window.hpp`, `linux/src/model.cpp` (`-p` pour espeak-ng).
- Hauteur 0 à 2 (1 par défaut), stockée dans `audio.voix.hauteur`. Désactivée avec la voix HD, comme Android.
- Écart : la hauteur ne modifie que la voix locale espeak-ng ; le volume Estelle et la lecture progressive n’existent pas encore sur PC.

## Partie 6 — fichiers
- Android lus : `Decor.java`, `Screens.java` (`decorCard`), `FramingPanel.java`, `ScenePage.java` (`embedSettings(body,"decor")`), `src/i18n/fr.js` (`reglages.decor*`).
- Linux touchés : `linux/src/window.cpp` (`appDecor`, `useAppDecor`, page Décors, `readProject`).
- Décor de scène : couleurs mur, sol, horizon, néon stockées dans les réglages de l’application (groupe `decor`), comme Android. Le projet en reçoit une copie à l’ouverture ; un ancien projet avec couleurs les transmet au décor global si celui-ci est vide.
- Titre « Décor de scène », bouton « Réinitialiser » (libellés Android).

## Partie 7 — fichiers
- Android lus : `Screens.java` (`characters`, `movements`, `segments`, `expressions`), `src/i18n/fr.js` (`persos.*`), `src/i18n/fr-reglages.js` (`reglages.mouvements*`).
- Linux touchés : `linux/src/window.cpp` (page Personnage : grille de cartes, aide, « Mouvements du personnage », « Émotions du robot »).
- La liste déroulante « cast » reste la valeur réelle (cachée) : les tests et `personnageId` ne changent pas.
- Écart : pas de liste d’expressions par phrase (Android « Expressions (N) ») ; à faire avec la partie 9 (humeur) et le modèle de segments.

## Partie 8 — fichiers
- Android lus : `RobotChoreo.java` (plan, sample), `RobotStage.java`, `MainActivity.java` (l. 406 : condition de planification), `Reading.java` (`choreograph`).
- Linux lus : `linux/motion/runtime.js` (import de `planRobot`, `poseRobot`, `rigRobot`), `linux/src/stage.cpp` (`Motion::configure`, `frame`).
- Constat : la chorégraphie robot tourne déjà sur Linux via le module JS partagé (`src/modules/robot-motion.js`), que les tests Android comparent au Java (`android/tests/fixtures.mjs`).
- Condition identique à Android : robot `robot_lectura`, réglage « émotions » actif, rig présent, pas de mouvement réduit.
- Écart : Android allonge la fin de la lecture jusqu’à la révérence (`track.end`) ; Linux ne le fait pas (partie 12).

## Statut parties 5 à 18
- Portées : 5 (hauteur), 6 (décor global), 7 (personnages, partielle). Partie 4 : faite.
- Non portées : 8 à 18 (robots, mood, intro, lecture, script, voix, import, HD, Estelle, Atlas, planification, affichage HOLO, projection, export, médiathèque). Chacune demande un port de plusieurs milliers de lignes Android ; elles restent à faire.
- Compilation Qt et tests : validés par la CI « Lectura Linux — paquet natif » (pas de Qt en local).
- Ordre proposé pour la suite : 8 → 18, un commit « parity part NN » et une CI par partie.
