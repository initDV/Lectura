// Les mêmes données et motifs qu’en PWA, mais aucun JavaScript dans l’APK.
import { mkdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { cles, REGLES_ATLAS } from '../src/modules/atlas/calage.js';
import { DESSIN_CONDENSATION } from '../src/modules/atlas/condensation.js';
import { DESSIN_RESEAU, ID_RESEAU, MOTS_RESEAU } from '../src/modules/atlas/reseau-local.js';
import { ID_CONDENSATION, SCENARIOS } from '../src/modules/atlas/scenarios.js';
import { amorce, chargerCatalogue } from '../src/modules/atlas/catalogue.js';

// Refs.text refuses anything larger, even when the APK compressed it well.
export const LIMITE_INDEX_ATLAS_ANDROID = 4_000_000;

export async function empaqueterAtlas(output, read) {
  const planches = await chargerCatalogue((chemin) => read(`src/modules/atlas/${chemin}`));
  const dossier = join(output, 'atlas');
  const identifiants = new Set();
  const tokens = (liste) => liste?.map(cles).filter(s => s.length) ?? [];
  const fiches = planches.map(fiche => {
    const { id, nom, description, svg, expressions, contextuelles, rappels, scenario, classement, espece } = fiche;
    if (!/^[a-z0-9-]+$/.test(id) || identifiants.has(id) || !svg.startsWith('<svg')) throw Error(`Planche Atlas invalide : ${id}`);
    identifiants.add(id);
    return { id, nom, description, classement, espece, exemple: amorce(fiche) || undefined, expressions: tokens(expressions), rappels: tokens(rappels),
      contextuelles: contextuelles?.map(({ expression, avant, apres }) => ({ mots: cles(expression), avant: tokens(avant), apres: tokens(apres) })),
      gestes: (scenario ?? SCENARIOS[id] ?? []).map(({ mots, suite, zone, trajet }) => ({
        mots: tokens(mots.split('|')), suite: tokens(suite?.split('|')), zone, trajet,
      })),
    };
  });
  const index = JSON.stringify({ fiches,
    regles: Object.fromEntries(Object.entries(REGLES_ATLAS).map(([k, v]) => [k, v.source])),
    reseau: { id: ID_RESEAU, mots: MOTS_RESEAU, dessin: DESSIN_RESEAU },
    condensation: { id: ID_CONDENSATION, dessin: DESSIN_CONDENSATION },
  });
  const taille = Buffer.byteLength(index, 'utf8');
  if (taille > LIMITE_INDEX_ATLAS_ANDROID) {
    throw Error(`Atlas Android : index de ${taille} octets, limite ${LIMITE_INDEX_ATLAS_ANDROID}. Fractionner l’index avant d’ajouter des fiches.`);
  }
  await mkdir(dossier, { recursive: true });
  await writeFile(join(dossier, 'index.json'), index);
  // Un vecteur par fichier pour le chargement à la demande. Borner les fichiers ouverts au build.
  for (let i = 0; i < planches.length; i += 32) {
    await Promise.all(planches.slice(i, i + 32).map(({ id, svg }) => writeFile(join(dossier, `${id}.svg`), svg)));
  }
}
