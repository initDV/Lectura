// Les tracés montrent des données/relations du sujet. Aucune position n'est
// calculée à partir de l'identifiant, d'un numéro de carte ou d'un hasard.
import { atelier, g, a, d, k, m, p, pts, r, n, B, I, L, M, O, R, S, Z } from '../dessin.mjs';

export const familles = Object.freeze({
  linux: ['Tech', 'Linux, Termux et réseau', M], web: ['Tech', 'Développement Web', B],
  defense: ['Tech', 'Cybersécurité défensive', O], git: ['Tech', 'Git', O],
  sql: ['Tech', 'Bases de données', B], prog: ['Tech', 'Programmation', B],
  maths: ['Mathématiques', 'Mathématiques — approfondissements', M], elec: ['Tech', 'Électronique', O],
  ia: ['Tech', 'Intelligence artificielle', B],
});
const clamp = (x, a0, a1) => Math.min(a1, Math.max(a0, x));
const q = (x,y,s,c=S,f=11) => m(x,y,s,c,f);
const ligne = (x,y,X,Y,c=L,w=1.6) => p(`M${n(x)} ${n(y)}L${n(X)} ${n(Y)}`,c,w);
const mini = (s, limite=38) => s.length <= limite ? s : s.slice(0, limite-1).trimEnd() + '…';
const mesure = s => [...s].reduce((s0,k0)=>s0+('ilI.,:|![]'.includes(k0)?.36:'MW@→%'.includes(k0)?1.13:/[\p{Script=Han}\p{Script=Arabic}\p{Script=Katakana}]/u.test(k0)?1.15:.69),0);
const assure = (s,largeur,taille=11) => n(Math.min(taille,largeur/Math.max(1,mesure(s))));
const mots = (s, limite, lmax=2) => {
  const places = [];
  for (const mot of String(s).split(/\s+/u).filter(Boolean)) {
    const i = places.length-1;
    if (i>=0 && places[i].length+mot.length+1<=limite) places[i]+=' '+mot;
    else if (places.length < lmax) places.push(mini(mot,limite));
    else { places[i] = mini(places[i]+' …',limite); break; }
  }
  return places;
};
const palette = [M,B,O,S];

