// Primitives uniquement. Chaque fiche compose ses propres tracés et repères ;
// aucun modèle ne déduit un dessin du titre, d'un mot-clé ou d'une liste de libellés.
import { xml } from '../ecriture.mjs';

export const I = '#f2f8ff', S = '#adc6d9', M = '#75e2c8', O = '#ffd293', B = '#a1caff', P = '#e1b9ff', R = '#ffaab1';
export const Z = '#193247', F = '#102338', L = '#547b96';
export const p = (d, stroke = M, w = 2, fill = 'none') =>
  `<path d="${d}" stroke="${stroke}" stroke-width="${w}" fill="${fill}" stroke-linecap="round" stroke-linejoin="round"/>`;
export const r = (x, y, w, h, fill = Z, c = L, rx = 5) =>
  `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${rx}" fill="${fill}" stroke="${c}" stroke-width="1.3"/>`;
export const d = (x, y, rad, fill = M, c = 'none') => `<circle cx="${x}" cy="${y}" r="${rad}" fill="${fill}" stroke="${c}" stroke-width="1.8"/>`;
export const e = (x, y, a, b, fill = 'none', c = L) => `<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${fill}" stroke="${c}" stroke-width="1.8"/>`;
export const n = v => Number(v.toFixed(2));
export const ln = (x, y, X, Y, c = M, w = 2) => p(`M${x} ${y}L${X} ${Y}`, c, w);
export const a = (x, y, X, Y, c = M) => {
  const th = Math.atan2(Y - y, X - x);
  const palme = t => `${n(X - 8 * Math.cos(th + t))} ${n(Y - 8 * Math.sin(th + t))}`;
  return p(`M${x} ${y}L${X} ${Y}M${palme(-.51)}L${X} ${Y} ${palme(.51)}`, c);
};
export const t = (x, y, label, c = I, size = 16, anchor = 'start', font = 'sans-serif', weight = 600) =>
  `<text x="${x}" y="${y}" font-family="${font}" font-size="${size}" font-weight="${weight}" text-anchor="${anchor}" fill="${c}">${xml(label)}</text>`;
export const m = (x, y, label, c = I, size = 16) => t(x, y, label, c, size, 'middle');
export const k = (x, y, label, c = I, size = 15) => t(x, y, label, c, size, 'start', 'monospace');
export const pts = (points, c = M, w = 2, fill = 'none') => p(points.map(([x, y], i) => `${i ? 'L' : 'M'}${n(x)} ${n(y)}`).join(''), c, w, fill);
export const fichier = (x, y, c = M) => p(`M${x} ${y}h25l12 12v35h-37zM${x+25} ${y}v12h12m-29 10h20m-20 8h15`, c, 1.8, Z);
export const dossier = (x, y, c = M) => p(`M${x} ${y+37}v-37h21l7 8h23v29zM${x} ${y+15}h51`, c, 1.8, Z);
export const signe = (x, y, c = M) => p(`M${x-7} ${y}l5 5l10-12`, c, 2.6);
export const croix = (x, y, c = R) => p(`M${x-6} ${y-6}l12 12m0-12l-12 12`, c, 2.6);
export const g = (mots, zone, trajet = null, suite = '') => ({ mots, suite, zone, trajet });

export function atelier(famille, domaine, sousDomaine, couleur) {
  return (cle, rubrique, nom, alias, description, art, pied, scenario, options = {}) => {
    const titre = options.titre ?? nom;
    const tailleTitre = options.tailleTitre ?? Math.min(21, n(367 / (.64 * nom.length)));
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 248" role="img" aria-label="${xml(nom)}">` +
      r(7, 7, 406, 234, F, L, 14) + t(20, 23, sousDomaine.toUpperCase(), couleur, 11) +
      t(20, 46, titre, I, tailleTitre, 'start', 'sans-serif', 700) +
      ln(20, 55, 400, 55, L, 1) + `<g id="diagramme">${art}</g>` +
      ln(20, 207, 400, 207, L, 1) + m(210, 229, pied, S, Math.min(14, n(370 / (.62 * pied.length)))) + '</svg>';
    return { id: `atelier-${famille}-${cle}`, nom, classement: [domaine, sousDomaine, rubrique], description,
      expressions: alias.split('|'), rappels: options.rappels ?? [], svg, scenario,
      ...(options.contextuelles && { contextuelles: options.contextuelles }) };
  };
}
