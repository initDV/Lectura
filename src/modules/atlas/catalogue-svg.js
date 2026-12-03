import { chargerCatalogue } from './catalogue.js';
import { plierRecherche } from './format.js';

const SVG_NS = 'http://www.w3.org/2000/svg';
const DOSSIER = new URL('./catalogues-svg/', import.meta.url);
const CACHE_MAX = 2;
let indexCharge, metadonneesCharge;
const cataloguesCharges = new Map();

function validerIndexSvg(index) {
  if (index.format !== 1 || index.total !== 70000 || index.parCatalogue !== 1000 ||
    !Array.isArray(index.catalogues) || index.catalogues.length !== 70 ||
    index.catalogues.some((c, i) => c.numero !== i + 1 || c.debut !== i * 1000 + 1 || c.fin !== (i + 1) * 1000 ||
      !/^catalogue-\d{3}(?:-[a-f0-9]{16})?\.svg$/u.test(c.fichier) || !/^[a-f0-9]{64}$/u.test(c.sha256) ||
      !Number.isInteger(c.octets) || c.octets <= 0 || !Array.isArray(c.familles) || !c.familles.every(f => typeof f === 'string'))) {
    throw Error('Atlas SVG : index invalide.');
  }
  return index;
}

export async function lireIndexCataloguesSvg() {
  if (!indexCharge) {
    indexCharge = fetch(new URL('index.json', DOSSIER)).then(async (res) => {
      if (!res.ok) throw Error(`Atlas SVG : ${res.status} (index.json).`);
      return validerIndexSvg(await res.json());
    }).catch((err) => { indexCharge = null; throw err; });
  }
  return indexCharge;
}

export async function lireMetadonneesCataloguesSvg() {
  if (!metadonneesCharge) {
    metadonneesCharge = (async () => {
      if (!globalThis.DecompressionStream) throw Error('Atlas SVG : décompression gzip indisponible dans ce navigateur.');
      const res = await fetch(new URL('fiches.json.gz', DOSSIER));
      if (!res.ok) throw Error(`Atlas SVG : ${res.status} (fiches.json.gz).`);
      if (!res.body) throw Error('Atlas SVG : flux des métadonnées indisponible.');
      const flux = res.body.pipeThrough(new globalThis.DecompressionStream('gzip'));
      const metadonnees = await new Response(flux).json();
      if (metadonnees.format !== 1 || !Array.isArray(metadonnees.catalogues) || metadonnees.catalogues.length !== 70 ||
        metadonnees.catalogues.some(fiches => !Array.isArray(fiches) || fiches.length !== 1000 ||
          fiches.some(f => !Array.isArray(f) || f.length !== 3 || !f.every(v => typeof v === 'string')))) {
        throw Error('Atlas SVG : métadonnées invalides.');
      }
      return metadonnees;
    })().catch((err) => { metadonneesCharge = null; throw err; });
  }
  return metadonneesCharge;
}

