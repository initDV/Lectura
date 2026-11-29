#!/usr/bin/env node
// Génère les 40 planches de mathématiques au format Atlas.
// Les dessins sont générés (pas de source externe).
// Usage : node tools/atlas-maths.mjs <mathematiques.json>
import { ecrireFiches, xml } from './atlas-data/ecriture.mjs';

const [sortie] = process.argv.slice(2);
if (!sortie) throw Error('Usage : node tools/atlas-maths.mjs <mathematiques.json>');

const texte = (x, y, taille, contenu, anchor = 'start', poids = '400', couleur = '#1f2a33') =>
  `<text x="${x}" y="${y}" font-family="sans-serif" font-size="${taille}" font-weight="${poids}" text-anchor="${anchor}" fill="${couleur}">${xml(contenu)}</text>`;
const CARTE = (titre) => [
  `<svg viewBox="0 0 420 248" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="${xml(titre)}">`,
  `<rect x="10" y="10" width="400" height="228" rx="14" fill="#eef4f0" stroke="#9dbfa6" stroke-width="2"/>`,
  texte(210, 38, 20, titre, 'middle', '600', '#3a5a46'),
  `<g id="diagramme">`,
].join('');

const sujets = [];
const vert = '#2f6f4f', orange = '#a94d32', gris = '#607779', pale = '#dce9de';
const pt = (x, y) => [Number(x.toFixed(2)), Number(y.toFixed(2))];
const segment = (a, b, c = gris, w = 1.5, pointille = false) =>
  `<line x1="${a[0]}" y1="${a[1]}" x2="${b[0]}" y2="${b[1]}" stroke="${c}" stroke-width="${w}"${pointille ? ' stroke-dasharray="4 4"' : ''}/>`;
const trait = (points, c = vert, w = 2.6) =>
  `<polyline points="${points.map(p => p.join(',')).join(' ')}" fill="none" stroke="${c}" stroke-width="${w}"/>`;
const forme = (points, fill, c = vert, w = 2) =>
  `<polygon points="${points.map(p => p.join(',')).join(' ')}" fill="${fill}" stroke="${c}" stroke-width="${w}"/>`;
const disque = (p, c = orange, r = 4) => `<circle cx="${p[0]}" cy="${p[1]}" r="${r}" fill="${c}"/>`;
const label = (p, t, c = vert) => texte(p[0], p[1], 13, t, 'middle', '650', c);
const legende = t => label([210, 228], t);
const mat = (id, nom, description, expressions, art, scenario) =>
  sujets.push({ id: `math-${id}`, nom, description, expressions, rappels: [], svg: CARTE(nom) + art, scenario });
const geste = (mots, zone, suite, points) => ({ mots, zone, suite, trajet: points?.flat() ?? null });
const graphe = (x0, x1, y0, y1) => {
  const point = (x, y) => pt(68 + (x - x0) * 284 / (x1 - x0), 207 - (y - y0) * 149 / (y1 - y0));
  const axes = segment(point(x0, 0), point(x1, 0)) + segment(point(0, y0), point(0, y1)) +
    label([362, point(0, 0)[1] + 4], 'x', gris) + label([point(0, 0)[0] + 10, 61], 'y', gris);
  const courbe = (f, a, b, n = 50) => Array.from({ length: n + 1 }, (_, i) => {
    const x = a + (b - a) * i / n;
    return point(x, f(x));
  });
  return { point, axes, courbe };
};

// ---- 1. Cercle ----
{
  const o = [148, 134], a = [76, 134], b = [220, 134];
  const rayon = [o, pt(o[0] + 72 * Math.cos(Math.PI / 4), o[1] - 72 * Math.sin(Math.PI / 4))];
  mat('cercle', 'Cercle', 'Tous les points du cercle sont à la même distance r du centre O. Le diamètre vaut 2r et la circonférence vaut 2πr.',
    ['cercle de centre', 'cercle de rayon', 'géométrie du cercle', 'cercle mathématique', 'radius of a circle'],
    `<circle cx="148" cy="134" r="72" fill="none" stroke="${vert}" stroke-width="3"/>` + trait([a, b]) + trait(rayon, orange) +
    label([173, 104], 'r', orange) + disque(o) + label([147, 155], 'O') + label([307, 121], 'diamètre = 2r') + label([307, 154], 'périmètre = 2πr'), [
      geste('rayon|radius', [140, 72, 72, 77], 'du centre au cercle|from the centre', rayon),
      geste('diamètre|diameter', [74, 121, 151, 35], 'diamètre deux fois plus long|twice the radius', [a, b]),
    ]);
}

// ---- 2. Triangle équilatéral ----
{
  const a = [210, 62], b = pt(128, 62 + 82 * Math.sqrt(3)), c = [292, b[1]];
  mat('triangle-equilateral', 'Triangle équilatéral', 'Les trois côtés sont de même longueur. Chacun des trois angles intérieurs mesure 60°.',
    ['triangle équilatéral', 'equilateral triangle'],
    forme([a, b, c], pale) + [[a, b], [b, c], [c, a]].map(([p, q]) => {
      const x = (p[0] + q[0]) / 2, y = (p[1] + q[1]) / 2;
      const dx = (q[1] - p[1]) / 20, dy = (p[0] - q[0]) / 20;
      return segment(pt(x - dx, y - dy), pt(x + dx, y + dy), orange, 2);
    }).join('') + label([210, 112], '60°') + legende('Trois côtés de même longueur'), [
      geste('côté|côtés|sides', [122, 60, 176, 148], 'les trois côtés égaux|three equal sides', [a, b, c, a]),
      geste('angle|angles|60 degrés', [186, 88, 48, 37], 'angle de soixante degrés|angle of sixty degrees'),
    ]);
}

// ---- 3. Théorème de Pythagore ----
{
  const a = [170, 135], b = [236, 135], c = [170, 69];
  const q1 = [a, b, [236, 201], [170, 201]], q2 = [[104, 69], c, a, [104, 135]];
  // Carré de l’hypoténuse : translation du segment par le vecteur perpendiculaire de même norme.
  const place = ([x, y]) => pt(210 + (x - 210) * .76 + 26, 49 + y * .76);
  const ca = q1.map(place), cb = q2.map(place), cc = [c, [236, 3], [302, 69], b].map(place);
  mat('pythagore', 'Théorème de Pythagore', 'Dans le triangle rectangle, l’aire du carré sur l’hypoténuse est la somme des aires des carrés sur les deux côtés de l’angle droit.',
    ['théorème de Pythagore', 'Pythagore', 'Pythagorean theorem', 'égalité de Pythagore'],
    forme(ca, '#ecceb5', orange) + forme(cb, '#c5e4d6') + forme(cc, '#cddde9', gris) + forme([a, b, c].map(place), '#fafbf7') +
    trait([[182, 135], [182, 123], [170, 123]].map(place), vert, 1.5) + label(place([203, 176]), 'a²', orange) +
    label(place([135, 108]), 'b²') + label(place([236, 70]), 'c²', gris) + legende('a² + b² = c²'), [
      geste('carré a|côté a', [193, 150, 69, 56], 'aire du premier carré|the first square', [...ca, ca[0]]),
      geste('carré b|côté b', [148, 99, 61, 56], 'aire du second carré|the second square', [...cb, cb[0]]),
      geste('hypoténuse|hypotenuse', [200, 48, 111, 111], 'carré sur l’hypoténuse|square on the hypotenuse', [...cc, cc[0]]),
    ]);
}

