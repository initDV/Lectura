// Outils d’écriture de la série 02 : le sujet fournit les tracés, les lectures
// et la zone réellement expliquée. Pas de tirage ni de diagramme dérivé du nom.
import { atelier, g, ln, m, p, r, d, n, pts, S, M, L, Z } from '../dessin.mjs';

export const joindre = (...objets) => objets.flat(Infinity).join('');

export function composer(famille, domaine, sousDomaine, couleur) {
  const fiche = atelier(famille, domaine, sousDomaine, couleur);
  return (id, rubrique, titre, alias, explication, resultat, figure, [x, y, w, h], trajet = null, repere = '') => {
    if (!figure || x < 18 || y < 58 || x + w > 402 || y + h > 205 || w <= 1 || h <= 1) throw Error(`Figure ou geste à corriger : ${id}`);
    if (trajet && (trajet.length < 4 || trajet.length % 2 || trajet.some((v, i) => !Number.isFinite(v) ||
      (i % 2 ? v < y || v > y+h : v < x || v > x+w)))) throw Error(`Le trajet sort de sa zone : ${id}`);
    const gestes = [g(alias, [x, y, w, h], trajet)];
    if (repere) gestes.push(g(repere, [x, y, w, h], trajet));
    return fiche(id, rubrique, titre, alias, explication, figure, resultat, gestes);
  };
}

// Petites annotations centrées : une taille minimale sanctionne les libellés
// trop longs via l’audit de rendu plutôt que de les rendre microscopiques.
export const mot = (x, y, s, c = S, size = 13) => m(x, y, s, c, size);
export function cellule(x, y, w, h, s, c = M, size = 14) {
  return r(x, y, w, h, Z, c, 3) + (s ? m(x+w/2, y+h/2+size*.34, s, c, size) : '');
}
export const cylindre = (x, y, w, h, c = M) => p(`M${x} ${y+8}c0-11 ${w}-11 ${w} 0v${h-16}c0 11 ${-w} 11 ${-w} 0zM${x} ${y+8}c0 11 ${w} 11 ${w} 0`, c, 1.8, Z);
export const accolade = (x, X, y, c = M) => p(`M${x} ${y-5}v5H${X}v-5`, c, 1.65);
export const point = (x, y, s, c = M, dx = 0, dy = -10) => d(x, y, 4, c) + mot(x+dx,y+dy,s,c);

// Courbes calculées sur une fenêtre indiquée par l’auteur, sans ajustement ni
// déformation selon les valeurs. Les deux axes ont la même unité par défaut.
export function repere({ x = 140, y = 132, ux = 28, uy = ux, cadre = [23,66,259,197], horizontal = true, vertical = true } = {}) {
  const [l, h, r, b] = cadre;
  const P = (a, z) => [n(x+a*ux), n(y-z*uy)];
  const axes = (horizontal ? ln(l,y,r,y,L,1.25) : '') + (vertical ? ln(x,h,x,b,L,1.25) : '');
  return {
    axes, P,
    tracer({ de, a, f, pas = 120, couleur = M, ferme = false, largeur = 2.7, remplissage = 'none' }) {
      const calcul = s => P(...f(s));
      const points = Array.from({length: pas+1}, (_, i) => calcul(de+(a-de)*i/pas));
      if (points.some(([i,j]) => !Number.isFinite(i+j) || i < l || i > r || j < h || j > b)) throw Error(`Courbe hors fenêtre : ${JSON.stringify({ de, a, cadre, x, y, ux, uy, points: points.filter(([i,j])=>i<l||i>r||j<h||j>b).slice(0,1) })}`);
      const polygone = ferme ? [...points, points[0]] : points;
      const art = pts(polygone, couleur, largeur, remplissage);
      return { art, calcul, trajet: points.filter((_, i) => i % Math.ceil(pas / 24) === 0 || i === pas).flat() };
    },
  };
}
