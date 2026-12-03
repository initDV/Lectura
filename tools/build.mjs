#!/usr/bin/env node
// tools/build.mjs : fabrique dist/ (site statique prêt pour GitHub Pages ou Cloudflare Pages), sans dépendance.
//   node tools/build.mjs           copie le site, numérote la version, liste les fichiers à garder hors ligne
//   node tools/build.mjs --index   reconstruit seulement characters/index.json (après l'ajout d'un personnage)
// Production sans bundler JS : les modules ES natifs sont servis tels quels (voir docs/DECISIONS.md).
import { createHash } from 'node:crypto';
import { gunzipSync, gzipSync } from 'node:zlib';
import { cpSync, existsSync, mkdirSync, readdirSync, readFileSync, renameSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { dirname, join, relative, sep } from 'node:path';
import { fileURLToPath } from 'node:url';
import { empaqueterPersonnages, reindexerPersonnages } from './character-catalogue.mjs';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { assemblerCatalogueComplet } from '../src/modules/atlas/catalogue-svg.js';
import { ecrirePaquets, preparerAtlasWeb } from './atlas-paquets.mjs';
import { extraireFichesSvg } from './atlas-svg-metadata.mjs';

const racine = join(dirname(fileURLToPath(import.meta.url)), '..'), dist = join(racine, 'dist');
const A_COPIER = ['index.html', 'offline.html', 'manifest.webmanifest', 'sw.js', 'LICENSE', 'THIRD_PARTY_LICENSES.md', 'src', 'data', 'icons', 'fonts'];
const PAGES_PUBLIQUES = ['app', 'privacy', 'robots.txt', 'sitemap.xml', 'google121a4ae782cb28f.html'];

const catalogue = join(racine, 'characters');
const annoncer = (ids) => console.log(`✔ characters/index.json : ${ids.length} personnages (${ids.join(', ')})`);

const lister = (d) => readdirSync(d).flatMap((f) => { const p = join(d, f); return statSync(p).isDirectory() ? lister(p) : [p]; });

async function construire() {
  if (!existsSync(join(racine, 'THIRD_PARTY_LICENSES.md'))) throw new Error('THIRD_PARTY_LICENSES.md est absent.');
  rmSync(dist, { recursive: true, force: true });
  mkdirSync(dist, { recursive: true });
  annoncer(empaqueterPersonnages(catalogue, join(dist, 'characters')));
  for (const f of A_COPIER) cpSync(join(racine, f), join(dist, f), { recursive: true });
  const catalogueSvgDir = join(dist, 'src/modules/atlas/catalogues-svg');
  const catalogueSvgIndex = join(catalogueSvgDir, 'index.json');
  const catalogueSvg = JSON.parse(readFileSync(catalogueSvgIndex, 'utf8'));
  if (catalogueSvg.format !== 1 || catalogueSvg.total !== 70000 || catalogueSvg.parCatalogue !== 1000 || catalogueSvg.catalogues?.length !== 70) {
    throw new Error('Atlas SVG : manifeste des catalogues invalide.');
  }
  const metadonneesSvg = JSON.parse(gunzipSync(readFileSync(join(catalogueSvgDir, 'fiches.json.gz'))).toString('utf8'));
  if (metadonneesSvg.format !== 1 || metadonneesSvg.catalogues?.length !== 70 ||
    metadonneesSvg.catalogues.some(fiches => !Array.isArray(fiches) || fiches.length !== catalogueSvg.parCatalogue)) {
    throw new Error('Atlas SVG : métadonnées des fiches invalides.');
  }
  const svgSources = new Set(catalogueSvg.catalogues.map(({ fichier }) => fichier));
  const svgPresents = readdirSync(catalogueSvgDir).filter(f => f.endsWith('.svg'));
  if (svgSources.size !== 70 || svgPresents.length !== 70 || svgPresents.some(f => !svgSources.has(f))) {
    throw new Error('Atlas SVG : fichiers présents différents du manifeste.');
  }
  for (const [i, entree] of catalogueSvg.catalogues.entries()) {
    if (entree.numero !== i + 1 || entree.debut !== i * 1000 + 1 || entree.fin !== (i + 1) * 1000 ||
      entree.fin - entree.debut + 1 !== catalogueSvg.parCatalogue || !/^catalogue-\d{3}\.svg$/u.test(entree.fichier) ||
      !Number.isInteger(entree.octets) || !/^[a-f0-9]{64}$/u.test(entree.sha256)) {
      throw new Error(`Atlas SVG : entrée invalide (${entree.fichier}).`);
    }
    const source = join(catalogueSvgDir, entree.fichier), contenu = readFileSync(source);
    const sha = createHash('sha256').update(contenu).digest('hex');
    if (contenu.byteLength !== entree.octets || sha !== entree.sha256) throw new Error(`Atlas SVG : empreinte invalide (${entree.fichier}).`);
    const fiches = extraireFichesSvg(contenu.toString('utf8'), catalogueSvg.parCatalogue);
    if (JSON.stringify(fiches) !== JSON.stringify(metadonneesSvg.catalogues[i])) throw new Error(`Atlas SVG : métadonnées désynchronisées (${entree.fichier}).`);
    const fichier = `catalogue-${String(entree.numero).padStart(3, '0')}-${sha.slice(0, 16)}.svg`;
    renameSync(source, join(catalogueSvgDir, fichier));
    entree.fichier = fichier;
  }
  writeFileSync(catalogueSvgIndex, `${JSON.stringify(catalogueSvg)}\n`);
  const atlasSrc = join(racine, 'src/modules/atlas'), atlasDest = join(dist, 'src/modules/atlas');
  const base = await chargerCatalogue(n => readFileSync(join(atlasSrc, n), 'utf8'));
  const planches = assemblerCatalogueComplet(base, catalogueSvg, metadonneesSvg);
  const catalogueSvgPaquets = catalogueSvg.catalogues.map(({ numero, debut, fin, fichier, octets, sha256 }) =>
    ({ numero, debut, fin, fichier, octets, sha256 }));
  const nomIndex = await ecrirePaquets(join(atlasDest, 'paquets'), preparerAtlasWeb(planches, { cataloguesSvg: catalogueSvgPaquets }), true);
  rmSync(join(atlasDest, 'catalogues-svg/fiches.json.gz'));
  const embarque = join(atlasDest, 'embarque.js');
  const codeAtlas = readFileSync(embarque, 'utf8');
  if (!codeAtlas.includes("const INDEX_ATLAS = '';")) throw Error('Point d’entrée Atlas introuvable.');
  writeFileSync(embarque, codeAtlas.replace("const INDEX_ATLAS = '';", `const INDEX_ATLAS = '${nomIndex}';`));
  for (const n of ['planches.json', 'collections']) rmSync(join(atlasDest, n), { recursive: true });
  writeFileSync(join(dist, '.nojekyll'), '');
  let voix = 'non incluse (lance « npm run voice » avant le build pour proposer la voix HD)';
  if (existsSync(join(racine, 'models', 'index.json'))) { cpSync(join(racine, 'models'), join(dist, 'models'), { recursive: true }); voix = 'incluse (téléchargée par l\'utilisateur seulement à sa demande)'; }
  else { // catalogue vide : l'application affiche « voix HD non proposée » sans requête en échec
    mkdirSync(join(dist, 'models'), { recursive: true });
    writeFileSync(join(dist, 'models', 'index.json'), `${JSON.stringify({ moteur: null, voix: [] })}\n`);
  }

  // Pages de téléchargement, confidentialité et référencement : publiques, hors du précache.
  for (const f of PAGES_PUBLIQUES) cpSync(join(racine, f), join(dist, f), { recursive: true });

  // Même cascade et mêmes URL relatives ; un seul dictionnaire gzip pour les feuilles du shell.
  const liensCss = /(?:^[ \t]*<link rel="stylesheet" href="(src\/ui\/styles\/[^"\n]+\.css)" \/>\r?\n)+/m;
  const lienCss = '    <link rel="stylesheet" href="src/ui/styles/app.css" />\n';
  const index = readFileSync(join(dist, 'index.html'), 'utf8');
  const feuilles = index.match(liensCss)?.[0].match(/src\/ui\/styles\/[^"\n]+\.css/g);
  if (!feuilles?.length) throw new Error('Feuilles du shell introuvables dans index.html.');
  const css = feuilles.map(f => readFileSync(join(dist, f), 'utf8')).join('\n')
    .replace(/^[ \t]*\/\*(?:[^*]|\*(?!\/))*\*\/[ \t]*\r?\n/gm, '');
  writeFileSync(join(dist, 'src/ui/styles/app.css'), css);
  for (const f of feuilles) rmSync(join(dist, f));
  writeFileSync(join(dist, 'index.html'), index.replace(liensCss, lienCss));
  const secours = join(dist, 'offline.html');
  writeFileSync(secours, readFileSync(secours, 'utf8').replace(liensCss, lienCss));

  // Ne pas livrer les en-têtes documentaires maison. Pas de réécriture à l’intérieur des modules.
  // Garder les lignes (débogage), les licences et les bibliothèques tierces intactes.
  for (const f of lister(join(dist, 'src')).filter(p => p.endsWith('.js') && !relative(dist, p).startsWith(`src${sep}vendor${sep}`))) {
    const original = readFileSync(f, 'utf8');
    const compact = original.replace(/^(?:[ \t]*\/\/[^\r\n]*\r?\n)+/, bloc =>
      /licen[cs]e|copyright|SPDX|source(?:Mapping)?URL/i.test(bloc) ? bloc : bloc.replace(/[^\r\n]+/g, ''));
    if (compact !== original) writeFileSync(f, compact);
  }

  // Les modules restent utilisables hors ligne. Les données Atlas et les voix lourdes sont à la demande.
  const fichiers = lister(dist).map((p) => relative(dist, p).split(sep).join('/'))
    .filter((p) => (!p.startsWith('models/') || p === 'models/index.json') && !['sw.js', '.nojekyll', 'LICENSE'].includes(p))
    .filter((p) => !PAGES_PUBLIQUES.some((f) => p === f || p.startsWith(`${f}/`))).sort();
  // models/index.json (catalogue des voix, quelques Ko) est gardé hors ligne ; les fichiers de voix restent à la demande.
  const estAtlas = f => f.startsWith('src/modules/atlas/paquets/');
  const estCatalogueSvg = f => /^src\/modules\/atlas\/catalogues-svg\/catalogue-\d{3}-[a-f0-9]{16}\.svg$/u.test(f);
  const optionnels = fichiers.filter(f => f.startsWith('src/vendor/aac/'));
  const noyau = fichiers.filter(f => !estAtlas(f) && !estCatalogueSvg(f) && !f.startsWith('src/vendor/aac/'));
  const date = new Date().toISOString().slice(0, 10);
  const empreinte = createHash('sha256').update(date).update(readFileSync(join(dist, 'sw.js')));
  for (const f of fichiers) empreinte.update(f).update(readFileSync(join(dist, f)));
  const h = empreinte.digest('hex').slice(0, 10), version = JSON.parse(readFileSync(join(racine, 'package.json'), 'utf8')).version;

  const remplacer = (fichier, regex, par) => {
    const p = join(dist, fichier), s = readFileSync(p, 'utf8');
    if (!regex.test(s)) throw new Error(`${fichier} : repère introuvable (${regex}). Le fichier a changé, corrige tools/build.mjs.`);
    writeFileSync(p, s.replace(regex, par));
  };
  remplacer('src/version.js', /export const VERSION = '[^']*';/, `export const VERSION = '${version}';`);
  remplacer('src/version.js', /export const BUILD = '[^']*';/, `export const BUILD = '${date} · ${h}';`);
  remplacer('sw.js', /const VERSION = '[^']*';/, `const VERSION = 'lectura-v${version}-${h}';`);
  const shell = ['./', ...noyau.map(f => `./${f}`)];
  const rev = Object.fromEntries([...shell, ...optionnels.map(f => `./${f}`)].map(f => [f, createHash('sha256').update(readFileSync(join(dist, f === './' ? 'index.html' : f))).digest('hex')]));
  remplacer('sw.js', /const SHELL = \[[^\]]*\];/, `const SHELL = ${JSON.stringify(shell)};`);
  remplacer('sw.js', /const REV = \{[^}]*\};/, `const REV = ${JSON.stringify(rev)};`);

  // Budget de code du cœur ; bibliothèques d’export hors du chemin critique.
  const initial = noyau.filter(f => !f.startsWith('src/vendor/') && (/\.(js|css|html|webmanifest)$/.test(f) || f.startsWith('fonts/') && f.endsWith('.woff2')));
  const atlas = fichiers.filter(estAtlas);
  if (atlas.length) {
    const poids = atlas.reduce((a, f) => a + gzipSync(readFileSync(join(dist, f))).length, 0);
    console.log(`  (Atlas : ${atlas.length} paquets, ${poids} o gzip — à la demande, empreintes immuables)`);
  }
  const cataloguesSvg = fichiers.filter(estCatalogueSvg);
  if (cataloguesSvg.length) {
    const poids = cataloguesSvg.reduce((a, f) => a + statSync(join(dist, f)).size, 0);
    console.log(`  (Atlas SVG : ${cataloguesSvg.length} catalogues, ${(poids / 1024 / 1024).toFixed(2)} Mio — téléchargement hors ligne facultatif)`);
  }

  if (optionnels.length) {
    const total = optionnels.reduce((a, f) => a + statSync(join(dist, f)).size, 0);
    console.log(`  (optionnels à la demande : ${optionnels.length} fichiers, ${(total/1024).toFixed(0)} Ko — chargés au 1er usage)`);
  }

  const gz = initial.reduce((a, f) => a + (f.endsWith('.woff2') ? statSync(join(dist, f)).size : gzipSync(readFileSync(join(dist, f))).length), 0);
  const total = fichiers.reduce((a, f) => a + statSync(join(dist, f)).size, 0);
  console.log(`✔ dist/ prêt : ${fichiers.length} fichiers, ${(total / 1024).toFixed(0)} Ko (hors voix HD)`);
  console.log(`✔ version ${version} · ${date} · ${h}`);
  const limiteShell = 320 * 1024; // Hors inventaire SVG, qui n’est pas amputé pour respecter ce budget.
  console.log(`✔ code + styles + polices : ${gz} o gzip (${gz < limiteShell ? 'objectif tenu' : 'objectif dépassé !'} ; seuil 320 Kio)`);
  console.log(`✔ voix Lectura HD : ${voix}`);
  if (gz >= limiteShell) process.exitCode = 2;
}

try {
  if (process.argv.includes('--index')) annoncer(reindexerPersonnages(catalogue));
  else await construire();
} catch (err) {
  console.error(`✖ ${err.message}`);
  process.exit(1);
}
