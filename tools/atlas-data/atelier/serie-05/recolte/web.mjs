// Catalogue contractuel bâti à partir des AST Web IDL et grammaires CSS.
import { createRequire } from 'node:module';
import { join } from 'node:path';
import { cle, enregistrer, existant, fichiers, idlOral, json, lire, mdn, oral, racine, raccourcir, tech } from './commun.mjs';

const require = createRequire(join(racine,'web','package.json'));
const IDL = require('@webref/idl');
const cssData = require('mdn-data').css;
const { api, css, html } = json(join(racine,'web/node_modules/@mdn/browser-compat-data/data.json'));
const pin = lire(join(tech,'mdn.pin')).match(/\b[a-f0-9]{40}\b/u)[0];
const sourceMDN = (doc) => ({ ref:'MDN', url: `https://github.com/mdn/content/blob/${pin}/${doc.fichier}`, path:doc.path });
const pinFR = lire(join(racine,'mdn-fr.pin')).trim();
const noBlocs = /^(?:[!>#{<\[\-]|Cette fonctionnalité|This feature|Deprecated:|Experimental:)/u;
function descriptionMDN(doc, fichier){
  const normalise = q => q.replace(/\{\{\s*(?:\w+)\(\s*"([^"]+)"(?:,\s*"([^"]+)")?[^}]*?\}\}/gu,(_,s,t)=>t||s)
    .replace(/\[([^\]]+)\]\([^)]*\)/gu,'$1').replace(/\{\{[^}]+\}\}/gu,'').replace(/[*`]/gu,'').replace(/\s+/gu,' ').trim();
  const nouvelle = corps => corps.split(/\n\s*\n/gu).map(normalise).find(q=>q.length>45&&q.length<620&&!noBlocs.test(q)&&!q.includes(']('));
  let m;
  const chemins=[fichier, fichier.replace('css/reference/properties/','css/'), fichier.replace('html/reference/elements/','html/element/')];
  for(const ch of new Set(chemins)) {
    try {m=nouvelle(lire(join(racine,'mdn-fr/files/fr/web',ch,'index.md')).split('\n---\n')[1]||'');}
    catch(e) {if(e.code!=='ENOENT')throw e;}
    if(m) return { texte:`MDN (extrait) : « ${raccourcir(m,255)} »`,url:`https://github.com/mdn/translated-content/blob/${pinFR}/files/fr/web/${ch}/index.md`, langue:'fr' };
  }
  m=nouvelle(doc.corps);
  return m ? {texte:`MDN (extrait anglais) : « ${raccourcir(m,230)} »`,langue:'en'} : null;
}
const sansRisque = s => !/(xr(?:webgl|session|gpu)|webgl|gpu|webnn|mediacapabilit|midi|gamepad|hid|bluetooth|serialport|usb|rtc|credential|passkey|password|authentication|clipboard|filesystem|trustedtypes|payment|fedcm|deviceorientation|sensor|device motion|media(device|stream|key)|cookie|tracking|digitalgoods|geolocation|contactsmanager|permission|pushmanager|notification|otpcredential|cookieStore|documentDomain|crossOrigin|dataTransfer\.getAsFileSystemHandle|\b(?:ad-auction|shared-storage)\b)/iu.test(s);
const stable = o => o?.__compat?.status.standard_track && !o.__compat.status.deprecated && !o.__compat.status.experimental && Object.values(o.__compat.support).filter(v=>v && v!=='mirror').flat().some(v=>typeof v.version_added==='string' && !v.flags && !v.prefix && !v.alternative_name);
const raw = await IDL.listAll();
const types = new Map(), mixins=new Map(), includes = [];
for (const [edition, file] of Object.entries(raw)) {
  const url = (await file.text()).match(/\/\/ Source: .*\((https:[^\s()]+)\)$/mu)?.[1];
  if(!url || !sansRisque(edition) || /^(?:webrtc.*|webtransport|usb|payment.*|portals|private.*|permissions.*|reporting|speculation.*|navigation-timing)$/u.test(edition)) continue;
  for (const item of JSON.parse(JSON.stringify(await file.parse()))) {
    if(item.type==='includes') includes.push([item.target,item.includes]);
    else if(item.type==='interface mixin') mixins.set(item.name,[...(mixins.get(item.name)||[]),...item.members]);
    else if(['interface','dictionary','namespace','enum','typedef'].includes(item.type)) {
      const typ=types.get(item.name)||{membres:[]};
      if (!item.partial) Object.assign(typ,{...item,edition,url});
      if (item.members) typ.membres.push(...item.members);
      typ.members=typ.membres;
      types.set(item.name,typ);
    }
  }
}
for(const [c,m] of includes){ if(types.has(c)) types.get(c).membres.push(...mixins.get(m)||[]); }
const idlType = a => {
  if (!a) return '';
  let lib = a.union ? a.idlType.map(idlType).join(' | ') : a.generic ? `${a.generic}<${a.idlType.map(idlType).join(', ')}>` : a.idlType;
  lib = ({ DOMString:'DOMString', undefined:'void', Uint8Array:'Uint8Array' })[lib] || lib;
  return lib+(a.nullable?'?':'');
};
const typeFR = (t) => {
  if(t.includes(' | ')) return `${t.split(' | ').map(typeFR).join(' ou ')}`;
  if(t.endsWith('?')) return `${typeFR(t.slice(0,-1))} ou null`;
  if(/^Promise<.*>$/u.test(t)) return `promesse de ${typeFR(t.slice(8,-1))}`;
  if(/^sequence<.*>$/u.test(t)) return `séquence de ${typeFR(t.slice(9,-1))}`;
  return ({ void:'aucune valeur directe', DOMString:'chaîne DOMString', USVString:'chaîne Unicode USVString',
    ByteString:'chaîne d’octets', boolean:'booléen', double:'nombre double', 'unrestricted double':'double, valeurs non finies admises', float:'flottant', long:'entier signé sur 32 bits',
    'unsigned long':'entier non signé sur 32 bits', 'unsigned long long':'entier non signé sur 64 bits', 'long long':'entier signé sur 64 bits',
    'unsigned short':'entier non signé sur 16 bits', object:'objet', any:'valeur quelconque', 'ArrayBuffer':'tampon ArrayBuffer',
    undefined:'aucune valeur directe' })[t] || t;
};
const exempleType = (t, nom) => {
  const faible = /(?:width|length|count|size|height|index|row|columns|round|number|page|rate|iterations|order|time)/iu.test(nom);
  if(t.includes(' | ')) return exempleType(t.split(' | ')[0],nom);
  if(t.endsWith('?')) return 'null';
  if(t==='boolean') return /^is|^has|^can|enabled|active/u.test(nom) ? 'true' : 'false';
  if(/^(?:unsigned )?(?:short|long|long long|byte|octet)$/u.test(t)) return faible?'3':'2';
  if(/^(?:unrestricted )?(?:double|float)$/u.test(t)) return faible?'12.5':'0.25';
  if(/^sequence</u.test(t)) return `[${exempleType(t.slice(9,-1),nom)}]`;
  if(types.get(t)?.type==='enum') return JSON.stringify(types.get(t).values[0]?.value);
  if(t==='DOMString'||t==='USVString'||t==='ByteString') {
    if(/name|title|label/u.test(nom)) return '"Noix"';
    return null; // Un type chaîne ne suffit pas à prouver qu'une valeur est autorisée.
  }
  return null;
};
const docPour = (ctx, slug='') => mdn(`api/${ctx.toLowerCase()}${slug?`/${slug.toLowerCase()}`:''}`);
const qualifie = (f,n)=>`${f} ${idlOral(n)}`;
const rubriques = {
  'cssom-view':'Mesure de la page', 'cssom':'CSS objet', dom:'Arbre DOM', html:'Document HTML et navigation',
  'web-animations':'Animations Web', webaudio:'Audio Web', 'image-capture':'Images vidéo',
  'intersection-observer':'Intersection et visibilité', 'resize-observer':'Observation des dimensions',
  'geometry':'Géométrie DOM', 'url':'Adresses URL', streams:'Flux et rétropression', encoding:'Encodage et décodage',
  indexeddb:'Stockage IndexedDB', 'storage':'Stockage du navigateur', fetch:'Requêtes et réponses',
  fileapi:'Fichiers et octets', 'performance-timeline':'Mesure de performance', 'hr-time':'Horloges monotones',
  'resource-timing':'Temps de chargement', 'navigation-timing':'Étapes de navigation', 'webvtt':'Texte synchronisé',
  'fullscreen':'Plein écran', 'selection-api':'Sélection de texte', 'web-locks':'Verrous de coordination',
  'uievents':'Événements clavier et souris', pointerevents:'Événements de pointeur',
  'svg':'Géométrie SVG', 'webcodecs':'Cadres et paquets multimédias', 'web-share':'Partage via l’interface utilisateur',
};
const precedence = {
  dom:100, html:95, 'web-animations':92, webaudio:91, geometry:90, fetch:89, streams:88, url:87,
  'cssom-view':86, cssom:86, fileapi:85, indexeddb:84, encoding:83,
};
const trier = (a,b) => (precedence[b.edition]||50)-(precedence[a.edition]||50) || a.name.localeCompare(b.name,'en');
const tg = (m)=>m.type==='attribute'?m.readonly?'lecture':'lecture/écriture':m.type==='field'?m.required?'champs requis':'champs facultatifs':m.type==='constructor'?'construction':m.type==='const'?'constantes':m.type==='operation'?'méthodes':m.type.includes('like')?'collection':'itération';
const motifType = (ot) => ot.type==='dictionary'?'dictionnaire':ot.type==='namespace'?'namespace':ot.type==='enum'?'énumération':ot.type==='typedef'?'type':'interface';
const phraseType = {
  dictionnaire:'Un dictionnaire Web IDL regroupe des champs nommés transmis ensemble.',
  namespace:'Un espace de noms regroupe des appels sans demander de construire une instance.',
  interface:'Le diagramme isole la surface déclarée de l’interface ; les membres hérités sont accessibles via le parent.',
  énumération:'Les branches sont des valeurs littérales distinctes du même type.',
  type:'Les branches donnent les formes acceptées par ce type Web IDL.',
};
const donnees = [];
const membresVus = new Set();
const rub = (ot)=>rubriques[ot.edition]||'Contrats du navigateur';
const nomType = s=>s.replace(/^css/u,'CSS');
const surfaceRattachee = new Set(['Window','Document','HTMLElement','Element','Node','URL','URLSearchParams','Response','Request','Headers','FormData','Blob','File','Worker','EventTarget','Event','CustomEvent','AbortController','AbortSignal','MutationObserver','IntersectionObserver','ResizeObserver','PerformanceObserver','CanvasRenderingContext2D','HTMLCanvasElement','DOMMatrix','DOMMatrixReadOnly','DOMPoint','DOMPointReadOnly','DOMRect','DOMRectReadOnly','DocumentFragment','ShadowRoot','Comment','Text','Range','Selection','DOMTokenList']);
for(const ot of [...types.values()].filter(o=>o.name).sort(trier)) {
  const {name:nom,inheritance:herite,url,membres,edition}=ot;
  if (!sansRisque(nom)||/^(?:CSSStyleDeclaration|WebSocket|CookieStore|CloseEvent)$|Legacy|Testing/u.test(nom)) continue;
  const doc = docPour(nom);
  const info = api[nom];
  const sorte=motifType(ot);
  const cleT=cle(idlOral(nom));
  const scoped = (slug,extension) => ({ref:'W3C Webref 3.88.0',url, path: `${edition}.idl · ${nom}${slug?'.'+slug:''}`, ...(extension?{documentation:extension}: {})});
  const ancien = existant(nom,idlOral(nom),`API ${nom}`,`API ${idlOral(nom)}`,`interface ${nom}`,`DOM ${nom}`,`JavaScript ${nom}`,`${nom} navigateur`);
  const membresDistincts = [...new Map(membres.filter(m=>m.type!=='operation'||m.name).map(m=>[m.type+':' + (m.name||'constructeur'),m])).values()];
  if(!ancien && !surfaceRattachee.has(nom) && (stable(info)||ot.type==='dictionary'&&membresDistincts.length>=2||ot.type==='enum'&&ot.values.length>=3&&/^(?:html|fetch|streams|geometry|webaudio|webvtt|webcodecs|svg|encoding|dom|cssom-view)$/u.test(edition))) {
    const alias=[qualifie(`${sorte} Web`,nom),`${nom} ${sorte} du navigateur`];
    if (ot.type==='enum') {
      const v=ot.values.map(o=>o.value);
      donnees.push({cle:`idl-${cleT}`,rubrique:rub(ot),nom:`${nom} — valeurs`,alias,
        description:`Pour ${nomType(nom)}, le standard énumère ${v.map(x=>x?`« ${x} »`:'la chaîne vide').join(', ')}. ${phraseType[sorte]}${v.length>4?' Quatre valeurs sont illustrées.':''}`,
        pied:`${v.length} valeurs du type ${nom}`,source:scoped(),figure:{modele:'syntaxe',regle:'valeur',alternatives:v.slice(0,4).map(x=>[[x||'""','texte']]),contexte:`${v.length} littéraux au total`}});
    } else if (membresDistincts.length || herite) {
      const groupés = Object.entries(Object.groupBy(membresDistincts,tg));
      const groupes=groupés.map(([label,a])=>[label,a.map(m=>[m.name||`new ${nom}`,m.idlType?idlType(m.idlType):'appel'])]);
      const exemple=groupés.slice(0,4).map(([label,a])=>`${label} : ${a.slice(0,2).map(m=>m.name||`new ${nom}`).join(', ')}`).join(' ; ');
      const base=herite?`Le parent est ${herite}. `:'';
      const desc=exemple?`Repères de ${nom} : ${exemple}. `:`${nom} spécialise ${herite} par son type ; aucun membre propre dans cette déclaration. `;
      donnees.push({cle:`idl-${cleT}`,rubrique:rub(ot),nom:`${nom} — ${sorte} Web`,alias,
        description:`${desc}${base}${phraseType[sorte]}`,pied:`${membresDistincts.length} membre(s) déclaré(s)${herite?` · ${herite}`:''}`,
        source:scoped(null,doc && sourceMDN(doc).url),figure:{modele:'interface',sorte,herite,groupes}});
    }
  }
  if (!stable(info) || !doc || ot.type!=='interface'&&!['namespace','interface mixin'].includes(ot.type)) continue;
  for(const [m,mdoc] of membresDistincts.flatMap(m=>{
    if(!m.name||!['attribute','operation'].includes(m.type)||m.name.startsWith('on')||!sansRisque(`${nom}.${m.name}`)||!stable(info[m.name])) return [];
    const mdoc=docPour(nom,m.name);
    return mdoc?[ [m,mdoc] ]:[];
  })) {
    const slug=`${nom}.${m.name}`, voc=idlOral(m.name);
    const isM=m.type==='operation', sorteM=isM?'méthode':'propriété';
    if (existant(slug,`${nom} ${m.name}`,`${sorteM} ${slug}`,`${sorteM} ${m.name}`,`API ${m.name}`,`${m.name} ${nom}`,`DOM ${m.name}`,`canal ${m.name}`)) continue;
    // Une méthode héritée/mixée garde une seule carte, chez le propriétaire
    // principal. Les copies SVG et les variantes ReadOnly ne sont pas comptées.
    const arbre = /^(?:HTML.*Element|SVG.*Element)$/u.test(nom)? (/^SVG/u.test(nom)?'elementSvg':'elementHtml') : nom.replace(/ReadOnly$/u,'');
    const comparable=`${arbre}/${m.type}/${m.name}`;
    if(membresVus.has(comparable)||/^(?:aria|webkit|moz|ms[A-Z])/u.test(m.name))continue;
    const type = idlType(m.idlType);
    const overload = membres.filter(v=>v.name===m.name&&v.type===m.type);
    const principal=overload.reduce((x,y)=>(y.arguments?.length||0)<(x.arguments?.length||0)?y:x);
    const args = principal.arguments||[];
    const retour = idlType(principal.idlType);
    const ndoc=descriptionMDN(mdoc,`api/${nom.toLowerCase()}/${m.name.toLowerCase()}`);
    if(!ndoc) continue;
    const contrat = isM ? `Appel ${nom}.${m.name} : ${args.length?args.map(a=>`${a.name} (${typeFR(idlType(a.idlType))}${a.optional?', facultatif':''})`).join(', '):'aucun argument dans la forme minimale'}. ${retour==='void'?'Pas de valeur de retour directe':`Résultat : ${typeFR(retour)}`}.${overload.length>1?` ${overload.length} signatures déclarées ; la courte est détaillée ici.`:''}` :
      `La propriété ${m.name} appartient à ${nom}. ${m.readonly?'Lecture seule':'Lecture et affectation'} : ${typeFR(type)}.${m.extAttrs.some(a=>a.name.startsWith('Reflect'))?' L’interface reflète un attribut du nœud HTML.':''}`;
    const pos=args.map(a=>[a.name,idlType(a.idlType),a.optional]);
    const exValues=args.map(arg=>exempleType(idlType(arg.idlType),arg.name));
    // Une valeur-type non contrainte est figurée comme une variable (jamais présentée comme résultat réel).
    const exemple=isM ? `objet.${m.name}(${args.map((p,i)=>exValues[i]??p.name).join(', ')})` : `${type!=='void'?'valeur = ':''}objet.${m.name}`;
    const sortie= isM ? [[retour==='void'?'appel accompli':retour,retour]] : [[type,type]];
    const autre=overload.find(v=>v!==principal&&v.arguments?.length!==args.length);
    if (isM && autre && pos.length<3) pos.push(...autre.arguments.slice(args.length,args.length+1).map(a=>[a.name,idlType(a.idlType),true]));
    donnees.push({cle:`idl-${cleT}-${cle(voc)}`,rubrique:rub(ot),nom:`${slug}${isM?'()':''}`,alias:[`${sorteM} Web ${oral(nom)} ${oral(m.name)}`,`${sorteM} ${oral(m.name)} de ${oral(nom)}`],description:`${ndoc.texte} ${contrat}`,
      pied:`${isM?(overload.length>1?`${overload.length} signatures`:`${args.length} paramètre(s)`):m.readonly?'Lecture seule':'Propriété modifiable'} · ${nom}`,
      source:{...scoped(m.name,sourceMDN(mdoc).url),citation:'MDN CC BY-SA', ...(ndoc.url?{traduction:ndoc.url}:{}),langue:ndoc.langue},
      figure:{modele:'contrat',entree:isM?(pos.length?pos:[[nom,'interface']]):[[nom,'interface'],...(!m.readonly?[['affectation',type,true]]:[])],sortie,pivot:m.name,portee:nom,exemple}});
    membresVus.add(comparable);
  }
}

