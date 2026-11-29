# Atlas Atelier — quatre séries en brouillon

**903 nouvelles planches sur les 5 000 demandées** : 117, 270, 300 et 216 dans les séries 01 à 04. Le candidat contient **10 903** planches. Il reste **4 097** sujets à illustrer pour atteindre 15 000. Les 10 000 planches du Grand Atlas constituent toujours les 10 000 premières, dans le même ordre et avec les mêmes dessins, classements et gestes. Aucune publication.

| Famille | Série 01 | Série 02 | Série 03 | Série 04 | Total Atelier |
|---|---:|---:|---:|---:|---:|
| Linux, Termux et réseau | 21 | 43 | 48 | 52 | 164 |
| Développement Web | 12 | 27 | 22 | 21 | 82 |
| Cybersécurité défensive | 12 | 18 | 20 | 14 | 64 |
| Git | 12 | 17 | 20 | 13 | 62 |
| Bases de données | 12 | 21 | 24 | 18 | 75 |
| Programmation | 12 | 23 | 25 | 20 | 80 |
| Mathématiques — approfondissements | 12 | 79 | 85 | 39 | 215 |
| Électronique | 12 | 21 | 25 | 19 | 77 |
| Intelligence artificielle | 12 | 21 | 31 | 20 | 84 |
| **Total** | **117** | **270** | **300** | **216** | **903** |

La série 04 rend visibles des différences que les titres seuls ne montrent pas : **fenêtre TCP côté réception ou côté congestion**, **parcours Git `log` ou comparaison `diff` à trois points**, **mesure à deux fils ou à quatre fils**, **état absorbant ou proportions stationnaires** dans une chaîne de Markov. Elle inclut notamment le masque d’un champ sensible avant journalisation, une transaction IndexedDB, la table de suffixes triés et le théorème des restes chinois. Des sujets qui répétaient des fiches précédentes, comme le tas min ou le tri stable, ont été écartés plutôt que de compter un autre exemple comme une nouvelle notion.

La série 03 distingue notamment **publier un nom de fichier d’un coup** et **rendre son contenu durable**, **additionner des épreuves indépendantes** et **compter un prélèvement dans une population finie**, **intégrer une approximation parabolique (quadrature de Simpson)** et **inverser un classement par agrégation (paradoxe de Simpson)**. Les 85 planches de maths couvrent probabilités et statistique (25), algèbre linéaire (28), analyse et méthodes numériques (32). Les lois, trajets de calcul et signaux emploient des exemples fictifs ; dans le Lecteur, commandes et formules restent du texte et ne sont pas exécutées.

Deux planches CSS de la série 02 répétaient des notions déjà abordées en série 01. Elles sont remplacées par **l’alignement sur la ligne de base** et **l’inversion de l’ordre entre couches pour les déclarations importantes**. Les deux remplacements ne font pas partie des 300 ajouts. Ils ne modifient aucune des 10 000 fiches historiques. Les sujets de cybersécurité restent exclusivement défensifs : la décision d’accès, la conservation des preuves et la reprise priment sur la démonstration d’une attaque.

## Essayer les planches

1. Dans le candidat, ouvrir **À propos → Catalogue Atlas → Tech → Linux, Termux et réseau**, puis chercher `filtre grep`, `durée de cache TTL DNS` ou `statut global du tube avec pipefail`. Sous **Mathématiques**, chercher `cercle des neuf points` ou `méthode de quadrature de Simpson`.
2. Copier la phrase proposée dans le Lecteur ; activer **Menu → Atlas → Aperçu sans son**. Quand le déclencheur est prononcé, le cadre commun affiche le SVG et le geste de lecture. La légende et l’exemple restent dans la fiche du répertoire.
3. Le [journal Linux](ATLAS-ATELIER-LINUX.md) couvre **20 phrases**, avec les motifs réellement examinés, un maintien de planche et des cas où le texte reste visible. La numérotation du prototype est conservée dans le journal, mais ses cartes de repli ne sont pas ajoutées au moteur de sélection.
4. Pour feuilleter ou réutiliser les dessins, exporter une galerie autonome et les SVG individuels dans **un nouveau dossier** :

