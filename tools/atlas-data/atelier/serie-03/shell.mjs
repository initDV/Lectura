import { composer, j, q, c, k, p, r, d, a, ln, tiret, bande, rond, fichier, dossier, signe, croix, M, B, O, S, Z, L, R, P } from './figures.mjs';
const f=composer('linux','Tech','Linux, Termux et réseau',M);
const sh='Shell : commandes et flux', txt='Filtres et formats de texte', os='Tâches du shell';
const file=(x,y,l,col=B)=>j(fichier(x,y,col),q(x+18,y+64,l,col,13));
const row=(x,y,vs,w=52)=>j(vs.map(([s,col],i)=>c(x+i*w,y,w-4,29,s,col||B,14)));
export default [
 f('stdout-stderr-separes',sh,'Séparer les données et les diagnostics','sortie standard et erreur standard séparées|distinction des descripteurs un et deux',
  'Un filtre écrit des résultats sur le descripteur 1 et des diagnostics sur le 2. Rediriger seulement le 1 vers un fichier laisse les diagnostics du 2 visibles au terminal.',
  'Rediriger 1 ne déplace pas 2.',j(c(44,109,100,51,'filtre',B,16),p('M145 125h47v-40h83m-130 59h70v34h85',L,1.6),
   a(229,85,279,85,M),d(192,85,4,M),q(230,77,'1',M,14),a(258,178,302,178,O),q(255,166,'2',O,14),file(289,68,'résultats',M),c(309,161,75,33,'console',O)),[182,73,124,113],[192,85,277,85,292,85]),
 f('ordre-duplication-descripteurs',sh,'Copier une destination ne crée pas un lien permanent','ordre des redirections avec duplication de descripteur|comparer deux ordres de redirection de stderr vers stdout',
  'Le shell applique les redirections de gauche à droite. Avec >fichier puis 2>&1, les deux sorties vont au fichier. Avec 2>&1 puis >fichier, 2 a déjà pris l’ancienne destination de 1.',
  '2>&1 copie la destination courante de 1.',j(k(37,81,'> f   2>&1',B,15),k(37,167,'2>&1   > f',O,15),
   p('M171 75h111l32 25m-143-1h143m-143 48h55l88 34m-143-10h55l88-53',L,1.6),
   d(171,75,4,M),d(171,99,4,O),d(171,147,4,O),d(171,171,4,M),c(316,92,73,38,'fichier',M),c(314,160,74,39,'écran',O),
   q(220,133,'le 2 garde l’écran',O,13)),[162,137,230,65],[171,147,226,147,312,180]),
 f('bash-pipefail-etat',sh,'Remonter un échec masqué par la dernière commande','option pipefail dans une chaîne Bash|statut global du tube avec pipefail',
  'Dans une conduite dont les trois commandes sortent avec 3, 0 et 0, le code ordinaire est 0. Avec pipefail, le statut global est celui de la dernière commande en échec en suivant l’ordre du tube : ici 3.',
  'Avec pipefail, lire le dernier code non nul.',j(
   p('M45 110h315',L,1.6),[[85,'3',R],[170,'0',B],[255,'0',B]].map(([x,v,z])=>rond(x,110,v,z,16)),
   a(273,110,341,110,B),q(355,114,'0',B,17),p('M257 139v12H87v-20',O,1.8),q(176,175,'chercher vers la gauche',O,14),q(84,198,'statut : 3',M,17)),[67,126,217,75],[258,142,258,151,87,151,87,131]),
 f('bash-liste-conditionnelle',sh,'Lancer la suite seulement après une réussite','enchaînement conditionnel shell par double esperluette|opérateur logique et entre deux commandes du shell',
  'Dans vérifier && afficher, afficher n’est exécutée que si vérifier termine avec le statut 0. Un tube ferait plutôt circuler les octets et ne représente pas ce branchement.',
  'Ici, le code de sortie décide de la branche.',j(
   c(40,112,85,37,'vérifier',B),a(127,131,151,131,B),p('M152 131l39-29 39 29-39 29z',O,1.7,Z),q(191,136,'0 ?',O,15),
   a(232,130,294,96,M),c(297,78,83,34,'afficher',M),p('M192 162v20h82',R,1.7),croix(285,181),q(327,186,'s’arrête',R),q(267,119,'oui',M,13)),[147,96,147,98]),
 f('bash-arguments-quote-at',sh,'Transmettre les arguments sans perdre leurs frontières','arguments quotés avec dollar arobase|transmission exacte des arguments Bash avec dollar at',
  'Écrit entre guillemets, $@ donne un mot par argument, y compris un mot vide et un argument qui contient un espace. Coller les trois valeurs en une seule chaîne ne restitue pas leurs frontières.',
  'Un espace à l’intérieur ne délimite pas un autre argument.',j(
   k(39,86,'"$@"',O,18),row(112,67,[['a b',M],['∅',O],['c',B]],63),
   p('M133 97v35l-36 27m93-62v59m65-59v29l54 32',L,1.6),c(64,160,61,37,'a b',M,16),c(164,160,58,37,'vide',O),c(281,160,54,37,'c',B,16),q(353,109,'3 mots',S,14)),[58,125,284,76]),
 f('read-brut-ligne',txt,'Lire une ligne en gardant ses barres obliques inverses','commande read qui préserve les barres obliques inverses|lecture Bash avec IFS vide et read r',
  'IFS= et l’option −r de read évitent ici deux transformations : le retrait des espaces de bord et l’interprétation de la barre oblique inverse. La fin de ligne elle-même reste un séparateur.',
  'Un caractère de la ligne n’a pas à servir d’échappement.',j(
   r(48,80,302,42,Z,B,3),r(49,81,26,40,Z,L,2),r(308,81,41,40,Z,L,2),k(97,107,'C:\\notes',M,18),
   d(175,102,5,'none',O),p('M77 125v28h62m36-28v18h75m75-16v29h-36',L,1.4),
   k(139,161,'IFS=  read -r',B,16),q(210,194,'espaces et barre conservés',M,14)),[42,74,317,55]),
 f('liste-nul-separateur',txt,'Séparer des noms sans ambiguïté avec l’octet nul','séparateur nul pour une liste de noms Unix|liste de chemins délimitée par NUL et non par saut de ligne',
  'Un nom de fichier Unix peut contenir un saut de ligne, mais pas d’octet nul. Une sortie à séparateurs NUL permet à un consommateur compatible de retrouver exactement les deux chemins affichés.',
  'Le séparateur ne peut pas se trouver dans le nom.',j(
   r(44,82,334,40,Z,L,4),k(57,107,'a↵b',B,18),c(128,86,51,32,'NUL',O),k(200,107,'c d',M,17),c(302,86,52,32,'NUL',O),
   p('M134 127v19H70v21m238-40v19h-87v21',O,1.5),bande(54,117,177,B),bande(192,278,177,M),
   q(85,200,'nom 1',B,14),q(237,200,'nom 2',M,14)),[40,78,340,72]),
 f('bash-accolades-expansion',sh,'Générer des mots qui ne dépendent pas du dossier','développement des accolades dans Bash|expansion des variantes entre accolades du shell',
  'Dans Bash, a{nord,sud}.txt produit deux mots même si aucun fichier n’existe. Un motif de fichiers, lui, dépend des entrées du dossier et des options de concordance.',
  'Les accolades combinent des chaînes, pas des fichiers trouvés.',j(
   k(38,88,'a{nord,sud}.txt',B,18),p('M98 96v34l50 31m4-65v28l134 39',L,1.8),
   r(93,159,114,34,Z,M,3),r(253,159,115,34,Z,P,3),k(101,181,'anord.txt',M,16),k(264,181,'asud.txt',P,16),
   q(305,97,'aucune recherche',S,13),p('M258 111h91m-43-9 36 20',L,1.25)),[90,122,282,75]),
 f('bash-here-string',sh,'Donner une chaîne et une fin de ligne à l’entrée','chaîne en entrée Bash here string|redirection Bash par triple chevron gauche',
  'La redirection <<< transmet le mot développé, suivi d’un saut de ligne. Ainsi une chaîne de trois lettres peut fournir quatre octets à une commande de comptage.',
  'Le dernier octet de cet exemple est une fin de ligne.',j(k(41,87,'<<< "mer"',B,17),p('M128 97v26h62',L,1.6),
   row(152,122,[['m',B],['e',B],['r',B],['↵',O]],42),p('M304 154v18H182',M,1.6),c(76,158,103,34,'4 octets',M,15),q(331,110,'ajouté',O,13)),[275,103,52,70]),
 f('bash-type-resolution',sh,'Savoir si un nom est une fonction ou un exécutable','commande type pour résoudre un nom de shell|identifier un builtin avec le diagnostic type de Bash',
  'type décrit comment le shell interprète un nom : alias, fonction, commande interne ou chemin. Which, lorsqu’il s’agit d’un programme externe cherchant sur PATH, ne décrit pas les fonctions du shell.',
  'Une commande interne n’a pas besoin d’un fichier exécutable.',j(
   c(41,119,103,35,'type cd',B,16),a(146,136,181,136,B),p('M181 136v-43h73m-73 43h73m-73 0v43h73',L,1.7),
   c(257,79,120,29,'fonction',L),c(257,121,120,29,'interne',M),c(257,164,120,29,'fichier',L),d(180,136,4,O),signe(383,135,M)),[174,115,218,40]),
 f('bash-arithmetique-statut-zero',sh,'Distinguer zéro calculé et réussite du calcul conditionnel','statut de l’expression arithmétique Bash double parenthèse|expression arithmétique nulle Bash et statut un',
  'Dans Bash, la commande (( expression )) renvoie 0 si la valeur arithmétique est non nulle et 1 si elle vaut zéro. Elle ne renvoie pas la valeur calculée dans le code de sortie.',
  'Ici, valeur arithmétique 0 → statut du shell 1.',j(
   k(54,108,'(( 2 - 2 ))',B,17),p('M104 121v39h99l55-24h106',L,1.8),rond(205,160,'0',O,16),rond(364,136,'1',M,16),
   q(209,192,'valeur',O,14),q(361,169,'statut',M,14),a(226,155,337,136,M),q(293,104,'zéro : faux',S,14)),[184,123,201,61],[205,160,258,136,364,136]),
 f('bash-trap-exit',os,'Préparer le nettoyage d’une sortie ordinaire du shell','gestionnaire de sortie EXIT dans Bash|nettoyage de fin de script par trap EXIT',
  'Un gestionnaire EXIT enregistré par un script Bash peut retirer son espace temporaire à la sortie, normale ou via exit. Cela ne garantit pas le nettoyage après l’arrêt forcé non interceptable du processus.',
  'Plusieurs sorties ordinaires, un nettoyage enregistré.',j(
   dossier(52,111,B),p('M109 131h43m0 0V90h60m-60 41v43h60',L,1.7),c(215,76,78,29,'fin',M),c(214,161,79,30,'exit',O),
   p('M293 90h25v86h-25m25-43h22',M,1.8),rond(363,133,'EXIT',M,22),q(336,198,'nettoyage',M,14)),[290,82,98,102]),
 f('job-suspension-reprise',os,'Suspendre et reprendre une tâche du terminal','contrôle de tâche shell par suspension et reprise|reprendre une tâche arrêtée par fg dans le shell',
  'Une tâche au premier plan peut être suspendue par la combinaison de suspension du terminal. Elle conserve son état. La commande fg la reprend au premier plan au lieu de lancer une nouvelle instance.',
  'Arrêt temporaire ≠ terminaison.',j(
   r(43,99,334,80,Z,L,4),ln(57,146,353,146,L,1.4),p('M58 137h91v22m139 0v-22h69',M,2.7),tiret(149,159,288,159,O),
   p('M204 112v28m14-28v28',O,4),q(104,88,'active',M,14),q(213,197,'suspendue',O,14),q(317,88,'reprise',M,14),
   d(149,159,4,O),d(288,159,4,O)),[143,107,150,67]),
 f('shell-time-trois-mesures',os,'Différencier temps écoulé et temps CPU','temps réel utilisateur et système avec time|écart entre durée murale et temps CPU d’une commande',
  'La durée réelle inclut ici une attente d’entrée. Le temps user mesure le CPU en espace utilisateur, sys celui passé dans le noyau. Avec plusieurs cœurs, un total CPU peut au contraire dépasser la durée réelle.',
  'Attendre du travail n’est pas consommer du CPU.',j(
   p('M116 100h236',L,1.7),r(117,91,54,18,Z,B,2),r(293,91,31,18,Z,O,2),bande(116,352,121,M),
   q(233,83,'attente',S,15),q(234,142,'réel',M,14),r(117,161,54,19,Z,B,2),r(293,161,31,19,Z,O,2),
   q(142,198,'user',B,14),q(307,198,'sys',O,14),tiret(171,103,171,172,L),tiret(293,102,293,176,L)),[109,86,250,48]),
 f('timeout-code',os,'Une limite de durée n’est pas le code du programme','code de délai expiré avec GNU timeout|différence de statut quand timeout expire',
  'Par défaut, si GNU timeout fait expirer la limite et que le programme surveillé se termine sur le signal envoyé, timeout renvoie 124 dans ce cas usuel, sauf options ou situations spéciales. Avant la limite, le statut du programme est normalement repris.',
  'Le superviseur signale son propre dépassement de délai.',j(a(53,133,371,133,B),p('M77 133h127',M,3),tiret(204,76,204,180,O),
   q(203,71,'limite',O,14),q(107,111,'programme',M,16),d(204,133,5,O),p('M206 154v28h79',O,1.8),rond(310,182,'124',R,20),q(308,113,'après le délai',S,13)),[195,80,141,122],[204,106,204,133,204,181,310,181]),
 f('awk-somme-champs',txt,'Accumuler une colonne de nombres avec awk','somme de champs par awk|agrégation dans awk et bloc END',
  'Dans des lignes composées d’une étiquette et d’un nombre séparés par des espaces, awk peut ajouter $2 au total pour chaque ligne. Le bloc END affiche ici un seul résultat après la dernière ligne.',
  'Les lignes sont lues une fois avant le total.',j(
   r(53,82,128,112,Z,L,4),p('M127 83v112m-73-74h126m-126 35h126',L,1.25),
   ['thé','eau','jus'].map((x,i)=>j(k(67,108+i*35,x,B,15),q(152,108+i*35,['3','4','2'][i],M,17))),
   p('M179 104h53v73h-53m53-38h50',M,1.9),q(250,94,'$2',O,16),c(291,120,92,49,'total 9',M,17),q(335,194,'END',O,14)),[124,81,119,119]),
 f('sed-sortie-sans-edition',txt,'Une substitution en sortie laisse le fichier d’entrée intact','substitution en sortie standard avec sed|édition du flux de sortie avec sed',
  'Sans édition sur place, sed peut remplacer un motif dans les lignes imprimées sans réécrire le fichier d’entrée. Ici la sortie affiche nord ; la source reste Nord. On illustre une sortie, pas une modification de fichier.',
  'Modifier un flux ne réécrit pas automatiquement sa source.',j(
   file(50,84,'source',B),k(43,172,'Nord',B,17),a(95,111,141,111,B),c(146,96,72,34,'sed',O,16),
   a(221,112,272,112,M),r(278,83,103,62,Z,M,4),k(302,119,'nord',M,18),tiret(278,153,96,170,L),
   q(242,196,'fichier inchangé',B,14),d(294,112,4,O)),[273,77,113,73]),
 f('comm-trois-colonnes',txt,'Comparer deux listes déjà triées avec comm','commande comm sur deux fichiers triés|trois colonnes de différences et points communs avec comm',
  'Dans deux listes triées selon le même ordre A,C et B,C, comm classe A comme propre à la première, B à la deuxième et C comme commune. C ne disparaît pas simplement parce qu’il apparaît deux fois.',
  'Troisième colonne : lignes présentes des deux côtés.',j(
   row(36,79,[['A',B],['C',M]],41),row(36,147,[['B',P],['C',M]],41),a(130,127,185,127,O),
   r(202,77,170,113,Z,L,4),p('M259 79v110m57-110v110',L,1.4),q(230,100,'1',B),q(287,100,'2',P),q(344,100,'= ',M),
   q(230,152,'A',B,19),q(287,152,'B',P,19),q(344,152,'C',M,19),d(344,170,3,M)),[311,75,66,120]),
 f('join-cle-triee',txt,'Assembler des lignes par leur champ commun','commande join sur une clé triée|join Unix rapprochement sur un champ et non la position',
  'Sur des entrées ordonnées par la même clé, join associe ici « bleu 8 » et « bleu large » pour produire « bleu 8 large ». Ce rapprochement ne dépend pas du numéro de ligne dans chaque fichier.',
  'Une même clé, deux informations réunies.',j(
   row(34,79,[['bleu',M],['8',B]],58),row(34,153,[['bleu',M],['large',P]],58),p('M92 108v18h75m-75 27v-27',M,1.8),
   a(166,126,218,126,M),row(224,112,[['bleu',M],['8',B],['large',P]],53),q(292,183,'clé et deux valeurs',S,14)),[220,104,164,45]),
 f('cmp-difference-octet',txt,'Repérer la première différence au niveau des octets','comparaison binaire au premier octet avec cmp|différence cmp et comparaison de lignes',
  'Deux suites 41 42 43 et 41 44 43 en hexadécimal diffèrent au deuxième octet. cmp peut signaler cette première position sans interpréter un encodage de texte.',
  'Premier octet différent : position 2 (base 1).',j(
   row(47,86,[['41',B],['42',O],['43',B]],61),row(47,152,[['41',B],['44',R],['43',B]],61),
   p('M135 69v-4h128v72l56 9',O,1.75),r(104,81,65,106,'none',O,3),d(135,133,4,R),q(331,154,'octet 2',O,17)),[98,77,78,114]),
 f('od-lire-octets',txt,'Voir les octets qu’un affichage de texte masque','vue hexadécimale des octets avec od|lire un flux brut sur une grille hexadécimale',
  'La suite 41 0A 42 en hexadécimal contient A, un saut de ligne et B. od peut afficher les octets, même quand un afficheur de texte interprète le milieu comme un déplacement du curseur.',
  'Le passage à la ligne est un octet dans le flux.',j(
   r(43,74,111,102,Z,B,3),k(55,110,'A',B,20),k(55,149,'B',B,20),p('M90 109h31v32H81',L,1.5),
   a(164,126,212,126,M),row(223,109,[['41',B],['0A',O],['42',B]],48),q(295,166,'saut de ligne',O,13),ln(295,139,295,152,O,1.6)),[261,102,67,69]),
 f('basename-dirname-chemin',sh,'Détacher le dernier composant d’un chemin textuel','découpe du chemin par dirname et basename|différence nom de base et dossier lexical Unix',
  'Sur la chaîne notes/avril.txt, dirname produit notes et basename produit avril.txt. Ces résultats décrivent la chaîne et ne prouvent pas que le dossier ou le fichier existe.',
  'Deux découpes du texte, sans résolution sur disque.',j(
   k(102,97,'notes/avril.txt',B,19),p('M155 107v20l-71 32m112-51v24l85 25',L,1.7),
   c(41,159,112,32,'notes',M,17),c(239,157,143,34,'avril.txt',O,17),q(65,119,'dirname',M,14),q(324,119,'basename',O,14)),[72,103,222,68]),
 f('realpath-resolution',sh,'Résoudre un lien puis les composants du chemin','résolution de chemin absolu canonique avec realpath|ordre lien symbolique puis point point lors de la résolution',
  'Si /livres/lien pointe sur /fonds/année, résoudre /livres/lien/../index suit d’abord le lien, puis remonte vers /fonds. Simplifier le texte avant de suivre le lien aurait donné une autre réponse.',
  'Un chemin canonique n’est pas une simple suppression de points.',j(
   k(36,81,'/livres/lien/../index',B,16),p('M147 90v31h109',L,1.8),a(207,121,253,121,M),k(260,125,'/fonds/année',M,15),
   p('M344 134v34H147',O,1.9),a(175,168,147,168,O),k(36,195,'/fonds/index',O,17),q(281,197,'remonter après le lien',S,13)),[140,130,214,50],[344,136,344,168,147,168]),
 f('env-vide-contexte',sh,'Partir d’un environnement vide sans isoler le système','environnement reconstruit par env i|commande env avec une seule variable explicite',
  'env -i n’hérite pas des variables de la commande qui l’appelle. Ajouter LANG=C fournit ici une variable explicite au programme. Le répertoire courant et les permissions ne sont pas isolés par cette option.',
  'Effacer l’héritage des variables n’est pas créer un bac à sable.',j(
   r(46,75,139,94,Z,L,4),q(112,99,'LANG',B,14),q(113,123,'HOME',P,14),q(114,148,'AUTRES',O,13),
   a(192,126,254,126,M),croix(216,103,R),c(259,106,119,43,'LANG=C',M,17),q(300,184,'explicite',M,14),q(111,197,'environnement hérité',S,13)),[195,94,193,67]),
 f('commutateur-colonnes-terminal',txt,'Aligner un tableau sans changer la largeur des données','alignement tabulaire par commande column|largeur visuelle séparée des champs d’origine',
  'L’outil d’affichage column peut ajouter des espaces entre des champs pour les aligner visuellement. Le texte aligné est une présentation et ne doit pas devenir à lui seul le format de stockage des champs.',
  'Les espacements de lecture ne sont pas la structure d’origine.',j(
   k(34,104,'eau|2',B,16),k(35,149,'bissap|10',B,16),a(146,126,217,126,O),
   lireColonnes(),q(300,192,'même bord pour la quantité',M,12),r(222,82,150,89,'none',L,3)),[313,78,66,96]),
];
function lireColonnes(){return j(k(228,104,'eau',B,16),k(228,149,'bissap',B,16),k(338,104,'2',M,16),k(338,149,'10',M,16),tiret(330,84,330,171,O));}
