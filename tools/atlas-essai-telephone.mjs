// Génère un WAV parlé et le SRT correspondant sans mettre d’audio ni de moteur de synthèse dans Git.
// node tools/atlas-essai-telephone.mjs <dossier-sortie> <chemin/espeak-ng/dist/espeak-ng.js>
import assert from 'node:assert/strict';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { join, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { compilerPlanches, indexPlanche } from '../src/modules/atlas/calage.js';
import { toSrt } from '../src/modules/subtitles.js';

const [sortie, moteur] = process.argv.slice(2);
if (!sortie || !moteur) throw Error('Indiquer le dossier de sortie et le chemin du module espeak-ng@1.0.2.');
const { default: espeak } = await import(pathToFileURL(resolve(moteur)));
const phrases = [
  ['Dans un prisme optique, le rayon de lumière blanche arrive sur le verre.', 'physique-prisme-optique'],
  ['À la sortie, les couleurs se séparent : du rouge au violet.', 'physique-prisme-optique'],
  ['La lecture continue. Le texte revient dans le même cadre.', null],
  ['Le python royal mue. Il peut se replier en boule en protégeant sa tête.', 'animal-python-royal'],
  ['Cette page web présente un exemple de lecture. Voici la fin du test.', null],
];
const morceaux = [], segments = [];
let position = 0, header, hz;
for (const [texte] of phrases) {
  const synthese = await espeak({ arguments: ['-v', 'fr-fr', '-s', '145', '-w', 'phrase.wav', texte] });
  const f = Buffer.from(synthese.FS.readFile('phrase.wav'));
  // Le WAV produit par cette version est du PCM mono 16 bits avec un en-tête de 44 o.
  const cadence = f.readUInt32LE(24);
  assert.ok(f.toString('ascii', 0, 4) === 'RIFF' && f.toString('ascii', 8, 16) === 'WAVEfmt ' &&
    f.readUInt32LE(16) === 16 && f.readUInt16LE(20) === 1 && f.readUInt16LE(22) === 1 && f.readUInt16LE(34) === 16 &&
    f.toString('ascii', 36, 40) === 'data' && f.readUInt32LE(40) === f.length - 44 && f.length % 2 === 0 && cadence > 0,
  'Le WAV de test doit être un PCM mono 16 bits.');
  header ??= Buffer.from(f.subarray(0, 44));
  hz ??= cadence;
  assert.equal(cadence, hz);
  const silence = Buffer.alloc(2 * Math.round(hz * .3));
  const debutMs = Math.round(position * 1000 / hz);
  position += (f.length - 44 + silence.length) / 2;
  const finMs = Math.round(position * 1000 / hz);
  segments.push({ texte, debutMs, finMs });
  morceaux.push(f.subarray(44), silence);
}
header.writeUInt32LE(36 + 2 * position, 4);
header.writeUInt32LE(2 * position, 40);
const wav = Buffer.concat([header, ...morceaux]);

const dossierAtlas = new URL('../src/modules/atlas/', import.meta.url);
const catalogue = await chargerCatalogue(n => readFile(new URL(n, dossierAtlas), 'utf8'));
const plan = compilerPlanches(catalogue)(segments);
const etapes = segments.map(({ texte, debutMs, finMs }, i) => {
  const controleMs = Math.floor((debutMs + finMs) / 2);
  const fenetre = plan[indexPlanche(plan, controleMs)];
  const planche = fenetre && controleMs < fenetre.fin ? fenetre.fiche.id : null;
  assert.equal(planche, phrases[i][1], texte);
  return { debutMs, finMs, controleMs, planche, texte };
});
await mkdir(sortie, { recursive: true });
await Promise.all([
  writeFile(join(sortie, 'essai-atlas.wav'), wav),
  writeFile(join(sortie, 'essai-atlas.srt'), toSrt(segments)),
  writeFile(join(sortie, 'etapes.json'), JSON.stringify({ dureeMs: Math.round(position * 1000 / hz), etapes }, null, 2) + '\n'),
]);
console.log(`Témoin Atlas : ${segments.length} sous-titres, ${(position / hz).toFixed(2)} s, ${wav.length} o PCM. Les cinq décisions de projection sont vérifiées.`);
