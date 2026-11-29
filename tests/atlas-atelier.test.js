import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { beforeAll, expect, it } from 'vitest';
import { cles, compilerPlanches, indexPlanche } from '../src/modules/atlas/calage.js';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { compilerScenario } from '../src/modules/atlas/gestes.js';
import { lotsAtelier, serialiserLot } from '../tools/atlas-data/atelier/index.mjs';
import grand from './fixtures/atlas-grand-integrite.json';
import { ajoutsAttendus, inventaireAtelier } from './fixtures/atlas-inventaire.mjs';
import { lireCorpusAtlas, segmentsLecture } from './fixtures/atlas-lectures.mjs';
import { casAtelier02 } from './fixtures/atlas-atelier-02.mjs';
import { casAtelier03 } from './fixtures/atlas-atelier-03.mjs';
import { casAtelier04 } from './fixtures/atlas-atelier-04.mjs';
import { casLinux, exclusionsLinux, texteLinux } from './fixtures/atlas-linux.mjs';

const lire = path => readFile(new URL(`../src/modules/atlas/${path}`, import.meta.url), 'utf8');
const sha256 = s => createHash('sha256').update(s).digest('hex');
const seg = texte => ({ texte, debutMs: 0, finMs: 7000 });
const cle = s => cles(s).join(' ');
let historique, ajouts, planifier;
beforeAll(async () => {
  const catalogue = await chargerCatalogue(lire);
  historique = catalogue.slice(0, grand.total);
  ajouts = catalogue.slice(grand.total);
  planifier = compilerPlanches(catalogue);
});

it('verrouille chaque lot des 10 000, leur ordre, le classement et les gestes effectifs', async () => {
  const index = JSON.parse(await lire('collections/index.json'));
  expect(index.collections.slice(0, grand.collections.length)).toEqual(grand.collections);
  expect(index.classements).toEqual(grand.classements);
  expect(historique).toHaveLength(10_000);
  for (const [p, sha] of Object.entries(grand.fichiers)) expect(sha256(await lire(p)), p).toBe(sha);
  expect(sha256(JSON.stringify(historique))).toBe(grand.catalogue);
  expect(sha256(JSON.stringify(historique.map(f => compilerScenario(f, cles))))).toBe(grand.scenarios);
});

it('reproduit les seuls lots ajoutés sans réseau et conserve leur répartition exacte', async () => {
  const index = JSON.parse(await lire('collections/index.json'));
  expect(index.collections.slice(grand.collections.length)).toEqual(Object.keys(inventaireAtelier.lots));
  expect(Object.fromEntries(Object.entries(lotsAtelier).map(([nom, fiches]) => [nom, fiches.length]))).toEqual(inventaireAtelier.lots);
  for (const [nom, fiches] of Object.entries(lotsAtelier)) expect(await lire(`collections/${nom}`), nom).toBe(serialiserLot(fiches));
  expect(ajouts).toHaveLength(ajoutsAttendus);
  expect(grand.total).toBe(inventaireAtelier.historique);
  expect(ajoutsAttendus).toBeLessThanOrEqual(inventaireAtelier.cibleAtelier);
  expect(ajouts.every(f => f.classement[0] === 'Tech' || f.classement[0] === 'Mathématiques')).toBe(true);
});

it('reconnaît tous les alias directs et contextuels des ajouts dans le catalogue entier', () => {
  const noms = new Set(historique.map(f => cle(f.nom)));
  const clefs = f => [...f.expressions, ...(f.contextuelles ?? []).map(c => c.expression)].map(cle);
  const alias = new Set(historique.flatMap(clefs));
  const ids = texte => planifier([seg(texte)]).map(p => p.fiche.id);
  for (const f of ajouts) {
    expect(noms.has(cle(f.nom)), f.nom).toBe(false);
    noms.add(cle(f.nom));
    expect(f.expressions.length, f.id).toBeGreaterThanOrEqual(2);
    for (const x of clefs(f)) {
      expect(alias.has(x), `${f.id}: ${x}`).toBe(false);
      alias.add(x);
    }
    for (const e of f.expressions) {
      expect(cles(e).length, e).toBeGreaterThanOrEqual(2);
      expect(ids(`Voici ${e}.`), e).toEqual([f.id]);
      for (const texte of [`On ne montre pas ${e}.`, `Voici « ${e} ».`, `Que signifie ${e} ?`]) expect(ids(texte), texte).toEqual([]);
    }
    for (const { expression, avant = [], apres = [] } of f.contextuelles ?? []) {
      expect(ids(`Voici ${expression}.`), expression).toEqual([]);
      expect(ids(`Voici ${[avant[0], expression, apres[0]].filter(Boolean).join(' ')}.`), expression).toEqual([f.id]);
    }
  }
  for (const texte of exclusionsLinux) expect(ids(texte), texte).toEqual([]);
});

