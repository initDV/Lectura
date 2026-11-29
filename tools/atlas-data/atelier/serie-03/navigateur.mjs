import { composer, j, q, c, p, r, d, a, ln, pl, tiret, bande, rond, fichier, croix, M, B, O, S, Z, L, R, P } from './figures.mjs';
const f=composer('web','Tech','Développement Web',B);
const css='Disposition, peinture et vues', ux='Accessibilité et formulaires', nav='Chargement et API navigateur', http='Échanges HTTP';
const box=(...x)=>c(...x);
export default [
 f('empilement-contexte-css',css,'Un grand z-index ne sort pas de son contexte','contexte d’empilement CSS et z index local|ordre des contextes d’empilement imbriqués',
  'Un enfant avec z-index 99 dans le contexte A reste sous le contexte frère B si A est empilé sous B. Les enfants ne sont pas triés globalement par leur nombre.',
  'Comparer les contextes parents avant leurs enfants.',j(
   pl([[54,143],[218,143],[306,177],[141,177]],B,2),pl([[119,91],[287,91],[373,125],[205,125]],M,2),
   r(163,143,102,24,'#2f4159',O,2),q(211,159,'enfant 99',O,14),q(83,165,'A : 1',B,15),q(232,115,'B : 2',M,17),tiret(115,132,115,153,L),q(310,75,'au-dessus',M,14)),[113,87,267,86]),
 f('bloc-contenant-position-absolue',css,'Une position absolue mesure depuis son bloc contenant','bloc contenant d’un élément en position absolue|origine de top et left pour une boîte absolue',
  'Ici le parent positionné établit le bloc contenant. top et left se mesurent à partir de son bord de padding, pas depuis le bord du document, sous les hypothèses de cet exemple.',
  'Le repère vient de la boîte qui établit le bloc contenant.',j(
   r(43,71,313,119,Z,L,4),r(92,91,205,79,Z,B,2),r(161,124,97,36,Z,M,2),p('M93 124V93h68m0 0v28',O,1.9),
   d(94,92,4,O),q(123,112,'left',O,14),q(192,112,'top',O,14),q(212,146,'enfant',M,16),q(300,200,'document',S,13)),[85,85,181,78]),
 f('flex-minimum-automatique',css,'La taille minimale peut empêcher un élément flex de rétrécir','minimum automatique min width en Flexbox|rétrécissement bloqué par la taille minimale du contenu',
  'Dans l’exemple, un item flex horizontal avec son minimum automatique ne réduit pas sa boîte sous la largeur du mot non sécable. Donner un minimum adapté autorise la boîte à rétrécir ; l’affichage du contenu demande encore un choix.',
  'Autoriser une boîte plus étroite ne coupe pas le mot à lui seul.',j(
   r(45,101,242,42,Z,B,3),r(108,106,219,32,Z,O,2),p('M285 83v76',R,1.8),q(217,126,'mot non sécable',O,16),
   bande(109,325,164,M),q(215,187,'minimum du contenu',M,14),q(285,78,'fin du parent',B,14),croix(326,153,R)),[277,91,64,85]),
 f('scroll-ancrage-contenu',css,'Garder une ligne en vue quand du contenu arrive au-dessus','ancrage du défilement quand la page grandit|scroll anchoring pour conserver le contenu visible',
  'Quand un bloc se déploie au-dessus de la zone visible, l’ancrage du défilement peut compenser le déplacement du contenu. La ligne repère reste à la même place dans la fenêtre, même si sa position dans le document augmente.',
  'Le décalage dans le document change, pas le repère à l’écran.',j(
   r(54,93,111,92,Z,L,3),r(246,93,111,92,Z,L,3),r(59,130,101,29,Z,M,2),r(251,130,101,29,Z,M,2),
   r(255,68,91,17,Z,O,1),p('M301 84v7m-245 29h104m92 0h100',B,1.5),tiret(164,144,246,144,M),
   q(111,149,'repère',M),q(301,149,'repère',M),q(203,75,'ajout ↑',O,14),a(361,99,361,161,B),q(115,202,'avant',S),q(304,202,'après',S)),[51,125,310,42]),
 f('viewport-visuel-pincement',css,'Zoomer change la zone visible sans refaire toute la disposition','visual viewport lors d’un zoom par pincement|différence entre viewport de disposition et viewport visuel',
  'Avec le zoom par pincement du navigateur mobile, le viewport visuel peut ne couvrir qu’une partie du viewport de disposition. Les boîtes suivent encore la disposition, tandis que la région visible se déplace ou se réduit.',
  'Le cadre visible peut se déplacer dans la disposition.',j(
   r(44,77,178,115,Z,B,2),p('M52 100h163m-163 63h163m-119-59v54',L,1.6),r(111,110,75,58,'#294953',M,2),
   a(224,141,261,141,O),r(266,97,109,86,Z,M,4),p('M271 150h97m-33-49v77',M,1.5),
   q(129,74,'disposition',B,14),q(323,200,'zone visible',M,14)),[104,103,91,70]),
 f('grid-dense-ordre-focus',css,'Combler un trou de grille ne réordonne pas le document','remplissage grid auto flow dense et ordre source|différence ordre visuel grille dense et parcours clavier',
  'En plaçant des items de tailles différentes avec dense, le navigateur peut mettre C dans un trou avant B. La disposition visuelle ne réécrit pas l’ordre DOM, dont le focus normal dépend.',
  'Ne pas déduire le parcours clavier des seules positions.',j(
   r(49,79,201,114,Z,L,1),p('M116 79v114m67-114v114m-134-57h201',L,1.2),box(54,85,124,46,'A',B,20),box(189,85,55,46,'C',O,20),box(54,141,191,46,'B',M,20),
   q(323,96,'DOM',S,13),a(282,136,369,136,M),q(326,164,'A → B → C',M,16),d(216,115,3,O)),[184,80,67,56]),
 f('inert-sous-arbre-interface',ux,'Neutraliser un sous-arbre sans le cacher à l’œil','attribut inert pour un sous arbre HTML|contenu en arrière plan retiré de l’interaction par inert',
  'Pendant une interaction modale, le contenu marqué inert ne participe pas normalement au focus ni aux clics, et sort de l’arbre d’accessibilité. Son apparence peut rester dessinée : un traitement visuel séparé aide à l’expliquer.',
  'Visible ne signifie pas interactif.',j(
   r(49,76,321,112,Z,L,3),box(64,95,65,27,'A',L),box(64,142,65,27,'B',L),box(296,94,58,27,'C',L),
   r(134,89,149,88,'#254450',M,7),q(214,114,'dialogue',M,16),box(179,137,62,28,'OK',M),
   p('M147 144h28m-40 25h-17',M,1.6),croix(80,132,R),croix(326,151,R),q(310,200,'fond inerte',S,13)),[128,84,162,98]),
 f('controle-disabled-readonly',ux,'Un champ non modifiable peut encore être envoyé','différence disabled et readonly dans un formulaire|soumission de champ HTML désactivé ou en lecture seule',
  'Pour deux champs texte nommés, readonly empêche de modifier la valeur mais celle-ci reste soumise. Disabled écarte son champ des données soumises et du focus ordinaire.',
  'Lecture seule : valeur envoyée ; désactivé : champ omis.',j(
   box(41,82,116,35,'readonly',B),box(41,148,117,34,'disabled',O),a(162,99,284,99,M),a(161,166,239,166,L),
   croix(252,166,R),fichier(306,80,M),q(210,88,'valeur',M,13),q(328,155,'données',M,14),q(328,176,'du formulaire',S,13)),[156,141,113,45]),
 f('description-et-nom-accessibles',ux,'Donner un nom court et une aide distincte','nom et description accessibles d’un contrôle|différence aria labelledby et aria describedby',
  'Le nom identifie le champ dans les listes de contrôles. La description ajoute ici une indication de format. Renseigner une description ne remplace pas le nom du contrôle.',
  'Nom : « Date » ; description : « jour / mois ».',j(
   box(41,91,104,33,'Date',M,18),box(40,153,133,35,'jour / mois',B,14),p('M146 107h62l44 18m-79 46h35l44-39',L,1.7),
   d(253,129,5,O),box(276,109,106,43,'champ',O,17),q(190,88,'nom',M),q(216,197,'description',B)),[143,98,119,84]),
 f('aria-live-polite',ux,'Annoncer une mise à jour sans voler le focus','région dynamique aria live polite|message dynamique annoncé par lecteur d’écran',
  'Une région live déjà présente peut annoncer « Enregistré » quand son contenu change. La modalité polite laisse le lecteur d’écran choisir une interruption appropriée ; le champ qui avait le focus le garde.',
  'Annonce et déplacement du focus sont deux opérations.',j(
   r(44,82,164,105,Z,L,3),box(58,100,135,28,'champ actif',B),r(54,95,143,39,'none',O,3),box(57,143,137,31,'Enregistré',M),
   a(198,160,272,160,M),p('M283 156l12-12v33l-12-12h-7v-9zm19-4q13 8 0 16m6-23q20 14 0 29',M,1.9),q(328,104,'focus inchangé',O,13),q(336,199,'annonce',M,14)),[190,139,137,42]),
 f('mouvement-prefere-css',ux,'Remplacer un déplacement par un repère plus calme','préférence prefers reduced motion en CSS|adapter les mouvements à la réduction demandée',
  'Si le système expose une préférence de mouvement réduit, une interface peut supprimer un déplacement décoratif et montrer directement son état final. L’état annoncé et les actions restent disponibles.',
  'Réduire le mouvement, pas l’information.',j(
   tiret(72,114,345,114,L),ptsOnde(),d(346,114,7,M),p('M77 175h33m209 0h31',B,1.6),d(349,175,7,M),
   q(94,84,'normal',B),q(132,201,'mouvement réduit',O,13),q(342,146,'même état',M,13)),[305,100,56,85]),
 f('image-chargement-paresseux',nav,'Différer le chargement d’images éloignées','chargement paresseux natif d’une image HTML|image loading lazy selon la distance au viewport',
  'Une image marquée lazy loin de la fenêtre peut être chargée plus tard par le navigateur. Il peut anticiper avant l’entrée dans le viewport. Réserver la taille des images évite un déplacement de la page.',
  'Différer le transfert ne doit pas supprimer la place prévue.',j(
   r(76,69,151,134,Z,L,3),r(63,76,177,58,'none',B,4),p('M93 117l27-24l19 14 25-17 44 27',M,1.8),
   r(93,158,115,36,Z,L,2),tiret(95,168,201,168,L),tiret(95,182,201,182,L),a(238,173,280,173,O),
   q(317,105,'proche',M,15),q(329,177,'différée',O,15)),[88,151,124,49]),
 f('scripts-async-defer',nav,'Un script différé attend la fin de l’analyse HTML','différence async et defer pour script HTML classique|ordre d’exécution d’un script externe avec defer',
  'Pour un script classique externe defer, le téléchargement peut avancer pendant l’analyse HTML ; l’exécution attend la fin de l’analyse. Async exécute dès que prêt, sans garantir cet ordre entre scripts.',
  'Le téléchargement concurrent n’impose pas le même moment d’exécution.',j(
   r(117,76,217,17,Z,B,2),r(155,112,89,19,Z,P,2),r(155,160,89,19,Z,P,2),
   p('M246 122h89v-23m-90 72h37',L,1.7),r(339,111,33,21,Z,M,2),r(247,159,30,21,Z,O,2),
   q(79,91,'HTML',B),q(71,125,'defer',M),q(71,176,'async',O),q(345,72,'fin',B),q(312,200,'exécution',O,13)),[239,100,140,86]),
 f('raf-avant-peinture',nav,'Planifier une mise à jour avant l’image suivante','callback request animation frame avant peinture|animation navigateur avec horodatage de frame',
  'Un rappel requestAnimationFrame est planifié avant un rendu futur. Faire avancer l’animation selon l’horodatage et non le nombre de rappels évite de doubler sa vitesse quand la fréquence d’affichage double.',
  'Les intervalles réels commandent l’avancement.',j(
   a(49,143,382,143,B),[99,163,282,346].map(x=>j(tiret(x,88,x,192,L),d(x,143,5,B))),
   [88,150,267,333].map(x=>ln(x,113,x,137,M,2.6)),bande(163,282,178,O),q(227,200,'intervalle réel',O,14),
   q(97,77,'rappel',M),q(310,76,'peinture',B)),[154,104,137,79]),
 f('clone-transfert-buffer',nav,'Transférer un tampon peut détacher l’original','transfert ArrayBuffer dans structured clone|copie par clonage structuré ou transfert de buffer',
  'Un clone normal d’un ArrayBuffer crée des octets séparés. Avec un transfert de propriété, la destination reçoit le tampon et le côté de départ voit l’ancien tampon détaché, de taille observable nulle.',
  'Après transfert, le tampon de départ ne contient plus les octets.',j(
   r(45,85,112,35,Z,B,2),p('M73 85v35m28-35v35m28-35v35',B,1.2),a(162,104,264,104,M),r(268,86,113,35,Z,M,2),
   p('M297 87v32m28-32v32m27-32v32',M,1.4),tiret(100,124,100,159,L),croix(101,172,R),q(104,201,'détaché',R,14),q(324,157,'destination',M,15)),[68,125,67,71]),
 f('hydratation-html-initial',nav,'Rendre interactif un HTML déjà affiché','hydratation de HTML rendu sur serveur|rattacher les interactions au rendu initial côté navigateur',
  'Le navigateur peut afficher le HTML produit côté serveur avant d’avoir fini de charger le code interactif. Hydrater associe comportements et état à ce rendu existant, sous réserve que l’arbre attendu corresponde.',
  'Visible avant de devenir interactif.',j(
   r(46,82,98,75,Z,B,4),p('M58 99h71m-71 16h63m-63 17h48',B,1.7),r(276,82,98,75,Z,M,4),p('M288 99h71m-71 16h63m-63 17h48',M,1.7),
   a(153,119,266,119,O),d(312,133,6,O),p('M312 142l-11 27m12-22 14 16',O,1.6),q(203,100,'hydrater',O,14),q(94,184,'déjà visible',B,14),q(325,199,'interactif',M,14)),[269,77,112,104]),
 f('historique-replace-etat',nav,'Remplacer l’entrée courante plutôt qu’en empiler une','history replace state et push state|remplacement d’une entrée dans l’historique du navigateur',
  'pushState ajoute une entrée courante à l’historique ; replaceState adapte celle qui est déjà courante. Une recherche mise à jour au fil de la saisie peut ainsi éviter une entrée par lettre.',
  'Le bouton retour retrouve l’entrée précédente, pas toutes les variantes.',j(
   box(42,84,78,32,'accueil',B),box(132,84,87,32,'?q=a',P),box(231,84,100,32,'?q=ab',P),a(345,100,380,100,B),
   box(42,151,78,34,'accueil',B),box(132,151,100,34,'?q=ab',M),p('M126 148v42h112v-42',M,1.7),q(308,174,'remplacée',O,15)),[125,143,121,53]),
 f('cache-controle-revalider',http,'Conserver sous condition ou ne pas stocker du tout','différence cache control no cache et no store|mettre en cache sous obligation de revalidation HTTP',
  'Dans cette réponse, no-cache autorise le stockage mais exige une validation avant réutilisation. No-store interdit à un cache de stocker la réponse concernée ; ce n’est pas un ordre général de purger tout historique.',
  'Valider à nouveau ne signifie pas interdire le stockage.',j(
   q(78,101,'no-cache',B,15),q(78,166,'no-store',O,15),a(126,95,174,95,B),box(181,78,100,37,'stockée',B),
   p('M281 96h55v-25H224',M,1.6),q(337,134,'valider',M),a(128,160,176,160,O),croix(197,162,R),q(297,168,'pas gardée',O)),[171,63,176,67]),
 f('vary-cache-negociation',http,'Distinguer des représentations à la même URL','champ Vary et clé de cache HTTP|variation de cache selon l’en tête Accept Language',
  'Si la réponse porte Vary: Accept-Language, un cache tient compte de cet en-tête de requête lors de la recherche d’une variante réutilisable. L’URL seule ne distingue pas la page française et la page anglaise.',
  'Même URL, clé de sélection complétée par la langue.',j(
   box(47,109,105,45,'/aide',B,17),p('M153 133h45v-45h65m-65 45v44h65',L,1.8),
   box(268,72,104,34,'fr',M,18),box(268,155,104,34,'en',P,18),q(208,77,'fr',M,14),q(217,197,'en',P,14),d(199,133,4,O)),[151,79,226,110]),
 f('redirection-http-methode',http,'Rediriger vers une lecture ou conserver la méthode','différence redirection HTTP trois cent trois et trois cent sept|préserver la méthode lors d’une redirection HTTP temporaire',
  'Après un POST ordinaire, une réponse 303 dirige typiquement vers un GET du résultat. Une redirection 307 demande de conserver la méthode et le corps si le client suit la redirection.',
  '303 : lire ailleurs ; 307 : recommencer avec la même méthode.',j(
   box(39,117,77,36,'POST',B,16),p('M117 135h43l77-39m-77 39 77 45',L,1.7),d(161,135,4,O),
   box(247,78,131,32,'GET',M,16),box(247,159,131,33,'POST + corps',O,14),q(207,94,'303',M),q(207,181,'307',O)),[154,85,238,113]),
 f('stream-texte-decodage',nav,'Un fragment reçu peut s’arrêter au milieu d’un caractère','décodage UTF huit progressif avec TextDecoder|fragment de flux coupé au milieu d’un caractère',
  'Les deux octets UTF-8 de é peuvent arriver séparément. Un décodeur conservant l’état de flux retient le premier octet jusqu’au second. Décoder chaque fragment séparément risque de produire un caractère de remplacement.',
  'Une coupure de transport n’est pas une frontière de texte.',j(
   box(45,81,65,31,'C3',B,17),box(46,155,64,31,'A9',P,17),p('M111 96h72v28m-72 46h72v-32',L,1.7),
   r(161,123,110,40,Z,O,4),q(215,147,'mémoire',O),a(273,144,329,144,M),rond(354,144,'é',M,16),q(243,199,'état réutilisé',S,14)),[153,111,124,56]),
 f('cache-stale-while-revalidate',http,'Servir une réponse en cache pendant un rafraîchissement','stratégie stale while revalidate avec cache|rafraîchissement en arrière plan d’une réponse gardée',
  'Pendant une fenêtre où l’usage de l’ancienne réponse est permis, le lecteur reçoit vite la copie disponible. Un rafraîchissement parallèle peut préparer une réponse pour une future demande, sans prolonger la fenêtre autorisée.',
  'La nouvelle réponse servira à une prochaine demande.',j(
   box(44,112,78,36,'client',B),box(170,112,85,36,'cache',M),box(300,112,82,36,'origine',O),a(168,132,128,132,M),
   p('M212 108v-24h120v23m-1 43v35H212v-34',O,1.7),q(274,75,'rafraîchir',O,13),q(270,200,'copie future',M,13),d(264,185,3.4,M)),[205,79,134,114]),
];
function ptsOnde(){return p('M71 114q35-60 72 0t71 0t72 0l56 0',B,2.25);}