// ---- 4. Carré ----
{
  const svg = CARTE('Carré') + `
    <rect x="130" y="80" width="140" height="140" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <text x="118" y="76" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">A</text>
    <text x="279" y="76" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">B</text>
    <text x="279" y="218" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">C</text>
    <text x="118" y="218" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">D</text>
    <text x="210" y="238" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">côté c ; aire = c²</text>`;
  sujets.push({
    id: 'math-carre', nom: 'Carré',
    description: 'Quadrilatère dont les quatre côtés sont égaux et les quatre angles droits. Aire : c² (c = côté), périmètre : 4c.',
    expressions: ['carré ABCD', 'geometric square', 'carré de côté c', 'géométrie du carré'],
    rappels: ['4 côtés égaux', 'angles droits', 'aire = c²'],
    svg, scenario: [
      { mots: 'côté|coté|side|côtés', zone: [127, 69, 148, 26], suite: 'le côté c', trajet: [130, 80, 270, 80, 270, 220, 130, 220, 130, 80] },
      { mots: 'aire|surface|c²', zone: [170, 224, 140, 18], suite: 'l’aire égale à c²', trajet: [170, 232, 250, 232, 210, 224, 170, 224] },
    ],
  });
}

// ---- 5. Rectangle ----
{
  const svg = CARTE('Rectangle') + `
    <rect x="120" y="76" width="220" height="120" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <text x="108" y="72" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">A</text>
    <text x="348" y="72" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">B</text>
    <text x="348" y="201" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">C</text>
    <text x="108" y="201" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">D</text>
    <text x="210" y="230" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">L × ℓ ; aire = L × ℓ</text>`;
  sujets.push({
    id: 'math-rectangle', nom: 'Rectangle',
    description: 'Quadrilatère à quatre angles droits. Aire = longueur × largeur ; périmètre = 2(L + ℓ).',
    expressions: ['rectangle', 'rectangle ABCD', 'rectangle de longueur L', 'rectangle', 'rectangle mathématique'],
    rappels: ['angles droits', 'aire = L × ℓ'],
    svg, scenario: [
      { mots: 'longueur|longueur L|L', zone: [200, 70, 130, 16], suite: 'la longueur L', trajet: [120, 76, 340, 76, 120, 96, 340, 96] },
      { mots: 'largeur|largeur ℓ|l', zone: [108, 110, 18, 110], suite: 'la largeur ℓ', trajet: [120, 76, 120, 196, 140, 76, 140, 196] },
      { mots: 'aire|surface', zone: [170, 228, 120, 18], suite: 'l’aire L × ℓ', trajet: [170, 236, 250, 236, 210, 228, 170, 228] },
    ],
  });
}

// ---- 6. Parallélogramme ----
{
  const svg = CARTE('Parallélogramme') + `
    <polygon points="100,70 300,70 270,200 70,200" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <text x="92" y="66" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">A</text>
    <text x="308" y="66" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">B</text>
    <text x="282" y="216" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">C</text>
    <text x="62" y="216" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">D</text>
    <text x="210" y="236" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">côtés opposés parallèles et égaux</text>`;
  sujets.push({
    id: 'math-parallelogramme', nom: 'Parallélogramme',
    description: 'Quadrilatère dont les côtés opposés sont parallèles et de même longueur. Aire = base × hauteur.',
    expressions: ['parallélogramme', 'parallélogramme ABCD', 'parallélogramme', 'parallélogramme mathématique'],
    rappels: ['côtés opposés parallèles', 'aire = base × hauteur'],
    svg, scenario: [
      { mots: 'côté|coté|base|side', zone: [140, 64, 150, 16], suite: 'la base et les côtés', trajet: [100, 70, 300, 70, 270, 200, 70, 200, 100, 70] },
      { mots: 'parallèle|parallele|hauteur|height', zone: [180, 100, 60, 60], suite: 'les côtés parallèles et la hauteur', trajet: [150, 70, 150, 200, 220, 70, 220, 200, 150, 70] },
    ],
  });
}

// ---- 7. Losange ----
{
  const svg = CARTE('Losange') + `
    <polygon points="210,50 330,135 210,220 90,135" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <line x1="90" y1="135" x2="330" y2="135" stroke="#2f6f4f" stroke-width="2"/>
    <line x1="210" y1="50" x2="210" y2="220" stroke="#2f6f4f" stroke-width="2"/>
    <text x="226" y="60" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">A</text>
    <text x="227" y="218" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">C</text>
    <text x="340" y="139" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">B</text>
    <text x="80" y="139" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">D</text>
    <text x="210" y="230" text-anchor="middle" font-family="sans-serif" font-size="12" font-weight="600" fill="#2f6f4f">diagonales perpendiculaires</text>`;
  sujets.push({
    id: 'math-losange', nom: 'Losange',
    description: 'Quadrilatère dont les quatre côtés sont égaux. Ses diagonales sont perpendiculaires et se coupent en leur milieu.',
    expressions: ['losange ABCD', 'rhombus', 'losange mathématique'],
    rappels: ['4 côtés égaux', 'diagonales perpendiculaires'],
    svg, scenario: [
      { mots: 'côté|coté|side|côtés', zone: [140, 100, 150, 30], suite: 'les quatre côtés égaux', trajet: [210, 50, 330, 135, 210, 220, 90, 135, 210, 50] },
      { mots: 'diagonale|diagonales|perpendiculaire', zone: [100, 125, 230, 26], suite: 'les diagonales perpendiculaires', trajet: [90, 135, 330, 135, 210, 50, 210, 220, 90, 135] },
    ],
  });
}

// ---- 8. Trapèze ----
{
  const svg = CARTE('Trapèze') + `
    <polygon points="90,80 330,80 280,200 140,200" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <text x="82" y="76" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">A</text>
    <text x="338" y="76" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">B</text>
    <text x="290" y="216" text-anchor="start" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">C</text>
    <text x="132" y="216" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">D</text>
    <text x="210" y="236" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">bases parallèles</text>`;
  sujets.push({
    id: 'math-trapez', nom: 'Trapèze',
    description: 'Quadrilatère ayant deux côtés opposés parallèles, appelés bases. Aire = (B + b) × h / 2.',
    expressions: ['trapèze ABCD', 'trapezoid', 'trapezoid', 'trapèze mathématique'],
    rappels: ['deux bases parallèles', 'aire = (B+b)×h/2'],
    svg, scenario: [
      { mots: 'base|bases|parallèle|parallele', zone: [130, 76, 170, 16], suite: 'les deux bases parallèles', trajet: [90, 80, 330, 80, 140, 200, 280, 200, 90, 80] },
      { mots: 'hauteur|height|h', zone: [170, 110, 70, 60], suite: 'la hauteur h', trajet: [150, 80, 150, 200, 220, 80, 220, 200, 150, 80] },
    ],
  });
}

