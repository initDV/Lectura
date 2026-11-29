import { composer, j, q, p, r, d, a, ln, pl, pts, tiret, bande, barre, axes, aire, rond, grille, repere, M, B, O, S, Z, L, R, P } from './figures.mjs';
const f = composer('maths','Mathématiques','Mathématiques — approfondissements',M);
const prob='Probabilités et lois', stat='Statistique et estimation';
const chart=(x,y,X,Y,s)=>axes(x,y,X,Y)+q(X-3,y+16,s,S,12);
const remplis='#285155';
const barreLoi=(x,dx,v,labels,sel)=>j(v.map((vv,i)=>j(barre(x+i*dx-11,176,22,vv,i===sel?O:B),q(x+i*dx,194,labels[i],i===sel?O:S,12))));
const ligneIntervalles=(y,lo,hi,obs,ok)=>j(ln(lo,y,hi,y,ok?B:R,1.7),d(lo,y,2.6,ok?B:R),d(hi,y,2.6,ok?B:R),d(obs,y,3.7,ok?M:R));
const carre=(x,y,w,col)=>r(x,y,w,w,Z,col,2);
const fact=n=>Array.from({length:n},(_,i)=>i+1).reduce((a,b)=>a*b,1);
const gauss=x=>Math.exp(-x*x/2);
const gaussRep=repere({x:183,y:176,ux:40,uy:84,cadre:[32,75,334,176],vertical:false});
export default [
  f('loi-uniforme-intervalle',prob,'Une probabilité proportionnelle à la longueur','loi uniforme continue sur un intervalle|longueur sous une densité uniforme',
    'Pour une longueur choisie uniformément entre 0 et 8, l’intervalle de 1 à 3 a une longueur de 2. Son aire de densité vaut 2 × 1/8 = 1/4, pas 2/7 en comptant des nombres entiers.',
    'Sous une densité, on mesure une aire.',j(chart(57,170,361,79,'longueur'),r(67,102,256,68,Z,L,0),r(99,102,64,68,remplis,M,0),
      q(192,89,'densité = 1/8',B,15),q(130,143,'1/4',M,17),[[67,0],[99,1],[163,3],[323,8]].map(([x,v])=>q(x,190,String(v),S,13))),[94,97,75,79]),
  f('loi-mixte-atome',prob,'Un saut représente une masse ponctuelle','loi mixte avec une masse en zéro|saut d’une fonction de répartition en un atome',
    'Un appareil renvoie exactement 0 dans un cas sur quatre et sinon un résultat continu uniforme entre 0 et 1. La répartition monte d’un coup à 1/4 en 0, puis grimpe sans saut jusqu’à 1.',
    'La masse ponctuelle est la taille du saut.',j(chart(46,174,360,71,'x'),p('M47 174h73m0-24 176-71h50',B,2.6),tiret(120,151,120,174,O),
      d(120,174,4,Z,O),d(120,150,4,M),q(121,194,'0',S),q(296,194,'1',S),q(179,173,'P(X = 0) = ¼',O,13),q(231,90,'P(X ≤ x)',B,15)),[111,143,28,38],[120,172,120,149]),
  f('urne-sans-remise',prob,'Le deuxième tirage dépend du premier','tirage dans une urne avec retrait permanent|probabilité conditionnelle après prélèvement d’une boule',
    'L’urne contient trois boules bleues et deux orange. Si la première boule bleue n’est pas remise, la seconde est bleue avec probabilité 2/4. Une remise aurait conservé 3/5.',
    'Le dénominateur et le nombre de bleues diminuent.',j(
      p('M38 89v64q0 19 21 19h62q20 0 20-19V89m155 12v58q0 23 24 23h56q22 0 22-23v-58',L,1.8),
      [[57,123,B],[86,123,B],[114,122,O],[63,151,O],[112,151,B],[316,127,B],[365,127,O],[316,158,O],[365,158,B]].map(([x,y,z])=>d(x,y,9,z)),
      a(153,142,280,142,M),d(218,142,10,B),q(216,118,'une bleue sort',M),q(88,194,'3/5',B,14),q(343,202,'2/4',M,14)),[285,98,110,92]),
  f('formule-probabilites-totales',prob,'Additionner des parts issues d’une partition','formule des probabilités totales par partition|somme pondérée des cas disjoints en probabilité',
    'Sur 100 commandes, 40 viennent de A et 60 de B. Des retards touchent 1/4 de A et 1/10 de B. Cela représente 10 + 6 = 16 retards sur 100 ; les deux proportions ne s’additionnent pas directement.',
    'Chaque proportion est pondérée par la taille de son groupe.',j(
      r(53,95,126,79,Z,B,2),r(179,95,189,79,Z,P,2),r(53,154,126,20,remplis,M,1),r(179,166,189,8,remplis,M,1),
      q(117,82,'A : 40',B,15),q(271,82,'B : 60',P,15),q(118,132,'1/4',M,18),q(270,132,'1/10',M,18),
      d(53,174,3.3,M),d(368,174,3.3,M),q(211,199,'retards : 10 + 6',O,16)),[49,149,323,53]),
  f('evenements-incompatibles',prob,'Incompatibles ne veut pas dire indépendants','différence entre indépendance et incompatibilité des événements|événements disjoints de probabilité positive',
    'Sur un dé, P(1)=P(2)=1/6. Faire simultanément 1 et 2 est impossible alors que 1/6 × 1/6 > 0. La règle du produit pour l’indépendance échoue.',
    'Intersection nulle, produit non nul.',j(
      r(46,82,217,43,Z,L,3),[70,103,136,169,202,235].map((x,i)=>rond(x,103,String(i+1),i===0?B:i===1?O:L,12)),
      p('M71 126v21l47 31m-15-52v15l15 37',O,1.75),d(118,178,4,R),q(191,183,'ensemble vide',R),
      q(334,119,'P(1) × P(2)',S,14),q(334,153,'1/36',M,21)),[64,124,190,65],[71,127,71,147,118,177]),
  f('esperance-balance',prob,'L’espérance équilibre des masses pondérées','espérance mathématique comme barycentre|moyenne d’une variable aléatoire pondérée',
    'Un gain de 0 avec probabilité 3/4 et un gain de 8 avec probabilité 1/4 ont une espérance de 2. Les moments 3 × 2 et 1 × 6 s’équilibrent autour de 2, qui n’est ici jamais réalisé.',
    'L’espérance n’est pas forcément une valeur possible.',j(
      p('M61 143h281',B,2.5),pl([[132,148],[108,182],[156,182]],O,1.8,Z),
      [68,91,114].map(y=>d(63,y,8,M)),d(339,114,8,M),
      q(63,164,'0',M,14),q(339,165,'8',M,14),q(132,201,'E = 2',O,15),bande(63,132,132,B),bande(133,339,132,P),
      q(95,92,'3/4',S),q(339,91,'1/4',S)),[56,123,293,63],[63,142,132,142,339,142]),
  f('variance-carres-ecarts',stat,'Des écarts au carré mesurent la dispersion','variance comme moyenne des écarts au carré|dispersion autour d’une moyenne commune',
    'Les populations {4,6} et {2,8} ont chacune la moyenne 5. Les écarts absolus sont 1 pour la première et 3 pour la seconde. Les variances sont 1 et 9 dans cet exemple.',
    'Tripler les écarts multiplie la variance par neuf.',j(
      ln(55,146,364,146,L,1.4),tiret(209,83,209,198,L),carre(169,128,13,B),carre(237,128,13,B),
      carre(88,151,39,O),carre(291,151,39,O),bande(107,209,103,O),bande(209,311,103,O),
      q(107,94,'2',O),q(164,113,'4',B),q(209,76,'5',M,16),q(253,113,'6',B),q(311,94,'8',O),
      q(69,128,'σ² = 1',B,15),q(350,197,'σ² = 9',O,14)),[99,96,223,96]),
  f('covariance-quadrants',stat,'Les produits des écarts peuvent se compenser','covariance par produits centrés|quadrants de la covariance',
    'Si x et y sont tous deux au-dessus ou tous deux en dessous de leurs moyennes, leur produit centré est positif. Un signe opposé donne un produit négatif. La covariance moyenne ces produits.',
    'Même signe : positif ; signes opposés : négatif.',j(
      axes(145,137,277,65),ln(46,137,145,137,L,1.5),ln(145,137,145,200,L,1.5),
      [[66,157,M],[86,173,M],[107,150,M],[168,123,M],[193,111,M],[238,90,M],[104,99,R],[198,193,R]].map(([x,y,z])=>d(x,y,5,z)),
      q(313,105,'(x − x̄)(y − ȳ)',B,16),q(316,155,'+ ou −',O,17),q(73,194,'même signe',M,12)),[43,81,206,114]),
  f('correlation-nonlineaire-nulle',stat,'Une corrélation nulle peut cacher une dépendance','corrélation linéaire nulle et dépendance|contre exemple de dépendance avec Pearson nul',
    'Avec X uniforme sur −1, 0, 1 et Y = X², Y vaut toujours le carré de X. La symétrie donne E[XY] = E[X³] = 0 et E[X] = 0, donc une corrélation nulle malgré cette relation exacte.',
    'Corrélation linéaire nulle ne signifie pas indépendance.',j(
      axes(42,174,279,77),tiret(147,76,147,179,L),pts([[66,100],[93,136],[121,158],[148,171],[174,158],[200,136],[228,100]],L,1.4),
      d(66,100,6,M),d(147,173,6,M),d(228,100,6,M),q(65,194,'−1',S),q(148,194,'0',S),q(229,194,'1',S),
      q(331,111,'Y = X²',B,19),q(332,152,'r = 0',O,19)),[57,93,180,87],[66,100,147,173,228,100]),
  f('loi-bernoulli',prob,'Une seule épreuve, deux issues codées','loi de Bernoulli pour une épreuve|variable indicatrice de succès Bernoulli',
    'Pour une lampe qui s’allume avec probabilité p, noter 1 si elle s’allume et 0 sinon définit une variable de Bernoulli. Sa moyenne vaut p, même si elle ne prend que deux valeurs.',
    'Un essai : 0 avec 1 − p, 1 avec p.',j(
      d(67,130,16,Z,B),p('M58 133h18m-16-4h14',B,1.6),p('M88 130h68l76-45m-76 45 76 49',L,1.6),
      d(155,130,4,B),d(241,85,14,M),p('M240 63v-4m20 8 5-4m-2 21h6m-43-18-4-4',M,1.8),d(242,180,14,Z,L),
      q(196,90,'p',M,15),q(184,178,'1 − p',B,14),q(331,91,'X = 1',M,17),q(332,185,'X = 0',B,17)),[145,66,124,130]),
  f('loi-binomiale',prob,'Compter les succès de quatre épreuves indépendantes','loi binomiale du nombre de succès|distribution binomiale à quatre épreuves',
    'Dans quatre essais indépendants avec p = 1/2, obtenir exactement deux succès correspond à six placements possibles des succès. La masse de cette barre est donc 6/16.',
    'Les six placements comptent, pas leur ordre dans une liste.',j(
      chart(41,176,275,72,'succès'),barreLoi(73,40,[1,4,6,4,1].map(n=>n*15),['0','1','2','3','4'],2),q(154,77,'6/16',O,14),
      [[1,1,0,0],[1,0,1,0],[1,0,0,1],[0,1,1,0],[0,1,0,1],[0,0,1,1]].map((s,i)=>s.map((v,u)=>d(292+20*u,80+19*i,4.5,v?M:L)))),[139,81,35,98]),
  f('loi-poisson',prob,'Un nombre d’arrivées dans une période fixe','loi de Poisson pour des arrivées|distribution de Poisson avec un taux moyen',
    'Pour un processus de Poisson de moyenne deux arrivées sur le créneau, la probabilité d’en observer k vaut exp(−2) × 2ᵏ / k!. Zéro arrivée est possible et le nombre n’est pas borné par un nombre d’essais.',
    'La barre de zéro vaut environ 13,5 %.',j(
      chart(49,176,370,74,'k'),barreLoi(75,40,Array.from({length:7},(_,k)=>320*Math.exp(-2)*2**k/fact(k)),['0','1','2','3','4','5','6'],0),
      q(104,115,'13,5 %',O,13),q(287,92,'λ = 2',B,18),p('M225 100h124',L,1.3),[233,269,305,322].map(x=>d(x,100,3,M))),[61,121,32,57]),
  f('loi-geometrique-attente',prob,'Compter les essais jusqu’au premier succès','loi géométrique du premier succès|distribution d’attente en essais indépendants',
    'Avec une chance de succès de 1/2 à chaque essai indépendant, attendre jusqu’au troisième demande deux échecs puis un succès, de probabilité 1/8. Ici le premier essai porte le numéro 1.',
    'Deux échecs, puis un succès : ½ × ½ × ½.',j(
      chart(43,176,261,75,'essai'),barreLoi(73,41,[84,42,21,10.5,5.25],['1','2','3','4','5'],2),
      p('M277 116h96',L,1.7),rond(284,116,'0',B,12),rond(326,116,'0',B,12),rond(369,116,'1',M,12),
      q(157,144,'1/8',O,13),q(328,162,'arrêt en 3',M,15)),[142,150,33,28]),
  f('loi-hypergeometrique',prob,'Compter des succès sans remettre les objets','loi hypergéométrique pour un prélèvement|probabilité hypergéométrique de deux pièces marquées',
    'Parmi six pièces, trois sont marquées. On en choisit deux distinctes, sans ordre. Trois paires parmi quinze ont deux marques, donc P(2) = 3/15. Les choix successifs ne sont pas indépendants.',
    'Choisir 2 parmi les 3 marquées : trois paires.',j(
      [[69,87],[120,91],[93,148]].map(([x,y])=>d(x,y,13,Z,M)),p('M73 88l43 3-23 55z',M,1.6),
      [67,111,156].map(x=>d(x,185,11,Z,L)),a(172,126,241,126,O),
      [0,1,2].map(i=>j(d(274+i*42,123,6,M),d(274+i*42,148,6,M),ln(274+i*42,129,274+i*42,141,M,1.5))),
      q(310,87,'3 paires',M,15),q(316,189,'sur 15',O,15)),[56,71,81,93],[68,87,120,91,93,148,68,87]),
  f('exponentielle-sans-memoire',prob,'Conditionner une attente ne change pas son reste','absence de mémoire de la loi exponentielle|attente résiduelle de même loi exponentielle',
    'Pour une attente exponentielle de taux λ, la probabilité d’attendre encore s après avoir déjà attendu t est exp(−λs). La comparaison porte sur le rapport des hauteurs de survie, pas leur différence.',
    'Même rapport entre les extrémités de deux plages égales.',j(
      chart(47,174,382,71,'temps'),pts(Array.from({length:45},(_,i)=>[47+i*7,174-91*Math.exp(-.069*i)]),B,2.4),
      [47,117,187,257].map((x,i)=>tiret(x,174-91*Math.exp(-.69*i),x,173,i<2?M:O)),
      bande(48,117,180,M),bande(187,257,180,O),q(84,199,'s',M,16),q(224,199,'s',O,16),q(282,92,'survie',B,17)),[183,127,80,62]),
  f('echantillonnage-quantile',prob,'Remonter la répartition pour tirer une valeur','tirage aléatoire par inversion de répartition|méthode du quantile inverse pour simuler',
    'Avec F(x)=x² sur [0,1], on tire une hauteur uniforme u puis on lit x = √u. Pour u=0,36, on trouve x=0,6. Une hauteur uniforme ne donne pas en général une abscisse uniforme.',
    'On tire la hauteur, puis on lit l’abscisse.',j(
      chart(62,178,282,70,'x'),pts(Array.from({length:27},(_,i)=>[62+i*8,178-100*(i/26)**2]),B,2.6),
      p('M64 142h123v34',M,1.8),a(187,145,187,175,O),d(187,142,4,M),q(36,146,'0,36',M,13),q(187,197,'0,6',O,14),q(326,102,'F(x) = x²',B,16),q(331,153,'x = √u',O,16)),[58,134,138,49],[63,142,187,142,187,176]),
  f('frequentiste-intervalles',stat,'Une procédure de confiance, pas une roulette sur le paramètre','intervalle de confiance fréquentiste par répétition|couverture d’une procédure d’intervalle de confiance',
    'Un paramètre fixe est inconnu. Si l’on recommence l’échantillonnage, les intervalles changent ; une procédure à 95 % couvre le paramètre dans environ 95 % des répétitions quand ses hypothèses conviennent.',
    'La ligne du paramètre reste fixe ; les intervalles varient.',j(
      tiret(174,66,174,191,O),ligneIntervalles(81,71,203,138,true),ligneIntervalles(107,128,279,196,true),
      ligneIntervalles(134,191,279,237,false),ligneIntervalles(161,114,194,154,true),ligneIntervalles(185,53,202,131,true),
      q(319,91,'θ fixe',O,16),q(331,138,'manqué',R,15),q(331,179,'couvert',M,15)),[167,68,114,127]),
  f('p-valeur-queue',stat,'Mesurer à quel point une statistique est extrême sous H₀','valeur p unilatérale sous H zéro|aire de queue pour une statistique observée',
    'Pour un test unilatéral à droite, la valeur p est la probabilité sous H₀ de trouver une statistique au moins aussi grande que la valeur observée. Ce n’est pas la probabilité que H₀ soit vraie.',
    'La zone de queue est calculée sous H₀.',j(
      gaussRep.axes,aire(gaussRep.P,gauss,1.22,3.5,O,'#514453'),gaussRep.tracer({de:-3.5,a:3.5,f:x=>[x,gauss(x)],couleur:B}).art,
      tiret(232,134,232,177,O),d(232,136,3.8,O),q(235,198,'observé',O,13),q(303,135,'valeur p',O,15),q(132,94,'sous H₀',B)),[226,125,103,57]),
  f('borne-tchebychev',stat,'Borner les grands écarts sans supposer une cloche','inégalité de Bienaymé Tchebychev|borne de probabilité à deux écarts types',
    'Pour une variance finie non nulle, la probabilité d’un écart à la moyenne d’au moins deux écarts types est au plus 1/4. La densité éventuelle n’a pas à être gaussienne.',
    'Hors de la bande intérieure : au plus 25 %.',j(
      axes(49,163,372,82),pl([[65,163],[81,141],[110,153],[143,125],[176,130],[195,90],[227,113],[267,116],[306,143],[354,163]],B,1.9,Z),
      tiret(113,138,113,178,O),tiret(294,130,294,178,O),bande(114,294,181,M),q(111,198,'μ − 2σ',O,13),q(297,198,'μ + 2σ',O,13),
      q(205,166,'zone centrale',M),q(73,107,'queue',O),q(342,121,'queue',O)),[60,126,300,68]),
  f('limite-centrale-moyennes',stat,'Les moyennes se concentrent dans une forme en cloche','théorème central limite pour moyennes|sommes de dés et théorème central limite',
    'Des dés équilibrés et indépendants ont une moyenne attendue de 3,5. Les moyennes de plusieurs lancers deviennent plus concentrées ; après centrage et normalisation, leur loi approche une normale quand le nombre de lancers augmente.',
    'À gauche : un dé ; à droite : sommes de deux dés.',j(
      ln(43,170,183,170,L,1.4),ln(208,170,382,170,L,1.4),[0,1,2,3,4,5].map(i=>barre(48+21*i,169,14,49,B)),
      [1,2,3,4,5,6,5,4,3,2,1].map((v,i)=>barre(218+14*i,170,10,13*v,i===5?O:M)),
      q(109,90,'1 dé',B,16),q(299,77,'2 dés',M,16),q(63,190,'1',S),q(156,190,'6',S),q(224,190,'2',S),q(363,190,'12',S)),[211,83,165,91]),
  f('histogramme-classes-inegales',stat,'Comparer des aires quand les classes sont inégales','histogramme à classes de largeur inégale|densité d’effectif et aire des rectangles',
    'Une classe de largeur 1 contient quatre cas ; une classe de largeur 2 en contient aussi quatre. Les hauteurs de densité d’effectif sont 4 et 2. Les aires sont égales.',
    'Effectif = largeur de classe × hauteur de densité.',j(
      chart(55,172,365,75,'valeur'),r(74,85,78,87,Z,M,0),r(152,128.5,156,43.5,Z,O,0),
      grille(74,85,2,4,39,21.75),grille(152,128.5,4,2,39,21.75),q(112,113,'4',M,16),q(231,153,'4',O,16),
      q(75,193,'0',S),q(152,193,'1',S),q(308,193,'3',S),q(250,95,'aires égales',B,16)),[71,79,242,99]),
  f('cdf-empirique-sauts',stat,'La proportion cumulée saute aux valeurs observées','fonction de répartition empirique par sauts|courbe ECDF avec valeurs égales',
    'Dans l’échantillon 1, 2, 2, 4, la part des valeurs au plus égales à x saute de 1/4 à 3/4 en x = 2. Les deux observations égales produisent un seul saut plus grand.',
    'Chaque observation ajoute 1/4, y compris un doublon.',j(
      chart(47,175,380,67,'x'),p('M49 175h67m0-24h63m0-49h122m0-25h64',B,2.7),
      [[116,175,151],[179,151,102],[301,102,77]].map(([x,y,Y])=>j(tiret(x,y,x,Y,L),d(x,y,3.5,Z,B),d(x,Y,3.9,M))),
      q(116,194,'1',S),q(179,194,'2',O),q(302,194,'4',S),q(254,141,'2 valeurs égales',O,14)),[171,93,21,69],[179,151,179,102]),
  f('erreur-type-moyenne',stat,'La moyenne estimée fluctue moins que les individus','erreur type de la moyenne et écart type|écart type de la moyenne sur des mesures indépendantes',
    'Pour des mesures indépendantes avec écart type commun σ, l’écart type de la moyenne de n mesures est σ/√n. Passer de 4 à 16 mesures divise donc cette erreur type par deux, sans changer σ des mesures.',
    'La précision d’une moyenne ne décrit pas chaque mesure.',j(
      ln(56,144,371,144,L,1.6),tiret(213,77,213,184,O),
      bande(69,357,91,B),bande(141,285,133,M),bande(177,249,171,O),
      q(110,80,'un individu',B),q(308,123,'n = 4',M),q(293,170,'n = 16',O),q(213,198,'μ',O,16)),[135,119,156,63]),
  f('residus-moindres-carres',stat,'Mesurer des résidus verticaux, pas perpendiculaires','résidus verticaux de la régression linéaire|somme des carrés des résidus de prédiction',
    'En régression ordinaire de y sur x, le résidu relie une observation à sa prédiction de même x. Le critère ajuste la droite pour minimiser la somme des carrés de ces écarts verticaux, pas des distances perpendiculaires.',
    'Garder l’abscisse, puis comparer les ordonnées.',j(
      axes(45,182,289,73),ln(62,166,258,92,B,2.4),
      [[78,160,174],[126,142,116],[176,123,142],[227,104,91]].map(([x,y,Y])=>j(ln(x,y,x,Y,O,2.4),d(x,Y,4,M))),
      q(330,118,'y − ŷ',O,19),q(327,169,'écart vertical',S,13),a(288,120,245,111,O)),[117,106,117,45]),
  f('boite-paires-appariees',stat,'Lire le changement au sein de chaque paire','comparaison avant après par données appariées|différences individuelles pour mesures appariées',
    'Les mêmes appareils sont mesurés avant et après un réglage. L’appareil bleu gagne une unité, l’orange en perd deux et le vert en gagne deux. Une comparaison appariée conserve l’identité lors du calcul des écarts.',
    'Un segment relie les deux mesures du même appareil.',j(
      ln(113,72,113,170,L,1.4),ln(263,72,263,170,L,1.4),
      [[114,92,263,77,B],[114,111,263,141,O],[114,164,263,134,M]].map(([x,y,X,Y,z])=>j(ln(x,y,X,Y,z,2.5),d(x,y,4,z),d(X,Y,4,z))),
      q(113,196,'avant',S),q(264,196,'après',S),q(326,83,'+1',B,15),q(347,129,'+2',M,15),q(319,164,'−2',O,15)),[107,68,166,104]),
];
