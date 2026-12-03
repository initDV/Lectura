# Distribution Atlas par paquets

Le [catalogue éditorial](ATLAS-CATALOGUE.md) fournit **25 005 fiches** : 10 000 historiques, 5 000 des premières séries Atelier, cinq récits et 10 000 de l’[Atlas pratique](ATLAS-PRATIQUE.md). Le catalogue principal ajoute **70 000 fiches SVG officialisées** (95 005 au total), liées par `svgRef` à 70 catalogues composites ; Android conserve en plus 40 fiches HOLO propres à cette plateforme. Les 8 800 sujets qui avaient porté le pilote à 10 000 sont des [planches sourcées](ATLAS-CATALOGUE.md), pas les données synthétiques de l’ancien test de charge. `tools/atlas-paquets.mjs` génère trois couches : **calage** (expressions, gestes, légende accessible), **répertoire** (classement, description, référence, index de recherche, phrase d’essai) et **dessins**. Les dessins SVG sont partagés en catalogues composites plutôt que recopiés dans chaque fiche.

| | Web | Android |
| --- | --- | --- |
| Manifeste | `src/modules/atlas/paquets/index-<empreinte>.json`, fixé dans `embarque.js` au build | `assets/atlas/index.json` |
| Calage | JSON par lots, lu quand une lecture Atlas en a besoin | Lots pré-tokenisés, lus un à un par le worker |
| Répertoire | Lots de métadonnées et recherche pré-normalisée | Métadonnées chargées sur le worker ; les commandes restent visibles pendant le chargement |
| Dessins | Lots JSON historiques sur demande ; les fiches SVG ouvrent un catalogue composite vérifié par SHA, avec deux catalogues au plus en mémoire | SVG historiques individuels ; fiches SVG extraites à la demande des 70 composites vérifiés, un seul catalogue en cache |

Les lots suivent l’ordre éditorial, **128 fiches et 500 000 octets UTF‑8 maximum par fichier**. Un enregistrement qui ne tient pas seul dans ce plafond fait échouer le build. Le manifeste décrit le nombre de fiches, la taille et le SHA-256 de chaque lot ; les noms incluent une partie de l’empreinte. Les contrôles au build vérifient l’ordre et les octets. À la lecture, un lot incomplet ou un nombre de fiches incohérent n’est pas accepté. Le moteur conserve sa recherche sur **tous** les sujets, indépendamment du domaine sélectionné dans le répertoire.

Le shell s’installe sans récupérer les paquets. En réseau, le lecteur ne lit que les couches nécessaires : le calage au lancement d’une lecture Atlas, les métadonnées quand on ouvre le répertoire, et les dessins au besoin. Une fiche SVG télécharge son catalogue composite, vérifie son SHA-256 et extrait son groupe individuel. Le service worker met les réponses vérifiées en cache. Si un lot manque, le texte reste visible ; le chargement peut reprendre au retour du réseau.

**Paramètres → À propos → Télécharger l’Atlas hors ligne** vérifie et conserve toutes les couches, dont les 70 catalogues composites, par groupes de six fichiers. **Annuler** arrête le téléchargement ; une nouvelle tentative saute ce qui est déjà en cache. Les 574 JSON du jeu à 15 000 fiches représentent 112 Mo décodés (environ 8,83 Mo en gzip, pas une mesure de débit) ; cette mesure est historique et ne décrit pas le catalogue actuel de 95 005 fiches. Une migration depuis l’ancien précache complet réutilise les URL déjà présentes si leur empreinte n’a pas changé. Après une mise à jour qui ajoute des planches, relance **Télécharger l’Atlas hors ligne** : seuls le nouveau manifeste et les lots absents sont téléchargés. Android embarque les références et composites dans l’APK. En développement le lecteur peut lire les JSON éditoriaux ; utiliser `npm run build` pour tester le paquet.

## Mesures historiques du catalogue éditorial de 25 005 fiches

Les tailles et nombres ci-dessous ont été mesurés avant l’ajout des 70 000 fiches SVG. Ils restent des repères historiques, pas des mesures du catalogue actuel de 95 005 fiches.

| Mesure au build | Web | Android |
| --- | ---: | ---: |
| Lots | 324 | 196 |
| Manifeste UTF‑8 | 145 602 o | 63 043 o |
| Plus gros fichier de lot | 500 000 o | 171 785 o |
| Manifeste et couches JSON | 192 077 328 o | 35 383 495 o |

