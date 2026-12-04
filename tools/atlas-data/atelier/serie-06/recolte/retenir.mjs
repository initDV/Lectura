// Sélection hors build : présence d’un signal structurel, expressions sûres,
// puis aucun doublon de géométrie (même squelette sans texte ni palette).
import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { cles, compilerPlanches } from '../../../../../src/modules/atlas/calage.js';
import { chargerCatalogue } from '../../../../../src/modules/atlas/catalogue.js';
import { signature } from '../../../../../tests/support/atlas-signature.mjs';
import { fonds, ficheReference } from '../planches.mjs';
import { reperes } from '../reperes.mjs';

const [racine, out] = process.argv.slice(2);
if (!racine || !out) throw Error('Usage : node retenir.mjs <candidats JSONL> <dossier données>');
const cible = 10_000;
const ancien = (await chargerCatalogue(path => readFileSync(new URL(`../../../../../src/modules/atlas/${path}`, import.meta.url), 'utf8')))
  .filter(f => !f.id.startsWith('atelier-pratique-'));
const cle = s => cles(s).join(' ');
const alias = new Set(ancien.flatMap(f => [...f.expressions, ...(f.contextuelles??[]).map(d => d.expression)]).map(cle));
const noms = new Set(ancien.map(f => cle(f.nom))), ids = new Set(ancien.map(f => f.id));
const formes = new Set(ancien.map(f => signature(f.svg).cle));
const plan = compilerPlanches(ancien);
const seg = e => ({ texte: `Voici ${e}.`, debutMs:0, finMs:7000 });
const garde = /(?:^| )(?:ne|n|pas|ni|jamais|aucun|aucune|sans|hypothese|si|not|never)(?: |$)/u;
const gages = new Map();
function prendre(f) {
  const e = f.expressions.map(cle), nom=cle(f.nom);
  const raison = !f.id || ids.has(f.id) || noms.has(nom) ? 'identité'
    : new Set(e).size!==e.length || e.some(v=>alias.has(v)) ? 'alias'
    : e.some(x=>garde.test(x)) ? 'garde'
    : f.expressions.some(v => plan([seg(v)]).some(({ fiche })=>!fiche.expressions.some(exp=>` ${cle(v)} `.includes(` ${cle(exp)} `)))) ? 'concurrence'
    : '';
  if(raison) return raison;
  const seul = compilerPlanches([f]);
  if(f.expressions.some(e=>seul([seg(e)])[0]?.fiche.id!==f.id)) return 'inactif';
  const { cle:k, formes:n }=signature(f.svg);
  if(n<3 || formes.has(k)) return 'géométrie';
  ids.add(f.id); noms.add(nom); e.forEach(x=>alias.add(x)); formes.add(k);
  gages.set(f.id,f);
  return '';
}
for(const f of reperes) {
  const raison=prendre(f);
  if(raison) throw Error(`${f.id} rejeté : ${raison}`);
}

const lecture = k => readFileSync(join(racine,`${k}.jsonl`),'utf8').trimEnd().split('\n').map(row=>JSON.parse(row));
const noyau = {
  java: /^(?:java\.(?:time|util|io|math|nio|lang|text|net)|javax\.sql)(?:\.|$)/u,
  python: /^(?:argparse|asyncio|builtins|csv|collections|concurrent|configparser|contextlib|dataclasses|datetime|decimal|enum|functools|glob|heapq|itertools|json|logging|math|operator|pathlib|queue|re|shutil|statistics|string|subprocess|tempfile|threading|time|typing|unittest|zipfile)(?:\.|$)/u,
  go: /^(?:bufio|bytes|compress|context|encoding|errors|flag|fmt|io|maps|math|net|os|path|regexp|slices|sort|strconv|strings|sync|testing|time)(?:\/|$)/u,
  node: /^(?:fs|path|stream|util|test|module|events|buffer|timers|url|os)(?:\/|$)/u,
};
// Notions usuelles à mettre en tête quand leur dessin est recevable.
const essentiel = new Set([
  'termux:python', 'termux:git', 'termux:nodejs', 'termux:jq', 'termux:ripgrep','termux:clang','termux:ffmpeg','termux:sqlite',
  'go:strings..Cut', 'go:strings..Fields', 'go:os..ReadFile','go:slices..SortFunc','go:time.Duration.Round',
  'go:encoding/json.Encoder.SetIndent','go:context..WithCancel','go:io..ReadAll','go:bufio.Scanner.Scan',
  'java:java.time.LocalDate.plusMonths','java:java.time.LocalDate.parse','java:java.nio.file.Files.walkFileTree',
  'java:java.math.BigDecimal.setScale','java:java.util.stream.Stream.mapMulti','java:java.util.List.copyOf',
  'java:java.util.Objects.requireNonNullElseGet','java:java.nio.file.Path.resolve','java:java.util.ArrayList.addAll',
  'python:pathlib.Path.relative_to','python:collections.Counter.most_common','python:csv.DictReader.DictReader',
  'python:json..loads','python:argparse.ArgumentParser.add_argument','python:statistics..median','python:math..isclose',
  'python:asyncio.TaskGroup.create_task','python:itertools..batched','python:subprocess..run',
  'node:fs..readFile','node:fs/promises..readFile','node:events.EventEmitter.once','node:stream.Readable.from',
  'github:repos/get','github:actions/list-repo-workflows','github:pulls/list','github:repos/list-releases',
]);
const priorite = (k,x) => essentiel.has(`${k}:${x.nom}`) || essentiel.has(`${k}:${x.portee}.${x.parent}.${x.nom}`);
const riche = x => (x.profil?.[2].reduce((s,[,v])=>s+v,0) || 0) +
  (x.groupes?.reduce((s,[,v])=>s+v.length,0) || 0) + (x.formes?.reduce((s,[v,w])=>s+v.length+w.length+1,0) || 0);
