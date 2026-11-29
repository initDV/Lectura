import { atelier, a, d, g, k, m, p, r, signe, croix, t, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('prog', 'Tech', 'Programmation', P);
const ds = 'Structures de données', algo = 'Algorithmes et états', lang = 'Mécanismes de langage', qa = 'Conception et tests';

export default [
  f('hachage', ds, 'Gérer une collision de hachage', 'collision dans une table de hachage|chaînage en table de hachage|hash table chaining',
    'Deux clés peuvent être orientées vers la même case. Avec le chaînage, elles gardent chacune leur valeur. La recherche compare ensuite les clés, pas seulement le numéro de la case.',
    r(29, 91, 59, 33, Z, B) + m(59, 113, 'lune', B, 15) + r(29, 156, 59, 32, Z, O) + m(58, 177, 'soleil', O, 15) +
    p('M89 108h34l33 28m-67 36h35l32-36', S) + d(158, 136, 5, M) +
    p('M168 73h44v129h-44zM168 116h44m-44 43h44', L, 1.5, F) + r(169, 117, 42, 42, '#275555', M, 2) +
    m(190, 101, '0', S, 15) + m(190, 143, '1', M, 16) + m(190, 185, '2', S, 15) +
    a(211, 137, 236, 137, M) + r(240, 119, 62, 35, Z, B) + k(247, 141, 'lune', B, 14) +
    a(303, 137, 326, 137, M) + r(329, 119, 68, 35, Z, O) + k(339, 141, 'soleil', O, 13),
    'Une même case peut héberger plusieurs clés.',
    [g('même case|collision dans une table de hachage', [25, 84, 195, 113], [86, 109, 123, 109, 168, 136]), g('chaînage en table de hachage', [210, 111, 190, 52], [211, 137, 393, 137])]),
  f('file-circulaire', ds, 'File circulaire sur un tableau', 'file circulaire sur un tableau|tampon circulaire FIFO|ring buffer FIFO',
    'L’index d’écriture revient à zéro au bout du tableau. L’index de lecture indique le plus ancien élément encore présent. Ici, A et B ont été écrits avant C.',
    p('M38 122h344v50H38zm86 0v50m86-50v50m86-50v50', B, 1.8, F) +
    r(39, 123, 84, 48, Z, M, 2) + r(211, 123, 84, 48, Z, O, 2) + r(297, 123, 84, 48, Z, O, 2) +
    m(81, 153, 'C', M, 19) + m(167, 153, '—', S, 18) + m(253, 153, 'A', O, 19) + m(339, 153, 'B', O, 19) +
    p('M339 119Q339 75 210 75T81 116m-5-8 5 8 5-8', M) + m(209, 97, 'Retour à zéro', M, 14) +
    a(252, 196, 252, 175, O) + t(262, 197, 'lire A', O, 14) + a(165, 192, 165, 175, M) + t(80, 197, 'écrire ici', M, 14),
    'A sort avant B, puis C.',
    [g('revient à zéro|file circulaire sur un tableau', [63, 69, 289, 97], [339, 119, 300, 87, 210, 75, 122, 87, 82, 118])]),
  f('tas', ds, 'Ordre local d’un tas binaire min', 'tas binaire min|tas minimum binaire|binary min heap',
    'Dans un tas min, chaque parent a une valeur inférieure ou égale à ses enfants. Le minimum est à la racine, mais une traversée par niveau ne trie pas les valeurs.',
    p('M207 87L117 125m90-38 91 38m-181 0-62 52m62-52 61 52m120-52-40 52', L, 2.1) +
    d(207, 86, 19, '#265658', M) + d(117, 125, 17, Z, B) + d(298, 125, 17, Z, O) +
    d(55, 177, 17, Z, B) + d(178, 177, 17, Z, B) + d(258, 177, 17, Z, O) +
    m(207, 92, '2', M, 18) + m(117, 131, '7', B, 18) + m(298, 131, '4', O, 18) +
    m(55, 183, '9', B, 18) + m(178, 183, '8', B, 18) + m(258, 183, '6', O, 18) + t(323, 94, 'min = 2', M, 16),
    'Le parent est plus petit, pas forcément son frère.',
    [g('minimum est à la racine|tas binaire min', [184, 63, 213, 49]), g('chaque parent', [29, 104, 293, 93], [119, 126, 177, 176])]),
  f('dichotomie', algo, 'Recherche dichotomique dans une liste', 'recherche dichotomique|recherche binaire dans une liste triée|binary search triée',
    'On compare la cible au milieu d’une plage triée. Dans l’exemple, 14 est plus grand que 9 ; la plage restante se trouve entièrement à droite.',
    k(24, 80, 'Chercher 14', B, 17) + p('M29 98h362v44H29zM80 98v44m52-44v44m52-44v44m52-44v44m52-44v44m52-44v44', L, 1.5, F) +
    r(185, 99, 50, 42, '#3c3d4e', O, 2) + r(237, 99, 153, 42, '#24504f', M, 2) +
    m(55, 126, '2', S, 17) + m(106, 126, '5', S, 17) + m(158, 126, '7', S, 17) + m(209, 126, '9', O, 17) +
    m(263, 126, '12', M, 17) + m(314, 126, '14', M, 17) + m(367, 126, '19', M, 17) +
    p('M239 153v14h146v-14', M) + a(210, 146, 250, 183, O) + t(258, 190, 'Plage restante', M, 15),
    'Chaque comparaison élimine une partie triée.',
    [g('compare au milieu|recherche dichotomique', [181, 94, 212, 92], [211, 140, 233, 164, 314, 166])]),
  f('parcours-graphe', algo, 'Parcours en largeur ou en profondeur', 'largeur ou profondeur d’un graphe|parcours de graphe BFS et DFS|parcours en largeur et en profondeur',
    'Avec les voisins visités de gauche à droite, la largeur visite d’abord les nœuds de même distance, la profondeur suit une branche avant de revenir.',
    p('M140 83L78 127m62-44 58 44m-120 0 0 54m120-54 0 54', L, 2.1) +
    d(140, 83, 14, Z, P) + d(78, 127, 14, Z, B) + d(198, 127, 14, Z, B) + d(78, 181, 14, Z, O) + d(198, 181, 14, Z, O) +
    m(140, 88, 'A', P, 14) + m(78, 132, 'B', B, 14) + m(198, 132, 'C', B, 14) + m(78, 186, 'D', O, 14) + m(198, 186, 'E', O, 14) +
    p('M42 124h13m-13 57h13m-8-57v57', B, 1.5) + p('M54 127v56m-5-8 5 8 5-8', M) +
    t(232, 101, 'Largeur', B, 15) + k(232, 124, 'A B C D E', B, 15) +
    t(232, 158, 'Profondeur', M, 15) + k(232, 182, 'A B D C E', M, 15),
    'Même arbre de départ, ordres différents.',
    [g('même distance|parcours de graphe BFS et DFS', [41, 110, 349, 33], [77, 125, 198, 125]), g('suit une branche', [43, 106, 171, 90], [136, 86, 78, 128, 78, 178])]),
  f('topologie', algo, 'Ordonner des dépendances sans cycle', 'tri topologique|ordre topologique d’un graphe|topological sort',
    'Une arête A vers B impose que A précède B. Plusieurs ordres sont possibles : les deux préparations de cet exemple peuvent être inversées, mais l’assemblage reste dernier.',
    d(78, 109, 15, Z, B) + m(78, 114, 'A', B, 15) + d(210, 87, 15, Z, O) + m(210, 92, 'B', O, 15) +
    d(210, 134, 15, Z, O) + m(210, 139, 'C', O, 15) + d(342, 109, 15, Z, M) + m(342, 114, 'D', M, 15) +
    a(94, 104, 193, 90, B) + a(93, 113, 193, 133, B) + a(227, 90, 326, 105, O) + a(227, 131, 327, 113, O) +
    p('M36 156h348m-348 40h348', L, 1.3) + k(50, 182, 'A B C D', M, 17) + m(210, 182, 'ou', S, 15) + k(272, 182, 'A C B D', M, 17),
    'Respecter tous les précédents, pas un ordre unique.',
    [g('tri topologique|assemblage reste dernier', [61, 66, 296, 83], [80, 110, 211, 88, 342, 109])]),
  f('automate', algo, 'Automate à états finis', 'automate à états finis|machine à états finis|finite state machine',
    'Un événement autorisé provoque une transition depuis l’état courant. Dans cette minuterie simplifiée, démarrer lance le compte, puis terminer ramène au repos.',
    eEtat(94, 139, 'Repos', B) + eEtat(325, 139, 'Compte', M) +
    p('M133 123q75-79 153 0m-14-2 14 2-4-13', M, 2) + m(210, 86, 'Démarrer', M, 15) +
    p('M286 153q-79 77-154 0m3 13-3-13 13 3', O, 2) + m(210, 191, 'Terminer', O, 15) +
    a(23, 139, 46, 139, B) + d(367, 139, 3, M),
    'Un même état se visite plusieurs fois.',
    [g('automate à états finis|événement autorisé', [120, 72, 179, 61], [133, 122, 176, 92, 210, 84, 249, 94, 285, 122])]),
  f('fermeture', lang, 'Fermeture lexicale : une valeur capturée', 'fermeture lexicale|fermeture de fonction lexicale|lexical closure',
    'Une fonction créée dans un environnement garde accès à certaines liaisons de cet environnement. L’additionneur de cinq utilise encore n après la fin de sa création.',
    r(24, 68, 173, 119, F, B) + k(33, 89, 'créer(n = 5)', B, 16) +
    r(38, 105, 145, 33, Z, M) + k(49, 127, 'x → x + n', M, 17) + p('M66 139v22h71', B) + k(143, 168, '5', O, 17) +
    a(200, 123, 254, 123, M) + r(261, 102, 128, 43, Z, M) + k(268, 129, 'ajouter5(2)', M, 15) +
    p('M325 146v26h-51m6-5-6 5 6 5', O) + m(257, 179, '7', O, 20),
    'Le code et la liaison capturée restent associés.',
    [g('liaison capturée|fermeture lexicale', [32, 97, 360, 91], [149, 159, 149, 121, 258, 121])]),
  f('yield', lang, 'Générateur Python et suspension', 'générateur Python yield|suspension avec yield|fonction génératrice Python',
    'Yield livre une valeur et suspend la fonction en gardant son état. L’appel suivant à next reprend après le yield au lieu de recommencer.',
    r(23, 69, 151, 130, Z, L) + k(36, 96, 'yield 10', M, 16) + k(36, 134, 'yield 20', B, 16) + k(36, 174, 'return', S, 16) +
    d(154, 90, 6, M) + d(154, 129, 6, B) + d(154, 169, 6, O) +
    p('M165 90h95v21h-63v18h63v21h-63v18h60', M, 2) +
    k(275, 95, 'next → 10', M) + k(275, 134, 'next → 20', B) + t(275, 175, 'Itération finie', O, 14),
    'Le prochain appel reprend au point de suspension.',
    [g('prochain appel|suspension avec yield', [138, 78, 252, 105], [167, 90, 261, 90, 261, 111, 197, 111, 197, 129, 262, 129])]),
  f('decorateur', lang, 'Décorateur autour d’un appel Python', 'décorateur de fonction Python|décorateur autour d’un appel|Python function decorator',
    'Un décorateur reçoit la fonction définie et lie son résultat au nom de la fonction. Ici, il retourne un appel enveloppant qui mesure la durée puis rend le résultat initial.',
    r(96, 80, 228, 101, F, P, 14) + r(153, 106, 115, 48, Z, B) + m(210, 136, 'calculer()', B, 17) +
    a(26, 131, 89, 131, M) + a(326, 131, 391, 131, M) +
    p('M107 128h36m-7-5 7 5-7 5m140 0h35m-7-5 7 5-7 5', P) +
    m(210, 100, 'Lancer le chrono', P, 14) + m(210, 172, 'Noter la durée', P, 14) +
    t(26, 159, 'appel', M, 14) + t(334, 155, 'résultat', M, 14) + k(153, 200, '@chronometre', O, 14),
    'On enveloppe l’appel sans recopier son corps.',
    [g('appel enveloppant|décorateur de fonction Python', [24, 75, 372, 114], [27, 131, 111, 131, 154, 131, 271, 131, 391, 131])]),
  f('test-propriete', qa, 'Tester une propriété sur plusieurs entrées', 'test par propriétés|test fondé sur les propriétés|property based testing',
    'Le test échantillonne des entrées pour vérifier une relation. Ici, l’aller-retour devrait restituer la valeur, mais l’exemple C échoue et fournit un contre-exemple.',
    t(30, 77, 'Entrées', B, 14) + t(257, 77, 'Restituées', M, 14) +
    d(62, 105, 12, Z, B) + d(62, 142, 12, Z, B) + d(62, 179, 12, Z, B) + m(62, 110, 'A', B, 14) + m(62, 147, 'B', B, 14) + m(62, 184, 'C', B, 14) +
    p('M76 106h246m-246 37h246m-246 36h246', B, 1.4) +
    r(144, 86, 101, 111, Z, O, 5) + m(194, 130, 'Aller', O, 15) + m(194, 153, '+ retour', O, 15) +
    m(331, 110, 'A', M, 15) + m(331, 147, 'B', M, 15) + m(331, 184, '?', R, 16) + signe(370, 105) + signe(370, 142) + croix(370, 180),
    'Un exemple qui échoue suffit à réfuter la propriété.',
    [g('contre exemple|test par propriétés', [25, 157, 371, 42], [73, 179, 322, 179, 370, 179])]),
  f('injection', qa, 'Passer la dépendance au composant', 'injection de dépendances en programmation|passer une dépendance au constructeur|dependency injection',
    'Le composant reçoit le service par son interface au lieu de créer lui-même une implémentation. Le code de test peut lui fournir une horloge fixe.',
    r(31, 77, 138, 33, Z, B) + m(100, 99, 'Horloge réelle', B, 15) + r(31, 153, 138, 33, Z, O) + m(100, 175, 'Horloge fixe', O, 15) +
    p('M171 93h20v39h30m-50 38h20v-38', B) + d(192, 132, 4, O) +
    p('M276 75h111v114H277v-39h-48v-36h47z', M, 2, Z) + m(331, 105, 'Composant', M, 16) + m(330, 169, 'Lit l’heure', S, 14) +
    k(232, 137, 'clock', M, 14) + a(212, 132, 229, 132, O),
    'Le service est fourni de l’extérieur.',
    [g('horloge fixe|passer une dépendance au constructeur', [26, 109, 259, 90], [170, 169, 191, 169, 191, 132, 232, 132])]),
];

function eEtat(x, y, texte, couleur) {
  return `<ellipse cx="${x}" cy="${y}" rx="44" ry="25" fill="${Z}" stroke="${couleur}" stroke-width="2"/>` + m(x, y+6, texte, couleur, 17);
}
