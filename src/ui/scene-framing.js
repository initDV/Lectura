import { t } from '../modules/i18n.js';
import { CADRAGE_ATLAS, valeurCadrage } from '../modules/scene-framing.js';
import { h } from './dom.js';
import { ouvrirModale } from './modale.js';

/** Un panneau bas, pour garder le plateau visible pendant le réglage. */
export function ouvrirCadrage(options, appliquer, enregistrer) {
  const tCadre = cle => t(`atlas.cadrage.${cle}`), lignes = [];
  let courant = { ...options };
  const afficher = () => {
    for (const { cle, slider, valeur } of lignes) {
      const n = valeurCadrage(courant, cle), libelle = `${n > 0 && CADRAGE_ATLAS[cle][0] < 0 ? '+' : ''}${n} %`;
      slider.value = String(n); slider.setAttribute('aria-valuetext', libelle); valeur.textContent = libelle;
    }
  };
  const modale = ouvrirModale(tCadre('titre'), fermer => {
    for (const [cle, [min, max]] of Object.entries(CADRAGE_ATLAS)) {
      const slider = h('input', { type: 'range', min, max, step: 1, 'aria-label': tCadre(cle) });
      const valeur = h('span', { class: 'valeur', 'aria-hidden': 'true' });
      slider.addEventListener('input', () => {
        courant = { ...courant, [cle]: slider.valueAsNumber };
        afficher(); appliquer(courant);
      });
      // Le mouvement est immédiat, mais une écriture en base par modification suffit.
      slider.addEventListener('change', () => enregistrer(courant));
      lignes.push({ cle, slider, valeur });
    }
    afficher();
    return [h('div', { class: 'cadrage-lignes' }, ...lignes.map(({ cle, slider, valeur }) =>
      h('label', null, h('span', { text: tCadre(cle) }), slider, valeur))),
    h('p', { class: 'small muted', text: tCadre('exports') }),
    h('div', { class: 'row end' },
      h('button', { class: 'btn', type: 'button', text: tCadre('reset'), onClick: () => {
        courant = {}; afficher(); appliquer(courant); enregistrer(courant);
      } }), h('button', { class: 'btn btn-primary', type: 'button', text: t('commun.fermer'), onClick: fermer }))];
  });
  modale.feuille.classList.add('cadrage-feuille');
  modale.feuille.parentElement?.classList.add('cadrage-fond');
  return modale;
}
