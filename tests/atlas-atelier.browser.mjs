// Revue éditoriale hors ligne : texte non tronqué et recherche de silhouettes proches.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-atelier.browser.mjs [rapport.json]
import assert from 'node:assert/strict';
import { readFile, writeFile } from 'node:fs/promises';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';

const catalogue = await chargerCatalogue(chemin => readFile(new URL(`../src/modules/atlas/${chemin}`, import.meta.url), 'utf8'));
const bandes = new Set(['Tech', 'Mathématiques']);
const corpus = catalogue.filter(f => bandes.has(f.classement[0])).map(({ id, svg }) => ({ id, svg }));
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
try {
  const c = await browser.newContext({ offline: true, viewport: { width: 320, height: 568 } });
  const page = await c.newPage(), requetes = [];
  page.on('request', req => { if (/^https?:/u.test(req.url())) requetes.push(req.url()); });
  await page.setContent('<!DOCTYPE html><meta charset="utf-8"><main></main>');
  const res = await page.evaluate(async fiches => {
    const zone = document.querySelector('main');
    const parser = new DOMParser(), cache = document.createElement('canvas'), w = cache.width = 112, h = cache.height = 48;
    const ctx = cache.getContext('2d', { willReadFrequently: true });
    const silhouettes = [], defauts = [];
    for (const { id, svg } of fiches) {
      const nouveau = id.startsWith('atelier-');
      const xml = parser.parseFromString(svg, 'image/svg+xml');
      if (xml.documentElement.localName !== 'svg' || xml.querySelector('parsererror')) throw Error(`XML ${id}`);
      const root = xml.documentElement;
      if (nouveau) {
        zone.replaceChildren(root.cloneNode(true));
        const dessin = zone.firstElementChild;
        dessin.setAttribute('width', '320');
        dessin.setAttribute('height', '189');
        const contenu = [...dessin.querySelectorAll('text')].map((el) => {
          const { x, y, width, height } = el.getBBox();
          return { texte: el.textContent, x, y, x2: x + width, y2: y + height };
        });
        for (const { texte, x, x2, y, y2 } of contenu) {
          if (x < 12 || x2 > 408 || y < 11 || y2 > 238) defauts.push({ id, texte, x, x2, y, y2 });
        }
        for (const [i, a] of contenu.entries()) for (const b of contenu.slice(i + 1)) {
          const x = Math.min(a.x2, b.x2) - Math.max(a.x, b.x);
          const y = Math.min(a.y2, b.y2) - Math.max(a.y, b.y);
          if (x > 3 && y > 3 && x * y > 45) defauts.push({ id, chevauchement: [a.texte, b.texte] });
        }
      }
      // Compare la silhouette du sujet sans le titre, la légende ni la palette.
      // Pour les SVG sans groupe « diagramme », isole la fenêtre centrale et retire les cadres pleins.
      const diagramme = root.querySelector('g#diagramme');
      if (diagramme) root.replaceChildren(...root.querySelectorAll('defs'), diagramme);
      else for (const rect of root.querySelectorAll('rect')) {
        if (Number(rect.getAttribute('width')) >= 395 && Number(rect.getAttribute('height')) >= 220) rect.remove();
      }
      for (const el of root.querySelectorAll('text,title,desc')) el.remove();
      for (const el of root.querySelectorAll('rect,circle,ellipse,path,line,polyline,polygon')) {
        if (el.getAttribute('fill') === 'none' && el.getAttribute('stroke') === 'none') continue;
        el.setAttribute('fill', 'none');
        el.setAttribute('stroke', '#ffffff');
        el.setAttribute('stroke-width', '2.5');
      }
      root.setAttribute('viewBox', '18 58 384 147');
      root.setAttribute('preserveAspectRatio', 'none');
      root.setAttribute('width', `${w}`);
      root.setAttribute('height', `${h}`);
      const url = URL.createObjectURL(new Blob([new XMLSerializer().serializeToString(root)], { type: 'image/svg+xml' }));
      try {
        const img = new Image();
        img.src = url;
        await img.decode();
        ctx.clearRect(0, 0, w, h); ctx.drawImage(img, 0, 0, w, h);
        const pixels = ctx.getImageData(0, 0, w, h).data, mask = new Uint8Array(w*h);
        for (let i = 0; i < mask.length; i++) mask[i] = pixels[i*4+3] > 75 ? 1 : 0;
        if (nouveau && mask.reduce((s, v) => s + v, 0) < 25) defauts.push({ id, dessin: 'presque vide' });
        silhouettes.push({ id, mask });
      } finally { URL.revokeObjectURL(url); }
    }
    const proches = [];
    for (const [i, a] of silhouettes.entries()) for (const b of silhouettes.slice(i+1)) {
      if (!a.id.startsWith('atelier-') && !b.id.startsWith('atelier-')) continue;
      let inter = 0, union = 0;
      for (let x = 0; x < a.mask.length; x++) { inter += a.mask[x] & b.mask[x]; union += a.mask[x] | b.mask[x]; }
      if (union) proches.push({ a: a.id, b: b.id, similarite: inter / union });
    }
    proches.sort((a,b)=>b.similarite-a.similarite);
    return { nouveau: fiches.filter(f=>f.id.startsWith('atelier-')).length, corpus: fiches.length, paires: proches.length,
      defauts, proches: proches.slice(0, 15) };
  }, corpus);
  console.log(JSON.stringify(res, null, 2));
  if (process.argv[2]) await writeFile(process.argv[2], JSON.stringify(res, null, 2) + '\n');
  assert.equal(res.nouveau, 117);
  assert.deepEqual(requetes, []);
  assert.deepEqual(res.defauts, []);
  assert.ok(res.proches[0].similarite < .96, 'Deux silhouettes sont quasi identiques : vérifier les dessins, pas leurs titres.');
} finally { await browser.close(); }
