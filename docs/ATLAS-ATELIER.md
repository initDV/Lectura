# Atlas Atelier — première série (brouillon)

**117 nouvelles planches sur les 5 000 demandées**, soit **10 117 au total** dans la PR de travail. Il reste **4 883** planches à produire et valider. Ce lot ne porte pas le catalogue à 15 000. Les 10 000 du Grand Atlas sont toujours les 10 000 premières, dans le même ordre, avec les mêmes données et dessins. Aucune publication.

## Répartition des ajouts

| Sous-domaine | Planches | Rubriques |
|---|---:|---|
| Linux, Termux et réseau | 21 | Commandes et shell **8** ; fichiers et permissions **5** ; paquets et services **3** ; Termux **2** ; réseaux IP **3** |
| Développement Web | 12 | Mise en page CSS **6** ; DOM et événements **3** ; HTML et accessibilité **3** |
| Cybersécurité défensive | 12 | Contrôle et authentification **4** ; protection des données **5** ; intégrité et résilience **3** |
| Git | 12 | État de travail et index **4** ; historique **5** ; références et synchronisation **3** |
| Bases de données | 12 | Requêtes et calculs SQL **5** ; structures de stockage **3** ; transactions et concurrence **4** |
| Programmation | 12 | Structures de données **3** ; algorithmes et états **4** ; mécanismes de langage **3** ; conception et tests **2** |
| Mathématiques — approfondissements | 12 | Géométrie **3** ; mathématiques discrètes **2** ; algèbre et analyse **4** ; statistiques et probabilités **3** |
| Électronique | 12 | Circuits analogiques **6** ; logique et bus **4** ; mesure et alimentation **2** |
| Intelligence artificielle | 12 | Évaluation et données **6** ; apprentissage **3** ; prédiction et regroupement **3** |
| **Total** | **117** | **0** nouvel ajout géographique, astronomique ou animalier |

Dans cette série **117/117** sont des SVG spécifiques au sujet, composés à partir de primitives vectorielles. Seuls le cadre, les styles et les primitives sont communs. Le dessin de `grep` suit les lignes gardées et rejetées, celui du pont de diodes suit une demi-alternance, celui du déterminant montre une aire orientée et celui du `reflog` relie les anciennes positions de HEAD. Pas de cartes de catégorie ou de mot-clé comptées comme des planches. Les commandes à l’intérieur des SVG sont du texte, jamais exécutées.

## Essayer et contrôler

1. Dans le candidat, **À propos → Catalogue Atlas → Tech → Linux, Termux et réseau**, chercher `filtre grep` puis ouvrir la fiche. La phrase à copier est reconnue dans **Menu → Atlas → Aperçu sans son**. Les planches de maths se trouvent dans le domaine **Mathématiques**.
2. Le [journal Linux](ATLAS-ATELIER-LINUX.md) couvre **20 phrases**, avec les motifs réellement examinés, un maintien de planche et des cas où le texte reste visible. La numérotation du prototype est conservée dans le journal, mais ses cartes de repli ne sont pas ajoutées au moteur de sélection.
3. Le [verrou du Grand Atlas](../tests/fixtures/atlas-grand-integrite.json) vérifie les octets des 17 fichiers de planches historiques, les scénarios historiques, le classement et l’ordre effectifs. L’ajout des lots se fait à la fin du manifeste. Les tests maintiennent les attendus des lectures historiques, des exports et du cadre HOLO.
4. **351 alias directs et 1 contextuel** : testés contre le catalogue entier, y compris la non-sélection pour une citation, une question ou une négation. Le répertoire et le calage partagent les expressions, mais seul le calage impose les conditions de contexte.
5. Noms et déclencheurs normalisés, géométries comparées sans texte ni palette, et recherche de silhouettes proches au rendu. La comparaison structurelle inclut les 10 000 anciennes fiches ; la revue des silhouettes se concentre sur les **191 fiches Tech et Maths** antérieures et les 117 nouvelles. Ces contrôles détectent des collisions ; ils ne certifient pas à eux seuls l’absence de doublons de sens. Pour la revue éditoriale, comparer l’objectif et le phénomène montré, pas le seul titre (« version candidate » n’est pas « gestionnaire de paquets », « savepoint » n’est pas « transaction »).

```sh
node tools/atlas-atelier.mjs --check
node tools/atlas-journal.mjs
npm test
npm run build
# Le chemin vers Playwright/Chromium peut être fourni par PLAYWRIGHT_MODULE et CHROMIUM.
node tests/atlas-atelier.browser.mjs
node tests/atlas-migration.browser.mjs <dist-grand-atlas> dist 10117
bash android/build.sh --check
```

La recette Web complète `tests/atlas-pwa.browser.mjs` vérifie la réouverture hors ligne, la sélection, les poses et les exports PNG/MP4. La recette Android `atlas-en-avion` parcourt l’inventaire natif, vérifie les 20 phrases en plus du corpus historique, et contrôle le rendu du prisme puis de `grep` dans le MP4 décodé. `--check` compile seulement : il ne remplace ni cette recette sur émulateur, ni l’essai d’installation avec conservation des projets.

## Ajouter un lot sans déplacer les autres

- Rédiger l’objectif, un scénario démonstratif et les expressions qualifiées ; écarter une notion déjà représentée. En cybersécurité, couvrir la protection, la vérification et la récupération, pas des procédures d’exploitation.
- Composer le SVG avec la géométrie utile à l’explication (trajets, formes, zones, ordre, mesures). Vérifier l’exemple, la lisibilité des textes et la pertinence des gestes. Un changement de titre, de style ou de valeurs d’un exemple ne suffit pas à faire un nouveau sujet.
- Identifier et documenter les références techniques. Ne reprendre un dessin, un texte ou des données tierces que si les droits le permettent et après ajout des notices requises. Les dessins et exemples de la première série sont originaux ; le [relevé des références](../tools/atlas-data/atelier/REFERENCES.md) ne sert pas d’entrée au générateur.
- Ajouter un nouveau fichier source et son lot en fin de liste. Générer dans un répertoire de travail, vérifier les différences, puis n’ajouter que le nouveau lot au catalogue. Contrôler l’intégrité historique, les sous-domaines et l’index complet, le rendu des deux plateformes, le delta de précache et les mises à jour. La cible 15 000 n’est atteinte qu’après réception des **5 000 sujets et dessins distincts**, pas avec des lots de titres à illustrer.
