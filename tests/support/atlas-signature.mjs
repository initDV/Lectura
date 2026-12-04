// Signature indépendante du texte, de la palette, des guillemets, de l’ordre
// des attributs et de l’ordre des formes. Le corps est isolé du cadre commun.
import { createHash } from 'node:crypto';
const sha256 = s => createHash('sha256').update(s).digest('hex');
const geometrie = new Set('x y x1 y1 x2 y2 cx cy r rx ry width height d points transform'.split(' '));
export function signature(svg) {
  const start = svg.indexOf('<g id="diagramme">');
  const art = start < 0 ? svg : svg.slice(start, svg.lastIndexOf('</g>'));
  const formes = [];
  for (const [, type, attributs] of art.matchAll(/<(g|circle|ellipse|rect|line|path|polyline|polygon)\b([^>]*)>/gu)) {
    const props = [];
    for (const [, k, , v] of attributs.matchAll(/([a-z0-9-]+)\s*=\s*(['"])(.*?)\2/gu)) {
      if (geometrie.has(k)) props.push(`${k}=${v.trim().replace(/[,\s]+/gu, ' ')}`);
    }
    if (props.length) formes.push(`${type} ${props.sort().join(';')}`);
  }
  return { formes: formes.length, cle: sha256(formes.sort().join('\n')) };
}
