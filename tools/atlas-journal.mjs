// Produit le journal de la recette Linux depuis le vrai planificateur, pas un second moteur.
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { compilerPlanches } from '../src/modules/atlas/calage.js';
import { chargerCatalogue } from '../src/modules/atlas/catalogue.js';
import { casLinux, texteLinux } from '../tests/fixtures/atlas-linux.mjs';
import { segmentsLecture } from '../tests/fixtures/atlas-lectures.mjs';

const catalogue = await chargerCatalogue(p => readFile(new URL(`../src/modules/atlas/${p}`, import.meta.url), 'utf8'));
const traces = [];
const plan = compilerPlanches(catalogue, t => traces.push(t))(segmentsLecture(texteLinux));
assert.equal(traces.length, 20);
console.log(`# Recette Linux — 20 phrases\n
Texte minuté par « Aperçu sans son ». Catalogue : **${catalogue.length.toLocaleString('fr-FR')}** fiches.
**${plan.length} apparitions**, dont la première maintenue sur une deuxième phrase. Durée estimée : **${(traces.at(-1).segment.finMs / 1000).toLocaleString('fr-FR')} s**.

Les colonnes 0 à 4 reprennent les niveaux historiques du prototype : balise manuelle, expression exacte, synonyme ou variante (y compris contextuelle), catégorie explicite, carte mot-clé. **Dans Lectura, seuls 1 et 2 correspondent à des motifs de sélection.** Les niveaux 0, 3 et 4 ne sont pas exécutés par l’application ; « non appliqué » pointe leur cas témoin. Le maintien du dessin est une règle de continuité, pas un déclencheur ni une carte de remplacement. « — » : pas de motif retenu à ce niveau.

| Nº | Plage (ms) | Phrase | 0 · Balise | 1 · Exact | 2 · Variante | 3 · Catégorie | 4 · Mot-clé | Résultat |
|---:|---:|---|---|---|---|---|---|---|`);
for (const [i, t] of traces.entries()) {
  const { texte, id, niveau, formePrototype } = casLinux[i];
  assert.deepEqual([t.segment.texte, t.id, t.niveau], [texte, id, niveau], texte);
  const motif = k => t.correspondances.filter(x => x.retenu && x.niveau === k)
    .map(x => `${x.expression}${x.contextuel ? ' (contexte confirmé)' : ''}`).join(', ') || '—';
  const temoin = k => formePrototype === k ? 'non appliqué' : '—';
  const res = t.id ? catalogue.find(f => f.id === t.id).nom + (t.niveau === null ? ' (maintien)' : '') : `Texte seul : ${t.raison}`;
  const { debutMs, finMs } = t.segment;
  console.log(`| ${i+1} | ${debutMs}–${finMs} | ${texte} | ${temoin(0)} | ${motif(1)} | ${motif(2)} | ${temoin(3)} | ${temoin(4)} | ${res} |`);
}
