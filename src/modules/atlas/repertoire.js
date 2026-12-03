// Répertoire à la demande, distinct du mode de projection et sans écriture du projet.
import { h, field, copyText } from '../../ui/dom.js';
import { t } from '../i18n.js';
import { notify, logError } from '../errors.js';
import { plierRecherche } from './format.js';
import { dessinEmbarque, repertoireEmbarque } from './embarque.js';

const ordre = new Intl.Collator('fr', { sensitivity: 'base', numeric: true });
const parPage = 12;

function entree(fiche) {
  const { exemple } = fiche;
  const details = h('details', { class: 'card', dataset: { fiche: fiche.id } },
    h('summary', { text: fiche.nom }),
    h('p', { class: 'small muted', text: fiche.classement.join(' › ') }),
    fiche.espece ? h('i', { text: fiche.espece }) : null,
    h('p', { text: fiche.description }),
    fiche.svgRef ? h('code', { class: 'atlas-svg-id', text: fiche.id }) : null);
  if (fiche.source?.ref) {
    const { ref, path, url, documentation, traduction, citation } = fiche.source;
    const lien = [traduction, documentation, url].find(u => /^https:\/\/[^\s]+$/u.test(u ?? ''));
    const label = [typeof citation === 'string' ? citation : ref, path].filter(Boolean).join(' · ');
    const attrs = { class: 'small muted', text: `${t('atlas.source')} : ${label}` };
    details.append(lien ? h('p', null, h('a', { ...attrs, href: lien, target: '_blank', rel: 'noopener noreferrer' })) : h('p', attrs));
  }
  let charge = false, erreur;
  details.addEventListener('toggle', async () => {
    if (!details.open || charge) return;
    charge = true; erreur?.remove();
    const attente = h('p', { class: 'small muted', role: 'status', text: t('commun.chargement') });
    details.append(attente);
    try {
      const svg = await dessinEmbarque(fiche);
      if (!details.isConnected) return;
      const image = h('img', { src: 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg),
        alt: fiche.nom, width: 420, height: 248 });
      details.append(image);
    } catch (err) {
      charge = false; logError('atlas', err);
      erreur = h('p', { class: 'small muted', role: 'status', text: t('err.ecranTitre') });
      details.append(erreur);
    } finally { attente.remove(); }
  });
  if (exemple) details.append(h('p', { class: 'small', text: exemple }), h('button', { type: 'button', class: 'btn', text: t('atlas.copier'),
    onClick: async () => notify(t(await copyText(exemple) ? 'commun.copie' : 'commun.copieEchec'), 'info') }));
  return details;
}

export async function remplirRepertoire(cadre) {
  const data = (await repertoireEmbarque()).map(fiche => ({ fiche, chemin: fiche.classement.join(' › ') }));
  data.sort((a, b) => ordre.compare(a.chemin, b.chemin) || ordre.compare(a.fiche.nom, b.fiche.nom));
  const domaines = [...new Set(data.map(({ fiche }) => fiche.classement[0]))];
  const options = (noms, tous) => [h('option', { value: '', text: t(tous) }), ...noms.map(nom => h('option', { value: nom, text: nom }))];
  const filtre = h('select', null, ...options(domaines, 'atlas.tous'));
  const sous = h('select');
  const recherche = h('input', { type: 'search', maxLength: 120, autocomplete: 'off' });
  const statut = h('p', { class: 'small muted', role: 'status' });
  const resultats = h('div', { class: 'stack', dataset: { atlas: 'resultats' } });
  const prev = h('button', { type: 'button', class: 'btn btn-ghost', text: t('atlas.precedent') });
  const next = h('button', { type: 'button', class: 'btn btn-ghost', text: t('atlas.suivant') });
  let page = 0;

  function remplir() {
    const mots = plierRecherche(recherche.value).split(/\s+/u).filter(Boolean);
    const fiches = data.filter(({ fiche }) => (!filtre.value || fiche.classement[0] === filtre.value) &&
      (!sous.value || fiche.classement[1] === sous.value) && mots.every(m => fiche.recherche.includes(m)));
    const debut = page * parPage, fin = Math.min(fiches.length, debut + parPage);
    statut.textContent = fiches.length ? t('atlas.resultats', { debut: debut + 1, fin, total: fiches.length }) : t('atlas.vide');
    prev.disabled = !page;
    next.disabled = fin >= fiches.length;
    resultats.replaceChildren(...fiches.slice(debut, fin).map(({ fiche }) => entree(fiche)));
  }
  function domainesChoisis() {
    const groupes = data.filter(({ fiche }) => fiche.classement[0] === filtre.value).map(({ fiche }) => fiche.classement[1]);
    sous.replaceChildren(...options([...new Set(groupes)], 'atlas.sousTous'));
    sous.disabled = !filtre.value;
    page = 0;
    remplir();
  }
  filtre.addEventListener('change', domainesChoisis);
  for (const champ of [sous, recherche]) champ.addEventListener(champ === recherche ? 'input' : 'change', () => { page = 0; remplir(); });
  prev.addEventListener('click', () => { page--; remplir(); });
  next.addEventListener('click', () => { page++; remplir(); });
  const apercuSvg = h('div', { class: 'stack' });
  let catalogueSvgPret = false, chargementSvg;
  const dessinsSvg = h('details', { class: 'card', onToggle: () => {
    if (!dessinsSvg.open || catalogueSvgPret || chargementSvg) return;
    apercuSvg.textContent = t('atlas.dessinsSvg.chargement');
    chargementSvg = import('./dessins-svg.js').then(({ remplirCataloguesSvg }) => remplirCataloguesSvg(apercuSvg)).then(() => {
      catalogueSvgPret = true;
    }).catch(err => {
      chargementSvg = null; apercuSvg.textContent = t('atlas.dessinsSvg.echec'); logError('atlas-svg', err);
    });
  } }, h('summary', { text: t('atlas.dessinsSvg.titre') }), apercuSvg);
  cadre.replaceChildren(h('div', { class: 'grid-2' }, field(t('atlas.domaine'), filtre), field(t('atlas.sousDomaine'), sous)),
    field(t('atlas.recherche'), recherche), statut, h('div', { class: 'row' }, prev, next), resultats, dessinsSvg);
  domainesChoisis();
}
