import { atelier, a, d, g, ln, m, n, p, pts, r, croix, t, I, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('maths', 'Mathématiques', 'Mathématiques — approfondissements', O);
const geo = 'Géométrie', alg = 'Algèbre et analyse', proba = 'Statistiques et probabilités', disc = 'Mathématiques discrètes';
const point = ([x,y], name, couleur = M, dx = 0, dy = -9) => d(x,y,4,couleur) + m(x+dx,y+dy,name,couleur,15);
const proj = ([x,y],[u,v],[U,V]) => {
  const h = ((x-u)*(U-u) + (y-v)*(V-v))/((U-u)**2+(V-v)**2);
  return [n(u+(U-u)*h), n(v+(V-v)*h)];
};
const A = [114, 184], Bp = [321, 184], C = [205, 66];
const E = proj(A,C,Bp), D = proj(Bp,C,A), H = [205, n(A[1] + (E[1]-A[1])*(205-A[0])/(E[0]-A[0]))];

export default [
  f('inegalite', geo, 'Le détour et l’inégalité triangulaire', 'inégalité triangulaire|inégalité des côtés d’un triangle|triangle inequality',
    'La distance directe de A à B est au plus la somme des distances en passant par C. L’égalité a lieu dans le plan euclidien si C est sur le segment entre A et B.',
    p('M43 171L172 78 369 171', O, 3) + ln(43, 171, 369, 171, M, 3) +
    point([43,171],'A',B,0,19) + point([172,78],'C',O,0,-11) + point([369,171],'B',B,0,19) +
    m(89, 113, 'AC', O, 17) + m(280, 114, 'CB', O, 17) + m(209, 159, 'AB', M, 17) + m(216, 196, 'AB ≤ AC + CB', I, 17),
    'Le détour ne raccourcit pas le trajet.',
    [g('en passant par C|inégalité triangulaire', [39, 62, 337, 119], [43, 172, 172, 78, 369, 172]), g('distance directe', [41, 155, 333, 34], [43, 171, 369, 171])]),
  f('mediatrice', geo, 'Points équidistants sur la médiatrice', 'médiatrice d’un segment|droite médiatrice|perpendicular bisector',
    'La médiatrice est perpendiculaire au segment en son milieu. Tout point P de cette droite est à égale distance des deux extrémités A et B.',
    ln(57, 159, 364, 159, B, 2) + ln(210.5, 63, 210.5, 200, M, 2.4) +
    p('M58 159L210.5 84 364 159m-154 0v-14h14v14', O, 1.8) + p('M128 160l-3 8m163-8-3 8', B) +
    p('M134 118l5 9m145-9-5 9', O, 2) +
    point([57,159],'A',B,0,21) + point([364,159],'B',B,0,21) + point([210.5,84],'P',M,10,-5) +
    t(230, 136, 'PA = PB', O, 17) + t(226, 194, 'Milieu', M, 14),
    'La distance aux deux extrémités est la même.',
    [g('égale distance|médiatrice d’un segment', [42, 70, 334, 101], [57, 158, 211, 85, 364, 158])]),
  f('orthocentre', geo, 'Intersection des hauteurs', 'orthocentre du triangle|intersection des hauteurs du triangle|triangle orthocenter',
    'Une hauteur passe par un sommet et est perpendiculaire au côté opposé. Dans ce triangle aigu, les trois hauteurs se coupent à l’intérieur au point H.',
    pts([A,Bp,C,A], B, 2.2, '#203d53') + pts([A,E], O) + pts([Bp,D], O) + ln(205,66,205,184,O) +
    p('M205 184v-11h11v11', O, 1.7) + point(A,'A',B,-12,2) + point(Bp,'B',B,12,2) + point(C,'C',B,16,3) +
    d(...H,5,M) + t(229, H[1]-4, 'H', M, 17) + t(27, 90, 'Hauteurs', O, 16) + a(98, 94, 151, 110, O),
    'Les trois perpendiculaires se rencontrent en H.',
    [g('trois hauteurs|orthocentre du triangle', [112, 65, 212, 126], [205, 182, ...H, 205, 67])]),
  f('impairs', disc, 'Somme des premiers nombres impairs', 'somme des premiers nombres impairs|somme des impairs consécutifs|sum of consecutive odd numbers',
    'On complète un carré de côté n par un L de 2n + 1 carreaux. Les quatre couches de la figure contiennent 1, 3, 5 puis 7 carreaux et forment un carré de côté 4.',
    r(111, 70, 32, 32, '#397c74', M, 0) +
    p('M143 70h32v64h-64v-32h32zM143 103v31m0-32h32', B, 1.5, '#345e81') +
    p('M175 70h32v96h-96v-32h64zm0 64h32m-32-32h32m-32 32v32m-32-32v32', O, 1.5, '#635346') +
    p('M207 70h32v128H111v-32h96zm0 96h32m-32-32h32m-32-32h32m-32 64v32m-32-32v32m-32-32v32', P, 1.5, '#563e6d') +
    m(127, 92, '1', M) + m(156, 124, '3', B) + m(189, 155, '5', O) + m(222, 187, '7', P) +
    t(263, 112, '1 + 3 + 5 + 7', I, 16) + t(263, 147, '= 4 × 4', M, 20) +
    p('M98 69h-9v129h9', L, 1.6) + t(42, 141, '4', S, 16),
    'Un carré grandit par couches impaires.',
    [g('complète un carré|somme des premiers nombres impairs', [107, 67, 136, 134], [222, 76, 222, 182, 123, 182])]),
  f('scalaire', alg, 'Produit scalaire par projection', 'produit scalaire par projection|projection orthogonale et produit scalaire|dot product by projection',
    'Pour calculer u · v, on multiplie la longueur de u par la projection orientée de v sur u. La composante perpendiculaire de v ne contribue pas.',
    a(53, 169, 370, 169, B) + m(371, 159, 'u', B, 17) + a(53, 167, 219, 78, O) + m(226, 76, 'v', O, 17) +
    p('M219 87v63m0 6v15m0-14h14v12', S, 1.5) + a(54, 183, 219, 183, M) +
    d(53,169,4,I) + d(219,169,4,M) + m(126, 201, 'projection', M, 14) + t(253, 112, 'u · v = |u| × proj(v)', I, 14),
    'La projection a un signe : elle peut être négative.',
    [g('projection orientée|produit scalaire par projection', [47, 145, 194, 57], [54, 183, 219, 183])]),
  f('determinant', alg, 'Déterminant : aire orientée', 'déterminant comme aire orientée|aire orientée du déterminant|déterminant de deux vecteurs',
    'Le déterminant des deux vecteurs vaut l’aire signée du parallélogramme construit sur eux. Inverser leur ordre change le signe, pas l’aire géométrique.',
    p('M42 187h188m-176 11V67m50 19v101m50-101v101m50-101v101M54 86h169m-169 50h169', L, 1) +
    p('M54 186L154 186 204 86 104 86z', B, 2, '#27505c') +
    a(54, 186, 153, 186, O) + a(54, 186, 103, 87, M) +
    m(149, 174, 'u', O, 16) + m(83, 97, 'v', M, 16) +
    p('M97 173q0-34-27-52m2 12-2-12 12 3', B) +
    t(253, 97, 'u = (2, 0)', O, 16) + t(253, 125, 'v = (1, 2)', M, 16) + t(251, 168, 'det(u, v) = +4', I, 17),
    'L’ordre des vecteurs oriente l’aire.',
    [g('aire signée|déterminant comme aire orientée', [50, 74, 161, 117], [148, 183, 101, 175, 83, 132, 99, 96])]),
  f('bayes', proba, 'Bayes : renverser la condition', 'théorème de Bayes|règle de Bayes|Bayes theorem',
    'Dans cet exemple de douze unités, six sont des carrés. Quatre de ces carrés sont bleus. La probabilité bleu sachant carré est 4 sur 6, alors que carré sachant bleu vaut 4 sur 5.',
    p('M30 88h208v103H30zm0 50h208', L, 1.4, F) +
    Array.from({length:6},(_,i)=>r(40+i*32,102,19,19,i<4?M:O,'none',1)).join('') +
    Array.from({length:6},(_,i)=>d(49+i*32,163,9,i===0?M:O)).join('') +
    p('M32 82v-8h127v8m84 22h14v21h-14', M, 1.6) +
    t(271, 108, 'Parmi les carrés', B, 15) + t(272, 133, '4 sur 6', M, 19) +
    t(272, 161, 'Parmi les bleus', B, 15) + t(272, 186, '4 sur 5', M, 19),
    'Même intersection (4), dénominateurs différents.',
    [g('bleu sachant carré|théorème de Bayes', [25, 72, 370, 60]), g('carré sachant bleu', [266, 145, 131, 49])]),
  f('quartiles', proba, 'Écart interquartile et moitié centrale', 'écart interquartile|distance entre les quartiles|interquartile range',
    'La bande couvre Q1 à Q3. Avec la convention des médianes des demi-séries, les quartiles de cet exemple valent 2,5 et 8,5, donc l’écart vaut 6.',
    ln(35, 152, 384, 152, B) + r(99, 99, 162, 52, '#27505e', M, 2) +
    ln(180, 99, 180, 152, O, 2) + p('M58 106h24m195 0h78', L, 1.4) +
    [1,2,3,5,6,8,9,12].map((v,i)=>d(32+v*27,152,4.5,i>1&&i<6?M:B)).join('') +
    m(99, 84, 'Q1 = 2,5', M, 16) + m(262, 84, 'Q3 = 8,5', M, 16) + m(180, 127, '5,5', O, 16) +
    p('M99 166v11h162v-11', M) + m(180, 197, 'Écart = 6', M, 16),
    'La convention de calcul des quartiles est indiquée.',
    [g('moitié centrale|écart interquartile', [92, 76, 175, 113], [99, 175, 261, 175])]),
  f('simpson', proba, 'Inversion du classement : Simpson', 'paradoxe de Simpson|inversion de Simpson|Simpson’s paradox',
    'A dépasse B dans chaque groupe fictif, mais B dépasse A quand on rassemble les groupes. Les effectifs différents donnent des poids différents aux résultats.',
    p('M27 70h366v128H27zm0 34h366m-366 29h366m-366 30h366m-281-93v128m149-128v128', L, 1.5, F) +
    t(35, 92, 'Réussites', S, 14) + m(185, 93, 'A', M, 17) + m(335, 93, 'B', B, 17) +
    t(34, 123, 'Groupe 1', I, 14) + t(34, 152, 'Groupe 2', I, 14) + t(34, 183, 'Total', O, 15) +
    r(121, 111, 53.33, 14, '#2c655e', M, 2) + r(271, 111, 48, 14, '#365077', B, 2) +
    r(121, 141, 16, 14, '#2c655e', M, 2) + d(272, 148, 3, B) +
    r(121, 172, 30, 14, '#2c655e', M, 2) + r(271, 172, 40, 14, '#365077', B, 2) +
    m(231, 123, '2/3', M, 15) + m(377, 123, '3/5', S, 15) + m(231, 152, '1/5', M, 15) + m(377, 152, '0/1', S, 15) +
    m(231, 183, '3/8', S, 15) + m(377, 183, '3/6', B, 16),
    'L’agrégation peut retourner le classement.',
    [g('on rassemble les groupes|paradoxe de Simpson', [28, 161, 365, 40])]),
  f('convexite', alg, 'Courbe convexe et sa corde', 'courbe au dessous de ses cordes|convexité d’une fonction|convex function chord',
    'Sur l’intervalle considéré, une fonction convexe a son graphe sous la corde entre deux points du graphe. La figure compare f(x) = x² aux points d’abscisses −a et +a.',
    ln(42, 169.5, 384, 169.5, B, 1.6) + ln(210, 191, 210, 66, B, 1.6) +
    p('M65 104Q210 235 355 104', M, 2.7) + ln(65,104,355,104,O,2.3) +
    d(65,104,5,O) + d(355,104,5,O) + d(210,169.5,5,M) + d(210,104,5,O) +
    a(220,112,220,161,P) + t(250, 94, 'Corde', O, 16) + t(263, 155, 'Courbe', M, 16) +
    m(65, 200, '−a', B, 14) + m(355, 200, '+a', B, 14),
    'La fonction ne dépasse pas cette corde.',
    [g('sous la corde|convexité d’une fonction', [56, 81, 307, 95], [65, 104, 210, 104, 355, 104])]),
  f('point-fixe', alg, 'Itération vers un point fixe', 'itération vers un point fixe|itération de point fixe|fixed point iteration',
    'On remplace x par f(x) à chaque étape. Ici, f(x) = x/2 + 1 réduit l’écart au point fixe 2 de moitié à chaque itération.',
    a(48,188,187,188,B) + a(48,188,48,64,B) + ln(48,188,169,67,L,1.8) + ln(48,153,169,92.5,M,2.3) +
    p('M48 188v-35h35v-17.5h17.5v-8.75h8.75v-4.38h4.38', O, 2.1) + d(118,118,5,M) + m(117,109,'2',M,15) +
    t(209, 87, 'f(x) = x/2 + 1', M, 17) + t(209, 116, 'y = x (diagonale)', S, 14) +
    t(209, 152, '0 → 1 → 1,5', O, 17) + t(209, 181, '→ 1,75 → … → 2', O, 16),
    'Au point fixe, f(x) ne change plus x.',
    [g('itération de point fixe|écart au point fixe', [40, 108, 85, 87], [48, 186, 48, 153, 83, 153, 83, 136, 100, 136, 100, 127, 119, 118])]),
  f('biparti', disc, 'Graphe biparti et cycle impair', 'graphe biparti|bipartition d’un graphe|bipartite graph',
    'Un graphe biparti sépare ses sommets en deux groupes, chaque arête allant d’un groupe à l’autre. Un triangle impose de relier deux sommets du même groupe et empêche cette séparation.',
    p('M53 101h112m-112 65h112m-112-65 112 65m-112 0 112-65', S, 1.8) +
    d(53,101,11,Z,B) + d(53,166,11,Z,B) + d(163,101,11,Z,M) + d(163,166,11,Z,M) +
    m(113,190,'Deux groupes',M,15) + ln(211,73,211,192,L,1.3) +
    p('M251 158L310 81 372 158', S, 1.7) + ln(253,158,369,158,R,3) +
    d(251,158,11,Z,B) + d(311,81,11,Z,M) + d(372,158,11,Z,B) + croix(311,159,R) + m(311,191,'Cycle impair',R,15),
    'Une arête entre deux sommets bleus contredit le partage.',
    [g('graphe biparti|chaque arête', [37, 83, 139, 98], [54, 101, 163, 166]), g('cycle impair|deux sommets du même groupe', [236, 67, 152, 130], [250, 158, 373, 158])]),
];
