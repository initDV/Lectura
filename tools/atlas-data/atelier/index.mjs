import linux from './linux.mjs';
import web from './web.mjs';
import securite from './securite.mjs';
import git from './git.mjs';
import donnees from './donnees.mjs';
import programmation from './programmation.mjs';
import maths from './maths.mjs';
import electronique from './electronique.mjs';
import ia from './ia.mjs';
import unix from './serie-02/unix.mjs';
import interfaceWeb from './serie-02/interface.mjs';
import courbes from './serie-02/courbes.mjs';
import geometrie from './serie-02/geometrie.mjs';
import discretes from './serie-02/discretes.mjs';

import resilience from './serie-02/resilience.mjs';
import versions from './serie-02/versions.mjs';
import requetes from './serie-02/requetes.mjs';
import algorithmes from './serie-02/algorithmes.mjs';
import signaux from './serie-02/signaux.mjs';
import modeles from './serie-02/modeles.mjs';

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
  'atelier-linux-02.json': unix,
  'atelier-web-02.json': interfaceWeb,
  'atelier-maths-02.json': [...courbes, ...geometrie, ...discretes],
  'atelier-defense-02.json': resilience,
  'atelier-git-02.json': versions,
  'atelier-sql-02.json': requetes,
  'atelier-prog-02.json': algorithmes,
  'atelier-elec-02.json': signaux,
  'atelier-ia-02.json': modeles,
});

export const serialiserLot = fiches => '[\n' + fiches.map(f => '  ' + JSON.stringify(f)).join(',\n') + '\n]\n';
