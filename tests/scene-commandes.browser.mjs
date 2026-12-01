// Playwright on a served build (including /app/). Optional PNG evidence directory.
import assert from 'node:assert/strict';
import { mkdir } from 'node:fs/promises';
import { join } from 'node:path';
import { encodeWav } from '../src/modules/audio.js';

const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const b = await chromium.launch({ executablePath: process.env.CHROMIUM });
const base = new URL(process.env.LECTURA_URL || 'http://127.0.0.1:4850/'), captures = process.env.SCENE_CAPTURES;
const c = await b.newContext({ viewport: { width: 320, height: 568 }, isMobile: true, hasTouch: true, locale: 'fr-FR', reducedMotion: 'reduce' });
const p = await c.newPage(), erreurs = [];
p.on('pageerror', err => erreurs.push(err.message));
const bouton = nom => p.getByRole('button', { name: nom, exact: true });
const attendre = async (fn, arg) => {
  const fin = Date.now() + 12000;
  while (!await p.evaluate(fn, arg)) {
    if (Date.now() >= fin) throw Error(`Condition non satisfaite : ${fn}`);
    await new Promise(r => setTimeout(r, 50));
  }
};
const dessiner = () => p.evaluate(() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))));
const ouvre = async (nom, titre = nom) => {
  await bouton(nom).click();
  const d = p.getByRole('dialog', { name: titre }); await d.waitFor(); return d;
};
const fermee = d => d.waitFor({ state: 'hidden' });
const vue = () => p.locator('.stage .char-pane > svg:not(.decor)').waitFor({ state: 'visible' });
const photo = async nom => { if (captures) await p.screenshot({ path: join(captures, `${nom}.png`) }); };
try {
  if (captures) await mkdir(captures, { recursive: true });
  await p.goto(new URL('app/', base).href);
  assert.equal(await p.locator('h1').innerText(), 'Lectura');
  assert.ok((await p.getByRole('link', { name: /Télécharger pour Android/u }).first().getAttribute('href')).endsWith('/Lectura.apk'));
  await p.getByRole('link', { name: 'Utiliser dans le navigateur' }).click();
  assert.equal(p.url(), new URL('#/scene', base).href);
  await bouton('Passer').click(); await vue();
  for (const nom of ['Lire', 'Arrêter', 'Volume −', 'Couper le son', 'Volume +', 'Plein écran']) {
    const r = await bouton(nom).boundingBox();
    assert.ok(r && r.x >= 0 && r.y >= 0 && r.x + r.width <= 321 && r.y + r.height <= 569, `Dock visible sans défiler : ${nom} ${JSON.stringify(r)}`);
  }
  await photo('commandes-320');
  const cadre = () => p.locator('.char-pane > svg:not(.decor)').boundingBox();
  const classique = (await cadre()).height;
  let d = await ouvre('Scène');
  const taille = d.getByRole('slider', { name: 'Taille du personnage' });
  await taille.fill('400'); await dessiner(); assert.ok((await cadre()).height > classique);
  const classique400 = (await cadre()).height;
  for (const [label,n] of [['Position horizontale', 35], ['Position verticale', -35]]) await d.getByRole('slider', { name: label }).fill(String(n));
  await dessiner();
  const a = await cadre(), z = await p.locator('.stage').boundingBox();
  assert.ok(a.x > z.x && a.y > z.y && a.x + a.width < z.x + z.width && a.y + a.height < z.y + z.height, 'Tête et pieds dans le cadre à 400 %');
  await photo('tiroir-scene-320');
  await p.keyboard.press('Escape'); await fermee(d);
  assert.equal(await bouton('Scène').evaluate(e => e === document.activeElement), true);
  d = await ouvre('Paramètres');
  assert.equal(await d.getByRole('link').count(), 5);
  const grip = await d.locator('.poignee-tiroir').boundingBox();
  const x = grip.x + grip.width / 2, y = grip.y + grip.height / 2;
  await p.mouse.move(x, y); await p.mouse.down(); await p.mouse.move(x, y+82, { steps: 8 }); await p.mouse.up();
  await fermee(d);
  assert.equal(await bouton('Paramètres').evaluate(e => e === document.activeElement), true);
  d = await ouvre('Paramètres');
  await p.locator('.fond-tiroir').click({ position: { x: 5, y: 5 } }); await fermee(d);
  d = await ouvre('Paramètres'); await d.getByRole('link', { name: 'Application' }).click();
  await p.getByRole('heading', { name: 'Application', exact: true }).waitFor();
  await p.getByRole('combobox').first().selectOption('en');
  await p.getByRole('link', { name: 'Back to the scene' }).waitFor();
  d = await ouvre('Settings'); await d.getByRole('link', { name: 'Voice', exact: true }).click();
  await p.getByRole('heading', { name: 'Voice', level: 1 }).waitFor();
  d = await ouvre('Settings'); await d.getByRole('link', { name: 'Application', exact: true }).click();
  await p.getByRole('combobox').first().selectOption('fr');
  await p.getByRole('link', { name: 'Retour à la scène' }).click(); await vue();
  assert.ok(Math.abs((await cadre()).height - classique400) < 1, 'Cadrage classique conservé');
  await p.evaluate(async () => {
    const { AudioEngine } = await import('./src/modules/audio.js');
    const init = AudioEngine.prototype.init;
    AudioEngine.prototype.init = function () { init.call(this); window.__piste = this.el; };
  });
  const texte = 'Nous lisons ce passage à voix haute, pendant que le cadrage est modifié. '.repeat(5);
  await p.locator('textarea.texte').fill(texte);
  const hz = 16000, wav = encodeWav(Float32Array.from({ length: hz * 18 }, (_, i) => .12 * Math.sin(i * Math.PI * 2 * 220 / hz)), hz);
  const fichier = p.waitForEvent('filechooser'); await bouton('Importer un fichier audio').click();
  await (await fichier).setFiles({ name: 'lecture-temoin.wav', mimeType: wav.type, buffer: Buffer.from(await wav.arrayBuffer()) });
  await p.getByText(/lecture-temoin.wav/u).first().waitFor();
  await bouton('Lire').click();
  await attendre(() => window.__piste?.currentTime > .18 && !window.__piste.paused);
  const debut = await p.evaluate(() => window.__piste.currentTime);
  d = await ouvre('Scène');
  await d.getByRole('slider', { name: 'Taille du personnage' }).fill('300');
  await d.getByRole('checkbox', { name: 'Fond uni' }).check();
  await d.locator('input[type=color]').fill('#17233b');
  await d.getByRole('slider', { name: 'Éclairage du décor' }).fill('78');
  await d.getByRole('button', { name: 'Fermer' }).click();
  await attendre(debut => !window.__piste.paused && window.__piste.currentTime > debut + .25, debut);
  await bouton('Volume −').click();
  await bouton('Couper le son').click();
  await attendre(() => !window.__piste.paused);
  await p.locator('.scene-outils > summary').click();
  await bouton('Accélérer').click();
  await attendre(() => window.__piste.playbackRate === 1.25);
  await bouton('Plein écran').click();
  await attendre(() => document.fullscreenElement || document.querySelector('.plein-fenetre'));
  await bouton('Plein écran').click();
  await attendre(() => !document.fullscreenElement && !document.querySelector('.plein-fenetre'));
  await bouton('Pause').click();
  const pause = await p.evaluate(() => window.__piste.currentTime);
  await dessiner(); assert.equal(await p.evaluate(() => window.__piste.currentTime), pause);
  await bouton('Reprendre').click();
  await bouton('Arrêter').click();
  await attendre(() => window.__piste.paused);
  const preferences = await p.evaluate(async () => (await import('./src/modules/storage.js')).loadSettings());
  assert.equal(preferences.volume, .95); assert.equal(preferences.lumiereScene, 78); assert.equal(preferences.fondUni, true);
  assert.deepEqual(erreurs, []);
  console.log('Landing /app/, dock 320×568, clavier et glissement des tiroirs, routes FR/EN, cadrage max, lecture WAV continue, pause/reprise, vitesse, volume, plein écran et réglages persistants OK.');
} finally { await b.close(); }
