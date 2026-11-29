import { atelier, a, d, g, k, ln, m, p, r, signe, croix, t, I, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('web', 'Tech', 'Développement Web', B);
const css = 'Mise en page CSS', dom = 'DOM et événements', html = 'HTML et accessibilité';

export default [
  f('couches-css', css, 'Couches de cascade CSS', 'couches de cascade CSS|cascade par couches CSS|CSS cascade layers',
    'Pour des déclarations normales du même auteur dans deux couches, leur ordre de priorité est décidé avant leur spécificité. Ici, la couche thème est déclarée après la couche base.',
    k(31, 82, '@layer base, theme;', B, 17) +
    p('M38 157h245l25 16H63z', O, 2, '#3c3746') + p('M59 109h245l25 16H84z', M, 2, '#205051') +
    k(45, 193, 'base : #titre → orange', O, 15) + k(62, 146, 'theme : h1 → vert', M, 15) +
    a(329, 123, 369, 123, M) + d(380, 123, 12, M) + m(341, 185, 'normales', S, 13),
    'À origine égale, la couche est examinée d’abord.',
    [g('couche thème|couches de cascade CSS', [54, 103, 342, 48], [311, 124, 376, 124])]),
  f('marges', css, 'Fusion de marges verticales', 'fusion de marges CSS|marges verticales fusionnées|CSS margin collapse',
    'Dans le flux normal, les marges verticales adjacentes de certains blocs fusionnent. Ici les deux marges sont positives : l’écart vaut le maximum, pas la somme.',
    r(56, 72, 249, 34, Z, B) + m(178, 94, 'Premier bloc', I, 16) +
    r(56, 157, 249, 34, Z, B) + m(178, 179, 'Second bloc', I, 16) +
    r(57, 107, 247, 49, '#25334a', 'none', 0) + r(58, 130, 246, 26, '#32434e', 'none', 0) +
    p('M48 107h-12v50h12', M) + p('M313 130h17v27h-17', O) +
    m(183, 126, 'marge de 24 px', M, 14) + m(181, 149, 'marge de 12 px', O, 14) +
    p('M347 107h11v50h-11', B) + m(377, 136, '24 px', B, 13),
    'Ici, max(24, 12) = 24 px.',
    [g('marges verticales fusionnées|le maximum', [31, 105, 369, 54])]),
  f('flex-wrap', css, 'Retour à la ligne avec Flexbox', 'flex wrap|retour à la ligne Flexbox|flexbox multiligne',
    'Avec flex-wrap et une largeur insuffisante, les éléments passent sur une autre ligne. L’ordre reste le même dans cet exemple.',
    p('M34 108V73h352v60H34v-15', B, 1.8) +
    r(45, 86, 99, 35, Z, M) + r(153, 86, 99, 35, Z, O) + r(261, 86, 99, 35, Z, P) +
    m(94, 110, 'A', M) + m(203, 110, 'B', O) + m(311, 110, 'C', P) +
    p('M34 194v-48h208v52h-37', B, 1.8) + r(45, 149, 84, 19, Z, M, 2) + r(137, 149, 84, 19, Z, O, 2) + r(45, 174, 84, 19, Z, P, 2) +
    m(87, 163, 'A', M, 13) + m(178, 163, 'B', O, 13) + m(87, 189, 'C', P, 13) +
    p('M360 131v41H255m8-5-8 5 8 5', P) + m(316, 193, 'ligne suivante', P, 14),
    'La largeur du conteneur impose le retour.',
    [g('passe sur une autre ligne|flex wrap', [37, 80, 350, 121], [359, 102, 359, 172, 255, 172])]),
  f('subgrid', css, 'Aligner une sous-grille CSS', 'sous grille CSS|subgrid CSS|grille imbriquée subgrid',
    'Une sous-grille reprend les pistes du parent sur l’axe choisi. Ici, deux cartes s’alignent sur les mêmes colonnes de largeur inégale.',
    r(33, 81, 353, 111, F, B, 3) + p('M117 68v129m147-129v129', B, 1.4) +
    r(41, 98, 69, 30, Z, O, 2) + r(124, 98, 133, 30, Z, M, 2) + r(271, 98, 107, 30, Z, P, 2) +
    r(41, 149, 69, 30, Z, O, 2) + r(124, 149, 133, 30, Z, M, 2) + r(271, 149, 107, 30, Z, P, 2) +
    m(75, 118, 'A', O, 14) + m(191, 118, 'Libellé A', M, 14) + m(323, 118, 'Valeur A', P, 14) +
    m(75, 169, 'B', O, 14) + m(191, 169, 'Libellé B', M, 14) + m(323, 169, 'Valeur B', P, 14) +
    d(117, 77, 4, B) + d(264, 77, 4, B),
    'Les frontières de colonnes viennent du parent.',
    [g('pistes du parent|sous grille CSS', [110, 68, 160, 130], [117, 75, 117, 195])]),
  f('conteneur-css', css, 'Requête de conteneur CSS', 'requête de conteneur CSS|CSS container query|container queries CSS',
    'Le même composant s’agence différemment suivant la largeur de son conteneur. Deux exemplaires peuvent donc avoir des dispositions différentes dans la même fenêtre.',
    r(20, 69, 380, 131, F, L) + ln(22, 91, 398, 91, L) + d(33, 81, 3, R) + d(44, 81, 3, O) + d(55, 81, 3, M) +
    r(36, 100, 96, 89, Z, O) + r(43, 107, 82, 32, '#2b495e', B, 3) + p('M49 134l19-16 19 10 18-13 15 17', B) +
    p('M52 150h59m-59 11h47m-47 11h33', O, 1.6) +
    r(155, 114, 229, 60, Z, M) + r(161, 121, 83, 46, '#2b495e', B, 3) + p('M167 158l19-18 19 12 18-17 15 21', B) +
    p('M257 130h104m-104 12h83m-83 12h64', M, 1.8) + m(265, 194, 'Deux conteneurs, une fenêtre', S, 14),
    'La condition porte sur le conteneur, pas l’écran.',
    [g('même fenêtre|requête de conteneur CSS', [22, 93, 375, 107])]),
  f('sticky', css, 'Position collante CSS', 'position collante CSS|position sticky CSS|élément sticky CSS',
    'Dans cet exemple, le bandeau atteint le haut de la zone qui défile, s’y accroche, puis est emporté lorsque le bas de son conteneur remonte.',
    p('M30 115h92m72 0h92m36 0h68', L, 1.5) +
    r(41, 124, 78, 70, F, L, 2) + r(174, 110, 91, 84, F, B, 2) + r(309, 77, 78, 43, F, L, 2) +
    r(41, 135, 78, 17, '#285453', M, 2) + r(174, 110, 91, 17, '#285453', M, 2) + r(309, 102, 78, 17, '#285453', M, 2) +
    p('M49 162h58m-58 12h34m100-34h69m-69 14h38m96-64h53', S, 1.3) +
    a(127, 150, 160, 135, O) + a(275, 136, 300, 119, O) +
    m(75, 87, 'Défile', B, 15) + m(215, 92, 'S’accroche', M, 16) + m(345, 156, 'Repart', B, 15),
    'Le bandeau reste borné par son conteneur.',
    [g('atteint le haut|position sticky CSS', [165, 84, 108, 112]), g('bas de son conteneur', [303, 71, 90, 90])]),
  f('propagation', dom, 'Propagation d’un événement DOM', 'propagation d’un événement DOM|capture et bouillonnement DOM|DOM event propagation',
    'Pour un événement qui se propage, la phase de capture descend vers la cible. La phase de remontée repart de la cible vers ses ancêtres.',
    r(32, 70, 356, 132, F, B, 8) + t(45, 92, 'Document', B, 15) +
    r(87, 104, 250, 84, Z, O, 7) + t(99, 125, 'Formulaire', O, 15) + r(146, 143, 133, 32, '#28595a', M) + m(213, 164, 'Bouton', I, 16) +
    p('M69 98v61h69m-8-6 8 6-8 6', M) + p('M284 159h77V92m-6 8 6-8 6 8', P) +
    m(248, 91, 'capture → cible → remontée', S, 13),
    'La cible est entourée de ses ancêtres.',
    [g('phase de capture|capture et bouillonnement DOM', [58, 94, 217, 90], [69, 100, 69, 158, 213, 158]),
      g('phase de remontée', [278, 81, 101, 88], [280, 159, 362, 159, 362, 92])]),
  f('slot', dom, 'Insertion dans un slot du Shadow DOM', 'slot du Shadow DOM|HTML slot avec shadow DOM|distribution des nœuds par slot',
    'Le slot réserve une place dans le rendu du composant. Le nœud fourni par le document y apparaît visuellement sans changer de parent dans l’arbre du document.',
    p('M33 77h132v91H33zM37 112h123', B, 1.8, F) + m(98, 101, 'Document', B, 15) + r(48, 124, 101, 29, Z, O) + m(98, 144, 'Titre fourni', O, 14) +
    r(228, 74, 163, 126, Z, M, 7) + m(310, 96, 'Composant', M, 15) +
    p('M245 112h130v55H245m0-55v14m0 29v12', M, 2) + r(256, 124, 108, 29, '#434050', O) + m(310, 144, 'Titre fourni', O, 14) +
    a(153, 140, 249, 140, O) + m(310, 187, 'Emplacement slot', M, 14),
    'Le rendu assemble les deux arbres.',
    [g('titre fourni|slot du Shadow DOM', [43, 119, 327, 42], [151, 141, 250, 141])]),
  f('abort', dom, 'Annuler une tâche avec AbortController', 'annulation avec AbortController|contrôleur AbortController|signal d’annulation AbortSignal',
    'Le contrôleur fait passer le signal à l’état annulé. Une opération qui écoute ce signal, comme cette lecture de réponse, s’interrompt ; les autres tâches continuent.',
    r(119, 67, 183, 32, Z, B) + k(128, 88, 'controller.abort()', B, 15) + a(210, 101, 210, 121, O) +
    ln(39, 128, 385, 128, L, 1.3) + ln(39, 175, 385, 175, L, 1.3) +
    a(41, 128, 199, 128, M) + croix(212, 128) + a(41, 175, 365, 175, P) +
    t(40, 150, 'Avec signal', M, 14) + t(233, 150, 'Interrompue', R, 14) + t(42, 197, 'Autre tâche', P, 14) + signe(379, 176, P),
    'Seules les opérations reliées au signal réagissent.',
    [g('signal d’annulation AbortSignal|annulation avec AbortController', [111, 64, 198, 87], [210, 98, 210, 124])]),
  f('srcset', html, 'Images candidates avec srcset', 'images candidates srcset|attribut srcset des images|images HTML avec srcset',
    'Le navigateur choisit un fichier parmi plusieurs tailles. Avec des descripteurs en largeur, sizes indique la largeur d’affichage attendue ; la densité de pixels compte aussi.',
    r(34, 88, 56, 41, Z, B) + r(108, 78, 84, 51, Z, B) + r(213, 68, 133, 61, Z, M) +
    p('M39 120l18-16 12 7 16-11m29 20 20-23 19 17 32-24m33 30 36-38 30 23 55-25', B, 2) +
    m(62, 145, '320w', S, 14) + m(150, 145, '640w', S, 14) + m(280, 145, '960w', M, 14) +
    a(312, 139, 356, 164, M) + r(312, 158, 59, 41, F, M, 6) +
    m(136, 192, 'Affichage 450 px × densité 2', O, 14) + signe(357, 177),
    'Le navigateur décide selon les besoins du rendu.',
    [g('densité de pixels|images candidates srcset', [207, 65, 171, 133], [315, 140, 357, 165])]),
  f('focus', html, 'Ordre du focus au clavier', 'ordre du focus au clavier|parcours du focus clavier|ordre de tabulation Web',
    'La touche Tab déplace le focus entre éléments interactifs. Dans cet exemple sans réordonnancement, le parcours suit l’ordre du document et le focus est visible.',
    r(27, 72, 365, 125, F, L, 8) +
    r(43, 87, 126, 41, Z, B, 5) + t(52, 111, 'Nom', B, 16) +
    r(181, 84, 177, 47, '#2b4c5d', M, 6) + r(185, 88, 169, 39, Z, M, 4) + t(197, 113, 'Courriel', I, 16) +
    r(243, 152, 114, 31, Z, O, 14) + m(300, 173, 'Valider', O, 15) +
    a(168, 105, 181, 105, M) + p('M215 132v35h26m-6-5 6 5-6 5', M) + k(49, 171, 'Tab  →', P, 18),
    'Un contour montre où l’on va agir.',
    [g('ordre du focus au clavier|focus est visible', [175, 79, 190, 59]), g('touche Tab|parcours du focus clavier', [172, 91, 190, 96], [163, 106, 214, 106, 214, 167, 242, 167])]),
  f('fieldset', html, 'Légende d’un groupe de champs HTML', 'légende fieldset HTML|groupe de champs fieldset|HTML fieldset et legend',
    'L’élément fieldset groupe des contrôles liés et legend nomme le groupe. Les étiquettes de chaque option conservent leur rôle.',
    p('M34 93h38m136 0h176v100H34V93', M, 2) + t(79, 100, 'Contact préféré', M, 17) +
    d(67, 129, 9, F, B) + d(67, 129, 4, B) + d(67, 167, 9, F, B) + t(88, 135, 'Courriel', I, 16) + t(88, 173, 'Téléphone', I, 16) +
    p('M169 127h40v40h-26m26-20h30', L, 1.4) + t(246, 151, 'Deux choix', O, 15) + k(221, 82, '<legend>', B, 14),
    'Le groupe et chaque option portent un nom.',
    [g('légende fieldset HTML|nomme le groupe', [30, 70, 355, 38]), g('chaque option', [52, 112, 167, 72])]),
];
