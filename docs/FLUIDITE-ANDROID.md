# Fluidité sur Android : réglages, diagnostic, configuration minimale

## Ce que fait l’application

- **Cadence automatique (défaut).** L’écran vise 60 i/s. L’application mesure la cadence réellement obtenue sur
  2 secondes, une fois par seconde pendant la lecture et l’enregistrement, et choisit parmi 60, 45 et 30 i/s.
  - Elle baisse après deux mesures sous 90 % de la cible.
  - Elle remonte après au moins 10 s de palier stable, à 96 % de la cible au moins. Une chute dans les 30 s qui
    suivent une remontée est un essai raté : le délai avant la suivante double (plafond 2 min). Ce délai ne revient
    au minimum qu’après 2 min sans remontée : pas d’allers-retours.
  - Si l’appareil atteint un niveau thermique de « modéré » ou plus, elle baisse d’une étape toutes les 2 s, et ne
    remonte pas tant que la chauffe dure.
- **Réglage manuel.** Écran : automatique, 30, 60, ou maximum de l’écran. Export : automatique, 30 ou 60.
  Les préréglages (Automatique, Standard, Élevée, Maximale) règlent ces deux choix d’un seul geste.
- **Export automatique : 60 ou 30 seulement.** Le palier 45 n’existe pas à l’export. Un export qui ne tient pas 60
  passe à 30 i/s et y reste jusqu’à la fin, sans remontée : pas de segment à 60 avec des trous, pas d’essai à 60.
  La cadence de l’écran garde ses trois paliers (60, 45, 30).
- **Export.** La durée de la vidéo et le son restent exacts quelle que soit la cadence : les images sont horodatées
  sur une grille de temps réel. Si la cadence baisse en cours d’export, la grille passe à la nouvelle cadence sur la
  case suivante : la vidéo reste régulière dans chaque segment. Une image qui n’est pas prête à son échéance est
  comptée dans « images sautées » ; si cela persiste, le décideur baisse la cadence.
- **Mode compatibilité** (« Affichage et fluidité »). Désactive le cadenceur et les décisions automatiques : l’écran
  reprend l’ancienne boucle à délai fixe à 60 i/s, et l’export automatique passe à 30 i/s fixe. Le diagnostic écrit
  « Boucle de dessin : compatibilité ». À utiliser si l’écran saccade davantage avec la cadence automatique.
- **Hologramme à l’export.** L’hologramme est dessiné dans la WebView et rafraîchi une image sur N (N de 1 à 3) : N
  est le plus petit nombre tel que la scène et l’hologramme tiennent le budget d’une image (80 % de sa durée). Entre
  deux rafraîchissements, la dernière image rendue est réutilisée ; le reste de la vidéo garde sa cadence. Si même N = 3
  ne tient pas, N = 3 est gardé et le diagnostic le signale (« budget non tenu »). L’hologramme à l’écran ne change pas.

## Pourquoi 60 Hz et non 90 Hz

C’est une règle volontaire, pas un défaut de réglage. En mode automatique, l’application demande à l’écran
**60 Hz au plus** (`applyDisplayMode` dans `MainActivity`) : la cadence visée est 60 i/s, avec les paliers 45 et 30, et
le décideur ne monte jamais au-dessus. Le « Diagnostic » indique donc « Écran : 60 Hz » sur un écran qui sait faire 90.

Raisons. Sur le Pixel 6 de l’utilisateur, 60 i/s n’a pas été tenu pendant l’export (décidé 30 i/s), et sur l’émulateur
la cadence de lecture à 60 i/s a des trous. Viser 90 i/s doublerait la charge de dessin et la chauffe, pour un gain que
l’export ne peut pas enregistrer : il est plafonné à 60 i/s, jamais 120.

Le réglage **Écran : maximum** demande la fréquence la plus haute de l’écran, à la même résolution (90 Hz si l’appareil
la propose). Il n’est pas le défaut, et il n’a pas encore été mesuré sur téléphone.

Proposition : garder 60 Hz en automatique. Ne proposer 90 Hz au décideur que pour un appareil où le diagnostic montre
90 i/s tenus pendant la lecture (96 % de la cible ou plus), et sans rien changer à l’export.

