import { readFile } from 'node:fs/promises';
import { beforeAll, expect, it } from 'vitest';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { cles, compilerPlanches, indexPlanche, opacitePlanche } from '../src/modules/atlas/calage.js';
import { segmentsLecture } from './fixtures/atlas-lectures.mjs';
import { casRecits, lireRecit, projectionsTrainMinuit } from './fixtures/atlas-recits.mjs';

let catalogue, planifier;
beforeAll(async () => {
  catalogue = await chargerCatalogue(p => readFile(new URL(`../src/modules/atlas/${p}`, import.meta.url), 'utf8'));
  planifier = compilerPlanches(catalogue);
});
const segment = texte => ({ texte, debutMs: 1000, speechEndMs: 6300, finMs: 6700 });
const ids = plan => plan.map(p => p.fiche.id);

it('le récit n’avait aucune planche pertinente dans les 15 000 historiques et Atelier', async () => {
  const ancien = catalogue.filter(f => !f.id.startsWith('recit-'));
  const traces = [], segments = segmentsLecture(await lireRecit());
  expect(ancien).toHaveLength(15000);
  expect(ids(compilerPlanches(ancien, t => traces.push(t))(segments))).toEqual([]);
  expect(traces.find(t => t.segment.texte.includes('vint la **honte**'))?.raison).toBe('aucun déclencheur certain');
  expect(traces.find(t => t.segment.texte.includes('**culpabilité**'))?.raison).toMatch(/négation/u);
  expect(traces.find(t => t.segment.texte.includes('**amour**'))?.raison).toBe('aucun déclencheur certain');
  // « Si fort que » is an intensifier here. Atlas is conservative: it doesn't
  // override the existing guard on « si » just to produce an extra projection.
  expect(traces.find(t => t.segment.texte.includes('**soulagement**'))?.raison).toMatch(/mention incertaine/u);
  const affects = new Set(cles('inquiétude méfiance curiosité colère honte tendresse peur envie de vomir nostalgie regret tristesse panique compassion amour espoir soulagement gratitude paix joie'));
  const homonymes = ancien.filter(f => [...f.expressions, ...(f.contextuelles ?? []).map(c => c.expression)]
    .some(e => cles(e).some(m => affects.has(m) && !['envie', 'de'].includes(m))));
  expect(homonymes.map(f => f.id).sort()).toEqual([
    'geo-cours-amur', 'geo-ville-1159146759', 'geo-ville-1159146763', 'geo-ville-1159150235',
  ]);
  expect(ids(planifier(segments))).toEqual(projectionsTrainMinuit);
});

it('n’accepte que les expressions affirmées et ne traite pas les étoiles comme des mots', () => {
  for (const [texte, id] of casRecits) expect(ids(planifier([segment(texte)])), texte).toEqual(id ? [id] : []);
  expect(planifier([{ ...segment('J’avais **peur**.'), speechEndMs: 1000 }])).toEqual([]);
});

it('projetée à la locution et retirée à la fin du segment, la planche suit la position, pas les images', () => {
  const texte = 'Aujourd’hui, je regarde en arrière et je ressens surtout de la **nostalgie**…';
  const s = segment(texte), suivante = { texte: 'et un peu de regret.', debutMs: 6700, finMs: 7500 };
  const plan = planifier([s, suivante]);
  const [p] = plan;
  const ancre = s.debutMs + (s.speechEndMs - s.debutMs) * texte.indexOf('je ressens') / texte.length;
  expect(p.debut).toBe(ancre);
  expect(p.gestes[0].debut).toBe(ancre);
  const alpha = ms => opacitePlanche(plan[indexPlanche(plan, ms)], ms, false);
  expect(alpha(ancre - 1)).toBe(0);
  expect(alpha(ancre + 245)).toBeGreaterThan(0);
  expect(alpha(s.finMs)).toBe(0);
  expect(alpha(ancre + 245)).toBe(opacitePlanche(p, ancre + 245, false));
});