const dansCSS = (s) => oral(s.replace(/::?/gu,'')).toLowerCase();
const absentes = /^(?:-.*|.*(?:-webkit|-moz|deprecated).*|margin-(?:top|right|bottom|left)|padding-(?:top|right|bottom|left)|border-(?:top|right|bottom|left)(?:-.*)?|border-(?:start|end)-(?:start|end)-radius|inset-inline-(?:start|end)|inset-block-(?:start|end)|margin-(?:inline|block)-(?:start|end)|padding-(?:inline|block)-(?:start|end)|scroll-margin-(?!inline$|block$).*|scroll-padding-(?!inline$|block$).*|overflow-[xy]|overscroll-behavior-[xy]|grid-(?:row|column)-(?:start|end)|font-feature-settings|font-variation-settings|animation-range-(?:start|end)|mask-border-.*|scroll-snap-coordinate|.*-decoration-break)$/u;
const grammaire = (g0) => {
  const groupes=[[]];
  const tk=g0.match(/<[^<>]+>|(?:[a-z][a-z0-9-]*\()|\|\||&&|[a-z0-9][a-z0-9-]*|\|[\s\S]?|[\[\]().,#*+?{}%/]/giu)||[];
  let prof=0;
  for(let i=0;i<tk.length;i++){
    const token=tk[i].trim();
    if (token==='|'&&prof===0){groupes.push([]);continue;}
    if (token==='['||token.endsWith('('))prof++;
    if (token===']'||token===')')prof=Math.max(0,prof-1);
    const precedent=groupes.at(-1).at(-1);
    if(/^[?+#*]$/u.test(token)&&precedent){precedent[0]+=token;precedent[1]='option';}
    else if(token)groupes.at(-1).push([token,token.startsWith('<')?'lien':'texte']);
  }
  return groupes.filter(a=>a.length);
};
const cRub = s => {
  if (/Color|Background|Mask|Border/i.test(s)) return 'Couleurs et décor CSS';
  if (/Box|Margin|Padding|Sizing|Position|Grid|Layout|Flex|Alignment/i.test(s)) return 'Disposition CSS';
  if (/Font|Text|Writing|Ruby|Inline/i.test(s)) return 'Texte et polices CSS';
  if (/Scroll|Overflow|Containment/i.test(s)) return 'Zones défilantes CSS';
  if (/Animation|Transition|Transform|Motion/i.test(s))return 'Mouvement CSS';
  return 'Grammaires CSS';
};
const exemplesCSS=(docs, nom)=>[...new Set([...docs.corps.matchAll(new RegExp(`^\\s*${nom}: ([^;\\n]+);`, 'gmu'))].map(m=>m[1]))].filter(s=>s.length<29 && !/^(?:inherit|initial|unset|revert(?:-layer)?)$/u.test(s));
const especes = [css.properties, css['at-rules'], css.types, css.selectors];
for(const [typeC,bcd] of especes.entries()){
  for(const nom of Object.keys(bcd).sort()) {
    if(!stable(bcd[nom])||absentes.test(nom)||!sansRisque(nom)||nom==='all'||nom==='allow-discrete')continue;
    const slug=nom.replace(/^[@:]+/gu,'');
    const pre=['propriété CSS','règle CSS','fonction CSS','sélecteur CSS'][typeC];
    const badges=['propriété','règle','type ou fonction','sélecteur'];
    const data=typeC===0?cssData.properties[nom]:typeC===1?cssData.atRules[`@${slug}`]:typeC===2?(cssData.syntaxes[nom]||cssData.syntaxes[nom+'()']):cssData.selectors[`${nom}`]||cssData.selectors[`${bcd[nom].__compat.description?.match(/<code>([^<]+)<\/code>/u)?.[1]}`];
    const dir=['properties','at-rules','values','selectors'][typeC];
    const doc=mdn(`css/reference/${dir}/${slug}`)||mdn(`css/${slug}`);
    if(!doc||existant(nom,`CSS ${nom}`,`${pre} ${nom}`,`CSS ${dansCSS(nom)}`,`${nom} en CSS`,`fonction ${slug}`,`pseudo classe ${slug}`,`pseudo element ${slug}`)||(!data&&typeC!==3))continue;
    const titre=typeC===1?`@${slug}`:typeC===3?bcd[nom].__compat.description?.match(/<code>([^<]+)<\/code>/u)?.[1]||`:${slug}`:typeC===2&&doc.title.includes('()')?`${slug}()`:nom;
    const exemples=typeC===0?exemplesCSS(doc,nom):[];
    const syntaxe=String(data?.syntax||'');
    if (!syntaxe || typeof data?.syntax!=='string' || syntaxe.includes('/*')) continue;
    const branches=grammaire(syntaxe);
    if(!branches.length) continue;
    const initial=typeof data.initial==='string'&&data.initial!=='seeProse'&&data.initial!=='perGrammar'?data.initial:'';
    const presentation = descriptionMDN(doc,`css/reference/${dir}/${slug}`);
    donnees.push({cle:`css-${typeC}-${cle(nom)}`,rubrique:cRub(data.groups?.[0]||''),nom:`${titre} — ${badges[typeC]} CSS`,alias:[`${pre} ${dansCSS(nom)}`,`${dansCSS(nom)} du langage CSS`],
      description:`${presentation?presentation.texte+' ':''}${titre} : ${syntaxe}.${initial?` Valeur initiale : ${initial}.`:''}${typeC===0&&typeof data.inherited==='boolean'?` ${data.inherited?'Se transmet par héritage CSS':'Non héritée par défaut'}.`:''}${exemples.length?` Valeurs déclarées dans la documentation : ${exemples.slice(0,3).join(' ; ')}.`:''}`,
      pied:exemples.length?`${nom}: ${exemples[0]};`:`${branches.length} branche(s) de grammaire`,source:{...sourceMDN(doc), ...(presentation?{citation:'MDN CC BY-SA', ...(presentation.url?{traduction:presentation.url}:{}),langue:presentation.langue}:{})},
      figure:{modele:'syntaxe',regle:badges[typeC],alternatives:branches,contexte:typeC===0?`CSS · ${exemples.slice(0,3).join(' / ')||data.groups?.[0]||'valeurs possibles'}`:data?.groups?.[0]||'CSS · syntaxe de référence',initial,herite:!!data.inherited}});
  }
}

const htmlCas = {
  abbr:['mot développé','abbr title="indice de prix"','IDP','inline'],
  article:['contenu autonome','article','parution','section'],
  aside:['complément lié','aside','encadré','section'],
  bdi:['isole le sens de lecture','bdi','العلم / Élodie','inline'],
  bdo:['impose une direction','bdo dir="rtl"','ABC → CBA','inline'],
  br:['saut de ligne','br','ligne A ↵ ligne B','vide'],
  caption:['titre de tableau','table > caption','Mesures du matin','table'],
  cite:['titre d’une œuvre','cite','Carnet des pluies','inline'],
  colgroup:['groupe de colonnes','colgroup > col','lot · prix','table'],
  datalist:['suggestions pour une saisie','input list="villes"','voir datalist#villes','liste'],
  del:['suppression éditoriale','del','ancienne valeur','inline'],
  dfn:['terme en cours de définition','dfn','méridien','inline'],
  dl:['association de termes et descriptions','dl > dt + dd','clé · valeur','liste'],
  em:['accent d’insistance','em','vraiment','inline'],
  figure:['objet autonome et sa légende','figure > figcaption','courbe et titre','section'],
  footer:['pied de sa section','footer','références','section'],
  hr:['rupture thématique','hr','thème A │ thème B','vide'],
  ins:['ajout éditorial','ins','nouvelle valeur','inline'],
  kbd:['saisie de l’utilisateur','kbd','Entrée','inline'],
  mark:['repère de pertinence','mark','résultat repéré','inline'],
  menu:['liste de commandes','menu > li','copier / trier','liste'],
  meter:['mesure dans un intervalle','meter max="60" value="18"','18 sur 60','scalaire'],
  noscript:['alternative au script désactivé','noscript','version texte','section'],
  optgroup:['groupe d’options de sélection','optgroup label="Est"','2 options à choisir','liste'],
  output:['résultat d’un calcul','output for="x y"','24','scalaire'],
  picture:['choix de sources d’une image','picture > source + img','grand écran / défaut','collection'],
  pre:['préserve les espaces','pre','deux lignes avec retrait','texte'],
  progress:['avancement d’une tâche','progress max="12" value="7"','7 sur 12','scalaire'],
  q:['courte citation incorporée','q','Il fait jour','inline'],
  ruby:['annotation de prononciation','ruby > rt','字 / zì','texte'],
  samp:['sortie de programme','samp','18 fichiers','inline'],
  section:['section thématique identifiable','section > h2','un thème','section'],
  search:['zone de recherche','search > form','filtrer la liste','section'],
  slot:['point d’insertion dans un arbre ombré','slot name="aide"','un nœud assigné','interface'],
  source:['source candidate pour un média','source type="audio/ogg"','type décrit','collection'],
  sub:['indice typographique','sub','H₂O','inline'],
  sup:['exposant typographique','sup','6²','inline'],
  tbody:['groupe de lignes du corps','tbody > tr','2 mesures','table'],
  template:['fragment inerte clonable','template > p','copie à insérer','interface'],
  tfoot:['lignes de synthèse','tfoot > tr','sommes par colonne','table'],
  th:['cellule d’en-tête','th scope="col"','Température','table'],
  time:['information temporelle lisible machine','time datetime="2030-05-03"','3 mai 2030','texte'],
  track:['piste annexe synchronisée','track kind="captions"','sous-titres WebVTT','flux'],
  var:['symbole variable','var','rayon r','inline'],
  wbr:['possibilité de coupure','wbr','motlong ↵ coupure','vide'],
};
for(const [nom,[effet,structure,val,type]] of Object.entries(htmlCas)) {
  if(!stable(html.elements[nom])||existant(nom,`élément ${nom}`,`balise ${nom}`,`HTML ${nom}`,`balise HTML ${nom}`)) continue;
  const mdnPath=`html/reference/elements/${nom}`;
  const doc=mdn(mdnPath)||mdn(`html/element/${nom}`);
  if(!doc)continue;
  donnees.push({cle:`html-${nom}`,rubrique:'Sémantique HTML',nom:`<${nom}> — ${effet}`,alias:[`élément HTML ${nom}`,`balise ${nom} du document HTML`],
    description:`L’élément HTML <${nom}> sert à ${effet.replace(/^saut de /u,'introduire un saut de ').replace(/^préserve /u,'préserver ').replace(/^isole /u,'isoler ').replace(/^impose /u,'imposer ').replace(/^(?:objet|terme|titre|courte|association|liste|repère|groupe|pied|alternative|cellule|point|mesure|résultat|choix|avancement|fragment|section|zone|information|sortie|indice|exposant|rupture|complément|contenu|suppression|ajout|accent|symbole|saisie|annotation|piste|possibilité|source|lignes|suggestions)\b/u,x=>`désigner : ${x}`)}. L’illustration lie ${structure} à son usage : ${val}. Le libellé ne prescrit pas une apparence CSS.`,
    pied:`HTML · ${effet}`,source:sourceMDN(doc),figure:{modele:'contrat',entree:[[structure,'texte']],sortie:[[val,type]],pivot:`<${nom}>`,portee:effet}});
}
console.log('Types Web',types.size,'membres retenus',membresVus.size, 'grilles',donnees.length, fichiers(join(tech,'mdn/files/en-us/web/api')).length);
enregistrer('web',donnees);
