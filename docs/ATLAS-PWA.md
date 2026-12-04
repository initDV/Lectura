# Atlas dans la scène de Lectura

Dans Lectura Web, **Menu → Atlas** affiche le fond bleu nuit, avec le personnage à gauche et **la zone de texte agrandie à droite**. Il n’y a qu’un cadre : l’hologramme y remplace le texte, sans changer ses dimensions ni sa position. La barre du terminal n’est pas affichée. Même lorsqu’une planche masque le texte, il continue à se révéler et à défiler. Il réapparaît à la position de lecture dès que le dessin disparaît. Choisir **Atlas** une seconde fois restaure le terminal classique. Ce choix d’affichage est gardé sur l’appareil, indépendamment du projet.

Le catalogue partagé regroupe **95 005 fiches** : les 25 005 fiches éditoriales et 70 000 dessins SVG officialisés, consultables par leur fiche propre. Voir l’[inventaire du catalogue](ATLAS-CATALOGUE.md) et le [format des paquets](ATLAS-PAQUETS.md).

## Essayer les planches animées

Activer **Menu → Atlas**, coller un des textes ci-dessous dans l’éditeur, puis cliquer sur **Lire** (ou sur **Menu → Aperçu sans son**) :

- **Condensation** — « La vapeur redevient liquide sur la paroi froide du verre. De petites gouttes se forment. Les gouttes se rejoignent puis glissent le long du verre. La lecture continue. » La paroi s’éclaire, les gouttes se forment à l’extérieur, puis se rejoignent et descendent.
- **Dossier parent** — « Pour remonter au dossier parent, on part du dossier atelier. Deux points consécutifs font remonter d’un niveau vers le dossier qui le contient. » Le tracé remonte d’un seul niveau dans l’arborescence.
- **Tranchée couverte** — « Voici la construction en tranchée couverte. On ouvre la chaussée. On construit le tunnel. Puis on rétablit la chaussée. » La coupe met en avant chaque étape.
- **Réseau local** — « Dans un réseau local, le routeur relie les appareils. Les appareils échangent des données. La lecture continue. » Le routeur s’allume, les liens se dessinent puis un signal circule seulement lorsqu’un échange est lu.

Les planches ont des étapes propres à leur dessin. L’[inventaire et les sources](ATLAS-CATALOGUE.md) détaillent le contenu des collections. Certaines suivent un trajet (un rayon, une flèche, une orbite) ; d’autres éclairent une partie de la planche (une colonne, une couche, une observation). Si la lecture nomme la notion sans en décrire les étapes, les éléments importants sont mis en avant brièvement, sans inventer un trajet ni lancer de boucle.

### Les 21 ajouts aux planches du prototype

| Domaine | Planches ajoutées |
| --- | --- |
| Astronomie | Phases de la Lune, éclipse de Soleil, saisons |
| Physique | Prisme optique, propagation du son, conduction thermique |
| Le vivant | Germination, photosynthèse, pollinisation, respiration pulmonaire |
| Mathématiques | Symétrie axiale, pourcentage, moyenne arithmétique, aire et périmètre |
| Terre et techniques | Bassin versant, dorsale océanique, filtration d’un mélange, panneau photovoltaïque, recyclage du papier |
| Terminal | Copier ou déplacer un fichier, tube entre commandes |

Pour voir le rayon et les couleurs se séparer :

> Dans un prisme optique, le rayon de lumière blanche arrive sur le verre. À la sortie, les couleurs se séparent : du rouge au violet. La lecture continue.

- **Éléments** — « Voici l’atome d’oxygène. La répartition des électrons montre deux couches. Le numéro atomique correspond au nombre de protons. »
- **Maths** — « Voici une fonction affine. On mesure la pente de la droite. Son ordonnée à l’origine est un. »

**À propos → Catalogue Atlas** permet de voir les dessins et leur classement sans lancer de lecture. La liste se filtre par domaine, sous-domaine et mots du titre, de l’alias, du nom scientifique ou de la description. Une phrase d’essai est disponible pour les titres sans homonyme normalisé ; les dessins aux titres répétés restent consultables séparément, sans déclencheur oral ambigu. Les références sont visibles dans le détail de la fiche ; le catalogue composite nécessaire est vérifié puis mis en cache à la demande. Les notices restent accessibles hors ligne dans **À propos → Licences**.