// ---- 9. Pentagone régulier ----
{
  const pts = [];
  for (let i = 0; i < 5; i++) { const a = (-90 + i * 72) * Math.PI / 180; pts.push(pt(210 + 75 * Math.cos(a), 137 + 75 * Math.sin(a))); }
  const svg = CARTE('Pentagone régulier') + `
    <polygon points="${pts.map(p => p.join(',')).join(' ')}" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <text x="210" y="232" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">5 côtés égaux, 5 angles égaux</text>`;
  sujets.push({
    id: 'math-pentagone', nom: 'Pentagone régulier',
    description: 'Polygone à cinq côtés égaux et cinq angles égaux (108° chacun).',
    expressions: ['pentagone', 'pentagone régulier', 'regular pentagon', 'pentagone', 'pentagone mathématique'],
    rappels: ['5 côtés égaux', 'angles 108°'],
    svg, scenario: [
      { mots: 'côté|coté|side|côtés', zone: [150, 120, 130, 30], suite: 'les cinq côtés égaux', trajet: pts.flat().concat([pts[0][0], pts[0][1]]) },
    ],
  });
}

// ---- 10. Hexagone régulier ----
{
  const pts = [];
  for (let i = 0; i < 6; i++) { const a = (-90 + i * 60) * Math.PI / 180; pts.push(pt(210 + 75 * Math.cos(a), 137 + 75 * Math.sin(a))); }
  const svg = CARTE('Hexagone régulier') + `
    <polygon points="${pts.map(p => p.join(',')).join(' ')}" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <text x="210" y="232" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">6 côtés égaux, 120°</text>`;
  sujets.push({
    id: 'math-hexagone', nom: 'Hexagone régulier',
    description: 'Polygone à six côtés égaux et six angles égaux (120° chacun).',
    expressions: ['hexagone', 'hexagone régulier', 'regular hexagon', 'hexagone', 'hexagone mathématique'],
    rappels: ['6 côtés égaux', 'angles 120°'],
    svg, scenario: [
      { mots: 'côté|coté|side|côtés', zone: [150, 110, 130, 40], suite: 'les six côtés égaux', trajet: pts.flat().concat([pts[0][0], pts[0][1]]) },
    ],
  });
}

// ---- 11. Ellipse ----
{
  const cx = 208, cy = 133, a = 128, b = 65, c = Math.sqrt(a * a - b * b);
  const f = pt(cx - c, cy), g = pt(cx + c, cy), p = pt(cx + a * Math.cos(1), cy - b * Math.sin(1));
  mat('ellipse', 'Ellipse', 'Pour tout point P de l’ellipse, la somme des distances PF₁ + PF₂ est constante et égale à la longueur du grand axe.',
    ['ellipse focale', 'foyers de l’ellipse', 'ellipse géométrique', 'foci of an ellipse'],
    `<ellipse cx="${cx}" cy="${cy}" rx="${a}" ry="${b}" fill="none" stroke="${vert}" stroke-width="3"/>` +
    segment([cx - a, cy], [cx + a, cy], gris, 1, true) + trait([f, p, g], orange) +
    disque(f) + disque(g) + disque(p) + label([f[0], cy + 23], 'F₁') + label([g[0], cy + 23], 'F₂') +
    label([p[0] + 10, p[1] - 11], 'P', orange) + legende('PF₁ + PF₂ : une somme constante'), [
      geste('foyer|foyers|foci', [84, 113, 249, 53], 'distance aux deux foyers|distances to the foci', [f, p, g]),
      geste('grand axe|major axis', [73, 118, 272, 32], 'longueur du grand axe|length of the major axis', [[cx - a, cy], [cx + a, cy]]),
    ]);
}

// ---- 12. Cercle trigonométrique ----
{
  const o = [149, 137], r = 76, p = pt(o[0] + r * .8, o[1] - r * .6), x = [p[0], o[1]], y = [o[0], p[1]];
  mat('cercle-trigo', 'Cercle trigonométrique', 'Sur le cercle de rayon 1, le point P d’angle θ mesuré à partir de l’axe horizontal positif a pour coordonnées (cos θ, sin θ).',
    ['cercle trigonométrique', 'cercle unité', 'unit circle'],
    `<circle cx="149" cy="137" r="76" fill="none" stroke="${vert}" stroke-width="2.5"/>` +
    segment([63, 137], [235, 137]) + segment([149, 56], [149, 218]) + segment(p, x, gris, 1.4, true) + segment(p, y, gris, 1.4, true) +
    trait([o, p], orange) + disque(p) + label([p[0] + 11, p[1] - 8], 'P') +
    `<path d="M174 137 A25 25 0 0 0 169 122" fill="none" stroke="${orange}" stroke-width="1.6"/>` + label([186, 125], 'θ', orange) +
    label([300, 118], 'abscisse : cos θ') + label([300, 154], 'ordonnée : sin θ'), [
      geste('cosinus|cos θ|cosine', [141, 101, 79, 45], 'projection horizontale|horizontal projection', [p, x, o]),
      geste('sinus|sin θ|sine', [142, 84, 83, 65], 'projection verticale|vertical projection', [p, y, o]),
    ]);
}

// ---- 13. Fonction affine ----
{
  const { point, axes } = graphe(-2, 4, -1, 4);
  const droite = [point(-2, 0), point(4, 3)];
  const delta = [point(0, 1), point(2, 1), point(2, 2)];
  mat('fonction-affine', 'Fonction affine', 'La droite de y = x/2 + 1 coupe l’axe vertical en 1. Avancer de 2 ajoute 1 à y ; la pente vaut 1/2.',
    ['fonction affine', 'droite affine', 'affine function'],
    axes + trait(droite, orange) + trait(delta, gris, 1.2) + disque(delta[0]) + label([delta[1][0] + 24, delta[1][1] - 7], 'pente') + legende('y = x/2 + 1'), [
      geste('pente|slope', [162, 111, 127, 75], 'mesure de la pente|change in slope', delta),
      geste('ordonnée à l’origine|intercept', [143, 130, 51, 40], 'coupe l’axe vertical|vertical intercept'),
    ]);
}

// ---- 14. Parabole ----
{
  const { point, axes, courbe } = graphe(-2, 2, -.3, 4.3);
  const points = courbe(x => x * x, -2, 2);
  mat('parabole', 'Parabole', 'La courbe de y = x² a son sommet à l’origine et est symétrique par rapport à l’axe vertical.',
    ['parabole quadratique', 'parabole y égale x carré', 'quadratic parabola', 'courbe parabolique'],
    axes + trait(points, orange) + disque(point(0, 0)) + legende('y = x²'), [
      geste('sommet|vertex', [179, 159, 62, 54], 'sommet de la courbe|vertex at the origin'),
      geste('branche|branches|courbe', [62, 55, 294, 153], 'courbe de la parabole|the parabola opens', points),
    ]);
}

