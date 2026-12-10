import { composer, joindre, mot, point, accolade } from './composer.mjs';
import { p, d, e, ln, a, pts, n, M, O, P, B, S, L, Z } from '../dessin.mjs';
const fiche = composer('maths', 'Mathématiques', 'Mathématiques — approfondissements', P);
const f = (id,titre,alias,description,pied,art,zone,trajet) => fiche(id,'Constructions et théorèmes',titre,alias,description,pied,art,zone,trajet);
const segment = (u,v,c=B,w=1.65) => ln(...u,...v,c,w);
const somme = (u,v) => u.map((x,i)=>n(x+v[i]));
const moins = (u,v) => u.map((x,i)=>x-v[i]);
const fois = (u,k) => u.map(x=>n(k*x));
const interp = (u,v,h) => somme(fois(u,1-h),fois(v,h));
const norme = ([x,y]) => Math.hypot(x,y);
const milieu = (u,v) => interp(u,v,.5);
const rond = (c,rayon,ink=L) => e(...c,n(rayon),n(rayon),'none',ink);
const polygone = (points,ink=B,fill=Z) => pts([...points,points[0]],ink,1.8,fill);
const sommets = (points,noms=['A','B','C'],couleur=B) => joindre(points.map((u,i)=>point(...u,noms[i],couleur,u[1]<82?12:0,u[1]<82?4:-9)));
const dist = (u,v) => norme(moins(u,v));
function centre([x,y],[X,Y],[U,V]) {
  const h=2*(x*(Y-V)+X*(V-y)+U*(y-Y));
  const q=x*x+y*y,s=X*X+Y*Y,t=U*U+V*V;
  return [n((q*(Y-V)+s*(V-y)+t*(y-Y))/h),n((q*(U-X)+s*(x-U)+t*(X-x))/h)];
}
function projeter(u,a,b){
  const t=moins(b,a),v=moins(u,a);
  return interp(a,b,(v[0]*t[0]+v[1]*t[1])/(t[0]**2+t[1]**2));
}

const T = [[75,172],[174,171],[99,82]];
const [A,B1,C] = T;
const o = centre(...T);
const T2 = [[47,170],[223,170],[150,76]];
const poids = T2.map((_,i)=>dist(T2[(i+1)%3],T2[(i+2)%3]));
const interieur = T2.reduce((s,u,i)=>somme(s,fois(u,poids[i]/poids.reduce((a,b)=>a+b))),[0,0]);
const touches = T2.map((_,i)=>projeter(interieur,T2[(i+1)%3],T2[(i+2)%3]));
const T3 = [[81,172],[197,172],[111,73]];
const [A3]=T3;
const o3 = centre(...T3), h3 = moins(T3.reduce(somme),fois(o3,2)), g3 = fois(T3.reduce(somme),1/3);
const neuf = milieu(o3,h3), rayon = dist(o3,A3)/2;
const T4 = [[37,174],[226,174],[116,76]];
const [A4,B4,C4]=T4;
const projection = (de,vers,focus) => joindre(segment(de,vers,O,2.2),d(...focus,4,M));

