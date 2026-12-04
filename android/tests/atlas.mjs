// Control the Java planner against the shared Atlas, Android-only HOLOs and representative edge cases.
import { readFile } from 'node:fs/promises';
import { gunzipSync } from 'node:zlib';
import { chargerCatalogueComplet } from '../../src/modules/atlas/catalogue-svg.js';
import { totalAttendu, ajoutsAttendus, animationsHistoriquesMin } from '../../tests/fixtures/atlas-inventaire.mjs';
import { casAtelier02 } from '../../tests/fixtures/atlas-atelier-02.mjs';
import { casAtelier03 } from '../../tests/fixtures/atlas-atelier-03.mjs';
import { casAtelier04 } from '../../tests/fixtures/atlas-atelier-04.mjs';
import { casAtelier05 } from '../../tests/fixtures/atlas-atelier-05.mjs';
import { ID_RECETTE_LINUX, texteLinux, exclusionsLinux } from '../../tests/fixtures/atlas-linux.mjs';
import { casGrandAtlas } from '../../tests/fixtures/atlas-grand.mjs';
import { casPilote } from '../../tests/fixtures/atlas-pilote.mjs';
import { casWebMobile } from '../../tests/fixtures/atlas-web-mobile.mjs';
import { lireCorpusAtlas, segmentsLecture } from '../../tests/fixtures/atlas-lectures.mjs';
import { compilerPlanches } from '../../src/modules/atlas/calage.js';
import { chargerHologrammesAndroid } from '../atlas-assets.mjs';
import { casRecits, lireRecit } from '../../tests/fixtures/atlas-recits.mjs';
import { casPratique, textePratique } from '../../tests/fixtures/atlas-pratique.mjs';
import { casInformatiqueGenerale, texteInformatiqueGenerale } from '../../tests/fixtures/atlas-informatique-generale.mjs';

