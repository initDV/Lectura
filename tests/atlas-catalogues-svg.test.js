import { createHash } from 'node:crypto';
import { readFileSync, readdirSync } from 'node:fs';
import { gunzipSync } from 'node:zlib';
import { expect, it } from 'vitest';
import { compilerPlanches } from '../src/modules/atlas/calage.js';
import { creerFichesCatalogueSvg } from '../src/modules/atlas/catalogue-svg.js';
import { plierRecherche } from '../src/modules/atlas/format.js';
import { extraireFichesSvg } from '../tools/atlas-svg-metadata.mjs';

const dossier = new URL('../src/modules/atlas/catalogues-svg/', import.meta.url);
const chemin = fichier => new URL(fichier, dossier);
const expressionParlee = nom => nom.replace(/[^\p{L}\p{N}\p{M}_'’\s-]+/gu, ' ').replace(/\s+/gu, ' ').trim();
const index = JSON.parse(readFileSync(chemin('index.json'), 'utf8'));
const metadata = JSON.parse(gunzipSync(readFileSync(chemin('fiches.json.gz'))).toString('utf8'));

it('décrit les 70 catalogues de 1 000 dessins sans laisser de trou dans les plages', () => {
  expect(index).toMatchObject({ format: 1, total: 70_000, parCatalogue: 1_000 });
  expect(index.catalogues).toHaveLength(70);
  expect(readdirSync(dossier).sort()).toEqual(['fiches.json.gz', 'index.json', ...index.catalogues.map(({ fichier }) => fichier)].sort());
  for (const [i, catalogue] of index.catalogues.entries()) {
    expect(catalogue).toMatchObject({
      numero: i + 1,
      debut: i * 1_000 + 1,
      fin: (i + 1) * 1_000,
    });
    expect(catalogue.familles.length).toBeGreaterThan(0);
    expect(catalogue.familles.every(famille => typeof famille === 'string')).toBe(true);
  }
});

it('vérifie empreintes, sécurité, métadonnées synchronisées et 70 000 identifiants uniques', () => {
  expect(metadata).toMatchObject({ format: 1 });
  expect(metadata.catalogues).toHaveLength(70);
  const identifiants = new Set();
  for (const [i, catalogue] of index.catalogues.entries()) {
    const octets = readFileSync(chemin(catalogue.fichier));
    expect(octets.byteLength).toBe(catalogue.octets);
    expect(createHash('sha256').update(octets).digest('hex')).toBe(catalogue.sha256);
    const svg = octets.toString('utf8');
    expect(svg).toMatch(/^<svg xmlns="http:\/\/www\.w3\.org\/2000\/svg"[\s\S]*<\/svg>\s*$/u);
    expect(svg).not.toMatch(/<(?:script|foreignObject)\b|\son[a-z]+\s*=/iu);
    expect(svg).not.toMatch(/(?:href|url\s*\()\s*[^#)]*(?:https?:|\/\/)/iu);
    const ids = [...svg.matchAll(/<g\b(?=[^>]*\bdata-drawing="1")[^>]*\bid="([^"]+)"[^>]*>/gu)].map(([, id]) => id);
    expect(ids).toHaveLength(1_000);
    expect(new Set(ids).size).toBe(1_000);
    expect(ids.every(id => /^[a-z0-9-]+$/u.test(id))).toBe(true);
    expect(extraireFichesSvg(svg, index.parCatalogue)).toEqual(metadata.catalogues[i]);
    for (const id of ids) identifiants.add(id);
  }
  expect(identifiants.size).toBe(70_000);
});

it('produit 70 000 fiches officielles avec références individuelles et sans alias ambigu', () => {
  const fiches = creerFichesCatalogueSvg(metadata, index);
  expect(fiches).toHaveLength(index.total);
  expect(new Set(fiches.map(f => f.id)).size).toBe(index.total);
  expect(fiches.every(f => f.svgRef?.id === f.id && f.svgRef.catalogue >= 1 && f.svgRef.catalogue <= 70)).toBe(true);
  expect(fiches.every(f => f.classement.length === 3 && f.classement.every(c => c.trim()))).toBe(true);
  const noms = new Map();
  for (const fiche of fiches) {
    const cle = plierRecherche(fiche.nom);
    noms.set(cle, (noms.get(cle) ?? 0) + 1);
  }
  const uniques = fiches.filter(f => noms.get(plierRecherche(f.nom)) === 1);
  const repetes = fiches.filter(f => noms.get(plierRecherche(f.nom)) > 1);
  expect(noms.size).toBe(69_904);
  expect(uniques).toHaveLength(69_811);
  expect(uniques.every(f => f.expressions.length === 1 && f.expressions[0] === expressionParlee(f.nom) &&
    f.exemple === `Voici ${expressionParlee(f.nom)}.`)).toBe(true);
  expect(repetes).toHaveLength(189);
  expect(repetes.every(f => f.expressions.length === 0 && f.exemple === undefined)).toBe(true);
  const titresRepete = [...noms.values()].filter(n => n > 1);
  expect(titresRepete).toHaveLength(93);
  expect(repetes.length - titresRepete.length).toBe(96);
});

it('reconnaît les titres officiels qui contiennent un mot de garde sans neutraliser les négations', () => {
  const fiches = [
    { id: 'nakhon-si', expressions: ['Nakhon Si Thammarat Repère'], rappels: [] },
    { id: 'le-pas', expressions: ['Le Pas Repère', 'Le Pas'], rappels: [] },
    { id: 'ndjamena', expressions: ["N'Djaména Repère"], rappels: [] },
    { id: 'ne-pas', expressions: ['La suite ne suffit pas'], rappels: [] },
  ];
  const compiler = compilerPlanches(fiches);
  const id = texte => compiler([{ texte, debutMs: 0, finMs: 7000 }]).map(f => f.fiche.id);
  expect(id('Voici Nakhon Si Thammarat Repère.')).toEqual(['nakhon-si']);
  expect(id('Voici Le Pas Repère.')).toEqual(['le-pas']);
  expect(id('Le Pas.')).toEqual(['le-pas']);
  expect(id("Voici N'Djaména Repère.")).toEqual(['ndjamena']);
  expect(id('La suite ne suffit pas.')).toEqual(['ne-pas']);
  for (const texte of [
    'Je ne vois pas Nakhon Si Thammarat Repère.',
    'Si on parle du Pas Repère.',
    'Le Pas pas montré.',
    'Le Pas Repère n’est pas montré.',
    'Je ne suis pas certain que la suite ne suffit pas.',
  ]) expect(id(texte), texte).toEqual([]);
});
