// Les mêmes sujets qu’en PWA. Le calage est pré-tokenisé ; aucun JavaScript dans l’APK.
import { readFile, rm, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { cles, expressionsCalage, REGLES_ATLAS } from '../src/modules/atlas/calage.js';
import { DESSIN_CONDENSATION } from '../src/modules/atlas/condensation.js';
import { DESSIN_RESEAU, ID_RESEAU, MOTS_RESEAU } from '../src/modules/atlas/reseau-local.js';
import { ID_CONDENSATION, SCENARIOS } from '../src/modules/atlas/scenarios.js';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { ecrirePaquets, ficheRepertoire, preparerPaquets } from '../tools/atlas-paquets.mjs';

// Les segments d’index restent nettement sous le plafond de lecture de Refs.text.
export const LIMITE_INDEX_ATLAS_ANDROID = 4_000_000;

export function preparerAtlasAndroid(planches) {
  const tokens = liste => liste?.map(cles).filter(s => s.length) ?? [];
  return preparerPaquets(planches, {
    calage: fiche => {
      const { id, nom, description, contextuelles, rappels, scenario, ancrage } = fiche;
      return { id, nom, description, ancrage, expressions: tokens(expressionsCalage(fiche)), rappels: tokens(rappels),
        contextuelles: contextuelles?.map(({ expression, avant, apres }) => ({ mots: cles(expression), avant: tokens(avant), apres: tokens(apres) })),
        gestes: (scenario ?? SCENARIOS[id] ?? []).map(({ mots, suite, zone, trajet }) => ({
          mots: tokens(mots.split('|')), suite: tokens(suite?.split('|')), zone, trajet,
        })),
      };
    },
    repertoire: ficheRepertoire,
  }, {
    regles: Object.fromEntries(Object.entries(REGLES_ATLAS).map(([k, v]) => [k, v.source])),
    reseau: { id: ID_RESEAU, mots: MOTS_RESEAU, dessin: DESSIN_RESEAU },
    condensation: { id: ID_CONDENSATION, dessin: DESSIN_CONDENSATION },
  });
}

export async function empaqueterAtlas(output, read) {
  const planches = await chargerCatalogue(chemin => read(`src/modules/atlas/${chemin}`));
  const dossier = join(output, 'atlas');
  const paquets = preparerAtlasAndroid(planches);
  await rm(dossier, { recursive: true, force: true }); // uniquement la sortie générée ; aucun lot périmé dans l’APK
  await ecrirePaquets(dossier, paquets, false);
  // Un vecteur par fichier pour la lecture à la demande. Borner les fichiers ouverts au build.
  for (let i = 0; i < planches.length; i += 32) {
    await Promise.all(planches.slice(i, i + 32).map(({ id, svg }) => writeFile(join(dossier, `${id}.svg`), svg)));
  }
}

// Ces dessins appartiennent à Android uniquement ; ils ne vont ni dans le
// catalogue Atlas partagé, ni dans le build ou le cache hors ligne de la PWA.
export async function chargerHologrammesAndroid() {
  const dossier = new URL('./atlas-hologrammes/', import.meta.url);
  const manifest = JSON.parse(await readFile(new URL('index.json', dossier), 'utf8'));
  const definitions = JSON.parse(await readFile(new URL('fiches.json', dossier), 'utf8'));
  const ids = manifest.fiches;
  if (manifest.format !== 1 || !Array.isArray(ids) || !ids.length || manifest.total !== ids.length ||
      new Set(ids).size !== ids.length || definitions.length !== ids.length) {
    throw Error('Atlas HOLO Android : manifeste ou nombre de fiches invalide.');
  }
  const planches = await Promise.all(definitions.map(async (fiche, i) => {
    if (fiche.id !== ids[i] || !/^[a-z0-9]+(?:-[a-z0-9]+)*$/u.test(fiche.id) ||
        !Array.isArray(fiche.classement) || fiche.classement.length !== 3 ||
        !Array.isArray(fiche.expressions) || !fiche.expressions.length || !Array.isArray(fiche.scenario)) {
      throw Error(`Atlas HOLO Android : métadonnées invalides pour ${fiche.id ?? i}.`);
    }
    const svg = await readFile(new URL(`dessins/${fiche.id}.svg`, dossier), 'utf8');
    if (!svg.startsWith('<svg ') || !svg.includes('viewBox="0 0 420 248"') || !svg.trimEnd().endsWith('</svg>') ||
        /<script|<foreignObject|\bhref\s*=|url\(\s*https?:/iu.test(svg)) {
      throw Error(`Atlas HOLO Android : dessin invalide ou distant pour ${fiche.id}.`);
    }
    return { ...fiche, svg };
  }));
  return planches;
}

export async function empaqueterHologrammesAndroid(output) {
  const planches = await chargerHologrammesAndroid();
  const dossier = join(output, 'atlas-hologrammes');
  const tokens = liste => liste?.map(cles).filter(s => s.length) ?? [];
  const paquets = preparerPaquets(planches, {
    calage: fiche => ({
      id: fiche.id, nom: fiche.nom, description: fiche.description, ancrage: fiche.ancrage,
      expressions: tokens(fiche.expressions), rappels: tokens(fiche.rappels),
      contextuelles: fiche.contextuelles?.map(({ expression, avant, apres }) => ({
        mots: cles(expression), avant: tokens(avant), apres: tokens(apres),
      })),
      gestes: fiche.scenario.map(({ mots, suite, zone, trajet }) => ({
        mots: tokens(mots.split('|')), suite: tokens(suite?.split('|')), zone, trajet,
      })),
    }),
    repertoire: ficheRepertoire,
  }, { ids: planches.map(({ id }) => id) });
  await rm(dossier, { recursive: true, force: true });
  await ecrirePaquets(dossier, paquets, false);
  for (let i = 0; i < planches.length; i += 16) {
    await Promise.all(planches.slice(i, i + 16).map(({ id, svg }) => writeFile(join(dossier, `${id}.svg`), svg)));
  }
}
