// Rendu hors ligne de toutes les planches de la série 06 à 320 px.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-pratique.browser.mjs [rapport.json]
import assert from 'node:assert/strict';
import { readFile, writeFile } from 'node:fs/promises';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { avantPratique, inventairePratique } from './fixtures/atlas-inventaire.mjs';
import { evaluerCorpus } from './support/atlas-visuel.mjs';

const catalogue = await chargerCatalogue(path => readFile(new URL(`../src/modules/atlas/${path}`, import.meta.url), 'utf8'));
const fiches = catalogue.slice(avantPratique).map(({ id, svg }) => ({ id, svg, testerCadre: true }));
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
try {
  const context = await browser.newContext({ offline: true, viewport: { width: 320, height: 568 } });
  const page = await context.newPage(), requetes = [];
  page.on('request', req => { if (/^https?:/u.test(req.url())) requetes.push(req.url()); });
  await page.setContent('<!DOCTYPE html><meta charset="utf-8"><main></main>');
  const { defauts, silhouettes } = await evaluerCorpus(page, fiches);
  const rapport = { nombre: silhouettes.length, viewport: [320,568], horsLigne: true, requetes, defauts };
  if(process.argv[2]) await writeFile(process.argv[2], JSON.stringify(rapport,null,2)+'\n');
  console.log(`${silhouettes.length} SVG dessinés, ${defauts.length} défauts de cadre ou de texte, ${requetes.length} requêtes réseau`);
  assert.equal(rapport.nombre, inventairePratique.ajouts);
  assert.deepEqual(requetes, []);
  if(defauts.length) throw Error(JSON.stringify(defauts.slice(0,12),null,2));
} finally { await browser.close(); }
