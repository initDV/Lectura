import { atelier, a, d, dossier, fichier, g, k, ln, m, p, r, croix, t, I, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('git', 'Tech', 'Git', P);
const etat = 'État de travail et index', hist = 'Historique', distant = 'Références et synchronisation';
const commit = (x, y, name, color = B) => d(x, y, 13, Z, color) + m(x, y+5, name, color, 13);

export default [
  f('index', etat, 'Préparer une partie du diff dans l’index', 'index de préparation Git|mise en index Git|Git staging area',
    'Le prochain commit prend l’instantané de l’index. On peut y préparer un bloc de modification et garder un autre bloc du même fichier seulement dans le dossier de travail.',
    r(24, 71, 132, 126, Z, B, 7) + m(90, 93, 'Travail', B, 16) +
    r(37, 103, 105, 24, '#275255', M) + m(89, 120, 'Bloc A', M, 14) + r(37, 153, 105, 24, '#433b4f', O) + m(89, 170, 'Bloc B', O, 14) +
    a(157, 116, 209, 116, M) + p('M157 166h31', L) + croix(189, 166, O) +
    p('M216 88h170v105H216zm0 41h170', M, 2, F) + m(299, 113, 'Index', M, 16) +
    r(245, 148, 112, 28, Z, M) + m(301, 166, 'Bloc A seul', M, 15),
    'Le dossier de travail garde aussi le bloc B.',
    [g('mise en index Git|bloc de modification', [34, 94, 356, 42], [95, 117, 156, 117, 216, 117])]),
  f('worktree', etat, 'Arbres de travail liés avec Git worktree', 'arbre de travail lié Git|commande git worktree|Git linked worktree',
    'Un dépôt peut avoir plusieurs répertoires de travail. Chaque arbre a son propre HEAD et son propre index ; les objets du dépôt sont partagés.',
    dossier(50, 68, B) + t(110, 83, 'Arbre A', B, 16) + k(110, 103, 'HEAD A', S, 14) +
    dossier(238, 68, P) + t(296, 83, 'Arbre B', P, 16) + k(296, 103, 'HEAD B', S, 14) +
    p('M76 106v32h106m81-32v32h-81v15', B) + d(182, 137, 4, M) +
    p('M110 159c0-20 193-20 193 0v25c0 20-193 20-193 0zM110 159c0 20 193 20 193 0', M, 2, Z) +
    m(208, 189, 'Objets partagés', M, 16),
    'Deux répertoires ne veulent pas dire deux dépôts.',
    [g('objets du dépôt|arbre de travail lié Git', [39, 66, 340, 134], [76, 107, 76, 138, 182, 138, 182, 162])]),
  f('ignore', etat, 'Ignorer un fichier non suivi', 'règles gitignore|fichier gitignore|ignorer des fichiers non suivis avec Git',
    'Les règles de gitignore écartent les fichiers non suivis qui correspondent. Elles ne cessent pas à elles seules de suivre un fichier déjà présent dans l’index.',
    k(29, 78, '.gitignore : *.tmp', P, 16) +
    fichier(48, 95, O) + k(92, 123, 'note.tmp', O) + fichier(48, 153, B) + k(92, 182, 'base.tmp', B) +
    ln(173, 119, 233, 119, O) + p('M238 86v55h17', R, 2.7) + croix(236, 118) +
    a(171, 177, 276, 177, B) + m(328, 123, 'Non suivi', O, 16) +
    r(280, 154, 114, 39, Z, M) + m(337, 178, 'Déjà suivi', M, 16),
    'La règle ne retire rien de l’index.',
    [g('fichier gitignore|fichiers non suivis', [26, 63, 368, 80], [169, 118, 231, 118]), g('déjà suivi', [42, 148, 355, 51], [171, 177, 279, 177])]),
  f('stash', etat, 'Mettre des changements de côté', 'commande git stash|remise de travail Git|mettre de côté avec Git stash',
    'Git stash enregistre temporairement les modifications suivies du travail et de l’index. On peut les réappliquer plus tard ; les fichiers non suivis exigent une option particulière.',
    p('M43 85h133l14 16v73H43zM176 85v16h14', B, 2, Z) + k(56, 115, '+ note', M, 16) + k(56, 149, '− brouillon', O, 16) +
    m(113, 195, 'Travail', B, 15) + p('M194 111q52-57 127-17m-8-10 8 10-13 1', M) +
    p('M323 157q-65 62-126-6m1 13-1-13 13 0', P) +
    p('M257 102h132v24H257zm11 25h110v18H268zm11 19h88v15h-88z', M, 2, Z) + m(323, 120, 'Remise', M, 15),
    'La remise locale n’est pas une sauvegarde distante.',
    [g('commande git stash|enregistre temporairement', [188, 61, 205, 68], [194, 111, 233, 85, 279, 77, 321, 94]), g('réappliquer plus tard', [190, 142, 191, 59])]),
  f('head-detachee', hist, 'HEAD détachée dans Git', 'HEAD détachée dans Git|HEAD détaché Git|detached HEAD',
    'En mode détaché, HEAD désigne directement un commit. Les commits restent dans le graphe, mais HEAD ne met pas à jour le nom d’une branche lorsqu’on crée de nouveaux commits.',
    ln(73, 144, 328, 144, L) + commit(73, 144, 'A') + commit(198, 144, 'B', O) + commit(328, 144, 'C') +
    r(146, 67, 102, 36, Z, O) + m(197, 91, 'HEAD', O, 17) + a(197, 104, 197, 127, O) +
    a(328, 185, 328, 161, B) + k(309, 198, 'main', B, 16) + t(27, 184, 'HEAD vise B directement', S, 14),
    'Le pointeur HEAD et la branche sont indépendants ici.',
    [g('HEAD détachée dans Git|directement un commit', [145, 66, 108, 95], [197, 104, 197, 138])]),
  f('reflog', hist, 'Journal local des déplacements de HEAD', 'journal reflog Git|commande git reflog|Git reflog de HEAD',
    'Le reflog note localement comment une référence s’est déplacée. Il peut aider à retrouver un identifiant récemment quitté, même s’il n’est plus sur une branche. Les entrées expirent.',
    ln(48, 88, 48, 193, B, 1.8) + d(48, 99, 5, M) + d(48, 141, 5, M) + d(48, 182, 5, O) +
    k(66, 104, 'HEAD@{0}', M) + k(66, 147, 'HEAD@{1}', O) + k(66, 188, 'HEAD@{2}', S) +
    a(156, 99, 237, 99, M) + a(156, 139, 273, 139, O) + a(156, 183, 217, 183, S) +
    commit(256, 99, 'C', M) + commit(289, 139, 'B', O) + commit(235, 183, 'A', S) +
    p('M308 136h12v48h-61', L, 1.4) + t(310, 121, 'Ancien', O, 14) + t(310, 138, 'repère', O, 14),
    'Le journal suit les déplacements, pas les parents.',
    [g('déplacement précédent|journal reflog Git', [45, 122, 357, 44], [150, 139, 273, 139])]),
  f('revert', hist, 'Annuler par un nouveau commit Git', 'commande git revert|annulation par commit inverse Git|revert Git',
    'Revert essaie d’introduire un nouveau commit qui inverse les changements d’un commit choisi. Dans cet exemple sans conflit, l’ajout de la ligne X est annulé sans effacer l’historique.',
    ln(57, 136, 365, 136, L) + commit(57, 136, 'A') + commit(159, 136, 'B', O) + commit(262, 136, 'C') + commit(365, 136, 'D', M) +
    p('M159 119q103-75 205 0m-14-1 14 1-7-11', M, 2) + m(262, 87, 'Inverse de B', M, 16) +
    k(131, 178, '+ X', O, 19) + k(337, 178, '− X', M, 19) + t(24, 197, 'B reste dans l’historique.', S, 14),
    'On ajoute D ; on ne supprime pas B.',
    [g('commit inverse Git|commande git revert', [143, 74, 236, 75], [161, 117, 210, 92, 262, 83, 310, 92, 360, 117])]),
  f('cherry-pick', hist, 'Reprendre un seul changement avec Git', 'commande git cherry pick|cherry pick Git|report d’un commit choisi avec Git',
    'Cherry-pick applique le changement d’un commit choisi sur la branche courante. Dans cet exemple, C devient un nouveau commit C′ ; les autres commits de sa branche ne sont pas copiés.',
    p('M66 154h290M66 154q41 0 61-43t52-22h138', L, 2) +
    commit(66, 154, 'A') + commit(185, 154, 'E') + commit(355, 154, 'C′', M) +
    commit(173, 89, 'B', P) + commit(239, 89, 'C', O) + commit(310, 89, 'D', P) +
    a(251, 102, 343, 142, O) + m(288, 188, 'Nouveau parent', M, 15),
    'C′ porte le changement, avec une autre histoire.',
    [g('commit choisi|cherry pick Git', [224, 69, 148, 105], [239, 89, 281, 116, 347, 149])]),
  f('shallow', distant, 'Bordure d’un clone peu profond', 'clone Git peu profond|clonage superficiel Git|shallow clone Git',
    'Un clone peu profond s’arrête à une frontière d’historique. Les objets nécessaires à l’état récent sont là ; remonter au-delà de la frontière nécessite plus d’historique.',
    m(83, 78, 'Plus ancien', S, 14) + m(309, 78, 'Présent localement', M, 14) +
    p('M27 131h111m76 0h172', L, 2) + p('M140 124l13 7-13 7m42-14 13 7-13 7', O, 2) +
    commit(57, 131, 'A', S) + commit(113, 131, 'B', S) + commit(223, 131, 'C', O) + commit(290, 131, 'D', M) + commit(366, 131, 'E', M) +
    p('M198 92v18m0 12v19m0 12v20', O) + p('M202 179h163', M) + m(285, 198, 'Frontière à C', O, 14),
    'La coupure concerne l’historique, pas les fichiers.',
    [g('frontière d’historique|clone Git peu profond', [175, 85, 69, 94])]),
  f('fetch', distant, 'Actualiser les références distantes', 'commande git fetch|récupération des références distantes Git|actualisation Git fetch',
    'Fetch récupère des objets et peut avancer une référence de suivi comme origin/main. La branche de travail locale ne bouge pas dans cet exemple.',
    p('M78 104h269m-269 49h269', L, 1.6) + commit(97, 104, 'A') + commit(200, 104, 'B') + commit(323, 104, 'C', M) +
    commit(97, 153, 'A') + commit(200, 153, 'B', O) +
    k(27, 81, 'origin/main', M, 15) + k(27, 188, 'main', O, 15) +
    p('M199 83v-8h125v12m-6-7 6 7 6-7', M) + a(200, 191, 200, 170, O) + m(310, 185, 'Local inchangé', S, 14),
    'Récupérer n’intègre pas le changement localement.',
    [g('références distantes Git|commande git fetch', [26, 68, 365, 54], [197, 76, 323, 76, 323, 102])]),
  f('tag', distant, 'Étiquette Git annotée', 'étiquette Git annotée|tag annoté Git|Git annotated tag',
    'Une étiquette annotée nomme un objet tag. Cet objet enregistre auteur, date et message, puis désigne une cible, ici un commit.',
    p('M38 106h92l24 31-24 31H38z', P, 2, Z) + d(133, 136, 4, P) + k(48, 142, 'v1.2', P, 18) +
    a(158, 136, 190, 136, P) + r(195, 80, 127, 104, Z, B) + m(258, 105, 'Objet tag', B, 16) +
    p('M205 115h108m-108 17h108m-108 22h108', L, 1.3) + t(213, 129, 'Auteur · date', S, 14) + t(213, 149, 'Message', S, 14) +
    a(322, 168, 352, 168, M) + commit(371, 168, 'C', M),
    'L’annotation est un objet séparé du commit.',
    [g('tag annoté Git|objet tag', [189, 73, 205, 115], [249, 169, 353, 169, 371, 169])]),
  f('blame', hist, 'Origine des lignes avec Git blame', 'commande git blame|attribution de lignes avec Git|annotation Git blame',
    'Pour chaque ligne, la commande affiche le commit qui l’a introduite ou modifiée selon son analyse. Ce repère n’attribue pas une faute ni la responsabilité actuelle.',
    r(35, 71, 351, 126, F, L, 5) + p('M137 73v121m-100-80h347m-347 37h347', L, 1.4) +
    r(38, 117, 344, 30, '#324257', 'none', 0) +
    k(51, 99, 'a71 Awa', B, 15) + k(51, 138, 'b29 Issa', O, 15) + k(51, 175, 'a71 Awa', B, 15) +
    k(160, 99, 'titre = "Atelier"', I, 15) + k(160, 138, 'heure = "10 h"', O, 15) + k(160, 175, 'salle = "A"', I, 15) +
    p('M342 123l18 10-18 10', O),
    'Un repère d’historique, pas un jugement.',
    [g('origine de la ligne|commande git blame', [34, 114, 352, 37], [91, 133, 333, 133])]),
];
