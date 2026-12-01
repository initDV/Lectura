import { assert, it } from 'vitest';
import { lotirAliasAtlas, lotirReconnaissanceAtlas, PLAFOND_ALIAS } from '../android/tests/fixture-packs.mjs';

it('répartit des témoins de 5 000 planches sans dépasser le plafond natif, ni en perdre un', () => {
  const cas = Array.from({ length: 10_000 }, (_, i) => ({ id: `témoin-${i}`, segments: [{ texte: 'élève et propriété '.repeat(23) }], windows: [] }));
  const lots = lotirAliasAtlas(cas);
  assert.isAbove(lots.length, 1);
  for (const lot of lots) assert.isAtMost(Buffer.byteLength(lot), PLAFOND_ALIAS);
  assert.deepEqual(lots.flatMap(s => JSON.parse(s).cas), cas);
});

it('compte exactement l’enveloppe, les séparateurs et l’UTF-8, y compris à la frontière', () => {
  const cas = [{ id: 'donnée' }, { id: 'schéma' }];
  const taille = Buffer.byteLength(JSON.stringify({ cas }));
  assert.lengthOf(lotirAliasAtlas(cas, taille), 1);
  assert.lengthOf(lotirAliasAtlas(cas, taille - 1), 2);
  assert.deepEqual(lotirAliasAtlas([]), []);
  assert.throws(() => lotirAliasAtlas(cas, 10), /Témoin Atlas trop volumineux/);
});

it('découpe la reconnaissance et le classement, sans séparer les deux témoins d’une fiche', () => {
  const fiches = [['Voici une méthode.','planche-1',['Tech','Programmation','Méthode']],
    ['Voici un dépôt.','planche-2',['Tech','GitHub','Dépôt']]];
  const taille = Buffer.byteLength(JSON.stringify({ fiches }));
  const lots = lotirReconnaissanceAtlas(fiches, taille-1);
  assert.lengthOf(lots,2);
  assert.deepEqual(lots.flatMap(s=>JSON.parse(s).fiches),fiches);
  assert.throws(() => lotirReconnaissanceAtlas(fiches,30),/planche-1/u);
});
