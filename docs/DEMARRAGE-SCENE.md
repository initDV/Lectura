# Démarrage, commandes et cadrage de Lectura

## Essayer la scène

- `/app/` reste la page de téléchargement. **Utiliser dans le navigateur** ouvre la scène `#/scene` ; le lien APK reste celui de la release publique.
- Le **dock** réunit Lire/Pause/Reprendre, Arrêter, volume, muet et plein écran. Sur le Web, il propose aussi un raccourci Taille. Sur Android, **Taille du personnage**, **Mouvements du personnage** et **Enregistrer la vidéo** sont réunis dans **Scène**. La vitesse et la présentation sont dans **Avancé**, sous le texte. Passer en plein écran ne change pas la lecture ni le mode présentation.
- **Scène** ouvre le cadrage avec aperçu direct : taille 55–400 % (240 % par défaut), zoom 65–100 %, positions X/Y ±35 %, largeur et hauteur du terminal ou de l’espace HOLO, fond uni et éclairage. Les cadres Classic et Atlas sont mémorisés séparément. Sur un écran étroit, le Classic Web empile le personnage et le terminal ; Android garde le personnage devant le terminal à droite. Dans Atlas, l’espace HOLO remplace le texte dans le même cadre, au-dessus du personnage en cas de recouvrement.
- **Paramètres** mène à Personnages, Voix, Application, Avancé et À propos. Le menu **⋮** regroupe les actions du projet, l’aperçu silencieux et la capture PNG (et la vidéo sur le Web). Les tiroirs se ferment avec le bouton de fermeture, le fond, la poignée ou Échap/Retour. Les captures PNG et vidéo reprennent le cadrage du plateau, avec des marges si le ratio diffère, sans filmer les commandes.

## Ce qui n’est plus requis au démarrage

Seul le personnage sélectionné est monté. Les autres fiches et dessins sont lus à la demande ; aucun gabarit mis en cache n’est modifié par l’animation. Les deux robots et les cinq lectrices SVG restent disponibles. Les 100 clips des lectrices partagent les mêmes courbes Web/Android ; ils n’ajoutent aucun modèle 3D et ne changent ni le son ni les visèmes. Voir [les gestes des lectrices](AICHA-PWA.md).

Le SW vérifie les fichiers du shell avant de proposer une mise à jour et refuse le mélange de deux builds. Il laisse le shell précédent actif si l’installation échoue. Un autre onglet ouvert sur la scène doit être fermé avant le rechargement. Les projets, brouillons et voix téléchargées ne sont pas effacés. Le codec AAC de secours est chargé et gardé au premier usage, hors précache initial.

**Atlas sur le Web** : les 574 JSON de données ne font plus partie du précache. Après installation du shell seul, la scène Classic et le texte se rouvrent hors ligne. Pour emporter les planches et leur répertoire, choisir **Paramètres → À propos → Télécharger l’Atlas hors ligne**. Le téléchargement reprend les fichiers déjà reçus. Sans pack, Atlas laisse le texte lisible. Android conserve ses paquets embarqués.

## Banc Web : mêmes ressources, sans voix HD

Chromium, profil neuf à chaque passage, 390 × 780, CPU ralenti ×4. Le serveur impose un débit **partagé** de 125 000 o/s (1 Mbit/s), 120 ms de délai par requête, gzip quand utile. Les valeurs de temps suivantes sont des médianes de trois essais par build.

| Mesure | Référence `fa3307b6aa` | Candidat `70c36ed5d8` |
| --- | ---: | ---: |
| Première scène, SVG visible + 2 images | 4,65 s | 2,74 s |
| Navigation → contrôle du SW | 93,38 s | 12,61 s |
| Corps HTTP reçus jusqu’au contrôle (sans en-têtes) | 9 434 518 o | 577 833 o |
| Dont JSON Atlas | 8 827 749 o | 0 o |
| Réouverture à chaud | 4,64 s | 0,79 s |
| Réouverture une fois le réseau coupé | 0,27 s (3/3) | 0,23 s (3/3) |

Le contrôle du SW arrive **après** l’affichage initial. La baisse d’environ 94 % correspond au transfert jusqu’à ce contrôle, pas à un téléchargement d’Atlas complet ni au premier son. Ce serveur de mesure ne sert que le shell et son SW ; il ne mesure ni le débit Pages ni un téléphone. Le build candidat compte **295 718 o gzip** de code maison, styles et polices (seuil **320 Kio**, JS Atlas inclus). Les dimensions, codecs et animations restent vérifiés séparément.

## Rejouer

```sh
npm ci
npm test
npm run build
node tools/serve.mjs dist 4850
# Dans un second terminal, avec Playwright et Chromium disponibles :
export PLAYWRIGHT_MODULE=playwright LECTURA_URL=http://127.0.0.1:4850/
node tests/scene-demarrage.browser.mjs rapport-demarrage.json dist
node tests/scene-commandes.browser.mjs
node tests/atlas-cadrage.browser.mjs
node tests/atlas-ouverture.browser.mjs rapport-atlas.json
ATLAS_VIDEO=1 node tests/atlas-pwa.browser.mjs
# Si les deux builds sont disponibles :
node tests/atlas-migration.browser.mjs /chemin/ancien/dist dist 15000
```

