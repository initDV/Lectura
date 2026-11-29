# Atlas Atelier · fonds de la série 05

`donnees/` contient les notices sélectionnées, pas les corpus externes. Chaque rangée donne un sujet, deux expressions qualifiées, une source et la donnée qui pilote le tracé (par exemple les paramètres d'un appel, la grammaire d'une propriété, une série de valeurs mesurées ou la table résultant d'une requête). Le compilateur `planches.mjs` n'utilise ni hasard, ni numéro de planche, ni hachage pour déterminer la géométrie. Les légendes et graphismes restent lisibles dans un SVG autonome, sans CSS externe ni script.

## Reproduction sans réseau

- `node tools/atlas-atelier.mjs --check` compare tous les lots validés. La construction lit les JSON éditoriaux figés, sans Python, navigateur, npm externe ni téléchargement de données.
- Les `verification` des fiches calculées conservent le témoin : requête et résultat, paramètres/fenêtre, observations et/ou forme. Les exemples de grammaire et les contrats d'API sont des descriptions, parfois sous forme d'un appel avec variables, pas une prétention d'avoir exécuté chaque API navigateur ou système.
- Les commandes/exemples de lecture restent du texte. Le moteur Atlas ne les exécute pas. Les sources apparaissent sous la fiche et dans l'inventaire exporté ; les liens ne sont jamais chargés pour afficher une image.

## Contrôles éditoriaux

1. Réserver une notion pour les variantes de convention, de type, d'ordre, de nom ou de module qui montrent le même principe. Comparer d'abord avec les titres, alias et catégories déjà livrés. Traiter séparément un contrat, une propriété ou un paramètre qui apporte un comportement réellement différent. `recolte/selection-regles.mjs` documente ce préfiltre, y compris les exclusions de familles redondantes et les garde-fous côté défense.
2. Construire la figure à partir des données du sujet : relations d'entrée/sortie et de types, branches réelles d'une grammaire, groupes d'une interface, exigences retenues, tableau exécuté, courbe, matrice ou chronogramme calculé. Les valeurs à substitution sont signalées ; un résultat d'API non mesuré n'est pas inventé.
3. Après génération, vérifier les coordonnées et l'encombrement à 320 px, la signature géométrique sans textes ni couleurs, les silhouettes proches et les déclencheurs sur le catalogue complet. Les rejets sont des candidats, jamais comptés dans les planches livrées. Ces tests n'équivalent pas à une validation humaine exhaustive des définitions et de toutes les versions de chaque API.

## Rejouer la consultation (facultatif)

Les utilitaires `recolte/` servent à comparer de nouveau les candidatures. Ils ne font partie ni de la PWA ni de l'APK. La compilation et les tests utilisent seulement les données retenues. Leur rejeu est facultatif et utilise Node.js 22. Pour les faire tourner, préparer un dossier `LECTURA_TECH` avec les archives Git/MDN/PostgreSQL/tldr épinglées dans [REFERENCES.md](../REFERENCES.md) et leurs fichiers `.pin` (SHA-1 texte), puis le dossier `LECTURA_FONDS` :

- `avant.json` : les 10 903 fiches antérieures (`id`, `nom`, `expressions`, `classement`) ;
- `linux/`, `mdn-fr/`, `mdn-fr.pin` et `nist-53.json` : instantanés des mêmes références ;
- `web/node_modules/` : `@webref/idl@3.88.0`, `webidl2@24.5.0`, `mdn-data@2.25.0`, `@mdn/browser-compat-data@7.0.0` ;
- `sql/node_modules/` : `@electric-sql/pglite@0.3.15` (PostgreSQL 17.5 en WASM local) ;
- Python 3.11 avec `numpy==2.2.6`, `scipy==1.15.3`, `scikit-learn==1.7.2` ;
- `recolte/` : dossier de sortie. Exécuter `linux.mjs`, `web.mjs`, `defense.mjs`, `git.mjs`, `sql.mjs` puis `relations.mjs`, `electronique.mjs`, puis les trois fichiers Python et `python.mjs`. Terminer avec `selection.mjs <dossier>` sous Chromium/Playwright. Réexaminer les écarts avant d'éditer `donnees/` ; ce n'est pas un chemin de build.