## Diagnostic

Dans la carte « Affichage et fluidité » (réglages), ouvrir **Diagnostic de fluidité**, puis **Copier le diagnostic** (presse-papiers, texte
court). Il contient : appareil et version d’Android, mémoire, fréquence de l’écran et modes disponibles, réglages
actifs, cibles demandées (en automatique : la cible réelle du décideur, pas le mot « automatique ») et raison de la
dernière décision, cadence de dessin sur 5 s (moyenne, minimum, trous) avec son **régime** (export, lecture ou repos)
et depuis quand il dure, **dernière mesure de lecture** (cadence, minimum, trous, il y a combien de secondes),
export (cadence, images sautées, bascules, temps par étape : raster, transfert GL, soumission GL/codec, par image),
**dernier export** s’il n’y en a pas d’en cours, avec son rafraîchissement d’hologramme, état thermique, température,
économie d’énergie.

La cadence n’est mesurée que pendant la lecture ou l’enregistrement. Au repos, rien n’est mesuré : cinq secondes après
l’arrêt, le diagnostic n’affiche plus de cadence de dessin, seulement le régime « repos » et la dernière mesure de lecture.

## Miniatures de l’Atlas HOLO

Le ZIP `miniatures-001-processeur.zip` est à plat : une entrée `<id>.png` par hologramme du catalogue, PNG 240 × 150
avec transparence (RGBA, ou palette avec tRNS). L’application lit ce format (`HoloAtlas.thumbnails`). Une miniature
absente ou non conforme est remplacée par une image de remplacement (symbole du domaine), jamais par un trou.

## Fenêtre Atlas HOLO

Panneau à droite : une ligne par domaine (icône, nom, nombre d’hologrammes, action), catalogue du domaine avec
miniatures, recherche en haut. Les miniatures ne sont téléchargées qu’à l’ouverture d’un catalogue, et vérifiées par
taille et SHA-256 d’après l’index. Si le réseau manque, la liste connue reste affichée et « Réessayer » apparaît.

## Bascules 45 → 30 : comportement attendu, et une correction

Sur émulateur, l’export automatique de 30 s avec une capacité simulée de 40 i/s a fait 4 bascules (45 → 30, 30 → 45,
45 → 30, puis attente doublée). Ce cas est attendu : 40 i/s est sous 45 × 0,90, donc le palier 45 ne tient pas, et la
remontée d’essai échoue.

Un défaut est apparu avec une capacité qui oscille (46 i/s pendant 9 s, 38 i/s pendant 3 s) : une remontée qui tenait
les 8 s d’essai remettait l’attente au minimum (10 s), et la chute suivante ne doublait donc pas l’attente. En
simulation, 24 bascules en 5 min. La correction : une chute dans les 30 s après une remontée compte comme un essai
raté, et l’attente ne revient au minimum qu’après 2 min sans remontée. Même profil : 12 bascules en 5 min. Les cas
stables (40, 46, 50, 70 i/s) ne changent pas. Coût accepté : après une baisse puis une reprise à 70 i/s, le retour à
60 prend 120 s au lieu de 91 s.

Ces chiffres viennent de simulations, pas d’un téléphone. Les tests JVM `FrameCadenceCheck` (oscillation : au plus 14
bascules en 5 min ; reprise : retour à 60 avant 150 s) s’exécutent en CI.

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
- Miniatures publiées : `android/tests/host/AtlasThumbCheck.java` lit le ZIP réel de la Release (CI `atlas-pack`) avec le
  code de l’application : taille et SHA-256 d’après l’index, 100 entrées à plat, correspondance avec le catalogue,
  PNG 240 × 150 avec transparence, miniature de CPU-013 conservée en artefact.
- Fenêtre Atlas de bout en bout (émulateur) : `android/tests/java/io/github/initdv/lectura/AtlasPanelChecks.java`
  (phase `atlas-panneau`) : ouverture, activation, index, icône de la ligne, catalogue avec miniatures, recherche
  « cache », puis réseau coupé et « Réessayer ».
- Émulateur : phase `cadence-mesure` (`android/tests/java/io/github/initdv/lectura/CadenceChecks.java`), y compris un
  export automatique avec une capacité simulée de 40 i/s.
