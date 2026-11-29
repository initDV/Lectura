import { join } from 'node:path';
import { cle,enregistrer,existant,lire,oral,tech } from './commun.mjs';

// Effets relus dans le manuel épinglé ; les cas font référence à un dépôt-école
// fictif. Les commandes éventuellement affichées sont de consultation.
const options = {
 log: ['Présentation de l’historique', `
   --reverse|Inverse l’ordre d’affichage après la sélection des commits.|C3,C2,C1 → C1,C2,C3
   --first-parent|Lors d’une fusion, suit la seule lignée du premier parent.|fusion F ← P1, P2 : lire P1
   --ancestry-path|Ne retient que les ancêtres ou descendants pertinents sur le chemin demandé.|A..D : enlève les branches hors du chemin
   --topo-order|Évite d’afficher un parent avant ses descendants et garde les lignes d’historique moins entremêlées.|descendant avant parent
   --date-order|Conserve la priorité des descendants sur leurs parents puis favorise les dates de commit.|parent ancien après sa descendance
   --max-count|Arrête la liste après le nombre de commits demandé par cette option.|-n 4 → au plus quatre commits
   --skip|Ignore les premiers commits du résultat avant d’en afficher d’autres.|--skip=2 : démarre après deux lignes
   --since-as-filter|Filtre par date après parcours de toute la plage plutôt que d’arrêter le parcours au premier commit ancien.|vieux parent peut conduire à un commit récent
   --author|Filtre le champ auteur, qui peut différer du champ committer.|Alice a écrit, Sam a intégré
   --committer|Filtre l’identité qui a créé l’objet commit.|Alice a écrit, Sam a intégré
   --all-match|Chaque motif de recherche dans les messages doit correspondre.|NOTICE et migration
   --invert-grep|Écarte les messages correspondant à la sélection de motifs.|garde les messages hors motif WIP
   --left-right|Annote le côté exclusif d’un commit dans une différence symétrique.|< gauche, > droite
   --cherry-pick|Omet les commits qui introduisent le même changement de l’autre côté.|deux IDs, même patch
   --walk-reflogs|Suit les entrées de mise à jour des références, plutôt que les liens de parenté.|HEAD@{0} puis HEAD@{1}
   --boundary|Montre aussi les commits qui bornent la plage choisie.|bord affiché avec signe moins
   --no-walk|Montre les commits nommés sans visiter leurs parents.|A et D, pas leurs ancêtres
   --follow|Cherche les anciennes versions d’un chemin au-delà des renommages détectés.|parcours d’un seul chemin
   --author-date-order|Priorise la date d’auteur tout en respectant l’ordre descendant-parent.|brouillon ancien, intégré hier
   --all|Prend les références comme points de départ au lieu de la seule branche courante.|HEAD et les refs accessibles
   --pretty|Choisit la mise en forme des informations de commit.|%h représente l’identifiant court
   --graph|Donne une représentation textuelle des liens des commits.|lignes visibles aux fusions
   --simplify-by-decoration|Privilégie notamment les commits référencés par des noms, en simplifiant des portions intermédiaires.|étiquettes comme points de repère
   --show-pulls|Ajoute les fusions qui introduisent pour la première fois un changement sur la lignée suivie.|première introduction dans la branche
 `],
 diff: ['Comparaison d’arbres et de contenus', `
   --stat|Résume, par fichier, l’ampleur des lignes ajoutées et retirées.|6 +, 2 − sur notes.md
   --numstat|Expose les comptes sous forme tabulée plutôt que sous forme de barres.|6 tab 2 tab notes.md
   --shortstat|Montre seulement la ligne de totaux du résumé statistique.|3 fichiers, 9 +, 2 −
   --dirstat|Distribue la contribution des changements par répertoire.|src/ 75 %, docs/ 25 %
   --compact-summary|Ajoute au résumé des indices de création, suppression et changement de mode.|type du changement en plus du compte
   --name-status|Liste noms et types de changements sans contenu de patch.|M notes.md · A annexe.md
   --raw|Montre modes et identifiants d’objets du changement dans un format pour outils.|ancien mode, nouveau mode, ancien et nouvel ID
   --check|Signale les erreurs d’espaces et les marqueurs de conflit introduits par le patch.|ligne terminée par une tabulation
   --no-index|Compare deux chemins sans exiger un index Git comme référence.|a.txt contre b.txt hors du dépôt
   --word-diff|Fait apparaître des changements à l’intérieur d’une ligne de texte.|utile ↦ lisible
   --histogram|Utilise les occurrences peu fréquentes comme repères pour aligner les lignes.|une ligne rare stabilise l’alignement
   --patience|Fait d’abord correspondre des lignes uniques utiles pour l’alignement.|l’en-tête unique fixe une ancre
   --minimal|Consacre davantage de travail à la recherche d’un diff plus petit.|moins d’éditions dans le patch
   --color-moved|Repère la couleur des lignes déplacées plutôt qu’entièrement nouvelles.|déplacer un bloc de 4 lignes
   --irreversible-delete|Omet du patch le texte supprimé, donc ce patch ne reconstruit pas ce contenu seul.|fichier retiré, ancien texte absent
   --find-copies|Demande aussi d’apparier certaines additions avec un fichier source semblable.|appui sur une source candidate
   --find-copies-harder|Élargit la recherche de copies aux fichiers sources inchangés.|sources stables aussi examinées
   --break-rewrites|Présente certaines réécritures complètes comme retrait puis ajout.|ancien bloc remplacé en entier
   --find-object|Sélectionne les changements du nombre d’occurrences d’un identifiant d’objet.|apparition ou disparition d’un blob
   --find-renames|Associe une suppression et un ajout suffisamment similaires.|rapport de similitude à comparer au seuil
   --inter-hunk-context|Fusionne des blocs proches en montrant les lignes de contexte entre eux.|rapprocher deux blocs distants de trois lignes
   --function-context|Étend le contexte affiché à la fonction qui contient le changement.|affiche l’enveloppe de la fonction
   --ignore-space-at-eol|Ignore les différences d’espaces en fin de ligne.|A et A suivi d’espaces
   --ignore-blank-lines|Ignore les changements dont toutes les lignes sont blanches.|ajout de deux lignes vides
   --line-prefix|Préfixe chaque ligne de sortie sans changer le diff calculé.|extra : ajout d’un préfixe à l’affichage
   --relative|Présente les chemins relativement au sous-répertoire visé et masque l’extérieur du périmètre.|docs/guide.md → guide.md
 `],
 'rev-parse': ['Résolution des noms Git', `
   --show-toplevel|Retourne la racine du répertoire de travail.|dans cours/exemple : racine cours
   --show-prefix|Retourne le préfixe du répertoire courant par rapport à la racine.|docs/chapitres/
   --show-cdup|Retourne le chemin remontant du répertoire courant à la racine.|../../ depuis deux niveaux
   --show-object-format|Affiche la famille de hachage utilisée pour les objets.|sha1 ou sha256 selon le dépôt
   --show-ref-format|Affiche le format de rangement des références.|files ou reftable
   --git-path|Résout un sous-chemin des données Git en tenant compte des emplacements alternatifs.|objects peut utiliser un autre répertoire
   --is-inside-work-tree|Retourne un booléen sur l’appartenance au répertoire de travail.|true dans docs/ du dépôt
   --is-inside-git-dir|Teste l’appartenance aux données internes Git et non à l’arbre de travail.|true dans .git/objects
   --is-bare-repository|Teste si le dépôt est nu.|pas de répertoire de travail associé
   --shared-index-path|Identifie le fichier de base commun d’un index scindé, ou une sortie vide.|partie de base du split index
   --verify|Résout exactement un argument comme objet Git, ou indique l’échec.|HEAD → identifiant complet
   --symbolic-full-name|Privilégie le nom canonique complet d’une référence symbolique existante.|atelier → refs/heads/atelier
   --sq-quote|Cite les arguments pour le shell sans faire de résolution de révision.|un argument « notes du jour »
 `],
 'for-each-ref': ['Affichage des références', `
   --format|Compose une ligne à partir de champs de référence et d’objet.|nom court puis type d’objet
   --points-at|Ne garde que les références qui désignent l’objet demandé.|deux étiquettes peuvent pointer vers O
   --merged|Garde les références dont le sommet est accessible depuis le commit donné.|comparer leur ancêtre au sommet demandé
   --no-merged|Garde les références dont le sommet n’est pas accessible depuis le commit donné.|filtrer le côté non intégré
   --contains|Demande que le commit donné soit dans l’ascendance du sommet de la référence.|la branche inclut le commit X
   --sort|Trie les lignes sur un champ, avec un préfixe moins pour inverser ce tri.|date du committer décroissante
   --count|Borne le nombre de lignes de références retournées.|au plus trois références
   --exclude|Exclut des références qui correspondent au motif de cette option.|masque un sous-ensemble de refs
 `],
 'cat-file': ['Objets Git consultés', `
   -t|Affiche le type d’un objet identifié.|commit, tree, blob ou tag
   -s|Affiche la taille du contenu logique de l’objet en octets.|un blob de 24 octets
   -e|Vérifie qu’un objet est valide et disponible via le statut de sortie.|code 0 sur objet présent
   -p|Produit une représentation lisible appropriée au type de l’objet.|un tree révèle modes et noms
   --batch-check|Repère les métadonnées d’une suite d’objets entrée ligne par ligne, sans leurs contenus.|type et taille par objet
   --batch-command|Accepte une commande de consultation par ligne sur son entrée standard.|info et contents sont distincts
   --batch-all-objects|Parcourt les objets stockés, y compris ceux inaccessibles depuis les références.|portée du magasin, pas du graphe
 `],
 'ls-files': ['Index et répertoire de travail', `
   --stage|Inclut mode, identifiant d’objet et stade de l’index à côté de chaque chemin.|en conflit : stades 1, 2, 3
   --deleted|Sélectionne les fichiers suivis supprimés du répertoire de travail.|suppression qui reste à indexer
   --ignored|Exige un mode compatible et applique les règles d’exclusion fournies pour lister les chemins ignorés.|motif local de sauvegardes temporaires
   --deduplicate|Évite certaines répétitions du même chemin lorsque seul son nom est affiché.|utile en combinant des sélections
   --eol|Affiche les informations de fin de ligne de l’index et du répertoire de travail.|i/lf, w/crlf selon les contenus
   --resolve-undo|Montre l’information qui permet à Git de rouvrir une résolution dans l’index.|métadonnées d’un conflit résolu
   --sparse|Affiche des répertoires d’un index clairsemé à la place de tous leurs chemins inclus.|un répertoire compact dans l’index
   --with-tree|En mode d’expansion des chemins, tient compte aussi d’un arbre indiqué.|un chemin retiré de l’index peut être proposé
 `],
 'ls-tree': ['Arbres Git', `
   -r|Descend récursivement dans les sous-arbres du tree interrogé.|dossier/sous-dossier/notes.md
   -d|Affiche l’entrée d’arbre elle-même plutôt que les entrées qu’elle contient.|mode tree pour dossier/
   -l|Ajoute la taille des objets de type blob.|entrée notes.md : taille en octets
   --full-tree|Présente la racine complète du tree, même depuis un sous-répertoire du dépôt.|chemins ancrés à la racine
   --object-only|Ne sort que les identifiants des objets des entrées sélectionnées.|sans nom de chemin affiché
 `],
};
const variables = {
 add:`ignoreErrors|Détermine si add poursuit avec d’autres fichiers après une erreur d’indexation.|true ou false`,
 core:`
 fileMode|Indique de traiter les changements du bit exécutable comme significatifs sur ce système de fichiers.|true ou false
 symlinks|Peut stocker le texte de la cible dans un fichier ordinaire quand les liens symboliques ne sont pas gérés.|true ou false
 ignoreCase|Autorise des ajustements de Git sur un système de fichiers insensible à la casse.|true ou false
 precomposeUnicode|Compense une décomposition Unicode liée à certains systèmes de fichiers sur macOS.|true ou false
 autocrlf|Choisit une politique locale de conversion des fins de ligne.|true · false · input
 eol|Choisit la fin de ligne de travail pour les chemins traités comme textes lorsque le réglage s’applique.|lf · crlf · native
 abbrev|Fixe la longueur souhaitée des IDs courts ou laisse Git l’estimer.|auto · no · entier
 repositoryFormatVersion|Distingue la version du format sur disque plutôt que la version du programme Git.|entier de format
 commitGraph|Commande l’utilisation du graphe de commits dans les opérations qui en profitent.|true ou false
 quotePath|Contrôle l’échappement des octets supérieurs à 0x80 dans certains noms affichés.|true ou false
 splitIndex|Choisit la représentation avec une base commune et une partie propre à l’index.|true ou false
 sparseCheckoutCone|Sélectionne les répertoires au moyen du format de motifs en cône lorsque le sparse-checkout est actif.|true ou false
 untrackedCache|Peut mémoriser la découverte des chemins non suivis lorsque le système de fichiers le permet.|keep · false · true
 fsmonitor|Demande un moniteur adapté pour réduire les vérifications des chemins de travail.|booléen ou emplacement d’un hook selon la version
 bigFileThreshold|Indique un seuil à partir duquel Git change son traitement des gros objets.|taille en octets
 compression|Propose un niveau global de compression par défaut quand une option plus spécifique ne le remplace pas.|niveau −1 à 9
 looseCompression|Règle le niveau de compression des objets libres et non des packs.|niveau −1 à 9
 logAllRefUpdates|Commande la création automatique de certains journaux de références, ou de tous avec always.|true · false · always
 whitespace|Sélectionne les anomalies d’espaces à signaler par les outils concernés.|liste de règles séparées par virgules
 `,
 diff:`
 algorithm|Définit l’algorithme d’alignement des lignes utilisé par défaut.|myers · minimal · patience · histogram
 renameLimit|Répartit le coût du rapprochement exhaustif des candidats au renommage.|taille maximale de recherche
 context|Donne le nombre de lignes de contexte des blocs de diff par défaut.|3 lignes par défaut à défaut de réglage
 interHunkContext|Fixe par défaut le contexte reliant les blocs voisins.|nombre de lignes entre blocs
 suppressBlankEmpty|Omet le caractère d’espace initial des lignes de contexte vides.|true ou false
 WSerrorHighlight|Choisit les côtés du diff où surligner les défauts d’espaces.|old · new · context
 indentHeuristic|Aide à déplacer des frontières de diff pour rendre les blocs plus compréhensibles.|true ou false
 `,
 fetch:`
 prune|Enlève au fetch les références de suivi qui n’existent plus sur la source.|true ou false
 pruneTags|Avec l’élagage actif, traite aussi explicitement le refspec des tags avec les conséquences sur les tags locaux.|true ou false
 negotiationalgorithm|Détermine les commits que le client met en avant pour négocier un transfert efficace.|consecutive · skipping · noop · default
 writeCommitGraph|Réécrit le graphe de commits après récupération d’un pack quand le réglage l’autorise.|true ou false
 output|Règle la manière compacte ou complète de lister les mises à jour du fetch.|full · compact
 `,
 merge:`
 conflictStyle|Sélectionne la présentation de la base et des variantes dans les marqueurs de conflit.|merge · diff3 · zdiff3
 renormalize|Prépare selon les règles de normalisation les trois versions comparées lors de certaines fusions.|true ou false
 ff|Choisit le comportement de l’avance rapide quand la lignée permet d’avancer sans commit de fusion.|true · false · only
 log|Ajoute au message de fusion un extrait des messages des commits regroupés.|booléen ou nombre
 autoStash|Peut déplacer les modifications locales dans une réserve temporaire puis les réappliquer.|true ou false
 `,
 rebase:`
 autoSquash|Réordonne lors du rebase interactif les commits dont le message signale une reprise ou fusion.|true ou false
 autoStash|Met de côté les modifications locales pendant le rebase puis tente leur restauration.|true ou false
 missingCommitsCheck|Configure la réaction à un commit perdu de la todo interactive.|ignore · warn · error
 instructionFormat|Choisit comment afficher les détails de commit dans la liste interactive.|format de présentation des commits
 updateRefs|Peut déplacer aussi les branches désignant des commits réécrits, avec exception pour les branches ouvertes en worktree.|true ou false
 backend|Sélectionne la mécanique de rebase employée par défaut.|apply · merge
 `,
 push:`
 default|Choisit quoi publier lorsqu’aucune correspondance de références n’est fournie.|nothing · current · upstream · simple · matching
 followTags|Ajoute au push les tags annotés accessibles qui manquent du côté destination.|true ou false
 recurseSubmodules|Gère la vérification ou la publication préalable des références de sous-modules nécessaires.|check · on-demand · only · no
 useForceIfIncludes|Ajuste une protection de publication forcée pour vérifier l’intégration d’avancées connues ; aucune procédure forcée n’est présentée ici.|true ou false
 autoSetupRemote|Permet de mémoriser le suivi lors de certaines premières publications sans upstream.|true ou false
 `,
 rerere:`enabled|Réutilise la résolution enregistrée pour un conflit reconnaissable.|true ou false\nautoupdate|Autorise une réutilisation de résolution à mettre aussi à jour l’index.|true ou false`,
 pull:`rebase|Choisit de réappliquer les commits locaux plutôt que les fusionner dans les situations configurées.|false · true · merges · interactive\nff|Configure l’avance rapide pour pull, indépendamment du défaut de merge.|true · false · only`,
 advice:`detachedHead|Bascule le conseil explicatif lorsque HEAD devient détachée.|true ou false\nstatusHints|Bascule les suggestions ajoutées à status par le mode long.|true ou false`,
 stash:`showPatch|Sélectionne l’affichage d’un diff détaillé lors de la consultation d’une réserve.|true ou false\nshowIncludeUntracked|Inclut les chemins non suivis enregistrés dans la consultation, quand ils sont présents.|true ou false`,
 index:`version|Fixe la version demandée du fichier d’index lors de certaines écritures.|2 · 3 · 4\nthreads|Règle le parallélisme lors de l’accès à l’index.|entier positif ou 0 automatique\nskipHash|Peut omettre le calcul du checksum d’index en écriture ; pas une recommandation de sécurité.|true ou false`,
 init:`defaultBranch|Propose le nom de la première branche d’un nouveau dépôt, sans rebaptiser un dépôt existant.|nom de référence\ndefaultObjectFormat|Choisit la famille de hachage des nouveaux dépôts.|sha1 · sha256\ndefaultRefFormat|Choisit le rangement des références de nouveaux dépôts.|files · reftable`,
};
const doublon = /^(?:commitGraph|splitIndex|sparseCheckoutCone|fsmonitor|renormalize|autoStash|rebase|ff|algorithm|interHunkContext|pruneTags|useForceIfIncludes)$/u;
const pin = lire(join(tech,'git.pin')).match(/\b[a-f0-9]{40}\b/u)[0];
const source = (p, opt) => ({ref:'Git Documentation',url:`https://github.com/git/git/blob/${pin}/Documentation/${p}`,path:opt});
const deja = (...n) => existant(...n);
const fiches = [];
for(const [cmd,[rubrique,opt]] of Object.entries(options)) {
  for(const e of opt.trim().split('\n')) {
    const [flag,description,cas]=e.trim().split('|');
    if(!flag||!cas)continue;
    const scope = oral(cmd), sig=flag.replace(/^-+/u,''), alias = [`option Git ${scope} ${sig}`,`option ${sig} de Git ${scope}`];
    if(deja(...alias,`Git ${cmd} ${sig}`,`git ${cmd} ${flag}`,`${flag} de git ${cmd}`))continue;
    const p=`git-${cmd}.adoc`, doc=lire(join(tech,'git/Documentation',p));
    if(!doc.includes(flag) && !['log','diff'].includes(cmd))continue;
    const variadic = /(?:order|graph|follow|walk|sort|contains|ancestry|filter|grep|copies|rename|fewer|histogram|simplify)/u.test(sig);
    const examples = cas.split(/\s*(?:→|←|·|,| contre | puis | ↦ )\s*/u).filter(Boolean);
    fiches.push({cle:`option-${cle(cmd)}-${cle(sig)}`,rubrique,nom:`git ${cmd} ${flag}`,alias,description:`${description} Illustration : ${cas}. Le test de lecture vise cette option, pas la commande seule.`,pied:`git ${cmd} · ${flag}`,source:source(p,`git ${cmd} ${flag}`),
      figure:variadic?{modele:'contrat',entree:[[examples[0],'collection']],sortie:examples.slice(1,4).map(x=>[x,'texte']).concat(examples.length===1?[[flag,'option']]:[]),pivot:flag,portee:`git ${cmd}`,exemple:cas} :
        {modele:'syntaxe',regle:cmd,alternatives:[[[flag,'option'],...examples.slice(0,2).map(x=>[x,'texte'])]],contexte:cas}});
  }
}
for(const [cmd, lignes] of Object.entries(variables)){
  const file=`config/${cmd}.adoc`, corpus=lire(join(tech,'git/Documentation',file));
  for(const row of lignes.trim().split('\n')){
    const [nom,description,valeurs]=row.trim().split('|'); if(!nom||!description||doublon.test(nom))continue;
    const key=`${cmd}.${nom}`;
    if(!corpus.toLowerCase().includes(key.toLowerCase()+'::')&&!corpus.toLowerCase().includes('`'+key.toLowerCase()+'`')||deja(key,`Git ${cmd} ${nom}`,`Git ${key}`,`option Git ${cmd} ${nom}`))continue;
    const alias=[`réglage Git ${cmd} ${oral(nom)}`,`configuration Git ${oral(nom)} de ${cmd}`];
    const v=valeurs==='true ou false'?['true','false']:valeurs.split(' · ');
    fiches.push({cle:`config-${cle(cmd)}-${cle(oral(nom))}`,rubrique:'Configuration locale de Git',nom:key,alias,description:`${description} Clé : ${key}. Valeurs de référence : ${valeurs}. On distingue la clé persistante d’un drapeau passé à une commande.`,pied:`Configuration · ${key}`,source:source(file,key),figure:{modele:'syntaxe',regle:cmd,alternatives:v.map(s=>[[nom,'texte'],[s,'option']]),contexte:valeurs}});
  }
}
enregistrer('git',fiches);