function expressionSvg(nom) {
  return nom.replace(/[^\p{L}\p{N}\p{M}_'’\s-]+/gu, ' ').replace(/\s+/gu, ' ').trim();
}

function classementSvg(id, familles, variante) {
  const regles = [
    [/^a-geo-territoire-/u, ['Géographie', 'Territoires']],
    [/^a-geo-ville-/u, ['Géographie', 'Villes']],
    [/^a-geo-region-/u, ['Géographie', 'Régions']],
    [/^a-geo-lac-/u, ['Géographie', 'Lacs']],
    [/^a-geo-cours-eau-/u, ['Géographie', 'Cours d’eau']],
    [/^a-geo-/u, ['Géographie', 'Cartes']],
    [/^a-ciel-messier-/u, ['Astronomie', 'Ciel profond']],
    [/^a-ciel-etoile-/u, ['Astronomie', 'Étoiles']],
    [/^a-ciel-exoplanete-/u, ['Astronomie', 'Exoplanètes']],
    [/^a-ciel-constellation-/u, ['Astronomie', 'Constellations']],
    [/^a-ciel-/u, ['Astronomie', 'Cartes célestes']],
    [/^a-animal-/u, ['Sciences', 'Mesures animales']],
    [/^a-element-/u, ['Sciences', 'Chimie']],
    [/^a-(?:math|triangle|fraction)-/u, ['Mathématiques', 'Notions']],
    [/^a-holo-/u, ['Holo', 'Hologrammes']],
    [/^a-recit-/u, ['Société et culture', 'Récits']],
    [/^a-tech-/u, ['Tech', 'Notions']],
    [/^a-atelier-maths-/u, ['Mathématiques', 'Notions']],
    [/^a-atelier-defense-/u, ['Tech', 'Sécurité numérique']],
    [/^a-atelier-linux-/u, ['Tech', 'Systèmes']],
    [/^a-atelier-web-/u, ['Tech', 'Développement Web']],
    [/^a-atelier-pratique-(?:java|python|go|node|termux|github)-/u, ['Tech', 'Programmation']],
    [/^a-atelier-git-/u, ['Tech', 'Outils de développement']],
    [/^a-atelier-sql-/u, ['Tech', 'Données']],
    [/^a-atelier-prog-/u, ['Tech', 'Programmation']],
    [/^a-atelier-elec-/u, ['Tech', 'Électronique']],
    [/^a-atelier-ia-/u, ['Tech', 'IA']],
  ];
  const regle = regles.find(([motif]) => motif.test(id));
  if (regle) return [...regle[1], variante || 'Atlas SVG'];
  const famille = familles.find(f => f !== 'Tech' && f !== 'Atlas SVG') ?? familles[0] ?? 'Atlas SVG';
  const domaine = ['Géographie', 'Astronomie', 'Mathématiques', 'Holo', 'Récits'].includes(famille)
    ? famille : ['Animalier', 'Mesures animales', 'Chimie'].includes(famille) ? 'Sciences' : 'Tech';
  return [domaine, famille, variante || 'Atlas SVG'];
}

export function creerFichesCatalogueSvg(metadonnees, index) {
  validerIndexSvg(index);
  if (metadonnees.format !== 1 || !Array.isArray(metadonnees.catalogues) || metadonnees.catalogues.length !== index.catalogues.length) {
    throw Error('Atlas SVG : manifeste et métadonnées incompatibles.');
  }
  const fiches = [];
  for (const [i, entree] of index.catalogues.entries()) {
    const groupe = metadonnees.catalogues[i];
    if (!Array.isArray(groupe) || groupe.length !== index.parCatalogue) throw Error(`Atlas SVG : catalogue ${entree.numero} incomplet dans les métadonnées.`);
    for (const [id, nom, description] of groupe) {
      if (!/^[a-z0-9]+(?:-+[a-z0-9]+)*$/u.test(id) || !nom.trim() || !description.trim()) {
        throw Error(`Atlas SVG : métadonnée invalide (${id}).`);
      }
      const variante = nom.includes(' — ') ? nom.slice(nom.lastIndexOf(' — ') + 3).trim() : 'Atlas SVG';
      fiches.push({ id, nom, description,
        classement: classementSvg(id, entree.familles, variante),
        expressions: [], rappels: [], svgRef: { catalogue: entree.numero, id },
      });
    }
  }
  if (fiches.length !== index.total || new Set(fiches.map(f => f.id)).size !== fiches.length) {
    throw Error('Atlas SVG : identifiants manquants ou répétés.');
  }
  const occurrences = new Map(), declencheurs = new Map();
  for (const fiche of fiches) {
    const declencheur = expressionSvg(fiche.nom), cle = plierRecherche(declencheur);
    declencheurs.set(fiche.id, declencheur);
    occurrences.set(cle, (occurrences.get(cle) ?? 0) + 1);
  }
  for (const fiche of fiches) {
    // Les séparateurs graphiques sont retirés pour respecter la liaison parlée ; les titres répétés restent consultables seulement.
    const declencheur = declencheurs.get(fiche.id);
    if (declencheur && occurrences.get(plierRecherche(declencheur)) === 1) {
      fiche.expressions.push(declencheur);
      fiche.exemple = `Voici ${declencheur}.`;
    }
  }
  return fiches;
}

export function assemblerCatalogueComplet(catalogue, index, metadonnees) {
  const ajouts = creerFichesCatalogueSvg(metadonnees, index);
  const ids = new Set(catalogue.map(f => f.id));
  if (ids.size !== catalogue.length || ajouts.some(f => ids.has(f.id))) {
    throw Error('Atlas SVG : identifiant déjà présent dans le catalogue Atlas.');
  }
  const declencheurs = new Set();
  for (const fiche of catalogue) {
    for (const expression of [...(fiche.expressions ?? []), ...(fiche.contextuelles ?? []).map(c => c.expression)]) {
      const cle = plierRecherche(expression);
      if (cle) declencheurs.add(cle);
    }
  }
  for (const fiche of ajouts) {
    for (const expression of fiche.expressions) {
      const cle = plierRecherche(expression);
      if (declencheurs.has(cle)) throw Error(`Atlas SVG : déclencheur déjà utilisé (${expression}).`);
      declencheurs.add(cle);
    }
  }
  return catalogue.concat(ajouts);
}

export async function chargerCatalogueComplet(lire, lireMetadonnees = lireMetadonneesCataloguesSvg) {
  const [catalogue, index, metadonnees] = await Promise.all([
    chargerCatalogue(lire), lire('catalogues-svg/index.json'), lireMetadonnees(),
  ]);
  return assemblerCatalogueComplet(catalogue, index, metadonnees);
}

function texteDirect(node, nom) {
  return [...node.children].find((e) => e.localName === nom)?.textContent?.trim() ?? '';
}

async function telechargerCatalogueSvg(entree, signal) {
  const res = await fetch(new URL(entree.fichier, DOSSIER), { signal });
  if (!res.ok) throw Error(`Atlas SVG : ${res.status} (${entree.fichier}).`);
  const bytes = await res.arrayBuffer();
  if (globalThis.crypto?.subtle) {
    const digest = await crypto.subtle.digest('SHA-256', bytes);
    const hex = Array.from(new Uint8Array(digest), (n) => n.toString(16).padStart(2, '0')).join('');
    if (hex !== entree.sha256) throw Error(`Atlas SVG : empreinte invalide (${entree.fichier}).`);
  }
  const documentSvg = new DOMParser().parseFromString(new TextDecoder().decode(bytes), 'image/svg+xml');
  const root = documentSvg.documentElement;
  if (root.localName !== 'svg' || root.namespaceURI !== SVG_NS || documentSvg.querySelector('parsererror')) {
    throw Error(`Atlas SVG : XML invalide (${entree.fichier}).`);
  }
  const groupes = [...root.getElementsByTagNameNS(SVG_NS, 'g')].filter((g) => g.getAttribute('data-drawing') === '1');
  if (groupes.length !== entree.fin - entree.debut + 1) throw Error(`Atlas SVG : catalogue incomplet (${entree.fichier}).`);
  const serializer = new XMLSerializer();
  const style = [...root.children].find((e) => e.localName === 'style');
  const defs = [...root.children].find((e) => e.localName === 'defs');
  if (!style || !defs) throw Error(`Atlas SVG : style ou définitions absents (${entree.fichier}).`);
  const ressources = serializer.serializeToString(style) + serializer.serializeToString(defs);
  const ids = new Set();
  const dessins = groupes.map((g) => {
    const id = g.getAttribute('id'), titre = texteDirect(g, 'title'), description = texteDirect(g, 'desc');
    if (!id || ids.has(id) || !titre || !description) throw Error(`Atlas SVG : dessin mal nommé (${entree.fichier}).`);
    ids.add(id);
    return { id, titre, description, recherche: plierRecherche(`${id} ${titre} ${description}`), groupe: g };
  });
  const parId = new Map(dessins.map(dessin => [dessin.id, dessin]));
  return { entree, dessins, parId, serializer, ressources };
}

export async function chargerCatalogueSvg(entree, signal) {
  if (!entree) throw Error('Atlas SVG : catalogue introuvable.');
  if (signal?.aborted) throw signal.reason ?? new globalThis.DOMException('Aborted', 'AbortError');
  let suite = cataloguesCharges.get(entree.numero);
  if (suite) cataloguesCharges.delete(entree.numero);
  else {
    suite = telechargerCatalogueSvg(entree, signal).catch(err => {
      if (cataloguesCharges.get(entree.numero) === suite) cataloguesCharges.delete(entree.numero);
      throw err;
    });
  }
  cataloguesCharges.set(entree.numero, suite);
  if (cataloguesCharges.size > CACHE_MAX) cataloguesCharges.delete(cataloguesCharges.keys().next().value);
  return suite;
}

export function svgDessinCatalogue(dessin, catalogue, format = 'fiche') {
  const groupe = dessin.groupe.cloneNode(true);
  groupe.removeAttribute('transform');
  const dessinSerialise = catalogue.serializer.serializeToString(groupe);
  if (format === 'vignette') {
    return `<svg xmlns="${SVG_NS}" width="220" height="180" viewBox="0 0 220 180">${catalogue.ressources}${dessinSerialise}</svg>`;
  }
  // Centre chaque cellule 220 × 180 dans la même zone 420 × 248 que les autres fiches.
  return `<svg xmlns="${SVG_NS}" width="420" height="248" viewBox="0 0 420 248">${catalogue.ressources}<g transform="translate(58.444444 0) scale(1.3777778)">${dessinSerialise}</g></svg>`;
}

export async function dessinerReferenceSvg(reference) {
  if (!reference || !Number.isInteger(reference.catalogue) || !reference.id) throw Error('Atlas SVG : référence de dessin invalide.');
  const index = await lireIndexCataloguesSvg();
  const entree = index.catalogues[reference.catalogue - 1];
  if (!entree || entree.numero !== reference.catalogue) throw Error(`Atlas SVG : catalogue ${reference.catalogue} introuvable.`);
  const catalogue = await chargerCatalogueSvg(entree);
  const dessin = catalogue.parId.get(reference.id);
  if (!dessin) throw Error(`Atlas SVG : dessin absent (${reference.id}).`);
  return svgDessinCatalogue(dessin, catalogue);
}
