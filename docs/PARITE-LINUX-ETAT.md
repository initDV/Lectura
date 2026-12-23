# Parité Linux ← Android : état par partie

Référence : code Android (`android/src/io/github/initdv/lectura/`, `src/i18n/fr.js`, `android/assets.mjs` pour les libellés `android.*`).
Pas de rapport intermédiaire : cette note suit le brief « parity part NN ».

| Partie | Titre | État | Commit | Écarts restants |
|---|---|---|---|---|
| 1 | Cycle de vie et fenêtre | Faite | `57eb7d1` | Ordre Retour Atlas → Scène : Linux n’a pas de route Atlas |
| 2 | Modèle projet `.lectura` | Faite | `b2583ec` | Champs inconnus conservés (Linux) ; tutoriel sans exemple final (partie 29) |
| 3 | Bibliothèque des projets | Faite | `b0d9039` | Renommer et choix de dossier gardés (Android n’a ni l’un ni l’autre ici) ; confirmation avant ouverture gardée (Android remplace le brouillon sans demander) : **décision à prendre** |
| 4 | Navigation globale | Partielle | — | Onglet **Cerveau** absent (Android : entre Réglages et Appli ; Linux : dans le panneau HOLO) : **change l’interface, accord de Rak requis**. Menu Appli : manquent Affichage, carte Atlas, Données d’usage, Aide |
| 5 à 18 | Réglages, scène, personnages, robots, mood, intro, lecture, script, voix, import, HD, Estelle, Atlas, planification, affichage HOLO, projection, export, médiathèque | Non commencées | — | — |

## Partie 1 — fichiers
- Android lus : `MainActivity.java` (onCreate, onPause, onDestroy, onBackPressed), `ExportUi.java` (background/foreground), `Project.java` (`Library.draft`).
- Linux touchés : `linux/src/window.cpp`, `linux/src/window.hpp`.

## Partie 2 — fichiers
- Android lus : `Project.java` (fromJson, json, recalc), `Library` (draft, save, duplicate), `SpeechPlan.java` (limite 12 000).
- Linux touchés : `linux/src/model.cpp`, `linux/src/draft.cpp`, `linux/src/draft.hpp`, `linux/src/window.cpp`, `linux/tests/checks.cpp` (`projectNormalisation`, `draftAfterSave`).

## Partie 3 — fichiers
- Android lus : `Screens.java` (ProjectBrowser), `MainActivity.java` (open), `src/i18n/fr.js` (accueil.*), `android/tests/java/.../ProjectLibraryChecks.java`.
- Linux touchés : `linux/src/library_dialog.cpp`, `linux/src/library_dialog.hpp`, `linux/tests/checks.cpp` (`libraryPagingAndDelete`).

## Vérification
- Compilation Qt et `lectura-tests` : **non exécutées en local** (pas de Qt dans le sandbox). Valider par la CI « Lectura Linux — paquet natif » et par `linux-desktop`.
- `lectura-pure-tests` : passe en local (cœur sans Qt).
