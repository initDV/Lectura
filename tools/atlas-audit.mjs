// Calage sur des textes entiers et mesure des fichiers distribués, sans réseau.
// Usage : node tools/atlas-audit.mjs <dossier-de-rapport> [textes UTF-8 .txt…]
import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { basename, join, resolve } from 'node:path';
import { gzipSync } from 'node:zlib';
import { preparerAtlasAndroid, LIMITE_INDEX_ATLAS_ANDROID } from '../android/atlas-assets.mjs';
import { compilerPlanches, indexPlanche } from '../src/modules/atlas/calage.js';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { corpusAtlas, lireCorpusAtlas, segmentsLecture } from '../tests/fixtures/atlas-lectures.mjs';
import { preparerAtlasWeb, PLAFOND_PAQUET } from './atlas-paquets.mjs';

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
  if (empreinte(fichiers.get(nom)) !== sha) throw Error(`Référence de 1 200 fiches modifiée : ${nom}`);
}
// Les empreintes couvrent aussi le pilote 1 200 ; la colonne avant de cet audit reste à 1 000.
const ajoutsPilote = new Set(['animalier.json', 'tech.json']);
const base = await chargerCatalogue(nom => nom === manifeste ? { ...indexWeb, total: 1000,
  collections: indexWeb.collections.filter(n => !ajoutsPilote.has(n) && Object.hasOwn(historique, `collections/${n}`)) } : lire(nom));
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

const mesurer = ({ index, fichiers }, types) => {
  const { lots } = JSON.parse(index);
  const manifesteBytes = Buffer.byteLength(index);
  const couches = Object.fromEntries(types.map(type => {
    const parts = lots.map(lot => lot[type]);
    return [type, { fichiers: parts.length, brut: parts.reduce((n, p) => n + p.octets, 0),
      gzip: parts.reduce((n, p) => n + gzipSync(fichiers.get(p.fichier)).length, 0), max: Math.max(...parts.map(p => p.octets)) }];
  }));
  return { manifesteBytes, fichiers: fichiers.size + 1, couches };
};
const dessins = new Map(catalogue.map(({ id, svg }) => [id, Buffer.byteLength(svg)]));
const lignesPoids = chemins.map(nom => {
  const data = JSON.parse(lire(nom));
  return { fichier: nom, fiches: Array.isArray(data) ? data.length : 0,
    sourceBrut: fichiers.get(nom).length, sourceGzip: gzipSync(fichiers.get(nom)).length,
    svgAndroid: Array.isArray(data) ? data.reduce((n, { id }) => n + dessins.get(id), 0) : 0 };
});
const poids = { fiches: catalogue.length, plafondParPaquet: PLAFOND_PAQUET,
  android: { ...mesurer(preparerAtlasAndroid(catalogue), ['calage', 'repertoire']), limiteParFichier: LIMITE_INDEX_ATLAS_ANDROID,
    svgBrut: lignesPoids.reduce((n, l) => n + l.svgAndroid, 0) },
  web: mesurer(preparerAtlasWeb(catalogue), ['calage', 'repertoire', 'dessins']), lignes: lignesPoids };

const resume = resultats.map(({ id, titre, segmentsParles, avecPlancheAvant, avecPlancheApres, changements }) =>
  [id, titre, segmentsParles, avecPlancheAvant, avecPlancheApres, changements]);
await mkdir(sortie, { recursive: true });
await Promise.all([
  writeFile(join(sortie, 'resultats.json'), JSON.stringify({ corpusSha256: locaux.length ? null : empreinte(await readFile(corpusAtlas)),
    poids, resultats }, null, 2) + '\n'),
  writeFile(join(sortie, 'resume.tsv'), tsv([['id', 'titre', 'segments_parles', 'avec_planche_1000', 'avec_planche_actuel', 'changements'], ...resume])),
  writeFile(join(sortie, 'calage.tsv'), tsv([['source', 'segment', 'debut_ms', 'fin_ms', 'planche_1000', 'planche_actuel', 'texte'],
    ...resultats.flatMap(({ id, lignes }) => lignes.map(s => [id, s.id, s.debutMs, s.finMs, s.avant, s.apres, s.texte]))])),
  writeFile(join(sortie, 'poids.tsv'), tsv([['fichier', 'fiches', 'source_brut', 'source_gzip', 'svg_android_brut'], ...poids.lignes.map(l => Object.values(l))])),
]);
console.log(`${textes.length} textes, ${resultats.reduce((n, r) => n + r.segmentsParles, 0)} segments parlés ; ${poids.fiches} fiches inventoriées.`);
console.log(`Répertoire Web : ${poids.web.manifesteBytes + poids.web.couches.repertoire.brut} o JSON lus hors dessins. Plus gros lot de calage natif : ${poids.android.couches.calage.max} o, plafond par paquet ${poids.plafondParPaquet} o.`);
console.log(`Rapports : ${sortie}`);
