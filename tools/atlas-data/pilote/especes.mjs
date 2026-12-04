import { ENCRE, disque as dot, ovale as oval, forme as p, groupe as g, lignes, planche, rect, texte, trait } from './dessin.mjs';

const ivoire = '#f6ead6', brun = '#97714b', sable = '#dcad62', roux = '#cc7548', gris = '#8299a2';
const ambre = '#e3a448', ardoise = '#385064', bleu = '#497d99', vert = '#668c64', blanc = '#f9f6e9';
const eau = '#d7eee9', sombre = '#243441';
const l = (d, c = ENCRE, w = 2) => p(d, 'none', c, w);
const oeil = (x,y,r = 2.9) => dot(x,y,r,ENCRE) + dot(x-.8,y-.9,1,blanc);
const traits = (list, c = ENCRE, w = 2) => list.map(d => l(d,c,w)).join('');
const points = (pairs, r, fill = ENCRE) => pairs.map(([x,y]) => dot(x,y,r,fill)).join('');

// Silhouettes originales, schématiques. Les motifs des espèces sont dessinés dans
// leurs propres coordonnées : ni photo, ni calque amont, ni variante par le seul titre.
function quadrupede(c, { fin = false, pelage = '', tete = '', queue = '', pattes = '' } = {}) {
  const pat = fin ? 'M67 90 62 116 66 134h13l4-35m63-3 2 23-5 14h14l12-43z' :
    'M67 90 62 122l-3 12h17l15-38m67-7 4 33-5 12h17l12-45z';
  return queue + p(pat,c) + p(fin ? 'M51 70q51-29 109-13l25-12 19 22-8 30q-55 15-131 8Q49 98 51 70z' :
    'M48 77q10-27 46-30l68 3q22 0 34 22l-9 27q-28 22-112 12Q49 108 48 77z',c) +
    pattes + pelage + tete;
}
function oreilleHaute(c, nez = c) {
  return p('M169 63l3-20 13 10 15-8 1 17 22 14-5 13-27 3-23-12z',c) +
    p('M204 73l18 4-4 9-11 1z',nez) + oeil(197,70);
}
function felin(c, queue, pelage, { fin = false, criniere = false, oreille = false } = {}) {
  const tete = (criniere ? p('M166 83q-16-25 3-48l9 3 11-11 13 8 14-3 14 19-7 29-17 23-25-3z','#946241') : '') +
    (oreille ? l('M174 50l-4-14m25 13 3-14',ENCRE,3) : '') + dot(178,52,9,c,ENCRE) + dot(196,49,8,c,ENCRE) +
    p('M170 60q12-16 29-9l17 17-2 16-18 7-21-10z',c) + oval(207,75,10,8,ivoire) + oeil(197,65) + l('M214 71h4m-6 8-7 3');
  return quadrupede(c,{ fin, queue, pelage, tete, pattes: p(fin ? 'M88 97 85 133h13l10-35m71-8 4 43h13l1-47z' : 'M88 99l-2 35h15l11-33m66-7 2 40h15l4-42z',c) });
}
function ourside(c, museau, marque = '', polaire = false) {
  return p(polaire ? 'M46 92q-16-22 3-41l29-14 80 10 23 13 7 16-7 30H57z' : 'M45 91q-14-29 8-49 19-16 41-5l49 11 36 17 20 31-29 19H66z',c) +
    p('M62 93v40h25l7-29m74-8 2 37h26l-3-46',c) + dot(179,58,8,c,ENCRE) +
    p(polaire ? 'M165 61q17-14 34 3l23 23-6 11-31 3-22-18z' : 'M163 65q7-20 32-17l19 10 10 25-17 17-31-6z',c) +
    oval(207,83,14,10,museau) + marque + oeil(195,71) + oval(220,82,5,4,ENCRE);
}
function primate(c, face, sourcils, bras) {
  return oval(112,101,47,31,c,ENCRE) + p(bras,c) +
    p('M88 109q-12 10-17 24l19 3 23-14 28 12 21-3-14-24',c) +
    dot(97,53,10,c,ENCRE) + dot(148,53,11,c,ENCRE) +
    p('M96 54Q99 25 122 26q27 0 29 31l-8 19-24 10-21-13z',c) +
    p(face,sourcils,'none') + oeil(113,54) + oeil(135,54) + l('M116 68q9 4 17-1');
}
function oiseau(c, aile, bec, queue, tete = '', couleurBec = aile) {
  return p(queue,aile) + p('M46 78c11-23 43-31 67-30 9-17 25-31 43-25 19 5 25 22 19 36 11 24-23 57-66 58-28 1-53-11-63-39z',c) +
    p('M61 75q28-24 71-18-10 36-51 46l-24-6z',aile) + l('M70 89q21-6 40-19',ENCRE,1.3) + p(bec,couleurBec) + tete + oeil(157,41);
}
function rapace(c, aile, vole) {
  return p(vole,c) + p('M94 83l-6 40 32-10 25 13-5-47z',aile) +
    p('M97 76l4-32q11-16 33-8l14 13-16 11 10 20-20 29z',c) +
    p('M132 44l21 6-4 10-7-7-11-1z',ambre) + oeil(127,48);
}
function chouette(c, masque, oreilles, v) {
  return l('M44 132h148M96 125v9m13-9v9m29-9v9m13-9v9',brun,4) +
    oval(121,89,46,43,c,ENCRE,2) + p('M76 80q-23 26 15 43l7-42m63-1q21 30-13 45l-8-42',v) +
    p(oreilles,c) + p(masque,ivoire) + oeil(106,56,5) + oeil(137,56,5) + p('M116 65h11l-5 13z',ambre);
}
function nage(c, ventre, d, nageoires, marque, x = 186, y = 65) {
  return p(nageoires,c) + p(d,c) + p(ventre,ivoire,'none') + marque + oeil(x,y) + l(`M${x+10} ${y+14}q8 3 16-1`,ENCRE,1.5);
}
function serpent(c, d, marques, head) {
  return l(d,ENCRE,25) + l(d,c,21) + marques + p(head,c) + oeil(188,55,3.1) + l('M200 60l12 5 6-2m-6 2 4 5','#b54d65',1.5);
}
function grenouille(c, dos, detail, oe = 175) {
  return p('M81 81q-41-12-48 20-2 15 29 21l-26 10h42l25-20 53 9 17 12h34l-34-26-6-24z',dos) +
    p('M70 92q19-49 64-48l21 7q2-14 17-13 19 0 23 25l18 11-8 20-59 11-45 12z',c) +
    oval(169,84,30,12,ivoire) + detail + oeil(oe,55,5) + l('M174 81q13 4 31-3',ENCRE,1.5);
}

function fiche(classe, groupe, id, nom, espece, description, atout, [ax,ay], dessin, alias = '', marin = false) {
  const f={ id:`animal-${id}`, nom, espece, classement:['Animalier',classe,groupe], description,
    expressions:[nom,espece,...(alias ? alias.split('|') : [])], rappels:[] };
  const x=ax+28,y=ay+73;
  const sol = marin ? traits(['M12 34q18-10 36 0t36 0m85-18q21-11 42 0','M10 130q19-10 38 0t38 0m63 9q18-13 41 0t43 0'], '#a3cec7',2) :
    oval(122,134,104,9,'#cfdfcd') + traits(['M21 119l-7-8m10 8 3-14m176 15 7-11m6 13 6-5'], '#91ab88',2);
  const marque = trait([[x,y],[275,y],[289,131]],'#558a78',1.5,true) + dot(x,y,6,'none','#236752',1.6);
  const art = rect(22,72,249,144,marin ? eau : '#e2eadb',11) + g(28,73,sol + dessin) + marque +
    rect(289,92,106,96,'#f8faf3',10,'#a6c1af') + texte(342,114,'REPÈRE','#507466',10,'middle',700) +
    lignes(atout,14).map((mot,i) => texte(342,137+i*16,mot,'#1d5041',Math.min(14, 151 / mot.length), 'middle')).join('');
  return { ...f, svg: planche(f,art,espece), scenario:[{ mots: atout, suite:'', zone:[Math.max(14,x-22),Math.max(70,y-19),44,38], trajet:null }] };
}
const mammifere = (...args) => fiche('Mammifères',...args);
const aviaire = (...args) => fiche('Oiseaux',...args);
const reptile = (...args) => fiche('Reptiles',...args);
const amphibien = (...args) => fiche('Amphibiens',...args);
const poisson = (...args) => fiche('Poissons',...args);
const invertebre = (...args) => fiche('Invertébrés',...args);