## Calage et ressources

- `src/modules/atlas/planches.json` conserve les 100 originaux (79 planches du prototype et 21 ajouts). Le manifeste éditorial `collections/index.json` liste les 10 000 fiches historiques suivies des [5 000 fiches de l’Atelier](ATLAS-ATELIER.md) et des cinq planches de récits, puis les 10 000 de l’[Atlas pratique](ATLAS-PRATIQUE.md). Ces **25 005 fiches éditoriales** sont complétées au build par les 70 000 références SVG, pour les **95 005 fiches partagées** ; Android conserve en plus 40 HOLO propres à la plateforme. Les distributions utilisent les [paquets générés](ATLAS-PAQUETS.md). Le repérage se fait sur les **segments préparés par Lectura**, sans les redécouper : plages importées (SRT/VTT) si valides, sinon minutage habituel de la source. Le calage d’un fichier sans sous-titres reste une estimation comme pour le terminal.
- Les zones, tracés et locutions sont dans `scenario` sur chaque fiche de collection. `src/modules/atlas/scenarios.js` reste le repli historique (le réseau conserve son tracé dédié). Les gestes sont datés en fonction de la position de ces locutions dans le segment et, si la source le fournit, de la fin de parole. Les sous-titres bornent les segments, sans alignement audio mot à mot.
- Une seule planche à la fois. Les commandes et commentaires, les notions sans planche, deux sujets concurrents ou une mention incertaine ne déclenchent pas de nouveau dessin. Une locution de suite peut prolonger une planche déjà active dans le passage contigu ; elle ne la déclenche jamais seule. Un blanc ou un autre sujet rend la place au texte. Pause, reprise et sauts utilisent la même position de lecture pour tous les gestes. En mouvements réduits, les étapes restent indiquées par des poses fixes, sans déplacement ni survol d’introduction.
- Le fond Atlas est local. La scène classique ne lit aucune donnée Atlas. La préparation de la lecture charge le calage ; le répertoire lit ses métadonnées à l’ouverture. Les dessins sont ouverts sur demande, ou emportés en une fois avec **Paramètres → À propos → Télécharger l’Atlas hors ligne**. S’il manque un dessin, le texte garde sa place.

## Des HOLO dans un récit

Le catalogue **Récits → Émotions** contient cinq illustrations : honte, tendresse, peur, nostalgie et soulagement. Essaie « Puis vint la **honte**. Elle baissa les yeux. » ou « L’homme sourit avec une **tendresse** inattendue. » (les marques `**` d’un texte collé ne bloquent pas la reconnaissance).

Une locution reconnue dans un passage affirmatif déclenche la planche vers le début de cette locution, pas au début du paragraphe. La projection rend la place au texte à la fin du segment. Les mots seuls, listes d’émotions, citations de la locution, questions, négations et sujets concurrents ne suffisent pas. Il ne s’agit pas d’une déduction générale des émotions du récit ni d’un alignement audio mot à mot. Les planches d’origine conservent leurs repères.

Dans [*Le dernier train de minuit*](../tests/fixtures/train-minuit.txt), le catalogue d’origine ne trouvait aucune planche. Le nouveau lot en montre quatre sur les locutions de honte, de tendresse, de peur et de nostalgie. L’inventaire final reste du texte. La planche Soulagement, par exemple, apparaît sur « Elle souffla de soulagement », mais pas sur « un soulagement immense la traversa, si fort que… » : cette formulation ne fait pas partie de ses locutions de déclenchement.

## Ajuster l’espace HOLO et le personnage

Avec **Atlas** actif, ouvre **Scène**. Les curseurs règlent les dimensions de l’espace HOLO, le zoom, la taille et la position du personnage sans arrêter la lecture. Le dock donne aussi accès à la taille. Le cadrage Atlas reste distinct de celui du terminal classique. **Réinitialiser le cadrage** revient à 66 % de largeur, 100 % de hauteur, 240 % de taille et 100 % de zoom. Le PNG et la vidéo reprennent le cadrage de la scène ; à proportions différentes, des marges conservent la composition sans l’étirer. Ni l’éditeur ni les tiroirs ne sont capturés.

