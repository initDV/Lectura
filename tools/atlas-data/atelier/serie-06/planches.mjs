// Grammaires graphiques de la série 06. Positions et longueurs codent des faits :
// ordre et composition syntaxiques, arité/type, dépendances ou champs d’un schéma.
// Aucun titre, id, hasard ni hachage ne détermine le dessin (hors taille du texte).
import { atelier, a, d, g, n, p, r, t, M, O, B, I, F, L, S, Z, P, R } from '../dessin.mjs';
import { cles } from '../../../../src/modules/atlas/calage.js';

export const fonds = Object.freeze({
  termux: { titre: 'Termux — paquets Android', etiquette: 'Termux', teinte: M,
    ref: 'Termux Packages · recettes', base: 'https://github.com/termux/termux-packages/blob/0e96897baaf67e3ace77a8cb9092813354a02fd1/packages/' },
  github: { titre: 'GitHub — dépôts et API', etiquette: 'GitHub', teinte: O,
    ref: 'GitHub REST OpenAPI · MIT', base: 'https://github.com/github/rest-api-description/blob/66d1db00bc82dd9b5af7f4d8c5fd56f7c3f56913/descriptions/api.github.com/api.github.com.json' },
  python: { titre: 'Scripts et programmation — Python', etiquette: 'Python', teinte: M,
    ref: 'CPython 3.13.5 · documentation PSF', base: 'https://github.com/python/cpython/blob/6cb20a219a860eaf687b2d968b41c480c7461909/Doc/library/' },
  node: { titre: 'Scripts et programmation — Node.js', etiquette: 'Node', teinte: B,
    ref: '@types/node 22.15.3 · MIT', base: 'https://unpkg.com/@types/node@22.15.3/' },
  go: { titre: 'Programmation — Go', etiquette: 'Go', teinte: B,
    ref: 'Go 1.24.2 · BSD-3-Clause', base: 'https://github.com/golang/go/blob/49860cf92a9a3ba434d2bc393faaefabe48d181e/src/' },
  java: { titre: 'Programmation — Java', etiquette: 'Java', teinte: P,
    ref: 'OpenJDK 25 · API et structure', base: 'https://github.com/openjdk/jdk/blob/6c48f4ed707bf0b15f9b6098de30db8aae6fa40f/src/' },
});
const make = new Map(Object.entries(fonds).map(([k, d0]) => [k, atelier(`pratique-${k}`, 'Tech', d0.titre, d0.teinte)]));
const seq = s => cles(s).join(' ');
const qualify = s => s.replace(/[^\p{L}\p{N}_\s-]/gu, ' ').replace(/\s+/gu, ' ').trim();
const slug = s => seq(s.replaceAll('_', ' ')).replace(/[^a-z0-9 ]/gu, '').trim().replace(/ +/gu, '-');
const palette = [M, B, O, P, R, S];
const clamp = (x, lo, hi) => Math.max(lo, Math.min(hi, x));
const mini = (s, l) => s.length <= l ? s : `${s.slice(0, l-1).trimEnd()}…`;
const lw = (x, y, X, Y, c=L, w=1.35) => p(`M${n(x)} ${n(y)}L${n(X)} ${n(Y)}`, c, w);
const label = (x, y, s, largeur = 110, c = I, max = 12, align = 'middle') =>
  t(x, y, s, c, n(Math.min(max, largeur / Math.max(1, .74 * s.length))), align);