const profils = x => x.profil?.[2].length >= 2;
function utile(k, d) {
  if (k==='github'||k==='termux') return true;
  if (priorite(k,d)) return true;
  if (d.groupes) return d.groupes.reduce((n,[,m])=>n+m.length,0)>=3;
  if (profils(d)) return true;
  if (!d.formes?.length || d.sorte === 'propriété') return false;
  return d.formes.length > 1 || d.formes[0][0].some(([,type,flag])=>Boolean(type||flag)) &&
    (k==='node' || d.formes[0][0].length>1 || d.formes[0][1].length>0);
}

// Tri stable, puis entrelacement pour éviter que les classes très nombreuses
// monopolisent une famille. Les méthodes d'une même classe restent consultables.
function* panier(k, rows) {
  function* entrelacer(cands) {
    const groupes = new Map();
    for(const x of cands) {
      const b=x.portee ?? x.rubrique ?? x.nom.split('/')[0];
      if(!groupes.has(b)) groupes.set(b,[]);
      groupes.get(b).push(x);
    }
    for(const group of groupes.values()) group.sort((a,b)=>riche(b)-riche(a));
    const actifs=[...groupes.values()].map(g=>g.values());
    while(actifs.length) {
      for(let i=0;i<actifs.length;) {
        const r=actifs[i].next();
        if(r.done) actifs.splice(i,1);
        else { yield r.value; i++; }
      }
    }
  }
  yield* rows.filter(d=>priorite(k,d));
  const suite=rows.filter(d=>!priorite(k,d));
  if(!noyau[k]) {yield* entrelacer(suite);return;}
  const primary=entrelacer(suite.filter(x=>noyau[k].test(x.portee))), extra=entrelacer(suite.filter(x=>!noyau[k].test(x.portee)));
  for(;;) {
    let vide=0;
    for(const liste of [primary,primary,primary,extra]) {
      const d=liste.next();
      if(!d.done) yield d.value;
      else vide++;
    }
    if(vide===4)return;
  }
}
const repartition = { termux: 850, github: 120, python: 1750, node: 640, go: 2810, java: cible-reperes.length };
const gardees={};
for(const k of Object.keys(fonds)) {
  const rendu = new Map(), refus = {}, retenues = [];
  const candidates=lecture(k).filter(x=>utile(k,x));
  const maximum = Math.min(repartition[k], cible - gages.size);
  for (const x of panier(k,candidates)) {
    if(retenues.length>=maximum) break;
    const f=ficheReference(k,x);
    const raison=prendre(f);
    if(raison) {refus[raison]=(refus[raison]??0)+1; continue;}
    retenues.push(x);
    rendu.set(x,f);
  }
  console.log(k, { candidates:candidates.length, retenues:retenues.length, refus });
  gardees[k]=retenues.sort((a,b)=>{
    const u=rendu.get(a), v=rendu.get(b);
    return (u.classement[2]<v.classement[2]?-1:u.classement[2]>v.classement[2]?1:0) || (u.id<v.id?-1:u.id>v.id?1:0);
  });
}
if(gages.size!==cible) throw Error(`${gages.size} sujets admissibles pour une cible de ${cible}.`);
const toutes=compilerPlanches([...ancien,...gages.values()]);
for(const [id,f] of gages) for(const e of f.expressions) {
  const obtenu=toutes([seg(e)]).map(p=>p.fiche.id);
  if(obtenu.length!==1||obtenu[0]!==id) throw Error(`Déclencheur ${e} pour ${id}, prédit ${obtenu.join(', ')}`);
}
for (const [k,rows] of Object.entries(gardees)) {
  writeFileSync(join(out,`${k}.jsonl`),rows.map(d=>JSON.stringify(d)).join('\n')+'\n');
}
console.log(`${cible} notices acceptées, dont ${reperes.length} repères de pratique.`);
