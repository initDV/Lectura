import { beforeAll, expect, it } from 'vitest';
import { readFile } from 'node:fs/promises';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { compilerPlanches, indexPlanche } from '../src/modules/atlas/calage.js';
import { segmentsLecture } from './fixtures/atlas-lectures.mjs';
import {
  casInformatiqueGenerale,
  conclusionInformatiqueGenerale,
  etapesInformatiqueGenerale,
  exclusionsInformatiqueGenerale,
  introductionInformatiqueGenerale,
  projectionsInformatiqueGenerale,
  texteInformatiqueGenerale,
} from './fixtures/atlas-informatique-generale.mjs';

let catalogue, planifier;
const segment = texte => ({ texte, debutMs: 0, finMs: 7000 });
const lire = chemin => readFile(new URL(`../src/modules/atlas/${chemin}`, import.meta.url), 'utf8');

beforeAll(async () => {
  catalogue = await chargerCatalogue(lire);
  planifier = compilerPlanches(catalogue);
});

it('enchaîne 24 HOLO existants dans un mini-parcours transversal de 26 segments', () => {
  const segments = segmentsLecture(texteInformatiqueGenerale);
  expect(segments.map(({ texte }) => texte)).toEqual([
    introductionInformatiqueGenerale,
    ...etapesInformatiqueGenerale.map(([texte]) => texte),
    conclusionInformatiqueGenerale,
  ]);
  expect(segments).toHaveLength(26);
  expect(projectionsInformatiqueGenerale).toHaveLength(24);
  expect(new Set(projectionsInformatiqueGenerale).size).toBe(24);

  const dessins = planifier(segments);
  expect(dessins.map(({ fiche }) => fiche.id)).toEqual(projectionsInformatiqueGenerale);
  for (const [i, projection] of dessins.entries()) {
    expect(projection.debut).toBeLessThan(projection.fin);
    expect(projection.fin).toBeLessThanOrEqual(dessins[i + 1]?.debut ?? Infinity);
    expect(dessins[indexPlanche(dessins, projection.debut)]).toBe(projection);
    expect(catalogue.some(({ id }) => id === projection.fiche.id)).toBe(true);
  }
});

it('reconnaît chaque phrase indépendamment et laisse les négations et ambiguïtés au texte', () => {
  for (const [texte, id] of casInformatiqueGenerale) {
    expect(planifier([segment(texte)]).map(({ fiche }) => fiche.id), texte).toEqual(id ? [id] : []);
  }
  expect(exclusionsInformatiqueGenerale).toHaveLength(6);
  expect(etapesInformatiqueGenerale.map(([, id]) => id)).toEqual(projectionsInformatiqueGenerale);
});
