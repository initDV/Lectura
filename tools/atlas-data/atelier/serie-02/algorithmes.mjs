import { composer, joindre, mot as q, cellule as c } from './composer.mjs';
import { a, d, ln, p, r, k, croix, signe, M, O, B, P, R, L, Z, S } from '../dessin.mjs';
const f=composer('prog','Tech','Programmation',M);
const alg='Algorithmes et états', ds='Structures de données', lng='Mécanismes de langage', design='Conception et tests';
const line=(x,y,X,Y,col=L,w=1.6)=>ln(x,y,X,Y,col,w);
const jeton=(x,y,s,c=B)=>d(x,y,13,Z,c)+q(x,y+5,s,c,14);
const rail=(x,y,labels,couleurs,w=56)=>joindre(labels.map((s,i)=>c(x+i*w,y,w-5,29,s,couleurs[i]??B,13)));
const selection=(x,y,w,h)=>p(`M${x+10} ${y}h-10v10m${w-10}-10h10v10m0 ${h-20}v10h-10m${-w+10} 0h-10v-10`,O,1.75);
export default [
  f('tri-stable',alg,'Un tri stable garde l’ordre des clés à égalité','stabilité d’un algorithme de tri|tri stable et ordre à égalité',
    'Lorsqu’on trie les entrées par leur nombre, deux entrées de clé 2 peuvent changer de place par rapport aux autres. Un tri stable laisse toutefois 2a avant 2b dans l’ordre relatif.',
    'À clé égale, conserver l’ordre de départ.', joindre(
      rail(55,83,['2a','3','1','2b'],[M,B,O,M],65),rail(55,157,['1','2a','2b','3'],[O,M,M,B],65),
      p('M85 114l65 41m129-41-63 41',M,1.9),p('M214 114l-129 41m65-41 130 41',L,1.4),q(343,128,'2a avant 2b',M,15)),
    [48,80,263,112], [85,101,85,113,150,157,150,171]),
  f('tri-insertion',alg,'Agrandir un préfixe trié par insertion','tri par insertion du préfixe|insertion dans une partie triée',
    'Au tour illustré, 2, 5 et 7 sont déjà rangés. On décale 7 et 5 d’une case et on place 4 dans le trou. La zone ordonnée gagne une case.',
    'Déplacer les grandes valeurs plutôt que retrier tout le tableau.', joindre(
      rail(42,88,['2','5','7','4','1'],[M,M,M,O,B],67),p('M68 77h158',M,1.6),q(147,69,'préfixe trié',M),
      rail(42,162,['2','4','5','7','1'],[M,O,M,M,B],67),p('M270 120v12H134v24m129-22-7 7 7-7',O,1.8),
      a(137,121,200,160,B),a(203,144,265,160,B)), [105,84,190,111], [268,102,268,132,134,132,134,174]),
  f('fusion-tri',alg,'Fusionner deux listes déjà triées','fusion de listes triées|étape de fusion du tri par fusion',
    'On compare les têtes de deux listes ordonnées et on retire la plus petite. Répéter cette décision suffit à produire une liste triée ; le dessin suit les prochains choix pour les têtes 2 et 4.',
    'On n’a besoin que des deux têtes à chaque choix.', joindre(
      rail(47,75,['2','5','8'],[O,B,B],49),rail(47,146,['4','6'],[O,B],49),
      p('M69 105v16h151m-151 23v-23',O,1.75),p('M243 102l27 20-27 20-27-20z',M,2,Z),q(244,127,'<',M,15),
      a(275,125,317,125,M),rail(324,110,['2'],[M],45),q(346,172,'d’abord',M,15)), [53,101,319,47], [69,105,69,121,243,121,321,124,345,124]),
  f('union-find-compression',ds,'Raccourcir les parents après une recherche','compression de chemin union find|raccourci de parent dans union find',
    'Une recherche de représentant remonte les parents jusqu’à la racine. La compression réoriente les parents rencontrés vers cette racine. Les éléments du groupe ne changent pas.',
    'Même représentant, prochains trajets plus courts.', joindre(
      p('M44 159l60-31 61-41m-121 72Q79 70 165 87',L,1.7),jeton(44,159,'x'),jeton(105,127,'y'),jeton(165,88,'r',M),
      a(180,145,231,145,O),p('M265 159l57-69 57 69',M,2),jeton(264,159,'x'),jeton(379,159,'y'),jeton(322,90,'r',M),
      q(102,195,'avant',S),q(327,195,'parents directs',M,15)), [241,72,156,108], [265,159,322,90,379,159]),
  f('trie-prefixes',ds,'Les préfixes communs partagent le début de l’arbre','arbre trie de préfixes|arbre de recherche par lettres trie',
    'Un trie porte les symboles le long de chemins. Avec les mots CAR, CARTE et CAS, le préfixe CA est commun. Un marqueur de fin après R permet que CAR existe en plus de CARTE.',
    'Une fin de mot peut se trouver sur un nœud intérieur.', joindre(
      p('M41 130h120l47-43h132m-179 43 47 48',B,1.7),jeton(46,130,'∅'),jeton(102,130,'C'),jeton(159,130,'A'),
      jeton(212,87,'R',M),jeton(273,87,'T'),jeton(341,87,'E',M),jeton(214,180,'S',M),
      [212,341].map(x=>d(x+12,77,3.5,O)),d(228,170,3.5,O),q(308,173,'● fin de mot',O,14)), [37,69,326,90], [46,130,102,130,159,130,212,87,273,87,341,87]),
  f('arbre-segments',ds,'Lire une somme en combinant des intervalles','arbre de segments pour somme de plage|somme de plage dans un segment tree',
    'Chaque nœud résume un intervalle, décomposé en deux sous-intervalles. Pour la plage des indices 1 à 3, on combine l’indice 1 et le bloc des indices 2 à 3 sans recompter leurs feuilles.',
    'Décomposer en blocs disjoints avant d’additionner.', joindre(
      p('M150 80l-56 43-35 48m35-48 37 48m19-91 58 43-32 48m32-48 37 48',L,1.7),
      [[150,80,'11'],[93,123,'5'],[208,123,'6',M],[60,171,'2'],[130,171,'3',O],[177,171,'1'],[245,171,'5']].map(v=>jeton(...v)),
      q(330,109,'indices 1…3',B,15),q(329,148,'3 + 6 = 9',M,17),p('M120 196h140',O,2)), [112,109,135,81]),
  f('cache-lru',ds,'Évincer l’entrée utilisée le moins récemment','cache LRU à éviction par récence|éviction least recently used',
    'Dans ce cache de trois places, après des accès les plus récents à C puis B, A est l’entrée la moins récemment consultée. L’arrivée de D évince A plutôt qu’un élément choisi par son nom ou sa taille.',
    'La récence se met à jour à chaque accès.', joindre(
      p('M56 105h292m-264-11v28m112-28v28m112-28v28',B,1.7),jeton(85,105,'A',O),jeton(196,105,'C',B),jeton(308,105,'B',M),
      q(105,81,'ancien',S),q(310,81,'récent',S),a(85,122,85,160,O),croix(84,173,R),
      jeton(370,166,'D',M),p('M370 151v-25h-34m7-4-7 4 7 4',M,1.9),q(191,184,'A quitte la file',O)), [62,87,263,110]),
  f('liste-chainee-insertion',ds,'Insérer un maillon en modifiant deux liens','insertion dans une liste simplement chaînée|insertion d’un maillon par deux pointeurs',
    'Pour insérer X entre A et B, X pointe sur l’ancien successeur B, puis le lien de A est redirigé vers X. Les adresses des autres maillons ne changent pas.',
    'Garder l’ancien successeur avant de changer le lien.', joindre(
      jeton(63,98,'A',B),jeton(299,98,'B',M),jeton(177,169,'X',O),a(81,98,282,98,L),croix(176,98,R),
      a(79,111,165,156,O),a(191,157,282,113,M),q(242,150,'1',M,16),q(110,144,'2',O,16),q(269,187,'nouveaux liens',O)),
    [64,103,239,84], [63+12,110,177,169,299,110]),
  f('distance-edition',alg,'Calculer une distance d’édition dans un tableau','distance de Levenshtein par programmation dynamique|coût d’édition par insertion suppression ou substitution',
    'Chaque case compare les préfixes des deux mots. La dernière case vaut un pour CAR et BAR : remplacer la première lettre suffit. Chaque transition ajoute le coût de l’opération choisie.',
    'Comparer des préfixes pour construire le coût final.', dessinEdition('CAR','BAR'), [56,65,218,138]),
  f('kmp-repli',alg,'Reprendre une recherche de motif sans revenir dans le texte','repli de préfixe dans KMP|table des préfixes de Knuth Morris Pratt',
    'Après avoir reconnu ABA du motif ABAC, un caractère différent de C fait perdre ce préfixe entier. Le suffixe A confirme déjà le préfixe A, qu’on garde en remettant l’essai suivant à la deuxième lettre du motif.',
    'Garder un suffixe qui est aussi un préfixe.', joindre(
      rail(44,84,['A','B','A','B'],[B,B,M,O],57),q(338,105,'texte lu',B),
      rail(44,157,['A','B','A','C'],[M,B,B,R],57),q(340,178,'motif ABAC',B),
      p('M183 117v18h-113v19',M,2),a(69,145,69,155,M),croix(240,133,R),q(322,139,'B ≠ C',R,16)),
    [57,110,205,53], [182,113,182,135,69,135,69,158]),
  f('coin-dp',alg,'Choisir des pièces par sous-problèmes','rendu de monnaie avec programmation dynamique|contre exemple au rendu glouton de monnaie',
    'Pour rendre 6 avec des pièces 1, 3 et 4, prendre d’abord la plus grande donne 4+1+1. Le meilleur choix est 3+3. On compare les coûts des restes pour choisir le minimum.',
    'Le choix immédiat n’est pas toujours optimal.', joindre(
      jeton(79,122,'6',B),p('M93 122h36V95h64m-64 27v53h61',L,1.6),
      [203,252,300].map((x,i)=>jeton(x,95,['4','1','1'][i],O)),[206,253].map(x=>jeton(x,174,'3',M)),
      croix(356,95,R),signe(356,174,M),q(315,199,'2 pièces',M,14)), [121,134,260,66], [130,144,130,174,205,174,252,174]),
  f('algorithme-dijkstra',alg,'Fixer la plus petite distance provisoire','relaxation dans l’algorithme de Dijkstra|étape de Dijkstra à poids positifs',
    'Après traitement de A, le coût provisoire de B vaut 2 et celui de C vaut 7. Traiter B ensuite permet d’améliorer C à 2+1=3. Avec des poids non négatifs, le minimum provisoire extrait est définitif.',
    'La relaxation peut améliorer une distance déjà connue.', joindre(
      p('M63 146l89-59 86 59zm89-59 86 59',L,1.7),a(73,137,140,97,M),a(165,96,224,137,M),
      jeton(61,145,'A'),jeton(152,86,'B',M),jeton(238,145,'C',O),q(99,105,'2',M,15),q(196,106,'1',M,15),q(151,166,'7 directe',S),
      q(328,117,'7 → 3',M,18),q(329,149,'nouveau coût',S)), [127,70,129,91], [151,86,237,145]),
  f('expression-ast',lng,'La priorité des opérations devient un arbre','arbre syntaxique d’une expression|structure AST de la priorité des opérations',
    'La structure de 2 + 3 × 4 contient une addition dont l’opérande droit est une multiplication. L’arbre représente les groupes ; l’ordre des symboles seuls ne dessine pas la hiérarchie.',
    'Le sous-arbre produit 12 avant l’addition.', joindre(
      p('M148 79l-69 53m69-53 69 53m0 0-42 51m42-51 43 51',L,1.7),
      jeton(148,80,'+'),jeton(79,132,'2'),jeton(216,132,'×',M),jeton(175,181,'3',M),jeton(261,181,'4',M),
      q(336,100,'2 + 3 × 4',B,15),q(334,164,'2 + 12',M,16)), [153,109,124,91], [175,181,216,132,261,181]),
  f('copie-superficielle',lng,'Copier une liste sans recopier ses objets internes','copie superficielle de structure imbriquée|référence commune après shallow copy',
    'Deux listes externes distinctes peuvent encore désigner la même liste intérieure. Modifier un élément de la liste intérieure se voit des deux côtés ; remplacer une référence externe est une opération différente.',
    'Deux conteneurs, mais un objet interne partagé.', joindre(
      r(43,84,115,40,Z,B,4),r(43,157,115,40,Z,M,4),q(97,111,'liste A',B,16),q(97,183,'liste B',M,16),
      p('M160 105h45l60 36m-105 35h45l60-35',L,1.7),d(265,141,5,O),c(283,117,96,53,'[ objet ]',O,16),
      q(264,87,'même référence',O,14)), [156,98,229,83], [160,175,205,175,265,141,330,141]),
  f('python-defaut-mutable',lng,'Une valeur mutable par défaut reste partagée entre appels','argument mutable par défaut Python|évaluation de valeur par défaut à la définition Python',
    'L’argument par défaut est évalué à la définition de la fonction. Si l’objet créé est une liste et que les appels la modifient, les appels qui omettent cet argument retrouvent le même objet.',
    'Ne pas supposer une nouvelle liste à chaque appel.', joindre(
      k(34,85,'def noter(x, notes=[]):',B,16),p('M193 96v28h147m-184 0h-88v35',L,1.65),d(197,124,4,O),
      c(40,164,91,31,'appel 1',B),c(155,164,91,31,'appel 2',B),p('M196 128v32',L,1.65),
      c(297,111,94,38,'une liste',M,14),q(337,187,'objet unique',M)), [174,92,221,72]),
  f('python-gestionnaire-contexte',lng,'Exécuter la sortie d’un contexte même en cas d’exception','gestionnaire de contexte Python with|protocole enter exit d’un contexte Python',
    'Une fois le contexte entré avec succès, la méthode de sortie est exécutée quand on quitte le bloc, y compris si une exception survient dans le bloc. Elle peut libérer la ressource selon le contrat du gestionnaire.',
    'La sortie du bloc ne saute pas le nettoyage ici.', joindre(
      c(38,104,77,36,'entrée',B),a(118,121,143,121,B),r(148,84,124,99,Z,M,5),q(211,109,'bloc',M,16),p('M173 126h74m-74 17h74m-74 17h36',L,1.6),
      p('M272 104h21v24h25m-46 42h21v-42',O,2),c(320,108,74,40,'sortie',O,14),q(328,189,'y compris erreur',R)),
    [267,91,131,87], [273,169,294,169,294,128,320,128,357,128]),
  f('type-union-discriminee',lng,'Un champ discriminant guide la lecture de la variante','union discriminée en typage|tag de variante dans une union de types',
    'Le champ de type indique quelle forme de valeur est présente. Dans le cas cercle, la branche possède rayon ; dans le cas rectangle, elle possède largeur et hauteur. On distingue les variantes avant de lire leurs champs.',
    'Vérifier la variante avant ses données spécifiques.', joindre(
      c(35,113,92,45,'type',B,17),p('M128 134h41v-44h54m-54 44v46h54',L,1.8),d(169,134,4,B),
      d(248,91,18,Z,M),p('M249 91h17',M,1.6),q(334,94,'rayon',M,15),
      r(230,159,53,32,Z,O,3),q(342,176,'largeur × haut.',O,14)), [125,77,269,118], [128,134,169,134,169,91,248,91,265,91]),
  f('unicode-utf8',lng,'Différencier caractères et octets UTF-8','nombre d’octets UTF huit|longueur UTF8 en octets et en caractères',
    'En UTF-8, les points de code de A, é précomposé et € demandent respectivement un, deux et trois octets. Mesurer la taille du tableau d’octets ne revient pas à compter les points de code.',
    'Trois points de code ; six octets dans cet exemple.', joindre(
      q(63,91,'A',B,19),q(159,91,'é',M,19),q(301,91,'€',O,19),
      p('M63 99v51m96-51v23h-24v27m24-27h24v27m118-50v24h-47v26m47-26v26m0-26h47v26',L,1.5),
      [[40,'41',B],[112,'C3',M],[160,'A9',M],[230,'E2',O],[278,'82',O],[326,'AC',O]].map(([x,s,col])=>c(x,151,46,33,s,col,15))),
    [225,89,152,101], [301,99,301,123,254,123,254,153,301,153,349,153]),
  f('unicode-normalisation',lng,'Deux codages d’un même caractère accentué','normalisation canonique Unicode NFC|lettre et accent combinant en Unicode',
    'Un é précomposé et la suite e suivie de l’accent combinant sont canoniquement équivalents. Une normalisation NFC donne ici le même point de code, même si la donnée n’était pas identique octet pour octet.',
    'Même rendu possible avant normalisation ; octets différents.', joindre(
      c(35,88,133,38,'U+00E9',B,14),c(35,157,133,38,'U+0065 + 0301',O,13),p('M170 107h45l53 34m-98 35h45l53-35',L,1.7),
      d(269,141,4,M),a(276,141,312,141,M),q(342,148,'é',M,27),q(282,89,'NFC',M,16)), [163,99,207,81], [170,176,215,176,269,141,340,141]),
  f('horloge-tests',design,'Avancer une horloge injectée au lieu d’attendre','horloge simulée dans un test|test temporel déterministe avec une fausse horloge',
    'Le programme reçoit une horloge consultable. Le test contrôle cette source et peut faire passer son temps de 0 à 10 secondes en un appel, sans attendre dix secondes réelles.',
    'Contrôler l’entrée temps rend l’essai reproductible.', joindre(
      c(43,78,125,36,'horloge de test',B,14),a(171,96,288,96,M),c(292,78,91,39,'service',M,15),
      a(65,151,349,151,B),d(103,151,4,O),d(319,151,4,M),p('M104 143q100-73 209 0m-12-3 12 3-7-10',O,1.8),
      q(103,177,'0 s',O,16),q(319,177,'10 s',M,16)), [88,105,247,75], [103,151,165,118,214,112,260,118,319,151]),
  f('test-valeurs-bornes',design,'Tester une valeur de chaque côté d’une frontière','test aux valeurs limites|tests de part et d’autre d’une borne',
    'Si l’entrée est acceptée à partir de 18, les valeurs 17, 18 et 19 vérifient l’exclusion juste avant, l’inclusion de la frontière et celle du premier voisin après la frontière.',
    'La frontière est un cas distinct de l’intérieur.', joindre(
      a(48,132,376,132,B),p('M209 132h159',M,3),p('M208 73v103',O,1.9),q(208,71,'borne incluse',O),
      [[112,17,R],[208,18,M],[304,19,M]].map(([x,s,col])=>joindre(d(x,132,5,col),q(x,157,`${s}`,col,18))),
      croix(112,185,R),signe(208,185,M),signe(304,185,M)), [95,74,224,122]),
  f('contre-pression',design,'Ralentir le producteur quand la file se remplit','contre pression dans un flux de données|backpressure d’une file de traitement',
    'Lorsque le consommateur avance moins vite, la file finie se remplit. La contre-pression demande au producteur de ralentir ou d’attendre, au lieu de laisser grossir sans borne le nombre d’éléments en mémoire.',
    'La limite se propage vers la source du flux.', joindre(
      c(30,125,82,35,'producteur',B,13),c(308,125,84,35,'lecteur',M,14),r(142,119,134,49,Z,M,5),
      [161,189,217,246].map(x=>d(x,143,7,O)),a(113,144,139,144,B),a(280,143,303,143,M),
      p('M252 115V88H74v23m-4-8 4 8 5-8',O,2),q(169,75,'ralentir',O,15)), [62,82,211,76], [251,139,251,88,73,88,73,111]),
  f('mises-jour-perdues',design,'Deux lectures anciennes peuvent perdre une incrémentation','mise à jour perdue par entrelacement|course à deux incrémentations non atomiques',
    'Deux tâches lisent zéro, calculent chacune un, puis stockent chacune un. Le résultat vaut un alors que deux incréments devaient compter. Une opération atomique ou une coordination adaptée empêche cet entrelacement nuisible.',
    'Lire puis écrire séparément n’est pas un incrément atomique.', joindre(
      p('M55 104h324m-324 69h324',L,1.65),q(57,88,'T1',B,16),q(57,198,'T2',P,16),
      [[112,104,'lit 0',B],[168,173,'lit 0',P],[242,103,'écrit 1',B],[304,173,'écrit 1',P]].map(([x,y,s,c])=>joindre(d(x,y,4,c),q(x,y-12,s,c))),
      p('M113 110v57m129-59 62 58',O,1.6),q(349,139,'final : 1',R,15)), [99,91,220,87]),
];

