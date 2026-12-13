# État du chantier : fluidité et Atlas (Android)

Mis à jour pendant le travail autonome. Branche : `arena/d2229c4f-lectura`.

## Terminé (code poussé, à valider par la CI)

- Étape 1, boucle de rendu : trois régimes (export, lecture, repos) au lieu de la minuterie fixe de 26 ms.
  Lecture : délai `1000/cible − 4 ms`, soit 13 ms pour 60 i/s. Repos : 60 ms (15 i/s). Écran assombri : 125 ms.
- Étape 2, fréquence d’affichage : `preferredDisplayModeId` demandé selon le réglage (30, 60, ou maximum).
  Même résolution que le mode actif ; le plus haut mode sans dépasser la cible. Défaut : 60 i/s.
- Étape 3, mouvement : vérification faite, aucun changement. La pose du personnage est calculée à partir de
  l’horloge à chaque dessin (`Sprite`, `AichaStage`, `AichaRig`). Le style « saccade » de robot_rouge est conservé.
- Étape 4, export : cadence 30 ou 60 i/s (réglage « Cadence » du panneau vidéo, jamais 120). La grille d’export
  est dans `MediaExport.Recording.submit` ; la boucle d’écran suit la cadence d’export pendant l’enregistrement.
  Les images sautées sont comptées (trous de grille et images abandonnées par l’encodeur).
- Étape 5, qualité : préréglages Standard (écran 60, export 30), Élevée (60, 60), Maximale (écran au maximum, export 60).
  Défaut : Standard.
- Étape 6, diagnostic : menu « Affichage et fluidité » → « Diagnostic de fluidité » (appareil, modes d’écran,
  fréquence demandée et appliquée, cadence de dessin sur 5 s, trous, export, chauffe, batterie, économiseur).

## Direction en cours (non commitée à la date de cette ligne, non validée)

Décision de l’utilisateur : avancer sans attendre le téléphone ; la validation passe par la CI et l’émulateur.
- Cadence automatique par défaut (60, puis 45, puis 30 i/s), décideur pur `FrameCadence.Governor`, testé dans
  `FrameCadenceCheck` (tient 60, tient 45, s’effondre, chauffe, plafond, mesure inconnue).
- `Stage` réintègre `FrameCadence.Pacer` pour la lecture et l’enregistrement, et ne dépend plus de `onDraw` pour
  continuer. C’est le point qui avait échoué en CI (`49046547399`, `49049725528`) : il faut le voir passer.
- Export : grille segmentée (`Recording.Grid`) ; une bascule de cadence ne fait pas reculer les horodatages.
- Bouton « Copier le diagnostic » et temps par étape dans le rapport. Chauffe : baisse automatique, signalée.
- Vérifié en CI : `android` (`49137329732`, commit `3cf3af4`) vert, compile tout le code et les tests, émulateur
  compris. `atlas-pack` (`49139343479`, commit `a6f628d`) vert : les tests JVM de `FrameCadenceCheck` passent.
  Le premier essai (`49137327893`) avait échoué à la compilation : trois variables de boucle en conflit
  (corrigé dans `a6f628d`, sans changement de logique).
- Émulateur, export automatique (départ 60, capacité simulée 40 i/s, 30 s) : 960 images encodées, 59 sautées,
  4 bascules, cadence finale 30 i/s. Quatre bascules pour une capacité fixe : probable essai de remontée raté
  (45 → 30). À surveiller ; pas de conclusion sur un seul run.
- Non vérifié : le menu « Copier le diagnostic » n’est pas testé sur appareil ; la cadence automatique de l’écran
  n’est pas mesurée sur téléphone.
- Non fait : hologramme à cadence réduite (la WebView s’anime seule), mesure sur téléphone. Le compilateur Java n’est pas disponible dans le bac à sable : la compilation réelle se fait en CI.

## Mesuré, non retenu dans l’application

- Cadenceur calé sur les battements (`FrameCadence.Pacer`) : mesuré dans `CadenceChecks` (lignes « cadenceur »),
  il réduit un peu les trous à 60 i/s sur émulateur, sans seuil de gain établi. Deux runs CI avec ce cadenceur dans
  `Stage` ont échoué sur des tests de lecture ou d’export (`atlas-natif`, puis `quatre-gestes`) ; le code est retiré
  de `Stage` dans un premier temps ; il y est réintégré depuis `3cf3af4` (CI `android` verte). Gain sur téléphone
  non établi.

## Non terminé

- Étape 4, dessin matériel direct sur la surface de l’encodeur : non implémenté. Gain non chiffré sur téléphone.
- Étape 4, hologramme redessiné une image sur deux : non implémenté. Un Bitmap partagé entre le fil d’interface
  et l’encodeur risque une course ; à faire seulement si le 60 i/s n’est pas tenu.
