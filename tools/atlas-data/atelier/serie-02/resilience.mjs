// Contrôles et récupération uniquement. Les identifiants et ressources sont fictifs.
import { composer, joindre, mot as q, cellule as c, cylindre } from './composer.mjs';
import { a, d, e, ln, p, r, k, fichier, dossier, croix, signe, M, O, B, R, L, Z, S } from '../dessin.mjs';
const f = composer('defense','Tech','Cybersécurité défensive',B);
const auth='Contrôle et authentification', data='Protection des données', res='Intégrité et résilience';
const l=(x,y,X,Y,col=L,wd=1.45)=>ln(x,y,X,Y,col,wd);
const fin=(x,y,c=O)=>joindre(d(x,y,4.5,c),l(x,y-16,x,y+16,c,1.7));
const coffre=(x,y)=>joindre(r(x,y,74,65,Z,M,5),r(x+6,y+7,61,50,Z,B,2),e(x+38,y+32,12,12,'none',M),l(x+38,y+32,x+45,y+25,M));
export default [
  f('rpo-rto',res,'Objectifs de perte et de délai après incident','différence entre RPO et RTO|objectifs de reprise RPO RTO',
    'Dans un plan de reprise, le RPO fixe une tolérance de perte de données exprimée en temps, et le RTO un délai cible de rétablissement. Les distances sur la figure illustrent ces deux objectifs, pas une garantie de restauration.',
    'Perte avant la panne ; délai après la panne.', joindre(
      a(37,127,383,127,B),fin(95,127,M),fin(216,127,R),fin(345,127,M),q(95,101,'point de reprise',M),q(216,100,'incident',R),q(345,100,'service rétabli',M),
      p('M95 153v9h121v-9m0 0v27h129v-27',O,1.8),q(155,184,'perte : RPO',O,14),q(280,199,'délai : RTO',O,14)), [81,108,277,78], [95,127,216,127,345,127]),
  f('retention-immuable',res,'Bloquer la modification d’une sauvegarde pendant sa rétention','rétention immuable des sauvegardes|écriture unique WORM en sauvegarde',
    'Une règle d’immuabilité adaptée protège une copie contre la modification ou la suppression pendant sa période de rétention. Cette protection n’implique pas que la copie est hors ligne ni qu’une restauration a été testée.',
    'Immuable pendant la période, pas inaccessible.', joindre(
      l(38,128,384,128,B,2),d(64,128,4.5,O),d(348,128,4.5,O),p('M64 122v-18h284v18m-145-16V81',O,1.85),
      q(206,75,'période de rétention',O,15),coffre(170,135),a(103,164,163,164,B),croix(269,163,R),q(306,166,'écriture bloquée',R,13)),
    [66,91,286,93]),
  f('restauration-ordre',res,'Rétablir les dépendances avant le service','ordre des dépendances de restauration|priorité des services en reprise informatique',
    'Redémarrer l’interface ne suffit pas lorsque ses dépendances ne sont pas rétablies. On restaure ici le stockage, vérifie son intégrité, puis démarre le service avant de rouvrir l’interface.',
    'La dépendance vérifiée précède son consommateur.', joindre(
      cylindre(38,125,97,70,B),q(86,165,'stockage',B),p('M139 155h56v-39h47',M,1.8),signe(192,150,M),
      c(248,96,125,38,'service',M,15),a(312,95,312,81,M),p('M277 68h70v15h-70z',O,1.6),q(248,77,'interface',O,13),
      q(223,176,'contrôle d’intégrité',M)), [130,66,227,103], [139,155,195,155,195,117,310,117,311,79]),
  f('journal-redaction',data,'Masquer des données avant qu’elles n’entrent dans les journaux','masquage de données dans les journaux|occultation de secrets dans les logs',
    'On conserve une action, une date et un identifiant de suivi utile, mais pas le secret qui l’accompagnait. Le filtre est appliqué avant stockage et export du journal, pour ne pas y propager le secret.',
    'Un journal utile n’a pas besoin du secret.', joindre(
      p('M31 86h119v107H31zM33 123h114m-114 30h114',B,1.65,Z),q(91,111,'action',B),q(91,143,'date',B),q(91,177,'secret',R),
      p('M151 109h79m-79 31h79m-79 31h37',L,1.6),croix(195,171,R),r(232,92,151,80,Z,M,5),q(306,118,'action • date',M,15),
      q(304,151,'trace de suivi',M,15),q(225,195,'avant écriture',O,14)), [147,136,119,48]),
  f('minimisation-formulaire',data,'Collecter seulement les données nécessaires au but','minimisation des données personnelles|sélection des champs nécessaires à la finalité',
    'Pour inscrire quelqu’un à un atelier, le scénario demande un créneau et un contact. Il ne conserve pas la date de naissance, qui n’est pas utilisée pour cette finalité. La pertinence du champ est vérifiée avant la collecte.',
    'Justifier le besoin, plutôt que collecter par défaut.', joindre(
      r(38,76,146,125,Z,B,5),q(108,97,'Inscription',B,16),l(45,105,178,105),q(105,125,'créneau',M),q(110,154,'contact',M),q(110,184,'date de naissance',R,12),
      a(186,121,254,121,M),a(186,149,254,149,M),p('M184 180h47',L,1.6),croix(236,180,R),
      cylindre(264,98,111,86,M),q(320,143,'nécessaire',M,14)), [38,164,219,36]),
  f('echeance-retention',data,'Expirer une donnée au terme de son usage','échéance de conservation des données|expiration selon une politique de rétention',
    'Une politique fixe combien de temps une information doit rester disponible pour un usage et comment la purger. Les copies et sauvegardes suivent un calendrier distinct ; le retrait de la vue principale n’efface pas nécessairement toutes les copies.',
    'Prévoir l’expiration aussi pour les autres copies.', joindre(
      r(52,85,200,33,Z,M,3),r(52,149,302,33,Z,B,3),q(135,107,'donnée active',M,14),q(133,170,'copie de reprise',B,14),
      fin(252,102,O),fin(354,166,O),p('M253 121v17h101v12',L,1.5),q(254,76,'retirée',O),q(353,201,'rotation finie',O)), [243,86,128,105], [251,101,251,138,354,138,354,166]),
  f('masquage-affichage',data,'Masquer l’affichage sans prétendre supprimer la donnée','masquage d’affichage d’une donnée sensible|différence entre masque et effacement des données',
    'Une vue peut ne montrer que les deux derniers caractères d’un identifiant. Si le stockage conserve la valeur complète, ce masquage d’affichage ne rend pas la base anonyme et ne supprime pas l’information d’origine.',
    'Un masque limite cette vue, pas toutes les copies.', joindre(
      cylindre(29,81,121,105,B),k(48,142,'ABCD42',B,18),a(154,131,204,131,B),p('M209 106h66l-22 29v36h-23v-36z',O,1.9,Z),
      a(257,154,289,154,M),r(295,130,100,49,Z,M,4),k(304,161,'••••42',M,18),q(240,89,'masque de vue',O)), [199,94,199,93], [206,131,239,138,239,158,293,158,375,158]),
  f('jeton-portee',auth,'Limiter un jeton aux actions nécessaires','portée limitée d’un jeton d’accès|scope de lecture d’un jeton',
    'Un jeton autorisé pour la lecture n’autorise pas une écriture. C’est le service destinataire qui contrôle la portée avant d’accepter l’opération, indépendamment de ce qu’affiche le client.',
    'Ce que le jeton représente délimite ce qu’il permet.', joindre(
      c(40,111,114,41,'jeton : lecture',B,15),a(159,132,193,132,B),p('M199 130h43v-39h44m-44 39v47h44',L,1.7),
      q(326,88,'lire',M,15),q(326,172,'écrire',R,15),signe(324,110,M),croix(327,191,R),d(242,130,4,O)), [188,72,175,129], [193,132,241,132,241,91,286,91]),
  f('expiration-jeton',auth,'Limiter la durée d’un jeton d’accès','expiration temporelle d’un jeton d’accès|durée de validité d’un jeton temporaire',
    'Dans ce contrôle simplifié, une demande avant l’expiration peut passer le test temporel. Une demande après est rejetée même si d’autres vérifications du jeton réussiraient. Valider le temps ne dispense pas de valider la portée.',
    'Le passage du temps ferme une fenêtre d’accès.', joindre(
      l(43,127,382,127,B,1.9),r(63,117,170,20,'#20494c',M,2),fin(233,127,O),q(233,90,'expiration',O,15),
      a(163,167,163,140,M),a(319,167,319,134,R),signe(163,184,M),croix(318,184,R),q(98,190,'avant',M),q(362,190,'après',R)),
    [143,81,213,109], [163,127,233,127,319,127]),
  f('revocation-acces',auth,'Retirer une autorisation avant son échéance','révocation d’un accès avant expiration|invalidation de session par révocation',
    'Lorsqu’un compte perd un droit, une politique peut révoquer l’accès avant la date d’expiration prévue. Le service doit consulter une décision à jour ou appliquer un mécanisme équivalent ; un jeton autonome ne devient pas invalide à distance par magie.',
    'Une décision de révocation doit atteindre le point de contrôle.', joindre(
      c(41,77,108,33,'autorité',B,15),c(197,77,175,34,'service destinataire',M,15),a(154,93,192,93,O),
      p('M72 116v53h276',L,1.6),d(87,170,4,B),d(196,170,5,R),d(321,170,4,L),l(197,160,197,107,R,2),
      q(191,184,'révoqué',R),q(319,196,'expiration prévue',S),q(167,76,'révoquer',O)), [140,67,236,122], [147,93,196,93,205,107,197,170]),
  f('compte-courant-et-admin',auth,'Séparer le compte quotidien du compte d’administration','compte administrateur séparé|séparation du compte usuel et du compte privilégié',
    'Dans ce modèle, la consultation ordinaire utilise un compte standard. Une modification d’administration doit passer par un autre compte et la procédure de contrôle dédiée. Cela limite la portée des usages courants.',
    'Une tâche ordinaire ne consomme pas une session privilégiée.', joindre(
      r(40,77,121,119,Z,B,5),q(100,100,'Même personne',B,14),d(98,124,9,B),p('M77 157q21-29 43 0v16H77z',B,1.75,Z),
      p('M161 135h45v-40h57m-57 39v40h45',L,1.65),c(266,80,119,32,'usage courant',M,13),
      p('M254 152h130v43H254zM267 162h103',O,1.6,Z),q(320,184,'admin contrôlé',O,13)), [151,76,241,120]),
  f('barriere-ressource',auth,'Contrôler l’autorisation sur la ressource demandée','autorisation objet côté serveur|contrôle du propriétaire d’une ressource côté serveur',
    'Le serveur vérifie que l’identité a le droit d’ouvrir le dossier demandé. Afficher ou masquer le bouton dans le client ne remplace pas cette décision. Le dossier B reste refusé à l’identité A dans l’exemple.',
    'Décider sur la ressource et l’identité, côté serveur.', joindre(
      d(66,129,18,Z,B),q(66,136,'A',B,16),a(87,129,159,129,B),p('M164 99h108v62H164zM219 99v62',L,1.65,Z),
      q(194,134,'droit',B),p('M272 130h39v-37h18m-18 37v42h18',L,1.6),
      dossier(332,75,M),dossier(332,156,R),q(357,102,'A',M),q(357,183,'B',R),signe(246,130,M)), [153,91,168,88]),
  f('sorties-autorisations',auth,'Autoriser uniquement les destinations sortantes nécessaires','filtrage du trafic sortant par liste autorisée|contrôle défensif des sorties réseau',
    'Une application n’a besoin ici que de contacter un service interne autorisé. La règle de sortie permet ce trajet et refuse une destination non prévue. La politique maintient une liste minimale, revue par l’équipe.',
    'Contrôle de sortie distinct du contrôle d’entrée.', joindre(
      c(30,111,89,40,'application',B,13),p('M122 131h60v-41h60m-60 41v44h60',L,1.65),
      p('M244 71v119',O,2.4),d(244,90,4,M),croix(244,175,R),a(249,90,294,90,M),
      q(341,91,'service prévu',M,14),q(331,174,'hors liste',R,15),q(198,196,'frontière',O)), [165,68,135,115], [182,131,182,91,242,91,294,91]),
  f('traces-temps-utc',res,'Comparer des événements sur une même échelle horaire','normalisation des horaires de journal en UTC|corrélation de journaux sur un temps commun',
    'Deux services peuvent noter le même instant avec des décalages horaires différents. Normaliser vers UTC permet leur comparaison ; il faut aussi tenir compte des erreurs d’horloge et conserver les informations utiles de provenance.',
    'Une même heure murale n’est pas toujours un même instant.', joindre(
      p('M38 89h164m-164 81h164m-11-80 67 41m-66 39 66-39',L,1.8),q(112,80,'12:00 +02:00',B,15),q(110,193,'09:00 −01:00',B,15),
      d(190,89,4,B),d(190,170,4,B),d(258,131,5,M),a(266,131,290,131,M),q(343,135,'10:00 UTC',M,17)),
    [177,79,125,101], [190,89,258,131,290,131]),
  f('dependance-epinglee',res,'Figer la version d’une dépendance en construction','version de dépendance épinglée|verrou de versions des dépendances de construction',
    'Un fichier de verrouillage peut figer les versions effectivement résolues, afin que deux constructions ne suivent pas des versions publiées à des dates différentes. Il faut continuer à surveiller et choisir les mises à jour.',
    'La dépendance reste figée jusqu’à une mise à jour contrôlée.', joindre(
      l(45,131,384,131,B,1.9),[69,180,327].map((x,i)=>joindre(d(x,131,5,i===1?M:B),q(x,110,['2.0','2.1','2.2'][i],i===1?M:B,16))),
      p('M180 139v29h147',M,2),p('M162 165v-17q18-18 34 0v17',O,1.6),r(160,167,38,24,Z,O,2),q(287,192,'toujours 2.1 ici',M)),
    [149,119,201,76], [180,131,180,168,326,168]),
  f('build-reproductible',res,'Deux environnements reconstituent les mêmes octets','construction reproductible bit à bit|vérification d’un build reproductible',
    'Sous des conditions d’entrée déclarées, deux constructions indépendantes doivent donner des octets identiques pour être reproductibles. Comparer des empreintes vérifie cette propriété pour l’essai ; cela ne prouve pas à lui seul que le logiciel est sûr.',
    'Les mêmes entrées ne dispensent pas de comparer les sorties.', joindre(
      fichier(36,101,B),p('M78 132h67V91h65m-65 41v45h65',L,1.7),q(114,124,'entrées',B),
      r(210,74,121,36,Z,M,3),r(210,160,121,36,Z,M,3),q(272,97,'construction A',M,14),q(272,184,'construction B',M,14),
      p('M332 90h43v84h-44',O,1.8),q(359,135,'=',O,19)), [132,68,251,132]),
  f('journal-append-only',res,'Tracer les ajouts sans réécrire les enregistrements passés','journal en écriture par ajout seulement|stockage append only de journal',
    'Un journal à ajout seul accepte de nouveaux enregistrements sans modifier les anciens via le canal normal d’écriture. Corriger une entrée se fait par une nouvelle entrée explicite ; la garantie dépend aussi des droits sur son stockage.',
    'Ajouter une correction ne réécrit pas la trace précédente.', joindre(
      r(48,86,314,89,Z,B,4),p('M52 117h307m-307 31h307',L,1.5),q(146,109,'01 : ouverture',B),q(144,137,'02 : mesure',B),
      q(145,166,'03 : correction',M,15),a(389,160,296,160,M),q(281,105,'ancienne entrée',S),croix(303,132,R),q(265,196,'après la fin',M)),
    [43,148,349,36], [384,160,298,160,235,160,162,160]),
  f('mise-jour-retour-version',res,'Refuser une mise à jour signée mais devenue trop ancienne','protection anti retour de version logicielle|minimum de version dans une mise à jour signée',
    'Une signature valide ne garantit pas qu’une version est encore admissible. Le vérificateur contrôle aussi une borne de version minimale. La récupération autorisée doit être prévue séparément par la politique.',
    'Authentique et suffisamment récente sont deux conditions.', joindre(
      r(45,92,94,87,Z,B,4),q(93,116,'v2 signée',B,16),signe(93,143,M),a(142,130,210,130,B),
      p('M220 83v98m-5-90h10m-10 82h10',O,2.3),q(221,198,'minimum v3',O,15),
      r(284,106,103,43,Z,R,4),q(335,133,'refusée',R,16),croix(220,131,R)), [141,73,246,109]),
];
