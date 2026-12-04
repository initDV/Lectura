// Audit des candidats hors ligne. Les décisions acceptées sont ensuite figées
// dans les sources éditoriales ; Chromium n’est pas nécessaire pour bâtir l’app.
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { cre } from './selection-regles.mjs';
import { compilerFonds, familles } from '../planches.mjs';
import { compilerPlanches } from '../../../../../src/modules/atlas/calage.js';
import { chargerCatalogue } from '../../../../../src/modules/atlas/catalogue.js';
import { comparerFormes, evaluerCorpus } from '../../../../../tests/support/atlas-visuel.mjs';
import { signature } from '../../../../../tests/support/atlas-signature.mjs';
import { json, lire, racine, ri } from './commun.mjs';
import { mkdirSync, writeFileSync } from 'node:fs';

const dir = process.env.LECTURA_RECOLTE || join(racine,'recolte');
const output = process.argv[2] || join(dir,'selection');
mkdirSync(output,{recursive:true});
const racineDepot=dirname(fileURLToPath(new URL('../../../../../LICENSE',import.meta.url)));
const premier = 10_903;
const avant=(await chargerCatalogue(path=>lire(join(racineDepot,'src/modules/atlas',path)))).slice(0,premier);
if(avant.length!==premier) throw Error('Le point de comparaison S04 est incomplet');
const oldIds=new Set(avant.map(f=>f.id));
const oldNoms=new Set(avant.map(f=>ri(f.nom)));
const oldAliases=new Set(avant.flatMap(f=>[...f.expressions,...(f.contextuelles||[]).map(c=>c.expression)].map(ri)));
const anciens=new Map(avant.map(f=>[signature(f.svg).cle,f.id]));
const C=Object.keys(familles);
const regles=cre(avant);
const objectifs={linux:355,web:2174,defense:470,git:103,sql:324,prog:267,maths:232,elec:90,ia:82};
if(Object.values(objectifs).reduce((a,b)=>a+b,0)!==4097)throw Error('Le plan des familles doit couvrir les 4 097 sujets');
const data=new Map(), scans=[], rejet=[], reserves={};
for(const fam of C){
  const f=json(join(dir,`${fam}.json`));
  const pris=f.filter(d=>{
    if(oldIds.has(`atelier-${fam}-${d.cle}`)||d.alias.length<2||d.nom.length>115||d.description.length>1600||oldNoms.has(ri(d.nom))||d.alias.some(a=>oldAliases.has(ri(a)))||!regles.autoriser(fam,d)){
      rejet.push({id:`atelier-${fam}-${d.cle}`,raison:'notion existante, portée ou motif non qualifié'});
      return false;
    }return true;
  });
  const ordered=[];
  // Équilibrer les chapitres. Les thèmes de haut niveau et les descriptions
  // francophones exploitables partent d’abord, sans sélectionner par ID.
  const categories=[...Map.groupBy(pris,r=>r.rubrique).values()];
  const trier = (a,b)=>regles.interet(fam,b)-regles.interet(fam,a);
  categories.forEach(r=>r.sort(trier));
  for(let round=0;round<Math.max(...categories.map(r=>r.length));round++) {
    ordered.push(...categories.flatMap(l=>l[round]?[l[round]]:[]).sort(trier));
  }
  const cards=compilerFonds(fam,ordered);
  for(const [i,fiche] of cards.entries()){
    if(fiche.svg.includes('NaN')&&/\b(?:d|x|cx|cy|y|width|height|r)="[^"]*NaN/u.test(fiche.svg)) {rejet.push({id:fiche.id,raison:'coordonnée non finie'});continue;}
    const sig=signature(fiche.svg);
    if(anciens.has(sig.cle)||sig.formes<3){rejet.push({id:fiche.id,raison:'dessin structurellement identique à '+anciens.get(sig.cle)});continue;}
    const motcle=regles.notion(fam,ordered[i]);
    data.set(fiche.id,{fam,data:ordered[i],fiche,geometry:sig.cle,motcle});
    scans.push(fiche);
  }
  reserves[fam]=cards.length;
}
console.log('Candidats avant rendu :',reserves,'| rejet initial :',rejet.length);

