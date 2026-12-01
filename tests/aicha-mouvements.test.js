import { describe, expect, it } from 'vitest';
import { CLIPS, CANAUX } from '../src/modules/aicha/motion-clips.js';
import { pisteMouvements } from '../src/modules/aicha/motion-bank.js';
import { planAicha, poseAicha } from '../src/modules/aicha/motion.js';
import { jambesAicha } from '../src/modules/aicha/rig.js';

const texte = 'Voici le principe. Veux-tu entendre la suite ? Oui, très volontiers ! Mais… est-ce vraiment tout ?';
const lignes = texte.match(/[^.?!]+[.?!]+/gu).map(s => s.trim());
const parties = lignes.map((texte, i) => ({ texte, debutMs: i*3500, speechEndMs: i*3500+2650, finMs: (i+1)*3500, expression: 'auto' }));
const plan = planAicha(parties, 3500 * parties.length, { texte });
const piste = () => pisteMouvements(plan, texte);
const independants = ['avance', 'marche', 'mouth', 'smile', 'levres'];

describe('Banque de mouvements des cinq lectrices', () => {
  it('livre cent courbes nommées, originales et distinctes, raccordées sans saut', () => {
    const quantites = { question: 15, parole: 20, jambes: 15, visage: 15, parasite: 15, transition: 10, ponctuation: 10 };
    expect(CLIPS).toHaveLength(100);
    expect(new Set(CLIPS.map(c => c.id)).size).toBe(100);
    expect(new Set(CLIPS.map(c => JSON.stringify(c.poses))).size).toBe(100);
    for (const [famille, n] of Object.entries(quantites)) expect(CLIPS.filter(c => c.famille === famille)).toHaveLength(n);
    for (const clip of CLIPS) {
      expect(clip.duree).toBeGreaterThan(0); expect(clip.poids).toBeGreaterThan(0);
      expect(clip.poses[0]).toEqual([0, ...CANAUX.map(() => 0)]);
      expect(clip.poses.at(-1)).toEqual([1, ...CANAUX.map(() => 0)]);
      expect(clip.poses.every((p,i,a) => p.length === CANAUX.length+1 && p.every(Number.isFinite) && (!i || p[0] > a[i-1][0]))).toBe(true);
    }
  });

  it('choisit les fenêtres de question et respecte les autres repères et les visèmes lors des recherches', () => {
    const gestes = piste(), questions = plan.cues.filter(c => c.kind === 'question' && c.end-c.start >= .50);
    expect(questions.length).toBeGreaterThan(0);
    for (const c of questions) expect(gestes.parole.some(e => e.clip.famille === 'question' && e.start >= c.start && e.end <= c.end)).toBe(true);
    const events = gestes.parole;
    for (let i=1;i<events.length;i++) expect(events[i].start).toBeGreaterThanOrEqual(events[i-1].end+.13-1e-7);
    for (const e of events) {
      const ms = 500*(e.start+e.end), base = () => poseAicha(plan, ms, { variantes: true, bouche: [.1,.7,.1,.05,.04,.01] });
      const direct = gestes.appliquer(base(), ms, { monture: true });
      gestes.appliquer(poseAicha(plan, 28000), 28000);
      const relu = gestes.appliquer(base(), ms, { monture: true });
      expect(relu).toEqual(direct);
      for (const cle of independants) expect(relu[cle]).toEqual(base()[cle]);
      expect(relu).not.toEqual(base());
    }
  });

  it('espace les micro-gestes de 5 à 15 s, sans répétition immédiate ni concurrence avec un pas', () => {
    const gestes = piste(), micros = gestes.micros(900);
    expect(micros.length).toBeGreaterThan(60);
    let last = 0, id;
    for (const ev of micros) {
      const delai = ev.start-last;
      expect(delai).toBeGreaterThanOrEqual(5); expect(delai).toBeLessThanOrEqual(15);
      expect(ev.clip.id).not.toBe(id);
      if (ev.clip.famille === 'jambes') expect(plan.marches.some(w => w.start < ev.end && w.end > ev.start)).toBe(false);
      id = ev.clip.id; last = ev.start;
    }
    const repos = planAicha([], 0);
    const ids = ['aicha','charlotte','doriane','monique','prisca'];
    expect(new Set(ids.map(id => pisteMouvements(repos, `repos:${id}`).micros(15)[0].start)).size).toBe(5);
  });

  it('conserve des appuis atteignables et respecte le visage imposé', () => {
    const repos = planAicha([], 0), gestes = pisteMouvements(repos, 'repos:prisca');
    const micros = gestes.micros(800);
    for (const ev of micros) {
      const attente = 500*(ev.start+ev.end), avant = () => poseAicha(repos, 0, { attente, expression: 'colere', variantes: true });
      const v = gestes.appliquer(avant(), attente, { gain: 1.3, expression: 'colere' });
      for (const cle of ['inner','outer','asym','lids','focus','blinkL','blinkR','gazeX','gazeY']) expect(v[cle]).toEqual(avant()[cle]);
      expect(jambesAicha(v).every(j => j.reachable)).toBe(true);
      expect(gestes.appliquer(avant(), attente, { gain: 0 })).toEqual(avant());
    }
  });
});
