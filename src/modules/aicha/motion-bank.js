import { CLIPS, CANAUX } from './motion-clips.js';
import { bound, smooth, interp, windowAt } from './math.js';

const FAMILLES = Map.groupBy ? Map.groupBy(CLIPS, c => c.famille) : new Map([...new Set(CLIPS.map(c => c.famille))].map(f => [f, CLIPS.filter(c => c.famille === f)]));
const IDX = Object.fromEntries(CANAUX.map((c, i) => [c, i]));
const ponctuations = new Set(['accent', 'rejouit', 'hoche', 'nuance']);

function hasard(texte, sel) {
  let x = sel;
  for (let i = 0; i < texte.length; i++) x = Math.imul(x ^ texte.charCodeAt(i), 16777619);
  if (!x) x = 1;
  return () => { x ^= x << 13; x ^= x >>> 17; x ^= x << 5; return (x >>> 0) / 4294967296; };
}
function choisirClip(alea) {
  const dernier = new Map(); let precedent = '';
  return (famille, tag, t) => {
    const possibles = FAMILLES.get(famille).filter(c => c.id !== precedent);
    const libres = possibles.filter(c => t - (dernier.get(c.id) ?? -Infinity) >= 7);
    const pool = libres.length ? libres : possibles;
    const poids = c => c.poids * (c.tag === tag ? 6 : 1);
    let n = alea() * pool.reduce((v, c) => v + poids(c), 0);
    const clip = pool.find(c => (n -= poids(c)) < 0) || pool.at(-1);
    precedent = clip.id; dernier.set(clip.id, t);
    return clip;
  };
}

function lectureClip(clip, t, fin, side, puissance) {
  return { clip, start: t, end: Math.min(fin, t + clip.duree), side, puissance };
}
function delta(v, u, sortie) {
  const poses = v.clip.poses;
  let i = 1;
  while (i < poses.length - 1 && poses[i][0] < u) i++;
  const a = poses[i - 1], b = poses[i], k = smooth(a[0], b[0], u);
  for (let c = 0; c < sortie.length; c++) sortie[c] = interp(a[c + 1], b[c + 1], k);
}

function ajouter(pose, v, temps, gain, expression, monture, scratch) {
  if (!v) return;
  delta(v, (temps - v.start) / (v.end - v.start), scratch);
  const g = Math.min(1.08, gain * v.puissance), calme = g * (1 - .94 * pose.marche);
  const d = c => scratch[IDX[c]], dir = v.side;
  const jeuBras = (cote, autre) => {
    const k = calme * (1 - bound(pose[`hanche${cote}`])), suffixe = autre ? '2' : '';
    const arm = 'arm' + cote, flex = 'flex' + cote, open = 'open' + cote, wrist = 'wrist' + cote;
    pose[arm] = bound(pose[arm] + k * d('arm' + suffixe), -20, 47);
    pose[flex] = bound(pose[flex] + k * d('flex' + suffixe) * (1 - .68 * smooth(12, 74, pose[flex])), 0, cote === 'L' ? 112 : 99);
    pose[open] = Math.max(pose[open], bound(k * d('palm' + suffixe)));
    pose[wrist] = bound(pose[wrist] + k * d('wrist' + suffixe), -19, 19);
    if (!autre) pose['index' + cote] = Math.max(pose['index' + cote], bound(k * d('point')));
  };
  if (v.clip.famille !== 'visage') {
    jeuBras(dir < 0 ? 'L' : 'R', false); jeuBras(dir < 0 ? 'R' : 'L', true);
    pose.weight += calme * dir * d('weight'); pose.hip += calme * dir * d('hip'); pose.settle += calme * d('settle');
    pose.breath += calme * d('breath'); pose.neck += calme * dir * d('neck'); pose.tilt += calme * dir * d('tilt');
    pose.yaw = bound(pose.yaw + calme * dir * d('yaw'), -19, 19);
    pose.pitch = bound(pose.pitch + calme * d('pitch'), -13, 13);
    const ajuste = d('adjust') * calme;
    if (monture) { pose.lunettes = Math.max(pose.lunettes, ajuste); pose.ajuste -= .8 * ajuste; }
    pose.ourlet = Math.max(pose.ourlet, calme * d('sleeve'), monture ? 0 : ajuste);
    if (v.clip.famille === 'jambes') {
      const attache = dir < 0 ? 'stepL' : 'stepR', opposé = dir < 0 ? 'stepR' : 'stepL';
      const pied = pose[attache], autre = pose[opposé], lever = Math.max(0, calme * d('lift'));
      pose[attache] = { ...pied, x: pied.x + calme * dir * d('stepX'), z: pied.z + calme * d('stepZ'), lift: pied.lift + lever,
        pitch: pied.pitch + calme * d('heel'), roll: (pied.roll || 0) + dir * calme * d('roll'), grounded: pied.grounded && lever < .04 };
      pose[opposé] = { ...autre, pitch: autre.pitch + calme * d('heel2') };
    }
  }
  if (!expression) {
    pose.gazeX = bound(pose.gazeX + g * dir * d('gx'), -1.8, 1.8); pose.gazeY = bound(pose.gazeY + g * d('gy'), -1.04, 1.12);
    pose.inner = bound(pose.inner + g * d('inner'), -1.12, 1.16); pose.outer = bound(pose.outer + g * d('outer'), -1.02, 1.22);
    pose.asym = bound(pose.asym + g * dir * d('asym'), -.98, .98); pose.lids = bound(pose.lids + g * d('lids'), -1, 1);
    pose.focus = bound(pose.focus + g * d('focus'));
    const fort = dir < 0 ? 'blinkL' : 'blinkR', autre = dir < 0 ? 'blinkR' : 'blinkL';
    pose[fort] = Math.max(pose[fort], bound(g * d('blink'))); pose[autre] = Math.max(pose[autre], bound(g * d('blink2')));
  }
}

