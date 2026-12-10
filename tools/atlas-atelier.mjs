// Reproduction locale, sans téléchargement. Ne touche jamais aux lots historiques ni à leur manifeste.
import { readFile, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { lotsAtelier, serialiserLot } from './atlas-data/atelier/index.mjs';

const [mode, extra] = process.argv.slice(2);
if (!mode || extra) throw Error('Usage : node tools/atlas-atelier.mjs --check | <dossier de sortie existant>');
for (const [nom, fiches] of Object.entries(lotsAtelier)) {
  const contenu = serialiserLot(fiches);
  if (mode === '--check') {
    const actuel = await readFile(new URL(`../src/modules/atlas/collections/${nom}`, import.meta.url), 'utf8');
    if (actuel !== contenu) throw Error(`Lot Atelier à régénérer : ${nom}`);
  } else await writeFile(join(mode, nom), contenu);
  console.log(`${nom}: ${fiches.length} planches${mode === '--check' ? ' identiques à l’octet' : ''}`);
}
