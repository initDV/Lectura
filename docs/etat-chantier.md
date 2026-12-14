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

## Passe de performance de l’hologramme à l’export (émulateur, run `49191240906` vert, commit `1870343`)

Mesures d’émulateur (x86, rendu logiciel, encodeur AVC logiciel). Chiffres du run `49189449089` (même code de mesure, avant `1870343`). Elles comparent des chemins entre eux ; elles ne
donnent pas un chiffre pour téléphone.

**Point 1, cache de l’hologramme à l’export** (`holo-export`, 60 i/s visés, 20 s, 720p, hologramme 640 × 720) :

| Chemin | Images encodées | i/s réels | Sautées |
|---|---|---|---|
| Ancien (dessin de la WebView dans le Picture à chaque image) | 556 | 27,8 | 644 |
| Cache, N = 1 (chaque image) | 713 | 35,7 | 487 |
| Cache, N = 2 | 750 | 37,5 | 450 |
| Cache, N = 3 | 744 | 37,2 | 454 |
| Cache, automatique | 655 | 32,8 | 545 |
| 30 i/s, N = 1 | 592 | 29,6 | 8 |

Le cache gagne environ 30 % (N = 2 : 37,5 contre 27,8 i/s) sur émulateur. Il ne tient pas le 60 i/s ici : la scène
seule prend une part du budget. Sûreté de `HoloExportCache` (anneau de 3 bitmaps) : argument, non testé. La file
entre le fil d’interface et l’encodeur ne contient qu’une image en attente (`Recording.room`). Une case n’est réécrite
qu’après deux rafraîchissements, donc après que les images qui la lisent sont encodées. Pas de verrou sur les pixels :
l’invariant tient seulement avec cette file de profondeur 1 et cet anneau de 3. À garder en tête si l’un des deux change.

**Point 2, coût de l’hologramme** (`holo-cout`, 100 hologrammes du pack `001-processeur` 0.7.1, ZIP installé) :

- Top 1 à 10 (ms par image, dessin + rastérisation) : `cpu-066` 72,4 · `cpu-067` 63,6 · `cpu-068` 62,1 ·
  `cpu-078` 51,2 · `cpu-039` 50,3 · `cpu-079` 49,8 · `cpu-093` 48,9 · `cpu-095` 48,5 · `cpu-082` 46,9 · `cpu-056` 46,7.
- Tous les hologrammes ont 2 filtres, 2 flous gaussiens (`stdDeviation`), 0 `<animate` et 2 `@keyframes`. Le coût vient
  donc des flous et des dégradés, pas des animations SMIL.
- `CPU-020` (`cpu-020-unite-load-store`, 17 Ko, ≈ 20 dégradés, 9 chemins) et `CPU-062` (`cpu-062-ring-mesh-fabric`,
  13 Ko, ≈ 9 dégradés) : leurs temps ne sont pas lisibles, la ligne des rangs 26 à 50 est coupée dans les annotations.
  Les compteurs de dégradés sont ceux des SVG du dépôt `initDV/atlas` (chaque balise ouvrante et fermante comptée,
  donc divisée par deux). Non mesuré : leur place dans le classement.

**Point 4, dessin matériel direct** (`surface-directe`, 120 images par chemin, 720p, `cpu-013`) :

- Chemin A (actuel, Picture puis bitmap) : 15,2 ms par image (enregistrement 14,5 + rastérisation 0,7).
- Chemin B (`lockHardwareCanvas` sur la surface d’entrée de l’encodeur AVC) : 36,1 ms par image (p90 78,0).
- Résultat : B est plus lent sur émulateur. L’encodeur AVC de l’émulateur est logiciel, donc ce résultat ne dit rien du
  matériel d’un téléphone. Rien n’est intégré. Décision reportée à une mesure sur téléphone.

**Point 5, diagnostic de cadence** : non observé. Pas encore lu sur un run.

**Point 6, 60 Hz** : règle volontaire inchangée (automatique = 60 i/s). Décision de l’utilisateur ouverte : garder 60,
ou ajouter 90 comme palier si l’appareil l’expose.

**Outils** : `gh workflow run android.yml -f mesures_seules=true` lance seulement `holo-cout`, `holo-export` et
`surface-directe` (rapport court). Le premier essai (`49188655098`) a échoué avant les mesures : l’APK de test n’était pas installé
sur ce chemin (corrigé en `55388c2`). Les contrôles de la suite complète (recette Atlas, mise à jour, comparaison)
sont désactivés dans ce mode.