const note = (x, y, s, largeur = 360) => label(x, y, s, largeur, S, 10.4);
const angle = (x, y, x1, y1, c) => p(`M${n(x)} ${n(y)}H${n(x1)}V${n(y1)}`, c, 1.55);
const natures = (ty0, flag = '') => {
  const ty = ty0.toLowerCase();
  if (flag === '*') return 'liste';
  if (/\b(?:void|none|null|undefined|bool|boolean)\b/u.test(ty)) return 'état';
  if (/callback|=>|\bfunc\b|function|consumer|supplier|predicate|operator|handler/u.test(ty)) return 'appel';
  if (/promise|future|stream|chan |reader|writer|iter|cursor|async/u.test(ty)) return 'flux';
  if (/\[\]|^\[|array|tuple|list|map|^set|collection|\bobject\[\]/u.test(ty)) return 'liste';
  if (/\b(?:str|string|char|text|bytes|rune)\b/u.test(ty)) return 'texte';
  if (/\b(?:number|int|integer|double|float|long|short|byte|size|bigint|uint\w*|int[0-9]+|float[0-9]+)\b/u.test(ty)) return 'nombre';
  if (!ty || ty === '?') return 'inconnu';
  return 'objet';
};
function mark(x, y, ty, C, s = 1) {
  const X = v => n(x+v*s), Y = v => n(y+v*s);
  if (ty === 'état' || ty === 'condition') return p(`M${X(-6)} ${y}L${x} ${Y(-7)} ${X(6)} ${y} ${x} ${Y(7)}Z`, C, 1.6, Z);
  if (ty === 'liste' || ty === 'écriture') return p(`M${X(-7)} ${Y(-5)}H${X(-3)}V${Y(5)}H${X(-7)}ZM${X(-1)} ${Y(-6)}H${X(3)}V${Y(6)}H${X(-1)}ZM${X(5)} ${Y(-4)}H${X(8)}V${Y(4)}H${X(5)}Z`, C, 1.45, F);
  if (ty === 'texte' || ty === 'lecture') return p(`M${X(-7)} ${Y(-4)}H${X(7)}M${X(-7)} ${y}H${X(4)}M${X(-7)} ${Y(4)}H${X(7)}`, C, 1.5);
  if (ty === 'flux' || ty === 'concurrence') return p(`M${X(-7)} ${Y(2)}Q${X(-4)} ${Y(-8)} ${x} ${Y(0)}T${X(8)} ${Y(-2)}`, C, 1.8);
  if (ty === 'objet' || ty === 'création') return r(X(-6), Y(-6), n(12*s), n(12*s), Z, C, 1.8);
  if (ty === 'retour' || ty === 'sortie') return p(`M${X(-5)} ${Y(-5)}H${X(6)}V${Y(5)}H${X(-5)}ZM${X(-9)} ${y}H${X(1)}`, C, 1.5, F);
  if (ty === 'appel' || ty === 'exception') return p(`M${X(-6)} ${Y(6)}L${X(-6)} ${Y(-6)} ${X(7)} ${y}Z`, C, 1.65, F);
  if (ty === 'boucle') return p(`M${X(5)} ${Y(4)}a${n(6*s)} ${n(6*s)} 0 1 1 ${n(X(4)-X(7))} ${n(Y(-4)-Y(4))}m${n(3*s)} 0v${n(5*s)}h${n(-5*s)}`,C,1.6);
  if (ty === 'index') return p(`M${X(-3)} ${Y(-6)}H${X(-7)}V${Y(6)}H${X(-3)}M${X(3)} ${Y(-6)}H${X(7)}V${Y(6)}H${X(3)}`, C, 1.65);
  return d(x, y, n((ty === 'inconnu' ? 3 : 5)*s), F, C);
}
const abrev = { condition: 'condition', boucle: 'boucle', appel: 'appel', retour: 'retour',
  écriture: 'affect.', déclaration: 'décl.', création: 'création', exception: 'erreur', index: 'indice', sortie: 'sortie', calcul: 'calcul', concurrence: 'concurr.', lecture: 'lecture', valeur: 'valeur', bloc: 'bloc' };
const ccat = { condition: O, exception: R, retour: M, sortie: M, déclaration: S, valeur: S, boucle: P,
  lecture: B, écriture: O, concurrence: P, calcul: B, appel: M, création: B, index: O, bloc: S };
const juxtaposer = (types, max = 4) => types.length > max ? [...types.slice(0,max-1), [`+${types.length-max+1}`, '', '']] : types;
const complexite = ty => Math.min(7, [...ty.matchAll(/[\[\]<>|?*]/gu)].length);
function cellule(x, y, w, h, [nom, ty, flag = ''], C, compacte) {
  const nature = natures(ty, flag);
  const ligne = compacte ? (ty || nom) : `${flag === '*' ? '…' : ''}${nom}${flag === '?' ? ' ?' : ''}`;
  const graph = r(x, y, w, h, Z, C, flag === '?' ? 9 : 2.5) +
    mark(n(x+10), n(y+h/2), nature, C, .7) +
    label(n(x+20+(w-20)/2), compacte ? n(y+h/2+3.4) : y+11, mini(ligne, 38), w-22, I, 10.3) +
    (compacte || !ty ? '' : label(n(x+20+(w-20)/2), y+23, mini(ty, 43), w-22, S, 9.5));
  // Marque de profondeur/union de type et non longueur du nom de paramètre.
  return graph + (complexite(ty) ? lw(x+5, y+h-1, x+5+Math.min(w-10, 4*complexite(ty)), y+h-1, C, 2) : '');
}
function bande(args, x, y, w, h, max, C, compacte = true) {
  const items = juxtaposer(args, max);
  if (!items.length) return lw(x+9,y+h/2,x+w-9,y+h/2,L) + label(x+w/2, y+h/2+3.4,'∅',18,S);
  const poids = items.map(([, ty, flag]) => 1+.055*complexite(ty)+(flag === '*' ? .19 : 0));
  const e = (w - 4*(items.length-1))/poids.reduce((x0, y0) => x0+y0, 0);
  let xx = x;
  return items.map((item,i) => {
    const ww = n(e*poids[i]);
    const art = cellule(n(xx), y, ww, h, item, C, compacte);
    xx += ww+4;
    return art;
  }).join('');
}
const sortie = (out, d0) => out.length ? out.map(ty => [ty,ty,'']) : d0.sorte === 'constructeur'
  ? [[d0.nom,d0.nom,'']] : (d0.lang === 'python' ? [['?', '', '']] : []);
function profil(d0) {
  const [nb, steps, totals] = d0.profil;
  const [ins, outs] = d0.formes[0];
  let art = bande(ins, 23, 62, 224, 22, 4, B) + a(251,73,274,73,M) + bande(sortie(outs, d0),280,62,116,22,2,O);
  const xs = steps.map((_,i) => n(210 + (i-(steps.length-1)/2) * Math.min(71, 295/Math.max(1,steps.length-1))));
  art += label(26, 99, 'STRUCTURE DU CORPS', 150, S, 10.1, 'start') +
    label(394, 99, `${nb} instruction${nb>1?'s':''} au 1er niveau`, 170, S, 10.1, 'end');
  for (const [i, [ordre, type, profondeur, detail]] of steps.entries()) {
    const x = xs[i], C = ccat[type] ?? S;
    if (i > 0) {
      const prev = steps[i-1][0];
      if (ordre-prev > 1) {
        const milieu = n((xs[i-1]+x)/2);
        art += lw(xs[i-1]+10,121,milieu-8,121)+lw(milieu+8,121,x-10,121) + note(milieu,125,'…',16);
      } else art += a(xs[i-1]+10,121,x-10,121,L);
    }
    const tri = detail.slice().sort((u,v) => v[1]-u[1] || u[0].localeCompare(v[0], 'fr')).slice(0,5);
    const etage = 141+n(Math.min(9, profondeur)*1.65);
    art += mark(x,121,type,C,1.11) + lw(x,130,x,etage,C) + d(x,etage,2.3,C) +
      label(x, 111, `${ordre}`, 20, S, 9.2) + label(x, 175, abrev[type], 62, C, 10.2);
    for (const [j, [cat, count]] of tri.entries()) {
      const off = (j-(tri.length-1)/2)*8, xx = n(x+off);
      art += p(`M${x} ${etage}H${xx}v${n(3+Math.min(10,Math.log2(count+1)*4))}`, ccat[cat], 2.2);
    }
  }
  const liste = totals.slice().sort((u,v) => v[1]-u[1] || u[0].localeCompare(v[0],'fr')).slice(0,4);
  const total = totals.reduce((acc,u)=>acc+u[1],0);
  if (total) {
    const lit = liste.map(([cat,c])=>`${c} ${abrev[cat]}`).join(' · ');
    let x = 26;
    for (const [cat,count] of liste) {
      const w = (368*count)/total;
      art += lw(x,185,x+w,185,ccat[cat],3.3);
      x += w;
    }
    if (x < 393.95) art += lw(x,185,394,185,L,3.3);
    art += note(210,199,`${lit}${liste.length<totals.length?' · autres':''}`);
  }
  return { art, zone: [22, 91, 376, 111], trajet: steps.length > 1 ? [xs[0],121,xs.at(-1),121] : null,
    pied: 'Carte statique : ordre du code, pas ordre d’exécution' };
}
function contrat(d0) {
  const vues = d0.formes?.slice(0,3) ?? [];
  let art = label(34, 75, 'PARAMÈTRES DÉCLARÉS', 220, B, 10, 'start') +
    label(386, 75, 'RÉSULTAT', 110, O, 10, 'end');
  for (const [i, [ins, out]] of vues.entries()) {
    const y = vues.length === 1 ? 107 : 81+i*36;
    const op = sortie(out,d0);
    art += bande(ins,24,y,237,30,4,B,false) + a(267,y+15,290,y+15,M) + bande(op,298,y,98,30,2,O,false);
  }
  if (!vues.length) art += mark(210,128,'lecture',B,2) + label(210,160,d0.sorte,188,B,14);
  const throws = d0.exceptions ?? [];
  art += vues.length === 1 && throws.length ? label(210,168,mini(`Exceptions : ${throws.join(', ')}`, 88), 367, R, 10.6)
    : note(210,194, d0.formes?.length > 1 ? `${d0.formes.length} signatures regroupées · ${vues.length} affichées` : '∅ : aucun paramètre / retour · ? : non indiqué');
  return {art, zone:[22,68,376,126], trajet:null, pied: 'Contrat déclaré, pas un programme lancé'};
}
function groupes(d0) {
  const group = d0.groupes.slice(0,4), parents=d0.herite ?? [];
  const total = d0.groupes.reduce((sum, [, members]) => sum+members.length,0);
  let art = r(160,66,100,27,Z,M,5) + label(210,83,mini(d0.nom,28),89,I,12);
  if (parents.length) {
    const ph = parents.slice(0,2);
    for (const [i, v] of ph.entries()) {
      const x=i===0?33:276, l=112, to=i===0?160:260;
      art += lw(i===0?x+l:x,80,to,80,L)+r(x,69,l,22,F,L,2)+label(x+l/2,83,mini(v,22),l-7,S,10.5);
    }
  }
  for (const [i, [kind, members]] of group.entries()) {
    const x = n(210+(i-(group.length-1)/2)*Math.min(126,352/group.length));
    const w = Math.min(115, Math.floor(358/group.length));
    const C = palette[i];
    art += angle(210,94,x,106,C) + d(x,106,3,C) + label(x,121,`${kind} · ${members.length}`,w-2,C,10.3);
    for (const [j, [nom, type, args]] of members.slice(0,2).entries()) {
      const y=128+j*23, xx=n(x-w/2);
      art+=r(xx,y,w,18,Z,C,2.4)+mark(xx+9,y+9,natures(type),C,.66)+label(x+5,y+12,mini(nom,21),w-23,I,9.9);
      if(args) art+=lw(xx+3,y+17,xx+3+Math.min(args*6,w-6),y+17,C,2);
    }
    art += lw(x-w/2,181,x-w/2+w*members.length/total,181,C,3.9);
    if (members.length>2) art+=note(x,198,`+ ${members.length-2}`,w);
  }
  return { art, zone:[26,65,368,136], trajet:null, pied:'Membres publics déclarés · barre : part du groupe' };
}
const apiTypes = { string:'texte', array:'liste', integer:'nombre', number:'nombre', boolean:'état', object:'objet', combinaison:'liste', valeur:'inconnu' };
function github(d0) {
  const chemin=d0.chemin;
  const cheminLines = chemin.length > 53 ? chemin.match(/.{1,51}(?:\/|$)/gu) ?? [chemin] : [chemin];
  let art=r(23,63,40,22,Z,M,3)+label(43,78,'GET',37,M,11.2);
  art+=cheminLines.slice(0,2).map((l,i)=>label(72,72+12*i,mini(l,70),322,I,11.8,'start')).join('');
  const route = d0.chemin.split('/').filter(Boolean);
  for(const [i, piece] of route.entries()) {
    const x=n(35+i*350/Math.max(1,route.length-1)), c=piece.startsWith('{')?O:B;
    if(i) art+=lw(n(x-350/Math.max(1,route.length-1)),96,x,96,L);
    art+=mark(x,96,piece.startsWith('{')?'objet':'texte',c,.72);
  }
  const Q=d0.query.slice(0,4), y0=119, limite=169;
  art+=label(29,115,'REQUÊTE',143,B,10,'start')+label(210,115,'RÉPONSE JSON 200',204,M,10,'start');
  if(Q.length){
    for(const [i,[nm,ty,req]] of Q.entries()) {
      const y=y0+i*(limite-y0)/Math.max(1,Q.length-1);
      art+=mark(37,n(y+8),apiTypes[ty],req?O:B,.7)+label(48,n(y+12),mini(nm,26),98,I,10,'start');
    }
  }else art+=note(72,145,'aucun filtre',93);
  const codes=d0.codes.filter(x=>x!=='200');
  art+=a(146,151,183,151,M)+mark(195,151,apiTypes[d0.reponse],M,1.18);
  const attrs=d0.champs.filter(([k])=> !/^(?:node_id|url|html_url|avatar_url)$/u.test(k));
  const cs=(attrs.length>=4?attrs:d0.champs).slice(0,5);
  for(const [i,[k,ty,req,num]] of cs.entries()) {
    const y=128+i*(61/Math.max(1,cs.length-1)), c=req?M:P;
    art+=angle(203,151,218,y,c)+lw(218,y,234,y,c)+mark(243,n(y),apiTypes[ty],c,.71)+
      label(255,n(y+3.5),mini(k,29),137,I,10.2,'start');
    if(num) art+=lw(386-Math.min(32,num*2),y+5,386,y+5,c,2);
  }
  if(!cs.length) art+=label(244,156,'table de valeurs',146,M,11,'start');
  if(codes.length) art+=note(104,201,`Autres : ${codes.slice(0,4).join(' / ')}`,157);
  return {art,zone:[26,99,367,104],trajet:[73,151,146,151,193,151,244,151],
    pied:`${d0.pagination?'Lien de pagination · ':''}${d0.champs.length} champs déclarés • extrait du schéma`};
}
function termux(d0) {
  const entries=d0.relations.filter(([, deps])=>deps.length);
  const total=entries.reduce((sum,[,deps])=>sum+deps.length,0);
  const compact = entries.length>3;
  const xs=entries.map((_,i)=>n(210+(i-(entries.length-1)/2)*Math.min(125,370/entries.length)));
  const midY=80;
  let art=r(143,midY-13,134,26,Z,M,5)+label(210,midY+4,mini(d0.nom,26),125,I,13);
  if(d0.version) art+=label(288,midY+4,mini(d0.version,19),105,S,10.2,'start');
  if(d0.build) art+=label(132,midY+4,d0.build,104,B,10.2,'end')+lw(133,midY,143,midY,B);
  for (const [i, [rel, names]] of entries.entries()) {
    const x=xs[i], C=palette[d0.relations.findIndex(([R0])=>R0===rel)], w=Math.min(120,Math.floor(364/entries.length));
    art += angle(210,midY+13,x,111,C)+d(x,111,3,C)+label(x,125,mini(rel,28),w-1,C,10.7);
    for(const [j, name] of names.slice(0,compact?2:3).entries()) {
      const Y=133+j*17;
      const suivi=d0.liens[name];
      const x0=n(x-w/2);
      art+=r(x0,Y,w,14,Z,C,name.includes(' | ')?7:2)+label(x,Y+10,mini(name,compact?18:24),w-6,I,9.4);
      if(suivi>0) art+=lw(x0+3,Y+13,x0+3+Math.min(w-7,5+10*Math.log2(1+suivi)),Y+13,C,2);
    }
    const h=clamp(8+Math.log2(names.length)*15,8,65);
    art+=lw(x-w/2,184,x-w/2+Math.min(w-17,h),184,C,3.2);
    art+=label(x,198,`${names.length} élément${names.length===1?'':'s'}`,w,S,9.4);
  }
  return { art, zone:[23,95,373,108], trajet: xs.length>1?[210,94,210,111,xs[0],111]:null,
    pied:`${total} lien${total===1?'':'s'} · trait sous un nom : exigences de ce paquet` };
}

const langLabel = (type, scope) => type === 'node' ? `Node ${qualify(scope)}` : `${fonds[type].etiquette} ${qualify(scope)}`;
const scopes = { java: s => s.replace(/^java[.]/u,''), python: s=>s, node:s=>s, go:s=>s };
const prefix = s => s ? `${s}.` : '';
export function identite(type, d0) {
  if (type==='termux') {
    const prononce=qualify(d0.nom.replaceAll('+',' plus '));
    return { cle:slug(prononce), nom:`${d0.nom} · paquet Termux`, alias:`paquet Termux ${prononce}|${prononce} sur Termux`,
      rubrique:d0.rubrique, titre:`${d0.nom} · paquet` };
  }
  if (type==='github') {
    const [rubrique, op] = d0.nom.split('/');
    return { cle:slug(d0.nom), nom:`GitHub REST · ${rubrique}/${op}`, titre:mini(op,46), rubrique,
      alias:`API GitHub ${rubrique} ${op}|route GitHub ${op} ${rubrique}` };
  }
  const { portee, parent, nom, sorte }=d0;
  const sc = qualify(scopes[type](portee)), lang = fonds[type].etiquette, obj = qualify(parent);
  const qual = `${prefix(parent)}${nom}`;
  const suffix = sorte==='type'||sorte==='propriété' ? '' : '()';
  const champ = sorte==='constructeur' ? 'constructeur ' : '';
  // Langage + espace de noms + membre. Le motif n’est jamais l’API nue.
  const titre = type==='go'&&parent ? `(${parent}).${nom}${suffix}` : `${qual}${suffix}`;
  const e1 = qualify(`${nom} ${champ}de ${lang} ${sc} ${obj}`);
  const e2 = qualify(`${langLabel(type,sc)} ${obj} ${champ}${nom}`);
  return { cle:slug(`${portee} ${parent} ${nom} ${sorte}`), nom:`${titre} · ${lang} ${portee}`, titre:mini(titre,53),
    alias:`${e1}|${e2}`, rubrique:portee };
}

export function ficheReference(type, d0) {
  d0 = {...d0, lang: type};
  const Fd=fonds[type], { cle, nom, titre, alias, rubrique }=identite(type,d0);
  let vue, description, lieu, u;
  if (type==='termux') {
    vue=termux(d0);
    const relations=d0.relations.filter(([,deps])=>deps.length).map(([rel,deps])=>`${rel} : ${deps.slice(0,10).join(', ')}${deps.length>10?` (+${deps.length-10})`:''}`).join(' ; ');
    description=`Paquet ${d0.nom} dans le dépôt Termux. ${d0.rubrique}. ${d0.version ? `Version relevée : ${d0.version}. ` : ''}${relations}. Les traits sous les noms comparent les nombres d’exigences relevées.`;
    lieu=`packages/${d0.chemin}`; u=Fd.base+d0.chemin;
  } else if (type==='github') {
    vue=github(d0);
    const attrs=d0.champs.slice(0,14).map(([k, ty])=>`${k} (${ty})`).join(', ');
    description=`Lecture de métadonnées GitHub, sans modification du dépôt : GET ${d0.chemin}. ${d0.resume}. Réponse JSON : ${d0.reponse}${attrs ? ` ; ${attrs}` : ''}.`;
    lieu=`GET ${d0.chemin}`; u=Fd.base;
  } else {
    vue=d0.groupes?groupes(d0):d0.profil&&d0.formes?.length ? profil(d0) : contrat(d0);
    const qualifier=`${d0.sorte[0].toUpperCase()+d0.sorte.slice(1)} ${prefix(d0.parent)}${d0.nom} dans ${d0.portee}.`;
    const format=([ins,out]) => `${ins.length?ins.map(([k,v,f])=>`${f==='*'?'…':''}${k}${f==='?'?'?':''}${v?` : ${mini(v,62)}`:''}`).join(', '):'∅'} → ${out.join(', ') || (d0.sorte==='constructeur'?d0.nom:type==='python'?'non indiqué':'∅')}`;
    const decl=d0.formes?.length ? ` ${d0.formes.slice(0,3).map(format).join(' ; ')}${d0.formes.length>3?` ; ${d0.formes.length-3} autre(s) signature(s)`:''}.` : '';
    const profilInfo=d0.profil ? ` Le corps figuré comporte ${d0.profil[0]} instruction(s) au premier niveau.` : '';
    const types=d0.groupes ? ` Membres déclarés : ${d0.groupes.map(([cat, v])=>`${v.length} ${cat.toLowerCase()}`).join(', ')}.` : '';
    description=qualifier+decl+profilInfo+types;
    lieu=`${d0.chemin}:${d0.ligne}`; u=Fd.base+d0.chemin+(type==='node'?'':`#L${d0.ligne}`);
  }
  const fiche=make.get(type)(cle,rubrique,nom,alias,description,vue.art,vue.pied,[g(alias,vue.zone,vue.trajet)],
    { titre, tailleTitre:n(Math.min(20, 368/(.69*titre.length))) });
  return {...fiche, source:{ ref:Fd.ref, path:lieu,url:u,
    ...(type==='termux' && d0.licence?{ citation:`Licence indiquée dans la recette : ${d0.licence}` }:{}),
    ...(type==='github' && /^https:\/\/docs\.github\.com\//u.test(d0.doc)?{ documentation:d0.doc }:{}),
    ...(type==='python' && d0.implementation ? { documentation:`https://github.com/python/cpython/blob/6cb20a219a860eaf687b2d968b41c480c7461909/${d0.implementation}#L${d0.debut}` }:{}) }};
}
