import { composer, j, q, p, r, d, a, ln, pts, pl, axes, bande, grille, tiret, aire, M, B, O, S, Z, L, R, P } from './figures.mjs';
const f=composer('maths','Mathématiques','Mathématiques — approfondissements',M);
const num='Analyse numérique', ana='Limites et dérivation', int='Intégration', mul='Calcul à plusieurs variables', seq='Suites et séries', ode='Équations différentielles';
const courbe=(P,f,l,h,col=B,steps=56)=>pts(Array.from({length:steps+1},(_,i)=>{const x=l+(h-l)*i/steps;return P(x,f(x));}),col,2.1);
const points=(P,pairs,col=M,rad=3.8)=>j(pairs.map(v=>d(...P(...v),rad,col)));
const seg=(P,x,y,X,Y,col=M,w=2)=>ln(...P(x,y),...P(X,Y),col,w);
const guide=(P,x,y,X,Y,col=L)=>tiret(...P(x,y),...P(X,Y),col);
const P1=(x,y)=>[75+67*x,175-27*y]; // x²−2, départ 2, racine √2, Newton vers 1,5
const P2=(x,y)=>[58+72*x,177-28*y];
const P3=(x,y)=>[62+214*x,174-89*y];
const P4=(x,y)=>[55+62*x,178-31*y];
const P5=(x,y)=>[54+83*x,179-43*y];
const P6=(x,y)=>[59+66*x,182-34*y];
export default [
 f('newton-tangente-zero',num,'Remplacer la courbe par sa tangente pour approcher un zéro','itération de Newton par tangente à une racine|méthode de Newton Raphson avec pente non nulle',
  'Pour f(x)=x²−2 au point x=2, la hauteur vaut 2 et la pente 4. La tangente touche l’axe à x=2−2/4=1,5, une première approximation de √2.',
  'Lire le zéro de la tangente, pas celui de la courbe.',j(axes(56,175,300,74),courbe(P1,x=>x*x-2,.98,2.25),seg(P1,1.25,-1,2.31,3.24,O,2.35),
    points(P1,[[2,2],[1.5,0]],O),guide(P1,2,2,2,0),q(209,195,'2',B),q(163,195,'1,5',O),q(340,124,'f′(2) = 4',O,16)),[158,77,76,103],[209,121,175.5,175]),
 f('secante-deux-iteres',num,'Approcher une pente avec les deux derniers points','méthode de la sécante pour un zéro|itération par droite passant par deux points de la courbe',
  'Dans l’algorithme de la sécante, les deux dernières approximations donnent deux points du graphe. Le zéro de leur droite remplace la dernière approximation. Une dérivée explicite n’est pas nécessaire.',
  'Deux points, puis l’intersection de leur droite avec l’axe.',j(axes(48,170,327,64),courbe((x,y)=>[62+59*x,170-22*y],x=>x*x-2,.74,2.52,B),ln(113,200.95,204,99.15,O,2.1),
    d(121,192,4,B),d(180,126,4,B),d(140.67,170,4.3,O),q(87,156,'ancien 1',B,13),q(220,111,'ancien 2',B,13),q(233,193,'étape suivante',O,13)),[115,117,77,84],[180,126,140.67,170]),
 f('dichotomie-fonction-signes',num,'Garder un encadrement où le signe change','dichotomie continue avec signes opposés|encadrement d’un zéro par le milieu de l’intervalle',
  'Si une fonction continue a des signes opposés aux bornes, il y a un zéro entre elles. Tester le milieu permet de ne garder qu’une moitié qui préserve le changement de signe, sauf si le milieu est déjà un zéro.',
  'Un intervalle deux fois plus court, toujours un signe de chaque côté.',j(a(51,142,380,142,L),p('M73 172l282-75',B,2.2),
    [[73,172,R],[214,134,M],[355,97,M]].map(([x,y,z])=>j(d(x,y,4,z),tiret(x,y,x,193,L))),
    bande(73,214,184,O),q(77,202,'a',R,14),q(214,202,'milieu',M,14),q(355,201,'b',S,14),q(155,100,'garder [a, milieu]',O,15)),[65,128,157,66]),
 f('taylor-cos-ordre-deux',ana,'Suivre la courbure près d’un point sans copier toute la fonction','polynôme de Taylor d’ordre deux du cosinus|approximation locale de cosinus par une parabole',
  'Près de 0, cos(x) est approché par 1−x²/2. Les valeurs, dérivées premières et dérivées secondes coïncident en 0. Plus loin de ce point, les deux graphes s’écartent.',
  'Même valeur, même pente et même courbure locale en 0.',j(
    axes(164,151,294,68),ln(46,151,164,151,L,1.2),courbe((x,y)=>[164+48*x,151-48*y],Math.cos,-2.1,2.1,B),
    courbe((x,y)=>[164+48*x,151-48*y],x=>1-x*x/2,-2,2,O),d(164,103,4.3,M),q(325,96,'cos(x)',B,16),q(333,153,'1 − x²/2',O,16),q(163,179,'0',S)),[126,91,78,38]),
 f('difference-centree',num,'Comparer deux points autour du point de dérivation','différence finie centrée pour une dérivée|approximation de pente par points symétriques',
  'Pour f(x)=x², autour de x=1 avec h=1/2, la différence centrée utilise f(1,5)−f(0,5) sur une largeur de 1. Elle donne exactement 2 dans cet exemple, sans cette garantie pour une autre fonction.',
  'Les deux lectures sont à égale distance du centre.',j(axes(...P2(0,0),266,66),courbe(P2,x=>x*x,0,1.9),
    seg(P2,.5,.25,1.5,2.25,O),points(P2,[[.5,.25],[1.5,2.25]],O),guide(P2,1,0,1,1),guide(P2,.5,.25,.5,0),guide(P2,1.5,2.25,1.5,0),
    bande(94,166,189,O),q(131,203,'2h',O,12),q(320,115,'Δf / (2h)',M,16),q(326,158,'centre x = 1',S,13)),[85,102,91,93],[94,170,166,114]),
 f('theoreme-rolle',ana,'Revenir à la même hauteur impose une tangente horizontale','théorème de Rolle avec valeurs égales aux bornes|pente nulle entre deux niveaux égaux',
  'Si f est continue sur [a,b], dérivable à l’intérieur et f(a)=f(b), sa dérivée s’annule au moins une fois à l’intérieur. Le sommet montré en est un exemple ; il peut y avoir plusieurs points stationnaires.',
  'Les bornes sont au même niveau ; il existe une pente nulle.',j(
    p('M63 163Q126 65 187 93T353 163',B,2.4),ln(63,163,353,163,L,1.4),d(63,163,4,B),d(353,163,4,B),
    ln(110,86.78,213,86.78,O,2.3),d(160.17,86.78,4,O),tiret(160.17,92,160.17,169,L),q(63,187,'a',B),q(353,187,'b',B),q(163,74,'pente nulle',O,14)),[105,76,116,26]),
 f('accroissements-finis-secante',ana,'Retrouver la pente moyenne en une tangente','théorème des accroissements finis pour une pente|tangente parallèle à la sécante sur un intervalle',
  'Pour f(x)=x² entre 1 et 3, la pente moyenne est (9−1)/(3−1)=4. La tangente en x=2 a la même pente. La continuité et la dérivabilité demandées dans le théorème assurent une telle égalité.',
  'La tangente et la sécante ont même pente, pas même position.',j(
    axes(40,185,309,64),courbe((x,y)=>[53+66*x,189-10*y],x=>x*x,.45,3.2),
    ln(119,179,251,99,O,2.2),ln(110,194.45,244,113.24,M,2.2),d(185,149,4.5,M),d(119,179,4,O),d(251,99,4,O),
    q(290,89,'sécante',O),q(322,142,'tangente',M),q(185,195,'x = 2',S,14)),[107,95,153,103]),
 f('limite-epsilon-delta',ana,'Forcer la sortie dans une bande en resserrant l’entrée','définition de limite epsilon delta|fenêtre d’entrée pour une tolérance sur la limite',
  'Pour f(x)=2x près de 1, choisir δ=ε/2 suffit : si la distance de x à 1 est inférieure à δ, celle de f(x) à 2 est inférieure à ε. La valeur au point lui-même n’est pas requise.',
  'Pour toute tolérance verticale, fournir une plage horizontale.',j(
    r(42,118,250,22,Z,L,0),r(139,73,68,107,'none',B,0),p('M43 170l246-78',M,2.2),
    d(173,129,4,O),q(168,198,'x₀ ± δ',B,15),q(343,134,'L ± ε',O,17),tiret(139,118,139,175,B),tiret(207,118,207,175,B),
    tiret(207,140,294,140,O),tiret(207,118,294,118,O)),[134,102,79,58]),
 f('discontinuite-prolongeable',ana,'Un trou n’empêche pas une limite finie','discontinuité amovible par prolongement continu|trou de fonction avec même limite à droite et à gauche',
  'Pour x≠1, (x²−1)/(x−1)=x+1. Le graphe est une droite privée du point (1,2). Donner la valeur 2 en x=1 construit un prolongement continu.',
  'Il manque un seul point ; la limite des deux côtés vaut 2.',j(
    axes(51,174,307,73),ln(51,146,291,90,B,2.5),tiret(171,118,171,176,L),d(171,118,6,Z,O),q(170,194,'1',S,14),
    a(129,95,160,113,O),a(209,138,182,122,M),q(320,159,'valeur 2',O,16)),[122,86,96,62]),
 f('oscillation-sans-limite',ana,'Une amplitude persistante peut empêcher toute limite','sinus de un sur x au voisinage de zéro|oscillation divergente avec fréquence croissante',
  'Quand x tend vers 0 par valeurs positives, sin(1/x) passe encore par 1 et −1 le long de deux suites. Une oscillation de plus en plus serrée n’implique pas une valeur limite.',
  'Les deux hauteurs extrêmes reviennent arbitrairement près de zéro.',j(
    axes(65,132,351,70),courbe((x,y)=>[65+680*x,132-44*y],x=>Math.sin(1/x),.011,.4,B,640),
    tiret(64,88,316,88,O),tiret(64,176,316,176,O),q(49,91,'1',O,13),q(44,179,'−1',O,13),q(345,111,'sin(1/x)',B,15)),[66,82,84,101]),
 f('derivee-partielle-coupe',mul,'Geler une variable pour lire la pente de l’autre','dérivée partielle par coupe de surface|direction x avec variable y maintenue constante',
  'Pour f(x,y)=x²+y, couper à y=1 donne une parabole en x décalée de 1. Sa pente en x vaut 2x. La dérivée selon y ne se lit pas dans cette même coupe.',
  'La coupe choisie immobilise y.',j(
    pl([[47,172],[223,172],[293,120],[117,120]],B,1.55,Z),p('M75 151Q150 105 235 151m-121-27q65-48 144-1',L,1.6),
    p('M90 144Q173 178 256 83',M,2.6),p('M178 139l64-47',O,1.8),d(204,120,4,O),q(80,198,'y fixé à 1',M,14),q(317,115,'coupe en x',M,15),q(319,167,'pente 2x',O,14)),[170,85,94,62]),
 f('gradient-ligne-niveau',mul,'Le gradient coupe une ligne de niveau à angle droit','gradient perpendiculaire aux lignes de niveau|courbe de niveau et direction de croissance maximale locale',
  'Pour f(x,y)=x²+y², une ligne de niveau est un cercle centré. En un point non nul, le gradient (2x,2y) pointe vers l’extérieur. Le déplacement tangent ne change pas f au premier ordre.',
  'Tangent : variation première nulle ; gradient : croissance.',j(
    d(158,136,62,'none',L),d(158,136,42,'none',B),d(158,136,22,'none',L),d(158,136,3.6,B),
    a(200,136,284,136,M),ln(200,86,200,179,O,1.9),p('M200 125h11v11',O,1.5),d(200,136,4.5,M),
    q(319,115,'gradient',M,15),q(235,194,'tangente',O,14)),[193,84,96,100],[200,136,260,136]),
 f('derivee-directionnelle-produit',mul,'Prendre la partie du gradient dans une direction donnée','dérivée directionnelle par produit scalaire du gradient|gradient projeté sur un vecteur direction unitaire',
  'Pour ∇f=(3,4) et la direction unitaire (1,0), la pente dans cette direction vaut 3. Le gradient entier a une norme 5, mais ce n’est pas la pente pour tous les déplacements.',
  'La direction choisie doit être de longueur un.',j(
    axes(57,179,336,73),a(57,179,150,83,M),a(57,179,219,179,B),tiret(150,85,150,176,O),
    d(150,179,5,O),q(197,89,'(3, 4)',M,16),q(150,199,'3',O,16),q(295,158,'direction x',B,15)),[142,81,17,104],[150,83,150,178]),
 f('hessienne-point-selle',mul,'Un point stationnaire peut monter dans un sens et descendre dans l’autre','hessienne indéfinie et point selle|test des courbures opposées en un point stationnaire',
  'Pour f(x,y)=x²−y², le gradient s’annule à l’origine. Sur l’axe x on monte des deux côtés, sur l’axe y on descend. La hessienne a les valeurs 2 et −2 : le point n’est pas un minimum ni un maximum.',
  'Deux coupes, deux courbures de signe opposé.',j(
    p('M49 77Q168 211 288 77',M,2.6),p('M75 185Q171 101 265 185',O,2.6),d(169,144,4.4,B),tiret(48,144,298,144,L),
    q(334,92,'coupe x',M,14),q(334,186,'coupe y',O,14),q(199,124,'0',B,14)),[82,101,178,85]),
 f('lagrange-tangence-contrainte',mul,'La meilleure courbe atteignable touche la contrainte','multiplicateurs de Lagrange avec tangence|gradients parallèles sous une contrainte régulière',
  'Pour maximiser x+y sur le cercle unité, les niveaux sont des droites parallèles. Le dernier niveau qui coupe le cercle le touche au point (1/√2,1/√2). Les deux gradients sont alignés à ce point.',
  'Au point régulier, les deux directions normales coïncident.',j(
    d(156,133,56,Z,B),ln(106,91,217,202,L,1.3),ln(130,69,257,196,L,1.3),ln(174,71.8,302,199.8,M,2.1),
    d(195.6,93.4,5,O),a(196,93,220,69,O),q(311,102,'x+y maximal',O,15),q(295,169,'niveau tangent',M,14)),[144,64,96,55]),
 f('riemann-tirage-superieur-inferieur',int,'Encadrer une aire par des rectangles intérieurs et extérieurs','sommes de Darboux pour fonction croissante|encadrement de Riemann par rectangles inférieurs et supérieurs',
  'Pour une fonction croissante et positive sur chaque sous-intervalle, la hauteur de gauche donne un rectangle inférieur, celle de droite un supérieur. Les deux sommes encadrent l’aire.',
  'Les hauteurs sont choisies aux deux bords.',j(
    axes(52,182,304,68),[0,1,2,3].map(i=>j(r(62+50*i,180-19*(i+1),50,19*(i+1),Z,M,0),r(62+50*i,180-19*(i+2),50,19,'#544755',O,0))),
    ln(62,161,263,85,B,2.3),q(334,95,'supérieur',O,14),q(333,147,'inférieur',M,14)),[58,79,209,105]),
 f('quadrature-trapezes',num,'Relier les points avant d’estimer l’aire','quadrature par trapèzes composés|intégrale approchée sous des segments successifs',
  'Les trapèzes suivent les valeurs aux deux extrémités. Sous x² entre 0 et 2 avec un pas de 1, leurs aires valent 1/2 et 5/2. Le total 3 dépasse l’aire exacte 8/3.',
  'Le bord supérieur est un segment, pas une marche.',j(
    axes(...P4(0,0),281,65),pl([P4(0,0),P4(1,1/1.2),P4(1,0)],M,1.7),pl([P4(1,0),P4(1,1/1.2),P4(2,4/1.2),P4(2,0)],O,1.7),
    courbe((x,y)=>P4(x,y/1.2),x=>x*x,0,2,B),points(P4,[[1,1/1.2],[2,4/1.2]],B),q(119,196,'1',S),q(180,196,'2',S),q(316,96,'approx. : 3',O,16),q(319,156,'exact : 8/3',B,16)),[51,67,132,116]),
 f('quadrature-simpson',num,'Intégrer une parabole passant par trois valeurs','méthode de quadrature de Simpson|poids un quatre un pour intégration de Simpson',
  'Sur une plage de largeur 2h, Simpson prend les deux extrémités et le milieu aux poids 1, 4 et 1, puis multiplie leur somme par h/3. Pour x² sur [0,2], cela donne exactement 8/3.',
  'Trois lectures équiparties ; le milieu reçoit le poids 4.',j(
    axes(47,173,267,68),aire((x,y)=>[61+69*x,173-22*y],x=>x*x,0,2,M),courbe((x,y)=>[61+69*x,173-22*y],x=>x*x,0,2,B),
    ln(130,151,130,174,O,1.8),points((x,y)=>[61+69*x,173-22*y],[[0,0],[1,1],[2,4]],O),
    [61,130,199].map((x,i)=>q(x,195,['×1','×4','×1'][i],i===1?O:S,14)),q(303,109,'× h/3',M,18),q(322,169,'parabole',S,16)),[53,137,157,62]),
 f('longueur-arc-cordes',int,'Approcher une longueur courbe par des cordes','longueur d’arc par polygone inscrit|approximation de longueur par segments plus courts',
  'Sur un quart de cercle unité, la corde unique mesure √2. En coupant l’angle en deux et en additionnant deux cordes, on obtient 4 sin(π/8), plus proche de la longueur π/2.',
  'Le raffinement suit mieux l’arc que la corde unique.',j(
    p('M78 181V78M78 181h104',L,1.4),p('M78 78a103 103 0 0 1 103 103',B,2.4),
    ln(78,78,181,181,L,2),pts([[78,78],[150.83,108.17],[181,181]],M,2.3),
    d(150.83,108.17,4.5,O),q(241,103,'arc : π/2',B,16),q(294,157,'deux cordes',M,15),q(261,193,'une corde : √2',S,14)),[73,73,119,114],[78,78,150.83,108.17,181,181]),
 f('integrale-impropre-borne',int,'Une hauteur infinie peut donner une aire finie','intégrale impropre avec singularité intégrable|aire sous un sur racine de x près de zéro',
  'Sous 1/√x entre ε et 1, l’aire vaut 2−2√ε. Quand ε tend vers 0, la hauteur près de 0 diverge mais cette aire tend vers 2. La coupure ε fait partie de la définition.',
  'L’aire totale est la limite des aires tronquées.',j(
    axes(48,176,354,66),aire((x,y)=>[48+191*x,176-18*y],x=>1/Math.sqrt(x),.065,1,M),courbe((x,y)=>[48+191*x,176-18*y],x=>1/Math.sqrt(x),.03,1.18,B),
    d(60.4,105.4,4,O),q(65,198,'ε',O,15),q(239,197,'1',S,14),q(306,116,'aire → 2',M,17)),[54,100,191,82]),
 f('serie-harmonique-groupes',seq,'Grouper les termes décroissants ne suffit pas à les sommer','divergence de la série harmonique par paquets|groupement par puissances de deux de la série harmonique',
  'Dans chaque paquet d’indices de 2ᵏ à 2ᵏ⁺¹−1, il y a 2ᵏ termes d’au moins 1/2ᵏ⁺¹. Chaque paquet ajoute donc au moins 1/2. Les termes tendent vers zéro, mais la somme ne se stabilise pas.',
  'Une nouvelle demi-unité au moins par paquet entier.',j(
    [1,2,3,4,5,6,7].map((v,i)=>r(46+30*i,164-78/v,24,78/v,Z,i%2?M:B,1)),
    bande(75,129,182,O),bande(136,249,182,O),q(103,202,'≥ ½',O,13),q(191,201,'≥ ½',O,13),q(332,109,'et ainsi',S,15),q(331,136,'de suite…',S,15),a(252,162,330,162,M)),[71,169,182,31]),
 f('serie-telescopique',seq,'Dans une somme télescopique, les termes intérieurs s’annulent','somme télescopique par différences successives|annulation des termes intérieurs d’une série télescopique',
  'Le terme 1/[n(n+1)] s’écrit 1/n−1/(n+1). Dans la somme de n=1 à N, chaque terme intérieur apparaît deux fois avec des signes contraires ; il reste 1−1/(N+1).',
  'Seuls le premier plus et le dernier moins restent.',j(
    r(37,100,347,42,Z,L,3),[65,121,174,233,286,354].map((x,i)=>q(x,127,['1','−½','+½','−⅓','+⅓','−¼'][i],i===0||i===5?M:B,19)),
    p('M121 98v-14h53v14m59 44v21h53v-21',O,1.8),q(151,75,'annulés',O,13),q(258,185,'annulés',O,13),d(65,146,3.8,M),d(354,146,3.8,M)),[112,80,185,91]),
 f('convergence-simple-non-uniforme',seq,'La convergence point par point peut laisser une zone en retard','fonctions puissance convergentes non uniformément|contre exemple de convergence uniforme par puissances de x',
  'Sur [0,1], xⁿ tend vers 0 pour x<1 et vaut toujours 1 à x=1. Près de 1 à gauche l’écart à la limite reste proche de 1 pour tout n ; la convergence n’est pas uniforme.',
  'La zone de retard se rétrécit mais reste haute.',j(
    axes(...P3(0,0),311,70),tiret(...P3(1,0),...P3(1,1),L),[2,6,18].map((n,i)=>courbe(P3,x=>x**n,0,1,[B,P,M][i])),
    d(...P3(1,0),4,Z,O),d(...P3(1,1),4,O),q(276,195,'1',O,14),q(332,110,'xⁿ',M,19),q(332,158,'x < 1',S,14)),[233,77,52,104]),
 f('jacobien-petit-parallelogramme',mul,'Le jacobien donne le facteur d’aire au premier ordre','déterminant du jacobien et aire locale|petit rectangle transformé par une application différentiable',
  'Près d’un point régulier, l’application est approchée par sa différentielle. Un petit rectangle devient au premier ordre un parallélogramme ; l’aire est multipliée approximativement par la valeur absolue du déterminant du jacobien.',
  'Facteur local d’aire : |det J|.',j(
    grille(52,95,3,3,23),r(75,119,23,23,Z,O,1),a(145,133,207,133,M),
    p('M224 93Q296 72 372 121m-147 28q77-24 144 23m-111-90q-27 40-9 82m59-84q-25 42-9 92',L,1.6),
    pl([[254,116],[299,104],[289,146],[246,159]],O,2.1,Z),d(270,131,4,O),q(313,197,'localement linéaire',M,13)),[239,99,68,68]),
 f('substitution-integrale-bornes',int,'Changer la variable, les longueurs et les bornes ensemble','changement de variable et bornes en intégration|substitution u égale x carré avec différentiel',
  'Dans l’intégrale de 2x exp(x²) de 1 à 2, poser u=x² donne du=2x dx. Les bornes en u deviennent 1 et 4 ; l’intégrale est alors exp(4)−exp(1).',
  'Recalculer les bornes après avoir transformé le différentiel.',j(
    ln(58,94,352,94,B,1.6),ln(58,166,352,166,M,1.7),bande(93,239,94,B),bande(93,324,166,M),
    a(94,107,94,150,O),a(239,107,321,155,O),q(91,79,'1',B,15),q(240,79,'2',B,15),q(91,196,'1',M,15),q(325,197,'4',M,15),q(165,143,'u = x²',O,16)),[84,102,249,71]),
 f('aire-entre-courbes',int,'L’épaisseur à sommer est la différence de deux courbes','aire entre deux graphes avec intégrale de différence|tranches verticales entre x et x carré',
  'Entre 0 et 1, x est au-dessus de x². Une tranche verticale a une hauteur x−x², et l’aire totale vaut 1/2−1/3=1/6.',
  'Sommer les écarts verticaux seulement là où l’ordre est connu.',j(
    axes(...P3(0,0),308,68),pl([...Array.from({length:30},(_,i)=>P3(i/29,(i/29)**2)),P3(0,0)],B,1.85,'#294451'),courbe(P3,x=>x,0,1,M),
    [0.21,.42,.63,.78].map(x=>seg(P3,x,x*x,x,x,O,1.5)),q(318,91,'x',M,17),q(318,125,'x²',B,17),q(329,184,'aire 1/6',O,15)),[103,100,142,65]),
 f('euler-explicite-edo',ode,'Avancer d’un pas sur la pente connue','méthode d’Euler explicite en équation différentielle|première pente dans Euler explicite',
  'Pour y′=y avec y(0)=1 et h=1/2, Euler explicite avance de 1/2×1 puis de 1/2×1,5. On obtient y(1) ≈ 2,25, alors que la solution exacte est exp(1).',
  'La pente de départ est gardée pendant chaque pas.',j(
    axes(47,183,320,68),courbe((x,y)=>[61+184*x,182-32*y],Math.exp,0,1.22,B),
    pts([[61,150],[153,134],[245,110]],M,2.5),d(61,150,4,M),d(153,134,4,O),d(245,110,4,M),
    tiret(153,139,153,183,L),q(156,200,'h = ½',O,14),q(324,101,'2,25 par Euler',M,14),q(328,150,'exp(1) exact',B,14)),[52,104,202,54],[61,150,153,134,245,110]),
 f('edo-equilibre-stable',ode,'Des trajectoires proches peuvent revenir vers l’équilibre','équilibre asymptotiquement stable en équation différentielle|portrait de phase de la relaxation vers un niveau',
  'Pour y′=−(y−2), les solutions au-dessus de 2 diminuent et celles en dessous augmentent. Les écarts sont multipliés par exp(−t), donc les trajectoires convergent vers l’équilibre 2.',
  'Les deux sens de variation ramènent au même niveau.',j(
    axes(45,191,355,67),tiret(48,136,374,136,O),courbe((t,y)=>[51+75*t,136-44*y],t=>1.35*Math.exp(-t),0,3.9,B),
    courbe((t,y)=>[51+75*t,136-44*y],t=>-.95*Math.exp(-t),0,3.9,M),q(328,118,'y = 2',O,17),a(100,89,100,109,B),a(124,176,124,154,M)),[70,81,85,100]),
 f('integrale-par-parties-produit',int,'Partager l’accroissement d’un produit en deux intégrales','intégration par parties et règle du produit|terme de bord et intégrale échangée',
  'La règle (uv)′ = u′v + uv′ intégrée sur un intervalle donne ∫u dv = [uv] − ∫v du. Dans le dessin, deux bandes représentent les variations du produit, à un petit terme croisé près.',
  'Le produit aux deux bords ne doit pas être oublié.',j(
    r(59,110,137,76,Z,B,0),r(59,86,137,24,Z,M,0),r(196,110,44,76,Z,O,0),r(196,86,44,24,Z,L,0),
    q(129,154,'u v',B,19),q(127,104,'u dv',M,14),q(218,149,'v du',O,13),q(320,102,'[uv]',B,19),q(317,151,'− ∫v du',O,17)),[53,80,190,112]),
 f('integrale-prim-variation',int,'La pente d’une aire accumulée suit sa hauteur locale','théorème fondamental intégrale à borne variable|dérivée d’une aire accumulée sous une fonction continue',
  'Si A(x)=∫ de a à x de f, prolonger la plage de h ajoute une bande d’aire proche de f(x)h. Pour f continue, A′(x)=f(x), même quand l’aire ajoutée est algébriquement négative.',
  'Une nouvelle bande, divisée par sa largeur, révèle la hauteur.',j(
    axes(...P5(0,0),287,68),aire(P5,x=>.6+.35*x+.19*x*x,0,1.4,B,Z),aire(P5,x=>.6+.35*x+.19*x*x,1.4,1.76,O,'#514451'),
    courbe(P5,x=>.6+.35*x+.19*x*x,0,2.25,M),bande(170,200,190,O),q(186,203,'h',O,13),q(324,107,'A′(x) = f(x)',M,17),q(322,159,'bande ajoutée',O,14)),[165,107,41,86]),
 f('suite-recurrence-geometrique-somme',seq,'Additionner une suite de parts qui se contractent','somme de série géométrique par décalage|différence entre somme géométrique et terme d’une suite',
  'Pour 1+1/2+1/4+…, le reste après les n premiers termes est 2×(1/2)ⁿ. Le total s’approche de 2, même si le terme général tend vers zéro. La surface encore vide code le reste.',
  'La somme tend vers 2 ; les termes seuls tendent vers 0.',j(
    r(52,83,304,90,Z,B,2),r(52,83,152,90,'#25475b',B,1),r(204,83,152,45,'#294e55',M,1),r(204,128,76,45,'#43435b',P,1),
    r(280,128,76,22.5,'#514554',O,1),q(127,135,'1',B,22),q(280,113,'½',M,19),q(241,155,'¼',P,17),q(319,146,'⅛',O,14),
    q(319,194,'reste',S,13),d(319,162,3.8,O)),[198,77,163,102]),
 f('integration-tranches-signe',int,'Une intégrale signée peut annuler deux aires','intégrale algébrique avec régions de signes opposés|différence aire géométrique et intégrale signée',
  'Pour f(x)=x−1 sur [0,2], le triangle sous l’axe contribue −1/2 et celui au-dessus +1/2. L’intégrale de f est 0, alors que l’aire totale entre la droite et l’axe vaut 1.',
  'Additionner les contributions avec leur signe.',j(
    axes(...P6(0,1),333,70),ln(59,148,59,194,L,1.2),pl([[59,148],[59,182],[125,148]],R,1.8,Z),pl([[125,148],[191,114],[191,148]],M,1.8,Z),
    ln(59,182,191,114,B,2.2),q(82,141,'−½',R,15),q(177,169,'+½',M,15),q(303,103,'∫ f = 0',B,17),q(319,189,'aire : 1',O,15)),[54,109,145,81]),
];
