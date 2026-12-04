// Dessins et textes originaux. Génère les deux collections sans accès réseau.
import { join } from 'node:path';
import { ecrireFiches } from './atlas-data/ecriture.mjs';
import { especes } from './atlas-data/pilote/especes.mjs';
import { anatomie, comportements } from './atlas-data/pilote/notions-faune.mjs';
import { tech } from './atlas-data/pilote/tech.mjs';

const [sortie] = process.argv.slice(2);
if (!sortie) throw Error('Usage : node tools/atlas-pilote.mjs <dossier de sortie>');
if (especes.length !== 70 || anatomie.length !== 15 || comportements.length !== 15) throw Error('Le lot animalier attend 70 espèces, 15 fiches d’anatomie et 15 de comportement.');
await ecrireFiches(join(sortie,'animalier.json'), [...especes, ...anatomie, ...comportements], 100);
await ecrireFiches(join(sortie,'tech.json'), tech, 100);
