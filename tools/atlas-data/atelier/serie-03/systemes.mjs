import { composer, j, q, c, k, p, r, d, a, ln, pl, tiret, bande, rond, grille, fichier, dossier, croix, M, B, O, S, Z, L, R, P } from './figures.mjs';
const f=composer('linux','Tech','Linux, Termux et réseau',M);
const fs='Fichiers et volumes', mem='Mémoire et processus Linux', srv='Services et mesures';
const bloc=(x,y,w,h,label,color=B)=>c(x,y,w,h,label,color,14);
export default [
 f('bind-mount-vue',fs,'Deux chemins peuvent montrer le même sous-arbre','montage lié Linux bind mount|seconde vue d’un dossier avec montage bind',
  'Un montage bind rend ici le dossier source visible par une deuxième entrée de montage. Modifier un fichier visible par l’une des vues change le même contenu dans l’autre, ce n’est pas une copie.',
  'Deux vues de montage, des fichiers partagés.',j(dossier(51,82,B),dossier(51,155,P),q(149,103,'source',B),q(149,177,'vue bind',P),
   p('M199 104h29l46 35m-75 34h29l46-34',L,1.8),d(274,139,5,O),a(281,139,317,139,M),fichier(327,115,M),q(346,189,'même fichier',M,13)),[191,96,178,84]),
 f('rename-publication-atomique',fs,'Publier un fichier terminé par renommage atomique','remplacement atomique par rename sur un volume|publication de fichier temporaire par renommage Unix',
  'Sur un même système de fichiers, remplacer un nom existant par rename réussie permet aux nouvelles ouvertures de voir l’ancienne ou la nouvelle entrée, pas un fichier à moitié recopié. La durabilité après panne est une autre question.',
  'Le nom est retourné en une fois vers le contenu terminé.',j(bloc(42,110,97,46,'rapport',B),bloc(237,73,141,34,'ancien contenu',B),bloc(234,165,147,34,'nouveau contenu',M),
   tiret(141,126,232,96,L),a(141,141,232,180,M),d(143,138,4,O),q(318,139,'même volume',S,14),a(324,150,325,163,O)),[136,117,251,85],[143,141,232,180,298,180]),
 f('fsync-fichier-repertoire',fs,'Rendre durables le contenu puis son nouveau nom','synchronisation fsync du fichier et du répertoire|durabilité du renommage par fsync du dossier parent',
  'Pour remplacer un fichier sur un système Linux qui garantit ces opérations, synchroniser le fichier temporaire termine l’écriture de son contenu ; synchroniser le répertoire après le renommage vise à rendre durable la nouvelle entrée de nom.',
  'Un fichier et son entrée de répertoire sont deux objets.',j(fichier(49,77,B),dossier(320,74,M),p('M68 125v49h278v-57',L,1.9),
   [[68,'1',B],[206,'2',O],[346,'3',M]].map(([x,label,col])=>rond(x,174,label,col,12)),
   q(69,142,'fsync',B),q(205,146,'rename',O),q(342,142,'fsync',M)),[189,155,177,36]),
 f('overlay-copy-up',fs,'Une écriture monte le fichier dans la couche modifiable','copie vers la couche haute OverlayFS|copy up lors de la première modification sur OverlayFS',
  'Une lecture peut venir de la couche basse. Modifier ce fichier par la vue fusionnée fait créer sa version en haut dans le cas illustré ; les futures lectures de la vue voient cette copie, tandis que la couche basse reste inchangée.',
  'La copie visible prend la priorité ; la couche basse reste.',j(pl([[61,151],[262,151],[364,181],[158,181]],B,1.7),pl([[61,87],[264,87],[364,114],[157,114]],M,2.0),
   fichier(194,128,B),fichier(258,61,M),a(220,133,254,96,O),q(94,141,'bas',B),q(94,77,'haut',M),q(300,151,'copie',O,14)),[186,62,114,127],[214,151,222,129,280,80]),
 f('snapshot-partage-blocs',fs,'Un instantané garde la référence à l’ancien bloc','instantané de volume par copie sur écriture|partage de blocs entre instantané et état courant',
  'Au début, le volume actif et son instantané partagent les blocs. Après une écriture, l’actif pointe vers un nouveau bloc ; l’instantané conserve l’ancien. Cela ne fournit pas de copie indépendante en cas de panne du support.',
  'L’instantané garde l’ancien bloc sans tout recopier.',j(
   bloc(37,76,99,32,'instantané',B),bloc(39,158,97,34,'courant',M),p('M138 92h60l60 31m-120 54h58l69 1',L,1.65),
   a(215,101,262,129,B),a(205,177,262,177,M),bloc(267,112,103,34,'bloc A',B),bloc(267,159,103,35,'bloc B',M),q(286,89,'avant',S,13),q(189,161,'écriture',O,13)),[189,147,187,52]),
 f('volume-inodes-epuises',fs,'Un volume peut manquer d’entrées avant les octets','épuisement des inodes avec espace disque libre|différence disponibilité des inodes et des blocs',
  'Sur un système avec un stock d’inodes fixé, des milliers de petits fichiers peuvent épuiser ce stock avec encore des blocs libres. df -i inspecte les inodes, alors que df sans cette option inspecte la capacité des blocs.',
  'Une nouvelle fiche occupe un inode même si elle est petite.',j(
   grille(53,91,6,2,25,24),[0,1,2,3,4,5,6,7,8,9,10,11].map(i=>d(65+25*(i%6),103+24*Math.floor(i/6),4,O)),
   grille(247,93,4,3,31,19),r(248,94,60,17,Z,B,1),r(310,94,29,17,Z,B,1),q(127,77,'inodes',O,16),q(308,78,'blocs',B,16),
   q(132,179,'aucun libre',O,15),q(308,179,'libres',M,15),croix(126,157,R)),[48,85,159,80]),
 f('flock-consultatif',fs,'Un verrou consultatif fonctionne entre participants','verrou consultatif flock sur un fichier|coordination mutuelle de processus avec flock',
  'Deux processus qui demandent le même verrou exclusif ne l’obtiennent pas simultanément. Un autre accès qui ignore le protocole n’est pas automatiquement bloqué par ce seul mécanisme consultatif.',
  'Les programmes qui coopèrent doivent tous demander le verrou.',j(
   bloc(46,77,87,31,'A : entre',M),bloc(45,146,90,35,'B : attend',O),p('M135 91h68v28h83m-149 45h68',L,1.8),a(212,119,281,119,M),
   r(206,144,11,40,Z,O,2),fichier(291,101,B),q(342,178,'fichier partagé',B,13),tiret(233,187,292,164,L),q(149,198,'protocole commun',S,13)),[129,131,98,60]),
 f('ecriture-append-position',fs,'Choisir la fin pour chaque écriture en ajout','ouverture O APPEND pour chaque écriture|position de fin atomique en mode append local',
  'Sur un système de fichiers local convenable, O_APPEND combine le choix de la fin et chaque write. Deux writes successifs ne deviennent pas pour autant un enregistrement indivisible ; la garantie concerne chaque appel write.',
  'L’ajout se replace à la fin au moment du write.',j(
   r(45,85,263,25,Z,B,3),r(45,146,263,25,Z,B,3),r(307,146,41,25,Z,P,2),r(349,146,41,25,Z,M,2),
   p('M309 71v50m41 14v51',O,1.6),q(264,76,'ancienne fin',O,13),q(321,195,'fin lue au nouvel ajout',O,13),
   a(301,119,351,119,M),d(348,160,4,O)),[300,107,97,79]),
 f('lecture-page-cache',mem,'Relire un fichier peut ne pas atteindre le disque','cache de pages lors d’une relecture Linux|différence lecture mise en cache et entrée sortie disque',
  'Quand les pages voulues sont encore en mémoire dans le cache de pages, une deuxième lecture peut les réutiliser. Le succès ne signifie pas que le fichier forme un second objet indépendant en mémoire.',
  'Une demande logique de lecture n’est pas une lecture du disque à chaque fois.',j(
   bloc(45,107,103,34,'lecteur',B),r(193,86,91,83,Z,L,3),grille(200,94,2,3,38,23),r(201,117,37,22,Z,M,1),
   a(150,110,192,110,B),a(192,137,151,137,M),tiret(287,126,324,126,L),rond(352,126,'SSD',L,20),q(239,80,'en RAM',M,13),q(239,196,'cache de pages',M,15)),[144,91,145,84]),
 f('page-sale-ecriture-retardee',mem,'Une page modifiée attend sa réécriture','page sale et writeback Linux|écriture différée de pages modifiées sur le disque',
  'Une écriture ordinaire peut modifier une page en mémoire et la rendre sale avant que les données n’atteignent le stockage. Le writeback écrit ensuite les pages ; le succès immédiat de write n’est pas à lui seul la preuve de persistance.',
  'La page sale signale des données à réécrire.',j(
   r(48,83,126,81,Z,O,4),p('M67 109h88m-88 22h53',O,2.6),d(150,139,7,O),q(112,189,'sale',O,15),
   a(182,126,295,126,M),q(240,104,'writeback',M,15),p('M305 95q35-20 70 0v63q-35 19-70 0zm0 0q35 20 70 0',B,1.9,Z),q(341,198,'stockage',B,14)),[176,92,203,81]),
 f('defaut-page-majeur-mineur',mem,'Un défaut de page ne signifie pas toujours lire un disque','défaut de page mineur ou majeur sous Linux|défaut de page et chargement depuis le stockage',
  'Une page absente de la table du processus peut déjà être en RAM : un défaut mineur suffit. Si elle doit être amenée par une entrée-sortie, on peut avoir un défaut majeur.',
  'Deux défauts ; seule la branche majeure attend ici les données.',j(
   bloc(36,104,101,45,'accès',B),a(138,126,183,126,B),d(185,126,5,O),p('M189 122l58-35h39m-97 44 58 39h39',L,1.8),
   bloc(290,68,91,37,'RAM',M),bloc(285,152,99,40,'disque',O),q(243,73,'mineur',M,13),q(237,189,'majeur',O,13)),[175,65,214,132]),
 f('fork-copie-ecriture-memoire',mem,'Une première écriture sépare une page héritée','copie sur écriture mémoire après fork|page privée copiée lors d’une écriture enfant',
  'Après fork, le parent et l’enfant peuvent partager des pages physiques privées non modifiées. Une écriture enfant sur une telle page déclenche ici une copie, pour que les modifications de l’enfant ne changent pas la page du parent.',
  'Copier la page touchée, pas toute la mémoire.',j(
   bloc(42,85,97,33,'parent',B),bloc(41,157,97,33,'enfant',M),p('M140 102h66l82 8m-147 57h47l102-57',L,1.5),
   r(295,87,82,39,Z,B,3),p('M305 99h57m-57 15h38',B,2),r(295,160,83,39,Z,M,3),p('M307 174h57m-57 13h26',M,2.3),
   a(147,181,287,181,M),q(222,198,'write',O,13),croix(215,151,R)),[141,145,249,57]),
 f('mmap-fichier-zone',mem,'Accéder à un fichier par une plage d’adresses','projection de fichier avec mmap|mappage mémoire d’une plage d’octets de fichier',
  'Un mappage donne une plage d’adresses correspondant à une partie d’un fichier. Les pages peuvent être peuplées au fil des accès. Le partage ou la copie lors de l’écriture dépend des options de mappage.',
  'Une plage virtuelle correspond à une portion du fichier.',j(
   r(47,89,317,32,Z,B,2),r(135,90,119,30,Z,M,2),r(93,157,266,31,Z,L,2),r(165,157,119,31,Z,M,2),
   ln(135,121,165,157,M,1.6),ln(254,121,284,157,M,1.6),q(206,78,'adresses du processus',B,14),q(222,201,'octets du fichier',S,13)),[129,86,165,108]),
 f('pss-rss-pages-partagees',mem,'Répartir une page partagée dans un bilan mémoire','différence RSS et PSS dans la mesure mémoire|compter proportionnellement les pages partagées de processus',
  'Si une page physique est résidente dans deux processus, chacun la compte entièrement dans sa RSS. Chacun n’en compte qu’une moitié dans sa PSS. Additionner les RSS peut compter cette page deux fois.',
  'La PSS répartit la page entre ses utilisateurs.',j(
   bloc(44,84,93,32,'A',B),bloc(46,158,91,32,'B',P),p('M138 101h61l48 39m-109 34h61l48-34',L,1.65),
   r(252,108,113,61,Z,M,2),ln(252,138,365,138,M,1.5),q(308,130,'½ pour A',B),q(308,157,'½ pour B',P),q(243,197,'une page physique',M,14)),[244,102,132,73]),
 f('affinite-coeurs',mem,'Limiter les cœurs admissibles sans réserver du CPU','masque d’affinité CPU d’un processus|cœurs admissibles via affinité processeur Linux',
  'Restreindre l’affinité à deux cœurs laisse l’ordonnanceur choisir entre eux. Le processus n’obtient pas automatiquement tout leur temps et d’autres processus peuvent y être planifiés.',
  'L’affinité restreint le placement, pas les concurrents.',j(
   rond(81,128,'P',B,18),p('M100 128h52v-42h73m-73 42v38h73',L,1.6),a(210,86,240,86,M),a(210,166,240,166,M),
   bloc(246,68,52,37,'0',M),bloc(329,68,52,37,'1',L),bloc(247,146,52,40,'2',M),bloc(327,146,52,40,'3',L),
   q(312,132,'cœurs logiques',S,13)),[215,62,94,129]),
 f('nice-priorite-relative',mem,'Une valeur nice répartit le temps sous concurrence','priorité relative nice sous Linux|valeur nice et partage du temps CPU',
  'Pour des tâches ordinaires en concurrence sur un cœur, une valeur nice plus élevée favorise moins cette tâche dans le partage. Cela ne fixe ni un pourcentage absolu ni un quota.',
  'Le poids se compare aux autres tâches admissibles.',j(
   q(74,91,'nice 0',M,15),q(83,177,'nice 10',B,15),p('M149 121l197 38',L,2.6),pl([[239,137],[215,179],[270,179]],O,1.5,Z),
   r(152,93,49,38,Z,B,3),r(288,103,65,55,Z,M,3),d(241,140,4,O),q(319,199,'poids plus fort',M,13)),[143,86,217,98]),
 f('pression-psi-attente',srv,'La pression mesure des retards dus à une ressource','mesure PSI de pression Linux|temps avec tâche en attente de ressource dans PSI',
  'La métrique some de PSI compte le temps pendant lequel au moins une tâche est retardée par la ressource considérée. Deux tâches bloquées à la même seconde ne font pas deux secondes dans cette mesure.',
  'Les plages qui se recouvrent ne sont comptées qu’une fois.',j(
   ln(105,98,374,98,L,1.2),ln(105,136,374,136,L,1.2),ln(105,177,374,177,L,1.2),
   r(132,92,133,13,Z,B,1),r(207,130,120,13,Z,O,1),r(132,169,195,16,Z,M,1),
   tiret(132,104,132,168,L),tiret(327,143,327,169,L),q(69,103,'A',B),q(69,141,'B',O),q(67,182,'some',M),q(230,201,'union des plages',M,13)),[125,158,208,41]),
 f('systemctl-start-enable',srv,'Démarrer maintenant ou prévoir le prochain démarrage','différence entre systemctl start et enable|activation d’une unité systemd au démarrage et lancement immédiat',
  'start demande de lancer l’unité maintenant. enable installe les liens d’activation prévus par l’unité, par exemple pour un prochain démarrage ; sans option now, il ne la lance pas à lui seul.',
  'Deux actions différentes : service courant et démarrage futur.',j(
   a(72,141,366,141,L),d(119,141,5,M),d(292,141,5,O),tiret(119,91,119,136,M),tiret(292,91,292,136,O),
   bloc(75,68,86,32,'start',M),bloc(246,68,91,32,'enable',O),q(119,184,'maintenant',M,14),q(292,184,'prochain boot',O,14),
   p('M155 127h96m-96 29h96',L,1.2)),[239,62,108,130]),
 f('systemd-apres-dependance',srv,'Séparer l’ordre et le besoin entre deux unités','distinction After et Requires dans systemd|ordre de démarrage séparé des dépendances systemd',
  'After impose un ordre si les deux unités démarrent, mais ne demande pas à lui seul de démarrer l’autre. Requires relie les activations ; seul, il ne précise pas laquelle démarre en premier.',
  'Demander une unité et ordonner son départ sont deux règles.',j(
   bloc(44,88,68,33,'A',B),bloc(309,88,68,32,'B',P),a(115,104,303,104,M),q(207,85,'ordre (After)',M,15),
   bloc(44,156,68,33,'A',B),bloc(309,156,68,33,'B',P),p('M113 174h191',O,2.5),d(146,174,4,O),d(274,174,4,O),q(210,155,'besoin (Requires)',O,14)),[108,74,203,109]),
 f('systemd-drop-in-reglage',srv,'Ajouter un réglage d’unité sans modifier le fichier livré','surcharge par drop in systemd|répertoire de réglages complémentaires d’une unité systemd',
  'Un fragment local peut compléter ou remplacer certains réglages de l’unité selon la directive, après relecture par systemd. Le fichier livré reste intact ; un réglage de type liste peut nécessiter une remise à zéro avant redéfinition.',
  'Le fragment local est stocké à côté, pas dans le fichier livré.',j(
   fichier(53,78,B),fichier(53,148,O),q(140,107,'d’origine',B,14),q(143,177,'local',O,14),p('M188 102h45l40 29m-85 38h45l40-38',L,1.8),
   d(274,131,5,O),r(301,92,71,80,Z,M,4),p('M312 111h45m-45 19h45m-45 20h28',M,2),q(335,196,'effectif',M,14)),[183,92,196,85]),
 f('horloge-monotone-durees',srv,'Chronométrer sans subir un changement d’heure murale','horloge monotone et horloge murale sous Linux|mesurer une durée malgré une correction de l’heure',
  'Un changement manuel peut faire reculer l’heure civile. Pour mesurer un délai entre deux événements, utiliser une horloge monotone adaptée donne une différence non affectée par ce saut de l’heure murale.',
  'Une horloge pour les dates, une autre pour les intervalles.',j(
   p('M141 92l77-20v38l132-35m-209 90 209-37',L,1.4),p('M141 92l77-20v38l131-35',O,2.4),ln(141,168,350,131,M,2.4),
   q(84,104,'murale',O,14),q(81,169,'monotone',M,14),tiret(201,92,201,183,L),tiret(310,100,310,183,L),bande(201,310,185,M),q(252,202,'durée',M,13)),[192,129,126,61]),
 f('socket-unix-chemin',mem,'Échanger localement par un point de rendez-vous nommé','socket de domaine Unix avec chemin local|connexion locale à un socket Unix nommé',
  'Un processus peut se connecter à un socket Unix associé à un chemin local. Il communique avec l’autre processus sans paquet IP. Le nom n’est pas un fichier ordinaire dont on lit le contenu du dialogue.',
  'Le chemin nomme un point de rendez-vous.',j(
   bloc(42,119,88,38,'client',B),bloc(290,119,88,38,'service',M),a(134,126,183,126,B),a(287,148,236,148,M),
   d(211,137,24,Z,O),p('M197 137h27m-15-9 8 9-8 9',O,1.8),k(125,79,'/run/notes.sock',B,16),tiret(209,86,209,111,L),q(210,195,'pas de paquet IP',S,14)),[179,102,65,66]),
 f('ecriture-reflink-fichier',fs,'Cloner logiquement un fichier en partageant ses étendues','clonage de fichier reflink et copie sur écriture|différence reflink et lien physique Unix',
  'Sur un système de fichiers qui prend en charge reflink, le clone a son propre inode mais partage d’abord certaines étendues. Écrire dans l’un peut détacher les blocs touchés, sans modifier l’autre fichier. Deux liens physiques garderaient le même inode.',
  'Deux inodes ; seules les étendues non modifiées restent partagées.',j(
   rond(83,92,'I₁',B,15),rond(84,171,'I₂',P,15),p('M100 93h68l61 36m-128 41h67l61-41',L,1.7),
   bloc(235,111,75,33,'bloc A',B),bloc(316,111,77,33,'bloc B',M),p('M107 180h97l34 17h113v-49',M,1.7),
   q(260,84,'non touché',B,14),q(354,85,'copié',M,14)),[200,104,196,98]),
];
