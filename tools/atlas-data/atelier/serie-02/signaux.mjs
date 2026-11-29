import { composer, joindre, mot as q, accolade } from './composer.mjs';
import { a, d, e, ln, p, r, k, pts, n, M, O, B, P, L, Z, S } from '../dessin.mjs';
const f=composer('elec','Tech','Électronique',O);
const log='Logique et bus', seq='Circuits séquentiels', analog='Circuits analogiques', mesure='Mesure et alimentation';
const fil=(x,y,X,Y,col=B,w=1.7)=>ln(x,y,X,Y,col,w);
const terre=(x,y,col=L)=>p(`M${x} ${y-13}v13m-9 0h18m-15 4h12m-9 4h6`,col,1.5);
const res=(x,y)=>p(`M${x} ${y}h7l4-6 7 12 7-12 7 12 7-12 7 12 4-6h7`,O,1.9);
const cap=(x,y)=>p(`M${x} ${y}v11m-12 0h24m-24 7h24m-12 0v12`,M,1.8);
const sortie=(x,y,nom,c=M)=>d(x,y,3.7,Z,c)+q(x,y-9,nom,c,14);
function chronogramme(id,rub,titre,alias,description,pied,cols,focus,extra=''){
  const hauteur=134/cols.length;
  const max=cols[0][1].length,px=i=>n(83+i*300/max),py=(ligne,v)=>n(66+(ligne+.9)*hauteur-18*v);
  const segs=cols.map(([label,vals,col],j)=>{
    if(vals.length!==max||vals.some(v=>v!==0&&v!==1)) throw Error(`Niveaux incohérents : ${id}`);
    const route=[[px(0),py(j,vals[0])],...vals.flatMap((v,i)=>[[px(i+1),py(j,v)],...(v!==vals[i+1]&&i<max-1?[[px(i+1),py(j,vals[i+1])]]:[])])];
    return { art: q(53,py(j,.2),label,col,14)+pts(route,col,2.45), route };
  });
  return f(id,rub,titre,alias,description,pied,
    joindre(Array.from({length:max+1},(_,i)=>fil(px(i),70,px(i),202,L,.8)),extra,segs.map(e=>e.art)),
    [77,Math.max(64,py(focus,1)-3),313,py(focus,0)-Math.max(64,py(focus,1)-3)+5],segs[focus].route.flat());
}
export default [
  f('demi-additionneur',log,'Somme et retenue du demi-additionneur','demi additionneur logique|addition binaire de deux bits avec retenue',
    'Pour deux bits A et B, la somme vaut A XOR B et la retenue vaut A AND B. Lorsque les deux entrées valent un, la somme basse est zéro et la retenue vaut un : le résultat binaire est 10.',
    'Le bit deux sort sur la retenue.', joindre(
      d(43,83,4,B),q(57,80,'A',B,15),d(43,173,4,B),q(57,190,'B',B,15),
      p('M47 83h55v29h60m-115 61h83v-40h32m-60-20v42h60m-32-22v43h32',L,1.7),
      r(163,97,78,51,Z,O,4),r(163,153,78,39,Z,M,4),q(202,128,'XOR',O,17),q(202,177,'AND',M,17),a(243,121,304,121,O),
      a(243,172,304,172,M),q(354,124,'somme 0',O,16),q(354,173,'retenue 1',M,16)), [151,149,246,45], [163,170,201,170,304,170,356,170]),
  f('multiplexeur',log,'Un sélecteur choisit une entrée','multiplexeur logique à deux entrées|sélection d’une voie avec un multiplexeur',
    'Lorsque S vaut un, ce multiplexeur 2 vers 1 transmet l’entrée D1 ; sinon il transmet D0. Le signal de sélection choisit la voie et ne sert pas de donnée de sortie.',
    'Deux sources possibles, une seule sortie.', joindre(
      q(74,87,'D0',B,16),q(74,150,'D1',M,16),p('M47 103h107m-107 62h107',L,1.8),
      p('M154 76l118 35v41l-118 36z',B,2,Z),p('M151 165h31l54-34',M,2.8),a(236,131,345,131,M),
      fil(212,191,212,168,O),q(210,201,'S = 1',O),q(358,113,'sortie',M),d(183,164,4,O)), [42,122,349,60], [48,165,183,165,236,131,345,131]),
  f('demultiplexeur',log,'Acheminer une donnée vers une seule sortie','démultiplexeur logique deux voies|sélecteur de sortie par démultiplexeur',
    'Un démultiplexeur envoie une donnée commune vers une sortie choisie. Dans ce modèle à sorties actives hautes, les voies non sélectionnées restent à zéro ; la donnée n’est pas dupliquée vers toutes les voies.',
    'Une source, un trajet sélectionné.', joindre(
      a(47,129,130,129,B),q(76,114,'entrée',B),p('M143 104l128-30v111l-128-30z',B,2,Z),
      p('M144 130h34l53-32h82',M,2.7),a(311,98,349,98,M),fil(266,160,348,160,L),q(363,86,'Y0',M,15),q(363,178,'Y1 = 0',S),
      p('M209 189v-42',O,1.65),q(208,201,'voie 0',O,14),d(201,115,4,M)), [40,77,326,70], [49,129,178,129,232,98,350,98]),
  f('tristate-bus',log,'Laisser une ligne commune en haute impédance','haute impédance d’une sortie trois états|bus logique avec sorties tri state',
    'Quand le pilote A est actif et le pilote B est en haute impédance, A impose la valeur du bus. Haute impédance ne veut pas dire zéro : B se comporte ici comme presque déconnecté.',
    'Un seul pilote actif à la fois sur ce bus.', joindre(
      p('M48 78l77 33-77 34z',M,2,Z),p('M48 131l77 33-77 34z',B,2,Z),q(68,112,'A',M,15),q(68,168,'B',B,15),
      p('M126 111h46v32h199',M,3),p('M126 164h27m31 0h35v-22',L,1.8),d(153,164,3,O),d(184,164,3,O),
      p('M154 162l22-15',O,1.9),q(285,130,'bus = 1',M,16),q(191,192,'haute impédance',O)), [126,136,128,54]),
  f('drain-ouvert',log,'Une résistance rappelle la ligne à l’état haut','sortie à drain ouvert|ligne à collecteur ouvert avec rappel',
    'Une sortie à drain ouvert peut tirer une ligne vers le bas mais ne la pousse pas vers le haut. Quand les transistors de sortie sont bloqués, une résistance de rappel la ramène vers l’alimentation.',
    'Pour obtenir 1, tous les pilotes doivent relâcher.', joindre(
      p('M190 70v7l-6 4 12 7-12 7 6 4v24',O,2),q(235,84,'rappel',O,14),q(162,80,'V+',B,16),p('M50 123h326',M,2.55),
      [111,267].map(x=>joindre(d(x,123,4,M),p(`M${x} 125v17m0 23v16m-10-21 18-15`,B,1.8),terre(x,185),d(x,142,3,O),d(x,165,3,O))),
      q(341,109,'état haut',M)), [178,67,174,68], [190,72,190,122,269,122,348,122]),
  chronogramme('decodeur-une-sortie',log,'Décoder deux bits en une sortie active','décodeur binaire vers sorties exclusives|décodage logique deux bits vers quatre sorties',
    'Pour une commande stable, une seule sortie drapeau correspond au mot d’entrée. L’exemple suit les drapeaux Y1 et Y2 au cours des quatre mots ; les deux autres sorties ne sont pas dessinées.',
    'Le mot 10 active Y2 ; le mot 01 active Y1.',
    [['A',[0,0,1,1],B],['B',[0,1,0,1],P],['Y1',[0,1,0,0],O],['Y2',[0,0,1,0],M]],3),
  chronogramme('verrou-transparent',seq,'Verrou transparent pendant le niveau actif','verrou transparent logique D|latch D contrôlé par un niveau',
    'Lorsque la commande E vaut un, la sortie suit D. Quand E vaut zéro, le verrou garde la dernière valeur reçue. Un changement de D durant la fermeture ne change donc pas Q.',
    'La fenêtre transparente est un niveau, pas un seul front.',
    [['E',[0,1,1,1,0,0,1,1],O],['D',[0,0,1,0,1,1,1,0],B],['Q',[0,0,1,0,0,0,1,0],M]],2),
  chronogramme('compteur-divise',seq,'Diviser un rythme par deux avec une bascule qui alterne','compteur logique diviseur de fréquence|division par deux avec une bascule T',
    'Une bascule en mode alternance inverse sa sortie à chaque front montant. Il faut alors deux cycles d’horloge pour retrouver un cycle complet de Q.',
    'Deux périodes d’entrée donnent une période de sortie.',
    [['H',[0,1,0,1,0,1,0,1,0,1,0,1],B],['Q',[0,1,1,0,0,1,1,0,0,1,1,0],M]],1),
  chronogramme('registre-decalage',seq,'Un bit progresse dans un registre à décalage','registre à décalage série|bit transporté de bascule en bascule',
    'À chaque front, chaque étage prend l’ancienne valeur du précédent. Dans cette vue par cycles stables, un seul bit un parcourt trois étages successifs ; il n’apparaît pas partout en même temps.',
    'Chaque étage ajoute un cycle de retard.',
    [['Entrée',[1,0,0,0,0],O],['Q0',[0,1,0,0,0],B],['Q1',[0,0,1,0,0],P],['Q2',[0,0,0,1,0],M]],3),
  chronogramme('spi-echantillonnage',log,'Lire les données SPI sur le front choisi','échantillonnage SPI mode zéro|lecture SPI sur front montant',
    'Dans le mode SPI 0, on échantillonne sur les fronts montants quand la sélection active est basse. La donnée illustrée change sur un front descendant et reste stable près de chaque front montant lu.',
    'SCK au repos bas ; lecture aux fronts montants.',
    [['CS',[1,0,0,0,0,0,0,0,1],O],['SCK',[0,0,1,0,1,0,1,0,0],B],['MOSI',[0,1,1,0,0,1,1,0,0],M]],1),
  f('i2c-debut-fin',log,'Reconnaître le début et la fin sur un bus I²C','conditions START et STOP I2C|début et fin du transfert I2C',
    'Hors conditions particulières, les données restent stables quand l’horloge est haute. Avec SCL haute, une transition descendante sur SDA indique START, et une transition montante indique STOP.',
    'Même niveau d’horloge, deux sens de transition.', joindre(
      q(50,100,'SCL',B),q(50,163,'SDA',M),p('M78 98h54v16h48V98h52v16h50V98h14v16h27V98h50',B,2.6),
      p('M78 145h33v24h129v-24h63v24h39v-24h31',M,2.75),
      p('M111 82v98m231-98v98',O,1.3),q(110,195,'START',O,14),q(341,195,'STOP',O,14),d(112,155,4,O),d(342,155,4,O)),
    [102,78,249,106], [111,145,111,169,241,169,241,145,303,145,303,169,342,169,342,145]),
  f('uart-erreur-parite',log,'Contrôler une trame UART avec parité','contrôle de parité UART paire|bit de parité dans une trame UART',
    'Avec l’option de parité paire, le bit choisi rend pair le nombre de uns des bits utiles et de parité. Ici deux uns de données donnent un bit de parité zéro. Les bits de départ et d’arrêt ne sont pas comptés.',
    'La parité couvre les données, pas le départ ni l’arrêt.', joindre(
      p('M30 104h31v34h36v-34h36v34h36v-34h36v34h144v-34h38',M,2.7),
      [61,97,133,169,205,241,277,313,349].map(x=>fil(x,89,x,178,L,.85)),
      q(80,198,'départ',B),q(152,92,'deux uns',O,15),q(323,156,'parité 0',O,13),q(365,194,'arrêt',B),
      accolade(97,313,178,B),p('M117 88v11m69-11v11',O,1.5)), [96,83,252,100], [98,104,132,104,133,138,168,138,169,104,204,104,205,138,347,138]),
  f('suiveur-tension',analog,'Isoler un capteur avec un suiveur de tension','montage suiveur de tension|tampon analogique à gain unité',
    'Dans la plage de fonctionnement, le retour direct de la sortie sur l’entrée inverseuse fait suivre la tension d’entrée à la sortie. Le capteur voit l’entrée à haute impédance et ne fournit pas directement le courant de la charge.',
    'Même tension en idéal, pas même courant fourni.', joindre(
      p('M162 84l119 54-119 53z',B,2.4,Z),k(171,122,'+',M,16),k(171,168,'−',O,16),
      a(52,113,156,113,M),q(84,98,'capteur',M),p('M281 138h76m-54 0v55H135v-35h27',O,1.9),
      d(303,138,4,O),sortie(369,138,'Vout',M),q(264,104,'gain ≈ 1',B,15)), [128,133,252,64], [370,138,303,138,303,193,135,193,135,158,161,158]),
  f('sommateur-operationnel',analog,'Sommer deux tensions à résistances égales','sommateur inverseur à amplificateur|montage sommateur inverseur',
    'Dans ce modèle idéal, deux résistances d’entrée et la résistance de retour sont égales. Le montage inverseur additionne les tensions d’entrée et change le signe de la somme, tant qu’il ne sature pas.',
    'Deux entrées égales en poids dans cet exemple.', joindre(
      p('M232 96l79 43-79 43z',B,2,Z),q(244,125,'−',O,15),q(244,163,'+',M,15),
      q(46,89,'V1',B,14),q(46,132,'V2',B,14),res(68,87),res(68,129),p('M125 87h47v42h60m-107 0h46m0-42V73h48m57 0h54v66h42m-62 0h21',B,1.65),
      res(219,73),d(172,129,4,M),p('M231 157h-28v21',B,1.65),terre(203,191),q(343,113,'−(V1+V2)',M,13)), [63,64,314,84], [69,129,125,129,172,129,172,73,249,73,330,73,330,139,372,139]),
  f('resistance-pont-charge',analog,'La charge modifie un diviseur de tension','chargement d’un diviseur de tension|effet de charge sur un pont diviseur',
    'Quand la charge se branche à la sortie, elle est en parallèle avec la résistance basse du diviseur. Dans l’exemple idéal où les trois résistances valent R, la tension passe de V/2 à V/3.',
    'Le pont à vide et le pont chargé n’ont pas le même rapport.', joindre(
      p('M79 76h80m-40 0v7l-6 4 12 6-12 6 12 6-6 4v20h129m-129 0v10l-6 4 12 6-12 6 12 6-6 4v19h126',B,1.9),
      p('M245 130v9l-6 4 12 6-12 6 12 6-6 4v20',O,2),d(119,129,4,M),terre(119,198),q(172,109,'sortie',M),
      q(74,104,'R',B,15),q(74,159,'R',B,15),q(271,159,'R',O,15),q(344,124,'V/2 → V/3',M,17)), [107,119,159,73]),
  f('rl-courant',analog,'Le courant d’une bobine ne saute pas','continuité du courant dans une inductance|réponse en courant du circuit RL',
    'Après un échelon appliqué à un circuit RL série, le courant monte progressivement vers V/R. L’inductance n’accepte pas un saut de courant en présence d’une tension finie. Le temps caractéristique vaut L/R.',
    'Échelon en tension, montée progressive du courant.', joindre(
      p('M41 166v-75m0 75h121',L,1.5),p('M50 151h40V99h70',B,2.5),q(110,190,'tension',B,15),
      p('M220 171v-92m0 92h162',L,1.5),p('M226 163h4c9-27 24-51 50-64 24-12 54-16 99-19',M,2.8),
      p('M226 76h153m-102 97v-69',O,1.3),q(302,193,'courant',M,15),q(250,131,'L/R',O,13)),
    [216,67,169,108], [226,163,230,163,242,138,256,119,277,101,310,87,378,80]),
  f('rc-passe-haut',analog,'Un condensateur bloque la composante continue','filtre passe haut RC|sortie sur la résistance d’un circuit RC série',
    'Dans le filtre RC série dont la sortie est prise sur R, une tension d’entrée constante donne une sortie nulle après le transitoire. Un échelon provoque d’abord une excursion, puis un retour vers zéro.',
    'Le changement passe ; la composante continue ne reste pas.', joindre(
      p('M36 114h43m0-13v26m8-26v26m0-13h54v10l-5 4 10 7-10 7 10 7-5 4v17',M,1.9),terre(141,183),d(141,114,4,M),
      q(82,93,'C',O,15),q(166,148,'R',O,15),q(168,103,'sortie',M),
      p('M212 168h172m-166 0h21V96h146',L,1.5),p('M218 168h21V96c21 35 37 58 65 66 22 6 54 5 74 6',M,2.5),
      q(321,193,'retour vers zéro',M)), [210,84,179,89], [218,168,239,168,239,96,250,116,266,138,286,155,311,164,378,168]),
  f('c-mesure-impedance',mesure,'Une sonde de mesure peut charger le circuit','impédance d’entrée du voltmètre|chargement par la sonde de mesure',
    'Un voltmètre se met en parallèle avec le point mesuré et possède une impédance d’entrée finie. Si elle est comparable à l’impédance de la source, la connexion modifie la tension à mesurer ; une sonde à plus haute impédance réduit cet effet.',
    'La mesure raccorde une charge réelle.', joindre(
      p('M45 170V104h35m57 0h77v66H45',B,1.85),res(80,104),q(113,86,'source',B,14),
      p('M213 104h97v17m0 29v20h-98',M,1.75),e(310,136,18,15,Z,M),q(310,141,'V',M,15),d(214,104,4,O),
      d(214,170,4,O),q(343,187,'en parallèle',M),terre(70,184)), [205,94,154,85], [214,104,310,104,310,168,214,170]),
  f('condensateur-equivalent',analog,'Deux condensateurs en parallèle cumulent leurs capacités','condensateurs en parallèle en électricité|capacité équivalente de deux condensateurs parallèles',
    'En parallèle, les condensateurs voient la même tension. La charge totale vaut la somme des charges. Pour des condensateurs idéaux de 2 et 3 unités, la capacité équivalente vaut 5 unités.',
    'Même tension ; les quantités de charge s’ajoutent.', joindre(
      p('M45 92h161m-161 80h161m-129-80v22m0 30v28m85-80v22m0 30v28',B,1.65),cap(77,114),cap(162,114),
      q(108,122,'2',M,14),q(191,122,'3',O,14),d(77,92,3,M),d(162,92,3,O),
      a(226,130,271,130,M),p('M279 92h87m-87 80h87m-43-80v22m0 30v28',B,1.65),cap(323,114),q(356,123,'5',M,16)),
    [71,86,303,92]),
  f('mesure-efficace',mesure,'Valeur efficace d’une tension alternée','valeur efficace RMS d’un signal|tension efficace d’une sinusoïde',
    'Sur une résistance, une sinusoïde de crête 10 V chauffe en moyenne autant qu’une tension constante de 10 divisé par racine de deux volts. Sa moyenne signée vaut pourtant zéro.',
    'RMS conserve l’effet sur la puissance moyenne.', (()=>{
      const ptsV=Array.from({length:97},(_,i)=>[n(39+i*3.5),n(130-48*Math.sin(i/48*2*Math.PI))]);
      return joindre(fil(34,130,387,130,L),pts(ptsV,B,2.5),fil(42,96.06,376,96.06,O,1.9),
        q(291,86,'efficace ≈ 7,07 V',O,15),q(107,199,'moyenne : 0 V',S),d(...ptsV[12],4,M));
    })(), [38,80,343,55], [41,96.06,130,96.06,245,96.06,374,96.06]),
  f('aliasage-nyquist',mesure,'Deux fréquences passent par les mêmes échantillons','repliement spectral par échantillonnage|aliasage fréquentiel d’un signal',
    'Avec des prélèvements unitaires sur ce dessin, les cosinus de fréquences 1/4 et 3/4 de la fréquence d’échantillonnage donnent les mêmes valeurs. Les points seuls ne permettent pas de savoir lequel était présent.',
    'Sous-échantillonner peut masquer la fréquence réelle.', (()=>{
      const P=(t,f)=>[n(37+41*t),n(126-39*Math.cos(2*Math.PI*t*f))];
      return joindre(fil(36,126,374,126,L),[.25,.75].map((f,i)=>pts(Array.from({length:161},(_,j)=>P(j/20,f)),[M,B][i],i===0?2.7:1.35)),
        Array.from({length:9},(_,i)=>d(...P(i,.25),4.1,O)),q(119,194,'points identiques',O,14),q(304,194,'deux trajectoires',B));
    })(), [32,78,338,101]),
];
