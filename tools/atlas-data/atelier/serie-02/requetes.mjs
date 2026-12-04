import { composer, joindre, mot as q, cellule as c, accolade, cylindre } from './composer.mjs';
import { a, d, ln, p, r, croix, signe, M, O, B, R, L, Z, S } from '../dessin.mjs';
const f=composer('sql','Tech','Bases de données',M);
const query='Requêtes et calculs SQL', storage='Structures de stockage', tx='Transactions et concurrence';
const l=(x,y,X,Y,col=L,w=1.35)=>ln(x,y,X,Y,col,w);
const rows=(x,y,w,vals,col=B,h=28)=>joindre(vals.map((v,i)=>c(x,y+i*h,w,h-2,`${v}`,Array.isArray(col)?col[i]:col,14)));
const table=(x,y,w,labels,values,h=26)=>{
  const c=w/labels.length;
  return joindre(r(x,y,w,h*(values.length+1),Z,B,3),labels.map((v,i)=>q(x+(i+.5)*c,y+17,v,B,13)),
    values.map((t,i)=>joindre(l(x,y+h*(i+1),x+w,y+h*(i+1)),t.map((v,j)=>q(x+(j+.5)*c,y+h*(i+1)+17,v,(v==='NULL'?S:M),13)))),
    labels.slice(1).map((_,i)=>l(x+(i+1)*c,y,x+(i+1)*c,y+h*(values.length+1))));
};
const marque=(x,y,col=M)=>d(x,y,4,col);
export default [
  f('semi-jointure',query,'Garder chaque ligne qui a au moins un correspondant','semi jointure SQL avec exists|semi jointure par sous requête EXISTS',
    'Une condition EXISTS garde une ligne de gauche dès qu’un résultat correspondant existe. Deux tickets du même client ne multiplient pas sa ligne de sortie. B n’a aucun ticket et n’apparaît pas.',
    'Le nombre de correspondances ne multiplie pas les lignes gardées.', joindre(
      table(34,77,84,['Client'],[['A'],['B'],['C']]),table(203,76,86,['Ticket'],[['A·1'],['A·2'],['C·1']]),
      p('M119 115h28l55 0m-55 0 55 26m-83 25h31l53 0',M,1.65),r(319,99,67,91,Z,M,5),q(352,124,'A',M,16),q(352,173,'C',M,16),
      croix(147,141,O),q(352,89,'Sortie',M)), [29,95,266,92], [77,117,145,117,200,141]),
  f('anti-jointure',query,'Garder les lignes auxquelles rien ne correspond','anti jointure en SQL|lignes orphelines par anti jointure SQL',
    'Une anti-jointure conserve les lignes sans correspondance. A trouve une paire et sort du filtre ; B ne trouve aucune ligne à droite et reste. L’exemple formule le test avec NOT EXISTS.',
    'L’absence de paire est ici le critère de sélection.', joindre(
      rows(39,86,73,['A','B'],[B,M],46),rows(163,85,72,['A'],O,34),a(116,107,159,102,O),croix(257,101,R),
      p('M115 155h77v24h102',M,1.8),a(279,179,300,179,M),c(305,163,79,33,'B',M,16),q(194,144,'aucune paire',S),q(310,112,'A écarté',O)), [33,131,355,70], [76,155,190,155,190,179,305,179]),
  f('jointure-externe-filtre',query,'Un prédicat dans ON ou dans WHERE','prédicat ON ou WHERE en jointure gauche|filtrer la table droite d’une jointure externe',
    'Dans une jointure gauche, mettre un critère sur les lignes droites dans ON conserve les lignes gauches sans correspondance adaptée, complétées de NULL. Le même critère dans WHERE après la jointure peut rejeter ces lignes.',
    'Le moment du filtre détermine si la ligne gauche survit.', joindre(
      q(82,77,'Gauche',B),c(45,95,67,43,'B',B,17),p('M113 116h44v-19h51m-51 19v54h51',L,1.6),
      c(211,77,149,39,'ON : B + NULL',M,14),c(211,147,149,44,'WHERE : rejet',R,14),
      d(157,115,5,B),signe(377,96,M),croix(377,168,R),q(98,170,'épuisé à droite',S)), [145,71,244,125], [157,116,157,96,285,96]),
  f('union-all',query,'Concaténer ou dédupliquer les résultats avec UNION','différence union et union all en SQL|concaténation de lignes par SQL union all',
    'Sur les entrées [A,B] et [B,C], UNION ALL conserve les deux lignes B. UNION retire les doublons du résultat. Ni l’un ni l’autre ne garantit ici l’ordre sans ORDER BY.',
    'UNION ALL garde la multiplicité.', joindre(
      rows(40,82,59,['A','B'],B),rows(40,145,59,['B','C'],O),p('M101 108h55v45m-55 17h55v-17h48',L,1.8),
      p('M210 81v112',B,1.3),rows(232,87,48,['A','B','B','C'],[B,O,O,B],24),rows(323,103,50,['A','B','C'],[B,M,B],24),
      q(257,77,'ALL',O,14),q(349,90,'UNION',M,14),accolade(226,285,190,O)), [209,71,177,122]),
  f('sql-intersect-except',query,'Deux manières de comparer des résultats SQL','différence intersect et except en SQL|comparaison d’ensembles par intersect et except',
    'INTERSECT, sans ALL, renvoie les lignes présentes dans les deux résultats. EXCEPT renvoie celles présentes dans le premier et absentes du second. Dans l’exemple, seul B est commun et seul A est exclusif au premier.',
    'Le sens de la différence compte ; l’intersection est symétrique.', joindre(
      p('M63 95h125v54H63zm77 28h117v57H140z',B,1.8,Z),d(94,119,5,O),q(94,140,'A',O,14),
      d(165,134,5,M),q(165,157,'B',M,14),d(222,148,5,B),q(222,169,'C',B,14),
      p('M188 134h91v-32h22m-207 42v51h185v-14h22',L,1.55),q(345,89,'communes',M),q(345,113,'B',M,16),
      q(345,164,'gauche seule',O),q(345,189,'A',O,16)), [61,91,250,108]),
  f('having-groupes',query,'Filtrer les groupes après l’agrégation','filtre HAVING sur des groupes SQL|différence SQL WHERE et HAVING',
    'WHERE filtre les lignes avant regroupement. HAVING teste les résultats par groupe. Ici les quantités de A s’additionnent en 6 et celles de B en 2 ; HAVING SUM(qty) >= 5 conserve A.',
    'On choisit un groupe à partir de son total.', joindre(table(35,77,97,['lot','qté'],[['A','3'],['A','3'],['B','2']]),
      p('M134 111h40v25h27m-66 0h38m-38 29h65',B,1.8),rows(202,122,60,['6','2'],[M,O],36),
      p('M269 124h45l-17 12v54h-10v-54z',O,1.7,Z),a(292,142,330,142,M),c(335,124,49,34,'A',M,16),q(293,112,'≥ 5',O,15)), [129,102,262,90], [151,111,174,111,174,135,232,135,292,142,359,142]),
  f('coalesce-alternative',query,'Garder la première valeur renseignée avec COALESCE','première valeur définie avec COALESCE|valeur de remplacement SQL coalesce',
    'COALESCE renvoie le premier argument non NULL dans l’ordre. Si la valeur locale manque mais que la valeur d’équipe est présente, celle d’équipe est choisie avant la valeur générale.',
    'La valeur de repli ne remplace pas une valeur déjà définie.', joindre(
      c(30,96,95,34,'local : NULL',S,13),c(147,96,104,34,'équipe : vert',M,13),c(276,96,111,34,'défaut : bleu',B,13),
      p('M77 133v44h226m-106-44v44',L,1.7),croix(130,177,O),a(198,180,242,180,M),q(313,185,'choix : vert',M,16),
      q(188,79,'premier défini',O)), [31,89,228,101], [76,116,76,177,199,177,199,116]),
  f('nullif-egalite',query,'Produire un NULL à partir de deux valeurs égales','fonction SQL NULLIF avec deux arguments|valeur égale rendue nulle par NULLIF',
    'Si les deux arguments sont égaux, NULLIF renvoie NULL ; sinon il renvoie le premier dans l’exemple à nombres non nuls. Utilisé avec zéro comme second argument, il transforme le zéro avant une division protégée par les règles de NULL.',
    'NULLIF(0, 0) devient NULL ; NULLIF(3, 0) reste 3.', joindre(
      c(48,85,57,33,'0, 0',B,15),c(48,150,57,33,'3, 0',B,15),p('M105 102h58v37h32m-90 25h58v-25',L,1.8),
      p('M224 111l31 29-31 29-30-29z',O,1.8,Z),q(225,146,'=',O,18),p('M250 128l39-27h25m-62 49 36 17h26',B,1.8),
      q(344,105,'NULL',O,17),q(345,172,'3',M,17)), [147,92,229,87], [164,139,224,139,252,128,290,101,344,101]),
  f('compte-null',query,'Compter les lignes ou les valeurs non nulles','différence COUNT étoile et COUNT colonne|compter des valeurs non nulles en SQL',
    'COUNT(*) compte les lignes. COUNT(colonne) ignore les NULL dans cette colonne. Avec trois lignes contenant 7, NULL et 5, les deux comptes valent respectivement trois et deux.',
    'Une ligne avec une valeur NULL reste une ligne.', joindre(
      table(41,72,111,['id','valeur'],[['a','7'],['b','NULL'],['c','5']],30),p('M153 101h14v89h-14m17-45h58',B,1.7),
      p('M126 149h66v34h42m-42-64h-67m67 0v29',M,1.55),croix(148,148,O),
      q(306,110,'COUNT(*) = 3',B,16),q(306,181,'COUNT(valeur) = 2',M,15),a(229,139,256,114,B)), [97,99,165,99]),
  f('rang-avec-egalite',query,'Rang avec trous et rang dense','différence SQL rank et dense rank|rangs SQL aux valeurs ex aequo',
    'Deux scores à égalité reçoivent le même rang. RANK laisse ensuite un trou correspondant aux lignes à égalité, alors que DENSE_RANK numérote les valeurs distinctes sans trou, pour l’ordre choisi.',
    'Avec 9, 9, 7 : rangs 1, 1, 3 ou 1, 1, 2.', joindre(
      table(86,80,278,['score','rank','dense'],[['9','1','1'],['9','1','1'],['7','3','2']],29),
      p('M77 111h-13v58h13',O,2),p('M192 142h30l35 40m32-40h22l14 40',B,1.55),q(56,190,'ex æquo',O,13),
      d(217,184,3,O),d(313,184,3,M)), [174,137,193,64]),
  f('jointure-laterale',query,'Calculer une recherche par ligne de gauche','jointure LATERAL en SQL|sous requête latérale PostgreSQL',
    'Un élément LATERAL à droite peut utiliser les colonnes des lignes à gauche. Pour chaque dossier, l’exemple récupère son événement le plus récent avec un ordre déterministe.',
    'La sous-requête est corrélée au dossier courant.', joindre(
      rows(36,93,81,['A','B'],B,55),p('M119 117h50v-31h30m-80 86h50v18h30',L,1.7),
      r(202,74,172,52,Z,B,4),r(202,149,172,52,Z,B,4),q(232,96,'A',B,16),q(232,171,'B',B,16),
      p('M252 92h109m-83 14v-10m60 10v-10m-86 71h108m-95 18v-10m33 10v-10m57 10v-10',M,1.6),
      marque(338,94,O),marque(352,168,O),q(346,72,'retenu',O)), [113,70,269,131], [114,116,169,116,169,86,200,86,338,94]),
  f('pagination-cle',query,'Reprendre une page après la dernière clé','pagination par clé de reprise SQL|keyset pagination basée sur identifiant',
    'Sur un ordre strict par identifiant, la page suivante demande les clés supérieures à la dernière clé déjà lue. On reprend au-delà d’un repère de valeur, pas après un nombre de lignes à sauter.',
    'La dernière clé sert de curseur de reprise.', joindre(
      [2,4,7,10,12,18].map((v,i)=>c(43+i*56,105,47,37,`${v}`,i===2?O:i>2?M:B,16)),p('M206 82v96',O,1.7),
      accolade(43,202,156,B),accolade(212,370,157,M),q(114,180,'page lue',B),q(296,184,'page suivante',M,14),q(208,75,'clé 7',O,16)), [150,65,225,128], [182,124,206,124,252,124,349,124]),
  f('insert-conflit',tx,'Choisir quoi faire lors d’un conflit d’unicité','clause ON CONFLICT en PostgreSQL|mise à jour conditionnelle par upsert SQL',
    'Avec une clé unique et une clause ON CONFLICT adaptée, l’insertion peut se transformer en mise à jour de la ligne qui porte déjà cette clé. Les deux issues font partie de la même instruction.',
    'Même clé : mise à jour ici ; clé neuve : insertion.', joindre(
      c(38,112,93,35,'clé A',B,16),a(136,130,176,130,B),p('M204 102l34 28-34 28-30-28z',O,1.7,Z),d(204,131,4,O),
      p('M239 130h30v-45h32m-32 45v46h32',L,1.65),q(323,72,'absente',B),q(324,163,'présente',O),
      c(303,85,85,34,'insérer',B,13),c(303,175,85,27,'mettre à jour',M,12)), [164,74,230,131], [175,130,205,130,268,130,268,176,347,190]),
  f('contrainte-differee',tx,'Vérifier une contrainte reportée à la validation','contrainte SQL DEFERRABLE différée|contrôle d’intégrité reporté au commit SQL',
    'Pour une contrainte étrangère déclarée reportable et effectivement différée, une incohérence transitoire peut être corrigée dans la transaction. La vérification doit encore réussir au moment de valider.',
    'Reportée ne signifie pas désactivée.', joindre(
      a(42,142,381,142,B),[82,215,347].map((x,i)=>joindre(d(x,142,5,[O,M,B][i]),l(x,113,x,136,L))),
      q(82,105,'enfant écrit',O),q(214,104,'parent écrit',M),q(347,104,'validation',B,15),
      p('M83 152v21h264v-21',O,1.65),q(216,197,'vérification différée',O,14),signe(347,120)), [73,95,283,85], [83,142,215,142,347,142]),
  f('interblocage-sql',tx,'Deux transactions attendent mutuellement un verrou','interblocage de transactions SQL|cycle d’attente des verrous PostgreSQL',
    'T1 détient A et attend B détenu par T2. T2 attend A. Ce cycle est un interblocage ; le moteur peut annuler une transaction pour que l’autre progresse. L’application doit traiter cette erreur.',
    'L’attente forme un cycle, pas une simple file.', joindre(
      c(40,106,81,46,'T1 : A',B,16),c(303,106,81,46,'T2 : B',M,16),p('M121 115q91-72 181 0m-1-9 2 9-10-2',O,2.2),
      p('M302 143q-91 84-181 0m2 10-2-10 11 0',O,2.2),q(214,84,'attend B',O,15),q(213,195,'attend A',O,15)), [112,72,197,113], [122,115,211,80,302,115,302,143,211,184,122,143]),
  f('file-skip-locked',tx,'Prendre une tâche qui n’est pas verrouillée','sélection de tâche avec SKIP LOCKED|file de travail SQL skip locked',
    'Avec FOR UPDATE SKIP LOCKED sur une file appropriée, un second travailleur peut ignorer la ligne tenue par le premier et verrouiller une autre ligne. On ne le choisit pas pour obtenir une vue cohérente de toutes les tâches.',
    'Dans une file de traitement, éviter d’attendre la même ligne.', joindre(
      c(31,88,80,33,'premier',B),c(31,161,80,33,'second',M),rows(291,74,84,['tâche A','tâche B','tâche C'],[B,M,S],41),
      a(116,105,286,94,B),p('M116 176h104V138h67',M,2),a(269,138,288,138,M),r(256,80,17,21,Z,O,2),p('M260 80v-6q5-8 9 0v6',O,2),
      q(186,157,'évite A',M)), [109,115,272,69], [116,176,220,176,220,138,290,138]),
  f('index-partiel',storage,'Indexer seulement les lignes utiles à un prédicat','index partiel avec prédicat SQL|index PostgreSQL pour un sous ensemble de lignes',
    'Un index partiel contient seulement les lignes satisfaisant son prédicat. Il peut aider une requête dont la condition implique ce prédicat ; l’index de cette figure ne contient pas les tickets fermés.',
    'Un index plus petit, pour un domaine de requêtes précis.', joindre(
      table(32,82,135,['ticket','état'],[['1','actif'],['2','fermé'],['3','actif']]),p('M168 121h79l28 22m-107 28h80l27-28',M,1.7),
      croix(210,146,O),p('M281 139l40-35 41 35m-40-35v-16',B,2),c(266,141,47,32,'1',M,15),c(337,141,48,32,'3',M,15),
      q(327,193,'index partiel',M)), [162,83,227,96], [168,121,248,121,275,143,322,105,360,143]),
  f('index-compose',storage,'L’ordre d’un index sur plusieurs colonnes','ordre lexicographique d’un index composite|colonnes de tête d’un index B tree PostgreSQL',
    'Les entrées d’un index B-tree sur (ville, jour) sont d’abord regroupées par ville, puis ordonnées par jour à l’intérieur de chaque ville. Une contrainte sur la ville délimite naturellement une zone continue.',
    'La première colonne organise les blocs suivants.', joindre(
      [0,1,2,3,4].map((_,i)=>c(39+70*i,105,62,43,['N · 1','N · 2','S · 1','S · 2','S · 3'][i],i<2?B:M,15)),
      accolade(178,381,168,M),accolade(39,171,168,B),q(106,191,'ville N',B,15),q(282,191,'ville S',M,15),
      p('M171 98v55',O,1.75)), [170,96,216,79], [179,125,240,125,359,125]),
  f('index-couvrant',storage,'Lire une colonne incluse dans l’index','colonne incluse avec INCLUDE PostgreSQL|lecture index only scan PostgreSQL',
    'Une colonne INCLUDE peut fournir les valeurs demandées sans en faire une clé de recherche. Une lecture index-only ne peut éviter les visites de table que lorsque l’état de visibilité le permet.',
    'Inclure une valeur n’en fait pas une clé de tri.', joindre(
      p('M98 91l-47 50h96z',B,2,Z),d(97,113,5,B),a(97,147,144,170,M),
      c(150,152,71,37,'clé 7',B,14),c(223,152,117,37,'valeur incluse',M,13),cylindre(284,74,85,66,L),
      q(327,108,'table',S),p('M262 126q18-13 36 0',L,1.4),q(188,198,'résultat extrait',M)), [142,146,202,49]),
  f('brin-blocs',storage,'Écarter des blocs par leurs bornes résumées','résumé par blocs BRIN PostgreSQL|index BRIN min max pour des pages',
    'Un index BRIN de type minmax résume des plages de pages. Le filtre sur 45 écarte les plages 1 à 20 et 70 à 90. La plage 38 à 55 reste candidate : il faut encore vérifier les lignes réelles.',
    'Un bloc candidat ne garantit aucune ligne correspondante.', joindre(
      [41,151,263].map((x,i)=>joindre(r(x,103,88,76,Z,i===1?M:L,3),p(`M${x+11} 130h66m-66 15h66m-66 15h66`,i===1?M:L,1.6),
        q(x+44,123,['1…20','38…55','70…90'][i],i===1?M:S,14))),a(196,71,196,105,O),q(233,85,'45',O,17),
      croix(86,188,R),croix(306,188,R),q(195,198,'à vérifier',M)), [143,66,105,116], [196,72,196,106,196,171]),
  f('analyze-estimation',storage,'Estimer les lignes à partir des statistiques','statistiques du planificateur PostgreSQL ANALYZE|estimation de cardinalité après analyse SQL',
    'ANALYZE calcule des statistiques à partir des données, souvent échantillonnées. Le planificateur s’en sert pour estimer le nombre de lignes. Une estimation peut être inexacte, notamment après un changement important de distribution.',
    'Statistiques estimées, pas résultat de la requête.', joindre(
      cylindre(36,75,98,100,B),[56,82,112].map((x,i)=>d(x,123+(i%2)*20,3.7,M)),a(139,128,185,128,M),
      p('M190 173v-72m0 72h98',B,1.65),r(202,140,16,32,Z,M,1),r(224,119,16,53,Z,M,1),r(246,159,16,13,Z,M,1),
      q(344,130,'prévision',O,16),a(271,154,311,154,O),q(210,197,'échantillon → résumé',S)), [132,96,181,87], [141,128,187,128,228,128,269,154,309,154]),
];
