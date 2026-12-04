// @ts-check
// shell.js : éléments permanents (navigation, pastille réseau, bandeau « nouvelle version »).
import { bus, store } from '../state.js';
import { h, clear } from './dom.js';
import { icon } from './icons.js';
import { t } from '../modules/i18n.js';
import { applyUpdate } from '../modules/pwa.js';

let config;
export function renderNav(route = '') {
  const nav = document.getElementById('nav');
  if (!nav) return;
  config?.fermer();
  const retour = route === 'atlas' ? 'apropos' : 'scene';
  clear(nav).append(h('a', { href: `#/${retour}`, 'aria-label': t('nav.retour'), title: t('nav.retour') }, icon('back'), h('span', { text: t('nav.retour') })),
    h('button', { type: 'button', class: 'btn-discret', 'aria-label': t('scene.parametres'), title: t('scene.parametres'), 'aria-haspopup': 'dialog',
      onClick: async e => { const bouton = e.currentTarget; const { ouvrirParametres } = await import('./reglages-tiroir.js'); if (bouton.isConnected && !document.querySelector('.modal-backdrop')) config = ouvrirParametres(); } }, icon('settings')));
}

function renderPill() {
  const pill = document.getElementById('net-pill');
  if (!pill) return;
  pill.className = `pill ${store.enLigne ? 'pill-on' : 'pill-off'}`;
  pill.textContent = t(store.enLigne ? 'net.enLigne' : 'net.horsLigne');
}

export function initShell() {
  renderNav();
  renderPill();
  bus.on('net:online', renderPill);
  bus.on('net:offline', renderPill);
  bus.on('sw:update-available', (worker) => {
    const bandeau = document.getElementById('update-banner');
    if (!bandeau) return;
    clear(bandeau).append(
      h('span', { text: t('maj.disponible') }),
      h('button', { type: 'button', class: 'btn btn-primary', text: t('maj.recharger'), onClick: () => applyUpdate(worker) }));
    bandeau.hidden = false;
  });
}

/** Après un changement de langue. */
export function refreshShell(route) {
  renderNav(route);
  renderPill();
}
