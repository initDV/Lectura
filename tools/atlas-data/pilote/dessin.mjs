import { xml } from '../ecriture.mjs';

const n = x => Number(x.toFixed(2));
const coords = points => points.map(p => p.map(n).join(',')).join(' ');
export const ENCRE = '#183746';
export const rect = (x, y, w, h, fill, r = 0, c = 'none', ep = 1.5) =>
  `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}" stroke="${c}" stroke-width="${ep}"/>`;
export const disque = (x, y, r, fill, c = 'none', ep = 1.5) =>
  `<circle cx="${x}" cy="${y}" r="${r}" fill="${fill}" stroke="${c}" stroke-width="${ep}"/>`;
export const ovale = (x, y, a, b, fill, c = 'none', ep = 1.5) =>
  `<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${fill}" stroke="${c}" stroke-width="${ep}"/>`;
export const forme = (d, fill, stroke = ENCRE, ep = 2) => `<path d="${d}" fill="${fill}" stroke="${stroke}" stroke-width="${ep}" stroke-linejoin="round" stroke-linecap="round"/>`;
export const trait = (points, c = ENCRE, ep = 2, dash = false) =>
  `<polyline points="${coords(points)}" fill="none" stroke="${c}" stroke-width="${ep}" stroke-linecap="round" stroke-linejoin="round"${dash ? ' stroke-dasharray="4 5"' : ''}/>`;
export const groupe = (x, y, dessin, echelle = 1) => `<g transform="translate(${x} ${y}) scale(${echelle})">${dessin}</g>`;
export const texte = (x, y, label, c, taille = 15, align = 'start', poids = 600) =>
  `<text x="${x}" y="${y}" text-anchor="${align}" font-family="sans-serif" font-size="${n(taille)}" font-weight="${poids}" fill="${c}">${xml(label)}</text>`;

export function lignes(label, max) {
  const rows = [''];
  for (const mot of label.split(' ')) {
    const ligne = rows.at(-1);
    if (ligne && ligne.length + mot.length + 1 > max) rows.push(mot);
    else rows[rows.length - 1] = ligne ? `${ligne} ${mot}` : mot;
  }
  return rows;
}

export function fleche(a, b, c, ep = 2, tirets = false) {
  const angle = Math.atan2(b[1] - a[1], b[0] - a[0]);
  const p = delta => [b[0] - 8 * Math.cos(angle + delta), b[1] - 8 * Math.sin(angle + delta)];
  return trait([a, b], c, ep, tirets) + trait([p(-.49), b, p(.49)], c, ep);
}

// Cartes non interactives : aucun SVG externe, texte lisible sans police embarquée.
const themes = {
  'Animalier': { bg: '#eef3e6', cadre: '#97b6a1', encre: '#163e33', sous: '#426d5c', zone: '#dce9dd', couleurs: ['#1b705e', '#944b2d', '#345c83', '#7b4d79'] },
  'Tech': { bg: '#132535', cadre: '#42667d', encre: '#f2f9fc', sous: '#b3ccda', zone: '#1c3447', couleurs: ['#71dec7', '#ffcb82', '#9dc7ff', '#ddb8f4'] },
};
export function planche({ nom, classement }, art, pied) {
  const { bg, cadre, encre, sous } = themes[classement[0]];
  return `<svg xmlns="http://www.w3.org/2000/svg" role="img" aria-label="${xml(nom)}" viewBox="0 0 420 248">` +
    rect(7, 7, 406, 234, bg, 15, cadre, 2) +
    texte(24, 29, classement[0].toUpperCase() + '  /  ' + classement[1].toUpperCase(), sous, 11, 'start', 700) +
    texte(24, 53, nom, encre, Math.min(20, 365 / (.65 * nom.length)), 'start', 700) +
    trait([[24, 63], [396, 63]], cadre, 1) +
    `<g id="diagramme">${art}</g>` +
    (pied ? texte(210, 228, pied, sous, Math.min(12, 377 / (.57 * pied.length)), 'middle', 650) : '') + '</svg>';
}

