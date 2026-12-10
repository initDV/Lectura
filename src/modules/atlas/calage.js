// Les planches illustrent les segments déjà datés par Lectura. Pas de redécoupage ni d'horloge Atlas.
import { typeLigne } from '../timeline.js';
import { ID_RESEAU, calerReseau, repererReseau } from './reseau-local.js';
import { calerGestes, compilerScenario, repererGestes } from './gestes.js';

const normaliser = (s) => s.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();
const mots = (s) => [...s.matchAll(/[\p{L}\p{N}_][\p{L}\p{N}\p{M}_]*/gu)];
export const cles = (s) => mots(s).map(([mot]) => normaliser(mot));
// `ligne` est déjà tokenisée : des frontières d’espaces évitent qu’un ‘n’ après
// une lettre non ASCII (Aydın, Daşkəsən) soit pris pour une négation.
const clesDoute = String.raw`ne|n|pas|ni|jamais|aucun|aucune|sans(?! fil(?: |$))|hypothese|peut etre|si|not|never|changeons de sujet|autre sujet|passons a`;
const doute = new RegExp(String.raw`(?:^| )(?:${clesDoute})(?= |$)`, 'u');
const occurrencesDoute = new RegExp(String.raw`(?:^| )(${clesDoute})(?= |$)`, 'gu');
function douteNonCouvert(ligne, liste, candidats) {
  const positions = new Map();
  let offset = 0;
  for (const [i, mot] of liste.entries()) { positions.set(offset, i); offset += mot.length + 1; }
  return [...ligne.matchAll(occurrencesDoute)].some((match) => {
    const debut = match.index + match[0].indexOf(match[1]);
    const premier = positions.get(debut), nombre = match[1].split(' ').length;
    return premier === undefined || !candidats.some(c => c.i <= premier && c.fin >= premier + nombre);
  });
}
const renvoi = /\b(?:dans cet exemple|sur ce dessin|sur cette figure|sur ce schema|ce meme dessin|cette meme figure|ce meme schema|cette meme planche)\b/u;

