import { composer,j,q,c,k,p,r,d,a,ln,tiret,grille,bande,rond,croix,signe,M,B,O,S,Z,L,R,P } from './figures.mjs';
const f=composer('sql','Tech','Bases de données',M);
const val='Valeurs et types PostgreSQL', fen='Calculs sur groupes et fenêtres', idx='Plans et structures PostgreSQL', cons='Cohérence et durée de vie';
const t=(x,y,w,h,s,col=B)=>c(x,y,w,h,s,col,14);
const cells=(x,y,dx,vs,h=27)=>j(vs.map((v,i)=>c(x+i*dx,y,dx-3,h,String(v),B,14)));
export default [
 f('default-explicite-null',val,'Une valeur par défaut ne remplace pas un NULL fourni','valeur par défaut avec colonne omise en insertion SQL|default et NULL explicite dans une insertion PostgreSQL',
  'Avec défaut 8 et sans contrainte NOT NULL, omettre la colonne dans INSERT utilise 8. Fournir NULL signifie une valeur absente ; le défaut n’est pas appliqué à cette valeur explicite. Le mot DEFAULT peut le demander.',
  'Colonne omise ≠ colonne fournie avec NULL.',j(t(40,83,104,37,'omise',B),t(40,151,105,37,'NULL',O),a(148,102,209,102,M),a(148,170,293,170,O),t(218,83,71,37,'défaut',M),a(291,102,320,102,M),rond(351,102,'8',M,18),t(298,152,74,37,'NULL',O)),[207,77,168,47]),
 f('check-inconnu-et-not-null',cons,'CHECK et NOT NULL n’écartent pas les mêmes valeurs','contrainte check avec résultat inconnu SQL|check PostgreSQL avec valeur absente',
  'Pour CHECK (note > 0), une note NULL rend le test inconnu, pas faux. Cette contrainte seule laisse passer la ligne dans PostgreSQL. Une contrainte NOT NULL distincte interdit l’absence.',
  'CHECK rejette faux ; NOT NULL interdit l’absence.',j(
   k(48,83,'note > 0',B,16),p('M139 80h41v41h-123m123 0h176',L,1.55),rond(95,121,'vrai',M,21),rond(206,121,'faux',R,22),rond(335,121,'?',O,18),
   signe(95,161),croix(206,161),signe(335,161),q(336,193,'NULL accepté ici',O,13)),[306,96,68,77]),
 f('null-equal-distinct-from',val,'Comparer deux absences sans résultat inconnu','comparaison SQL is distinct from avec valeurs nulles|égalité totale avec la comparaison distinct from inversée',
  'En SQL, NULL = NULL ne donne pas vrai mais inconnu. IS NOT DISTINCT FROM considère deux NULL comme non distincts et renvoie vrai. Un seul NULL est distinct d’une valeur présente.',
  'La seconde comparaison rend toujours vrai ou faux.',j(k(40,94,'NULL = NULL',B,17),k(40,160,'NULL et NULL',B,17),a(169,90,256,90,L),a(173,156,259,156,M),
   t(265,73,114,35,'inconnu',O),t(264,139,114,35,'non distincts',M),q(265,200,'IS NOT DISTINCT FROM',M,13)),[248,130,138,52]),
 f('nulls-last-tri',val,'Choisir où trier les valeurs absentes','ordre SQL nulls last pour valeur absente|placement explicite de NULL dans order by',
  'ORDER BY valeur ASC NULLS LAST place les valeurs absentes à la fin. NULLS FIRST les place en tête. Cela ne donne pas un ordre déterminé entre lignes ex æquo sans autre clé.',
  'Placer les absences sans les convertir en zéro.',j(cells(41,84,66,[2,4,8,'NULL','NULL']),cells(41,154,66,['NULL','NULL',2,4,8]),p('M239 113v15H94v19m210-34v25H160v12',O,1.7),
   q(349,130,'LAST',S),q(348,200,'FIRST',O),bande(43,168,193,O)),[39,145,133,53]),
 f('decimal-division-entiers',val,'La division de deux entiers tronque dans PostgreSQL','division entière et division numérique PostgreSQL|conversion numeric avant division pour garder le quotient',
  'Dans PostgreSQL, 5/2 entre entiers donne 2 par troncature. Convertir l’un des opérandes en numeric avant la division permet 2,5. Convertir 2 après coup n’invente pas la moitié perdue.',
  'Convertir avant le calcul, pas après la perte.',j(p('M55 119h80v-36h94m-94 36v48h95',L,1.7),q(82,114,'5 / 2',B,20),
   t(236,69,134,37,'integer : 2',O),t(237,147,136,38,'numeric : 2,5',M),q(183,155,'cast',M,15),d(135,119,4,O)),[227,139,153,53]),
 f('postgres-timestamptz-zone',val,'Un instant garde sa position malgré un affichage différent','type timestamptz et zone d’affichage PostgreSQL|même instant affiché dans deux fuseaux SQL',
  'Une valeur timestamptz représente un instant, pas le nom de la zone fournie. L’affichage dépend de la zone de session. 14 h à UTC et 16 h à UTC+2 désignent ici le même instant.',
  'Deux représentations locales, un instant stocké.',j(
   t(40,86,107,36,'14 h UTC',B),t(39,150,111,34,'16 h +02',P),p('M149 103h58l69 32m-125 32h57l68-32',L,1.7),d(276,135,5,M),a(283,135,328,135,M),
   p('M338 114h45v41h-45zm22-14v72',O,1.6,Z),q(340,188,'un instant',M,14)),[197,96,190,79]),
 f('json-cle-absente-null',val,'Tester si une clé est absente ou porte JSON null','différence clé JSON absente et null dans PostgreSQL|test existence d’une clé dans un objet jsonb',
  'Dans jsonb, un objet sans clé a et un objet avec a: null ne racontent pas la même chose. Le test d’existence de la clé répond faux au premier et vrai au second ; JSON null n’est pas SQL NULL.',
  'Tester la présence avant la valeur.',j(k(40,104,'{}',B,20),k(39,167,'{"a":null}',B,20),a(159,97,243,97,L),a(160,162,243,162,M),
   croix(270,97),signe(270,162),q(331,100,'absente',R),q(336,166,'présente',M),tiret(43,131,374,131,L)),[234,148,146,39]),
 f('regroupement-rollup',fen,'Ajouter les sous-totaux d’un préfixe de regroupement','rollup SQL pour sous totaux hiérarchiques|regrouper par deux dimensions puis par préfixe',
  'ROLLUP (région, boutique) produit les groupes détaillés, les sous-totaux par région et le total général. Il ne produit pas ici des sous-totaux par boutique sans région.',
  'Chaque niveau retire une dimension en partant de la droite.',j(
   t(44,77,132,32,'région + boutique',B),t(146,119,133,32,'région',P),t(250,164,131,31,'total',M),
   p('M176 94h51v21m52 20h45v25',O,1.8),bande(52,169,120,B),q(102,188,'détail',B),q(204,171,'sous-total',P,14)),[140,111,247,88]),
 f('sql-filter-agregats',fen,'Limiter l’entrée d’un agrégat sans filtrer tout le groupe','clause filter sur un agrégat SQL|agrégats conditionnels voisins avec FILTER',
  'Le groupe contient valeurs 4 et 7. SUM sans FILTER inclut les deux. Un autre SUM filtré sur la couleur verte n’inclut que 7 ; ce FILTER ne retire pas la valeur 4 des autres agrégats du SELECT.',
  'Le filtre appartient à l’agrégat qui le porte.',j(cells(45,104,51,[4,7],40),p('M147 124h49v-41h85m-85 41v55h85',L,1.7),t(290,67,87,34,'total 11',B),t(290,157,88,35,'vert : 7',M),
   d(116,136,3,M),d(64,136,3,B),c(198,153,73,21,'FILTER',O,12),q(264,121,'2 calculs',S,14)),[192,145,193,53]),
 f('fenetre-range-pairs',fen,'Une fenêtre par valeur peut inclure des lignes encore à égalité','différence entre range et rows dans une fenêtre SQL|lignes paires dans une limite current row PostgreSQL',
  'Pour un cumul ordonné par date, RANGE jusqu’à CURRENT ROW inclut toutes les lignes de même date que la courante. ROWS compte les positions de lignes dans l’ordre choisi ; sans départage, le détail des lignes à égalité n’est pas déterminé.',
  'Même clé de tri ne veut pas dire une seule ligne.',j(
   r(66,75,171,117,Z,L,4),p('M68 105h167m-167 30h167m-167 29h167',L,1.2),q(144,97,'date',S),q(143,126,'10/04',M),q(143,156,'10/04',M),q(143,185,'24/04',B),
   p('M241 106h17v59h-17m24-29h33',M,1.8),q(340,140,'RANGE',M,15),p('M75 108h-16v26h16',O,1.7),q(322,105,'ligne lue',O,14)),[235,101,143,70]),
 f('fenetre-lag-ligne-precedente',fen,'Lire une valeur de la ligne précédente sans réduire les lignes','fonction lag dans une fenêtre SQL|différence avec la ligne précédente par LAG PostgreSQL',
  'Pour une série ordonnée 7, 10, 8, LAG produit NULL, 7, 10 avec son décalage ordinaire d’une ligne. Soustraire permet de lire les écarts NULL, 3, −2. Aucune ligne n’est fusionnée.',
  'L’ordre de la fenêtre définit la précédente.',j(
   cells(62,81,74,[7,10,8],31),cells(80,157,74,['NULL',7,10],31),p('M97 115v14h89v24m-15-38v7h89v32',M,1.8),a(186,139,186,155,M),
   a(260,140,260,154,M),q(330,108,'origine',B,14),q(341,178,'LAG',M,16)),[90,114,176,45]),
 f('dedup-ligne-row-number',fen,'Choisir exactement une ligne par groupe avec un ordre total','row number pour première ligne par groupe|départager les lignes avant sélection row number un',
  'Numéroter les lignes de chaque boutique par date décroissante puis par identifiant unique attribue un seul numéro 1 par boutique. Un rang qui laisse des ex æquo pourrait conserver plusieurs lignes.',
  'Départager les égalités pour que le choix soit reproductible.',j(
   r(48,77,192,117,Z,L,3),p('M49 112h190m-190 39h190m-56-73v116',L,1.4),q(109,100,'boutique A',B),q(109,138,'boutique A',B),q(109,174,'boutique B',P),
   q(212,100,'1',M,16),q(212,138,'2',L,16),q(212,174,'1',M,16),a(247,95,331,95,M),a(247,169,331,169,M),d(343,95,5,M),d(343,169,5,M),q(333,131,'premières',M)),[195,76,154,105]),
 f('serie-dates-trous',fen,'Afficher un jour sans donnée exige de créer sa ligne','calendrier avec generate series et jointure SQL|combler dates absentes par série et jointure externe',
  'Les données des jours 1 et 3 n’inventent pas un jour 2 lors de GROUP BY. Créer une série des jours 1 à 3 et la joindre à gauche permet d’afficher le jour absent, avec zéro si cela représente bien l’absence.',
  'D’abord les positions attendues, puis les observations.',j(
   r(56,82,305,41,Z,B,3),[99,205,310].map((x,i)=>j(q(x,109,String(i+1),B,17),tiret(x,125,x,151,L))),
   t(69,159,61,26,'4',M),t(176,159,58,26,'0',O),t(281,159,60,26,'6',M),d(204,141,4,O),q(206,200,'créé puis complété',O,13)),[171,119,69,78]),
 f('sum-vide-count-zero',fen,'Un ensemble vide n’a pas toujours un total nul en SQL','somme SQL sur ensemble vide et count zéro|différence SUM et COUNT en absence de ligne',
  'Sur une table vide, SELECT COUNT(*) renvoie 0, tandis que SUM(valeur) renvoie NULL. On peut choisir un zéro explicite avec COALESCE si le résultat vide doit signifier zéro dans ce contexte.',
  'Le zéro et l’absence de total sont deux résultats différents.',j(
   r(43,91,80,82,'none',L,3),p('M68 126q12-18 29 0m-29 17q12 15 28 0m-30 9 42-38',L,1.7),
   p('M124 133h38v-46h46m-46 46v45h46',B,1.65),q(246,90,'COUNT',B),q(244,183,'SUM',P),t(291,70,82,33,'0',M),t(291,160,84,33,'NULL',O)),[199,146,182,51]),
 f('agregat-jointure-risque-comptage',fen,'Deux listes de détails jointes peuvent multiplier les lignes','double comptage agrégat après jointures de détails|multiplication de lignes avec deux tables un à plusieurs',
  'Un dossier a deux actes et trois paiements. Relier les deux listes directement par identifiant de dossier donne six lignes. Agréger chaque liste par dossier d’abord évite de compter trois fois les actes et deux fois les paiements.',
  'Faire les totaux au bon niveau avant de rejoindre les détails.',j(
   rond(70,130,'ID',B,18),p('M91 130h41v-41h52m-52 41v49h52',L,1.8),[185,221].map(x=>d(x,89,7,B)),[178,211,244].map(x=>d(x,179,7,P)),
   a(250,130,293,130,O),grille(306,89,3,2,24,32),[0,1,2,3,4,5].map(i=>d(318+24*(i%3),105+32*Math.floor(i/3),4,M)),q(342,182,'2 × 3',O,16)),[301,85,82,76]),
 f('gin-inverse-postings',idx,'Retrouver des lignes depuis chacun des éléments indexés','index inversé GIN sur tableau PostgreSQL|élément de tableau lié à ses lignes par index GIN',
  'Pour un index GIN adapté aux tableaux, une entrée d’index peut associer un élément à plusieurs lignes qui le contiennent. Rechercher bleu suit cette liste plutôt que parcourir tous les tableaux.',
  'L’index associe l’élément aux identifiants de lignes.',j(
   t(44,85,107,33,'bleu',M),t(44,155,107,33,'vert',B),p('M153 103h46l77-23m-123 23h66l56 40m-122 29h65l57 13',L,1.7),
   rond(299,81,'1',M,15),rond(299,143,'4',M,15),rond(299,184,'7',B,15),d(197,103,4,O),q(352,118,'lignes',S,14)),[146,74,174,89]),
 f('bitmap-and-index',idx,'Combiner deux index en marquant des lignes communes','combinaison bitmap AND de deux index PostgreSQL|intersecter des positions d’index avant de lire les lignes',
  'Un accès peut construire deux ensembles de positions, puis intersecter les candidats avec BitmapAnd. Si les deux prédicats marquent les positions 2 et 5, seules ces positions sont retenues dans cet exemple sans perte de précision.',
  'Les marques se combinent avant de lire les pages de table.',j(
   [0,1,2].map((y)=>[0,1,2,3,4,5].map(i=>r(90+43*i,77+46*y,34,23,[[0,1,4],[1,2,4,5],[1,4]][y].includes(i)?'#275458':Z,y===2?M:B,1))),
   q(61,95,'A',B),q(61,140,'B',P),q(53,187,'ET',M),q(365,185,'2, 5',O,14)),[124,164,179,31]),
 f('index-expression-calculee',idx,'Indexer la valeur d’une expression plutôt que la colonne brute','index PostgreSQL sur expression lower|clé d’index calculée pour une expression de prédicat',
  'Un index sur lower(nom) stocke des clés obtenues en mettant le nom en minuscules. Un prédicat qui utilise cette expression peut s’appuyer sur l’index si le plan le choisit ; les noms d’origine restent stockés.',
  'La clé calculée n’écrase pas le champ d’origine.',j(
   k(44,89,'Nord',B,17),k(45,174,'NORD',P,17),p('M102 84h54l55 47m-109 37h54l55-37',L,1.8),d(211,131,5,O),
   a(218,131,259,131,M),t(265,111,104,38,'nord',M),q(183,194,'lower(nom)',O,14)),[205,105,173,50]),
 f('vacuum-versions-visibles',cons,'Une vieille version ne devient recyclable qu’après les lecteurs','vacuum PostgreSQL et anciennes versions de lignes|ancienne version MVCC encore protégée par un lecteur',
  'Une ligne mise à jour laisse une version ancienne. Tant qu’une transaction peut encore la voir, VACUUM ne peut pas la rendre réutilisable. Une fois sans lecteur possible, l’espace interne peut être recyclé.',
  'Ancienne ne signifie pas déjà réutilisable.',j(
   a(48,110,373,110,L),d(127,110,5,O),d(268,110,5,M),q(130,91,'mise à jour',O,13),q(270,90,'fin du lecteur',M,13),
   r(60,151,207,24,Z,B,2),r(270,151,96,24,'#28504f',M,2),q(152,198,'protégée',B,14),q(325,197,'recyclable',M,14),tiret(267,115,267,151,L)),[259,103,115,85]),
 f('isolation-lecture-nouveaux-instantanes',cons,'Deux lectures successives peuvent voir deux instantanés','instantané par requête en read committed PostgreSQL|lecture non répétable entre deux select',
  'Au niveau READ COMMITTED, un SELECT voit un instantané au début de sa requête. Un autre SELECT dans la même transaction peut voir une modification validée entre les deux lectures.',
  'Le nouvel instantané peut inclure un commit intermédiaire.',j(
   ln(53,88,381,88,L,1.5),t(72,74,78,29,'lit 12',B),t(300,74,77,29,'lit 15',M),p('M162 155h82v-27l40-40',O,1.75),
   t(161,155,126,35,'valide 15',O),q(231,114,'autre transaction',S,13),d(283,88,4,O)),[154,123,142,73]),
 f('sequence-trou-rollback',cons,'Annuler une transaction ne rend pas le numéro de séquence','trou de séquence après annulation PostgreSQL|nextval et conservation du trou après rollback',
  'Après avoir pris le numéro 42 avec nextval, une transaction peut échouer. La séquence n’annule pas cette attribution. L’insertion suivante peut donc obtenir 43 alors qu’aucune ligne 42 n’est conservée.',
  'Un identifiant issu de séquence n’est pas un compteur sans trous.',j(
   p('M65 119h290',L,2),rond(95,119,'41',B,18),rond(207,119,'42',O,18),rond(323,119,'43',M,18),a(206,139,206,164,R),
   croix(207,180,R),q(207,200,'annulée',R,13),q(97,91,'rapport',S,14),q(328,90,'suivante',M,14)),[186,97,44,91]),
 f('foreign-key-cascade-controle',cons,'Définir ce qui arrive aux enfants quand un parent disparaît','cascade de suppression sur clé étrangère SQL|action référentielle on delete cascade sur enfants',
  'Une clé étrangère ON DELETE CASCADE demande de supprimer les lignes enfants qui réfèrent au parent supprimé. Ce n’est pas une obligation de toute clé étrangère : une autre action peut empêcher la suppression ou adapter les références.',
  'La cascade est une décision du schéma, pas un défaut universel.',j(
   t(48,111,97,44,'parent',B),p('M146 133h59l84-47m-84 47 84 48',L,1.8),t(293,67,88,34,'enfant 1',O),t(293,160,88,36,'enfant 2',O),
   croix(192,125,R),croix(279,83,R),croix(279,182,R),q(178,197,'action prévue',S,13)),[182,73,205,125]),
 f('plan-index-day-range',idx,'Un jour de calendrier peut devenir deux bornes indexables','filtre temporel SQL par intervalle semi ouvert|recherche de jour avec bornes inclusives exclusives SQL',
  'Pour chercher les instants d’un jour UTC, comparer la colonne brute à [début, lendemain) permet un accès par plage sur un index approprié. Inclure la borne haute ferait entrer minuit du jour suivant.',
  'Début inclus ; début du lendemain exclu.',j(
   a(54,127,381,127,L),r(95,113,202,29,Z,M,1),d(95,127,5,M),d(297,127,5,Z,O),d(212,127,5,B),
   p('M95 147v32m202-32v32',L,1.4),q(95,200,'début',M,14),q(299,200,'lendemain',O,14),q(197,94,'une plage dans l’index',B,14)),[88,105,217,44]),
 f('schema-etoile-fait-dimensions',idx,'Une mesure centrale rejoint ses axes de regroupement','schéma en étoile avec fait et dimensions|table de faits centrale et axes d’agrégation',
  'La table des ventes garde montants et clés vers jour, boutique et produit. Les dimensions décrivent les regroupements. Le grain choisi ici est une ligne de vente ; l’agrégation doit en tenir compte.',
  'Les dimensions décrivent ; les faits portent les mesures.',j(
   plStar(),t(145,116,128,43,'ventes',M),t(41,78,80,31,'jour',B),t(298,80,87,32,'boutique',P),t(158,172,103,30,'produit',O),d(208,112,4,M)),[137,107,144,62]),
];
function plStar(){return p('M115 104l60 20m124-19-59 19m-32 34v13',L,2);}
