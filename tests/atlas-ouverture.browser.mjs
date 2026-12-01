// Mesure du répertoire réel, déjà installé puis rechargé hors ligne.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-ouverture.browser.mjs <rapport.json>
import assert from 'node:assert/strict';
import { mkdir, writeFile } from 'node:fs/promises';
import { arch, cpus } from 'node:os';
import { dirname } from 'node:path';

const out = process.argv[2], base = new URL(process.env.LECTURA_URL || 'http://127.0.0.1:4319/');
if (!out) throw Error('Indiquer le chemin du fichier JSON de mesures.');
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
const series = [];
try {
  const context = await browser.newContext({ viewport: { width: 390, height: 780 }, locale: 'fr-FR' });
  const initial = await context.newPage();
  await initial.goto(base.href);
  await initial.getByRole('button', { name: 'Passer', exact: true }).click();
  const version = await initial.evaluate(async () => {
    await navigator.serviceWorker.ready;
    if (!navigator.serviceWorker.controller) await new Promise((resolve, reject) => {
      const timer = setTimeout(() => reject(Error('Service worker sans contrôle')), 10000);
      navigator.serviceWorker.addEventListener('controllerchange', () => { clearTimeout(timer); resolve(); }, { once: true });
    });
    return (await import('./src/version.js')).BUILD;
  });
  await initial.evaluate(() => { location.hash = '#/apropos'; });
  await initial.getByRole('button', { name: 'Télécharger l’Atlas hors ligne' }).click();
  await initial.getByText('L’Atlas est disponible hors ligne.', { exact: true }).waitFor({ timeout: 90000 });
  await initial.close();
  await context.setOffline(true);
  for (const cpu of [1, 4]) {
    const echantillons = [];
    for (let i = 0; i < 5; i++) {
      const p = await context.newPage();
      try {
        const session = await context.newCDPSession(p);
        await session.send('Emulation.setCPUThrottlingRate', { rate: cpu });
        const page = await p.goto(new URL('#/apropos', base).href);
        assert.ok(page?.fromServiceWorker(), 'Ouverture depuis le service worker, réseau coupé');
        await p.getByText('Catalogue Atlas', { exact: true }).waitFor();
        const mesures = await p.evaluate(async () => {
          const nom = 'Catalogue Atlas';
          const summary = [...document.querySelectorAll('summary')].find(s => s.textContent === nom);
          const details = summary.closest('details');
          const jsons = () => performance.getEntriesByType('resource').filter(r => /\/atlas\/.*\.json$/u.test(r.name));
          if (details.open || jsons().length) throw Error('Le catalogue était déjà chargé dans le document.');
          const apresRendu = () => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
          const ligne = '[data-atlas="resultats"] > [data-fiche]';
          const premierePage = new Promise((resolve, reject) => {
            const observer = new window.MutationObserver(() => {
              if (details.querySelectorAll(ligne).length !== 12) return;
              observer.disconnect(); clearTimeout(chrono); resolve();
            });
            const chrono = setTimeout(() => { observer.disconnect(); reject(Error('Pas de première page du répertoire')); }, 15000);
            observer.observe(details, { childList: true, subtree: true });
          });
          const debut = performance.now();
          summary.click();
          await premierePage;
          await apresRendu();
          const ouvertureMs = performance.now() - debut;
          if (details.querySelector(ligne).getBoundingClientRect().height <= 0) throw Error('Première fiche non mise en page');
          const fichiers = jsons().map(({ name, decodedBodySize }) => ({ fichier: name.split('/atlas/').at(-1), decodedBodySize }));
          const champ = details.querySelector('input[type=search]');
          const recherche = performance.now();
          champ.value = 'python regius';
          champ.dispatchEvent(new window.Event('input', { bubbles: true }));
          await apresRendu();
          const filtrageMs = performance.now() - recherche;
          const fiches = [...details.querySelectorAll(ligne)].map(v => v.dataset.fiche);
          return { ouvertureMs, filtrageMs, fichiers, fiches };
        });
        assert.deepEqual(mesures.fiches, ['animal-python-royal']);
        assert.ok(mesures.fichiers.some(f => /^paquets\/index-/u.test(f.fichier)));
        assert.ok(mesures.fichiers.some(f => /^paquets\/repertoire-/u.test(f.fichier)));
        assert.ok(mesures.fichiers.every(f => /^paquets\/(?:index|repertoire)-[a-f0-9]{16}\.json$/u.test(f.fichier)),
          'Ni dessins ni calage ni fichiers sources à l’ouverture du répertoire');
        echantillons.push(mesures);
      } finally {
        await p.close();
      }
    }
    const mediane = cle => Number(echantillons.map(e => e[cle]).sort((a, b) => a - b)[2].toFixed(1));
    series.push({ ralentissementCPU: cpu, ouvertureMedianeMs: mediane('ouvertureMs'), filtreMedianeMs: mediane('filtrageMs'), echantillons });
    console.log(`Chromium hors ligne, CPU ×${cpu} : ouverture ${mediane('ouvertureMs')} ms, filtre ${mediane('filtrageMs')} ms (médianes de 5).`);
  }
  await mkdir(dirname(out), { recursive: true });
  await writeFile(out, JSON.stringify({ build: version, chromium: browser.version(), machine: { arch: arch(), cpu: cpus()[0]?.model },
    methode: '390×780 ; rechargement hors ligne, 5 nouveaux documents par série ; clic puis 2 rAF après la première page ; filtre de l’index déjà chargé', series }, null, 2) + '\n');
} finally {
  await browser.close();
}