/** Random access on the same clock as the text. No draw-loop RNG or lip-sync channels. */
export function pisteMouvements(plan, texte) {
  const parole = [], micro = [], scratch = new Float64Array(CANAUX.length);
  const a = hasard(texte, 0x811c9dc5), choisir = choisirClip(a);
  let disponible = 0;
  for (const c of plan.cues) {
    const span = c.end - c.start;
    if (span < .50 || c.kind === 'salut' || c.start < disponible - 1e-7) continue;
    if (c.hand === 0 && !['ecoute', 'question', 'hoche', 'accent'].includes(c.kind)) continue;
    const tag = c.kind === 'ecoute' && windowAt(plan.reprises, c.end + .12, c.start) ? 'reprise' : c.kind;
    const accent = ponctuations.has(c.kind) || c.ponctuation && a() < .42;
    const famille = c.kind === 'question' ? 'question' : c.kind === 'ecoute' ? 'transition' : accent ? 'ponctuation' : 'parole';
    const clip = choisir(famille, accent ? c.ponctuation || tag : tag, c.start);
    const start = c.start + (famille === 'question' || accent ? Math.max(0, span - clip.duree) : 0);
    parole.push(lectureClip(clip, start, c.end, c.hand || c.side || 1, (.81 + .19 * a()) * smooth(.34, .90, span)));
    disponible = parole.at(-1).end + .13;
  }
  const b = hasard(texte, 0x24af1823), choisirMicro = choisirClip(b);
  let prochain = 5 + 10 * b();
  const avancer = t => {
    while (prochain <= t) {
      const debut = prochain, fin = debut + 2;
      const parle = !!windowAt(plan.paroles, fin, debut), marche = !!windowAt(plan.marches, fin, debut - .12);
      const position = b();
      const famille = marche || position < (parle ? .57 : .29) ? 'visage' : position < (parle ? .86 : .65) ? 'jambes' : 'parasite';
      const clip = choisirMicro(famille, parle && famille !== 'jambes' ? 'speech' : 'quiet', debut);
      micro.push(lectureClip(clip, debut, fin, b() < .5 ? -1 : 1, (parle ? .72 : 1) * (.74 + .26 * b())));
      prochain += 5 + 10 * b();
    }
  };
  return {
    parole,
    micros(t) { avancer(t); return micro; },
    appliquer(pose, ms, { gain = 1, expression = '', monture = false } = {}) {
      if (!gain) return pose;
      const t = Math.max(0, ms / 1000);
      avancer(t);
      ajouter(pose, windowAt(parole, t), t, gain, expression, monture, scratch);
      ajouter(pose, windowAt(micro, t), t, gain, expression, monture, scratch);
      return pose;
    },
  };
}
