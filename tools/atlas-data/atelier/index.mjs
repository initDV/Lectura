import linux from './linux.mjs';
import web from './web.mjs';
import securite from './securite.mjs';
import git from './git.mjs';
import donnees from './donnees.mjs';
import programmation from './programmation.mjs';
import maths from './maths.mjs';
import electronique from './electronique.mjs';
import ia from './ia.mjs';

// L'ordre fait partie du contrat : les lots s’ajoutent après le Grand Atlas.
export const lotsAtelier = Object.freeze({
  'atelier-linux-01.json': linux,
  'atelier-web-01.json': web,
  'atelier-defense-01.json': securite,
  'atelier-git-01.json': git,
  'atelier-sql-01.json': donnees,
  'atelier-prog-01.json': programmation,
  'atelier-maths-01.json': maths,
  'atelier-elec-01.json': electronique,
  'atelier-ia-01.json': ia,
});

export const serialiserLot = fiches => '[\n' + fiches.map(f => '  ' + JSON.stringify(f)).join(',\n') + '\n]\n';
