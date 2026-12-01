import { readFileSync } from 'node:fs';
import { fonds, ficheReference } from './planches.mjs';
import { reperes } from './reperes.mjs';

export function lireReferencesPratique() {
  return Object.fromEntries(Object.keys(fonds).map(k => [k,
    readFileSync(new URL(`./donnees/${k}.jsonl`, import.meta.url), 'utf8').trimEnd().split('\n').map(row => JSON.parse(row)),
  ]));
}

export function lotsPratique() {
  const lots = {};
  const ajouter = (famille, fiches) => {
    for (let i = 0; i < fiches.length; i += 80) {
      lots[`atelier-pratique-${famille}-${String(1+i/80).padStart(2,'0')}-06.json`] = fiches.slice(i,i+80);
    }
  };
  ajouter('reperes', reperes);
  for (const [famille, notices] of Object.entries(lireReferencesPratique())) ajouter(famille, notices.map(d=>ficheReference(famille,d)));
  return lots;
}
