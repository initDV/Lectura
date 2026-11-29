# Distribution Atlas par paquets

Les **10 000 fiches historiques** et les **5 000 fiches de l’[Atelier](ATLAS-ATELIER.md)** proviennent des mêmes fichiers éditoriaux. Les 8 800 sujets qui avaient porté le pilote à 10 000 sont des [planches sourcées](ATLAS-CATALOGUE.md), pas les données synthétiques de l’ancien test de charge. `tools/atlas-paquets.mjs` génère trois couches : **calage** (expressions, gestes, légende accessible), **répertoire** (classement, description, référence, index de recherche, phrase d’essai) et **dessins**. Une seule source de données, sans recopier les fichiers de travail dans les distributions.

| | Web | Android |
| --- | --- | --- |
| Manifeste | `src/modules/atlas/paquets/index-<empreinte>.json`, fixé dans `embarque.js` au build | `assets/atlas/index.json` |
| Calage | JSON par lots, lu à l’activation de l’Atlas | Lots pré-tokenisés, lus un à un par le worker |
| Répertoire | Lots de métadonnées et recherche pré-normalisée | Métadonnées chargées sur le worker ; les commandes restent visibles pendant le chargement |
| Dessins | Lots JSON sur demande, deux en mémoire, six images décodées dans la projection | Un SVG par fiche, lu sur demande comme avant |

Les lots suivent l’ordre éditorial, **128 fiches et 500 000 octets UTF‑8 maximum par fichier**. Un enregistrement qui ne tient pas seul dans ce plafond fait échouer le build. Le manifeste décrit le nombre de fiches, la taille et le SHA-256 de chaque lot ; les noms incluent une partie de l’empreinte. Les contrôles au build vérifient l’ordre et les octets. À la lecture, un lot incomplet ou un nombre de fiches incohérent n’est pas accepté. Le moteur conserve sa recherche sur **tous** les sujets, indépendamment du domaine sélectionné dans le répertoire.

Le service worker précache l’ensemble à l’installation, avant activation, et sert les URL Atlas à empreinte depuis le cache en priorité. Ainsi l’ouverture du répertoire ne lit pas les SVG et la lecture n’a pas besoin d’aller sur le réseau. Les noms propres au contenu évitent de confondre deux versions de lots. Si une ressource est absente, le texte reste visible plutôt que de bloquer la lecture. En développement le lecteur peut encore utiliser les JSON éditoriaux directement ; `npm run build` est nécessaire pour tester le paquet et l’installation hors connexion.

## Coût du Grand Atlas sur le Web

À **1 Mbit/s** avec **120 ms** de délai serveur par requête (Chromium, trois profils neufs par build, sans les voix HD), l’installation hors ligne complète a pris **19,69 s** de médiane pour le pilote et **73,89 s** pour le build Grand Atlas `60e857b5a4`. Les corps HTTP passent de **1,23 à 6,95 Mo**, l’espace CacheStorage estimé de **8,25 à 86,28 Mo**. Une fiche et son dessin ont été rouverts sans réseau après chaque installation. Ces chiffres mesurent le précache complet, pas le délai d’affichage initial ni le comportement d’un téléphone.

Le répertoire à 10 000 fiches lit **5 353 773 octets** de JSON (manifeste et métadonnées), sans charger le calage ni les dessins. L’APK distribue 79 lots de calage et 79 de répertoire ; son plus gros lot de calage reste à **171 785 octets**. Rejouer `tests/atlas-installation.browser.mjs` et `tests/atlas-ouverture.browser.mjs` pour séparer le coût d’installation du coût d’ouverture après installation.

## Mesures historiques du pilote à 1 200 fiches

- Web : **572 312 octets** lus pour ouvrir le répertoire contre **6 223 424** dans le build d’audit précédent. Aucun lot de calage ou de dessin n’est demandé pour rendre les 12 premières lignes. La contrepartie est un précache Atlas légèrement plus lourd : **672 270 o gzip** (couches et code) contre **573 965 o**.
- Android : **10 lots de calage** (le plus gros fait **171 785 o**) et **10 lots de répertoire**, au lieu d’un index unique. La limite de `Refs.text` reste **4 000 000 o**. Le test synthétique de **10 000 entrées** produit plusieurs fichiers et traverse tous les lots sans relever cette limite. Ce n’est ni une recette de 10 000 dessins ni une mesure sur téléphone.
- La locution générique « page web » reste recherchable dans le répertoire, mais ne suffit plus pour projeter **Web et mobile**. « Site web responsive » et « page web adaptative » restent reconnus. Un extrait HTML indépendant du [corpus initial](ATLAS-AUDIT.md) et deux témoins ciblés sont vérifiés sur les deux moteurs.

Rejouer le [protocole d’audit](ATLAS-AUDIT.md), les tests `build-catalogue.test.js` et `atlas-paquets.test.js`, puis les [recettes Web et Android](ATLAS-PWA.md). À 1 Mbit/s et 120 ms de délai par requête simulés dans Chromium, la première installation complète est passée de **16,84 à 18,55 s** (médianes de trois), avec **1,13 → 1,23 Mo** de corps HTTP au total. Après installation, la recherche et le dessin s’ouvrent sans réseau. Ce n’est pas un débit mesuré sur Pages ni un essai matériel. Voir la [recette sur téléphone et le banc Web](ATLAS-RECETTE-TELEPHONE.md).

La [recette à 10 000](ATLAS-PWA.md#vérification-web) contrôle tous les dessins et les déclencheurs, plus un échantillon de poses. Les chiffres historiques et le retour sur téléphone du pilote ne mesurent pas la mémoire ou les codecs du nouveau catalogue.