const mammiferes = [
  mammifere('Proboscidiens','elephant-savane','Éléphant de savane','Loxodonta africana', 'Sa trompe combine le nez et la lèvre supérieure. Souple, elle sert notamment à saisir et à aspirer de l’eau.', 'Trompe souple',[204,109],
    p('M44 61q13-32 57-33 58 0 71 31l-4 49-124 1z',gris)+l('M47 71q-23 7-20 38',ardoise,4)+p('M64 96l-2 36h21l7-31m48-6 4 37h20l6-43z',gris)+
    p('M153 47q37-27 60 7l-4 30q-1 16 9 29l-8 12q-23-4-25-44l-26 2z',gris)+
    p('M158 52q-33-22-29 11l15 32 18-7 16-32z','#a0adb4')+p('M187 85q18 11 35-2-5 17-38 14z',ivoire)+oeil(187,58), 'éléphant de savane d’Afrique|African savanna elephant'),
  mammifere('Ongulés','girafe-nord','Girafe du Nord','Giraffa camelopardalis', 'Son long cou lui permet d’atteindre des feuilles élevées. Les deux petites saillies sur sa tête sont des ossicônes.', 'Long cou',[154,51],
    p('M58 79q20-16 61-14l24-11 19-43 13-2 2 19-9 39-5 29-95 13z',sable)+
    p('M69 97l-5 38h10l10-34m33-4 6 38h9l-1-42m14-2 8 44h10l1-47z',sable)+
    p('M154 15l-6-10 7-2 8 8 10-2 2-7 5 1 1 12 18 9-5 11-31-5z',sable)+oeil(177,20)+
    points([[66,88],[83,77],[88,96],[106,81],[122,90],[136,74],[151,67],[159,49],[168,36]],5,brun)+l('M60 92q-14 5-14 29',brun,4), 'girafe du nord|northern giraffe'),
  mammifere('Ongulés','zebre-plaines','Zèbre des plaines','Equus quagga', 'Les rayures alternent sur le corps. Leur disposition varie d’un individu à l’autre.', 'Rayures du pelage',[114,72],
    quadrupede(blanc,{fin:true,queue:l('M55 70q-20 16-16 47',ardoise,5),tete:oreilleHaute(blanc,sombre)+p('M165 55l5-14 6 11-20 25-8-8z',sombre),
      pelage:traits(['M66 69q18 9 13 31','M87 62q17 12 12 41','M112 59q14 18 10 45','M137 59q12 12 8 40','M163 57q13 8 8 32','M177 65l14 10m-19-1 8 9','M65 109h12m-12 9h9m78-8h13m-14 9h11'],sombre,5)}), 'zèbre de plaine|plains zebra'),
  mammifere('Félins','lion','Lion d’Afrique','Panthera leo', 'De nombreux lions adultes mâles portent une crinière. Les lions forment généralement des groupes sociaux.', 'Crinière du mâle',[169,62],
    felin('#d9a958',l('M50 83q-30 8-20-22',brun,6)+oval(30,57,6,8,sombre), '', {criniere:true}), 'lion de savane|lion africain|African lion'),
  mammifere('Félins','tigre','Tigre','Panthera tigris', 'Les bandes sombres cassent la silhouette du tigre dans la végétation. Leur disposition est propre à chaque individu.', 'Bandes sombres',[116,70],
    felin('#df9550',l('M50 87q-21 4-25-19l5-15',roux,9)+l('M25 74l6 1m-3-15 6 2',sombre,4),
      traits(['M64 65l15 24-4 14','M86 55l12 21-5 17','M110 51l14 29-6 20','M133 52l15 24-6 19','M158 58l12 15-7 17','M92 118h9m88-2h8'],sombre,4), {}), 'tigre rayé|tigre d’Asie|tiger stripes'),
  mammifere('Félins','jaguar','Jaguar d’Amérique','Panthera onca', 'Le jaguar d’Amérique a des rosettes sur le pelage, souvent avec un ou plusieurs petits points en leur centre.', 'Rosettes à points',[112,73],
    felin('#cd9a5b',l('M50 80q-25 11-25-11l9-19',brun,7),
      [[69,80],[86,64],[95,89],[112,69],[120,93],[138,63],[148,85],[163,74]].map(([x,y])=>dot(x,y,6,'none',sombre,2)+dot(x,y,1.9,sombre)).join('')),
    'félin jaguar|grand félin jaguar|jaguar d’Amérique|pelage du jaguar|jaguar cat'),
  mammifere('Félins','guepard','Guépard','Acinonyx jubatus', 'Le guépard a des membres allongés. Des marques sombres relient la région des yeux à la bouche.', 'Marque sous l’œil',[200,71],
    felin('#e7bc70',l('M56 74q-31-6-36 16l12 17',brun,5),points([[68,70],[77,84],[94,67],[107,83],[120,65],[132,86],[141,69],[153,77],[168,67],[92,94],[112,95]],3.3),{fin:true})+
    l('M198 66l5 11-5 4',sombre,3), 'guépard en course|cheetah sprint'),
  mammifere('Félins','lynx-boreal','Lynx boréal','Lynx lynx', 'Ses oreilles portent des pinceaux de poils. Sa queue est courte et son extrémité est sombre.', 'Pinceaux des oreilles',[177,46],
    felin('#bfa286',l('M51 82l-16-3',sombre,12),points([[69,75],[85,64],[89,91],[110,75],[123,59],[137,89],[151,66]],3.4,brun),{oreille:true}), 'lynx d’Eurasie|Eurasian lynx'),
  mammifere('Canidés','loup-gris','Loup gris','Canis lupus', 'Ce canidé vit souvent en groupe familial. Il combine signaux corporels, odeurs et vocalisations.', 'Museau allongé',[213,78],
    quadrupede(gris,{fin:true,tete:oreilleHaute(gris,ivoire),queue:p('M50 72Q18 89 11 118q23 8 48-29z',ardoise),
      pelage:p('M50 76q47-39 106-15l-18 10-31-4-33 17z','#546c77','none')+p('M160 76l32 8-21 19-16-6z',ivoire,'none')}), 'gray wolf|loup commun'),
  mammifere('Canidés','renard-roux','Renard roux','Vulpes vulpes', 'La queue touffue aide le renard à l’équilibre. Son extrémité est souvent claire.', 'Bout de queue clair',[22,106],
    quadrupede(roux,{fin:true,tete:oreilleHaute(roux,ivoire),queue:p('M60 76Q20 88 11 106q3 19 30 20l44-35z',roux)+p('M29 88Q12 95 11 106q0 15 20 18l9-15-14-7z',ivoire),
      pelage:p('M160 76 188 84 174 100 153 98z',ivoire,'none')}), 'red fox|renard de couleur rousse'),
  mammifere('Ursidés','ours-polaire','Ours polaire','Ursus maritimus', 'Le pelage clair isole l’ours polaire du froid. Ses larges pattes aident à répartir son poids sur la neige.', 'Pattes larges',[179,124],
    ourside(ivoire,'#eee0bf', '', true), 'ours blanc arctique|polar bear'),
  mammifere('Ursidés','panda-geant','Panda géant','Ailuropoda melanoleuca', 'Le panda géant tient les tiges de bambou avec un poignet adapté, parfois décrit comme un faux pouce.', 'Bambou en main',[180,104],
    oval(103,98,54,36,blanc,ENCRE,2)+oval(80,116,32,20,sombre)+oval(130,110,23,20,sombre)+
    dot(125,38,16,sombre)+dot(174,40,15,sombre)+oval(148,64,40,34,blanc,ENCRE,2)+
    oval(130,63,10,14,sombre)+oval(164,61,11,14,sombre)+oeil(132,60)+oeil(164,59)+oval(150,78,7,4,sombre)+
    l('M185 129l18-78m-15 64 22-16m-14-10-10-16',vert,6)+oval(181,98,15,12,sombre), 'giant panda|grand panda'),
  mammifere('Primates','gorille-ouest','Gorille de l’Ouest','Gorilla gorilla', 'Au sol, il peut avancer en appui sur les articulations des doigts repliés.', 'Appui sur les doigts',[57,123],
    primate('#5c7177','M103 49q7-11 20-8l22 10-5 20-17 5-18-8z','#a3a7a0','M90 76q-30 3-42 35l1 16h23l20-32m64-18q25 8 36 37l-4 15h-22l-17-39z'), 'gorille occidental|western gorilla'),
  mammifere('Primates','chimpanze-commun','Chimpanzé commun','Pan troglodytes', 'Ses bras sont longs et ses mains saisissent des branches. Les chimpanzés se déplacent dans les arbres et au sol.', 'Longs bras',[77,65],
    l('M29 34q77-12 180-11',brun,7)+primate('#6f6357','M100 47l16-9 12 4 13 0 7 18-13 16-22 0-14-11z','#bd9d84','M91 84Q59 67 68 26l15-1-2 32 22 13m50 7 25-26 10-27 15-1-5 35-35 38z'), 'chimpanzé d’Afrique|common chimpanzee'),
  mammifere('Marsupiaux','koala','Koala','Phascolarctos cinereus', 'Le koala agrippe les branches avec ses membres et ses griffes. Il se nourrit surtout de feuilles d’eucalyptus.', 'Agrippe la branche',[144,99],
    p('M160 10l13-3 31 131-18 3z',brun)+l('M163 48l-31-18m46 50 32-16',brun,5)+
    oval(122,100,37,34,gris,ENCRE)+p('M93 91q28-6 58-21l13 9-15 21-35 13m13 2 46-11 8 11-21 15-35 3',gris)+
    dot(84,49,19,gris,ENCRE,2)+dot(147,47,19,gris,ENCRE,2)+dot(82,50,11,ivoire)+dot(147,49,11,ivoire)+
    oval(116,62,36,30,gris,ENCRE,2)+oval(115,66,11,18,sombre)+oeil(102,55)+oeil(130,55), 'koala australien|koala dans un eucalyptus'),
  mammifere('Marsupiaux','kangourou-roux','Kangourou roux','Osphranter rufus', 'Ses pattes arrière puissantes fournissent l’essentiel de l’impulsion lors des bonds. Sa longue queue l’équilibre.', 'Pattes arrière',[144,111],
    p('M106 97Q68 119 25 132q37 9 88-18l30-10z',roux)+
    p('M102 103q-10-28 16-51l18-13 6-25 9 1 4 26 18-15 7 7-11 16 24 14-6 12-24-1-17 31z',roux)+
    p('M114 96q21 3 38 29l29 5-3 9-40-2-27-20m38-56 5 26 19 8-4 8-25-8-9-22',roux)+oeil(168,59), 'kangourou rouge|red kangaroo'),
  mammifere('Monotrèmes','ornithorynque','Ornithorynque','Ornithorhynchus anatinus', 'Cet animal pond des œufs. Sous l’eau, son bec détecte notamment des signaux électriques émis par des proies.', 'Bec sensoriel',[204,89],
    p('M64 92Q15 78 14 107q11 23 55 5z',brun)+oval(111,88,65,32,brun,ENCRE,2)+
    p('M75 109l-9 16h33l12-14m37-7-7 22h37l4-22',gris)+oval(170,78,26,22,brun,ENCRE,2)+
    p('M184 79q15-4 40 5l5 12-10 8-37-8z',ardoise)+oeil(175,72), 'platypus'),
  mammifere('Rongeurs','castor-europe','Castor d’Europe','Castor fiber', 'Le castor possède une large queue aplatie. Ses incisives lui permettent de couper du bois.', 'Queue aplatie',[34,111],
    p('M70 95q-40-12-55 10-5 17 27 21l44-9z',ardoise)+traits(['M23 104l19 19m-4-24 25 19m-11-22-25 22'],gris,2)+
    oval(117,90,58,37,brun,ENCRE,2)+oval(167,73,33,27,'#aa815e',ENCRE,2)+dot(151,54,9,brun,ENCRE)+
    p('M177 83l25 1-2 15-23-8z',ivoire)+oeil(178,71)+p('M187 76h13l2 7-9 3z',sombre), 'castor européen|Eurasian beaver', true),
  mammifere('Insectivores','herisson-europe','Hérisson d’Europe','Erinaceus europaeus', 'Les piquants sont des poils modifiés. Menacé, le hérisson peut se rouler en boule et exposer surtout ses piquants.', 'Piquants du dos',[99,54],
    p('M39 104l-6-21 14 4-7-18 16 1-5-20 18 7 2-21 15 12 9-19 9 17 15-19 7 21 18-11-1 20 19-5 1 19 19 1-7 13 5 15-16 17-109 3z',brun)+
    p('M150 93q17-24 35-15l37 25-16 19-43 5-30-14z',ivoire)+oeil(179,97)+dot(217,105,5,ENCRE)+
    traits(['M55 92l16 12m-7-27 21 14m-9-28 24 20m-7-32 18 21m5-20 15 23m6-22 10 25m-34 3 14 10'], '#e2c59e',3), 'hérisson européen|European hedgehog'),
  mammifere('Cétacés','grand-dauphin','Grand dauphin','Tursiops truncatus', 'Il respire à la surface par un évent placé sur le dessus de la tête. Sa nageoire dorsale est courbée.', 'Évent respiratoire',[161,57],
    nage(bleu,'M59 93q88 24 151-22l-14 16q-57 42-129 15z', 'M47 92Q114 41 171 55q24 1 32 18l25 3-7 8-28 3Q126 121 47 102z',
      'M58 92 24 77 31 96l-18 16 40-9m52-33 24-34 13 3-10 28m5 23-15 32 34-23z',l('M154 56q8-5 14 0',ENCRE,3),185,72), 'dauphin souffleur|bottlenose dolphin', true),
  mammifere('Cétacés','baleine-bosse','Baleine à bosse','Megaptera novaeangliae', 'Ses longues nageoires pectorales sont faciles à reconnaître. Sur leur bord avant, elles portent des bosses arrondies.', 'Longue pectorale',[116,115],
    nage(ardoise,'M60 79q76 35 162-4-16 40-99 39-40-5-63-35z','M53 72q90-46 147-22 28 4 32 21-6 30-66 43-59 16-115-34z',
      'M54 71 25 50 29 68 9 83l43 0m43-15 11-15 17 13z',points([[208,58],[219,64],[197,57]],2,gris),198,78)+
    p('M153 104q-2 9-15 13-1 6-12 8-2 7-12 7l-28 9 22-32 24-16z', '#809ba5')+l('M162 101q34-4 53-18m-51 25q32-3 50-17',gris,1.5), 'baleine mégaptère|humpback whale', true),
  mammifere('Cétacés','narval','Narval','Monodon monoceros', 'La longue défense de nombreux mâles est une dent allongée et torsadée. Une femelle peut parfois en porter une.', 'Dent allongée',[208,72],
    nage(gris,'M50 94q63 24 143-12l-17 22q-62 23-126-6z','M46 89q63-44 121-30 30 5 33 23l-15 21q-65 32-136-5z',
      'M54 88 24 72l7 18-18 19 41-12m77 1-14 26 31-20z',points([[86,85],[105,71],[113,85],[126,76],[135,88],[150,72],[161,83]],3.8,ardoise),178,76)+
    p('M189 81l49-28-43 37z',ivoire)+l('M202 77l5 4m3-9 5 4m4-9 3 4',brun,1.2), 'défense du narval|narwhal tusk', true),
  mammifere('Siréniens','dugong','Dugong','Dugong dugon', 'Il broute des herbiers marins. Son museau se tourne vers le fond pour saisir les plantes.', 'Museau vers le fond',[202,103],
    nage('#8da49b','M50 98q71 19 153-3l-3 15q-67 33-150-6z','M50 93q44-47 128-33 34 5 36 35l-10 19q-82 28-153-14z',
      'M57 89l-27-17-2 19-20 15 48-8m85 8-13 24 29-19z',p('M190 88q23-9 29 8l-6 20-21-5z','#99aaa2'),182,79)+
    l('M203 137l-8-21m10 24 6-17m-4 16 13-10m-32 8-10-16',vert,3), 'dugong marin|dugong en herbier', true),
  mammifere('Chiroptères','roussette-egypte','Roussette d’Égypte','Rousettus aegyptiacus', 'Cette chauve-souris frugivore a de larges ailes formées de membranes tendues sur les doigts.', 'Membrane de l’aile',[52,62],
    p('M116 67Q71 21 10 31l31 30-10 18 34-7 5 20 29-12 14 23 17-22 19 15 14-24 35 8-9-21 35-25q-48-16-94 34z','#87778b')+
    traits(['M15 34 103 69 31 79','M101 70 68 90m65-19 83-35m-82 36 32 19 31-11'], '#514659',2)+
    oval(119,82,18,31,brun,ENCRE,2)+p('M102 57l4-20 12 11 13-13 6 20-9 19-18 0z',brun)+oeil(113,56)+oeil(126,55), 'roussette égyptienne|Egyptian fruit bat'),
  mammifere('Rongeurs','ecureuil-roux','Écureuil roux','Sciurus vulgaris', 'Sa grande queue aide à l’équilibre lorsqu’il se déplace parmi les branches.', 'Queue en panache',[63,54],
    p('M108 102Q59 115 39 78 15 45 54 19q45-22 62 13 14 26-21 39-31 7-22-18 22 14 23-4-1-18-23-12-33 15-4 43 16 10 54 6z',roux)+
    oval(137,108,32,23,roux,ENCRE,2)+p('M123 103q3-24 19-43l8-15 10 14 12 4 10 14-14 12-11 24z',roux)+
    oval(154,104,13,19,ivoire)+oeil(164,72)+p('M161 96l22 3 8-7 7 7-8 10-26 0z',roux)+dot(195,99,7,brun,ENCRE), 'red squirrel|écureuil d’Eurasie'),
];

