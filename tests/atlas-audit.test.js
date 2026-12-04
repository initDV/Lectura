import { createHash } from 'node:crypto';
import { mkdtemp, readFile, readdir, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { expect, it } from 'vitest';
import { empaqueterAtlas, LIMITE_INDEX_ATLAS_ANDROID } from '../android/atlas-assets.mjs';
import { PLAFOND_PAQUET } from '../tools/atlas-paquets.mjs';
import { atlasFixture } from '../android/tests/atlas.mjs';
import { corpusAtlas, lireCorpusAtlas, segmentsLecture } from './fixtures/atlas-lectures.mjs';

it('fixe le corpus indépendant avant de comparer les mêmes segments sur Android et le Web', async () => {
  const bytes = await readFile(corpusAtlas);
  expect(createHash('sha256').update(bytes).digest('hex')).toBe('7c9eb935724a0dc6dada06adf7ce1ce23db0d85b19c067e9d25a3d438a8a06bb');
  const textes = await lireCorpusAtlas();
  const { base: atlas } = await atlasFixture();
  expect(atlas.lectures).toHaveLength(6);
  expect(atlas.lectures.reduce((n, r) => n + r.segments.length, 0)).toBe(81);
  expect(atlas.lectures.map(({ id, segments }) => [id, segments])).toEqual(textes.map(({ id, texte }) => [id, segmentsLecture(texte)]));
  for (const { titre, auteur, source, licence } of textes) {
    expect(titre && auteur && licence).toBeTruthy();
    expect(source).toMatch(/^https:\/\/github\.com\/[^/]+\/[^/]+\/blob\/[a-f0-9]{40}\//u);
  }
}, 30000); // La fixture native valide aussi les déclencheurs de tout le catalogue.

it('refuse au build une seule fiche trop lourde pour un lot, sans écrire de données partielles', async () => {
  const lectureNative = await readFile(new URL('../android/src/io/github/initdv/lectura/Refs.java', import.meta.url), 'utf8');
  expect(Number(lectureNative.match(/read\(in, ([0-9_]+)\)/u)[1].replaceAll('_', ''))).toBe(LIMITE_INDEX_ATLAS_ANDROID);
  expect(PLAFOND_PAQUET).toBeLessThan(LIMITE_INDEX_ATLAS_ANDROID);
  const dossier = await mkdtemp(join(tmpdir(), 'lectura-index-'));
  try {
    const fiche = { id: 'mesure', nom: 'Mesure', classement: ['Sciences', 'Mesures', 'Test'], svg: '<svg/>', expressions: ['objet de mesure'], rappels: [],
      description: 'é'.repeat(PLAFOND_PAQUET / 2 + 1) };
    const lire = nom => nom.endsWith('/planches.json') ? [fiche] :
      nom === 'src/modules/atlas/catalogues-svg/index.json' ? readFile(new URL('../src/modules/atlas/catalogues-svg/index.json', import.meta.url), 'utf8') :
        { total: 1, collections: [] };
    await expect(empaqueterAtlas(dossier, lire)).rejects.toThrow(/fiche mesure dépasse 500000 octets/u);
    expect(await readdir(dossier)).toEqual([]);
  } finally {
    await rm(dossier, { recursive: true, force: true });
  }
});