// ---- 15. Hyperbole ----
{
  const { axes, courbe } = graphe(-3.2, 3.2, -3.2, 3.2);
  const gauche = courbe(x => 1 / x, -3, -1 / 3), droite = courbe(x => 1 / x, 1 / 3, 3);
  mat('hyperbole', 'Hyperbole', 'La courbe de y = 1/x occupe deux quadrants opposés. Les axes sont des asymptotes et x = 0 est hors du domaine.',
    ['hyperbole inverse', 'fonction inverse', 'hyperbole équilatère', 'reciprocal hyperbola', 'courbe de l’hyperbole'],
    axes + trait(gauche, orange) + trait(droite, orange) + legende('y = 1/x · x ≠ 0'), [
      geste('branche positive|positive branch', [214, 54, 141, 76], 'dans le quadrant positif|upper branch', droite),
      geste('branche négative|negative branch', [64, 132, 142, 78], 'dans le quadrant négatif|lower branch', gauche),
      geste('asymptote|axes|asymptotes', [195, 52, 30, 159], 'les axes sont des asymptotes|the axes are asymptotes'),
    ]);
}

// ---- 16. Fonction exponentielle ----
{
  const { point, axes, courbe } = graphe(-3, 1.5, -.25, 4.7);
  const points = courbe(Math.exp, -3, 1.5);
  mat('exponentielle', 'Exponentielle', 'La courbe de y = eˣ passe par (0, 1), reste positive et se rapproche de y = 0 vers la gauche.',
    ['fonction exponentielle', 'croissance exponentielle', 'exponential function'],
    axes + trait(points, orange) + disque(point(0, 1)) + label([point(0, 1)[0] + 16, point(0, 1)[1] + 2], '1') + legende('y = eˣ'), [
      geste('croissance|growth', [190, 57, 166, 134], 'la courbe croît|exponential growth', points),
      geste('asymptote horizontale|horizontal asymptote', [64, 185, 168, 25], 'se rapproche de zéro|approaches zero'),
    ]);
}

// ---- 17. Logarithme ----
{
  const { point, axes, courbe } = graphe(-.25, 4.2, -2.1, 1.55);
  const points = courbe(Math.log, Math.exp(-2), 4, 80);
  mat('logarithme', 'Logarithme népérien', 'La courbe de y = ln x est définie pour x strictement positif. Elle passe par (1, 0) et x = 0 est une asymptote verticale.',
    ['logarithme népérien', 'fonction logarithme', 'natural logarithm', 'logarithme naturel'],
    axes + trait(points, orange) + disque(point(1, 0)) + label([point(1, 0)[0] + 7, point(1, 0)[1] + 15], '1') + legende('y = ln x · x > 0'), [
      geste('courbe|curve', [79, 56, 275, 150], 'courbe du logarithme|logarithmic curve', points),
      geste('asymptote verticale|vertical asymptote', [68, 54, 34, 157], 'l’axe vertical est asymptote|approaches the vertical axis'),
    ]);
}

// ---- 18–19. Suites : accroissements constants et rapports constants ----
for (const [id, nom, description, valeurs, formule, expressions, operation] of [
  ['suite-arithmetique', 'Suite arithmétique', 'Exemple : 2, 5, 8, 11. On ajoute 3 à chaque terme. Les écarts entre valeurs sont constants.',
    [2, 5, 8, 11], 'uₙ = 2 + 3n', ['suite arithmétique', 'arithmetic sequence'], '+ 3'],
  ['suite-geometrique', 'Suite géométrique', 'Exemple : 1, 2, 4, 8. On multiplie chaque terme par 2. Le rapport de deux termes successifs est constant.',
    [1, 2, 4, 8], 'uₙ = 2ⁿ', ['suite géométrique', 'geometric sequence'], '× 2'],
]) {
  const points = valeurs.map((v, n) => [93 + n * 76, 198 - 11 * v]);
  const art = segment([60, 198], [360, 198]) + points.map((p, n) =>
    segment([p[0], 198], p, vert, 3) + disque(p, orange, 6) + label([p[0], p[1] - 13], valeurs[n]) +
    (n < 3 ? label([p[0] + 38, 177], operation, orange) : '')).join('') + legende(formule);
  mat(id, nom, description, expressions, art, [
    geste('terme|termes|terms', [75, 59, 275, 146], 'les termes successifs|successive terms', points),
    geste('raison|rapport|difference|ratio', [82, 155, 260, 43], 'même raison|common ratio|common difference'),
  ]);
}

// ---- 20. Vecteur ----
{
  const svg = CARTE('Vecteur') + `
    <line x1="70" y1="160" x2="300" y2="90" stroke="#2f6f4f" stroke-width="2"/>
    <polygon points="300,90 288,104 280,98 276,110 286,112 292,100 300,90" fill="#c0563a" stroke="#c0563a"/>
    <circle cx="70" cy="160" r="4" fill="#2f6f4f"/>
    <text x="80" y="178" font-family="sans-serif" font-size="15" font-weight="700" fill="#2f6f4f">A</text>
    <text x="284" y="84" font-family="sans-serif" font-size="15" font-weight="700" fill="#c0563a">B</text>
    <text x="170" y="120" font-family="sans-serif" font-size="15" font-weight="700" fill="#2f6f4f">→ AB</text>`;
  sujets.push({
    id: 'math-vecteur', nom: 'Vecteur',
    description: 'Le vecteur AB représente le déplacement de A vers B. Un vecteur non nul est défini par sa direction, son sens et sa norme.',
    expressions: ['vecteur AB', 'geometric vector', 'vecteur mathématique'],
    rappels: ['origine A', 'direction', 'norme'],
    svg, scenario: [
      { mots: 'origine|origine A|point A', zone: [55, 148, 30, 30], suite: 'le point d’origine A', trajet: [70, 160, 70, 172, 84, 160, 84, 172, 70, 172] },
      { mots: 'direction|sens|direction du vecteur', zone: [150, 100, 130, 30], suite: 'la direction du vecteur', trajet: [70, 160, 300, 90, 250, 110, 200, 140, 70, 160] },
      { mots: 'norme|longueur|norme du vecteur', zone: [145, 112, 99, 31], suite: 'la longueur de la flèche', trajet: [70, 160, 300, 90] },
    ],
  });
}

// ---- 21. Matrice ----
{
  const svg = CARTE('Matrice') + `
    <rect x="120" y="80" width="160" height="130" rx="6" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <line x1="200" y1="80" x2="200" y2="210" stroke="#2f6f4f" stroke-width="2"/>
    <line x1="120" y1="145" x2="280" y2="145" stroke="#2f6f4f" stroke-width="2"/>
    <text x="160" y="130" text-anchor="middle" font-family="sans-serif" font-size="22" font-weight="700" fill="#2f6f4f">2</text>
    <text x="240" y="130" text-anchor="middle" font-family="sans-serif" font-size="22" font-weight="700" fill="#2f6f4f">5</text>
    <text x="160" y="200" text-anchor="middle" font-family="sans-serif" font-size="22" font-weight="700" fill="#2f6f4f">1</text>
    <text x="240" y="200" text-anchor="middle" font-family="sans-serif" font-size="22" font-weight="700" fill="#2f6f4f">4</text>
    <text x="210" y="236" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">matrice 2×2</text>`;
  sujets.push({
    id: 'math-matrice', nom: 'Matrice',
    description: 'Tableau rectangulaire de nombres réels, rangés en lignes et colonnes. Exemple : une matrice 2×2.',
    expressions: ['matrice 2×2', 'matrice 2x2', 'matrix', 'matrice mathématique'],
    rappels: ['lignes et colonnes', 'matrice 2×2'],
    svg, scenario: [
      { mots: 'ligne|lignes|row', zone: [130, 84, 150, 60], suite: 'les lignes', trajet: [120, 80, 280, 80, 120, 145, 280, 145, 120, 80] },
      { mots: 'colonne|colonnes|column', zone: [266, 84, 20, 120], suite: 'les colonnes', trajet: [200, 80, 200, 210, 120, 80, 120, 210] },
      { mots: 'coefficient|élément|element|nombre', zone: [150, 110, 80, 30], suite: 'les coefficients', trajet: [160, 130, 240, 130, 160, 200, 240, 200, 160, 130] },
    ],
  });
}

