// Les repères de pratique sont dessinés séparément des index de référence.
// Exemples fictifs, du côté administration, développement et défense uniquement.
import { atelier, g, a, d, e, k, ln, m, n, p, r, signe, croix, dossier, fichier, M, O, B, P, R, F, I, L, S, Z } from '../dessin.mjs';

const termux = 'https://github.com/termux/termux-app';
const td = 'https://github.com/termux/termux-packages/wiki';
const kali = 'https://www.kali.org/docs/';
const deb = 'https://www.debian.org/doc/manuals/debian-reference/ch02.en.html';
const ubuntu = 'https://documentation.ubuntu.com/server/';
const gh = 'https://docs.github.com/fr/';
const shell = 'https://pubs.opengroup.org/onlinepubs/9799919799/utilities/V3_chap02.html';
const theme = {
  termux: ['Termux — pratique', M, termux], kali: ['Distributions — Kali Linux', P, kali],
  debian: ['Distributions — Debian', O, deb], ubuntu: ['Distributions — Ubuntu', R, ubuntu],
  linux: ['GNU/Linux — repères', O, 'https://www.kernel.org/doc/html/latest/'],
  github: ['GitHub — collaboration', B, gh], scripts: ['Scripts — pratique', M, shell],
};
const menthe=M, bleu=B, ambre=O, rose=R, mauve=P;
const q=(x,y,s,c=I,w=100,h=12)=>m(x,y,s,c,n(Math.min(h,w/Math.max(1,.68*s.length))));
const note=(x,y,s,w=360)=>q(x,y,s,S,w,11);
const bo=(x,y,w,h,title,detail='',C=M)=>r(x,y,w,h,Z,C,5)+q(x+w/2,y+(detail?h*.43:h*.5+3.6),title,C,w-12,13)+
  (detail?q(x+w/2,y+h*.75+3,detail,I,w-12,11):'');
const j=(x,y,X,Y,C=M)=>p(`M${x} ${y}H${X}V${Y}`,C,1.65);
const contour=(x,y,w,h,c=L)=>r(x,y,w,h,F,c,8);
const leaf=(x,y,s,c=M)=>m(x+18,y+61,s,c,11)+fichier(x,y,c);
const crochets=(x,y,w,h,C=L)=>p(`M${x+6} ${y}H${x}v${h}h6M${x+w-6} ${y}h6v${h}h-6`,C,1.5);
const fleche=(x,y,X,Y,C=M)=>a(x,y,X,Y,C);
const jour=(x,y,haut,bas,C=M)=>ln(x,y-8,x,y+7,C)+d(x,y,3.4,C)+q(x,y-13,haut,C,103,11.1)+q(x,y+25,bas,I,106,11.3);
const pile=(x,y,w,h,labels,C)=>labels.map((v,i)=>bo(x,y+i*(h+5),w,h,v,'',C[i%C.length])).join('');
const fabrique=(fam, rubrique)=> {
  const [sous,c,home]=theme[fam];
  const mk=atelier(`pratique-${fam}`, 'Tech', sous, c);
  return (cle,nom,alias,description,art,pied,chemin,scenario=[],url=home)=>({
    ...mk(cle,rubrique,nom,alias,description,art,pied,scenario.length?scenario:[g(alias,[22,63,376,140])],
      { tailleTitre:n(Math.min(20,367/(.70*nom.length))) }),
    source:{ref:`Guide ${fam==='github'?'GitHub':sous.split(' — ')[0]}`,path:chemin,url},
  });
};
const tx=fabrique('termux','Android, paquets et services');
const ka=fabrique('kali','Installation et défense');
const de=fabrique('debian','APT, dpkg et branches');
const ub=fabrique('ubuntu','Versions et administration');
const li=fabrique('linux','Portabilité et démarrage');
const gi=fabrique('github','Code, revue et CI');
const sc=fabrique('scripts','Shell et automatisation locale');
const instr=(x,y,w,lib,code,c=M)=>bo(x,y,w,48,lib,code,c);
const textL=(x,y,s,c=S)=>k(x,y,s,c,12);

