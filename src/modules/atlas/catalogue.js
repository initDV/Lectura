// Une liste commune : PWA, répertoire, build Android et tests. On annote les anciennes
// planches à la lecture, sans modifier leurs dessins, leurs expressions ou leur ordre.
const historiques = [
  [/^(?:informatique-systemes-|systeme$)/u, ['Tech', 'Systèmes', 'Terminal et fichiers']],
  [/^(?:informatique-reseaux-|reseau-local$)/u, ['Tech', 'Réseaux', 'Bases']],
  [/^(?:informatique-cyber-|cybersecurite$)/u, ['Tech', 'Sécurité numérique', 'Bases']],
  [/^(?:informatique-dev-|code-source$|test-unitaire$|algorithme-tri$)/u, ['Tech', 'Programmation', 'Bases']],
  [/^(?:web-mobile|interface)$/u, ['Tech', 'Web et API', 'Interfaces']],
  [/^(?:base-sql|analyse-donnees)$/u, ['Tech', 'Données', 'Bases']],
  [/^modele-ia$/u, ['Tech', 'IA', 'Bases']],
  [/^cloud$/u, ['Tech', 'Infrastructure', 'Bases']],
  [/^(?:circuit-|processeur$|energie-)/u, ['Tech', 'Électronique', 'Circuits et composants']],
  [/^informatique-materiel-/u, ['Tech', 'Systèmes', 'Matériel']],
  [/^vue-mecanismes$/u, ['Tech', 'Mécanique', 'Mécanismes']],
  [/^(?:astronomie-|vue-systeme-solaire$)/u, ['Astronomie', 'Repères', 'Système solaire']],
  [/^(?:math-|triangle$|fraction$)/u, ['Mathématiques', 'Notions', 'Géométrie et calcul']],
  [/^(?:meteo-|terre-|vue-(?:cycle-eau|cartographie|sols)$|temps-heure-fuseau-horaire$)/u, ['Géographie', 'Terre', 'Reliefs et cycles']],
  [/^(?:physique-|chimie-|matiere-|vue-(?:optique|etats-matiere)$)/u, ['Sciences', 'Matière et phénomènes', 'Bases']],
  [/^(?:vivant-|circulation$|vue-ecologie$)/u, ['Sciences', 'Le vivant', 'Corps et milieu']],
  [/^(?:surveillance$|soins-)/u, ['Sciences', 'Santé', 'Suivi et soins']],
  [/^(?:histoire-|frise$)/u, ['Société et culture', 'Histoire', 'Temps et sources']],
  [/^(?:litterature-|humour-|vue-(?:point-de-vue|grammaire|jeux-de-mots|argument)$)/u, ['Société et culture', 'Langue et textes', 'Expression et lecture']],
  [/^(?:sociologie-|vue-groupes-sociaux$)/u, ['Société et culture', 'Sociologie', 'Groupes et normes']],
  [/^(?:vente$|vue-(?:budget|contrats)$)/u, ['Société et culture', 'Économie et droit', 'Échanges et accords']],
  [/^vue-musique$/u, ['Société et culture', 'Arts', 'Musique']],
  [/^vue-(?:memoire|evaluation)$/u, ['Société et culture', 'Apprentissage', 'Mémoire et évaluation']],
  [/^(?:mobilite-|vue-mobilite$)/u, ['Vie quotidienne', 'Mobilité', 'Transports']],
];
const classeHistorique = id => historiques.find(([motif]) => motif.test(id))?.[1] ?? ['Vie quotidienne', 'Usages', 'Gestes et repères'];

// `lire(chemin)` retourne le JSON parsé ou une chaîne. Les données restent hors ligne.
export async function chargerCatalogue(lire) {
  const json = async (chemin) => {
    const valeur = await lire(chemin);
    return typeof valeur === 'string' ? JSON.parse(valeur) : valeur;
  };
  const [planches, { total, collections, classements }] = await Promise.all([json('planches.json'), json('collections/index.json')]);
  const ajouts = await Promise.all(collections.map(async (nom) => (await json(`collections/${nom}`)).map(fiche =>
    ({ ...fiche, classement: fiche.classement ?? classements?.[nom] }))));
  const resultats = planches.map(fiche => ({ ...fiche, classement: classeHistorique(fiche.id) })).concat(...ajouts);
  if (resultats.length !== total || resultats.some(({ classement }) => !Array.isArray(classement) || classement.length !== 3 || classement.some(nom => typeof nom !== 'string' || !nom.trim()))) {
    throw Error('Atlas : inventaire incohérent.');
  }
  return resultats;
}

let embarque;
export function catalogueEmbarque() {
  const lire = async chemin => {
    const res = await fetch(new URL(chemin, import.meta.url));
    if (!res.ok) throw Error(`Atlas : ${res.status}`);
    return res.json();
  };
  return embarque ??= chargerCatalogue(lire).catch(err => { embarque = null; throw err; });
}

// Le répertoire peut suggérer une phrase de lecture sans modifier le projet.
export const amorce = fiche => /^(?:animal|tech)-/u.test(fiche.id)
  ? `À observer : ${fiche.expressions[0]}.` : '';
