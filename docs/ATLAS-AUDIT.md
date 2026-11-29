# Atlas : mesurer avant d’agrandir le catalogue

> Les résultats chiffrés de l’audit initial ci-dessous décrivent le build `508f72c2d1`, avant le [découpage en paquets](ATLAS-PAQUETS.md) et la correction de « page web ». Les commandes rejouent les mesures avec la version courante.

L’inventaire du Grand Atlas (10 000 fiches) et la reconnaissance d’un alias par fiche ne disent pas à quelle fréquence une illustration aide sur un texte non préparé. La recette ci-dessous dissocie **calage**, **pertinence éditoriale** et **coût d’ouverture**. Le protocole ne modifie ni les fiches ni le découpage des textes.

## Corpus et lecture

Le [corpus figé](../tests/fixtures/atlas-lectures.json) contient six extraits publiés indépendamment de Lectura : trois passages de livres et trois passages de documentation technique. Ils ont été choisis par section avant d’exécuter le calage. Les paragraphes et les mots des auteurs sont conservés, hors mise en texte continu (retours de ligne d’édition, liens, images, macros et marques typographiques retirés). Les textes, titres, auteurs, licences et liens vers des révisions exactes sont dans le corpus. Il reste dans les tests, pas dans le site ou l’APK de production.

| Extrait | Prélèvement | Droits sur le texte |
| --- | --- | --- |
| Jules Verne, *Vingt mille lieues sous les mers* | « Une forêt sous-marine », six premiers paragraphes | Domaine public |
| Maurice Maeterlinck, *La Vie des abeilles* | « L’Essaim », livre II, partie I | Domaine public |
| Jules Verne, *Le Tour du monde en quatre-vingts jours* | Chapitre XII, quatre premiers paragraphes | Domaine public |
| MDN Web Docs, *Un aperçu de HTTP* | Paragraphes d’introduction, sans les illustrations | Contributeurs de MDN, [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5/) |
| MDN Web Docs, *Qu’est-ce que le JavaScript ?* | « Une définition générale », jusqu’au premier bloc de code | Contributeurs de MDN, [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5/) |
| MDN Web Docs, *Manipuler des données JSON* | « Plus sérieusement, qu’est ce que le JSON ? », avant la note | Contributeurs de MDN, [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5/) |

```sh
# Rejouer à l’identique, sans téléchargement :
node tools/atlas-audit.mjs artifacts/grand-atlas/audit
# Ou relire d’autres textes UTF-8 sans les ajouter au dépôt :
node tools/atlas-audit.mjs artifacts/audit-local texte-1.txt texte-2.txt
```

Les fichiers `resume.tsv`, `calage.tsv`, `poids.tsv` et `resultats.json` sont écrits localement ; `calage.tsv` et le JSON contiennent le texte lu. Le programme emploie le minutage automatique de l’aperçu silencieux, sans SRT ni ajout de locutions. Il indique la planche (ou aucune) au milieu de chaque segment, avec les 1 000 fiches d’origine puis avec le catalogue complet. Les deux essais utilisent le même moteur. Après la correction de « page web », le corpus donne 0 segment illustré à 1 000 fiches et 1 à 1 200 (Transport TCP) avec le même moteur actuel : les deux projections inadaptées ne survivent pas. L’instrumentation Android compare les fenêtres et les gestes obtenus sur ces mêmes segments. **L’accord entre moteurs ne juge pas la pertinence d’une planche.**

### Première lecture des résultats

Sur les **81 segments parlés** des six extraits : **2** segments illustrés avec 1 000 fiches et **3** avec 1 200. Deux segments consécutifs peuvent relever d’une seule fenêtre de projection. Un écran de texte est parfois le résultat voulu ; on ne peut donc pas lire ces comptes comme un taux de couverture ni comme un score de qualité.

