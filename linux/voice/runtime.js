// Same words, closed-question contour, and edge trimming as Lectura's Web voice.
// Hosted in QuickJS on the native synthesis thread; the ONNX tensors stay in C++.
import { phonemiser, phonemesEnIds } from '../../src/modules/voice/g2p_fr.js';
import { phrasePiper } from '../../src/modules/voice/question-pitch.js';
import { rognerBordsSiwis } from '../../src/modules/voice/piper-edges.js';
import config from './siwis.onnx.json';

export function ids(text) {
  const phones = phonemiser(text, true);
  return JSON.stringify(phones ? phonemesEnIds(phones, config.phoneme_id_map) : []);
}

// Autres voix Piper : même texte, phonèmes ids selon la table de la configuration de la voix.
export function idsFor(json) {
  const { text, map } = JSON.parse(json);
  const phones = phonemiser(text, false);
  return JSON.stringify(phones ? phonemesEnIds(phones, map) : []);
}

export function prosody(buffer, text, rate, speed, peak) {
  const samples = new Float32Array(buffer);
  return rognerBordsSiwis(phrasePiper(samples, text, rate, speed, peak), rate, peak).buffer;
}

// Kokoro (« Siwis · F · Kokoro ») : mêmes phonèmes que les autres voix, avec ɲ conservé (pas de « nj »).
// Séquence : pad 0, symboles de la liste tokens.txt (les absents sont ignorés), pad 0. Aucun pad entre phonèmes.
export function kokoroIds(json) {
  const { text, map } = JSON.parse(json);
  const phones = phonemiser(text, false);
  if (!phones) return JSON.stringify([]);
  const ids = [0];
  for (const p of phones.replace(/nj/g, 'ɲ').normalize('NFD')) {
    const v = map[p];
    if (v !== undefined) ids.push(v);
  }
  ids.push(0);
  return JSON.stringify(ids);
}