`CHROMIUM` désigne un autre exécutable Chromium si nécessaire. `SCENE_CAPTURES` et `ATLAS_CAPTURES` permettent de conserver les preuves. La migration teste aussi le remplacement d’un fichier de shell, l’éviction d’une entrée et le rechargement avec un deuxième onglet pour les nouvelles versions du SW. Le test vidéo précharge le module AAC avant la coupure, puis produit un MP4 de la scène sans réseau.

## Recette Android du candidat

`bash android/build.sh --check` compile l’application et l’instrumentation sans fabriquer de binaire. La [recette `46552070170`](https://github.com/initDV/Lectura/actions/runs/46552070170) a passé les contrôles avec un certificat de test sur un émulateur **API 31 x86_64** hors réseau : dock 320 × 568, lecture et cadrage à 390 × 780, accès aux tiroirs, et 408 poses comparées entre le Web et Android. À 390 × 780, l’instrumentation a relevé **689 ms** de `onCreate` au premier dessin (`sceneDrawMs`). C’est un relevé ponctuel, pas un démarrage complet, une comparaison avant/après ou un délai jusqu’au premier son.

La même recette a testé Estelle INT8 sur 36 phrases : première lecture avant que le WAV ne soit disponible, pause au bord du tampon et reprise, même WAV/SRT en mode complet. À 200 % d’écoute, le niveau hors silence gagne **5,62 dB RMS** par rapport à 100 %, sans modifier le WAV exporté. Voir [parité Android](ANDROID_PARITE.md) et [gain Estelle](VOIX-FR.md).

[Rapports d’instrumentation et captures de ce premier essai](https://github.com/initDV/Lectura/actions/runs/46552070170/artifacts/15441547497).

### PNG et MP4 natifs hors ligne

La [recette complémentaire `46590770161`](https://github.com/initDV/Lectura/actions/runs/46590770161) (`a09c55b`, émulateur API 31 x86_64, certificat de test) reprend les commandes et Estelle, et exerce les modes d’instrumentation `scene-video` et `atlas` :

- **Classic** : capture PNG 1080 × 1920, import et export SRT/VTT, puis enregistrement d’Aïcha en MP4 H.264/AAC 720 × 1280. Deux images décodées contrôlent le déplacement du bord du terminal après un réglage pendant la prise et l’absence de l’indicateur REC. Le WAV de test reste audible dans le fichier malgré le muet d’écoute. Le MP4 de 2,50 s est téléchargé et relu dans **Mes vidéos**.
- **Atlas** : 15 000 planches rendues, 6 424 animations contrôlées, parité du cadre PNG/vidéo. Le MP4 H.264/AAC 720 × 1280 est décodé avec le son et contrôlé à trois instants : prisme, retour au texte, puis deux lignes de la planche grep. Le répertoire s’est ouvert en 431 ms à froid et 26 ms avec l’index en mémoire (un relevé par état, clic → pré-dessin).

L’[archive de cette recette](https://github.com/initDV/Lectura/actions/runs/46590770161/artifacts/15460055384) contient les MP4, leurs images décodées et `surfaces/sha256-mp4.txt` : les fichiers transférés correspondent aux fichiers vérifiés sur l’émulateur. La prise Classic a soumis **28 images (11,5 i/s)** à l’encodeur sur cet essai.

### MP4 paysage et 4K

La [recette `46593259646`](https://github.com/initDV/Lectura/actions/runs/46593259646) (`ac72150`) ajoute les contrôles `scene-video-paysage` et `video-uhd`. La scène est restée en portrait à 390 × 780 sur l’émulateur hors réseau ; le ratio du fichier est choisi séparément dans le menu.

- **HD 16:9 (1280 × 720)** : MP4 H.264/AAC de 2,167 s relu depuis **Mes vidéos**. Le cadrage s’adapte sans étirer la scène ; les marges latérales, l’ajustement du terminal pendant la prise et le son maintenu malgré le muet d’écoute sont vérifiés. Les horodatages sont strictement croissants dans chacune des pistes. Le fichier contient 33 échantillons vidéo et 100 audio. Le même contrôle passe en HD portrait.
- **4K 9:16 (2160 × 3840) et 16:9 (3840 × 2160)** : les deux rendus sont produits aux dimensions natives et le raster des commandes est comparé au dessin direct. Aucun encodeur compatible n’est annoncé pour ces résolutions sur cette image Android 12. Dans les deux cas, Lectura explique le refus, conserve le choix 4K et la position de lecture. **Utiliser la HD** change la résolution uniquement sur demande, sans changer le ratio ni lancer une prise.

L’[archive de la recette complète](https://github.com/initDV/Lectura/actions/runs/46593259646/artifacts/15460592038) contient les trois MP4 HD avec leurs SHA‑256, les images UHD et les captures des refus. La prise paysage a soumis **15,4 images/s** (écart maximal de 200 ms entre ses horodatages vidéo) : la recette valide le contenu, pas une cadence de 30 i/s. **Aucun fichier vidéo 4K n’a été encodé** sur cet émulateur. L’encodage UHD et la cadence sur un téléphone ARM64 restent à mesurer ; aucun APK de distribution n’a été publié.
