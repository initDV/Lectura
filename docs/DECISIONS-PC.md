# Décisions de la version PC (Linux natif)

Journal des choix faits pendant la mise à parité PC ↔ Android. Chaque entrée indique le choix et la raison, pour pouvoir le relire.

## D1 — Pas de branche dédiée à la version PC

- **Choix** : tout le travail reste sur la branche de session `arena/d2229c4f-lectura`.
- **Raison** : la session ne travaille que sur une seule branche, et Arena suit cette branche. Créer une branche PC aurait fait sortir le travail de la session. Aucune branche n'a donc été créée ni poussée.

## D2 — Vérification uniquement par la CI `linux.yml`

- **Choix** : la version PC n'est compilée et testée que par la CI (`.github/workflows/linux.yml`, Debian 12).
- **Raison** : l'environnement de travail n'a ni Qt 6, ni librsvg, ni cmake, ni ffmpeg, et `apt` n'est pas accessible. Les statuts « fait » de `PARITE-PC-ANDROID.md` ne viennent donc pas d'une exécution locale. Les statuts « à vérifier » attendent un run CI ou un test sur machine réelle.

## D3 — « À vérifier » n'est pas compté comme « fait »

- **Choix** : une fonction présente dans le code mais jamais exécutée reste « à vérifier ».
- **Raison** : éviter de déclarer la parité sur de simples lectures de code.

## D4 — Moteurs vocaux propres à Android non portés

- **Choix** : Kokoro (Sherpa-ONNX), Estelle (Pocket TTS, Mimi) et Piper restent Android seulement. Le PC garde eSpeak NG et Siwis HD.
- **Raison** : chacun ajoute un runtime, un modèle et une licence à vérifier, et augmente la taille du paquet. Le « garde la taille de l'application raisonnable » demandé exclut de les embarquer sans décision explicite.

## D5 — Pas de mise à jour automatique sur PC

- **Choix** : aucune vérification de version au démarrage. La mise à jour se fera par `apt` (paquet `lectura`), une fois qu'un dépôt existe.
- **Raison** : le « hors ligne, sans compte, sans statistique » interdit une requête réseau au lancement. Le mécanisme Android (`Updater`) lit l'API GitHub, ce que le PC ne doit pas faire.

## D6 — Pas de télémétrie

- **Choix** : aucune collecte, sur PC. La télémétrie Android reste vide tant qu'aucun serveur n'est défini (`Telemetry.java`), et n'est pas portée.
- **Raison** : garde-fou « sans statistique ».

## D7 — Médiathèque et bibliothèque de projets : à décider

- **Choix** : non tranché à ce stade. Sur PC, la bibliothèque pourrait s'appuyer sur un dossier de l'utilisateur plutôt que sur une base privée. Le « partage » Android (URI avec autorisation temporaire) n'a pas d'équivalent direct sur PC.
- **Raison** : le modèle Android repose sur MediaStore et des URI, qui n'existent pas sur Linux. Le choix dépend de votre décision sur l'emplacement des fichiers. Je ne le fais pas seul.

## D8 — Aucune donnée utilisateur modifiée

- **Choix** : aucune modification de projets ou de données existantes. Les tests n'écrivent que dans des dossiers temporaires.
- **Raison** : garde-fou « n'efface ni ne réécrit jamais de données ».

## D9 — Aucune publication PC dans cette passe

- **Choix** : pas de tag ni de release pour la version PC. Le paquet n'est construit que par la CI, en artefact.
- **Raison** : aucune demande de publication pour la version PC. Les publications exigent une demande explicite.

## D10 — Version Android intacte

- **Choix** : aucun fichier sous `android/` n'est modifié pour cette passe.
- **Raison** : demande explicite. Les fichiers Android ne servent qu'à la lecture comme référence.
