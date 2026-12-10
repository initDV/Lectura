import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { beforeAll, expect, it } from 'vitest';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { compilerPlanches, indexPlanche } from '../src/modules/atlas/calage.js';
import { ficheReference } from '../tools/atlas-data/atelier/serie-06/planches.mjs';
import { lireReferencesPratique } from '../tools/atlas-data/atelier/serie-06/index.mjs';
import { reperes } from '../tools/atlas-data/atelier/serie-06/reperes.mjs';
import { segmentsLecture } from './fixtures/atlas-lectures.mjs';
import { casPratique, projectionsPratique, textePratique } from './fixtures/atlas-pratique.mjs';
import { avantPratique, inventairePratique, totalEditorialAttendu, totalAttendu } from './fixtures/atlas-inventaire.mjs';
import { signature } from './support/atlas-signature.mjs';

let catalogue, planifier;
const compte = liste => Object.fromEntries(Object.entries(Object.groupBy(liste, f=>f.classement[1])).map(([k,x])=>[k,x.length]));
const data = lireReferencesPratique();
beforeAll(async () => {
  catalogue = await chargerCatalogue(chemin => readFile(new URL(`../src/modules/atlas/${chemin}`, import.meta.url), 'utf8'));
  planifier = compilerPlanches(catalogue);
});

it('ajoute 10 000 sujets réels et ne déplace aucune des 15 005 fiches précédentes', () => {
  expect(totalEditorialAttendu).toBe(25_005);
  expect(totalAttendu).toBe(95_005);
  const h = createHash('sha256').update(JSON.stringify(catalogue.slice(0, avantPratique))).digest('hex');
  expect(h).toBe('c3a872916a4d697a861fd584dce57d299246b704c32dc15b8cffee59f82dc37b');
  const nouvelles=catalogue.slice(avantPratique);
  expect(nouvelles).toHaveLength(10_000);
  expect(compte(nouvelles)).toEqual(inventairePratique.familles);
  expect(compte(reperes)).toEqual(inventairePratique.reperes);
  for (const f of nouvelles) {
    expect(f.id).toMatch(/^atelier-pratique-/u);
    expect(f.source?.ref && f.source.path, f.id).toBeTruthy();
    expect(new URL(f.source.url).protocol, f.id).toBe('https:');
    expect(f.description.length, f.id).toBeGreaterThan(40);
    expect(f.svg.includes('id="diagramme"'), f.id).toBe(true);
  }
});

it('trace l’ordre du corps, les liaisons du paquet et le schéma JSON à partir des sources', () => {
  const java=data.java.find(d=>d.portee==='java.time'&&d.parent==='LocalDate'&&d.nom==='plusMonths');
  expect(java?.formes[0][0]).toEqual([['monthsToAdd','long','']]);
  expect(java.profil[0]).toBeGreaterThan(1);
  const date=ficheReference('java',java);
  expect(date.svg).toContain('STRUCTURE DU CORPS');
  expect(date.source.url).toMatch(/openjdk\/jdk\/blob\/[a-f0-9]{40}\/.+LocalDate\.java#L\d+$/u);
  expect(signature(ficheReference('java',{ ...java, nom:'autreNom' }).svg)).toEqual(signature(date.svg));
  const prof=[java.profil[0],java.profil[1].slice(1),java.profil[2]];
  expect(signature(ficheReference('java',{ ...java, profil:prof }).svg).cle).not.toBe(signature(date.svg).cle);

  const jq = data.termux.find(d=>d.nom==='jq');
  expect(jq.relations[0]).toEqual(['Dépend de',['oniguruma']]);
  const graphe = ficheReference('termux', jq);
  expect(graphe.svg).toContain('oniguruma');
  const moins = {...jq, relations:jq.relations.slice(0,-1)};
  expect(signature(ficheReference('termux', moins).svg).cle).not.toBe(signature(graphe.svg).cle);

  const workflows = data.github.find(d=>d.nom==='actions/list-repo-workflows');
  expect(workflows.champs).toContainEqual(['workflows','array',true,0]);
  expect(workflows.pagination).toBe(true);
  const route=ficheReference('github',workflows);
  expect(route.svg).toContain('total_count');
  expect(route.svg).toContain('workflows');
  expect(route.svg).toContain('RÉPONSE JSON 200');
  expect(data.github.every(d=> !/secrets|tokens|advisories|logs|download/u.test(d.chemin))).toBe(true);
});

it('enchaîne les nouveaux HOLO dans un texte sans changer le calage ni les gardes', () => {
  const segments = segmentsLecture(textePratique), dessins = planifier(segments);
  expect(dessins.map(({ fiche })=>fiche.id)).toEqual(projectionsPratique);
  for (const [i, p] of dessins.entries()) {
    expect(p.debut).toBeLessThan(p.fin);
    expect(p.fin).toBeLessThanOrEqual(dessins[i+1]?.debut ?? Infinity);
    expect(dessins[indexPlanche(dessins,p.debut)]).toBe(p);
  }
  expect(dessins[0].gestes.some(g=>!g.survol && g.geste.index===1)).toBe(true);
  const seg = texte => ({ texte, debutMs: 0, finMs: 7000 });
  for (const [texte,id] of casPratique) expect(planifier([seg(texte)]).map(p=>p.fiche.id),texte).toEqual(id?[id]:[]);
});
