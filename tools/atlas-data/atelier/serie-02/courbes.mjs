import { composer, repere, mot, joindre } from './composer.mjs';
import { a, d, e, ln, p, M, O, P, B, L, S, I, Z } from '../dessin.mjs';
const f = composer('maths', 'Mathématiques', 'Mathématiques — approfondissements', P);
const { PI, sin, cos, cosh, atan, sqrt, exp, log, abs, tan } = Math;
const cycle = 2*PI;
const pol = rayon => t => [rayon(t)*cos(t), rayon(t)*sin(t)];

// Chaque ligne décrit une propriété reconnaissable, pas une valeur différente
// du même exercice. Les courbes, points indiqués et gestes sont échantillonnés
// à partir des fonctions, sur la fenêtre pédagogique de l’exemple.
function courbe(id, titre, alias, description, pied, formule, notes, cfg, de, jusqua, trace, details = () => '') {
  const r = repere(cfg);
  const c = r.tracer({ de, a: jusqua, f: trace });
  return f(id, 'Courbes et fonctions', titre, alias, description, pied,
    joindre(r.axes, details(r, c), c.art, ln(272,73,272,188,L,1), mot(335,91,formule,O,12),
      notes.map((s,i)=>mot(335,124+i*21,s,i===0?I:S,12))), [20,63,243,137], c.trajet);
}
const segment = ([x,y],[X,Y], c = B) => ln(x,y,X,Y,c,1.5);
const point = (coord, txt, dx = 0, dy = -9, c = O) => d(...coord,4,c)+mot(coord[0]+dx,coord[1]+dy,txt,c,12);
const asym = (y, x0=25, x1=256) => p(`M${x0} ${y}${'m5 0h5'.repeat(Math.floor((x1-x0)/10))}`,B,1.3);
export default [
  courbe('chainette', 'Chaînette entre deux appuis', 'courbe en chaînette|chaîne suspendue en équilibre',
    'Un fil idéal homogène suspendu par ses extrémités dessine une chaînette. Dans les unités du dessin, son altitude au-dessus du point bas est cosh(x) − 1 ; ce n’est pas une parabole.',
    'La pente est nulle au milieu, pas aux appuis.', 'cosh(x) − 1', ['Fil suspendu','appuis à hauteur','identique'], {x:141,y:185,ux:47,uy:33,vertical:false}, -1.85,1.85,x=>[x,cosh(x)-1],
    (r,c)=>joindre([-1.85,1.85].map(t=>{const [x,y]=c.calcul(t);return p(`M${x-8} ${y-8}h16m-8 0v8`,O)+d(x,y,4,O);}), point(r.P(0,0),'point bas',0,13))),
  courbe('cycloide', 'Arche de cycloïde', 'arche de cycloïde|point de roue cycloïdale',
    'Un point fixé sur le bord d’un disque roulant sans glisser décrit exactement une arche pour un tour complet. La pointe se forme lorsque le point de la roue touche le sol.',
    'Le rayon de la roue reste constant.', 'x = t − sin t', ['y = 1 − cos t','un tour','de roulette'], {x:29,y:181,ux:33,vertical:false},0,cycle,t=>[t-sin(t),1-cos(t)],
    r=>{const [x,y]=r.P(PI,1);return e(x,y,33,33,'none',B)+d(x,y,3,B)+ln(x,y,x,y-33,B)+point(r.P(PI,2),'sommet',0,-8)+d(...r.P(0,0),4,O)+d(...r.P(cycle,0),4,O);}),
  courbe('astroid', 'Astroïde à quatre pointes', 'courbe astroïde|hypocycloïde à quatre pointes',
    'Un cercle de rayon un quart roule à l’intérieur d’un cercle unité. Un point de sa circonférence trace l’astroïde x = cos³ t, y = sin³ t.',
    'Quatre rebroussements sur le grand cercle.', 'cos³ t ; sin³ t', ['R = 1','r = 1/4','roulement interne'], {x:140,y:131,ux:59,horizontal:false,vertical:false},0,cycle,t=>[cos(t)**3,sin(t)**3],
    r=>e(140,131,59,59,'none',L)+e(...r.P(0,.75),14.75,14.75,'none',B)+joindre([[0,1],[1,0],[0,-1],[-1,0]].map(z=>d(...r.P(...z),3.8,O)))),
  courbe('cardioide', 'Pointe de la cardioïde', 'courbe cardioïde|pointe de la cardioïde',
    'En coordonnées polaires, r = 1 + cos θ devient nul à θ = π. Les deux branches se rejoignent à l’origine en formant un rebroussement.',
    'La pointe est au pôle ; la bosse à droite.', 'r = 1 + cos θ', ['r(π) = 0','r(0) = 2'], {x:93,y:132,ux:43},0,cycle,pol(t=>1+cos(t)),
    r=>point(r.P(0,0),'pôle',-15,17)+a(96,132,171,132,B)),
  courbe('limacon-boucle', 'Boucle intérieure du limaçon', 'limaçon à boucle intérieure|limaçon de Pascal avec boucle',
    'Pour r = 0,55 + cos θ, le rayon devient négatif sur une partie du tour : les points sont reportés dans la direction opposée. Deux passages par le pôle ferment une boucle intérieure.',
    'Un rayon signé change le côté du tracé.', 'r = 0,55 + cos θ', ['r < 0','entre les deux','passages au pôle'], {x:87,y:130,ux:56},0,cycle,pol(t=>.55+cos(t)),
    r=>point(r.P(0,0),'pôle',-14,17)+a(91,130,116,130,O)),
  courbe('lemniscate', 'Deux lobes de la lemniscate', 'lemniscate de Bernoulli|courbe en huit de Bernoulli',
    'Les points dont le produit des distances aux deux foyers vaut le carré de la demi-distance focale forment un huit. Paramétrage continu du dessin : x = cos t/(1 + sin² t), y = x sin t.',
    'Les deux branches se croisent au milieu.', 'd(P,F₁)·d(P,F₂)', ['produit constant','F₁ et F₂ :','les deux foyers'], {x:141,y:132,ux:99},0,cycle,t=>{const x=cos(t)/(1+sin(t)**2);return [x,x*sin(t)];},
    r=>joindre([-1,1].map(sign=>point(r.P(sign/sqrt(2),0),sign<0?'F₁':'F₂',0,18)))),
  courbe('rose-polaire', 'Trois pétales d’une rose polaire', 'rose polaire à trois pétales|courbe polaire trilobée',
    'Pour r = cos(3θ), un demi-tour de θ suffit à parcourir trois pétales. Le rayon négatif reporte le point de l’autre côté du pôle : il n’ajoute pas trois pétales nouveaux.',
    'Les trois pointes se partagent le tour.', 'r = cos(3θ)', ['trois pétales','écart de 120°'], {x:130,y:131,ux:63},0,PI,pol(t=>cos(3*t)),
    r=>[0,cycle/3,2*cycle/3].map(t=>segment(r.P(0,0),r.P(1.13*cos(t),1.13*sin(t))))),
  courbe('spirale-archimede', 'Tours équidistants d’Archimède', 'spirale d’Archimède|spirale à écart radial constant',
    'Avec r = θ, chaque tour ajoute exactement 2π au rayon. Les intersections avec un même rayon sont donc espacées de manière régulière.',
    'Les écarts entre tours sont égaux.', 'r = θ', ['sur un rayon :','Δr = 2π','à chaque tour'], {x:143,y:131,ux:4.9},0,4*PI,pol(t=>t),
    r=>joindre([0,cycle,2*cycle].map((t,i)=>point(r.P(t,0),`r${i}`,7,-9)))+p('M143 154v5h31v-5m1 0v5h30v-5',O)),
  courbe('spirale-log', 'Tours de la spirale logarithmique', 'spirale logarithmique|spirale à facteur radial constant',
    'Dans une spirale logarithmique, tourner du même angle multiplie le rayon par un même facteur. Avec r = exp(0,16θ), le facteur après un tour est proche de 2,73.',
    'Écarts croissants, rapport constant.', 'r = e^(0,16θ)', ['un tour :','r suivant / r','≈ 2,73'], {x:142,y:132,ux:11,horizontal:false,vertical:false},-cycle,2*cycle,pol(t=>exp(.16*t)),
    r=>segment(r.P(0,0),r.P(8.6,0))+joindre([0,cycle,2*cycle].map((t,i)=>point(r.P(exp(.16*t),0),`r${i+1}`,0,(i===1?16: -9))))),
  courbe('involute', 'Développante d’un cercle', 'développante de cercle|involute du cercle',
    'L’extrémité d’un fil tendu que l’on déroule d’un cercle trace sa développante. Dans le dessin, la longueur libre est t pour un cercle de rayon un ; le fil est tangent au point de contact.',
    'L’arc déroulé devient une longueur droite.', 'Fil libre : t', ['rayon unité','fil tangent','au contact'], {x:125,y:137,ux:22,horizontal:false,vertical:false},0,3.1,t=>[cos(t)+t*sin(t),sin(t)-t*cos(t)],
    (r,c)=>{const t=2.25, q=r.P(cos(t),sin(t));return e(125,137,22,22,'none',B)+segment(q,c.calcul(t),O)+point(q,'contact',-18,-8)+d(...c.calcul(t),4,O);}),
  courbe('tractrice', 'Piste de la tractrice', 'courbe tractrice|tractrice à longueur de corde fixe',
    'Un point est entraîné par une corde tendue de longueur un, tandis que son extrémité de traction longe l’axe. Le segment tangent jusqu’à l’axe garde toujours la même longueur.',
    'Corde constante, distance à l’axe décroissante.', 'Fil : longueur 1', ['la traction','glisse sur l’axe'], {x:39,y:180,ux:93,vertical:false},.15,2.65,t=>[t-Math.tanh(t),1/cosh(t)],
    (r,c)=>{const t=1.21;return segment(c.calcul(t),r.P(t,0),O)+d(...c.calcul(t),4,O)+a(...r.P(1.23,0),...r.P(1.58,0),B);}),
  courbe('logistique', 'Point médian d’une sigmoïde logistique', 'fonction logistique sigmoïde|point médian logistique',
    'La fonction logistique monte de 0 vers 1. Sa pente est la plus grande au milieu, lorsque la sortie vaut un demi. Aux extrémités, les asymptotes ne sont pas atteintes.',
    'À zéro en entrée, on obtient un demi.', '1 / (1 + e⁻ˣ)', ['bornes : 0 et 1','f(0) = 0,5'], {x:140,y:185,ux:21,uy:106},-5.3,5.3,x=>[x,1/(1+exp(-x))],
    r=>asym(79)+segment(r.P(-4.9,.5),r.P(0,.5),L)+point(r.P(0,.5),'0,5',-17,14)),
  courbe('sinc', 'Zéros du sinus cardinal', 'sinus cardinal normalisé|lobes de la fonction sinc',
    'Le sinus cardinal normalisé est sin(πx)/(πx), prolongé par continuité avec la valeur 1 à zéro. Chaque entier non nul est un zéro, malgré les lobes visibles entre deux entiers.',
    'Valeur centrale 1 ; zéros aux autres entiers.', 'sin(πx) / (πx)', ['prolongement :','sinc(0) = 1'], {x:142,y:159,ux:34,uy:81},-3.4,3.4,x=>[x,x===0?1:sin(PI*x)/(PI*x)],
    r=>joindre([-3,-2,-1,1,2,3].map(t=>point(r.P(t,0),`${t}`,0,(abs(t)%2?16:-9),B)))),
  courbe('gaussienne-densite', 'Densité gaussienne et dispersion', 'densité gaussienne|densité de la loi normale centrée',
    'La densité normale centrée n’a pas la même hauteur quand l’écart type change. Le dessin compare σ = 1 et σ = 0,55 : plus la densité est concentrée, plus le sommet est haut ; chaque aire totale vaut 1.',
    'Une densité est une aire à intégrer.', 'Aire totale = 1', ['σ = 1 : étalée','σ = 0,55 :','resserrée'], {x:141,y:182,ux:34,uy:139},-3.35,3.35,x=>[x,exp(-x*x/2)/sqrt(cycle)],
    r=>r.tracer({de:-3.35,a:3.35,f:x=>[x,exp(-x*x/(2*.55**2))/(sqrt(cycle)*.55)],couleur:O}).art),
  courbe('laplace-densite', 'Pointe de la densité de Laplace', 'densité de Laplace|distribution double exponentielle',
    'La densité centrée de Laplace combine une exponentielle décroissante de chaque côté du sommet. Les pentes latérales s’opposent et forment un angle à zéro, à la différence d’une densité gaussienne.',
    'La densité est continue mais pointue.', 'e^(−|x|) / 2', ['pentes opposées','au sommet'], {x:141,y:184,ux:33,uy:200},-3.5,3.5,x=>[x,exp(-abs(x))/2],
    r=>point(r.P(0,.5),'angle',25,-1)+segment(r.P(-.31,.345),r.P(0,.5),O)+segment(r.P(0,.5),r.P(.31,.345),O)),
  courbe('relu-activation', 'Activation ReLU et demi-droite nulle', 'activation ReLU|unité linéaire rectifiée',
    'La rectification ReLU retourne zéro pour une entrée négative et l’entrée elle-même pour une entrée positive. La pente change brusquement à zéro.',
    'La sortie est nulle, pas négative, à gauche.', 'max(0, x)', ['pente 0 à gauche','pente 1 à droite'], {x:139,y:174,ux:36},-3,2.75,x=>[x,Math.max(0,x)],
    r=>p('M44 185v6h86v-6',O)+point(r.P(0,0),'coude',10,20,O)),
  courbe('softplus', 'Softplus : arrondir la rectification', 'fonction softplus|activation softplus',
    'Softplus approche zéro pour les entrées très négatives et approche la droite y = x pour les grandes entrées positives. Le passage entre les deux est lisse, contrairement au coude d’une rectification dure.',
    'À zéro, softplus vaut ln(2), pas zéro.', 'ln(1 + eˣ)', ['transition lisse','f(0) = ln(2)'], {x:141,y:184,ux:31,uy:30},-3.6,3.55,x=>[x,Math.log1p(exp(x))],
    r=>segment(r.P(0,0),r.P(3.6,3.6),L)+point(r.P(0,log(2)),'ln(2)',-21,-5)),
  courbe('arctangente', 'Arctangente entre deux bornes', 'fonction arctangente|arctangente principale',
    'L’arctangente donne l’angle dans ]−π/2, π/2[ dont la tangente vaut l’entrée. Elle tend vers deux bornes finies lorsque l’entrée croît en valeur absolue.',
    'Les bornes ne sont pas des valeurs atteintes.', 'y = arctan(x)', ['−π/2 < y < π/2','arctan(1) = π/4'], {x:141,y:131,ux:22,uy:32},-5.15,5.15,x=>[x,atan(x)],
    r=>asym(r.P(0,PI/2)[1])+asym(r.P(0,-PI/2)[1])+point(r.P(1,PI/4),'π/4',12,-7)),
  courbe('tangente-asymptotes', 'Branches séparées de la tangente', 'asymptote de la fonction tangente|branches de la tangente trigonométrique',
    'La tangente vaut sin x / cos x et n’est pas définie où le cosinus s’annule. Au passage de π/2, les deux branches partent dans des directions opposées ; elles ne se rejoignent pas.',
    'Une asymptote n’est pas une liaison entre branches.', 'tan x = sin / cos', ['coupures','x = ±π/2','à l’écran'], {x:140,y:132,ux:40,uy:13},-1.345,1.345,x=>[x,tan(x)],
    r=>joindre([-1,1].map(s=>{
      const x = r.P(s*PI/2,0)[0];
      const autre = r.tracer({de:s>0?1.795:-2.82,a:s>0?2.82:-1.795,f:x=>[x,tan(x)],couleur:B});
      return autre.art + p(`M${x} 70${'m0 5v5'.repeat(12)}`,O,1.5);
    }))),
  courbe('racine-cubique', 'Tangente verticale de la racine cubique', 'fonction racine cubique|tangente verticale de la racine cubique',
    'La fonction racine cubique est définie pour les nombres négatifs et positifs. À l’origine, la courbe a une tangente verticale et la dérivée n’est pas finie. On trace en paramétrant x = t³, y = t.',
    'La montée verticale n’est pas une discontinuité.', 'y = ∛x', ['x = t³ ; y = t','tangente verticale'], {x:140,y:131,ux:35,uy:39},-1.45,1.45,t=>[t**3,t],
    r=>segment(r.P(0,-.85),r.P(0,.85),O)+d(...r.P(0,0),4,O)),
  courbe('fonction-partie-entiere', 'Marches de la partie entière', 'fonction partie entière|fonction plancher des réels',
    'La partie entière par défaut donne le plus grand entier inférieur ou égal à x. Chaque marche comprend son bord gauche mais pas son bord droit ; pour x négatif on arrondit vers le bas.',
    'À l’entier suivant, on change de marche.', 'y = ⌊x⌋', ['● point inclus','○ point exclu','−0,4 ↦ −1'], {x:132,y:137,ux:45,uy:22},0,1,x=>[x,0],
    r=>joindre([-2,-1,0,1,2].map(i=>{
      const A=r.P(i,i), B1=r.P(i+1 === 3 ? 2.72 : i+1,i);
      return (i!==0?segment(A,B1,i<0?B:M):'')+d(...A,3.6,M)+(i!==2?d(...B1,4,Z,O):'');
    }))),
  courbe('fonction-valeur-absolue', 'Coin de la valeur absolue', 'fonction valeur absolue|pentes de la valeur absolue',
    'La fonction valeur absolue représente la distance à zéro. La pente vaut −1 pour x négatif et +1 pour x positif. Les deux pentes différentes empêchent la dérivabilité à l’origine.',
    'À même distance de zéro, même ordonnée.', 'y = |x|', ['pente −1','puis pente +1'], {x:142,y:178,ux:45,uy:39},-2.45,2.45,x=>[x,abs(x)],
    r=>segment(r.P(-1,1),r.P(1,1),B)+joindre([-1,1].map(i=>point(r.P(i,1),`${i}`,i*11,19)))+d(...r.P(0,0),4,O)),
  courbe('fonction-signe', 'Saut de la fonction signe', 'fonction signe des réels|saut de la fonction signe',
    'La fonction signe donne −1 pour les nombres négatifs, +1 pour les positifs et 0 en zéro. Les limites latérales diffèrent : l’unique point plein en zéro ne recolle pas les deux branches.',
    'Les deux branches ne sont pas reliées.', 'sgn(x)', ['−1 ; 0 ; +1','un saut en 0'], {x:141,y:133,ux:35,uy:37},.12,3.22,x=>[x,1],
    r=>segment(r.P(-3.22,-1),r.P(-.1,-1),M)+d(...r.P(0,-1),4,Z,O)+d(...r.P(0,1),4,Z,O)+d(...r.P(0,0),5,O)),
  courbe('dampee', 'Enveloppe d’une oscillation amortie', 'oscillation sinusoïdale amortie|enveloppe exponentielle d’une oscillation',
    'Multiplier un cosinus par une exponentielle décroissante conserve son rythme dans cet exemple mais réduit l’amplitude. Les deux courbes représentant plus et moins l’exponentielle bornent le signal.',
    'Même période dans ce modèle ; amplitude décroissante.', 'e^(−t/4) cos(3t)', ['deux enveloppes','± e^(−t/4)'], {x:28,y:131,ux:27,uy:59,vertical:false},0,8.5,t=>[t,exp(-t/4)*cos(3*t)],
    r=>joindre([-1,1].map(s=>r.tracer({de:0,a:8.5,f:t=>[t,s*exp(-t/4)],couleur:B,largeur:1.3,pas:60}).art))),
  courbe('clothoide', 'Clothoïde et courbure croissante', 'courbe clothoïde|spirale de Cornu par courbure',
    'En abscisse curviligne s, on prend une tangente d’angle s²/2 : la courbure vaut donc s. La courbe relie progressivement une direction droite à un virage plus serré.',
    'Un pas d’arc égal fait tourner davantage plus loin.', 'κ(s) = s', ['angle tangent :','s² / 2'], {x:43,y:177,ux:92,vertical:false},0,2.16,s=>{
      let x=0,y=0;
      for(let j=0;j<72;j++){const angle=((j+.5)*s/72)**2/2;x+=cos(angle)*s/72;y+=sin(angle)*s/72;}
      return [x,y];
    }, (r,c)=>joindre([.4,1.17,1.91].map(s=>{const [x,y]=c.calcul(s),t=s*s/2;return a(x-10*cos(t),y+10*sin(t),x+11*cos(t),y-11*sin(t),O);}))),
  courbe('cuspide-semicubique', 'Rebroussement semi-cubique', 'parabole semi cubique|rebroussement semi cubique',
    'Avec x = t² et y = t³, deux branches atteignent l’origine du même côté et avec la même tangente horizontale. Ce n’est ni le croisement d’un huit ni une simple courbe lisse.',
    'Deux branches et une tangente commune.', 'x = t² ; y = t³', ['y² = x³','x ≥ 0'], {x:57,y:131,ux:125,uy:50},-1.08,1.08,t=>[t*t,t**3],
    r=>point(r.P(0,0),'pointe',8,-14)+segment(r.P(0,0),r.P(.45,0),O)),
  courbe('cassini-serre', 'Deux ovales d’un ovale de Cassini', 'ovale de Cassini à deux composantes|courbe de Cassini à deux ovales',
    'On fixe un produit des distances aux foyers plus petit que le carré de la demi-distance focale. Les solutions ne se touchent plus : on obtient un petit ovale autour de chaque foyer.',
    'Pour le produit choisi, aucun point à l’origine.', 'd₁d₂ = 0,8²', ['foyers ±1','deux composantes','disjointes'], {x:141,y:132,ux:78},0,cycle,t=>{
      const b=.64, X=1+b*cos(t), Y=b*sin(t), r=sqrt(Math.hypot(X,Y)), th=atan(Y/X)/2;
      return [r*cos(th),r*sin(th)];
    }, r=>{
      const autre=r.tracer({de:0,a:cycle,f:t=>{const X=1+.64*cos(t),Y=.64*sin(t),w=sqrt(Math.hypot(X,Y)),th=atan(Y/X)/2;return [-w*cos(th),w*sin(th)];}});
      return autre.art+point(r.P(-1,0),'F₁',-1,16)+point(r.P(1,0),'F₂',1,16)+d(...r.P(0,0),4,Z,O);
    }),
  courbe('lissajous', 'Oscillations croisées de Lissajous', 'figure de Lissajous|courbe de Lissajous deux fréquences',
    'Deux oscillations perpendiculaires, l’une deux fois plus rapide que l’autre, produisent une figure en huit vertical ici. Chaque point combine les positions horizontale et verticale au même instant.',
    'Le rapport 2:1 donne deux lobes.', 'sin(2t) ; sin(t)', ['axe horizontal','deux fois','plus rapide'], {x:141,y:132,ux:80,uy:59},0,cycle,t=>[sin(2*t),sin(t)],
    r=>d(...r.P(0,0),3,O)+joindre([-1,1].map(s=>d(...r.P(0,s),3,B)))),
  courbe('trochoide', 'Trochoïde raccourcie et point intérieur', 'trochoïde raccourcie|trochoïde avec point intérieur',
    'Le point suivi est à l’intérieur d’une roue de rayon un. Son altitude minimale reste positive : à la différence de la cycloïde d’un point de la jante, il ne touche pas le sol et ne forme pas de pointe.',
    'Le point est à 0,55 rayon du centre.', 't − 0,55 sin t', ['y = 1 − 0,55 cos t','point intérieur'], {x:29,y:181,ux:33,vertical:false},0,cycle,t=>[t-.55*sin(t),1-.55*cos(t)],
    r=>{const [x,y]=r.P(PI,1);return e(x,y,33,33,'none',B)+ln(x,y,x,y-.55*33,O)+d(x,y-.55*33,4,O)+point(r.P(0,.45),'écart',12,-11);}),
  courbe('polynome-runge', 'Oscillations au bord : phénomène de Runge', 'phénomène de Runge|oscillation de Runge en interpolation',
    'Interpoler 1/(1+25x²) aux onze nœuds équidistants de −1 à 1 produit un polynôme qui passe par tous les points mais oscille près des bords. Les nœuds sont correctement interpolés ; l’écart apparaît entre eux.',
    'Passer par tous les points ne suffit pas entre eux.', '11 nœuds égaux', ['menthe : fonction','orange : polynôme','échelle verticale ≠'], {x:141,y:139,ux:110,uy:32},-1,1,x=>[x,1/(1+25*x*x)],
    r=>{
      const ptsN=Array.from({length:11},(_,i)=>-1+i/5);
      const v=x=>ptsN.reduce((s,q,i)=>s+ptsN.reduce((p,w,j)=>j===i?p:p*(x-w)/(q-w),1)/(1+25*q*q),0);
      return r.tracer({de:-1,a:1,f:x=>[x,v(x)],couleur:O,pas:150}).art+joindre(ptsN.map(x=>d(...r.P(x,1/(1+25*x*x)),2.7,B)));
    }),
];