function dessinEdition(a,b){
  const x=74,y=81,w=42,h=26;
  const T=Array.from({length:a.length+1},(_,i)=>[i]);T[0]=Array.from({length:b.length+1},(_,j)=>j);
  for(let i=1;i<=a.length;i++)for(let j=1;j<=b.length;j++){
    T[i][j]=Math.min(T[i-1][j]+1,T[i][j-1]+1,T[i-1][j-1]+(a[i-1]===b[j-1]?0:1));
  }
  return joindre(r(x,y,w*(b.length+1),h*(a.length+1),Z,B,3),
    [...b].map((v,j)=>q(x+(j+1.5)*w,y-9,v,B,14)), [...a].map((v,i)=>q(x-18,y+(i+1.68)*h,v,B,14)),
    T.map((v,i)=>joindre(line(x,y+i*h,x+b.length*w+w,y+i*h,L,1.1),v.map((z,j)=>q(x+(j+.5)*w,y+(i+.7)*h,`${z}`,i===j?M:S,14)))),
    T[0].map((_,j)=>line(x+j*w,y,x+j*w,y+h*(a.length+1),L,1.1)), selection(x+b.length*w+1,y+a.length*h+1,w-2,h-2),
    q(322,121,'CAR → BAR',B,16),q(323,163,'coût : 1',M,17));
}
