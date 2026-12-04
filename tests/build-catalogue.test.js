import { execFileSync } from 'node:child_process';
import { cpSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { expect, it } from 'vitest';
import { createHash } from 'node:crypto';
import { gunzipSync } from 'node:zlib';
import { amorce, chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { plierRecherche } from '../src/modules/atlas/format.js';
import { assemblerCatalogueComplet } from '../src/modules/atlas/catalogue-svg.js';
import { totalAttendu, totalEditorialAttendu } from './fixtures/atlas-inventaire.mjs';
import { VISAGES } from '../src/modules/aicha/visages.js';
import { CANAUX, CLIPS } from '../src/modules/aicha/motion-clips.js';

const racine = fileURLToPath(new URL('../', import.meta.url));
const liste = ['aicha', 'charlotte', 'doriane', 'monique', 'prisca', 'robot_lectura', 'robot_rouge'];
const normaliserTexteSvg = texte => texte.toLocaleLowerCase('fr').normalize('NFD').replace(/\p{M}/gu, '')
  .replace(/[^\p{L}\p{N}]+/gu, ' ').trim().replace(/\s+/gu, ' ');
const decoderXml = texte => texte.replace(/&amp;/gu, '&').replace(/&lt;/gu, '<').replace(/&gt;/gu, '>')
  .replace(/&quot;/gu, '"').replace(/&apos;/gu, "'")
  .replace(/&#(\d+);/gu, (_, code) => String.fromCodePoint(Number(code)))
  .replace(/&#x([\da-f]+);/giu, (_, code) => String.fromCodePoint(Number.parseInt(code, 16)));

it('garde les gestes HOLO Android visibles et leurs surbrillances dans la zone annoncée', () => {
  const dossier = join(racine, 'android/atlas-hologrammes');
  const manifeste = JSON.parse(readFileSync(join(dossier, 'index.json'), 'utf8'));
  const fiches = JSON.parse(readFileSync(join(dossier, 'fiches.json'), 'utf8'));
  expect(manifeste.total).toBe(fiches.length);
  expect(manifeste.fiches).toEqual(fiches.map(({ id }) => id));
  expect(new Set(manifeste.fiches).size).toBe(fiches.length);
  for (const fiche of fiches) {
    const svg = readFileSync(join(dossier, 'dessins', `${fiche.id}.svg`), 'utf8');
    expect(svg).toMatch(/^<svg\b/u);
    expect(svg).toContain('viewBox="0 0 420 248"');
    expect(svg).not.toMatch(/<script|<foreignObject|\bhref\s*=|url\(\s*https?:/iu);
    const labels = [...svg.matchAll(/<text\b([^>]*)>([\s\S]*?)<\/text>/gu)].map(([, attributs, contenu]) => ({
      x: Number(attributs.match(/\bx="([\d.-]+)"/u)?.[1]), y: Number(attributs.match(/\by="([\d.-]+)"/u)?.[1]),
      texte: normaliserTexteSvg(decoderXml(contenu.replace(/<[^>]*>/gu, ''))),
    })).filter(({ x, y, texte }) => Number.isFinite(x) && Number.isFinite(y) && texte);
    const visible = labels.map(({ texte }) => texte).join(' ');
    expect(fiche.scenario.length, fiche.id).toBeGreaterThan(0);
    for (const { mots, zone, trajet } of fiche.scenario) {
      expect(zone, `${fiche.id}: ${mots}`).toHaveLength(4);
      const [x, y, largeur, hauteur] = zone;
      expect([x, y, largeur, hauteur].every(Number.isFinite)).toBe(true);
      expect(x).toBeGreaterThanOrEqual(0); expect(y).toBeGreaterThanOrEqual(0);
      expect(largeur).toBeGreaterThan(0); expect(hauteur).toBeGreaterThan(0);
      expect(x + largeur).toBeLessThanOrEqual(420); expect(y + hauteur).toBeLessThanOrEqual(248);
      const labelsDansZone = labels.filter(({ x: tx, y: ty }) => tx >= x - 2 && tx <= x + largeur + 2 && ty >= y - 11 && ty <= y + hauteur + 2);
      expect(labelsDansZone.length, `${fiche.id}: zone sans libellé visible — ${mots}`).toBeGreaterThan(0);
      const variantes = mots.split('|').map(normaliserTexteSvg).filter(Boolean);
      expect(variantes.some(phrase => visible.includes(phrase)), `${fiche.id}: déclencheur absent du SVG — ${mots}`).toBe(true);
      if (trajet) {
        expect(trajet.length % 2, `${fiche.id}: trajet impair — ${mots}`).toBe(0);
        for (let i = 0; i < trajet.length; i += 2) {
          expect(trajet[i]).toBeGreaterThanOrEqual(x); expect(trajet[i]).toBeLessThanOrEqual(x + largeur);
          expect(trajet[i + 1]).toBeGreaterThanOrEqual(y); expect(trajet[i + 1]).toBeLessThanOrEqual(y + hauteur);
        }
      }
    }
  }
});

it('livre exactement le même catalogue en PWA et dans les assets natifs, même en présence d’un dessin non indexé', async () => {
  const dossier = mkdtempSync(join(tmpdir(), 'lectura-catalogue-'));
  const bytes = (p) => readFileSync(join(dossier, p));
  const lire = (p) => JSON.parse(bytes(p));
  const node = (...args) => execFileSync(process.execPath, args, { cwd: dossier, encoding: 'utf8' });
  try {
    for (const fichier of ['tools/build.mjs', 'tools/atlas-paquets.mjs', 'tools/atlas-svg-metadata.mjs', 'tools/character-catalogue.mjs', 'tools/fetch_voice.mjs', 'android/assets.mjs', 'android/atlas-assets.mjs', 'android/data', 'android/atlas-hologrammes',
      'android/AndroidManifest.xml', 'package.json', 'index.html', 'offline.html', 'manifest.webmanifest', 'sw.js', 'LICENSE', 'THIRD_PARTY_LICENSES.md', 'src', 'characters',
      'data', 'icons', 'fonts', 'app', 'privacy', 'robots.txt', 'sitemap.xml', 'google121a4ae782cb28f.html']) {
      const dest = join(dossier, fichier);
      mkdirSync(dirname(dest), { recursive: true });
      cpSync(join(racine, fichier), dest, { recursive: true });
    }
    const index = bytes('characters/index.json');
    expect(JSON.parse(index).personnages).toEqual(liste);
    const figurant = { ...lire('characters/aicha.json'), id: 'figurant', nom: 'Figurant', svg: 'figurant.svg' };
    writeFileSync(join(dossier, 'characters/figurant.json'), JSON.stringify(figurant));
    cpSync(join(dossier, 'characters/aicha.svg'), join(dossier, 'characters/figurant.svg'));
    mkdirSync(join(dossier, 'assets/characters'), { recursive: true });
    writeFileSync(join(dossier, 'assets/characters/ancien.svg'), '<svg/>'); // stale native staging directory

    const sortie = node('tools/build.mjs');
    expect(Number(sortie.match(/polices : (\d+) o gzip/)[1])).toBeLessThan(320 * 1024);
    node('android/assets.mjs', 'assets', 'res');
    const nativeVersion = bytes('android/AndroidManifest.xml').toString().match(/android:versionName="([^"]+)"/)[1];
    expect(lire('assets/version.json').version).toBe(nativeVersion);
    const landing = bytes('dist/app/index.html').toString(), releaseBase = `https://github.com/initDV/Lectura/releases/download/v${nativeVersion}/`;
    expect([...landing.matchAll(/https:\/\/github\.com\/initDV\/Lectura\/releases\/download\/[^"]+/g)].map(([href]) => href)).toEqual([
      `${releaseBase}Lectura.apk`, `${releaseBase}Lectura.apk`, `${releaseBase}Lectura-v${nativeVersion}-android.zip`,
    ]);
    expect(bytes('dist/src/version.js').toString()).toContain(`VERSION = '${lire('package.json').version}'`);
    expect(bytes('characters/index.json').equals(index)).toBe(true);
    const attendus = ['index.json'];
    for (const id of liste) {
      const nom = `${id}.json`, def = lire(`characters/${nom}`);
      attendus.push(...[nom, def.svg, def.svgScene].filter(Boolean));
    }
    attendus.sort();
    expect(attendus).toHaveLength(16);
    expect(attendus).toContain('robot_lectura_scene.svg');
    for (const dest of ['dist/characters', 'assets/characters']) {
      expect(readdirSync(join(dossier, dest)).sort()).toEqual(attendus);
      for (const f of attendus) expect(bytes(`${dest}/${f}`).equals(bytes(`characters/${f}`)), `${dest}/${f}`).toBe(true);
    }
    const precache = JSON.parse(bytes('dist/sw.js').toString().match(/const SHELL = (\[[^\]]*\]);/)[1]);
    const svgRoot = 'src/modules/atlas/catalogues-svg';
    const svgIndex = lire(`dist/${svgRoot}/index.json`);
    expect(svgIndex).toMatchObject({ format: 1, total: 70_000, parCatalogue: 1_000 });
    expect(svgIndex.catalogues).toHaveLength(70);
    expect(readdirSync(join(dossier, `dist/${svgRoot}`)).sort()).toEqual(['index.json', ...svgIndex.catalogues.map(({ fichier }) => fichier)].sort());
    expect(svgIndex.catalogues.every(({ numero, sha256, fichier }) => fichier === `catalogue-${String(numero).padStart(3, '0')}-${sha256.slice(0, 16)}.svg`)).toBe(true);
    expect(precache).toContain(`./${svgRoot}/index.json`);
    expect(precache.filter(url => url.startsWith(`./${svgRoot}/`) && url.endsWith('.svg'))).toEqual([]);
    const serviceWorker = bytes('dist/sw.js').toString();
    expect(serviceWorker).toContain("const CATALOGUES_SVG = 'lectura-atlas-svg';");
    expect(serviceWorker).toContain('immutable(r, CATALOGUES_SVG, catalogueSvg[1])');
    expect(precache.filter((url) => url.startsWith('./characters/')).map((url) => url.slice('./characters/'.length)).sort()).toEqual(attendus);
    expect(precache).toEqual(expect.arrayContaining(['./src/modules/aicha/stage.js', './src/modules/aicha/visages.js', './src/modules/aicha/humeurs.js',
      './data/fond-atlas.svg', './src/modules/atlas/calage.js', './src/modules/atlas/projection.js', './src/modules/atlas/embarque.js',
      './src/modules/atlas/reseau-local.js', './src/modules/atlas/scenarios.js', './src/modules/atlas/gestes.js', './src/modules/atlas/condensation.js']));
    expect(readdirSync(join(dossier, 'dist'))).not.toContain('atlas');
    expect(readdirSync(join(dossier, 'dist'))).not.toContain('atlas-hologrammes');
    const parcours = (root, prefix = '') => readdirSync(root, { withFileTypes: true }).flatMap(entry => {
      const path = prefix ? `${prefix}/${entry.name}` : entry.name;
      return entry.isDirectory() ? parcours(join(root, entry.name), path) : [path];
    });
    expect(parcours(join(dossier, 'dist')).some(path => path.includes('atlas-hologrammes') || path.includes('android-holo-'))).toBe(false);
    expect(readdirSync(join(dossier, 'assets'))).toContain('atlas-hologrammes');
    const holoManifest = lire('android/atlas-hologrammes/index.json'), holoCards = lire('android/atlas-hologrammes/fiches.json');
    const holo = lire('assets/atlas-hologrammes/index.json'), holoRoot = 'assets/atlas-hologrammes';
    expect(holoCards).toHaveLength(40);
    expect(holoManifest.fiches).toEqual(holoCards.map(({ id }) => id));
    expect(holoManifest.total).toBe(holoCards.length);
    expect(holo.ids).toEqual(holoManifest.fiches);
    expect(holo.total).toBe(holoCards.length);
    const holoFiles = ['index.json', ...holoCards.map(({ id }) => `${id}.svg`),
      ...holo.lots.flatMap(lot => [lot.calage.fichier, lot.repertoire.fichier])].sort();
    expect(readdirSync(join(dossier, holoRoot)).sort()).toEqual(holoFiles);
    for (const kind of ['calage', 'repertoire']) {
      const rows = holo.lots.flatMap(lot => {
        const { fichier, octets, sha256 } = lot[kind], raw = bytes(`${holoRoot}/${fichier}`);
        expect(raw.length).toBe(octets);
        expect(createHash('sha256').update(raw).digest('hex')).toBe(sha256);
        return JSON.parse(raw.toString()).fiches;
      });
      expect(rows.map(({ id }) => id)).toEqual(holo.ids);
    }
    for (const { id } of holoCards) expect(bytes(`${holoRoot}/${id}.svg`).equals(bytes(`android/atlas-hologrammes/dessins/${id}.svg`))).toBe(true);
    const base = await chargerCatalogue(p => lire(`src/modules/atlas/${p}`));
    const indexSvgSource = lire('src/modules/atlas/catalogues-svg/index.json');
    const metadataSvg = JSON.parse(gunzipSync(bytes('src/modules/atlas/catalogues-svg/fiches.json.gz')).toString('utf8'));
    const catalogue = assemblerCatalogueComplet(base, indexSvgSource, metadataSvg);
    expect(base).toHaveLength(totalEditorialAttendu);
    const atlas = lire('assets/atlas/index.json'), webRoot = 'src/modules/atlas/paquets';
    const embed = bytes('dist/src/modules/atlas/embarque.js').toString();
    const fileIndex = embed.match(/const INDEX_ATLAS = '(index-[a-f0-9]{16}\.json)';/u)[1];
    const indexWeb = lire(`dist/${webRoot}/${fileIndex}`);
    expect(fileIndex).toBe(`index-${createHash('sha256').update(bytes(`dist/${webRoot}/${fileIndex}`)).digest('hex').slice(0,16)}.json`);
    const fichiersWeb = [`./${webRoot}/${fileIndex}`], fichiersAndroid = ['index.json'];
    const importer = (index, type, root, noter) => index.lots.flatMap(lot => {
      const { fichier, octets, sha256 } = lot[type]; const contenu = bytes(`${root}/${fichier}`);
      expect(contenu.length, fichier).toBe(octets);
      expect(octets, fichier).toBeLessThanOrEqual(500_000);
      expect(createHash('sha256').update(contenu).digest('hex'), fichier).toBe(sha256);
      const { fiches } = JSON.parse(contenu.toString());
      expect(fiches, fichier).toHaveLength(lot.n);
      noter(fichier);
      return fiches;
    });
    const webPack = type => importer(indexWeb, type, `dist/${webRoot}`, f => fichiersWeb.push(`./${webRoot}/${f}`));
    const natif = type => importer(atlas, type, 'assets/atlas', f => fichiersAndroid.push(f));
    const webCalage = webPack('calage'), webRepertoire = webPack('repertoire'), webDessins = webPack('dessins');
    const calage = natif('calage'), repertoire = natif('repertoire');
    expect(catalogue).toHaveLength(totalAttendu);
    expect(atlas.total).toBe(catalogue.length);
    expect(indexWeb.total).toBe(catalogue.length);
    const catalogueSvgPaquets = indexSvgSource.catalogues.map(({ numero, debut, fin, fichier, octets, sha256 }) =>
      ({ numero, debut, fin, fichier, octets, sha256 }));
    expect(atlas.cataloguesSvg).toEqual(catalogueSvgPaquets);
    expect(indexWeb.cataloguesSvg.map(({ numero, debut, fin, octets, sha256 }) => ({ numero, debut, fin, octets, sha256 })))
      .toEqual(catalogueSvgPaquets.map(({ numero, debut, fin, octets, sha256 }) => ({ numero, debut, fin, octets, sha256 })));
    const dossierCataloguesAndroid = join(dossier, 'assets/atlas/catalogues-svg');
    expect(readdirSync(dossierCataloguesAndroid).sort()).toEqual(catalogueSvgPaquets.map(({ fichier }) => fichier).sort());
    for (const entree of catalogueSvgPaquets) {
      const raw = bytes(`assets/atlas/catalogues-svg/${entree.fichier}`);
      expect(raw.length).toBe(entree.octets);
      expect(createHash('sha256').update(raw).digest('hex')).toBe(entree.sha256);
      expect(raw.equals(bytes(`src/modules/atlas/catalogues-svg/${entree.fichier}`))).toBe(true);
    }
    for (const couche of [calage, repertoire, webCalage, webRepertoire, webDessins]) expect(couche.map(f => f.id)).toEqual(catalogue.map(c => c.id));
    const svgFiches = catalogue.filter(f => f.svgRef);
    const fichiersSvgIndividuels = catalogue.filter(f => typeof f.svg === 'string').map(({ id }) => `${id}.svg`);
    expect(svgFiches).toHaveLength(70_000);
    expect(new Set(readdirSync(join(dossier, 'assets/atlas')))).toEqual(new Set([...fichiersAndroid, ...fichiersSvgIndividuels, 'catalogues-svg']));
    for (const { id, svg } of catalogue.filter(f => typeof f.svg === 'string')) expect(bytes(`assets/atlas/${id}.svg`).toString(), id).toBe(svg);
    expect(webDessins).toEqual(catalogue.map(({ id, svg, svgRef }) => svgRef ? ({ id, svgRef }) : ({ id, svg })));
    expect(webRepertoire).toEqual(repertoire);
    expect(repertoire.map(({ classement }) => classement)).toEqual(catalogue.map(({ classement }) => classement));
    expect(repertoire.map(({ espece, exemple }) => [espece, exemple])).toEqual(catalogue.map(f => [f.espece, amorce(f) || undefined]));
    expect([...calage, ...webCalage].every(p => !p.svg && !p.classement && Array.isArray(p.expressions))).toBe(true);
    expect(repertoire.every(p => !p.svg && !p.gestes && p.recherche)).toBe(true);
    const temoinSvg = svgFiches[0];
    expect(webCalage.find(p => p.id === temoinSvg.id).svgRef).toEqual(temoinSvg.svgRef);
    expect(webRepertoire.find(p => p.id === temoinSvg.id).svgRef).toEqual(temoinSvg.svgRef);
    expect(webRepertoire.find(p => p.id === temoinSvg.id).recherche).toContain(plierRecherche(temoinSvg.id));
    expect(calage.find(p => p.id === atlas.reseau.id)).toBeDefined();
    expect(calage.find(p => p.id === 'web-mobile').expressions).not.toContainEqual(['page','web']);
    const precacheAtlas = precache.filter(url => url.startsWith(`./${webRoot}/`));
    expect(precacheAtlas).toEqual([]);
    expect(readdirSync(join(dossier, `dist/${webRoot}`)).sort()).toEqual(fichiersWeb.map(f => f.split('/').at(-1)).sort());
    const revisions = JSON.parse(bytes('dist/sw.js').toString().match(/^const REV = (.+);$/mu)[1]);
    const codec = Object.keys(revisions).filter(f => f.startsWith('./src/vendor/aac/'));
    expect(codec).toContain('./src/vendor/aac/aac-encode.js');
    expect(precache.filter(f => codec.includes(f))).toEqual([]);
    expect(Object.keys(revisions).sort()).toEqual([...precache, ...codec].sort());
    for (const [f, sha] of Object.entries(revisions)) {
      expect(createHash('sha256').update(bytes(`dist/${f === './' ? 'index.html' : f}`)).digest('hex'), f).toBe(sha);
    }
    expect(precache.some(f => f.startsWith('./app/') || f.startsWith('./privacy/'))).toBe(false);
    expect(landing).toContain('../#/scene');
    expect(lire('assets/mouvements.json')).toEqual({ canaux: CANAUX, clips: CLIPS });
    expect(precache).toContain('./src/modules/aicha/motion-bank.js');
    expect(readdirSync(join(dossier, 'dist/src/modules/atlas'))).not.toContain('planches.json');
    expect(readdirSync(join(dossier, 'dist/src/modules/atlas'))).not.toContain('collections');
    expect(lire('assets/expressions.json').visages).toEqual(VISAGES);
    const visages = 'src/modules/aicha/visages.js';
    const source = bytes(visages).toString(), web = bytes(`dist/${visages}`).toString();
    expect(web.trimStart()).toBe(source.slice(source.indexOf('export const VISAGES')));
    expect(web.split('\n')).toHaveLength(source.split('\n').length);
    expect(precache.filter(url => url.endsWith('.css'))).toEqual(['./src/ui/styles/app.css']);
    for (const page of ['index.html', 'offline.html']) {
      expect([...bytes(`dist/${page}`).toString().matchAll(/rel="stylesheet" href="([^"]+)"/g)].map(m => m[1])).toEqual(['src/ui/styles/app.css']);
    }
    expect(bytes('dist/src/ui/styles/app.css').toString()).toContain('../../../fonts/jetbrains-mono-latin.woff2');
    for (const f of ['src/vendor/lamejs/lame.min.js', 'src/vendor/fixwebm/fix-webm-duration.js', 'fonts/jetbrains-mono-latin.woff2']) {
      expect(precache).toContain(`./${f}`);
      expect(bytes(`dist/${f}`).equals(bytes(f))).toBe(true);
    }
    expect(readdirSync(join(dossier, 'assets'))).not.toContain('src');
  } finally {
    rmSync(dossier, { recursive: true, force: true });
  }
}, 120000);
