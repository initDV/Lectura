// @ts-check
// Chargement des personnages : characters/index.json → fiches JSON → SVG nettoyé et vérifié.
// Ajouter un personnage = déposer un SVG + un JSON (voir docs/ADD_CHARACTER.md), sans toucher au code.
import { piecesSvg, RIG_AICHA } from './character-spec.js';
import { PERSO_DEFAUT } from './project.js';
import { notify } from './errors.js';
import { t } from './i18n.js';

const NS = 'http://www.w3.org/2000/svg';
const BALISES = new Set(['svg', 'g', 'defs', 'rect', 'circle', 'ellipse', 'line', 'path', 'polygon', 'polyline', 'use', 'title', 'desc', 'clipPath']);
const ATTRIBUTS = new Set(['id', 'x', 'y', 'width', 'height', 'rx', 'ry', 'cx', 'cy', 'r', 'x1', 'y1', 'x2', 'y2', 'd', 'points', 'fill',
  'stroke', 'stroke-width', 'stroke-linecap', 'stroke-linejoin', 'opacity', 'fill-opacity', 'stroke-opacity', 'transform', 'viewBox',
  'role', 'aria-label', 'display']);
const BASE = 'characters/';
let index;
const fiches = new Map(), dessins = new Map();
// Never cache a failed fetch or a live, mutable articulated drawing.
function retenir(cache, cle, charger, max) {
  let v = cache.get(cle);
  if (v) cache.delete(cle);
  else v = charger().catch(err => { if (cache.get(cle) === v) cache.delete(cle); throw err; });
  cache.set(cle, v);
  if (cache.size > max) cache.delete(cache.keys().next().value);
  return v;
}

async function fetchOk(url, quoi) {
  let res;
  try {
    res = await fetch(url);
  } catch {
    throw new Error(`Impossible de charger ${quoi} (${url}). Vérifie la connexion pour la première visite.`);
  }
  if (!res.ok) throw new Error(`Fichier introuvable : ${url} (${quoi}, erreur ${res.status}).`);
  return res;
}

async function fiche(id) {
  if (typeof id !== 'string' || !/^[a-z0-9][a-z0-9_-]*$/.test(id)) throw Error('Identifiant de personnage invalide.');
  return retenir(fiches, id, async () => {
    const def = await (await fetchOk(`${BASE}${id}.json`, `le personnage « ${id} »`)).json();
    const nomSvg = /^[a-z0-9][a-z0-9_-]*\.svg$/;
    if (def.id !== id || !nomSvg.test(def.svg) || (def.svgScene && !nomSvg.test(def.svgScene))) throw Error(`Fiche ${id}.json invalide.`);
    return { nom: id, ...def };
  }, 16);
}

/** Only the picker reads the index and the entire catalogue. */
export async function loadCharacters() {
  index ??= fetchOk(`${BASE}index.json`, 'la liste des personnages').then(r => r.json()).catch(err => { index = null; throw err; });
  const { personnages } = await index;
  return Promise.all((Array.isArray(personnages) ? personnages : []).map(id => fiche(id).catch(err => ({ id, nom: id, erreur: err.message, svg: '' }))));
}

/** Recopie un arbre SVG en ne gardant que des formes simples (aucun script, lien externe ou style en ligne). */
function nettoyer(src, mode) {
  if (!BALISES.has(src.localName)) return null;
  const el = document.createElementNS(NS, src.localName);
  for (const a of src.attributes) {
    if (ATTRIBUTS.has(a.name)) el.setAttribute(a.name, a.value);
    else if (a.name === 'href' && a.value.startsWith('#')) el.setAttribute('href', a.value);
    else if (a.name === 'clip-path' && /^url\(#[\w-]+\)$/.test(a.value)) el.setAttribute('clip-path', a.value);
    else if (a.name === 'style') {
      // style="display:none" est interdit par la CSP : on le convertit (CSSOM en direct, attribut pour une vignette)
      for (const decl of a.value.split(';')) {
        const [prop, val] = decl.split(':').map((x) => x && x.trim());
        if (prop !== 'display' || !val) continue;
        if (mode === 'vignette') el.setAttribute('display', val);
        else el.style.display = val;
      }
    }
  }
  for (const child of src.childNodes) {
    if (child.nodeType === 1) {
      const c = nettoyer(child, mode);
      if (c) el.append(c);
    } else if (child.nodeType === 3 && (src.localName === 'title' || src.localName === 'desc')) el.append(child.data);
  }
  return el;
}

async function lireSvg(def, mode) {
  if (def.erreur) throw new Error(def.erreur);
  const txt = await (await fetchOk(BASE + (mode === 'direct' && def.svgScene ? def.svgScene : def.svg), `le dessin de « ${def.nom} »`)).text();
  const doc = new DOMParser().parseFromString(txt, 'image/svg+xml');
  if (doc.querySelector('parsererror') || doc.documentElement.localName !== 'svg') {
    throw new Error(`Le fichier ${def.svg} n'est pas un SVG valide.`);
  }
  const svg = nettoyer(doc.documentElement, mode);
  for (const id of piecesSvg(def)) {
    const sel = `#${id}`;
    if (!svg.querySelector(sel)) throw new Error(`Personnage « ${def.nom} » incomplet : la pièce ${sel} manque dans ${def.svg}.`);
  }
  if (!svg.getAttribute('viewBox')) svg.setAttribute('viewBox', '0 0 240 600');
  return svg;
}

/** SVG prêt à être inséré dans la page et animé par Character. */
export async function loadCharacterSvg(def) {
  const dessin = await retenir(dessins, def.id, () => lireSvg(def, 'direct'), 5);
  const svg = dessin.cloneNode(true);
  svg.setAttribute('aria-label', def.nom);
  if (def.rig === RIG_AICHA) {
    // Garder de l’air pour le béret et les coiffures quand la tête tourne.
    const { x, y, width, height } = svg.viewBox.baseVal;
    svg.setAttribute('viewBox', `${x} ${y - 8} ${width} ${height + 8}`);
    svg.setAttribute('preserveAspectRatio', 'xMidYMid meet');
  } else svg.setAttribute('preserveAspectRatio', 'xMidYMax meet');
  return svg;
}

/** Vignette (data URL) du personnage au repos, pour les listes de choix. */
export async function thumbnailUrl(def) {
  const svg = await lireSvg(def, 'vignette');
  svg.setAttribute('xmlns', NS);
  return 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(new XMLSerializer().serializeToString(svg));
}

export async function getCharacter(id) {
  try { return await fiche(id); } catch { return null; }
}

export async function loadProjectCharacter(projet) {
  const charger = async id => {
    const def = await fiche(id);
    return { def, svg: await loadCharacterSvg(def) };
  };
  try { return await charger(projet.personnageId); }
  catch (err) {
    if (projet.personnageId === PERSO_DEFAUT) throw err;
    notify(t('scene.persoIntrouvable', { id: projet.personnageId }), 'warn');
    return charger(PERSO_DEFAUT);
  }
}
