// Contrat relu lors de l’ajout d’un lot ; indépendant du manifeste du produit.
import { readFile } from 'node:fs/promises';
import { recitsAttendus } from './atlas-recits.mjs';

export const inventaireAtelierAvant = JSON.parse(await readFile(new URL('./atlas-atelier-inventaire.json', import.meta.url), 'utf8'));
export const inventairePratique = JSON.parse(await readFile(new URL('./atlas-pratique-inventaire.json', import.meta.url), 'utf8'));
export const avantPratique = inventaireAtelierAvant.historique + inventaireAtelierAvant.cibleAtelier + recitsAttendus.length;
export const inventaireAtelier = { ...inventaireAtelierAvant,
  cibleAtelier: inventaireAtelierAvant.cibleAtelier + inventairePratique.ajouts,
  lots: { ...inventaireAtelierAvant.lots, ...inventairePratique.lots },
};
export const ajoutsAttendus = Object.values(inventaireAtelier.lots).reduce((a, b) => a + b, 0);
export const totalEditorialAttendu = inventaireAtelier.historique + ajoutsAttendus + recitsAttendus.length;
export const totalSvgAttendu = 70_000;
export const totalAttendu = totalEditorialAttendu + totalSvgAttendu;
export const animationsHistoriquesMin = 1420; // Le pilote entier et un témoin historique sur quarante.