const oiseaux = [
  aviaire('Rapaces','aigle-royal','Aigle royal','Aquila chrysaetos', 'Les extrémités de ses grandes ailes déployées présentent des plumes bien séparées, visibles lorsqu’il plane.', 'Plumes séparées',[35,49],
    rapace(brun,'#694e3c','M105 68Q72 33 12 21l11 17-10 0 19 12-11 2 19 10-9 3 24 12-4 7 55 12 32-4q54-7 89-43l-13 2 13-15-17 4 15-16Q160 34 136 70z'), 'golden eagle'),
  aviaire('Rapaces','faucon-pelerin','Faucon pèlerin','Falco peregrinus', 'Ses ailes longues et pointues donnent une silhouette profilée. Il les resserre pour plonger vers une proie.', 'Ailes pointues',[62,55],
    rapace(ardoise,gris,'M102 72Q52 20 14 17l31 48 40 31 60-9 44-40 38-34q-61 13-99 54z')+
    p('M127 53l7 0-3 18-7 8-5-15z',sombre)+traits(['M102 91l33-5m-31 14 27-7m-30 15 37-11'],ivoire,2), 'faucon en piqué|peregrine falcon'),
  aviaire('Rapaces nocturnes','grand-duc','Grand-duc d’Europe','Bubo bubo', 'Le grand-duc porte des aigrettes de plumes. Elles ne sont pas les ouvertures des oreilles.', 'Aigrettes de plumes',[91,36],
    chouette(brun,'M85 55q9-24 27-17l11 7 14-8q26 2 25 23-6 24-39 25-31-5-38-30z','M77 54 83 19l23 22 31-2 21-22 6 39-16 21-58-1z',sable)+
    traits(['M103 95l5 10 6-10m9 3 5 10 5-10m-22 21 5 8 5-8m16-4 5 8 4-9'],ENCRE,1.6), 'hibou grand-duc|Eurasian eagle owl'),
  aviaire('Rapaces nocturnes','effraie','Effraie des clochers','Tyto alba', 'L’effraie se reconnaît à son disque facial clair en forme de cœur. Celui-ci participe à la réception des sons.', 'Face en cœur',[125,61],
    chouette(sable,'M80 50q10-30 41-12 31-20 42 13-6 29-42 43Q86 79 80 50z','M80 56q0-35 42-35 40 0 40 34l-13 25-56-1z','#e5ce9f')+
    points([[77,87],[79,99],[83,108],[164,93],[167,103],[162,119]],2.6,brun), 'chouette effraie|effraie des clochers|barn owl'),
  aviaire('Oiseaux terrestres','autruche','Autruche d’Afrique','Struthio camelus', 'L’autruche ne vole pas. Elle a deux doigts par pied et de longues pattes adaptées à la course.', 'Deux doigts par pied',[155,132],
    p('M92 88l-5 25 6 16-21 4 2 7 33-4-5-21 14-25m8-3 10 28 7 17 29-2 3 5-34 8-18-27-12-23z','#caa18f')+
    oval(92,73,53,31,sombre,ENCRE,2)+p('M43 75l-22-20 12 1-7-12 32 11 15 22-14 14z',ivoire)+
    p('M115 70q25-21 38-59l14-2q-2 55-36 73z','#caa18f')+oval(166,17,19,13,'#caa18f',ENCRE)+p('M177 16l22 3-2 6-20 2z',brun)+oeil(169,13), 'autruche commune|common ostrich'),
  aviaire('Manchots','manchot-empereur','Manchot empereur','Aptenodytes forsteri', 'Ses ailes servent de nageoires. Le plumage dense aide à limiter les pertes de chaleur dans l’eau froide.', 'Aile-nageoire',[145,93],
    p('M70 122l-11 14 28 1 5-13m34-2 10 14-31 1-4-14z',brun)+
    p('M62 95q-2-40 17-60-5-29 26-30 27 0 33 20l-9 19q22 33 11 68-17 32-52 21z',sombre)+
    p('M102 53q20-5 29 31l-2 31q-26 27-50 1-5-35 23-63z',blanc)+
    p('M126 39q-10-9-30 6l3 15 10-12 16 5z',ambre)+p('M132 64q31 17 31 55l-21-12z',ardoise)+p('M127 24l28 8-28 12z',roux)+oeil(120,22)+
    oval(182,115,18,21,gris,ENCRE,2)+dot(179,94,12,gris,ENCRE)+oeil(184,92), 'emperor penguin'),
  aviaire('Oiseaux d’eau','flamant-rose','Flamant rose','Phoenicopterus roseus', 'Son bec courbé filtre des particules dans l’eau, avec l’aide de la langue et de lamelles.', 'Bec filtreur',[214,74],
    l('M108 89l-7 49m24-47 24 27-19 19', '#a45470',5)+l('M93 139h14m17 1h14','#a45470',2.3)+
    oval(87,78,53,28,'#e3a0ac',ENCRE,2)+p('M31 77l-18-8 27 1z','#b46781')+p('M48 72q44-21 69 12L64 99z','#d87d97')+
    l('M127 74q1-50 43-54 24 0 13 27l-6 14q-3 20 32 7','#6a536d',16)+l('M127 74q1-50 43-54 24 0 13 27l-6 14q-3 20 32 7','#e4a0aa',12)+
    oval(204,60,17,14,'#e4a0aa',ENCRE)+p('M210 63q22 1 26 13l-6 12-18-12z',sombre)+oeil(207,55), 'greater flamingo', true),
  aviaire('Oiseaux forestiers','toucan-toco','Toucan toco','Ramphastos toco', 'Son grand bec est léger par rapport à son volume. Le toucan l’utilise notamment pour manipuler des fruits.', 'Grand bec léger',[200,45],
    l('M27 132h183m-107-17 1 17m13-18 1 18',brun,5)+
    oiseau(sombre,ardoise,'M161 28q44-7 75 22l-13 14-53-15z','M59 84l-43 25 43 8 32-19z',
      p('M136 32q22-17 36-3l-7 28-10 24-29-5 1-21z',blanc,'none')+p('M222 41l14 9-13 14-18-9z',sombre), ambre), 'toco toucan'),
  aviaire('Perroquets','ara-rouge','Ara rouge','Ara macao', 'Ce perroquet utilise son bec crochu pour saisir et briser des aliments. Les ailes mêlent rouge, jaune et bleu.', 'Bec crochu',[179,53],
    oiseau('#cb5651','#684b70','M166 33q25-2 29 14l-14 19-7-18-8-4z','M72 91l-55 47 88-28z',
      p('M64 83q27-19 55-18l-13 39-42 9z','#477b9c')+p('M69 74q23-16 49-20l-3 21-47 14z','#e8be55')+
      p('M159 31q12-6 19 3l-3 17-19-1z',ivoire)), 'ara macao|scarlet macaw'),
  aviaire('Colibris','colibri-gorge-rubis','Colibri à gorge rubis','Archilochus colubris', 'Le mâle porte une gorge irisée. Les ailes battent pendant le vol stationnaire, notamment devant les fleurs.', 'Gorge irisée du mâle',[155,78],
    p('M88 79Q75 31 28 18q12 35 48 65l-41 14 25 12 33-20z','#789896')+
    p('M66 89q34-37 71-29 14-16 31-7 16 14-8 29-13 23-42 23L75 96l-37 15z',vert)+
    p('M153 69l20 0-14 17-17 1z','#b64468')+l('M169 63l57-7',sombre,2.4)+oeil(163,59)+
    l('M226 143l-5-71',vert,4)+p('M218 74l-11-17 9-13 11 12 11-3-1 12-10 8z','#c37393'), 'colibri gorge rubis|ruby throated hummingbird'),
  aviaire('Galliformes','paon-bleu','Paon bleu','Pavo cristatus', 'Le mâle peut déployer les longues plumes de sa traîne. Les ocelles sont des motifs qui rappellent des yeux.', 'Ocelles de la traîne',[65,47],
    p('M120 116Q24 116 18 67 12 8 120 7q109 2 104 60-7 53-104 50z','#639681')+
    [[47,72],[64,46],[95,29],[126,25],[158,33],[188,48],[200,76],[80,73],[156,71]].map(([x,y])=>l(`M120 118 ${x} ${y}`,'#34695f',1.4)+oval(x,y,9,13,'#dfb575',ENCRE)+dot(x,y,5,'#317e95')+dot(x,y,2.9,sombre)).join('')+
    p('M98 120q10-20 15-47 5-26 29-18 18 11 0 22l-9 14q21 27-3 40-17 7-32-11z','#3d7ba3')+oeil(138,65)+p('M146 64l20 5-21 7z',sable)+l('M138 55l-6-16m7 15 8-15m-33 84-4 17m22-21 7 17'), 'paon indien|Indian peafowl'),
  aviaire('Oiseaux de rivière','martin-pecheur','Martin-pêcheur d’Europe','Alcedo atthis', 'Posté près de l’eau, il peut plonger pour saisir un petit poisson avec son bec.', 'Bec long et droit',[193,57],
    l('M24 132h200m-110-18 1 16m12-16 2 16',brun,4)+
    oiseau('#437e9a',sombre,'M164 44l67 14-65 5z','M70 88l-46 20 30 6 41-20z',
      p('M106 90q48-38 62-27l2 20-33 31-24 2z','#d78454')+p('M156 47l17 5-11 14-18 0z',ivoire)), 'martin pêcheur européen|common kingfisher'),
  aviaire('Oiseaux d’eau','pelican-blanc','Pélican blanc','Pelecanus onocrotalus', 'La poche sous le bec se distend pour capturer des poissons avec de l’eau, que l’oiseau peut ensuite évacuer.', 'Poche sous le bec',[195,78],
    oiseau(blanc,sable,'M158 47l74 6-4 11q-27 42-61 20l-10-15z','M63 87l-43 9 1 12 62-4z',
      p('M63 77q29-23 68-20l-30 34-35 20z',gris)+p('M158 47l74 6-4 11-70-2z','#e7b66b')), 'grand pélican blanc|great white pelican',true),
  aviaire('Échassiers','cigogne-blanche','Cigogne blanche','Ciconia ciconia', 'Le plumage combine corps blanc et grandes plumes noires sur les ailes. Pattes et bec adultes sont généralement rouges.', 'Plumes de vol noires',[112,84],
    l('M93 96l-9 26-3 17m43-41 7 14-4 27m-55 0h16m32 0h13','#a75a53',4)+
    oval(95,81,49,23,blanc,ENCRE,2)+p('M55 77q33-15 92-7-13 19-42 29L62 93z',sombre)+
    p('M128 73q21-29 24-50 15-17 31-4l-1 17-12 8-20 40z',blanc)+p('M177 21l47 12-46 6z','#b8614c')+oeil(174,22), 'cigogne blanche européenne|white stork'),
  aviaire('Corvidés','corbeau-freux','Corbeau freux','Corvus frugilegus', 'Chez l’adulte, la base du bec présente une zone claire et nue, qui aide à le distinguer d’autres corvidés.', 'Base du bec nue',[168,55],
    l('M22 128h200m-107-16v17m11-18 3 18',brun,5)+oiseau(sombre,ardoise,'M162 47l49 10-11 8-39-5z','M63 83l-46 29 28 4 44-25z',
      p('M155 41l21 6-3 16-20 1-6-13z','#afb4a9')), 'freux adulte|rook bird'),
];