## Atlas Android natif

Dans la scène Android, le même choix **Menu → Atlas** fonctionne sans changer de projet ni relancer la lecture. Les boutons **−5 s** et **+5 s** sont disponibles pendant la lecture ou la pause. Dans **Scène**, **Personnage à gauche / Personnage à droite** permute le personnage et le cadre unique du texte et des HOLO. Le personnage reste dans sa colonne, même à 400 %. Pour l’agrandir davantage, réduis la **Largeur de l’espace HOLO**. Le côté est conservé avec le cadrage Atlas, distinct de Classic, et repris dans le PNG et la vidéo.

`android/atlas-assets.mjs` prépare des lots de calage et de répertoire pour les 95 005 fiches partagées. Il embarque les dessins historiques et les 70 catalogues SVG composites ; chaque fiche SVG porte son `svgRef`, que `Refs` vérifie par SHA-256 avant d’en extraire le groupe demandé. L’application ne charge aucun site ni script. La sélection des planches est préparée dans le worker à partir de `Reading.timeline`, les vecteurs sont lus à la demande, et le texte reste visible si un dessin n’est pas disponible. Les gestes du prisme, du réseau ou du verre utilisent toujours le temps source, pas un compteur d’images. Le lecteur natif applique les styles SVG pris en charge et interprète le sous-ensemble du catalogue (formes, libellés, dégradés et tirets) ; les ornements tels que les motifs et marqueurs SVG ne sont pas reproduits à l’identique.

Le scénario d’instrumentation `atlas-natif` compare le calage Android aux fixtures calculées par la PWA, vérifie les 95 045 entrées Android, rend toutes les planches historiques et 25 dessins répartis dans chacun des 70 composites, puis recherche le Python royal dans le répertoire en mode avion et vérifie le menu, la pause, les sauts et le retour au texte sur un WAV avec SRT. Il compare les surfaces PNG et vidéo et décode le MP4 exporté pour vérifier la planche, le retour au texte et la piste son. `bash android/build.sh --check` compile l’instrumentation sans l’exécuter ; le workflow Android signé la lance sur API 31, après installation par-dessus la v1.1.6 publique sur l’émulateur.

## Vérification Web

```sh
npm run build
npm run preview -- 4314
# Dans un autre terminal, avec Playwright et Chromium disponibles :
PLAYWRIGHT_MODULE=playwright node tests/atlas-pwa.browser.mjs
PLAYWRIGHT_MODULE=playwright node tests/atlas-cadrage.browser.mjs
```

La recette utilise le build sous `/Lectura/` en portrait 320 × 568 et à 1440 × 900. Elle vérifie les phases du réseau, du verre et du prisme, la pause, les mouvements réduits, le cadre commun en présentation, la continuité du WAV, le défilement, les sauts et le PNG. Après téléchargement de l’Atlas puis redémarrage avec accès HTTP coupé, elle ouvre et parse les 70 000 dessins des 70 catalogues composites, projette un déclencheur témoin par catalogue et compare les poses du pilote et des séries Atelier, dont les 79 repères de l’Atlas pratique, puis un échantillon du Grand Atlas et des nouvelles références. `ATLAS_TOUTES_POSES=1` rejoue aussi toutes les poses de référence de la série 06. Le répertoire, ses filtres et le cas Python animal/langage/ambigu sont exercés sans réseau. `LECTURA_URL` indique une autre adresse HTTP locale du build, `CHROMIUM` un autre exécutable, `ATLAS_CAPTURES` le dossier de captures et `ATLAS_VIDEO=1` (codecs optionnels mis en cache avant coupure réseau) ajoute un enregistrement vidéo réel.

La recette de cadrage parcourt les sept personnages à 390 × 780. Elle vérifie séparément les dimensions HOLO, le zoom et les deux axes du personnage, le retour au cadrage classique et, avec Aïcha, l’entrée et la sortie de présentation.
