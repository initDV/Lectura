import { readFileSync } from 'node:fs';
import { compilerFonds, familles } from './planches.mjs';

// Sources compactes retenues après filtre de notions, vérification des
// témoins et revue des silhouettes. Aucun paquet externe au moment du build.
export function lireFondsAtelier() {
  return Object.fromEntries(Object.keys(familles).map(fam => [fam, JSON.parse(readFileSync(new URL(`donnees/${fam}.json`, import.meta.url),'utf8'))]));
}
export function lotsFondsAtelier(donnees = lireFondsAtelier()) {
  const lots = {};
  for (const [fam, sujets] of Object.entries(donnees)) {
    const ficheFamille=compilerFonds(fam,sujets);
    for(let i=0;i<sujets.length;i+=80) {
      const lot=String(1+i/80).padStart(2,'0');
      lots[`atelier-${fam}-${lot}-05.json`]=ficheFamille.slice(i,i+80);
    }
  }
  return lots;
}
