# Atlas Atelier — séries 01 et 02 (brouillon)

**387 nouvelles planches sur les 5 000 demandées** : **117** dans la première série et **270** dans la seconde. Le candidat contient donc **10 387** planches, pas 15 000. Il reste **4 613** sujets et dessins à produire. Les 10 000 planches du Grand Atlas sont toujours les 10 000 premières, dans le même ordre, avec les mêmes données et dessins. Aucune publication.

| Famille | Série 01 | Série 02 | Total Atelier |
|---|---:|---:|---:|
| Linux, Termux et réseau | 21 | 43 | 64 |
| Développement Web | 12 | 27 | 39 |
| Cybersécurité défensive | 12 | 18 | 30 |
| Git | 12 | 17 | 29 |
| Bases de données | 12 | 21 | 33 |
| Programmation | 12 | 23 | 35 |
| Mathématiques — approfondissements | 12 | 79 | 91 |
| Électronique | 12 | 21 | 33 |
| Intelligence artificielle | 12 | 21 | 33 |
| **Total** | **117** | **270** | **387** |

La seconde série ajoute notamment les deux mesures du TTL en IP et en DNS, l’héritage de groupe pour un dossier, l’ordre des couches CSS, le chemin de reprise d’une page SQL, la compression de chemin dans union-find, les neuf points du cercle d’Euler, la propagation d’un bit dans un registre et la validation par groupes de personnes. Les SVG utilisent des primitives communes mais montrent des phénomènes différents. Les courbes sont tracées à partir de leurs équations ; les chronogrammes à partir des états logiques spécifiés ; la table de distance d’édition à partir des deux mots de l’exemple. Aucun scénario de cybersécurité ne montre une procédure d’exploitation. Les commandes et formules figurent comme texte ; le Lecteur ne les exécute pas.

## Essayer les planches

1. Dans le candidat, ouvrir **À propos → Catalogue Atlas → Tech → Linux, Termux et réseau**, puis chercher `filtre grep` ou `durée de cache TTL DNS`. Sous **Mathématiques**, chercher `cercle des neuf points` ou `courbe en chaînette`.
2. Copier la phrase proposée dans le Lecteur ; activer **Menu → Atlas → Aperçu sans son**. Quand le déclencheur est prononcé, le cadre commun affiche le SVG et le geste de lecture. La légende et l’exemple restent dans la fiche du répertoire.
3. Le [journal Linux](ATLAS-ATELIER-LINUX.md) couvre **20 phrases**, avec les motifs réellement examinés, un maintien de planche et des cas où le texte reste visible. La numérotation du prototype est conservée dans le journal, mais ses cartes de repli ne sont pas ajoutées au moteur de sélection.
4. Pour feuilleter ou réutiliser les dessins, exporter une galerie autonome et les SVG individuels dans **un nouveau dossier** :

```sh
node tools/atlas-export-atelier.mjs artifacts/atelier-a-feuilleter
```

## Contrôles

- Le [verrou du Grand Atlas](../tests/fixtures/atlas-grand-integrite.json) vérifie à l’octet ses **17 sources de dessins**, l’ordre des 10 000 fiches et leurs scénarios effectifs. Le manifeste ne change que pour ajouter des lots après ceux qui existaient. [L’inventaire de recette](../tests/fixtures/atlas-atelier-inventaire.json), distinct du manifeste, fixe la cible et les tailles des lots terminés ; il ne compte pas des entrées à illustrer.
- **891 alias directs et 1 contextuel** : testés contre le catalogue entier, y compris en contexte négatif, cité ou interrogatif. [28 témoins éditoriaux](../tests/fixtures/atlas-atelier-02.mjs) distinguent notamment TTL IP/DNS, Simson/Simpson, les deux parcours de graphes et les deux manières d’échantillonner une bascule. Ils vérifient aussi le refus de certains termes nus ou de sujets concurrents.
- Noms et déclencheurs normalisés, géométries comparées sans texte ni palette, dessins testés dans Chromium hors ligne. La comparaison structurelle inclut les 10 000 anciennes fiches ; la recherche de silhouettes proches se concentre sur les **191 fiches Tech et Maths** antérieures et les **387 ajouts**. Comparer aussi les objectifs des planches : un trajet eulérien visite les *arêtes*, un cycle hamiltonien les *sommets* ; la cycloïde suit la jante de la roue, la trochoïde raccourcie un point intérieur qui ne touche pas le sol. Les signatures ne prouvent pas à elles seules l’absence de doublons de sens.
- `tests/atlas-pwa.browser.mjs` vérifie le répertoire, la lecture hors ligne et les exports. `atlas-en-avion` compare le calage Java à celui du Web, dessine le catalogue et contrôle dans le MP4 le spectre du prisme, le retour au texte, les deux lignes de sortie de `grep` et la piste audio. `--check` ne fait que compiler ; il ne remplace pas la recette native ou la migration sur émulateur.

```sh
node tools/atlas-atelier.mjs --check
node tools/atlas-journal.mjs
npm test
npm run build
# Avec Playwright et Chromium disponibles (variables PLAYWRIGHT_MODULE et CHROMIUM possibles).
node tests/atlas-atelier.browser.mjs
node tests/atlas-migration.browser.mjs <ancien-dist> dist 10387
bash android/build.sh --check
```

## Ajouter un lot sans déplacer les autres

- Définir le phénomène, son objectif et l’exemple, puis comparer le classement et la description des sujets voisins. Écarter un équivalent, un homonyme insuffisamment qualifié ou une simple variante numérique. En cybersécurité, couvrir prévention, vérification et récupération, pas les procédures d’exploitation.
- Composer des tracés utiles à l’explication (liaison, trajectoire, zone de comparaison, chronogramme). Donner un repère de geste sur le phénomène et vérifier la lisibilité en petit format. Changer le titre, la palette ou les valeurs d’une planche n’en fait pas un nouveau sujet.
- Documenter les [références](../tools/atlas-data/atelier/REFERENCES.md). Les copies locales de documents n’entrent pas dans la distribution. Toute réutilisation future doit respecter ses droits et conserver ses avis.
- Ajouter le lot en fin de liste. Régénérer les JSON puis contrôler l’intégrité historique, les alias, les gestes, le rendu sur les deux plateformes et les mises à jour avec données conservées. Le test des paquets à **15 000 entrées synthétiques** vérifie un plafond technique ; aucune de ses entrées ne compte dans l’Atelier. Seuls **5 000 sujets illustrés** permettront de déclarer le catalogue éditorial à 15 000.
