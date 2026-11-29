import { composer, joindre, mot as q, cellule as c } from './composer.mjs';
import { a, d, e, ln, p, r, pts, n, croix, M, O, B, R, P, L, Z, S } from '../dessin.mjs';
const f=composer('ia','Tech','Intelligence artificielle',P);
const data='Évaluation et données', learn='Apprentissage', infer='Prédiction et regroupement', net='Réseaux et calcul';
const l=(x,y,X,Y,col=L,w=1.5)=>ln(x,y,X,Y,col,w);
const mat=(x,y,vals,col=M,w=28)=>joindre(vals.map((row,i)=>row.map((v,j)=>c(x+j*w,y+i*w,w-2,w-2,`${v}`,Array.isArray(col)?col[i]?.[j]??S:col,13))));
const profile=(x,y,val,col)=>joindre(d(x,y,9,Z,col),p(`M${x-10} ${y+20}q10-16 20 0v8h-20z`,col,1.6,Z),q(x,y+5,val,col,12));
const plots=(lines,labels)=>joindre(p('M49 73v109h198',L,1.6),lines.map(([line,c])=>pts(line,c,2.5)),labels);
export default [
  f('validation-croisee',data,'Alterner le pli de validation','validation croisée à plusieurs plis|rotation des plis dans la validation croisée',
    'À chaque tour, un pli différent sert à valider tandis que les autres servent à réentraîner. Les scores des tours peuvent être agrégés. Un éventuel test final distinct ne doit pas participer au choix ainsi réalisé.',
    'Chaque pli sert une fois de validation dans cet exemple.', joindre(
      [0,1,2,3].map(i=>joindre(q(76,88+i*32,`tour ${i+1}`,B),[0,1,2,3].map(j=>r(117+j*61,71+i*32,55,24,j===i?'#303b5c':Z,j===i?P:L,3)))),
      p('M143 81l61 32 61 32 61 32',P,2),d(326,177,4,O),q(342,198,'pli réservé',P)), [111,67,250,127], [143,83,204,115,265,147,326,179]),
  f('separation-groupes',data,'Garder les observations d’un même groupe ensemble','séparation entraînement test par groupes|partage de données par groupes de personnes',
    'Si plusieurs observations proviennent de la même personne, un partage aléatoire ligne par ligne peut placer cette personne des deux côtés. Grouper par personne permet ici d’évaluer sur de nouvelles personnes.',
    'Le groupe, et non chaque ligne, est l’unité du partage.', joindre(
      p('M36 106h129v70H36zm220-17h126v88H256z',B,1.6,Z),[63,104,145].map(x=>profile(x,126,'A',B)),
      profile(296,121,'B',M),profile(343,121,'B',M),p('M210 72v125',O,2),q(101,94,'entraînement',B,15),q(321,77,'test',M,15),q(211,198,'aucun groupe partagé',O)),
    [167,68,86,118]),
  f('validation-chronologique',data,'Valider sur une période plus récente','séparation temporelle pour la validation|validation chronologique de séries temporelles',
    'Pour prévoir le futur, apprendre sur des observations postérieures à la période de validation fausserait l’essai. Ici deux fenêtres successives entraînent sur le passé puis évaluent sur la période immédiatement suivante.',
    'Aucune fenêtre d’entraînement ne regarde sa validation future.', joindre(
      a(46,190,381,190,L),r(49,81,129,28,Z,B,3),r(179,81,58,28,Z,O,3),r(49,134,188,28,Z,B,3),r(238,134,62,28,Z,O,3),
      q(109,100,'passé',B),q(209,100,'suite',O),q(141,152,'passé étendu',B,14),q(270,152,'suite',O),
      p('M178 112v17m59-17v17m0 37v17m63-17v17',L,1.5),q(349,154,'futur',S)),
    [170,75,138,94], [178,94,208,94,236,94,236,149,298,149]),
  f('division-stratifiee',data,'Préserver les proportions de classes dans un partage','partage stratifié des classes|échantillonnage stratifié pour la classification',
    'Un partage stratifié conserve au mieux les proportions par classe. Ici douze bleus et six violets sont séparés en deux lots qui gardent chacun le rapport de deux à un. Cela ne rend pas les classes équilibrées entre elles.',
    'Répartir sans changer le rapport de départ dans cet exemple.', (()=>{
      const pts=(x,y,N,C)=>Array.from({length:N},(_,i)=>d(x+15*(i%6),y+16*Math.floor(i/6),5,C));
      return joindre(pts(42,104,12,B),pts(42,147,6,P),p('M136 128h66V93h36m-36 35v43h33',L,1.8),r(240,69,149,57,Z,M,4),r(240,143,132,45,Z,M,4),
        pts(253,84,8,B),pts(253,115,4,P),pts(253,156,4,B),pts(253,176,2,P),q(354,161,'2:1',O,14),q(364,102,'2:1',O,14));
    })(), [134,70,258,124]),
  f('one-hot-categories',data,'Une colonne indicatrice par catégorie','codage one hot de catégories|encodage indicateur de variables catégorielles',
    'Dans un codage one-hot, la catégorie choisit une colonne où placer un, toutes les autres étant nulles. On n’introduit pas un ordre numérique entre les couleurs.',
    'Trois catégories ne forment pas une échelle de 1 à 3.', joindre(
      [O,M,P].map((c,i)=>d(62,105+i*32,7,c)),p('M73 135h80l54 0m-134-30h78m-78 62h78',L,1.55),
      mat(212,89,[[1,0,0],[0,1,0],[0,0,1]],[[O],[S,M],[S,S,P]],34),
      ['ocre','vert','violet'].map((s,i)=>q(228+i*34,80,s,[O,M,P][i],11)),a(158,137,203,137,M),q(263,199,'une seule case à 1',M)), [202,68,121,134]),
  f('standardisation-apprentissage',data,'Centrer et mettre à l’échelle avec les statistiques apprises','standardisation à partir des données d’entraînement|centrage réduction sur la base d’entraînement',
    'On estime la moyenne et l’écart type sur les données d’entraînement, puis on réutilise ces deux valeurs fixes. Dans l’exemple, moyenne 10 et écart type 2 envoient 8, 10 et 12 sur −1, 0 et 1.',
    'Les futurs exemples utilisent les mêmes paramètres.', joindre(
      p('M168 93h213m-191 76h170',L,1.4),q(99,97,'mesure',B,15),q(99,173,'standardisée',M,15),
      p('M208 100l21 56m45-56v56m64-56-20 56',O,1.7),[208,274,338].map((x,i)=>joindre(d(x,93,4.5,B),q(x,80,['8','10','12'][i],B,15))),
      [229,274,318].map((x,i)=>joindre(d(x,169,4.5,M),q(x,194,['−1','0','1'][i],M,15))),q(131,137,'(x − 10)/2',O,17)), [194,85,154,96]),
  f('courbe-roc',data,'Déplacer le seuil et lire la courbe ROC','courbe ROC par seuil|taux vrais positifs et faux positifs sur ROC',
    'Pour chaque seuil, on rapporte les vrais positifs aux positifs réels et les faux positifs aux négatifs réels. Abaisser le seuil peut augmenter chacun de ces deux taux ; la courbe trace leur relation.',
    'La diagonale est un repère sans discrimination en moyenne.', plots([[[[49,182],[235,74]],L], [[[49,182],[49,143],[95,143],[95,103],[142,103],[142,74],[235,74]],M]],
      joindre(d(95,103,4,O),q(122,197,'faux positifs →',S),q(282,93,'vrais positifs',B),q(320,123,'seuils successifs',M,14))),
    [43,68,201,121], [49,182,49,143,95,143,95,103,142,103,142,74,235,74]),
  f('courbe-pr',data,'Relever précision et rappel à des seuils différents','courbe précision rappel avec seuils|trade off précision rappel d’un classifieur',
    'Sur un ensemble où les positifs sont rares, on peut regarder la précision aux différents rappels obtenus en changeant de seuil. L’abscisse est ici le rappel, pas le taux de faux positifs de la courbe ROC.',
    'Le niveau de référence dépend de la fréquence des positifs.', plots([[[[51,170],[232,170]],L], [[[50,80],[101,80],[113,108],[166,108],[183,145],[230,163]],M]],
      joindre(d(113,108,4,O),d(183,145,4,O),q(119,198,'rappel →',S,14),q(302,92,'précision',B,15),q(307,170,'référence basse',O))), [43,68,201,121],
    [51,80,101,80,113,108,166,108,183,145,230,163]),
  f('mcc-equilibre',data,'Mesurer la concordance via les quatre cases','coefficient de corrélation de Matthews|score MCC de classification',
    'Pour une classification binaire dont les quatre marges sont non nulles, MCC utilise les quatre cases de la matrice de confusion. Ici TP=3, TN=5, FP=1, FN=1 donnent 14/24, soit environ 0,58.',
    'Les erreurs des deux classes interviennent.', joindre(
      mat(83,99,[[3,1],[1,5]],[[M,R],[R,M]],44),q(103,84,'prédit +',M,11),q(152,81,'prédit −',B,11),q(53,125,'réel +',M,12),q(53,170,'réel −',B,12),
      p('M84 97l88 90m-88 0 88-90',L,1.25),q(294,109,'3×5 − 1×1',M,17),l(232,123,358,123),q(294,145,'√(4×4×6×6)',S,15),q(294,186,'≈ 0,58',O,17)),
    [78,93,102,97]),
  f('importance-reponderation',learn,'Donner un poids plus grand à une classe rare','pondération des classes pendant l’apprentissage|poids d’erreur d’une classe minoritaire',
    'Les mêmes exemples peuvent contribuer différemment à la perte. Si une erreur de la classe rare a poids 3 et les autres poids 1, elle pèse trois fois autant à perte individuelle égale. On ne crée pas ainsi de nouvelles observations.',
    'Poids dans la perte, pas duplication du jeu de données.', joindre(
      [43,80,117,233].map((x,i)=>d(x,92,7,i===3?O:B)),p('M42 111v36h103m88-34v36h87',L,1.6),
      r(145,133,51,28,Z,B,2),r(271,133,91,28,Z,O,2),q(169,152,'×1',B,16),q(317,152,'×3',O,16),
      q(119,191,'perte ordinaire',S),q(304,190,'perte rare pondérée',O,14)), [217,78,157,91], [233,93,233,149,270,149,317,149]),
  f('erreurs-carrees-absolues',learn,'Carrés d’erreurs et valeurs absolues','comparaison perte absolue et quadratique|MAE et MSE sur les mêmes erreurs',
    'Avec des erreurs 1 et 3, les contributions absolues sont 1 et 3, tandis que les carrés sont 1 et 9. La perte quadratique accroît donc plus fortement le poids d’une grande erreur.',
    'Comparer ici les contributions avant leur moyenne.', joindre(
      l(41,176,376,176),[[71,1,B],[118,3,B],[251,1,O],[298,9,O]].map(([x,v,c])=>joindre(r(x,176-v*10,32,v*10,Z,c,1),q(x+16,168-v*10,`${v}`,c,15))),
      q(122,196,'valeurs absolues',B,14),q(288,196,'carrés',O,14),p('M202 81v100',L,1.35)), [238,79,105,104]),
  f('regularisation-l1-l2',learn,'Deux formes de contrainte sur les coefficients','régularisation L1 et L2|boules de contrainte L1 et L2',
    'La contrainte L1 sur deux coefficients donne un losange, tandis qu’une contrainte L2 correspond à un disque. Avec L1, un optimum sur un coin peut mettre exactement un coefficient à zéro.',
    'Le losange a des coins sur les axes.', joindre(
      p('M43 131h158m-79-63v126m104-63h157m-79-63v126',L,1.5),p('M122 76l55 55-55 55-55-55z',O,2,Z),
      e(304,131,55,55,'none',M),d(177,131,4,O),p('M167 91q59 13 19 79',B,1.65),q(75,198,'L1',O,14),q(357,198,'L2',M,14)),
    [62,70,127,122]),
  f('arret-anticipe',learn,'Arrêter l’entraînement au bon niveau de validation','arrêt anticipé par perte de validation|early stopping sur validation',
    'Sur ces courbes illustratives, la perte sur l’entraînement continue de baisser mais celle de validation remonte. On choisit le point de contrôle près du meilleur résultat de validation, sans utiliser le test pour choisir.',
    'Conserver le meilleur état selon la validation.', plots([
      [[[49,85],[70,114],[101,133],[143,149],[187,161],[237,168]],B],[[[49,86],[72,110],[107,125],[145,130],[183,116],[235,97]],M]],
      joindre(p('M145 91v89',O,1.65),d(145,130,4,O),q(311,102,'validation',M,16),q(311,150,'entraînement',B,14),q(314,191,'état retenu',O))),
    [132,83,32,104], [145,168,145,131,145,98]),
  f('scission-arbre-gini',learn,'Réduire le mélange de classes par une scission','scission d’un arbre avec impureté de Gini|impureté Gini d’un nœud de classification',
    'Un nœud qui contient trois éléments de chaque classe a une impureté de Gini de 0,5. Dans le cas illustré, une coupure sépare complètement les classes : les deux impuretés enfants valent zéro.',
    'Une coupure se juge sur les deux groupes obtenus.', joindre(
      r(102,71,216,37,Z,B,4),[117,147,177,240,270,300].map((x,i)=>d(x,90,5,i<3?M:P)),p('M209 110v18H104v27m105-27h103v27',L,1.6),
      r(49,156,111,39,Z,M,3),r(258,156,111,39,Z,P,3),[74,105,135,283,313,344].map((x,i)=>d(x,175,5,i<3?M:P)),
      q(51,94,'Gini 0,5',B,13),q(209,149,'coupure',O)), [96,68,229,128], [209,91,209,128,105,128,105,175]),
  f('bagging-arbres',learn,'Agréger des arbres entraînés sur des rééchantillonnages','agrégation bagging de modèles|arbres sur échantillons bootstrap',
    'Le bagging entraîne plusieurs modèles sur des tirages avec remise du jeu d’entraînement. Agréger leur vote ou leur moyenne réduit leur dépendance à une seule réalisation. Une forêt aléatoire ajoute aussi une sélection aléatoire de variables aux scissions.',
    'Le rééchantillonnage précède l’entraînement des arbres.', joindre(
      [59,81,103,125].map(x=>d(x,123,4,B)),p('M128 123h47v-29h44m-44 29h44m-44 0v46h44',L,1.65),
      [89,130,172].map((y,i)=>p(`M219 ${y}l18-16 17 16m-17-16v23m17-7 33 ${i===0?43:i===2?-40:1}`,i===1?O:M,1.8)),
      d(294,132,5,M),a(301,132,328,132,M),q(357,130,'vote',M,16),q(164,198,'tirages avec remise',S)), [126,69,206,113]),
  f('kmeans-centres',infer,'Alterner affectation et déplacement des centres','recalcul des centres dans K means|regroupement par K moyennes',
    'Chaque point est affecté au centre le plus proche puis le centre devient la moyenne de son groupe. Le dessin montre deux groupes après affectation et le déplacement de leurs centres. Le nombre de groupes est fixé ici à deux.',
    'Les centres changent ; les observations ne bougent pas.', (()=>{
      const xs=[[[76,97],[90,127],[133,83],[135,141]],[[270,105],[324,98],[285,157],[322,173]]];
      return joindre(...xs.map((s,i)=>{
        const [X,Y]=[0,1].map(j=>n(s.reduce((v,t)=>v+t[j],0)/s.length)),cx=i===0?155:250,cy=i===0?151:143;
        return joindre(s.map(u=>d(...u,5,i?B:M)),e(X,Y,58,52,'none',L),a(cx,cy,X,Y,O),croix(X,Y,O),d(cx,cy,4,Z,O));
      }),q(217,198,'croix : moyennes mises à jour',O));
    })(), [87,93,240,86], [155,151,108.5,112,250,143,300.25,133.25]),
  f('pca-projection',infer,'Projeter le nuage selon la direction de plus grande variance','projection sur la première composante principale|axe de variance maximale en ACP',
    'L’ACP trouve un axe qui maximise la variance des projections dans des données centrées. Dans cet exemple allongé, l’axe oblique préserve davantage d’étalement que son axe orthogonal.',
    'La projection réduit la dimension, pas le nombre de points.', (()=>{
      const ptsD=[[46,167],[69,141],[112,156],[140,118],[159,98],[201,104],[232,79]];
      return joindre(p('M46 185L246 70M93 72l70 119',B,1.55),ptsD.map(([x,y])=>d(x,y,4.5,M)),p('M113 156l-4-8m50-50 9 15m32-9-4-6',O,1.8),
        q(338,114,'axe retenu',B,15),q(338,154,'variance forte',M,14));
    })(), [36,63,221,130], [47,184,113,147,183,107,245,72]),
  f('convolution-filtre',net,'Suivre un noyau de convolution sur un voisinage','convolution discrète avec noyau local|application d’un filtre local de convolution',
    'Dans ce voisinage, un noyau vertical antisymétrique compare le bord droit au bord gauche. Le produit terme à terme suivi d’une somme donne 6 selon la convention de corrélation généralement utilisée par les couches dites de convolution.',
    'Même noyau déplacé, voisinage différent.', joindre(
      mat(34,85,[[0,1,2],[1,2,3],[0,2,2]],[[B,S,M],[B,S,M],[B,S,M]],34),q(83,200,'voisinage',B),
      q(161,140,'×',S,20),mat(184,85,[['−1','0','+1'],['−1','0','+1'],['−1','0','+1']],[[O,S,M],[O,S,M],[O,S,M]],35),
      q(235,200,'noyau',P),a(295,133,320,133,O),q(355,141,'6',M,24),q(356,172,'somme',M)), [28,76,270,115]),
  f('attention-causale',net,'N’autoriser l’attention que vers le passé et le présent','masque causal dans l’attention|attention triangulaire avec masque causal',
    'Dans ce mécanisme de prédiction, la position i peut consulter les positions au plus i. Les cases à droite de la diagonale sont exclues de la normalisation, pour que les positions futures n’entrent pas dans la représentation.',
    'Autoriser la diagonale, exclure le triangle futur.', joindre(
      mat(59,77,[[1,'×','×','×'],[1,1,'×','×'],[1,1,1,'×'],[1,1,1,1]],[[M,R,R,R],[M,M,R,R],[M,M,M,R],[M,M,M,M]],29),
      p('M59 77l116 116',O,1.5),q(290,90,'colonnes : positions',B,14),q(290,125,'ligne 3 → 1, 2, 3',M,16),q(290,164,'position 4 exclue',R,14)),
    [54,73,123,122], [73,90,103,119,131,150,160,179]),
  f('softmax-decalage',net,'Décaler les scores avant l’exponentielle','softmax stable par retrait du maximum|invariance du softmax par décalage commun',
    'Soustraire le même nombre à tous les scores divise tous leurs exponentielles par le même facteur, annulé à la normalisation. Retirer le maximum évite d’avoir une exponentielle d’argument positif.',
    'Former les mêmes proportions avec des arguments plus petits.', joindre(
      [[72,'1001','0'],[170,'1000','−1'],[268,'998','−3']].map(([x,s,v])=>joindre(c(x,79,81,29,s,B,15),c(x,153,81,32,v,M,16),a(x+40,112,x+40,151,O))),
      q(203,137,'−1001',O,15),p('M72 191h274',M,1.4)), [64,102,290,89], [113,112,113,169,213,169,314,169]),
  f('beam-search',infer,'Garder plusieurs suites possibles au décodage','recherche en faisceau au décodage|beam search pour des suites',
    'Le décodage en faisceau prolonge plusieurs débuts et ne conserve que les meilleurs selon leur score cumulé à chaque étape. Contrairement à un choix glouton, il garde plusieurs débuts ; il ne garantit toutefois pas l’optimum global.',
    'Garder deux suites partielles dans cet exemple.', joindre(
      d(45,131,8,Z,B),p('M54 131l79-46m-79 46 79 0m-79 0 79 51m18-98 105-7m-104 7 105 42m-104 4 104 34',L,1.6),
      [86,131,183].map((y,i)=>d(142,y,9,Z,i===2?L:M)),croix(141,182,R),[78,127,165].map((y,i)=>d(269,y,8,Z,i===1?L:M)),
      croix(268,126,R),p('M284 77h38v87h-38',O,1.55),q(353,112,'deux',M,16),q(354,141,'retenues',M)), [118,67,217,128]),
];
