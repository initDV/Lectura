import { describe, expect, it } from 'vitest';
import { planAicha, poseAicha, sourireDoux, SOURIRE_DOUX_MAX } from '../src/modules/aicha/motion.js';

const seg = (texte, debutMs, finMs, options = {}) => ({ texte, debutMs, finMs, ...options });

describe('Sourire doux : progressif, rare, jamais après une négation ou un passage triste', () => {
  it('s’ouvre doucement sur un mot aimable, sans atteindre le sourire plein', () => {
    const plan = planAicha([seg('Bonjour, merci beaucoup.', 0, 2400, { speechEndMs: 2200 })], 2400);
    expect(plan.sourires).toHaveLength(1);
    const tenu = sourireDoux(plan, 1.2);
    expect(tenu).toBeGreaterThan(0.25);
    expect(tenu).toBeLessThanOrEqual(SOURIRE_DOUX_MAX + 1e-9);
    expect(sourireDoux(plan, 0)).toBe(0);
    expect(sourireDoux(plan, 0.3)).toBeLessThan(tenu);
    expect(sourireDoux(plan, 6)).toBe(0);
  });

  it('ignore une négation, un passage triste et une phrase sans mot aimable', () => {
    expect(planAicha([seg('Ce n’est pas super.', 0, 2000)], 2000).sourires).toEqual([]);
    expect(planAicha([seg('Merci, c’est triste.', 0, 2000)], 2000).sourires).toEqual([]);
    expect(planAicha([seg('Voici la liste des fruits.', 0, 2000)], 2000).sourires).toEqual([]);
  });

  it('ne sourit qu’une fois sur trois phrases au plus', () => {
    const phrases = ['Merci.', 'Merci.', 'Merci.', 'Merci.'].map((texte, i) => seg(texte, i * 1500, i * 1500 + 1400));
    expect(planAicha(phrases, 6000).sourires).toHaveLength(2);
  });

  it('se désactive en mode réduit, sans changer le reste de la pose', () => {
    const plan = planAicha([seg('Bonjour, merci beaucoup.', 0, 2400, { speechEndMs: 2200 })], 2400);
    const sans = { ...plan, sourires: [] };
    expect(poseAicha(plan, 1200, { reduit: true }).smile).toBe(poseAicha(sans, 1200, { reduit: true }).smile);
  });
});
