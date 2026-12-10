import { gzipSync } from 'node:zlib';
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { dirname, join } from 'node:path';

const RACINE = dirname(dirname(fileURLToPath(import.meta.url)));
const DOSSIER = join(RACINE, 'src/modules/atlas/catalogues-svg');
const GROUPE = /<g\b(?=[^>]*\bdata-drawing="1")[^>]*>\s*<title>([\s\S]*?)<\/title>\s*<desc>([\s\S]*?)<\/desc>/gu;

function decoderXml(texte) {
  return texte.replace(/&#(\d+);/gu, (_, n) => String.fromCodePoint(Number(n)))
    .replace(/&#x([\da-f]+);/giu, (_, n) => String.fromCodePoint(Number.parseInt(n, 16)))
    .replace(/&lt;/gu, '<').replace(/&gt;/gu, '>').replace(/&quot;/gu, '"').replace(/&apos;/gu, "'").replace(/&amp;/gu, '&');
}

export function extraireFichesSvg(source, nombre = 1000) {
  const fiches = [];
  for (const correspondance of source.matchAll(GROUPE)) {
    const ouverture = correspondance[0].match(/^<g\b([^>]*)>/u)?.[1] ?? '';
    const id = ouverture.match(/\bid="([^"]+)"/u)?.[1];
    const nom = decoderXml(correspondance[1]).trim();
    const description = decoderXml(correspondance[2]).trim();
    if (!id || !nom || !description) throw Error(`Atlas SVG : groupe sans ID, titre ou description (${id ?? 'sans ID'}).`);
    fiches.push([id, nom, description]);
  }
  if (fiches.length !== nombre) throw Error(`Atlas SVG : ${fiches.length} dessins extraits, ${nombre} attendus.`);
  return fiches;
}

export function extraireMetadonneesSvg(index, lireSvg) {
  if (index.format !== 1 || index.total !== 70_000 || index.parCatalogue !== 1_000 || index.catalogues?.length !== 70) {
    throw Error('Atlas SVG : index invalide pour extraire les métadonnées.');
  }
  const catalogues = index.catalogues.map(entree => extraireFichesSvg(lireSvg(entree.fichier), index.parCatalogue));
  const ids = new Set(catalogues.flatMap(fiches => fiches.map(([id]) => id)));
  if (ids.size !== index.total) throw Error('Atlas SVG : identifiants de dessins répétés.');
  return { format: 1, catalogues };
}

export function ecrireMetadonneesSvg() {
  const index = JSON.parse(readFileSync(join(DOSSIER, 'index.json'), 'utf8'));
  const metadonnees = extraireMetadonneesSvg(index, fichier => readFileSync(join(DOSSIER, fichier), 'utf8'));
  const sortie = join(DOSSIER, 'fiches.json.gz');
  writeFileSync(sortie, gzipSync(Buffer.from(JSON.stringify(metadonnees)), { level: 9 }));
  console.log(`✔ ${sortie} : ${index.total.toLocaleString('fr-FR')} fiches compactées`);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) ecrireMetadonneesSvg();
