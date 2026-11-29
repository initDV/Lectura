// Galerie consultable sans JS, HTTP ni police distante, et un SVG par sujet.
// Usage : node tools/atlas-export-atelier.mjs <nouveau dossier>
import { copyFile, mkdir, writeFile } from 'node:fs/promises';
import { join } from 'node:path';
import { lotsAtelier } from './atlas-data/atelier/index.mjs';
import { xml } from './atlas-data/ecriture.mjs';

const [out, extra] = process.argv.slice(2);
if (!out || extra) throw Error('Usage : node tools/atlas-export-atelier.mjs <nouveau dossier>');
const fiches = Object.entries(lotsAtelier).flatMap(([lot, cartes]) => cartes.map(f => ({ ...f, lot })));
const group = [...Map.groupBy(fiches, f => f.classement[1])];
await mkdir(out); // Ne remplace jamais une galerie existante.
const dessins = join(out, 'SVG');
await mkdir(dessins);
for (let i = 0; i < fiches.length; i += 32) {
  await Promise.all(fiches.slice(i, i+32).map(({ id, svg }) => writeFile(join(dessins, `${id}.svg`), svg+'\n')));
}
const ligne = f => [f.id, f.lot, ...f.classement, f.nom, f.expressions.join(' | '), f.description];
await writeFile(join(out, 'inventaire.tsv'), 'Identifiant\tLot\tDomaine\tSous-domaine\tRubrique\tTitre\tDéclencheurs\tExplication\n' +
  fiches.map(f => ligne(f).join('\t')).join('\n')+'\n');
const carte = ({ id, classement, svg, nom, expressions, description, lot }) => `<article id="${id}">${svg}
<div class="info"><p class="rub">${xml(classement[2])} <span>· Série ${lot.slice(-7,-5)}</span></p>
<h3>${xml(nom)}</h3><p>${xml(description)}</p><p class="phrase"><strong>Phrase d’essai</strong><br>À observer : ${xml(expressions[0])}.</p>
<small>${xml(id)}</small></div></article>`;
const sections = group.map(([titre, cartes], i) => `<section id="rubrique-${i}"><h2>${xml(titre)} <span>${cartes.length}</span></h2>
<div class="planches">${cartes.map(carte).join('\n')}</div></section>`).join('\n');
await writeFile(join(out, 'planches.html'), `<!doctype html>
<html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Atlas Atelier · ${fiches.length} planches</title>
<style>
*{box-sizing:border-box}html{background:#0d151f;color:#eaf5fb;color-scheme:dark;font:16px/1.55 system-ui,sans-serif}body{max-width:1260px;padding:0 22px 52px;margin:auto}
a{color:#a8dcff}header{padding:40px 0 20px;border-bottom:1px solid #39566b}.kicker,.rub{color:#99ddc9;text-transform:uppercase;letter-spacing:.12em;font-size:.72rem}
h1{font-size:clamp(2.6rem,9vw,5rem);letter-spacing:-.055em;line-height:1.05;margin:.12em 0 .3em}header p{max-width:67ch}nav{display:flex;gap:.5rem;flex-wrap:wrap;margin:24px 0 0}nav a{display:inline-block;border:1px solid #39566b;border-radius:2rem;padding:.35rem .75rem;text-decoration:none}
nav a:hover,nav a:focus-visible{background:#273d4a}section{margin-top:2.2rem}h2{font-size:1.45rem;line-height:1.3}h2 span{color:#a0d8c4;font-size:.8em}.planches{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,310px),1fr));gap:1.15rem}
article{border:1px solid #2b485b;border-radius:14px;background:#102034;overflow:hidden;scroll-margin-top:1em}article:target{outline:3px solid #75e2c8}article>svg{display:block;width:100%;height:auto;background:#193247}h3{font-size:1.13rem;line-height:1.25;margin:.55em 0}.rub{margin:0}.rub span,small{color:#afbecb}.info{padding:1rem}.phrase{border-left:2px solid #70adad;padding-left:.7rem;color:#c9eae6;font-size:.92rem}small{overflow-wrap:anywhere}
</style>
<header><div class="kicker">LECTURA · Catalogue en brouillon</div><h1>Atlas Atelier</h1>
<p><strong>${fiches.length} planches sur les 5 000 demandées</strong>, réparties en ${group.length} familles. Cette galerie contient les ajouts, pas les 10 000 planches historiques.</p>
<p>Les exemples et les dessins sont originaux. Dans Lectura, les phrases d’essai déclenchent la planche correspondante en mode Atlas. Les dessins de la galerie s’affichent aussi sans connexion.</p>
<nav aria-label="Familles de planches">${group.map(([titre, v], i)=>`<a href="#rubrique-${i}">${xml(titre)} · ${v.length}</a>`).join('')}</nav></header>
<main>${sections}</main></html>\n`);
await Promise.all([['LICENSE','../LICENSE'],['REFERENCES.md','./atlas-data/atelier/REFERENCES.md'],['ATLAS-ATELIER.md','../docs/ATLAS-ATELIER.md'],['ATLAS-ATELIER-LINUX.md','../docs/ATLAS-ATELIER-LINUX.md']].map(([nom, source]) =>
  copyFile(new URL(source, import.meta.url), join(out, nom))));
console.log(`${fiches.length} SVG, inventaire et galerie : ${out}`);
