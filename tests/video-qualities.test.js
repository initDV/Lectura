import { afterEach, describe, expect, it, vi } from 'vitest';
import { debitVideo, dimensionsVideo, startRecording } from '../src/modules/recorder.js';

afterEach(() => vi.unstubAllGlobals());

describe('Résolutions vidéo Web', () => {
  it('garde les dimensions HD existantes pour les deux ratios', () => {
    expect(dimensionsVideo('16:9')).toEqual({ w: 1280, h: 720 });
    expect(dimensionsVideo('9:16')).toEqual({ w: 720, h: 1280 });
  });

  it('choisit la vraie orientation 4K UHD sans étirer la scène', () => {
    expect(dimensionsVideo('16:9', 'uhd')).toEqual({ w: 3840, h: 2160 });
    expect(dimensionsVideo('9:16', 'uhd')).toEqual({ w: 2160, h: 3840 });
    expect(dimensionsVideo('ratio-inconnu', 'uhd')).toEqual({ w: 3840, h: 2160 });
  });

  it('augmente le débit demandé en UHD et conserve un débit raisonnable en HD', () => {
    expect(debitVideo()).toBe(1_200_000);
    expect(debitVideo('uhd')).toBe(20_000_000);
  });

  it('libère la piste canvas si le navigateur refuse le mode UHD', async () => {
    const erreur = new Error('Résolution non prise en charge');
    class FauxMediaRecorder {
      static isTypeSupported() { return true; }
      constructor() { throw erreur; }
    }
    vi.stubGlobal('MediaRecorder', FauxMediaRecorder);
    const piste = { stop: vi.fn() }, canvas = {
      captureStream: vi.fn(() => ({ getVideoTracks: () => [piste], addTrack: vi.fn() })),
    };
    await expect(startRecording({ canvas, qualite: 'uhd' })).rejects.toThrow(erreur);
    expect(piste.stop).toHaveBeenCalledOnce();
  });
});
