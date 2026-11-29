import { atelier, a, d, dossier, fichier, g, k, ln, m, p, r, signe, croix, t, I, M, O, B, R, S, Z, L, F } from './dessin.mjs';

const f = atelier('linux', 'Tech', 'Linux, Termux et réseau', M);
const shell = 'Commandes et shell', fs = 'Fichiers et permissions', pkg = 'Paquets et services', term = 'Termux', net = 'Réseaux IP';

export default [
  f('grep', shell, 'Filtrer des lignes avec grep', 'commande grep|filtre grep|filtrage avec grep',
    'Le filtre garde les lignes qui contiennent le motif choisi. Dans cette démonstration, seules les deux lignes contenant thé traversent le filtre.',
    r(23, 69, 374, 34, '#0b1a2a', L) + k(40, 91, '$ grep thé liste.txt', M, 17) +
    k(28, 129, 'thé vert', M) + k(28, 155, 'café', S) + k(28, 181, 'thé noir', M) +
    p('M129 116h105l-31 35v26l-34 10v-36z', B, 2, Z) + ln(137, 127, 225, 127, B) +
    p('M114 124h13m-13 53h43m-43-26h17', M) + croix(145, 151) +
    a(205, 168, 267, 168, M) + k(279, 158, 'thé vert', M) + k(279, 182, 'thé noir', M),
    'Le motif sélectionne des lignes entières.',
    [g('commande grep|filtre grep', [22, 68, 376, 38]), g('deux lignes|garde les lignes', [126, 112, 255, 78], [158, 123, 190, 168, 264, 168])], { rappels: ['deux lignes'] }),
  f('find', shell, 'Chercher dans l’arbre avec find', 'commande find|recherche avec find|parcours find',
    'Depuis un dossier de départ, find examine les entrées de l’arbre. Ici, le critère de type retient les dossiers et écarte le fichier.',
    k(226, 88, '$ find . -type d', M, 16) + t(228, 110, 'Type : dossier', S, 14) +
    dossier(46, 75) + t(108, 100, 'atelier', I, 16) + p('M69 113v62h70m-70-31h36', B) +
    dossier(106, 121, M) + fichier(143, 153, S) + t(174, 144, 'notes', M) + t(197, 191, 'liste.txt', S) +
    p('M283 135h107m-107 64h107', L, 1) + k(293, 158, '.', M, 16) + k(293, 184, './notes', M, 16) + croix(270, 178),
    'Un point de départ, puis un critère.',
    [g('point de départ|commande find', [34, 71, 162, 132], [69, 110, 69, 141, 106, 141]), g('type demandé|les dossiers', [280, 131, 112, 72])]),
  f('uniq', shell, 'Doublons adjacents avec uniq', 'commande uniq|doublons adjacents|filtre uniq',
    'Sans tri préalable, uniq remplace chaque série de lignes identiques consécutives par une seule ligne. Une même ligne peut donc rester plus loin.',
    k(23, 83, '$ uniq liste.txt', M, 16) + r(28, 98, 102, 97, Z, L) + r(277, 103, 112, 88, Z, L) +
    k(57, 116, 'thé', O) + k(57, 136, 'thé', O) + k(57, 158, 'eau', I) + k(57, 180, 'thé', B) +
    p('M107 104q16 0 14 10v11q0 9-14 9', O) + p('M128 113L214 113 263 120M128 130L214 130 263 120', O) +
    a(263, 120, 275, 120, O) + a(132, 155, 275, 145, S) + a(132, 178, 275, 172, B) +
    k(311, 125, 'thé', O) + k(311, 150, 'eau', I) + k(311, 178, 'thé', B),
    'Éloignées, deux lignes identiques restent.',
    [g('doublons adjacents|deux lignes consécutives', [28, 98, 248, 44], [125, 113, 214, 113, 270, 120]), g('thé revient|reste plus loin', [30, 158, 356, 35])]),
  f('diff', shell, 'Lire un diff unifié', 'diff unifié|commande diff avec option u|unified diff',
    'Une ligne marquée moins appartient à l’ancienne version ; une ligne marquée plus appartient à la nouvelle. Les lignes de contexte restent inchangées.',
    m(111, 78, 'Avant', O, 14) + m(309, 78, 'Après', M, 14) +
    r(25, 89, 165, 54, Z, O) + r(230, 89, 165, 54, Z, M) + k(45, 112, 'heure : 9 h', O) + k(250, 112, 'heure : 10 h', M) +
    k(45, 131, 'lieu : salle A', S) + k(250, 131, 'lieu : salle A', S) +
    p('M66 144v10h73m218-10v10h-70', L) + r(111, 159, 198, 37, F, L) +
    k(122, 175, '− 9 h', O, 14) + k(227, 175, '+ 10 h', M, 14) + ln(212, 166, 212, 193, L, 1) + m(209, 192, 'même contexte', S, 12),
    'Le diff décrit les lignes, pas une action à lancer.',
    [g('ancienne version|ligne moins', [23, 85, 168, 59]), g('nouvelle version|ligne plus', [229, 85, 168, 59])]),
  f('tee', shell, 'Dupliquer une sortie avec tee', 'commande tee|duplication de sortie avec tee|filtre tee',
    'Comme une dérivation en T, tee transmet la même entrée à sa sortie standard et écrit aussi dans un fichier désigné.',
    k(37, 82, '$ printf bonjour | tee note.txt', M, 16) +
    a(37, 132, 190, 132, B) + d(203, 132, 7, O) + a(213, 132, 291, 132, M) + a(203, 141, 203, 167, O) +
    r(300, 113, 95, 39, F, M) + k(312, 138, 'bonjour', M) +
    fichier(226, 156, O) + k(277, 184, 'note.txt', O) + m(92, 154, 'entrée', B, 14) + t(298, 105, 'Sortie visible', S, 14) +
    k(32, 189, 'même contenu', S, 14) + ln(147, 185, 196, 185, L),
    'Les deux destinations reçoivent les mêmes octets.',
    [g('commande tee|dérivation en T', [31, 110, 363, 89], [43, 132, 203, 132, 203, 167, 224, 177])]),
  f('here-doc', shell, 'Document en ligne du shell', 'document en ligne du shell|here document du shell|heredoc shell',
    'Un délimiteur choisi annonce un bloc de texte. Le shell fournit les lignes jusqu’au délimiteur final à l’entrée de la commande. Ici, les guillemets empêchent les expansions dans ce bloc.',
    r(26, 70, 203, 128, F, L) + k(46, 95, "cat <<'FIN'", O, 17) +
    r(38, 104, 172, 53, Z, M, 3) + k(52, 124, 'salut', M, 16) + k(52, 147, 'à demain', M, 16) + k(46, 181, 'FIN', O, 17) +
    p('M211 105h30v52h-30M242 131h26', M) + a(270, 131, 292, 131, M) +
    m(339, 110, 'Entrée de cat', B, 15) + k(306, 137, 'salut', I) + k(306, 163, 'à demain', I),
    'Le délimiteur FIN ne fait pas partie du texte.',
    [g('bloc de texte|entrée de la commande', [39, 103, 360, 60], [200, 132, 242, 132, 293, 132])]),
  f('path', shell, 'Ordre de recherche dans PATH', 'recherche dans PATH|résolution des commandes par PATH|ordre du PATH',
    'Pour un nom de commande externe sans barre oblique, le shell examine en principe les dossiers de PATH dans leur ordre et utilise un exécutable trouvé. Alias, fonctions et commandes internes ont d’autres règles.',
    k(23, 81, 'PATH=/atelier/bin:/usr/bin', M, 16) + p('M75 89v25h44m137-25v25h43', L) +
    dossier(90, 119, M) + dossier(273, 119, S) + d(114, 146, 4, M) + d(299, 146, 4, S) +
    a(146, 140, 263, 140, B) + croix(205, 140, O) + signe(172, 169) + k(90, 176, 'outil', M) + k(273, 176, 'outil', S) +
    m(115, 199, 'Premier trouvé', M, 14) + m(299, 199, 'Même nom', S, 14),
    'Le premier exécutable trouvé est retenu.',
    [g('ordre du PATH|premier exécutable', [26, 68, 241, 128], [119, 91, 119, 117, 119, 146])]),
  f('sortie', shell, 'État de sortie du shell', 'état de sortie du shell|code de retour du shell|code de sortie shell',
    'Le statut d’une commande terminée indique généralement succès par zéro et échec par une autre valeur. Dans cette chaîne, la seconde action ne s’exécute que si la première renvoie zéro.',
    k(38, 78, 'test -f notes && printf oui', B, 17) + r(139, 89, 142, 36, Z, B) + m(210, 113, 'notes existe ?', I, 16) +
    p('M210 126v12H96v24m114-24h106v24', B) + d(210, 137, 4, B) +
    m(124, 156, '0', M, 16) + m(283, 156, '1', O, 16) +
    p('M47 167h108v29H47z', M, 2, Z) + k(75, 187, 'oui', M, 16) + ln(277, 181, 356, 181, L) + croix(317, 181, O),
    'Avec &&, zéro ouvre la seconde étape.',
    [g('renvoie zéro|code de retour du shell', [39, 85, 244, 114], [210, 125, 210, 138, 96, 138, 96, 167])]),
  f('lien-symbolique', fs, 'Lien symbolique et cible absente', 'lien symbolique|raccourci symbolique Unix|symlink Linux',
    'Un lien symbolique contient un chemin à résoudre. Quand la cible change de nom, le lien lui-même reste présent mais la résolution de l’ancien chemin échoue.',
    dossier(40, 78, B) + k(28, 139, 'raccourci', B) + a(101, 95, 254, 95, O) + m(178, 84, 'notes.txt', O, 15) +
    p('M263 72h26l13 13v36h-39z', L, 2) + croix(283, 98) +
    p('M312 117q47 10 49 39', S) + fichier(339, 147, M) + k(255, 185, 'notes-2.txt', M, 14) +
    p('M56 147v27h139', L, 1.5) + t(62, 192, 'Le lien existe encore.', S, 15),
    'C’est le chemin enregistré qui reste inchangé.',
    [g('lien symbolique|ancien chemin', [28, 70, 278, 72], [104, 95, 252, 95]), g('change de nom|cible absente', [254, 69, 137, 131])]),
  f('montage', fs, 'Un disque monté dans un dossier', 'point de montage|monter un système de fichiers|montage d’un volume Linux',
    'Après montage, les fichiers du volume deviennent accessibles sous un dossier de l’arbre. Le volume n’est pas copié dans ce dossier.',
    m(125, 75, 'Arbre du système', B, 14) + d(57, 102, 15, Z, B) + m(57, 107, '/', B, 17) +
    p('M57 118v54h83m-83-38h54', B) + dossier(113, 112, S) + k(172, 138, 'home', S) +
    r(142, 157, 117, 34, Z, M) + k(153, 179, 'mnt/clé', M, 18) +
    p('M298 96c0-27 90-27 90 0v45c0 26-90 26-90 0zM298 96c0 24 90 24 90 0m-90 22c0 24 90 24 90 0', O, 2, Z) +
    a(300, 153, 263, 171, O) + m(343, 188, 'Volume', O, 15),
    'Le dossier est la porte d’entrée du volume.',
    [g('point de montage|devient accessible', [135, 141, 260, 52], [336, 155, 273, 166, 257, 174])]),
  f('inode', fs, 'Inode et entrée de dossier', 'inode Unix|inode Linux|numéro d’inode sur Linux',
    'Dans cet exemple Unix, l’entrée associe un nom au numéro d’inode. L’inode stocke des métadonnées et permet de retrouver le contenu ; ce n’est pas le nom du fichier.',
    t(24, 82, 'Entrée de dossier', B, 14) + r(25, 97, 119, 42, Z, B) +
    k(35, 123, 'note', I) + ln(88, 97, 88, 139, B, 1) + k(98, 123, '42', B) +
    a(145, 117, 173, 117, B) + r(177, 86, 109, 102, Z, M, 4) + k(193, 110, 'inode 42', M) +
    ln(178, 121, 285, 121, M, 1) + m(232, 143, 'taille', I, 14) + m(232, 168, 'localisation', I, 14) +
    a(287, 163, 317, 163, O) + r(320, 139, 70, 50, Z, O) + k(329, 169, 'salut', O, 14),
    'Le nom et les données jouent des rôles distincts.',
    [g('numéro d’inode sur Linux|entrée de dossier', [23, 92, 268, 51], [113, 117, 173, 117]), g('retrouver le contenu', [180, 125, 212, 68], [254, 163, 317, 163])]),
  f('umask', fs, 'Masque de création umask', 'masque de création umask|masque umask|umask de Linux',
    'Le masque retire certains bits des droits demandés à la création. Dans l’exemple sans ACL par défaut, un fichier demandé en 666 avec un masque 022 reçoit 644.',
    m(175, 81, 'Proprio', B, 14) + m(257, 81, 'Groupe', B, 14) + m(345, 81, 'Autres', B, 14) +
    t(25, 111, 'Demandé', S, 15) + t(25, 150, 'Retiré', O, 15) + t(25, 190, 'Résultat', M, 15) +
    p('M126 86h267v111H126zM126 126h267m-267 36h267m-176-76v111m84-111v111', L, 1.2) +
    r(241, 129, 31, 28, '#3a2f3c', O, 2) + r(328, 129, 31, 28, '#3a2f3c', O, 2) +
    m(175, 112, '6', I, 20) + m(257, 112, '6', I, 20) + m(345, 112, '6', I, 20) +
    m(175, 151, '0', O, 20) + m(257, 151, '2', O, 20) + m(345, 151, '2', O, 20) +
    m(175, 189, '6', M, 20) + m(257, 189, '4', M, 20) + m(345, 189, '4', M, 20),
    '6 = lire + écrire ; le masque ôte écrire (2).',
    [g('masque de création umask|retire les droits', [19, 127, 375, 34]), g('résultat final|droits obtenus', [20, 163, 375, 34])]),
  f('sticky', fs, 'Bit collant sur un dossier partagé', 'bit collant|sticky bit Unix|bit t d’un répertoire',
    'Dans un dossier accessible en écriture, le bit collant limite qui peut supprimer ou renommer une entrée. Le propriétaire du fichier ou du dossier, et un processus privilégié, peuvent le faire s’ils disposent des autres droits requis.',
    p('M29 193V86h97l14-15h251v122z', B, 2, Z) + k(37, 109, 'dossier +t', B, 17) +
    fichier(191, 117, O) + m(209, 184, 'fichier d’Awa', O, 15) +
    t(47, 142, 'Awa', M, 17) + a(90, 138, 171, 138, M) + signe(177, 137) +
    t(319, 142, 'Issa', R, 17) + a(311, 138, 248, 138, R) + croix(244, 138),
    'Écrire dans le dossier ne suffit pas à effacer.',
    [g('propriétaire du fichier|fichier d’Awa', [42, 120, 185, 67], [95, 138, 173, 138]), g('bit collant|dossier partagé', [24, 69, 370, 126])]),
  f('miroir', pkg, 'Un dépôt de paquets et ses miroirs', 'miroir de paquets|miroir de dépôt logiciel|miroir APT',
    'Un miroir sert une copie du dépôt. Choisir un autre miroir change la source réseau des téléchargements, pas le catalogue visé une fois les miroirs synchronisés.',
    p('M166 84v24h93m-93 0H68v26m191-26h72v26', B) +
    r(151, 67, 119, 29, Z, B) + m(210, 86, 'Dépôt', B, 16) +
    r(34, 135, 90, 42, Z, O) + r(289, 135, 97, 42, Z, O) + m(79, 161, 'Miroir A', O, 14) + m(337, 161, 'Miroir B', O, 14) +
    r(174, 157, 74, 36, F, M) + m(211, 181, 'Client', M, 15) +
    a(130, 161, 167, 171, M) + ln(254, 171, 282, 163, L, 1) + m(209, 127, 'copies', S, 14),
    'Un seul dépôt logique, plusieurs points de service.',
    [g('miroir de paquets|miroir de dépôt logiciel', [28, 66, 360, 117], [210, 95, 210, 108, 67, 108, 67, 134])]),
  f('apt-candidate', pkg, 'Version candidate d’APT', 'version candidate APT|candidat de mise à jour APT|apt cache policy',
    'La version candidate est celle qu’APT choisirait selon les versions et priorités disponibles. Par exemple, à priorité égale, une version plus récente est préférée.',
    k(27, 81, '$ apt-cache policy outil', M, 16) +
    p('M49 179v-22h91v-21h106v-22h103', B, 2.5) + d(85, 157, 7, S) + d(191, 136, 7, S) + d(297, 114, 8, M) +
    m(83, 179, '1.1', I, 17) + m(190, 165, '1.2', I, 17) + m(297, 143, '1.3', M, 17) +
    m(297, 171, 'candidate', M, 16) + m(210, 199, 'Priorités égales', S, 14) + signe(354, 113),
    'Une version proposée, avant toute installation.',
    [g('version candidate APT|version proposée', [243, 102, 127, 80], [253, 114, 293, 114])]),
  f('journal', pkg, 'Fenêtre de temps dans journald', 'journal systemd|journal journald|journalctl avec since',
    'Le journal collecte des événements datés. Une consultation à partir d’une heure filtre ce qui est affiché ; elle ne supprime pas les entrées précédentes.',
    k(20, 84, '$ journalctl --since "10:00"', M, 16) +
    r(211, 98, 172, 92, Z, M, 3) + ln(54, 139, 368, 139, B) + d(72, 139, 6, S) + d(150, 139, 6, S) + d(247, 139, 7, M) + d(345, 139, 7, M) +
    m(72, 124, '09:50', S, 13) + m(150, 124, '09:55', S, 13) + m(247, 124, '10:01', M, 13) + m(345, 124, '10:07', M, 13) +
    m(108, 172, 'Restent stockés', S, 14) + m(297, 172, 'Affichés', M, 16),
    'L’heure limite sélectionne une fenêtre de lecture.',
    [g('à partir de|journal systemd', [208, 95, 179, 99], [213, 139, 345, 139])]),
  f('stockage-termux', term, 'Accès au stockage partagé dans Termux', 'stockage partagé Termux|dossier partagé Termux|accès aux fichiers partagés dans Termux',
    'Termux dispose d’un dossier personnel privé. Avec l’autorisation Android qui convient, Termux peut accéder à des emplacements partagés ; cela n’ouvre pas les dossiers privés des autres applications.',
    r(30, 66, 149, 134, F, B, 14) + ln(86, 186, 124, 186, B) + dossier(74, 97, B) +
    m(104, 157, 'Privé Termux', B, 15) + a(179, 124, 269, 124, M) +
    r(192, 98, 67, 47, Z, M, 6) + m(225, 117, 'Accès', M, 13) + signe(225, 132) +
    dossier(299, 92, M) + m(325, 150, 'Partagé', M, 15) + p('M279 168h102', L, 1.5) +
    croix(284, 185) + t(297, 190, 'Autres apps', S, 14),
    'Android conserve la séparation des espaces privés.',
    [g('autorisation Android|stockage partagé Termux', [175, 88, 209, 69], [179, 124, 269, 124])]),
  f('veille-termux', term, 'Verrou de veille dans Termux', 'verrou de veille Termux|wakelock Termux|termux wake lock',
    'Le verrou partiel demande à Android de maintenir le processeur éveillé pendant une tâche. Il ne force pas l’écran à rester allumé et consomme de l’énergie jusqu’à sa libération.',
    r(35, 69, 100, 130, F, B, 15) + r(45, 88, 80, 80, '#0b1828', L) + ln(65, 184, 102, 184, B) +
    p('M78 112c-10 16 7 30 21 19-14 3-21-6-21-19z', S, 2, S) + m(86, 159, 'écran éteint', S, 12) +
    m(271, 82, 'Tâche en cours', M, 15) + p('M156 132h25l11-21 15 44 16-44 17 44 16-44 16 21h109', M, 2.5) +
    p('M165 167v12h122v-12', O) + m(227, 198, 'Verrou actif', O, 14) + m(344, 167, 'Libéré', B, 14) + d(288, 132, 4, O),
    'La veille de l’écran et celle du CPU sont distinctes.',
    [g('verrou de veille Termux|processeur éveillé', [152, 97, 233, 103], [171, 132, 191, 111, 207, 155, 224, 111, 240, 155, 256, 111, 278, 132])]),
  f('arp', net, 'ARP : retrouver une adresse MAC', 'protocole ARP|résolution ARP|résolution d’adresse IPv4 avec ARP',
    'Sur un lien local IPv4, un équipement demande quelle adresse MAC correspond à une adresse IPv4 donnée. L’équipement concerné peut répondre sur ce même lien.',
    r(30, 85, 85, 65, Z, B) + m(72, 113, 'Client', B, 16) + t(42, 136, 'cherche', S, 14) +
    p('M118 100h93v-25h84m-84 25v37h84', B) + d(210, 100, 4, B) +
    a(288, 75, 302, 75, B) + a(288, 137, 302, 137, B) + d(330, 75, 16, Z, L) + d(330, 137, 22, Z, M) +
    m(330, 80, 'A', S, 16) + m(330, 142, 'B', M, 16) + m(161, 93, 'Qui a .8 ?', B, 13) +
    p('M330 161v21H74v-27m-5 7 5-7 5 7', M) + m(211, 174, 'Réponse MAC de B', M, 14),
    'Une résolution sur le lien, pas à travers Internet.',
    [g('protocole ARP|résolution ARP', [24, 58, 333, 99], [114, 100, 211, 100, 211, 138, 303, 138]),
      g('adresse MAC', [64, 155, 291, 46], [330, 163, 330, 182, 74, 182, 74, 153])],
    { contextuelles: [{ expression: 'ARP', apres: ['adresse MAC'] }] }),
  f('mtu', net, 'Taille MTU d’un lien IP', 'taille MTU|limite MTU|unité maximale de transmission',
    'La MTU IP borne la taille du paquet IP entier que le lien peut transporter sans fragmentation. La charge utile seule est plus petite lorsque le paquet contient des en-têtes.',
    p('M38 84v-9h345v9m-345 104v9h345v-9', B, 1.8) + m(211, 100, 'MTU du lien', B, 16) +
    r(38, 114, 345, 54, Z, M, 2) + r(39, 115, 92, 52, '#303b51', O, 1) +
    m(84, 146, 'En-têtes', O, 15) + m(253, 145, 'Charge utile du paquet', M, 17) +
    p('M39 175v9h344v-9', M) + m(210, 194, 'Taille totale', I, 14),
    'Les en-têtes comptent dans la limite.',
    [g('taille MTU|paquet entier', [30, 72, 362, 126], [42, 177, 380, 177]), g('en-têtes', [37, 111, 95, 58])]),
  f('loopback', net, 'Bouclage IP local', 'bouclage IP local|adresse de bouclage|loopback IP',
    'Une communication vers une adresse de bouclage revient à la même machine. Dans l’exemple IPv4, les échanges avec 127.0.0.1 ne quittent pas l’hôte.',
    r(35, 70, 272, 126, F, B, 13) + m(169, 90, 'Même machine', B, 14) +
    r(56, 112, 87, 34, Z, M) + r(203, 112, 87, 34, Z, M) + m(100, 134, 'Client', M, 16) + m(247, 134, 'Service', M, 16) +
    p('M101 147v22h146v-22m-5 7 5-7 5 7', M) + m(174, 188, '127.0.0.1', I, 15) +
    p('M308 128h71m-15 17h15m-15-34h15', L) + croix(342, 128, O) + m(353, 165, 'Réseau', S, 14),
    'Le trajet reste à l’intérieur de l’hôte.',
    [g('bouclage IP local|même machine', [36, 66, 271, 133], [101, 146, 101, 169, 246, 169, 246, 147])]),
];
