// Répertoire à la demande, distinct du mode de projection et sans écriture du projet.
import { h, field, copyText } from '../../ui/dom.js';
import { t } from '../i18n.js';
import { notify } from '../errors.js';
import { amorce, catalogueEmbarque } from './catalogue.js';

const plier = s => s.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '').replace(/œ/gu, 'oe').replace(/[^\p{L}\p{N}]+/gu, ' ');
const ordre = new Intl.Collator('fr', { sensitivity: 'base', numeric: true });
const parPage = 12;

function entree(fiche) {
  const exemple = amorce(fiche);
  const details = h('details', { class: 'card', dataset: { fiche: fiche.id } },
    h('summary', { text: fiche.nom }),
    h('p', { class: 'small muted', text: fiche.classement.join(' › ') }),
    fiche.espece ? h('i', { text: fiche.espece }) : null,
    h('p', { text: fiche.description }));
  details.addEventListener('toggle', () => {
    if (!details.open || details.querySelector('img')) return;
    const image = h('img', { src: 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(fiche.svg),
      alt: fiche.nom, width: 420, height: 248 });
    const copier = h('button', { type: 'button', class: 'btn', text: t('atlas.copier'),
      onClick: async () => notify(t(await copyText(exemple) ? 'commun.copie' : 'commun.copieEchec'), 'info') });
    details.append(image);
    if (exemple) details.append(h('p', { class: 'small', text: exemple }), copier);
  });
  return details;
}

export async function remplirRepertoire(cadre) {
  const data = (await catalogueEmbarque()).map(fiche => ({ fiche, chemin: fiche.classement.join(' › '),
    index: plier([fiche.nom, fiche.espece, ...fiche.classement, ...fiche.expressions].join(' ')) }));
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
    const mots = plier(recherche.value).trim().split(/\s+/u).filter(Boolean);
    const fiches = data.filter(({ fiche, index }) => (!filtre.value || fiche.classement[0] === filtre.value) &&
      (!sous.value || fiche.classement[1] === sous.value) && mots.every(m => index.includes(m)));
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
  cadre.replaceChildren(h('div', { class: 'grid-2' }, field(t('atlas.domaine'), filtre), field(t('atlas.sousDomaine'), sous)),
    field(t('atlas.recherche'), recherche), statut, h('div', { class: 'row' }, prev, next), resultats);
  domainesChoisis();
}
