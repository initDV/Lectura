import { join } from 'node:path';
import { cle,enregistrer,json,oral,racine,raccourcir } from './commun.mjs';

const pin='f0de6d8d8c059d374f15e0ae07508d82e370fc1d';
const nist=json(join(racine,'nist-53.json')).catalog;
const source=`https://github.com/usnistgov/oscal-content/blob/${pin}/nist.gov/SP800-53/rev5/json/NIST_SP-800-53_rev5_catalog.json`;
const classes = {
  ac:['Contrôle d’accès défensif','registre des habilitations','preuve de décision'],
  at:['Formation à la sécurité','programme de formation','compte rendu pédagogique'],
  au:['Audit et traçabilité','journal d’audit','revue horodatée'],
  ca:['Évaluation de contrôles','plan d’évaluation','rapport au responsable'],
  cm:['Configuration sûre','référentiel de configuration','preuve de changement'],
  cp:['Continuité et reprise','plan de secours','compte rendu d’exercice'],
  ia:['Gestion des identités','registre des identités','preuve de vérification'],
  ir:['Réponse défensive aux incidents','registre d’incident','bilan de suivi'],
  ma:['Maintenance encadrée','registre de maintenance','preuve d’approbation'],
  mp:['Protection des supports','registre des supports','preuve de traitement'],
  pe:['Protection de l’environnement','plan des locaux','contrôle de protection'],
  pl:['Planification de sécurité','plan de sécurité','revue du plan'],
  pm:['Gouvernance de sécurité','programme de sécurité','décision revue'],
  ps:['Rôles et responsabilité','registre des rôles','revue des rôles'],
  pt:['Vie privée et transparence','registre des traitements','décision vérifiable'],
  ra:['Gestion des risques','registre des risques','décision sur un risque'],
  sa:['Acquisition responsable','cahier de validation','preuve de réception'],
  sc:['Protection des communications','schéma de protection','revue de flux'],
  si:['Intégrité des systèmes','registre des contrôles d’intégrité','preuve de vérification'],
  sr:['Assurance de la chaîne logistique','dossier des fournisseurs','preuve de provenance'],
};
// Liste positive choisie par famille ; les essais offensifs, l’injection de
// fautes, le déploiement d’outils d’analyse d’attaque et l’accès distant sont
// hors du corpus. Seules les assertions normatives des contrôles sont lues.
const allow = {
  ac:'1 2 3 4 5 6 7 8 9 10 11 12 13 14 16 18 19 20 21 22 24 25', at:'1 2 3 4 6', au:'1 2 3 4 5 6 7 8 9 10 11 12 14 15 16', ca:'1 2 3 5 6 7 9', cm:'1 2 3 4 5 6 7 8 9 10 11 12 13 14',
  cp:'1 2 3 4 6 7 8 9 10 11 12 13', ia:'1 2 3 4 5 6 7 8 9 11 12 13', ir:'1 2 3 4 5 6 7 8 9', ma:'1 2 5 6 7', mp:'1 2 3 4 5 6 7 8',
  pe:'1 2 3 4 5 6 8 9 10 11 12 13 14 15 16 17 18 19 20 22 23', pl:'1 2 4 7 8 9 10 11', pm:'1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20 21 22 23 24 25 26 27 28 29 30 31 32', ps:'1 2 3 4 5 6 7 8 9', pt:'1 2 3 4 5 6 7 8',
  ra:'1 2 3 7 8 9 10', sa:'1 2 3 4 5 8 9 10 11 12 15 16 17 20 21 22 23', sc:'1 2 3 4 5 6 7 8 10 11 12 13 15 16 17 18 20 21 22 23 24 25 27 28 31 34 35 36 37 38 39 41 42 43 44 45 46 47 48 49 50 51', si:'1 2 3 4 5 6 7 8 10 11 12 14 15 16 17 18 19 20 21 22 23', sr:'1 2 3 4 5 6 7 8 9 10 11 12',
};
const exceptionNom= /^(?:Separation of Duties|Information Flow Enforcement|Least Privilege|Cryptographic Protection|Supply Chain Risk Management|Alternate Processing Site|Malicious Code Protection|System Monitoring|Audit Record Retention|Contingency Plan|Information System Backup|Access Control for Mobile Devices|Backup and Restoration|Access Enforcement)$/iu;
const risque = /(?:attack|offensive|penetration|red team|exploitation|exploit|vulnerab|threat hunting|honey[pn]|decoy|honeypot|malware|malicious code|reverse engineer|fuzz|test tools|scann|port mirror|restricted port|dynamic code|code injection|kill chain|detonation|covert channel|traffic inject|forensic|social engineering test|transmission tamper|weapons?|munition|explosiv|encrypted traffic|decep|anonymity|exfiltrat|unauthori[sz]ed access(?!\b to)|remote maintenance|physical access control|radar|RFID|biometr|air gap)/iu;
const fr = {
  'Policy and Procedures':'Politique et procédures', 'Account Management':'Gestion des comptes', 'Automated System Account Management':'Gestion automatisée des comptes',
  'Temporary and Emergency Accounts':'Comptes temporaires et d’urgence', 'Disable Accounts':'Désactivation des comptes', 'Automated Audit Actions':'Traçabilité automatique des comptes',
  'Role-Based Schemes':'Schémas fondés sur les rôles', 'Separation of Duties':'Séparation des responsabilités', 'Event Logging':'Choix des événements journalisés',
  'Content of Audit Records':'Contenu d’une trace d’audit', 'Time Stamps':'Horodatage des traces', 'Protection of Audit Information':'Protection des traces d’audit',
  'Dual Authorization':'Double autorisation', 'Audit Record Generation':'Production de traces', 'Contingency Training':'Formation au plan de secours',
  'Contingency Plan Testing':'Exercice du plan de secours', 'Automated Training Environments':'Environnements de formation automatisés',
  'Privacy Impact Assessments':'Évaluation des effets sur la vie privée', 'Information Location':'Emplacement de l’information',
  'Inventory of Personally Identifiable Information':'Inventaire des données personnelles', 'Access Agreements':'Accords d’accès',
  'System Component Inventory':'Inventaire des composants', 'Notification Agreements':'Accords de notification',
  'Media Marking':'Marquage des supports', 'Media Storage':'Rangement des supports', 'Media Transport':'Transport des supports',
  'Information Disposal':'Élimination encadrée de l’information', 'Information Retention':'Conservation de l’information',
  'Information Input Validation':'Validation des entrées', 'Continuous Monitoring':'Suivi continu des contrôles',
  'Information Security Resources':'Ressources dédiées à la sécurité', 'Plan of Action and Milestones':'Plan d’actions et jalons',
  'Configuration Change Control':'Encadrement des changements de configuration', 'Transfer of Information':'Transfert d’information',
  'System Documentation':'Documentation du système', 'Developer Configuration Management':'Gestion de configuration par le développement',
  'Developer Testing and Evaluation':'Évaluation par l’équipe de développement', 'Supplier Assessments and Reviews':'Évaluation et suivi des fournisseurs',
  'Privileged Accounts':'Comptes privilégiés', 'Access Control Decisions':'Décisions de contrôle d’accès',
  'Related Plans':'Cohérence avec les plans liés', 'Resume All Missions and Business Functions':'Reprise de toutes les fonctions concernées',
  'Self-Challenge':'Examen contradictoire interne', 'Review and Update':'Revue et mise à jour',
  'Safe Mode':'Mode de fonctionnement réduit', 'System Recovery and Reconstitution':'Rétablissement du système',
};
const glossaire = [
  ['require','exiger'],['determine','déterminer'],['document','documenter'],['review','relire'],['restrict','restreindre'],['train','former'],['audit','tracer'],
  ['correlate','rapprocher'],['retain','conserver'],['disable','désactiver'],['authorize','autoriser'],['assign','attribuer'],['monitor','suivre'],['establish','établir'],
  ['verify','vérifier'],['notify','notifier'],['update','mettre à jour'],['protect','protéger'],['define','définir'],['ensure','s’assurer de'],['use','utiliser'],
  ['develop','concevoir'],['conduct','mener'],['record','consigner'],['implement','mettre en place'],['identify','identifier'],['provide','fournir'],['manage','gérer'],
  ['restore','rétablir'],['prepare','préparer'],['test','tester'],['allocate','allouer'],['include','inclure'],['respond','répondre'],['recover','rétablir'],['maintain','maintenir'],
  ['select','sélectionner'],['configure','configurer'],['validate','valider'],['establish','établir'],['coordinate','coordonner'],['specify','préciser'],
  ['approve','approuver'],['classify','classer'],['employ','appliquer'],['separate','séparer'],['distribute','diffuser'],['remove','retirer'],['report','signaler'],
  ['reassess','réévaluer'],['compare','comparer'],['prevent','empêcher'],['resolve','résoudre'],['check','vérifier'],['correct','corriger'],['isolate','isoler']
];
const labelsLocal = new Map(glossaire);
const nouns = {
  approvals:'approbations', account:'compte', accounts:'comptes', access:'accès', authentication:'authentification', credentials:'identifiants', permissions:'autorisations',
  roles:'rôles', rolesbases:'rôles', records:'traces', log:'journal', information:'données', confidentiality:'confidentialité', integrity:'intégrité',
  organization:'organisation', users:'utilisateurs', user:'utilisateur', storage:'stockage', systems:'systèmes', system:'système', configuration:'configuration',
  backups:'copies', backup:'copie', recovery:'reprise', continuity:'continuité', network:'réseau', networks:'réseaux', training:'formation', controls:'contrôles',
  inventory:'inventaire', media:'supports', agreements:'accords', plan:'plan', requirements:'exigences', assessments:'évaluations', evidence:'preuves',
  suppliers:'fournisseurs', risk:'risque', incidents:'incidents', personnel:'personnel', protections:'protections', interfaces:'interfaces', alerts:'alertes',
  procedures:'procédures', changes:'changements', components:'composants', events:'événements', selection:'sélection', privacy:'vie privée',
};
const verbs = new RegExp('\\b('+[...labelsLocal.keys()].join('|')+')\\b','giu');
function pertinence(p) {
  let verbs0=[...p.matchAll(verbs)].map((m)=>m[1].toLowerCase());
  const objets0=p.toLowerCase().match(/[a-z]+/gu).filter(w=>nouns[w]);
  if(!verbs0.length) verbs0=['review'];
  return {v:verbs0,a:objets0};
}
const roles = {
  require:['règle approuvée','règle'], approve:['accord daté','option'], authorize:['décision enregistrée','option'],
  assign:['liste d’affectation','collection'], document:['document versionné','texte'], specify:['critères écrits','texte'], include:['liste vérifiée','collection'],
  maintain:['version à jour','texte'], verify:['fiche de vérification','scalaire'], validate:['résultat de validation','option'],
  test:['compte rendu d’exercice','texte'], train:['feuille de présence','collection'], assess:['résultat d’évaluation','scalaire'],
  notify:['avis daté','flux'], monitor:['relevé suivi','flux'], retain:['durée enregistrée','scalaire'], isolate:['périmètre isolé','lien'],
};
const vus = new Set();
const fiches = [];
function extraire(c, g, parent) {
  const id = c.id;
  const code = c.props?.find(p=>p.name==='label'&&!p.class)?.value || id.toUpperCase();
  const retiré = c.props?.some(p => /withdrawn|deprecated/u.test(p.value) && ['status','state'].includes(p.name));
  const st=c.parts?.find(p=>p.name==='statement');
  if(!st || retiré || risque.test(c.title) || (parent&&risque.test(parent.title)) || exceptionNom.test(c.title))return;
  const params = Object.assign({},...((parent?.params||[]).concat(c.params||[]).map(p=>({[p.id]:p.label||p.select?.choice?.join(' / ')||p.id}))));
  const parties = [];
  const cherche=(p,d=0)=>{
    if(p.prose) parties.push({depth:d,id:p.id,statut:p.props?.find(k=>k.name==='label')?.value,prose:p.prose});
    for(const e of p.parts||[]) cherche(e,d+1);
  };
  cherche(st);
  const ok = parties.filter(p=>!risque.test(p.prose));
  if(!ok.length || ok.length<parties.length*.66 || vus.has(c.title.toLowerCase()) || ok.length===1&& /^(?:Review and Update|Testing|Documentation|Automated Support|Automation Support)$/u.test(c.title))return;
  vus.add(c.title.toLowerCase());
  const normalize = txt=>txt.replace(/\{\{ insert: param, ([^ }]+) \}\}/gu,(_,p)=>`[${params[p]||p}]`).replace(/\[(\w+-\d+[^\]]*)\]\([^)]*\)/gu,'$1').replace(/\s+/gu,' ').trim();
  const [rubrique,lieu,preuve] = classes[g];
  const exp = c.title;
  const titreFr = fr[exp] || exp;
  const chiffres = id.match(/\d+/gu);
  const filter0 = type => !/^(?:Information|System|Organization|Organizational)$/u.test(type);
  const selec = ok.slice(0,3);
  const plot = selec.map(p=>{
    const s=normalize(p.prose), {v,a:obj}=pertinence(s);
    const v0=v[0];
    const preuve0=roles[v0]||[preuve,'lien'];
    const lib=(p.statut?p.statut+' ':'')+labelsLocal.get(v0)+(obj.length?' · '+nouns[obj[0]]:'');
    return [obj.length>=2&&obj[1]!==obj[0]&&filter0(obj[1])?lib+' / '+nouns[obj[1]]:lib,preuve0[1],p.depth];
  });
  const exparams=[...new Set(selec.flatMap(p=>[...p.prose.matchAll(/\{\{ insert: param, ([^ }]+) \}\}/gu)].map(m=>params[m[1]]||'')))].filter(Boolean);
  const fragments=selec.map(p=>`${p.statut?p.statut+' ':''}« ${raccourcir(normalize(p.prose),230)} »`);
  const dess = plot.map(p=>p[0]).filter(Boolean).join(' ; ');
  const citation=`Critère${fragments.length>1?'s':''} NIST (texte source anglophone${selec.length<parties.length?', extrait':''}) : ${fragments.join(' ; ')}.`;
  const description=`${parent?'Renforcement du contrôle '+parent.id.toUpperCase()+' : ':''}${titreFr}. ${citation} Suivi illustratif : rattacher « ${dess} » au ${lieu}. Les crochets indiquent un paramètre que l’organisation doit choisir.`;
  const alias=[`contrôle NIST ${oral(g)} ${chiffres.join(' ')}`,`contrôle défensif ${oral(titreFr)} NIST ${oral(g)} ${chiffres.join(' ')}`];
  fiches.push({cle:`nist-${cle(id)}`,rubrique,nom:`${code} · ${titreFr}`,alias,description,pied:`NIST ${code} · ${ok.length} exigence(s) consultée(s)`,
    source:{ref:`NIST SP 800-53 ${nist.metadata.version} (CC0)`,url:source,path:id,citation:true},
    figure:{modele:'exigences',code,items:plot,params:exparams,sujets:ok.length}});
}
for(const g of nist.groups){
  const nums=new Set(allow[g.id].split(' '));
  for(const c of g.controls){
    if(!nums.has(c.id.split('-')[1])) continue;
    extraire(c,g.id,null);
    for(const ch of c.controls||[]) extraire(ch,g.id,c);
  }
}
enregistrer('defense',fiches);