// Glyphes originaux 40 × 40. Les graphes distinguent des rôles et de vraies relations,
// pas seulement du texte ou une variation de couleur. Pas de marqueurs SVG natifs.
const glyphes = {
  navigateur: 'M3 6h34v28H3zM3 14h34M8 10h1m4 0h1m4 0h1M10 22h20m-20 6h13',
  mobile: 'M11 2h18v36H11zM11 9h18M11 30h18m-11 4h4',
  monde: 'M20 3a17 17 0 1 1 0 34 17 17 0 1 1 0-34zM3 20h34m-31-9h28M6 29h28M20 3c-10 8-10 26 0 34m0-34c10 8 10 26 0 34',
  serveur: 'M4 3h32v34H4zM4 14h32M4 26h32M10 8h2m-2 12h2m-2 12h2M19 8h11m-11 12h11m-11 12h11',
  donnees: 'M6 8c0-7 28-7 28 0s-28 7-28 0v24c0 7 28 7 28 0V8M6 17c0 7 28 7 28 0M6 25c0 7 28 7 28 0',
  disque: 'M8 4h24l4 27v5H4v-5zM4 30h32m-26 3h2m5 0h2M13 18h14l-4-6h-6z',
  ram: 'M3 11h34v20H3zM8 16h7v9H8zM19 16h7v9h-7zM30 16h3v9h-3zM8 31v4m6-4v4m6-4v4m6-4v4m6-4v4',
  puce: 'M10 10h20v20H10zM16 16h8v8h-8zM15 4v6m10-6v6m-10 20v6m10-6v6M4 15h6m-6 10h6m20-10h6m-6 10h6',
  document: 'M8 3h16l8 8v26H8zM24 3v9h8M14 19h12m-12 6h12m-12 6h9',
  code: 'M13 9 4 20l9 11m14-22 9 11-9 11M23 4l-6 32',
  accolades: 'M15 4h-4v12l-4 4 4 4v12h4M25 4h4v12l4 4-4 4v12h-4M18 15h4m-4 5h4m-4 5h4',
  terminal: 'M4 7h32v26H4zM9 15l6 5-6 5m10 0h11',
  table: 'M3 6h34v28H3zM3 13h34M3 20h34M3 27h34M15 6v28M26 6v28',
  colonne: 'M7 4h26v32H7zM7 12h26M7 20h26M7 28h26M20 4v32M24 16h5m-5 8h5m-5 8h5',
  filtre: 'M4 5h32L25 20v12l-10 4V20zM10 10h20',
  cle: 'M5 15a8 8 0 1 0 16 0 8 8 0 1 0-16 0zM18 20l15 15m-3-3 5-5m-10 0 4-4',
  verrou: 'M8 18h24v18H8zM13 18v-6a7 7 0 1 1 14 0v6m-7 7v4',
  bouclier: 'M20 3 34 8v13c0 6-6 12-14 16-8-4-14-10-14-16V8zM12 20l5 5 10-11',
  enveloppe: 'M3 9h34v24H3zM3 9l17 14L37 9M3 33l12-14m22 14L25 19',
  avertir: 'M20 4 38 34H2zM20 15v9m0 5h.1',
  loupe: 'M4 15a11 11 0 1 1 22 0 11 11 0 1 1-22 0zm19 8 13 13',
  horloge: 'M20 3a17 17 0 1 1 0 34 17 17 0 1 1 0-34zM20 8v13l7 4',
  utilisateur: 'M13 12a7 7 0 1 1 14 0 7 7 0 1 1-14 0zM7 35v-5c0-11 26-11 26 0v5z',
  commit: 'M4 20h9m14 0h9M13 20a7 7 0 1 1 14 0 7 7 0 1 1-14 0zM17 20h6',
  branche: 'M7 6v28m0-15c15 0 16-9 25-9M3 6a4 4 0 1 0 8 0 4 4 0 1 0-8 0zM3 34a4 4 0 1 0 8 0 4 4 0 1 0-8 0zM28 10a4 4 0 1 0 8 0 4 4 0 1 0-8 0z',
  fusion: 'M8 5v9c0 7 7 8 12 9m12-18v9c0 7-7 8-12 9v10M4 5h8m16 0h8M16 33h8',
  test: 'M9 5h22v31H9zM15 4h10v5H15zM14 19l4 4 8-9M14 29h11',
  paquet: 'M3 11 20 3l17 8v19l-17 8L3 30zM3 11l17 9 17-9M20 20v18M11 7l17 9v7',
  conteneur: 'M3 8h34v24H3zM6 11h28v18H6zM12 14v12m8-12v12m8-12v12',
  vm: 'M4 6h32v28H4zM8 10h24v9H8zM8 22h11v8H8zM23 22h9v8h-9z',
  nuage: 'M10 30a8 8 0 0 1-1-16c0-12 18-15 23-3a10 10 0 0 1-2 19z',
  file: 'M4 15h7v10H4zM16 15h7v10h-7zM28 15h8v10h-8zM3 6h34M3 34h34',
  réseau: 'M20 8v12m0 0-13 9m13-9 13 9M16 4h8v8h-8zM3 28h8v8H3zM29 28h8v8h-8zM16 16h8v8h-8z',
  paquetage: 'M3 9h22v22H3zM25 13h12v6H25zM25 22h12v6H25zM8 15h12m-12 5h12m-12 5h8',
  onde: 'M2 20h5l5-13 6 25 6-24 5 19 5-7h4',
  antenne: 'M20 20v16m-6 0h12M17 17a3 3 0 1 1 6 0 3 3 0 1 1-6 0zm-6-7a12 12 0 0 0 0 14m18-14a12 12 0 0 1 0 14M6 5a19 19 0 0 0 0 24M34 5a19 19 0 0 1 0 24',
  batterie: 'M3 10h30v20H3zM33 16h4v8h-4M8 20h9m-4-4v8m8-4h8',
  moteur: 'M7 13h23v17H7zM30 17h7v9h-7M4 16H2v12h2m6 5h17M12 11V7h15v4',
  qr: 'M3 3h13v13H3zM7 7h5v5H7zM24 3h13v13H24zM28 7h5v5h-5zM3 24h13v13H3zM7 28h5v5H7zM24 24h4v4h-4zm9 0h4v4h-4zM24 33h4v4h-4zm9 0h4v4h-4z',
  carte: 'M4 8 15 4l10 4 11-4v28l-11 4-10-4-11 4zM15 4v28M25 8v28M8 17c7 1 15 8 23-4',
  graphique: 'M5 3v32h32M10 28l7-6 5 2L34 8m-6 1 6-1v6',
  barre: 'M4 36h32M7 31V20h5v11zm11 0V8h5v23zm11 0V15h5v16z',
  vecteur: 'M6 34h27M6 34V6m0 28 24-21m-7 0h7v7M6 34l11-6m-4-3 4 3-2 4',
  neurones: 'M5 10h.1M5 29h.1M20 6h.1M20 20h.1M20 34h.1M35 20h.1M5 10 20 6l15 14-15 14L5 29 20 6m-15 4 15 24m-15-5 15-9h15m-30-10 15 10',
  token: 'M3 7h8v10H3zm13 0h8v10h-8zm13 0h8v10h-8zM5 25h30M11 21v12m9-12v12m9-12v12',
  entonnoir: 'M4 5h32L28 17l-3 5v11l-10 3V22zM9 9h22M14 15h12M19 24h2',
  arbre: 'M20 7v10M7 29v-7h26v7M16 4h8v7h-8M3 29h8v7H3zm26 0h8v7h-8zM20 17v12m-4 0h8v7h-8z',
  hautparleur: 'M3 15h8l13-9v28l-13-9H3zM29 13a10 10 0 0 1 0 14m4-19a16 16 0 0 1 0 24',
  caméra: 'M5 10h8l3-5h8l3 5h8v25H5zM13 22a7 7 0 1 1 14 0 7 7 0 1 1-14 0z',
  dossier: 'M3 8h13l4 5h17v20H3zM3 18h34',
  cycle: 'M8 15a14 14 0 0 1 24-3m0-7v8h-8m8 12a14 14 0 0 1-24 3m0 7v-8h8',
  miroir: 'M4 6h13v28H4zM23 6h13v28H23zM8 13h5m-5 6h5m-5 6h5m14-12h5m-5 6h5m-5 6h5',
  horodate: 'M9 4h22v32H9zM9 13h22M14 3v6M26 3v6M14 20h3m6 0h3m-12 7h3m6 0h3',
  bascule: 'M5 13h30a7 7 0 0 1 0 14H5a7 7 0 0 1 0-14zM24 20a5 5 0 1 1 10 0 5 5 0 1 1-10 0z',
  oeuf: 'M20 3C31 3 40 35 20 37S9 3 20 3zM20 12c13 5 11 17 0 19-10-2-13-10 0-19z',
  grenouille: 'M5 25l7-6m16 0 7 6M4 31l11-5m21 5-11-5M8 18c0-15 8-11 12-9 4-2 12-6 12 9s-24 13-24 0zM12 15h2m12 0h2',
  insecte: 'M20 7v27m0-22C3 1 2 15 17 23m3-11C37 1 38 15 23 23M20 20C3 20 7 34 17 26m3-6c17 0 13 14 3 6M20 9l-5-5m5 5 5-5',
  poisson: 'M6 19c8-13 22-10 26-2l6-5v16l-6-5C24 34 12 30 6 21zM12 18h.1m7-5c3 4 3 11 0 15',
  oiseau: 'M3 13c12 0 15 3 17 9 2-6 5-9 17-9l-9 15-8 6-8-6zM20 22v12',
  plume: 'M5 36 30 9m-20 21C6 9 18 5 36 3 36 25 25 32 10 30zm5-6 1-11m5 4 11-2',
  serpent: 'M5 31h19c13 0 13-14 0-14H13c-10 0-9-12 1-12h17m0 0 6 4-6 4z',
  cellule: 'M20 3c10 0 17 8 17 17S30 37 20 37 3 30 3 20 10 3 20 3zm0 10a7 7 0 1 1 0 14 7 7 0 1 1 0-14zM8 18h2m20 10h2m-7-19h2',
  nid: 'M4 22h32C34 37 6 37 4 22zm7-2c0-10 9-13 10 0m0 0c-1-10 8-13 10 0M7 27h26m-21 4h16',
  feuille: 'M6 34 30 9M9 30C4 13 16 4 35 4c0 16-11 31-26 26zm6-6h13m-9-4v-7',
  arbreNature: 'M20 3 7 19h6l-8 10h12v8h6v-8h12l-8-10h6z',
  montagne: 'M2 33 15 11l9 13 6-14 8 23zM12 16l3 3 3-3m9 1 3 3 3-3',
  eau: 'M20 3C16 12 7 19 7 26a13 13 0 1 0 26 0c0-7-9-14-13-23zM12 26c0 5 3 8 8 8',
  vie: 'M20 35 6 22C-6 7 13 1 20 13c7-12 26-6 14 9zM3 22h10l4-7 5 11 4-4h11',
  os: 'M4 11a4 4 0 0 1 6-6 4 4 0 0 1 5 7l13 13a4 4 0 0 1 7 5 4 4 0 0 1-6 6 4 4 0 0 1-5-7L11 16a4 4 0 0 1-7-5z',
  hexagone: 'M20 4 34 12v16l-14 8-14-8V12zM20 4v32m14-24L6 28m0-16 28 16',
  soleil: 'M20 12a8 8 0 1 1 0 16 8 8 0 1 1 0-16zM20 2v5m0 26v5M2 20h5m26 0h5M7 7l4 4m18 18 4 4m0-26-4 4M11 29l-4 4',
  oeil: 'M2 20Q20-4 38 20 20 44 2 20zM14 20a6 6 0 1 1 12 0 6 6 0 1 1-12 0z',
  patte: 'M14 32c-4-11 12-17 16-6 4 8-10 12-16 6zM4 21a4 5 0 1 1 8 0 4 5 0 1 1-8 0zM10 10a4 5 0 1 1 8 0 4 5 0 1 1-8 0zm12-2a4 5 0 1 1 8 0 4 5 0 1 1-8 0zm9 10a4 5 0 1 1 8 0 4 5 0 1 1-8 0z',
  bec: 'M5 12q16-5 30 8-13 13-30 8zM7 23l28-3M14 16h.1',
  graine: 'M5 28C6 14 18 10 34 11 35 26 25 35 13 36zM8 32l19-16',
  paroi: 'M5 5h30v30H5zM5 13h30M5 21h30M5 29h30M14 5v8m7 0v8m-9 0v8m15 0v6',
  lune: 'M28 5a17 17 0 1 0 7 23C21 34 12 17 28 5z',
  points: 'M5 10h.1M11 25h.1M17 16h.1M26 6h.1M31 24h.1M22 33h.1M34 14h.1',
};

