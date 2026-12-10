// Helpers de consultation, sans accès Web pendant le build Lectura.
import { readFileSync, writeFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { cles, REGLES_ATLAS } from '../../../../../src/modules/atlas/calage.js';

export const racine = process.env.LECTURA_FONDS || '/tmp/lectura-fonds-atlas';
export const tech = process.env.LECTURA_TECH || '/tmp/lectura-atlas-tech';
export const lire = (file) => readFileSync(file, 'utf8');
export const json = (file) => JSON.parse(lire(file));
export const fichiers = (dir) => readdirSync(dir).sort();
export const cle = (s) => cles(s).join('-').replace(/_/gu,'-').replace(/-+/gu,'-');
export const idlOral = s => s.replace(/([A-Z]+)([A-Z][a-z])/gu,'$1 $2').replace(/([a-z\d])([A-Z])/gu,'$1 $2');
export const oral = s => idlOral(s).replace(/[^\p{L}\p{N}_ '’-]+/gu,' ').replace(/\s+/gu,' ').trim();
export const ri = s => cli(s).reduce((o,w)=>o+' '+w,'').trim();
const cli = s => cles(s);
export const raccourcir = (s,n) => s.length <= n ? s : s.slice(0,n-1).trimEnd()+'…';
let anciensNoms;
export function existant(...synonymes) {
  anciensNoms ??= new Set(json(join(racine,'avant.json')).flatMap(f => [f.nom, ...f.expressions].filter(Boolean).map(ri)));
  return synonymes.some(s => anciensNoms.has(ri(s)));
}
const filtre = e => cles(e).length>1 && REGLES_ATLAS.liaison.test(e) && !REGLES_ATLAS.doute.test(ri(e)) && !existant(e);
export const dossierSortie = process.env.LECTURA_RECOLTE || join(racine,'recolte');
export function enregistrer(fam, fiches) {
  const seen = new Set();
  const sujets = [], collisions = [];
  for(const fiche of fiches){
    const alias=[...new Map(fiche.alias.filter(filtre).map(e=>[ri(e),e])).values()];
    if(!alias.length || seen.has(fiche.cle) || !fiche.description || !fiche.source || !fiche.figure) { collisions.push(fiche.cle); continue; }
    seen.add(fiche.cle); sujets.push({...fiche,alias});
  }
  writeFileSync(join(dossierSortie,fam+'.json'), '[\n'+sujets.map(s=>'  '+JSON.stringify(s)).join(',\n')+'\n]\n');
  console.log(`${fam}: ${sujets.length} candidats, ${collisions.length} écartés à la collecte`);
}
export function mdn(file) {
  try {
    const txt = lire(join(tech,'mdn/files/en-us/web',file,'index.md'));
    const [fm, corps] = txt.slice(4).split('\n---\n',2);
    const prop = key => fm.match(new RegExp(`^${key}: (.*)$`, 'mu'))?.[1]?.replace(/^"|"$/gu,'');
    return { type:prop('page-type'),path:prop('slug'),compat:prop('browser-compat'),title:prop('title'),corps, fichier:`files/en-us/web/${file}/index.md` };
  } catch (e) { if (e.code==='ENOENT') return null; throw e; }
}
