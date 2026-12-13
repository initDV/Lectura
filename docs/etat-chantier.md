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

## Non terminé

- Étape 4, dessin matériel direct sur la surface de l’encodeur : non implémenté. Gain non chiffré sur téléphone.
- Étape 4, hologramme redessiné une image sur deux : non implémenté. Un Bitmap partagé entre le fil d’interface
  et l’encodeur risque une course ; à faire seulement si le 60 i/s n’est pas tenu.
- Étape 5, cadence de l’hologramme dans les préréglages : non reliée (la vue hologramme est dessinée à chaque image).
- Étape 7, fenêtre latérale du catalogue Atlas : non commencée à la date de cette note.

## Chiffres

Voir la section « Mesures » ci-dessous, complétée à chaque run CI.

## Mesures

_En cours._

## Prereleases

_À compléter._

## Configuration minimale

Voir `android/README.md`, section « Fluidité ».
