import { describe, expect, it } from 'vitest';
import { planBouche, boucheA, REPOS_BOUCHE } from '../src/modules/aicha/mouth.js';

// Une consonne fermée (b, m, p) ou une ponctuation ne doit pas fermer la bouche quand le son passe.
// Sans son (gain nul ou pause), elle reste fermée. Les formes partagées ne sont jamais modifiées.
const segment = { debutMs: 0, finMs: 1200, speechEndMs: null, texte: 'Prenez-le' };
const piste = planBouche([segment], 'fr', false);
const instant = () => piste[0].phones.find((p) => p.ferme);
const bouche = (ms, son) => boucheA(ms, piste, son);

describe('fermeture des consonnes sur un son qui passe', () => {
  it('une bilabiale sur un son fort garde la bouche entrouverte', () => {
    const p = instant();
    expect(p).toBeTruthy();
    const milieu = (p.start + p.end) / 2;
    const ouverte = bouche(milieu, 1)[1];
    expect(ouverte).toBeGreaterThan(.15);
  });

  it('sans son, la même consonne reste fermée', () => {
    const p = instant();
    const milieu = (p.start + p.end) / 2;
    expect(bouche(milieu, 0)).toEqual(REPOS_BOUCHE);
    expect(bouche(milieu, .05)[1]).toBeLessThan(.05);
  });

  it('un son faible ne ferme pas la bouche davantage qu’un son fort', () => {
    const p = instant();
    const milieu = (p.start + p.end) / 2;
    expect(bouche(milieu, .5)[1]).toBeLessThanOrEqual(bouche(milieu, 1)[1] + 1e-9);
    expect(bouche(milieu, .5)[1]).toBeGreaterThanOrEqual(bouche(milieu, .1)[1]);
  });

  it('les formes partagées ne sont pas modifiées', () => {
    const p = instant();
    bouche((p.start + p.end) / 2, 1);
    expect(REPOS_BOUCHE).toEqual([1, 0, 0, 0, 0, 0]);
  });
});
