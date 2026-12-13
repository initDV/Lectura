# Fluidité sur Android : réglages, diagnostic, configuration minimale

## Ce que fait l’application

- **Cadence automatique (défaut).** L’écran vise 60 i/s. L’application mesure la cadence réellement obtenue sur
  2 secondes, une fois par seconde pendant la lecture et l’enregistrement, et choisit parmi 60, 45 et 30 i/s.
  - Elle baisse après deux mesures sous 90 % de la cible.
  - Elle remonte après au moins 10 s de palier stable, à 96 % de la cible au moins. Si la remontée échoue, le délai
    avant la suivante double (plafond 2 min) : pas d’allers-retours.
  - Si l’appareil atteint un niveau thermique de « modéré » ou plus, elle baisse d’une étape toutes les 2 s, et ne
    remonte pas tant que la chauffe dure.
- **Réglage manuel.** Écran : automatique, 30, 60, ou maximum de l’écran. Export : automatique, 30 ou 60.
  Les préréglages (Automatique, Standard, Élevée, Maximale) règlent ces deux choix d’un seul geste.
- **Export.** La durée de la vidéo et le son restent exacts quelle que soit la cadence : les images sont horodatées
  sur une grille de temps réel. Si la cadence baisse en cours d’export, la grille passe à la nouvelle cadence sur la
  case suivante : la vidéo reste régulière dans chaque segment. Une image qui n’est pas prête à son échéance est
  comptée dans « images sautées » ; si cela persiste, le décideur baisse la cadence.
- **Hologramme.** Il s’anime dans une WebView, avec ses propres animations. Sa cadence ne se règle pas depuis la
  boucle de l’écran : une réduction réelle demande une copie hors écran, qui n’est pas encore mesurée.

## Diagnostic

Dans la carte « Affichage et fluidité » (réglages), ouvrir **Diagnostic de fluidité**, puis **Copier le diagnostic** (presse-papiers, texte
court). Il contient : appareil et version d’Android, mémoire, fréquence de l’écran et modes disponibles, réglages
actifs, cibles demandées et raison de la dernière décision, cadence mesurée sur 5 s (moyenne, minimum, trous),
export (cadence, images sautées, bascules, temps par étape : raster, transfert GL, soumission GL/codec, par image),
état thermique, température, économie d’énergie.

## Configuration minimale

- **Android 12 ou plus récent** (`minSdkVersion` 31 dans le manifeste). Le niveau thermique n’est lu qu’à partir
  d’Android 10 (API 29) ; en dessous, il est absent du diagnostic.
- **Encodeur vidéo** capable du format et de la cadence choisis. Sans encodeur utilisable, l’export l’annonce
  (« Aucun encodeur vidéo utilisable en WxH à N i/s. ») au lieu d’échouer en silence.
- **Mémoire.** Aucune valeur minimale n’est encore mesurée. Le diagnostic donne la mémoire totale et la mémoire
  disponible de l’appareil.
- **Mesures faites à ce jour** : émulateur de la CI, pas un téléphone réel. Les chiffres du téléphone de
  l’utilisateur viendront du diagnostic copié depuis l’application.

## Vérifications

- Logique pure (décideur, cadenceur, grille d’export) : `android/tests/host/FrameCadenceCheck.java`, sur des
  appareils simulés (tient 60, tient 45, s’effondre, chauffe, zone morte, plafond, mesure inconnue).
- Émulateur : phase `cadence-mesure` (`android/tests/java/io/github/initdv/lectura/CadenceChecks.java`), y compris un
  export automatique avec une capacité simulée de 40 i/s.