// Une marque encode une forme de donnée (scalaire, chaîne, collection,
// flux, référence, valeur optionnelle, opération). Les classes sont aussi
// écrites quand elles sont nécessaires à la lecture, jamais par couleur seule.
export function nature(type) {
  if (!type) return 'scalaire';
  const s=type.toLowerCase();
  if (/callback|func|paramétr|règle|choix|operation|action/.test(s)) return 'appel';
  if (/promise|event|stream|flux|iterator|signal|async/.test(s)) return 'flux';
  if (/\[|\.\.\.|array|sequence|matrix|tuple|record|map|list|set\b|jsonb|table|collection|séquence/.test(s)) return 'liste';
  if (/\*|\bref\b|handle|\bfd\b|objet|interface|node|object|path|struct|element|pointeur/.test(s)) return 'lien';
  if (/text|string|char|chaîne|ligne|octet|byte/.test(s)) return 'texte';
  if (/bool|vide|absent|option|void|null|unique/.test(s)) return 'option';
  return 'scalaire';
}
function glyphe(x,y,c,type,taille=1) {
  const u=v=>n(x+v*taille), v=h=>n(y+h*taille);
  const rect=(dx,dy,w,h)=>r(u(dx),v(dy),w*taille,h*taille,Z,c,1,1.45);
  const path=s=>p(s,c,1.65);
  switch(nature(type)){
    case 'liste': return rect(-7,-6,5,12)+rect(0,-3,5,9)+rect(7,-8,5,14);
    case 'texte': return path(`M${u(-8)} ${v(-6)}H${u(8)}M${u(-8)} ${v(0)}H${u(5)}M${u(-8)} ${v(6)}H${u(8)}`);
    case 'lien': return rect(-9,-8,8,8)+rect(2,0,8,8)+path(`M${u(-1)} ${v(-4)}h${n(7*taille)}V${v(0)}`);
    case 'flux': return path(`M${u(-10)} ${v(2)}q${n(4*taille)} ${n(-12*taille)} ${n(10*taille)} 0t${n(10*taille)} 0`)+d(u(10),v(2),2.3*taille,c);
    case 'option': return path(`M${u(-8)} ${v(0)}L${u(0)} ${v(-7)} ${u(8)} ${v(0)} ${u(0)} ${v(7)}z`);
    case 'appel': return path(`M${u(-7)} ${v(-7)}L${u(7)} ${v(0)} ${u(-7)} ${v(7)}z`);
    default: return d(x,y,5.4*taille,Z,c,1.7)+d(x,y,2*taille,c);
  }
}
function boite(x,y,libelle,type,c,max=133) {
  const l=mots(libelle,Math.floor((max-22)/7.15),2), w=clamp(26+8.15*Math.max(3,...l.map(mesure)),50,max);
  const h=l.length===1?23:34;
  const x0=n(x-w/2), y0=n(y-h/2);
  const texte=l.map((s,i)=>q(n(x+7),n(y+4+(i-(l.length-1)/2)*11.5),s,I,10.6)).join('');
  return { x0, x1:n(x+w/2), y0, h, art:r(x0,y0,n(w),h,Z,c,5,1.35)+glyphe(n(x-w/2+12),y,c,type,.62)+texte };
}
const positions = (nb,y0=81,y1=188) => nb===1 ? [y0*.46+y1*.54] : Array.from({length:nb},(_,i)=>n(y0+(y1-y0)*i/(nb-1)));

function contrat({entree=[],sortie=[],pivot,portee, exemple}) {
  const ins=entree.slice(0,4), outs=sortie.slice(0,4);
  const yp=129, xa=94, xb=330;
  let art='';
  const mid=boite(211,yp,pivot || 'opération','appel',M,101);
  const yBas=exemple ? 160 : 184;
  const yHaut=portee ? 91 : 78;
  for (const [cotes, x, gauche] of [[ins,xa,true],[outs,xb,false]]) {
    for (const [i,y] of positions(cotes.length,yHaut,yBas).entries()) {
      const [s,ty,facultatif]=cotes[i];
      const b=boite(x,y,s,ty,gauche?B:O,142);
      const xdepart=gauche?b.x1:mid.x1, xfin=gauche?mid.x0:b.x0, u=n((xdepart+xfin)/2);
      const ydepart=gauche?y:yp, yfin=gauche?yp:y;
      art+=p(`M${xdepart} ${ydepart}H${u}V${yfin}H${xfin}`,facultatif?S:gauche?B:O,1.35)+d(u,ydepart,2.45,facultatif?L:gauche?B:O)+b.art;
    }
  }
  art+=mid.art;
  if (portee) {const u=mini(portee,55);art+=q(210,71,u,S,assure(u,358,11.3));}
  if (exemple) {
    const s=mini(exemple,62);
    art+=ligne(42,183,378,183,L)+d(49,195,3.1,M)+k(60,199,s,I,clamp(370/(.76*s.length),8,11));
  }
  return {art,zone:[25,63,370,139],trajet:[128,129,172,129,250,129,298,129]};
}

function interfaceVue({sorte, herite, groupes, exposure}) {
  const visible=groupes.filter(e=>e[1].length).slice(0,4);
  const haut=herite?75:81;
  const b=boite(210,haut,herite ? `hérite de ${herite}` : sorte, 'interface',O,238);
  let art=b.art;
  if (herite) art+=q(58,haut+4,'parent',O);
  // Chaque branche est une vraie catégorie de membre; la rampe par groupe
  // porte les opérations/propriétés déclarées et la portée des barres leur nom.
  const nb=visible.length, y0=nb>1?115:127;
  for (let i=0;i<nb;i++) {
    const [groupe, membres] = visible[i];
    const x=210+(i-(nb-1)/2)*(nb>3?91:109), largeur=nb>3?87:103;
    const ys=nb>2?24:19;
    art+=p(`M210 ${haut+b.h/2}v10H${n(x)}V${y0-10}`,palette[i],1.45)+d(x,y0-10,3.2,palette[i]);
    art+=q(x,y0+4,mini(groupe,17),palette[i],11.2);
    const affiches = membres.slice(0,2);
    for (const [j,[nom,ty]] of affiches.entries()) {
      const y = y0+ys*(j+1);
      art+=boite(x,y,nom,ty,palette[i],largeur).art;
    }
    const largeurBarre=12+24*Math.min(1,Math.log1p(membres.length)/4);
    art+=ligne(x-largeurBarre/2,185,x+largeurBarre/2,185,palette[i],2.4);
    if (membres.length>2) art+=q(x,198,`+ ${membres.length-2}`,S,9.6);
  }
  if(exposure && nb===1) art+=q(322,197,mini(exposure,19),B,10);
  return {art,zone:[20,62,380,141],trajet:null};
}

function syntaxe({regle, alternatives, contexte, initial, herite}) {
  const lignes=alternatives.slice(0,4);
  const ypoints=positions(lignes.length,84,171);
  const joint=97, fin=341;
  const art=lignes.map((tokens,i)=>{
    const y=ypoints[i], c=palette[i%palette.length];
    const parts=tokens.slice(0,4), w=parts.map(([v])=>clamp(13+6.5*mesure(mini(v,15)),25,101));
    const f=Math.min(1,227/(w.reduce((a0,v)=>a0+v,0)+13*(parts.length-1))), milieu=(joint+fin)/2;
    const L0=(w.reduce((a0,v)=>a0+v,0)+13*(parts.length-1))*f;
    let x=milieu-L0/2, morceau='';
    for (const [j,[token,type]] of parts.entries()) {
      const ww=n(w[j]*f), h=type==='option'?18:22;
      morceau+=r(n(x),y-h/2,ww,h,Z,c,h===18?9:3,1.3)+q(n(x+ww/2),y+3.7,mini(token,16),I,Math.min(10.7,ww/(.75*mini(token,16).length)));
      x+=ww+13*f;
    }
    return ligne(joint,y,fin,y,c,1.45)+d(joint,y,3,c)+morceau+d(fin,y,2.8,c);
  }).join('');
  const py=ypoints[0], fy=ypoints.at(-1), y=n((py+fy)/2);
  const gly= regle ? q(59,y-13,mini(regle,11),B,9.6) : '';
  return {art:p(`M${joint} ${py}V${fy}M${fin} ${py}V${fy}`,L,1.5)+a(36,y,joint-6,y,M)+a(fin+6,y,376,y,O)+gly+art+
    legendeSyntaxe(initial,herite,contexte),zone:[26,68,356,134],trajet:null};
}

function legendeSyntaxe(initial,herite,contexte) {
  const s=mini(initial ? `initial : ${initial} · ${herite?'hérité':'non hérité'}` : contexte||'Lecture de gauche à droite',55);
  return q(211,196,s,S,assure(s,358,11.1));
}

function exigences({items, params, code, sujets}) {
  const cible=boite(77,129,code,'règle',M,109), vo=items.slice(0,3);
  const bus=143;
  let art=cible.art;
  const ys=positions(vo.length,82,params.length?148:175);
  art+=p(`M${cible.x1} 129H${bus}M${bus} ${Math.min(129,ys[0])}V${Math.max(129,ys.at(-1))}`,M,1.8);
  for(const [i,y] of ys.entries()){
    const [lib, type, niveau]=vo[i];
    const width=211, xb=265+(niveau>1?16:0), c=palette[i%3];
    const b=boite(xb,y,lib,type,c,width);
    const longueur=clamp(4+4.5*niveau,6,23);
    art+=ligne(bus-8-longueur,y,bus-8,y,c,1.6);
    art+=a(bus,y,b.x0-2,y,c)+d(bus,y,3.1,c)+b.art;
  }
  if (params.length) {
    const labels=params.slice(0,2).map(a0=>mini(a0,25));
    const w=Math.min(282, Math.round(26+labels.map(mesure).reduce((a0,b)=>a0+b,0)*7.9));
    art+=p(`M${bus} ${Math.max(129,ys.at(-1))}V186H${n(243-w/2)}`,O,1.8)+boite(243,186,mini(labels.join(' · '),50),'paramètre',O,289).art;
  } else if (sujets>vo.length) art+=q(268,199,`${sujets-vo.length} autre(s) sous-critère(s) dans la source`,S,10.4);
  return {art,zone:[21,66,366,136],trajet:null};
}

const pageValeur = (val, maxi=13) => {
  if (typeof val==='string') return mini(val.replaceAll('\n',' ↵ ').replaceAll('\t',' ⇥ '),maxi);
  if (typeof val==='number') return Math.abs(val)>9_999_999 || val!==0 && Math.abs(val)<.0009 ? val.toExponential(2) : String(Number(val.toFixed(4)));
  if (val===null) return 'NULL';
  return mini(JSON.stringify(val)??'—',maxi);
};
function tableTrace({appel, entrees, valeurs, dtypes, texte}) {
  const x=45, h=33, xlim=374;
  const trace=(series,y,c)=>{
    const range = series.length>9 ? [...series.slice(0,8),'…'] : series;
    const w0 = range.map(s=>clamp(12+7.1*mesure(pageValeur(s,16)) + (typeof s==='number'?5*Math.log1p(Math.abs(s)):0),19,117)), f = Math.min(1,(xlim-x-3*(range.length-1))/w0.reduce((a0,b)=>a0+b,0));
    let x0=x;
    return range.map((v,i)=>{
      const w=n(w0[i]*f), s=pageValeur(v);
      const y2=y+(typeof v==='number'?0:3), h2=h-(typeof v==='number'?0:6);
      const trait = typeof v==='number' ? ligne(x0+2,y2+h2-4,n(x0+3+(w-7)*Math.tanh(Math.log1p(Math.abs(v))/4)),y2+h2-4,v<0?R:c,1.4) : '';
      const art=r(x0,y2,w,h2,Z,c,typeof v==='number'?0:5,1.35)+trait+q(n(x0+w/2),y+20,s,I,clamp(w/(.7*Math.max(1,s.length)),6.6,12));
      x0=n(x0+w+3);
      return art;
    }).join('');
  };
  const lib=mini(appel,53), s=mini(texte||dtypes?.join(' → ')||'résultat',55);
  const chiffres = [...entrees, ...valeurs].filter(v=>typeof v==='number' && Number.isFinite(v));
  let centrale = '';
  if (chiffres.length>1 && valeurs.every(v=>typeof v==='number'&&Number.isFinite(v))) {
    // Échelle signée commune, compressée en logarithme pour les exemples
    // où valeur entrée et résultat ont des ordres de grandeur différents.
    const y=137, xmin=75, xmax=372;
    const trans=v=>Math.sign(v)*Math.log1p(Math.abs(v));
    const mini0=Math.min(0,...chiffres.map(trans)), maxi0=Math.max(.001,...chiffres.map(trans));
    const x0=v=>n(xmin+(xmax-xmin)*(trans(v)-mini0)/(maxi0-mini0));
    centrale = ligne(xmin,y,xmax,y,L,1.25)+ligne(x0(0),y-5,x0(0),y+9,L,1.1);
    centrale += entrees.filter(v=>typeof v==='number').slice(0,10).map((v,i)=>d(x0(v),y-4-(i%3)*2,2.8,B)).join('');
    centrale += valeurs.slice(0,10).map(v=>ligne(x0(0),y+5,x0(v),y+5,O,2.3)+d(x0(v),y+5,3.4,O)).join('');
  }
  const art=trace(entrees,66,B)+a(52,105,52,150,M)+k(68,123,lib,M,Math.min(11.2,315/(.66*Math.max(1,lib.length))))+centrale+
    trace(valeurs,152,O)+q(213,198,s,S,assure(s,347,10.5));
  return {art,zone:[35,65,351,139],trajet:[49,73,49,158,123,169]};
}

function figureNumerique({courbes, labels, abscisse, ordonnee, mode, repere, fenetre}) {
  const values=courbes.flatMap(c=>c.flatMap(([x,y])=>[Number.isFinite(x)&&Number.isFinite(y)?[x,y]:[]])).filter(p0=>p0.length===2);
  const xx=values.map(a0=>a0[0]), yy=values.map(a0=>a0[1]);
  let [a0,a1,b0,b1]=fenetre||[Math.min(...xx),Math.max(...xx),Math.min(0,...yy),Math.max(0,...yy)];
  if(a0===a1){a0-=.5;a1+=.5;} if(b0===b1){b0-=.6;b1+=.6;}
  const X=v=>n(64+292*(v-a0)/(a1-a0)), Y=v=>n(175-97*(v-b0)/(b1-b0));
  const py=Y(clamp(0,b0,b1)), px=X(clamp(0,a0,a1));
  let art=a(50,py,376,py,L)+a(px,184,px,66,L)+q(370,Math.min(193,py+16),mini(abscisse||'x',7),S,10)+q(Math.min(px+31,378),70,mini(ordonnee||'y',12),S,10);
  if(repèreValide(repere)){const [x,y] = repere;if (x>=a0&&x<=a1&&y>=b0&&y<=b1) art+=ligne(X(x),py,X(x),Y(y),S,1.35)+d(X(x),Y(y),4.1,O);}
  for(const [i,courbe] of courbes.entries()){
    const c=palette[i%palette.length];let path=[];
    const draw=()=>{if(path.length>1)art+=pts(path,c,2.15);else if(path.length)art+=d(...path[0],3.2,c);path=[];};
    for(const [x,y] of courbe){
      if(!Number.isFinite(x)||!Number.isFinite(y)||y<b0||y>b1||x<a0||x>a1){draw();continue;}
      if(mode==='tiges'){art+=ligne(X(x),py,X(x),Y(y),c,1.9)+d(X(x),Y(y),2.75,c);}
      else if(mode==='points')art+=d(X(x),Y(y),3,c);
      else path.push([X(x),Y(y)]);
    }
    draw();
  }
  const bas=labels?.length ? labels.map(([tag,col],i)=>q(117+i*(labels.length>2?95:165),199,mini(tag,22),palette[col??i],10.6)).join('') : q(215,199,`${pageValeur(a0)} ≤ ${abscisse||'x'} ≤ ${pageValeur(a1)}`,S,10.6);
  return {art:art+bas,zone:[47,65,334,134],trajet:null};
}
const repèreValide = xy => Array.isArray(xy) && xy.length===2 && xy.every(Number.isFinite);

function matrice({entrees,valeurs,pas,appel,texte,titreX}) {
  const largeur=Math.min(7,pas||1), lignes=Math.min(4,Math.ceil(valeurs.length/largeur));
  const centre=275, w=clamp(211/largeur,26,49), h=clamp(93/lignes,19,31), y0=76+(4-lignes)*7;
  const cote=Math.min(entrees.length,10);
  let art=q(77,76,mini(titreX||'entrées',19),B,9.7)+a(136,132,168,132,M);
  for (let i=0;i<cote;i++) {
    const x=47+i%2*54,y=95+Math.floor(i/2)*18, s=pageValeur(entrees[i],9);
    art+=r(x-21,y-12,43,15,Z,B,1)+q(x,y-1,s,I,clamp(72/(.72*Math.max(1,s.length)),8,10.3));
  }
  const voyants=valeurs.slice(0,largeur*lignes), amp=Math.max(1,...voyants.filter(x=>typeof x==='number').map(Math.abs));
  for (const [i,v] of voyants.entries()) {
    const x0=n(centre+w*(i%largeur-largeur/2)), yy=n(y0+h*Math.floor(i/largeur)), txt=pageValeur(v,11);
    art+=r(x0+1,yy,n(w-2),n(h-2),Z,O,1.4)+q(n(x0+w*.5),yy+h*.56,txt,I,clamp((w-5)/(.7*Math.max(1,txt.length)),6.6,11.8));
    if (typeof v === 'number') {
      const ratio=Math.sqrt(Math.abs(v)/amp);
      art+=r(x0+4,yy+h*.68,n(1+(w-10)*ratio),n(h*.18),v<0?R:M,v<0?R:M,0);
    }
  }
  const tag=mini(appel,53), form=mini(texte,37);
  art+=q(75,194,mini(tag,17),M,assure(mini(tag,17),117,10.1))+q(276,195,form,S,assure(form,205,10.3));
  return {art,zone:[20,64,381,140],trajet:[114,132,143,132,167,132]};
}
function chronogramme({signaux}) {
  const x=95,w=282,y0=78, h=116/(signaux.length), t0=signaux[0][1].length;
  let art=p(`M${x} 62V198H${x+w}`,L,1.3);
  for(let j=0;j<=t0;j++) art+=ligne(n(x+w*j/t0),66,n(x+w*j/t0),199,L,j%2===0?1.05:.53);
  for(const [i,[nom,bits]] of signaux.entries()) {
    const y=y0+i*h;
    let route=`M${x} ${n(y+13-14*bits[0])}`;
    for(const [j,b] of bits.entries()) route+=`V${n(y+13-14*b)}H${n(x+w*(j+1)/t0)}`;
    art+=p(route,palette[i%4],2.15)+q(54,y+8,mini(nom,12),palette[i%4],10.6);
  }
  return {art,zone:[22,60,365,142],trajet:[98,197,375,197]};
}

function relation({entete,lignes,compte}) {
  const espace=350, x0=35;
  const largeurs=entete.map((s,i)=>clamp(18+8.5*Math.max(mesure(s),...lignes.map(l=>mesure(pageValeur(l[i],18)))),46,156));
  const facteur=Math.min(1,espace/largeurs.reduce((a0,z)=>a0+z,0));
  const ws=largeurs.map(z=>n(z*facteur)), ht=Math.min(27,105/Math.max(1,lignes.length));
  let x=x0, art='';
  for(const [i,w] of ws.entries()){
    const c=palette[i%3], xx=n(x+w/2), e0=mini(entete[i],22);
    art+=r(x,67,w-3,18,Z,c,3)+q(xx,79,e0,c,assure(e0,w-8,10.5));
    for(const [j,l] of lignes.entries()){
      const y=n(94+j*ht), val=l[i], tx=pageValeur(val,18);
      if(val===null) {
        art+=p(`M${n(x+8)} ${n(y+10)}H${n(x+w-8)}`,L,1.4)+q(xx,y+8,'NULL',S,9.1);
      } else {
        const lev=typeof val==='number'?Math.min(1,Math.log1p(Math.abs(val))/4):Math.min(1,mesure(tx)/14);
        art+=r(x,y-3,w-3,n(ht-3),Z,c,0)+q(xx,y+ht*.4,tx,I,assure(tx,w-8,11));
        if(ht>14)art+=ligne(x+3,y+ht-8,n(x+3+(w-10)*lev),n(y+ht-8),typeof val==='number'&&val<0?R:c,1.7);
      }
    }
    x=n(x+w);
  }
  if(compte>lignes.length)art+=q(n((x+x0)/2),202,`${lignes.length} sur ${compte} lignes`,S,9.6);
  return {art,zone:[26,60,374,145],trajet:null};
}

const rendus = { contrat, interface:interfaceVue, syntaxe, exigences, trace:tableTrace, courbes:figureNumerique, matrice, chronogramme, relation };
export function compilerFonds(famille, fiches) {
  const [domaine,sousDomaine,couleur]=familles[famille], f=atelier(famille,domaine,sousDomaine,couleur);
  return fiches.map(({cle,rubrique,nom,alias,description,pied,source,figure})=>{
    if (!rendus[figure.modele]) throw Error(`Type de dessin inconnu pour ${cle}`);
    const { art,zone,trajet } = rendus[figure.modele](figure);
    const titre = mini(nom,66);
    const fiche=f(cle,rubrique,nom,alias.join('|'),description,art,mini(pied,79),[g(alias.join('|'),zone,trajet)],{titre,tailleTitre:assure(titre,361,21)});
    return { ...fiche, source };
  });
}