export async function atlasFixture() {
  const lire = async (chemin) => JSON.parse(await readFile(new URL(`../../src/modules/atlas/${chemin}`, import.meta.url), 'utf8'));
  const lireMetadonnees = async () => JSON.parse(gunzipSync(await readFile(new URL('../../src/modules/atlas/catalogues-svg/fiches.json.gz', import.meta.url))).toString('utf8'));
  const planches = await chargerCatalogueComplet(lire, lireMetadonnees);
  if (planches.length !== totalAttendu) throw Error(`Atlas : ${totalAttendu} planches attendues`);
  const hologrammes = await chargerHologrammesAndroid();
  const ids = new Set(planches.map(({ id }) => id));
  for (const { id } of hologrammes) {
    if (ids.has(id)) throw Error(`Atlas HOLO Android : ID déjà présent : ${id}`);
    ids.add(id);
  }
  const catalogue = [...planches, ...hologrammes];
  const compiler = compilerPlanches(catalogue);
  const segment = (texte, debutMs = 0, finMs = 7000, speechEndMs) => ({ texte, debutMs, finMs, speechEndMs });
  const reconnaissance = catalogue.map(({ expressions, id, classement, svgRef }) => {
    for (const phrase of expressions) {
      const cue = segment(`Voici ${phrase}.`);
      if (compiler([cue])[0]?.fiche.id === id) return [cue.texte, id, classement, svgRef ?? null];
    }
    if (svgRef && !expressions.length) return [null, id, classement, svgRef];
    throw Error(`Atlas : aucun déclencheur reconnu pour ${id}`);
  });
  const cases = [
    [segment('Dans un réseau local, le routeur relie les appareils.', 0, 3000),
      segment('Les appareils échangent des données.', 3000, 5000), segment('La lecture continue.', 5000, 7000)],
    [segment('Dans un réseau local, le routeur relie les appareils.', 0, 3000, 2710),
      segment('Les appareils échangent des données.', 3300, 5000)],
    [segment('Voici un prisme optique. Le rayon de lumière blanche arrive.', 1000, 3200, 2800),
      segment('Les couleurs se séparent du rouge au violet.', 3200, 5600, 5200), segment('La lecture reprend.', 6200, 9200)],
    [segment('La vapeur redevient liquide.', 0, 1900), segment('C’est la condensation sur un verre très froid.', 1900, 4000),
      segment('Sur ce dessin, les gouttes liquides sont au bord.', 4000, 6100), segment('# gouttes liquides', 6100, 6100),
      segment('Sur ce dessin, les gouttes liquides sont au bord.', 6100, 8000)],
    [segment('Voici l’atome d’oxygène. Le numéro atomique correspond aux protons.', 400, 4200, 3900),
      segment('On examine la répartition des électrons.', 4200, 7100), segment('On termine la lecture.', 7100, 9000)],
    [segment('Voici la fonction affine. On mesure la pente.', 0, 4400, 4000),
      segment('La droite coupe l’axe vertical.', 4400, 7200), segment('Puis on lit la suite.', 7300, 9000)],
    ...['On cite « réseau local ».', 'On ne parle pas de réseau local.', 'Un réseau local ?', 'Titre : réseau local',
      '  # réseau local', '$ réseau local', 'Un réseau local et le cycle de l’eau.', 'Un surréseau localisé.',
      'Le RÉSEAU\u00a0local relie les appareils.', 'We learn how to spot the machines on a network.',
      'The condensation on a cold glass is visible.', 'The glass appears; condensation occurs.',
      'Ils ouvrent la chaussée, construisent le tunnel à faible profondeur puis referment la rue.',
      'Ils ouvrent la chaussée, posent un tunnel à faible profondeur mais referment la rue.',
      'Ils citent « ouvrent la chaussée », parlent du tunnel à faible profondeur puis referment la rue.',
      'On décrit la re\u0301flexion et la réfraction.', 'An optical prism separates the colours.',
      'Voici la carte du Burkina Faso.', 'On voit le lac Malawi.', 'Voici la carte du Malawi.',
      'Voici la carte du Tchad.', 'Voici le lac Tchad.', 'Voici la carte du Nicaragua.', 'Voici le lac Nicaragua.',
      'Le Nicaragua.', 'La carte du Burkina Faso et le lac Malawi.', 'Voici Mercure.', 'Voici M31.',
      'Voici la constellation Serpens Caput.', 'Voici la constellation Serpens Cauda.', 'Voici le catalogue Messier 31.',
      'Voici un triangle rectangle.', 'Calculons un pourcentage.', 'Voici le théorème de Pythagore.',
      'Voici un triangle de Pascal.', 'Voici la planète Mercure.', 'Or, on lit la suite.', 'Voici l’élément mercure.',
      'Voici le numéro atomique 118.', 'Voici l’élément numéro 119.'].map(text => [segment(text)]),
    ...[...casRecits, ...casPilote, ...casWebMobile, ...casGrandAtlas, ...casAtelier02, ...casAtelier03, ...casAtelier04, ...casAtelier05,
      ...casPratique, ...casInformatiqueGenerale, ...exclusionsLinux.map(texte => [texte])].map(([texte]) => [segment(texte)]),
    [segment('Le python royal mue.', 0, 3000), segment('J’écris un script en Python.', 3000, 6000), segment('Python.', 6000, 9000)],
  ].map(segments => cas(segments));
  // Parity on untouched prose uses Web timings, not the Web result as a relevance label.
  const lectures = (await lireCorpusAtlas()).map(({ id, texte }) => ({ id, ...cas(segmentsLecture(texte)) }));
  const recits = [{ id: 'train-minuit', ...cas(segmentsLecture(await lireRecit())) }];
  const aliasAtelier = planches.filter(f => f.id.startsWith('atelier-')).flatMap(f => f.expressions.map(e => {
    const temoin = cas([segment(`Voici ${e}.`)]);
    if (temoin.windows.length !== 1 || temoin.windows[0].id !== f.id) throw Error(`Alias Atelier invalide : ${f.id} · ${e}`);
    return { id: f.id, ...temoin };
  }));
  const atelier = cas(segmentsLecture(texteLinux));
  return { aliasAtelier, reconnaissance, base: { totalAttendu: catalogue.length,
    animationsMin: animationsHistoriquesMin + ajoutsAttendus + hologrammes.length,
    cases, lectures, recits, atelier: [{ id: ID_RECETTE_LINUX, ...atelier },
      { id: 'atlas-pratique', ...cas(segmentsLecture(textePratique)) },
      { id: 'informatique-generale', ...cas(segmentsLecture(texteInformatiqueGenerale)) }] } };

  function cas(segments) {
    return { segments, windows: compiler(segments).map(({ fiche, debut, fin, gestes, reseau }) => ({
      id: fiche.id, debut, fin, reseau,
      gestes: gestes?.map(({ geste, debut, fin, survol }) => [geste.index, debut, fin, survol]),
    })) };
  }
}
