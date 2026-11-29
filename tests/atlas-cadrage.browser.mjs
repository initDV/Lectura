// Essai des sept personnages du build servi : mode Atlas, puis retour à la scène classique.
import assert from 'node:assert/strict';
import { join } from 'node:path';
import { mkdir } from 'node:fs/promises';
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const navigateur = await chromium.launch({ executablePath: process.env.CHROMIUM });
const noms = ['Aïcha','Charlotte','Doriane','Monique','Prisca','Robot Lectura','Robot rouge'];
const p = await navigateur.newPage({ viewport: { width: 390, height: 780 }, reducedMotion: 'reduce', locale: 'fr-FR' });
const captures = process.env.ATLAS_CAPTURES;
const btn = (root, name) => root.getByRole('button', { name, exact: true });
const image = () => p.evaluate(() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))));
const zone = p.locator('.stage'), acteur = zone.locator('.char-pane > svg:not(.decor)');
const cadreMenu = 'Cadrage de l’Atlas';
async function modeAtlas() {
  await btn(p, 'Menu').click();
  await btn(p.getByRole('dialog', { name: 'Menu' }), 'Atlas').click();
  await image();
}
const egaux = (a,b) => { for (const k of Object.keys(a)) assert.ok(Math.abs(a[k]-b[k]) < 1, `${k}: ${a[k]} / ${b[k]}`); };
const mesure = (options = null, classique = null) => zone.evaluate(async (z, { options, classique }) => {
  // Attendre les dimensions réellement appliquées, pas seulement la mutation de classe.
  const { cadreAtlas } = await import('./src/modules/scene-framing.js');
  const svg = z.querySelector('.char-pane > svg:not(.decor)'), terminal = z.querySelector('.term-pane');
  const proche = (r, a) => [r.x - a.x, r.y - a.y, r.width - a.w, r.height - a.h].every(n => Math.abs(n) < 1);
  const limite = performance.now() + 3000;
  while (performance.now() < limite) {
    const { x, y, width, height } = z.getBoundingClientRect();
    const box = el => {
      const r = el.getBoundingClientRect();
      return { x: r.x - x, y: r.y - y, width: r.width, height: r.height };
    };
    const acteur = box(svg), holo = box(terminal), stage = { x: 0, y: 0, width, height };
    if (!options && getComputedStyle(z).display === 'grid' && getComputedStyle(svg).position === 'relative') {
      // La grille mobile doit aussi reprendre toute la largeur, pas le dernier cadre Atlas.
      const concorde = (r, a) => proche(r, { x: a.x, y: a.y, w: a.width, h: a.height });
      if (!classique || (concorde(acteur, classique.acteur) && concorde(holo, classique.holo))) return { acteur, holo, stage };
    }
    if (options && z.classList.contains('stage-atlas')) {
      const attendu = cadreAtlas(width, height, options, svg.viewBox.baseVal);
      if (proche(holo, attendu.holo) && proche(acteur, attendu.acteur)) return { acteur, holo, stage };
    }
    await new Promise(resolve => requestAnimationFrame(resolve));
  }
  throw Error('Le cadrage ne suit pas les dimensions et les réglages de la scène');
}, { options, classique });
const poseDansScene = ({ acteur, stage }) => {
  assert.ok(acteur.width > 20 && acteur.height > 30);
  assert.ok(acteur.x >= stage.x-.5 && acteur.y >= stage.y-.5);
  assert.ok(acteur.x+acteur.width <= stage.x+stage.width+.5 && acteur.y+acteur.height <= stage.y+stage.height+.5);
};
try {
  if (captures) await mkdir(captures, { recursive: true });
  await p.goto(process.env.LECTURA_URL || 'http://127.0.0.1:4314/');
  await btn(p, 'Passer').click();
  await acteur.waitFor();
  for (const nom of noms) {
    await p.evaluate(() => { location.hash = '#/personnages'; });
    await btn(p.locator('.char-grid'), nom).click();
    await p.evaluate(() => { location.hash = '#/scene'; });
    await acteur.and(zone.locator(`svg[aria-label="${nom}"]`)).waitFor();
    await image();
    const classique = await mesure();
    await modeAtlas();
    const naturel = await mesure({}); poseDansScene(naturel);
    await btn(zone, cadreMenu).click();
    const dlg = p.getByRole('dialog', { name: cadreMenu });
    const slide = (name, v) => dlg.getByRole('slider', { name }).fill(String(v));
    await slide('Largeur de l’espace HOLO', 54); await slide('Hauteur de l’espace HOLO', 70);
    await image();
    const cadre = { largeur: 54, hauteur: 70 };
    const holo = await mesure(cadre);
    egaux(naturel.acteur, holo.acteur);
    assert.ok(holo.holo.width < naturel.holo.width && holo.holo.height < naturel.holo.height);
    await slide('Taille du personnage', 122); await slide('Position horizontale', 21); await slide('Position verticale', -18);
    await image();
    const cadrePerso = { ...cadre, taille: 122, horizontal: 21, vertical: -18 };
    const custom = await mesure(cadrePerso); poseDansScene(custom); egaux(holo.holo, custom.holo);
    assert.ok(custom.acteur.x > naturel.acteur.x && custom.acteur.y < naturel.acteur.y && custom.acteur.height > naturel.acteur.height);
    await btn(dlg, 'Fermer').last().click();
    if (nom === 'Aïcha') {
      if (captures) await zone.screenshot({ path: join(captures, 'cadrage-aicha-390.png') });
      await p.getByRole('switch', { name: 'Capturer l’écran' }).click();
      await image();
      const presentation = await mesure(cadrePerso); poseDansScene(presentation);
      assert.ok(presentation.stage.height > custom.stage.height && presentation.holo.height > custom.holo.height);
      await p.keyboard.press('Escape'); await image();
      egaux((await mesure(cadrePerso)).holo, custom.holo);
    }
    await btn(zone, cadreMenu).click();
    await btn(dlg, 'Réinitialiser le cadrage').click(); await image();
    const reset = await mesure({});
    egaux(reset.holo, naturel.holo); egaux(reset.acteur, naturel.acteur);
    await btn(dlg, 'Fermer').last().click();
    await modeAtlas();
    const restaure = await mesure(null, classique);
    egaux(restaure.acteur, classique.acteur); egaux(restaure.holo, classique.holo);
    console.log(`${nom} : HOLO indépendant, taille/X/Y, reset et retour au cadrage classique OK.`);
  }
} finally { await navigateur.close(); }