```sh
node tools/atlas-export-atelier.mjs artifacts/atelier-a-feuilleter
```

## Contrôles

- Le [verrou du Grand Atlas](../tests/fixtures/atlas-grand-integrite.json) vérifie à l’octet ses **17 sources de dessins**, l’ordre des 10 000 fiches et leurs scénarios effectifs. Le manifeste ne change que pour ajouter des lots après ceux qui existaient. [L’inventaire de recette](../tests/fixtures/atlas-atelier-inventaire.json), distinct du manifeste, fixe la cible et les tailles des lots terminés ; il ne compte pas des entrées à illustrer.
- **1 923 alias directs et 1 contextuel** : testés contre le catalogue entier, y compris en contexte négatif, cité ou interrogatif. **111 témoins éditoriaux** ([série 02](../tests/fixtures/atlas-atelier-02.mjs), [série 03](../tests/fixtures/atlas-atelier-03.mjs), [série 04](../tests/fixtures/atlas-atelier-04.mjs)) distinguent TTL IP/DNS, Simson/Simpson, les deux parcours de graphes, les lois binomiale/hypergéométrique, le refus par défaut et le refus après panne, ou encore le transfert à tête seule et l’adaptation de poids par facteurs de faible rang. Ils vérifient aussi le refus de certains termes nus ou de sujets concurrents.
- Noms et déclencheurs normalisés, géométries comparées sans texte ni palette, dessins testés dans Chromium hors ligne. La comparaison structurelle inclut les 10 000 anciennes fiches ; la recherche de silhouettes proches se concentre sur les **191 fiches Tech et Maths** antérieures et les **903 ajouts**. Comparer aussi les objectifs des planches : un trajet eulérien visite les *arêtes*, un cycle hamiltonien les *sommets* ; la cycloïde suit la jante de la roue, la trochoïde raccourcie un point intérieur qui ne touche pas le sol. Les signatures ne prouvent pas à elles seules l’absence de doublons de sens.
- `tests/atlas-pwa.browser.mjs` vérifie le répertoire, la lecture hors ligne et les exports. `atlas-en-avion` compare le calage Java à celui du Web, dessine le catalogue et contrôle dans le MP4 le spectre du prisme, le retour au texte, les deux lignes de sortie de `grep` et la piste audio. Il laisse le WAV témoin se terminer avant de vérifier la vidéo décodée. `--check` ne fait que compiler ; il ne remplace pas la recette native ou la migration sur émulateur.

```sh
node tools/atlas-atelier.mjs --check
node tools/atlas-journal.mjs
npm test
npm run build
# Avec Playwright et Chromium disponibles (variables PLAYWRIGHT_MODULE et CHROMIUM possibles).
node tests/atlas-atelier.browser.mjs
node tests/atlas-migration.browser.mjs <ancien-dist> dist 10903
bash android/build.sh --check
```

## Ajouter un lot sans déplacer les autres

- Définir le phénomène, son objectif et l’exemple, puis comparer le classement et la description des sujets voisins. Écarter un équivalent, un homonyme insuffisamment qualifié ou une simple variante numérique. En cybersécurité, couvrir prévention, vérification et récupération, pas les procédures d’exploitation.
- Composer des tracés utiles à l’explication (liaison, trajectoire, zone de comparaison, chronogramme). Donner un repère de geste sur le phénomène et vérifier la lisibilité en petit format. Changer le titre, la palette ou les valeurs d’une planche n’en fait pas un nouveau sujet.
- Documenter les [références](../tools/atlas-data/atelier/REFERENCES.md). Les copies locales de documents n’entrent pas dans la distribution. Toute réutilisation future doit respecter ses droits et conserver ses avis.
- Ajouter le lot en fin de liste. Régénérer les JSON puis contrôler l’intégrité historique, les alias, les gestes, le rendu sur les deux plateformes et les mises à jour avec données conservées. Le test des paquets à **15 000 entrées synthétiques** vérifie un plafond technique ; aucune de ses entrées ne compte dans l’Atelier. Seuls **5 000 sujets illustrés** permettront de déclarer le catalogue éditorial à 15 000.
