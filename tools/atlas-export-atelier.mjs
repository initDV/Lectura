// Galerie autonome sans JS ni police distante, et un SVG par sujet.
// Usage : node tools/atlas-export-atelier.mjs <nouveau dossier>
import { copyFile, mkdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { lotsAtelier } from './atlas-data/atelier/index.mjs';
import { xml } from './atlas-data/ecriture.mjs';

const [out, extra] = process.argv.slice(2);
if (!out || extra) throw Error('Usage : node tools/atlas-export-atelier.mjs <nouveau dossier>');
const fiches = Object.entries(lotsAtelier).flatMap(([lot, cartes]) => cartes.map(f => ({ ...f, lot })));
const classer = (liste, cle) => {
  const m = new Map();
  for (const f of liste) {
    const k = cle(f);
    if (!m.has(k)) m.set(k, []);
    m.get(k).push(f);
  }
  return [...m];
};
const groupes = classer(fiches, f => f.classement[1]);
const parPage = 96;
await mkdir(out); // Ne remplace jamais une galerie existante.
const dessins = join(out, 'SVG');
await mkdir(dessins);
for (let i = 0; i < fiches.length; i += 32) {
  await Promise.all(fiches.slice(i, i+32).map(({ id, svg }) => writeFile(join(dessins, `${id}.svg`), svg+'\n')));
}

const format = n => n.toLocaleString('fr-FR');
const lig = f => [f.id, f.lot, ...f.classement, f.nom, f.expressions.join(' | '), f.description, `SVG/${f.id}.svg`, f.page+'#'+f.id, f.source?.ref, f.source?.path, f.source?.url, f.source?.documentation, f.source?.traduction, typeof f.source?.citation==='string' ? f.source.citation : ''];
const colonnes = ['Identifiant','Lot','Domaine','Sous-domaine','Rubrique','Titre','Déclencheurs','Explication','Dessin','Galerie','Référence','Section','URL','Documentation','Traduction','Crédit de l’extrait'];
const tsv = s => String(s??'').replace(/[\t\r\n]+/gu,' ');
const css = `*{box-sizing:border-box}html{background:#0d151f;color:#eaf5fb;color-scheme:dark;font:16px/1.55 system-ui,sans-serif}body{max-width:1260px;padding:0 22px 52px;margin:auto}
a{color:#a8dcff}header{padding:34px 0 22px;border-bottom:1px solid #39566b}.kicker,.rub{color:#99ddc9;text-transform:uppercase;letter-spacing:.12em;font-size:.72rem}
h1{font-size:clamp(2.2rem,8vw,4.8rem);letter-spacing:-.05em;line-height:1.03;margin:.16em 0 .3em;overflow-wrap:anywhere}header p{max-width:67ch}
nav,.outils{display:flex;gap:.55rem;flex-wrap:wrap;margin:16px 0 0}.bouton,nav a{display:inline-block;border:1px solid #49667b;border-radius:8px;padding:.38rem .75rem;text-decoration:none}
.bouton:hover, .bouton:focus-visible, nav a:hover, nav a:focus-visible{background:#273d4a}section{margin-top:2.2rem}h2{font-size:1.42rem;line-height:1.3}h2 span,strong.nombre{color:#a0d8c4;font-size:.9em}
.planches{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,308px),1fr));gap:1.15rem}article,.famille{border:1px solid #2b485b;border-radius:12px;background:#102034;overflow:hidden;scroll-margin-top:1em}article:target{outline:3px solid #75e2c8}
img{display:block;width:100%;height:auto;background:#122338;aspect-ratio:420/248}h3{font-size:1.13rem;line-height:1.25;margin:.55em 0;overflow-wrap:anywhere}.rub{margin:0}.rub span,small{color:#afbecb}.info{padding:1rem}.info p{overflow-wrap:anywhere}
.phrase{border-left:2px solid #70adad;padding-left:.7rem;color:#c9eae6;font-size:.92rem}small{overflow-wrap:anywhere}.regroupement{margin-top:1rem}.regroupement p{margin:.45rem 0}.famille nav{margin-top:.5rem}
:root{scrollbar-gutter:stable}@media(max-width:400px){body{padding-inline:12px}.info{padding:.8rem}}`;
await writeFile(join(out, 'galerie.css'), css+'\n');
const document = (titre, contenu) => `<!doctype html>\n<html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${xml(titre)}</title><link rel="stylesheet" href="galerie.css"></head><body>${contenu}</body></html>\n`;
const image = ({ id, nom }) => `<img src="SVG/${id}.svg" width="420" height="248" loading="lazy" decoding="async" alt="${xml(nom)}">`;
const references = (source) => {
  if (!source) return '';
  const { ref, url, path, documentation, traduction, citation } = source;
  const lien = (texte, u) => /^https:\/\/[^\s]+$/u.test(u??'') ? `<a href="${xml(u)}" rel="noreferrer">${xml(texte)}</a>` : xml(texte);
  return `<p><small>${lien(ref,url)} · ${xml(path??'')}${documentation?` · ${lien(typeof citation==='string' ? citation : 'Documentation',documentation)}`:typeof citation==='string'?` · ${xml(citation)}`:''}${traduction?` · ${lien('Source en français',traduction)}`:''}</small></p>`;
};
const carte = (f) => `<article id="${f.id}">${image(f)}
<div class="info"><p class="rub">${xml(f.classement[2])} <span>· Série ${f.lot.slice(-7,-5)}</span></p>
<h3>${xml(f.nom)}</h3><p>${xml(f.description)}</p><p class="phrase"><strong>Phrase d’essai</strong><br>À observer : ${xml(f.expressions[0])}.</p>
${references(f.source)}<small><a href="SVG/${f.id}.svg">Ouvrir le SVG</a> · ${f.id}</small></div></article>`;
const fichesFamille = [];
for (const [i,[fam, liste]] of groupes.entries()) {
  const pages = [];
  const sorted = liste.slice().sort((a,b)=>a.classement[2].localeCompare(b.classement[2],'fr')||a.nom.localeCompare(b.nom,'fr'));
  for (let offset=0;offset<sorted.length;offset+=parPage) {
    const page = `famille-${i+1}-${1+offset/parPage}.html`;
    const tranche = sorted.slice(offset,offset+parPage);
    for(const f of tranche) f.page=page;
    pages.push({page,tranche});
  }
  for (const [j,{page,tranche}] of pages.entries()) {
    const nav = `<nav aria-label="Pagination"><a href="planches.html#famille-${i+1}">Toutes les familles</a>${pages[j-1]?`<a href="${pages[j-1].page}">← Page précédente</a>`:''}${pages[j+1]?`<a href="${pages[j+1].page}">Page suivante →</a>`:''}</nav>`;
    const sections = classer(tranche,f=>f.classement[2]).map(([titre, cartes])=>`<section><h2>${xml(titre)} <span>${format(cartes.length)}</span></h2><div class="planches">${cartes.map(carte).join('\n')}</div></section>`).join('\n');
    await writeFile(join(out,page),document(`${fam} · page ${j+1}`,`<header><p class="kicker">LECTURA · ATLAS ATELIER</p><h1>${xml(fam)}</h1>
<p>Page ${j+1} sur ${pages.length} · ${format(liste.length)} planches dans cette famille.</p>${nav}</header><main>${sections}</main><footer>${nav}</footer>`));
  }
  const ex=liste.findLast(f=>f.source)||liste[0];
  fichesFamille.push(`<section class="famille" id="famille-${i+1}"><a href="${ex.page}#${ex.id}">${image(ex)}</a><div class="info"><h2>${xml(fam)} <strong class="nombre">${format(liste.length)}</strong></h2>
<p>Exemple : <a href="${ex.page}#${ex.id}">${xml(ex.nom)}</a></p><nav aria-label="Pages : ${xml(fam)}">${pages.map(({page},j)=>`<a href="${page}" aria-label="Page ${j+1}">${j+1}</a>`).join('')}</nav></div></section>`);
}
await writeFile(join(out,'planches.html'),document(`Atlas Atelier · ${format(fiches.length)} planches`,`<header><p class="kicker">LECTURA · CATALOGUE EN BROUILLON</p><h1>Atlas Atelier</h1>
<p><strong>${format(fiches.length)} planches Atelier</strong>, en ${groupes.length} familles. La galerie contient les ajouts, pas les ${format(10000)} planches historiques du Grand Atlas.</p>
<p>Sur chaque fiche : un dessin autonome, son explication et une phrase pour déclencher la planche dans Lectura. Ouvrez une famille ou trouvez le titre et la page correspondante dans l’inventaire. Les dessins et la navigation fonctionnent sans réseau.</p>
<div class="outils"><a class="bouton" href="inventaire.tsv">Inventaire TSV</a><a class="bouton" href="REFERENCES.md">Sources et licences</a></div></header>
<main><nav aria-label="Familles">${groupes.map(([titre,l],i)=>`<a href="#famille-${i+1}">${xml(titre)} · ${format(l.length)}</a>`).join('')}</nav><div class="planches">${fichesFamille.join('\n')}</div></main>`));
await writeFile(join(out,'inventaire.tsv'),colonnes.join('\t')+'\n'+fiches.map(f=>lig(f).map(tsv).join('\t')).join('\n')+'\n');
await Promise.all([['LICENSE','../LICENSE'],['THIRD_PARTY_LICENSES.md','../THIRD_PARTY_LICENSES.md'],['REFERENCES.md','./atlas-data/atelier/REFERENCES.md'],['ATLAS-ATELIER.md','../docs/ATLAS-ATELIER.md'],['ATLAS-ATELIER-LINUX.md','../docs/ATLAS-ATELIER-LINUX.md'],['ATLAS-PRATIQUE.md','../docs/ATLAS-PRATIQUE.md']].map(([nom, source]) =>
  copyFile(new URL(source, import.meta.url), join(out, nom))));
console.log(`${fiches.length} SVG, inventaire et galerie paginée : ${out}`);