export const reperes = [
  ka('debian', 'Kali Linux : de Debian à Kali', 'Kali Linux|distribution Kali',
    'Kali Linux est une distribution basée sur Debian. Kali importe et adapte des paquets puis construit ses propres images. Une base commune ne rend pas interchangeables les dépôts Debian et Kali.',
    dossier(39,88,bleu)+q(64,146,'Debian',bleu)+fleche(98,106,132,106,bleu)+contour(137,68,140,113,mauve)+
    pile(151,78,112,26,['Imports Debian','Paquets Kali','Image Kali'],[bleu,ambre,mauve])+fleche(279,125,305,125,mauve)+
    p('M320 95H378V147H320ZM339 156H359M349 147V156',mauve,2.4,Z)+m(349,125,'Kali',mauve,15)+note(210,194,'Un arbre de construction, pas un dépôt à mélanger'),
    'Debian fournit une base ; Kali publie ses propres images','Introduction / What is Kali Linux?',
    [g('Kali Linux|distribution Kali',[134,66,145,118],[103,106,135,106,206,106,206,154]),g('base Debian|paquets Debian',[26,76,83,77])],kali+'introduction/what-is-kali-linux/'),
  ka('purple', 'Kali Purple : chaîne défensive', 'Kali Purple|édition défensive de Kali',
    'Kali Purple oriente Kali vers la défense. Dans cet exemple de supervision, deux sources alimentent une collecte centrale. Après tri d’une alerte, une personne décide de la réponse ; une alerte seule ne prouve pas une intrusion.',
    bo(24,70,95,37,'Poste','événements',bleu)+bo(24,132,95,37,'Service','journaux',bleu)+
    j(121,89,145,116,bleu)+j(121,151,145,117,bleu)+fleche(145,118,166,118,bleu)+e(206,113,34,25,Z,mauve)+
    q(206,117,'Collecte',mauve)+fleche(242,112,283,83,mauve)+fleche(242,120,283,151,mauve)+
    bo(286,63,110,40,'Triage','examiner',ambre)+bo(286,136,110,43,'Enquête','corréler',menthe)+ln(343,104,343,135,ambre)+
    note(209,195,'Sources distinctes → contexte commun → décision humaine'),
    'Exemple défensif : surveiller, vérifier, répondre','Kali Purple',
    [g('Kali Purple|édition défensive de Kali',[24,63,374,117],[76,88,145,116,206,116,345,93]),g('collecte centrale',[169,87,73,51]),g('alerte',[282,63,116,117])],kali+'introduction/what-is-kali-linux/'),
  ka('nethunter', 'Kali NetHunter et Android', 'Kali NetHunter|NetHunter sur Android',
    'Kali NetHunter regroupe plusieurs variantes pour Android. Le dessin situe l’espace Linux de Rootless dans l’environnement Android et distingue les éditions dont les prérequis concernent le système ou le noyau du téléphone. Aucune procédure d’attaque n’est représentée.',
    contour(25,63,155,131,mauve)+p('M69 75H135V165H69ZM90 83H114M94 153H110',menthe,2.2,Z)+
    bo(76,100,52,41,'Linux','Rootless',menthe)+q(104,183,'Android hôte',menthe,145)+
    bo(218,68,174,32,'Rootless','',bleu)+bo(252,112,140,32,'Lite','',mauve)+bo(287,158,105,32,'NetHunter','',ambre)+
    fleche(181,98,216,85,bleu)+j(200,120,234,129,mauve)+fleche(234,129,251,129,mauve)+
    p('M228 145l26 29h31',ambre,1.9),
    'Rootless, Lite et NetHunter ont des prérequis distincts','NetHunter / éditions',
    [g('Kali NetHunter|NetHunter sur Android',[20,61,376,137],[98,119,183,99,228,85]),g('Rootless',[69,96,63,49])],kali+'nethunter/'),
  ka('rolling', 'Le flux Kali Rolling', 'Kali Rolling|dépôt kali-rolling',
    'Kali Rolling reçoit des mises à jour en continu. L’image d’installation est un instantané ; les mises à jour ultérieures dépendent de la branche configurée. Le dessin ne donne pas de dates de sortie.',
    ln(36,110,385,110,mauve,3)+jour(82,110,'t₀','instantané',bleu)+jour(166,110,'t₁','mises à jour',mauve)+
    jour(243,110,'t₂','mises à jour',mauve)+jour(348,110,'t₃','nouvelle image',menthe)+
    j(82,134,82,170,bleu)+fleche(82,170,236,170,bleu)+bo(239,151,129,37,'Installation','puis mises à jour',bleu),
    'Exemple de chronologie : une image n’est pas la branche','Kali branches',[],kali+'general-use/kali-branches/'),
  ka('last-snapshot', 'La branche Kali Last Snapshot', 'Kali Last Snapshot|branche kali-last-snapshot',
    'Une installation branchée sur kali-last-snapshot suit le dernier instantané de publication au lieu des mises à jour continues de kali-rolling. Les marches représentent des changements d’instantané, pas le nombre de correctifs.',
    ln(31,171,392,171,L)+ln(40,165,40,71,L)+p('M42 151H132V127H245V99H328V74H383',ambre,3)+
    p('M42 152l37-10 35-13 33-5 35-13 32-6 33-13 41-6 30-10 37-7 28-7',mauve,1.8)+
    d(132,127,4,ambre)+d(245,99,4,ambre)+d(328,74,4,ambre)+
    note(105,192,'échelle illustrative',154)+q(334,191,'temps →',I,115)+q(86,123,'snapshot',ambre,79),
    'La courbe Rolling est indicative, pas une mesure','Kali branches',[],kali+'general-use/kali-branches/'),
  ka('live-usb', 'Une session live Kali depuis USB', 'clé USB live Kali|session live Kali',
    'Une image live démarre depuis un support amovible. Dans cet exemple, la session lit l’image et écrit les changements ordinaires en mémoire. Le mode live n’écrit pas automatiquement un système sur le disque interne.',
    p('M33 99H87V142H33ZM87 110H112V131H87ZM103 115v10',menthe,2,Z)+q(67,160,'USB live',menthe)+
    fleche(115,119,152,119)+contour(156,68,229,111,mauve)+bo(171,82,101,34,'Image','lecture',bleu)+
    bo(267,127,103,34,'Mémoire','session',ambre)+fleche(257,117,283,126,ambre)+note(271,193,'Disque interne : hors de ce chemin'),
    'Amorcer un système live est distinct de l’installer','Live USB',[],kali+'usb/'),
  ka('somme-image', 'Vérifier l’image de Kali', 'somme SHA256 de Kali|vérification de l’image Kali',
    'La somme calculée sur l’ISO reçue est comparée à une valeur de référence officielle. Une différence indique un problème d’intégrité ; la confiance dans la valeur de référence doit être établie séparément.',
    leaf(36,72,'ISO reçue',bleu)+fleche(77,99,132,99,bleu)+bo(134,80,108,39,'SHA-256','calculée',bleu)+
    bo(118,145,128,39,'Valeur officielle','référence',ambre)+j(244,100,269,123,bleu)+j(248,165,270,125,ambre)+
    d(274,125,6,mauve)+j(279,125,299,91,mauve)+j(279,125,299,155,mauve)+
    signe(325,91,menthe)+croix(325,156,rose)+q(360,95,'égale',menthe,60)+q(363,161,'diffère',rose,61),
    'Comparer avec une référence obtenue de façon sûre','Téléchargement / images et sommes',[],kali+'introduction/download-official-kali-linux-images/'),
  ka('vm-image', 'Image Kali et disque de la VM', 'image de machine virtuelle Kali|disque virtuel Kali',
    'Une image de VM préconfigurée fournit notamment un disque virtuel. L’hyperviseur lui donne de la mémoire et du processeur. Le fichier de disque se situe sur l’hôte ; les fichiers ouverts dans la VM appartiennent au système invité.',
    contour(25,67,369,123,bleu)+bo(38,82,106,34,'Hôte','fichier disque',bleu)+j(147,98,180,127,bleu)+
    contour(179,80,190,92,mauve)+bo(195,89,155,30,'VM Kali','',mauve)+e(232,143,29,15,Z,menthe)+
    q(232,147,'invité',menthe,50)+bo(280,129,73,29,'RAM','',ambre)+note(96,163,'hyperviseur',105),
    'L’hôte fournit des ressources ; l’invité y voit son matériel','Virtualization / images préconstruites',[],kali+'virtualization/'),
  li('architectures', 'x86-64 et ARM : choisir l’image', 'x86-64 et ARM|architectures x86-64 et ARM',
    'Une image contient du code compilé pour une architecture et parfois une plate-forme précise. amd64 est un nom usuel pour x86-64 ; arm64 correspond à AArch64. amd64 ne désigne pas une marque de processeur requise.',
    bo(135,69,150,32,'Image à choisir','',bleu)+j(208,103,104,121,bleu)+j(212,103,316,121,mauve)+
    p('M47 134H163V174H47ZM54 129v-6m13 6v-6m72 6v-6m13 6v-6m-98 51v7m13-7v7m72-7v7m13-7v7',bleu,1.7,Z)+
    p('M257 132H369V181H257ZM265 140H361V173H265ZM250 148h7m-7 16h7m112-16h7m-7 16h7',mauve,1.6,Z)+
    q(104,157,'x86-64 · amd64',bleu,101)+q(314,160,'AArch64 · arm64',mauve,96),
    'Faire correspondre l’image et l’architecture cible','Debian / ports pris en charge',
    [g('x86-64 et ARM|architectures x86-64 et ARM',[34,78,346,107],[103,153,208,105,312,156])],'https://www.debian.org/ports/'),
  li('ouvert', 'Logiciel open source : droits et licence', 'logiciel open source|licence open source',
    'Une licence open source autorise l’étude, la modification et la redistribution selon ses conditions. Voir un code en ligne ne suffit pas à donner ces droits. Les obligations varient avec la licence réellement choisie.',
    leaf(36,99,'Code',bleu)+fleche(76,120,133,120,bleu)+bo(135,91,135,59,'Licence','conditions écrites',ambre)+
    j(271,120,285,84,ambre)+j(271,120,285,163,ambre)+
    bo(288,67,107,31,'Étudier','',menthe)+bo(289,106,106,31,'Modifier','',menthe)+bo(288,145,107,35,'Redistribuer','',menthe)+
    d(284,120,3,ambre)+note(207,194,'Les obligations se vérifient avant de republier'),
    'Source visible ≠ permission implicite de redistribution','Open Source Definition',
    [g('logiciel open source|licence open source',[29,65,369,125],[70,120,203,120,336,120]),g('redistribution|redistribuer',[285,145,111,38])],'https://opensource.org/osd'),
  li('noyau-distribution', 'Noyau et distribution GNU/Linux', 'noyau et distribution Linux|noyau d’une distribution Linux',
    'Le noyau fournit notamment l’ordonnancement et les pilotes. Une distribution assemble une version de noyau avec outils, bibliothèques, paquets et procédures de maintenance.',
    contour(39,69,344,126,bleu)+q(207,86,'Distribution',bleu,263,15)+bo(54,99,88,28,'Outils','',mauve)+bo(157,99,101,28,'Bibliothèques','',mauve)+bo(273,99,93,28,'Paquets','',mauve)+
    p('M99 128v9h213v-9M208 128v20',menthe,1.8)+bo(132,145,154,27,'Noyau Linux','',menthe)+q(210,188,'Matériel',ambre,222),
    'Un système distribué assemble plusieurs couches','Debian FAQ / le projet et le système',[],'https://www.debian.org/doc/manuals/debian-faq/'),
  li('firmware-noyau', 'Du micrologiciel au noyau', 'chaîne de démarrage Linux|amorce Linux et noyau',
    'Lors d’un démarrage UEFI typique, le micrologiciel sélectionne un chargeur. Celui-ci charge le noyau et éventuellement un initramfs ; la mise en route des services vient après le noyau.',
    bo(28,78,100,35,'UEFI','',ambre)+fleche(131,95,162,95,ambre)+bo(164,75,104,42,'Chargeur','sélection',bleu)+
    fleche(271,96,310,96,bleu)+bo(312,78,80,34,'Noyau','',menthe)+p('M351 114v40H245',menthe,1.8)+
    bo(122,135,119,39,'Services','espace utilisateur',mauve)+p('M312 113v26h-45',mauve,1.4)+q(296,172,'initramfs si utilisé',S,128),
    'Schéma d’un démarrage UEFI typique','ArchWiki / Arch boot process',[],'https://wiki.archlinux.org/title/Arch_boot_process'),
  li('systeme-live', 'Image live, installation et persistance', 'persistance d’un système live|stockage persistant live',
    'Un système live peut superposer une écriture temporaire à son image en lecture. Quand une zone de persistance est prise en charge et configurée, certains changements peuvent être retrouvés au redémarrage.',
    bo(44,147,332,34,'Image live','base en lecture',bleu)+bo(53,101,130,33,'Mémoire','session seule',ambre)+
    bo(225,90,142,44,'Zone persistante','changements retenus',menthe)+j(118,136,118,147,ambre)+j(294,135,294,147,menthe)+
    p('M60 86h123m42-13h142',mauve,1.6)+q(117,78,'option A',ambre,100)+q(296,70,'option B',menthe,100),
    'Persistance et installation restent deux choses distinctes','Debian Live Manual / persistence',[],'https://live-team.pages.debian.net/live-manual/html/live-manual/index.en.html'),
  tx('paquet-archive', 'Un paquet compilé pour Termux', 'paquet compilé pour Termux|paquet Android Termux',
    'Les paquets du dépôt Termux sont adaptés à Android et à l’environnement Termux. Un paquet d’une distribution GNU/Linux n’est pas interchangeable avec eux, même si le processeur utilise le même jeu d’instructions.',
    bo(24,71,119,39,'Sources','projet amont',bleu)+bo(24,143,119,39,'Recette','réglages Termux',ambre)+
    j(146,90,172,120,bleu)+j(146,162,172,120,ambre)+crochets(180,93,92,53,menthe)+q(224,122,'Compilation',menthe,84)+
    fleche(276,120,314,120,menthe)+leaf(331,96,'Paquet .deb',menthe),
    'Architecture seule ≠ contrat d’exécution Android','Termux Packages / build environment',[],td),
  tx('android-bionic', 'Bionic : la libc d’Android', 'libc Bionic d’Android|Bionic dans Termux',
    'Bionic est la bibliothèque C utilisée par Android. Un programme Termux compilé pour Android vise cette interface, alors qu’un exécutable Debian ordinaire vise souvent glibc. Le suffixe ARM64 n’efface pas cette différence.',
    bo(26,72,151,36,'Exécutable Termux','Android',menthe)+bo(244,72,151,36,'Exécutable Debian','GNU/Linux',bleu)+
    fleche(102,110,102,134,menthe)+fleche(320,110,320,134,bleu)+bo(43,135,121,42,'Bionic','libc Android',menthe)+
    bo(260,135,121,42,'glibc','libc GNU',bleu)+croix(210,138,rose)+note(210,192,'Même ISA possible, ABI et chargeur différents'),
    'Le chargeur et les bibliothèques doivent correspondre','Android bionic',[],'https://github.com/aosp-mirror/platform_bionic'),
  tx('proot-distro', 'PRoot Distro : espace Linux dans Termux', 'PRoot Distro dans Termux|proot-distro Debian',
    'PRoot Distro peut installer un espace utilisateur Linux dans Termux. Le dessin distingue les fichiers de cet espace du noyau Android partagé : ce n’est ni une VM qui démarre son noyau ni un accès root sur Android.',
    contour(25,67,367,128,bleu)+q(82,84,'Android',bleu,102)+bo(44,164,327,23,'Noyau Android partagé','',bleu)+
    contour(125,72,245,77,menthe)+q(166,91,'Termux',menthe,75)+bo(211,92,145,39,'PRoot Distro','fichiers et outils',ambre)+
    j(284,132,284,161,menthe)+fleche(98,109,202,109,menthe)+d(99,109,4,menthe),
    'Un espace utilisateur, pas un second noyau','PRoot Distro / README',[], 'https://github.com/termux/proot-distro'),
  tx('api-android', 'Termux:API et ses deux côtés', 'module Termux API|pont Termux API',
    'Le paquet client expose des commandes dans le terminal. L’application complémentaire Termux:API relaie leurs demandes vers Android, avec les permissions requises. Exemple : lire un état de batterie pris en charge par l’appareil.',
    bo(26,89,111,50,'Terminal','client',menthe)+bo(155,100,111,55,'Extension','Termux:API',bleu)+
    p('M276 79H384V163H276ZM299 94h62v44h-62zM310 116h21m8 0h12',ambre,1.7,Z)+
    q(329,155,'Android',ambre,101)+fleche(139,112,153,112,menthe)+fleche(268,123,275,123,bleu)+
    p('M347 166v15H85v-41',menthe,1.6)+note(209,194,'La réponse revient au terminal'),
    'Le paquet client ne tient pas lieu de permission Android','Termux:API / README',[],'https://github.com/termux/termux-api'),
  tx('services', 'Superviser un service dans Termux', 'Termux services et runit|supervision termux-services',
    'Le paquet termux-services s’appuie sur runit. Le superviseur peut relancer un service actif qui s’arrête ; le système Android garde la maîtrise du processus Termux. Le schéma n’implique pas une disponibilité permanente.',
    bo(124,68,172,32,'Superviseur runit','',menthe)+p('M210 101v17H91v18M210 118H332v18',menthe,1.8)+
    bo(33,137,116,39,'Service A','actif',bleu)+bo(274,137,114,39,'Service B','sortie',rose)+
    p('M389 154h8V76h-94m7-5-7 5 7 5',ambre,1.7)+note(202,192,'Relance si le superviseur est lui-même en fonctionnement'),
    'La supervision locale ne remplace pas Android','Termux Services / README',[],'https://github.com/termux/termux-services'),
  tx('mise-a-jour', 'Mettre à jour les paquets Termux', 'mise à jour des paquets Termux|commande pkg upgrade dans Termux',
    'Actualiser les index permet de connaître les nouvelles versions ; appliquer la mise à jour change les paquets réellement installés. Dans cet exemple fictif, la version 2 est proposée avant d’être installée.',
    ln(38,99,383,99,M,2)+jour(69,99,'Index ancien','v1',S)+jour(205,99,'Index actualisé','v2 proposée',bleu)+jour(349,99,'Mise à jour','v2 installée',M)+
    p('M47 147H289v25H369',ambre,2.2)+q(125,169,'Installé : v1',ambre,150)+q(341,193,'v2',menthe,68)+d(288,147,4,ambre),
    'Une proposition n’est pas encore une installation','Termux Package Management',[],td+'/Package-Management'),
  tx('reglages', 'Appliquer termux.properties', 'réglages termux properties|fichier de réglages termux properties',
    'Termux lit les préférences du fichier termux.properties, notamment les touches supplémentaires selon l’option. Recharger les réglages applique les modifications prises en charge à la session ; cela n’installe aucun paquet.',
    leaf(42,82,'properties',ambre)+j(85,104,169,132,ambre)+bo(169,109,101,44,'Relecture','session',menthe)+
    fleche(272,135,295,135,menthe)+contour(296,87,93,89,bleu)+pile(306,97,72,19,['ESC','TAB','CTRL'],[menthe,bleu,mauve]),
    'Le fichier de préférences change un comportement local','Termux terminal / properties',[],termux+'/wiki/Terminal-Settings'),
  tx('source-paquet', 'Identifier le dépôt utilisé dans Termux', 'sélection du dépôt Termux|choix du miroir Termux',
    'L’outil de sélection de miroir change l’endroit où le gestionnaire va lire les index Termux. Dans ce schéma deux miroirs servent le même dépôt ; la machine ne doit pas confondre miroir et dépôt d’une autre distribution.',
    bo(26,101,83,48,'Termux','index APT',menthe)+fleche(113,124,163,124,menthe)+d(167,124,6,menthe)+
    j(173,124,194,89,menthe)+j(173,124,194,160,bleu)+bo(196,72,141,32,'Miroir A','',menthe)+
    bo(223,145,136,33,'Miroir B','',bleu)+p('M339 88h38v73h-16',L,1.6)+q(277,196,'Même dépôt ici',I,166),
    'Le miroir est un point de distribution','Termux mirrors',[],'https://github.com/termux/termux-packages/wiki/Mirrors'),
  tx('espace-app', 'Limiter un script à son espace Termux', 'isolation Android de Termux|permissions d’application Termux',
    'Android attribue un espace et des permissions à l’application Termux. Les programmes qu’elle lance restent soumis à ce contexte. L’exemple montre un fichier privé et une ressource partagée autorisée ; il ne suppose pas un accès à une autre application.',
    contour(22,69,182,119,menthe)+q(86,86,'Termux',menthe,130)+leaf(57,102,'privé',bleu)+bo(114,112,68,36,'Script','',menthe)+
    j(184,129,221,103,menthe)+bo(223,79,169,44,'Ressource partagée','accès accordé',ambre)+
    contour(223,139,169,50,rose)+q(321,169,'Autre application',rose,116)+croix(245,165,rose),
    'Le processus lancé ne gagne pas de nouvelles permissions','Android application sandbox',[],'https://source.android.com/docs/security/app-sandbox'),
  de('branches', 'Debian stable, testing, unstable', 'branches stable testing unstable de Debian|branches de publication Debian',
    'Un paquet évolue d’abord dans unstable, puis peut migrer vers testing en respectant les conditions de transition. Une publication stable correspond à un état publié de Debian, pas à chaque migration de paquet.',
    dossier(30,94,rose)+q(58,151,'unstable',rose)+fleche(88,113,142,113,rose)+d(154,113,5,ambre)+
    p('M159 112h40l16-24h31m-47 24 16 32h47',ambre,1.9)+bo(249,68,144,37,'testing','migration',ambre)+
    bo(264,129,129,43,'attente','conditions restantes',bleu)+note(185,191,'Stable : publication issue de la branche préparée'),
    'La migration n’a pas lieu pour tous les paquets à la fois','Debian releases',[],'https://www.debian.org/releases/'),
  de('sources-deb822', 'Une source APT au format deb822', 'source APT deb822|fichier sources deb822 de Debian',
    'Un fichier .sources peut décrire une source avec des champs, par exemple Types, URIs, Suites, Components et Signed-By. La fiche situe chacun, sans donner un dépôt à ajouter à la machine.',
    contour(29,66,157,128,bleu)+q(105,81,'exemple.sources',bleu,140)+
    ['Types','URIs','Suites','Components','Signed-By'].map((s,i)=>textL(47,102+18*i,s,i===4?ambre:I)).join('')+
    j(105,117,239,117,menthe)+j(122,152,274,153,bleu)+j(124,174,234,174,ambre)+
    bo(241,103,145,27,'Adresse du dépôt','',menthe)+bo(277,139,111,26,'Composant','',bleu)+
    q(285,178,'Clé associée',ambre,94),
    'Une strophe sépare dépôt, distribution, composant et clé','sources.list(5)',[],'https://manpages.debian.org/stable/apt/sources.list.5.en.html'),
  de('apt-dpkg', 'Ce qu’APT délègue à dpkg', 'APT et dpkg sur Debian|APT résout puis dpkg installe',
    'APT raisonne avec ses index et les dépendances. dpkg gère notamment le dépaquetage et la configuration locale. Lui donner un fichier .deb seul ne revient pas à lui demander de résoudre un ensemble de dépendances en réseau.',
    dossier(34,71,bleu)+q(61,124,'Index',bleu)+p('M88 89h33v31h16',bleu,1.8)+bo(141,97,92,46,'APT','résolution',menthe)+
    fleche(235,119,266,119,menthe)+bo(269,90,119,59,'dpkg','dépaqueter',ambre)+fleche(329,152,329,173,ambre)+
    q(329,190,'État local',ambre,142)+bo(33,144,122,35,'Archives .deb','',bleu),
    'Résoudre les dépendances puis appliquer localement','Debian Reference / gestion des paquets'),
  de('automatique-manuel', 'Marquage APT manuel ou automatique', 'marquage manuel des paquets APT|paquet automatique APT',
    'Un paquet demandé directement peut être marqué manuel ; ses dépendances sont souvent marquées automatiques. Dans le graphe, B reste utile tant qu’A ou C en dépend. Le marquage est distinct de l’état installé.',
    bo(26,73,118,34,'A','manuel',bleu)+bo(27,142,118,35,'C','manuel',bleu)+
    j(146,90,210,121,bleu)+j(146,160,210,121,bleu)+fleche(210,121,224,121,menthe)+
    bo(228,100,158,50,'B','automatique',menthe)+note(209,193,'B partagé : deux parents directs dans l’exemple'),
    'Le marquage ne veut pas dire que le paquet va être supprimé','apt-mark(8)',[],'https://manpages.debian.org/stable/apt/apt-mark.8.en.html'),
  de('apt-hold', 'Bloquer une mise à jour avec le marquage hold', 'marquage hold APT|paquet Debian en attente hold',
    'Un paquet marqué hold est normalement gardé à sa version actuelle lors des opérations automatiques. Le mettre en attente ne supprime pas les versions des dépôts et n’applique aucun correctif à lui seul.',
    bo(30,84,145,49,'Installé','version 3',menthe)+bo(248,83,145,49,'Candidat','version 4',bleu)+
    ln(178,111,242,111,ambre,2.5)+p('M209 86v52m-7-47h14m-14 42h14',rose,3)+
    bo(123,152,176,30,'Marquage : hold','',ambre)+ln(210,139,210,151,ambre),
    'Vérifier et retirer le blocage quand il n’est plus voulu','apt-mark(8)',[],'https://manpages.debian.org/stable/apt/apt-mark.8.en.html'),
  de('release-signature', 'La chaîne de confiance d’un dépôt APT', 'signature du dépôt Debian|fichier InRelease de Debian',
    'APT vérifie la signature des métadonnées Release. Les sommes des index figurent dans ces métadonnées, et les index référencent les sommes des paquets. Chaque flèche est une vérification d’intégrité différente.',
    bo(25,71,123,36,'Clé de confiance','',ambre)+fleche(150,90,183,90,ambre)+bo(186,71,164,38,'InRelease','signé',menthe)+
    j(270,110,270,132,menthe)+bo(213,134,114,30,'Index Packages','',bleu)+fleche(271,165,271,181,bleu)+
    d(271,185,4,bleu)+q(319,190,'archive .deb',bleu,96)+note(83,149,'Étapes distinctes',117),
    'La signature relie la clé aux métadonnées du dépôt','apt-secure(8)',[],'https://manpages.debian.org/stable/apt/apt-secure.8.en.html'),
  de('backports', 'Debian Backports pour stable', 'Debian Backports|paquets backports Debian',
    'Les backports reprennent des versions plus récentes adaptées à stable. Une fiche ne recommande pas de brancher une installation stable sur testing pour les obtenir. Le courant principal stable continue sur sa propre ligne.',
    bo(28,68,174,41,'testing','version plus récente',bleu)+j(116,111,116,135,bleu)+bo(45,137,132,43,'Reconstruction','contre stable',ambre)+
    fleche(179,155,231,155,ambre)+bo(235,134,160,46,'stable-backports','canal distinct',menthe)+
    p('M217 98 H391',L,2)+q(306,85,'stable : ligne principale',I,173)+d(345,98,4,bleu),
    'Retour adapté à stable, pas échange des branches','Debian Backports / instructions',[],'https://backports.debian.org/Instructions/'),
  de('archive-securite', 'Canal de sécurité de Debian stable', 'dépôt de sécurité Debian|canal Debian Security',
    'Les mises à jour de sécurité pour une version Debian prise en charge ont un canal dédié. L’avis indique la version corrigée. La fiche compare deux versions fictives, indépendamment du calendrier des images ISO.',
    bo(26,78,125,46,'Avis Debian','version corrigée',ambre)+fleche(152,102,196,102,ambre)+
    bo(199,68,183,55,'Canal de sécurité','version 1.2-3+deb12u1',menthe)+
    j(291,125,291,147,menthe)+bo(230,149,153,37,'Téléchargement','via APT',bleu)+
    q(105,167,'Version avant : 1.2-3',S,174),
    'Le numéro est fictif, le rôle du canal est réel','Debian Security',[],'https://www.debian.org/security/'),
  de('reconstruction', 'Paquet source et paquets binaires Debian', 'paquet source Debian|paquets source et binaires Debian',
    'Un paquet source Debian décrit ce qui doit être construit, avec les sources et l’empaquetage. Il peut produire plusieurs paquets binaires. Ici un outil et son paquet de documentation partagent la même source.',
    leaf(33,68,'source',bleu)+fleche(77,94,129,94,bleu)+bo(133,72,139,43,'Construction','recette et sources',ambre)+
    j(273,93,295,75,ambre)+j(273,93,295,155,ambre)+q(344,78,'outils.deb',menthe,100)+
    contour(300,88,88,30,menthe)+contour(300,129,88,27,bleu)+q(343,147,'docs.deb',bleu,84)+
    ln(31,176,387,176,L)+note(207,196,'Un même paquet source peut alimenter plusieurs sorties'),
    'Exemple d’empaquetage, sans imposer un nombre de sorties','Debian Policy / source packages',[],'https://www.debian.org/doc/debian-policy/ch-source.html'),
  ub('lts-intermediaire', 'Ubuntu LTS et versions intermédiaires', 'Ubuntu LTS et version intermédiaire|cycle de publication Ubuntu',
    'Ubuntu publie des versions intermédiaires et des versions LTS. Les LTS ont une période de maintenance standard plus longue. Le dessin représente un cycle schématique, pas une promesse de durée pour tous les paquets.',
    ln(32,99,388,99,L,2)+jour(71,99,'année A','LTS',ambre)+jour(174,99,'après','intermédiaire',bleu)+
    jour(266,99,'après','intermédiaire',bleu)+jour(355,99,'année B','LTS',ambre)+
    ln(70,152,369,152,ambre,4)+ln(174,173,221,173,bleu,4)+ln(266,184,307,184,bleu,4)+
    d(369,152,4,ambre)+note(118,171,'durée relative',100),
    'Le cycle et le périmètre de support restent à vérifier','Ubuntu release cycle',[],'https://ubuntu.com/about/release-cycle'),
  ub('snap-deb', 'Snap et paquet deb sur Ubuntu', 'paquets Snap et deb Ubuntu|Snap et APT sur Ubuntu',
    'APT gère les paquets deb et leurs dépendances. Snap utilise snapd pour des paquets au format snap et leur cycle de rafraîchissement. Ces mécanismes peuvent cohabiter sur une même machine.',
    bo(28,72,166,34,'Logiciel au format deb','',bleu)+bo(225,72,166,34,'Logiciel au format snap','',ambre)+
    p('M62 109v26h100v-26M250 108v24h119v-24',L,1.6)+bo(58,133,97,31,'APT / dpkg','',bleu)+
    bo(250,137,125,37,'snapd','rafraîchissement',ambre)+note(206,195,'Deux formats ; deux mécanismes de gestion'),
    'Une application peut exister sous les deux formats','Ubuntu Server / package management',[],ubuntu+'how-to/software/package-management/'),
  ub('autoinstall', 'Plan d’installation Ubuntu autoinstall', 'Ubuntu autoinstall|configuration autoinstall Ubuntu',
    'Une configuration autoinstall décrit les choix de l’installateur Ubuntu. Dans cet exemple on distingue valider le YAML, vérifier la cible et lancer une installation sur une machine dédiée. Il ne faut pas réutiliser un plan de stockage à l’aveugle.',
    leaf(34,94,'YAML',bleu)+fleche(76,111,117,111,bleu)+bo(119,90,106,44,'Validation','structure',menthe)+
    fleche(227,112,249,112,menthe)+p('M253 111l33-28 33 28-33 28z',ambre,1.6,Z)+q(285,115,'Cible ?',ambre,48)+
    j(288,139,288,161,ambre)+fleche(288,161,326,161,ambre)+bo(329,144,65,36,'Installer','',menthe)+
    p('M287 82v-12h80',rose,1.6)+q(365,81,'arrêt',rose,40),
    'Vérifier la machine et le disque avant d’appliquer','Subiquity / Autoinstall',[],'https://canonical-subiquity.readthedocs-hosted.com/en/latest/intro-to-autoinstall.html'),
  ub('mise-a-niveau', 'Mise à niveau de version Ubuntu', 'mise à niveau de version Ubuntu|migration Ubuntu vers une nouvelle version',
    'Une mise à niveau de version change le système d’une publication à une autre selon un chemin pris en charge. Elle est distincte d’une mise à jour ordinaire des paquets de la publication courante.',
    contour(27,71,146,112,bleu)+q(100,90,'Version A',bleu,133)+pile(43,104,115,21,['Paquets A','Données','Réglages'],[bleu,menthe,mauve])+
    contour(256,73,136,111,ambre)+q(324,92,'Version B',ambre,120)+pile(269,105,109,20,['Paquets B','Données','Réglages'],[ambre,menthe,mauve])+
    fleche(176,120,253,120,ambre)+q(215,107,'migration',ambre,74),
    'Faire une sauvegarde et vérifier le chemin de mise à niveau','Ubuntu Server / upgrade your release',[],ubuntu+'how-to/software/upgrade-your-release/'),
  ub('cloud-init', 'Initialisation cloud-init sur Ubuntu', 'Ubuntu cloud-init|premier démarrage Ubuntu avec cloud-init',
    'Au démarrage d’une instance, cloud-init lit les données de la source prévue pour appliquer une configuration. Certaines étapes sont propres au premier lancement ; d’autres peuvent être répétées selon le module.',
    dossier(31,75,bleu)+q(58,130,'Données',bleu)+j(87,94,123,119,bleu)+bo(125,98,125,46,'cloud-init','instance',ambre)+
    j(251,121,279,87,ambre)+j(251,121,279,155,ambre)+bo(282,71,110,32,'Premier boot','',menthe)+
    bo(299,139,93,34,'Au besoin','',mauve)+note(182,191,'Selon les modules configurés'),
    'La fréquence d’exécution dépend du module','cloud-init / boot stages',[],'https://docs.cloud-init.io/en/latest/explanation/boot.html'),
  ub('maj-automatiques', 'Mises à jour de sécurité automatiques', 'mises à jour automatiques Ubuntu|unattended-upgrades sur Ubuntu',
    'Sur une configuration Ubuntu, unattended-upgrades peut appliquer automatiquement les mises à jour correspondant aux origines autorisées. Le graphique sépare vérifier une proposition, l’appliquer et observer le journal.',
    bo(27,74,118,45,'Planification','exécution locale',bleu)+fleche(148,96,178,96,bleu)+
    p('M180 96l46-29 46 29-46 29z',ambre,1.7,Z)+q(227,100,'Origine ?',ambre,67)+
    fleche(273,96,299,96,menthe)+bo(301,75,95,44,'Appliquer','si autorisée',menthe)+
    j(225,126,225,166,rose)+q(175,177,'exclue',rose,91)+j(349,121,349,168,menthe)+note(317,192,'journal du résultat',157),
    'Le journal permet de vérifier la décision réelle','Ubuntu Server / automatic updates',[],ubuntu+'how-to/software/automatic-updates/'),
  gi('depot', 'Un dépôt GitHub et son clone local', 'dépôt GitHub|repository GitHub',
    'Le dépôt hébergé et la copie locale sont deux espaces distincts. Cloner copie l’historique et les références suivies. Les changements locaux ne deviennent visibles dans le dépôt distant qu’après un envoi accepté.',
    contour(25,68,150,117,bleu)+q(101,86,'Machine locale',bleu,134)+contour(245,68,151,117,mauve)+q(320,85,'Dépôt GitHub',mauve,142)+
    ln(53,122,151,122,bleu,2)+ln(268,122,363,122,mauve,2)+[59,103,145,273,313,356].map((x,i)=>d(x,122,5,i<3?bleu:mauve)).join('')+
    fleche(244,102,177,102,bleu)+fleche(176,151,244,151,menthe)+q(210,92,'clone',bleu,66)+q(210,169,'push',menthe,64),
    'Local et hébergé : deux états que Git synchronise','GitHub / cloner un dépôt',
    [g('dépôt GitHub|repository GitHub',[24,67,372,119],[319,103,209,103,95,103]),g('changements locaux|envoi accepté',[51,130,314,49])],gh+'repositories/creating-and-managing-repositories/cloning-a-repository'),
  gi('fork-depot', 'Fork, copie locale et dépôt amont', 'fork GitHub|fork d’un dépôt GitHub',
    'Un fork est un dépôt hébergé distinct relié à son amont. Une copie locale peut pointer vers le fork et l’amont avec des remotes différents. Aucun synchronisme permanent n’est supposé.',
    bo(111,68,198,36,'Amont','dépôt de référence',ambre)+p('M210 105v20H111v16M210 125h104v16',ambre,1.7)+
    bo(29,144,163,41,'Fork GitHub','dépôt hébergé',mauve)+bo(233,144,160,41,'Clone local','copie de travail',bleu)+
    fleche(231,165,195,165,menthe)+q(213,200,'Le fork peut avoir ses propres branches',I,371),
    'Fork et clone ne désignent pas le même objet','GitHub / à propos des forks',[],gh+'pull-requests/collaborating-with-pull-requests/working-with-forks/about-forks'),
  gi('pr', 'Comparer une branche dans une pull request', 'pull request GitHub|revue de pull request',
    'Une pull request compare une branche source à une branche de base. Les changements restent proposés jusqu’à une intégration acceptée. Un commentaire ou un contrôle réussi ne les inscrit pas à lui seul dans la base.',
    ln(31,151,383,151,bleu,3)+p('M96 151l56-47h173',menthe,2.5)+
    [48,96,242,371].map(x=>d(x,151,4.9,bleu)).join('')+[153,214,303].map(x=>d(x,104,4.9,menthe)).join('')+
    q(241,87,'branche source',menthe,152)+q(234,173,'branche de base',bleu,151)+fleche(302,109,320,145,ambre)+q(351,101,'diff',ambre,55),
    'Les deux branches restent distinctes pendant la revue','GitHub / à propos des pull requests',[],gh+'pull-requests/collaborating-with-pull-requests/proposing-changes-to-your-work-with-pull-requests/about-pull-requests'),
  gi('checks-requis', 'Contrôles requis avant fusion GitHub', 'contrôles requis GitHub|checks obligatoires GitHub',
    'Une règle de branche peut demander certains résultats de contrôles avant la fusion. Dans le dessin, les tests sont verts mais un contrôle manque encore ; la porte correspond à la règle, pas au seul test unitaire.',
    bo(28,76,134,41,'Tests','réussis',menthe)+bo(29,142,133,43,'Second contrôle','attendu',ambre)+
    j(165,97,199,126,menthe)+j(165,163,199,126,ambre)+p('M205 127l41-40 41 40-41 40z',ambre,1.8,Z)+q(246,131,'Tous ?',ambre,68)+
    ln(290,128,342,128,L,2)+croix(335,128,rose)+q(358,154,'fusion',S,75),
    'Un contrôle manquant peut bloquer l’intégration','GitHub / branches protégées',[],gh+'repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches'),
  gi('actions', 'GitHub Actions : événement, workflow et jobs', 'GitHub Actions|workflow GitHub Actions',
    'Un événement autorisé peut créer une exécution. Les jobs déclarés peuvent s’exécuter en parallèle ou avec des dépendances. Chaque job contient ses propres étapes. Ici une vérification de style et une compilation sont indépendantes.',
    bo(24,101,93,39,'Événement','push',bleu)+fleche(119,122,153,122,bleu)+d(161,122,5,menthe)+
    j(164,122,192,85,menthe)+j(164,122,192,155,menthe)+bo(194,67,114,36,'Job style','',menthe)+
    bo(194,139,114,36,'Job build','',ambre)+d(324,84,3,menthe)+d(344,84,3,menthe)+ln(308,84,346,84,menthe)+
    ln(310,157,387,157,ambre)+[326,350,382].map(x=>d(x,157,3,ambre)).join('')+note(211,197,'Un workflow, deux branches de jobs, cinq étapes fictives'),
    'Lire le graphe des jobs, puis les étapes d’un job','GitHub Actions / comprendre',[],gh+'actions/get-started/understand-github-actions'),
  gi('actions-matrice', 'Matrice de versions dans GitHub Actions', 'matrice GitHub Actions|jobs en matrice GitHub',
    'Une stratégie de matrice peut exécuter le même job avec plusieurs combinaisons. Dans cette matrice fictive, deux systèmes et trois versions donnent six combinaisons avant les règles include ou exclude.',
    ['A','B'].map((s,i)=>q(62,113+i*40,`Système ${s}`,bleu,84)).join('')+
    [20,22,24].map((v,i)=>q(156+i*84,80,`v${v}`,ambre,74)+[0,1].map(j0=>bo(119+i*84,91+j0*42,75,31,`${j0?'B':'A'} × ${v}`,'',j0?bleu:menthe)).join('')).join('')+
    crochets(110,86,258,84,bleu)+note(213,193,'2 × 3 = 6 combinaisons dans cet exemple'),
    'Les exclusions ou ajouts peuvent changer le total','GitHub Actions / matrices de jobs',[],gh+'actions/using-jobs/using-a-matrix-for-your-jobs'),
  gi('artefact-cache', 'Artefact et cache de workflow GitHub', 'artefact et cache GitHub Actions|artefact de workflow GitHub',
    'Un artefact conserve une sortie à consulter ou transférer entre jobs. Un cache vise à réutiliser des données reconstituables, par exemple des dépendances, avec une clé. La réussite du build ne devrait pas dépendre de la présence d’un cache.',
    bo(29,94,105,44,'Job','build',menthe)+bo(230,74,159,36,'Artefact','rapport ou binaire',bleu)+bo(230,145,159,36,'Cache','dépendances',ambre)+
    fleche(138,111,227,92,bleu)+fleche(226,159,138,133,ambre)+p('M138 140q47 43 88 31',ambre,1.6)+
    note(78,186,'Clé côté cache',128),
    'Sortie à conserver ≠ données à réutiliser','GitHub Actions / artefacts et cache',[],gh+'actions/using-workflows/storing-workflow-data-as-artifacts'),
  gi('actions-needs', 'Une dépendance needs entre jobs', 'dépendance needs GitHub Actions|ordre des jobs GitHub Actions needs',
    'needs impose des dépendances entre jobs du workflow. Dans l’exemple, le paquet de test peut être fabriqué après compilation, puis vérifié quand les tests et l’empaquetage ont réussi. Les conditions peuvent modifier ce comportement.',
    bo(25,107,93,36,'Compiler','',bleu)+j(120,125,149,86,menthe)+j(120,125,149,163,menthe)+
    bo(151,68,109,37,'Tests','',menthe)+bo(151,145,109,39,'Paquet','',ambre)+
    j(263,87,284,126,menthe)+j(263,164,284,126,ambre)+fleche(284,126,306,126,menthe)+bo(309,104,84,42,'Contrôler','',mauve),
    'Le dernier job attend deux résultats dans cet exemple','GitHub Actions / workflow syntax',[],gh+'actions/writing-workflows/workflow-syntax-for-github-actions'),
  gi('tag-release', 'Une GitHub Release et son tag', 'tag et release GitHub|publication release GitHub',
    'Un tag repère un état Git. La publication GitHub associe à un tag des notes et éventuellement des fichiers. Retirer un fichier publié n’est pas la même opération que changer l’historique du code.',
    ln(30,142,265,142,bleu,2.8)+[46,98,161,224].map(x=>d(x,142,4.8,bleu)).join('')+
    p('M161 135l19-23h46V91h-51l-14 14z',ambre,1.8,Z)+q(198,106,'v1.2.0',ambre,47)+
    fleche(229,102,264,102,ambre)+contour(268,66,125,105,menthe)+q(331,86,'Release',menthe,101,14)+
    q(331,115,'Notes',I,101)+q(331,145,'Fichiers',I,101),
    'Le tag ancre la release ; les notes expliquent le changement','GitHub / à propos des releases',[],gh+'repositories/releasing-projects-on-github/about-releases'),
  gi('readme', 'README du dépôt GitHub', 'README de dépôt GitHub|fichier README GitHub',
    'Un README explique le but du projet, le démarrage et les liens utiles. GitHub peut l’afficher sur la page du dépôt. L’exemple relie trois sections à leurs publics, pas à des commandes lancées automatiquement.',
    contour(29,67,164,125,bleu)+q(109,85,'README.md',bleu,143,14)+
    pile(43,94,136,25,['But','Démarrage','Contribuer'],[bleu,menthe,ambre])+
    fleche(197,108,248,86,bleu)+fleche(197,138,258,133,menthe)+fleche(197,168,243,180,ambre)+
    q(309,86,'Visiteur',bleu,128)+q(327,135,'Utilisateur',menthe,123)+q(307,184,'Contributeur',ambre,134),
    'Des indications lues par une personne, pas par le lanceur','GitHub / à propos des README',[],gh+'repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-readmes'),
  gi('issue-liens', 'Relier une issue GitHub à un changement', 'issue GitHub liée à une pull request|ticket GitHub et pull request',
    'Une issue peut décrire un besoin ou un défaut. Une pull request propose le changement ; lier les deux garde la trace de la décision. Une fermeture automatique éventuelle suit les règles de la branche cible.',
    bo(28,73,114,50,'Issue #8','besoin',ambre)+bo(138,142,128,43,'PR #16','proposition',bleu)+
    p('M87 126v38h49',ambre,1.8)+fleche(269,161,312,105,menthe)+bo(274,70,119,34,'Fusion','',menthe)+
    p('M273 84H177v13h-32',menthe,1.6)+q(204,113,'lien de suivi',menthe,109),
    'Une demande, une proposition puis une décision','GitHub / lier une PR à une issue',[],gh+'issues/tracking-your-work-with-issues/using-issues/linking-a-pull-request-to-an-issue'),
  gi('codeowners', 'CODEOWNERS et demande de revue', 'fichier CODEOWNERS GitHub|revue CODEOWNERS GitHub',
    'CODEOWNERS associe des motifs de chemins à des responsables. Lorsqu’une pull request touche des fichiers correspondants, des demandes de revue peuvent être adressées aux personnes désignées. Exiger cette revue relève d’une règle séparée.',
    contour(25,64,195,127,bleu)+q(121,84,'Chemins modifiés',bleu,172)+
    pile(39,99,167,23,['docs/guide.md','src/main.js','docs/images/logo.svg'],[bleu,menthe,bleu])+
    j(221,110,255,104,bleu)+j(221,166,255,104,bleu)+j(221,139,281,153,menthe)+
    bo(258,86,133,36,'Équipe docs','',bleu)+bo(284,132,108,43,'Équipe code','',menthe),
    'Des chemins vers leurs responsables de revue','GitHub / about code owners',[],gh+'repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-code-owners'),
  gi('pages-statiques', 'Publication statique avec GitHub Pages', 'site GitHub Pages|publication GitHub Pages',
    'GitHub Pages sert des fichiers d’un site statique à partir d’une source ou d’un workflow configuré. Un fichier HTML peut appeler un service externe, mais Pages ne lance pas un serveur d’application pour chaque visite.',
    leaf(31,87,'Sources',bleu)+fleche(76,111,112,111,bleu)+contour(115,69,141,116,menthe)+q(186,86,'Sortie publiée',menthe,126)+
    pile(129,98,112,22,['index.html','style.css','images/'],[menthe,bleu,mauve])+fleche(259,116,291,116,menthe)+
    p('M297 87h90v70h-90zM297 104h90M312 96h4m8 0h4',bleu,1.6,Z)+q(342,135,'Navigateur',bleu,84),
    'Publier des fichiers est distinct d’exécuter un serveur','GitHub / à propos de Pages',[],gh+'pages/getting-started-with-github-pages/about-github-pages'),
  sc('pipe-fd', 'Un pipeline et ses deux flux', 'sortie erreur dans un pipeline shell|flux stderr dans un tube shell',
    'Le tube relie normalement la sortie standard de gauche à l’entrée standard de droite. Le flux d’erreur reste distinct sauf redirection explicite. Sur le dessin, une donnée traverse le tube, un diagnostic prend un autre chemin.',
    bo(27,90,116,41,'Commande A','',bleu)+bo(272,90,119,41,'Commande B','',menthe)+
    p('M147 104H267m-120 15h120',menthe,2.4)+fleche(163,112,251,112,menthe)+q(208,92,'stdout → stdin',menthe,135)+
    j(85,134,85,168,rose)+fleche(85,168,239,168,rose)+q(295,174,'stderr → écran',rose,132),
    'Un tube ordinaire ne mélange pas automatiquement les flux','Shell command language / pipelines'),
  sc('sh-bash', 'Le shebang choisit un interpréteur', 'shebang d’un script shell|interpréteur du shebang',
    'Sur les systèmes qui interprètent le shebang, la première ligne indique l’interpréteur à lancer pour un fichier exécutable. Invoquer explicitement sh avec le fichier suit un autre chemin. Les extensions Bash ne deviennent pas portables pour autant.',
    contour(25,69,150,118,bleu)+q(98,86,'script.sh',bleu,123)+textL(38,111,'#!/…/bash',menthe)+textL(38,139,'corps du script',I)+
    j(176,105,224,87,menthe)+bo(227,67,166,48,'Exécution directe','bash indiqué',menthe)+
    j(176,149,222,160,ambre)+bo(224,135,167,54,'Appel explicite','interpréteur choisi',ambre),
    'Le fichier n’impose pas son shebang à un interpréteur déjà lancé','execve(2)',[],'https://man7.org/linux/man-pages/man2/execve.2.html'),
  sc('code-sortie', 'Code de sortie et résultat écrit', 'code de sortie d’un script shell|statut de retour du script shell',
    'Le statut de sortie porte une information pour le lanceur. Le texte sur la sortie standard est une donnée distincte. Exemple : un programme peut imprimer le nombre 7 et rendre le statut 0 de succès.',
    bo(143,69,133,42,'Programme','exemple',bleu)+j(208,113,99,137,menthe)+j(211,113,319,137,ambre)+
    bo(29,139,140,42,'stdout','« 7 »',menthe)+bo(242,139,151,42,'statut','0 (succès)',ambre)+
    p('M195 171H224m-22-5l15 10',mauve,2),
    'Une valeur imprimée n’est pas le statut du processus','Shell command language / exit status'),
  sc('and-or', 'Court-circuit dans une liste shell', 'court-circuit avec et logique shell|exécution conditionnelle avec double esperluette',
    'Dans A && B, le shell lance B uniquement si A réussit. Quand A échoue, le statut de la liste vient d’A ; sinon, le statut final est celui de B. Les flèches indiquent le choix, pas un tube de données.',
    bo(29,112,75,36,'A','',bleu)+fleche(107,129,140,129,bleu)+p('M142 128l48-31 47 31-47 32z',ambre,1.7,Z)+
    q(190,132,'Succès ?',ambre,68)+j(238,126,260,84,menthe)+bo(261,66,132,35,'Lancer B','',menthe)+
    j(191,161,191,180,rose)+q(292,183,'B non exécuté',rose,157)+ln(192,179,233,179,rose),
    'Condition de lancement et non redirection','Shell command language / AND lists'),
  sc('glob-citation', 'Expansion du glob et guillemets', 'glob du shell entre guillemets|expansion des motifs avant le programme',
    'Dans un dossier contenant a.txt et b.txt, un motif non entre guillemets peut devenir deux arguments. En guillemets, le caractère astérisque reste dans un seul argument. Le dessin fixe le contenu du dossier pour éviter les cas sans correspondance.',
    instr(27,70,102,'Motif','*.txt',ambre)+instr(27,137,102,'Littéral','"*.txt"',bleu)+
    j(132,95,178,105,ambre)+j(132,161,191,161,bleu)+bo(181,90,97,32,'a.txt','',ambre)+bo(286,90,107,32,'b.txt','',ambre)+
    bo(194,145,199,35,'*.txt (un argument)','',bleu)+ln(278,106,284,106,ambre),
    'Le shell prépare les arguments avant de lancer le programme','Shell command language / pattern matching'),
  sc('temp-atomique', 'Remplacer un résultat après validation', 'publication atomique d’un fichier|renommage atomique du résultat',
    'Un script peut écrire et valider un résultat temporaire puis le renommer dans le même système de fichiers. Le lecteur voit l’ancien ou le nouveau nom cible ; cela ne garantit pas à lui seul la durabilité après une coupure.',
    leaf(29,75,'ancien',bleu)+leaf(32,139,'temp',ambre)+fleche(75,168,140,168,ambre)+bo(145,143,114,43,'Valider','temporaire',menthe)+
    p('M263 163h48v-53',menthe,1.8)+fleche(311,110,336,110,menthe)+leaf(340,83,'nouveau',menthe)+
    p('M76 96h62',L,1.6)+q(160,97,'lecture',S,58),
    'Changer le nom cible après avoir produit le résultat','rename(2)',[],'https://man7.org/linux/man-pages/man2/rename.2.html'),
  sc('py-module', 'Point d’entrée d’un script Python', 'garde main d’un script Python|condition name main en Python',
    'Exécuter un fichier comme programme donne à son module le nom __main__. Un import utilise le nom de module. Placer l’appel au point d’entrée derrière la garde permet d’importer les définitions sans déclencher cet appel.',
    bo(26,73,125,41,'Python direct','__main__',menthe)+bo(26,144,125,41,'Import','nom du module',bleu)+
    j(154,95,198,119,menthe)+j(154,165,198,119,bleu)+p('M202 119l29-24 29 24-29 24z',ambre,1.7,Z)+
    q(231,123,'garde',ambre,48)+j(263,115,284,82,menthe)+j(263,128,285,167,bleu)+
    bo(288,66,105,32,'appel main','',menthe)+bo(288,145,104,43,'pas d’appel','par la garde',bleu),
    'Le corps de module n’est pas intégralement ignoré à l’import','Python / __main__',[],'https://docs.python.org/3.13/library/__main__.html'),
  sc('argparse', 'Argument positionnel et option Python', 'arguments de script avec argparse|analyse argparse en Python',
    'argparse peut analyser arguments et options d’un script. L’exemple transforme une entrée et une option d’affichage en deux champs nommés. Une option inconnue suit le chemin d’erreur si le programme utilise parse_args.',
    instr(26,71,124,'Positionnel','notes.txt',bleu)+instr(26,141,124,'Option','--court',ambre)+
    j(151,95,180,121,bleu)+j(151,165,180,121,ambre)+d(183,120,4,menthe)+fleche(188,120,215,120,menthe)+
    contour(218,77,174,97,bleu)+q(301,93,'Paramètres analysés',bleu,155)+
    q(304,121,'fichier : notes.txt',I,148)+q(304,151,'court : True',menthe,148),
    'Exemple fictif : nommer les données avant traitement','Python / argparse',[],'https://docs.python.org/3.13/library/argparse.html'),
  sc('entre-sortie-tri', 'Préparer un tri de nombres en script', 'tri numérique dans un script shell|tri de lignes par valeur numérique',
    'Les chaînes 2 et 10 ne se rangent pas comme les nombres 2 et 10. Un tri numérique traite la valeur du champ ; un tri lexical compare les caractères. L’exemple montre deux lignes dans un contexte de collation simple.',
    bo(25,109,105,39,'Entrée','2 | 10',bleu)+j(132,129,167,85,bleu)+j(132,129,167,161,menthe)+
    q(223,82,'lexical',bleu,94)+q(223,160,'numérique',menthe,94)+
    bo(278,68,112,38,'10 | 2','',bleu)+bo(252,142,138,42,'2 | 10','',menthe)+
    fleche(259,88,275,88,bleu)+fleche(227,166,250,166,menthe),
    'Données identiques, comparaison différente','POSIX sort',[],'https://pubs.opengroup.org/onlinepubs/9799919799/utilities/sort.html'),
  sc('script-idempotent', 'Un script de préparation idempotent', 'script idempotent de préparation|idempotence d’un script local',
    'Relancer un script idempotent avec les mêmes entrées laisse le même état souhaité. Dans l’exemple, créer un dossier absent fait évoluer l’état une fois ; vérifier et garder le dossier existant ne le recrée pas.',
    bo(27,100,129,41,'Absent','état initial',bleu)+fleche(159,120,226,120,menthe)+
    dossier(269,98,menthe)+q(294,155,'présent',menthe,108)+p('M322 122q78 0 56-31t-80-13m11-1-11 1 8 7',ambre,2)+
    q(350,70,'relance',ambre,95)+q(190,102,'création',menthe,69)+note(217,189,'Deux exécutions, un même état final'),
    'Le second passage ne duplique pas ce qui existe déjà','Ansible / idempotence des tâches',[],'https://docs.ansible.com/ansible/latest/playbook_guide/playbooks_intro.html'),
  ka('iso-installation', 'Image Kali Installer ou image live', 'image Kali Installer|installation Kali avec une image Installer',
    'L’image Installer lance un installateur ; l’image live privilégie l’usage d’une session démarrée sur le support. Selon l’image et ses options, une installation peut rester possible depuis un environnement live.',
    leaf(34,70,'Installer',mauve)+leaf(34,134,'Live',bleu)+p('M77 94h41v16h39m-80 47h46v-11h32',mauve,1.8)+
    bo(162,81,128,60,'Installateur','choix de cible',ambre)+bo(162,155,127,38,'Session','sur le support',bleu)+
    j(291,109,330,119,menthe)+e(358,124,25,19,Z,menthe)+q(358,128,'disque',menthe,43),
    'Les deux images n’ont pas le même premier usage','Kali / téléchargement et choix des images',[],kali+'introduction/download-official-kali-linux-images/'),
  ka('arm-images', 'Kali ARM : une image pour la carte', 'image Kali ARM|Kali ARM pour carte compatible',
    'Sur ARM, le démarrage peut dépendre de la carte et de son micrologiciel. La compatibilité du jeu d’instructions ne suffit pas à rendre utilisable une image pour une autre carte. Le schéma compare deux cartes fictives.',
    bo(24,67,118,37,'ARM64','jeu d’instructions',bleu)+j(144,84,181,84,bleu)+j(181,84,181,173,bleu)+
    bo(196,72,91,37,'Carte A','amorçage A',menthe)+bo(192,146,95,37,'Carte B','amorçage B',mauve)+
    ln(183,91,195,91,menthe)+ln(183,163,191,163,mauve)+fleche(290,88,319,88,menthe)+fleche(290,162,319,162,mauve)+
    q(361,92,'image A',menthe,68)+q(361,167,'image B',mauve,68),
    'Choisir l’image par matériel cible, pas juste par architecture','Kali ARM',[],kali+'arm/'),
  ka('instantane-vm', 'Un instantané avant une mise à jour Kali', 'instantané de VM Kali|snapshot avant mise à jour Kali',
    'L’instantané d’une VM fixe un état repris par l’hyperviseur. Revenir dessus fait perdre de la vue courante les modifications plus récentes. Un instantané n’est pas une sauvegarde indépendante de l’hôte.',
    ln(32,125,387,125,L,3)+jour(69,125,'t₀','VM prête',bleu)+jour(177,125,'t₁','instantané',menthe)+jour(323,125,'t₂','mise à jour',ambre)+
    p('M322 110V81H179v25m-5-8 5 8 5-8',mauve,2.2)+q(249,72,'Retour à t₁',mauve,130)+p('M183 157v19H323v-15',rose,1.4)+
    note(252,197,'Changements après t₁ à conserver à part'),
    'Revenir à un état ne crée pas de copie indépendante','VirtualBox / snapshots',[],'https://www.virtualbox.org/manual/ch01.html#snapshots'),
  de('paquet-virtuel', 'Un paquet virtuel avec Provides', 'paquet virtuel Debian Provides|champ Provides d’un paquet Debian',
    'Un paquet peut déclarer qu’il fournit un nom virtuel. Dans cet exemple, une dépendance demande une capacité ; deux fournisseurs alternatifs la déclarent. La carte ne signifie pas qu’APT va installer les deux.',
    bo(28,99,94,43,'Logiciel','dépend de',bleu)+fleche(125,120,156,120,bleu)+e(202,119,43,25,Z,ambre)+q(202,123,'capacité',ambre,76)+
    j(245,119,270,91,ambre)+j(245,119,270,161,ambre)+bo(273,67,120,46,'Fournisseur A','Provides',menthe)+
    bo(273,139,120,44,'Fournisseur B','Provides',mauve)+note(197,193,'Deux fournisseurs possibles, pas deux obligations'),
    'Le nom virtuel désigne une capacité déclarée','Debian Policy / virtual packages',[],'https://www.debian.org/doc/debian-policy/ch-relationships.html'),
  de('deux-arch', 'Co-installation Multi-Arch sur Debian', 'Debian Multi-Arch|paquets Multi-Arch de Debian',
    'Multi-Arch permet notamment de gérer des paquets de plusieurs architectures. La co-installation d’un paquet de même nom dépend de son marquage et des règles de version et de fichiers. Elle ne rend pas exécutable un binaire incompatible.',
    contour(26,70,368,119,bleu)+q(209,87,'Installations distinctes sur le même système',bleu,336)+
    bo(41,105,148,49,'bibliothèque:amd64','architecture native',menthe)+bo(231,105,145,49,'bibliothèque:arm64','autre architecture',mauve)+
    p('M113 157v10H302v-10',ambre,1.8)+q(208,183,'conditions de coexistence',ambre,241),
    'Coexistence des fichiers ≠ exécution sans compatibilité','Debian Wiki / Multiarch',[],'https://wiki.debian.org/Multiarch'),
  de('phase-dpkg', 'États de dpkg pendant une installation', 'états de paquet avec dpkg|paquet Debian dépaqueté et configuré',
    'Un paquet peut être dépaqueté avant d’être configuré. Une interruption peut laisser un état intermédiaire. Le diagramme suit deux transitions typiques, sans prétendre énumérer tous les états de dpkg.',
    bo(28,112,107,34,'Absent','',S)+fleche(136,128,172,128,bleu)+bo(175,94,101,48,'Dépaqueté','fichiers posés',bleu)+
    fleche(278,117,307,104,menthe)+bo(307,81,90,44,'Configuré','',menthe)+
    j(225,145,225,167,rose)+bo(153,169,146,27,'Interruption ici','',rose),
    'Les transitions ne se résument pas à installé / absent','dpkg(1)',[],'https://manpages.debian.org/stable/dpkg/dpkg.1.en.html'),
  de('champs-liens', 'Dépendance requise et recommandation Debian', 'Depends et Recommends Debian|dépendances et recommandations Debian',
    'Depends et Recommends expriment des relations différentes. Le premier pose une exigence pour le fonctionnement habituel du paquet ; le second indique un lien fort mais non indispensable dans tous les cas. Le choix APT peut tenir compte des recommandations.',
    bo(135,65,150,36,'Paquet A','',bleu)+p('M196 102v21h-82v20',menthe,2.4)+p('M228 102v10m0 6v6h26m6 0h20m6 0h26v17',ambre,1.9)+
    bo(29,144,164,43,'Paquet B','Depends',menthe)+bo(234,143,159,47,'Paquet C','Recommends',ambre),
    'Trait plein : exigence · trait discontinu : recommandation','Debian Policy / package relationships',[],'https://www.debian.org/doc/debian-policy/ch-relationships.html'),
  ub('desktop-server', 'Images Ubuntu Desktop et Ubuntu Server', 'Ubuntu Desktop et Ubuntu Server|images bureau et serveur Ubuntu',
    'Les images Ubuntu Desktop et Server ont des sélections initiales adaptées à des usages différents. Le dessin distingue la présence d’un bureau dans le parcours Desktop du choix de services dans le parcours Server. Cela ne limite pas les paquets que l’on peut ajouter ensuite.',
    bo(26,100,100,44,'Base Ubuntu','',bleu)+j(129,121,159,86,bleu)+j(129,121,159,162,bleu)+
    bo(161,66,122,39,'Desktop','bureau',menthe)+bo(161,145,122,39,'Server','services',ambre)+
    p('M317 65h71v60h-71zM318 76h69M336 131h33m-16-6v6',menthe,1.7,Z)+
    pile(317,145,71,16,['Service A','Service B'],[ambre,mauve]),
    'Deux sélections initiales, des usages qui peuvent évoluer','Ubuntu / télécharger',[],'https://ubuntu.com/download'),
  ub('main-universe', 'Composants main et universe d’Ubuntu', 'dépôt Ubuntu main et universe|composants de paquets Ubuntu',
    'Les composants d’Ubuntu regroupent des paquets selon les règles de distribution et de maintenance. Main et universe sont deux composants, pas deux images du système. Vérifier le périmètre de maintien du paquet important pour son usage.',
    contour(28,67,365,113,bleu)+q(211,86,'Archive Ubuntu',bleu,344,15)+
    bo(43,105,138,47,'main','composant',menthe)+bo(214,105,162,47,'universe','composant',ambre)+
    p('M43 160h138m33 0h162',L,1.5)+note(209,195,'Les conditions de maintenance dépendent du composant'),
    'Le dessin se limite à deux composants de l’archive','Ubuntu Server / package management',[],ubuntu+'how-to/software/package-management/'),
  ub('point-lts', 'Actualiser l’image d’une Ubuntu LTS', 'version ponctuelle Ubuntu LTS|image point release Ubuntu',
    'Une édition ponctuelle actualise les images d’une série LTS, notamment pour faciliter les nouvelles installations. Ce n’est pas une nouvelle série LTS. Le dessin utilise des numéros fictifs.',
    p('M44 150H384',bleu,2.6)+jour(68,150,'X.04','départ',menthe)+jour(175,150,'X.04.1','image',bleu)+
    jour(283,150,'X.04.2','image',bleu)+p('M67 98v-13H293v13',ambre,1.9)+q(180,73,'Même série LTS',ambre,195)+
    d(356,150,3.8,S)+q(354,174,'suite…',S,64),
    'L’image change ; la série à maintenir reste la même','Ubuntu releases',[],'https://releases.ubuntu.com/'),
  ub('netplan', 'Du fichier Netplan au gestionnaire réseau', 'configuration Netplan Ubuntu|fichier Netplan sur Ubuntu',
    'Netplan lit une description YAML et produit une configuration pour le gestionnaire réseau choisi. La fiche indique les deux cibles usuelles ; elle ne modifie pas les réglages du système et ne fournit pas de configuration à copier.',
    leaf(31,85,'YAML',bleu)+fleche(73,110,122,110,bleu)+bo(125,82,111,54,'Netplan','description',menthe)+
    j(239,108,265,84,menthe)+j(239,108,265,153,menthe)+bo(268,65,125,41,'networkd','',ambre)+
    bo(267,132,128,43,'NetworkManager','',mauve)+note(208,197,'Un renderer est choisi dans le contexte de la machine'),
    'Décrire le réseau, puis appliquer avec le gestionnaire choisi','Netplan / documentation',[],'https://netplan.readthedocs.io/en/stable/'),
  tx('widget', 'Un raccourci Termux:Widget', 'raccourci Termux Widget|lancer un script avec Termux Widget',
    'Termux:Widget propose des raccourcis pour des scripts locaux dans les emplacements qu’il reconnaît. Le lancement est initié par la personne. L’exemple correspond à un export local de liste, sans accès supplémentaire aux données.',
    contour(25,70,115,124,bleu)+q(82,91,'Écran Android',bleu,106)+bo(35,102,94,32,'Raccourci','',menthe)+
    d(82,155,8,menthe)+fleche(142,118,176,118,menthe)+bo(178,84,114,65,'Script local','liste personnelle',ambre)+
    p('M293 117h28v33h15',menthe,1.8)+leaf(340,118,'texte',bleu),
    'Un geste de la personne ouvre une action dans Termux','Termux:Widget / README',[],'https://github.com/termux/termux-widget'),
  tx('diagnostic-local', 'Lire un diagnostic d’environnement Termux', 'diagnostic termux info|informations de termux-info',
    'termux-info rassemble des caractéristiques de l’environnement utiles à un rapport, par exemple les versions et l’architecture. Avant de transmettre un diagnostic, retirer les données personnelles et vérifier ce qu’il contient.',
    contour(28,70,178,113,bleu)+q(115,87,'Rapport local',bleu,164)+
    pile(42,97,150,21,['Architecture','Versions','Dépôts configurés'],[menthe,bleu,mauve])+
    fleche(209,135,246,135,ambre)+bo(249,109,144,48,'Relire et filtrer','avant partage',ambre)+
    note(324,181,'Contrôle humain',129),
    'Le rapport n’est pas envoyé automatiquement','Termux / signaler un problème',[],termux+'/issues'),
  gi('pr-brouillon', 'Pull request brouillon puis prête', 'pull request brouillon GitHub|brouillon de PR GitHub',
    'Une pull request en brouillon signale un travail encore en préparation. Marquer la PR prête pour revue ouvre l’étape de revue ; cela n’intègre pas la branche, et les règles de fusion restent applicables.',
    bo(27,71,124,45,'Brouillon','préparation',bleu)+fleche(154,93,193,93,menthe)+bo(195,67,188,51,'Prête pour revue','même pull request',menthe)+
    p('M287 120v24h-77',ambre,1.8)+bo(94,141,114,45,'Revue','conditions',ambre)+
    fleche(212,161,264,161,menthe)+q(327,165,'fusion distincte',I,126),
    'Prête pour revue ne veut pas dire fusionnée','GitHub / phases d’une pull request',[],gh+'pull-requests/collaborating-with-pull-requests/proposing-changes-to-your-work-with-pull-requests/about-pull-requests'),
  gi('retention-artefact', 'Durée de rétention d’un artefact GitHub', 'rétention des artefacts GitHub|expiration d’un artefact GitHub Actions',
    'Un artefact d’exécution est conservé jusqu’à sa date de fin selon la configuration applicable. Les résultats que l’on veut conserver durablement demandent une destination adaptée. Le tracé n’indique pas une durée par défaut.',
    ln(33,148,386,148,L,2)+jour(74,148,'création','artefact',bleu)+jour(231,148,'en cours','consultable',menthe)+jour(346,148,'fin','expiration',rose)+
    p('M73 105H343v29',menthe,4)+p('M347 103h30m-20 9h20',rose,2)+q(202,88,'Période de rétention',menthe,246),
    'La rétention d’un artefact n’est pas celle d’une release','GitHub Actions / conserver les données de workflow',[],gh+'actions/using-workflows/storing-workflow-data-as-artifacts'),
  gi('reexecuter', 'Relancer un contrôle sur le même changement', 'relance d’un workflow GitHub Actions|réexécuter un job GitHub Actions',
    'Une réexécution se distingue d’un nouveau commit. Relancer un workflow conserve la référence de l’exécution d’origine selon les règles de GitHub Actions ; un succès à la relance ne prouve pas que la cause de l’échec initial est connue.',
    bo(30,79,126,49,'Même code','même SHA',bleu)+j(158,103,195,83,bleu)+j(158,103,195,150,bleu)+
    bo(198,65,139,36,'Essai 1','',rose)+bo(198,132,139,37,'Essai 2','',menthe)+croix(363,83,rose)+signe(362,150,menthe)+
    note(208,194,'Exemple : deux résultats sur une seule version'),
    'Une relance est une nouvelle observation, pas un correctif','GitHub Actions / rerun workflows and jobs',[],gh+'actions/managing-workflow-runs-and-deployments/managing-workflow-runs/re-running-workflows-and-jobs'),
  sc('python-venv', 'Environnement virtuel Python pour un script', 'environnement virtuel venv Python|script Python dans un venv',
    'Un venv donne au projet un espace séparé pour ses paquets. L’interpréteur utilisé par le script choisit cet environnement. Activer le venv est une commodité de sélection dans le shell, pas une nouvelle protection de sécurité.',
    bo(28,72,114,35,'Python de base','',bleu)+j(144,88,169,124,bleu)+
    contour(173,67,219,119,menthe)+q(284,86,'venv du projet',menthe,192,14)+bo(189,100,83,51,'Python','du venv',menthe)+
    bo(288,103,90,46,'Paquets','du projet',ambre)+fleche(273,124,287,124,menthe)+note(284,172,'Séparation des dépendances',192),
    'Changer l’interpréteur sélectionne les paquets du projet','Python / venv',[],'https://docs.python.org/3.13/library/venv.html'),
  sc('node-lockfile', 'Installation reproductible avec npm ci', 'commande npm ci avec lockfile|installation npm ci d’un projet',
    'npm ci utilise un fichier de verrouillage et vérifie sa cohérence avec package.json. Si les deux ne correspondent pas, l’installation échoue au lieu de modifier automatiquement le verrou. L’exemple n’exécute aucun script de dépendance.',
    bo(26,70,137,36,'package.json','',bleu)+bo(26,143,137,35,'package-lock.json','',ambre)+
    j(165,88,190,119,bleu)+j(165,160,190,119,ambre)+p('M193 120l32-26 32 26-32 26z',ambre,1.7,Z)+q(225,125,'accord ?',ambre,55)+
    j(259,120,288,91,menthe)+j(259,120,289,159,rose)+bo(292,74,102,35,'Installer','',menthe)+bo(292,141,102,35,'Échec','',rose),
    'CI signale le désaccord au lieu de réécrire le verrou','npm CLI / npm ci',[],'https://docs.npmjs.com/cli/v10/commands/npm-ci'),
  sc('fixture-script', 'Tester un script sur une fixture locale', 'fixture de test d’un script|jeu de données fixe pour tester un script',
    'Une fixture est une entrée contrôlée. Le script produit un résultat à comparer à un témoin. Dans l’exemple on compte une occurrence par ligne dans un fichier fictif ; une différence oriente le diagnostic, sans modifier les données réelles.',
    instr(26,76,91,'Entrée','a b a',bleu)+fleche(121,100,153,100,bleu)+bo(155,75,96,50,'Script','compter',menthe)+
    fleche(254,100,289,100,menthe)+bo(291,75,103,50,'Résultat','a : 2 | b : 1',menthe)+
    p('M344 127v28H247',ambre,1.8)+bo(104,140,140,39,'Témoin','a : 2 | b : 1',ambre)+signe(355,167,menthe),
    'Comparer les sorties, garder la fixture stable','Python / unittest test fixtures',[],'https://docs.python.org/3.13/library/unittest.html'),
];