export default [
  f('cercle-circonscrit', 'Centre du cercle circonscrit', 'centre du cercle circonscrit|centre équidistant des trois sommets',
    'Les médiatrices des côtés d’un triangle non aligné se rencontrent au centre du cercle qui passe par ses trois sommets. Le centre peut être extérieur au triangle ; la propriété est l’égalité des trois rayons.',
    'Trois sommets sur un même cercle.', joindre(rond(o,dist(o,A),M),polygone(T),sommets(T),
      T.map(u=>segment(o,u,O)),d(...o,4.5,O),mot(127,112,'O',O),mot(318,112,'OA = OB = OC',M,15),mot(318,149,'rayon commun')), [54,62,166,135], [A[0],A[1],...o,...C,...o,...B1]),
  f('cercle-inscrit', 'Les trois tangences du cercle inscrit', 'cercle inscrit du triangle|centre du cercle inscrit',
    'L’intersection des bissectrices intérieures est à la même distance de chaque côté. Le rayon en chaque point de tangence est perpendiculaire au côté correspondant.',
    'Le cercle touche les côtés, pas les sommets.', joindre(polygone(T2),sommets(T2),
      T2.map((v,i)=>segment(v,interp(touches[i],interieur,.18),L)),rond(interieur,dist(interieur,touches[2]),M),
      touches.map(v=>projection(interieur,v,v)),d(...interieur,4,O),mot(301,105,'Trois rayons',O,15),mot(301,127,'perpendiculaires',O,15),mot(301,159,'aux côtés')), [52,73,163,104], [...touches[0],...interieur,...touches[1],...interieur,...touches[2]]),
  f('barycentre-triangle', 'Deux tiers le long de chaque médiane', 'barycentre du triangle|intersection des trois médianes',
    'Les trois médianes d’un triangle se rencontrent au centre de gravité. En partant d’un sommet vers le milieu opposé, on rencontre ce point aux deux tiers du trajet.',
    'Sommet → centre : deux fois centre → milieu.', joindre(polygone(T4),sommets(T4),T4.map((u,i)=>segment(u,milieu(T4[(i+1)%3],T4[(i+2)%3]),L)),
      segment(C4,[126.33,141.33],O,3),segment([126.33,141.33],milieu(A4,B4),M,3),d(126.33,141.33,4,O),
      p('M295 91v87m-6-87h12m-12 58h12m-12 29h12',B,2),mot(319,124,'2',O,15),mot(319,168,'1',M,15)), [103,74,47,102], [...C4,126.33,141.33,...milieu(A4,B4)]),
  f('droite-euler', 'Alignement sur la droite d’Euler', 'droite d’Euler du triangle|alignement du centre de gravité et de l’orthocentre',
    'Dans ce triangle non équilatéral, le centre du cercle circonscrit O, le centre de gravité G et l’orthocentre H sont alignés. La distance GH est deux fois OG.',
    'O, G et H sont trois centres différents.', joindre(polygone(T3),sommets(T3),p('M111 172v-96',L,1.2),
      segment(o3,h3,M,3),d(...o3,4.5,O),d(...g3,4.5,M),d(...h3,4.5,B),
      mot(o3[0]+16,o3[1]+17,'O',O),mot(g3[0]+20,g3[1]+1,'G',M),mot(h3[0]-14,h3[1]-1,'H',B),
      mot(316,112,'OG : GH = 1 : 2',M,15),mot(316,150,'droite exceptionnelle')), [96,92,51,85], [...o3,...g3,...h3]),
  f('cercle-neuf', 'Cercle des neuf points', 'cercle des neuf points|cercle d’Euler neuf points',
    'Le cercle des neuf points passe par les trois milieux des côtés, les trois pieds des hauteurs et les trois milieux entre les sommets et l’orthocentre. Son rayon est la moitié du rayon circonscrit.',
    'Neuf points répartis en trois familles.', joindre(polygone(T3),rond(neuf,rayon,M),sommets(T3),T3.map((v,i)=>{
      const a=T3[(i+1)%3],b=T3[(i+2)%3],pied=projeter(v,a,b);
      return joindre(segment(v,pied,L,1.15),d(...milieu(a,b),4.4,B),d(...pied,3.5,O),d(...milieu(v,h3),4.1,P));
    }), mot(286,100,'Milieux des côtés',B),mot(289,130,'Pieds des hauteurs',O),mot(312,163,'Milieux vers H',P)), [78,72,124,106], [neuf[0]+rayon,neuf[1],neuf[0],neuf[1]-rayon,neuf[0]-rayon,neuf[1],neuf[0],neuf[1]+rayon]),
  f('droite-milieux', 'Relier les milieux de deux côtés', 'théorème des milieux dans un triangle|droite des milieux du triangle',
    'Le segment reliant les milieux de deux côtés est parallèle au troisième côté et mesure la moitié de sa longueur. Ici, on compare les deux segments par des flèches de même direction.',
    'Au milieu des côtés, la largeur est divisée par deux.', joindre(polygone(T4),sommets(T4),
      a(...milieu(A4,C4),...milieu(B4,C4),M),a(...A4,...B4,O),d(...milieu(A4,C4),4,M),d(...milieu(B4,C4),4,M),
      p('M242 125h18v49h-18',L),mot(326,130,'moitié',M,15),mot(326,176,'base entière',O,15)), [31,121,201,57], [...milieu(A4,C4),...milieu(B4,C4)]),
  f('egalite-thales', 'Rapports dans une coupe parallèle', 'théorème des rapports de Thalès|rapports de Thalès en triangle',
    'Dans un triangle, une droite parallèle à la base coupe les deux autres côtés au même rapport depuis le sommet. Les trois côtés du petit triangle sont une même proportion des côtés correspondants.',
    'Même facteur pour les deux côtés et la base.', (()=>{
      const u=interp(C4,A4,.66),v=interp(C4,B4,.66);
      return joindre(polygone(T4),polygone([C4,u,v],M,'#193a4b'),sommets([C4,A4,B4],['O','A','B']),point(...u,'M',M,-12,6),point(...v,'N',M,10,-10),
        mot(317,108,'OM / OA',M,15),mot(317,136,'= ON / OB',M,15),mot(317,164,'= MN / AB',O,15));
    })(), [61,73,134,73], [...interp(C4,A4,.66),...C4,...interp(C4,B4,.66)]),
  f('triangle-diametre', 'Angle droit sur un diamètre', 'angle inscrit qui intercepte un diamètre|angle droit sur un diamètre',
    'Si le troisième sommet d’un triangle est sur le cercle de diamètre AB, l’angle au troisième sommet est droit. On fixe ici les extrémités du diamètre et on lit l’angle au sommet élevé.',
    'Tous les points du demi-cercle voient AB à 90°.', joindre(rond([132,132],59,L),polygone([[73,132],[191,132],[96.6,84.8]],B,'none'),
      ln(73,132,191,132,O,2),p('M92 94l9 4.5 4.5-9',M,2),point(73,132,'A',O,-10,17),point(191,132,'B',O,10,17),point(96.6,84.8,'C',M,0,-9),
      p('M258 154h31v-31m-31 14h14v17',M,2),mot(326,144,'90°',M,18)), [66,70,138,106], [73,132,96.6,84.8,191,132]),
  f('angle-inscrit', 'Un arc, deux lectures de l’angle', 'théorème de l’angle inscrit|angle inscrit et angle au centre',
    'L’angle inscrit dont le sommet est sur le cercle mesure la moitié de l’angle au centre interceptant le même arc. Ici l’arc coloré part de A et arrive en B ; il ne contient pas le sommet C.',
    'Arc AB commun : angle au centre deux fois plus grand.', (()=>{
      const a=[172,78.31], b=[172,185.69], c=[79,132], o=[141,132];
      return joindre(rond(o,62,L),segment(c,a,B),segment(c,b,B),segment(o,a,O,2),segment(o,b,O,2),
        p('M172 78.31A62 62 0 0 1 172 185.69',M,4),p('M153 111Q175 131 153 153',O,2),p('M104 117q8 15 0 30',B,2),
        point(...a,'A',M,11,0),point(...b,'B',M,11,0),point(...c,'C',B,-13,3),d(...o,3.5,O),mot(313,106,'Au centre : 120°',O,14),mot(312,144,'Inscrit : 60°',B,14));
    })(), [73,73,137,120], [172,78.31,141,132,172,185.69]),
  f('puissance-cercle', 'Produits de deux sécantes d’un cercle', 'puissance d’un point par deux sécantes|produit invariant des sécantes',
    'Depuis le point extérieur P, le produit de la distance au premier point d’intersection par celle au second est le même pour chaque sécante du cercle. Les distances sont mesurées le long de leur propre droite.',
    'PA × PB = PC × PD, pas PA = PC.', (()=>{
      const c=[203,130],r=56,u=[47,147], ray=(v,labels,ink)=>{
        const w=moins(v,u), len=norme(w), z=fois(w,1/len), k=moins(c,u), proj=k[0]*z[0]+k[1]*z[1];
        const disc=Math.sqrt(r*r-norme(k)**2+proj**2);
        return joindre(segment(u,v,ink),[proj-disc,proj+disc].map((t,i)=>{const q=somme(u,fois(z,t));return point(...q,labels[i],ink,0,i===0?-11:16);}));
      };
      return joindre(rond(c,r,M),ray([275,92],['A','B'],B),ray([274,171],['C','D'],O),point(...u,'P',M,-12,2),
        mot(331,113,'PA × PB',B,16),mot(331,139,'=',S),mot(331,167,'PC × PD',O,16));
    })(), [41,78,239,102], [47,147,274,171,47,147,275,92]),
  f('ptolemee', 'Diagonales d’un quadrilatère cyclique', 'théorème de Ptolémée|relation de Ptolémée sur un cercle',
    'Dans l’ordre A, B, C, D sur un cercle, le produit des deux diagonales AC et BD est la somme des deux produits de côtés opposés : AB·CD et BC·DA.',
    'Les diagonales se multiplient ; les deux autres produits s’additionnent.', (()=>{
      const c=[134,133],t=[-2.58,-1.28,.49,2.01].map(a=>[n(c[0]+58*Math.cos(a)),n(c[1]+58*Math.sin(a))]);
      return joindre(rond(c,58,L),polygone(t,B,'none'),sommets(t,['A','B','C','D']),segment(t[0],t[2],M,2.8),segment(t[1],t[3],O,2.8),
        mot(313,104,'AC × BD',M,15),mot(313,132,'= AB × CD',B,15),mot(313,159,'+ BC × DA',B,15));
    })(), [73,73,126,119]),
  f('ceva-concurrence', 'Concurrence des droites de Ceva', 'théorème de Ceva|produit des rapports de Ceva',
    'Trois droites passent par les sommets et rejoignent les côtés opposés. Pour des points intérieurs aux côtés, elles concourent exactement quand le produit des trois rapports successifs le long du bord vaut un.',
    'Un rapport par côté ; le produit vaut 1.', (()=>{
      const centre=[139,142], intersection=(i)=>{
        const o=T4[i],u=T4[(i+1)%3],v=T4[(i+2)%3], s=moins(centre,o), t=moins(v,u), z=moins(u,o);
        const k=(z[0]*s[1]-z[1]*s[0])/(s[0]*t[1]-s[1]*t[0]);
        return interp(u,v,k);
      };
      return joindre(polygone(T4),sommets(T4),T4.map((u,i)=>{const v=intersection(i);return segment(u,v,[M,O,P][i],2.2)+d(...v,4,[M,O,P][i]);}),
        point(...centre,'P',M,15,-6),mot(315,117,'trois rapports',S),mot(315,147,'produit = 1',M,17));
    })(), [110,74,58,104], [116,76,139,142,150.15,174]),
  f('menelaus-alignement', 'Alignement des points de Ménélaüs', 'théorème de Ménélaüs|alignement des trois points de Ménélaüs',
    'Une transversale coupe deux côtés d’un triangle et le prolongement du troisième. Le produit des rapports orientés AB′/B′C, CA′/A′B et BC′/C′A sur les côtés correspondants vaut −1 quand les trois points sont alignés.',
    'Ici, un rapport orienté est négatif.', (()=>{
      // AC et AB sont coupés à l’intérieur ; le troisième point est sur BC prolongé.
      const U=[49,178],W=[205,178],K=[128,72],S1=interp(K,U,.52),S2=interp(U,W,.92);
      const v=moins(S2,S1),w=moins(W,K),b=moins(K,S1),k=(b[0]*v[1]-b[1]*v[0])/(v[0]*w[1]-v[1]*w[0]);
      const P1=interp(K,W,k);
      return joindre(polygone([U,W,K]),sommets([U,W,K]),segment(W,P1,L),segment(S1,P1,M,2.6),
        point(...S1,'B′',M,-15,-3),point(...S2,'C′',M,1,16),point(...P1,'A′',O,22,-8),
        mot(318,91,'Rapports orientés',S,14),mot(318,122,'produit = −1',O,16));
    })(), [46,111,343,89]),
  f('droite-simson', 'Droite de Simson d’un point du cercle', 'droite de Simson|pieds des perpendiculaires de Simson',
    'Pour un point P sur le cercle circonscrit, les trois projections orthogonales de P sur les droites des côtés sont alignées. Deux pieds peuvent être sur des prolongements.',
    'Les trois pieds, pas les trois sommets, sont alignés.', (()=>{
      const U=[88,163],V=[201,163],W=[145,74],o=centre(U,V,W),ro=dist(o,U),s=-.21;
      const pointP=[n(o[0]+ro*Math.cos(s)),n(o[1]+ro*Math.sin(s))];
      const T=[U,V,W], pieds=T.map((u,i)=>projeter(pointP,u,T[(i+1)%3]));
      const tries=pieds.toSorted((a,b)=>a[0]-b[0]);
      return joindre(rond(o,ro,L),polygone(T),sommets(T),
        pieds.map((q,i)=>joiner(pointP,q,i)), segment(tries[0],tries[2],M,2.6),point(...pointP,'P',O,13,-6),
        mot(318,116,'Projections',O,15),mot(318,146,'alignées',M,16));
      function joiner(P,q,i){return segment(P,q,O,1.4)+segment(T[(i+1)%3],q,L)+d(...q,4,M);}
    })(), [53,71,178,122]),
  f('theoreme-viviani', 'Trois distances dans un triangle équilatéral', 'théorème de Viviani|somme des distances de Viviani',
    'Depuis n’importe quel point intérieur d’un triangle équilatéral, la somme des distances perpendiculaires aux trois côtés vaut la hauteur. On peut voir la preuve en additionnant les aires des trois triangles de même base.',
    'd₁ + d₂ + d₃ = hauteur.', (()=>{
      const t=[[72,181],[198,181],[135,71.88]],q=[122,142], couples=t.map((u,i)=>[u,t[(i+1)%3]]);
      return joindre(couples.map(([u,v],i)=>polygone([u,q,v],[B,P,M][i],['#1e3c55','#29344e','#193c40'][i])),
        couples.map(([u,v])=>{const w=projeter(q,u,v);return segment(q,w,O,2)+d(...w,3.3,O);}),
        d(...q,4.6,M),p('M225 72h9v109h-9',M),mot(312,112,'Longueur totale',S,15),mot(312,144,'= hauteur',M,16));
    })(), [69,70,133,115]),
  f('pythagore-dissection', 'Dissection de Perigal du carré de l’hypoténuse', 'dissection de Perigal|pavage de Perigal pour Pythagore',
    'Dans la dissection de Perigal, on coupe le plus grand carré des côtés de l’angle droit par deux droites perpendiculaires passant par son centre, l’une parallèle à l’hypoténuse. Les quatre parts et le petit carré remplissent le carré de l’hypoténuse.',
    'Le carré de côté 3 se place au milieu de celui de côté 5.', dessinPerigal(), [27,70,356,130]),
  f('voronoi', 'Régions au plus proche site', 'diagramme de Voronoï|cellule de Voronoï',
    'Chaque cellule d’un diagramme de Voronoï regroupe les points les plus proches d’un même site. Sur une arête commune, deux distances sont égales et aucune autre n’est plus courte.',
    'La frontière est découpée dans des médiatrices.', dessinVoronoi(), [23,66,261,128]),
  f('ellipse-reflexion', 'Réflexion d’un foyer vers l’autre', 'réflexion focale de l’ellipse|propriété optique des deux foyers',
    'Un rayon issu d’un foyer qui rebondit sur une ellipse selon la loi de réflexion repart vers l’autre foyer. La normale partage l’angle entre les directions vers les deux foyers.',
    'Les angles par rapport à la normale sont égaux.', (()=>{
      const X=137,Y=132,u=92,v=57,c=Math.sqrt(u*u-v*v),s=1.12,T=[n(X+u*Math.cos(s)),n(Y-v*Math.sin(s))];
      const vx=Math.cos(s)/u,vy=-Math.sin(s)/v,r=norme([vx,vy]);
      return joindre(e(X,Y,u,v,'none',B),a(X-c,Y,...T,M),a(...T,X+c,Y,M),
        point(X-c,Y,'F₁',O,0,18),point(X+c,Y,'F₂',O,0,18),segment(T,[T[0]-30*vx/r,T[1]-30*vy/r],O,2),d(...T,4,O),
        mot(317,106,'Normale',O,16),mot(317,141,'Rayon réfléchi',M,15));
    })(), [63,73,154,83]),
  f('rouleau-reuleaux', 'Largeur du triangle de Reuleaux', 'triangle de Reuleaux|courbe de Reuleaux à largeur constante',
    'On relie les sommets d’un triangle équilatéral par trois arcs, chacun centré au sommet opposé. La distance entre deux droites d’appui parallèles est constante, même si l’objet n’est pas un disque.',
    'Largeur constante, courbure non constante.', joindre(p('M88 149A100 100 0 0 1 138 62.4A100 100 0 0 1 188 149A100 100 0 0 1 88 149Z',M,2.5,Z),
      p('M88 163v-6m100 6v-6M88 173h100',O),ln(88,88,88,163,O,1),ln(188,88,188,163,O,1),
      d(138,62.4,3.5,B),d(88,149,3.5,B),d(188,149,3.5,B),mot(138,191,'largeur',O),mot(314,114,'Trois arcs',M,15),mot(314,145,'de même rayon',S,14)),
    [85,61,107,134], [88,173,188,173]),
  f('inversion-cercle', 'Inversion radiale autour d’un cercle', 'inversion géométrique de cercle|transformation par inversion circulaire',
    'L’inversion de rayon R envoie P sur la même demi-droite issue du centre O, de sorte que OP·OP′ = R². Un point intérieur différent du centre se retrouve à l’extérieur.',
    'Sur le cercle, les points restent fixes.', joindre(rond([113,130],51,B),ln(113,130,274,130,L),
      point(113,130,'O',S,0,17),point(138.5,130,'P',M,0,-11),point(215,130,'P′',O,0,-11),
      a(139,151,214,151,M),accolade(114,164,171,B),mot(139,191,'R',B),mot(317,101,'OP × OP′',M,15),mot(317,127,'= R²',M,16)), [104,114,123,83], [138.5,130,164,130,215,130]),
  f('aires-cavalieri', 'Aires par tranches de même longueur', 'principe de Cavalieri pour les aires|sections égales à chaque hauteur',
    'Deux figures de même hauteur ont la même aire si leurs intersections avec chaque droite horizontale ont la même longueur. Le rectangle et le parallélogramme ont ici des tranches égales mais déplacées.',
    'Comparer la longueur à toutes les hauteurs.', joindre(polygone([[46,166],[135,166],[135,89],[46,89]],B),polygone([[214,166],[303,166],[369,89],[280,89]],M),
      [104,130,154].map((y,i)=>{const x=n(214+(166-y)/77*66);return segment([46,y],[135,y],[L,O,L][i],2)+segment([x,y],[x+89,y],[L,O,L][i],2);}),
      a(145,130,237,130,O),mot(93,190,'rectangle',B),mot(291,190,'parallélogramme',M)), [36,124,341,13], [46,130,135,130,244.86,130,333.86,130]),
  f('bande-moebius', 'Recoller avec un demi-tour', 'bande de Möbius|recollement de Möbius',
    'On obtient une bande de Möbius en identifiant les deux extrémités d’un ruban après un demi-tour. Dans le développé, le bord du haut rejoint celui du bas : le ruban possède un seul bord.',
    'Suivre le bord change de côté dans le développé.', joindre(p('M72 96h272v74H72z',B,1.8,Z),a(75,115,75,150,O),a(341,151,341,114,O),
      p('M73 96h271m-271 74h271',M,3),p('M345 95C390 48 394 194 73 174',M,1.7),
      [['A',78,84],['A',339,193],['B',78,192],['B',339,84]].map(([s,x,y])=>mot(x,y,s,O,15)),
      p('M84 125h245m-244 0v18m244-18v18',L),mot(214,153,'un demi-tour',M,15)), [66,89,285,88], [73,96,344,96,344,170,74,170]),
];

