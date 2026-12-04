// Mobile cold/warm startup behind a shared gzip, rate-limited HTTP server.
// PLAYWRIGHT_MODULE=playwright node tests/scene-demarrage.browser.mjs rapport.json [ancien/dist] dist
import assert from 'node:assert/strict';
import { createServer } from 'node:http';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, extname, resolve, sep } from 'node:path';
import { gzipSync } from 'node:zlib';

const [rapport, ...dossiers] = process.argv.slice(2);
if (!rapport || !dossiers.length) throw Error('Indiquer le rapport JSON et au moins un dossier dist.');
const debit = Number(process.env.ATLAS_OCTETS_SECONDE ?? 125_000);
const latence = Number(process.env.ATLAS_LATENCE_MS ?? 120);
const passages = Number(process.env.ATLAS_PASSAGES ?? 3);
assert.ok(Number.isSafeInteger(debit) && debit >= 20_000 && debit <= 5_000_000);
assert.ok(Number.isSafeInteger(latence) && latence >= 0 && latence <= 1000);
assert.ok(Number.isSafeInteger(passages) && passages >= 1 && passages <= 9);
const prefixe = '/Lectura/';
const mime = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json',
  '.svg': 'image/svg+xml', '.webmanifest': 'application/manifest+json', '.woff2': 'font/woff2',
  '.png': 'image/png', '.ico': 'image/x-icon', '.txt': 'text/plain', '.md': 'text/markdown' };
const atlas = chemin => chemin.startsWith('./src/modules/atlas/paquets/');
async function premierPlateau(p) {
  await p.locator('.stage .char-pane > svg:not(.decor)').waitFor({ state: 'visible' });
  return p.evaluate(async () => {
    await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
    const ressources = performance.getEntriesByType('resource');
    return { ms: Math.round(performance.now()), ressources: ressources.length,
      corpsHttpOctets: ressources.reduce((n, r) => n + (r.transferSize > 0 ? r.encodedBodySize : 0), 0) };
  });
}

async function charger(dossier) {
  const racine = resolve(dossier), sw = await readFile(resolve(racine, 'sw.js'), 'utf8');
  const shell = JSON.parse(sw.match(/^const SHELL = (\[.*\]);$/mu)?.[1]);
  const cache = sw.match(/^const VERSION = '([^']+)';$/mu)?.[1];
  assert.ok(cache?.startsWith('lectura-v') && shell.includes('./') &&  !shell.includes('./sw.js'));
  const fichiers = new Map();
  for (const cle of [...shell, './sw.js']) {
    const chemin = resolve(racine, cle === './' ? 'index.html' : cle);
    assert.ok(cle.startsWith('./') && chemin.startsWith(racine + sep));
    const ext = extname(chemin), brut = await readFile(chemin);
    // Polices WOFF2 et PNG sont déjà compressés ; aucun codec ou modèle HD n’est téléchargé par ce test.
    const gzip = /^(?:\.html|\.js|\.css|\.json|\.svg|\.webmanifest|\.txt|\.md)$/u.test(ext) ? gzipSync(brut) : null;
    fichiers.set(cle, { brut, gzip, type: mime[ext] ?? 'application/octet-stream' });
  }
  const build = fichiers.get('./src/version.js').brut.toString('utf8').match(/BUILD = '([^']+)'/u)?.[1];
  assert.ok(build);
  return { shell, fichiers, cache, build };
}

let distrib, coupe = false, trafic = null;
const actifs = [];
const serveur = createServer((req, res) => {
  if (coupe) { res.destroy(); return; }
  const { pathname } = new URL(req.url, 'http://test/');
  const cle = './' + pathname.slice(prefixe.length);
  const fichier = pathname.startsWith(prefixe) && distrib?.fichiers.get(cle);
  if (!fichier || req.method !== 'GET') { res.writeHead(404).end(); return; }
  const compresser = fichier.gzip && /\bgzip\b/u.test(req.headers['accept-encoding'] ?? '');
  const corps = compresser ? fichier.gzip : fichier.brut;
  const headers = { 'Content-Type': fichier.type, 'Content-Length': corps.length, 'Cache-Control': 'no-cache' };
  if (compresser) headers['Content-Encoding'] = 'gzip';
  actifs.push({ res, corps, headers, debitApres: performance.now() + latence, position: 0, cle, trafic });
});
const pulsation = 40;
// Tous les téléchargements du navigateur et du worker partagent ce budget, sans burst initial.
const pompe = setInterval(() => {
  let budget = Math.floor(debit * pulsation / 1000);
  const maintenant = performance.now();
  for (let i = actifs.length - 1; i >= 0; i--) if (actifs[i].res.destroyed) actifs.splice(i, 1);
  while (budget > 0) {
    const i = actifs.findIndex(x => x.debitApres <= maintenant && !x.res.writableNeedDrain);
    if (i < 0) break;
    const [t] = actifs.splice(i, 1), fin = Math.min(t.position + Math.min(4096, budget), t.corps.length);
    if (!t.position) {
      t.res.writeHead(200, t.headers);
      if (t.trafic) t.trafic.requetes++;
    }
    const n = fin - t.position;
    if (t.trafic) {
      t.trafic.octets += n;
      if (atlas(t.cle)) t.trafic.octetsAtlas += n;
    }
    budget -= n;
    if (fin === t.corps.length) t.res.end(t.corps.subarray(t.position, fin));
    else { t.res.write(t.corps.subarray(t.position, fin)); t.position = fin; actifs.push(t); }
  }
}, pulsation);

