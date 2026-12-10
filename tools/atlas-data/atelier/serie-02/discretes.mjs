import { composer, joindre, mot, cellule, point, accolade } from './composer.mjs';
import { a, d, e, ln, n, p, pts, r, croix, M, O, P, B, R, L, Z, S } from '../dessin.mjs';
const fiche=composer('maths','Mathématiques','Mathématiques — approfondissements',P);
const graphe=(id,titre,alias,exp,pied,figure,zone,trajet)=>fiche(id,'Graphes et parcours',titre,alias,exp,pied,figure,zone,trajet);
const disque=(x,y,nom,c=M)=>d(x,y,13,Z,c)+mot(x,y+5,nom,c,14);
const segment=(u,v,c=B,w=2)=>ln(...u,...v,c,w);
const noeuds=(points, lettres, couleurs=[])=>points.map((u,i)=>disque(...u,lettres[i],couleurs[i]??M));
const aretes=(points, liens)=>liens.map(([i,j,c,w])=>segment(points[i],points[j],c,w));
const cycle=points=>points.map((_,i)=>[i,(i+1)%points.length]);
const T=[[51,131],[126,77],[135,179],[228,126]];
const H=[[56,152],[90,79],[178,72],[219,151],[140,183]];
const C7=[[59,129],[85,83],[145,74],[198,100],[219,147],[181,182],[109,184]];
const etiq=(x,y,s,c=O)=>r(x-12,y-13,24,20,Z,'none',3)+mot(x,y+2,s,c,13);
const chemin=(points,ids)=>ids.map(i=>points[i]).flat();
const fleche=(u,v,c=B)=>{
  const [dx,dy]=v.map((x,i)=>x-u[i]);const d=Math.hypot(dx,dy);
  return a(n(u[0]+15*dx/d),n(u[1]+15*dy/d),n(v[0]-15*dx/d),n(v[1]-15*dy/d),c);
};
const mot2=(a,b,c)=>joindre(mot(327,103,a,S),mot(327,130,b,c,16));

