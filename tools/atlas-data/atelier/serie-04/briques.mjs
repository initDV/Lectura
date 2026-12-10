// Primitives partagées par les auteurs. Les coordonnées représentent la figure,
// pas une variation mécanique de la mise en page liée à l'identifiant.
import {atelier, a, d, g, k, m, n, p, pts, r, t, B, I, L, M, O, R, S, Z} from '../dessin.mjs';
export {a,d,k,m,n,p,pts,r,t,B,I,L,M,O,R,S,Z};
export const q=(x,y,s,c=S,z=12)=>m(x,y,s,c,z);
export const ligne=(x,y,X,Y,c=L,w=1.6)=>p(`M${x} ${y}L${X} ${Y}`,c,w);
export const caseTexte=(x,y,w,h,s,c=L,remplissage=Z)=>r(x,y,w,h,remplissage,c,6)+m(x+w/2,y+h/2+5,s,c===L?I:c,Math.min(14,n((w-9)/(.67*s.length))));
export const lier=(x,y,x2,y2,c=L)=>ligne(x,y,x2,y2,c,1.4);
export const grille=(x,y,cols,lignes,w,h,eclairer=()=>null)=>Array.from({length:cols*lignes},(_,i)=>{
  const col=i%cols,row=Math.floor(i/cols), c=eclairer(col,row);
  return r(x+col*w,y+row*h,w,h,c??Z,c?I:L,0,.85);
}).join('');
export const etapes=(...v)=>v.join('');
export const fiche=(famille,groupe,couleur=M,domaine='Tech')=>{
  const f=atelier(famille,domaine,groupe,couleur);
  return (id,rubrique,nom,termes,texte,pied,zone,art,trajet=null)=>
    f(id,rubrique,nom,termes,texte,art,pied,[g(termes,zone,trajet)]);
};
// Repère cartésien et courbes : mappage explicite d'une fenêtre mathématique.
export const repere=(xmin,xmax,ymin,ymax,x0=50,x1=328,y0=66,y1=192)=>{
  const X=x=>n(x0+(x-xmin)/(xmax-xmin)*(x1-x0)),Y=y=>n(y1-(y-ymin)/(ymax-ymin)*(y1-y0));
  const ax=X(Math.max(xmin,Math.min(xmax,0))), ay=Y(Math.max(ymin,Math.min(ymax,0)));
  const base=a(x0,ay,x1+11,ay,S)+a(ax,y1,ax,y0-4,S)+q(x1+19,ay+4,'x')+q(ax+11,y0+3,'y');
  const segment=(x,y,x2,y2,c=L,w=1.6)=>ligne(X(x),Y(y),X(x2),Y(y2),c,w);
  const point=(x,y,c=M,rr=3.6)=>d(X(x),Y(y),rr,c);
  const texte=(x,y,s,c=S,z=12)=>q(X(x),Y(y),s,c,z);
  const polyligne=(xy,c=M,w=2,fill='none')=>pts(xy.map(([x,y])=>[X(x),Y(y)]),c,w,fill);
  const courbe=(f,u=xmin,v=xmax,c=M,w=2,compte=48)=>polyligne(Array.from({length:compte+1},(_,i)=>{
    const x=u+(v-u)*i/compte;return [x,f(x)];
  }),c,w);
  return {X,Y,base,segment,point,texte,polyligne,courbe};
};