Le Web totalise **973 JSON à la demande**, soit **13 287 341 o** si chacun est compressé en gzip (ce n’est pas un débit mesuré). Les SVG Android sont des fichiers à part, **141 035 227 o** avant compression ; ce chiffre n’est pas le poids de l’APK. La migration Web depuis 15 005 fiches réutilise 570 fichiers et en récupère 403. Elle ne modifie ni les projets, ni leurs WAV, ni les réglages et le cache voix. Le stockage disponible et la latence sur un téléphone réel restent à mesurer.

## Build actuel : 95 005 fiches partagées

Les paquets Web et Android contiennent maintenant les 25 005 fiches éditoriales et les 70 000 fiches SVG. Les lots de calage et de répertoire gardent une entrée par fiche ; la couche des dessins historiques demeure inchangée, tandis que les nouvelles entrées pointent individuellement vers un groupe dans un des 70 catalogues SVG. Le build vérifie les empreintes, les métadonnées, l’ordre et la parité des couches. Android ajoute ses 40 fiches HOLO locales. Aucune mesure de téléchargement, de mémoire ou de taille APK n’est publiée pour cette version.

## Mesures historiques du précache complet

À **1 Mbit/s** avec **120 ms** de délai serveur par requête (Chromium, trois profils neufs par build, sans les voix HD), l’installation hors ligne complète a pris **19,69 s** de médiane pour le pilote et **73,89 s** pour le build Grand Atlas `60e857b5a4`. Les corps HTTP passent de **1,23 à 6,95 Mo**, l’espace CacheStorage estimé de **8,25 à 86,28 Mo**. Une fiche et son dessin ont été rouverts sans réseau après chaque installation. Ces chiffres mesurent le précache complet, pas le délai d’affichage initial ni le comportement d’un téléphone.

Le répertoire à 10 000 fiches lit **5 353 773 octets** de JSON (manifeste et métadonnées), sans charger le calage ni les dessins. L’APK distribue 79 lots de calage et 79 de répertoire ; son plus gros lot de calage reste à **171 785 octets**. Le protocole `tests/atlas-installation.browser.mjs` reste réservé aux anciens builds tout-en-un. Pour un build actuel, utiliser `tests/scene-demarrage.browser.mjs` (shell) et `tests/atlas-ouverture.browser.mjs` (reprise des packs et répertoire).

## Mesures historiques du pilote à 1 200 fiches

- Web : **572 312 octets** lus pour ouvrir le répertoire contre **6 223 424** dans le build d’audit précédent. Aucun lot de calage ou de dessin n’est demandé pour rendre les 12 premières lignes. La contrepartie est un précache Atlas légèrement plus lourd : **672 270 o gzip** (couches et code) contre **573 965 o**.
- Android : **10 lots de calage** (le plus gros fait **171 785 o**) et **10 lots de répertoire**, au lieu d’un index unique. La limite de `Refs.text` reste **4 000 000 o**. Le test synthétique de **10 000 entrées** produit plusieurs fichiers et traverse tous les lots sans relever cette limite. Ce n’est ni une recette de 10 000 dessins ni une mesure sur téléphone.
- La locution générique « page web » reste recherchable dans le répertoire, mais ne suffit plus pour projeter **Web et mobile**. « Site web responsive » et « page web adaptative » restent reconnus. Un extrait HTML indépendant du [corpus initial](ATLAS-AUDIT.md) et deux témoins ciblés sont vérifiés sur les deux moteurs.

Rejouer le [protocole d’audit](ATLAS-AUDIT.md), les tests `build-catalogue.test.js` et `atlas-paquets.test.js`, puis les [recettes Web et Android](ATLAS-PWA.md). À 1 Mbit/s et 120 ms de délai par requête simulés dans Chromium, la première installation complète est passée de **16,84 à 18,55 s** (médianes de trois), avec **1,13 → 1,23 Mo** de corps HTTP au total. Après installation, la recherche et le dessin s’ouvrent sans réseau. Ce n’est pas un débit mesuré sur Pages ni un essai matériel. Voir la [recette sur téléphone et le banc Web](ATLAS-RECETTE-TELEPHONE.md).

La [recette à 10 000](ATLAS-PWA.md#vérification-web) contrôle tous les dessins et les déclencheurs, plus un échantillon de poses. Les chiffres historiques et le retour sur téléphone du pilote ne mesurent pas la mémoire ou les codecs du nouveau catalogue.