// ---- 22. Dérivée ----
{
  const { point, axes, courbe } = graphe(0, 4, -1, 3.4);
  const f = x => 1.2 + (x - 2) ** 3 / 4;
  const tangente = [point(1, f(3) - 1.5), point(4, f(3) + .75)];
  const points = courbe(f, 0, 4);
  mat('derivee', 'Dérivée et tangente', 'En x = 3, la dérivée de f(x) = 1,2 + (x − 2)³/4 vaut 3/4. C’est la pente de la tangente au point marqué.',
    ['dérivée et tangente', 'fonction dérivée', 'pente de la tangente', 'slope of the tangent', 'derivative of a function'],
    axes + trait(points, orange) + trait(tangente) + disque(point(3, f(3)), vert, 5) + legende('f′(3) = 3/4'), [
      geste('courbe|fonction|function', [65, 55, 291, 154], 'le graphe de la fonction|the graph of the function', points),
      geste('tangente|pente|slope|tangent', [126, 96, 230, 94], 'au point de tangence|the tangent point', tangente),
    ]);
}

// ---- 23. Intégrale ----
{
  const { point, axes, courbe } = graphe(0, 4.2, -.25, 3.6);
  const f = x => .4 + .4 * x + .08 * x * x;
  const bornes = [1, 3.4];
  const aire = [point(bornes[0], 0), ...courbe(f, ...bornes), point(bornes[1], 0)];
  mat('integrale', 'Intégrale définie', 'L’intégrale de f entre a et b mesure une aire algébrique. Dans cet exemple f est positive : la zone colorée est l’aire sous la courbe.',
    ['intégrale définie', 'intégrale de Riemann', 'aire sous une courbe', 'definite integral'],
    forme(aire, '#ecceb5', 'none') + axes + trait(courbe(f, 0, 4.2), orange) +
    bornes.map((x, i) => segment(point(x, 0), point(x, f(x)), vert, 1.7, true) + label([point(x, 0)[0], 220], i ? 'b' : 'a')).join('') +
    label([363, 176], '∫ f(x) dx'), [
      geste('aire|surface|area', [131, 80, 169, 127], 'aire sous la courbe|the shaded area', aire),
      geste('bornes|limites|bounds', [124, 184, 185, 39], 'entre les deux bornes|between both bounds'),
    ]);
}

// ---- 24. Plan complexe ----
{
  const svg = CARTE('Plan complexe') + `
    <line x1="60" y1="140" x2="360" y2="140" stroke="#5a6b7a" stroke-width="2"/>
    <line x1="210" y1="50" x2="210" y2="230" stroke="#5a6b7a" stroke-width="2"/>
    <line x1="210" y1="140" x2="300" y2="90" stroke="#c0563a" stroke-width="3"/>
    <polygon points="300,90 288,104 280,98 276,110 286,112 292,100 300,90" fill="#c0563a" stroke="#c0563a"/>
    <text x="295" y="84" font-family="sans-serif" font-size="14" font-weight="700" fill="#c0563a">z</text>
    <text x="52" y="144" text-anchor="end" font-family="sans-serif" font-size="13" font-weight="600" fill="#3a5a46">Re</text>
    <text x="214" y="46" font-family="sans-serif" font-size="13" font-weight="600" fill="#3a5a46">Im</text>
    <text x="210" y="232" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">z = a + ib</text>`;
  sujets.push({
    id: 'math-plan-complexe', nom: 'Plan complexe',
    description: 'Représentation géométrique d’un nombre complexe z = a + ib. L’axe horizontal est l’axe réel, l’axe vertical est l’axe imaginaire.',
    expressions: ['plan complexe', 'nombre complexe', 'plan d’Argand', 'complex plane', 'plan complexe'],
    rappels: ['z = a + ib', 'axe réel Re', 'axe imaginaire Im'],
    svg, scenario: [
      { mots: 'réel|reel|Re|partie réelle', zone: [40, 128, 50, 24], suite: 'l’axe réel Re', trajet: [60, 140, 360, 140, 210, 140, 210, 150, 60, 140] },
      { mots: 'imaginaire|Im|partie imaginaire', zone: [206, 40, 30, 24], suite: 'l’axe imaginaire Im', trajet: [210, 50, 210, 230, 210, 140, 210, 150] },
      { mots: 'nombre complexe|z|a+ib', zone: [280, 78, 40, 24], suite: 'le nombre complexe z', trajet: [300, 90, 276, 110, 286, 112, 292, 100, 300, 90] },
    ],
  });
}

// ---- 25. Nombres premiers ----
{
  const svg = CARTE('Nombres premiers') + `
    <g font-family="sans-serif" font-size="20" font-weight="700" text-anchor="middle">
      ${[2,3,5,7,11,13,17,19,23,29,31,37,41,43,47].map((n,i)=>{
        const c=i%5, r=Math.floor(i/5); const x=110+c*50, y=80+r*60;
        return `<rect x="${x-22}" y="${y-20}" width="44" height="40" rx="7" fill="#eaf3ec" stroke="#9dbfa6" stroke-width="1.5"/><text x="${x}" y="${y+7}" fill="#2f6f4f">${n}</text>`;
      }).join('')}
    </g>
    <text x="210" y="238" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">divisibles uniquement par 1 et eux-mêmes</text>`;
  sujets.push({
    id: 'math-nombres-premiers', nom: 'Nombres premiers',
    description: 'Nombres entiers plus grands que 1, divisibles uniquement par 1 et par eux-mêmes : 2, 3, 5, 7, 11, 13…',
    expressions: ['nombres premiers', 'nombre premier', 'prime number', 'nombre premier', 'nombres premiers'],
    rappels: ['divisible par 1 et lui-même', '2, 3, 5, 7…'],
    svg, scenario: [
      { mots: 'nombre premier|premier|2|3|5|7', zone: [80, 58, 320, 150], suite: 'les nombres premiers', trajet: [110, 80, 160, 80, 210, 80, 260, 80, 310, 80, 110, 140, 160, 140, 210, 140, 260, 140, 310, 140] },
    ],
  });
}