let browser;
const mesures = [];
try {
  const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
  browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
  await new Promise(r => serveur.listen(0, '0.0.0.0', r));
  const url = `http://127.0.0.1:${serveur.address().port}${prefixe}`;
  const timeout = Math.max(60_000, Math.ceil(2 * 9_000_000 * 1000 / debit));
  for (const dossier of dossiers) {
    distrib = await charger(dossier);
    const echantillons = [];
    for (let i = 0; i < passages; i++) {
      coupe = false;
      trafic = { requetes: 0, octets: 0, octetsAtlas: 0 };
      const c = await browser.newContext({ viewport: { width: 390, height: 780 }, isMobile: true, hasTouch: true, locale: 'fr-FR' });
      try {
        const p = await c.newPage(); p.setDefaultTimeout(timeout);
        const cdp = await c.newCDPSession(p);
        await cdp.send('Emulation.setCPUThrottlingRate', { rate: Number(process.env.LECTURA_CPU ?? 4) });
        await p.addInitScript(() => {
          if (!navigator.serviceWorker) return;
          navigator.serviceWorker.addEventListener('controllerchange', () => {
            if (navigator.serviceWorker.controller) window.__atlasControle = performance.now();
          }, { once: true });
        });
        await p.goto(url, { waitUntil: 'commit', timeout });
        const fermerTuto = p.getByRole('button', { name: 'Passer', exact: true }).click();
        const premier = await premierPlateau(p);
        await fermerTuto;
        const pret = await p.evaluate(async ({ cache, timeout }) => {
          if (!navigator.serviceWorker.controller) await new Promise((ok, ko) => {
            const timer = setTimeout(() => ko(Error('Installation hors ligne non terminée')), timeout);
            navigator.serviceWorker.addEventListener('controllerchange', () => { clearTimeout(timer); ok(); }, { once: true });
          });
          const ms = window.__atlasControle;
          if (!Number.isFinite(ms)) throw Error('Activation du service worker non mesurée');
          const keys = (await (await caches.open(cache)).keys()).map(r => r.url);
          return { ms, keys, stockage: (await navigator.storage.estimate()).usageDetails?.caches ?? null };
        }, { cache: distrib.cache, timeout });
        for (const cle of distrib.shell) assert.ok(pret.keys.includes(new URL(cle, url).href), `Précache incomplet : ${cle}`);
        const mesure = { premier, activationMs: Number(pret.ms.toFixed(1)), ...trafic, cacheOctetsEstimes: pret.stockage };
        await p.close();
        const chaud = await c.newPage(); chaud.setDefaultTimeout(12000);
        const cdpChaud = await c.newCDPSession(chaud);
        await cdpChaud.send('Emulation.setCPUThrottlingRate', { rate: Number(process.env.LECTURA_CPU ?? 4) });
        const rep = await chaud.goto(url, { waitUntil: 'commit' });
        assert.ok(rep?.fromServiceWorker(), 'Ouverture à chaud depuis le service worker');
        mesure.chaud = await premierPlateau(chaud);
        await chaud.close();
        coupe = true;
        await c.setOffline(true);
        const horsLigne = await c.newPage(); horsLigne.setDefaultTimeout(12000);
        await horsLigne.goto(url, { waitUntil: 'commit' });
        mesure.horsLigne = await premierPlateau(horsLigne);
        if (!distrib.shell.some(f => f.includes('/paquets/'))) assert.equal(mesure.octetsAtlas, 0, 'Aucun paquet Atlas au démarrage');
        echantillons.push(mesure);
        console.log(`${distrib.build.split(' · ').at(-1)} ${i + 1}/${passages} : ${(pret.ms / 1000).toFixed(2)} s, ${mesure.octets} o reçus, premier plateau ${premier.ms} ms, chaud ${mesure.chaud.ms} ms, hors ligne OK.`);
      } finally { await c.close(); }
    }
    const valeurs = echantillons.map(e => e.activationMs).sort((a, b) => a - b), k = Math.floor(valeurs.length / 2);
    const octets = (fichiers) => fichiers.reduce((n, f) => n + distrib.fichiers.get(f).brut.length, 0);
    mesures.push({ build: distrib.build, cache: distrib.cache, fichiersPrecache: distrib.shell.length,
      precacheOctetsDecodes: octets(distrib.shell), atlasOctetsDecodes: octets(distrib.shell.filter(atlas)),
      activationMedianeMs: valeurs.length % 2 ? valeurs[k] : Number(((valeurs[k - 1] + valeurs[k]) / 2).toFixed(1)), echantillons });
  }
  await mkdir(dirname(rapport), { recursive: true });
  await writeFile(rapport, JSON.stringify({ chromium: browser.version(), debitOctetsSeconde: debit, latenceParRequeteMs: latence, passages,
    cpu: Number(process.env.LECTURA_CPU ?? 4), methode: '390×780, profil neuf ; gzip et débit partagé SW/page ; début de navigation → SVG visible + 2 rAF, puis contrôle SW ; corps HTTP sans en-têtes. Même scène à chaud, puis redémarrage hors ligne.', mesures }, null, 2) + '\n');
} finally {
  clearInterval(pompe);
  await browser?.close(); serveur.closeAllConnections(); await new Promise(r => serveur.close(r));
}
