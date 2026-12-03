// Les sources éditoriales restent intactes. Les deux builds livrent les mêmes sujets,
// fractionnés en fichiers indépendants pour ne lire que les données de l’écran courant.
import { createHash } from 'node:crypto';
import { mkdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { amorce } from '../src/modules/atlas/catalogue.js';
import { plierRecherche, FORMAT_ATLAS } from '../src/modules/atlas/format.js';

export const PLAFOND_PAQUET = 500_000;
const MAX_FICHES = 128;
const prefixe = '{"fiches":[', suffixe = ']}';
const vide = prefixe.length + suffixe.length;
const utf8 = s => Buffer.byteLength(s, 'utf8');
const sha256 = s => createHash('sha256').update(s).digest('hex');

export function verifierPlanches(planches) {
  const ids = new Set();
  for (const { id, svg, svgRef } of planches) {
    const referenceValide = svgRef && Number.isInteger(svgRef.catalogue) && svgRef.catalogue > 0 && svgRef.id === id;
    if (!/^[a-z0-9]+(?:-+[a-z0-9]+)*$/u.test(id) || ids.has(id) || !(svg?.startsWith('<svg') || referenceValide)) {
      throw Error(`Planche Atlas invalide : ${id}`);
    }
    ids.add(id);
  }
}

export function ficheRepertoire(fiche) {
  const { id, nom, description, classement, espece, expressions = [], source, svgRef } = fiche;
  return { id, nom, description, classement, espece, source, svgRef, exemple: amorce(fiche) || undefined,
    recherche: plierRecherche([id, nom, description, espece, ...classement, ...expressions].join(' ')) };
}

export function preparerPaquets(planches, couches, supplement = {}) {
  verifierPlanches(planches);
  const types = Object.keys(couches), fichiers = new Map(), lots = [];
  let contenu = [], tailles = [];
  const vider = () => {
    const n = contenu[0]?.length ?? 0;
    if (n) {
      const lot = { n };
      for (const [i, type] of types.entries()) {
        const texte = prefixe + contenu[i].join(',') + suffixe;
        const sha = sha256(texte), fichier = `${type}-${sha.slice(0, 16)}.json`;
        fichiers.set(fichier, texte);
        lot[type] = { fichier, octets: tailles[i], sha256: sha };
      }
      lots.push(lot);
    }
    contenu = types.map(() => []);
    tailles = types.map(() => vide);
  };
  vider();
  for (const fiche of planches) {
    const valeurs = types.map(type => JSON.stringify(couches[type](fiche))), octets = valeurs.map(utf8);
    if (octets.some(n => n + vide > PLAFOND_PAQUET)) throw Error(`Atlas : la fiche ${fiche.id} dépasse ${PLAFOND_PAQUET} octets dans une couche du paquet.`);
    const n = contenu[0].length;
    if (n >= MAX_FICHES || octets.some((o, i) => tailles[i] + o + (n ? 1 : 0) > PLAFOND_PAQUET)) vider();
    for (const [i, texte] of valeurs.entries()) {
      tailles[i] += octets[i] + (contenu[i].length ? 1 : 0);
      contenu[i].push(texte);
    }
  }
  vider();
  const index = JSON.stringify({ ...supplement, format: FORMAT_ATLAS, total: planches.length, lots });
  if (utf8(index) > PLAFOND_PAQUET) throw Error('Atlas : manifeste trop volumineux.');
  return { index, fichiers };
}

export function preparerAtlasWeb(planches, supplement = {}) {
  return preparerPaquets(planches, {
    calage: ({ id, nom, description, expressions, contextuelles, rappels, scenario, ancrage, svgRef }) =>
      ({ id, nom, description, expressions, contextuelles, rappels, scenario, ancrage, svgRef }),
    repertoire: ficheRepertoire,
    dessins: ({ id, svg, svgRef }) => svgRef ? ({ id, svgRef }) : ({ id, svg }),
  }, supplement);
}

export async function ecrirePaquets(dossier, { index, fichiers }, versionne) {
  const nomIndex = versionne ? `index-${sha256(index).slice(0, 16)}.json` : 'index.json';
  await mkdir(dossier, { recursive: true });
  for (const [fichier, contenu] of fichiers) await writeFile(join(dossier, fichier), contenu);
  await writeFile(join(dossier, nomIndex), index);
  return nomIndex;
}
