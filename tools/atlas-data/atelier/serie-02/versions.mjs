import { composer, joindre, mot as q, accolade, cylindre } from './composer.mjs';
import { a, p, d, ln, r, k, fichier, dossier, signe, croix, B, M, O, P, R, L, Z, S } from '../dessin.mjs';
const f=composer('git','Tech','Git',O);
const h='Historique', w='État de travail et index', o='Objets et transport', ref='Références et synchronisation';
const n=(x,y,s,col=B)=>d(x,y,13,Z,col)+q(x,y+5,s,col,14);
const l=(x,y,X,Y,col=L,wd=1.6)=>ln(x,y,X,Y,col,wd);
export default [
  f('bisect-plage',h,'Réduire une plage de révisions avec bisect','recherche dichotomique dans Git bisect|réduction de plage par Git bisect',
    'Avec un historique linéaire et un test reproductible qui reste en échec après le changement, on teste une révision intermédiaire. Si elle échoue, l’intervalle où se trouve la première révision fautive se referme sur elle.',
    'Le test classe la révision ; Git réduit la plage.', joindre(
      l(42,100,378,100,B),[42,98,154,210,266,322,378].map((x,i)=>n(x,100,'ABCDEFG'[i],i===0?M:i>2?O:B)),
      accolade(42,378,136,L),accolade(42,210,171,M),a(210,111,210,159,O),q(303,159,'hors de la plage',S),q(119,194,'début → échec',M)),
    [25,80,204,117], [42,100,210,100,210,169]),
  f('merge-base',h,'Trouver un ancêtre commun pour comparer les branches','commande Git merge base|ancêtre commun de fusion Git',
    'Git cherche de meilleurs ancêtres communs. Dans cette histoire simple, B est accessible depuis les deux pointes, et C ou D ne le sont pas. B est la base de fusion de cet exemple.',
    'L’ancêtre commun le plus récent ici est B.', joindre(
      l(44,128,121,128),p('M121 128h40l58-37h127m-185 37 58 44h127',B,2),n(44,128,'A'),n(121,128,'B',M),
      n(220,91,'C'),n(346,91,'E',O),n(220,172,'D'),n(346,172,'F',P),
      p('M105 150v9h33v-9',M,1.55),q(116,183,'base',M,16)), [101,73,264,117], [346,91,219,91,161,128,121,128]),
  f('first-parent',h,'Suivre seulement le premier parent à la fusion','historique Git premier parent|commande Git log first parent',
    'Lorsqu’un commit a plusieurs parents, la vue first-parent poursuit le parcours via le premier. On suit ainsi la suite de la branche d’intégration sans énumérer dans cette vue tous les commits entrés par le second parent.',
    'Le graphe reste intact ; seul le parcours est filtré.', joindre(
      a(366,92,45,92,M),p('M117 103l38 64h113l48-64',L,2),n(57,92,'A'),n(117,92,'B'),n(208,92,'C',M),n(317,92,'M',O),
      n(160,168,'D',B),n(253,168,'E',B),q(216,129,'premier parent',M,15),q(218,195,'branche intégrée',S)),
    [36,72,344,45], [317,92,208,92,117,92,57,92]),
  f('fusion-ff-only',h,'Avancer une référence seulement si l’histoire le permet','fusion en avance rapide seulement|option ff only de fusion Git',
    'Une avance rapide est possible si la pointe à mettre à jour est un ancêtre de la pointe cible. Avec une règle ff-only, la divergence du second dessin provoque un refus plutôt qu’un nouveau commit de fusion.',
    'Avancer dans le graphe, ou refuser si les chemins divergent.', joindre(
      ln(40,94,244,94,M,2.3),n(43,94,'A'),n(132,94,'B',O),n(239,94,'C',M),a(139,74,229,74,M),signe(339,98),
      p('M44 161h91l77-17m-77 17 77 24',B,2),n(45,161,'A'),n(134,161,'B'),n(239,143,'D',O),n(239,185,'C',B),
      l(213,144,239,143,B),l(212,185,239,185,B),croix(339,164,R),q(302,180,'refus',R)), [28,123,335,78]),
  f('fusion-squash',h,'Intégrer l’effet cumulé sans deuxième parent','fusion squash de Git|intégration condensée avec Git squash merge',
    'Une fusion squash prépare l’effet des changements à valider dans un nouveau commit ordinaire. Ce commit ne conserve pas le lien de second parent vers la suite des commits d’origine, même lorsque le contenu final correspond.',
    'Un nouvel instantané, pas un second parent.', joindre(
      p('M48 175h325m-273 0 33-74h137',B,2),n(51,175,'A'),n(102,175,'B'),n(151,101,'C'),n(211,101,'D'),n(269,101,'E'),n(360,175,'S',M),
      p('M289 104l65 54m-61-42 34 29',O,1.25),q(334,87,'effet cumulé',O),q(260,197,'un seul parent',M)), [126,81,254,117]),
  f('rerere-resolution',h,'Réutiliser une résolution de conflit déjà vue','réutilisation de résolution par Git rerere|mémoire des résolutions de conflit Git',
    'Rerere mémorise une forme de conflit et la résolution enregistrée. Si un conflit correspondant revient, Git peut réappliquer la résolution. Il reste utile de vérifier le résultat avant de l’accepter.',
    'Réutiliser n’est pas dispenser de relire.', joindre(
      p('M38 99h34l31 22-30 23H38m-1 0 69 0m-69-45h68',R,1.75),q(74,86,'conflit',R),
      a(111,123,160,123,B),cylindre(168,84,105,83,O),q(221,138,'résolution',O),a(275,126,305,126,M),
      r(311,102,75,55,Z,M,4),signe(347,129,M),p('M347 160v23H75v-30m-5 7 5-7 5 7',L,1.55),q(209,198,'conflit similaire',S)),
    [97,77,294,90], [113,123,160,123,220,123,274,123,309,123,347,123]),
  f('reset-soft',w,'Déplacer HEAD en gardant l’index préparé','déplacement de HEAD par Git reset soft|commande Git reset en mode soft',
    'Dans une branche locale, reset soft déplace la référence vers le commit désigné. L’index et les fichiers de travail restent inchangés. Dans cet exemple, le contenu de B reste donc prêt par rapport au nouveau HEAD sur A.',
    'Une référence déplacée ; deux états préservés.', joindre(
      n(54,112,'A',M),n(135,112,'B',B),l(68,112,121,112,B),a(135,82,55,82,O),q(95,71,'HEAD',O,14),
      r(210,79,175,50,Z,L,4),r(226,149,159,39,Z,L,3),q(293,110,'index : B',B,15),q(308,174,'fichiers : B',B,15),
      p('M187 91v87m-8-47h16',L,1.6)), [35,66,120,66], [135,82,55,82,54,111]),
  f('restore-cible',w,'Restaurer un fichier à partir de l’index','restauration du fichier depuis l’index Git|commande Git restore de l’arbre de travail',
    'Sans option visant l’index, cette commande prend la version préparée du fichier et la copie dans l’arbre de travail. Elle remplace alors d’éventuelles modifications locales de ce fichier non préparées ; l’index ne change pas.',
    'Source : version préparée. Destination : fichier de travail.', joindre(
      r(38,94,110,72,Z,L,4),q(93,119,'HEAD',S,14),q(93,147,'v1',B,17),r(174,86,82,87,Z,B,4),q(215,113,'index',B,14),
      q(215,141,'v2',M,17),a(261,121,321,121,M),r(326,84,61,93,Z,M,5),q(355,106,'travail',M),q(355,135,'v2',M,17),
      q(355,162,'v3',R,15),l(342,157,367,157,R,2),q(201,195,'copier v2',S)), [168,76,224,108], [215,130,255,121,322,121,355,121]),
  f('sparse-checkout',w,'Peupler seulement une partie de l’arbre de travail','arbre de travail partiel avec Git sparse checkout|sélection de chemins par Git sparse checkout',
    'Sparse-checkout contrôle les chemins présents dans l’arbre de travail. Ici on affiche le dossier choisi dans une vue simplifiée : les autres chemins restent dans l’historique et l’opération n’est pas un effacement du dépôt.',
    'Un sous-ensemble des chemins devient visible localement.', joindre(dossier(161,66,B),p('M185 104v31H66v18m119-19h127v18m-127-19v18',L,1.75),
      dossier(42,156,L),dossier(160,156,M),dossier(286,156,L),p('M153 146h65v53h-65z',M,1.8),q(310,92,'sélecteur de chemins',M,13),
      a(310,107,217,148,M)), [147,122,77,79], [185,129,185,156,187,183]),
  f('attribut-texte',w,'Normaliser les fins de ligne à l’entrée de Git','normalisation des fins de ligne avec gitattributes|attribut text de Git pour les fins de ligne',
    'Quand l’attribut text s’applique pour un fichier, Git peut normaliser ses fins de ligne en LF dans l’index. Le contenu de travail peut utiliser CRLF selon la configuration de sortie. Le format de l’objet et celui du fichier peuvent donc différer.',
    'Normaliser à l’entrée, convertir à la sortie si configuré.', joindre(
      k(36,83,'ligne CR LF',B,16),k(262,83,'ligne LF',M,16),p('M36 105h145v26H36zM253 105h130v26H253z',L,1.6),
      r(101,106,39,24,'#3c3447',R,1),r(141,106,39,24,'#264856',M,1),r(343,106,39,24,'#264856',M,1),
      a(185,117,248,117,M),p('M122 133v44h65',R,1.6),q(249,181,'CR retiré à l’entrée',O,15)), [91,99,299,86], [160,117,248,117,362,117]),
  f('tree-blobs',o,'Deux chemins désignent le même blob','objet blob Git et arbre|réutilisation d’un blob entre deux chemins Git',
    'Un blob stocke le contenu, pas son chemin. Deux entrées d’arbre distinctes qui contiennent les mêmes octets peuvent référencer le même identifiant de blob, même avec des noms différents.',
    'Le nom est dans l’arbre ; les octets sont dans le blob.', joindre(
      r(34,73,163,115,Z,B,7),q(115,97,'arbre',B,16),p('M46 104h138m-138 36h138',L,1.4),k(50,130,'a.txt',B),k(51,170,'b.txt',B),
      p('M147 122h75l47 21m-122 22h75l47-22',M,1.65),fichier(278,124,M),q(349,149,'blob X',M,15),d(272,143,4,O)),
    [144,109,184,70], [148,122,222,122,269,143,290,143]),
  f('clonage-partiel',o,'Remettre à plus tard le téléchargement de certains objets','clonage partiel Git par filtre de blobs|clone partiel Git avec objets attendus',
    'Un clone partiel avec filtre de blobs peut recevoir des commits et des arbres sans tous les contenus de fichiers au départ. En ouvrant une révision qui les exige, Git peut demander les objets absents à un serveur configuré pour cela.',
    'L’objet absent peut être demandé ensuite.', joindre(
      r(36,76,142,121,'#1c3247',B,6),q(106,99,'local',B,16),p('M56 119h91m-91 20h91',M,2),p('M57 159h90m-90 18h44',L,1.5),
      r(302,88,78,83,Z,M,5),q(341,108,'distant',M),fichier(324,115,O),a(179,113,295,113,B),a(297,152,178,171,O),q(228,194,'objet demandé',O)),
    [169,128,201,59], [335,142,295,153,181,171]),
  f('lfs-pointeur',o,'Un pointeur Git LFS à la place du gros contenu','pointeur de fichier Git LFS|séparation du contenu par Git LFS',
    'Git enregistre un petit pointeur qui indique l’objet et sa taille. Le gros contenu est géré séparément par LFS ; un pointeur seul n’est pas le fichier multimédia.',
    'Ne pas confondre la référence et le contenu référencé.', joindre(
      p('M44 101h111v63H44zM57 117h78m-78 14h40m-40 14h64',B,1.65,Z),q(101,83,'pointeur',B,15),
      p('M155 130h45v22h64',M,2),a(245,152,272,152,M),r(279,76,105,117,Z,O,6),p('M296 177v-47l25 14 31-31 19 18v46z',O,1.8),d(322,108,6,O),q(331,200,'grand objet',O)),
    [147,110,146,62], [155,130,200,130,200,152,279,152]),
  f('git-bundle',o,'Exporter des références et leurs objets dans un bundle','archive transportable Git bundle|bundle Git pour transfert hors ligne',
    'Un bundle contient des références et des objets Git. Un bundle complet de la branche requise peut servir de source d’un clone sans serveur réseau. Un bundle incrémental peut en revanche exiger des objets préalables.',
    'Transporter des références, pas un simple dossier copié.', joindre(
      n(53,129,'A'),n(105,129,'B'),n(155,129,'C',M),l(66,129,92,129,B),l(118,129,142,129,B),
      p('M166 115l59-29v86l-59-29',O,1.7),p('M227 86l50 15v75l-50-13zM277 101l74-20v77l-74 18z',M,1.8,Z),
      p('M290 116l45-12m-45 31 45-12m-45 30 31-8',M,1.55),q(285,197,'fichier bundle',M,15)), [151,75,209,108]),
  f('git-pack-delta',o,'Compacter des objets Git par différences','compression delta dans un packfile Git|objet de base et delta de pack Git',
    'Un pack peut stocker un objet comme instructions de différence par rapport à une base. Le résultat reconstruit reste l’objet complet ; le delta est une représentation de stockage et n’est pas une commande de fusion.',
    'Base + instructions donnent le contenu reconstitué.', joindre(
      r(38,86,127,46,Z,B,3),p('M48 99h99m-99 10h99m-99 10h99',B,1.7),r(85,155,80,28,Z,O,3),q(125,174,'delta',O),
      p('M165 107h35l37 30m-72 33h34l38-33',M,1.8),d(237,137,4,M),a(245,137,277,137,M),
      r(283,91,102,94,Z,M,4),p('M293 110h79m-79 19h79m-79 19h79m-79 19h79',M,2),q(102,74,'base',B)),
    [159,92,230,93], [166,169,199,169,237,137,278,137,328,137]),
  f('suivi-amont',ref,'Comparer une branche locale à sa référence de suivi','écart avec la branche amont Git|branches ahead et behind dans Git',
    'La configuration d’amont associe une branche locale à une référence utilisée pour les comparaisons. Ici deux commits ne sont accessibles que localement et un seul depuis la référence de suivi. Cette dernière reflète le dernier relevé local.',
    'Deux en avance et un en retard peuvent coexister.', joindre(
      p('M55 141h61l56-47h201m-256 47 69 37h161',B,2),n(57,141,'A'),n(123,136,'B'),n(194,94,'C',M),n(313,94,'D',M),n(306,178,'E',O),
      q(237,75,'2 locaux',M,15),q(211,195,'1 de suivi',O,15),p('M348 97v80',L,1.5)), [116,65,250,133]),
  f('rename-similarite',h,'Un renommage reconnu pendant la comparaison','détection de renommage par Git diff|similarité de renommage dans Git',
    'Git peut associer un chemin supprimé et un chemin ajouté en comparant leurs contenus. Le résultat de détection de renommage dépend des réglages et de la similarité ; ce n’est pas un identifiant de fichier stocké à part.',
    'Le renommage détecté est une lecture du diff.', joindre(
      fichier(46,81,B),fichier(330,141,M),k(37,151,'note.txt',B,14),k(281,97,'carnet.txt',M,14),
      p('M85 100h84v29h72m-1 0v35h88',O,2),a(291,164,326,164,O),q(209,114,'contenu comparable',O),q(190,183,'ancien → nouveau',S,14)),
    [85,87,245,89], [86,100,168,100,168,129,240,129,240,164,328,164]),
];
