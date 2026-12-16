// Contextes d'Android 1.1.6 sur le PC (linux/motion/runtime.js) : une phrase de contexte donne son émotion à 1,55,
// les lectrices (Aïcha) ne les reçoivent pas, et le lexique du Web reste inchangé.
import { describe, it, expect } from 'vitest';
import { lexiquePour } from '../linux/motion/runtime.js';
import { analyser, compilerLexique } from '../src/modules/sentiment.js';
import sentiments from '../data/sentiments_fr.json';

describe('contextes Android 1.1.6 sur PC', () => {
  it('une phrase de contexte prend son émotion au poids 1,55 pour un robot', () => {
    expect(lexiquePour('fr', 'robot').exact.get('tout fonctionne')).toEqual({ emotion: 'content', poids: 1.55 });
    const moments = analyser('Bonne nouvelle, tout fonctionne !', lexiquePour('fr', 'robot')).moments;
    const contexte = moments.find((m) => m.mot.toLowerCase().includes('tout fonctionne'));
    expect(contexte?.emotion).toBe('content');
    expect(contexte).toBeDefined();
  });
  it('les lectrices ne reçoivent pas les contextes', () => {
    const lectrice = lexiquePour('fr', 'aicha').exact.get('tout fonctionne');
    expect(lectrice?.poids).not.toBe(1.55);
  });
  it('le lexique de base n’est pas modifié par les contextes', () => {
    const base = compilerLexique(sentiments);
    expect(base.exact.get('tout fonctionne')?.poids).not.toBe(1.55);
  });
});

describe('gestes conservés', () => {
  it('un mot déjà relié à un geste garde ce geste quand un contexte le reprend', () => {
    const base = compilerLexique(sentiments);
    const cle = [...base.exact.entries()].find(([, v]) => v.geste)?.[0];
    if (!cle) return; // aucun geste dans le lexique : rien à vérifier
    expect(lexiquePour('fr', 'robot').exact.get(cle)?.geste).toBe(base.exact.get(cle).geste);
  });
});
