// Index et dessins du build hors ligne. En développement les fichiers éditoriaux restent lisibles.
import { amorce } from './catalogue.js';
import { chargerCatalogueComplet, dessinerReferenceSvg } from './catalogue-svg.js';
import { FORMAT_ATLAS, plierRecherche } from './format.js';

export const INDEX_ATLAS = ''; // Le build fixe le manifeste par son empreinte.
const lire = async chemin => {
  const res = await fetch(new URL(chemin, import.meta.url));
  if (!res.ok) throw Error(`Atlas : ${res.status} (${chemin})`);
  return res.json();
};
let sources, index, calage, repertoire;
function source() {
  return sources ??= chargerCatalogueComplet(lire).catch(err => { sources = null; throw err; });
}
function manifeste() {
  return index ??= lire(`paquets/${INDEX_ATLAS}`).then(m => {
    if (m.format !== FORMAT_ATLAS || !Array.isArray(m.lots) || !m.lots.length ||
      !m.lots.every(lot => Number.isInteger(lot.n) && lot.n > 0) || m.lots.reduce((n, lot) => n + lot.n, 0) !== m.total) {
      throw Error('Atlas : manifeste invalide.');
    }
    return m;
  }).catch(err => { index = null; throw err; });
}
function cheminLot(lot, type) {
  const { fichier, sha256 } = lot[type] ?? {};
  if (!/^[a-f0-9]{64}$/u.test(sha256) || fichier !== `${type}-${sha256.slice(0, 16)}.json`) throw Error(`Atlas : référence ${type} invalide.`);
  return fichier;
}
async function lireLot(lot, type) {
  const fichier = cheminLot(lot, type);
  const { fiches } = await lire(`paquets/${fichier}`);
  if (!Array.isArray(fiches) || fiches.length !== lot.n) throw Error(`Atlas : lot incomplet (${fichier}).`);
  return fiches;
}
async function couche(type) {
  const { lots } = await manifeste();
  const fiches = [];
  for (let i = 0; i < lots.length; i += 6) {
    const groupe = await Promise.all(lots.slice(i, i + 6).map(async lot => (await lireLot(lot, type)).map(f => ({ ...f, lot }))));
    fiches.push(...groupe.flat());
  }
  if (new Set(fiches.map(f => f.id)).size !== fiches.length) throw Error('Atlas : identifiant chargé deux fois.');
  return fiches;
}
export function calageEmbarque() {
  return calage ??= (INDEX_ATLAS ? couche('calage') : source()).catch(err => { calage = null; throw err; });
}
export function repertoireEmbarque() {
  return repertoire ??= (INDEX_ATLAS ? couche('repertoire') : source().then(fiches => fiches.map(f => ({ ...f,
    exemple: amorce(f), recherche: plierRecherche([f.id, f.nom, f.description, f.espece, ...f.classement, ...f.expressions].join(' ')),
  })))).catch(err => { repertoire = null; throw err; });
}

// Deux lots de SVG restent en mémoire. Le canvas possède séparément ses images décodées.
const dessins = new Map();
export async function dessinEmbarque(fiche) {
  if (fiche.svgRef) return dessinerReferenceSvg(fiche.svgRef);
  if (!INDEX_ATLAS) return fiche.svg;
  const lot = fiche.lot;
  let suite = dessins.get(lot);
  if (suite) dessins.delete(lot);
  else suite = lireLot(lot, 'dessins').then(fiches => new Map(fiches.map(({ id, svg }) => [id, svg]))).catch(err => {
    if (dessins.get(lot) === suite) dessins.delete(lot);
    throw err;
  });
  dessins.set(lot, suite);
  if (dessins.size > 2) dessins.delete(dessins.keys().next().value);
  const svg = (await suite).get(fiche.id);
  if (!svg?.startsWith('<svg')) throw Error(`Atlas : dessin absent (${fiche.id}).`);
  return svg;
}

/** Voluntary, resumable download. Seen layers count toward the same pack. */
export async function installerAtlas(signal, progression) {
  if (!INDEX_ATLAS || !navigator.serviceWorker?.controller || !globalThis.caches) throw Error('Service worker Atlas indisponible.');
  const { lots, cataloguesSvg } = await manifeste();
  if (!Array.isArray(cataloguesSvg) || cataloguesSvg.length !== 70 || cataloguesSvg.some((c, i) =>
    c.numero !== i + 1 || c.debut !== i * 1000 + 1 || c.fin !== (i + 1) * 1000 ||
    !/^catalogue-\d{3}-[a-f0-9]{16}\.svg$/u.test(c.fichier) || !/^[a-f0-9]{64}$/u.test(c.sha256) ||
    !c.fichier.endsWith(`${c.sha256.slice(0, 16)}.svg`) || !Number.isInteger(c.octets) || c.octets <= 0)) {
    throw Error('Atlas : manifest des dessins SVG invalide.');
  }
  const fichiers = [
    ...[INDEX_ATLAS, ...lots.flatMap(lot => ['calage', 'repertoire', 'dessins'].map(type => cheminLot(lot, type)))]
      .map(fichier => ({ fichier, chemin: `paquets/${fichier}` })),
    ...cataloguesSvg.map(({ fichier }) => ({ fichier, chemin: `catalogues-svg/${fichier}` })),
  ];
  let recus = 0;
  progression(recus, fichiers.length);
  for (let i = 0; i < fichiers.length; i += 6) {
    signal.throwIfAborted();
    const resultats = await Promise.allSettled(fichiers.slice(i, i + 6).map(async ({ fichier, chemin }) => {
      const url = new URL(chemin, import.meta.url).href;
      if (!await caches.match(url)) {
        const res = await fetch(url, { signal });
        if (!res.ok) throw Error(`Atlas : ${res.status} (${fichier}).`);
        await res.arrayBuffer();
        if (!await caches.match(url)) throw Error('Atlas : la copie hors ligne n’a pas pu être conservée.');
      }
      signal.throwIfAborted();
      progression(++recus, fichiers.length);
    }));
    const echec = resultats.find(r => r.status === 'rejected');
    if (echec) throw echec.reason;
  }
}
