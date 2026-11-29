import { writeFile } from 'node:fs/promises';
import { cles } from '../../src/modules/atlas/calage.js';

export const xml = s => String(s).replace(/[&<>"']/gu, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&apos;' })[c]);
export const uniques = (expressions) => {
  const deja = new Set();
  return expressions.filter(e => {
    const cle = cles(e).join(' ');
    if (!cle || deja.has(cle)) return false;
    deja.add(cle);
    return true;
  });
};

export async function ecrireFiches(sortie, fiches, count) {
  if (fiches.length !== count || new Set(fiches.map(f => f.id)).size !== count) throw Error(`Nombre de fiches attendu : ${count}`);
  for (const f of fiches) {
    f.expressions = uniques(f.expressions);
    f.scenario = f.scenario.map(g => ({ ...g, mots: uniques(g.mots.split('|')).join('|'), suite: uniques(g.suite.split('|')).join('|') }));
  }
  await writeFile(sortie, '[\n' + fiches.map(f => '  ' + JSON.stringify(f)).join(',\n') + '\n]\n');
  console.log(`${count} planches générées dans ${sortie}`);
}
