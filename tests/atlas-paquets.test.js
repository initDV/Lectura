import { readFile } from 'node:fs/promises';
import { expect, it } from 'vitest';
import { preparerAtlasAndroid, LIMITE_INDEX_ATLAS_ANDROID } from '../android/atlas-assets.mjs';
import { preparerAtlasWeb, PLAFOND_PAQUET } from '../tools/atlas-paquets.mjs';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { compilerPlanches } from '../src/modules/atlas/calage.js';
import { casWebMobile } from './fixtures/atlas-web-mobile.mjs';

it('ne confond pas une page web avec son adaptation aux écrans, sans casser les autres sujets', async () => {
  const catalogue = await chargerCatalogue(p => readFile(new URL(`../src/modules/atlas/${p}`, import.meta.url), 'utf8'));
  const compiler = compilerPlanches(catalogue);
  for (const [texte, id] of casWebMobile) expect(compiler([{ texte, debutMs: 0, finMs: 7000 }])[0]?.fiche.id ?? null, texte).toBe(id);
  expect(catalogue.find(f => f.id === 'web-mobile').expressions).toContain('page web');
});

it('fractionne une charge synthétique de 15 000 entrées qui dépasserait l’ancien index unique', () => {
  const fiches = Array.from({ length: 15_000 }, (_, i) => ({ id: `simulation-${i}`, nom: `Fiche de mesure ${i}`,
    description: 'Témoin synthétique de taille, non publié dans le catalogue. '.repeat(9),
    classement: ['Simulation', 'Taille', 'Témoin'], rappels: [], expressions: [`temoin${i}`],
    svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 248"><title>' + 'Étalon '.repeat(650) + '</title></svg>',
  }));
  const web = preparerAtlasWeb(fiches), android = preparerAtlasAndroid(fiches);
  for (const [paquets, types] of [[web, ['calage', 'repertoire', 'dessins']], [android, ['calage', 'repertoire']]]) {
    const { lots, total } = JSON.parse(paquets.index);
    expect(total).toBe(15_000);
    expect(lots.reduce((n, lot) => n + lot.n, 0)).toBe(15_000);
    expect(Buffer.byteLength(paquets.index)).toBeLessThanOrEqual(PLAFOND_PAQUET);
    for (const type of types) {
      const ids = lots.flatMap(lot => {
        const brut = paquets.fichiers.get(lot[type].fichier);
        expect(Buffer.byteLength(brut)).toBe(lot[type].octets);
        expect(lot[type].octets).toBeLessThanOrEqual(PLAFOND_PAQUET);
        return JSON.parse(brut).fiches.map(f => f.id);
      });
      expect(ids).toEqual(fiches.map(f => f.id));
    }
  }
  const a = JSON.parse(android.index);
  expect(a.lots.reduce((n, lot) => n + lot.calage.octets, 0)).toBeGreaterThan(LIMITE_INDEX_ATLAS_ANDROID);
  const ordre = JSON.parse(web.index).lots.flatMap(lot => JSON.parse(web.fichiers.get(lot.calage.fichier)).fiches);
  const compiler = compilerPlanches(ordre);
  expect(compiler([{ texte: 'Voici temoin14999.', debutMs: 0, finMs: 2500 }])[0]?.fiche.id).toBe('simulation-14999');
});
