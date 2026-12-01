// Revue éditoriale hors ligne : texte non tronqué et recherche de silhouettes proches.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-atelier.browser.mjs [rapport.json]
import assert from 'node:assert/strict';
import { readFile, writeFile } from 'node:fs/promises';
import { avantPratique, inventaireAtelierAvant } from './fixtures/atlas-inventaire.mjs';
import { comparerFormes, evaluerCorpus } from './support/atlas-visuel.mjs';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';

const catalogue = await chargerCatalogue(chemin => readFile(new URL(`../src/modules/atlas/${chemin}`, import.meta.url), 'utf8'));
const bandes = new Set(['Tech', 'Mathématiques']);
const serie01 = Object.entries(inventaireAtelierAvant.lots).filter(([n])=>n.endsWith('-01.json')).reduce((s,[,n])=>s+n,0);
const corpus = catalogue.slice(0, avantPratique).flatMap(({ id, svg, classement },i) => bandes.has(classement[0])
  ? [{ id, svg, testerCadre: i >= inventaireAtelierAvant.historique + serie01 }] : []);
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
try {
  const c = await browser.newContext({ offline: true, viewport: { width: 320, height: 568 } });
  const page = await c.newPage(), requetes = [];
  page.on('request', req => { if (/^https?:/u.test(req.url())) requetes.push(req.url()); });
  await page.setContent('<!DOCTYPE html><meta charset="utf-8"><main></main>');
  const { defauts, silhouettes } = await evaluerCorpus(page, corpus);
  const proches = [];
  let paires = 0, comparees = 0;
  for (const [i, a] of silhouettes.entries()) for (let j=i+1;j<silhouettes.length;j++) {
    const b = silhouettes[j];
    if (!a.nouveau && !b.nouveau || !(a.traits + b.traits)) continue;
    paires++;
    const seuil = proches.length < 15 ? 0 : proches.at(-1).similarite;
    const similarite = comparerFormes(a, b, seuil);
    if (similarite === null) continue;
    comparees++;
    if (proches.length>=15 && similarite<=seuil) continue;
    proches.push({a:a.id,b:b.id,similarite});
    proches.sort((a0,b0)=>b0.similarite-a0.similarite);
    if (proches.length>15) proches.pop();
  }
  const res = { nouveau: silhouettes.filter(s=>s.nouveau).length, corpus: corpus.length, paires, comparees, defauts, proches };
  console.log(JSON.stringify(res, null, 2));
  if (process.argv[2]) await writeFile(process.argv[2], JSON.stringify(res, null, 2) + '\n');
  assert.equal(res.nouveau, inventaireAtelierAvant.cibleAtelier);
  assert.deepEqual(requetes, []);
  assert.deepEqual(res.defauts, []);
  assert.ok(res.proches[0].similarite < .96, 'Deux silhouettes sont quasi identiques : vérifier les dessins, pas leurs titres.');
} finally { await browser.close(); }
