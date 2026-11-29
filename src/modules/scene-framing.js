// Géométrie de l’Atlas en unités de la scène (mêmes repères que SceneLayout.java).
export const CADRAGE_ATLAS = {
  largeur: [30, 78, 66], hauteur: [28, 100, 100], taille: [55, 150, 100],
  horizontal: [-35, 35, 0], vertical: [-35, 35, 0],
};
const borne = (n, min, max) => Math.max(min, Math.min(max, n));
export function valeurCadrage(options, cle) {
  const [min, max, defaut] = CADRAGE_ATLAS[cle];
  const n = options?.[cle];
  return Number.isFinite(n) ? borne(Math.trunc(n), min, max) : defaut;
}

export function cadreAtlas(w, h, options, box) {
  const v = cle => valeurCadrage(options, cle) / 100;
  const largeur = w * v('largeur'), hauteur = h * v('hauteur');
  const inset = Math.min(34, hauteur * .075);
  const holo = { x: w - largeur, y: inset, w: largeur - Math.min(30, w * .038),
    h: hauteur - inset - Math.min(54, hauteur * .13) };
  if (!(box?.width > 0 && box.height > 0)) return { holo, acteur: null };
  const base = Math.min(w * .34 * .96 / box.width, h * .94 / box.height);
  const k = Math.min(base * v('taille'), h / box.height);
  const aw = box.width * k, ah = box.height * k;
  const x = borne(w * (.17 + v('horizontal')) - aw / 2, 0, w - aw);
  const y = borne(h * (.50 + v('vertical')) - ah / 2, 0, h - ah);
  return { holo, acteur: { x, y, w: aw, h: ah, k } };
}

/** Ajuste le plateau de l’aperçu au cadre du fichier sans étirer les dessins. */
export function ajusterCapture(w, h, cadre) {
  const source = cadre?.w > 0 && cadre?.h > 0 ? cadre : { w, h };
  const k = Math.min(w / source.w, h / source.h);
  return { w: source.w, h: source.h, k, x: (w - source.w * k) / 2, y: (h - source.h * k) / 2 };
}