export function schema(fiche, disposition, noeuds, pied = '') {
  const { couleurs, zone, encre, cadre } = themes[fiche.classement[0]];
  const positions = {
    flux: [[62, 138], [161, 138], [259, 138], [358, 138]],
    etages: [[210, 85], [210, 123], [210, 161], [210, 199]],
    diffuse: [[72, 139], [223, 98], [347, 146], [223, 193]],
    rassemble: [[197, 98], [72, 144], [197, 190], [342, 144]],
    boucle: [[210, 105], [334, 150], [210, 192], [86, 150]],
    face: [[101, 135], [313, 135]],
    reseau: [[82, 107], [324, 107], [324, 183], [82, 183]],
  }[disposition];
  if (!positions || noeuds.length < 2 || noeuds.length > positions.length) throw Error(`Composition incomplète : ${fiche.nom}`);
  const points = disposition === 'flux' ? noeuds.map((_, i) => [n(210 + (i - (noeuds.length - 1) / 2) * (noeuds.length === 4 ? 99 : 126)), 135]) : positions;
  const [w, h] = disposition === 'etages' ? [226, 28] : disposition === 'face' ? [148, 106] : disposition === 'flux' ? [81, 73] : [110, 48];
  const liens = disposition === 'diffuse' ? [[0, 1], [0, 2], [0, 3]] : disposition === 'rassemble' ? [[0, 3], [1, 3], [2, 3]] :
    disposition === 'reseau' ? [[0, 1], [1, 2], [2, 3], [3, 0], [0, 2]] : disposition === 'face' ? [] :
      [...noeuds.slice(1).map((_, i) => [i, i + 1]), ...(disposition === 'boucle' ? [[noeuds.length - 1, 0]] : [])];
  const limite = (a, b) => {
    const dx = b[0] - a[0], dy = b[1] - a[1];
    const k = Math.min((w / 2 + 3) / Math.abs(dx), (h / 2 + 3) / Math.abs(dy));
    return [a[0] + dx * k, a[1] + dy * k];
  };
  const routes = liens.filter(([a, b]) => a < noeuds.length && b < noeuds.length).map(([a, b]) =>
    fleche(limite(points[a], points[b]), limite(points[b], points[a]), couleurs[a], 2, disposition === 'boucle' && b === 0)).join('');
  const marques = noeuds.map(([icone, label], i) => {
    if (!glyphes[icone]) throw Error(`Glyphe inconnu ${icone} dans ${fiche.nom}`);
    const [x, y] = points[i], c = couleurs[i], horizontal = h <= 48;
    const symbol = forme(glyphes[icone], 'none', c, icone === 'points' || icone === 'neurones' ? 3 : 2.6);
    const texteMax = disposition === 'etages' ? 27 : disposition === 'face' ? 17 : 10;
    const taille = (line, max) => Math.min(max, (w - (horizontal ? 39 : 12)) / Math.max(1, line.length) / .61);
    if (horizontal) {
      const tx = x - w / 2 + 33;
      const lignesLabel = lignes(label, texteMax);
      return rect(x - w / 2, y - h / 2, w, h, zone, 8, c) + groupe(x - w / 2 + 6, y - 11, symbol, .54) +
        lignesLabel.map((line, j) => texte(tx, y + 4 + (j - (lignesLabel.length - 1) / 2) * 13, line, encre, taille(line, 12))).join('');
    }
    const big = disposition === 'face';
    return rect(x - w / 2, y - h / 2, w, h, zone, big ? 13 : 9, c) +
      groupe(x - (big ? 27 : 17), y - (big ? 42 : 30), symbol, big ? 1.35 : .85) +
      lignes(label, texteMax).map((line, j) => texte(x, y + (big ? 26 : 15) + j * 13, line, encre, taille(line, big ? 16 : 12), 'middle')).join('');
  }).join('');
  const separateur = disposition === 'face' ? trait([[207, 96], [207, 174]], cadre, 1.2, true) : '';
  return {
    svg: planche(fiche, routes + separateur + marques, pied),
    scenario: noeuds.map(([, label, mots], i) => ({ mots: mots ?? label, suite: '', zone: [n(points[i][0] - w / 2), n(points[i][1] - h / 2), w, h], trajet: null })),
  };
}

// Une courte écriture lisible pour les données de schémas ; les lignes restent éditables.
export function sujet(racine, sous, rubrique, id, nom, description, expressions, disposition, noeuds, pied) {
  const fiche = { id: `${racine === 'Tech' ? 'tech' : 'animal'}-${id}`, nom, classement: [racine, sous, rubrique],
    description, expressions: expressions.split('|'), rappels: [] };
  const art = schema(fiche, disposition, noeuds.split(';').map(n => n.split('|')), pied);
  return { ...fiche, ...art };
}
