import { describe, expect, it, vi } from 'vitest';
import { drawScene } from '../src/modules/capture.js';
import { MARGE } from '../src/modules/svgframe.js';
import { cadreAtlas, cadreClassique, ajusterCapture, valeurCadrage } from '../src/modules/scene-framing.js';

const vue = { viewBox: { baseVal: { x: 0, y: 0, width: 240, height: 600 } }, getAttribute: () => 'xMidYMid meet' };
const fondAtlasImage = { width: 720, height: 480 };
const persoImage = {};
const rectangleImage = ({ x, y, w, h, k }) => [x - MARGE * k, y - MARGE * k, w + 2 * MARGE * k, h + 2 * MARGE * k];
const projet = { reglages: { fond: '#111111' }, terminal: { theme: 'sombre', taille: 18 } };
const fauxCanvas = () => ({
  fillRect: vi.fn(), drawImage: vi.fn(), rect: vi.fn(),
  fillText: vi.fn(), arc: vi.fn(), roundRect: vi.fn(), translate: vi.fn(), scale: vi.fn(),
  save() {}, restore() {}, beginPath() {}, clip() {}, fill() {}, stroke() {},
  measureText: () => ({ width: 8 }),
});

describe('Composition Atlas dans les captures de la scène', () => {
  it.each([[1280, 720], [1080, 1920]])('partage le même fond en %i × %i : personnage à gauche, projection à droite', (W, H) => {
    const ctx = fauxCanvas(), peindreDecor = vi.fn(), peindreAtlas = vi.fn(), lineAt = vi.fn();
    const { holo, acteur } = cadreAtlas(W, H, {}, vue.viewBox.baseVal);
    const scene = { projet, modeAtlas: true, svg: vue, fondAtlasImage, persoImage, peindreDecor };
    drawScene(ctx, W, H, { ...scene, peindreAtlas, terminal: { shown: 8, lineAt } });
    expect(ctx.fillRect.mock.calls).toEqual([[0, 0, W, H], [holo.x, holo.y, 1, holo.h]]);
    expect(ctx.rect.mock.calls).toEqual([[0, 0, W, H], [holo.x, holo.y, holo.w, holo.h]]);
    const [[fond, x, y, w, h], [personnage, ax, ay, aw, ah]] = ctx.drawImage.mock.calls;
    expect(fond).toBe(fondAtlasImage);
    expect(x + w / 2).toBeCloseTo(W / 2);
    expect(y + h).toBeCloseTo(H);
    expect(w).toBeGreaterThanOrEqual(W);
    expect(h).toBeGreaterThanOrEqual(H);
    expect(personnage).toBe(persoImage);
    rectangleImage(acteur).forEach((v, i) => expect([ax, ay, aw, ah][i]).toBeCloseTo(v));
    expect(peindreDecor).not.toHaveBeenCalled();
    expect(peindreAtlas.mock.calls).toEqual([[ctx, { ...holo, x: holo.x + 1, w: holo.w - 1 }]]);
    expect(lineAt).not.toHaveBeenCalled();
    expect(peindreAtlas.mock.invocationCallOrder[0]).toBeGreaterThan(ctx.drawImage.mock.invocationCallOrder.at(-1));

    const ctxTexte = fauxCanvas();
    drawScene(ctxTexte, W, H, { ...scene, terminal: { shown: 0, lineAt: () => -1 } }, 750);
    expect(ctxTexte.rect.mock.calls).toEqual(ctx.rect.mock.calls);
    expect(ctxTexte.fillRect.mock.calls).toEqual(ctx.fillRect.mock.calls);
  });

  it('dessine le texte révélé à droite sans la fenêtre du terminal entre deux planches', () => {
    const ctx = fauxCanvas(), t = 'Le silence revient.';
    const terminal = { shown: t.length, lineAt: vi.fn(() => 0), prompt: '',
      lines: [{ start: 0, end: t.length, tokens: [{ t, cat: null, start: 0 }] }] };
    drawScene(ctx, 1280, 720, { projet, modeAtlas: true, svg: vue, fondAtlasImage, persoImage, terminal, texteVisible: 10 });
    expect(terminal.lineAt).toHaveBeenCalledWith(10);
    expect(ctx.fillText.mock.calls.map(([texte]) => texte)).toEqual(['Le silence']);
    expect(ctx.fillText.mock.calls[0][1]).toBeGreaterThan(1280 * .34);
    expect(ctx.roundRect).not.toHaveBeenCalled();
    expect(ctx.arc).not.toHaveBeenCalled();
  });

  it.each([[320, 560], [900, 450]])('règle indépendamment HOLO et personnage en %i × %i', (w, h) => {
    const box = vue.viewBox.baseVal;
    const base = cadreAtlas(w, h, {}, box), fenetre = cadreAtlas(w, h, { largeur: 56, hauteur: 82 }, box);
    expect(fenetre.holo.w).toBeLessThan(base.holo.w);
    expect(fenetre.holo.h).toBeLessThan(base.holo.h);
    expect(fenetre.acteur).toEqual(base.acteur);
    const options = { largeur: 56, hauteur: 82, taille: 78, horizontal: 9, vertical: 10 };
    const regle = cadreAtlas(w, h, options, box);
    expect(regle.holo).toEqual(fenetre.holo);
    expect(regle.acteur.k / fenetre.acteur.k).toBeCloseTo(.78);
    expect(regle.acteur.x).toBeGreaterThan(fenetre.acteur.x);
    expect(regle.acteur.y).toBeGreaterThan(fenetre.acteur.y);
    expect(valeurCadrage({ largeur: Infinity }, 'largeur')).toBe(66);
    expect(valeurCadrage({ largeur: 999 }, 'largeur')).toBe(78);
    expect(valeurCadrage({ largeur: -1 }, 'largeur')).toBe(30);
    const dimensionsAtlas = { w, h }, ctx = fauxCanvas(), peindreAtlas = vi.fn();
    drawScene(ctx, 720, 1280, { projet, modeAtlas: true, dimensionsAtlas, optionsCadrage: options, svg: vue, persoImage, peindreAtlas });
    const cadre = ajusterCapture(720, 1280, dimensionsAtlas);
    expect(ctx.translate).toHaveBeenCalledWith(cadre.x, cadre.y);
    expect(ctx.scale).toHaveBeenCalledWith(cadre.k, cadre.k);
    expect(peindreAtlas).toHaveBeenCalledWith(ctx, { ...regle.holo, x: regle.holo.x + 1, w: regle.holo.w - 1 });
    const [[image, ...cadreActeur]] = ctx.drawImage.mock.calls;
    expect(image).toBe(persoImage);
    rectangleImage(regle.acteur).forEach((v, i) => expect(cadreActeur[i]).toBeCloseTo(v));
  });

  it('conserve le décor et le terminal classiques quand Atlas est désactivé', () => {
    const ctx = fauxCanvas(), peindreDecor = vi.fn();
    const lineAt = vi.fn(() => -1);
    drawScene(ctx, 1280, 720, { projet, modeAtlas: false, svg: vue, fondAtlasImage, persoImage, peindreDecor,
      terminal: { shown: 0, lineAt } });
    expect(peindreDecor.mock.calls[0][1].w).toBeCloseTo(1280 * .38);
    expect(lineAt).toHaveBeenCalledWith(0);
    expect(ctx.drawImage.mock.calls.map(([image]) => image)).toEqual([persoImage]);
  });
  it.each([[296,315,true],[366,430,true],[750,415,false]])('garde l’acteur entier et une marge de taille et de zoom (%i × %i)', (w,h,portrait) => {
    for (const atlas of [false, true]) {
      const cadre = options => atlas ? cadreAtlas(w,h,options,vue.viewBox.baseVal) : cadreClassique(w,h,options,vue.viewBox.baseVal,portrait);
      const taille = echelle => cadre({ echelle, zoom: 87 }).acteur.h;
      expect(taille(55)).toBeLessThan(taille(240)); expect(taille(240)).toBeLessThan(taille(400));
      expect(cadre({echelle: 400, zoom: 65}).acteur.h).toBeLessThan(cadre({echelle: 400}).acteur.h);
      for (const horizontal of [-35,35]) for (const vertical of [-35,35]) {
        const {acteur} = cadre({echelle: 400, horizontal, vertical, largeur: 78, hauteur: 100});
        expect(acteur.x).toBeGreaterThan(0); expect(acteur.y).toBeGreaterThan(0);
        expect(acteur.x+acteur.w).toBeLessThan(w); expect(acteur.y+acteur.h).toBeLessThan(h);
      }
    }
  });

  it('utilise la hauteur disponible pour Aïcha à 400 % sur un écran Atlas étroit', () => {
    const w = 366, h = 430, box = { width: 202, height: 288 };
    const plein = cadreAtlas(w, h, { echelle: 400 }, box);
    const ancienneHauteur = w * .50 * .92 * box.height / box.width;
    expect(plein.acteur.h).toBeGreaterThan(ancienneHauteur * 1.5);
    expect(plein.acteur.h).toBeGreaterThan(.88 * h);
    expect(plein.acteur.h).toBeLessThanOrEqual(.91 * h);
    expect(plein.acteur.x).toBeGreaterThan(0);
    expect(plein.acteur.x + plein.acteur.w).toBeLessThan(w);
    expect(plein.holo).toEqual(cadreAtlas(w, h, {}, box).holo);
  });

  it('respecte le fond uni et l’éclairage derrière l’acteur', () => {
    const ctx = fauxCanvas();
    drawScene(ctx, 720, 1280, { projet, fondUni: true, lumiere: 70, modeAtlas: true, svg: vue, fondAtlasImage, persoImage });
    expect(ctx.fillRect.mock.calls).toEqual([[0, 0, 720, 1280], [0,0,720,1280]]);
    expect(ctx.drawImage.mock.calls.map(([image]) => image)).toEqual([persoImage]);
  });
});
