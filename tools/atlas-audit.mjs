// Calage sur des textes entiers et mesure des fichiers distribués, sans réseau.
// Usage : node tools/atlas-audit.mjs <dossier-de-rapport> [textes UTF-8 .txt…]
import { createHash } from 'node:crypto';
import { mkdir, mkdtemp, readFile, rm, stat, writeFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { basename, join, resolve } from 'node:path';
import { gzipSync } from 'node:zlib';
import { empaqueterAtlas, LIMITE_INDEX_ATLAS_ANDROID } from '../android/atlas-assets.mjs';
import { compilerPlanches, indexPlanche } from '../src/modules/atlas/calage.js';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { corpusAtlas, lireCorpusAtlas, segmentsLecture } from '../tests/fixtures/atlas-lectures.mjs';

const [dossier, ...locaux] = process.argv.slice(2);
if (!dossier || dossier === '--help') {
  console.log('Usage : node tools/atlas-audit.mjs <dossier-de-rapport> [textes UTF-8 .txt…]');
  process.exit(dossier ? 0 : 1);
}
const sortie = resolve(dossier), dossierAtlas = new URL('../src/modules/atlas/', import.meta.url);
const empreinte = bytes => createHash('sha256').update(bytes).digest('hex');
const tsv = lignes => lignes.map(l => l.map(v => {
  const texte = String(v ?? '').replace(/[\t\r\n]+/gu, ' ');
  return /^\s*[=+@-]/u.test(texte) ? "'" + texte : texte;
}).join('\t')).join('\n') + '\n';
const manifeste = 'collections/index.json';
const indexWeb = JSON.parse(await readFile(new URL(manifeste, dossierAtlas), 'utf8'));
const chemins = ['planches.json', manifeste, ...indexWeb.collections.map(nom => `collections/${nom}`)];
const fichiers = new Map(await Promise.all(chemins.map(async nom => [nom, await readFile(new URL(nom, dossierAtlas))])));
const lire = nom => fichiers.get(nom).toString('utf8');
const historique = JSON.parse(await readFile(new URL('../tests/fixtures/atlas-originaux.json', import.meta.url), 'utf8'));
const catalogue = await chargerCatalogue(lire);
for (const [nom, sha] of Object.entries(historique)) {
  if (empreinte(fichiers.get(nom)) !== sha) throw Error(`Référence de 1 000 fiches modifiée : ${nom}`);
}
const base = await chargerCatalogue(nom => nom === manifeste ? { ...indexWeb, total: 1000,
  collections: indexWeb.collections.filter(n => Object.hasOwn(historique, `collections/${n}`)) } : lire(nom));
const planifier = compilerPlanches(catalogue), planifierBase = compilerPlanches(base);
const textes = locaux.length ? await Promise.all(locaux.map(async (p, i) => ({ id: `local-${i + 1}`, titre: basename(p), texte: await readFile(p, 'utf8') }))) : await lireCorpusAtlas();

function idAuMilieu(windows, { debutMs, finMs }) {
  const milieu = debutMs + (finMs - debutMs) / 2;
  const planche = windows[indexPlanche(windows, milieu)];
  return planche && milieu < planche.fin ? planche.fiche.id : null;
}
const resultats = textes.map(({ texte, ...source }) => {
  const segments = segmentsLecture(texte);
  if (!segments.some(s => s.type === 'parle')) throw Error(`Texte sans lecture : ${source.titre}`);
  const initial = planifierBase(segments), actuel = planifier(segments);
  const lignes = segments.map(s => ({ ...s, avant: idAuMilieu(initial, s), apres: idAuMilieu(actuel, s) }));
  return { ...source, sha256: empreinte(texte), segmentsParles: lignes.filter(s => s.type === 'parle').length,
    avecPlancheAvant: lignes.filter(s => s.avant).length, avecPlancheApres: lignes.filter(s => s.apres).length,
    changements: lignes.filter(s => s.avant !== s.apres).length, lignes };
});

const temp = await mkdtemp(join(tmpdir(), 'lectura-atlas-audit-'));
let poids;
try {
  await empaqueterAtlas(temp, nom => lire(nom.replace(/^src\/modules\/atlas\//u, '')));
  const index = await readFile(join(temp, 'atlas/index.json'));
  const { fiches } = JSON.parse(index.toString('utf8'));
  const dessins = new Map(await Promise.all(fiches.map(async ({ id }) => [id, (await stat(join(temp, 'atlas', `${id}.svg`))).size])));
  const lignes = chemins.map(nom => {
    const data = JSON.parse(lire(nom));
    return { fichier: nom, fiches: Array.isArray(data) ? data.length : 0,
      webBrut: fichiers.get(nom).length, webGzip: gzipSync(fichiers.get(nom)).length,
      svgAndroid: Array.isArray(data) ? data.reduce((n, { id }) => n + dessins.get(id), 0) : 0 };
  });
  const fichesBytes = Buffer.byteLength(JSON.stringify(fiches), 'utf8') - 2; // crochets du tableau exclus
  const fixe = index.length - fichesBytes + 1; // +1 : la première fiche ne prend pas de séparateur
  const parFiche = (fichesBytes + 1) / fiches.length;
  poids = { fiches: fiches.length, android: { indexBrut: index.length, limiteBrute: LIMITE_INDEX_ATLAS_ANDROID,
    svgBrut: lignes.reduce((n, l) => n + l.svgAndroid, 0), indexProportionnel10000: Math.round(fixe + parFiche * 10_000),
    fichesAvantLimiteEstimee: Math.floor((LIMITE_INDEX_ATLAS_ANDROID - fixe) / parFiche) },
  web: { json: fichiers.size, brut: lignes.reduce((n, l) => n + l.webBrut, 0), gzip: lignes.reduce((n, l) => n + l.webGzip, 0) }, lignes };
} finally {
  await rm(temp, { recursive: true, force: true });
}

const resume = resultats.map(({ id, titre, segmentsParles, avecPlancheAvant, avecPlancheApres, changements }) =>
  [id, titre, segmentsParles, avecPlancheAvant, avecPlancheApres, changements]);
await mkdir(sortie, { recursive: true });
await Promise.all([
  writeFile(join(sortie, 'resultats.json'), JSON.stringify({ corpusSha256: locaux.length ? null : empreinte(await readFile(corpusAtlas)),
    poids, resultats }, null, 2) + '\n'),
  writeFile(join(sortie, 'resume.tsv'), tsv([['id', 'titre', 'segments_parles', 'avec_planche_1000', 'avec_planche_actuel', 'changements'], ...resume])),
  writeFile(join(sortie, 'calage.tsv'), tsv([['source', 'segment', 'debut_ms', 'fin_ms', 'planche_1000', 'planche_actuel', 'texte'],
    ...resultats.flatMap(({ id, lignes }) => lignes.map(s => [id, s.id, s.debutMs, s.finMs, s.avant, s.apres, s.texte]))])),
  writeFile(join(sortie, 'poids.tsv'), tsv([['fichier', 'fiches', 'web_brut', 'web_gzip', 'svg_android_brut'], ...poids.lignes.map(l => Object.values(l))])),
]);
console.log(`${textes.length} textes, ${resultats.reduce((n, r) => n + r.segmentsParles, 0)} segments parlés ; ${poids.fiches} fiches inventoriées.`);
console.log(`Web : ${poids.web.json} JSON, ${poids.web.brut} o bruts (${poids.web.gzip} o gzip). Android : index de ${poids.android.indexBrut} o / ${poids.android.limiteBrute} o.`);
console.log(`Rapports : ${sortie}`);
