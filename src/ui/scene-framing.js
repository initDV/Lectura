import { t } from '../modules/i18n.js';
import { CADRAGE_ATLAS, CADRAGE_SCENE, valeurCadrage } from '../modules/scene-framing.js';
import { h, field } from './dom.js';
import { ouvrirModale } from './modale.js';

/** Contextual bottom sheet: no voice, cast or application settings here. */
export function ouvrirCadrage({ atlas, options, appliquer, enregistrer, fond, uni, lumiere, style, basculerAtlas }) {
  const spec = atlas ? CADRAGE_ATLAS : CADRAGE_SCENE, lignes = [];
  let courant = { ...options };
  const cotes = atlas ? ['gauche', 'droite'].map(cote => {
    const input = h('input', { type: 'radio', name: 'atlas-cote-personnage', value: cote });
    input.addEventListener('change', () => {
      if (!input.checked) return;
      courant = { ...courant, cotePersonnage: cote };
      afficher(); appliquer(courant); enregistrer(courant);
    });
    return { cote, input, element: h('label', { class: 'atlas-cote-option' }, input, h('span', { text: t(`atlas.cadrage.cote.${cote}`) })) };
  }) : [];
  function afficher() {
    for (const { cle, slider, valeur } of lignes) {
      const n = valeurCadrage(courant, cle, atlas), libelle = `${n > 0 && spec[cle][0] < 0 ? '+' : ''}${n} %`;
      slider.value = String(n); slider.setAttribute('aria-valuetext', libelle); valeur.textContent = libelle;
    }
    for (const { cote, input } of cotes) input.checked = (courant.cotePersonnage || 'gauche') === cote;
  }
  const coteChoix = atlas ? h('div', { class: 'atlas-cote-choix', role: 'radiogroup', 'aria-label': t('atlas.cadrage.cote') }, ...cotes.map(c => c.element)) : null;
  const modale = ouvrirModale(t('nav.scene'), fermer => {
    for (const [cle, [min, max]] of Object.entries(spec)) {
      const nom = cle === 'zoom' ? t('scene.zoom')
        : !atlas && ['largeur', 'hauteur'].includes(cle) ? t(`scene.cadrage.${cle}`) : t(`atlas.cadrage.${cle === 'echelle' ? 'taille' : cle}`);
      const slider = h('input', { type: 'range', min, max, step: 1, 'aria-label': nom });
      const valeur = h('span', { class: 'valeur', 'aria-hidden': 'true' });
      slider.addEventListener('input', () => { courant = { ...courant, [cle]: slider.valueAsNumber }; afficher(); appliquer(courant); });
      slider.addEventListener('change', () => enregistrer(courant));
      lignes.push({ cle, slider, valeur, nom });
    }
    afficher();
    const couleur = h('input', { type: 'color', value: fond, disabled: !uni, onInput: e => style({ fond: e.target.value }) });
    const eclairage = h('input', { type: 'range', min: 70, max: 130, value: lumiere, onInput: e => style({ lumiereScene: e.target.valueAsNumber }, false),
      onChange: e => style({ lumiereScene: e.target.valueAsNumber }) });
    const atlasCoche = h('input', { type: 'checkbox', checked: atlas, onChange: () => { fermer(); basculerAtlas(); } });
    return [h('h3', { text: t(atlas ? 'atlas.cadrage.titre' : 'scene.cadrage') }),
      coteChoix,
      h('div', { class: 'cadrage-lignes' }, ...lignes.map(({ slider, valeur, nom }) => h('label', null, h('span', { text: nom }), slider, valeur))),
      h('p', { class: 'small muted', text: t('scene.echelleAide') }),
      h('button', { class: 'btn', type: 'button', text: t('atlas.cadrage.reset'), onClick: () => { courant = {}; afficher(); appliquer(courant); enregistrer(courant); } }),
      h('h3', { text: t('reglages.decor') }),
      h('label', { class: 'check' }, atlasCoche, t('scene.atlas')),
      h('label', { class: 'check' }, h('input', { type: 'checkbox', checked: uni, onChange: e => { couleur.disabled = !e.target.checked; style({ fondUni: e.target.checked }); } }), t('scene.fondUni')),
      field(t('reglages.fond'), couleur), field(t('scene.eclairage'), eclairage)];
  }, undefined, { bas: true });
  modale.feuille.classList.add('cadrage-feuille');
  modale.feuille.parentElement.classList.add('cadrage-fond');
  return modale;
}