const reptiles = [
  reptile('Serpents','python-royal','Python royal','Python regius', 'Ce serpent non venimeux porte des taches brunes. En défense, il peut se replier en boule en protégeant sa tête.', 'Repli en boule',[102,101],
    serpent('#c79562','M48 108C5 77 48 45 102 49c52 4 68 46 15 60-40 10-65-8-49-24 17-17 58-6 85 0 22 3 29-6 30-26',
      traits(['M46 104l-7-11','M35 76l10-7','M62 56l13-5','M102 52l12 3','M134 67l9 9','M144 93l-12 10','M103 111l-15-1','M71 97l5-9','M99 81l11 1','M132 87l13 3','M173 84l8-10'], '#7b573d',8),
      'M170 55q7-17 23-12l12 9-2 13-20 7-14-7z'), 'python boule|ball python|royal python'),
  reptile('Serpents','cobra-indien','Cobra indien','Naja naja', 'Lorsqu’il se redresse en défense, ce cobra écarte des côtes près du cou, ce qui forme un capuchon.', 'Capuchon du cou',[107,67],
    l('M42 114q46-22 84 4t79-1',ENCRE,21)+l('M42 114q46-22 84 4t79-1',sable,17)+
    p('M110 104Q62 87 77 51q14-22 34-22 31 0 50 33-4 27-31 43l-4 13-18-4z',brun)+
    p('M99 56q14-18 30-6l4 48-13 19-8-13z',sable)+oval(111,38,27,17,sable,ENCRE,2)+
    traits(['M98 72q15 6 31-1m-28 10q14 5 27-1m-24 11q12 2 23-1'],brun,2)+oeil(102,35)+oeil(121,35), 'cobra à lunettes|Indian cobra'),
  reptile('Tortues','tortue-luth','Tortue luth','Dermochelys coriacea', 'Cette tortue marine a des crêtes longitudinales sur le dos. Sa carapace est souple par comparaison avec celle des tortues à grandes écailles dures.', 'Crêtes du dos',[119,69],
    p('M77 63q-26-32-63-46 8 29 56 68m16 12q-21 25-47 39 23 1 50-17m53-49q25-20 68-17-17 24-57 32m-3 23q16 17 45 18-13-15-37-29',ardoise)+
    p('M56 85q8-41 60-41 58 0 58 51-17 30-60 29-42 0-58-39z',gris)+
    traits(['M63 79q45-38 102 0','M62 88q48-29 107 0','M62 95q55-18 107 6','M70 108q42-8 84 7'],ardoise,2.5)+oval(185,84,18,13,gris,ENCRE)+oeil(191,79), 'leatherback sea turtle',true),
  reptile('Tortues','tortue-hermann','Tortue d’Hermann','Testudo hermanni', 'Cette tortue terrestre porte des écailles sur sa carapace bombée. Le dessin jaune et sombre varie selon les individus.', 'Carapace bombée',[102,67],
    p('M69 101l-18 26h25l8-19m54-10 9 29h20l-7-30m-96 3-27-4 19 16z',vert)+
    p('M50 104Q58 51 111 51q43 1 58 52-59 23-119 1z',sable)+
    p('M61 87 89 64l19 12-12 21-25 2zm55-31 30 12 11 18-26 16-18-25zm-11 44 25 9-22 7-29-3z',brun,ENCRE,1.6)+
    p('M163 91q13-25 35-16l17 15-8 12-24-2-21 9z',vert)+oeil(197,84), 'tortue terrestre d’Hermann|Hermann tortoise'),
  reptile('Crocodiliens','crocodile-nil','Crocodile du Nil','Crocodylus niloticus', 'Les yeux et les narines haut placés lui permettent de voir et de respirer avec la majeure partie du corps sous l’eau.', 'Yeux au-dessus de l’eau',[171,73],
    p('M20 103q35 8 58-20l11-15 13 4 8-10 12 7 12-9 12 10 15-4 18 18 56 3-4 10-66 6-27 12-60-4Q40 120 20 103z',vert)+
    p('M97 103l-8 22 19 1 16-20m29-5 6 21 19-3-9-20',vert)+p('M153 78l9-14 17 5 11 18-13 7z',vert)+
    oeil(171,75)+dot(221,91,2.6,ENCRE)+l('M179 93l47 2-26 6',ENCRE,1.3)+l('M15 102h218','#739f9c',1.5), 'Nile crocodile',true),
  reptile('Lézards','cameleon-panthere','Caméléon panthère','Furcifer pardalis', 'La queue préhensile aide à s’agripper. Ses yeux peuvent balayer une grande partie de l’environnement indépendamment.', 'Queue préhensile',[45,85],
    l('M11 116q105-10 223-2',brun,7)+l('M101 80Q78 124 48 106Q16 87 39 68q26-16 38 6 7 19-10 20-10 0-9-10',ENCRE,14)+
    l('M101 80Q78 124 48 106Q16 87 39 68q26-16 38 6 7 19-10 20-10 0-9-10',vert,10)+
    p('M81 74Q107 38 159 60l27-22 29 26-7 20-31 5-33 11-47-7z',vert)+
    p('M91 66l21-8 10 37-17-2zm41-11 15 4 15 31-17 5z','#b29d65','none')+
    l('M122 91l-18 18 14 8m52-31 5 24 21 3',ENCRE,4)+dot(194,62,10,'#9cac62',ENCRE)+oeil(194,62), 'panther chameleon'),
  reptile('Lézards','iguane-vert','Iguane vert','Iguana iguana', 'L’iguane vert porte une rangée d’épines sur le dos et un repli de peau sous la gorge.', 'Crête épineuse',[142,55],
    p('M102 81Q56 83 15 128q47-16 95-19l52-7-3-32z',vert)+
    p('M95 79l13-24 7 10 12-22 7 16 14-22 7 18 16-12 11 8 22 8 18 16-5 14-28 1-31 23-55-13z','#7e9e64')+
    p('M174 79l-14 24 32-10 9-13z','#b9c48a')+p('M119 90l-14 29-14 5 4 5 29-5 13-24m21-14 4 36 22 3 1-7-15-9-1-19',vert)+oeil(199,65), 'green iguana'),
  reptile('Lézards','gecko-leopard','Gecko léopard','Eublepharis macularius', 'Ce gecko possède des paupières mobiles. Il se reconnaît aussi à sa queue épaisse et à ses taches sombres.', 'Queue épaisse',[47,92],
    p('M95 80Q67 51 34 68Q9 81 30 109q12 12 38-9l24 5z',sable)+
    p('M72 87q17-32 62-30l31 6 27-8 23 15 4 13-13 14-36-3-29 11-47 0z',sable)+
    p('M109 68 91 50 72 44l-4 8 18 9 16 17m14 19-24 24-14 1 1 7 22-2 29-23m44-19 15 32 22 7 5-6-18-9-11-26',sable)+
    points([[40,84],[52,77],[55,95],[71,86],[86,94],[104,83],[114,70],[128,87],[137,74],[148,92],[162,76],[173,83],[188,74],[90,56]],3.3,sombre)+oeil(201,69,4), 'leopard gecko'),
];