// ---- 26. Arithmétique modulaire ----
{
  const point = n => pt(118 + 66 * Math.sin(n * Math.PI * 2 / 7), 139 - 66 * Math.cos(n * Math.PI * 2 / 7));
  const positions = Array.from({ length: 7 }, (_, i) => point(i));
  const trajet = [5, 6, 0, 1, 2].map(point);
  const svg = CARTE('Arithmétique modulaire') + `
    <circle cx="118" cy="139" r="66" fill="none" stroke="#91ae98" stroke-width="2"/>
    ${positions.map(([x, y], n) => `<circle cx="${x}" cy="${y}" r="12" fill="${n === 5 || n === 2 ? '#f0caaf' : '#d5e4d9'}"/>${texte(x, y + 5, 14, n, 'middle', '700')}`).join('')}
    ${texte(228, 101, 16, 'Modulo 7')}
    ${texte(228, 137, 18, '5 + 4 = 9')}
    ${texte(228, 171, 18, '9 = 7 + 2')}
    ${texte(228, 201, 14, 'Reste : 2')}`;
  sujets.push({
    id: 'math-arithmetique-modulaire', nom: 'Arithmétique modulaire',
    description: 'Modulo 7, deux entiers de même reste sont congrus. De 5, quatre pas donnent 6, 0, 1 puis 2 ; 9 est congru à 2 modulo 7.',
    expressions: ['arithmétique modulaire', 'congruence modulo', 'modular arithmetic'],
    rappels: [], svg, scenario: [
      { mots: 'cadran|cycle|clock', zone: [40, 59, 158, 160], suite: 'sur le cadran|reste modulo sept', trajet: trajet.flat() },
      { mots: 'reste|remainder', zone: [221, 151, 159, 61], suite: 'le reste est deux|the remainder is two', trajet: null },
    ],
  });
}

// ---- 27. Triangle de Pascal ----
{
  const rangs = [[1]];
  for (let n = 1; n <= 4; n++) rangs.push(Array.from({ length: n + 1 }, (_, i) => (rangs[n - 1][i - 1] || 0) + (rangs[n - 1][i] || 0)));
  const svg = CARTE('Triangle de Pascal') + `
    <path d="M173 167 L200 202 L227 167" fill="none" stroke="#c0563a" stroke-width="2"/>
    ${rangs.map((rang, n) => rang.map((v, i) => {
      const x = 200 + (i - n / 2) * 54, y = 62 + n * 35;
      const accent = (n === 3 && [1, 2].includes(i)) || (n === 4 && i === 2);
      return `<circle cx="${x}" cy="${y}" r="14" fill="${accent ? '#f0caaf' : '#d5e4d9'}"/>${texte(x, y + 5, 14, v, 'middle', '700')}`;
    }).join('')).join('')}
    ${texte(210, 227, 14, '3 + 3 = 6', 'middle', '700')}`;
  sujets.push({
    id: 'math-triangle-pascal', nom: 'Triangle de Pascal',
    description: 'Les bords valent 1. Chaque nombre intérieur est la somme des deux entrées au-dessus. Par exemple, la rangée 1, 4, 6, 4, 1 se déduit de la précédente.',
    expressions: ['triangle de Pascal', 'Pascal triangle', 'triangle binomial'], rappels: [], svg, scenario: [
      { mots: 'bords|bord|edge', zone: [78, 51, 244, 169], suite: 'bords du triangle|triangular edges', trajet: [92, 202, 200, 62, 308, 202] },
      { mots: 'somme|addition|sum', zone: [146, 145, 106, 75], suite: 'addition des deux voisins|sum of two parents', trajet: [173, 167, 200, 202, 227, 167] },
    ],
  });
}

// ---- 28. Probabilités ----
{
  const art = Array.from({ length: 6 }, (_, i) => {
    const x = 63 + i * 57, pair = i % 2 === 1;
    return `<rect x="${x - 20}" y="99" width="40" height="49" rx="8" fill="${pair ? '#ecceb5' : pale}"/>` + label([x, 129], i + 1, pair ? orange : vert);
  }).join('');
  mat('probabilites', 'Probabilité d’un événement', 'Sur un dé équilibré, les six issues sont équiprobables. Trois issues sont paires (2, 4, 6), donc leur probabilité totale vaut 3/6 = 1/2.',
    ['probabilité d’un événement', 'dé équilibré', 'issues équiprobables', 'probability of an event'],
    art + label([210, 80], 'Résultats possibles d’un dé équilibré') + label([210, 184], '3 issues paires sur 6') + legende('P(nombre pair) = 1/2'), [
      geste('issues|résultats|outcomes', [40, 91, 337, 66], 'les six issues|six outcomes'),
      geste('pair|paires|even', [87, 93, 287, 63], 'deux quatre et six|two four and six', [[120, 125], [234, 125], [348, 125]]),
    ]);
}

// ---- 29. Médiane ----
{
  const svg = CARTE('Médiane') + `
    <polygon points="120,196 300,196 200,64" fill="none" stroke="#2f6f4f" stroke-width="3"/>
    <line x1="200" y1="64" x2="210" y2="196" stroke="#c0563a" stroke-width="3" stroke-dasharray="7 5"/>
    <circle cx="210" cy="196" r="4" fill="#c0563a"/>
    <text x="222" y="128" font-family="sans-serif" font-size="13" font-weight="700" fill="#c0563a">médiane</text>
    <text x="220" y="212" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">milieu M</text>
    <text x="196" y="56" text-anchor="end" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">sommet C</text>`;
  sujets.push({
    id: 'math-mediane', nom: 'Médiane',
    description: 'La médiane d’un triangle est le segment qui joint un sommet au milieu du côté opposé. Les trois médianes se coupent au centre de gravité.',
    expressions: ['médiane d’un triangle', 'triangle median', 'médianes d’un triangle', 'médiane issue d’un sommet'],
    rappels: ['sommet → milieu du côté', 'médiane issue d’un sommet'],
    svg, scenario: [
      { mots: 'médiane|median|segment', zone: [200, 70, 30, 120], suite: 'la médiane', trajet: [200, 64, 210, 196, 200, 64] },
      { mots: 'sommet|milieu|centre de gravité', zone: [150, 110, 150, 90], suite: 'le sommet et le milieu du côté', trajet: [200, 64, 210, 196, 120, 196, 300, 196, 200, 64] },
    ],
  });
}

// ---- 30. Nombres réels ----
{
  const at = n => [pt(74 + (n + 2) * 54, 141)[0], 141];
  const ticks = [-2, -1, 0, 1, 2, 3].map(n => {
    const [x] = at(n);
    return segment([x, 135], [x, 147], vert) + label([x, 168], n);
  }).join('');
  const a = at(-1.5), b = at(Math.sqrt(2));
  mat('nombres-reels', 'Droite des nombres réels', 'La droite représente les réels. −1,5 est rationnel et √2 est irrationnel ; les deux ont une place entre deux entiers.',
    ['droite des nombres réels', 'droite numérique', 'nombres réels', 'real number line'],
    segment([46, 141], [370, 141], vert, 2.5) + forme([[370, 141], [359, 135], [359, 147]], vert, vert, 1) + ticks +
    disque(a) + disque(b) + label([a[0], 120], '−1,5', orange) + label([b[0], 120], '√2', orange) + legende('ℝ : rationnels et irrationnels'), [
      geste('rationnel|moins un virgule cinq|rational', [74, 104, 53, 49], 'moins un et demi|minus one and a half'),
      geste('irrationnel|racine de deux|irrational', [234, 104, 53, 49], 'racine carrée de deux|square root of two'),
    ]);
}

