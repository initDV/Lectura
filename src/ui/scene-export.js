// @ts-check
// scene-export.js : capture PNG et enregistrement vidéo de la scène (ouverts depuis le menu ou les raccourcis S et R).
// La vidéo ne filme pas l'écran : la scène est redessinée sur un canvas, le personnage vient du SVG vivant sérialisé (B5).
import { store } from '../state.js';
import { h } from './dom.js';
import { t } from '../modules/i18n.js';
import { drawScene, capturePng, downloadBlob, renderDecor, renderFondAtlas } from '../modules/capture.js';
import { startRecording, supportedMime, dimensionsVideo } from '../modules/recorder.js';
import { SvgFrame } from '../modules/svgframe.js';
import { fileBase } from '../modules/project.js';
import { notify, report } from '../modules/errors.js';
import { ouvrirMenuTelechargement } from './download-menu.js';
import { ouvrirModale } from './modale.js';
import { verifierExport, resumerVerification } from '../modules/verif-export.js';

const INTERVALLE_IMAGE_MS = 1000 / 30;

/**
 * @param {{ projet: any, badge: HTMLElement, pret: ()=>boolean, pourCanvas: ()=>any, source: ()=>any,
 *   pause: ()=>void, chercher: (ms:number)=>void, jouer: ()=>Promise<void>, format: ()=>string, qualite?: ()=>string, onQualite?: (q:string)=>Promise<void> }} o
 */
export function creerExport(o) {
  /** @type {any} */ let rec = null;

  function proposerHD() {
    ouvrirModale(t('scene.qualiteVideo'), fermer => [
      h('p', { class: 'muted', text: t('scene.qualiteVideo.echec') }),
      h('button', { type: 'button', class: 'btn btn-primary', text: t('scene.qualiteVideo.passerHd'), onClick: async () => {
        fermer();
        try { await o.onQualite?.('hd'); await demarrer('hd'); }
        catch (err) { report('video', err); }
      } }),
    ]);
  }

  async function capture() {
    if (!o.pret()) return notify(t('scene.err.rienACapturer'), 'info');
    try {
      const portrait = window.innerHeight > window.innerWidth;
      const decorCouleurs = store.settings?.decor || null;
      const blob = await capturePng(o.pourCanvas(), { w: portrait ? 1080 : 1280, h: portrait ? 1920 : 720, decorCouleurs });
      downloadBlob(blob, `${fileBase(o.projet)}-${new Date().toISOString().slice(0, 19).replace(/[:T]/g, '-')}.png`);
      notify(t('scene.captureOk'), 'ok');
    } catch (err) { report('capture', err); }
  }

  async function demarrer(qualiteForce = null) {
    if (!o.pret()) return notify(t('scene.err.rienACapturer'), 'info');
    const qualite = qualiteForce === 'uhd' || (!qualiteForce && o.qualite?.() === 'uhd') ? 'uhd' : 'hd';
    if (!supportedMime()) return notify(t('scene.err.videoNonGeree'), 'error');
    try {
      const f = dimensionsVideo(o.format(), qualite), canvas = h('canvas', { width: f.w, height: f.h }), ctx = canvas.getContext('2d');
      if (!ctx) throw new Error(t('scene.err.videoNonGeree'));
      await document.fonts?.ready;
      o.pause(); o.chercher(0);
      // Le SVG vivant doit refléter le début, pas la pose qui était en pause avant le retour à zéro.
      await new Promise((resolve) => requestAnimationFrame(resolve));
      const sc = o.pourCanvas(), frame = new SvgFrame(sc.svg);
      sc.terminal.revealTo(0);
      const [persoImage, decorImage, fondAtlasImage] = await Promise.all([
        frame.pret(sc.avance), !sc.peindreDecor && store.settings?.decor ? renderDecor(store.settings.decor) : null,
        renderFondAtlas(),
      ]);
      drawScene(ctx, f.w, f.h, { ...sc, persoImage, decorImage, fondAtlasImage });
      const source = o.source(), flux = source.stream, son = Boolean(flux?.getAudioTracks().length);
      const r = await startRecording({ canvas, audioStream: flux, fps: 30, qualite });
      rec = { ...r, ctx, w: f.w, h: f.h, frame, decorImage, fondAtlasImage, son, qualite, derniereImage: Number.NEGATIVE_INFINITY };
      o.badge.hidden = false;
      const prevenir = !son && source.kind !== 'apercu';
      notify(t(prevenir ? 'scene.videoSansSon' : 'scene.videoDebut'), prevenir ? 'warn' : 'info', 7000);
      await o.jouer();
    } catch (err) {
      const echec4k = qualite === 'uhd';
      rec?.stop().catch(() => {}); rec = null; o.badge.hidden = true;
      report('video', err);
      if (echec4k) proposerHD();
    }
  }

  async function arreter() {
    const r = rec;
    if (!r) return;
    rec = null; o.badge.hidden = true;
    o.pause();
    try {
      const blob = await r.stop();
      if (!blob.size) throw new Error('Enregistrement vide.');
      // Vérification : relit le fichier et signale les défauts classiques (durée absente,
      // index à la fin, piste audio muette, images manquantes). Ne bloque jamais le téléchargement.
      try {
        const verif = await verifierExport(blob, { attendSon: r.son });
        const resume = resumerVerification(verif);
        notify(t(verif.ok ? 'scene.video.verifOk' : 'scene.video.verifKo', { detail: resume }), verif.ok ? 'ok' : 'warn', 8000);
      } catch (err) { report('verif-export', err); }
      ouvrirMenuTelechargement({ videoBlob: blob, mime: r.mime, son: r.son, fileBase: fileBase(o.projet) });
    } catch (err) {
      report('video', err);
      if (r.qualite === 'uhd') proposerHD();
    }
  }

  return {
    get actif() { return !!rec; },
    capture, arreter,
    basculer: () => (rec ? arreter() : demarrer()),
    /** À chaque image de la scène : met à jour l'image du personnage et redessine le canvas enregistré. */
    image(now) {
      if (!rec) return;
      const horloge = Number.isFinite(now) ? now : performance.now();
      if (horloge - rec.derniereImage < INTERVALLE_IMAGE_MS) return;
      rec.derniereImage = horloge;
      const sc = o.pourCanvas();
      rec.frame.update(sc.avance);
      drawScene(rec.ctx, rec.w, rec.h, { ...sc, avance: rec.frame.avance, persoImage: rec.frame.image,
        decorImage: rec.decorImage, fondAtlasImage: rec.fondAtlasImage }, now);
    },
    /** Quitte l'écran : on jette l'enregistrement en cours. */
    abandonner() { if (rec) { rec.stop().catch(() => {}); rec = null; } },
  };
}
