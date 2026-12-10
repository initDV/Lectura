// Primitives à coordonnées explicites : aucune figure n’est déduite d’un titre.
export { composer, joindre as j, mot as q, cellule as c, accolade, repere } from '../serie-02/composer.mjs';
export { p, r, d, e, ln, a, t, m, k, n, pts, dossier, fichier, signe, croix, I, S, M, O, B, P, R, Z, F, L } from '../dessin.mjs';
import { p, r, d, a, n, pts, m, Z, M, L, B } from '../dessin.mjs';

export const pl = (points, col = M, w = 2, fond = Z) =>
  p(points.map(([x,y],i)=>`${i?'L':'M'}${n(x)} ${n(y)}`).join('')+'Z', col, w, fond);
export const tiret = (x,y,X,Y,col=L) => {
  const len = Math.hypot(X-x,Y-y);
  const xy = i => `${n(x+(X-x)*i/len)} ${n(y+(Y-y)*i/len)}`;
  return p(Array.from({length:Math.ceil(len/9)},(_,i)=>`M${xy(9*i)}L${xy(Math.min(9*i+4,len))}`).join(''), col, 1.25);
};
export const rond = (x,y,label,col=B,ray=14) => d(x,y,ray,Z,col) + m(x,y+4.5,label,col,13);
export const grille = (x,y,nx,ny,dx,dy=dx) => p([
  ...Array.from({length:nx+1},(_,i)=>`M${x+i*dx} ${y}v${ny*dy}`),
  ...Array.from({length:ny+1},(_,i)=>`M${x} ${y+i*dy}h${nx*dx}`),
].join(''),L,1);
export const bande = (x,X,y,col=M) => p(`M${x} ${y-5}v10m0-5H${X}m0-5v10`,col,1.8);
export const barre = (x,y,w,h,col=M) => r(x,y-h,w,h,Z,col,1);
export const axes = (x,y,X,Y,col=L) => a(x,y,X,y,col)+a(x,y,x,Y,col);
// Chaque couple représente une transition numérique [abscisse, niveau].
export function signal(x,y,dx,dy,etats,col=M,w=2) {
  const chemin=etats.flatMap(([i,v],k)=>k?[[x+i*dx,y-etats[k-1][1]*dy],[x+i*dx,y-v*dy]]:[[x+i*dx,y-v*dy]]);
  return pts(chemin,col,w);
}
// Une région échantillonnée est fermée sur son axe horizontal, avec sa propre
// échelle. Les variations de la courbe sont liées à la fonction fournie.
export function aire(P,f,de,jusque,col=M,fill=Z,pas=24) {
  const bord=Array.from({length:pas+1},(_,i)=>{const x=de+(jusque-de)*i/pas;return P(x,f(x));});
  return pl([P(de,0),...bord,P(jusque,0)],col,1.25,fill);
}