// ---- 31. Symétrie centrale ----
{
  const svg = CARTE('Symétrie centrale') + `
    <line x1="210" y1="130" x2="250" y2="90" stroke="#9dbfa6" stroke-width="2" stroke-dasharray="5 5"/>
    <line x1="210" y1="130" x2="170" y2="170" stroke="#9dbfa6" stroke-width="2" stroke-dasharray="5 5"/>
    <line x1="210" y1="130" x2="290" y2="100" stroke="#9dbfa6" stroke-width="2" stroke-dasharray="5 5"/>
    <line x1="210" y1="130" x2="130" y2="160" stroke="#9dbfa6" stroke-width="2" stroke-dasharray="5 5"/>
    <polygon points="250,90 290,100 270,130" fill="#c0563a" fill-opacity="0.7" stroke="#c0563a" stroke-width="2"/>
    <polygon points="170,170 130,160 150,130" fill="#2f6f4f" fill-opacity="0.7" stroke="#2f6f4f" stroke-width="2"/>
    <circle cx="210" cy="130" r="5" fill="#3a5a46"/>
    <text x="218" y="136" font-family="sans-serif" font-size="13" font-weight="700" fill="#3a5a46">O</text>
    <text x="300" y="84" font-family="sans-serif" font-size="12" font-weight="600" fill="#c0563a">figure</text>
    <text x="118" y="180" font-family="sans-serif" font-size="12" font-weight="600" fill="#2f6f4f">image</text>`;
  sujets.push({
    id: 'math-symetrie-centrale', nom: 'Symétrie centrale',
    description: 'Transformation qui associe à chaque point son image par rapport à un point fixe O, le centre : O est le milieu de chaque segment reliant un point à son image.',
    expressions: ['symétrie centrale', 'symétrie centrale 180', 'central symmetry', 'symétrie par un point', 'point centre symétrie'],
    rappels: ['centre O', 'O est le milieu', 'tour de 180°'],
    svg, scenario: [
      { mots: 'symétrie centrale|central symmetry|symétrie par un point', zone: [140, 80, 160, 110], suite: 'la symétrie centrale', trajet: [250, 90, 170, 170, 130, 160, 290, 100, 250, 90] },
      { mots: 'centre|point o|milieu', zone: [195, 118, 30, 28], suite: 'le centre de symétrie O', trajet: [210, 130, 250, 90, 170, 170, 210, 130] },
    ],
  });
}

// ---- 32. Rotation ----
{
  const o = [184, 151], a = [184, 77], b = [258, 151];
  const arc = Array.from({ length: 13 }, (_, i) => pt(o[0] + 74 * Math.sin(i * Math.PI / 24), o[1] - 74 * Math.cos(i * Math.PI / 24)));
  mat('rotation', 'Rotation autour d’un point', 'A′ est l’image de A par une rotation de 90° dans le sens horaire autour de O. La distance au centre reste égale à OA.',
    ['rotation autour d’un point', 'centre de rotation', 'rotation géométrique', 'rotation about a point'],
    trait([a, o, b]) + trait(arc, orange) + forme([[258, 150], [251, 137], [265, 137]], orange, orange, 1) +
    disque(o, vert) + disque(a) + disque(b) + label([173, 172], 'O') + label([183, 66], 'A') + label([277, 156], 'A′') + legende('90° dans le sens horaire'), [
      geste('centre|center', [153, 132, 60, 49], 'centre de rotation|centre of rotation'),
      geste('angle|quart de tour|angle of rotation', [176, 68, 102, 94], 'un angle de quatre vingt dix degrés|ninety degrees', arc),
    ]);
}

// ---- 33. Homothétie ----
{
  const h = [76, 147], original = [[141, 121], [182, 128], [162, 171]];
  const image = original.map(([x, y]) => [2 * x - h[0], 2 * y - h[1]]);
  mat('homothetie', 'Homothétie', 'Pour le rapport 2, H, A et A′ sont alignés dans cet ordre et HA′ = 2 × HA. Chaque longueur de la figure est doublée.',
    ['homothétie', 'dilatation de rapport deux', 'geometric dilation'],
    image.map(p => segment(h, p, gris, 1.4, true)).join('') + forme(original, '#ecceb5', orange) + forme(image, pale) +
    disque(h, vert) + label([72, 169], 'H') + label([158, 108], 'figure') + label([258, 85], 'image') + legende('Rapport k = 2'), [
      geste('centre|center', [54, 131, 42, 43], 'centre H|centre of dilation'),
      geste('image|agrandissement|rapport|scale', [199, 87, 104, 115], 'distance deux fois plus grande|double the distance', [h, original[0], image[0]]),
    ]);
}

// ---- 34. Translation ----
{
  const svg = CARTE('Translation') + `
    <polygon points="90,110 140,110 140,170 90,170" fill="#c0563a" fill-opacity="0.6" stroke="#c0563a" stroke-width="2.5"/>
    <polygon points="220,90 270,90 270,150 220,150" fill="#2f6f4f" fill-opacity="0.6" stroke="#2f6f4f" stroke-width="2.5"/>
    <line x1="115" y1="140" x2="245" y2="120" stroke="#9dbfa6" stroke-width="2" stroke-dasharray="6 5"/>
    <polygon points="245,120 232,117 234,126" fill="#5a6b7a"/>
    <text x="115" y="200" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#c0563a">figure</text>
    <text x="245" y="200" text-anchor="middle" font-family="sans-serif" font-size="13" font-weight="600" fill="#2f6f4f">image</text>`;
  sujets.push({
    id: 'math-translation', nom: 'Translation',
    description: 'Transformation qui déplace une figure dans le plan, sans la déformer, selon un vecteur de translation.',
    expressions: ['translation de vecteur', 'translation géométrique', 'geometric translation'],
    rappels: ['déplacement sans déformation', 'vecteur de translation'],
    svg, scenario: [
      { mots: 'translation|translation|vecteur', zone: [140, 100, 90, 30], suite: 'le vecteur de translation', trajet: [115, 140, 245, 120] },
      { mots: 'figure|image|déplacement|deplacement', zone: [160, 80, 110, 60], suite: 'la figure et son image', trajet: [90, 110, 140, 110, 140, 170, 90, 170, 90, 110] },
    ],
  });
}

// ---- 35. Cube ----
{
  const a = [128, 104], b = [229, 104], c = [229, 205], d = [128, 205];
  const [e, f, g] = [a, b, c].map(([x, y]) => [x + 47, y - 43]);
  mat('cube', 'Cube', 'Le cube a six faces carrées, huit sommets et douze arêtes. Si une arête mesure c, son volume vaut c³.',
    ['volume du cube', 'cube de côté', 'cube mathématique', 'volume of a cube'],
    forme([a, b, f, e], '#c5e4d6') + forme([b, c, g, f], '#9ecfba') + forme([a, b, c, d], pale) +
    label([180, 221], 'c') + label([332, 155], 'V = c³'), [
      geste('face|faces', [124, 101, 110, 109], 'une face carrée|square face', [a, b, c, d, a]),
      geste('arête|arêtes|edge', [120, 196, 119, 34], 'longueur d’une arête|length of an edge', [d, c]),
    ]);
}