const exclus = /[?？]|^(?:titre|liste|index|glossaire)\s*:/iu;
const citationsAtlas = /«[^»]*»|“[^”]*”|"[^"\n]*"|`[^`\n]*`/gu;
const emphase = /(?<!\*)\*\*([^*\r\n]+)\*\*(?!\*)/gu;
const liaison = /^[\p{L}\p{N}\p{M}_'’\u2010\u2011\s-]+$/u;
const rupture = /\b(?:mais|cependant|tandis que|alors que)\b/u;
// L’APK reçoit ces mêmes règles, avec les expressions et scénarios déjà tokenisés.
export const REGLES_ATLAS = Object.freeze({ doute, renvoi, exclus, citations: citationsAtlas, liaison, rupture, emphase });

// Le dessin montre l’adaptation à deux écrans, pas n’importe quelle page web.
// On garde l’expression pour la recherche, et les JSON historiques à l’octet.
export const expressionsCalage = fiche => fiche.id === 'web-mobile'
  ? fiche.expressions.filter(e => cles(e).join(' ') !== 'page web') : fiche.expressions;

// Le journal facultatif observe les motifs réellement examinés (1 : exact, 2 : variante).
// Il ne modifie ni leur priorité, ni la continuité, ni les protections du Lecteur.
export function compilerPlanches(planches, journal) {
  const tracer = typeof journal === 'function' ? journal : null;
  const motifs = new Map(), rappels = new Map(), scenarios = new Map();
  for (const fiche of planches) {
    rappels.set(fiche, fiche.rappels.map(s => ` ${cles(s).join(' ')} `));
    const scenario = compilerScenario(fiche, cles);
    if (scenario.length) scenarios.set(fiche, scenario);
    const ajouter = (expression, principal, contexte = null) => {
      const suite = cles(expression), premier = suite[0];
      if (!motifs.has(premier)) motifs.set(premier, []);
      motifs.get(premier).push({ fiche, suite, contexte, ...(tracer && { expression, niveau: principal ? 1 : 2 }) });
    };
    for (const expression of expressionsCalage(fiche)) ajouter(expression, expression === fiche.expressions[0]);
    for (const c of fiche.contextuelles ?? []) ajouter(c.expression, false,
      { avant: (c.avant ?? []).map(cles), apres: (c.apres ?? []).map(cles) });
  }

  function choisir(segment, antecedent, trace) {
    const { texte } = segment;
    const tokens = mots(texte), liste = tokens.map(([mot]) => normaliser(mot)), ligne = liste.join(' ');
    if (exclus.test(texte)) {
      if (trace) trace.raison = 'mention incertaine, négation, question ou titre';
      return null;
    }
    const citations = [...texte.matchAll(citationsAtlas)];
    // Ignore paired Markdown bold delimiters, not punctuation. Keep every source offset.
    const liaisonTexte = texte.replace(emphase, (_, contenu) => `  ${contenu}  `);
    const finMot = (i) => tokens[i].index + tokens[i][0].length;
    const correspond = (suite, i) => {
      if (!suite.length || !suite.every((cle, j) => cle === liste[i + j])) return false;
      const debut = tokens[i].index, fin = finMot(i + suite.length - 1);
      return !citations.some((m) => debut < m.index + m[0].length && fin > m.index) &&
        liaison.test(liaisonTexte.slice(debut, fin));
    };
    const indice = (suites, de, a) => {
      for (let i = de; i < a; i++) if (suites.some(s => i + s.length <= a && correspond(s, i))) return i;
      return -1;
    };
    const candidats = [];
    for (const [i, mot] of liste.entries()) {
      for (const { fiche, suite, contexte, expression, niveau } of motifs.get(mot) ?? []) {
        if (!correspond(suite, i)) continue;
        const fin = i + suite.length;
        if (contexte) {
          const a = contexte.avant.length ? indice(contexte.avant, Math.max(0, i - 16), i) : i;
          const b = contexte.apres.length ? indice(contexte.apres, fin, Math.min(liste.length, fin + 16)) : fin - 1;
          if (a < 0 || b < 0 || /;/u.test(texte.slice(tokens[a].index, finMot(b))) ||
            rupture.test(liste.slice(a, b).join(' '))) continue;
        }
        const motif = trace && { id: fiche.id, expression, niveau, contextuel: Boolean(contexte), debutMot: i, finMot: fin, retenu: false };
        candidats.push({ fiche, i, fin, ...(trace && { motif }) });
        if (trace) trace.correspondances.push(motif);
      }
    }
    if (doute.test(ligne) && douteNonCouvert(ligne, liste, candidats)) {
      if (trace) trace.raison = 'mention incertaine, négation, question ou titre';
      return null;
    }
    // Une expression plus précise prime sur une expression qu'elle contient, mais pas sur un autre sujet.
    const distinctes = new Set();
    let debut = -1, fin = -1, premier = -1;
    for (const c of candidats.sort((a, b) => a.i - b.i || b.fin - a.fin)) {
      if (c.fin < fin || (c.fin === fin && c.i > debut)) continue;
      if (trace) c.motif.retenu = true;
      if (premier < 0) premier = c.i;
      distinctes.add(c.fiche); debut = c.i; fin = c.fin;
    }
    if (distinctes.size > 1) {
      if (trace) trace.raison = 'notions concurrentes';
      return null;
    }
    const fiche = distinctes.values().next().value;
    const rappel = !fiche && antecedent && !citations.length && renvoi.test(ligne) &&
      rappels.get(antecedent).some(s => ` ${ligne} `.includes(s));
    const candidate = fiche ?? antecedent;
    if (!candidate) return null;
    let ancre = segment.debutMs;
    if (candidate.ancrage === 'mention') {
      const parle = Math.min(segment.finMs, segment.speechEndMs ?? segment.finMs) - segment.debutMs;
      if (!fiche || parle <= 0) return null;
      ancre += parle * tokens[premier].index / texte.length;
    }
    const trouver = (suites) => {
      const i = indice(suites, 0, liste.length);
      if (i < 0) return null;
      const n = suites.reduce((n, s) => s.length > n && correspond(s, i) ? s.length : n, 0);
      return [tokens[i].index, finMot(i + n - 1)];
    };
    if (candidate.id === ID_RESEAU) {
      const reseau = repererReseau(segment, trouver);
      if (fiche || rappel || reseau.suite) return { fiche: candidate, reseau };
    } else if (scenarios.has(candidate)) {
      const { marques, suite } = repererGestes(segment, scenarios.get(candidate), trouver);
      if (fiche || rappel || suite) return { fiche: candidate, marques, ancre };
    }
    return fiche || rappel ? { fiche: candidate, ancre } : null;
  }

  return (segments) => {
    const dessins = [];
    let precedent = null;
    for (const s of segments) {
      const type = typeLigne(s.texte.trimStart());
      const trace = tracer && { segment: s, type, correspondances: [], id: null, niveau: null };
      if (!(s.finMs > s.debutMs) || type !== 'parle') {
        if (trace) { trace.raison = type === 'parle' ? 'segment sans durée' : type; tracer(trace); }
        precedent = null;
        continue;
      }
      const continu = precedent?.fin === s.debutMs;
      const choix = choisir(s, continu ? precedent.fiche : null, trace);
      if (trace) {
        trace.id = choix?.fiche.id ?? null;
        const retenues = trace.correspondances.filter(c => c.retenu && c.id === trace.id);
        if (retenues.length) trace.niveau = Math.min(...retenues.map(c => c.niveau));
        trace.raison ??= choix ? (retenues.length ? 'expression reconnue' : 'continuité du sujet') : 'aucun déclencheur certain';
        tracer(trace);
      }
      if (!choix) { precedent = null; continue; }
      const { fiche, reseau, marques, ancre = s.debutMs } = choix;
      if (continu && precedent.fiche === fiche && ancre === s.debutMs) precedent.fin = s.finMs;
      else dessins.push(precedent = { fiche, debut: ancre, fin: s.finMs });
      if (marques?.length) (precedent.gestes ??= []).push(...marques);
      if (reseau) {
        const reperes = precedent.reseau ??= { signaux: [] };
        reperes.routeur ??= reseau.routeur;
        reperes.liens ??= reseau.liens;
        if (reseau.signal) reperes.signaux.push(reseau.signal);
      }
    }
    for (const dessin of dessins) {
      if (dessin.reseau) dessin.reseau = calerReseau(dessin);
      else if (scenarios.has(dessin.fiche)) dessin.gestes = calerGestes(dessin, scenarios.get(dessin.fiche), dessin.gestes ?? []);
    }
    return dessins;
  };
}

/** Dernière planche commencée. Une fenêtre est fermée à droite, même après un saut de lecture. */
export function indexPlanche(planches, ms) {
  let gauche = -1, droite = planches.length - 1;
  while (gauche < droite) {
    const milieu = (gauche + droite + 1) >> 1;
    if (planches[milieu].debut <= ms) gauche = milieu;
    else droite = milieu - 1;
  }
  return gauche;
}

export function opacitePlanche(planche, ms, reduit) {
  if (!planche || ms < planche.debut || ms >= planche.fin) return 0;
  if (reduit) return 1;
  const duree = planche.fin - planche.debut;
  const doux = (x) => { const r = Math.min(1, x); return r * r * (3 - 2 * r); };
  const entree = doux((ms - planche.debut) / Math.min(560, duree * .22));
  const tenue = doux((planche.fin - ms) / Math.min(320, duree * .16));
  return (.25 + .75 * entree) * tenue;
}
