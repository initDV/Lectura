// Les mêmes sujets qu’en PWA. Le calage est pré-tokenisé ; aucun JavaScript dans l’APK.
import { rm, writeFile } from 'node:fs/promises';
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
