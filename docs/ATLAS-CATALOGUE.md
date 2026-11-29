# Catalogue de l’Atlas

Les mêmes fiches sont lues dans Lectura Web et converties en index compact et en SVG individuels à la compilation de l’APK natif. Les fichiers des **1 000 fiches d’origine** sont conservés à l’octet près. Le catalogue totalise **1 200 fiches** avec le pilote.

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
| **Total (base 1 000 + pilote 200)** | **1 200** | |

Les cartes terrestres simplifient les traits et repèrent certains petits îlots par des points. Les territoires et les lacs homonymes (Malawi, Tchad et Nicaragua) exigent une formulation non équivoque. Les codes Messier nus ne suffisent pas : écrire par exemple « catalogue Messier 31 ». M24 désigne un nuage d’étoiles de la Voie lactée, M40 une étoile double, M73 un astérisme ; **M102 désigne NGC 5866 par convention**.

La chimie se déclenche avec une formulation explicite : « élément mercure », « atome d’oxygène »,
« numéro atomique 118 ». « Mercure » et « or » seuls laissent le texte à l’écran. Le numéro 119
n’est pas inclus. Les barres représentent des nombres d’électrons, pas des orbites ; les couches
modélisées des éléments les plus lourds sont signalées. Les 40 sujets mathématiques laissent en place
les fractions, pourcentages et le triangle rectangle d’origine ; par exemple, « triangle de Pascal »
et « théorème de Pythagore » sélectionnent des dessins différents de « triangle rectangle ».

## Consulter le classement

Sur le Web et dans l’application Android, **À propos → Catalogue Atlas** permet de filtrer par domaine et sous-domaine, puis de rechercher par titre, expression ou nom scientifique. Ouvre une entrée pour voir son chemin, son dessin, sa description et, pour le pilote, une phrase d’essai à copier. Le répertoire ne modifie pas le texte en cours. Dans la scène, **Menu → Atlas**, puis **Lancer** ou **Aperçu sans son**, utilise les mêmes fiches.

Un seul emplacement principal par fiche : **Animalier › Reptiles › Serpents › Python royal**, par exemple. Les sept anciennes collections ont un chemin commun chacune, les planches historiques sont classées à la lecture, et les nouvelles reçoivent une rubrique précise. Ce classement sert à la navigation, pas à la classification scientifique stricte : « Poissons », « Invertébrés » et des groupes comme « Oiseaux d’eau » sont des regroupements de lecture.

| Pilote | Répartition |
| --- | --- |
| **Animalier — espèces** | 25 mammifères, 15 oiseaux, 8 reptiles, 4 amphibiens, 8 poissons, 10 invertébrés |
| **Animalier — notions transversales** | 15 anatomie et cycles (branchies, mue, métamorphose…), 15 comportements et habitats (migration, mimétisme, symbiose…) |
| **Tech** | Web et API, développement, programmation, systèmes, infrastructure, données, réseaux, IA, sécurité numérique et électronique. Exemples : HTTP, REST, DNS, Git, CI/CD, conteneurs, SQL, RAG, passkeys et PWM. |

**Lecture d’essai :** mettre les trois phrases dans des paragraphes ou sous-titres séparés. « Le python royal mue. » montre l’animal ; « J’écris un script en Python. » montre le programme ; « On l’appelle Python. » laisse le texte. Deux sujets explicites dans la même plage sont également laissés au texte : sépare leurs plages pour les montrer l’un après l’autre.

Les 200 dessins sont des illustrations pédagogiques originales, pas des photos d’identification ni des schémas à l’échelle. Les contrôles d’inventaire, les déclencheurs et le [corpus de recettes](../tests/fixtures/atlas-pilote.mjs) ne mesurent pas la couverture des textes libres. Le cap de **10 000 au total, dont 1 000 animalières** reste distinct de ce pilote. Avant les prochains lots, tester des textes indépendants et mesurer aussi la taille des index et le temps d’ouverture ; à ce volume, un chargement par lots sera nécessaire (notamment la limite native de 4 Mo par fichier texte).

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

Le test de catalogue vérifie les ID, les collisions d’alias, l’absence de dépendance externe et un déclencheur par fiche. Les données précompilées et la correspondance des SVG sont vérifiées séparément du **rendu réel**. Pour celui-ci, suivre les recettes [Web](ATLAS-PWA.md#vérification-web) et [Android](ATLAS-PWA.md#atlas-android-natif), et vérifier le SHA du run signé, son rapport `LECTURA_OK atlas-natif`, le résultat de la mise à jour en place et l’artefact APK de ce run.