// Signature indépendante du texte, de la palette, des guillemets, de l’ordre
// des attributs et de l’ordre des formes. Le corps est isolé du cadre commun.
const geometrie = new Set('x y x1 y1 x2 y2 cx cy r rx ry width height d points transform'.split(' '));
function signature(svg) {
  const start = svg.indexOf('<g id="diagramme">');
  const art = start < 0 ? svg : svg.slice(start, svg.lastIndexOf('</g>'));
  const formes = [];
  for (const [, type, attributs] of art.matchAll(/<(g|circle|ellipse|rect|line|path|polyline|polygon)\b([^>]*)>/gu)) {
    const props = [];
    for (const [, k, , v] of attributs.matchAll(/([a-z0-9-]+)\s*=\s*(['"])(.*?)\2/gu)) {
      if (geometrie.has(k)) props.push(`${k}=${v.trim().replace(/[,\s]+/gu, ' ')}`);
    }
    if (props.length) formes.push(`${type} ${props.sort().join(';')}`);
  }
  return { formes: formes.length, cle: sha256(formes.sort().join('\n')) };
}

it('refuse une géométrie répétée même si les textes ou les couleurs diffèrent', () => {
  const formes = new Map(ajouts.map(f => {
    const { cle: k, formes } = signature(f.svg);
    expect(formes, f.id).toBeGreaterThanOrEqual(3);
    return [k, f.id];
  }));
  expect(formes.size).toBe(ajouts.length);
  for (const { id, svg } of historique) {
    const k = signature(svg).cle;
    if (formes.has(k)) throw Error(`Dessin ${formes.get(k)} = ${id}`);
  }
  for (const f of ajouts) {
    expect(f.svg, f.id).not.toMatch(/<!|(?:href|src|style|on\w+)\s*=|url\(/iu);
    for (const [, tag] of f.svg.matchAll(/<([a-z]+)\b/giu)) expect(['svg', 'g', 'rect', 'path', 'circle', 'ellipse', 'text'], f.id).toContain(tag);
    expect(f.scenario.length, f.id).toBeGreaterThan(0);
  }
}, 30000);

it('conserve le calage du corpus de référence et tient un journal des 20 phrases qui ne change pas la sélection', async () => {
  const ancien = compilerPlanches(historique);
  for (const { texte } of await lireCorpusAtlas()) {
    const segments = segmentsLecture(texte);
    expect(planifier(segments)).toEqual(ancien(segments));
  }
  const segments = segmentsLecture(texteLinux);
  expect(segments).toHaveLength(20);
  const traces = [];
  const trace = compilerPlanches([...historique, ...ajouts], t => traces.push(t));
  const plan = trace(segments);
  expect(plan).toEqual(planifier(segments));
  for (const [i, { texte, id, niveau }] of casLinux.entries()) {
    const t = traces[i];
    expect([t.segment.texte, t.id, t.niveau], texte).toEqual([texte, id, niveau]);
    const a = indexPlanche(plan, t.segment.debutMs), courant = plan[a];
    expect(courant && courant.fin > t.segment.debutMs ? courant.fiche.id : null, texte).toBe(id);
  }
  expect(traces[1].raison).toBe('continuité du sujet');
  expect(traces[14].correspondances).toEqual([expect.objectContaining({ expression: 'ARP', contextuel: true, niveau: 2 })]);
  trace([seg(exclusionsLinux[0])]);
  expect(traces.at(-1)).toMatchObject({ id: null, raison: 'notions concurrentes' });
});

// Contrastes de sens : « Simson » n’est pas « Simpson », et la coupure après
// une mention incertaine ou concurrente doit laisser le cadre au texte.
it('désambiguïse les sujets voisins des séries Atelier', () => {
  for (const [texte, attendu] of [...casAtelier02, ...casAtelier03, ...casAtelier04]) {
    const plans = planifier([seg(texte)]);
    expect(plans.map(p => p.fiche.id), texte).toEqual(attendu ? [attendu] : []);
    if (attendu && plans[0].fiche.scenario?.some(g => g.mots.includes('|'))) expect(plans[0].gestes.length).toBeGreaterThan(0);
  }
});
