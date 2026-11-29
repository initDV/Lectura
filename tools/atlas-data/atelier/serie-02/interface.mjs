import { composer, joindre, mot as q, cellule as c, accolade } from './composer.mjs';
import { p, d, ln, a, r, k, croix, signe, M, O, B, P, R, L, Z, S } from '../dessin.mjs';
const f=composer('web','Tech','Développement Web',B);
const css='Mise en page CSS', dom='DOM et événements', html='HTML et accessibilité', http='Échanges HTTP';
const cadre=(x,y,w,h,col=L)=>r(x,y,w,h,Z,col,3);
const rail=(x,y,largeurs,couleurs,h=30)=>{let X=x;return joindre(largeurs.map((w,i)=>{const d=r(X,y,w,h,Z,couleurs[i],2);X+=w;return d;}));};
const cellule=(x,y,w,h,s,couleur=B,size=14)=>c(x,y,w,h,s,couleur,size);
const l=(x,y,X,Y,col=L,w=1.3)=>ln(x,y,X,Y,col,w);
export default [
  f('box-sizing',css,'Où se mesure la largeur CSS','largeur border box et content box|calcul box sizing CSS',
    'Avec border-box, la largeur déclarée englobe le contenu, le padding et la bordure. Avec content-box, la même valeur ne concerne que le contenu, et les autres épaisseurs s’ajoutent.',
    'Même width déclarée, dimensions extérieures différentes.', joindre(
      r(112,84,156,38,'#2b3c54',O,2),r(133,91,114,24,Z,M,1),l(112,78,268,78,O,1.7),
      r(91,153,198,38,'#2b3c54',O,2),r(112,160,156,24,Z,M,1),l(112,145,268,145,M,1.7),
      k(284,109,'border-box',B,14),k(301,177,'content-box',B,14),q(188,109,'contenu',M),q(190,178,'contenu',M),
      p('M107 72h-8v12m174-12h8v12M95 145h-9v-12m208 12h9v-12',L,1.6)), [81,66,229,130]),
  f('flex-grow',css,'Répartir l’espace restant avec flex-grow','partage de l’espace par flex grow|rapport des facteurs flex grow',
    'Deux bases de 60 et 90 unités laissent 90 unités libres. Avec les facteurs 1 et 2, les suppléments sont de 30 et 60 unités si aucune autre contrainte n’intervient.',
    'On partage le supplément ; on ne fixe pas le rapport final.', joindre(
      cadre(118,79,240,30),rail(118,79,[60,90],[B,P]),p('M268 81l24 26m-4-26 24 26m-4-26 24 26m-4-26 24 26',L,1.2),
      rail(118,146,[60,30,90,60],[B,M,P,O]),q(78,99,'bases',S),q(75,167,'calcul',S),
      q(313,70,'90 libres',S,13),q(194,166,'+30',M),q(328,166,'+60',O),
      p('M313 112v14H194v17m119-17h15v16',L,1.7)), [174,75,192,104], [313,107,313,126,194,126,194,146]),
  f('flex-shrink',css,'Répartir le manque d’espace avec flex-shrink','réduction des bases avec flex shrink|facteur de réduction pondéré en flexbox',
    'Avec des bases 80 et 160 et deux facteurs shrink à 1, un manque de 60 se répartit en 20 et 40. Le calcul pondère chaque facteur par la base, si les minimums ne contraignent pas les éléments.',
    'À même facteur, l’élément plus large cède davantage.', joindre(
      rail(73,80,[60,20,120,40],[B,O,B,O]),p('M315 77h13v35h-13',O,1.8),q(355,101,'240',S,15),
      p('M142 111v28m150-28v38',O,1.8),croix(142,131),croix(292,133),
      rail(73,157,[60,120],[B,M]),p('M255 151h13v41h-13',M,1.7),q(298,178,'180',M,15),
      q(142,149,'−20',O,12),q(333,142,'−40',O,13)), [123,76,199,78]),
  f('grid-auto-fit',css,'Une piste vide se replie en auto-fit','différence auto fit et auto fill en CSS|piste vide repliée en auto fit',
    'Les deux variantes peuvent créer assez de pistes pour la largeur disponible. Avec les pistes flexibles de l’exemple, auto-fit replie la piste vide, ce qui rend plus de place aux éléments ; auto-fill la conserve.',
    'Même trois éléments, présence ou repli de la piste vide.', joindre(
      q(66,102,'auto-fill',B),q(66,167,'auto-fit',M),rail(113,83,[63,63,63,63],[B,B,B,L],29),
      rail(113,149,[84,84,84],[M,M,M],29),p('M305 85l55 24m-20-22 21 14m-55 56h54',O,1.5),q(334,126,'vide',O),
      a(334,131,359,149,O),d(365,149,3,M),q(362,195,'repliée',O)), [286,78,99,116]),
  f('alignement-baseline',css,'Aligner des textes sur leur ligne de base','alignement CSS sur la ligne de base|align items baseline dans Flexbox',
    'Dans cette rangée flex, align-items: baseline aligne les lignes de base des deux premiers textes, même si leurs boîtes n’ont ni la même hauteur ni le même bord supérieur.',
    'C’est la ligne d’écriture qui s’aligne, pas le haut des boîtes.', joindre(
      cadre(47,84,327,103,B),r(73,94,112,67,Z,M,2),r(234,123,116,38,Z,P,2),
      q(128,150,'Grand',M,28),q(292,150,'petit',P,16),p('M57 151h304',O,1.5),
      d(72,151,3.2,O),d(350,151,3.2,O),q(209,181,'ligne de base',O,14)), [53,131,311,52], [74,151,180,151,246,151,348,151]),
  f('object-fit',css,'Recadrer une image ou la faire tenir','différence object fit cover et contain|recadrage par object fit CSS',
    'Avec contain, tout le contenu de l’image garde son rapport d’aspect dans le cadre ; des bandes peuvent rester. Avec cover, le cadre est rempli et le contenu qui déborde est rogné.',
    'Ajuster le contenu sans étirer ses proportions.', joindre(
      cadre(44,87,142,85,B),r(45,105,140,49,'#264858',M,0),p('M49 149l48-25 25 18 58-31v40',M,1.8),d(135,116,5,O),
      cadre(238,87,142,85,B),p('M239 88h140v83H239z',M,1.7,'#264858'),p('M239 160l58-43 36 23 47-38',M,2),d(359,104,7,O),
      p('M238 82v-7h-21m164 7v-7h21m-164 103v7h-21m164-7v7h21',O,1.6),q(117,192,'contain : bandes',B),q(309,200,'cover : coupe',O)),
    [229,68,158,119]),
  f('ratio-aspect',css,'Déduire une hauteur du rapport d’aspect','propriété aspect ratio CSS|hauteur calculée par rapport d’aspect CSS',
    'Avec width = 160 et aspect-ratio = 16/9, la hauteur automatique est 90 si ni une autre dimension ni les contraintes ne la remplacent. Le rapport donne une dimension préférée, pas une obligation universelle.',
    'Une largeur connue et une hauteur laissée à auto.', joindre(
      r(57,91,160,90,Z,M,2),p('M58 181l159-90',L,1.5),accolade(57,217,82,B),q(136,72,'160',B,16),
      p('M218 91h21v90h-21',O,2),q(267,139,'90',O,17),q(325,102,'16 / 9',M,19),q(326,176,'width connu',S,14)),
    [52,77,191,112], [57,91,217,91,217,181]),
  f('css-logique',css,'Côté de début selon le sens du texte','propriété logique margin inline start|marge inline start dans les deux sens',
    'En écriture horizontale, margin-inline-start se trouve du côté gauche en LTR et du côté droit en RTL. C’est le côté de début de l’axe du texte, pas un côté physique fixé.',
    'Le début reste le début quand le sens s’inverse.', joindre(
      cadre(49,83,286,38,B),cadre(84,151,286,38,B),r(51,85,41,34,'#42425a',O,2),r(328,153,40,34,'#42425a',O,2),
      a(107,103,308,103,M),a(314,169,106,169,M),q(357,107,'LTR',B,14),q(53,175,'RTL',B,14),
      p('M72 78v-10h276v79',O,1.4),q(212,144,'même propriété',O)), [44,65,330,125], [72,101,72,68,348,68,348,169]),
  f('css-visibilite',css,'Cacher une boîte ou la sortir de la disposition','différence display none et visibility hidden|place gardée par visibility hidden',
    'Une boîte visibility:hidden n’est pas peinte, mais elle réserve encore sa place dans cet exemple. Une boîte display:none ne participe pas à la mise en page : le voisin peut prendre sa place.',
    'Invisible n’implique pas toujours absent du flux.', joindre(
      q(80,98,'visibility',S),q(80,164,'display',S),rail(128,81,[60,74,60],[B,L,M],32),rail(128,148,[60,60],[B,M],32),
      p('M191 84l68 26m-68 0 68-26',L,1.4),p('M290 117v53h-40',O,2),a(252,170,225,170,O),
      q(342,103,'place gardée',B),q(326,190,'déplacement',O)), [181,77,117,106], [291,114,291,170,221,170]),
  f('css-specificite',css,'La spécificité se compare colonne par colonne','calcul de spécificité d’un sélecteur CSS|ordre des colonnes de spécificité CSS',
    'Dans le même niveau de cascade, la spécificité compare d’abord les identifiants, puis les classes et enfin les types. Un identifiant peut donc l’emporter sur deux classes sans addition des trois colonnes.',
    'Comparer de gauche à droite, pas la somme des chiffres.', joindre(
      q(203,81,'ID',O,14),q(268,81,'classes',S),q(339,81,'types',S),k(35,115,'#intro',M),k(34,165,'.page .titre',B,15),
      [0,1,2].map(i=>joindre(cellule(178+65*i,94,50,27,['1','0','0'][i],i?B:M),cellule(178+65*i,145,50,27,['0','2','0'][i],i?B:O))),
      p('M169 92q0-5 6-5h57v94h-57q-6 0-6-6z',O,1.8),q(269,194,'la première colonne décide',O)), [165,77,72,110]),
  f('css-layer-important',css,'Les déclarations importantes inversent l’ordre des couches','inversion des couches CSS importantes|ordre inversé des layers avec important',
    'Pour deux règles de la même origine dans la même liste de couches, la couche déclarée après gagne pour des déclarations normales, mais la première l’emporte quand les deux déclarations sont importantes.',
    'Ordre déclaré : base, puis thème.', joindre(
      q(86,106,'normal',B,15),q(85,167,'!important',O,15),
      cellule(150,83,74,34,'base',L),cellule(285,83,87,34,'thème',M),a(229,100,280,100,M),
      cellule(150,143,74,34,'base',O),cellule(285,143,87,34,'thème',L),a(279,160,230,160,O),
      q(245,198,'la flèche va vers la couche gagnante',S,13)), [144,135,233,56], [363,160,285,160,223,160,183,160]),
  f('css-snap',css,'Finir un défilement sur un repère','point d’accrochage scroll snap|défilement CSS avec accrochage',
    'Dans un carrousel configuré pour un accrochage horizontal, une fin de geste peut être ajustée à une position de snap. Ici on illustre un alignement au début d’une carte, pas une animation fixe imposée par le contenu.',
    'Le repère est défini par le conteneur et l’élément.', joindre(
      rail(44,111,[75,84,87,85],[B,M,B,B],52),p('M119 99v-14h84v14m0 73v12h-84v-12',O,2),
      p('M74 104v66m45-66v66m84-66v66m87-66v66',L,1.4),a(76,83,117,83,M),q(250,85,'arrêt sur repère',O),
      d(74,108,4,B),d(119,108,4,M),d(203,108,4,B),d(290,108,4,B)), [69,75,140,113], [74,83,119,83,119,137]),
  f('event-delegation',dom,'Écouter un parent pour plusieurs enfants','délégation des événements DOM|gestionnaire délégué de clic dans le DOM',
    'Un écouteur sur un ancêtre peut traiter plusieurs enfants lorsque le clic remonte. On détermine l’enfant concerné via la cible ou son ancêtre pertinent ; ajouter un enfant ne nécessite pas un nouvel écouteur par enfant.',
    'L’écouteur est sur le parent, la cible sur un enfant.', joindre(
      r(39,75,274,121,'#192f46',B,8),p('M52 107h248',L,1),q(175,97,'Liste : un écouteur',B,16),
      [0,1,2].map(i=>cellule(60+i*81,145,65,34,`item ${i+1}`,i===1?O:M)),
      a(172,144,172,110,O),d(172,147,4,O),q(353,150,'cible',O,15),l(307,152,327,152,O)),
    [132,84,81,103], [172,153,172,111,172,91]),
  f('pointer-capture',dom,'Continuer un glissement au-delà de l’objet','capture du pointeur DOM|déplacement avec pointer capture',
    'Un élément qui a capturé un pointeur continue à recevoir les événements de ce pointeur lorsqu’il sort de la zone. Ici, la ligne de glissement continue à l’extérieur du bouton pendant la capture.',
    'La capture concerne un pointeur, pas tous les clics.', joindre(
      cadre(55,83,132,91,B),q(119,106,'poignée',B,15),d(117,140,6,O),
      p('M117 140Q187 128 220 132T361 169',M,3),a(302,150,363,169,M),d(363,169,5,M),
      p('M188 95v94',O,1.6),q(244,110,'hors de la boîte',O),q(324,195,'suivi maintenu',M)), [107,112,274,71], [117,140,187,132,220,132,301,150,362,169]),
  f('intersection-observer',dom,'Détecter un seuil de visibilité','seuil Intersection Observer|intersection d’un élément et de sa fenêtre Web',
    'IntersectionObserver peut notifier qu’une cible franchit un seuil d’intersection avec sa racine. Ici, la moitié de la hauteur d’un objet non rogné horizontalement entre dans la fenêtre : la fraction visible vaut un demi.',
    'On mesure une intersection, pas la position du pointeur.', joindre(
      r(48,70,251,91,'#183347',B,7),r(142,126,105,70,Z,O,2),r(143,127,103,34,'#23494f',M,1),
      p('M49 161h251m-54 0h47',B,1.6),q(110,95,'fenêtre',B),q(195,150,'visible',M,14),q(196,184,'hors cadre',O),
      p('M306 126h12v70h-12',O,1.8),q(357,153,'1/2',M,21)), [135,119,123,82], [195,194,195,161,195,128]),
  f('mutation-observer',dom,'Observer des modifications de l’arbre DOM','observateur de mutations DOM|notification Mutation Observer',
    'MutationObserver rapporte les changements DOM observés selon sa configuration. Une insertion et une suppression réalisées avant la livraison peuvent être reçues ensemble, dans un lot de notifications.',
    'On observe ces mutations, pas les dimensions peintes.', joindre(
      d(107,94,10,Z,B),d(74,152,9,Z,R),d(138,152,9,Z,M),p('M107 106v19H74v16m32-16h32v16',B,1.7),croix(74,152,R),signe(139,152,M),
      p('M153 152h38v27h101m-102-27v-31h101',L,1.6),r(297,109,76,84,Z,O,4),q(335,133,'retrait',R),q(335,167,'ajout',M),
      q(229,87,'livraison groupée',O,15)), [144,99,235,103]),
  f('resize-observer',dom,'Observer la taille d’un élément','notification Resize Observer|observation de redimensionnement d’une boîte web',
    'ResizeObserver surveille des changements de dimensions d’un élément. Une zone peut rétrécir après modification d’une colonne voisine même si la fenêtre entière conserve sa largeur.',
    'Changement local, fenêtre inchangée.', joindre(
      cadre(38,84,158,76,B),cadre(223,84,158,76,B),r(40,86,106,72,'#254657',M,2),r(225,86,62,72,'#254657',M,2),
      p('M146 84v79m141-79v79m9-40h72m-211 0h29',O,1.55),a(152,183,96,183,M),a(291,183,254,183,M),q(209,74,'même fenêtre',B)),
    [215,79,171,116]),
  f('microtaches-js',dom,'Vider les microtâches avant la tâche suivante','file de microtâches JavaScript|ordre tâche et microtâche dans le navigateur',
    'Lorsque la pile est libre à la fin d’une tâche, la boucle d’événements effectue un point de contrôle des microtâches avant de commencer la tâche suivante. La réaction à une promesse déjà réglée peut donc précéder un timer.',
    'Tâche en cours → microtâches → tâche suivante.', joindre(
      r(41,104,107,68,Z,B,3),r(274,104,101,68,Z,B,3),r(165,92,90,88,Z,M,3),p('M164 133h91m-90 23h90',M,1.3),
      q(92,130,'tâche A',B,16),q(211,118,'réaction',M,14),q(211,151,'autre',M),q(325,132,'timer',B,16),
      a(135,147,160,147,O),a(257,154,273,154,O),q(207,199,'microtâches',M,13)), [160,86,100,112], [166,105,244,105,244,144,166,144]),
  f('dom-fragment',dom,'Insérer les enfants d’un DocumentFragment','insertion de Document Fragment dans le DOM|transfert des enfants d’un fragment DOM',
    'Insérer un DocumentFragment dans un élément déplace ses enfants, pas le fragment lui-même. Une fois l’insertion terminée, le fragment est vide et les enfants sont dans leur nouveau parent.',
    'Le fragment n’est pas un nœud englobant dans le résultat.', joindre(
      p('M35 83h113v83H35zm0 30h113',B,1.65,Z),q(91,102,'fragment',B),d(65,138,8,M),d(117,138,8,O),
      p('M73 139h77l56-21h45m-126 22h33l48 29h42',M,1.5),r(258,89,124,99,Z,M,5),q(320,108,'parent',M,16),
      d(280,128,8,M),d(280,167,8,O),l(281,135,281,159,L),q(91,192,'vide ensuite',S)), [45,117,247,59], [65,138,150,138,206,117,256,128,280,128]),
  f('html-template',html,'Un fragment inerte dans HTML template','fragment inerte HTML template|contenu de template HTML à instancier',
    'Les enfants stockés dans le contenu de template ne s’affichent pas comme éléments mis en page. Après copie et insertion dans un parent, la copie devient un élément du document actif.',
    'Le modèle reste séparé de sa copie affichée.', joindre(
      p('M41 86h142v78H41zM51 124h122v29H51z',B,1.7,Z),q(110,107,'<template>',B,15),q(111,145,'contenu',S),
      p('M184 144h57v-28h45',M,1.8),a(273,116,286,116,M),r(289,92,92,91,Z,M,5),q(335,125,'copie',M,16),
      p('M311 139h47m-47 13h32',M,1.6),q(110,185,'non peint',O)), [177,88,208,98]),
  f('html-label',html,'Associer une étiquette à un seul champ','association HTML label et input|liaison label for et identifiant HTML',
    'L’attribut for du label désigne l’identifiant du contrôle. Cliquer l’étiquette peut activer ce contrôle ; renseigner un placeholder ne crée pas cette association.',
    'Le nom accessible et la valeur saisie ne sont pas la même chose.', joindre(
      k(36,89,'<label for="nom">',B,15),k(235,89,'<input id="nom">',M,15),
      p('M153 99h82',O,1.7),a(192,99,236,99,O),r(43,135,102,38,Z,B,4),q(94,160,'Ton nom',B,16),
      a(148,155,240,155,M),r(245,133,131,43,Z,M,4),p('M263 142v25',O,2),q(209,190,'activation liée',S)),
    [41,128,337,54], [94,154,239,154,263,154]),
  f('html-details',html,'Déplier une section avec HTML details','divulgation native HTML details|élément summary d’un details HTML',
    'Le contenu d’un élément details peut être replié ou ouvert en activant son summary. Le navigateur gère cet état, sans nécessité d’écrire un script pour ce comportement de base.',
    'Le résumé reste visible dans les deux états.', joindre(
      r(35,98,148,33,Z,B,3),p('M45 107l7 7-7 7z',B,1.5,B),q(119,120,'Résumé',B,14),
      a(186,113,223,113,O),r(227,96,155,95,Z,M,3),p('M236 109h13l-6.5 7zM229 129h151m-124 18h104m-104 15h92m-92 14h77',M,1.55),
      q(302,120,'Résumé',M,14),q(110,188,'replié',S),q(301,82,'ouvert',M,14)), [221,89,166,107]),
  f('html-alt',html,'Texte de remplacement d’une image signifiante','alternative textuelle d’une image HTML|attribut alt informatif HTML',
    'Une image qui transmet une information reçoit une alternative textuelle qui transmet cette information dans son contexte, pas forcément une liste de tout ce qui est dessiné. Une image purement décorative peut porter alt vide.',
    'L’alternative conserve le sens utile.', joindre(
      cadre(39,82,143,102,B),p('M56 164v-59m0 59h105m-97-12 31-11 23 3 26-30',M,2.7),d(144,114,3.8,O),
      a(187,131,236,131,O),p('M241 95h147v67H241Zm26 67-14 14v-14',O,1.6,Z),
      q(314,120,'Les ventes',O,16),q(314,143,'augmentent.',O,16),q(109,199,'image signifiante',S)), [233,88,161,95]),
  f('http-etag',http,'Confirmer qu’une représentation est inchangée','requête conditionnelle avec ETag|validation conditionnelle HTTP avec ETag',
    'Un cache peut présenter son ETag via If-None-Match. Si la représentation choisie est toujours valide, le serveur répond 304 sans envoyer le corps de cette représentation. Le client garde alors sa copie.',
    'Valider la copie sans télécharger son corps à nouveau.', joindre(
      q(58,82,'Client',B),q(363,82,'Serveur',M),l(58,91,58,195,B),l(363,91,363,195,M),
      a(62,111,359,128,B),a(359,150,62,167,M),k(142,112,'If-None-Match: "v3"',B,14),
      q(213,150,'304, aucun corps',M,15),p('M74 153v39h68m-37-8 7 8-7 8',O,1.6),q(166,197,'copie réutilisée',O)), [51,140,319,58], [362,150,58,168,74,192,142,192]),
  f('http-plage-octets',http,'Demander une plage d’octets en HTTP','plage d’octets HTTP Range|réponse partielle HTTP deux cent six',
    'Un client peut demander un intervalle d’octets. Si le serveur le fournit, le statut 206 et Content-Range indiquent la portion transmise. L’exemple ne télécharge que la plage 40 à 79 sur 100 octets.',
    'De 40 à 79 inclus : 40 octets.', joindre(
      r(42,96,336,34,Z,B,2),r(176.4,96,134.4,34,'#204957',M,2),q(159,84,'40',O,13),q(321,84,'79',O,13),
      p('M176 132v20l36 14m99-34v20l-36 14',O,1.7),r(211,166,66,30,Z,M,4),q(244,186,'206',M,16),
      q(101,118,'autres octets',S),q(246,119,'portion choisie',M),p('M166 83h11v10m140-10h-6v10',O,1.2)), [165,87,151,112], [176.4,112,310.8,112,311,151,276,166]),
  f('http-negocie-encoding',http,'Négocier le codage HTTP du contenu','négociation Accept Encoding HTTP|choix du Content Encoding HTTP',
    'Le client peut annoncer des codages acceptés. Ici le serveur choisit gzip et l’indique avec Content-Encoding ; le type du contenu décompressé reste, par exemple, du texte.',
    'Le codage de transport ne devient pas le type du document.', joindre(
      l(49,84,49,190,B,1.6),l(366,84,366,190,M,1.6),a(55,105,361,105,B),k(74,96,'Accept-Encoding: gzip, br',B,15),
      p('M360 129h-58l-27 9h-91l-26-9H56',M,1.7),k(139,166,'Content-Encoding: gzip',M,14),
      q(123,193,'texte après décompression',S,12),d(275,137,4,O)), [51,120,315,53], [360,129,301,129,275,138,182,138,157,129,56,129]),
  f('sse-evenements',http,'Flux d’événements SSE vers le navigateur','flux Server Sent Events|événements EventSource du serveur',
    'Une connexion EventSource permet au serveur d’envoyer plusieurs événements successifs dans une réponse textuelle ouverte. Le flux SSE va du serveur au client ; il n’est pas un canal symétrique de messages dans les deux sens.',
    'Une réponse ouverte peut livrer plusieurs événements.', joindre(
      cadre(33,79,83,101,B),cadre(296,79,91,101,M),q(76,101,'Serveur',B,14),q(342,101,'Client',M,14),
      a(118,126,292,126,M),a(118,149,292,149,M),a(118,174,292,174,M),
      d(175,126,4,O),d(220,149,4,O),d(265,174,4,O),p('M124 115h163v69H124z',L,1.1),q(202,197,'un seul flux',M,14)), [116,110,180,79], [118,126,175,126,220,149,265,174,292,174]),
];
