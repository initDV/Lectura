// Scale, margins and Atlas framing are shared with the native port.
const ACTEUR = { echelle: [55, 400, 240], zoom: [65, 100, 100], horizontal: [-35, 35, 0], vertical: [-35, 35, 0] };
export const CADRAGE_ATLAS = { largeur: [30, 78, 66], hauteur: [28, 100, 100], ...ACTEUR };
export const CADRAGE_SCENE = { largeur: [30, 78, 62], hauteur: [28, 100, 100], ...ACTEUR };
const borne = (n, min, max) => Math.max(min, Math.min(max, n));
export function valeurCadrage(options, cle, atlas = true) {
  const [min, max, defaut] = (atlas ? CADRAGE_ATLAS : CADRAGE_SCENE)[cle];
  const n = options?.[cle] ?? (cle === 'echelle' && Number.isFinite(options?.taille) ? Math.round(options.taille * 2.4) : defaut);
  return Number.isFinite(n) ? borne(Math.trunc(n), min, max) : defaut;
}

function cadrerActeur(zone, largeurFit, ancre, options, box, atlas, centre) {
  if (!(box?.width > 0 && box.height > 0 && zone.w > 0 && zone.h > 0)) return null;
  const v = cle => valeurCadrage(options, cle, atlas) / 100;
  // 400% at camera zoom 100% fits in the reserved area, including head and feet.
  // Therefore at any fixed zoom the whole scale range remains effective.
  const margeX = zone.w * .04, margeY = zone.h * .045;
  const maximum = Math.min(largeurFit * .92 / box.width, (zone.h - 2 * margeY) / box.height);
  const k = maximum * v('echelle') / 4 * v('zoom');
  const w = box.width * k, h = box.height * k;
  return { k, w, h,
    x: zone.x + borne(zone.w * (ancre + v('horizontal')) - w / 2, margeX, zone.w - margeX - w),
    y: zone.y + borne((centre ? (zone.h - h) / 2 : zone.h - margeY - h) + zone.h * v('vertical'), margeY, zone.h - margeY - h),
  };
}

function cadrerActeurAtlas(zone, options, box) {
  if (!(box?.width > 0 && box.height > 0 && zone.w > 0 && zone.h > 0)) return null;
  const v = cle => valeurCadrage(options, cle) / 100;
  const margeX = zone.w * .02, margeY = zone.h * .045;
  const maximum = Math.min(zone.w * .92 / box.width, (zone.h - 2 * margeY) / box.height);
  const k = maximum * v('echelle') / 4 * v('zoom');
  const w = box.width * k, h = box.height * k;
  const course = Math.max(0, zone.w - w - 2 * margeX);
  return { k, w, h,
    x: zone.x + margeX + course * (.5 + v('horizontal') / .70),
    y: zone.y + borne((zone.h - h) / 2 + zone.h * v('vertical'), margeY, zone.h - margeY - h),
  };
}

export function cadreAtlas(w, h, options, box) {
  const v = cle => valeurCadrage(options, cle) / 100;
  const largeur = w * v('largeur'), hauteur = h * v('hauteur');
  const inset = Math.min(34, hauteur * .075), gouttiere = Math.min(30, w * .038);
  const acteurADroite = options?.cotePersonnage === 'droite';
  const holo = { x: acteurADroite ? 0 : w - largeur, y: inset,
    w: largeur - gouttiere, h: hauteur - inset - Math.min(54, hauteur * .13) };
  const zoneActeur = { x: acteurADroite ? largeur : 0, y: 0, w: w - largeur, h };
  return { holo, acteur: cadrerActeurAtlas(zoneActeur, options, box) };
}

export function cadreClassique(w, h, options, box, portrait, centre = false) {
  const v = cle => valeurCadrage(options, cle, false) / 100;
  const tw = w * (portrait ? .62 + .38 * (v('largeur') - .30) / .48 : v('largeur'));
  const th = portrait ? Math.min(h * .50, borne(w * .4, 144, 184)) * (.58 + .42 * (v('hauteur') - .28) / .72) : h * v('hauteur');
  const holo = { x: portrait ? (w - tw) / 2 : w - tw, y: portrait ? h - th : 0, w: tw, h: th };
  const decor = { x: 0, y: 0, w: portrait ? w : w - tw, h: portrait ? Math.max(0, holo.y - 8) : h };
  return { holo, decor, acteur: cadrerActeur(decor, decor.w, .5, options, box, false, portrait || centre) };
}

export function lumiereDecor(valeur) {
  const n = Number.isFinite(valeur) ? borne(valeur, 70, 130) : 100;
  return n === 100 ? 'transparent' : `rgba(${n > 100 ? '255,255,255' : '0,0,0'},${Math.abs(n - 100) / 100})`;
}

/** Ajuste le plateau de l’aperçu au cadre du fichier sans étirer les dessins. */
export function ajusterCapture(w, h, cadre) {
  const source = cadre?.w > 0 && cadre?.h > 0 ? cadre : { w, h };
  const k = Math.min(w / source.w, h / source.h);
  return { w: source.w, h: source.h, k, x: (w - source.w * k) / 2, y: (h - source.h * k) / 2 };
}
