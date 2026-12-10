// Mesure du répertoire réel, déjà installé puis rechargé hors ligne.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-ouverture.browser.mjs <rapport.json>
import assert from 'node:assert/strict';
import { mkdir, writeFile } from 'node:fs/promises';
import { createServer, request } from 'node:http';
import { arch, cpus } from 'node:os';
import { dirname } from 'node:path';

const out = process.argv[2], amont = new URL(process.env.LECTURA_URL || 'http://127.0.0.1:4319/');
if (!out) throw Error('Indiquer le chemin du fichier JSON de mesures.');
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
const series = [];
let couper = false;
// Le réseau doit aussi être coupé pour les requêtes initiées par le service worker.
const relais = createServer((req, res) => {
  if (couper) { res.destroy(); return; }
  const { pathname, search } = new URL(req.url, 'http://test/');
  const r = request(new URL(`.${pathname}${search}`, amont), rep => { res.writeHead(rep.statusCode, rep.headers); rep.pipe(res); });
  r.on('error', () => res.destroy());
  res.on('close', () => r.destroy());
  r.end();
});
try {
  await new Promise(r => relais.listen(0, '0.0.0.0', r));
  const base = new URL(`http://127.0.0.1:${relais.address().port}/`);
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
  const comptePaquets = () => initial.evaluate(async () => (await Promise.all((await caches.keys()).map(async k => (await caches.open(k)).keys())))
    .flat().filter(r => r.url.includes('/src/modules/atlas/paquets/')).length);
  assert.equal(await comptePaquets(), 0, 'Ni manifeste ni données Atlas dans le précache');
  const bouton = name => initial.getByRole('button', { name, exact: true });
  couper = true;
  await context.setOffline(true);
  await initial.reload();
  await initial.locator('textarea.texte').fill('Voici l’atome d’oxygène. Les électrons se répartissent sur deux couches. '.repeat(3).trim());
  await bouton('Menu').click(); await bouton('Atlas').click();
  await bouton('Menu').click(); await bouton('Aperçu sans son').click();
  await bouton('Pause').waitFor();
  await initial.getByText(/Certaines planches Atlas sont indisponibles/u).waitFor();
  await initial.locator('.stage-atlas .term-body .term-line').first().waitFor();
  assert.equal(await initial.locator('.stage-atlas canvas').isVisible(), false);
  await bouton('Arrêter').click();
  assert.equal(await comptePaquets(), 0);
  await initial.evaluate(() => { location.hash = '#/apropos'; });
  await bouton('Télécharger l’Atlas hors ligne').waitFor();
  couper = false;
  await context.setOffline(false);
  await initial.evaluate(async () => {
    const a = new AbortController(), { installerAtlas } = await import('./src/modules/atlas/embarque.js');
    try { await installerAtlas(a.signal, n => { if (n >= 14) a.abort(); }); }
    catch (e) { if (!a.signal.aborted) throw e; }
  });
  const partiel = await comptePaquets();
  const totalPaquets = await initial.evaluate(async () => {
    const { INDEX_ATLAS } = await import('./src/modules/atlas/embarque.js');
    const m = await (await caches.match(`./src/modules/atlas/paquets/${INDEX_ATLAS}`)).json();
    return 1 + 3 * m.lots.length;
  });
  assert.ok(partiel >= 14 && partiel < totalPaquets, `Téléchargement interrompu : ${partiel}/${totalPaquets} fichiers`);
  const dejaRecus = await initial.evaluate(async () => (await (await caches.open('lectura-atlas-packs')).keys()).map(r => r.url));
  await initial.evaluate(() => { performance.setResourceTimingBufferSize(2048); performance.clearResourceTimings(); });
  await initial.getByRole('button', { name: 'Télécharger l’Atlas hors ligne' }).click();
  await initial.getByText('L’Atlas complet, dessins inclus, est disponible hors ligne.', { exact: true }).waitFor({ timeout: 120000 });
  const redemandes = await initial.evaluate(urls => performance.getEntriesByType('resource').filter(r => urls.includes(r.name)).map(r => r.name), dejaRecus);
  assert.deepEqual(redemandes, [], 'Les lots conservés ne sont pas retéléchargés à la reprise');
  console.log(`Installation sans packs, repli texte hors ligne et téléchargement repris depuis ${partiel} fichiers validés.`);
  await initial.close();
  couper = true;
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
  relais.closeAllConnections();
  await new Promise(r => relais.close(r));
}
