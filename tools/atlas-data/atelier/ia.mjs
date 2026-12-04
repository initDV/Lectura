import { atelier, a, d, e, g, k, ln, m, p, r, croix, t, I, M, O, B, R, S, Z, F, L, P } from './dessin.mjs';

const f = atelier('ia', 'Tech', 'Intelligence artificielle', M);
const evaluer = 'Évaluation et données', train = 'Apprentissage', infer = 'Prédiction et regroupement';

export default [
  f('partage', evaluer, 'Entraînement, validation et test', 'découpage entraînement validation test|partitionnement apprentissage validation test|train validation test split',
    'L’entraînement ajuste le modèle, la validation aide à choisir ses réglages, puis un test réservé estime les performances du choix final. Il ne sert pas à choisir ces réglages.',
    r(26, 76, 366, 33, F, B, 5) + r(28, 78, 207, 29, '#2b5959', M, 2) + r(240, 78, 74, 29, '#3e394d', O, 2) + r(319, 78, 71, 29, '#363a56', P, 2) +
    m(131, 99, 'Entraîner', M, 16) + m(276, 99, 'Valider', O, 14) + m(354, 99, 'Tester', P, 14) +
    p('M74 111v30h80m122-30v19h-93v17m7-7-7 7-7-7', O) +
    r(155, 149, 108, 39, Z, M) + m(210, 174, 'Choix final', M, 15) +
    p('M267 167h87v-56m-5 7 5-7 5 7', P) + p('M69 148h49v28H69zM74 155h40m-40 8h24', M, 1.4) + m(95, 195, 'Ajuster', M, 15),
    'Le test réservé intervient après les réglages.',
    [g('test réservé|découpage entraînement validation test', [264, 69, 130, 122], [261,168,354,168,354,111])]),
  f('fuite', evaluer, 'Fuite de données lors du prétraitement', 'fuite de données dans le prétraitement|fuite entraînement test|data leakage in preprocessing',
    'On apprend les paramètres de transformation sur l’entraînement seul, puis on applique cette même transformation aux autres données. Calculer la moyenne sur les deux ensembles communiquerait une information du test.',
    r(29, 77, 126, 39, Z, M) + m(91, 101, 'Entraînement', M, 15) + r(29, 153, 126, 38, Z, P) + m(91, 178, 'Test réservé', P, 15) +
    a(155, 95, 243, 95, M) + r(246, 74, 139, 45, F, M) + m(315, 103, 'Moyenne µ', M, 16) +
    p('M158 169h43v-33h54', R, 2) + croix(257, 134) + p('M320 120v38h-48m-15 4h-67l-26 10', B, 2) +
    m(302, 181, 'Appliquer µ', B, 16),
    'Calculer ici ; réutiliser sans recalculer là.',
    [g('sur l’entraînement seul|fuite de données dans le prétraitement', [23, 70, 366, 54], [152,95,315,95]), g('information du test', [153, 125, 137, 63])]),
  f('surapprentissage', train, 'Surapprentissage entre les observations', 'surapprentissage du modèle|surapprentissage des données|model overfitting',
    'Une courbe trop flexible peut passer par tous les points d’entraînement mais s’en écarter entre eux. La mesure sur des données réservées aide à repérer ce problème.',
    a(43,190,386,190,B) + a(43,190,43,66,B) +
    p('M49 155Q211 118 373 101', M, 2.3) +
    p('M56 181Q68 167 79 152C114 106 110 64 146 130S189 192 222 125 279 69 310 112 351 149 373 82', O, 2.4) +
    [[79,152],[146,130],[222,125],[310,112]].map(([x,y])=>d(x,y,5,I)).join('') +
    d(275,113,6,F,P) + p('M274 110v-15', P) + m(278,76,'Réservé',P,14) +
    t(50,84,'Courbe flexible',O,15) + t(271,173,'Tendance',M,14),
    'Bien mémoriser ne suffit pas à bien généraliser.',
    [g('surapprentissage du modèle|entre eux', [48,64,339,123], [147,129,191,172,222,125,260,84,309,112])]),
  f('precision-rappel', evaluer, 'Précision et rappel : deux dénominateurs', 'précision et rappel d’un classifieur|précision rappel classification|classifier precision and recall',
    'La précision compare les vrais positifs à tous les prédits positifs, le rappel à tous les positifs réels. Dans le dessin, le numérateur vaut trois dans les deux calculs.',
    e(141,136,95,57,'#234457',B) + e(258,136,95,57,'#2b4651',O) +
    p('M199 91Q270 137 200 182Q126 136 199 91z',M,2,'#285656') +
    m(104,80,'Prédits +',B,14) + m(289,80,'Réels +',O,14) +
    d(83,127,6,B) + d(118,149,6,B) + d(178,124,6,M) + d(213,125,6,M) + d(201,155,6,M) + d(290,137,6,O) +
    m(109,196,'Précision : 3/5',B,15) + m(299,196,'Rappel : 3/4',O,15),
    'Même intersection ; deux populations de référence.',
    [g('prédits positifs|précision et rappel d’un classifieur', [40,67,222,130]), g('positifs réels', [150,67,217,130])]),
  f('calibration', evaluer, 'Calibrer des probabilités prédites', 'calibration des probabilités prédites|calibrage de probabilités IA|probability calibration',
    'Dans un groupe de prédictions autour de 60 %, un modèle bien calibré devrait observer l’événement environ 60 % du temps. Le dessin montre trois événements sur cinq, un exemple trop petit pour établir la calibration.',
    a(46,185,192,185,B) + a(46,185,46,68,B) + ln(46,185,158,73,L,1.6) +
    p('M46 118h67v67', M, 1.6) + d(113,118,6,M) + m(114,202,'60 %',M,14) + t(58,99,'observé',S,14) +
    r(208,83,171,105,F,B,9) + m(294,106,'Prédites : 60 %',B,15) +
    [229,261,293,325,357].map((x,i)=>d(x,142,9,i<3?M:Z,i<3?M:L)).join('') + m(294,176,'Observé : 3 sur 5',M,15),
    'La fréquence observée se compare à la prévision.',
    [g('fréquence observée|calibration des probabilités prédites', [42,79,340,113], [226,143,293,143,295,166,116,166,116,118])]),
  f('derive', evaluer, 'Changer de population de données', 'dérive de distribution des données|dérive des données en production|input data drift',
    'La distribution des entrées peut changer après déploiement. Ici, les valeurs courantes sont plus grandes. Cela signale un changement à étudier, sans mesurer à lui seul la qualité des prédictions.',
    a(39,178,385,178,B) + a(39,178,39,83,B) +
    p('M43 176C84 174 87 91 132 91s48 85 109 85z', B, 2.2, '#254466') +
    p('M153 176C200 172 207 94 253 94s55 83 112 82z', M, 2.2, '#2c595d') +
    a(144,75,246,75,O) + m(102,199,'Référence',B,14) + m(296,199,'Aujourd’hui',M,14) +
    t(299,91,'Même axe',S,14),
    'Comparer des distributions sur la même échelle.',
    [g('dérive de distribution des données|plus grandes', [63,66,309,134], [142,76,246,76])]),
  f('gradient', train, 'Descente de gradient pas à pas', 'descente de gradient|mise à jour par gradient|gradient descent',
    'La dérivée locale indique le sens de hausse de la perte. On fait un pas dans le sens opposé. Dans ce dessin à un seul paramètre, des pas assez petits rapprochent du minimum.',
    a(46,185,382,185,B) + a(46,185,46,68,B) +
    p('M75 76Q217 272 359 76', M, 2.4) +
    d(91,96.9,5,O) + d(145,148.8,5,O) + d(180,167.3,5,O) + d(217,174,5,M) +
    a(94,86,142,136,O) + a(148,137,177,156,O) + a(183,156,214,163,O) +
    t(32,75,'Perte',B,13) + t(285,204,'Paramètre',B,14) + m(218,135,'minimum',M,15),
    'Chaque pas s’oppose à la pente locale.',
    [g('pas dans le sens opposé|descente de gradient', [81,79,154,107], [91,97,145,150,180,169,217,174])]),
  f('distillation', train, 'Distillation : des scores à imiter', 'distillation du modèle|distillation des connaissances en IA|knowledge distillation',
    'Un modèle enseignant fournit plusieurs scores pour le même exemple. Le modèle élève apprend à rapprocher ses scores de ces cibles souples, qui renseignent aussi sur les classes non gagnantes.',
    m(112,79,'Enseignant',B,16) + m(310,79,'Élève',M,16) + ln(38,161,180,161,L) + ln(236,161,380,161,L) +
    r(57,105,25,55,'#4172aa',B,1) + r(98,139,25,21,'#4172aa',B,1) + r(139,148,25,12,'#4172aa',B,1) +
    r(253,111,25,49,'#377e73',M,1) + r(294,134,25,26,'#377e73',M,1) + r(335,146,25,14,'#377e73',M,1) +
    p('M165 117q48-48 86-10m-12 0 12 0-1-11', O) +
    m(111,182,'Cibles souples',B,14) + m(307,183,'Scores à ajuster',M,14),
    'L’élève imite une distribution, pas juste la classe.',
    [g('cibles souples|distillation du modèle', [49,85,320,101], [165,116,205,92,250,105])]),
  f('knn', infer, 'Vote des trois plus proches voisins', 'vote des plus proches voisins|classifieur des k plus proches voisins|KNN classification',
    'Le classifieur choisit les k points les plus proches selon sa distance. Avec k = 3 et un vote non pondéré, deux voisins orange contre un bleu donnent la classe orange.',
    p('M40 178h280m-280 0V72', L, 1.5) + d(171,132,56,'none',P) +
    [[68,87],[135,153],[108,173],[275,97],[262,160]].map(([x,y])=>d(x,y,5,B)).join('') +
    [[201,117],[196,158],[288,174],[326,116]].map(([x,y])=>r(x-5,y-5,10,10,O,'none',1)).join('') +
    p('M171 132l-36 21m36-21 30-15m-30 15 25 26', S, 1.4) + d(171,132,7,F,M) +
    t(268,77,'k = 3',P,16) + m(271,197,'Vote : 2 contre 1',O,15),
    'Le voisinage dépend de la distance et de k.',
    [g('trois plus proches|vote des plus proches voisins', [109,70,120,121])]),
  f('dbscan', infer, 'Densité locale avec DBSCAN', 'regroupement DBSCAN|densité locale DBSCAN|DBSCAN density clustering',
    'Un point est cœur si son voisinage contient assez de points, lui compris. Les groupes s’étendent par les voisinages des points cœur ; ici, un point isolé reste en bruit.',
    d(104,119,31,'#234756',M) + d(140,134,31,'none',M) +
    [[91,113],[104,119],[109,138],[127,121],[140,134],[153,144],[146,155],[152,113]].map(([x,y])=>d(x,y,4.5,M)).join('') +
    d(286,154,31,'#343e5a',P) + [[263,144],[286,154],[290,128],[297,146],[301,168]].map(([x,y])=>d(x,y,4.5,P)).join('') +
    croix(350,86,O) + t(29,78,'Voisinage',M,14) + t(297,72,'Isolé',O,14) +
    m(130,198,'Rayon fixé',M,14) + m(286,198,'Minimum : 4 points',P,14),
    'Le bruit n’est pas forcé dans un groupe.',
    [g('point est cœur|densité locale DBSCAN', [70,84,103,100], [103,119,125,123,140,134]), g('point isolé', [294,61,71,44])]),
  f('temperature', infer, 'Température de tirage après les scores', 'température d’échantillonnage IA|température de génération|softmax temperature',
    'Pour des scores fixes et une température positive, augmenter la température réduit les écarts de probabilités. La réponse au score le plus élevé reste ici la plus probable, mais moins dominante.',
    r(31,79,112,32,Z,B) + m(88,100,'Mêmes scores',B,14) + a(144,96,179,96,B) + d(192,96,5,B) +
    p('M198 95h24v27h35m-59-27v79h59',B) +
    t(249,94,'T = 1',S,14) + r(260,109,103,24,'#327568',M,2) + r(363,109,26,24,'#956940',O,2) +
    t(249,154,'T = 2',S,14) + r(260,163,86,24,'#327568',M,2) + r(346,163,43,24,'#956940',O,2) +
    m(305,126,'80 %',I,13) + m(304,180,'67 %',I,13) + m(365,180,'33 %',I,12),
    'La température change le tirage, pas les scores.',
    [g('réduit les écarts|température d’échantillonnage IA', [247,103,145,90])]),
  f('permutation', evaluer, 'Importance par permutation d’une variable', 'importance par permutation|permutation d’une variable IA|permutation feature importance',
    'Sur des données réservées, on mélange les valeurs d’une colonne et on remesure le score. Une baisse révèle une dépendance prédictive dans ce contexte ; elle ne démontre pas une causalité.',
    r(30,79,144,105,F,L,3) + p('M105 79v104m-74-71h142m-142 35h142',L,1.2) +
    r(106,80,67,103,'#3a4b52',O,2) +
    k(43,102,'A',B,16) + k(43,136,'B',B,16) + k(43,172,'C',B,16) +
    m(139,102,'8',O,16) + m(139,136,'3',O,16) + m(139,172,'5',O,16) +
    p('M177 93q46 0 47 72m-6-7 6 7 5-8M177 164q48-1 47-59m-6 6 6-6 6 6',O) +
    m(315,107,'Score initial',B,15) + m(315,131,'0,82',B,19) + a(312,137,312,153,M) + m(315,180,'0,69',M,19) + t(254,199,'Après mélange',S,14),
    'Une baisse du score n’est pas une preuve de cause.',
    [g('mélange les valeurs|importance par permutation', [97,75,142,113], [176,91,209,104,222,164]), g('une baisse', [244,91,149,106])]),
];
