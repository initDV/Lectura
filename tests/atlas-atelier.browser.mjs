// Revue éditoriale hors ligne : texte non tronqué et recherche de silhouettes proches.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-atelier.browser.mjs [rapport.json]
import assert from 'node:assert/strict';
import { readFile, writeFile } from 'node:fs/promises';
import { ajoutsAttendus, inventaireAtelier } from './fixtures/atlas-inventaire.mjs';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';

const catalogue = await chargerCatalogue(chemin => readFile(new URL(`../src/modules/atlas/${chemin}`, import.meta.url), 'utf8'));
const bandes = new Set(['Tech', 'Mathématiques']);
const serie01 = Object.entries(inventaireAtelier.lots).filter(([n])=>n.endsWith('-01.json')).reduce((s,[,n])=>s+n,0);
const corpus = catalogue.flatMap(({ id, svg, classement },i) => bandes.has(classement[0])
  ? [{ id, svg, testerCadre: i >= inventaireAtelier.historique + serie01 }] : []);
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
    for (const { id, svg, testerCadre } of fiches) {
      const nouveau = id.startsWith('atelier-');
      const xml = parser.parseFromString(svg, 'image/svg+xml');
      if (xml.documentElement.localName !== 'svg' || xml.querySelector('parsererror')) throw Error(`XML ${id}`);
      const root = xml.documentElement;
      if (nouveau) {
        zone.replaceChildren(root.cloneNode(true));
        const dessin = zone.firstElementChild;
        dessin.setAttribute('width', '320');
        dessin.setAttribute('height', '189');
        const cadre = dessin.querySelector('g#diagramme').getBBox();
        if (testerCadre && (cadre.x < 15 || cadre.y < 57 || cadre.x+cadre.width > 405 || cadre.y+cadre.height > 206)) {
          defauts.push({ id, debordement: [cadre.x, cadre.y, cadre.width, cadre.height] });
        }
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
        const pixels = ctx.getImageData(0, 0, w, h).data, mask = new Uint32Array(Math.ceil(w*h/32));
        const sections = new Uint16Array(16);
        let traits = 0;
        for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
          const i = y*w+x;
          if (pixels[i*4+3] <= 75) continue;
          mask[i >>> 5] |= 1 << (i & 31);
          sections[Math.floor(4*y/h)*4+Math.floor(4*x/w)]++;
          traits++;
        }
        if (nouveau && traits < 25) defauts.push({ id, dessin: 'presque vide' });
        silhouettes.push({ id, nouveau, mask, sections, traits });
      } finally { URL.revokeObjectURL(url); }
    }
    const pop = mot => {
      mot -= (mot >>> 1) & 0x55555555;
      mot = (mot & 0x33333333) + ((mot >>> 2) & 0x33333333);
      return Math.imul((mot+(mot>>>4)) & 0x0f0f0f0f, 0x01010101) >>> 24;
    };
    // Conserver les 15 vrais voisins, sans stocker N² résultats. Le minimum
    // de pixels d’encre par section borne l’intersection de cette section.
    const proches = [];
    let paires = 0, comparees = 0;
    for (let i = 0; i < silhouettes.length; i++) {
      const a = silhouettes[i];
      for (let j = i+1; j < silhouettes.length; j++) {
        const b = silhouettes[j];
        if (!a.nouveau && !b.nouveau) continue;
        const somme = a.traits+b.traits;
        if (!somme) continue;
        paires++;
        const borne = proches.length < 15 ? 0 : proches.at(-1).similarite;
        let maxInter = 0;
        for (let c = 0; c < a.sections.length; c++) maxInter += Math.min(a.sections[c], b.sections[c]);
        if (maxInter/(somme-maxInter) < borne) continue;
        comparees++;
        let inter = 0;
        for (let x = 0; x < a.mask.length; x++) inter += pop(a.mask[x] & b.mask[x]);
        const similarite = inter/(somme-inter);
        if (proches.length < 15 || similarite > borne) {
          proches.push({ a: a.id, b: b.id, similarite });
          proches.sort((a,b)=>b.similarite-a.similarite);
          if (proches.length > 15) proches.pop();
        }
      }
    }
    return { nouveau: silhouettes.filter(s=>s.nouveau).length, corpus: fiches.length, paires, comparees, defauts, proches };
  }, corpus);
  console.log(JSON.stringify(res, null, 2));
  if (process.argv[2]) await writeFile(process.argv[2], JSON.stringify(res, null, 2) + '\n');
  assert.equal(res.nouveau, ajoutsAttendus);
  assert.deepEqual(requetes, []);
  assert.deepEqual(res.defauts, []);
  assert.ok(res.proches[0].similarite < .96, 'Deux silhouettes sont quasi identiques : vérifier les dessins, pas leurs titres.');
} finally { await browser.close(); }
