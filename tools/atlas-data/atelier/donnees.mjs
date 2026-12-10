import { atelier, a, d, fichier, g, k, ln, m, p, r, croix, t, I, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('sql', 'Tech', 'Bases de données', B);
const req = 'Requêtes et calculs SQL', stockage = 'Structures de stockage', tx = 'Transactions et concurrence';

export default [
  f('group-by', req, 'Regrouper des lignes en SQL', 'regroupement SQL group by|clause group by|agrégation par groupe SQL',
    'GROUP BY constitue des groupes suivant les clés indiquées. COUNT dans cet exemple donne une ligne de résultat par groupe, avec son effectif.',
    k(35, 78, 'GROUP BY salle', B, 16) +
    r(42, 91, 69, 90, Z, L, 2) + p('M44 121h65m-65 30h65', L, 1.4) + m(77, 111, 'A', M) + m(77, 141, 'B', O) + m(77, 172, 'A', M) +
    p('M111 105h77l56 20m-133 40h77l56-39', M) + p('M111 136h68l65 38', O) +
    r(249, 99, 139, 95, F, B, 3) + ln(316, 100, 316, 193, L, 1.3) + ln(250, 146, 386, 146, L, 1.3) +
    m(282, 129, 'A', M, 18) + m(350, 129, '2', M, 18) + m(282, 177, 'B', O, 18) + m(350, 177, '1', O, 18),
    'Trois lignes d’entrée, deux groupes en sortie.',
    [g('groupes suivant les clés|clause group by', [104, 89, 285, 105], [114, 105, 187, 105, 249, 125, 350, 125])]),
  f('null', req, 'Tester une valeur NULL en SQL', 'prédicat IS NULL en SQL|test null SQL|tester une valeur manquante en SQL',
    'NULL représente une information absente ou inconnue ici. La comparaison NULL = NULL donne UNKNOWN ; le prédicat IS NULL teste en revanche explicitement la présence de NULL.',
    r(157, 68, 106, 34, F, B) + m(210, 90, 'NULL', B, 17) +
    p('M209 103v15H106v19m103-19h102v19', B) + d(209, 118, 4, B) +
    r(28, 136, 155, 58, Z, O) + r(232, 136, 159, 58, Z, M) +
    k(43, 157, '= NULL', O, 16) + k(244, 157, 'IS NULL', M, 16) +
    m(105, 183, 'INCONNU', O, 16) + m(312, 183, 'VRAI', M, 16),
    'Tester NULL et comparer à NULL diffèrent.',
    [g('prédicat IS NULL en SQL|teste explicitement', [228, 132, 165, 66], [311, 139, 311, 181])]),
  f('fenetre', req, 'Somme de fenêtre, lignes conservées', 'fonction de fenêtre SQL|somme de fenêtre SQL|SQL window function',
    'SUM avec OVER et PARTITION BY calcule ici un total par groupe, mais laisse chaque ligne visible. À la différence du regroupement, le nombre de lignes ne baisse pas.',
    k(27, 78, 'SUM(prix) OVER (PARTITION BY salle)', B, 15) +
    p('M37 88h339v107H37zM37 118h339m-339 26h339m-339 26h339m-227-82v107m130-107v107', L, 1.5, F) +
    m(90, 110, 'Salle', S, 14) + m(212, 110, 'Prix', S, 14) + m(329, 110, 'Total', M, 14) +
    r(282, 120, 91, 48, '#215055', M, 3) +
    m(90, 136, 'A', M) + m(90, 162, 'A', M) + m(90, 188, 'B', O) +
    m(212, 136, '2', I) + m(212, 162, '3', I) + m(212, 188, '7', I) +
    m(329, 136, '5', M) + m(329, 162, '5', M) + m(329, 188, '7', O) + p('M389 121h8v46h-8', M),
    'Le total de la partition revient sur chaque ligne.',
    [g('somme de fenêtre SQL|chaque ligne visible', [279, 93, 119, 98])]),
  f('cte', req, 'Requête SQL récursive', 'CTE récursive SQL|WITH RECURSIVE SQL|expression de table récursive',
    'La partie initiale fournit une ligne de départ. La partie récursive transforme les lignes obtenues jusqu’à ce qu’elle ne fournisse plus de nouvelles lignes dans cet exemple.',
    t(35, 78, 'Départ', B, 14) + r(38, 89, 60, 38, Z, B) + m(67, 114, '1', B, 19) +
    p('M100 108h79l16 25-16 25H100z', M, 1.7) + m(142, 138, 'n < 3', M, 16) + a(194, 133, 226, 133, M) +
    r(230, 113, 91, 42, Z, M) + m(275, 140, 'n + 1', M, 18) +
    p('M275 111V82H148v22m-5-7 5 7 5-7', M) + m(212, 75, 'Itération', M, 15) +
    p('M146 161v20h180', O) + d(337, 181, 10, Z, O) + m(365, 185, 'Fin', O, 15),
    'L’exemple émet 1, puis 2, puis 3.',
    [g('partie récursive|CTE récursive SQL', [89, 68, 240, 98], [276, 112, 276, 82, 148, 82, 148, 107])]),
  f('explain', req, 'Lire un plan EXPLAIN', 'plan explain SQL|plan d’exécution estimé SQL|commande explain PostgreSQL',
    'EXPLAIN sans ANALYZE décrit le plan prévu. Les quantités indiquées sont des estimations, pas des durées ou des nombres mesurés.',
    r(153, 69, 122, 27, Z, M) + m(213, 88, 'Agrégat', M, 14) +
    a(214, 119, 214, 99, B) + r(127, 123, 174, 29, Z, B) + m(214, 143, 'Parcours + filtre', B, 15) +
    p('M213 177v-22m-5 8 5-8 5 8', O) + r(145, 178, 136, 23, F, O) + m(213, 194, 'Table source', O, 14) +
    t(26, 145, '12 estimées', B, 14) + t(303, 88, '1 estimée', M, 14) +
    ln(111, 139, 124, 139, B, 1.4) + ln(279, 83, 298, 83, M, 1.4),
    'Les résultats remontent du bas vers le haut.',
    [g('plan explain SQL|résultats remontent', [121, 67, 184, 136], [213, 196, 213, 144, 214, 84])]),
  f('unique', stockage, 'Contrainte d’unicité en SQL', 'contrainte d’unicité SQL|contrainte unique SQL|SQL unique constraint',
    'Une contrainte UNIQUE interdit de répéter une valeur non nulle de la colonne, ou la combinaison des colonnes déclarées. Dans cet exemple, un second numéro 17 est refusé.',
    p('M27 71h218v128H27zm0 35h218m-218 32h218m-218 31h218m-143-98v128', L, 1.6, F) +
    t(42, 95, 'Code', B, 15) + t(123, 95, 'Libellé', S, 15) +
    k(50, 129, '17', O, 17) + t(126, 128, 'Awa', I, 15) + k(50, 161, '22', M, 17) + t(126, 160, 'Issa', I, 15) +
    r(280, 144, 108, 37, Z, O) + k(299, 167, '17', O, 17) + croix(360, 163) +
    p('M279 163h-20v-42h-12', R) + t(274, 120, 'Déjà présent', R, 14),
    'Le second 17 ne devient pas une ligne.',
    [g('second numéro|contrainte d’unicité SQL', [41, 107, 348, 75], [302, 163, 259, 163, 259, 121, 65, 121])]),
  f('partition', stockage, 'Partitionner une table par plage', 'partitionnement de table par plage|partitionnement SQL par intervalle|SQL range partitioning',
    'Les lignes appartiennent à des partitions selon leur valeur de clé. Un filtre sur cette clé peut permettre de ne lire qu’une partie de la table.',
    r(129, 67, 163, 31, Z, B) + m(210, 87, 'Table commandes', B, 15) +
    p('M210 100v23H78v15m132-15h133v15m-133-15v15', B) +
    p('M32 152c0-18 91-18 91 0v25c0 20-91 20-91 0zM32 152c0 18 91 18 91 0', S, 1.7, Z) +
    p('M164 152c0-18 91-18 91 0v25c0 20-91 20-91 0zM164 152c0 18 91 18 91 0', M, 2.5, '#255457') +
    p('M297 152c0-18 91-18 91 0v25c0 20-91 20-91 0zM297 152c0 18 91 18 91 0', S, 1.7, Z) +
    m(77, 184, 'Janv.', S, 15) + m(209, 184, 'Fév.', M, 15) + m(343, 184, 'Mars', S, 15) + d(210, 122, 5, M),
    'Pour février, le moteur peut écarter les autres mois.',
    [g('filtre sur cette clé|partitionnement de table par plage', [161, 108, 98, 92], [210, 100, 210, 145, 210, 182])]),
  f('vue-materialisee', stockage, 'Résultat stocké dans une vue matérialisée', 'vue matérialisée SQL|vue matérialisée de PostgreSQL|SQL materialized view',
    'Une vue matérialisée conserve le résultat d’une requête. Les données de départ peuvent évoluer sans que ce résultat change avant un rafraîchissement.',
    m(68, 74, 'Source', B, 15) + r(26, 84, 89, 75, Z, B) + p('M31 109h79m-79 25h79', B, 1.5) +
    m(69, 102, '2', B, 15) + m(69, 128, '3', B, 15) + m(69, 153, '+ 4', O, 15) +
    a(115, 121, 177, 121, B) + r(181, 98, 91, 47, Z, M, 17) + m(226, 128, 'Somme', M, 16) + a(273, 122, 313, 122, M) +
    fichier(321, 90, M) + m(338, 125, '5', M, 17) + m(344, 160, 'Stocké', M, 14) +
    p('M70 162v22h273v-17m-5 8 5-8 5 8', O) + m(209, 178, 'Rafraîchir → 9', O, 15),
    'La lecture retourne la dernière valeur stockée.',
    [g('résultat stocké|vue matérialisée SQL', [313, 85, 79, 80]), g('rafraîchissement', [63, 158, 324, 30], [69, 162, 69, 184, 343, 184, 343, 164])]),
  f('savepoint', tx, 'Revenir à un point de sauvegarde SQL', 'point de sauvegarde SQL|commande SQL savepoint|retour à un savepoint SQL',
    'Un point de sauvegarde dans la transaction permet d’annuler les modifications qui le suivent, tout en gardant celles qui le précèdent. Il ne valide pas la transaction.',
    p('M33 111v-10h354v10', B) + m(209, 87, 'Même transaction', B, 16) +
    ln(38, 151, 384, 151, L) + d(81, 151, 10, M) + d(180, 151, 9, Z, O) + d(281, 151, 10, Z, R) + croix(281, 151) +
    m(81, 183, 'A gardée', M, 15) + t(143, 200, 'Repère', O, 14) + m(280, 183, 'B annulée', R, 15) +
    p('M343 139q-75-53-158-6m12-1-12 1 5-11', O),
    'On continue la transaction à partir du repère.',
    [g('point de sauvegarde SQL|annule ce qui suit', [170, 109, 186, 88], [343, 138, 289, 116, 235, 115, 182, 134])]),
  f('mvcc', tx, 'Versions visibles dans un instantané', 'instantané MVCC|contrôle multiversion SQL|visibilité MVCC',
    'Plusieurs versions de ligne peuvent coexister. Dans cet exemple, une lecture avec un instantané antérieur à la validation de la modification voit encore l’ancienne version.',
    p('M40 101h344m-302-9v103m79-90v90m111-90v90', L, 1.5) +
    t(27, 78, 'Temps', B, 14) + t(96, 92, 'Instantané', P, 14) + t(258, 92, 'Validation', O, 14) +
    p('M47 142h221', B, 3) + p('M274 142h110', M, 3) + d(161, 142, 6, P) + d(273, 142, 6, O) +
    k(94, 130, 'valeur 8', B, 16) + k(285, 130, 'valeur 9', M, 16) +
    p('M308 178H164v-31m-5 7 5-7 5 7', P) + m(277, 197, 'La lecture voit 8', P, 15),
    'La visibilité dépend de l’instantané choisi.',
    [g('instantané MVCC|ancienne version', [143, 104, 242, 97], [306, 177, 161, 177, 161, 145])]),
  f('wal', tx, 'Journalisation avant écriture (WAL)', 'journalisation avant écriture|journal WAL PostgreSQL|write ahead log',
    'Le journal de modifications est rendu durable avant les pages correspondantes. Après un arrêt brusque, le moteur peut rejouer ce qui a été journalisé pour retrouver un état cohérent.',
    m(52, 75, 'Temps', S, 14) + a(91, 72, 384, 72, B) +
    t(29, 110, 'Journal', O, 16) + r(121, 89, 86, 38, Z, O) + k(130, 113, 'sync ✓', O, 15) + ln(209, 109, 383, 109, O, 1.8) +
    t(28, 164, 'Pages', M, 16) + ln(118, 159, 261, 159, L, 1.6) + r(264, 139, 114, 41, Z, M) + m(321, 164, 'Écriture', M, 15) +
    p('M168 130v28h93m-8-5 8 5-8 5', O) + t(81, 196, 'D’abord le journal', S, 14),
    'Les pages peuvent être écrites plus tard.',
    [g('journalisation avant écriture|journal WAL PostgreSQL', [115, 85, 267, 100], [163, 126, 163, 159, 263, 159])]),
  f('serialisable', tx, 'Isolation sérialisable en SQL', 'isolation sérialisable SQL|niveau serializable SQL|SQL serializable isolation',
    'Le résultat des transactions validées doit être compatible avec un ordre séquentiel. Ici, deux transactions veulent prendre la dernière place ; l’une doit relire avant de réessayer.',
    r(145, 67, 129, 35, Z, B) + m(209, 90, '1 place libre', B, 16) +
    p('M150 101L76 129m194-28 73 28', B) + d(75, 144, 18, Z, M) + d(345, 144, 18, Z, O) +
    m(75, 150, 'A', M, 16) + m(345, 150, 'B', O, 16) +
    a(97, 151, 153, 175, M) + a(326, 153, 265, 175, O) + r(160, 162, 99, 32, F, M) + m(210, 183, 'Validée', M, 15) +
    croix(285, 174) + t(293, 197, 'Réessayer', O, 14),
    'Les deux validations ne peuvent pas coexister.',
    [g('isolation sérialisable SQL|dernière place', [58, 66, 307, 134])]),
];