- Étape 5, cadence de l’hologramme dans les préréglages : non reliée (la vue hologramme est dessinée à chaque image).
- Étape 7, fenêtre latérale de l’Atlas HOLO : écrite (`HoloAtlasPanel`). Contrôlée en CI : ZIP réel des miniatures
  (`AtlasThumbCheck`) et parcours complet dans l’émulateur (`AtlasPanelChecks`, phase `atlas-panneau`). Pas encore
  vérifiée sur téléphone.

## Chiffres

Run `49143648325` sur `d426d6f` (émulateur, phase `cadence-mesure`, une passe) : 60 i/s moyenne 50,9, plus basse
22,7, 40 trous ; 30 i/s moyenne 29,8, 2 trous ; cadenceur 30 i/s moyenne 30,0, 0 trou ; cadenceur 60 i/s moyenne 51,1,
47 trous. Export 720p 30 s : 30 i/s, 899 encodées (30,0 i/s), 1 sautée ; 60 i/s, 1796 encodées (59,9 i/s), 4 sautées.
Export automatique (départ 60, capacité simulée 40 i/s) : 960 encodées, 60 sautées, 4 bascules, cadence finale 30 i/s.
Le panneau Atlas n’est pas couvert par l’émulateur : seule la compilation et les contrôles JVM du catalogue le
vérifient.

Mesures sur émulateur CI (Android 12, écran 60 Hz). Ce ne sont pas des mesures du téléphone : le diagnostic
de l’application donnera celles du téléphone. Une seule passe de 6 s par ligne (sur un émulateur chargé, la
variance d’une passe à l’autre est de l’ordre de 1 à 5 i/s, voir la ligne « ancien réglage » entre deux runs).

Planificateur d’écran (`CadenceChecks`, `cadence-mesure`), moyenne · plus basse · trous :

| Réglage | Run `9d9abba` | Run `bdb69f3` (cadenceur calé sur les battements) |
|---|---|---|
| Ancien délai 26 ms | 30,0 · 24,7 · 0 | 29,8 · 20,1 · 0 |
| Délai 30 i/s (29 ms) | 30,0 · 28,4 · 0 | 29,8 · 20,1 · 0 |
| Délai 60 i/s (13 ms) | 43,8 · 14,8 · 67 | 48,8 · 22,4 · 52 |
| Cadenceur 30 i/s | — | 30,0 · 28,0 · 0 (relance : 30,0 · 29,1 · 0) |
| Cadenceur 60 i/s | — | 49,3 · 19,5 · 42 (relance : 52,8 · 24,8 · 26) |

Lecture honnête : **60 i/s n’est pas tenu sur l’émulateur, avec aucun des deux planificateurs**
(45 à 53 i/s selon le run). Le 30 i/s tient. Le cadenceur réduit les trous à 60 i/s (moyenne des deux runs :
34 trous contre 60 avec le délai ; moyenne 51 i/s contre 46 i/s) : gain faible, à confirmer. Il n’est pas chiffré
comme un progrès établi, les runs varient beaucoup entre eux.
La mesure est aussi faussée par la scène de l’application qui dessine en même temps (le planificateur de
test partage la fenêtre). À refaire sur téléphone avec le diagnostic.

Export (file réelle, scène synthétique 720p, 30 s) :

| Cadence visée | Run `9d9abba` (images encodées, i/s réels, sautées) | Run `bdb69f3` |
|---|---|---|
| 30 i/s | 898 · 29,9 · 2 | 899 · 30,0 · 1 |
| 60 i/s | 1794 · 59,8 · 6 | 1796 · 59,9 · 4 |

Échec transitoire : le run `49046547399` a échoué une fois sur `atlas-natif` (dialogue d’export non ouvert, position 0 ms) ;
la relance a réussi sans changement de code. Le test le signale lui-même comme sensible à un émulateur chargé.

Netteté de l’hologramme (E7 contre E8, 16:9, 9:16, 1:1) : voir les journaux `holo-capture`
(run `49043731927`, E8 à 33 ms par image en 16:9 : mesure émulateur).

## Prereleases

- `atlas-test-6b7ce64` (à installer) : https://github.com/initDV/Lectura/releases/tag/atlas-test-6b7ce64 ; fin des étapes 1 à 3 (fréquence d’écran, cadence d’export, qualité et diagnostic de fluidité inclus). Run `49051625146`, succès.
- `atlas-test-095f2ae` : prerelease précédente (Atlas, placement, export). Garder pour comparaison.
- `atlas-test-638e3b6` : supprimée (placement défectueux).

## Configuration minimale

Voir `docs/FLUIDITE-ANDROID.md` (réglages, diagnostic, configuration minimale, vérifications).
