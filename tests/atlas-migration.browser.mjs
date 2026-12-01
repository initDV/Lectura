// Refus atomique d’un shell mélangé, compatibilité des packs et réouverture du projet après mise à jour.
// PLAYWRIGHT_MODULE=playwright node tests/atlas-migration.browser.mjs <ancien/dist> <nouveau/dist> <total>
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { extname, resolve, sep } from 'node:path';
import { encodeWav } from '../src/modules/audio.js';

assert.equal(process.argv.length, 5, 'Indiquer les dossiers des deux builds et le total attendu.');
const [avant, apres] = process.argv.slice(2, 4).map(p => resolve(p));
const ancienSW = await readFile(resolve(avant, 'sw.js'), 'utf8');
const totalAttendu = Number(process.argv[4]);
assert.ok(Number.isSafeInteger(totalAttendu) && totalAttendu >= 1000);
const types = { '.html': 'text/html', '.js': 'text/javascript', '.svg': 'image/svg+xml', '.json': 'application/json',
  '.css': 'text/css', '.woff2': 'font/woff2', '.webmanifest': 'application/manifest+json' };
const prefixe = '/Lectura/';
const cheminPacks = 'src/modules/atlas/paquets/';
const requetesPacks = new Set();
let compterPacks = false;
let racine = avant, coupe = false, shellMelange = false, intrusions = 0;
const serveur = createServer(async (req, res) => {
  const { pathname } = new URL(req.url, 'http://test');
  if (coupe) { res.destroy(); return; }
  if (!pathname.startsWith(prefixe)) { res.writeHead(404).end(); return; }
  const relatif = pathname.slice(prefixe.length) || 'index.html';
  if (compterPacks && relatif.startsWith(cheminPacks)) requetesPacks.add(relatif.slice(cheminPacks.length));
  const fichier = resolve(racine, relatif);
  if (!fichier.startsWith(racine + sep)) { res.writeHead(404).end(); return; }
  try {
    let data = await readFile(fichier);
    if (shellMelange && relatif === 'src/version.js') {
      intrusions++;
      data = Buffer.concat([data, Buffer.from('\n// Octet d’un autre déploiement.\n')]);
    }
    res.writeHead(200, { 'Content-Type': types[extname(fichier)] || 'application/octet-stream', 'Cache-Control': 'no-cache' }).end(data);
  } catch { res.writeHead(404).end(); }
});
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.CHROMIUM });
const texte = 'Voici un atome d’oxygène. La répartition des électrons montre deux couches.';
const titre = 'Projet Atlas témoin';
try {
  await new Promise(r => serveur.listen(0, '0.0.0.0', r));
  const url = `http://127.0.0.1:${serveur.address().port}${prefixe}`;
  const c = await browser.newContext({ viewport: { width: 390, height: 780 }, locale: 'fr-FR' });
  const p = await c.newPage(); p.setDefaultTimeout(15000);
  const btn = name => p.getByRole('button', { name, exact: true });
  await p.goto(url);
  await btn('Passer').click();
  await p.evaluate(async () => {
    await navigator.serviceWorker.ready;
    if (!navigator.serviceWorker.controller) await new Promise(r => navigator.serviceWorker.addEventListener('controllerchange', r, { once: true }));
  });
  await p.locator('textarea.texte').fill(texte);
  const wav = encodeWav(Float32Array.from({ length: 16000 * 14 }, (_, i) => .12 * Math.sin(i * Math.PI * 2 * 200 / 16000)), 16000);
  const importation = p.waitForEvent('filechooser');
  await btn('Importer un fichier audio').click();
  await (await importation).setFiles({ name: 'temoin.wav', mimeType: wav.type, buffer: Buffer.from(await wav.arrayBuffer()) });
  const projetId = await p.evaluate(async ({ texte, titre }) => {
    const { getDraft, getAudio, saveAudio, saveProject, loadSettings, saveSettings } = await import('./src/modules/storage.js');
    const limite = performance.now() + 9000;
    let draft, wav;
    // L’écriture du blob audio peut précéder la sauvegarde automatique de
    // son nom et de sa source. Attendre les deux avant de dupliquer le projet.
    while (!(draft = await getDraft()) || draft.texte !== texte || draft.audio?.source !== 'fichier' ||
      draft.audio.nomFichier !== 'temoin.wav' || !(wav = await getAudio(draft.id))) {
      if (performance.now() > limite) throw Error('Brouillon/WAV avant migration introuvable');
      await new Promise(r => setTimeout(r, 50));
    }
    const id = crypto.randomUUID();
    await saveProject({ ...draft, id, titre, terminal: { ...draft.terminal, taille: 21 } });
    await saveAudio(id, wav);
    await saveSettings({ ...await loadSettings(), titreTerminal: 'témoin de migration' });
    await (await caches.open('lectura-models')).put('./voice-marker', new Response('voix locale témoin'));
    return id;
  }, { texte, titre });
  const etat = () => p.evaluate(async id => {
    const { BUILD } = await import('./src/version.js');
    const { getDraft, getProject, getAudio, loadSettings } = await import('./src/modules/storage.js');
    const [brouillon, projet, reglages, voix] = await Promise.all([getDraft(), getProject(id), loadSettings(), caches.match('./voice-marker')]);
    const sha = async blob => Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256', await blob.arrayBuffer())), o => o.toString(16).padStart(2, '0')).join('');
    return { build: BUILD.split(' · ').at(-1), caches: await caches.keys(), donnees: { brouillon, projet,
      reglage: reglages.titreTerminal, voix: await voix.text(), wavProjet: await sha(await getAudio(id)), wavBrouillon: await sha(await getAudio(brouillon.id)) } };
  }, projetId);
  const depart = await etat();
  // 200 OK ne suffit plus : la nouvelle version refuse les octets d'un autre build.
  // Le témoin est l'ancien précache complet ou un pack explicitement installé.
  const avaitAtlas = await p.evaluate(async () => Boolean(await caches.match(`./src/modules/atlas/paquets/${(await import('./src/modules/atlas/embarque.js')).INDEX_ATLAS}`)));
  if (!avaitAtlas) {
    await p.evaluate(async () => { await (await import('./src/modules/atlas/embarque.js')).installerAtlas(new AbortController().signal, () => {}); });
  }
  const packsEnCache = () => p.evaluate(async ({ cheminPacks }) => {
    const racine = new URL(cheminPacks, location.href).href;
    const lots = (await Promise.all((await caches.keys()).map(async k => (await caches.open(k)).keys()))).flat();
    return Array.from(new Set(lots.filter(r => r.url.startsWith(racine)).map(r => r.url.slice(racine.length))));
  }, { cheminPacks });
  const lotsAnciens = await packsEnCache();
  assert.ok(lotsAnciens.length > 0);
  shellMelange = true; racine = apres;
  await p.evaluate(async () => {
    const r = await navigator.serviceWorker.getRegistration(), actif = r.active;
    const echec = new Promise((ok, ko) => {
      const timer = setTimeout(() => ko(Error('Échec d’installation non confirmé')), 10000);
      r.addEventListener('updatefound', () => {
        const w = r.installing;
        const verifier = () => {
          if (w.state !== 'redundant' && w.state !== 'installed') return;
          clearTimeout(timer);
          if (w.state === 'redundant' && r.active === actif && !r.waiting) ok();
          else ko(Error('Le cache incomplet est devenu disponible'));
        };
        w.addEventListener('statechange', verifier); verifier();
      }, { once: true });
    });
    await Promise.all([r.update(), echec]);
  });
  assert.ok(intrusions > 0);
  if (/^const REV = /mu.test(ancienSW)) {
    const evince = await p.evaluate(async () => {
      const key = './src/version.js';
      const saved = await caches.match(key);
      const keys = await caches.keys();
      const shells = await Promise.all(keys.filter(k => k.startsWith('lectura-v')).map(k => caches.open(k)));
      const touched = [];
      for (const c of shells) if (await c.delete(key)) touched.push(c);
      try { await fetch(key, { cache: 'reload' }); return false; }
      catch { return touched.length === 1; }
      finally { for (const c of touched) await c.put(key, saved.clone()); }
    });
    assert.equal(evince, true, 'Après éviction, le SW actif ne sert pas les octets du nouveau déploiement');
  }
  coupe = true; await c.setOffline(true); await p.reload();
  const sansLot = await etat();
  assert.equal(sansLot.build, depart.build); assert.deepEqual(sansLot.donnees, depart.donnees);
  assert.equal(await p.locator('textarea.texte').inputValue(), texte);
  coupe = false; shellMelange = false; await c.setOffline(false);
  await p.evaluate(async () => { await (await navigator.serviceWorker.getRegistration()).update(); });
  await p.locator('#update-banner').waitFor();
  if (/^const REV = /mu.test(ancienSW)) {
    // Existing tabs can still load lazy modules from the old version.
    const autre = await c.newPage();
    await autre.goto(new URL('index.html#/scene', url).href);
    await autre.locator('textarea.texte').waitFor();
    await btn('Recharger').click();
    await p.getByText(/Ferme les autres fenêtres Lectura/u).waitFor();
    assert.deepEqual((await etat()).donnees, depart.donnees);
    await autre.close();
  }
  await Promise.all([p.waitForEvent('load'), btn('Recharger').click()]);
  const fin = await etat();
  assert.notEqual(fin.build, depart.build); assert.deepEqual(fin.donnees, depart.donnees);
  assert.ok(fin.caches.some(n => n.startsWith('lectura-v') && !depart.caches.includes(n)));
  // Updating the shell never downloads a new Atlas implicitly. Refresh the
  // optional pack explicitly and ensure unchanged hashed resources are reused.
  const lotsAvant = new Set(await packsEnCache());
  assert.ok(lotsAnciens.every(lot => lotsAvant.has(lot)), 'Les anciens lots doivent rester en cache.');
  compterPacks = true;
  const { total, fichiers } = await p.evaluate(async ({ cheminPacks }) => {
    const { INDEX_ATLAS, installerAtlas } = await import('./src/modules/atlas/embarque.js');
    await installerAtlas(new AbortController().signal, () => {});
    const manifest = await (await caches.match(cheminPacks + INDEX_ATLAS)).json();
    const fichiers = [INDEX_ATLAS, ...manifest.lots.flatMap(l => ['calage', 'repertoire', 'dessins'].map(k => l[k].fichier))];
    for (const fichier of fichiers) {
      if (!(await caches.match(cheminPacks + fichier))) throw Error(`Lot hors ligne absent : ${fichier}`);
    }
    return { total: manifest.total, fichiers };
  }, { cheminPacks });
  compterPacks = false;
  assert.equal(total, totalAttendu);
  assert.deepEqual([...requetesPacks].sort(), fichiers.filter(f => !lotsAvant.has(f)).sort());
  console.log(`Atlas : ${fichiers.length - requetesPacks.size} fichiers réutilisés, ${requetesPacks.size} demandés pour le nouveau manifeste.`);
  coupe = true; await c.setOffline(true); await p.reload();
  assert.equal(await p.locator('textarea.texte').inputValue(), texte);
  await p.evaluate(() => { location.hash = '#/projets'; });
  await p.getByRole('button', { name: new RegExp(`^${titre} `) }).click();
  await p.getByText(/• temoin\.wav · /).waitFor();
  await btn('Menu').click(); await btn('Atlas').click(); await btn('Lire').click();
  await p.locator('.stage canvas[data-planche="element-o"]').waitFor();
  await p.evaluate(() => { location.hash = '#/apropos'; });
  await p.getByText('Catalogue Atlas', { exact: true }).click();
  await p.getByLabel('Domaine', { exact: true }).selectOption('Animalier');
  await p.getByText('Fiches : 1–12 / 1000', { exact: true }).waitFor();
  console.log(`${depart.build} → ${fin.build} : installation incomplète refusée, version précédente utilisable hors ligne, puis installation complète.`);
  console.log(`Projet, brouillon, leurs WAV à l’octet, réglage et cache voix conservés. Projet rouvert avec WAV, planche et répertoire animalier hors ligne (${total} fiches).`);
} finally {
  await browser.close(); serveur.closeAllConnections(); await new Promise(r => serveur.close(r));
}
