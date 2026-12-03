// VERSION, SHELL and REV are fixed by tools/build.mjs. A shell is never updated
// with bytes belonging to another build, even when Pages has already deployed it.
const VERSION = 'lectura-dev';
const SHELL = ['./', './index.html', './offline.html', './manifest.webmanifest'];
const REV = {};
const MODELS = 'lectura-models';
const ATLAS = 'lectura-atlas-packs';
const CATALOGUES_SVG = 'lectura-atlas-svg';
const PACK = /^src\/modules\/atlas\/paquets\/(?:index|calage|repertoire|dessins)-([a-f0-9]{16})\.json$/u;
const CATALOGUE_SVG = /^src\/modules\/atlas\/catalogues-svg\/catalogue-\d{3}-([a-f0-9]{16})\.svg$/u;
const scope = self.registration.scope;
const versionUrls = new Map(Object.entries(REV).map(([f, sha]) => [new URL(f, scope).href, sha]));
const scopePath = new URL(scope).pathname;

self.addEventListener('install', e => {
  if (!Object.keys(REV).length) return; // checkout served directly: no incomplete offline installation
  e.waitUntil((async () => {
    const c = await caches.open(VERSION);
    try {
      for (let i = 0; i < SHELL.length; i += 12) {
        const results = await Promise.allSettled(SHELL.slice(i, i + 12).map(async f => {
          const url = new URL(f, scope).href;
          const res = await fetch(url, { cache: 'no-cache' });
          if (!REV[f] || !await correspond(res, REV[f])) throw Error(`Lectura : fichier d’une autre version (${f}).`);
          await c.put(url, res);
        }));
        const erreur = results.find(x => x.status === 'rejected');
        if (erreur) throw erreur.reason;
      }
    } catch (err) {
      await caches.delete(VERSION);
      throw err;
    }
  })());
});

self.addEventListener('activate', e => {
  if (!Object.keys(REV).length) return;
  e.waitUntil((async () => {
    // The old all-in-one cache can contain an already downloaded Atlas. Preserve
    // it under the same hash; do not copy its large bodies or block the next launch.
    const old = (await caches.keys()).filter(k => k.startsWith('lectura-v') && k !== VERSION);
    for (const name of old) {
      const cache = await caches.open(name), requests = await cache.keys();
      if (requests.some(r => r.url.startsWith(scope) && PACK.test(new URL(r.url).pathname.slice(scopePath.length)))) continue;
      if (requests.every(r => r.url.startsWith(scope))) await caches.delete(name);
    }
    await nettoyerCataloguesSvg();
    await self.clients.claim();
  })());
});

self.addEventListener('message', e => {
  if (e.data !== 'SKIP_WAITING') return;
  e.waitUntil((async () => {
    // An existing document can still import modules on demand. Don't change
    // controllers underneath another tab (or installed window) with a live scene.
    const tabs = (await self.clients.matchAll({ type: 'window', includeUncontrolled: true })).filter(client => {
      const path = new URL(client.url).pathname;
      return path === scopePath || path === scopePath + 'index.html';
    });
    if (tabs.some(tab => tab.id !== e.source?.id)) e.source?.postMessage('UPDATE_BLOCKED');
    else await self.skipWaiting();
  })());
});

self.addEventListener('fetch', e => {
  const r = e.request, u = new URL(r.url);
  if (!Object.keys(REV).length || r.method !== 'GET' || !u.href.startsWith(scope) || r.headers.has('range')) return;
  const f = u.pathname.slice(scopePath.length), pack = PACK.exec(f), catalogueSvg = CATALOGUE_SVG.exec(f);
  if (pack) return e.respondWith(immutable(r, ATLAS, pack[1]));
  if (catalogueSvg) return e.respondWith(immutable(r, CATALOGUES_SVG, catalogueSvg[1]));
  if (f.startsWith('models/') && f !== 'models/index.json') return e.respondWith(immutable(r, MODELS, null));
  // No fallback from /app/ (downloads) or /privacy/ to the interactive app.
  const key = r.mode === 'navigate' ? `${u.origin}${u.pathname}` : u.href;
  const sha = versionUrls.get(key);
  if (sha) e.respondWith(shellResponse(r, key, sha));
});

async function nettoyerCataloguesSvg() {
  try {
    const shell = await caches.open(VERSION);
    const index = await shell.match(new URL('./src/modules/atlas/catalogues-svg/index.json', scope).href);
    if (!index) return;
    const manifeste = await index.json();
    const aGarder = new Set((manifeste.catalogues ?? []).map(({ fichier }) => fichier)
      .filter(fichier => /^catalogue-\d{3}-[a-f0-9]{16}\.svg$/u.test(fichier))
      .map(fichier => new URL(`./src/modules/atlas/catalogues-svg/${fichier}`, scope).href));
    const cache = await caches.open(CATALOGUES_SVG);
    for (const requete of await cache.keys()) {
      const chemin = new URL(requete.url).pathname.slice(scopePath.length);
      if (requete.url.startsWith(scope) && CATALOGUE_SVG.test(chemin) && !aGarder.has(requete.url)) await cache.delete(requete);
    }
  } catch { /* Le nettoyage du cache obsolète ne doit pas empêcher le démarrage hors ligne. */ }
}

async function shellResponse(r, key, stamp) {
  const cache = await caches.open(VERSION);
  const saved = await cache.match(key);
  if (saved) return saved;
  // An evicted entry can be restored, but only from the very same build.
  try {
    const res = await fetch(r, { cache: 'no-cache', signal: globalThis.AbortSignal?.timeout?.(8000) });
    if (await correspond(res, stamp)) {
      await cache.put(key, res.clone()).catch(() => {});
      return res;
    }
  } catch { /* offline or mismatched deployment */ }
  return r.mode === 'navigate' ? (await cache.match(new URL('./offline.html', scope))) || Response.error() : Response.error();
}

async function correspond(res, stamp) {
  if (!res?.ok || res.status !== 200 || res.redirected) return false;
  if (!stamp) return true;
  const bytes = await crypto.subtle.digest('SHA-256', await res.clone().arrayBuffer());
  const hex = Array.from(new Uint8Array(bytes), n => n.toString(16).padStart(2, '0')).join('');
  return hex.startsWith(stamp);
}

async function immutable(r, name, stamp) {
  const cache = await caches.open(name);
  const hit = await cache.match(r);
  if (hit) return hit;
  if (stamp) {
    // Atlas packs from a legacy shell remain usable at their exact hashed URL.
    const previous = await caches.match(r);
    if (previous) return previous;
  }
  const res = await fetch(r);
  if (!await correspond(res, stamp)) return res.ok ? Response.error() : res;
  await cache.put(r, res.clone()).catch(() => {});
  return res;
}
