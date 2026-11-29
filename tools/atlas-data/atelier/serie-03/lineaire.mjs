import { composer, j, q, c, p, r, d, a, ln, pl, pts, tiret, axes, rond, grille, M, B, O, S, Z, L, R, P } from './figures.mjs';
const f=composer('maths','Mathématiques','Mathématiques — approfondissements',M);
const la='Algèbre linéaire', aff='Transformations et coordonnées';
const vec=(x,y,X,Y,col,lab,lx=X,ly=Y-9)=>j(a(x,y,X,Y,col),lab&&q(lx,ly,lab,col,14));
const matrice=(x,y,rows,col=B,dx=36,dy=28)=>{
  const W=rows[0].length*dx,H=rows.length*dy;
  return j(p(`M${x+5} ${y}h-5v${H}h5m${W-10} 0h5v${-H}h-5`,col,1.5),
    rows.map((row,i)=>row.map((v,u)=>q(x+(u+.5)*dx,y+(i+.65)*dy,String(v),col,15))));
};
const elliptique=(x,y,U,V,col=M)=>pl(Array.from({length:72},(_,i)=>{
  const a=Math.PI*i/36;return [x+U[0]*Math.cos(a)+V[0]*Math.sin(a),y-U[1]*Math.cos(a)-V[1]*Math.sin(a)];
}),col,1.9,Z);
export default [
 f('matrice-images-base',la,'Les colonnes indiquent où vont les axes de base','colonnes de la matrice images de la base|lire les vecteurs de base transformés dans une matrice',
  'La première colonne (2,1) est l’image de e₁ ; la deuxième (0,2) est celle de e₂. Pour une application linéaire, connaître ces deux images suffit à déterminer toutes les autres.',
  'Une colonne par vecteur de base.',j(matrice(54,105,[[2,0],[1,2]]),p('M65 96v-8h15m-15 83v7h15',O,1.8),
    a(148,131,179,131,L),axes(203,174,365,73),vec(203,174,291,131,O,'T e₁',316,138),vec(203,174,203,88,M,'T e₂',233,83),
    tiret(291,131,291,174,O),tiret(203,131,291,131,L)),[187,77,117,103],[203,174,291,131]),
 f('cisaillement-plan',aff,'Cisailler un rectangle sans changer son aire','transformation de cisaillement du plan|matrice de cisaillement à aire constante',
  'La règle (x,y) ↦ (x+y,y) déplace d’autant plus vers la droite que y est grand. Les segments horizontaux gardent longueur et cote. Le rectangle devient un parallélogramme de même aire.',
  'Un déplacement différent selon la hauteur.',j(
    r(51,96,78,78,Z,B,0),pl([[232,174],[310,174],[387,96],[309,96]],M,2.2,Z),
    [0,1,2].map(i=>ln(51,116+i*19,129,116+i*19,B,1.25)),[0,1,2].map(i=>ln(367-i*19-78,116+i*19,367-i*19,116+i*19,M,1.25)),
    a(146,134,224,134,O),q(188,115,'x + y',O,16),q(94,196,'avant',B),q(309,196,'après',M)),[226,88,170,95]),
 f('application-affine-origine',aff,'Une application affine peut déplacer l’origine','différence application linéaire et application affine|terme de translation dans une application affine',
  'Ajouter b à Ax envoie 0 sur b. Dans cet exemple, un agrandissement linéaire A double les côtés, puis la translation b déplace tous les sommets du même vecteur.',
  'F(0) = b ; non nul, le déplacement exclut la linéarité.',j(axes(59,180,359,64),pl([[61,178],[101,178],[61,150]],B,1.7),pl([[143,155],[223,155],[143,99]],M,2.15,'#2a4a54'),
    a(60,178,140,155,O),d(143,155,4,O),q(183,143,'A puis + b',M,15),q(105,156,'b',O,15),q(276,186,'F(0) = b',O,16),
    q(309,101,'origine déplacée',S,13)),[55,144,102,43],[60,178,143,155]),
 f('composition-ordre-matrices',la,'Changer l’ordre des transformations change le résultat','non commutativité du produit de matrices|ordre des transformations dans un produit matriciel',
  'Pour v=(1,0), S double x et R tourne de 90 degrés. R(S(v)) donne (0,2), alors que S(R(v)) donne (0,1). Dans RSv, la matrice la plus à droite agit d’abord.',
  'S puis R n’est pas R puis S.',j(
    rond(61,135,'v',B,13),p('M75 135h38v-36h42m-42 36v37h68',L,1.6),
    c(156,86,50,27,'S',O),a(208,99,252,99,O),c(253,86,49,27,'R',B),a(304,99,331,99,M),q(367,104,'(0,2)',M,16),
    c(182,157,49,28,'R',B),a(233,171,276,171,B),c(277,157,42,28,'S',O),q(367,177,'(0,1)',P,16)),[147,81,247,109]),
 f('coordonnees-base-oblique',la,'Des coordonnées comptées le long d’une base oblique','coordonnées dans une base oblique|décomposition d’un vecteur suivant deux vecteurs de base',
  'Avec u=(1,0) et v=(1,1), le point de coordonnées cartésiennes (3,2) s’obtient par u + 2v. Ses coordonnées dans la base (u,v) sont donc (1,2), pas (3,2).',
  'Le couple dépend de la base annoncée.',j(
    axes(65,176,290,68),pts([[65,176],[109,176],[197,116],[153,116],[65,176]],L,1.55),
    vec(65,176,109,176,B,'u',93,198),vec(65,176,109,146,P,'v',86,135),a(109,176,197,116,M),d(197,116,5,M),
    tiret(197,116,197,176,L),q(229,106,'(3,2)',O,15),q(337,145,'u + 2v',M,18),q(340,176,'base (u,v)',S)),[58,108,147,76],[65,176,109,176,153,146,197,116]),
 f('independance-vecteurs',la,'Voir si un troisième vecteur apporte une direction','dépendance linéaire de vecteurs du plan|combinaison linéaire non triviale avec trois vecteurs',
  'Dans le plan, w = u + v ne donne pas une troisième direction indépendante : u + v − w = 0 est une relation avec des coefficients non tous nuls. Ici u et v ne sont pas colinéaires.',
  'Un vecteur constructible à partir des autres n’est pas indépendant d’eux.',j(
    vec(86,176,160,178,B,'u',129,197),vec(86,176,126,104,P,'v',102,111),vec(86,176,200,106,M,'w',215,104),
    tiret(126,104,200,106,L),tiret(160,178,200,106,L),d(86,176,4,B),q(309,123,'u + v − w',O,18),q(309,161,'= 0',M,18)),[80,97,130,88],[86,176,160,178,200,106]),
 f('rang-noyau-projection',la,'Une dimension subsiste, une autre est annulée','théorème du rang et dimension du noyau|projection avec image de dimension un et noyau',
  'L’application (x,y) ↦ (x,0) produit l’axe horizontal ; elle annule exactement les multiples de l’axe vertical. Le rang 1 plus la dimension du noyau 1 redonnent la dimension de départ 2.',
  'Dimension du départ : rang + dimension du noyau.',j(
    axes(120,143,354,71),ln(48,143,350,143,M,3),ln(120,79,120,194,O,3),
    [[177,97],[226,119],[288,83],[327,181],[63,169]].map(([x,y])=>j(d(x,y,3.5,B),a(x,y,x,143,L),d(x,143,3.6,M))),
    q(64,92,'noyau',O,14),q(290,165,'image',M,14),d(120,143,5,O)),[48,74,306,122]),
 f('direction-propre',la,'Un vecteur propre garde sa direction de droite','vecteur propre et direction invariante|action d’une matrice sur un vecteur propre',
  'Pour la matrice diagonale (2,1), l’axe horizontal est multiplié par deux et l’axe vertical reste fixe. Un vecteur oblique ne conserve pas sa direction car ses coordonnées ne sont pas changées proportionnellement.',
  'Le facteur propre multiplie le vecteur entier.',j(
    axes(77,167,333,69),vec(77,167,238,167,M,'2u',251,170),vec(77,165,157,165,B,'u',151,190),
    vec(77,167,77,92,P,'v',54,96),vec(77,167,149,105,L,'w',133,95),vec(77,167,219,105,O,'Aw',244,105),
    tiret(149,105,219,105,L)),[72,89,154,84],[77,167,149,105,219,105]),
 f('calcul-base-propre',la,'Une base propre sépare les facteurs de transformation','diagonalisation dans une base de vecteurs propres|calcul de puissance avec une base propre',
  'Si u et v forment une base avec Au=2u et Av=−v, alors A² appliquée à u+v donne 4u+v. En coordonnées dans cette base, les deux facteurs sont élevés au carré séparément.',
  'Deux applications : ×4 sur u, ×1 sur v.',j(
    p('M90 130v-32h34m-34 32v41h34',L,1.65),rond(66,131,'A²',B,14),
    c(127,84,61,29,'u',B),a(190,98,225,98,M),c(226,84,58,30,'2u',B),a(287,98,318,98,M),c(320,84,61,30,'4u',M),
    c(127,157,61,29,'v',P),a(190,171,222,171,O),c(223,157,58,29,'−v',O),a(285,171,318,171,O),c(320,157,61,29,'v',P),
    q(247,140,'une application à chaque flèche',S,12)),[120,79,267,112]),
 f('bloc-jordan-cisaillement',la,'Une valeur propre répétée ne suffit pas à diagonaliser','bloc de Jordan non diagonalisable|matrice à une seule direction propre avec valeur répétée',
  'La matrice [[1,1],[0,1]] a deux occurrences de la valeur propre 1 mais un seul axe de vecteurs propres : y=0. À hauteur y=1, ses itérations ajoutent une unité à x à chaque pas.',
  'Une seule direction propre malgré la valeur répétée.',j(
    matrice(43,88,[[1,1],[0,1]],B,34,29),axes(150,173,385,74),tiret(153,121,372,121,L),
    [169,226,283,340].map((x,i)=>j(d(x,121,4,O),q(x,104,String(i),O,13))),
    [169,226,283].map(x=>a(x+8,121,x+48,121,M)),ln(154,173,369,173,B,2.4),q(255,194,'seuls vecteurs propres',B,13)),[160,98,190,33],[169,121,226,121,283,121,340,121]),
 f('valeurs-singulieres-ellipse',la,'Un cercle image révèle deux longueurs singulières','valeurs singulières comme axes de l’ellipse image|décomposition SVD du cercle unité en ellipse',
  'Pour une application linéaire réelle de rang deux sur le plan, l’image du cercle unité est une ellipse. Les demi-axes donnent les valeurs singulières, qui suivent en sortie des directions orthogonales.',
  'Lire les deux demi-longueurs, pas les valeurs propres.',j(
    d(84,134,31,Z,B),ln(53,134,115,134,L),ln(84,103,84,165,L),a(134,134,196,134,M),
    elliptique(290,135,[72,32],[-14,31.5]),a(290,135,362,103,O),a(290,135,276,104,P),
    q(365,88,'σ₁',O,16),q(260,93,'σ₂',P,16),q(289,192,'image du cercle',S,14)),[213,83,170,102],[290,135,362,103]),
 f('projection-orthogonale-droite',la,'Le point projeté est le plus proche sur la droite','projection orthogonale sur une droite vectorielle|distance au sous espace et projection perpendiculaire',
  'Si p est la projection orthogonale de x sur une droite, x−p lui est perpendiculaire. Pour un autre point q, le déplacement jusqu’à q ajoute le carré de la distance pq : q est plus éloigné.',
  'La perpendiculaire donne la distance minimale.',j(
    ln(48,175,350,175,B,2),d(181,82,5,M),d(181,175,5,O),d(304,175,4,B),p('M181 82v93m0-11h11v11',M,1.8),
    tiret(181,82,304,175,L),q(180,74,'x',M,14),q(181,196,'p',O,14),q(305,195,'q',B,14),q(263,109,'trajet plus long',S,13)),[170,77,143,109],[181,82,181,175]),
 f('gram-schmidt',la,'Retirer la composante parallèle avant de normaliser','orthogonalisation de Gram Schmidt en dimension deux|soustraction de projection pour construire une base orthogonale',
  'On garde u, puis on retire de v sa projection sur u. Le reste v⊥ est perpendiculaire à u. Si les deux vecteurs de départ sont indépendants, on peut diviser chacun des deux résultats par sa norme.',
  'Soustraire la projection pour garder seulement le reste.',j(
    vec(73,174,228,174,B,'u',236,179),vec(73,174,179,78,P,'v',184,74),tiret(179,79,179,174,O),
    a(76,180,173,180,O),a(73,174,73,79,M),p('M73 162h12v12',M,1.6),tiret(74,78,177,78,L),
    q(124,202,'projection',O,14),q(41,114,'v⊥',M,16),q(315,125,'v − proj(v)',M,16),q(318,161,'puis normaliser',S,13)),[61,71,129,115],[179,174,179,79,73,79]),
 f('factorisation-qr',la,'Deux facteurs pour résoudre un système avec des colonnes orthogonales','factorisation QR avec une matrice triangulaire|décomposer une matrice en facteurs Q et R',
  'Pour A non singulière, Q a des colonnes orthonormales et R est triangulaire supérieure. Dans Ax=b, multiplier par Qᵀ ramène à Rx=Qᵀb, que l’on résout depuis la dernière ligne.',
  'Projections, puis remontée dans le système triangulaire.',j(
    matrice(48,105,[['q₁','q₂'],['│','│']],B,36,28),matrice(154,105,[['r₁₁','r₁₂'],['0','r₂₂']],M,42,28),
    q(83,90,'Q',B,16),q(195,90,'R',M,16),q(136,140,'×',O,16),a(257,132,304,132,O),
    r(317,87,62,94,Z,L,3),p('M328 103h37m-37 26h26m-26 24h15',M,2.7),a(369,165,369,104,O),
    q(348,200,'remontée',O,13)),[304,82,83,107]),
 f('transposee-indices',la,'La transposée échange l’indice ligne et l’indice colonne','transposée d’une matrice rectangulaire|échange des indices dans la transposition matricielle',
  'Une matrice 2×3 devient une matrice 3×2. L’élément 6 en deuxième ligne et troisième colonne arrive en troisième ligne et deuxième colonne. On ne renverse pas l’ordre de lecture à l’intérieur des indices.',
  'aᵢⱼ devient l’élément (j,i).',j(
    matrice(39,94,[[1,2,3],[4,5,6]],B,36,36),matrice(273,79,[[1,4],[2,5],[3,6]],M,43,36),
    r(111,130,36,36,'none',O,2),r(316,151,43,36,'none',O,2),p('M129 169v23h208v-4',O,1.6),a(179,124,243,124,M),
    q(211,104,'(i,j) → (j,i)',S,15)),[105,125,263,71],[129,151,129,193,337,193,337,168]),
 f('elimination-gauss',la,'Combiner deux lignes pour éliminer une inconnue','élimination de Gauss par opération de ligne|triangulariser un système par soustraction de lignes',
  'Le système x+y=4 et 2x−y=2 garde les mêmes solutions si la deuxième équation devient L₂−2L₁. On obtient −3y=−6, puis y=2 et x=2 par remontée.',
  'Modifier aussi la colonne du membre de droite.',j(
    matrice(38,105,[[1,1,4],[2,-1,2]],B,30,31),matrice(267,105,[[1,1,4],[0,-3,-6]],M,36,31),
    ln(99,107,99,164,L,1.3),ln(338,107,338,164,L,1.3),q(193,112,'L₂ − 2L₁',O,16),a(143,140,252,140,O),
    d(285,177,4,O),q(315,196,'x éliminé',M,14)),[262,131,118,53]),
 f('pivot-echange-gauss',la,'Échanger deux lignes pour éviter de diviser par zéro','échange de lignes pour pivot nul|pivotage sur une colonne dans l’élimination de Gauss',
  'Dans une colonne dont l’entrée courante est nulle, une ligne du dessous portant une valeur non nulle peut servir de pivot. Échanger ces deux équations ne change pas l’ensemble de solutions.',
  'Monter une ligne qui fournit un pivot non nul.',j(
    matrice(46,91,[[0,4,8],[2,1,5],[1,1,3]],B,31,33),matrice(278,91,[[2,1,5],[0,4,8],[1,1,3]],M,31,33),
    p('M143 108h39l73 34h13m-125 0h39l73-34h13',O,1.85),d(293,109,12,'none',O),q(209,188,'échange',O,14)),[141,96,168,59],[150,143,182,143,254,108,293,108]),
 f('systeme-incompatible-paralleles',la,'Deux contraintes parallèles peuvent être incompatibles','système linéaire incompatible et droites parallèles|ligne zéro égale non zéro après élimination',
  'Les équations x+y=3 et x+y=5 donnent les mêmes coefficients avec des constantes différentes. Soustraire laisse 0=2. Géométriquement, leurs deux droites ne se rencontrent jamais.',
  'Aucune solution commune aux deux équations.',j(
    axes(51,181,260,66),ln(61,122,136,180,B,2.3),ln(61,82,187,180,O,2.3),
    q(104,98,'5',O,14),q(69,150,'3',B,14),p('M221 105h147v58H221z',R,1.45,Z),q(295,142,'0 = 2',R,20),
    q(310,187,'contradiction',R,14)),[213,96,165,76]),
 f('solutions-particuliere-noyau',la,'Les solutions particulières se déplacent le long du noyau','solution particulière plus noyau|ensemble affine des solutions de Ax égale b',
  'Pour x+2y=4, (4,0) est une solution particulière. Tous les multiples de (−2,1) appartiennent au noyau de x+2y, donc on peut les ajouter sans changer 4. Toutes les solutions s’obtiennent ainsi.',
  'La droite des solutions est parallèle au noyau.',j(
    axes(120,158,383,66),ln(56,137.2,226,192.45,B,2),ln(50,83.25,370,187.25,M,2.4),
    d(280,158,4.6,M),a(280,158,200,132,O),q(309,149,'(4,0)',M,15),q(220,120,'(−2,1)',O,14),
    q(90,186,'noyau',B,13),q(224,93,'x + 2y = 4',M,16)),[189,119,104,51],[280,158,200,132]),
 f('trace-similarite',la,'La trace résiste au changement de base','invariance de la trace par changement de base|trace de matrices semblables',
  'Représenter le même endomorphisme dans une nouvelle base change souvent les coefficients. Mais la somme diagonale reste identique : ici 3+1 et 2+2 donnent tous deux 4.',
  'La trace n’est pas la somme de toutes les cases.',j(
    matrice(61,97,[[3,0],[0,1]],B,41,36),matrice(272,97,[[2,1],[1,2]],M,41,36),
    p('M67 99h29v33H67zm41 36h29v33h-29zm170-36h29v33h-29zm41 36h29v33h-29z',O,1.45),
    a(165,134,246,134,O),q(207,107,'nouvelle base',S,13),q(211,192,'3 + 1 = 2 + 2',O,20)),[57,93,302,82]),
 f('quadratique-definie-positive',la,'Une forme définie positive ne s’annule qu’en zéro','forme quadratique définie positive dans le plan|lignes de niveau d’une forme quadratique positive',
  'Pour Q(x,y)=x²+4y², toute paire non nulle donne une valeur positive. Les niveaux positifs sont des ellipses ; Q=0 donne seulement l’origine.',
  'Des niveaux fermés autour d’un minimum unique.',j(
    elliptique(154,130,[108,0],[0,54],B),elliptique(154,130,[72,0],[0,36],P),elliptique(154,130,[37,0],[0,18.5],M),
    ln(42,130,266,130,L,1.2),ln(154,70,154,191,L,1.2),d(154,130,5,O),q(331,111,'x² + 4y²',B,17),q(326,166,'0 au centre',O,14)),[43,73,224,116]),
 f('symetrique-axes-propres',la,'Une matrice symétrique admet des axes propres orthogonaux','théorème spectral pour une matrice symétrique réelle|orthogonalité de directions propres distinctes',
  'La matrice [[2,1],[1,2]] multiplie (1,1) par 3 et (1,−1) par 1. Ces directions sont perpendiculaires. Plus généralement, on peut choisir une base orthonormale propre pour une matrice symétrique réelle.',
  'Des valeurs distinctes donnent des directions perpendiculaires.',j(
    axes(171,133,277,68),ln(104,200,232,72,B,1.5),ln(109,71,236,198,P,1.5),
    a(171,133,223,81,M),a(171,133,201,163,P),pl([[171,133],[179,125],[187,133],[179,141]],O,1.25,Z),
    d(172,133,3.8,O),q(255,76,'×3',M,15),q(244,180,'×1',P,15),matrice(306,100,[[2,1],[1,2]],B,39,29)),[158,77,102,113]),
 f('produit-vectoriel',la,'Construire une normale orientée au plan de deux vecteurs','produit vectoriel de deux vecteurs non parallèles|normale orientée et produit vectoriel',
  'Dans l’espace orienté, u×v est perpendiculaire au plan de u et v. Sa longueur est l’aire du parallélogramme qu’ils engendrent. Échanger u et v inverse la normale.',
  'La longueur est une aire ; le signe dépend de l’ordre.',j(
    pl([[128,151],[232,158],[315,127],[213,121]],B,2.2,Z),a(128,151,231,158,M),a(128,151,212,121,P),
    a(128,151,128,73,O),tiret(128,151,128,193,L),q(243,179,'u',M,15),q(222,112,'v',P,15),q(165,77,'u × v',O,16),
    d(128,151,4,O),q(331,191,'projection 3D',S,13)),[116,68,36,92],[128,151,128,73]),
 f('complexe-rotation-module',aff,'Multiplier par un complexe tourne et redimensionne','multiplication complexe par module et argument|rotation et agrandissement par multiplication complexe',
  'Multiplier 1+i par 2i donne −2+2i. Le module du multiplicateur est 2 et son argument vaut 90 degrés : la multiplication tourne puis double la distance à l’origine.',
  'Le module multiplie les longueurs, l’argument tourne.',j(
    axes(171,160,289,65),ln(58,160,171,160,L,1.4),a(171,160,207,124,B),a(171,160,99,88,M),
    p('M197 134a36.8 36.8 0 0 0-52 0',O,1.8),q(173,111,'90°',O,15),d(99,88,4.5,M),d(207,124,4.5,B),
    q(73,78,'−2 + 2i',M,15),q(260,123,'1 + i',B,15),q(363,158,'× 2i',O,19)),[93,85,121,83],[207,124,171,160,99,88]),
 f('coordonnees-homogenes-translation',aff,'Représenter une translation avec une coordonnée de plus','translation plane en coordonnées homogènes|matrice trois par trois pour une translation du plan',
  'En représentant (x,y) par (x,y,1), une matrice 3×3 peut ajouter une translation grâce à sa dernière colonne. Avec une dernière coordonnée 0 pour un vecteur de déplacement, cette colonne n’ajoute rien.',
  'Le dernier 1 distingue ici un point d’un déplacement.',j(
    matrice(45,77,[[1,0,2],[0,1,-1],[0,0,1]],B,36,34),p('M118 80h33v98h-33z',O,1.75),matrice(182,77,[[3],[4],[1]],P,42,34),
    a(228,127,267,127,M),matrice(272,77,[[5],[3],[1]],M,42,34),q(340,115,'x + 2',O,14),q(350,150,'y − 1',O,14),
    q(136,199,'translation',O,13)),[113,74,44,111]),
 f('orthogonal-rotation-reflexion',aff,'Les angles restent, mais l’orientation peut changer','transformation orthogonale et signe du déterminant|isométrie linéaire directe et indirecte',
  'Une matrice orthogonale conserve les produits scalaires, donc longueurs et angles. Son déterminant vaut +1 pour une transformation directe et −1 pour une indirecte. Une réflexion renverse l’ordre des sommets.',
  'Même triangle, orientation renversée par réflexion.',j(
    tiret(209,71,209,197,O),pl([[71,159],[147,159],[108,101]],M,2,Z),pl([[347,159],[271,159],[310,101]],B,2,Z),
    [[71,159,'1'],[147,159,'2'],[108,101,'3'],[347,159,'1'],[271,159,'2'],[310,101,'3']].map(([x,y,s])=>rond(x,y,s,x<209?M:B,11)),
    a(126,123,290,123,O),q(106,192,'ordre direct',M,13),q(310,192,'ordre réfléchi',B,13)),[59,88,303,85]),
 f('matrice-inverse-deux-etapes',la,'Composer avec l’inverse défait la transformation','application de la matrice inverse à un vecteur|composition d’une matrice avec son inverse',
  'A:(x,y) ↦ (2x,y) étire l’axe horizontal. A⁻¹ divise cette coordonnée par deux. Appliquer l’inverse après A laisse chaque point inchangé ; une projection qui annule un axe est au contraire non inversible.',
  'Un inverse restitue aussi les informations transformées.',j(
    grille(48,105,2,2,23,26),grille(249,88,2,2,46,26),pl([[48,157],[94,157],[94,105]],B,1.8),pl([[249,140],[341,140],[341,88]],M,1.8),
    a(116,112,229,112,M),a(233,162,110,162,O),q(172,93,'A',M,16),q(174,185,'A⁻¹',O,18),q(302,178,'x doublé',S,14)),[103,100,139,73],[112,111,228,111,228,161,112,161]),
 f('direction-ligne-moindres-carres',la,'Projeter une donnée sur les colonnes disponibles','équations normales des moindres carrés|résidu perpendiculaire à l’espace colonne',
  'Si b n’appartient pas à l’image de A, l’équation Ax=b n’a pas de solution exacte. Le meilleur Ax au sens euclidien est la projection de b sur cet espace ; Aᵀ(b−Ax)=0.',
  'Le résidu est orthogonal à chaque colonne.',j(
    pl([[46,171],[306,171],[369,129],[109,129]],B,1.8,Z),a(111,162,235,145,B),a(111,162,275,163,P),a(111,162,211,80,M),
    ln(211,80,211,151,O,2),p('M211 141h12v10',O,1.5),d(211,151,4,O),q(234,82,'b',M,16),q(267,122,'résidu',O,14),
    q(300,194,'image de A',B,15)),[200,73,31,87],[211,80,211,151]),
];
