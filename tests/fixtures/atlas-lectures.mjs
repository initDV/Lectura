import { readFile } from 'node:fs/promises';
import { autoTiming, estimateDurationMs } from '../../src/modules/timeline.js';

export const corpusAtlas = new URL('./atlas-lectures.json', import.meta.url);
export const lireCorpusAtlas = async () => JSON.parse(await readFile(corpusAtlas, 'utf8'));
// Même préparation que l’aperçu sans son : un texte entier, pas de SRT ni de mots injectés.
export const segmentsLecture = texte => autoTiming(texte, estimateDurationMs(texte), 1);