const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
let mesures;
try {
  const c=await browser.newContext({offline:true,viewport:{width:320,height:568}});
  const p=await c.newPage();
  await p.setContent('<!DOCTYPE html><meta charset="utf-8"><main></main>');
  const c0=avant.filter(f=>['Tech','Mathématiques'].includes(f.classement[0])).map(({id,svg})=>({id,svg,testerCadre:false}));
  mesures=await evaluerCorpus(p,c0.concat(scans.map(({id,svg})=>({id,svg,testerCadre:true}))));
} finally {await browser.close();}
const {defauts,silhouettes}=mesures;
writeFileSync(join(output,'defauts.json'),JSON.stringify(defauts));
console.log('Rendu Chromium :',silhouettes.length,'formes,',new Set(defauts.map(x=>x.id)).size,'planches avec défauts');
const erreurs=new Set(defauts.map(x=>x.id));
const parNom=new Set(oldNoms), parAlias=new Set(oldAliases), parNotion=new Set(), silhouettesActives=silhouettes.filter(s=>!data.has(s.id));
const choix=new Map(C.map(fam=>[fam,[]]));
const ecarter=(id,raison)=>{rejet.push({id,raison});return false;};
const reste=[];
// Les sujets prioritaires passent en premier, puis pour chaque famille les
// témoins d’appoint ne sont considérés qu’une fois les quotas des autres fixés.
function retenir(forme,{fam,data:s,fiche,geometry,motcle}){
  const {id}=forme;
  if(erreurs.has(id))return ecarter(id,'chevauchement ou texte hors cadre');
  if(parNom.has(ri(fiche.nom))||fiche.expressions.some(a=>parAlias.has(ri(a)))||parNotion.has(motcle))return ecarter(id,'synonyme ou variante redondante');
  if(anciens.has(geometry))return ecarter(id,`géométrie exacte : ${anciens.get(geometry)}`);
  for(const t of silhouettesActives){
    const sim=comparerFormes(forme,t,.958);
    if(sim!==null && sim>=.958)return ecarter(id,`silhouette (${sim.toFixed(3)}) : ${t.id}`);
  }
  const anciensFonds=choix.get(fam);
  anciensFonds.push({s,fiche});silhouettesActives.push(forme);
  anciens.set(geometry,id); parNom.add(ri(fiche.nom)); parNotion.add(motcle);
  for(const a of fiche.expressions)parAlias.add(ri(a));
  return true;
}
for(const s of [...silhouettes].sort((a,b)=>Number(data.get(b.id)?.data.figure.modele==='relation')-Number(data.get(a.id)?.data.figure.modele==='relation'))){
  const f=data.get(s.id);
  if(!f)continue;
  if(choix.get(f.fam).length>=objectifs[f.fam]){reste.push(s);continue;}
  retenir(s,f);
}
const compte=()=>Object.fromEntries(C.map(fam=>[fam,choix.get(fam).length]));
console.log('Planches vérifiées par famille :',compte());
let n=C.reduce((p,f)=>p+choix.get(f).length,0);
const reserveParFamille=Map.groupBy(reste, f=>data.get(f.id).fam);
for(let i=0;i<Math.max(0,...[...reserveParFamille.values()].map(a=>a.length))&&n<4097;i++) {
  for(const f of ['sql','prog','ia','git','linux','maths','elec','defense','web']){
    const s=reserveParFamille.get(f)?.[i];
    if(s&&retenir(s,data.get(s.id))) n++;
    if(n===4097)break;
  }
}
console.log('Planches nettes :',n,compte());
console.log('Rejets selon motif',Object.fromEntries(Object.entries(Object.groupBy(rejet,r=>r.raison.split(/[:(]/u)[0].trim())).map(([r,v])=>[r,v.length])));
const recap = new Map(avant.map(f=>[f.id,f]));
for(const fiches of choix.values())for(const {fiche} of fiches)recap.set(fiche.id,fiche);
const tests=compilerPlanches([...recap.values()]);
const calage=[];
for(const fiches of choix.values())for(const {fiche} of fiches)for(const text of fiche.expressions){
    for(const [txt,attendu] of [[`Voici ${text}.`,fiche.id],[`On ne montre pas ${text}.`,null],[`Voici « ${text} ».`,null],[`Que signifie ${text} ?`,null]]) {
    const p=tests([{texte:txt,debutMs:0,finMs:7000}]).map(p=>p.fiche.id);
    if(p.length!==Number(Boolean(attendu))||attendu&&p[0]!==attendu)calage.push({id:fiche.id,txt,plan:p,attendu});
  }
}
writeFileSync(join(output,'selection.json'),JSON.stringify(compte(),null,2)+'\n');
writeFileSync(join(output,'calage.json'),JSON.stringify(calage,null,2)+'\n');
writeFileSync(join(output,'rejets.json'),JSON.stringify(rejet,null,2)+'\n');
console.log('Calage :',calage.length,'collisions d’alias');
for(const [fam,fiches] of choix) {
  const cl=fiches.map(({s})=>s).sort((a,b)=>a.rubrique.localeCompare(b.rubrique,'fr')||a.nom.localeCompare(b.nom,'fr'));
  writeFileSync(join(output,fam+'.json'),'[\n'+cl.map(s=>'  '+JSON.stringify(s)).join(',\n')+'\n]\n');
}

if(n!==4097||calage.length)process.exitCode=1;
