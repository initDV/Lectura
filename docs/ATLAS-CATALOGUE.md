# Catalogue de l’Atlas

Les mêmes fiches alimentent les [paquets Web et Android](ATLAS-PAQUETS.md), qui séparent le calage, le répertoire et les dessins. Les **1 200 fiches du pilote** (dont les 1 000 de la première édition) sont conservées à l’octet près. Le Grand Atlas totalise **10 000 planches SVG**, dont **1 000 classées Animalier**. Le candidat [Atlas Atelier](ATLAS-ATELIER.md) ajoute cinq séries, soit **5 000 planches inédites** après le catalogue historique et sans le remplacer. Le lot éditorial `recits.json` ajoute [cinq planches sur les émotions](ATLAS-PWA.md#des-holo-dans-un-récit), pour atteindre **15 005 fiches**. La [série 06 — Atlas pratique](ATLAS-PRATIQUE.md) complète le répertoire éditorial avec **10 000** sujets supplémentaires, soit **25 005 fiches éditoriales**. Le catalogue principal inclut désormais **70 000 dessins SVG officialisés**, répartis dans 70 catalogues composites de 1 000 dessins, pour un total partagé de **95 005 fiches**. Android conserve en plus 40 fiches HOLO propres à cette plateforme, soit 95 045 entrées dans son répertoire.

| Inventaire | Fiches | Données |
| --- | ---: | --- |
| `planches.json` | 100 | 79 du prototype et 21 planches pédagogiques Lectura |
| `territoires.json` | 200 | Pays et territoires selon les couches Natural Earth, pas une liste de reconnaissance diplomatique |
| `cours-eau.json` | 180 | Un cours d’eau par entrée ; tronçons et bras de delta regroupés, dessin pas toujours intégral |
| `lacs.json` | 164 | Lacs et retenues ; une seule fiche pour la mer d’Aral |
| `constellations.json` | 88 | Limites IAU et étoiles J2000 ; la tête et la queue de Serpens sur une seule fiche |
| `messier.json` | 110 | Champs et positions, pas de photos ni de représentation de l’objet à l’échelle |
| `elements.json` | 118 | Numéros atomiques 1–118, répartition des électrons de l’atome neutre par couche |
| `mathematiques.json` | 40 | Dessins originaux, de la géométrie aux fonctions et aux probabilités |
| `animalier.json` | 100 | 70 espèces, 15 fiches d’anatomie et cycles, 15 de comportements et habitats |
| `tech.json` | 100 | 10 sujets dans chacun des 10 sous-domaines du pilote |
| `villes-1.json`, `villes-2.json`, `villes-3.json` | 4 500 | Cartes régionales ; point de la localité et localités voisines de Natural Earth |
| `regions.json` | 700 | Contours de divisions administratives Natural Earth ; un point intérieur, pas une capitale |
| `etoiles.json` | 1 700 | Champs stellaires voisins, positions J2000 et magnitude (Hipparcos / d3-celestial) |
| `exoplanetes.json` | 1 000 | Comparaisons avec la Terre : période, demi-grand axe et rayon de planètes d’un instantané historique |
| `mesures-animales.json` | 900 | Espèces distinctes des 70 binômes du pilote ; diagrammes de relevés, pas des portraits |
| **Total (1 200 validées + 8 800 nouvelles)** | **10 000** | |

## Les dessins SVG officialisés

`src/modules/atlas/catalogues-svg/index.json` référence **70 catalogues composites de 1 000 dessins** chacun. `fiches.json.gz` fournit leurs identifiants, titres et descriptions à la génération. Chaque dessin devient une fiche du catalogue principal avec un classement et un `svgRef` individuel : le Web et Android vérifient l’empreinte du catalogue source puis n’extraient que le dessin demandé. Les paquets portent les références, pas 70 000 copies du même SVG.

Les titres normalisés en double ne deviennent pas des déclencheurs vocaux ambigus : **189 fiches** réparties sur 93 titres homonymes restent recherchables et consultables par dessin, sans alias oral. Les titres uniques ont une phrase d’essai à copier.

Les cartes terrestres simplifient les traits et repèrent certains petits îlots par des points. Les territoires et les lacs homonymes (Malawi, Tchad et Nicaragua) exigent une formulation non équivoque. Les codes Messier nus ne suffisent pas : écrire par exemple « catalogue Messier 31 ». M24 désigne un nuage d’étoiles de la Voie lactée, M40 une étoile double, M73 un astérisme ; **M102 désigne NGC 5866 par convention**.

La chimie se déclenche avec une formulation explicite : « élément mercure », « atome d’oxygène »,
« numéro atomique 118 ». « Mercure » et « or » seuls laissent le texte à l’écran. Le numéro 119
n’est pas inclus. Les barres représentent des nombres d’électrons, pas des orbites ; les couches
modélisées des éléments les plus lourds sont signalées. Les 40 sujets mathématiques laissent en place
les fractions, pourcentages et le triangle rectangle d’origine ; par exemple, « triangle de Pascal »
et « théorème de Pythagore » sélectionnent des dessins différents de « triangle rectangle ».

## Consulter le classement

Sur le Web et dans l’application Android, **À propos → Catalogue Atlas** permet de filtrer par domaine et sous-domaine, puis de rechercher par titre, expression, identifiant, description ou nom scientifique. Ouvre une entrée pour voir son chemin, son dessin, sa description et une phrase d’essai quand le titre possède un déclencheur non ambigu. Les 189 fiches aux titres répétés restent consultables individuellement. Le répertoire ne modifie pas le texte en cours. Dans la scène, **Menu → Atlas**, puis **Lancer** ou **Aperçu sans son**, utilise les mêmes fiches.

Un seul emplacement principal par fiche : **Animalier › Reptiles › Serpents › Python royal**, par exemple. Les sept anciennes collections ont un chemin commun chacune, les planches historiques sont classées à la lecture, et les nouvelles reçoivent une rubrique précise. Ce classement sert à la navigation, pas à la classification scientifique stricte : « Poissons », « Invertébrés » et des groupes comme « Oiseaux d’eau » sont des regroupements de lecture.

| Pilote | Répartition |
| --- | --- |
| **Animalier — espèces** | 25 mammifères, 15 oiseaux, 8 reptiles, 4 amphibiens, 8 poissons, 10 invertébrés |
| **Animalier — notions transversales** | 15 anatomie et cycles (branchies, mue, métamorphose…), 15 comportements et habitats (migration, mimétisme, symbiose…) |
| **Tech** | Web et API, développement, programmation, systèmes, infrastructure, données, réseaux, IA, sécurité numérique et électronique. Exemples : HTTP, REST, DNS, Git, CI/CD, conteneurs, SQL, RAG, passkeys et PWM. |

**Lecture d’essai :** mettre les trois phrases dans des paragraphes ou sous-titres séparés. « Le python royal mue. » montre l’animal ; « J’écris un script en Python. » montre le programme ; « On l’appelle Python. » laisse le texte. Deux sujets explicites dans la même plage sont également laissés au texte : sépare leurs plages pour les montrer l’un après l’autre.

Les 200 dessins du pilote sont des illustrations pédagogiques originales, pas des photos d’identification ni des schémas à l’échelle. Les contrôles d’inventaire, les déclencheurs et le [corpus de recettes](../tests/fixtures/atlas-pilote.mjs) ne mesurent pas la couverture des textes libres. L’[audit sur textes indépendants](ATLAS-AUDIT.md) permet de rejouer le calage, de mesurer l’ouverture et de choisir les corrections utiles sans confondre couverture et pertinence.

## Sources et reproduction

Voir [`THIRD_PARTY_LICENSES.md`](../THIRD_PARTY_LICENSES.md) pour les crédits inclus dans le build Web et l’APK. Les instantanés bruts ne sont pas dans les distributions. [`tools/atlas-data/sources.json`](../tools/atlas-data/sources.json) donne l’URL épinglée et le SHA-256 de chaque fichier d’entrée (géographie, ciel et éléments). Disposer les fichiers selon le manifeste dans `terre/`, `ciel/` et `chimie/`. L’archive de travail `Lectura-Atlas-extension.zip` fournit aussi ces instantanés. Node 20+ génère les éléments, les maths et le pilote, Python 3.10+ la géographie et le ciel.

```sh
# Pilote seul, 100 + 100 : pas de source externe ni de téléchargement.
dossier=$(mktemp -d)
node tools/atlas-pilote.mjs "$dossier"
cmp "$dossier/animalier.json" src/modules/atlas/collections/animalier.json
cmp "$dossier/tech.json" src/modules/atlas/collections/tech.json

# Les neuf collections : vérifie les sources, génère en temporaire puis compare.
python3 -B tools/atlas-data/reproduire.py /chemin/vers/sources
npm test -- tests/atlas-catalogue.test.js tests/build-catalogue.test.js
```

Les fichiers JSON donnent l’inventaire détaillé (ID, nom, alias, description, diagramme et gestes) ; voir aussi les [références éditoriales du pilote](../tools/atlas-data/pilote/REFERENCES.md). Pour extraire un TSV lisible sans charger le site :

```sh
node --input-type=module <<'JS'
import { readFile } from 'node:fs/promises';
import { chargerCatalogue } from './src/modules/atlas/catalogue.js';
for (const { id, nom, classement } of await chargerCatalogue(p => readFile('src/modules/atlas/' + p, 'utf8'))) {
  console.log([...classement, nom, id].join('\t'));
}
JS
```

Les tests vérifient l’inventaire éditorial et les 70 000 références SVG, les collisions, les empreintes et les déclencheurs non ambigus. Les données précompilées et la correspondance des SVG sont vérifiées séparément du **rendu réel**. Pour celui-ci, suivre les recettes [Web](ATLAS-PWA.md#vérification-web) et [Android](ATLAS-PWA.md#atlas-android-natif), et vérifier le SHA du run signé, son rapport `LECTURA_OK atlas-natif`, le résultat de la mise à jour en place et l’artefact APK de ce run.

## Sources et génération du Grand Atlas

- **Villes et régions.** Natural Earth (domaine public), voir [les instantanés épinglés](../tools/atlas-data/sources-grand-atlas.json). Les localités sont triées par rôle, rang cartographique et `POP_MAX`. La population, quand indiquée, est l’estimation du jeu de données, pas un recensement actuel. Les régions sont prises par tour de pays pour ne pas privilégier un seul territoire. La carte n’a pas valeur de plan de rues ou de délimitation officielle.
- **Étoiles.** `stars.6.json` et `starnames.json` de d3-celestial. On affiche un champ à partir des directions mesurées et une magnitude apparente, pas des distances entre étoiles. Les étoiles nommées passent en premier, puis les plus brillantes. Les corrections de projection ne créent pas d’étoile artificielle.
- **Exoplanètes.** Instantané de l’ancienne table NASA Exoplanet Archive, diffusé par InterImm. On retient les entrées non signalées controversées dans cet instantané, avec les trois mesures numériques exploitables (ni limites supérieures ni limites inférieures), un tour par système hôte. Ce n’est ni une liste exhaustive ni un état des découvertes en temps réel.
- **Animalier.** AnimalTraits (CC0). On regroupe les valeurs positives en kg par binôme, sans imputer de valeurs. Les graphiques présentent une médiane et l’étendue des relevés, puis les points individuels ; lorsqu’une mesure de masse cérébrale ou de puissance métabolique existe, elle est distinguée avec son unité. Les relevés ne sont pas les limites de l’espèce, ni 900 dessins anatomiques. Répartition des ajouts : 305 oiseaux, 290 mammifères, 180 insectes, 65 reptiles, 50 arachnides, 8 amphibiens, 2 autres invertébrés. Les 30 fiches thématiques animalières du pilote restent en place, en plus des 970 fiches d’espèces.

À l’oral, préciser le sujet : **« ville d’Ouagadougou »**, **« étoile Sirius »**, **« exoplanète HD 219134 b »**, **« espèce Balearica pavonina »**. Un alias contient le pays lorsque le nom seul est ambigu ; sinon le code de la localité ou de la région reste disponible. Le répertoire donne un exemple prêt à copier. Les références et conditions de réutilisation sont dans [Licences](../THIRD_PARTY_LICENSES.md).

Pour reproduire les ajouts avec Python 3.11 et Shapely 2.1.2 (GEOS 3.13.1 ; roues PyPI), placer les sept instantanés [identifiés par URL et SHA-256](../tools/atlas-data/sources-grand-atlas.json) dans un dossier. Ni le build Web ni le build Android ne téléchargent ces sources : ils lisent les planches déjà versionnées.

```sh
python3 -m pip install 'shapely==2.1.2' 'numpy==2.2.6'
python3 tools/atlas-data/grand-atlas.py <sources-grand-atlas> <sortie>
# Vérification des 16 fichiers éditoriaux (avec les sources du pilote aussi) :
python3 tools/atlas-data/reproduire.py <sources-pilote> --grand-atlas <sources-grand-atlas>
```