- Le pilote ajoute **Transport TCP** quand le texte de MDN dit « connexion TCP » en expliquant HTTP. C’est un concept explicitement cité mais secondaire dans ce passage. L’introduction, centrée sur le protocole HTTP, ne trouve pas **Requête HTTP**, dont les déclencheurs nomment une requête.
- « page web » sélectionne l’ancienne fiche **Web et mobile** (mise en page adaptative) sur deux segments contigus, alors que l’extrait explique JavaScript. C’est un cas à corriger par le contexte, pas une réussite à comptabiliser.
- **Abeille domestique** ne se déclenche pas sur « les abeilles de la ruche ». C’est un bon candidat pour tester une locution plus naturelle sur d’autres textes. En revanche, associer « l’éléphant » du récit en Inde à **Éléphant de savane** serait trompeur. Le maintien du texte évite de faire croire à une espèce précise.
- La formulation « JSON est un format de données » ne sélectionne pas **Format JSON**. À l’inverse, les noms d’espèces et d’algues du passage marin ne justifient pas d’afficher des fiches sur d’autres espèces.

Avant une correction d’alias, noter à la main ce qui devrait être projeté ou rester en texte sur un autre groupe d’extraits contemporains (animalier, technique et témoins hors sujet). Rejouer ce corpus en régression, mais évaluer le changement sur ces nouveaux textes, non sur ceux qui ont servi à trouver les règles.

## Poids et ouverture à froid

- **Web** : les 11 JSON du catalogue (dessins compris) font **6 223 424 octets bruts**, ou **542 749 octets** en additionnant le gzip des fichiers. Dans le build initial, l’ouverture de la première page du répertoire les lit tous, même si elle ne montre que 12 fiches. Ce poids exclut le code, le fond et les polices.
- **Android** : **1 327 029 octets bruts** pour l’index pré-tokenisé, plus **4 607 773** pour les SVG chargés à la demande. `Refs.text` impose **4 000 000 octets** par fichier texte ouvert. Ce format unique avait besoin d’un contrôle de taille au build. La limite côté lecteur est inchangée.
- **Projection de taille, pas un catalogue généré** : à taille moyenne par fiche constante, un index unique pourrait atteindre la limite vers **3 623 fiches** et mesurer **11,0 Mo** à 10 000. De nouveaux domaines peuvent modifier cette moyenne. Le poids compressé de l’APK ne lève pas la limite de lecture du fichier décompressé.

```sh
npm run build
npm run preview -- 4319
# Dans un autre terminal avec Playwright et Chromium disponibles :
PLAYWRIGHT_MODULE=playwright node tests/atlas-ouverture.browser.mjs artifacts/audit-atlas-1200/web-ouverture.json
```

Le navigateur attend l’installation hors ligne, coupe le réseau et ouvre **À propos** dans un nouveau document à chaque mesure. Le chronomètre va du clic à une opportunité de rendu de la première page (deux `requestAnimationFrame` après la création des lignes). La lecture du détail SVG et le téléchargement initial du cache ne sont pas chronométrés. Cinq ouvertures à vitesse de CPU normale et cinq en simulation 4× plus lente, portrait 390 × 780. Les échantillons bruts et la version de Chromium figurent dans le JSON. Ce n’est pas une mesure sur téléphone.

Sur Android 12, `atlas-en-avion` mesure du clic au pré-dessin de la première page : une ouverture sans index en mémoire de l’activité puis une réouverture avec l’index en mémoire. Le lancement de l’app et l’ouverture du détail ne sont pas inclus. Consulter le résultat de la recette signée, pas `android/build.sh --check`, pour les mesures réelles d’émulateur. Pas de plafond arbitraire de millisecondes dans la CI.

## Suite recommandée

1. Prioriser les cas où une bonne fiche reste muette ou une planche inadaptée masque le texte. À chaque règle, vérifier des témoins positifs, ambigus et négatifs ; garder d’autres extraits pour valider la pertinence.
2. Le calage, le répertoire et les SVG sont désormais [séparés](ATLAS-PAQUETS.md). Le Grand Atlas vérifie désormais 10 000 fiches dans les deux distributions. Les mesures de pertinence et de mémoire sur téléphone restent distinctes des contrôles d’inventaire.
3. Refaire la migration, le rendu hors ligne et le MP4 sur les deux plateformes à chaque ajout significatif.