Non vérifié : `atlas-panneau` absent de ce run ; `surface-directe` et `holo-export` mesurés une seule fois ; aucune
mesure sur téléphone pour cette passe.

## Passe 2 : N = 2, test d’export, sûreté, mesures versionnées

- Cache de l’hologramme à l’export : N = 2 fixe (`HoloExportCache.EVERY`), validé. Pas d’autre changement de cadence.
  L’écran reste à 60 Hz en automatique ; 90 ou 120 Hz seulement avec « Maximale ».
- Diagnostic : bouton « Test d’export de 10 secondes » (`ExportProbe`). Scène synthétique, 30 puis 60 i/s, chemin
  d’export actuel. Affiche les images réelles, les trous (images sautées) et les temps par étape. Rien n’est enregistré.
- Test de sûreté (`HoloCacheSafetyChecks`, phase `holo-securite`) : encodeur ralenti (60 ms par image), hologramme plein
  qui change d’état toutes les 6 images enregistrées. Chaque image de la vidéo est relue ; une image où deux couleurs se
  mêlent dans la zone de l’hologramme fait échouer le test.
- Mesures (`HoloCostChecks`, `mesures.py`) : chemin d’export réel (rafraîchissement du cache, enregistrement, rastérisation),
  640 × 720, 4 passages sur les 100 hologrammes du pack `001-processeur`. Le job `mesures` versionne les résultats dans
  `docs/mesures/<sha7>/` sur la branche courante (`holo-cout.csv`, `holo-cout-resume.md`, `resultats-*.txt`).
  Pas de branche `mesures` dédiée : le dépôt de cette session n’autorise que la branche courante.
- Dessin matériel direct : non intégré (voir la section précédente). À tester sur téléphone avec le bouton du diagnostic.

Run `49367322540` (commit `8c63499`, vert ; prerelease `atlas-test-8c63499`) :

- Export 720p, 20 s, 60 i/s visés : ancien chemin 18,4 i/s réels ; N = 1 : 23,0 ; N = 2 : 26,3 ; N = 3 : 26,2 ; valeur
  validée (N = 2) : 26,3. À 30 i/s, seul N = 1 a été mesuré : 22,5 i/s réels, 150 images sautées. Le run précédent donnait
  27,8 et 37,5 i/s : les niveaux absolus varient d’un run à l’autre (charge de l’émulateur). Le sens reste le même.
- Test de sûreté : 150 images relues, 4 états vus, 4 images de fond avant chargement, 0 image mélangée. Pas de contrôle
  négatif (un cache volontairement cassé qui devrait échouer) : le test n’a pas encore prouvé qu’il détecte un mélange.
- Mesures par hologramme (`docs/mesures/8c63499/`) : CPU-020 rang 74 (22,5 ms), CPU-062 rang 65 (23,4 ms), dix plus lourds
  entre 30,1 et 43,3 ms. Ils ont tous 2 filtres, 2 flous, 0 SMIL, 0 masque ; les compteurs du SVG ne prédisent pas le
  temps (corrélations proches de 0). Écart entre passages (2 à 4) : médiane 3,7 ms, maximum 60 ms (`cpu-046`). Le haut du
  classement n’est donc pas fiable au-delà de quelques ms.
- La rastérisation du Picture coûte environ 10 à 12 ms pour tous les hologrammes : coût fixe de l’émulateur, indépendant
  du contenu. Le rafraîchissement de la WebView porte l’écart entre hologrammes.
- Non vérifié : compilation des nouveaux harnais et de la classe `ExportProbe` (uniquement en CI) ; test de sûreté
  jamais exécuté avant ce run ; probe jamais exécuté sur téléphone.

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

Deux au plus. État vérifié par `gh release list` :

- `atlas-test-8c63499` : nouvelle prerelease (cache N = 2, test d’export de 10 s dans le diagnostic, test de sûreté du cache, mesures versionnées). À installer. Lien : https://github.com/initDV/Lectura/releases/tag/atlas-test-8c63499
- `atlas-test-d426d6f` : gardée pour comparaison. https://github.com/initDV/Lectura/releases/tag/atlas-test-d426d6f
- `atlas-test-b6e0062` : retirée après publication de `atlas-test-8c63499` (deux prereleases au plus).
- `atlas-test-6b7ce64` : n’existe pas en ligne (ni release, ni tag). Mention erronée dans une note antérieure.

## Configuration minimale

Voir `docs/FLUIDITE-ANDROID.md` (réglages, diagnostic, configuration minimale, vérifications).
