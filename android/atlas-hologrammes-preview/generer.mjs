import { readFile, writeFile } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const preview = dirname(fileURLToPath(import.meta.url));
const source = join(preview, '..', 'atlas-hologrammes');
const manifest = JSON.parse(await readFile(join(source, 'index.json'), 'utf8'));
const fiches = JSON.parse(await readFile(join(source, 'fiches.json'), 'utf8'));
const escape = value => String(value).replaceAll('&', '&amp;').replaceAll('<', '&lt;')
  .replaceAll('>', '&gt;').replaceAll('"', '&quot;').replaceAll("'", '&#39;');
const domaines = [...new Set(fiches.map(f => f.classement[0]))];
const option = domaines.map(d => `<option value="${escape(d)}">${escape(d)}</option>`).join('');
const cartes = await Promise.all(fiches.map(async f => {
  const svg = await readFile(join(source, 'dessins', `${f.id}.svg`), 'utf8');
  const recherche = [f.nom, f.description, ...f.classement, ...f.expressions].join(' ');
  const sourceName = [f.source?.citation, f.source?.path].filter(Boolean).join(' · ');
  const href = f.source?.documentation ?? f.source?.url ?? f.source?.traduction ?? f.source?.urlSource;
  const lien = href?.startsWith('https://')
    ? `<a href="${escape(href)}" target="_blank" rel="noopener">${escape(sourceName || href)}</a>` : '';
  return `<article class="card" data-domain="${escape(f.classement[0])}" data-search="${escape(recherche)}"><div class="art">${svg}</div><div class="copy"><div class="path">${escape(f.classement.join(' · '))}</div><h2>${escape(f.nom)}</h2><p>${escape(f.description)}</p><div class="triggers">${f.expressions.map(e => `<span>${escape(e)}</span>`).join('')}</div>${lien}</div></article>`;
}));
const html = `<!doctype html>
<html lang="fr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="color-scheme" content="dark"><title>Lectura · lots 1 et 2 — HOLO Android</title>
<style>
:root{color-scheme:dark;--bg:#0b1220;--line:#2a3b50;--text:#edf4fb;--muted:#a5b5c6;--mint:#8de0c0;--amber:#ffd08a}*{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 50% -20%,#203751,var(--bg) 56%);color:var(--text);font:15px/1.55 system-ui,sans-serif}.wrap{max-width:1280px;margin:auto;padding:24px}.hero{padding:18px 4px 22px}.eyebrow{color:var(--mint);font-size:.78rem;font-weight:800;letter-spacing:.12em;text-transform:uppercase}.hero h1{font-size:clamp(1.7rem,4vw,2.8rem);line-height:1.1;margin:.55rem 0}.hero p{color:var(--muted);max-width:900px}.stats{display:flex;flex-wrap:wrap;gap:8px;margin:18px 0}.stats span{border:1px solid var(--line);background:#111d2b;padding:6px 10px;border-radius:999px;color:#d8e5ef;font-size:.82rem}.filters{position:sticky;top:0;z-index:3;display:flex;gap:10px;padding:12px 0;background:#0b1220ef;backdrop-filter:blur(12px)}input,select{min-height:44px;border:1px solid var(--line);border-radius:9px;background:#111d2b;color:var(--text);padding:8px 12px;font:inherit}input{flex:1;min-width:180px}#count{color:var(--muted);align-self:center;white-space:nowrap}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,360px),1fr));gap:16px}.card{overflow:hidden;border:1px solid var(--line);border-radius:15px;background:linear-gradient(145deg,#162437,#111a27);box-shadow:0 12px 35px #0003}.art{width:100%;border-bottom:1px solid var(--line);background:#101a27}.art svg{display:block;width:100%;height:auto}.copy{padding:14px 16px 16px}.path{font-size:.72rem;letter-spacing:.06em;color:var(--mint);text-transform:uppercase}.copy h2{margin:5px 0 8px;font-size:1.12rem}.copy p{margin:0 0 12px;color:#c1ccd8;font-size:.9rem}.triggers{display:flex;flex-wrap:wrap;gap:6px;margin:10px 0}.triggers span{border:1px solid #385068;background:#1b2c3f;color:#d9e7f1;padding:3px 7px;border-radius:6px;font:.72rem ui-monospace,monospace}.copy a{color:var(--amber);font-size:.78rem;text-decoration:none}.copy a:hover{text-decoration:underline}.empty{display:none;color:var(--muted);padding:20px}@media(max-width:600px){.wrap{padding:14px}.filters{flex-wrap:wrap}.filters select{flex:1}.card{border-radius:12px}}
</style></head><body><main class="wrap"><header class="hero"><div class="eyebrow">Lectura · Atlas Android · lots 1 + 2</div><h1>${fiches.length} schémas HOLO originaux</h1><p>Deux lots de fiches Android uniquement, avec une composition dédiée à chaque notion. Les SVG intégrés dans cet aperçu proviennent des sources natives. L’Atlas partagé et la PWA conservent leur catalogue de 25 005 fiches, sans ces 40 ajouts. Les parcours d’assistants restent conceptuels, sans logos ni architecture interne supposée.</p><div class="stats"><span>${fiches.length} SVG XML</span><span>${domaines.length} domaines</span><span>${manifest.total} ajouts Android uniquement</span><span>Sources et déclencheurs visibles par fiche</span></div></header><section class="filters" aria-label="Filtrer les schémas"><input id="q" type="search" placeholder="Rechercher un sujet…" aria-label="Rechercher un sujet"><select id="domain" aria-label="Filtrer par domaine"><option value="">Tous les domaines</option>${option}</select><span id="count" aria-live="polite">${fiches.length} schémas</span></section><section class="grid" id="grid">${cartes.join('\n')}</section><p class="empty" id="empty">Aucun schéma ne correspond à ces filtres.</p><footer>Vue autonome de la source Android : aucun runtime, SVG ou fiche HOLO n’est ajouté à la PWA.</footer></main><script>
const q=document.querySelector('#q'),domain=document.querySelector('#domain'),cards=[...document.querySelectorAll('.card')],count=document.querySelector('#count'),empty=document.querySelector('#empty');const fold=s=>s.toLocaleLowerCase('fr');function filter(){const query=fold(q.value.trim());let n=0;for(const card of cards){const show=(!domain.value||card.dataset.domain===domain.value)&&(!query||fold(card.dataset.search).includes(query));card.hidden=!show;if(show)n++;}count.textContent=n+' schéma'+(n===1?'':'s');empty.style.display=n?'none':'block';}q.addEventListener('input',filter);domain.addEventListener('change',filter);
</script></body></html>
`;
if (manifest.total !== fiches.length || manifest.fiches.join('\n') !== fiches.map(f => f.id).join('\n')) {
  throw new Error('Manifeste HOLO et fiches désynchronisés.');
}
await writeFile(join(preview, 'index.html'), html);
console.log(`Aperçu autonome régénéré : ${fiches.length} fiches, ${domaines.length} domaines.`);