export const graphes = [
  graphe('circuit-eulerien', 'Parcours eulérien : utiliser chaque arête', 'circuit eulérien d’un graphe|parcours fermé de toutes les arêtes',
    'Un circuit eulérien parcourt chaque arête une fois et revient au départ. Le sommet C a degré quatre ; on le traverse deux fois avant de quitter le circuit.',
    'Toutes les arêtes, pas tous les sommets une seule fois.', (()=>{
      const q=[[52,80],[53,174],[147,128],[242,77],[242,177]], ids=[0,1,2,3,4,2,0];
      return joindre(ids.slice(1).map((j,i)=>fleche(q[ids[i]],q[j],i<2||i===5?B:M)),noeuds(q,'ABCDE'),
        mot2('Deux passages','par C',O),mot(327,176,'Degrés pairs',S));
    })(), [34,69,225,113], [52,80,53,174,147,128,242,77,242,177,147,128,52,80]),
  graphe('cycle-hamilton', 'Cycle hamiltonien : visiter chaque sommet', 'cycle hamiltonien du graphe|circuit hamiltonien sur les sommets',
    'Un cycle hamiltonien revient au sommet de départ après avoir visité chacun des autres une seule fois. Il peut laisser de côté des arêtes. Dans ce graphe, les deux diagonales ne font pas partie du cycle choisi.',
    'Chaque sommet une fois ; des arêtes peuvent rester.', joindre(aretes(H,[[0,2,L],[1,3,L]]),cycle(H).map(([i,j])=>fleche(H[i],H[j],M)),noeuds(H,'ABCDE'),
      mot(323,102,'Diagonales',S,14),mot(323,123,'non nécessaires',S,14),p('M302 155h43m-34-4 7 8m9-8 7 8',L,2)), [39,62,199,139], chemin(H,[0,1,2,3,4,0])),
  graphe('pont-graphe', 'Une arête dont la suppression sépare', 'arête pont d’un graphe|arête coupante dans un graphe',
    'On appelle pont une arête dont la suppression augmente le nombre de composantes connexes. Dans cette figure, supprimer BD sépare deux cycles, alors que supprimer un côté de l’un des cycles le laisse connecté.',
    'Un pont n’appartient à aucun cycle.', (()=>{
      const q=[[43,84],[107,120],[43,168],[241,131],[304,79],[358,131],[304,183]];
      return joindre(aretes(q,[[0,1],[1,2],[2,0],[1,3,O,3],[3,4],[4,5],[5,6],[6,3]]),
        noeuds(q,'ABCDEFG',[B,O,B,O,B,B,B]),croix(174,121,R),mot(174,104,'pont',O,15),mot(174,170,'deux blocs',S));
    })(), [96,99,164,46], [108,120,240,131]),
  graphe('point-articulation', 'Sommet qui sépare le graphe', 'sommet d’articulation du graphe|sommet coupant dans un graphe',
    'Retirer C ainsi que ses arêtes incidentes sépare deux cycles. C est un sommet d’articulation, alors qu’aucune des arêtes de l’exemple n’est un pont.',
    'Ici, il faut retirer un sommet pour séparer.', joindre(p('M43 88h55L164 131 98 174H43z',B,2),p('M164 131l71-52h42v104h-42z',M,2),
      noeuds([[43,88],[43,174],[164,131],[98,88],[98,174],[235,79],[277,79],[277,183],[235,183]],'ABCDEFGHI',[B,B,O,B,B,M,M,M,M]),
      p('M171 107l29-22h41',O,1.5),mot(197,71,'pivot',O),mot(340,133,'aucun pont',S,15)), [139,100,52,57]),
  graphe('arbre-couvrant-minimal', 'Arbre couvrant de poids minimal', 'arbre couvrant de poids minimal|arbre couvrant minimal pondéré',
    'Relier tous les sommets en minimisant la somme des poids donne un arbre couvrant minimal. Dans l’exemple, choisir les poids 1, 2 et 3 relie les quatre sommets, sans utiliser les arêtes de poids 4 et 7.',
    'Les trois arêtes retenues coûtent 6 au total.', joindre(aretes(T,[[0,1,M,3],[0,2,L],[1,2,M,3],[1,3,L],[2,3,M,3]]),noeuds(T,'ABCD'),
      etiq(82,104,'1',M),etiq(93,159,'7',S),etiq(131,127,'2',M),etiq(171,99,'4',S),etiq(191,150,'3',M),mot2('Poids total','1 + 2 + 3',M)),
    [34,62,212,137], chemin(T,[0,1,2,3])),
  graphe('coloration-impair', 'Trois couleurs pour un cycle impair', 'coloration du cycle impair|nombre chromatique du cycle impair',
    'Un cycle à sept sommets ne peut pas alterner seulement deux couleurs jusqu’à la fermeture. Après avoir donné deux couleurs aux six premiers sommets, le dernier a déjà un voisin de chacune des deux couleurs.',
    'Ici, trois couleurs sont nécessaires et suffisent.', joindre(aretes(C7,cycle(C7)),noeuds(C7,'ABCDEFG',[B,M,B,M,B,M,O]),
      mot(319,104,'G touche A et F',O,14),d(282,135,4,B),d(356,135,4,M),p('M286 135l21 29h20l24-29',L,1.6),d(316,166,5,O)),
    [45,60,192,141], chemin(C7,[0,1,2,3,4,5,6])),
  graphe('appariement-augmentant', 'Améliorer un appariement par alternance', 'chemin augmentant d’un appariement|chemin alternant du couplage',
    'Les arêtes d’un appariement n’ont aucun sommet commun. Un chemin alternant qui relie deux sommets libres permet d’ajouter une paire nette en inversant quelles arêtes du chemin sont retenues.',
    'Une arête retirée, deux arêtes ajoutées.', (()=>{
      const q=[[55,97],[55,167],[213,97],[213,167]];
      return joindre(aretes(q,[[0,3,M,2],[3,1,O,4],[1,2,M,2],[0,2,L,1]]),noeuds(q,'ABXY',[M,O,M,O]),
        mot(130,184,'appariée B–Y',O,13),mot(324,110,'A–Y et B–X',M,15),mot(324,137,'après inversion',S));
    })(), [34,79,199,106], [55,97,213,167,55,167,213,97]),
  graphe('hall-mariage', 'Obstacle du théorème de Hall', 'condition de Hall pour un appariement|obstacle à un appariement selon Hall',
    'Pour apparier tous les sommets de gauche, chaque sous-ensemble de gauche doit avoir au moins autant de voisins distincts que de sommets. A et B ne voient que X : deux sommets ne peuvent pas être appariés au même X.',
    'Deux candidats, un seul voisin : condition violée.', (()=>{
      const q=[[72,80],[72,130],[72,180],[219,109],[219,178],[219,71]];
      return joindre(aretes(q,[[0,3,O],[1,3,O],[2,4,B],[2,5,B]]),noeuds(q,'ABCXYZ',[O,O,B,O,B,B]),
        p('M46 76h-10v61h10m207-39h9v22h-9',O,2),mot(324,109,'2 candidats',O,16),mot(324,148,'1 voisin',O,16));
    })(), [26,67,245,83]),
  graphe('flot-coupe-min', 'Capacité de coupe et flot maximal', 'théorème flot maximal coupe minimale|capacité d’une coupe de flot',
    'Dans la coupe colorée, les arêtes quittant le côté contenant S ont des capacités 2 et 3. Le flot ne peut donc pas dépasser 5. Envoyer 2 par A et 3 par B atteint cette borne.',
    'Une coupe borne le flot ; ici la borne est réalisable.', (()=>{
      const q=[[45,132],[155,84],[157,173],[257,132]];
      return joindre([[0,1],[0,2],[1,3],[2,3]].map(([i,j],i2)=>fleche(q[i],q[j],i2<2?O:M)),noeuds(q,'SABT'),
        p('M94 69v127',O,2),etiq(119,96,'2'),etiq(120,164,'3'),etiq(211,94,'4',M),etiq(218,163,'3',M),mot2('Borne de coupe','2 + 3',O));
    })(), [29,66,246,135], [45,132,157,173,257,132]),
  graphe('graphe-complement', 'Arêtes manquantes du graphe complémentaire', 'graphe complémentaire sur les mêmes sommets|complément d’un graphe simple',
    'Le complément conserve les sommets mais relie deux sommets distincts exactement quand l’arête était absente. En réunissant les deux dessins, on obtient toutes les paires, chacune une seule fois.',
    'Sur quatre sommets : 2 arêtes d’un côté, 4 de l’autre.', (()=>{
      const q=[[58,105],[131,94],[138,165],[63,171]],q2=q.map(([x,y])=>[x+221,y]);
      return joindre(aretes(q,[[0,1,B],[2,3,B]]),noeuds(q,'ABCD'),aretes(q2,[[0,2,O],[0,3,O],[1,2,O],[1,3,O]]),noeuds(q2,'ABCD'),
        p('M213 68v124',L,1),mot(98,194,'Original',B),mot(320,194,'Complément',O));
    })(), [262,76,112,114]),
  graphe('graphe-ligne', 'Les arêtes deviennent des sommets', 'graphe des arêtes adjacentes|graphe ligne d’un graphe',
    'Dans le graphe ligne, chaque sommet représente une arête du graphe original. Les trois arêtes incidentes au centre de l’étoile deviennent ici trois sommets tous reliés entre eux.',
    'Une étoile de trois arêtes donne un triangle.', (()=>{
      const q=[[117,128],[55,91],[56,177],[175,130]],v=[[300,87],[268,172],[354,172]];
      return joindre(aretes(q,[[0,1,B],[0,2,M],[0,3,O]]),noeuds(q,'SABC'),
        etiq(86,97,'a',B),etiq(86,169,'b',M),etiq(147,116,'c',O),a(193,126,242,126,S),
        aretes(v,cycle(v)),noeuds(v,'abc',[B,M,O]));
    })(), [244,69,128,124]),
  graphe('composantes-fortement', 'Composantes fortement connexes', 'composante fortement connexe|condensation d’un graphe orienté',
    'Dans une composante fortement connexe, tout sommet peut rejoindre tout autre en suivant le sens des arêtes. Une flèche d’un groupe vers le suivant ne les fusionne pas si aucun trajet ne retourne.',
    'Aller et revenir dans le même groupe.', (()=>{
      const q=[[49,119],[117,85],[132,166],[246,117],[350,117]];
      return joindre(e(95,127,67,63,'none',B),e(298,117,76,30,'none',M),[[0,1],[1,2],[2,0],[2,3]].map(([i,j])=>fleche(q[i],q[j],j===3?O:B)),
        p('M248 104Q298 70 347 104m-10-2l10 2-6-8M351 130Q298 166 249 130m7 10l-7-10 11 3',M,1.7),noeuds(q,'ABCDE'),mot(205,192,'pas de retour vers A, B ou C',O,14));
    })(), [123,101,137,82], [132,166,246,117]),
  graphe('petit-graphe-petersen', 'Petersen : un pentagone et une étoile', 'graphe de Petersen|graphe cubique de Petersen',
    'Le graphe de Petersen a dix sommets de degré trois. Il se dessine par un pentagone et un pentagramme reliés sommet à sommet. Les croisements de traits à l’intérieur ne sont pas des sommets.',
    'Dix sommets, quinze arêtes, degré trois.', (()=>{
      const pts = r=>Array.from({length:5},(_,i)=>{const a=i*2*Math.PI/5-Math.PI/2;return [n(129+r*Math.cos(a)),n(131+r*Math.sin(a))];});
      const u=pts(59),v=pts(32);
      return joindre(aretes(u,cycle(u)),v.map((p,i)=>segment(u[i],p,L)),aretes(v,v.map((_,i)=>[i,(i+2)%5,M])),
        u.map(p=>d(...p,4,B)),v.map(p=>d(...p,4,M)),mot(309,104,'10 sommets',B,15),mot(309,131,'15 arêtes',S,15),mot(309,159,'3 par sommet',M,14));
    })(), [64,65,128,124]),
  graphe('graphe-complet-biparti-plan', 'K₃,₃ ne se dessine pas sans croisement', 'non planarité du graphe K trois trois|graphe des trois maisons et trois services',
    'Dans un dessin plan simple et biparti de K₃,₃, chaque face aurait au moins quatre côtés. Pour six sommets et neuf arêtes, Euler donnerait cinq faces, donc au moins 20 côtés de faces. Or chaque arête ne compte que deux fois, ce qui donne 18.',
    '20 > 18 : un dessin plan serait impossible.', (()=>{
      const q=[[49,81],[49,131],[49,181],[236,81],[236,131],[236,181]];
      return joindre(aretes(q,q.slice(0,3).flatMap((_,i)=>q.slice(3).map((_,j)=>[i,j+3,i===j?B:L]))),
        noeuds(q,'ABCXYZ',[B,B,B,O,O,O]),mot(325,111,'2 × 9 = 18',B,16),mot(325,150,'4 × 5 = 20',O,16));
    })(), [32,64,222,136]),
  graphe('graphe-lineaire-poids', 'Une route courte avec plus de sauts', 'plus court chemin pondéré|distance pondérée dans un graphe',
    'On minimise une somme de poids, pas le nombre de segments. Directement de A vers D, le coût est 9. Par B puis C, trois arêtes de poids 2 totalisent 6.',
    'Trois petits coûts l’emportent sur un grand.', (()=>{
      const q=[[55,150],[111,84],[224,92],[276,154]];
      return joindre(aretes(q,[[0,1,M,3],[1,2,M,3],[2,3,M,3],[0,3,O,2],[0,2,L,1]]),noeuds(q,'ABCD'),
        etiq(79,115,'2',M),etiq(168,86,'2',M),etiq(253,118,'2',M),etiq(164,149,'9'),etiq(151,111,'8',S),mot(345,128,'6 < 9',M,18));
    })(), [34,65,258,107], [55,150,111,84,224,92,276,154]),
];