function dessinPerigal(){
  const A=[40,94],B1=[132,94],C=[132,186],D=[40,186],O1=[86,140];
  const u=[40,105.5],v=[132,174.5],w=[120.5,94],z=[51.5,186];
  const couleurs=[M,O,P,B];
  const morceaux=[[v,C,z,O1],[z,D,u,O1],[u,A,w,O1],[w,B1,v,O1]];
  // Une première pièce est tournée pour aligner ses coupes de longueur 2,5
  // sur le bord cible. Les trois rotations suivantes laissent un carré de côté 3.
  const premier=[[0,0],[2.5,0],[2.8,.4],[0,2.5]], X=268,Y=83,k=23;
  const tours=morceaux.map((_,i)=>{const rot=u=>{let [x,y]=u;for(let j=0;j<i;j++) [x,y]=[5-y,x];return [n(X+k*x),n(Y+k*y)];};return premier.map(rot);});
  const petit=[[149,106],[218,106],[218,175],[149,175]];
  return joindre(morceaux.map((p,i)=>polygone(p,couleurs[i])), polygone(petit,S),
    tours.map((p,i)=>polygone(p,couleurs[i])), polygone(tours.map(p=>p[2]),S),
    d(...O1,3.5,O),a(226,140,257,140,M),mot(86,83,'Carré 4 × 4'),mot(184,95,'Carré 3 × 3'),mot(325,72,'Carré 5 × 5'));
}
function dessinVoronoi(){
  const sites=[[71,107],[208,99],[158,168]],fenetre=[[24,69],[279,69],[279,194],[24,194]];
  const cellules = sites.map(site => sites.filter(x=>x!==site).reduce((pol, autre)=>{
    const test = p => dist(p,site)**2-dist(p,autre)**2;
    return pol.flatMap((u,i)=>{
      const v=pol[(i+1)%pol.length],f=test(u),g=test(v);
      return [...(f<=0?[u]:[]),...(f*g<0?[interp(u,v,f/(f-g))]:[])];
    });
  },fenetre));
  return joindre(cellules.map((c,i)=>polygone(c,[B,P,M][i],['#1e3c55','#29344e','#193c40'][i])),
    sites.map((c,i)=>point(...c,['A','B','C'][i],[B,P,M][i],0,18)),
    mot(343,100,'Une cellule',S),mot(343,120,'par site',M,16),mot(343,167,'Arête : égalité',O,13));
}
