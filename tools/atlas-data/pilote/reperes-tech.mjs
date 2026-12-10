// Schémas dédiés quand la disposition générique ne montre pas la relation utile.
import { planche, rect, disque, fleche, texte, trait, forme } from './dessin.mjs';

const menthe = '#71dec7', ambre = '#ffcb82', bleu = '#9dc7ff', blanc = '#f2f9fc', faible = '#b3ccda';
const fond = '#1c3447', traitFin = '#64879e';
const leg = (x,y,s,c=blanc,taille=14) => texte(x,y,s,c,taille,'middle');
const boite = (x,y,w,h,c=traitFin) => rect(x,y,w,h,fond,9,c);
const miseEnPage = (art, pied, reperes) => ({ art, pied, reperes });
const flux = (x,y,x2,y2,c=menthe) => fleche([x,y],[x2,y2],c);

const dessins = {
  'requete-http': () => miseEnPage(
    boite(26,91,81,105,bleu)+boite(313,91,81,105,menthe)+
    rect(43,111,47,33,'none',4,bleu,2)+trait([[43,121],[90,121]],bleu,2)+leg(66,174,'Client')+
    rect(331,108,45,43,'none',4,menthe,2)+trait([[331,122],[376,122]],menthe,2)+trait([[331,137],[376,137]],menthe,2)+
    disque(339,115,2,menthe)+disque(339,130,2,menthe)+disque(339,144,2,menthe)+leg(353,174,'Serveur')+
    flux(116,127,302,127,ambre)+flux(302,166,116,166,menthe)+leg(209,116,'GET /livres',ambre)+leg(209,187,'200 OK',menthe),
    'La méthode part du client ; le statut revient du serveur',
    [['client',[25,90,84,108]],['requête|méthode|adresse',[115,99,189,40],[116,127,302,127]],
      ['serveur',[312,90,84,108]],['réponse|statut',[115,155,189,40],[302,166,116,166]]]),
  'resolution-dns': () => miseEnPage(
    boite(24,88,106,66,bleu)+leg(77,111,'Application',faible,12)+leg(77,134,'exemple.test',blanc,13)+
    boite(161,88,111,66,menthe)+leg(216,117,'Résolveur')+leg(216,137,'DNS',menthe,12)+
    boite(307,88,89,66,ambre)+leg(352,114,'Serveurs',ambre,13)+leg(352,136,'de noms',blanc,13)+
    flux(134,118,156,118,bleu)+flux(277,112,302,112,ambre)+flux(302,131,277,131,ambre)+
    boite(160,176,112,29,menthe)+leg(216,195,'Cache DNS',menthe,12)+flux(218,159,218,172)+
    fleche([160,143],[134,143],menthe)+leg(75,173,'Adresse IP',menthe,12),
    'Sur un résultat en cache, la recherche externe est évitée',
    [['résolveur|résolution DNS',[160,86,113,70]],['serveurs de noms|serveur DNS',[305,86,93,70]],
      ['cache',[157,171,118,38]],['adresse IP|résultat',[28,140,124,44]]]),
  'python': () => miseEnPage(
    boite(28,91,135,107,bleu)+leg(95,114,'Fichier .py',bleu)+
    rect(40,126,111,35,'#111f2b',4)+leg(95,149,'print(2 + 3)',blanc,15)+leg(95,182,'Code source',faible,12)+
    boite(183,106,108,77,menthe)+
    forme('M222 116h28v24h-28zM230 122h12v12h-12zM228 111v5m16-5v5m-16 24v5m16-5v5m-27-22h5m-5 10h5m28-10h5m-5 10h5','none',menthe,1.8)+
    leg(237,167,'Interpréteur',menthe,13)+flux(166,144,180,144,menthe)+flux(294,144,308,144,ambre)+
    boite(312,91,80,107,ambre)+leg(352,114,'Sortie',ambre)+leg(352,158,'5',blanc,33)+leg(352,182,'Résultat',faible,12),
    'Le programme affiche 5 ; le fichier .py reste inchangé',
    [['fichier|script|code source',[26,89,139,111]],['interpréteur|exécution',[182,103,110,82]],['sortie|résultat',[309,89,85,111]]]),
  'git-branche': () => miseEnPage(
    trait([[51,143],[136,143],[213,108],[285,108]],menthe,3)+
    trait([[136,143],[212,174],[285,174]],bleu,3)+
    [[51,143],[136,143],[213,108],[285,108],[212,174],[285,174]].map(([x,y],i)=>disque(x,y,8,fond,i<4?menthe:bleu,2.8)).join('')+
    leg(74,170,'Historique',faible,12)+leg(138,126,'Point commun',faible,12)+
    boite(321,93,72,30,menthe)+leg(357,113,'main',menthe)+flux(318,108,297,108,menthe)+
    boite(321,159,72,30,bleu)+leg(357,179,'travail',bleu)+flux(318,174,297,174,bleu),
    'Chaque branche est une référence vers son dernier commit',
    [['ancêtre|point commun|historique',[37,115,116,65]],['main|branche principale',[202,86,194,44]],
      ['travail|autre branche',[199,150,197,46]]]),
  'conteneur': () => miseEnPage(
    boite(27,78,366,126,traitFin)+leg(64,97,'Hôte',faible,12)+
    boite(50,106,142,50,menthe)+leg(121,127,'Conteneur A',menthe,13)+leg(121,145,'Appli + fichiers',blanc,12)+
    boite(228,106,142,50,bleu)+leg(299,127,'Conteneur B',bleu,13)+leg(299,145,'Appli + fichiers',blanc,12)+
    rect(50,173,320,22,'#31445c',6,ambre)+leg(210,189,'Noyau hôte partagé',ambre,12)+
    flux(121,158,121,171)+flux(299,158,299,171,bleu),
    'Deux environnements de processus, le même noyau',
    [['conteneur|isolation|processus',[49,103,324,56]],['noyau|hôte',[48,169,325,30]]]),
  'rag': () => miseEnPage(
    boite(24,91,100,44,bleu)+leg(74,117,'Question',bleu)+
    boite(24,158,100,44,bleu)+leg(74,185,'Documents',bleu)+
    boite(159,115,106,49,menthe)+leg(212,136,'Recherche',menthe)+leg(212,153,'Passages',faible,11)+
    boite(300,115,96,49,ambre)+leg(348,145,'Modèle',ambre)+
    fleche([128,115],[154,132],bleu)+fleche([128,176],[154,149],bleu)+flux(270,140,296,140)+
    trait([[124,106],[348,106]],bleu,1.6,true)+fleche([348,106],[348,113],bleu,1.6)+
    flux(348,167,348,180,ambre)+leg(348,197,'Réponse',ambre,13),
    'Question et passages sont transmis au modèle',
    [['question',[23,90,102,47]],['documents|sources',[23,156,102,48]],['recherche|passages',[156,111,111,56]],
      ['modèle|réponse',[298,112,101,91]]]),
  'position-gps': () => {
    const points = [[51,106],[151,78],[269,78],[369,106]];
    return miseEnPage(
      forme('M38 209Q45 158 210 152Q375 158 382 209z','#1a4053',traitFin,1.5)+
      points.map(([x,y],i)=>fleche([x,y+18],[210,168],i<2?menthe:bleu,1.5,true)+
        rect(x-11,y+4,22,14,'#2d526c',4,bleu)+rect(x-29,y+5,14,12,'#355772',2,bleu)+rect(x+15,y+5,14,12,'#355772',2,bleu)).join('')+
      disque(210,170,9,fond,ambre,2)+leg(210,197,'Récepteur',ambre)+leg(99,134,'4 satellites',faible,11),
      'Les temps de propagation contribuent au calcul de la position',
      [['satellite|satellites',[20,74,380,53]],['signaux|temps',[93,124,244,49]],['récepteur|position',[164,159,92,45]]]);
  },
  'pwm': () => miseEnPage(
    boite(24,76,372,133,traitFin)+
    trait([[110,84],[110,192]],traitFin,1.2,true)+trait([[242,84],[242,192]],traitFin,1.2,true)+trait([[374,84],[374,192]],traitFin,1.2,true)+
    trait([[110,122],[110,97],[143,97],[143,122],[242,122],[242,97],[275,97],[275,122],[374,122]],menthe,2.6)+
    trait([[110,175],[110,150],[209,150],[209,175],[242,175],[242,150],[341,150],[341,175],[374,175]],ambre,2.6)+
    leg(67,117,'25 %',menthe)+leg(67,169,'75 %',ambre)+leg(175,198,'Une période',faible,12),
    'La période reste fixe ; la durée à l’état haut change',
    [['25 %|impulsion courte',[109,86,264,41]],['75 %|impulsion longue',[109,140,264,41]],['période',[108,82,137,120]]]),
};

export function illustrerTech(fiche) {
  const fabrique = dessins[fiche.id.slice(5)];
  if (!fabrique) return fiche;
  const { art, pied, reperes } = fabrique();
  return { ...fiche, svg: planche(fiche, art, pied), scenario: reperes.map(([mots, zone, trajet = null]) => ({ mots, zone, trajet, suite: '' })) };
}
