// Contrat relu lors de l’ajout d’un lot ; indépendant du manifeste du produit.
import { readFile } from 'node:fs/promises';
import { recitsAttendus } from './atlas-recits.mjs';

export const inventaireAtelier = JSON.parse(await readFile(new URL('./atlas-atelier-inventaire.json', import.meta.url), 'utf8'));
export const ajoutsAttendus = Object.values(inventaireAtelier.lots).reduce((a, b) => a + b, 0);
export const totalAttendu = inventaireAtelier.historique + ajoutsAttendus + recitsAttendus.length;
export const animationsHistoriquesMin = 1420; // Le pilote entier et un témoin historique sur quarante.
