import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { beforeAll, expect, it } from 'vitest';
import { cles, compilerPlanches } from '../src/modules/atlas/calage.js';
import { amorce, chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { compilerScenario } from '../src/modules/atlas/gestes.js';

import { inventaireAtelierAvant, inventairePratique, totalEditorialAttendu } from './fixtures/atlas-inventaire.mjs';
import { casGrandAtlas } from './fixtures/atlas-grand.mjs';
import { casPilote } from './fixtures/atlas-pilote.mjs';
import { recitsAttendus } from './fixtures/atlas-recits.mjs';
import historiques from './fixtures/atlas-originaux.json';

const lire = path => readFile(new URL(`../src/modules/atlas/${path}`, import.meta.url), 'utf8');
const segment = texte => ({ texte, debutMs: 0, finMs: 7000 });
let catalogue, planifier;
beforeAll(async () => {
  catalogue = await chargerCatalogue(lire);
  planifier = compilerPlanches(catalogue);
});

it('livre le Grand Atlas, les lots Atelier et les cinq planches de récits', async () => {
  const compte = { territoires: 200, 'cours-eau': 180, lacs: 164, constellations: 88, messier: 110, elements: 118, mathematiques: 40, animalier: 100, tech: 100,
    'villes-1': 1500, 'villes-2': 1500, 'villes-3': 1500, regions: 700, etoiles: 1700, exoplanetes: 1000,  'mesures-animales': 900 };
  const lots = { ...Object.fromEntries(Object.entries(compte).map(([id, n]) => [`${id}.json`, n])), ...inventaireAtelierAvant.lots, 'recits.json': recitsAttendus.length, ...inventairePratique.lots };
  expect(JSON.parse(await lire('collections/index.json')).collections).toEqual(Object.keys(lots));
  expect(JSON.parse(await lire('planches.json'))).toHaveLength(100);
  for (const [nom, total] of Object.entries(lots)) expect(JSON.parse(await lire(`collections/${nom}`))).toHaveLength(total);
  expect(catalogue).toHaveLength(totalEditorialAttendu);
  const elements = JSON.parse(await lire('collections/elements.json'));
  elements.forEach((fiche, i) => {
    expect(fiche.expressions).toContain(`numéro atomique ${i + 1}`);
    expect(fiche.svg).toContain('CC BY-SA 3.0');
  });
  expect(elements[21].nom).toBe('Titane');
  expect(elements.at(-1).id).toBe('element-og');
  expect(elements.at(-1).svg).toContain('RÉPARTITION MODÉLISÉE');
  const maths = JSON.parse(await lire('collections/mathematiques.json'));
  expect(maths.some(({ id }) => id === 'math-fractions' || id === 'math-pourcentages')).toBe(false);
  for (const fiche of [...elements, ...maths, ...catalogue.filter(amorce)]) {
    expect(fiche.svg.match(/<\/?svg\b/gu), fiche.id).toEqual(['<svg', '</svg']);
    expect(fiche.svg.endsWith('</svg>') && fiche.svg.includes('id="diagramme"'), fiche.id).toBe(true);
    for (const { zone, trajet } of fiche.scenario) {
      const [x, y, w, h] = zone;
      expect(x >= 0 && y >= 0 && w > 0 && h > 0 && x + w <= 420 && y + h <= 248, fiche.id).toBe(true);
      if (trajet) {
        expect(trajet.length % 2, fiche.id).toBe(0);
        expect(trajet.every((n, i) => n >= 0 && n <= (i % 2 ? 248 : 420)), fiche.id).toBe(true);
      }
    }
  }
});

it('fait reconnaître chaque sujet et conserve des alias directs et des dessins distincts', () => {
  const ids = new Set(), alias = new Map(), dessins = new Set();
  for (const fiche of catalogue) {
    const { id, expressions, svg, classement } = fiche;
    expect(classement, id).toHaveLength(3);
    expect(classement.every(nom => nom.length > 0), id).toBe(true);
    expect(id).toMatch(/^[a-z0-9]+(?:-[a-z0-9]+)*$/);
    expect(ids.has(id), id).toBe(false);
    ids.add(id);
    // Un changement de titre seul ne doit pas rendre deux dessins différents.
    const sansTexte = svg.replace(/<(text|title|desc)\b[^>]*>[\s\S]*?<\/\1>/gu, '').replace(/aria-label="[^"]*"/gu, '');
    const empreinte = createHash('sha256').update(sansTexte).digest('hex');
    expect(dessins.has(empreinte), id).toBe(false);
    expect(svg.startsWith('<svg') && svg.includes('viewBox="0 0 420 248"'), id).toBe(true);
    expect(/<(?:image|script|foreignObject)\b|(?:href|src)\s*=\s*["']https?:|url\(https?:/iu.test(svg), id).toBe(false);
    dessins.add(empreinte);
    for (const e of expressions) {
      const cle = cles(e).join(' ');
      expect(cle, id).not.toBe('');
      expect(alias.get(cle) ?? id, `${id} : ${e}`).toBe(id);
      alias.set(cle, id);
      if (amorce(fiche)) expect(planifier([segment(`Voici ${e}.`)]).map(p => p.fiche.id), e).toEqual([id]);
    }
    if (!amorce(fiche)) expect(expressions.some(e => planifier([segment(`Voici ${e}.`)])[0]?.fiche.id === id), id).toBe(true);
  }
}, 30000);

it('garde les 1 200 dessins, données et scénarios validés à l’octet', async () => {
  for (const [chemin, sha] of Object.entries(historiques)) {
    expect(createHash('sha256').update(await lire(chemin)).digest('hex'), chemin).toBe(sha);
  }
});

it('reproduit les deux lots sans réseau et donne une place par fiche', async () => {
  const temp = await mkdtemp(join(tmpdir(), 'lectura-pilote-'));
  try {
    execFileSync(process.execPath, [fileURLToPath(new URL('../tools/atlas-pilote.mjs', import.meta.url)), temp]);
    for (const nom of ['animalier.json', 'tech.json']) expect(await readFile(join(temp, nom), 'utf8')).toBe(await lire(`collections/${nom}`));
    const faune = catalogue.filter(f => f.classement[0] === 'Animalier');
    const tech = catalogue.filter(f => f.id.startsWith('tech-'));
    expect(faune).toHaveLength(1000);
    expect(new Set(faune.map(f => f.espece).filter(Boolean)).size).toBe(970);
    for (const k of ['Anatomie et cycles', 'Comportements et habitats']) expect(faune.filter(f => f.classement[1] === k)).toHaveLength(15);
    expect(tech.every(f => f.classement[0] === 'Tech')).toBe(true);
    expect(new Set(tech.map(f => f.classement[1])).size).toBe(10);
    expect(faune.find(f => f.id === 'animal-python-royal').classement).toEqual(['Animalier', 'Reptiles', 'Serpents']);
    for (const fiche of [...faune, ...tech]) expect(planifier([segment(amorce(fiche))])[0]?.fiche.id, fiche.id).toBe(fiche.id);
  } finally {
    await rm(temp, { recursive: true, force: true });
  }
});

it('choisit des idées distinctes du pilote sans projeter les homonymes nus, la citation ou la négation', () => {
  for (const [texte, id] of casPilote) expect(planifier([segment(texte)]).map(p => p.fiche.id), texte).toEqual(id ? [id] : []);
  const segs = casPilote.slice(0, 2).concat([casPilote.find(([texte]) => texte === 'Python.')]).map(([texte], i) =>
    ({ texte, debutMs: i * 3000, finMs: (i + 1) * 3000 }));
  expect(planifier(segs).map(({ fiche, debut, fin }) => [fiche.id, debut, fin])).toEqual([
    ['animal-python-royal', 0, 3000], ['tech-python', 3000, 6000],
  ]);
  const [[requete]] = casPilote.filter(([, id]) => id === 'tech-requete-http');
  const [http] = planifier([segment(requete)]);
  expect(http.gestes.filter(g => !g.survol).map(g => g.geste.index)).toEqual([1, 2, 3]);
});

it('distingue les sujets voisins et les mentions ambiguës dans le catalogue complet', () => {
  const exemples = new Map([
    ['Voici la carte du Burkina Faso.', 'geo-territoire-bfa'],
    ['Voici la carte du Malawi.', 'geo-territoire-mwi'], ['Voici le lac Malawi.', 'geo-lac-malawi'],
    ['Voici la carte du Tchad.', 'geo-territoire-tcd'], ['Voici le lac Tchad.', 'geo-lac-chad'],
    ['Voici la carte du Nicaragua.', 'geo-territoire-nic'], ['Voici le lac Nicaragua.', 'geo-lac-nicaragua'],
    ['Voici la constellation Serpens Caput.', 'ciel-constellation-ser'], ['Voici la constellation Serpens Cauda.', 'ciel-constellation-ser'],
    ['Voici le catalogue Messier 31.', 'ciel-messier-031'], ['Voici un triangle rectangle.', 'triangle'],
    ['Calculons un pourcentage.', 'math-pourcentage'], ['On partage la fraction de l’unité.', 'fraction'],
    ['Voici le théorème de Pythagore.', 'math-pythagore'], ['On construit le triangle de Pascal.', 'math-triangle-pascal'],
    ['Voici l’arithmétique modulaire.', 'math-arithmetique-modulaire'], ['Voici l’élément mercure.', 'element-hg'],
    ['Voici l’atome d’oxygène.', 'element-o'], ['Voici l’élément chimique or.', 'element-au'],
    ['Voici le numéro atomique 118.', 'element-og'], ['The gold atom has 79 protons.', 'element-au'],
  ]);
  for (const [texte, id] of exemples) expect(planifier([segment(texte)]).map(p => p.fiche.id), texte).toEqual([id]);
  for (const texte of ['Voici Mercure.', 'Voici la planète Mercure.', 'Or, nous continuons.', 'Voici l’élément numéro 119.', 'Voici M31.', 'Le Nicaragua.', 'Le pays du Tchad.', 'Il y a de l’or.',
    'On ne montre pas la carte du Burkina Faso.', 'On cite « la carte du Burkina Faso ».', 'La carte du Burkina Faso ?',
    'La carte du Burkina Faso et le lac Malawi.']) expect(planifier([segment(texte)]), texte).toEqual([]);
});

it('reconnaît les nouveaux sujets qualifiés sans illustrer les noms nus ou les mentions concurrentes', () => {
  for (const [texte, id] of casGrandAtlas) expect(planifier([segment(texte)]).map(p => p.fiche.id), texte).toEqual(id ? [id] : []);
});

it('compile les gestes historiques et inline sans transformer un signe mathématique en mot vide', () => {
  const id = 'physique-prisme-optique', historique = compilerScenario(id, cles);
  expect(historique.length).toBeGreaterThan(0);
  expect(compilerScenario({ id }, cles)).toEqual(historique);
  const fiche = { id, expressions: ['prisme optique'], rappels: [],
    scenario: [{ mots: '×|rayon|∫', suite: '↗|rayon incident', zone: [20, 40, 100, 100], trajet: null }] };
  expect(compilerScenario(fiche, cles)[0].mots).toEqual([['rayon'], ['rayon', 'incident']]);
  const [p] = compilerPlanches([fiche])([segment('Dans le prisme optique, le rayon incident arrive.')]);
  expect(p.gestes[0].survol).toBe(false);
  expect(p.gestes[0].debut).toBeGreaterThan(0);
  expect(compilerScenario({ id, scenario: [] }, cles)).toEqual([]);
});
