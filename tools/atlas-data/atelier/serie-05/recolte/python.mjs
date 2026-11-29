import { join } from 'node:path';
import { dossierSortie, enregistrer, json } from './commun.mjs';
for (const famille of ['maths','ia','prog']) enregistrer(famille,json(join(dossierSortie,`${famille}.brut.json`)));
