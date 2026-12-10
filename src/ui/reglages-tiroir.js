import { h } from './dom.js';
import { icon } from './icons.js';
import { t } from '../modules/i18n.js';
import { ouvrirModale } from './modale.js';

export function ouvrirParametres() {
  return ouvrirModale(t('scene.parametres'), fermer => [h('ul', { class: 'choix' }, ...[
    ['smile', 'nav.personnages', 'personnages'], ['voice', 'scene.voixSection', 'reglages?section=voix'],
    ['settings', 'scene.application', 'reglages?section=application'], ['sliders', 'scene.avance', 'reglages?section=avance'],
    ['info', 'nav.apropos', 'apropos'],
  ].map(([ic, label, route]) => h('li', null, h('a', { href: `#/${route}`, onClick: fermer }, icon(ic), h('span', { class: 'grow', text: t(label) })))))],
  undefined, { bas: true });
}