const amphibiens = [
  amphibien('Anoures','grenouille-rousse','Grenouille rousse','Rana temporaria', 'L’adulte a de longues pattes arrière utilisées pour sauter et nager. Une tache sombre est souvent visible derrière l’œil.', 'Patte arrière pliée',[61,104],
    grenouille('#9d7b5b',brun,p('M138 53q20-11 37 1l-4 18-41 5z','#674e43','none')+points([[76,87],[91,60],[108,56],[109,84],[132,80]],2.4,brun)), 'grenouille commune rousse|common frog'),
  amphibien('Anoures','crapaud-commun','Crapaud commun','Bufo bufo', 'Sa peau est bosselée. Derrière les yeux, des glandes volumineuses participent à sa défense.', 'Glande derrière l’œil',[138,60],
    grenouille('#887e62','#736e54',oval(139,60,17,10,'#ad916a',ENCRE)+points([[69,94],[78,77],[93,61],[107,78],[111,54],[128,87],[130,72],[157,79],[190,73]],4,'#b29a72'),169), 'crapaud d’Europe|common toad'),
  amphibien('Urodèles','salamandre-tachetee','Salamandre tachetée','Salamandra salamandra', 'Ses taches jaunes ou orangées contrastent avec le corps foncé. Leur disposition peut aider à reconnaître un individu.', 'Taches du dos',[121,86],
    p('M20 105q25-28 64-34 42-10 79-1l20-12 19 2 21 15-3 20-30 11-54-5-41 4-38-1-37 16z',sombre)+
    p('M101 75 80 51l-27-2-7 5 29 5 16 26m20 17-22 24-30 0-3 7 34 0 40-28m30-29 12-25 21-3 1-8-25 1-22 32m20 23 17 25 26 5 5-7-23-8-12-24',sombre)+
    [[63,88],[85,82],[106,89],[123,77],[145,83],[163,92],[183,80],[199,94],[91,119]].map(([x,y],i)=>oval(x,y,5+i%3,3+i%2,'#f4c958')).join('')+oeil(205,73), 'salamandre de feu|fire salamander'),
  amphibien('Urodèles','axolotl','Axolotl','Ambystoma mexicanum', 'À l’état adulte aquatique, l’axolotl conserve en général des branchies externes. La planche montre un individu de forme claire.', 'Branchies externes',[153,52],
    p('M106 88Q66 47 15 54q20 51 91 58l49-11z','#d7a8a6')+oval(126,91,55,22,'#e1b5b3',ENCRE,2)+
    p('M102 101l-15 18-10 0 1 7 16-1 22-19m24-6 11 23 19 3 4-6-14-6-1-17','#e0b3b8')+
    traits(['M164 74 147 45l-10-8m24 33 1-27 7-5m-9 34-22-6-11-8','M148 48l-12-5m11 11-10 0m25-8 10 2m-33 17-9 5'], '#a75373',4)+
    oval(184,84,34,23,'#f2d0ce',ENCRE,2)+oeil(198,80,4)+l('M195 93q8 4 15-1',brun,1.6), 'branchies de l’axolotl|axolotl mexicain',true),
];