const calc=(id,titre,alias,exp,pied,figure,zone,trajet)=>fiche(id,'Combinatoire et codage',titre,alias,exp,pied,figure,zone,trajet);
const qbits=(x,y,bits,c=M,w=34)=>bits.map((s,i)=>cellule(x+w*i,y,w-5,28,`${s}`,Array.isArray(c)?c[i]:c));
const matrice=(x,y,t,note,d=28)=>joindre(t.map((row,i)=>row.map((v,j)=>cellule(x+j*d,y+i*d,d-4,d-4,`${v}`,(v?M:L),13))),mot(x+(t[0].length*d-4)/2,y+t.length*d+11,note));
export const combinatoire = [
  calc('code-gray', 'Code de Gray : un bit change', 'code de Gray binaire|compteur Gray à quatre états',
    'Dans le code de Gray cyclique sur deux bits, 00, 01, 11, 10 se succèdent. Une seule position change entre états voisins, y compris entre le dernier et le premier.',
    'Le retour à 00 ne change lui aussi qu’un bit.', joindre(qbits(65,69,[0,0]),qbits(286,69,[0,1]),qbits(286,162,[1,1]),qbits(65,162,[1,0]),
      a(137,83,275,83,O),a(318,103,318,156,B),a(278,177,139,177,O),a(98,158,98,107,B),
      mot(205,106,'bit droit',O),mot(205,163,'bit droit',O),mot(236,135,'bit gauche',B),mot(161,135,'bit gauche',B)),
    [61,65,295,130], [98,83,318,83,318,177,98,177,98,83]),
  calc('parite-bits', 'Vérifier un bit de parité paire', 'contrôle de parité paire|bit de parité paire',
    'On choisit un bit qui rend pair le nombre total de 1. Un seul basculement transforme ce nombre pair en impair : l’erreur est détectée. Deux basculements peuvent rester invisibles.',
    'Détecter une erreur simple ne dit pas où elle est.', joindre(qbits(40,82,[1,0,1,1,1],[B,B,B,B,O]),qbits(40,151,[1,1,1,1,1],[B,R,B,B,O]),
      a(88,114,88,145,R),accolade(176,205,118,O),mot(191,136,'parité',O),mot(294,101,'4 uns : pair',M,15),
      mot(294,170,'5 uns : impair',R,15),croix(370,166,R)), [64,77,49,112], [88,96,88,164]),
  calc('distance-hamming', 'Distance de Hamming position par position', 'distance de Hamming entre mots binaires|positions différentes selon Hamming',
    'La distance de Hamming entre deux mots de même longueur compte les positions où les symboles diffèrent. Ici, seules les positions 2 et 5 diffèrent : la distance vaut deux.',
    'On compare des positions alignées.', joindre(qbits(40,79,[1,0,0,1,1]),qbits(40,156,[1,1,0,1,0]),
      [88,190].map(x=>p(`M${x} 111v37m-4-7 4 7 4-7`,O,2)),mot(316,103,'Deux positions',O,16),mot(316,131,'seulement',S),
      mot(316,170,'distance = 2',M,16)), [66,74,145,115]),
  calc('code-hamming-syndrome', 'Syndrome d’un code de Hamming (7,4)', 'syndrome du code de Hamming|correction Hamming avec sept bits',
    'Les contrôles de parité couvrent les indices dont un bit binaire donné vaut 1. Pour une seule erreur à l’indice cinq, les contrôles 1 et 4 échouent : 1 + 4 localise la position.',
    'La correction suppose ici au plus une erreur.', joindre(qbits(42,110,[1,2,3,4,5,6,7],[B,B,M,B,R,M,M],34),
      p('M56 108V87h204v21m-136 0V87m68 0v21',O,1.5),p('M90 141v37h170v-37m-136 0v37m102-37v37',L,1.5),
      p('M158 140v21h102v-21m-68 0v21m34-21v21',P,1.65),mot(154,76,'test 1',O),mot(260,198,'tests 2 et 4',S),mot(337,110,'1 + 4',O,16),
      mot(337,137,'→ case 5',R,16)), [173,80,37,91]),
  calc('tiroirs-dirichlet', 'Placer plus d’objets que de tiroirs', 'principe des tiroirs de Dirichlet|argument du pigeonhole',
    'Si l’on place quatre objets dans trois tiroirs, au moins un tiroir contient au moins deux objets. Sinon chaque tiroir aurait au plus un objet, donc le total ne dépasserait pas trois.',
    'Le tiroir double existe ; son identité n’est pas imposée.', joindre([43,140,242].map((x,i)=>p(`M${x} 128v53h69v-53m-50 16h29`,[B,M,O][i],2,Z)),
      [70,165,185,277].map((x,i)=>d(x,i===1?86:91,7,[B,M,M,O][i])),a(70,104,70,155,B),a(164,99,164,155,M),
      a(187,105,189,154,M),a(277,104,277,156,O),d(70,162,6,B),d(164,162,6,M),d(189,162,6,M),d(277,162,6,O),mot(351,147,'4 > 3',O,18)),
    [132,75,87,113], [164,86,164,162,189,162,185,91]),
  calc('inclusion-exclusion', 'Compter une intersection une seule fois', 'principe d’inclusion exclusion|formule union intersection de deux ensembles',
    'Additionner les tailles de deux ensembles compte leur intersection deux fois. On soustrait une copie de l’intersection. Avec 5 et 4 éléments dont 2 communs, l’union compte 7 éléments.',
    '5 + 4 − 2 = 7 éléments dans l’union.', joindre(e(124,128,77,53,'#1d3a50',B),e(185,128,74,53,'none',O),
      p('M156 80A74 53 0 0 0 156 176A77 53 0 0 0 156 80Z',M,1.5,'#213e4a'),
      mot(94,136,'3',B,19),mot(153,136,'2',M,19),mot(221,136,'2',O,19),mot(331,117,'5 + 4 − 2',M,17),mot(331,153,'= 7',S,17)),
    [109,75,89,112]),
  calc('catalan-chemins', 'Chemins de Catalan sous la diagonale', 'chemins de Catalan sous la diagonale|nombre de chemins de Dyck de taille trois',
    'Sur une grille 3 par 3, un chemin à pas droite et haut doit rester sous ou sur la diagonale. Sur les vingt trajets sans contrainte, cinq seulement respectent cette frontière.',
    'Le trajet qui passe au-dessus est exclu.', joindre(
      [0,1,2,3].map(i=>p(`M${39+i*39} 66V183M39 ${66+i*39}h117`,L,1.1)),ln(39,183,156,66,B,2),
      p('M39 183h78v-39h39v-78',M,3),p('M39 183v-78h117v-39',R,2.8),d(39,183,4,O),d(156,66,4,O),
      mot(270,91,'Sous la diagonale',B,15),mot(270,129,'5 parcours admis',M,16),mot(270,169,'20 au total',S,14)),
    [35,62,126,126], [39,183,117,183,117,144,156,144,156,66]),
  calc('coefficient-multinomial', 'Permuter un mot avec lettres répétées', 'coefficient multinomial des permutations|permutations d’un multiensemble de lettres',
    'En étiquetant les deux A de AAB, on peut permuter trois objets distincts de six façons. En effaçant les étiquettes, chaque mot apparaît deux fois, donc il reste trois ordres différents.',
    'Diviser par les permutations des lettres indiscernables.', joindre(
      [['A₁A₂B','A₂A₁B','AAB'],['A₁BA₂','A₂BA₁','ABA'],['BA₁A₂','BA₂A₁','BAA']].map(([a1,a2,s],i)=>{
        const x=26+i*126;return cellule(x,72,99,25,a1,B,14)+cellule(x,109,99,25,a2,O,14)+
          p(`M${x+28} 135l21 20 21-20m-21 20v8`,L,1.7)+cellule(x+10,165,78,29,s,M,15);
      })), [23,69,357,128]),
  calc('bool-mini-karnaugh', 'Regrouper des bits voisins dans Karnaugh', 'tableau de Karnaugh deux variables|regroupement dans une carte de Karnaugh',
    'Les deux cases où la sortie vaut un sont ici dans la colonne B = 1. Puisque la valeur de A peut changer entre ces deux cases, la fonction simplifiée ne dépend que de B.',
    'Une variable qui change dans le groupe disparaît du terme.', joindre(matrice(94,95,[[0,1],[0,1]],'sorties',44),mot(78,120,'A=0',B),mot(78,164,'A=1',B),
      mot(114,83,'B=0',S),mot(159,83,'B=1',O),p('M134 91q0-4 6-4h37q5 0 5 6v88q0 6-6 6h-36q-6 0-6-6Z',O,2),
      a(186,135,244,135,O),mot(323,120,'sortie = B',M,17),mot(323,155,'A indifférente',S)), [132,75,53,116], [159,115,159,159]),
  calc('recurrence-dominos', 'Deux étapes d’une preuve par récurrence', 'preuve par récurrence sur les entiers|initialisation et hérédité en récurrence',
    'Il faut établir un premier rang puis prouver que tout rang vrai entraîne le rang suivant. L’implication seule peut rester vraie sans qu’aucun rang ne soit établi.',
    'Un premier appui, puis une implication répétable.', joindre(
      [0,1,2,3].map(i=>r(91+i*76,90,23,70,Z,i===0?O:B,3)),mot(102,135,'0',O,16),mot(178,135,'1',B,16),mot(254,135,'2',B,16),mot(331,135,'…',B,17),
      a(42,125,83,125,O),[0,1,2].map(i=>a(118+i*76,148,162+i*76,148,M)),mot(85,185,'initialisation',O),mot(270,185,'hérédité',M)),
    [40,112,312,48], [44,125,102,125,102,148,330,148]),
  calc('paire-de-cantor', 'Énumérer les paires par diagonales', 'énumération diagonale des paires de Cantor|bijection de Cantor pour deux entiers',
    'Chaque diagonale i + j = constante ne contient qu’un nombre fini de paires d’entiers naturels. En parcourant les diagonales successivement, on atteint toute paire, sans en répéter.',
    'Parcourir une diagonale avant de passer à la suivante.', joindre(
      [0,1,2,3].map(i=>p(`M${46+i*38} 68v117m-0-3h-5M45 ${182-i*37}h118`,L,1.1)),
      p('M46 182l38 0-38-37v-37l76 74h38L46 71',M,2.5),
      [[46,182],[84,182],[46,145],[46,108],[84,145],[122,182],[160,182],[122,145],[84,108],[46,71]].map(([x,y],i)=>point(x,y,`${i}`,i<3?O:B,9,i===9?5:-6)),
      mot(291,103,'Diagonales i + j',S,15),mot(291,145,'Chaque paire arrive',M,16)),
    [35,65,132,130], [46,182,84,182,46,145,46,108,122,182,160,182,46,71]),
  calc('triangulation-polygone', 'Décomposer un polygone convexe en triangles', 'triangulation en éventail du polygone|nombre de triangles dans un polygone convexe',
    'Depuis un sommet d’un polygone convexe, tracer les diagonales vers les sommets non adjacents donne un éventail de triangles sans recouvrement. Sept côtés donnent exactement cinq triangles.',
    'Pour k sommets, il y a k − 2 triangles.', (()=>{
      const q=[[64,137],[92,80],[165,73],[228,111],[218,169],[167,193],[102,182]];
      return joindre(q.slice(1,-1).map((v,i)=>pts([q[0],v,q[i+2],q[0]],[M,B,O,P,S][i],1.8,['#244154','#273b53','#423747','#332e49','#203746'][i])),
        d(...q[0],5,M),mot(320,111,'7 côtés',S,16),mot(320,153,'5 triangles',M,16));
    })(), [57,69,180,128]),
];

export default [...graphes,...combinatoire];
