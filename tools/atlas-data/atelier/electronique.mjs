import { atelier, a, d, g, ln, m, p, pts, r, t, I, M, O, B, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('elec', 'Tech', 'Électronique', O);
const ana = 'Circuits analogiques', log = 'Logique et bus', inst = 'Mesure et alimentation';
const z = (x,y,j,h,c=B) => pts([[x,y],[x+j/7,y+h/2],[x+2*j/7,y-h/2],[x+3*j/7,y+h/2],[x+4*j/7,y-h/2],[x+5*j/7,y+h/2],[x+6*j/7,y-h/2],[x+j,y]],c);
const masse = (x,y,c=B) => p(`M${x} ${y}v8m-12 0h24m-20 5h16m-12 5h8`,c,1.7);
function diode(x,y,X,Y,c) {
  const dx = X-x, dy = Y-y, len = Math.hypot(dx,dy), i = dx/len, j = dy/len;
  const point = (w,h=0) => [x+dx/2+w*i-h*j,y+dy/2+w*j+h*i];
  const barre = [point(7,10),point(7,-10)];
  return pts([[x,y],point(-9)],c) + pts([point(-9,8),point(7),point(-9,-8),point(-9,8)],c,1.6,Z) + pts(barre,c) + pts([point(7),[X,Y]],c);
}

export default [
  f('diviseur', ana, 'Pont diviseur de tension à vide', 'pont diviseur de tension|diviseur résistif à vide|resistive voltage divider',
    'Deux résistances traversées par le même courant partagent la tension appliquée. Avec deux résistances égales et une sortie non chargée, le milieu se trouve à la moitié de la tension.',
    p('M111 71h55v27m0 20v19m0 19v23', B) + d(111,71,4,B) + t(34,77,'5 V',B,17) +
    r(151,98,30,20,Z,B,2) + r(151,137,30,20,Z,B,2) + t(82,113,'1 kΩ',S,15) + t(82,153,'1 kΩ',S,15) + masse(166,177) +
    d(166,128,5,M) + a(170,128,290,128,M) + d(294,128,5,F,M) +
    t(302,134,'2,5 V',M,18) + t(238,169,'Sortie à vide',O,15),
    'À résistances égales, la tension se partage en deux.',
    [g('pont diviseur de tension|la moitié de la tension', [152, 92, 237, 66], [166, 129, 294, 129])]),
  f('rc', ana, 'Temps de charge dans un circuit RC', 'constante de temps RC|charge exponentielle RC|temps de charge RC',
    'Après un échelon de tension, le condensateur idéal se charge vers la tension de la source. Au temps τ = R × C, il atteint environ 63 % de la valeur finale.',
    p('M41 145V94h25m47 0h44v25m-17 0h34m-34 9h34m-17 0v48H41V158M26 145h30M32 158h18', B, 2) + z(66,94,47,16) +
    t(83,78,'R',B,16) + t(177,128,'C',B,16) + t(49,198,'Échelon',S,14) +
    a(223,189,389,189,B) + a(223,189,223,70,B) + ln(226,82,386,82,L,1.1) +
    pts(Array.from({length:32},(_,i)=>[223+i*5.05,82+107*Math.exp(-i*5.05/44)]),M,2.4) +
    p('M223 121.36h44v67', O, 1.4) + d(267,121.36,4,O) + t(273,143,'63 %',O,15) + m(268,202,'τ',O,15),
    'Une constante de temps fixe un repère, pas la fin.',
    [g('environ 63|constante de temps RC', [221, 78, 165, 118], [223, 189, 239, 156, 251, 139, 267, 121])]),
  f('pont-diodes', ana, 'Trajet du courant dans un pont de diodes', 'pont de diodes redresseur|redressement par pont de diodes|bridge rectifier',
    'Dans un pont, deux diodes conduisent pour chaque polarité de la source alternative. La figure suit une seule demi-alternance : la polarité aux bornes de la charge reste la même à l’autre.',
    diode(74,134,198,78,M) + diode(316,134,198,78,L) + diode(198,186,74,134,L) + diode(198,186,316,134,M) +
    d(74,134,4,B) + d(316,134,4,B) + d(198,78,4,M) + d(198,186,4,M) +
    p('M205 78h178v36m0 39v33H204', M, 2.3) + r(370,114,26,39,Z,M,2) +
    m(74,120,'+', O, 18) + m(316,120,'−',O,18) + m(66,172,'CA',S,14) + m(322,174,'CA',S,14) +
    t(217,72,'Sortie +',M,13) + t(217,201,'Sortie −',M,13) + m(361,104,'Charge',M,13),
    'Le trajet en vert correspond à la polarité montrée.',
    [g('deux diodes conduisent|pont de diodes redresseur', [64, 65, 332, 134], [76,134,198,78,383,78,383,187,198,187,316,134])]),
  f('roue-libre', ana, 'Diode de roue libre après coupure', 'diode de roue libre|roue libre de bobine|flyback diode',
    'Quand l’interrupteur ouvre le circuit, le courant dans la bobine ne s’arrête pas immédiatement. La diode fournit une boucle temporaire à ce courant, qui décroît.',
    p('M45 147v-36m-9 0h18m-23-10h28m-14 0V81h158m0 77v35H45v-12', B, 2.1) + d(45,147,4,B) + d(45,178,4,B) + ln(45,147,66,166,O) +
    p('M203 81v11c-18 0-18 11 0 11-18 0-18 11 0 11-18 0-18 11 0 11-18 0-18 11 0 11v22', M, 2.3) +
    p('M205 81h114v18m0 59h-113', M, 2.3) + diode(319,158,319,98,M) + d(203,81,4,M) + d(203,158,4,M) +
    t(107,120,'Bobine',M,16) + a(221,103,221,145,M) + a(340,145,340,103,M) + t(80,176,'Ouvert',O,15) + t(279,188,'Diode',M,15),
    'La diode ferme une boucle malgré l’interrupteur ouvert.',
    [g('courant dans la bobine|diode de roue libre', [183, 74, 167, 94], [206, 81, 206, 158, 319, 158, 319, 81, 206, 81])]),
  f('inverseur', ana, 'Gain d’un amplificateur inverseur', 'montage amplificateur inverseur|gain d’un AOP inverseur|inverting op amp',
    'Dans un montage idéal avec contre-réaction et hors saturation, la sortie est opposée à l’entrée. Le rapport des résistances fixe le gain, qui vaut ici moins deux.',
    p('M202 107l100 37-100 40z', B, 2, Z) + m(214,127,'−',I,16) + m(215,169,'+',I,16) +
    p('M32 122h31m62 0h76m-42 0V77h55m61 0h51v68m-25 0h91M201 165h-42v15', M, 2) +
    z(63,122,62,16,O) + z(214,77,61,16,O) + masse(159,180) + d(159,122,4,M) + d(327,145,4,M) +
    t(36,111,'Entrée',B,14) + t(87,147,'Ri',O,15) + t(238,67,'Rf',O,15) + t(334,134,'Sortie',M,14) + t(243,194,'Gain = −Rf / Ri',I,15),
    'Ici Rf = 2 × Ri, donc le gain vaut −2.',
    [g('contre réaction|gain d’un AOP inverseur', [152, 59, 239, 96], [327,145,327,77,160,77,160,123])]),
  f('schmitt', ana, 'Hystérésis d’un trigger de Schmitt', 'hystérésis du trigger de Schmitt|trigger de Schmitt|comparateur à hystérésis',
    'Le seuil en montée diffère du seuil en descente. Entre les deux seuils, la sortie dépend de son état précédent. Cet exemple est non inverseur.',
    a(47,191,387,191,B) + a(47,191,47,71,B) +
    p('M62 164h222V94h84', M, 2.6) + p('M368 94H152v70H62', O, 2.6) +
    a(213,164,263,164,M) + a(286,139,286,109,M) + a(235,94,177,94,O) + a(151,119,151,151,O) +
    p('M152 170v18m132-18v18', L, 1.4) + m(152,204,'Bas',O,14) + m(285,204,'Haut',M,14) +
    t(55,83,'Sortie',S,14) + t(334,182,'Entrée',S,14),
    'Les seuils aller et retour ne coïncident pas.',
    [g('seuil en montée|trigger de Schmitt', [201, 84, 163, 91], [222,164,284,164,284,94,361,94]), g('seuil en descente', [75, 84, 182, 86], [237,94,152,94,152,164,74,164])]),
  f('bascule-d', log, 'Bascule D sur front montant', 'bascule D sur front montant|bascule D échantillonnage|D type flip flop',
    'La bascule échantillonne D à chaque front montant de l’horloge, puis conserve la valeur sur Q jusqu’au front suivant. Ce chronogramme idéal néglige le délai de propagation.',
    p('M124 76v118m108-118v118m104-118v118', L, 1.3) +
    p('M69 101h55V79h36v22h72V79h35v22h69V79h36v22h20', B, 2) +
    p('M69 146h29v-23h86v23h89v-23h119', O, 2.1) +
    p('M69 192h55v-23h108v23h104v-23h56', M, 2.6) +
    t(22,96,'CLK',B,14) + t(32,137,'D',O,16) + t(32,180,'Q',M,16) +
    d(124,123,4,O) + d(232,146,4,O) + d(336,123,4,O),
    'D peut varier entre les fronts sans changer Q.',
    [g('front montant de l’horloge|bascule D sur front montant', [116, 74, 128, 125], [124,80,124,169,232,169,232,191])]),
  f('metastabilite', log, 'Échantillonnage proche du front', 'métastabilité d’une bascule|métastabilité numérique|flip flop metastability',
    'Si l’entrée change trop près du front d’horloge, la sortie peut mettre plus longtemps à se stabiliser en zéro ou un. Les deux issues dessinées sont possibles, sans délai déterministe.',
    r(172,66,56,133,'#45364c',P,2) + p('M201 71v126',P,1.4) +
    p('M73 104h128V80h184', B, 2) + p('M73 144h112v-23h200', O, 2) +
    p('M73 183h122q18-12 29-7t34 2', M, 2.4) + p('M258 178q37-20 62-17h64', M, 2) + p('M258 178q41 14 62 14h64', S, 2) +
    t(23,95,'CLK',B,14) + t(30,134,'D',O,16) + t(30,184,'Q',M,16) + m(278,73,'fenêtre',P,13),
    'La résolution ne suit pas une durée garantie.',
    [g('trop près du front|métastabilité d’une bascule', [165, 62, 69, 139]), g('se stabiliser', [249, 153, 144, 46])]),
  f('i2c-ack', log, 'Acquittement au neuvième cycle I²C', 'bit d’acquittement I2C|acquittement du bus I2C|I2C acknowledge bit',
    'Après huit bits, l’émetteur relâche SDA. Le récepteur maintient SDA bas pendant le neuvième cycle d’horloge pour signaler l’acquittement.',
    p('M100 106h72V81h45v25h62V81h55v25h46', B, 2) + p('M100 141h124v34h120v-34h36', M, 2.5) +
    r(272,67,70,127,'none',O,4) + d(306,175,6,M) +
    t(28,101,'SCL',B,16) + t(28,153,'SDA',M,16) + m(190,75,'8',B,14) + m(306,75,'9',O,14) +
    m(150,195,'Émetteur',S,14) + m(303,195,'Récepteur',M,14),
    'SDA bas au 9ᵉ cycle signifie ACK.',
    [g('neuvième cycle|bit d’acquittement I2C', [263, 62, 88, 139], [284,81,308,81,308,175,338,175])]),
  f('uart', log, 'Trame série UART 8N1', 'trame UART 8N1|trame série UART|format série 8N1',
    'La ligne au repos est haute. La trame 8N1 commence par un bit bas, transmet huit bits du moins au plus significatif, puis revient à un bit d’arrêt haut. Aucun bit de parité.',
    p('M33 121h28m0-26v74m30-74v74m29-74v74m30-74v74m30-74v74m30-74v74m30-74v74m29-74v74m30-74v74m30-74v74m29-74v74', L, 1) +
    p('M33 112h28v41h30v-41h29v41h209v-41h62', M, 2.5) +
    p('M91 99v-9h238v9', B) + m(210,79,'Octet 00000001',B,15) +
    m(76,187,'Début',O,13) + m(104,141,'1',M,14) + m(134,142,'0',S,14) + m(212,141,'…',S,17) + m(315,142,'0',S,14) + m(345,187,'Arrêt',O,13),
    'Le bit de poids faible passe en premier.',
    [g('bit bas|trame UART 8N1', [57, 91, 66, 99], [61,112,61,152,90,152,90,112,120,112]), g('bit d’arrêt haut', [326, 101, 64, 89])]),
  f('wheatstone', inst, 'Équilibre d’un pont de Wheatstone', 'pont de Wheatstone|équilibre d’un pont résistif|balanced Wheatstone bridge',
    'Quand les rapports de résistances des deux branches sont égaux, leurs points centraux ont la même tension. Le voltmètre branché entre eux indique zéro dans ce cas équilibré.',
    p('M209 73l-106 28v10m0 19v12m0 20v12l106 23 106-23v-12m0-20v-12m0-19v-10L209 73', B, 1.9) +
    [103,315].map(x=>r(x-13,111,26,19,Z,B,2)+r(x-13,142,26,20,Z,B,2)).join('') +
    d(103,136,4,M) + d(315,136,4,M) + ln(104,136,175,136,M) + ln(245,136,315,136,M) +
    d(210,136,29,F,M) + m(210,142,'0 V',M,17) + m(209,70,'+',O,17) + m(209,204,'−',O,17) +
    t(30,128,'1 kΩ',S,13) + t(30,160,'1 kΩ',S,13) + t(338,128,'2 kΩ',S,13) + t(338,160,'2 kΩ',S,13),
    'Les deux bras ont ici le même rapport.',
    [g('même tension|équilibre d’un pont résistif', [98, 103, 225, 65], [103,136,315,136])]),
  f('decouplage', inst, 'Condensateur de découplage local', 'condensateur de découplage|découplage d’alimentation|supply decoupling capacitor',
    'Près des broches d’alimentation, cette réserve locale fournit une partie du courant lors d’une variation rapide de la demande. Des connexions courtes réduisent l’inductance de la boucle.',
    p('M37 97h261m-261 82h261', B, 2.4) + t(35,82,'Alimentation',B,15) + t(35,199,'Retour',S,14) +
    p('M230 97v31m-15 0h30m-30 9h30m-15 0v42', M, 2.4) + d(230,97,4,M) + d(230,179,4,M) +
    r(299,84,87,107,Z,O,8) + t(317,145,'Puce',O,17) +
    p('M262 112h25m-7-5 7 5-7 5m7 46h-25m7-5-7 5 7 5', M) + t(120,137,'Réserve',M,15) + t(118,158,'proche',M,15),
    'La petite boucle est près des broches.',
    [g('réserve locale|condensateur de découplage', [212, 86, 181, 99], [230,128,230,97,298,97,298,179,230,179,230,137])]),
];