const poissons = [
  poisson('Requins','grand-requin-blanc','Grand requin blanc','Carcharodon carcharias', 'Le dos est gris et le ventre clair. La première nageoire dorsale forme un triangle bien reconnaissable.', 'Dorsale triangulaire',[122,44],
    nage(ardoise,'M57 87q80 35 159-8l8 9-20 18-66 12-81-22z','M45 91Q103 50 173 59l55 18-5 21-48 17-77-2-53-17z',
      'M50 83 14 47l5 41-16 30 47-24m47-24 24-35 15 30m12 30-13 37 39-29z',
      traits(['M164 76q-6 10-2 16m8-18q-7 11-2 17m9-18q-5 8-2 16m9-17q-6 8-3 14'],sombre,1.6),201,73), 'requin blanc|great white shark',true),
  poisson('Poissons osseux','poisson-clown','Poisson-clown à trois bandes','Amphiprion ocellaris', 'Sur sa livrée orange, trois bandes blanches sont souvent bordées de sombre. Il peut s’abriter auprès d’une anémone hôte.', 'Trois bandes claires',[106,72],
    p('M67 69l-36-12-12 20 6 32 45-8m30-33 8-24 15-9 15 10 7 17m-11 42 16 24 20-18z',roux)+
    p('M50 82q27-27 64-28 40-4 74 7l23 16-4 18-22 14q-70 30-133-16z','#dd884c')+
    [p('M62 72l14-7 7 38-13-2z',blanc),p('M101 57l19-3q-8 19 9 36l-8 23-17 0 7-21q-12-17-10-35z',blanc),
     p('M159 56l16 3q-7 19 7 45l-18 8q-13-23-5-56z',blanc)].join('')+oeil(190,76,4)+l('M201 87l9-1'), 'poisson clown|poisson clown ocellé|clownfish',true),
  poisson('Syngnathidés','hippocampe-court','Hippocampe à museau court','Hippocampus hippocampus', 'Son corps se tient plutôt vertical. Il peut accrocher sa queue préhensile à un support.', 'Queue préhensile',[123,115],
    l('M129 63q-16 28 4 35 21 7 19 22-3 17-23 15-12-2-10-11 2-8 11-7',ENCRE,14)+
    l('M129 63q-16 28 4 35 21 7 19 22-3 17-23 15-12-2-10-11 2-8 11-7',sable,10)+
    p('M113 45l-10 7 6-28 11-12 19 8-3 14 23 9-4 10-21-2-2 22-14 13-13-17z',sable)+
    p('M108 58l-17 4 2 17 16-10z',ivoire)+traits(['M114 48l16 1m-17 7 18 1m-19 8 16 1m-6 7 8 0'],brun,1.5)+oeil(130,33), 'hippocampe à bec court|short snouted seahorse',true),
  poisson('Raies','manta-geante','Raie manta géante','Mobula birostris', 'Deux lobes à l’avant de la tête guident l’eau vers la bouche lors de la filtration.', 'Lobes antérieurs',[169,83],
    l('M79 94Q38 89 14 130',ardoise,3)+p('M120 78Q73 29 46 21q7 43 44 77-19 13-28 33 45-6 71-19 36 20 85 18-12-39-56-54l-18-5z',ardoise)+
    p('M140 82q25-27 43-11l16 9-8 16-18-6-12 12-21-4z',gris)+l('M163 80l19 8 16 1m-19 5 15 6',ivoire,2)+
    l('M74 52q25 16 42 38m48 15 31 11',gris,2)+oeil(172,78), 'manta océanique|giant oceanic manta ray',true),
  poisson('Salmonidés','saumon-atlantique','Saumon atlantique','Salmo salar', 'Il possède une petite nageoire adipeuse entre la dorsale principale et la queue. De nombreux individus migrent entre rivière et mer.', 'Nageoire adipeuse',[76,68],
    nage('#8fa9a6','M53 91q80 23 166-9l-12 18-63 16-96-14z','M45 86q80-42 147-22l32 11-4 20-48 15-74 3-56-17z',
      'M54 85 23 59l1 25-14 17 39-6m21-18 5-15 10 10m29-2 10-25 21 16m15 42-16 22 31-17z',
      points([[95,74],[105,79],[121,70],[128,83],[148,74],[151,83],[170,77]],2.1,ardoise),196,77), 'Atlantic salmon',true),
  poisson('Esturgeons','esturgeon-europeen','Esturgeon européen','Acipenser sturio', 'L’esturgeon porte des plaques osseuses sur le corps et des barbillons sous le museau.', 'Barbillons du museau',[197,94],
    p('M48 83 20 45l7 36-17 19 37-5m37-17 7-25 15 17m52 25-20 24 38-15z',gris)+
    p('M42 87q66-32 126-19l29 6 34 9-5 9-58 13-85 1-42-11z','#8caa9f')+
    [[67,83],[81,78],[97,75],[114,73],[130,74],[147,76],[162,78]].map(([x,y])=>p(`M${x-5} ${y+4}l5-6 6 6z`,ivoire,ENCRE,1)).join('')+
    l('M195 93l-5 10m11-11-5 10m12-12-3 8',brun,2)+oeil(181,80), 'European sturgeon',true),
  poisson('Poissons osseux','poisson-lune','Poisson-lune','Mola mola', 'Son corps est aplati latéralement. Il nage en battant surtout ses grandes nageoires dorsale et anale.', 'Dorsale et anale',[126,45],
    p('M108 63 121 11 136 17l16 52m-45 35 22 34 13-5 8-36z',ardoise)+
    p('M61 87q10-36 62-38 41 3 63 20l11 11-7 24-43 16-47-1-40-20z','#98afaa')+
    p('M69 71q-29 2-36 17l9 25 29-6z',gris)+oval(126,92,14,7,'#b2beb0',ENCRE)+oeil(171,78,4)+l('M184 89q8-4 13 0',ENCRE,1.5), 'môle océanique|ocean sunfish',true),
  poisson('Murènes','murene-commune','Murène commune','Muraena helena', 'Son corps allongé se glisse dans les crevasses. Elle ouvre régulièrement la bouche pour faire circuler l’eau vers les branchies.', 'Corps allongé',[110,113],
    l('M15 128q67 11 100-23t85-43',ENCRE,26)+l('M15 128q67 11 100-23t85-43','#866e53',22)+
    p('M165 64q7-35 41-25l26 15-37 6 36 10-11 14-38-6-15 14z','#866e53')+
    p('M194 59l38-5-8 12-9-3 16 7z',ivoire)+
    points([[58,127],[72,125],[79,118],[95,113],[103,105],[114,98],[128,89],[140,83],[152,77],[177,56],[184,64],[200,68],[211,49]],3.1,sable)+oeil(209,52), 'murène méditerranéenne|Mediterranean moray',true),
];

