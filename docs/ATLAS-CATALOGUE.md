# Catalogue de l’Atlas

Les mêmes fiches sont lues dans Lectura Web et converties en index compact et en SVG individuels à la compilation de l’APK natif. Les 100 originales sont conservées telles quelles.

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
| **Total (100 historiques et 900 compléments)** | **1 000** | |

Les cartes terrestres simplifient les traits et repèrent certains petits îlots par des points. Les territoires et les lacs homonymes (Malawi, Tchad et Nicaragua) exigent une formulation non équivoque. Les codes Messier nus ne suffisent pas : écrire par exemple « catalogue Messier 31 ». M24 désigne un nuage d’étoiles de la Voie lactée, M40 une étoile double, M73 un astérisme ; **M102 désigne NGC 5866 par convention**.

La chimie se déclenche avec une formulation explicite : « élément mercure », « atome d’oxygène »,
« numéro atomique 118 ». « Mercure » et « or » seuls laissent le texte à l’écran. Le numéro 119
n’est pas inclus. Les barres représentent des nombres d’électrons, pas des orbites ; les couches
modélisées des éléments les plus lourds sont signalées. Les 40 sujets mathématiques laissent en place
les fractions, pourcentages et le triangle rectangle d’origine ; par exemple, « triangle de Pascal »
et « théorème de Pythagore » sélectionnent des dessins différents de « triangle rectangle ».

## Sources et reproduction

Voir [`THIRD_PARTY_LICENSES.md`](../THIRD_PARTY_LICENSES.md) pour les crédits inclus dans le build Web et l’APK. Les instantanés bruts ne sont pas dans les distributions. [`tools/atlas-data/sources.json`](../tools/atlas-data/sources.json) donne l’URL épinglée et le SHA-256 de chaque fichier d’entrée (géographie, ciel et éléments). Disposer les fichiers selon le manifeste dans `terre/`, `ciel/` et `chimie/`. L’archive de travail `Lectura-Atlas-extension.zip` fournit aussi ces instantanés. Node 20+ génère les éléments et les maths, Python 3.10+ la géographie et le ciel.

```sh
# N’écrit pas dans le catalogue. Vérifie les sources, génère en temporaire puis compare.
python3 -B tools/atlas-data/reproduire.py /chemin/vers/sources
npm test -- tests/atlas-catalogue.test.js tests/build-catalogue.test.js
```

Les fichiers JSON donnent l’inventaire détaillé (ID, nom, alias, description, diagramme et gestes). Pour extraire un TSV lisible sans charger le site :

```sh
node --input-type=module <<'JS'
import { readFile } from 'node:fs/promises';
import { chargerCatalogue } from './src/modules/atlas/catalogue.js';
for (const { id, nom } of await chargerCatalogue(p => readFile('src/modules/atlas/' + p, 'utf8'))) {
  console.log(id + '\t' + nom);
}
JS
```

Le test de catalogue vérifie les ID, les collisions d’alias, l’absence de dépendance externe et un déclencheur par fiche. Les données précompilées et la correspondance des SVG sont vérifiées séparément du **rendu réel**. Pour celui-ci, suivre les recettes [Web](ATLAS-PWA.md#vérification-web) et [Android](ATLAS-PWA.md#atlas-android-natif), et vérifier le SHA du run signé, son rapport `LECTURA_OK atlas-natif`, le résultat de la mise à jour en place et l’artefact APK de ce run.
