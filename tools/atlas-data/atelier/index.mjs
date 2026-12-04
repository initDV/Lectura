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

import shell03 from './serie-03/shell.mjs';
import systemes03 from './serie-03/systemes.mjs';
import navigateur03 from './serie-03/navigateur.mjs';
import probabilites03 from './serie-03/probabilites.mjs';
import lineaire03 from './serie-03/lineaire.mjs';
import analyse03 from './serie-03/analyse.mjs';
import protection03 from './serie-03/protection.mjs';
import git03 from './serie-03/git.mjs';
import sql03 from './serie-03/sql.mjs';
import algorithmes03 from './serie-03/algorithmes.mjs';
import mesures03 from './serie-03/mesures.mjs';
import apprentissage03 from './serie-03/apprentissage.mjs';

import hote04 from './serie-04/hote.mjs';
import reseau04 from './serie-04/reseau.mjs';
import web04 from './serie-04/web.mjs';
import arithmetique04 from './serie-04/arithmetique.mjs';
import analyse04 from './serie-04/analyse.mjs';
import assurance04 from './serie-04/assurance.mjs';
import git04 from './serie-04/git.mjs';
import sql04 from './serie-04/sql.mjs';
import programmes04 from './serie-04/programmes.mjs';
import composants04 from './serie-04/composants.mjs';
import ia04 from './serie-04/ia.mjs';
import { lotsFondsAtelier } from './serie-05/index.mjs';
import { lotsPratique } from './serie-06/index.mjs';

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
  'atelier-linux-03.json': [...shell03, ...systemes03],
  'atelier-web-03.json': navigateur03,
  'atelier-maths-03.json': [...probabilites03, ...lineaire03, ...analyse03],
  'atelier-defense-03.json': protection03,
  'atelier-git-03.json': git03,
  'atelier-sql-03.json': sql03,
  'atelier-prog-03.json': algorithmes03,
  'atelier-elec-03.json': mesures03,
  'atelier-ia-03.json': apprentissage03,
  'atelier-linux-04.json': [...hote04, ...reseau04],
  'atelier-web-04.json': web04,
  'atelier-maths-04.json': [...arithmetique04, ...analyse04],
  'atelier-defense-04.json': assurance04,
  'atelier-git-04.json': git04,
  'atelier-sql-04.json': sql04,
  'atelier-prog-04.json': programmes04,
  'atelier-elec-04.json': composants04,
  'atelier-ia-04.json': ia04,
  ...lotsFondsAtelier(),
  ...lotsPratique(),
});

export const serialiserLot = fiches => '[\n' + fiches.map(f => '  ' + JSON.stringify(f)).join(',\n') + '\n]\n';