// ---- 36. Pyramide ----
{
  const s = [204, 56], a = [98, 186], b = [252, 186], c = [304, 149], d = [150, 149];
  mat('pyramide', 'Pyramide à base carrée', 'La base, en perspective, est un carré. Quatre faces triangulaires relient ses côtés au sommet S.',
    ['pyramide à base carrée', 'pyramide géométrique', 'square pyramid'],
    forme([a, b, c, d], pale) + forme([s, a, b], '#d2e6dc') + forme([s, b, c], '#9ecfba') +
    segment(s, d, gris, 1.5, true) + label([204, 49], 'S') + legende('Base carrée · quatre faces latérales'), [
      geste('base|base carrée|square base', [92, 142, 217, 56], 'les côtés de la base|edges of the base', [a, b, c, d, a]),
      geste('sommet|face|apex', [190, 47, 32, 35], 'les faces se rejoignent|faces meet at the apex'),
    ]);
}

// ---- 37. Cylindre ----
{
  const svg = CARTE('Cylindre') + `
    <g fill="none" stroke="#2f6f4f" stroke-width="3" stroke-linejoin="round">
      <ellipse cx="210" cy="66" rx="70" ry="22"/>
      <line x1="140" y1="66" x2="140" y2="190"/>
      <line x1="280" y1="66" x2="280" y2="190"/>
      <ellipse cx="210" cy="190" rx="70" ry="22"/>
    </g>
    <text x="210" y="236" text-anchor="middle" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">bases circulaires · hauteur h</text>`;
  sujets.push({
    id: 'math-cylindre', nom: 'Cylindre',
    description: 'Solide ayant deux bases circulaires parallèles et une surface latérale rectiligne. Volume = πr²h.',
    expressions: ['cylindre de rayon', 'volume of a cylinder', 'cylindre mathématique'],
    rappels: ['bases circulaires', 'hauteur h', 'volume = πr²h'],
    svg, scenario: [
      { mots: 'base|base circulaire|rayon', zone: [150, 44, 120, 44], suite: 'les bases circulaires', trajet: [140, 66, 280, 66, 140, 190, 280, 190, 140, 66] },
      { mots: 'hauteur|hauteur h|h|volume', zone: [180, 214, 110, 20], suite: 'la hauteur h et le volume', trajet: [180, 222, 240, 222, 240, 232, 180, 232, 180, 222] },
    ],
  });
}

// ---- 38. Cône ----
{
  const svg = CARTE('Cône') + `
    <g fill="none" stroke="#2f6f4f" stroke-width="3" stroke-linejoin="round">
      <polygon points="210,48 140,188 280,188"/>
      <ellipse cx="210" cy="188" rx="70" ry="20"/>
    </g>
    <text x="210" y="232" text-anchor="middle" font-family="sans-serif" font-size="12" font-weight="600" fill="#3a5a46">base circulaire · sommet S</text>`;
  sujets.push({
    id: 'math-cone', nom: 'Cône',
    description: 'Solide ayant une base circulaire et une surface latérale aboutissant à un sommet S. Volume = πr²h / 3.',
    expressions: ['cône de rayon', 'volume of a cone', 'cône mathématique'],
    rappels: ['base circulaire', 'sommet S', 'volume = πr²h/3'],
    svg, scenario: [
      { mots: 'sommet|sommet S|base|rayon', zone: [150, 40, 120, 50], suite: 'le sommet S et la base', trajet: [210, 48, 140, 188, 280, 188, 210, 48, 210, 188] },
      { mots: 'base circulaire|volume', zone: [150, 174, 120, 30], suite: 'la base circulaire', trajet: [140, 188, 280, 188, 250, 208, 170, 208, 140, 188] },
    ],
  });
}

// ---- 39. Équation ----
{
  const y = [87, 136, 188];
  const etapes = ['2x + 8 = 20', '2x = 12', 'x = 6'];
  mat('equation', 'Équation du premier degré', 'Dans 2x + 8 = 20, soustraire 8 aux deux membres donne 2x = 12 ; diviser les deux membres par 2 donne x = 6.',
    ['équation du premier degré', 'résoudre une équation', 'équation linéaire', 'linear equation'],
    etapes.map((t, i) => `<rect x="56" y="${y[i] - 26}" width="150" height="38" rx="8" fill="${i === 2 ? '#c5e4d6' : pale}"/>` +
      texte(132, y[i], 20, t, 'middle', '700', vert)).join('') + texte(221, 110, 13, '− 8 des deux côtés', 'start', '600', orange) +
    texte(221, 159, 13, '÷ 2 des deux côtés', 'start', '600', orange) + legende('L’égalité reste vraie à chaque étape'), [
      geste('soustraire|soustraction|subtract', [50, 60, 317, 92], 'enlève huit aux deux membres|subtract eight from both sides', [[131, 87], [131, 136]]),
      geste('diviser|solution|divide', [50, 111, 317, 93], 'la solution est six|the solution is six', [[131, 136], [131, 188]]),
    ]);
}

// ---- 40. Nombres entiers / opérations ----
{
  const svg = CARTE('Nombres entiers') + `
    <g font-family="sans-serif" font-size="18" font-weight="700" text-anchor="middle">
      <text x="100" y="120" fill="#2f6f4f">7</text>
      <text x="160" y="120" fill="#c0563a" font-size="26">×</text>
      <text x="220" y="120" fill="#2f6f4f">3</text>
      <line x1="70" y1="140" x2="270" y2="140" stroke="#2f6f4f" stroke-width="2"/>
      <text x="100" y="180" fill="#2f6f4f">21</text>
      <text x="120" y="215" font-size="13" font-weight="600" fill="#3a5a46">produit de 7 et 3</text>
    </g>`;
  sujets.push({
    id: 'math-nombres-entiers', nom: 'Nombres entiers',
    description: 'Les entiers relatifs comprennent les entiers négatifs, zéro et les entiers positifs. Le produit de deux entiers est un entier : par exemple 7 × 3 = 21.',
    expressions: ['nombres entiers', 'entiers relatifs', 'integers', 'nombres entiers'],
    rappels: ['addition, soustraction', 'multiplication', 'ℤ'],
    svg, scenario: [
      { mots: 'opération|opération|addition|multiplication|×', zone: [140, 96, 110, 40], suite: 'les opérations', trajet: [100, 120, 160, 120, 220, 120, 200, 130, 140, 110] },
      { mots: 'produit|résultat|21|multiplication', zone: [110, 168, 90, 26], suite: 'le produit 21', trajet: [100, 175, 140, 175, 140, 200, 100, 200, 100, 175] },
    ],
  });
}

for (const fiche of sujets) fiche.svg += '</g></svg>';
await ecrireFiches(sortie, sujets, 40);
