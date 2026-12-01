import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { beforeAll, expect, it } from 'vitest';
import { preparerAtlasAndroid } from '../android/atlas-assets.mjs';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { PLAFOND_PAQUET, preparerAtlasWeb } from '../tools/atlas-paquets.mjs';
import { lireFondsAtelier } from '../tools/atlas-data/atelier/serie-05/index.mjs';
import { cre } from '../tools/atlas-data/atelier/serie-05/recolte/selection-regles.mjs';

let catalogue;
beforeAll(async () => {
  catalogue = await chargerCatalogue(p => readFile(new URL(`../src/modules/atlas/${p}`, import.meta.url), 'utf8'));
});

it('fige 4 097 sujets autorisés, leurs notions canoniques et leurs crédits, sans doublon d’identifiant', () => {
  const avant = catalogue.slice(0, 10_903);
  const ids = new Set(avant.map(f => f.id)), notions = new Set();
  const { notion, autoriser } = cre(avant);
  const grandEtAtelier = catalogue.filter(f => !f.id.startsWith('recit-'));
  expect(grandEtAtelier).toHaveLength(15_000);
  for (const [famille, sujets] of Object.entries(lireFondsAtelier())) for (const d of sujets) {
    const id = `atelier-${famille}-${d.cle}`;
    expect(ids.has(id), id).toBe(false); ids.add(id);
    expect(autoriser(famille, d), id).toBe(true);
    const cle = notion(famille, d);
    expect(notions.has(cle), id).toBe(false); notions.add(cle);
    expect(d.source.ref && d.source.path, id).toBeTruthy();
    for (const lien of ['url', 'documentation', 'traduction']) if (d.source[lien]) {
      const u = new URL(d.source[lien]);
      expect(u.protocol, id).toBe('https:');
      expect(u.username || u.password, id).toBe('');
      if (/^\/(?:mdn|git|postgres|tldr-pages|mkerrisk|usnistgov)\//u.test(u.pathname) && u.hostname === 'github.com') {
        expect(u.pathname, id).toMatch(/\/(?:blob|tree)\/[a-f0-9]{40}\//u);
      }
    }
  }
  expect(notions.size).toBe(4097);
  expect(ids.size).toBe(grandEtAtelier.length);
  for (const { id } of grandEtAtelier) expect(ids.has(id), id).toBe(true);
});

it('paquette le catalogue complet dans le même ordre, avec dessins intacts et sources visibles', () => {
  const ids = catalogue.map(f => f.id);
  for (const [paquets, couches] of [
    [preparerAtlasWeb(catalogue), ['calage', 'repertoire', 'dessins']],
    [preparerAtlasAndroid(catalogue), ['calage', 'repertoire']],
  ]) {
    const index = JSON.parse(paquets.index);
    expect(index.total).toBe(ids.length);
    expect(Buffer.byteLength(paquets.index)).toBeLessThanOrEqual(PLAFOND_PAQUET);
    let debut = 0;
    for (const lot of index.lots) {
      expect(lot.n).toBeLessThanOrEqual(128);
      for (const couche of couches) {
        const { fichier, octets, sha256 } = lot[couche];
        const contenu = paquets.fichiers.get(fichier);
        expect(Buffer.byteLength(contenu), fichier).toBe(octets);
        expect(octets, fichier).toBeLessThanOrEqual(PLAFOND_PAQUET);
        expect(createHash('sha256').update(contenu).digest('hex'), fichier).toBe(sha256);
        const { fiches } = JSON.parse(contenu);
        expect(fiches.map(f => f.id)).toEqual(ids.slice(debut, debut + lot.n));
        if (couche === 'repertoire') expect(fiches.map(f => f.source)).toEqual(catalogue.slice(debut, debut + lot.n).map(f => f.source));
        if (couche === 'dessins') expect(fiches.map(f => f.svg)).toEqual(catalogue.slice(debut, debut + lot.n).map(f => f.svg));
      }
      debut += lot.n;
    }
    expect(debut).toBe(ids.length);
  }
}, 30000);