const invertebres = [
  invertebre('Insectes','abeille-domestique','Abeille domestique','Apis mellifera', 'Les ouvrières récoltent nectar et pollen. Sur les pattes arrière, des corbeilles peuvent porter du pollen jusqu’à la colonie.', 'Pelote de pollen',[123,112],
    traits(['M107 88l-23 24-16 4m48-26 7 23 12 10m4-45 25 26 20 3'],sombre,3)+
    p('M120 72Q69 15 49 40q-16 20 60 52m1-13Q111 24 84 26 65 28 73 54l22 27z', '#e8efe9',bleu,1.6)+
    p('M42 81q49-24 92-2l-10 20-44 8-42-19z',ambre)+traits(['M63 74l3 24m16-28 8 31m11-29 8 24'],sombre,5)+
    oval(135,82,20,17,'#aa7949',ENCRE,2)+dot(160,79,13,brun,ENCRE,2)+oeil(164,75)+l('M168 70l14-12m-8 18 15-3',sombre,1.8)+oval(123,112,10,7,'#e5a927',ENCRE), 'abeille mellifère|western honey bee'),
  invertebre('Insectes','bourdon-terrestre','Bourdon terrestre','Bombus terrestris', 'L’ouvrière a un corps trapu, souvent noir et jaune avec l’arrière de l’abdomen clair.', 'Arrière de l’abdomen clair',[67,89],
    traits(['M106 88l-22 27-13 0m53-24 9 25 16 10m-5-45 26 19 16-2'],sombre,4)+
    p('M125 70Q69 18 54 35 35 59 122 87m2-15q3-55-21-55-25 3-11 32l29 36z','#e6efe9',bleu,1.7)+
    oval(96,81,43,30,sombre,ENCRE,2)+p('M64 62q-24 23-1 41l18 4-3-48z',ivoire)+p('M98 52q12 20 10 56l17-9-10-41z',ambre)+
    oval(141,76,24,25,ambre,ENCRE)+dot(168,75,17,sombre,ENCRE)+oeil(173,72)+l('M176 63l15-11m-13 18 20-3'), 'buff tailed bumblebee'),
  invertebre('Insectes','coccinelle-sept-points','Coccinelle à sept points','Coccinella septempunctata', 'La paire d’élytres rouges porte sept taches noires au total. Sous ces ailes durcies se trouvent les ailes utilisées pour voler.', 'Sept taches noires',[120,81],
    traits(['M89 51 64 37m19 33-25 0m28 19-29 17m93-55 28-14m-22 36 26-2m-34 18 29 17'],sombre,3.4)+
    dot(120,38,22,sombre)+l('M108 24 99 11m33 13 9-13',sombre,2.4)+
    oval(120,83,49,49,'#c6544b',ENCRE,2.6)+l('M120 43v88',sombre,2)+
    points([[120,53],[99,69],[141,69],[88,91],[152,91],[108,110],[132,110]],5.6,sombre)+points([[106,35],[134,35]],4,ivoire), 'coccinelle à 7 points|seven spot ladybird'),
  invertebre('Insectes','papillon-monarque','Papillon monarque','Danaus plexippus', 'Les ailes orange sont parcourues de nervures foncées. Les populations d’Amérique du Nord comprennent des migrateurs.', 'Nervures sombres',[71,67],
    p('M116 69Q49 2 16 22q-16 32 39 71-16 44 28 44 26-3 38-31 15 30 41 31 44 0 23-44 61-39 43-71-32-18-106 46z','#d78344',sombre,4)+
    traits(['M117 68 44 33 59 70l41 18-28 22 46-23m4-19 79-36-14 37-44 23 37 17-54-21M55 93l62-18m68 18-62-18'],sombre,2.8)+
    oval(121,90,7,33,sombre)+l('M116 67l-15-23m24 24 16-25',sombre,2.2)+
    points([[23,36],[21,49],[27,60],[45,71],[209,37],[215,50],[207,62],[198,74],[68,124],[171,125]],2.6,ivoire), 'monarque papillon|monarch butterfly'),
  invertebre('Insectes','libellule-deprimee','Libellule déprimée','Libellula depressa', 'Son abdomen est large et aplati. Le mâle adulte présente souvent un abdomen bleuté ; la coloration varie avec l’âge et le sexe.', 'Abdomen large',[120,112],
    p('M112 71Q20 23 6 48q-3 30 101 35Q36 65 17 104q6 31 99-16m17-6Q220 80 233 45q-3-21-103 26m-4 14q82 57 99 22q9-29-93-27z','#eaf2df',bleu,1.6)+
    traits(['M17 53l86 24M24 102l91-18m20-5 87-31m-87 39 79 17'],bleu,1)+oval(121,106,15,29,bleu,ENCRE,2)+
    traits(['M107 95h28m-29 8h29m-26 9h24m-21 9h18'],ardoise,1.7)+oval(121,73,14,18,sombre)+dot(113,52,9,vert,ENCRE)+dot(129,52,9,vert,ENCRE), 'libellule à abdomen large|broad bodied chaser'),
  invertebre('Arachnides','epeire-diademe','Épeire diadème','Araneus diadematus', 'Son abdomen porte souvent un motif en croix clair. Cette araignée tisse une toile orbiculaire et possède huit pattes.', 'Croix claire',[119,60],
    traits(['M19 106 217 45M53 16l147 105M109 9l15 129M29 45 204 96','M70 42 112 27 161 46 170 86 124 117 72 100 63 66z'], '#92ab93',1.4)+
    traits(['M109 77 76 45 55 51 40 68m64 16-35-13-26 10-12 15m75-4-34 4-15 14-7 23m63-39-12 16-9 23',
      'M132 77l33-31 23 2 14 22m-65 14 34-13 26 10 10 16m-73-5 29 7 16 16 3 17m-54-36 9 18 12 16'],sombre,3.3)+
    oval(119,56,21,29,brun,ENCRE,2)+dot(120,87,14,'#645644',ENCRE,2)+
    points([[120,42],[120,49],[120,57],[120,65],[111,52],[129,52]],2.8,ivoire), 'araignée épeire diadème|cross orbweaver'),
  invertebre('Mollusques','poulpe-commun','Poulpe commun','Octopus vulgaris', 'Le poulpe a huit bras munis de ventouses. Ses bras servent à explorer, saisir et se déplacer.', 'Ventouses des bras',[51,112],
    traits(['M103 89q-21 13-46 10t-31-13','M105 92q-23 39-56 33l-16-14','M113 94q-14 34-34 44l-17-4','M117 96q-1 25-13 40',
      'M123 96q7 28 20 40','M130 95q13 35 39 40l14-8','M137 92q31 28 58 23l12-11','M139 87q33 18 66 4l10-12'],'#955d73',9)+
    points([[53,102],[59,109],[56,119],[66,116],[76,110],[171,113],[181,116],[187,114]],2,'#f6d6c8')+
    p('M101 87q-21-24-6-49 17-24 42-13 27 8 24 37-3 28-24 36-20 9-36-11z','#ad7280')+oeil(115,73,4)+oeil(141,72,4), 'pieuvre commune|common octopus',true),
  invertebre('Cnidaires','meduse-lune','Méduse lune','Aurelia aurita', 'Quatre motifs en fer à cheval sont souvent visibles dans l’ombrelle transparente : ils correspondent aux gonades de l’animal.', 'Motifs dans l’ombrelle',[128,55],
    p('M42 89Q45 21 120 21q79 0 80 68-31 18-79 17-45 0-79-17z','#bedce4',bleu,2.5)+
    traits(['M52 89q22-31 62-51m77 51q-29-35-63-51M59 96q6 22-3 34m18-30q7 23-3 34m18-32q9 21 1 39m82-42q6 22 0 36m16-44q10 23 1 32','M105 105q-12 13-6 28m19-26q-3 13 1 28m10-29q9 23 1 30m8-31 10 26'],bleu,2)+
    traits(['M107 60q-12-9-15-1t13 7m24-6q12-12 18-5t-12 12m-27 10q-16 6-9 12t14-6m12-7q15 0 15 10t-15-1'],'#9b6885',3.8), 'aurélie méduse|moon jellyfish',true),
  invertebre('Échinodermes','etoile-mer-commune','Étoile de mer commune','Asterias rubens', 'Cette étoile a généralement cinq bras. Des pieds ambulacraires sous le corps l’aident à se déplacer et à s’attacher.', 'Cinq bras',[122,34],
    p('M115 65q0-24 9-50 8-6 10 3l10 47 56 1q12 3 4 11l-48 21 16 38q1 10-9 8l-42-28-40 28q-12 2-8-10l16-38-49-22q-8-9 4-10z','#d09162')+
    traits(['M122 87l6-60m-3 61 65-15m-66 16 34 45m-38-43-39 45m38-48L53 71'],'#ab693f',2)+
    points([[113,81],[120,75],[129,82],[134,90],[123,99],[115,95],[104,89],[106,102],[111,109],[130,106],[91,84],[94,77]],3,ivoire), 'astérie commune|common starfish',true),
  invertebre('Crustacés','homard-europeen','Homard européen','Homarus gammarus', 'Ses deux grandes pinces ont souvent des tailles et rôles différents. L’une peut servir surtout à broyer et l’autre à découper.', 'Pinces différentes',[162,59],
    p('M120 89q-37 16-66 9l-20-5 2 17 22 6 42 1 29-15z',bleu)+p('M54 98l-32-15-13 10 16 12-10 12 13 11 31-20z',ardoise)+
    oval(123,86,37,20,bleu,ENCRE,2)+traits(['M94 90l5 19m-18-14 3 19m-17-16 1 15','M109 94l-7 23-15 8m32-26-2 22-15 13m28-35 13 21-3 15m0-42 21 21 12 0','M154 81l29-35 50-19m-80 52 24-10 48 4'],ardoise,2.5)+
    p('M115 70l21-28 9-15 33-7 10 18-9 13-12-9-12 2-14 21z',bleu)+p('M146 82l32-6 18-19 23 3 6 23-18 13-12-12-16 10-36 1z','#326687')+oeil(156,77), 'homard bleu européen|European lobster',true),
];

export const especes = [...mammiferes, ...oiseaux, ...reptiles, ...amphibiens, ...poissons, ...invertebres];
